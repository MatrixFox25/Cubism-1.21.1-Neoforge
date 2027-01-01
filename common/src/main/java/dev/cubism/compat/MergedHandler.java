package dev.cubism.compat;

import org.spongepowered.asm.mixin.injection.selectors.ElementNode;
import org.spongepowered.asm.mixin.injection.selectors.ISelectorContext;
import org.spongepowered.asm.mixin.injection.selectors.ITargetSelector;
import org.spongepowered.asm.mixin.injection.selectors.ITargetSelectorDynamic;
import org.spongepowered.asm.mixin.injection.selectors.MatchResult;

/**
 * Selects a method that a mixin of another mod brings into the target: {@code method = "@cubism:handler(name)"}. Some
 * add-ons put a changed copy of a whole method of Create into an injector, and that copy has to learn about the edges too.
 * Mixin puts an id before the name of an injector, so the plain name does not find it, and patterns leave out what is merged.
 */
@ITargetSelectorDynamic.SelectorId(namespace = "cubism", value = "handler")
public final class MergedHandler implements ITargetSelectorDynamic {
	private final String name;

	private MergedHandler(String name) {
		this.name = name;
	}

	/** Mixin looks for this method by its name. */
	public static MergedHandler parse(String name, ISelectorContext context) {
		return new MergedHandler(name.trim());
	}

	@Override
	public ITargetSelector next() {
		return null;
	}

	@Override
	public ITargetSelector configure(Configure request, String... args) {
		return this;
	}

	@Override
	public ITargetSelector validate() {
		return this;
	}

	@Override
	public ITargetSelector attach(ISelectorContext context) {
		return this;
	}

	@Override
	public int getMinMatchCount() {
		return 0;
	}

	/** More than one would leave out what is merged here as well. */
	@Override
	public int getMaxMatchCount() {
		return 1;
	}

	@Override
	public <T> MatchResult match(ElementNode<T> node) {
		return node != null && node.getName() != null && (node.getName().equals(this.name) || node.getName().endsWith("$" + this.name)) ? MatchResult.EXACT_MATCH : MatchResult.NONE;
	}

	@Override
	public String toString() {
		return "@cubism:handler(" + this.name + ")";
	}
}
