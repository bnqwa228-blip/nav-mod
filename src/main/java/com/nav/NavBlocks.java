package com.nav;

import com.nav.block.LivingSoilBlock;
import com.nav.block.NavTorchBlock;
import com.nav.block.ShrineBlock;
import com.nav.block.SporeIdolBlock;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public class NavBlocks {
    public static final Block NAV_TORCH = register("nav_torch", 
        new NavTorchBlock(FabricBlockSettings.copyOf(Blocks.TORCH)));
    
    public static final Block SHRINE = register("shrine", 
        new ShrineBlock(FabricBlockSettings.copyOf(Blocks.STONE)));
    
    public static final Block LIVING_SOIL = register("living_soil", 
        new LivingSoilBlock(FabricBlockSettings.copyOf(Blocks.FARMLAND)));
    
    public static final Block SPORE_IDOL = register("spore_idol", 
        new SporeIdolBlock(FabricBlockSettings.copyOf(Blocks.STONE_BRICKS)));
    public static final Block NAV_MOSSY_STONE = register("nav_mossy_stone", 
        new Block(FabricBlockSettings.copyOf(Blocks.MOSSY_COBBLESTONE)));
    
    public static final Block NAV_ROTTEN_WOOD = register("nav_rotten_wood", 
        new Block(FabricBlockSettings.copyOf(Blocks.SPRUCE_PLANKS)));

    // Лендмарки: кость Левиафана, белый камень, чёрные корни, янтарная жила (свет 7).
    // Копируем настройки только с блоков без свойств состояния (у BONE_BLOCK и
    // DARK_OAK_LOG есть axis — new Block(copyOf(...)) падает на инициализации default state).
    public static final Block NAV_BONE = register("nav_bone",
        new Block(FabricBlockSettings.copyOf(Blocks.CALCITE).strength(1.5f)));

    public static final Block NAV_BONE_PALE = register("nav_bone_pale",
        new Block(FabricBlockSettings.copyOf(Blocks.CALCITE)));

    public static final Block NAV_BLACK_ROOT = register("nav_black_root",
        new Block(FabricBlockSettings.copyOf(Blocks.SPRUCE_PLANKS).strength(1.2f)));

    public static final Block NAV_SAP_EMBER = register("nav_sap_ember",
        new Block(FabricBlockSettings.copyOf(Blocks.SHROOMLIGHT).luminance(7)));

    private static Block register(String name, Block block) {
        Registry.register(Registries.BLOCK, Nav.id(name), block);
        Registry.register(Registries.ITEM, Nav.id(name), new BlockItem(block, new FabricItemSettings()));
        return block;
    }

    public static void init() {
    }
}
