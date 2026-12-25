package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.UseWard;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Obsolete (part 3, unsealed, from Dusk on): what an enemy has used on the holder OBSOLETE_AFTER times is too old to work on
 * them for OBSOLETE_SECONDS. Then the count starts anew.
 *
 * A thing is an ability, by its id, or the kind of a blow: the weapon in the hand, bare hands, an arrow (WhatHit.Use.id). It is
 * counted once for each use that reaches them, stopped by something else or not, and for each enemy alone: a zombie that has
 * hit three times is harmless for a minute, the one beside it is not. The third use still works. The count starts at Dusk.
 *
 * On a boss, and the further a foe's Sequence stands above the holder's, it is not whole: OBSOLETE_BOSS of it still gets
 * through, or OBSOLETE_GAP for each Sequence, OBSOLETE_GAP_MOST at most (the greater of the two). Stopping it is combat/UseWard's.
 *
 * No bar and no countdown: one line of text and HourglassFx.obsolete when something grows old, obsoleteHit when it is tried again.
 */
public final class Obsolete implements UniquenessBoon, UseWard.Ward {

    /** The look of a try in vain at most this often for each foe (ticks). */
    private static final int LOOK_EVERY = 10;

    private static final class Thing {
        int uses;
        long until;
    }

    private static final class Foe {
        final Map<String, Thing> things = new HashMap<>();
        long looked = Long.MIN_VALUE;
    }

    private static final PlayerMap<Map<UUID, Foe>> FOES =
            PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    @Override
    public int minLevel() {
        return LastHourglass.UNSEALED;
    }

    @Override
    public Component describe() {
        return Component.literal("Obsolete (Dusk): what an enemy has used on you " + HourglassTuning.OBSOLETE_AFTER
                + " times, an ability or a weapon, stops working on you for " + HourglassTuning.OBSOLETE_SECONDS + " seconds.");
    }

    @Override
    public boolean guards(LivingEntity victim) {
        return victim instanceof ServerPlayer player && Hours.atLeast(player, Hours.Hour.DUSK);
    }

    @Override
    public float through(LivingEntity victim, LivingEntity by, WhatHit.Use use) {
        if (!(victim instanceof ServerPlayer player) || !isObsolete(player, by, use.id())) return 1;
        long now = player.level().getGameTime();
        Foe foe = FOES.get(player).get(by.getUUID());
        if (now - LOOK_EVERY >= foe.looked) {
            foe.looked = now;
            HourglassFx.obsoleteHit(player, by);
        }
        return leaves(player, by);
    }

    @Override
    public void reached(LivingEntity victim, LivingEntity by, WhatHit.Use use, float through) {
        if (!(victim instanceof ServerPlayer player) || !HourglassFoes.isFoe(player, by) || isObsolete(player, by, use.id())) return;
        Thing thing = FOES.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).computeIfAbsent(by.getUUID(), id -> new Foe())
                .things.computeIfAbsent(use.id(), id -> new Thing());
        if (thing.until != 0) {                                                         // its minute is over: anew
            thing.until = 0;
            thing.uses = 0;
        }
        if (++thing.uses < HourglassTuning.OBSOLETE_AFTER) return;
        thing.until = player.level().getGameTime() + HourglassTuning.OBSOLETE_SECONDS * 20L;
        HourglassFx.obsolete(player, by);
        Spells.tell(player, Component.literal((leaves(player, by) > 0 ? "Too old to do much to you any more: " : "Too old to work on you any more: ")
                + use.name() + " (" + by.getDisplayName().getString() + ")").withStyle(ChatFormatting.GRAY));
    }

    /** Whether this thing of theirs does not work on the player now. */
    static boolean isObsolete(ServerPlayer player, LivingEntity by, String id) {
        Map<UUID, Foe> foes = FOES.get(player);
        Foe foe = foes == null ? null : foes.get(by.getUUID());
        Thing thing = foe == null ? null : foe.things.get(id);
        return thing != null && thing.until > player.level().getGameTime();
    }

    /** How often it has been used on them since the count began. */
    static int uses(ServerPlayer player, LivingEntity by, String id) {
        Map<UUID, Foe> foes = FOES.get(player);
        Foe foe = foes == null ? null : foes.get(by.getUUID());
        Thing thing = foe == null ? null : foe.things.get(id);
        return thing == null ? 0 : thing.uses;
    }

    /** What an obsolete thing of this one still does to them (0: nothing). */
    static float leaves(ServerPlayer player, LivingEntity by) {
        int above = Math.max(0, -SequenceGap.of(player, by));
        return Math.max(HourglassFoes.isBoss(by) ? HourglassTuning.OBSOLETE_BOSS : 0,
                Math.min(HourglassTuning.OBSOLETE_GAP_MOST, HourglassTuning.OBSOLETE_GAP * above));
    }

    /** Everything they have grown used to is new again. */
    static void forget(ServerPlayer player) {
        FOES.remove(player);
    }

    /** For game tests: this much of the minute has gone by for all that is obsolete to them. */
    static void pass(ServerPlayer player, int ticks) {
        Map<UUID, Foe> foes = FOES.get(player);
        if (foes != null) for (Foe foe : foes.values()) for (Thing thing : foe.things.values()) if (thing.until != 0) thing.until -= ticks;
    }
}
