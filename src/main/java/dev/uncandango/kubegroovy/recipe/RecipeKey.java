package dev.uncandango.kubegroovy.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import dev.uncandango.kubegroovy.plugin.builtin.wrapper.StringUtilsWrapper;
import dev.uncandango.kubegroovy.recipe.component.ComponentRole;
import dev.uncandango.kubegroovy.recipe.component.RecipeComponent;
import dev.uncandango.kubegroovy.recipe.schema.RecipeOptional;
import dev.uncandango.kubegroovy.recipe.schema.RecipeSchema;
import dev.uncandango.kubegroovy.recipe.schema.RecipeSchemaStorage;
import dev.uncandango.kubegroovy.recipe.schema.RecipeSchemaType;
import dev.uncandango.kubegroovy.util.Cast;
import dev.uncandango.kubegroovy.script.type.TypeInfo;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.SequencedSet;


/// A recipe key links its component type to JSON names, script builder names and constructor arguments. Optional
/// keys stay absent unless explicitly written or marked alwaysWrite.
public final class RecipeKey<T> {
	public final RecipeComponent<T> component;
	public final TypeInfo typeInfo;
	public final Codec<T> codec;
	public final String name;
	public final ComponentRole role;
	public final SequencedSet<String> names;
	public @Nullable RecipeOptional<T> optional;
	public boolean excluded;
	public @Nullable List<String> functionNames;
	public boolean alwaysWrite;
	private @Nullable List<String> validFunctionNames;

	public RecipeKey(RecipeComponent<T> component, String name, ComponentRole role) {
		this.component = component;
		this.typeInfo = component.typeInfo();
		this.codec = component.codec();
		this.name = name;
		this.role = role;
		this.names = new LinkedHashSet<>(1);
		this.names.add(name);
		this.optional = null;
		this.excluded = false;
		this.functionNames = null;
		this.alwaysWrite = false;
	}

	@Override
	public int hashCode() {
		return name.hashCode();
	}

	@Override
	public String toString() {
		var sb = new StringBuilder(name);
		sb.append(':');
		sb.append(' ');
		sb.append(component);

		if (optional != null) {
			sb.append('?');
		}

		return sb.toString();
	}

	
	/// The default instance is shared across recipes, so it must be immutable. Optional defaults are not written
	/// during initialization unless alwaysWrite is set.
	public RecipeKey<T> optional(T value) {
		return optional(RecipeOptional.unit(value));
	}

	
	/// Compute the default for each recipe to allow mutable values. Optional defaults are not written during
	/// initialization unless alwaysWrite is set.
	public RecipeKey<T> optional(RecipeOptional<T> value) {
		optional = value;
		return this;
	}

	
	/// Use a null default when the optional value cannot be computed from the component type.
	public RecipeKey<T> defaultOptional() {
		optional = Cast.to(RecipeOptional.DEFAULT);
		return this;
	}

	public boolean optional() {
		return optional != null;
	}

	public RecipeKey<T> alt(String name) {
		names.add(name);
		return this;
	}

	public RecipeKey<T> alt(String... names) {
		this.names.addAll(List.of(names));
		return this;
	}

	
	/// Excludes this key from auto-generated constructors.
	/// **Requires** optional() value to also be set.
	///
	/// This method does nothing if a custom constructor has been set.
	public RecipeKey<T> exclude() {
		excluded = true;
		return this;
	}

	public RecipeKey<T> noFunctions() {
		functionNames = List.of();
		return this;
	}

	
	/// The first function name is the preferred script builder name; the remaining names are aliases.
	public RecipeKey<T> functionNames(List<String> names) {
		functionNames = names;
		return this;
	}

	
	/// The first function name is the preferred script builder name; the remaining names are aliases.
	public RecipeKey<T> functionNames(String... names) {
		return functionNames(List.of(names));
	}

	
	/// Set this in order to always write optional keys, even if their value hasn't changed.
	///
	/// This can also be used to always populate the value map with a default value for an optional key.
	public RecipeKey<T> alwaysWrite() {
		alwaysWrite = true;
		return this;
	}

	public static boolean isValidIdentifier(char[] name) {
		if (name.length == 0 || !Character.isJavaIdentifierStart(name[0])) {
			return false;
		}
		for (int i = 1; i < name.length; i++) {
			if (!Character.isJavaIdentifierPart(name[i])) {
				return false;
			}
		}
		return true;
	}

	public List<String> getValidFunctionNames() {
		if (validFunctionNames == null) {
			var list = functionNames == null ? names : functionNames;

			validFunctionNames = new ArrayList<>(list.size());

			for (var n : list) {
				n = StringUtilsWrapper.snakeCaseToCamelCase(n.replace(':', '_').replace('/', '_'));

				if (RecipeKey.isValidIdentifier(n.toCharArray())) {
					validFunctionNames.add(n);
				}
			}

			validFunctionNames = List.copyOf(validFunctionNames);
		}

		return validFunctionNames;
	}

	public String getPrimaryFunctionName() {
		var names = getValidFunctionNames();
		return names.isEmpty() ? "" : names.getFirst();
	}

	public JsonObject toJson(RecipeSchemaStorage storage, RecipeSchemaType type, DynamicOps<JsonElement> ops) {
		var json = new JsonObject();
		json.addProperty("name", name);

		if (!role.isOther()) {
			json.addProperty("role", role.getSerializedName());
		}

		json.add("type", RecipeSchemaStorage.COMPONENT_CODEC.encodeStart(ops, component).getOrThrow());

		if (optional != null) {
			if (optional.isDefault()) {
				json.addProperty("default_optional", true);
			} else {
				json.add("optional", codec.encodeStart(ops, optional.getDefaultValue(type)).getOrThrow());
			}
		}

		if (names.size() > 1) {
			var a = new JsonArray();

			for (var n : names) {
				if (!n.equals(name)) {
					a.add(n);
				}
			}

			json.add("alternative_names", a);
		}

		if (functionNames != null) {
			var a = new JsonArray();
			functionNames.forEach(a::add);
			json.add("function_names", a);
		}

		if (excluded) {
			json.addProperty("excluded", true);
		}

		if (alwaysWrite) {
			json.addProperty("always_write", true);
		}

		return json;
	}
}
