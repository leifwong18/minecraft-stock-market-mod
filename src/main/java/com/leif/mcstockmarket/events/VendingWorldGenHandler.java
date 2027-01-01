package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.block.CrVendingMachineBlock;
import com.leif.mcstockmarket.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.event.level.ChunkEvent;

import java.util.Map;

/**
 * Naturally spawns 1x2 standing CR Self-Service Vending Machines inside newly generated
 * vanilla Villages and Ruins (Desert Pyramids, Jungle Temples, Pillager Outposts, Shipwrecks,
 * Ruined Portals, Strongholds, Ancient Cities, Woodland Mansions) without invasive mixins (v1.8.0).
 */
public final class VendingWorldGenHandler {
    private VendingWorldGenHandler() {}

    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        ChunkAccess chunk = event.getChunk();
        if (!(chunk instanceof LevelChunk levelChunk)) return;

        Map<Structure, StructureStart> starts = levelChunk.getAllStarts();
        if (starts.isEmpty()) return;

        Registry<Structure> structReg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Map.Entry<Structure, StructureStart> entry : starts.entrySet()) {
            StructureStart start = entry.getValue();
            if (start == null || !start.isValid()) continue;
            ResourceLocation key = structReg.getKey(entry.getKey());
            if (key == null) continue;

            String path = key.getPath();
            double spawnChance = resolveStructureSpawnChance(path);
            if (spawnChance <= 0.0) continue;

            long seed = level.getSeed() ^ ((long) levelChunk.getPos().x * 341873128712L)
                    ^ ((long) levelChunk.getPos().z * 132897987541L) ^ path.hashCode();
            RandomSource rng = RandomSource.create(seed);
            if (rng.nextDouble() >= spawnChance) continue;

            BoundingBox box = start.getBoundingBox();
            int chunkMinX = levelChunk.getPos().getMinBlockX();
            int chunkMinZ = levelChunk.getPos().getMinBlockZ();
            int minX = Math.max(chunkMinX + 2, box.minX() + 1);
            int maxX = Math.min(chunkMinX + 13, box.maxX() - 1);
            int minZ = Math.max(chunkMinZ + 2, box.minZ() + 1);
            int maxZ = Math.min(chunkMinZ + 13, box.maxZ() - 1);
            if (minX > maxX || minZ > maxZ) continue;

            boolean underground = path.contains("ancient_city") || path.contains("stronghold") || path.contains("mineshaft");
            int boxMinY = Math.max(level.getMinBuildHeight() + 2, box.minY());
            int boxMaxY = Math.min(level.getMaxBuildHeight() - 3, box.maxY());

            // Schedule safe placement on the next server tick to avoid chunk-load re-entrancy
            level.getServer().execute(() -> {
                if (!level.isLoaded(new BlockPos(minX, Math.max(0, boxMinY), minZ))) return;
                tryPlaceStandingVending(level, minX, maxX, minZ, maxZ, boxMinY, boxMaxY, underground, rng);
            });
            break; // At most 1 vending machine per structure start chunk
        }
    }

    private static double resolveStructureSpawnChance(String path) {
        if (path.startsWith("village")) return 0.50;
        if (path.contains("desert_pyramid") || path.contains("jungle_pyramid")
                || path.contains("pillager_outpost") || path.contains("woodland_mansion")
                || path.contains("ancient_city")) {
            return 0.42;
        }
        if (path.contains("shipwreck") || path.contains("ruined_portal")
                || path.contains("stronghold") || path.contains("trial_chambers")) {
            return 0.30;
        }
        return 0.0;
    }

    private static void tryPlaceStandingVending(ServerLevel level, int minX, int maxX, int minZ, int maxZ,
                                                int minY, int maxY, boolean underground, RandomSource rng) {
        Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (int attempt = 0; attempt < 16; attempt++) {
            int x = minX + (maxX > minX ? rng.nextInt(maxX - minX + 1) : 0);
            int z = minZ + (maxZ > minZ ? rng.nextInt(maxZ - minZ + 1) : 0);

            int y;
            if (underground) {
                y = findAirAboveFloor(level, x, z, minY, maxY);
            } else {
                y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            }
            if (y <= level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 2) continue;

            BlockPos lowerPos = new BlockPos(x, y, z);
            BlockPos upperPos = lowerPos.above();
            BlockPos floorPos = lowerPos.below();

            BlockState floorState = level.getBlockState(floorPos);
            BlockState lowerState = level.getBlockState(lowerPos);
            BlockState upperState = level.getBlockState(upperPos);

            if (!floorState.isFaceSturdy(level, floorPos, Direction.UP)) continue;
            if (!floorState.getFluidState().isEmpty()) continue;
            if (!lowerState.canBeReplaced() || !lowerState.getFluidState().isEmpty()) continue;
            if (!upperState.canBeReplaced() || !upperState.getFluidState().isEmpty()) continue;

            Direction facing = pickOpenFacing(level, lowerPos, dirs, rng);
            BlockState base = ModBlocks.CR_VENDING_MACHINE.get().defaultBlockState()
                    .setValue(CrVendingMachineBlock.FACING, facing);
            level.setBlock(lowerPos, base.setValue(CrVendingMachineBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_ALL);
            level.setBlock(upperPos, base.setValue(CrVendingMachineBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
            return;
        }
    }

    private static int findAirAboveFloor(ServerLevel level, int x, int z, int minY, int maxY) {
        for (int y = minY + 1; y <= maxY - 2; y++) {
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)
                    && level.getBlockState(p).isAir()
                    && level.getBlockState(p.above()).isAir()) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static Direction pickOpenFacing(ServerLevel level, BlockPos pos, Direction[] dirs, RandomSource rng) {
        for (Direction d : dirs) {
            BlockPos front = pos.relative(d);
            if (level.getBlockState(front).isAir() && level.getBlockState(front.above()).isAir()) {
                return d;
            }
        }
        return dirs[rng.nextInt(dirs.length)];
    }
}
