package net.z2six.whatstheloot.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.z2six.whatstheloot.Whatstheloot;

public final class WtlNetworkHandler {
    private WtlNetworkHandler() {
    }

    public static void onRegisterPayloadHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(Whatstheloot.NETWORK_VERSION);
        registrar.playToServer(LootRequestPayload.TYPE, LootRequestPayload.STREAM_CODEC, WtlServerPayloadHandler::handleLootRequest)
                .playToClient(LootResponsePayload.TYPE, LootResponsePayload.STREAM_CODEC, WtlClientPayloadHandler::handleLootResponse);
    }
}
