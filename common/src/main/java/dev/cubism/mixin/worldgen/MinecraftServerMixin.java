package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.CubismMod;
import dev.cubism.debug.LoadTrace;
import dev.cubism.worldgen.CubePregen;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeSettings;
import dev.cubism.worldgen.PlanetMap;
import net.minecraft.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
	/**
	 * Vanilla searches up to 2048 blocks from the origin for land, which leads into other face regions and the space
	 * between wedges. Here the search stays near the center of the spawn face, away from the mountain rims of the
	 * edges. The fitness is the vanilla one.
	 */
	@WrapOperation(
		method = "setInitialSpawn",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Climate$Sampler;findSpawnPosition()Lnet/minecraft/core/BlockPos;")
	)
	private static BlockPos cubism$spawnOnFace(Climate.Sampler sampler, Operation<BlockPos> original, @Local(argsOnly = true) ServerLevel level) {
		SeamLayout layout = SeamLayout.of(level);
		return layout == null ? original.call(sampler) : cubism$searchFace(sampler, layout, level);
	}

	@Unique
	private static BlockPos cubism$searchFace(Climate.Sampler sampler, SeamLayout layout, ServerLevel level) {
		// Past Huge, the search stays near the face center: a Planetary face has a billion candidate columns.
		int limit = Math.min(layout.radius / 2, 1024);
		int offset = layout.offsetX(CubeSettings.of(level.getChunkSource().getGenerator()).spawnFaceIndex());
		BlockPos best = new BlockPos(offset, 0, 0);
		long bestFitness = Long.MAX_VALUE;
		for (int x = -limit; x <= limit; x += 16) {
			for (int z = -limit; z <= limit; z += 16) {
				Climate.TargetPoint at = sampler.sample(QuartPos.fromBlock(offset + x), 0, QuartPos.fromBlock(z));
				Climate.TargetPoint surface = new Climate.TargetPoint(
					at.temperature(), at.humidity(), at.continentalness(), at.erosion(), 0L, at.weirdness()
				);
				long fitness = Long.MAX_VALUE;
				for (Climate.ParameterPoint target : sampler.spawnTarget()) {
					fitness = Math.min(fitness, target.fitness(surface));
				}
				fitness = fitness * 2048L * 2048L + (long) x * x + (long) z * z;
				if (fitness < bestFitness) {
					bestFitness = fitness;
					best = new BlockPos(offset + x, 0, z);
				}
			}
		}
		return best;
	}

	@Unique
	private boolean cubism$newWorld;

	@Unique
	private long cubism$tickStart;

	@Inject(method = "loadLevel", at = @At("HEAD"))
	private void cubism$traceLoadLevel(CallbackInfo ci) {
		// A dedicated server has no client to start the trace.
		LoadTrace.beginIfIdle("server loads the level");
		LoadTrace.event("server: loadLevel start");
	}

	@Inject(method = "prepareLevels", at = @At("TAIL"))
	private void cubism$traceReady(CallbackInfo ci) {
		LoadTrace.event("server: initial chunks done, server ready");
	}

	@Inject(method = "tickServer", at = @At("HEAD"))
	private void cubism$traceTickStart(BooleanSupplier haveTime, CallbackInfo ci) {
		this.cubism$tickStart = Util.getNanos();
		LoadTrace.serverTickStart();
	}

	@Inject(method = "tickServer", at = @At("TAIL"))
	private void cubism$traceTickEnd(BooleanSupplier haveTime, CallbackInfo ci) {
		LoadTrace.serverTick(this.overworld(), Util.getNanos() - this.cubism$tickStart);
	}

	@Shadow
	private long nextTickTimeNanos;

	@Shadow
	public abstract ServerLevel overworld();

	@Shadow
	protected abstract void waitUntilNextTick();

	@Shadow
	public abstract boolean isRunning();

	/** Spawn is chosen only when the world is new. Pre-generation runs only then. */
	@Inject(method = "setInitialSpawn", at = @At("HEAD"))
	private static void cubism$markNewWorld(ServerLevel level, ServerLevelData data, boolean bonusChest, boolean debug, CallbackInfo ci) {
		((MinecraftServerMixin) (Object) level.getServer()).cubism$newWorld = true;
	}

	/** Like the vanilla wait for the initial chunks that follows it, the server thread runs chunk tasks between steps. */
	@Inject(method = "prepareLevels", at = @At("HEAD"))
	private void cubism$pregenerate(CallbackInfo ci) {
		ServerLevel level = this.overworld();
		SeamLayout layout = SeamLayout.of(level);
		if (layout == null || !this.cubism$newWorld) {
			return;
		}
		CubePregen pregen = CubePregen.start(
			level, layout, CubeSettings.of(level.getChunkSource().getGenerator()), new ChunkPos(level.getSharedSpawnPos()));
		if (pregen == null) {
			return;
		}
		// It takes a while too, and in the game it would take a core from the player.
		PlanetMap.of(level);
		CubePregen.Progress progress = CubePregen.track(level, layout, CubeSettings.of(level.getChunkSource().getGenerator()));
		progress.pregenTotal = pregen.total();
		CubismMod.LOGGER.info("Generating {} chunk columns of the cube before the first player joins", pregen.total());
		LoadTrace.event("server: pre-generation start, " + pregen.total() + " columns");
		long start = Util.getMillis();
		long lastLog = start;
		CubePregen.unsyncedWrites = true;
		try {
			while (!pregen.tick()) {
				if (!this.isRunning()) {
					return;
				}
				LoadTrace.serverSample(level, "pre-generation", pregen.describe());
				progress.pregenDone = pregen.ready();
				if (Util.getMillis() - lastLog > 5000L) {
					lastLog = Util.getMillis();
					CubismMod.LOGGER.info("Generated {} of {} chunk columns", pregen.ready(), pregen.total());
				}
				this.nextTickTimeNanos = Util.getNanos() + 10_000_000L;
				this.waitUntilNextTick();
			}
			level.getChunkSource().chunkMap.flushWorker();
		} finally {
			CubePregen.unsyncedWrites = false;
		}
		progress.pregenDone = pregen.total();
		progress.pregenFinished = true;
		LoadTrace.event("server: pre-generation done in " + (Util.getMillis() - start) + " ms");
		CubismMod.LOGGER.info("Generated {} chunk columns in {} s", pregen.total(), (Util.getMillis() - start) / 1000L);
	}

	@Inject(method = "stopServer", at = @At("TAIL"))
	private void cubism$forgetLevels(CallbackInfo ci) {
		SeamLayout.clearServerLevels();
		CubePregen.stopTracking();
		LoadTrace.end("server stopped");
	}
}
