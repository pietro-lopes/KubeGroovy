package dev.uncandango.kubegroovy.recipe;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import dev.uncandango.kubegroovy.recipe.schema.RecipeFactoryRegistry;
import dev.uncandango.kubegroovy.recipe.schema.RecipeOptional;
import dev.uncandango.kubegroovy.recipe.schema.RecipeSchemaData;
import dev.uncandango.kubegroovy.recipe.schema.function.RecipeSchemaFunction;
import dev.uncandango.kubegroovy.recipe.schema.postprocessing.KeyPatternCleanupPostProcessor;
import dev.uncandango.kubegroovy.recipe.schema.postprocessing.RecipePostProcessor;
import dev.uncandango.kubegroovy.server.ServerScriptManager;
import dev.uncandango.kubegroovy.util.Cast;
import dev.uncandango.kubegroovy.util.RegistryAccessContainer;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.Util;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullUnmarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;


/// Recipe-schema data generation requires KubeGroovy in the run's existing-mod list.
@ApiStatus.Experimental
public abstract class RecipeSchemaProvider implements DataProvider {

	private final CompletableFuture<HolderLookup.Provider> lookupProvider;
	private final String name;
	private final RegistryAccessContainer registryAccessContainer;
	private final PackOutput.PathProvider path;
	private final ImmutableMap.Builder<Identifier, RecipeSchemaData> map;
	private final ServerScriptManager scriptManager;
	private final Codec<RecipeSchemaData> codec;

	public RecipeSchemaProvider(String name, GatherDataEvent event) {
		this(name, event, RegistryAccessContainer.BUILTIN);
	}

	public RecipeSchemaProvider(String name, GatherDataEvent event, RegistryAccessContainer registryAccessContainer) {
		this.lookupProvider = event.getLookupProvider();
		this.name = name;
		this.registryAccessContainer = registryAccessContainer;
		path = event.getGenerator().getPackOutput().createPathProvider(PackOutput.Target.DATA_PACK, "kubegroovy/recipe_schema");
		map = ImmutableMap.builder();
		scriptManager = ServerScriptManager.createForDataGen();
		scriptManager.recipeSchemaStorage.fireEvents(registryAccessContainer, event.getResourceManager(PackType.SERVER_DATA));
		codec = RecipeSchemaData.CODEC;
	}

	public final RegistryAccessContainer registryAccessContainer() {
		return registryAccessContainer;
	}

	public final ServerScriptManager serverScriptManager() {
		return scriptManager;
	}

	public abstract void add(HolderLookup.Provider lookup);

	public void add(Identifier id, RecipeSchemaData schema) {
		map.put(id, schema);
	}

	public void add(Identifier id, Consumer<SchemaDataBuilder> builder) {
		add(id, Util.make(new SchemaDataBuilder(), builder).build());
	}

	public void onlyKeys(Identifier id, RecipeKey<?>... keys) {
		add(id, b -> b.keys(keys));
	}

	public RecipeSchemaData.RecipeKeyData keyData(RecipeKey<?> key) {
		if (key.functionNames == null) {
			key.noFunctions();
		}
		return new RecipeSchemaData.RecipeKeyData(
			key.name,
			key.role,
			key.component,
			Optional.ofNullable(key.optional)
				.map(RecipeOptional::getInformativeValue)
				.map(value -> key.codec.encodeStart(
					registryAccessContainer.json(),
					Cast.to(value)
				).getOrThrow()),
			key.optional == RecipeOptional.DEFAULT,
			new ArrayList<>(key.names),
			key.excluded,
			key.functionNames,
			key.alwaysWrite
		);
	}

	@Override
	public CompletableFuture<?> run(CachedOutput output) {
		return lookupProvider.thenCompose(p -> {
			add(p);
			return CompletableFuture.allOf(
				map.buildOrThrow().entrySet().stream()
					.map(e -> DataProvider.saveStable(output, p, codec, e.getValue(), path.json(e.getKey())))
					.toArray(CompletableFuture[]::new)
			);
		});
	}

	@Override
	public String getName() {
		return name;
	}

