package com.nav.client;

import com.nav.Nav;
import com.nav.entity.NavSpiritEntity;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

/**
 * Рендер навь-духа: biped-модель зомби (без анимации ходьбы — дух «скользит»),
 * своя бледная текстура. Полупрозрачность не включаем: opaque-слой её
 * игнорирует, custom RenderLayer — отдельная возня.
 */
public class NavSpiritRenderer extends BipedEntityRenderer<NavSpiritEntity, BipedEntityModel<NavSpiritEntity>> {
    public static final Identifier TEXTURE = Nav.id("textures/entity/nav_spirit.png");

    public NavSpiritRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.ZOMBIE)), 0.4f);
    }

    @Override
    public Identifier getTexture(NavSpiritEntity entity) {
        return TEXTURE;
    }
}
