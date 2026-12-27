package com.nav;

import net.fabricmc.api.ModInitializer;

import com.nav.NavBreeding;
import com.nav.NavEntities;
import com.nav.world.NavFeatures;
import com.nav.world.NavGloom;
import com.nav.world.NavOres;
import com.nav.world.NavSpawns;
import com.nav.world.NavTerrain;
import net.minecraft.util.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Nav implements ModInitializer {
	public static final String MOD_ID = "nav";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		LOGGER.info("Initializing Nav mod...");
		NavConfig.load();
		NavItems.init();
		NavBlocks.init();
		NavEntities.init();
		NavState.init();
		NavFeatures.init();
		NavTerrain.init();
		NavGloom.init();
		NavOres.init();
		NavSpawns.init();
		NavBreeding.init();
		NavPlanting.init();
		NavDebugCommands.init();
	}

	public static Identifier id(String path) {
		return new Identifier(MOD_ID, path);
	}
}
