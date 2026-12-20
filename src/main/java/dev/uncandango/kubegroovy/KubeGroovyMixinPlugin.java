package dev.uncandango.kubegroovy;

import net.neoforged.fml.loading.FMLLoader;
import org.jspecify.annotations.NullUnmarked;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

@NullUnmarked
public class KubeGroovyMixinPlugin implements IMixinConfigPlugin {
	private static final String MIXIN_PACKAGE = "dev.uncandango.kubegroovy.core.mixin.";
	private static final Set<String> GAME_TEST_PACKET_MIXINS = Set.of(
		MIXIN_PACKAGE + "PacketDistributorMixin",
		MIXIN_PACKAGE + "ServerCommonPacketListenerImplMixin",
		MIXIN_PACKAGE + "mod.ArchitecturyNetworkManagerMixin"
	);

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		if (GAME_TEST_PACKET_MIXINS.contains(mixinClassName) && !DevProperties.areGameTestsEnabledAtStartup()) {
			return false;
		}
		if (targetClassName.replace('/', '.').equals("dev.architectury.networking.NetworkManager")) {
			return FMLLoader.getCurrent().getLoadingModList().getModFileById("architectury") != null;
		}
		if (targetClassName.contains("mezz/modnametooltip")) {
			return FMLLoader.getCurrent().getLoadingModList().getModFileById("modnametooltip") != null;
		}

		if (targetClassName.contains("me/shedaniel/rei")) {
			return FMLLoader.getCurrent().getLoadingModList().getModFileById("roughlyenoughitems") != null;
		}

		return true;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
