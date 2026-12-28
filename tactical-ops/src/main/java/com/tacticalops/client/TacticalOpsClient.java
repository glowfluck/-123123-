package com.tacticalops.client;

import com.tacticalops.TacticalEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class TacticalOpsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(TacticalEntities.BULLET, BulletEntityRenderer::new);
    }
}
