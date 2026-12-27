package com.nav;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Простой конфиг мода: config/nav.properties.
 * newTerrain (default true) — новый туманный рельеф (встроенный датапак
 * nav:new_terrain + ремап биомов). false — ванильный рельеф и биомы.
 */
public final class NavConfig {
    private static final String KEY_NEW_TERRAIN = "newTerrain";
    private static boolean newTerrain = true;

    private NavConfig() {
    }

    public static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("nav.properties");
    }

    public static void load() {
        Properties p = new Properties();
        Path f = file();
        if (Files.exists(f)) {
            try (InputStream in = Files.newInputStream(f)) {
                p.load(in);
            } catch (IOException e) {
                Nav.LOGGER.warn("Не удалось прочитать {}", f, e);
            }
        }
        newTerrain = Boolean.parseBoolean(p.getProperty(KEY_NEW_TERRAIN, "true"));
        save(); // создаёт файл с дефолтами при первом запуске
    }

    public static boolean newTerrain() {
        return newTerrain;
    }

    public static void setNewTerrain(boolean value) {
        newTerrain = value;
        save();
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty(KEY_NEW_TERRAIN, Boolean.toString(newTerrain));
        Path f = file();
        try {
            Files.createDirectories(f.getParent());
            try (OutputStream out = Files.newOutputStream(f)) {
                p.store(out, "Nav mod config. newTerrain=false -> vanilla overworld terrain/biomes.");
            }
        } catch (IOException e) {
            Nav.LOGGER.warn("Не удалось записать {}", f, e);
        }
    }
}
