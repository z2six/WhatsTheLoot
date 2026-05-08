package net.z2six.whatstheloot.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.z2six.whatstheloot.WtlServerConfig;
import net.z2six.whatstheloot.network.LootPreviewEntry;
import net.z2six.whatstheloot.network.LootResponsePayload;

public final class WtlLootService {
    private static final int LIMIT_CHECK_CHUNK_SIZE = 64;

    private WtlLootService() {
    }

    public static LootResponsePayload inspectTarget(ServerPlayer player, BlockPos requestedPos, int simulations) {
        BlockHitResult hitResult = raycast(player);
        if (hitResult.getType() != HitResult.Type.BLOCK) {
            return failure(requestedPos, "block.minecraft.air", "The server does not see you looking at a block right now.");
        }

        if (!hitResult.getBlockPos().equals(requestedPos)) {
            return failure(
                    requestedPos,
                    blockDescriptionId(player, requestedPos),
                    "Crosshair mismatch between client and server. Keep looking at the block and try again.");
        }

        if (!player.canInteractWithBlock(requestedPos, 0.0)) {
            return failure(requestedPos, blockDescriptionId(player, requestedPos), "That block is out of interaction range.");
        }

        BlockEntity blockEntity = player.serverLevel().getBlockEntity(requestedPos);
        if (!(blockEntity instanceof RandomizableContainer lootContainer)) {
            return failure(requestedPos, blockDescriptionId(player, requestedPos), "That block is not a loot-table-backed container.");
        }

        if (lootContainer.getLootTable() == null) {
            return failure(
                    requestedPos,
                    blockDescriptionId(player, requestedPos),
                    "This container has no unresolved loot table. It may already be generated or use custom logic.");
        }

        int maxPerRequest = WtlServerConfig.maxSimulationsPerRequest();
        if (simulations > maxPerRequest) {
            return failure(
                    requestedPos,
                    blockDescriptionId(player, requestedPos),
                    "Requested " + simulations + " simulations, but the server allows at most " + maxPerRequest + " per request.");
        }

        LootTable lootTable = player.server.reloadableRegistries().getLootTable(lootContainer.getLootTable());
        SimulationRunResult simulationRunResult = simulateLoot(player, requestedPos, lootTable, simulations);
        if (simulationRunResult.completedSimulations() == 0) {
            return failure(requestedPos, blockDescriptionId(player, requestedPos), simulationRunResult.note());
        }

        return new LootResponsePayload(
                true,
                requestedPos,
                blockDescriptionId(player, requestedPos),
                lootContainer.getLootTable().location().toString(),
                simulationRunResult.note(),
                simulationRunResult.completedSimulations(),
                simulationRunResult.entries());
    }

    private static LootResponsePayload failure(BlockPos blockPos, String blockDescriptionId, String message) {
        return new LootResponsePayload(false, blockPos, blockDescriptionId, message, "", 0, List.of());
    }

    private static BlockHitResult raycast(ServerPlayer player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()));
        return player.serverLevel().clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }

    private static String blockDescriptionId(ServerPlayer player, BlockPos blockPos) {
        BlockState blockState = player.serverLevel().getBlockState(blockPos);
        return blockState.getBlock().getDescriptionId();
    }

    private static SimulationRunResult simulateLoot(ServerPlayer player, BlockPos blockPos, LootTable lootTable, int simulations) {
        LootParams params = new LootParams.Builder(player.serverLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(blockPos))
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withLuck(player.getLuck())
                .create(LootContextParamSets.CHEST);

        Map<ResourceLocation, ItemStats> itemStats = new HashMap<>();
        int completedSimulations = 0;
        String note = "";

        while (completedSimulations < simulations) {
            int chunkSize = Math.min(LIMIT_CHECK_CHUNK_SIZE, simulations - completedSimulations);
            WtlSimulationRateLimiter.ConsumptionGrant consumptionGrant = WtlSimulationRateLimiter.tryConsumeUpTo(player.getUUID(), chunkSize);
            if (consumptionGrant.grantedSimulations() == 0) {
                note = completedSimulations == 0
                        ? consumptionGrant.message()
                        : "Stopped early after " + completedSimulations + " of " + simulations + " simulations: " + consumptionGrant.message();
                break;
            }

            for (int chunkIndex = 0; chunkIndex < consumptionGrant.grantedSimulations(); chunkIndex++) {
                int sample = completedSimulations + chunkIndex;
                List<ItemStack> rolls = lootTable.getRandomItems(params, RandomSource.create(sample + 1L));
                Map<ResourceLocation, Integer> itemCountsThisSample = new HashMap<>();
                Set<ResourceLocation> seenThisSample = new HashSet<>();

                for (ItemStack stack : rolls) {
                    if (stack.isEmpty()) {
                        continue;
                    }

                    ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
                    if (itemId == null) {
                        continue;
                    }

                    itemCountsThisSample.merge(itemId, stack.getCount(), Integer::sum);
                    seenThisSample.add(itemId);
                }

                for (ResourceLocation itemId : seenThisSample) {
                    ItemStats stats = itemStats.computeIfAbsent(itemId, ignored -> new ItemStats());
                    stats.hits++;
                    stats.totalCount += itemCountsThisSample.getOrDefault(itemId, 0);
                }
            }

            completedSimulations += consumptionGrant.grantedSimulations();
            if (consumptionGrant.grantedSimulations() < chunkSize) {
                note = "Stopped early after " + completedSimulations + " of " + simulations + " simulations: " + consumptionGrant.message();
                break;
            }
        }

        int totalSamples = completedSimulations;
        List<LootPreviewEntry> entries = new ArrayList<>(itemStats.size());
        itemStats.forEach((itemId, stats) -> {
            double chancePercent = stats.hits * 100.0D / totalSamples;
            double averageCountWhenFound = stats.hits == 0 ? 0.0D : (double) stats.totalCount / stats.hits;
            entries.add(new LootPreviewEntry(itemId.toString(), chancePercent, averageCountWhenFound));
        });
        entries.sort(Comparator
                .comparingDouble(LootPreviewEntry::chancePercent)
                .reversed()
                .thenComparing(LootPreviewEntry::itemId));
        return new SimulationRunResult(entries, completedSimulations, note);
    }

    private static final class ItemStats {
        private int hits;
        private int totalCount;
    }

    private record SimulationRunResult(List<LootPreviewEntry> entries, int completedSimulations, String note) {
    }
}
