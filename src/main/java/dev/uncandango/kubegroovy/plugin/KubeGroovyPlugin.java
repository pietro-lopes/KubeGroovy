package dev.uncandango.kubegroovy.plugin;

import com.google.gson.JsonElement;
import dev.uncandango.kubegroovy.client.LangKubeEvent;
import dev.uncandango.kubegroovy.client.icon.KubeIconTypeRegistry;
import dev.uncandango.kubegroovy.event.EventGroupRegistry;
import dev.uncandango.kubegroovy.event.EventGroups;
import dev.uncandango.kubegroovy.generator.KubeAssetGenerator;
import dev.uncandango.kubegroovy.generator.KubeDataGenerator;
import dev.uncandango.kubegroovy.plugin.builtin.event.ServerEvents;
import dev.uncandango.kubegroovy.recipe.KubeRecipe;
import dev.uncandango.kubegroovy.recipe.RecipesKubeEvent;
import dev.uncandango.kubegroovy.recipe.component.RecipeComponent;
import dev.uncandango.kubegroovy.recipe.component.RecipeComponentType;
import dev.uncandango.kubegroovy.recipe.component.RecipeComponentTypeRegistry;
import dev.uncandango.kubegroovy.recipe.ingredientaction.IngredientActionTypeRegistry;
import dev.uncandango.kubegroovy.recipe.schema.KubeRecipeFactory;
import dev.uncandango.kubegroovy.recipe.schema.RecipeFactoryRegistry;
import dev.uncandango.kubegroovy.recipe.schema.RecipeMappingRegistry;
import dev.uncandango.kubegroovy.recipe.schema.RecipeSchema;
import dev.uncandango.kubegroovy.recipe.schema.RecipeSchemaRegistry;
import dev.uncandango.kubegroovy.recipe.schema.function.CustomRecipeSchemaFunctionRegistry;
import dev.uncandango.kubegroovy.recipe.schema.function.RecipeSchemaFunctionRegistry;
import dev.uncandango.kubegroovy.recipe.schema.postprocessing.RecipePostProcessorTypeRegistry;
import dev.uncandango.kubegroovy.recipe.viewer.RecipeViewerEntryType;
import dev.uncandango.kubegroovy.registry.BuilderTypeRegistry;
import dev.uncandango.kubegroovy.registry.ServerRegistryRegistry;
import dev.uncandango.kubegroovy.script.BindingRegistry;
import dev.uncandango.kubegroovy.script.DataComponentTypeInfoRegistry;
import dev.uncandango.kubegroovy.script.RecordDefaultsRegistry;
import dev.uncandango.kubegroovy.script.ScriptManager;
import dev.uncandango.kubegroovy.script.ScriptType;
import dev.uncandango.kubegroovy.script.TypeDescriptionRegistry;
import dev.uncandango.kubegroovy.script.TypeWrapperRegistry;
import dev.uncandango.kubegroovy.server.DataExport;
import dev.uncandango.kubegroovy.util.AttachedData;
import dev.uncandango.kubegroovy.util.NameProvider;
import dev.uncandango.kubegroovy.web.LocalWebServer;
import dev.uncandango.kubegroovy.web.LocalWebServerAPIRegistry;
import dev.uncandango.kubegroovy.web.LocalWebServerRegistry;
import dev.uncandango.kubegroovy.script.bridge.Context;
import dev.uncandango.kubegroovy.script.type.TypeInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.Map;
import java.util.function.Consumer;


/// Extension interface for addon mods to integrate with KubeGroovy.
///
/// To add your own plugin, create a `kubegroovy.plugins.txt` file in your mod's `resources` root,
/// which will then be discovered and loaded by [KubeGroovyPlugins].
///
/// @apiNote All hooks in this class have empty default implementations; override only what you need.
public interface KubeGroovyPlugin {
	default void init() {
	}

	
	/// Called after startup scripts have been loaded, but before any registry stuff has taken place.
	default void initStartup() {
	}

	
	/// Called during `FMLLoadCompleteEvent`, after all mods have finished initializing.
	default void afterInit() {
	}

