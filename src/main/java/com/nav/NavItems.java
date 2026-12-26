package com.nav;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public class NavItems {
    public static final Item SALT = register("salt", new Item(new Item.Settings()));
    public static final Item BANDAGE = register("bandage", new Item(new Item.Settings()));
    public static final Item ROT = register("rot", new Item(new Item.Settings()));

    public static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, Nav.id(name), item);
    }

    public static void init() {
    }
}
