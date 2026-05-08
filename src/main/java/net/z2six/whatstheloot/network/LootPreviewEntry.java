package net.z2six.whatstheloot.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record LootPreviewEntry(String itemId, double chancePercent, double averageCountWhenFound) {
    public static final StreamCodec<RegistryFriendlyByteBuf, LootPreviewEntry> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            LootPreviewEntry::itemId,
            ByteBufCodecs.DOUBLE,
            LootPreviewEntry::chancePercent,
            ByteBufCodecs.DOUBLE,
            LootPreviewEntry::averageCountWhenFound,
            LootPreviewEntry::new);
}
