package dev.uncandango.kubegroovy.integration.gamestages;

import dev.uncandango.kubegroovy.stages.StageCreationEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = "gamestages")
public class GameStagesIntegration {
	@SubscribeEvent
	public static void override(StageCreationEvent event) {
	}

}