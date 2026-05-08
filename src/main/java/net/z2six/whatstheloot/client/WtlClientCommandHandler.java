package net.z2six.whatstheloot.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.z2six.whatstheloot.network.LootRequestPayload;

public final class WtlClientCommandHandler {
    private static final int DEFAULT_SIMULATION_COUNT = 2048;

    private WtlClientCommandHandler() {
    }

    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("wtl")
                        .then(Commands.literal("req")
                                .executes(context -> requestLoot(context.getSource(), DEFAULT_SIMULATION_COUNT))
                                .then(Commands.argument("simulations", IntegerArgumentType.integer(1))
                                        .executes(context -> requestLoot(
                                                context.getSource(),
                                                IntegerArgumentType.getInteger(context, "simulations"))))));
    }

    private static int requestLoot(CommandSourceStack source, int simulations) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            source.sendFailure(Component.literal("[WTL] No active world is loaded."));
            return 0;
        }

        if (!(minecraft.hitResult instanceof BlockHitResult blockHitResult) || minecraft.hitResult.getType() != HitResult.Type.BLOCK) {
            source.sendFailure(Component.literal("[WTL] Put your crosshair on a nearby container block first."));
            return 0;
        }

        PacketDistributor.sendToServer(new LootRequestPayload(blockHitResult.getBlockPos(), simulations));
        source.sendSuccess(
                () -> Component.literal("[WTL] Request sent for " + blockHitResult.getBlockPos().toShortString() + " with " + simulations + " simulations."),
                false);
        return Command.SINGLE_SUCCESS;
    }
}
