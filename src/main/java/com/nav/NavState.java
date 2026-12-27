package com.nav;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.TypedActionResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;

public class NavState {
    public static class PlayerState {
        public int bleed = 0;
        public float paranoia = 0.0f;
        /** Тики благословения капища: духи не агрятся, паранойя не растёт. */
        public int blessingTicks = 0;
    }

    /** Длительность благословения капища: 2 минуты. */
    public static final int BLESSING_TICKS = 2400;

    public static final Map<UUID, PlayerState> PLAYER_STATES = new HashMap<>();

    public static PlayerState get(ServerPlayerEntity player) {
        return PLAYER_STATES.computeIfAbsent(player.getUuid(), uuid -> new PlayerState());
    }

    public static final ItemGroup NAV_GROUP = Registry.register(Registries.ITEM_GROUP,
            Nav.id("nav_group"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.nav.nav_group"))
                    .icon(() -> new ItemStack(NavItems.SALT))
                    .entries((displayContext, entries) -> {
                        entries.add(NavItems.SALT);
                        entries.add(NavItems.BANDAGE);
                        entries.add(NavItems.ROT);
                        entries.add(NavEntities.NAV_SPIRIT_EGG);
                        entries.add(NavBlocks.NAV_TORCH);
                        entries.add(NavBlocks.SHRINE);
                        entries.add(NavBlocks.LIVING_SOIL);
                        entries.add(NavBlocks.SPORE_IDOL);
                        entries.add(NavBlocks.NAV_MOSSY_STONE);
                        entries.add(NavBlocks.NAV_ROTTEN_WOOD);
                        entries.add(NavBlocks.NAV_BONE);
                        entries.add(NavBlocks.NAV_BONE_PALE);
                        entries.add(NavBlocks.NAV_BLACK_ROOT);
                        entries.add(NavBlocks.NAV_SAP_EMBER);
                    }).build());

    public static int rotStage(ItemStack stack, long time) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains("nav_born")) return 0;
        long age = time - nbt.getLong("nav_born");
        if (age < 6000) return 0;
        if (age < 12000) return 1;
        return 2;
    }

    // Ротабельное: еда + зерно/семена (пшеница гниёт -> бридинг не бесконечен).
    public static final TagKey<Item> ROTTABLE = TagKey.of(RegistryKeys.ITEM, Nav.id("rottable"));

    public static boolean isRottable(ItemStack stack) {
        return stack.getItem().isFood() || stack.isIn(ROTTABLE);
    }
    /**
     * Пишет CustomModelData (стадия гнили) для визуальных стадий модели,
     * только при изменении — чтобы не спамить синхронизацией каждый тик.
     */
    public static void applyRotStage(ItemStack stack, int stage) {
        NbtCompound nbt = stack.getNbt();
        if (stage == 0 && (nbt == null || !nbt.contains("CustomModelData"))) return;
        nbt = stack.getOrCreateNbt();
        if (nbt.getInt("CustomModelData") != stage) {
            nbt.putInt("CustomModelData", stage);
        }
    }

    private static int tickCounter = 0;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCounter++;
            long time = server.getOverworld().getTimeOfDay();

            if (tickCounter % 20 == 0) {
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    for (int i = 0; i < player.getInventory().size(); i++) {
                        ItemStack stack = player.getInventory().getStack(i);
                        if (!stack.isEmpty() && isRottable(stack)) {
                            NbtCompound nbt = stack.getNbt();
                            if (nbt == null) {
                                nbt = new NbtCompound();
                                nbt.putLong("nav_born", time);
                                nbt.putInt("nav_rot", 0);
                                stack.setNbt(nbt);
                            } else if (!nbt.contains("nav_born")) {
                                nbt.putLong("nav_born", time);
                                nbt.putInt("nav_rot", 0);
                            } else {
                                int newRot = rotStage(stack, time);
                                if (nbt.getInt("nav_rot") != newRot) {
                                    nbt.putInt("nav_rot", newRot);
                                }
                                applyRotStage(stack, newRot);
                            }
                        }
                    }

                    PlayerState state = get(player);
                    int light = player.getWorld().getLightLevel(player.getBlockPos());
                    if (light < 7) state.paranoia += 0.05f;
                    else if (light > 12) state.paranoia -= 0.02f;

                    boolean nearby = false;
                    for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
                        if (other != player && other.squaredDistanceTo(player) < 100) {
                            nearby = true;
                            break;
                        }
                    }
                    if (nearby) state.paranoia -= 0.05f;

                    if (state.blessingTicks > 0) {
                        state.blessingTicks -= 20;
                        state.paranoia = Math.max(0, state.paranoia - 0.02f);
                    }
                    state.paranoia = Math.max(0, Math.min(1, state.paranoia));

                    PacketByteBuf buf = PacketByteBufs.create();
                    buf.writeFloat(state.paranoia);
                    ServerPlayNetworking.send(player, Nav.id("paranoia"), buf);
                }
            }

            if (tickCounter % 40 == 0) {
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    PlayerState state = get(player);
                    if (state.bleed > 0) {
                        player.damage(player.getDamageSources().generic(), 1.0f);
                        ServerWorld world = player.getServerWorld();
                        world.spawnParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.2, 0.2, 0.2, 0.1);
                    }
                }
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!entity.getWorld().isClient && entity instanceof ServerPlayerEntity player) {
                if (source.getAttacker() instanceof LivingEntity && player.getRandom().nextFloat() < 0.3f) {
                    get(player).bleed = 1;
                }
            }
            return true;
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            PLAYER_STATES.remove(handler.player.getUuid());
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClient) return TypedActionResult.pass(player.getStackInHand(hand));

            ItemStack stack = player.getStackInHand(hand);
            long time = world.getTimeOfDay();

            if (stack.getItem().isFood()) {
                if (rotStage(stack, time) >= 2) {
                    player.sendMessage(Text.translatable("message.nav.too_rotten"), true);
                    return TypedActionResult.fail(stack);
                }
            }

            if (stack.isOf(NavItems.SALT)) {
                ServerPlayerEntity sp = (ServerPlayerEntity) player;
                for (int i = 0; i < sp.getInventory().size(); i++) {
                    ItemStack inv = sp.getInventory().getStack(i);
                    if (!inv.isEmpty() && isRottable(inv) && rotStage(inv, time) > 0) {
                        NbtCompound nbt = inv.getOrCreateNbt();
                        nbt.putLong("nav_born", nbt.getLong("nav_born") + 6000);
                        int stage = rotStage(inv, time);
                        nbt.putInt("nav_rot", stage);
                        applyRotStage(inv, stage);
                        if (!sp.getAbilities().creativeMode) stack.decrement(1);
                        world.playSound(null, sp.getBlockPos(), SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, SoundCategory.PLAYERS, 0.6f, 1.2f);
                        return TypedActionResult.success(stack);
                    }
                }
            }

            if (stack.isOf(NavItems.BANDAGE)) {
                ServerPlayerEntity sp = (ServerPlayerEntity) player;
                PlayerState state = get(sp);
                if (state.bleed > 0) {
                    state.bleed = 0;
                    if (!sp.getAbilities().creativeMode) stack.decrement(1);
                    world.playSound(null, sp.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    return TypedActionResult.success(stack);
                }
            }

            return TypedActionResult.pass(stack);
        });
    }
}