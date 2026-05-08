package net.z2six.whatstheloot.client;

import net.minecraft.client.Minecraft;
import net.z2six.whatstheloot.network.LootResponsePayload;

public final class WtlClientScreenBridge {
    private WtlClientScreenBridge() {
    }

    public static void openLootScreen(LootResponsePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new WtlLootScreen(minecraft.screen, payload));
    }
}
