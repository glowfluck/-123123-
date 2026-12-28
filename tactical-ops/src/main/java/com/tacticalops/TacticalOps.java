package com.tacticalops;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class TacticalOps implements ModInitializer {
    public static final String MOD_ID = "tacticalops";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        TacticalItems.register();
        TacticalEntities.register();
        TacticalCommands.register();
        ServerTickEvents.END_SERVER_TICK.register(RoundManager::onServerTick);
        ServerLivingEntityEvents.AFTER_DEATH.register(RoundManager::onDeath);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> RoundManager.onDisconnect(handler.player, server));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> RoundManager.reset());
        LOGGER.info("Tactical Ops initialized");
    }
}
