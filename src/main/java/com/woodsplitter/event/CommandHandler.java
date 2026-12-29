package com.woodsplitter.event;

import com.mojang.brigadier.CommandDispatcher;
import com.woodsplitter.stats.PlayerStats;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class CommandHandler {
    private CommandHandler() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("woodsplitter")
                .then(Commands.literal("stats").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    context.getSource().sendSuccess(() -> Component.translatable(
                            "commands.woodsplitter.stats",
                            PlayerStats.chops(player),
                            PlayerStats.chunks(player),
                            PlayerStats.trees(player)), false);
                    return 1;
                })));
    }
}
