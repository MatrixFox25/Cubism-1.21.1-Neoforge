package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BeltBlockEntity.class)
public abstract class BeltBlockEntityMixin implements EdgeBelt.Holder {
	@Shadow
	public int beltLength;

	@Unique
	private EdgeBelt.@Nullable Path cubism$path;
	@Unique
	private int cubism$walked;
	@Unique
	private @Nullable BlockState cubism$from;

	@Override
	public EdgeBelt.@Nullable Path cubism$path() {
		BlockState state = ((BlockEntity) (Object) this).getBlockState();
		if (this.cubism$walked != this.beltLength || this.cubism$from != state) {
			this.cubism$walked = this.beltLength;
			this.cubism$from = state;
			this.cubism$path = EdgeBelt.walk((BeltBlockEntity) (Object) this);
		}
		return this.cubism$path;
	}

	/** How far to the side an item starts is in the frame of the controller, which draws it. */
	@ModifyArg(method = "tryInsertingFromSide", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/transport/BeltInventory;addItem(Lcom/simibubi/create/content/kinetics/belt/transport/TransportedItemStack;)V"))
	private TransportedItemStack cubism$sideOfController(TransportedItemStack stack, @Local(argsOnly = true) Direction side) {
		BeltBlockEntity belt = (BeltBlockEntity) (Object) this;
		if (stack.sideOffset != 0.0F && AcrossEdges.motion(belt.getLevel(), belt.getBlockPos(), belt.getController()) != null) {
			Direction there = AcrossEdges.turn(belt.getLevel(), belt.getBlockPos(), belt.getController(), side);
			int way = there.getAxisDirection().getStep();
			stack.sideOffset = Math.abs(stack.sideOffset) * (there.getAxis() == Direction.Axis.X ? -way : way);
			stack.prevSideOffset = stack.sideOffset;
		}
		return stack;
	}
}
