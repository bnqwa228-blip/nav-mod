package com.nav.world.feature;

import com.mojang.serialization.Codec;
import com.nav.Nav;
import com.nav.NavBlocks;
import com.nav.NavItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Курган v5: ГЛАДКИЙ сплошной холм без дыр.
 * domeH = round(H*(1-(d/R)^2)*(1+0.15*sin(3θ+s1)+0.10*sin(5θ+s2))) — только
 * радиально-угловая функция, никакого per-column random. Колонка заливается
 * сплошь от groundY-1 до top с самопроверкой на air. Валуны — 6-10 штук
 * по периметру основания. Камера 3x3x3 + коридор 1x2 режутся после заливки.
 * На вершине — стоячий камень/каирн со смещением.
 */
public class KurganFeature extends Feature<DefaultFeatureConfig> {

    public KurganFeature(Codec<DefaultFeatureConfig> codec) {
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

        int R = 10 + random.nextInt(5); // 10-14
        int H = 6 + random.nextInt(4);  // 6-9
        double s1 = random.nextDouble() * Math.PI * 2;
        double s2 = random.nextDouble() * Math.PI * 2;
        Direction entrance = Direction.Type.HORIZONTAL.random(random);
        int ex = entrance.getOffsetX();
        int ez = entrance.getOffsetZ();

        int c = R + 2;
        int size = 2 * c + 1;
        int[][] gy = new int[size][size];   // локальная поверхность (-1 = вода/не найдено)
        int[][] hm = new int[size][size];   // гладкая высота купола
        int[][] freeTop = new int[size][size]; // первый свободный Y

        // --- Карта высот: только гладкая радиально-угловая функция ---
        for (int dx = -c; dx <= c; dx++) {
            for (int dz = -c; dz <= c; dz++) {
                int g = scanGround(world, origin.getX() + dx, origin.getZ() + dz, origin.getY());
                gy[c + dx][c + dz] = g;
                if (g < 0) {
                    freeTop[c + dx][c + dz] = -1;
                    continue;
                }
                double d = Math.sqrt(dx * dx + dz * dz);
                double h = 0;
                if (d <= R) {
                    double theta = Math.atan2(dz, dx);
                    double n = 1 + 0.15 * Math.sin(3 * theta + s1) + 0.10 * Math.sin(5 * theta + s2);
                    double rTheta = R * n;
                    if (d <= rTheta) {
                        // Без per-column random: гладкая функция, минимум 1 — сплошной холм без дыр.
                        h = Math.max(1, Math.round(H * (1 - (d / rTheta) * (d / rTheta))));
                        h = Math.min(H, h);
                    }
                }
                hm[c + dx][c + dz] = (int) h;
                freeTop[c + dx][c + dz] = h > 0 ? g + (int) h : g + 1;
            }
        }
        if (gy[c][c] < 0) {
            return false;
        }
        int gc = gy[c][c];

        BlockPos.Mutable m = origin.mutableCopy();
        int holesFixed = 0;

        // --- Сплошная заливка: groundY-2 .. groundY+domeH, без пропусков ---
        for (int dx = -c; dx <= c; dx++) {
            for (int dz = -c; dz <= c; dz++) {
                int h = hm[c + dx][c + dz];
                if (h <= 0) {
                    continue; // вне радиуса
                }
                int g = gy[c + dx][c + dz];
                int top = g + h;
                // Поверхность всего кургана — камень/мшистый (каирн);
                // трава — только внешнее кольцо (h == 1) для слияния с ландшафтом.
                boolean rimRing = h == 1;
                for (int y = g - 2; y < top; y++) {
                    int rel = y - g;
                    BlockState block;
                    if (rel == h - 1) {
                        block = rimRing
                                ? Blocks.GRASS_BLOCK.getDefaultState()
                                : NavBlocks.NAV_MOSSY_STONE.getDefaultState();
                    } else if (rel < 1) {
                        block = Blocks.STONE.getDefaultState(); // врезка + низ купола
                    } else {
                        block = Blocks.DIRT.getDefaultState();
                    }
                    m.set(origin.getX() + dx, y, origin.getZ() + dz);
                    world.setBlockState(m, block, Block.NOTIFY_LISTENERS);
                }
                // Самопроверка на выборочных колонках: gy и gy+h-1 не air.
                if (((dx * 7 + dz * 13) & 3) == 0) {
                    m.set(origin.getX() + dx, g, origin.getZ() + dz);
                    if (world.getBlockState(m).isAir()) {
                        world.setBlockState(m, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
                        holesFixed++;
                    }
                    m.set(origin.getX() + dx, top - 1, origin.getZ() + dz);
                    if (world.getBlockState(m).isAir()) {
                        world.setBlockState(m, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
                        holesFixed++;
                    }
                }
            }
        }
        if (holesFixed > 0) {
            Nav.LOGGER.warn("Kurgan: fixed {} air holes in mound columns", holesFixed);
        }

        // --- Очистка деревьев в полосе кургана выше вершины купола ---
        int sweepTop = origin.getY() + 32;
        for (int dx = -c; dx <= c; dx++) {
            for (int dz = -c; dz <= c; dz++) {
                int g = gy[c + dx][c + dz];
                if (g < 0) {
                    continue;
                }
                int h = hm[c + dx][c + dz];
                int startY = h > 0 ? g + h : g + 1;
                for (int y = startY; y <= sweepTop; y++) {
                    m.set(origin.getX() + dx, y, origin.getZ() + dz);
                    BlockState s = world.getBlockState(m);
                    if (s.isIn(BlockTags.LEAVES) || s.isIn(BlockTags.LOGS)) {
                        world.setBlockState(m, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    }
                }
            }
        }

        // --- 6-10 валунов ПО ПЕРИМЕТРУ основания, на земле ---
        int boulders = 4 + random.nextInt(3); // 4-6
        double baseAngle = random.nextDouble() * Math.PI * 2;
        for (int k = 0; k < boulders; k++) {
            double t = baseAngle + (Math.PI * 2 * k / boulders) + (random.nextDouble() - 0.5) * 0.2;
            int bx = (int) Math.round(Math.cos(t) * (R + 1));
            int bz = (int) Math.round(Math.sin(t) * (R + 1));
            if (bx * ez - bz * ex == 0) {
                continue; // линия входа
            }
            int base = topAt(freeTop, c + bx, c + bz);
            if (base < 0) {
                continue;
            }
            m.set(origin.getX() + bx, base, origin.getZ() + bz);
            if (!world.getBlockState(m).isAir()) {
                continue;
            }
            world.setBlockState(m, NavBlocks.NAV_MOSSY_STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
            if (random.nextInt(2) == 0) {
                m.set(origin.getX() + bx, base + 1, origin.getZ() + bz);
                world.setBlockState(m, NavBlocks.NAV_MOSSY_STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }

        // --- Камера 3x3x3 на уровне локальной земли центра ---
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= 3; dy++) {
                    m.set(origin.getX() + dx, gc + dy, origin.getZ() + dz);
                    world.setBlockState(m, Blocks.CAVE_AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                m.set(origin.getX() + dx, gc, origin.getZ() + dz);
                world.setBlockState(m, Blocks.STONE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }

        // --- Облицовка камеры: сплошное кольцо ---
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) {
                    continue;
                }
                for (int dy = 0; dy <= 4; dy++) {
                    m.set(origin.getX() + dx, gc + dy, origin.getZ() + dz);
                    world.setBlockState(m, random.nextInt(4) == 0
                            ? Blocks.MOSSY_STONE_BRICKS.getDefaultState()
                            : masonry(random), Block.NOTIFY_LISTENERS);
                }
            }
        }

        // --- Коридор 1x2: аккуратный проём от камеры до устья ---
        int mouth = R;
        for (int i = 2; i <= mouth; i++) {
            int x = origin.getX() + ex * i;
            int z = origin.getZ() + ez * i;
            int gl = at(gy, c + ex * i, c + ez * i);
            if (gl < 0) {
                gl = gc;
            }
            int floorY = Math.max(gc, gl);
            for (int y = Math.min(gl, floorY); y < floorY; y++) {
                m.set(x, y, z);
                world.setBlockState(m, Blocks.STONE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            m.set(x, floorY, z);
            world.setBlockState(m, random.nextInt(3) == 0
                    ? Blocks.MOSSY_STONE_BRICKS.getDefaultState()
                    : Blocks.STONE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
            m.set(x, floorY + 1, z);
            world.setBlockState(m, Blocks.CAVE_AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            m.set(x, floorY + 2, z);
            world.setBlockState(m, Blocks.CAVE_AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        // Столбики по бокам устья.
        for (int side = -1; side <= 1; side += 2) {
            int gx = origin.getX() + ex * (mouth + 1) + ez * side;
            int gz = origin.getZ() + ez * (mouth + 1) + ex * side;
            int gl = at(gy, c + ex * (mouth + 1) + ez * side, c + ez * (mouth + 1) + ex * side);
            if (gl < 0) {
                gl = gc;
            }
            int gateH = 1 + random.nextInt(2);
            for (int dy = 1; dy <= gateH; dy++) {
                m.set(gx, gl + dy, gz);
                world.setBlockState(m, Blocks.STONE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }

        // --- Камера: shrine, сундук, факел, опоры, кости, мох ---
        m.set(origin.getX(), gc + 1, origin.getZ());
        world.setBlockState(m, NavBlocks.SHRINE.getDefaultState(), Block.NOTIFY_LISTENERS);

        int chestOffset = random.nextBoolean() ? 1 : -1;
        boolean alongX = random.nextBoolean();
        int chestDx = alongX ? chestOffset : 0;
        int chestDz = alongX ? 0 : chestOffset;
        m.set(origin.getX() + chestDx, gc + 1, origin.getZ() + chestDz);
        Direction facing = alongX
                ? (chestOffset > 0 ? Direction.WEST : Direction.EAST)
                : (chestOffset > 0 ? Direction.NORTH : Direction.SOUTH);
        world.setBlockState(m, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing), Block.NOTIFY_LISTENERS);
        fillChest(world, m.toImmutable(), random);

        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int[][] corners = {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
        boolean[][] occupied = new boolean[3][3];
        occupied[1][1] = true;
        occupied[chestDx + 1][chestDz + 1] = true;

        int pillarIndex = random.nextBoolean() ? 0 : 1;
        for (int ci : new int[]{pillarIndex, (pillarIndex + 2) % 4}) {
            occupied[corners[ci][0] + 1][corners[ci][1] + 1] = true;
            m.set(origin.getX() + corners[ci][0], gc + 1, origin.getZ() + corners[ci][1]);
            world.setBlockState(m, Blocks.CHISELED_STONE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
            m.set(origin.getX() + corners[ci][0], gc + 2, origin.getZ() + corners[ci][1]);
            world.setBlockState(m, Blocks.STONE_BRICK_SLAB.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        int boneIndex = (pillarIndex + 1) % 4;
        int webIndex = (pillarIndex + 3) % 4;
        occupied[corners[boneIndex][0] + 1][corners[boneIndex][1] + 1] = true;
        occupied[corners[webIndex][0] + 1][corners[webIndex][1] + 1] = true;
        m.set(origin.getX() + corners[boneIndex][0], gc + 1, origin.getZ() + corners[boneIndex][1]);
        world.setBlockState(m, Blocks.BONE_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        m.set(origin.getX() + corners[webIndex][0], gc + 1, origin.getZ() + corners[webIndex][1]);
        world.setBlockState(m, Blocks.COBWEB.getDefaultState(), Block.NOTIFY_LISTENERS);

        for (int[] side : sides) {
            if (!occupied[side[0] + 1][side[1] + 1]) {
                occupied[side[0] + 1][side[1] + 1] = true;
                m.set(origin.getX() + side[0], gc + 1, origin.getZ() + side[1]);
                world.setBlockState(m, NavBlocks.NAV_TORCH.getDefaultState(), Block.NOTIFY_LISTENERS);
                break;
            }
        }
        for (int[] side : sides) {
            if (!occupied[side[0] + 1][side[1] + 1] && random.nextBoolean()) {
                occupied[side[0] + 1][side[1] + 1] = true;
                m.set(origin.getX() + side[0], gc + 1, origin.getZ() + side[1]);
                world.setBlockState(m, Blocks.MOSS_CARPET.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }

        // --- Вершина: каирн 2-3 блока со смещением, заземлён ---
        int topX = 0, topZ = 0, topY = 0;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int ft = at(freeTop, c + dx, c + dz);
                if (ft > topY) {
                    topY = ft;
                    topX = dx;
                    topZ = dz;
                }
            }
        }
        int shakeX = random.nextInt(3) - 1;
        int shakeZ = random.nextInt(3) - 1;
        int stackBase = at(freeTop, c + topX + shakeX, c + topZ + shakeZ);
        if (stackBase <= 0) {
            stackBase = topY;
        }
        m.set(origin.getX() + topX + shakeX, stackBase, origin.getZ() + topZ + shakeZ);
        world.setBlockState(m, NavBlocks.NAV_MOSSY_STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        m.set(origin.getX() + topX + shakeX, stackBase + 1, origin.getZ() + topZ + shakeZ);
        world.setBlockState(m, NavBlocks.NAV_MOSSY_STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        if (random.nextBoolean()) {
            m.set(origin.getX() + topX + shakeX, stackBase + 2, origin.getZ() + topZ + shakeZ);
            world.setBlockState(m, NavBlocks.NAV_MOSSY_STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        }

        return true;
    }

    /**
     * Детерминированный поиск допустимого якоря: сначала проверяет исходную точку,
     * затем перебирает колонки текущего чанка в порядке возрастания расстояния.
     * Не использует random, чтобы не менять последовательность генерации кургана.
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

    private static int topAt(int[][] freeTop, int x, int z) {
        if (x < 0 || z < 0 || x >= freeTop.length || z >= freeTop.length) {
            return Integer.MAX_VALUE;
        }
        return freeTop[x][z];
    }

    private static int at(int[][] a, int x, int z) {
        if (x < 0 || z < 0 || x >= a.length || z >= a.length) {
            return -1;
        }
        return a[x][z];
    }

    private static BlockState masonry(Random random) {
        int roll = random.nextInt(10);
        if (roll < 5) {
            return Blocks.STONE_BRICKS.getDefaultState();
        }
        if (roll < 8) {
            return Blocks.MOSSY_STONE_BRICKS.getDefaultState();
        }
        if (roll < 9) {
            return Blocks.STONE.getDefaultState();
        }
        return Blocks.CRACKED_STONE_BRICKS.getDefaultState();
    }

    private static void fillChest(StructureWorldAccess world, BlockPos chestPos, Random random) {
        BlockEntity entity = world.getBlockEntity(chestPos);
        if (!(entity instanceof Inventory inv)) {
            return;
        }
        // 1-3 слота: навь-расходники (соль/бинт/гниль), хлеб/факелы как наполнитель,
        // редкий идол. Ничего имбового.
        int count = 1 + random.nextInt(3); // 1-3
        for (int slot = 0; slot < count && slot < inv.size(); slot++) {
            int roll = random.nextInt(10);
            ItemStack stack;
            if (roll < 3) {
                stack = new ItemStack(NavItems.SALT, 1 + random.nextInt(2));
            } else if (roll < 5) {
                stack = new ItemStack(NavItems.BANDAGE, 1);
            } else if (roll < 7) {
                stack = new ItemStack(NavItems.ROT, 1 + random.nextInt(2));
            } else if (roll < 9) {
                stack = new ItemStack(Items.BREAD, 2 + random.nextInt(2));
            } else {
                stack = new ItemStack(Items.TORCH, 1 + random.nextInt(3));
            }
            inv.setStack(slot, stack);
        }
        if (random.nextInt(12) == 0) {
            inv.setStack(random.nextInt(inv.size()), new ItemStack(NavBlocks.SPORE_IDOL.asItem(), 1));
        }
    }
}
