package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.SequenceGap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

/**
 * Under the Table, the R tap of the Mist Sphere: ChaosMistKeys aims (ChaosMistTuning.UNDER_THE_TABLE_RANGE), takes the
 * item in your other hand (ChaosMist.offered) and calls Hooks.underTheTable, set to offer(...) here in ChaosMistWiring.
 * Contracts decides and makes the deal; this says how it went and shows it (a thread of mist between your hand and the
 * mob, a chime for a deal, smoke for a refusal, a sneer for a swindle).
 */
public final class UnderTheTable {
    private UnderTheTable() {}

    /** The hook: 'player' offers 'stack' to 'target'. True when something changed hands (a deal, a renewal, a swindle). */
    public static boolean offer(ServerPlayer player, LivingEntity target, ItemStack stack) {
        if (!(player.level() instanceof ServerLevel sl)) return false;
        if (!(target instanceof Mob mob)) {
            player.sendOverlayMessage(Component.literal(target.getDisplayName().getString() + " cannot be dealt with."));
            return false;
        }
        String what = stack.getHoverName().getString();
        ChaosMistFx.offer(player, mob, stack.copy());                // the item floats over (part 9's look)
        Contracts.Offer offer = Contracts.offer(player, mob, stack);
        say(player, sl, mob, offer, what);
        return offer.terms().result() != Contracts.Result.REFUSED;
    }

    private static void say(ServerPlayer player, ServerLevel sl, Mob mob, Contracts.Offer offer, String what) {
        Contracts.Terms terms = offer.terms();
        String name = mob.getDisplayName().getString();
        String items = terms.taken() + " " + what;
        switch (terms.result()) {
            case DEAL -> {
                Contract contract = offer.contract();
                if (contract == null) return;
                int seconds = (contract.ticksLeft(sl.getGameTime()) + 19) / 20;
                String line = name + " takes " + items + ". " + contract.kind().label
                        + (offer.renewed() ? " renewed" : "") + ": " + time(seconds) + "." + standing(player, mob);
                player.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.GRAY));
                if (terms.hiddenCost())
                    player.sendSystemMessage(Component.literal("Something in the deal was not as it seemed. Your Hex grows.")
                            .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
                // its seal and sound: ChaosMistFx.deal (Contracts.onMade)
            }
            case CAUGHT -> {
                Contract contract = offer.contract();
                if (contract == null) return;
                int seconds = (contract.ticksLeft(sl.getGameTime()) + 19) / 20;
                player.sendSystemMessage(Component.literal(name + " tries to swindle you, but it stands no higher than you."
                        + " The mist turns on it. You keep your " + what + ", and it is bound: "
                        + contract.kind().label + " for nothing, " + time(seconds) + "." + standing(player, mob))
                        .withStyle(ChatFormatting.GOLD));
            }
            case SWINDLED -> {
                player.sendSystemMessage(Component.literal(name + " takes " + items + " and gives nothing back. A swindler.")
                        .withStyle(ChatFormatting.DARK_RED));
                // its look and sound: ChaosMistFx.swindled (Contracts.onSwindled)
            }
            case REFUSED -> {
                Contracts.Refusal why = terms.refusal();
                String line = name + ": " + (why == null ? "No deal." : why.message);
                if (why == Contracts.Refusal.TOO_LITTLE || why == Contracts.Refusal.HAGGLED)
                    line += " It wants about " + Math.round(terms.price()) + " worth.";
                player.sendOverlayMessage(Component.literal(line));
                ChaosMistFx.refused(player, mob);
            }
        }
    }

    /** " You stand 3 Sequences above it." (or nothing when level). */
    static String standing(ServerPlayer player, Mob mob) {
        int gap = Contracts.gap(player, mob);
        if (gap == 0) return "";
        return " You stand " + SequenceGap.label(gap) + " it.";
    }

    /** "45 s", "2 min 30 s". */
    static String time(int seconds) {
        if (seconds < 60) return seconds + " s";
        int minutes = seconds / 60, rest = seconds % 60;
        return minutes + " min" + (rest == 0 ? "" : " " + rest + " s");
    }
}
