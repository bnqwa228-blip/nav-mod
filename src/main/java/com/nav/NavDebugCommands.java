package com.nav;

import com.mojang.brigadier.context.CommandContext;
import com.nav.world.NavFeatures;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.util.Optional;

/**
 * Отладочные команды /nav kurgan и /nav pohost: принудительно запускают
 * генерацию соответствующего объекта в позиции игрока, минуя placement-модификаторы.
 */
public final class NavDebugCommands {
    private NavDebugCommands() {
    }

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("nav")
                    .then(CommandManager.literal("kurgan").executes(NavDebugCommands::executeKurgan))
                    .then(CommandManager.literal("pohost").executes(NavDebugCommands::executePohost))
                    .then(CommandManager.literal("ribs").executes(NavDebugCommands::executeRibs))
                    .then(CommandManager.literal("spire").executes(NavDebugCommands::executeSpire))
                    .then(CommandManager.literal("terrain")
                            .executes(NavDebugCommands::executeTerrainStatus)
                            .then(CommandManager.literal("on").executes(ctx -> executeTerrainSet(ctx, true)))
                            .then(CommandManager.literal("off").executes(ctx -> executeTerrainSet(ctx, false)))));
        });
    }

    private static int executeTerrainStatus(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        source.sendFeedback(() -> Text.translatable("message.nav.terrain_status",
                NavConfig.newTerrain() ? "on" : "off", NavConfig.file().toString()), false);
        return 1;
    }

    private static int executeTerrainSet(CommandContext<ServerCommandSource> context, boolean value) {
        ServerCommandSource source = context.getSource();
        if (!isAllowed(source)) {
            source.sendError(Text.translatable("message.nav.debug_no_permission"));
            return 0;
        }
        NavConfig.setNewTerrain(value);
        source.sendFeedback(() -> Text.translatable(value
                ? "message.nav.terrain_enabled" : "message.nav.terrain_disabled"), false);
        return 1;
    }

    private static int executeKurgan(CommandContext<ServerCommandSource> context) {
        return execute(context.getSource(), NavFeatures.KURGAN_FEATURE, "kurgan");
    }

    private static int executePohost(CommandContext<ServerCommandSource> context) {
        return execute(context.getSource(), NavFeatures.POHOST_FEATURE, "pohost");
    }

    private static int executeRibs(CommandContext<ServerCommandSource> context) {
        return execute(context.getSource(), NavFeatures.LEVIATHAN_RIBS_FEATURE, "ribs");
    }

    private static int executeSpire(CommandContext<ServerCommandSource> context) {
        return execute(context.getSource(), NavFeatures.ROOT_SPIRE_FEATURE, "spire");
    }

    private static int execute(ServerCommandSource source, Feature<DefaultFeatureConfig> feature, String name) {
        if (!isAllowed(source)) {
            source.sendError(Text.translatable("message.nav.debug_no_permission"));
            return 0;
        }
        ServerWorld world = source.getWorld();
        BlockPos pos = BlockPos.ofFloored(source.getPosition());
        FeatureContext<DefaultFeatureConfig> featureContext = new FeatureContext<>(
                Optional.<ConfiguredFeature<?, ?>>empty(),
                world,
                world.getChunkManager().getChunkGenerator(),
                world.getRandom(),
                pos,
                DefaultFeatureConfig.INSTANCE
        );
        boolean generated = feature.generate(featureContext);
        if (generated) {
            source.sendFeedback(() -> Text.translatable("message.nav." + name + "_generated"), false);
            return 1;
        }
        source.sendError(Text.translatable("message.nav." + name + "_failed"));
        return 0;
    }

    private static boolean isAllowed(ServerCommandSource source) {
        if (source.hasPermissionLevel(2)) {
            return true;
        }
        ServerPlayerEntity player = source.getPlayer();
        return player != null && player.isCreative();
    }
}
