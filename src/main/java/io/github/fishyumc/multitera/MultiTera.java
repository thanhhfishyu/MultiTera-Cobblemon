package io.github.fishyumc.multitera;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.actor.ActorType;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import io.github.fishyumc.multitera.network.SyncPayload;
import kotlin.Unit;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MultiTera implements ModInitializer {
    public static final String MOD_ID = "multitera";
    public static final Logger LOGGER = LoggerFactory.getLogger("MultiTera");

    @Override
    public void onInitialize() {
        MultiTeraConfig.load();

        PayloadTypeRegistry.playS2C().register(SyncPayload.TYPE, SyncPayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTING.register(server -> ShowdownBridge.install());
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> ShowdownBridge.install());

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ShowdownBridge.addPlayer(handler.getPlayer().getUUID());
            sendSync(handler.getPlayer());
        });

        CobblemonEvents.BATTLE_STARTED_PRE.subscribe(Priority.NORMAL, event -> {
            for (BattleActor actor : event.getBattle().getActors()) {
                if (actor.getType() == ActorType.PLAYER) {
                    ShowdownBridge.addPlayer(actor.getUuid());
                }
            }
            return Unit.INSTANCE;
        });

        TeraOrbHandler.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> MultiTeraCommand.register(dispatcher));
    }

    public static void sendSync(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, SyncPayload.TYPE)) {
            MultiTeraConfig c = MultiTeraConfig.get();
            ServerPlayNetworking.send(player, new SyncPayload(c.enabled && c.allowSameTurn));
        }
    }

    public static void syncAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendSync(player);
        }
    }
}
