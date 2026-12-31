package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.FalseName;
import net.lukario.circleofinevitability.combat.Flank;
import net.lukario.circleofinevitability.combat.Headshot;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Forgotten;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** No Face: smooth skin for 30 seconds. Nobody can name, read or aim at a face that is not there. What each Sequence adds is one line in tick(...) or in the rules below. */
final class NoFace {

    static final int TICKS = 600;
    static final double THIN = -.2, FORGETS = 64;

    private static final Until ON = new Until();

    static {
        // not a stare and not a question finds you: gods do, and from Sequence 3 on not even they
        Information.addMisreading((reader, target) -> target instanceof LivingEntity one && one != reader && is(one) && !(reader instanceof LivingEntity who && (Spells.isFriend(one, who) || FoolPathway.sequenceOf(one) > 3 && FoolPathway.isGod(who))));
        Flank.addNoBack(one -> has(one, 5));
        Headshot.addNoHead(NoFace::is);
    }

    private NoFace() {}

    static void init() {}

    static boolean is(LivingEntity who) { return ON.is(who); }

    /** Smooth, and strong enough for what comes at this Sequence. */
    static boolean has(LivingEntity who, int sequence) { return ON.is(who) && FoolPathway.sequenceOf(who) <= sequence; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        smooth(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void smooth(LivingEntity you, ServerLevel sl) {
        TakeAFace.off(you, true);
        int sequence = FoolPathway.sequenceOf(you), ticks = FoolPathway.grownTime(you, 6, TICKS);
        FacesFx.noFace(Eyes.all(sl), you, sequence <= 5, ticks, FoolPathway.tag("no_face", you));
        ON.set(you, ticks);
        if (you instanceof ServerPlayer player) FalseName.show(player, "\u200B", ticks);
        if (sequence <= 2) for (boolean left : new boolean[]{false, true}) FacesFx.limbGrows(Eyes.all(sl), you, left);
        if (sequence == 0) forgets(you, sl);
    }

    /** Nobody remembers that they ever fought you. */
    private static void forgets(LivingEntity you, ServerLevel sl) {
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), FORGETS)) {
            Provoked.forgive(one, you);
            if (one.getLastHurtByMob() == you) one.setLastHurtByMob(null);
            if (!(one instanceof Mob mob)) continue;
            LoseTrack.forget(mob, you);
            Forgotten.apply(mob, you, 200);
        }
    }

    static void tick(ServerPlayer you, ServerLevel sl) {
        boolean on = is(you);
        int sequence = FoolPathway.sequenceOf(you);
        if (you.tickCount % 10 != 0) return;
        Physique.keep(you, Attributes.SCALE, Physique.id("fool_no_bones"), THIN, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on && sequence <= 4);
        if (!on) return;
        for (Mob mob : LoseTrack.chasing(you, 48)) if (!mob.hasLineOfSight(you)) LoseTrack.forget(mob, you);            // out of sight, out of mind
        if (sequence <= 2 && you.tickCount % 20 == 0) Healing.apply(you, you.getMaxHealth() / 10);
        if (sequence <= 1) you.fallDistance = 0;
    }

    /** No weight, no smell, no sound. */
    static boolean unheard(LivingEntity who) { return who instanceof Player && has(who, 1); }

    static void ends(LivingEntity you) {
        if (!ON.is(you)) return;
        ON.end(you.getUUID());
        if (you.level() instanceof ServerLevel sl) Eyes.all(sl).clear(you, FoolPathway.tag("no_face", you));
        if (you instanceof ServerPlayer player) FalseName.clear(player);
    }

    static void forget(LivingEntity who) {
        ON.end(who.getUUID());
        Physique.remove(who, Attributes.SCALE, Physique.id("fool_no_bones"));
    }

    static void stops() { ON.clear(); }
}
