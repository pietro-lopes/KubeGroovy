package dev.uncandango.kubegroovy.generator;

import com.google.gson.JsonElement;
import dev.uncandango.kubegroovy.event.KubeEvent;
import dev.uncandango.kubegroovy.plugin.builtin.event.ClientEvents;
import dev.uncandango.kubegroovy.plugin.builtin.event.ServerEvents;
import dev.uncandango.kubegroovy.script.data.GeneratedData;
import dev.uncandango.kubegroovy.util.RegistryAccessContainer;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;


/// Generate server datapack or client resource-pack entries. Use json/text for ordinary resources and add for
/// prebuilt GeneratedData.
public interface KubeResourceGenerator extends KubeEvent {
	RegistryAccessContainer getRegistries();

	void add(GeneratedData data);

	@Nullable
	GeneratedData getGenerated(Identifier id);

	default void flush() {
	}

	default void text(Identifier id, String content) {
		add(new GeneratedData(id, () -> content.getBytes(StandardCharsets.UTF_8)));
	}

	default void json(Identifier id, JsonElement json) {
		add(GeneratedData.json(id, () -> json));
	}
}
