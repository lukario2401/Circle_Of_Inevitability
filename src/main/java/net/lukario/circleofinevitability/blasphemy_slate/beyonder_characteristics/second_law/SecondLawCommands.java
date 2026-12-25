package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Game masters only:
 *
 *   /secondlaw symptoms unlock [player]    every symptom, rare symptom and way to travel can be chosen, whatever the Sequence
 *   /secondlaw symptoms lock [player]      back to what the Sequence allows, with no samples found
 *
 * How many fit in the Strain at once still depends on the Sequence (Strain.slots).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SecondLawCommands {
    private SecondLawCommands() {}

    @SubscribeEvent
    public static void onRegisterSecondLawCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("secondlaw")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("symptoms")
                        .then(choice("unlock", true))
                        .then(choice("lock", false))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> choice(String word, boolean unlock) {
        return Commands.literal(word)
                .executes(ctx -> set(ctx.getSource(), ctx.getSource().getPlayerOrException(), unlock))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> set(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), unlock)));
    }

    private static int set(CommandSourceStack source, ServerPlayer player, boolean unlock) {
        Strain strain = Strain.own(player);
        if (unlock) strain.unlockAll();
        else strain.lockAll();
        strain.save(player);
        source.sendSuccess(() -> Component.literal(unlock ? "Every symptom and way to travel is open to " + player.getScoreboardName() + ". Choose them in My Strain."
                : player.getScoreboardName() + " has only the symptoms of their Sequence again, and no samples."), true);
        return 1;
    }
}
