package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.HealthTags;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Ask the Night: for a while you see everybody who stands in the dark, through walls too. What is shown grows with the Sequence. */
final class AskTheNight {

    static final int LASTS = 160, FOLLOWS = 2400, EVERY = 10, HORROR = 40;
    static final double REACH = 24, ALWAYS = 128;

    private static final class Asked {
        long until, follows;
        @Nullable UUID one;
        final Set<UUID> felt = new HashSet<>();
        boolean tags;
    }

    private static final Map<UUID, Asked> ASKED = new HashMap<>();

    private AskTheNight() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        if (sequence == 0 && DarknessPathway.isDarkness(player, 0)) {
            boolean off = isAlways(player);
            Kept.choose(player, "ask_the_night", off ? "off" : "on");
            if (off) ends(player);
            player.sendOverlayMessage(Component.literal(off ? "You look away from the night." : "The night shows you everybody."));
            return AbilityWheel.Result.FREE;
        }
        Asked asked = ASKED.computeIfAbsent(player.getUUID(), id -> new Asked());
        asked.until = sl.getGameTime() + DarknessPathway.grownTime(player, 9, LASTS);
        asked.felt.clear();
        if (sequence <= 5 && Spells.aimLiving(player, sl, reach(player), true, one -> one != player) instanceof LivingEntity one) {
            asked.one = one.getUUID();
            SpiritsFx.spiritAt(Eyes.only(player), one.position().subtract(Spells.flatLook(one)), one.getYRot(), Spirits.helper(player, 0), 30, DarknessPathway.tag("follows", one));
            asked.follows = sl.getGameTime() + DarknessPathway.grownTime(player, 5, FOLLOWS);
        }
        NightFx.asksTheNight(Eyes.all(sl), player);
        looks(player, sl, asked, sequence);
        return AbilityWheel.Result.DONE;
    }

    static boolean isAlways(ServerPlayer player) { return DarknessPathway.isDarkness(player, 0) && !Kept.chosen(player, "ask_the_night", "on").equals("off"); }

    static double reach(LivingEntity you) { return DarknessPathway.sequenceOf(you) == 0 ? ALWAYS : DarknessPathway.grownReach(you, 9, REACH); }

    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % EVERY != 0) return;
        Asked asked = ASKED.get(player.getUUID());
        if (asked == null && isAlways(player)) ASKED.put(player.getUUID(), asked = new Asked());
        if (asked == null) return;
        if (isAlways(player)) asked.until = sl.getGameTime() + 20;
        if (asked.until <= sl.getGameTime() && asked.follows <= sl.getGameTime()) ends(player);
        else looks(player, sl, asked, DarknessPathway.sequenceOf(player));
    }

    /** What the night shows this one: somebody in the dark, whom nothing hides (or whom nothing can hide from you any more). */
    static boolean shows(ServerPlayer you, LivingEntity one, int sequence) {
        if (sequence > 0 && LightsOut.light(one) >= 8) return false;
        if (sequence > 6 && BodyKind.of(one) == BodyKind.SPIRIT) return false;
        if (WildSpirits.isWild(one)) return true;
        return sequence <= 2 || !one.isInvisible() && !Concealment.isHidden(one) && !Information.blocked(you, one);
    }

    private static void looks(ServerPlayer you, ServerLevel sl, Asked asked, int sequence) {
        List<LivingEntity> seen = new ArrayList<>();
        if (asked.until > sl.getGameTime())
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(reach(you)), one -> one != you && one.isAlive() && !one.isSpectator()))
                if (one.distanceTo(you) <= reach(you) && shows(you, one, sequence)) seen.add(one);
        if (asked.follows > sl.getGameTime() && asked.one != null && sl.getEntity(asked.one) instanceof LivingEntity one && one.isAlive() && !seen.contains(one)) seen.add(one);
        for (LivingEntity one : seen) {
            boolean hunts = one instanceof Mob mob && LoseTrack.isTargeting(mob, you);
            EntitySight.show(you, one, EVERY + 5);
            NightFx.shows(you, one, hunts, EVERY + 5, DarknessPathway.tag("shown", one));
            if (sequence <= 7 && Sleepers.isAsleep(one) && you.tickCount % 20 < EVERY)
                DreamsFx.dreamLight(Eyes.only(you), one, Sleepers.of(one) instanceof Sleepers.Sleep sleep && !sleep.dreams.isEmpty() ? sleep.dreams.getLast() : null, you, 25, DarknessPathway.tag("light", one));
            if (sequence <= 4 && one instanceof Mob mob && mob.getTarget() != null) NightFx.intent(you, one, mob.getTarget());
            if (sequence <= 3 && Spells.isEnemy(you, one) && !isAlways(you) && asked.felt.add(one.getUUID())) Moods.horror(you, one, HORROR);
        }
        if (sequence <= 8 && you.tickCount % 20 < EVERY) {
            asked.tags = true;
            HealthTags.keepOnly(you, seen.stream().filter(one -> !(one instanceof Player)).toList());
        }
        LivingEntity aimed = Spells.aimLiving(you, sl, reach(you), true, seen::contains);
        if (aimed != null && sequence <= 8) you.sendOverlayMessage(Component.literal(says(aimed, sequence)));
    }

    /** One line about the one you look at. */
    static String says(LivingEntity one, int sequence) {
        StringBuilder text = new StringBuilder(one.getName().getString()).append(": ").append((int) Math.ceil(one.getHealth())).append(" of ").append((int) Math.ceil(one.getMaxHealth())).append(" health");
        if (sequence <= 7 && Sleepers.isAsleep(one)) {
            Sleepers.Sleep sleep = Sleepers.of(one);
            text.append(", asleep").append(sleep == null || sleep.dreams.isEmpty() ? "" : ", dreams of " + sleep.dreams.getLast().title);
        }
        if (sequence <= 6 && Madness.get(one) > 0) text.append(", its mind gives way");
        if (sequence <= 1 && Misfortune.level(one) > 0) text.append(", Misfortune ").append(Misfortune.level(one));
        return text.toString();
    }

    private static void ends(ServerPlayer player) {
        Asked asked = ASKED.remove(player.getUUID());
        if (asked != null && asked.tags) HealthTags.clear(player);
    }

    static boolean isAsking(LivingEntity who) { return ASKED.containsKey(who.getUUID()); }

    static void forget(UUID who) { ASKED.remove(who); }

    static void stops() { ASKED.clear(); }
}
