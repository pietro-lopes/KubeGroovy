package dev.uncandango.kubegroovy.recipe.component;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import dev.uncandango.kubegroovy.error.EmptyRecipeComponentException;
import dev.uncandango.kubegroovy.recipe.KubeRecipe;
import dev.uncandango.kubegroovy.recipe.RecipeKey;
import dev.uncandango.kubegroovy.recipe.RecipeScriptContext;
import dev.uncandango.kubegroovy.recipe.RecipesKubeEvent;
import dev.uncandango.kubegroovy.recipe.filter.RecipeMatchContext;
import dev.uncandango.kubegroovy.recipe.match.Replaceable;
import dev.uncandango.kubegroovy.recipe.match.ReplacementMatchInfo;
import dev.uncandango.kubegroovy.recipe.schema.RecipeSchema;
import dev.uncandango.kubegroovy.script.ConsoleGY;
import dev.uncandango.kubegroovy.util.IntBounds;
import dev.uncandango.kubegroovy.util.OpsContainer;
import dev.uncandango.kubegroovy.util.TinyMap;
import dev.uncandango.kubegroovy.script.type.TypeInfo;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;

import java.util.List;


/// Recipe components define conversion, serialization and replacement matching for typed recipe keys. Compose
/// standard components or provide custom implementations for additional recipe value types.
public interface RecipeComponent<T> {
	static CustomObjectRecipeComponent builder(List<CustomObjectRecipeComponent.Key> keys) {
		return new CustomObjectRecipeComponent(keys);
	}

	static CustomObjectRecipeComponent builder(CustomObjectRecipeComponent.Key... keys) {
		return new CustomObjectRecipeComponent(List.of(keys));
	}

	default RecipeKey<T> key(String name, ComponentRole role) {
		return new RecipeKey<>(this, name, role);
	}

	default RecipeKey<T> inputKey(String name) {
		return key(name, ComponentRole.INPUT);
	}

	default RecipeKey<T> outputKey(String name) {
		return key(name, ComponentRole.OUTPUT);
	}

	default RecipeKey<T> otherKey(String name) {
		return key(name, ComponentRole.OTHER);
	}

	ResourceKey<RecipeComponentType<?>> type();

	Codec<T> codec();

	
	/// Describe accepted script values with primitive, Java, container or union types for typing consumers.
	TypeInfo typeInfo();

	
	/// A priority match makes EitherRecipeComponent commit to this branch instead of trying its sibling.
	default boolean hasPriority(RecipeMatchContext cx, @Nullable Object from) {
		return false;
	}

	
	/// Convert script constructor and builder arguments to this component's value type; the default uses the
	/// registered type wrapper.
	default T wrap(RecipeScriptContext cx, @Nullable Object from) {
		return (T) cx.cx().gyToJava(from, typeInfo());
	}

	
	/// Serialize with the containing JSON object as context; nested components may receive a nested object rather
	/// than the recipe root.
	default void writeToJson(KubeRecipe recipe, RecipeComponentValue<T> cv, JsonObject json) {
		if (cv.key.names.size() >= 2) {
			for (var k : cv.key.names) {
				json.remove(k);
			}
		}

		try {
			var result = cv.key.codec.encodeStart(recipe.type.event.ops.json(), cv.value);

			switch (result) {
				case DataResult.Success<JsonElement> r -> json.add(cv.key.name, r.value());
				case DataResult.Error<JsonElement> r -> ConsoleGY.SERVER.error("Failed to encode " + cv.key.name + " for recipe " + recipe.id + " from value" + cv.value + ": " + r.message(), recipe.sourceLine, null, RecipesKubeEvent.POST_SKIP_ERROR);
			}
		} catch (Exception ex) {
			ConsoleGY.SERVER.error("Failed to encode " + cv.key.name + " for recipe " + recipe.id + " from value" + cv.value + ": " + ex, recipe.sourceLine, ex, RecipesKubeEvent.POST_SKIP_ERROR);
		}
	}

	
	/// Deserialize with the containing JSON object as context; nested components may receive a nested object rather
	/// than the recipe root.
	default void readFromJson(KubeRecipe recipe, RecipeComponentValue<T> cv, JsonObject json) {
		var v = json.get(cv.key.name);

		if (v != null) {
			cv.value = cv.key.codec.parse(recipe.type.event.ops.json(), v).getOrThrow();
		} else if (cv.key.names.size() >= 2) {
			for (var alt : cv.key.names) {
				v = json.get(alt);

				if (v != null) {
					cv.value = cv.key.codec.parse(recipe.type.event.ops.json(), v).getOrThrow();
					return;
				}
			}
		}
	}

	default boolean matches(RecipeMatchContext cx, T value, ReplacementMatchInfo match) {
		return false;
	}

	default T replace(RecipeScriptContext cx, T original, ReplacementMatchInfo match, Object with) {
		return original instanceof Replaceable r && matches(cx, original, match) ? this.wrap(cx, r.replaceThisWith(cx, with)) : original;
	}

	default boolean allowEmpty() {
		return false;
	}

	default void validate(RecipeValidationContext ctx, T value) {
		if (!allowEmpty() && isEmpty(value)) {
			throw new EmptyRecipeComponentException(this, value);
		}
	}

	default boolean isEmpty(T value) {
		return false;
	}

	default void buildUniqueId(UniqueIdBuilder builder, T value) {
		builder.append(value.toString());
	}

	default String toString(OpsContainer ops, T value) {
		return value.toString();
	}

	default ListRecipeComponent<T> asList() {
		return ListRecipeComponent.create(this, false, false);
	}

	default ListRecipeComponent<T> asListOrSelf() {
		return ListRecipeComponent.create(this, true, false);
	}

	default ListRecipeComponent<T> asConditionalList() {
		return ListRecipeComponent.create(this, false, true);
	}

	default ListRecipeComponent<T> asConditionalListOrSelf() {
		return ListRecipeComponent.create(this, true, true);
	}

	default RecipeComponent<T> orSelf() {
		return this;
	}

	default <K> RecipeComponent<TinyMap<K, T>> asMap(RecipeComponent<K> key) {
		return MapRecipeComponent.of(key, this, IntBounds.DEFAULT);
	}

	default RecipeComponent<TinyMap<Character, T>> asPatternKey() {
		return MapRecipeComponent.patternOf(this, IntBounds.DEFAULT);
	}

	default <O> EitherRecipeComponent<T, O> or(RecipeComponent<O> other) {
		return new EitherRecipeComponent<>(this, other);
	}

	default RecipeComponent<T> withCodec(Codec<T> codec) {
		return new RecipeComponentWithCodec<>(this, codec);
	}

	default List<?> spread(T value) {
		return List.of(value);
	}

	default boolean isIgnored() {
		return false;
	}
}
