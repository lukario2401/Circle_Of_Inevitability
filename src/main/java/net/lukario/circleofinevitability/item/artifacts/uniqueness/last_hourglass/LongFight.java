package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawGlass;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Long Fight (part 3): time works for the hourglass, not for whoever fights its holder. Always on, sealed too.
 *
 *   LONG_SLOWS_AT     the foe slows (status/Tempo), for as long as the fight with it lasts
 *   LONG_RUSTS_AT     its gear rusts: whatever it wears and holds wears thin second by second (never through), and its armour and
 *                     blows weaken with it, more each second for RUST_FULL_SECONDS. So do those of a foe without any gear
 *   LONG_OLD_AGE_AT   Old Age, the Second Law Pathway's own (SecondLawGlass): once in a fight with one foe, and never on the
 *                     same one again within LONG_OLD_AGE_AGAIN seconds
 *
 * The seconds are Hours.foughtFor, each foe's own. Asleep in the inventory every step takes twice as long (LastHourglass.power),
 * and so it takes longer the further a foe's Sequence stands above the holder's (SequenceGap). A boss is slowed and rusted half
 * as much, and Old Age treats it as the Pathway does: half, and it never drops dead of it. Nothing slows a God of Decay.
 *
 * When the fight with a foe is over (its count in Hours is lost, the holder dies, leaves or puts the glass away) all of it is
 * taken back: speed, armour, strength, its years and the rust on a mob's gear. A player's gear has really worn, at most
 * RUST_PLAYER_MOST of each piece and never through. The Rot of Old Age stays, as all Rot does.
 */
public final class LongFight implements UniquenessBoon {

    static final String NAME = "last_hourglass_long_fight";
    private static final String AGED = "circle_of_inevitability_hourglass_aged";
    private static final Identifier RUST = Physique.id("last_hourglass_rust");
    /** A little more than the second until the next beat. */
    private static final int HOLDS = 30;

    /** What one piece of a foe's gear has lost to rust. */
    private static final class Piece {
        final ItemStack stack;
        int lost;

        Piece(ItemStack stack) {
            this.stack = stack;
        }
    }

    /** One foe worn down by one holder. */
    private static final class Worn {
        final LivingEntity foe;
        final Map<EquipmentSlot, Piece> gear = new EnumMap<>(EquipmentSlot.class);
        boolean slowed, aged, ages;
        int rust;                                                                       // seconds of it

        Worn(LivingEntity foe) {
            this.foe = foe;
        }
    }

    private static final Map<UUID, Map<UUID, Worn>> WORN = new HashMap<>();

    @Override
    public Component describe() {
        return Component.literal("Long Fight: a foe you have fought for " + HourglassTuning.LONG_SLOWS_AT + " seconds slows, at "
                + HourglassTuning.LONG_RUSTS_AT + " its gear rusts, at " + HourglassTuning.LONG_OLD_AGE_AT + " it grows old.");
    }

    // =========================
    // The steps
    // =========================

    /** How many seconds this foe has been fought, as Long Fight counts them. */
    static double lasted(ServerPlayer player, LivingEntity foe) {
        double seconds = Hours.foughtFor(player, foe) / 20.0 * LastHourglass.power(player);
        return seconds * SequenceGap.scale(Math.min(0, SequenceGap.of(player, foe)));
    }

    @Override
    public void second(Wielder wielder) {
        ServerPlayer player = wielder.player();
        Map<UUID, Worn> worn = WORN.get(player.getUUID());
        List<LivingEntity> foes = Hours.foes(player);
        if (worn == null && foes.isEmpty()) return;
        if (worn == null) WORN.put(player.getUUID(), worn = new HashMap<>());
        Set<UUID> still = new HashSet<>();
        for (LivingEntity foe : foes) {
            double seconds = lasted(player, foe);
            if (seconds < HourglassTuning.LONG_SLOWS_AT) continue;
            still.add(foe.getUUID());
            Worn one = worn.get(foe.getUUID());
            if (one == null || one.foe != foe) {
                if (one != null) letGo(player, one);
                worn.put(foe.getUUID(), one = new Worn(foe));
            }
            slows(player, one);
            if (seconds >= HourglassTuning.LONG_RUSTS_AT) rusts(player, one);
            else unrust(one);
            if (seconds >= HourglassTuning.LONG_OLD_AGE_AT) ages(player, one);
        }
        worn.values().removeIf(one -> {
            if (still.contains(one.foe.getUUID())) return false;
            letGo(player, one);
            return true;
        });
        if (worn.isEmpty()) WORN.remove(player.getUUID());
    }

