package com.nav.world.feature;

import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * «Ребра Левиафана» — гигантский полузакопанный рёберный каркас: позвоночник
 * из позвонков (костяные столбы 12–30 блоков), дуги рёбер радиусом 13–26 и
 * «черепной» узел на головном конце. Длина 60–100 блоков, размах рёбер до 52.
 *
 * Кросс-чанковая детерминированность: лендмарк не ВМЕЩАЕТСЯ в чанк, поэтому
 * якорь выбирается детерминированно из региона 45×45 чанков (хеш от seed и
 * координат региона), а каждый чанк, попавший в габариты, рисует свою колонку
 * по абсолютным координатам — без записи в чужие чанки. Плотность ровно
 * 1 структура на 2025 чанков (~1/2000).
 */
public class LeviathanRibsFeature extends Feature<DefaultFeatureConfig> {
    private static final int REGION_CHUNKS = 45; // 45*45 = 2025 чанков на лендмарк
    /** Отступ якоря от границ региона: габарит структуры ≤ 3 чанка, 4 — с запасом. */
    private static final int ANCHOR_MARGIN = 4;
    private static final int VERTEBRA_SPACING = 7;
    private static final int MAX_RIB = 32;
    private static final int VERTEBRA_RADIUS = 2;
    private static final int HEAD_RADIUS = 3;

    public LeviathanRibsFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        long seed = world.getSeed();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        // В рантайме (отладочная /nav ribs) ChunkRegion не участвует: якорим по
        // месту игрока и рисуем весь каркас. При генерации мира слой — ChunkRegion.
        boolean debug = world instanceof ServerWorld;

        int rx;
        int rz;
        int anchorChunkX;
        int anchorChunkZ;
        if (debug) {
            rx = Math.floorDiv(chunkX, REGION_CHUNKS);
            rz = Math.floorDiv(chunkZ, REGION_CHUNKS);
            anchorChunkX = chunkX;
            anchorChunkZ = chunkZ;
        } else {
            rx = Math.floorDiv(chunkX, REGION_CHUNKS);
            rz = Math.floorDiv(chunkZ, REGION_CHUNKS);
            int span = REGION_CHUNKS - 2 * ANCHOR_MARGIN;
            anchorChunkX = rx * REGION_CHUNKS + ANCHOR_MARGIN + (int) Math.floorMod(hash(rx, rz, seed, 1), span);
            anchorChunkZ = rz * REGION_CHUNKS + ANCHOR_MARGIN + (int) Math.floorMod(hash(rx, rz, seed, 2), span);
        }

        boolean alongX = (hash(rx, rz, seed, 3) & 1L) == 0;
        int length = 60 + (int) Math.floorMod(hash(rx, rz, seed, 4), 41); // 60..100
        int ax = anchorChunkX * 16 + 8;
        int az = anchorChunkZ * 16 + 8;

        // Габариты в блоках и чанках.
        int minX, maxX, minZ, maxZ;
        if (alongX) {
            minX = ax - 4;
            maxX = ax + length + 4;
            minZ = az - MAX_RIB - 2;
            maxZ = az + MAX_RIB + 2;
        } else {
            minX = ax - MAX_RIB - 2;
            maxX = ax + MAX_RIB + 2;
            minZ = az - 4;
            maxZ = az + length + 4;
        }

        if (!debug) {
            if (chunkX < (minX >> 4) || chunkX > (maxX >> 4) || chunkZ < (minZ >> 4) || chunkZ > (maxZ >> 4)) {
                return false;
            }
            minX = chunkX << 4;
            maxX = minX + 15;
            minZ = chunkZ << 4;
            maxZ = minZ + 15;
        }