	default void registerBuilderTypes(BuilderTypeRegistry registry) {
	}

	default void registerServerRegistries(ServerRegistryRegistry registry) {
	}

	default void registerEvents(EventGroupRegistry registry) {
	}

	
	/// Register global class and member rules, once after plugin discovery.
	/// The policy is frozen before scripts load and reused across all script types and reloads.
	default void registerClasses(ClassFilter filter) {
	}

	default void registerBindings(BindingRegistry bindings) {
	}

	
	/// Register conversions from script values, such as an item identifier string, to the Java type expected by the
	/// API.
	default void registerTypeWrappers(TypeWrapperRegistry registry) {
	}

	default void registerRecordDefaults(RecordDefaultsRegistry registry) {
	}

	
	/// Register custom [TypeInfo] descriptors for Java types, which lets addon mods
	/// provide richer type reflection and autocompletion for those types in scripts.
	default void registerTypeDescriptions(TypeDescriptionRegistry registry) {
	}

	default void registerTypeSuggestions(TypeSuggestionRegistry registry) {
	}

	
	/// Register custom [KubeRecipeFactory] objects for your mod's recipe types.
	/// This is only necessary if you want to override [KubeRecipe] in your recipe schema.
	///
	/// @see KubeRecipeFactory
	/// @see KubeRecipe
	/// @see RecipeSchema
	default void registerRecipeFactories(RecipeFactoryRegistry registry) {
	}

	default void registerRecipeMappings(RecipeMappingRegistry registry) {
	}

	default void registerRecipeComponents(RecipeComponentTypeRegistry registry) {
	}

	default void registerRecipeSchemas(RecipeSchemaRegistry registry) {
	}

	default void registerRecipeSchemaFunctionTypes(RecipeSchemaFunctionRegistry registry) {
	}

	default void registerCustomRecipeSchemaFunctions(CustomRecipeSchemaFunctionRegistry registry) {
	}

	default void registerRecipePostProcessors(RecipePostProcessorTypeRegistry registry) {
	}

	default void registerIngredientActionTypes(IngredientActionTypeRegistry registry) {
	}

	default void registerRecipeViewerEntryTypes(Consumer<RecipeViewerEntryType> registry) {
	}

	default void registerDataComponentTypeDescriptions(DataComponentTypeInfoRegistry registry) {
	}

	default void registerLocalWebServerAPIs(LocalWebServerAPIRegistry registry) {
	}

	default void registerLocalWebServer(LocalWebServerRegistry registry) {
	}

	default void registerLocalWebServerWithAuth(LocalWebServerRegistry registry) {
	}

	default void localWebServerStarted(LocalWebServer server) {
	}

	default void registerItemNameProviders(NameProvider.Registry<Item, ItemStack> registry) {
	}

	default void registerIconTypes(KubeIconTypeRegistry registry) {
	}

	default void attachServerData(AttachedData<MinecraftServer> event) {
	}

	default void attachLevelData(AttachedData<Level> event) {
	}

	default void attachPlayerData(AttachedData<Player> event) {
	}

	default void generateData(KubeDataGenerator generator) {
	}

	default void generateAssets(KubeAssetGenerator generator) {
	}

	default void generateLang(LangKubeEvent event) {
	}

	default void exportServerData(DataExport export) {
	}

	
	/// Called just before KubeGroovy processes recipes; `recipeJsons` is the raw map of all recipe JSONs
	/// and may be mutated to inject, remove, or modify recipes before scripts run.
	default void beforeRecipeLoading(RecipesKubeEvent event, Map<Identifier, JsonElement> recipeJsons) {
	}

	
	/// Called at the start of each [ScriptManager#reload()] cycle, before scripts are evaluated.
	default void beforeScriptsLoaded(ScriptManager manager) {
	}

	
	/// Called at the end of each [ScriptManager#reload()] cycle, after scripts have been evaluated.
	default void afterScriptsLoaded(ScriptManager manager) {
	}

	default void breakpoint(Object[] args) {
		var cx = Context.getCurrent();
	}
}
