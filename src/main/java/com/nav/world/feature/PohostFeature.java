package com.nav.world.feature;

import com.mojang.serialization.Codec;
import com.nav.NavBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Погост: площадка 7x7 из булыжника/замшелого булыжника, 4-6 надгробий
 * (столбики из CHISELED_STONE_BRICKS), nav:shrine в центре, nav_torch по углам.
 */
public class PohostFeature extends Feature<DefaultFeatureConfig> {
    public PohostFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = findAnchor(world, context.getOrigin());
        if (origin == null) {
            return false;
        }
        Random random = context.getRandom();

        BlockPos.Mutable pos = origin.mutableCopy();

        // Площадка 7x7: булыжник и замшелый булыжник на уровне земли (origin.y - 1).
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean mossy = random.nextInt(3) > 0; // ~2/3 замшелого
                pos.set(origin.getX() + dx, origin.getY() - 1, origin.getZ() + dz);
                world.setBlockState(pos, (mossy ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).getDefaultState(), Block.NOTIFY_LISTENERS);
                // Убираем траву и прочие растения на площадке.
                pos.set(origin.getX() + dx, origin.getY(), origin.getZ() + dz);
                if (!world.getBlockState(pos).isAir()) {
                    world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
        }

        // Shrine в центре.
        world.setBlockState(origin, NavBlocks.SHRINE.getDefaultState(), Block.NOTIFY_LISTENERS);

        // Факелы по четырём углам площадки.
        for (int[] corner : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            pos.set(origin.getX() + corner[0], origin.getY(), origin.getZ() + corner[1]);
            world.setBlockState(pos, NavBlocks.NAV_TORCH.getDefaultState(), Block.NOTIFY_LISTENERS);
        }

        // 4-6 надгробий: столбики 1-2 CHISELED_STONE_BRICKS на кольце площадки.
        int graves = 4 + random.nextInt(3); // 4-6
        int[][] ring = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}, {0, -2}, {-2, 0}, {2, 0}, {0, 2}};
        // Перемешиваем, чтобы раскладка надгробий не повторялась из генерации в генерацию.
        for (int i = ring.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int[] tmp = ring[i];
            ring[i] = ring[j];
            ring[j] = tmp;
        }
        for (int i = 0; i < graves; i++) {
            int[] offset = ring[i];
            int height = 1 + random.nextInt(2); // 1-2 блока
            for (int dy = 0; dy < height; dy++) {
                pos.set(origin.getX() + offset[0], origin.getY() + dy, origin.getZ() + offset[1]);
                world.setBlockState(pos, Blocks.CHISELED_STONE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }

        return true;
    }

    /**
     * Детерминированный поиск допустимого якоря: сначала проверяет исходную точку,
     * затем перебирает колонки текущего чанка в порядке возрастания расстояния.
     * Не использует random, чтобы не менять последовательность генерации погоста.
     */
    private static BlockPos findAnchor(StructureWorldAccess world, BlockPos original) {
        if (isValidAnchor(world, original)) {
            return original;
        }
        ChunkPos chunkPos = new ChunkPos(original.getX() >> 4, original.getZ() >> 4);
        int minX = chunkPos.getStartX();
        int maxX = chunkPos.getEndX();
        int minZ = chunkPos.getStartZ();
        int maxZ = chunkPos.getEndZ();
        List<BlockPos> candidates = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                candidates.add(new BlockPos(x, original.getY(), z));
            }
        }
        candidates.sort((a, b) -> {
            long da = squaredDistance(a, original);
            long db = squaredDistance(b, original);
            if (da != db) {
                return Long.compare(da, db);
            }
            int ax = Integer.compare(a.getX(), b.getX());
            if (ax != 0) {
                return ax;
            }
            return Integer.compare(a.getZ(), b.getZ());
        });
        for (BlockPos candidate : candidates) {
            BlockPos anchor = anchorAt(world, candidate.getX(), candidate.getZ(), original.getY());
            if (anchor != null) {
                return anchor;
            }
        }
        return null;
    }

    private static long squaredDistance(BlockPos a, BlockPos b) {
        long dx = a.getX() - b.getX();
        long dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    private static boolean isValidAnchor(StructureWorldAccess world, BlockPos anchor) {
        BlockPos groundPos = anchor.down();
        BlockState ground = world.getBlockState(groundPos);
        if (!(ground.isOf(Blocks.GRASS_BLOCK) || ground.isOf(Blocks.DIRT))) {
            return false;
        }
        if (!world.getFluidState(groundPos).isEmpty() || !world.getFluidState(anchor).isEmpty()) {
            return false;
        }
        BlockState at = world.getBlockState(anchor);
        if (at.isIn(BlockTags.LEAVES) || at.isIn(BlockTags.LOGS)) {
            return false;
        }
        return at.isAir() || at.isReplaceable();
    }

    private static BlockPos anchorAt(StructureWorldAccess world, int x, int z, int surfaceY) {
        int terrainY = scanGround(world, x, z, surfaceY);
        if (terrainY < 0) {
            return null;
        }
        BlockPos terrainPos = new BlockPos(x, terrainY, z);
        BlockState terrain = world.getBlockState(terrainPos);
        if (!(terrain.isOf(Blocks.GRASS_BLOCK) || terrain.isOf(Blocks.DIRT))) {
            return null;
        }
        if (!world.getFluidState(terrainPos).isEmpty()) {
            return null;
        }
        BlockPos anchorPos = terrainPos.up();
        if (!world.getFluidState(anchorPos).isEmpty()) {
            return null;
        }
        BlockState at = world.getBlockState(anchorPos);
        if (at.isIn(BlockTags.LEAVES) || at.isIn(BlockTags.LOGS)) {
            return null;
        }
        if (!at.isAir() && !at.isReplaceable()) {
            return null;
        }
        return anchorPos;
    }

    /** Первая твёрдая поверхность сверху (растения/снег/листва/брёвна/вода пропускаются); -1 если вода/не найдено. */
    private static int scanGround(StructureWorldAccess world, int x, int z, int surfaceY) {
        BlockPos.Mutable m = new BlockPos.Mutable(x, surfaceY + 24, z);
        int bottom = world.getBottomY() + 1;
        for (int y = surfaceY + 24; y >= bottom; y--) {
            m.setY(y);
            BlockState s = world.getBlockState(m);
            if (s.isAir() || s.isReplaceable()) {
                continue;
            }
            if (s.isIn(BlockTags.LEAVES) || s.isIn(BlockTags.LOGS)) {
                continue;
            }
            if (!s.getFluidState().isEmpty()) {
                return -1;
            }
            return y;
        }
        return -1;
    }
}
