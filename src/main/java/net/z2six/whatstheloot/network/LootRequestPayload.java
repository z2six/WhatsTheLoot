package net.z2six.whatstheloot.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.z2six.whatstheloot.Whatstheloot;

public record LootRequestPayload(BlockPos blockPos, int simulations) implements CustomPacketPayload {
    public static final Type<LootRequestPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Whatstheloot.MODID, "loot_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LootRequestPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            LootRequestPayload::blockPos,
            ByteBufCodecs.VAR_INT,
            LootRequestPayload::simulations,
            LootRequestPayload::new);

    @Override
    public Type<LootRequestPayload> type() {
        return TYPE;
    }
}
