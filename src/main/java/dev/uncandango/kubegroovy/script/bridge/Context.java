package dev.uncandango.kubegroovy.script.bridge;

import dev.uncandango.kubegroovy.error.KubeRuntimeException;
import dev.uncandango.kubegroovy.error.MissingContextException;
import dev.uncandango.kubegroovy.script.ScriptManager;
import dev.uncandango.kubegroovy.script.WithScriptContext;
import dev.uncandango.kubegroovy.script.type.ArrayTypeInfo;
import dev.uncandango.kubegroovy.script.type.TypeInfo;
import com.google.gson.JsonObject;
import groovy.lang.Closure;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.fml.classloading.transformation.TransformingClassLoader;
import org.codehaus.groovy.runtime.ConversionHandler;
import org.codehaus.groovy.runtime.DefaultGroovyMethods;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Provide compatibility conversion helpers backed by Java/Groovy coercion; KubeGroovyContext supplies the script
 * engine.
 */
public class Context {
	public static final StackWalker STACK_WALKER = StackWalker.getInstance(Set.of(StackWalker.Option.RETAIN_CLASS_REFERENCE));

	public static final int CONVERSION_TRIVIAL = 1;

	public static final ScopedValue<Context> CURRENT = ScopedValue.newInstance();

	public final ContextFactory factory;

	public Context(ContextFactory factory) {
		this.factory = factory;
	}

	public static Context fromObjAndArgs(Object obj, Object[] array) {
		var objResult = from(obj);
		if (objResult == null) {
			objResult = fromArray(array);
		}
		if (objResult == null) {
			throw new MissingContextException();
		}
		return objResult;
	}

	@Nullable
	public static Context fromArray(Object[] array) {
		for (Object o : array) {
			return from(o);
		}
		return from(null);
	}

	@Nullable
	public static Context from(@Nullable Object obj) {
		if (CURRENT.isBound()) {
			return CURRENT.get();
		}
		return switch (obj) {
			case WithScriptContext script -> script.cx();
			case Closure<?> cl -> from(cl.getDelegate());
			case ConversionHandler ch -> from(ch.getDelegate());
			case Object[] array -> fromArray(array);
			case Class<?> clazz -> from(clazz.getClassLoader());
			case ClassLoader loader -> loader instanceof TransformingClassLoader ? from(null) : from(loader.getParent());
			case null, default -> getFromStackTrace();
		};
	}


	@Nullable
	public static Context getFromStackTrace() {
		if (CURRENT.isBound()) {
			return CURRENT.get();
		}
		return STACK_WALKER.walk(stream -> stream
			.filter(frame -> frame.getFileName() != null && (frame.getFileName().endsWith(".groovy") || frame.getFileName().endsWith(".gy")))
			.map(frame -> fromLoaders(frame.getDeclaringClass().getClassLoader()))
			.filter(Objects::nonNull)
			.findFirst()
			.orElse(null));
	}

	/// Searches a loader chain without falling back to the stack, which would recurse for Groovy classes outside scripts.
	@Nullable
	private static Context fromLoaders(@Nullable ClassLoader loader) {
		for (; loader != null; loader = loader.getParent()) {
			if (loader instanceof WithScriptContext script) {
				var cx = script.cx();
				if (cx != null) {
					return cx;
				}
			}
		}
		return null;
	}

	public static Context getCurrent() {
		if (CURRENT.isBound()) {
			return CURRENT.get();
		} else {
			var cx = from(null);
			if (cx == null) {
				throw new MissingContextException();
			} else {
				return cx;
			}
		}
	}

	public static RuntimeException reportRuntimeError(String message, Context cx) {
		return new KubeRuntimeException(message);
	}

	public static RuntimeException reportRuntimeError(String message) {
		return new KubeRuntimeException(message);
	}

	public static RuntimeException throwAsScriptRuntimeEx(Throwable ex, Context cx) {
		if (ex instanceof RuntimeException re) {
			return re;
		}
		return new KubeRuntimeException(ex);
	}

