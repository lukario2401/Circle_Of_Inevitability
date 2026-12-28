package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.network.COpenGuidePacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;

/**
 * /sequence: Pathway, Sequence, digestion and spirituality (docs/SEQUENCES.md).
 * The setters need op level 2 like the old /soul setters; info and advance are for everyone.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public class SequenceCommands {

    /** The Pathway names exactly as the classes check them, each its Sequence 0 (what they were called before: PathwayNames). */
    public static final List<String> PATHWAYS = List.of(
            "Abyss", "Mother", "Visionary", "Sun", "White Tower", "Wanderer", "Error", "Justiciar", "Fool", "Frenzied Mage", "Ferry Man",
            "Red Priest", "Demoness", "Profane Presbyter", "Moon", "Twilight Giant", "Left Hand Of Decay","Darkness",
            "Tyrant", "Chained", "Black Emperor", "Hermit", "Paragon", "Condenser", "Door", "Wheel Of Fortune", "Sublunary Eye", "Death", "Hanged Man", "Eternal Aeon", "Chaos Mist", "Eternal Edict", "Second Law", "Everlasting", "Tail Devourer", "Chaos Primogenitor", "Patriarch");

    /** A plain number, optionally followed by '%'. */
    private static final Pattern AMOUNT = Pattern.compile("(\\d+(?:\\.\\d+)?|\\.\\d+)\\s*(%?)");

    @SubscribeEvent
    public static void onRegisterSequenceCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // /spirituality <players> <amount | percent%>
        dispatcher.register(Commands.literal("spirituality")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("players", EntityArgument.players())
                        // greedy, because an unquoted word argument stops at '%'
                        .then(Commands.argument("amount", StringArgumentType.greedyString())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(List.of("100%", "50%", "0", "100"), builder))
                                .executes(ctx -> setSpirituality(ctx.getSource(), EntityArgument.getPlayers(ctx, "players"),
                                        StringArgumentType.getString(ctx, "amount"))))));

        dispatcher.register(Commands.literal("sequence")
                .executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    String pathway = SoulCore.getPathway(player);
                    if (AbilityGuide.PATHWAYS.containsKey(pathway)) {
                        PacketHandler.sendToPlayer(COpenGuidePacket.of(player, pathway), player);
                    } else {
                        ctx.getSource().sendSuccess(() -> info(player), false);
                    }
                    return 1;
                })
                // /sequence info
                .then(Commands.literal("info")
                        .executes(ctx -> {
                            Player player = ctx.getSource().getPlayerOrException();
                            ctx.getSource().sendSuccess(() -> info(player), false);
                            return 1;
                        }))

                // /sequence advance
                .then(Commands.literal("advance")
                        .executes(ctx -> Digestion.advance(ctx.getSource().getPlayerOrException()) == Digestion.Result.ADVANCED ? 1 : 0))

                // /sequence digestion <player> <0-100>
                .then(Commands.literal("digestion")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("percent", FloatArgumentType.floatArg(0, 100))
                                        .executes(ctx -> {
                                            Player player = EntityArgument.getPlayer(ctx, "player");
                                            SoulCore.setDigestion(player, FloatArgumentType.getFloat(ctx, "percent"));
                                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                                    "message.circle_of_inevitability.sequence.digestion_set", Digestion.percent(player)), false);
                                            return 1;
                                        }))))

                // /sequence pathway <player> "<Pathway name>"
                .then(Commands.literal("pathway")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("pathway_name", StringArgumentType.string())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                PATHWAYS.stream().map(name -> "\"" + name + "\""), builder))
                                        .executes(ctx -> {
                                            Player player = EntityArgument.getPlayer(ctx, "player");
                                            SoulCore.setPathway(player, PathwayNames.current(StringArgumentType.getString(ctx, "pathway_name")));
                                            ctx.getSource().sendSuccess(() -> Component.translatable("message.circle_of_inevitability.sequence.pathway_set", SoulCore.getPathway(player)), false);
                                            return 1;
                                        }))))

                // /sequence set <player> <0-9>
                .then(Commands.literal("set")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("sequence", IntegerArgumentType.integer(Beyonder.STRONGEST_SEQUENCE, Beyonder.WEAKEST_SEQUENCE))
                                        .executes(ctx -> {
                                            Player player = EntityArgument.getPlayer(ctx, "player");
                                            SoulCore.setSequence(player, IntegerArgumentType.getInteger(ctx, "sequence"));
                                            ctx.getSource().sendSuccess(() -> Component.translatable("message.circle_of_inevitability.sequence.sequence_set", SoulCore.getSequence(player)), false);
                                            return 1;
                                        }))))

                // /sequence spirituality <player> <amount>
                .then(Commands.literal("spirituality")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                        .executes(ctx -> {
                                            Player player = EntityArgument.getPlayer(ctx, "player");
                                            SoulCore.setSpiritualityQuietly(player, FloatArgumentType.getFloat(ctx, "amount"));
                                            ctx.getSource().sendSuccess(() -> Component.translatable("message.circle_of_inevitability.sequence.spirituality_set", SoulCore.getSpirituality(player)), false);
                                            return 1;
                                        }))))
        );
    }

    /** "100" is that much spirituality, "50%" is that share of each player's own maximum. Both stay within 0..max. */
    private static int setSpirituality(CommandSourceStack source, Collection<ServerPlayer> players, String text) {
        var matcher = AMOUNT.matcher(text.trim());
        if (!matcher.matches()) {
            source.sendFailure(Component.translatable("message.circle_of_inevitability.sequence.spirituality_invalid", text));
            return 0;
        }
        float number = Float.parseFloat(matcher.group(1));
        boolean percent = !matcher.group(2).isEmpty();
        for (ServerPlayer player : players) {
            float max = Beyonder.maxSpirituality(player);
            float set = SoulCore.setSpiritualityQuietly(player, percent ? max * (number / 100f) : number);
            source.sendSuccess(() -> Component.translatable("message.circle_of_inevitability.sequence.spirituality_set_for",
                    player.getDisplayName(), Math.round(set), Math.round(max)), true);
        }
        return players.size();
    }

    private static Component info(Player player) {
        return Component.translatable("message.circle_of_inevitability.sequence.info",
                SoulCore.getPathway(player), SoulCore.getSequence(player), Digestion.percent(player),
                SoulCore.getSpirituality(player), Beyonder.maxSpirituality(player));
    }
}
