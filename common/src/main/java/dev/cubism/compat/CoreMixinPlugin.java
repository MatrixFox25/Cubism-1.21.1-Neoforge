package dev.cubism.compat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import dev.cubism.platform.Platform;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Leaves out the core mixins whose target another mod replaces as a whole. They fail without the code of vanilla, and as
 * they are required, the game stops. The integration of that mod does their work in its version of the method.
 */
public final class CoreMixinPlugin implements IMixinConfigPlugin {
	private static final Map<String, String> REPLACED = Map.of(
		"dev.cubism.mixin.tracking.PlayerListMixin", "sable",
		"dev.cubism.neoforge.clientmixin.RenderSectionDistanceMixin", "sable"
	);

	@Override
	public void onLoad(String mixinPackage) {}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		String mod = REPLACED.get(mixinClassName);
		return mod == null || !Platform.INSTANCE.isModLoaded(mod);
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