	public static String getSourcePositionFromStack(int[] linep) {
		var cx = Context.getCurrent();
		if (linep != null && linep.length > 0) {
			linep[0] = -1;
		}
		Optional<String> fileName = STACK_WALKER.walk(stream -> stream
			.filter(frame -> Objects.nonNull(frame.getFileName()))
			.filter(frame -> frame.getFileName().endsWith(".groovy") || frame.getFileName().endsWith(".gy"))
			.findFirst().map(frame -> {
				if (linep != null && linep.length > 0) {
					linep[0] = frame.getLineNumber();
				}
				String packageName = null;
				try {
					var origPackage = frame.getDeclaringClass().getPackageName();
					packageName = (origPackage.isEmpty() ? "" : origPackage + ".").replace(".", "/");
				} catch (Throwable ignore) {
				}
				return packageName + frame.getFileName();
			}));

		return fileName.orElse(null);
	}

	public Object gyToJava(Object from, TypeInfo target) {
		if (target == null || !target.shouldConvert()) {
			return from;
		}
		if (from == null) {
			return null;
		}

		if (target.asClass().isInstance(from) && !factory.getTypeWrappers().hasWrappedContainer(target)) {
			return from;
		}

		var typeWrapper = factory.getTypeWrappers().getWrapperFactory(from, target);

		if (typeWrapper != null) {
			return typeWrapper.wrap(from, target);
		}

		if (Set.class.isAssignableFrom(target.asClass())) {
			return setOf(from, target.param(0));
		} else if (Map.class.isAssignableFrom(target.asClass())) {
			return mapOf(from, target.param(0), target.param(1));
		} else if (target instanceof ArrayTypeInfo) {
			return arrayOf(from, target.componentType());
		} else if (List.class.isAssignableFrom(target.asClass()) || target.asClass() == Collection.class) {
			return listOf(from, target.param(0));
		} else if (target.is(TypeInfo.CLASS)) {
			return classOf(from);
		}

		if (from == null || from.getClass() == target.asClass()) {
			return from;
		}

		return internalGyToJava(from, target);
	}

	protected Object internalGyToJava(Object from, TypeInfo target) {
		if (target instanceof ArrayTypeInfo) {
			var arrayType = target.componentType();
			{
				Object result = arrayType.newArray(1);
				Array.set(result, 0, gyToJava(from, arrayType));
				return result;
			}
		}


		return internalGyToJavaLast(from, target);
	}

	public Object javaToGY(Object value) {
		return GroovyConversions.toScript(value);
	}

