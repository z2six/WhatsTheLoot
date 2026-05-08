package net.z2six.whatstheloot.network;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.z2six.whatstheloot.Whatstheloot;

public record LootResponsePayload(
        boolean success,
        BlockPos blockPos,
        String blockDescriptionId,
        String details,
        String note,
        int sampleCount,
        List<LootPreviewEntry> entries) implements CustomPacketPayload {
    public static final Type<LootResponsePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Whatstheloot.MODID, "loot_response"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LootResponsePayload> STREAM_CODEC = StreamCodec.of(
            LootResponsePayload::encode,
            LootResponsePayload::decode);

    @Override
    public Type<LootResponsePayload> type() {
        return TYPE;
    }

    private static LootResponsePayload decode(RegistryFriendlyByteBuf buffer) {
        return new LootResponsePayload(
                ByteBufCodecs.BOOL.decode(buffer),
                BlockPos.STREAM_CODEC.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                LootPreviewEntry.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buffer));
    }

    private static void encode(RegistryFriendlyByteBuf buffer, LootResponsePayload payload) {
        ByteBufCodecs.BOOL.encode(buffer, payload.success());
        BlockPos.STREAM_CODEC.encode(buffer, payload.blockPos());
        ByteBufCodecs.STRING_UTF8.encode(buffer, payload.blockDescriptionId());
        ByteBufCodecs.STRING_UTF8.encode(buffer, payload.details());
        ByteBufCodecs.STRING_UTF8.encode(buffer, payload.note());
        ByteBufCodecs.VAR_INT.encode(buffer, payload.sampleCount());
        LootPreviewEntry.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buffer, payload.entries());
    }
}
