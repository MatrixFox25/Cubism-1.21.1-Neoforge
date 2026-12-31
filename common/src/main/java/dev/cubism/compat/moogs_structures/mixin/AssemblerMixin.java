package dev.cubism.compat.moogs_structures.mixin;

import com.finndog.moogs_structures.utils.BoxOctree;
import com.finndog.moogs_structures.world.structures.pieces.PieceLimitedJigsawManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.structure.WholeRooms;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** The placer of Moog's Structure Lib takes the same rule as the vanilla placer, see {@link dev.cubism.mixin.structure.JigsawPlacerMixin}. */
@Mixin(value = PieceLimitedJigsawManager.Assembler.class, remap = false)
public abstract class AssemblerMixin {
	@Shadow
	@Final
	private Structure.GenerationContext context;

	@Shadow
	@Final
	private List<? super PoolElementStructurePiece> structurePieces;

	@WrapOperation(
		method = "processList",
		at = @At(value = "INVOKE", target = "Lcom/finndog/moogs_structures/utils/BoxOctree;withinBoundsButNotIntersectingChildren(Lnet/minecraft/world/phys/AABB;)Z")
	)
	private boolean cubism$refuseSplitPiece(
		BoxOctree octree, AABB box, Operation<Boolean> original,
		@Local(name = "candidateBoundingBox") BoundingBox template, @Local(name = "adjustedCandidateBoundingBox") BoundingBox placed,
		@Local(name = "candidatePiece") StructurePoolElement element
	) {
		SeamLayout layout = SeamLayout.of(this.context.chunkGenerator());
		if (layout != null && WholeRooms.refusesChild(layout, element, placed, template, ((StructurePiece) this.structurePieces.getFirst()).getBoundingBox())) {
			return false;
		}
		return original.call(octree, box);
	}
}
