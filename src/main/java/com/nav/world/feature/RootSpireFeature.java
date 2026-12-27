package com.nav.world.feature;

import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * «Корневой шпиль» — чёрное древо-башня: витой ствол из тёмного дуба
 * высотой 22–33, у основания корни-лапы, врастающие в землю и торчащие
 * из неё, наверху 2–4 голых сука. Листвы нет — мёртвое дерево.
 * Помещается в чанк ±9 блоков (как курган), радиуса хватает на кросс-чанк.
 */
public class RootSpireFeature extends Feature<DefaultFeatureConfig> {
    public RootSpireFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();

        int baseX = origin.getX();
        int baseZ = origin.getZ();
        int g = scanGround(world, baseX, baseZ, origin.getY());
        if (g < 0) {
            return false;
        }
        // Только на земле/траве/мху — шпиль не растёт из камня и воды.
        BlockPos groundPos = new BlockPos(baseX, g, baseZ);
        BlockState ground = world.getBlockState(groundPos);
        if (!(ground.isOf(Blocks.GRASS_BLOCK) || ground.isOf(Blocks.DIRT)
                || ground.isOf(Blocks.PODZOL) || ground.isOf(Blocks.COARSE_DIRT)
                || ground.isOf(Blocks.ROOTED_DIRT))) {
            return false;
        }

        int height = 22 + random.nextInt(12); // 22..33
        BlockState log = Blocks.DARK_OAK_LOG.getDefaultState();

        // Центр ствола на каждой высоте — один источник правды для ствола, сучьев и маковки.
        int[] cxAt = new int[height];
        int[] czAt = new int[height];
        int wobbleX = 0;
        int wobbleZ = 0;
        for (int y = 0; y < height; y++) {
            if (y > 0 && y % 5 == 0) {
                wobbleX += random.nextInt(3) - 1;
                wobbleZ += random.nextInt(3) - 1;
                wobbleX = Math.max(-2, Math.min(2, wobbleX));
                wobbleZ = Math.max(-2, Math.min(2, wobbleZ));
            }
            cxAt[y] = baseX + (y * wobbleX) / 5;
            czAt[y] = baseZ + (y * wobbleZ) / 5;
        }

        // --- Витой ствол: 3×3 у основания (нижние 55%), 1×1 наверху ---
        for (int y = 0; y < height; y++) {
            int cx = cxAt[y];
            int cz = czAt[y];
            boolean thick = y < (int) (height * 0.55);
            if (thick) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        // углы 3×3 срезаем — ствол «гранёный»
                        if (Math.abs(dx) == 1 && Math.abs(dz) == 1 && ((y + dx + dz) & 1) == 0) {
                            continue;
                        }
                        place(world, cx + dx, g + 1 + y, cz + dz, log);
                    }
                }
            } else {
                place(world, cx, g + 1 + y, cz, log);
            }
        }

        // --- Корни-лапы: 8–12 корней, шагают наружу и вниз, часть торчит горбом ---
        int rootCount = 8 + random.nextInt(5);
        for (int r = 0; r < rootCount; r++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            int dx = (int) Math.round(Math.cos(angle));
            int dz = (int) Math.round(Math.sin(angle));
            if (dx == 0 && dz == 0) {
                dx = 1;
            }
            int rootLen = 4 + random.nextInt(4); // 4..7
            int x = baseX + dx * 2;
            int z = baseZ + dz * 2;
            boolean arch = random.nextBoolean(); // горб над землёй или сразу в грунт
            for (int step = 0; step < rootLen; step++) {
                x += dx;
                z += dz;
                if (step == 1 || step == 3) {
                    // боковое смещение — корень змеится
                    int side = random.nextBoolean() ? 1 : -1;
                    if (dx != 0) {
                        z += side;
                    } else {
                        x += side;
                    }
                }
                // arch: step0 = g+2 (горб), потом спуск по 1; иначе старт с g+1.
                int y = (arch ? g + 2 : g + 1) - Math.max(0, step - 1);
                place(world, x, y, z, log);
            }
        }

        // --- Голые суки на верхней трети ---
        int branchCount = 2 + random.nextInt(3); // 2..4
        for (int b = 0; b < branchCount; b++) {
            int by = (int) (height * (0.45 + random.nextDouble() * 0.45));
            double angle = random.nextDouble() * Math.PI * 2.0;
            int dx = (int) Math.round(Math.cos(angle));
            int dz = (int) Math.round(Math.sin(angle));
            if (dx == 0 && dz == 0) {
                dx = 1;
            }
            int cx = cxAt[by];
            int cz = czAt[by];
            int len = 2 + random.nextInt(3); // 2..4
            int x = cx;
            int z = cz;
            int y = g + 1 + by;
            for (int step = 0; step < len; step++) {
                x += dx;
                z += dz;
                if (step == len - 1 || random.nextBoolean()) {
                    y += 1; // сук загибается вверх
                }
                place(world, x, y, z, log);
            }
        }

        // --- Маковка: 2 блока вверх, один шире ---
        int topX = cxAt[height - 1];
        int topZ = czAt[height - 1];
        place(world, topX, g + 1 + height, topZ, log);
        if (random.nextBoolean()) {
            place(world, topX + 1, g + 1 + height, topZ, log);
        }

        return true;
    }

    private static void place(StructureWorldAccess world, int x, int y, int z, BlockState state) {
        if (y <= world.getBottomY() || y >= world.getTopY()) {
            return;
        }
        BlockPos.Mutable m = new BlockPos.Mutable(x, y, z);
        BlockState cur = world.getBlockState(m);
        if (cur.isOf(Blocks.BEDROCK)) {
            return;
        }
        world.setBlockState(m, state, Block.NOTIFY_LISTENERS);
    }

    /** Первая твёрдая поверхность сверху; -1 если вода/не найдено. */
    private static int scanGround(StructureWorldAccess world, int x, int z, int surfaceY) {
        BlockPos.Mutable m = new BlockPos.Mutable(x, Math.min(world.getTopY() - 1, surfaceY + 24), z);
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
}