	public Object javaToGY(Object value, TypeInfo target) {
		return GroovyConversions.toScript(value);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public <T> T createInterfaceAdapter(TypeInfo type, Object fn) {
		Class<?> raw = type == null ? Object.class : type.asClass();
		if (raw.isInterface() && fn instanceof Closure<?>) {
			return (T) GroovyConversions.toFunctionalInterface(fn, raw);
		}
		return (T) DefaultGroovyMethods.asType(fn, (Class) raw);
	}

	public boolean isListLike(Object o) {
		return o instanceof List || o instanceof Object[] || o instanceof Iterable;
	}

	public boolean isMapLike(Object o) {
		return o instanceof Map || o instanceof CompoundTag || o instanceof JsonObject;
	}

	public boolean canConvert(Object from, TypeInfo target) {
		if (from == null || target == null || target == TypeInfo.NONE) {
			return true;
		}
		try {
			var c = target.asClass();
			if (c == Object.class || c.isInstance(from)) {
				return true;
			}
			return from instanceof CharSequence || from instanceof Number || from instanceof Boolean
				|| from instanceof Map || from instanceof List || from instanceof Iterable;
		} catch (Exception e) {
			return false;
		}
	}

	@SuppressWarnings("unchecked")
	public <K, V> Map<K, V> optionalMapOf(Object from) {
		return (Map<K, V>) optionalMapOf(from, TypeInfo.NONE, TypeInfo.NONE);
	}

	@SuppressWarnings("unchecked")
	public <K, V> Map<K, V> optionalMapOf(Object from, TypeInfo k, TypeInfo v) {
		if (from == null) {
			return null;
		}
		if (from instanceof Map<?, ?> m) {
			return (Map<K, V>) m;
		}
		if (from instanceof CompoundTag tag) {
			var map = new LinkedHashMap<String, Object>();
			for (var key : tag.keySet()) {
				map.put(key, tag.get(key));
			}
			return (Map<K, V>) map;
		}
		if (from instanceof JsonObject json) {
			var map = new LinkedHashMap<String, Object>();
			for (var e : json.entrySet()) {
				map.put(e.getKey(), e.getValue());
			}
			return (Map<K, V>) map;
		}
		return null;
	}

	public Object listOf(@Nullable Object from, TypeInfo target) {
		return arrayValueProviderOf(from).createList(target);
	}

	@SuppressWarnings("unchecked")
	public <T> List<T> optionalListOf(Object from, TypeInfo element) {
		if (from == null) {
			return null;
		}
		if (from instanceof List<?> l) {
			return (List<T>) l;
		}
		if (from instanceof Object[] arr) {
			return (List<T>) List.of(arr);
		}
		if (from instanceof Iterable<?> it) {
			var out = new ArrayList<T>();
			for (var e : it) {
				out.add((T) gyToJava(e, element.componentType()));
			}
			return out;
		}
		return null;
	}

	public Object mapOf(Object from, TypeInfo kTarget, TypeInfo vTarget) {
		var m = optionalMapOf(from, kTarget, vTarget);
		if (m == null) {
			return reportConversionError(from, TypeInfo.RAW_MAP);
		}
		if (!kTarget.shouldConvert() && !vTarget.shouldConvert()) {
			return m;
		}
		var converted = new LinkedHashMap<>();
		for (var entry : m.entrySet()) {
			converted.put(gyToJava(entry.getKey(), kTarget), gyToJava(entry.getValue(), vTarget));
		}
		return converted;
	}

	public Object evaluateString(String source, String location, int line, Object security) {
		
		// The compatibility base does not evaluate scripts; KubeGroovyContext provides Groovy evaluation.
		return null;
	}



	public void setApplicationClassLoader(ClassLoader cl) {
	}


	public int internalConversionWeightLast(Object fromObj, TypeInfo target) {
		return 0;
	}

	protected Object internalGyToJavaLast(Object from, TypeInfo target) {
		if (target instanceof TypeWrapperFactory<?> f) {
			return f.wrap(from, target);
		}

		return reportConversionError(from, target);
	}

	public ArrayValueProvider arrayValueProviderOf(Object value) {
		if (value instanceof Object[] arr) {
			return arr.length == 0 ? ArrayValueProvider.EMPTY : new ArrayValueProvider.FromPlainJavaArray(arr);
		} else if (value != null && value.getClass().isArray()) {
			int len = Array.getLength(value);
			return len == 0 ? ArrayValueProvider.EMPTY : new ArrayValueProvider.FromJavaArray(value, len);
		}

		return switch (value) {
			case List<?> list -> ArrayValueProvider.fromJavaList(list, list);
			case Iterable<?> itr -> ArrayValueProvider.fromIterable(itr);
			case null, default -> value == null ? ArrayValueProvider.FromObject.FROM_NULL : new ArrayValueProvider.FromObject(value);
		};
	}

	public Object classOf(Object from) {
		if (from instanceof Class<?> c) {
			return c;
		}
		Class<?> type;
		try {
			type = Class.forName(String.valueOf(from), false, Context.class.getClassLoader());
		} catch (Exception e) {
			throw reportRuntimeError("Class not found: " + from, this);
		}
		if (!ScriptManager.getClassFilter().isAllowed(type)) {
			throw reportRuntimeError("Class not allowed by class filter: " + from, this);
		}
		return type;
	}

	public Object setOf(@Nullable Object from, TypeInfo target) {
		return arrayValueProviderOf(from).createSet(target);
	}

	public Object arrayOf(@Nullable Object from, TypeInfo target) {
		if (from instanceof Object[] arr) {
			if (arr.length ==1) {
				from = arr[0];
			} else if (arr.length == 0) {
				from = null;
			}
		}

		return arrayValueProviderOf(from).createArray(target);
	}

	public Object toString(Object o) {
		return String.valueOf(o);
	}

	public Object reportConversionError(Object value, TypeInfo type) {
		throw Context.reportRuntimeError("Cannot convert %s to %s".formatted(String.valueOf(value), type.signature()), this);
	}
}