	@NullUnmarked
	public class SchemaDataBuilder {
		private Identifier parent, overrideType, recipeFactory;
		private List<RecipeSchemaData.RecipeKeyData> keys;
		private List<RecipeSchemaData.ConstructorData> constructors;
		private Map<String, RecipeSchemaFunction> functions;
		private final Map<String, JsonElement> overrideKeys = new HashMap<>();
		boolean hidden = false;
		private final List<String> mappings = new ArrayList<>();
		private List<String> unique;
		private List<RecipePostProcessor> postProcessors;
		private RecipeSchemaData.MergeData mergeData = RecipeSchemaData.MergeData.DEFAULT;

		
		/// Sets the parent recipe type, which acts as a fallback/proxy for recipe methods. See vanilla's smoking &
		/// blasting recipe types for examples.
		public SchemaDataBuilder parent(Identifier parent) {
			this.parent = parent;
			return this;
		}

		public SchemaDataBuilder overrideType(Identifier type) {
			overrideType = type;
			return this;
		}

		public SchemaDataBuilder recipeFactory(Identifier factory) {
			recipeFactory = factory;
			return this;
		}

		public SchemaDataBuilder keys(RecipeKey<?>... keys) {
			return keys(List.of(keys));
		}

		public SchemaDataBuilder keys(List<RecipeKey<?>> keys) {
			return keyDatas(keys.stream().map(RecipeSchemaProvider.this::keyData).toList());
		}

		public SchemaDataBuilder keyDatas(RecipeSchemaData.RecipeKeyData... keys) {
			return keyDatas(List.of(keys));
		}

		public SchemaDataBuilder keyDatas(List<RecipeSchemaData.RecipeKeyData> keys) {
			if (this.keys == null) {
				this.keys = new ArrayList<>(keys);
			} else {
				this.keys.addAll(keys);
			}
			return this;
		}

		public SchemaDataBuilder constructors(RecipeSchemaData.ConstructorData... constructors) {
			return constructors(List.of(constructors));
		}

		public SchemaDataBuilder constructors(List<RecipeSchemaData.ConstructorData> constructors) {
			if (this.constructors == null) {
				this.constructors = new ArrayList<>(constructors);
			} else {
				this.constructors.addAll(constructors);
			}
			return this;
		}

		public SchemaDataBuilder function(String name, RecipeSchemaFunction function) {
			return functions(Map.of(name, function));
		}

		public SchemaDataBuilder functions(Map<String, RecipeSchemaFunction> functions) {
			if (this.functions == null) {
				this.functions = new HashMap<>(functions);
			} else {
				this.functions.putAll(functions);
			}
			return this;
		}

		public <T> SchemaDataBuilder overrideKey(RecipeKey<T> key, @Nullable T optionalValue) {
			var encoded = optionalValue != null
				? key.codec.encodeStart(registryAccessContainer.json(), optionalValue).getOrThrow()
				: null;
			this.overrideKeys.put(key.name, encoded);
			return this;
		}

		public SchemaDataBuilder hidden() {
			return hidden(true);
		}

		
		/// The hidden flag is serialized for schema metadata; verify whether consumers enforce it.
		public SchemaDataBuilder hidden(boolean hidden) {
			this.hidden = hidden;
			return this;
		}

		public SchemaDataBuilder mappings(String... mappings) {
			return mappings(List.of(mappings));
		}

		public SchemaDataBuilder mappings(List<String> mappings) {
			this.mappings.addAll(mappings);
			return this;
		}

		public SchemaDataBuilder keysForUniqueId(String... keys) {
			return keysForUniqueId(List.of(keys));
		}

		public SchemaDataBuilder keysForUniqueId(List<String> keys) {
			if (unique == null) {
				unique = new ArrayList<>(keys);
			} else {
				unique.addAll(keys);
			}
			return this;
		}

		public SchemaDataBuilder postProcessors(RecipePostProcessor... processors) {
			return postProcessors(List.of(processors));
		}

		public SchemaDataBuilder postProcessors(List<RecipePostProcessor> processors) {
			if (postProcessors == null) {
				postProcessors = new ArrayList<>(processors);
			} else {
				postProcessors.addAll(processors);
			}
			return this;
		}

		
		/// If values from [`parent schemas`][#parent(Identifier)] should be merged when baking the recipe schema
		public SchemaDataBuilder mergeData(boolean keys, boolean constructors, boolean unique, boolean postProcessors) {
			mergeData = new RecipeSchemaData.MergeData(keys, constructors, unique, postProcessors);
			return this;
		}

		RecipeSchemaData build() {
			return new RecipeSchemaData(
				parent,
				overrideType,
				recipeFactory,
				keys,
				constructors,
				functions,
				overrideKeys,
				hidden,
				mappings,
				unique,
				postProcessors,
				mergeData
			);
		}
	}
}
