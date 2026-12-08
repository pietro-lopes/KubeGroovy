package dev.uncandango.kubegroovy.plugin.builtin.wrapper;

import dev.uncandango.kubegroovy.script.ConsoleGY;
import dev.uncandango.kubegroovy.script.KubeGroovyContext;
import dev.uncandango.kubegroovy.typings.Info;
import dev.uncandango.kubegroovy.util.Cast;
import dev.uncandango.kubegroovy.script.bridge.Context;
import dev.uncandango.kubegroovy.script.type.RecordTypeInfo;
import dev.uncandango.kubegroovy.script.type.TypeInfo;
import dev.uncandango.kubegroovy.script.annotations.HideFromGY;
import org.jspecify.annotations.Nullable;
import groovy.lang.Closure;
import org.slf4j.LoggerFactory;

import java.util.Map;

@Info("Methods for working with Java classes. Reflection my beloved ♥")
public interface JavaWrapper {


	@Info("Creates a custom ConsoleGY instance for you to use to, well, log stuff")
	static ConsoleGY createConsole(KubeGroovyContext cx, String name) {
		return new ConsoleGY(cx.getType(), LoggerFactory.getLogger(name));
	}

	static <T> T makeFunctionProxy(TypeInfo targetClass, Closure<?> function) {
		var cx = Context.getCurrent();
		return Cast.to(cx.createInterfaceAdapter(targetClass, function));
	}

	@Info("Cast the object to a target type when Groovy cannot determine the parameter type due to type erasure.")
	static <T> T cast(Class<T> targetClass, Object object) {
		var cx = Context.getCurrent();
		return Cast.to(cx.gyToJava(object, TypeInfo.of(targetClass)));
	}

	@Nullable
	@HideFromGY
	static Class<?> tryLoadClass(String className) {
		try {
			return Class.forName(className);
		} catch (Exception ignored) {
			return null;
		}
	}

	static <R extends Record> R mergeRecord(R original, Map<String, ?> merge) {
		var cx = Context.getCurrent();
		var typeInfo = (RecordTypeInfo) TypeInfo.of(original.getClass());

		return original;
	}
}
