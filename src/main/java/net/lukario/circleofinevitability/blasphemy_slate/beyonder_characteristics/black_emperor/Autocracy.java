package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Key 7, Emperor (Sequence 0): One Rule for Everyone and Out of All Order. */
final class Autocracy {

    static final int RULES = 400, SHAKES = 300, MOST = 32, FROM = 15;
    static final double ALL = 48, FAR = 64, ENTROPY = 30;
    /** What is about a place, about you or about everybody already: it does not happen once more for each of them. */
    private static final Set<String> ONCE = Set.of("general_disorder", "bring_the_house_down", "majesty", "have_a_seat", "stature", "mythical_form", "demarcate", "magnify", "turn_it_aside",
            "open_and_shut", "everyone_has_a_price", "one_hand_washes_the_other", "frenzy", "pass_it_on", "wrong_address", "fifty_fifty");

    private record Shaken(LivingEntity you, ServerLevel sl, Vec3 at, long until) {}

    private static final Map<UUID, Long> ONE_RULE = new HashMap<>();
    private static final Map<UUID, Shaken> SHAKEN = new HashMap<>();
    private static boolean repeating;

    private Autocracy() {}

    // ---------- One Rule for Everyone ----------

    static AbilityWheel.Result oneRule(ServerPlayer you, ServerLevel sl) {
        ONE_RULE.put(you.getUUID(), sl.getGameTime() + RULES);
        HudTimer.show(you, "black_emperor_one_rule", "One rule", RULES, BlackEmperorPathway.GOLD & 0xFFFFFF);
        BlackEmperorFx.around(sl, BlackEmperorFx.run("one_rule", 40), you, .4);
        BlackEmperorSounds.play(sl, you.position(), BlackEmperorSounds.THROAT, 1.4f, .7f);
        return AbilityWheel.Result.DONE;
    }

    static boolean rules(LivingEntity you) { return !ONE_RULE.isEmpty() && ONE_RULE.getOrDefault(you.getUUID(), 0L) > you.level().getGameTime(); }

    /** Something of keys 3 to 6 has just happened to one of them: now it happens to the others. */
    static void casts(ServerPlayer you, ServerLevel sl, AbilityWheel wheel, AbilityWheel.Entry entry) {
        if (repeating || !rules(you) || ONCE.contains(entry.key())) return;
        LivingEntity one = Spells.aimedNow(you);
        if (one == null) return;
        repeating = true;
        try {
            int done = 0;
            for (LivingEntity other : Spells.enemiesAround(you, sl, you.position(), ALL)) {
                if (other == one || !other.isAlive() || ++done > MOST) continue;
                Spells.aimingAt(you, other, () -> wheel.again(you, entry));
                line(sl, one, other);
            }
        } finally {
            repeating = false;
        }
    }

    static boolean isRepeating() { return repeating; }

    private static void line(ServerLevel sl, LivingEntity from, LivingEntity to) {
        Vec3 a = from.getBoundingBox().getCenter(), way = to.getBoundingBox().getCenter().subtract(a);
        double far = way.length();
        if (far < .5) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z)), pitch = (float) -Math.toDegrees(Math.asin(way.y / far));
        ParticleShapes.model(sl, BlackEmperorModels.of("one_rule_line").glow().scale(1, 1, (float) far).lifetime(12).fade(1, 6), a, yaw, pitch, 0f);
    }

    // ---------- Out of All Order ----------

    static AbilityWheel.Result outOfAllOrder(LivingEntity you, ServerLevel sl) {
        Vec3 at = you.position();
        SHAKEN.put(you.getUUID(), new Shaken(you, sl, at, sl.getGameTime() + SHAKES));
        BlackEmperorFx.at(sl, BlackEmperorFx.run("all_order_out", 60), at, you.getYRot());
        BlackEmperorSounds.play(sl, at, BlackEmperorSounds.OUT_OF_TUNE, 3f, .4f);
        Spells.sound(sl, at, SoundEvents.GLASS_BREAK, 2f, .5f);
        for (LivingEntity one : Spells.enemiesAround(you, sl, at, FAR)) {
            shakes(you, one);
            if (one.isAlive()) EntropyMeter.add(you, one, ENTROPY);
        }
        ends(you, sl, at);
        return AbilityWheel.Result.DONE;
    }

    private static void shakes(LivingEntity you, LivingEntity one) {
        double missing = FROM - DisorderMeter.of(one), reaches = DisorderMeter.reaches(you, one);
        if (missing > 0) DisorderMeter.add(you, one, missing * (Math.min(1, reaches / .85)) / Math.max(.1, reaches));
    }

    /** Every field, law, creed and contract, on every side. */
    private static void ends(LivingEntity you, ServerLevel sl, Vec3 at) {
        for (Works.Work one : Works.near(sl, at, FAR, owner -> true)) one.endWork();
        Baron.tearsUp(one -> one.level() == sl && one.position().distanceTo(at) <= FAR);
        Bribes.endAll(one -> one.position().distanceTo(at) <= FAR, sl);
    }

    static boolean isOut(LivingEntity one) {
        for (Shaken s : SHAKEN.values()) if (s.sl == one.level() && s.at.distanceTo(one.position()) <= FAR && s.until > s.sl.getGameTime()) return true;
        return false;
    }

    static void tick() {
        if (!SHAKEN.isEmpty()) for (Shaken s : List.copyOf(SHAKEN.values())) {
            long left = s.until - s.sl.getGameTime();
            if (left <= 0 || s.you.isRemoved() || !s.you.isAlive()) SHAKEN.remove(s.you.getUUID(), s);
            else {
                if (left % 5 == 0) for (Works.Work one : Works.near(s.sl, s.at, FAR, owner -> true)) one.endWork();
                if (left % 20 == 0) for (LivingEntity one : Spells.enemiesAround(s.you, s.sl, s.at, FAR)) shakes(s.you, one);
            }
        }
    }

    static void sweep(long now) { ONE_RULE.values().removeIf(until -> until < now); }

    static void forget(LivingEntity who) {
        ONE_RULE.remove(who.getUUID());
        SHAKEN.remove(who.getUUID());
    }

    static void stops() {
        ONE_RULE.clear();
        SHAKEN.clear();
    }
}