    private static void slows(ServerPlayer player, Worn one) {
        if (!SecondLawGlass.isUnslowed(one.foe))
            Tempo.apply(one.foe, NAME, HourglassFoes.isBoss(one.foe) ? (1 + HourglassTuning.LONG_SLOW) / 2 : HourglassTuning.LONG_SLOW, HOLDS);
        if (one.slowed) return;
        one.slowed = true;
        HourglassFx.longFightSlows(player, one.foe);
    }

    private static void rusts(ServerPlayer player, Worn one) {
        if (one.rust++ == 0) HourglassFx.longFightRusts(player, one.foe);
        double share = Math.min(1, one.rust / (double) Math.max(1, HourglassTuning.RUST_FULL_SECONDS)) * (HourglassFoes.isBoss(one.foe) ? .5 : 1);
        double armor = -HourglassTuning.RUST_ARMOR * share;
        Physique.keep(one.foe, Attributes.ARMOR, RUST, armor, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
        Physique.keep(one.foe, Attributes.ARMOR_TOUGHNESS, RUST, armor, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
        Enfeebled.apply(one.foe, NAME, (float) (HourglassTuning.RUST_BLOWS * share), HOLDS);
        for (EquipmentSlot slot : EquipmentSlot.values()) wear(one, slot);
    }

    /** One more second of rust on one piece: it wears thin and never breaks. */
    private static void wear(Worn one, EquipmentSlot slot) {
        ItemStack stack = one.foe.getItemBySlot(slot);
        if (stack.isEmpty() || !stack.isDamageableItem()) return;
        Piece piece = one.gear.get(slot);
        if (piece == null || piece.stack != stack) one.gear.put(slot, piece = new Piece(stack));
        boolean real = one.foe instanceof Player;
        int whole = stack.getMaxDamage();
        int more = Math.max(1, Math.round(whole * (real ? HourglassTuning.RUST_PLAYER_GEAR : HourglassTuning.RUST_GEAR)));
        if (real) more = Math.min(more, Math.round(whole * HourglassTuning.RUST_PLAYER_MOST) - piece.lost);
        more = Math.min(more, whole - 1 - stack.getDamageValue());
        if (more <= 0) return;
        piece.lost += more;
        stack.setDamageValue(stack.getDamageValue() + more);
    }

    private static void ages(ServerPlayer player, Worn one) {
        if (one.aged || Timers.active(one.foe, AGED)) return;
        one.aged = true;                                                                // once in this fight, whatever comes of it
        if (!SecondLawGlass.oldAge(player, one.foe)) return;                            // it ages already, or nothing decays it
        one.ages = true;
        Timers.start(one.foe, AGED, HourglassTuning.LONG_OLD_AGE_AGAIN * 20);
        HourglassFx.longFightOldAge(player, one.foe, SecondLawGlass.oldAgeTicks());
    }

    // =========================
    // The end of it
    // =========================

    private static void unrust(Worn one) {
        if (one.rust == 0) return;
        one.rust = 0;
        Physique.remove(one.foe, Attributes.ARMOR, RUST);
        Physique.remove(one.foe, Attributes.ARMOR_TOUGHNESS, RUST);
        Enfeebled.remove(one.foe, NAME);
        if (!(one.foe instanceof Player)) one.gear.forEach((slot, piece) -> {
            if (one.foe.getItemBySlot(slot) == piece.stack) piece.stack.setDamageValue(Math.max(0, piece.stack.getDamageValue() - piece.lost));
        });
        if (!(one.foe instanceof Player)) one.gear.clear();                             // a player's cap holds for the whole fight
    }

    private static void letGo(ServerPlayer player, Worn one) {
        Tempo.remove(one.foe, NAME);
        unrust(one);
        if (one.ages) SecondLawGlass.endOldAge(one.foe, player);
    }

    /** Every foe of theirs is let go of. */
    static void end(ServerPlayer player) {
        Map<UUID, Worn> worn = WORN.remove(player.getUUID());
        if (worn != null) worn.values().forEach(one -> letGo(player, one));
    }

    /** LastHourglass.onEnd: sealing ends only the unsealed half, and this is none of it. */
    static void ended(ServerPlayer player, LastHourglass.End why) {
        if (why != LastHourglass.End.SEALED) end(player);
    }

    /** Hours.onReset is told of a sealing in the middle of a fight too: then this goes on. */
    static void reset(ServerPlayer player) {
        if (!Hours.inFight(player)) end(player);
    }
}