        int surfaceHint = origin.getY();
        boolean placed = false;
        for (int wx = minX; wx <= maxX; wx++) {
            for (int wz = minZ; wz <= maxZ; wz++) {
                placed |= drawColumn(world, wx, wz, ax, az, alongX, length, rx, rz, seed, surfaceHint);
            }
        }
        return placed;
    }

    private static boolean drawColumn(StructureWorldAccess world, int wx, int wz, int ax, int az,
                                      boolean alongX, int length, int rx, int rz, long seed, int surfaceHint) {
        int s = alongX ? wx - ax : wz - az;
        int p = alongX ? wz - az : wx - ax;
        if (s < -3 || s > length + 3) {
            return false;
        }

        // --- Позвоночник: позвонки каждые 7 блоков ---
        int i = Math.floorDiv(s, VERTEBRA_SPACING);
        int tV = i * VERTEBRA_SPACING + 3;
        int radius = i == 0 ? HEAD_RADIUS : VERTEBRA_RADIUS;
        if (i < 0) {
            return false; // до головы позвонков нет
        }
        if (tV <= length + 2 && Math.abs(s - tV) <= radius && Math.abs(p) <= radius) {
            int g = scanGround(world, wx, wz, surfaceHint);
            if (g < 0) {
                return false;
            }
            int hBase = 12 + (int) Math.floorMod(hash(rx, rz, seed, 100 + i), 16); // 12..27
            if (i == 0) {
                hBase += 5; // черепной узел выше
            }
            int h = hBase - (Math.abs(s - tV) + Math.abs(p));
            if (h < 2) {
                h = 2;
            }
            boolean core = Math.abs(s - tV) <= 1 && Math.abs(p) <= 1;
            BlockState state = core && Math.floorMod(hash(rx, rz, seed, 5000 + wx * 31 + wz), 3) == 0
                    ? Blocks.CALCITE.getDefaultState() // белый камень в сердцевине
                    : Blocks.BONE_BLOCK.getDefaultState();
            for (int y = g - 4; y <= g + h; y++) {
                setBone(world, wx, y, wz, state);
            }
            return true;
        }

        // --- Рёбра: дуги в плоскости s = i*7, радиус 13..26 ---
        if (s % VERTEBRA_SPACING == 0 && s > 0) {
            int ri = s / VERTEBRA_SPACING;
            if (ri < 1 || s > length) {
                return false;
            }
            if (Math.floorMod(hash(rx, rz, seed, 300 + ri), 4) == 0) {
                return false; // прореха в каркасе
            }
            int r = 13 + (int) Math.floorMod(hash(rx, rz, seed, 200 + ri), 20); // 13..32
            if (Math.abs(p) > r) {
                return false;
            }
            boolean broken = Math.floorMod(hash(rx, rz, seed, 400 + ri), 3) == 0;
            if (broken && p < 0) {
                return false; // обломанное ребро: только одна сторона
            }
            int g = scanGround(world, wx, wz, surfaceHint);
            if (g < 0) {
                return false;
            }
            int yOff = (int) Math.round(Math.sqrt((double) (r * r - p * p)));
            setBone(world, wx, g + yOff, wz, Blocks.BONE_BLOCK.getDefaultState());
            if (Math.abs(p) > r - 3) {
                // конец ребра врезан в землю
                setBone(world, wx, g + yOff - 1, wz, Blocks.BONE_BLOCK.getDefaultState());
            }
            return true;
        }
        return false;
    }

    private static void setBone(StructureWorldAccess world, int x, int y, int z, BlockState state) {
        BlockPos.Mutable m = new BlockPos.Mutable(x, y, z);
        if (world.getBlockState(m).isOf(Blocks.BEDROCK)) {
            return;
        }
        world.setBlockState(m, state, Block.NOTIFY_LISTENERS);
    }

    /** Первая твёрдая поверхность сверху; -1 если вода/не найдено. */
    private static int scanGround(StructureWorldAccess world, int x, int z, int surfaceY) {
        BlockPos.Mutable m = new BlockPos.Mutable(x, Math.min(world.getTopY() - 1, surfaceY + 32), z);
        int bottom = world.getBottomY() + 1;
        for (int y = m.getY(); y >= bottom; y--) {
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

    private static long hash(int rx, int rz, long seed, int salt) {
        long h = seed ^ (rx * 0x9E3779B97F4A7C15L) ^ (rz * 0xC2B2AE3D27D4EB4FL) ^ (salt * 0x165667B19E3779F9L);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }
}
