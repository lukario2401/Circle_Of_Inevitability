package net.lukario.circleofinevitability.item.artifacts.door;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * /doorseen (operators): look at and change what the Door remembers for you, to try it without waiting for casts.
 *
 *   /doorseen                         what you have seen (and what the Door would not open)
 *   /doorseen learn <ability id>      as if you had seen it (TAB lists the ids: "key/Key Of Stars/1/false", "wheel/...")
 *   /doorseen learnall                every ability of every Pathway
 *   /doorseen cast <ability id>       a deliberate cast (R)
 *   /doorseen wild <strength> <id>    a wild cast at this strength (0.05 .. 1)
 *   /doorseen forget <ability id>     /doorseen forgetall
 */
final class DoorSeenCommand {

    private DoorSeenCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("doorseen")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(DoorSeenCommand::list)
                .then(Commands.literal("learn").then(Commands.argument("id", StringArgumentType.greedyString())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(DoorSeen.catalog().keySet(), builder))
                        .executes(DoorSeenCommand::learn)))
                .then(Commands.literal("learnall").executes(DoorSeenCommand::learnAll))
                .then(Commands.literal("cast").then(Commands.argument("id", StringArgumentType.greedyString())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(knownIds(ctx), builder))
                        .executes(ctx -> cast(ctx, 1f))))
                .then(Commands.literal("wild").then(Commands.argument("strength", FloatArgumentType.floatArg(0.05f, 1f))
                        .then(Commands.argument("id", StringArgumentType.greedyString())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(knownIds(ctx), builder))
                                .executes(ctx -> cast(ctx, FloatArgumentType.getFloat(ctx, "strength"))))))
                .then(Commands.literal("forget").then(Commands.argument("id", StringArgumentType.greedyString())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(knownIds(ctx), builder))
                        .executes(DoorSeenCommand::forget)))
                .then(Commands.literal("forgetall").executes(DoorSeenCommand::forgetAll)));
    }

    private static List<String> knownIds(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        return player == null ? List.of() : DoorSeen.seen(player).stream().map(DoorSeen.Seen::abilityId).toList();
    }

    private static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        List<DoorSeen.Seen> seen = DoorSeen.seen(player);
        List<DoorSeen.Sealed> sealed = DoorSeen.sealed(player);
        StringBuilder text = new StringBuilder("The Door remembers " + seen.size() + " of " + DoorSeen.catalogSize() + " abilities");
        text.append(DoorUniqueness.carried(player) ? " (you carry it)." : " (you do not carry it: nothing new is learned).");
        for (DoorSeen.Seen s : seen) text.append("\n- ").append(s.label()).append(" · ").append(DoorSeen.detail(player, s));
        if (!sealed.isEmpty()) {
            text.append("\nSeen but sealed:");
            for (DoorSeen.Sealed s : sealed) text.append("\n- ").append(s.name().getString()).append(" (").append(s.why()).append(")");
        }
        ctx.getSource().sendSuccess(() -> Component.literal(text.toString()), false);
        return seen.size();
    }

    private static int learn(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(ctx, "id");
        AbilityCatalog.Power power = DoorSeen.catalog().get(id);
        if (power == null) {
            ctx.getSource().sendFailure(Component.literal("No copyable ability has the id " + id + "."));
            return 0;
        }
        boolean learned = DoorSeen.learn(player, power.cast(), null);
        ctx.getSource().sendSuccess(() -> Component.literal((learned ? "The Door now remembers " : "Seen once more: ") + power.name()), false);
        return 1;
    }

    private static int learnAll(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        int count = 0;
        for (AbilityCatalog.Power power : DoorSeen.catalog().values()) if (DoorSeen.learn(player, power.cast(), null)) count++;
        int learned = count;
        ctx.getSource().sendSuccess(() -> Component.literal("The Door learned " + learned + " abilities; it remembers "
                + DoorSeen.count(player) + "."), false);
        return learned;
    }

    private static int cast(CommandContext<CommandSourceStack> ctx, float strength) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(ctx, "id");
        boolean went = DoorSeen.find(player, id).map(s -> DoorSeen.cast(player, s, strength, strength >= 1f)).orElse(false);
        if (!went) ctx.getSource().sendFailure(Component.literal("It did not go off."));
        return went ? 1 : 0;
    }

    private static int forget(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(ctx, "id");
        boolean known = DoorSeen.forget(player, id);
        ctx.getSource().sendSuccess(() -> Component.literal(known ? "Forgotten." : "The Door did not remember that."), false);
        return known ? 1 : 0;
    }

    private static int forgetAll(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        int count = DoorSeen.forgetAll(player);
        ctx.getSource().sendSuccess(() -> Component.literal("The Door forgot " + count + " entries."), false);
        return count;
    }
}
