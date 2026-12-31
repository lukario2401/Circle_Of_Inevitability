package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityList;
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
 * /beyonder: Pathway, Sequence, digestion and spirituality (docs/SEQUENCES.md).
 * The setters need op level 2 like the old /soul setters; info and advance are for everyone.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public class SequenceCommands {

    /** The Pathway names exactly as the classes check them, each its Sequence 0 (what they were called before: PathwayNames). */
    public static final List<String> PATHWAYS = List.of(
            "Abyss", "Mother", "Visionary", "Sun", "White Tower", "Wanderer", "Error", "Justiciar", "Miracle Invoker", "Frenzied Mage", "Ferry Man",
            "Red Priest", "Demoness", "Profane Presbyter", "Moon", "Twilight Giant", "Left Hand Of Decay", "Servant Of Concealment",
            "Tyrant", "Chained", "Duke Of Entropy", "Hermit", "Paragon", "Condenser", "Planeswalker", "Wheel Of Fortune", "Sublunary Eye", "Death", "Hanged Man", "Eternal Aeon", "Chaos Mist", "Eternal Edict", "Second Law", "Everlasting", "Tail Devourer", "Chaos Primogenitor", "Patriarch", "Black Emperor", "Door", "Darkness", "Fool");

    /** A plain number, optionally followed by '%'. */
    private static final Pattern AMOUNT = Pattern.compile("(\\d+(?:\\.\\d+)?|\\.\\d+)\\s*(%?)");

    @SubscribeEvent
    public static void onRegisterSequenceCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("beyonder")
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
                // /beyonder info
                .then(Commands.literal("info")
                        .executes(ctx -> {
                            Player player = ctx.getSource().getPlayerOrException();
                            ctx.getSource().sendSuccess(() -> info(player), false);
                            return 1;
                        }))

                // /beyonder advance: what the next Sequence still needs
                .then(Commands.literal("advance")
                        .executes(ctx -> {
                            Digestion.showChecklist(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))

                // /beyonder permission [<id> on|off]: what nobody does near you without your permission
                .then(Commands.literal("permission")
                        .executes(ctx -> permissions(ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("permission", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Permissions.of(ctx.getSource().getPlayerOrException()).stream().map(Permissions.Permission::id), builder))
                                .then(Commands.literal("on").executes(ctx -> permission(ctx.getSource(), StringArgumentType.getString(ctx, "permission"), true)))
                                .then(Commands.literal("off").executes(ctx -> permission(ctx.getSource(), StringArgumentType.getString(ctx, "permission"), false)))))

                // /beyonder memory, /beyonder words on|off: what a Fool remembers, and whether their words come true
                .then(Commands.literal("memory").executes(ctx -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolMemory.shows(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("words")
                        .then(Commands.literal("on").executes(ctx -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPrayers.words(ctx.getSource().getPlayerOrException(), true) ? 1 : 0))
                        .then(Commands.literal("off").executes(ctx -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPrayers.words(ctx.getSource().getPlayerOrException(), false) ? 1 : 0)))

                // /beyonder answer: what waits for your answer (menu/Asked)
                .then(Commands.literal("answer").executes(ctx -> net.lukario.circleofinevitability.menu.Asked.show(ctx.getSource().getPlayerOrException())))

                // /beyonder digestion <player> <0-100>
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

                // /beyonder pathway <player> "<Pathway name>"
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

                // /beyonder sequence <player> <0-9>
                .then(Commands.literal("sequence")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("sequence", IntegerArgumentType.integer(Beyonder.STRONGEST_SEQUENCE, Beyonder.WEAKEST_SEQUENCE))
                                        .executes(ctx -> {
                                            Player player = EntityArgument.getPlayer(ctx, "player");
                                            SoulCore.setSequence(player, IntegerArgumentType.getInteger(ctx, "sequence"));
                                            ctx.getSource().sendSuccess(() -> Component.translatable("message.circle_of_inevitability.sequence.sequence_set", SoulCore.getSequence(player)), false);
                                            return 1;
                                        }))))

                // /beyonder spirituality <players> <amount | percent%>
                .then(Commands.literal("spirituality")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("players", EntityArgument.players())
                                // greedy, because an unquoted word argument stops at '%'
                                .then(Commands.argument("amount", StringArgumentType.greedyString())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(List.of("100%", "50%", "0", "100"), builder))
                                        .executes(ctx -> setSpirituality(ctx.getSource(), EntityArgument.getPlayers(ctx, "players"),
                                                StringArgumentType.getString(ctx, "amount"))))))
        );
    }

    /** A list: a click switches one. */
    private static int permissions(ServerPlayer player) {
        List<Permissions.Permission> all = Permissions.of(player);
        if (all.isEmpty()) {
            player.sendSystemMessage(Component.literal("You hold no authority yet."));
            return 0;
        }
        all.stream().filter(one -> one.isAllowed() && Permissions.isOn(player, one)).max(java.util.Comparator.comparingDouble(one -> one.reach(player))).ifPresent(one -> one.show(player));
        AbilityList list = AbilityList.create("permissions").title("Your Permissions").hint("A click switches one on or off");
        for (Permissions.Permission one : all) {
            boolean on = Permissions.isSwitchedOn(player, one);
            list.row("ability_menus/" + one.pathway().toLowerCase(java.util.Locale.ROOT).replace(' ', '_') + "_pathway/permission_" + one.id(), one.title(),
                    !one.isAllowed() ? "off on this server" : on ? "on, within " + Math.round(one.reach(player)) + " blocks" : "off").description(one.text()).marked(on && one.isAllowed()).locked(!one.isAllowed());
        }
        list.onPick((you, picks) -> {
            if (picks.isEmpty()) return;
            Permissions.Permission one = all.get(picks.getFirst());
            Permissions.turn(you, one, !Permissions.isSwitchedOn(you, one));
            permissions(you);
        }).open(player);
        return all.size();
    }

    private static int permission(CommandSourceStack source, String id, boolean on) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        for (Permissions.Permission one : Permissions.of(player)) if (one.id().equals(id)) {
            Permissions.turn(player, one, on);
            source.sendSuccess(() -> Component.literal("Your Permission of " + one.title() + " is " + (!one.isAllowed() ? "off on this server." : on ? "on, within " + Math.round(one.reach(player)) + " blocks." : "off.")), false);
            return 1;
        }
        source.sendFailure(Component.literal("You do not hold that authority."));
        return 0;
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
