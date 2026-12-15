package io.github.fishyumc.multitera.client;

import io.github.fishyumc.multitera.network.SyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class MultiTeraClient implements ClientModInitializer {
    /** Set by the server. Stays false on servers without MultiTera, so the vanilla button rules apply there. */
    public static volatile boolean allowSameTurn = false;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SyncPayload.TYPE, (payload, context) -> allowSameTurn = payload.allowSameTurn());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> allowSameTurn = false);
    }
}
