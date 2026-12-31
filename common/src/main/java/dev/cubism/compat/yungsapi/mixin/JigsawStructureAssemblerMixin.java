package dev.cubism.compat.yungsapi.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.yungnickyoung.minecraft.yungsapi.util.BoxOctree;
import com.yungnickyoung.minecraft.yungsapi.world.structure.jigsaw.PieceEntry;
import com.yungnickyoung.minecraft.yungsapi.world.structure.jigsaw.assembler.JigsawStructureAssembler;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.structure.WholeRooms;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** The placer of YUNG's API takes the same rule as the vanilla placer, see {@link dev.cubism.mixin.structure.JigsawPlacerMixin}. */
@Mixin(value = JigsawStructureAssembler.class, remap = false)
public abstract class JigsawStructureAssemblerMixin {
	@Shadow
	@Final
	private JigsawStructureAssembler.Settings settings;

	@Shadow
	@Final
	private List<PieceEntry> pieces;

	@WrapOperation(
		method = "chooseCandidateFromPool",
		at = @At(value = "INVOKE", target = "Lcom/yungnickyoung/minecraft/yungsapi/util/BoxOctree;boundaryContains(Lnet/minecraft/world/phys/AABB;)Z")
	)
	private boolean cubism$refuseSplitPiece(
		BoxOctree octree, AABB box, Operation<Boolean> original,
		@Local(name = "rotatedCandidateBoundingBox") BoundingBox template, @Local(name = "adjustedCandidateBoundingBox") BoundingBox placed,
		@Local(name = "chosenPoolElement") StructurePoolElement element
	) {
		ChunkGenerator generator = ((SettingsAccessor) this.settings).cubism$chunkGenerator();
		SeamLayout layout = SeamLayout.of(generator);
		if (layout != null && WholeRooms.refusesChild(layout, element, placed, template, this.pieces.getFirst().getPiece().getBoundingBox())) {
			return false;
		}
		return original.call(octree, box);
	}
}
