package io.github.fishyumc.multitera;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class MultiTeraCommand {
    private MultiTeraCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("multitera")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    status(context.getSource());
                    return 1;
                })
                .then(Commands.literal("reload").executes(context -> {
                    MultiTeraConfig.load();
                    ShowdownBridge.install();
                    MultiTera.syncAll(context.getSource().getServer());
                    context.getSource().sendSuccess(() -> Component.literal("MultiTera config reloaded.").withStyle(ChatFormatting.GREEN), true);
                    status(context.getSource());
                    return 1;
                })));
    }

    private static void status(CommandSourceStack source) {
        MultiTeraConfig c = MultiTeraConfig.get();
        source.sendSuccess(() -> Component.literal("MultiTera " + (c.enabled ? "enabled" : "disabled"))
                .withStyle(c.enabled ? ChatFormatting.AQUA : ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal(" Terastallizations per battle: " + ShowdownBridge.describeLimit()), false);
        source.sendSuccess(() -> Component.literal(" Same turn in doubles: " + c.allowSameTurn), false);
        source.sendSuccess(() -> Component.literal(" Players only: " + c.playersOnly), false);
        source.sendSuccess(() -> Component.literal(" Extra Tera Orb cost: " + c.extraTeraOrbCost), false);
    }
}
