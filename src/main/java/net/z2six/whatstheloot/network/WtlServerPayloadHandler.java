package net.z2six.whatstheloot.network;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.z2six.whatstheloot.service.WtlLootService;

public final class WtlServerPayloadHandler {
    private WtlServerPayloadHandler() {
    }

    public static void handleLootRequest(LootRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            context.reply(WtlLootService.inspectTarget(player, payload.blockPos(), payload.simulations()));
        });
    }
}
