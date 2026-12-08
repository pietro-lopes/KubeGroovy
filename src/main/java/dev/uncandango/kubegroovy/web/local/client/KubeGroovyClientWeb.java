package dev.uncandango.kubegroovy.web.local.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.latvian.apps.tinyserver.http.response.HTTPResponse;
import dev.latvian.apps.tinyserver.http.response.HTTPStatus;
import dev.uncandango.kubegroovy.KubeGroovy;
import dev.uncandango.kubegroovy.plugin.KubeGroovyPlugin;
import dev.uncandango.kubegroovy.plugin.KubeGroovyPlugins;
import dev.uncandango.kubegroovy.script.ScriptType;
import dev.uncandango.kubegroovy.util.CachedComponentObject;
import dev.uncandango.kubegroovy.util.Lazy;
import dev.uncandango.kubegroovy.util.NameProvider;
import dev.uncandango.kubegroovy.web.JsonContent;
import dev.uncandango.kubegroovy.web.KGYHTTPRequest;
import dev.uncandango.kubegroovy.web.LocalWebServerAPIRegistry;
import dev.uncandango.kubegroovy.web.LocalWebServerRegistry;
import dev.uncandango.kubegroovy.web.local.KubeGroovyWeb;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class KubeGroovyClientWeb {
	private static final Lazy<CreativeModeTab> SEARCH_TAB = Lazy.of(() -> BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.SEARCH));

	private static final Lazy<Map<Item, NameProvider<ItemStack>>> ITEM_NAME_PROVIDERS = Lazy.identityMap(map -> KubeGroovyPlugins.forEachPlugin(map::put, KubeGroovyPlugin::registerItemNameProviders));

	public static Map<UUID, CachedComponentObject<Item, ItemStack>> createItemSearch(boolean useSearchTab) {
		var map = new LinkedHashMap<UUID, CachedComponentObject<Item, ItemStack>>();

		if (useSearchTab) {
			for (var stack : SEARCH_TAB.get().getSearchTabDisplayItems()) {
				var obj = CachedComponentObject.ofItemStack(stack, false);
				map.put(obj.cacheKey(), obj);
			}
		} else {
			for (var item : BuiltInRegistries.ITEM) {
				if (item != Items.AIR) {
					var obj = CachedComponentObject.ofItemStack(item.getDefaultInstance(), false);
					map.put(obj.cacheKey(), obj);
				}
			}
		}

		return map;
	}

	public static Map<CachedComponentObject<Item, ItemStack>, UUID> createReverseItemSearch(Map<UUID, CachedComponentObject<Item, ItemStack>> original) {
		var map = new HashMap<CachedComponentObject<Item, ItemStack>, UUID>();
		original.forEach((uuid, obj) -> map.put(obj, uuid));
		return map;
	}

	public static void registerAPIs(LocalWebServerAPIRegistry registry) {
		registry.register(KubeGroovy.id("translate"), 1);
		registry.register(KubeGroovy.id("translate"), 1);
		registry.register(KubeGroovy.id("translate"), 1);
		registry.register(KubeGroovy.id("translate"), 1);
		registry.register(KubeGroovy.id("translate"), 1);
		registry.register(KubeGroovy.id("translate"), 1);
	}

	public static void register(LocalWebServerRegistry registry) {
	}

	public static void registerWithAuth(LocalWebServerRegistry registry) {
		KubeGroovyWeb.addScriptTypeEndpoints(registry, ScriptType.CLIENT, KubeGroovyClientWeb::reloadClientScripts);
	}

	private static void reloadClientScripts() {
		KubeGroovy.getClientScriptManager().reload();
	}


	private static HTTPResponse getTranslate(KGYHTTPRequest req) {
		return HTTPResponse.ok().text(I18n.get(req.variable("key").asString()));
	}

	private static HTTPResponse getComponentString(KGYHTTPRequest req) {
		return HTTPResponse.ok().text(ComponentSerialization.CODEC.decode(req.registries().java(), req.variable("json")).getOrThrow().getFirst().getString());
	}


	private static HTTPResponse getSearchBlocks(KGYHTTPRequest req) {
		var includeTags = req.query("tags").asBoolean(false);

		return HTTPResponse.ok().content(JsonContent.array(json -> {
			for (var block : BuiltInRegistries.BLOCK) {
				var o = new JsonObject();
				o.addProperty("id", block.kgy$getId());
				o.addProperty("name", Component.translatable(block.getDescriptionId()).getString());

				if (includeTags) {
					var tags = new JsonArray();

					for (var t : block.builtInRegistryHolder().tags().toList()) {
						tags.add(t.location().toString());
					}

					if (!tags.isEmpty()) {
						o.add("tags", tags);
					}
				}

				json.add(o);
			}
		}));
	}

	private static HTTPResponse getSearchFluids(KGYHTTPRequest req) {
		var includeTags = req.query("tags").asBoolean(false);

		return HTTPResponse.ok().content(JsonContent.array(json -> {
			for (var fluid : BuiltInRegistries.FLUID) {
				var o = new JsonObject();
				o.addProperty("id", fluid.kgy$getId());
				o.addProperty("name", fluid.getFluidType().getDescription().getString());

				if (includeTags) {
					var tags = new JsonArray();

					for (var t : fluid.builtInRegistryHolder().tags().toList()) {
						tags.add(t.location().toString());
					}

					if (!tags.isEmpty()) {
						o.add("tags", tags);
					}
				}

				json.add(o);
			}
		}));
	}

	private static HTTPResponse getAssetList(KGYHTTPRequest req) {
		var prefix = req.variable("prefix").asString();

		if (prefix.isEmpty()) {
			return HTTPStatus.BAD_REQUEST;
		}

		return HTTPResponse.ok().content(JsonContent.object(json -> {
			for (var id : Minecraft.getInstance().getResourceManager().listResources(prefix, id -> true).keySet()) {
				var arr = (JsonArray) json.get(id.getNamespace());

				if (arr == null) {
					arr = new JsonArray();
					json.add(id.getNamespace(), arr);
				}

				arr.add(id.getPath().substring(prefix.length() + 1));
			}
		}));
	}

	private static HTTPResponse getAssetContent(KGYHTTPRequest req) throws Exception {
		var id = req.id();
		var asset = Minecraft.getInstance().getResourceManager().getResource(id);

		if (asset.isEmpty()) {
			return HTTPStatus.NOT_FOUND;
		}

		try (var in = asset.get().open()) {
			if (id.getPath().endsWith(".png")) {
				return HTTPResponse.ok().content(in.readAllBytes(), "image/png");
			} else if (id.getPath().endsWith(".json") || id.getPath().endsWith(".mcmeta")) {
				return HTTPResponse.ok().content(in.readAllBytes(), "application/json; charset=utf-8");
			} else if (id.getPath().endsWith(".ogg")) {
				return HTTPResponse.ok().content(in.readAllBytes(), "audio/ogg");
			} else {
				return HTTPResponse.ok().content(in.readAllBytes(), "text/plain");
			}
		}
	}
}
