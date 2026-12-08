package dev.uncandango.kubegroovy.testmod.web;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;


/// Isolate client classes here; TestControlWeb checks the runtime side before accessing this snapshot.
public class TestClientStatus {
	public static JsonObject snapshot() {
		var json = new JsonObject();
		try {
			var mc = Minecraft.getInstance();
			if (mc == null) {
				json.addProperty("hasClient", false);
				return json;
			}
			json.addProperty("hasClient", true);
			json.addProperty("hasLevel", mc.level != null);
			json.addProperty("hasPlayer", mc.player != null);
			if (mc.level != null) {
				try {
					json.addProperty("level", mc.level.dimension().identifier().toString());
				} catch (Throwable ignored) {
				}
			}
			if (mc.player != null) {
				try {
					json.addProperty("player", mc.player.getName().getString());
				} catch (Throwable ignored) {
				}
			}
			try {
				json.addProperty("screen", mc.screen == null ? null : mc.screen.getClass().getSimpleName());
			} catch (Throwable ignored) {
			}
		} catch (Throwable ex) {
			json.addProperty("hasClient", false);
		}
		return json;
	}

	public static void stop() {
		try {
			var mc = Minecraft.getInstance();
			if (mc != null) {
				mc.stop();
			}
		} catch (Throwable ignored) {
		}
	}
}
