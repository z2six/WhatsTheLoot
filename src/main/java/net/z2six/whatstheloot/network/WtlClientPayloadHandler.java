package net.z2six.whatstheloot.network;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class WtlClientPayloadHandler {
    private static final String CLIENT_BRIDGE_CLASS = "net.z2six.whatstheloot.client.WtlClientScreenBridge";
    private static final String OPEN_METHOD = "openLootScreen";

    private WtlClientPayloadHandler() {
    }

    public static void handleLootResponse(LootResponsePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!payload.success()) {
                context.player().sendSystemMessage(Component.literal("[WTL] " + payload.details()).withStyle(ChatFormatting.RED));
                return;
            }

            if (FMLEnvironment.dist != Dist.CLIENT) {
                return;
            }

            openClientScreen(payload);
        });
    }

    private static void openClientScreen(LootResponsePayload payload) {
        try {
            Class<?> bridgeClass = Class.forName(CLIENT_BRIDGE_CLASS);
            Method openMethod = bridgeClass.getMethod(OPEN_METHOD, LootResponsePayload.class);
            openMethod.invoke(null, payload);
        } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException e) {
            throw new IllegalStateException("Failed to load the client loot screen bridge", e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Failed to open the client loot screen", e.getCause());
        }
    }
}
