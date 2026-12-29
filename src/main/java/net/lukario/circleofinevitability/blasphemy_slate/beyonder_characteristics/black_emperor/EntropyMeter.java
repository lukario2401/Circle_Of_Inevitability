package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Weathering;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Entropy: 0 to 100, what Disorder becomes when it is left standing. 1 a second while a meter is at 10 or more, 2 from 15.
 * It never falls by itself (a cleanse takes 20), and at 100 whoever has it is destroyed.
 *
 *   EntropyMeter.add(player, target, 30);
 *   EntropyMeter.of(target) >= 50
 *
 * What it does on the way up is a list. One more stage, once, in a static block:
 *
 *   EntropyMeter.stage(60, (who, by, sl) -> who.setRemainingFireTicks(40));      // from 60 Entropy, every second
 */
public final class EntropyMeter {

    public static final int MAX = 100;
    static final int WEARS = 25, HALF_HEALING = 50, HOLLOW = 75;
    private static final double FELL_WITHIN = 4;

    /** What a stage does, every second, to one who has reached it. 'by': who gave it, or null. */
    @FunctionalInterface
    public interface Decay {
        void second(LivingEntity who, @Nullable LivingEntity by, ServerLevel sl);
    }

    private record Stage(int from, Decay decay) {}

    private static final List<Stage> STAGES = new ArrayList<>();

    /** From this much Entropy on, this happens every second. Once, in a static block. */
    public static void stage(int from, Decay decay) {
        STAGES.add(new Stage(from, decay));
    }

    static {
        stage(HALF_HEALING, EntropyMeter::worksCollapse);
        stage(HOLLOW, (who, by, sl) -> {
            Physique.keep(who, Attributes.MAX_HEALTH, Physique.id("black_emperor_entropy"), -.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
            if (who.tickCount % 100 < 20) for (LivingEntity one : sideOf(who, by, sl, FELL_WITHIN)) DisorderMeter.add(by, one, 1);
        });
    }

    private EntropyMeter() {}

    public static int of(@Nullable LivingEntity who) {
        DisorderMeter.State state = DisorderMeter.find(who);
        return state == null ? 0 : (int) (state.entropy + 1e-6);
    }

    public static void add(@Nullable LivingEntity by, LivingEntity who, double points) {
        if (!(who.level() instanceof ServerLevel sl) || points <= 0 || !DisorderMeter.canHave(who)) return;
        DisorderMeter.State state = DisorderMeter.state(who);
        if (by != null) state.entropyBy = by.getUUID();
        state.entropy = Math.min(MAX, state.entropy + points);
        if (state.entropy < MAX) return;
        state.entropy = 0;
        whole(who);
        LivingEntity giver = giver(state, sl);
        Vec3 spot = who.position();
        DisorderMeter.destroy(giver, who, sl);
        if (giver != null) rot(giver, sl, spot);
    }

    public static void take(LivingEntity who, double points) {
        DisorderMeter.State state = DisorderMeter.find(who);
        if (state == null) return;
        state.entropy = Math.max(0, state.entropy - points);
        if (state.entropy < HOLLOW) whole(who);
    }

    /** Its full health is its own again. */
    static void whole(LivingEntity who) {
        Physique.remove(who, Attributes.MAX_HEALTH, Physique.id("black_emperor_entropy"));
    }

    private static @Nullable LivingEntity giver(DisorderMeter.State state, ServerLevel sl) {
        return state.entropyBy != null && sl.getEntity(state.entropyBy) instanceof LivingEntity one && one.isAlive() ? one : DisorderMeter.giver(state, sl);
    }

    static void second(DisorderMeter.State state, ServerLevel sl) {
        LivingEntity who = state.who;
        // a Black Emperor's own meter never turns into it: another one has to give it to them
        if (state.points >= 10 && !BlackEmperorPathway.isBlackEmperor(who, BlackEmperorPathway.LAWYER)) {
            state.entropyBy = state.by;
            add(null, who, state.points >= 15 ? 2 : 1);
        }
        if (!who.isAlive() || state.entropy <= 0) return;
        LivingEntity by = giver(state, sl);
        for (Stage stage : STAGES) if (state.entropy >= stage.from && who.isAlive()) stage.decay.second(who, by, sl);
    }

    /** Those who stand with it against the one who gave it. */
    static List<LivingEntity> sideOf(LivingEntity who, @Nullable LivingEntity by, ServerLevel sl, double radius) {
        return by == null ? List.of() : Spells.enemiesAround(by, sl, who.position(), radius).stream().filter(one -> one != who).toList();
    }

    /** What it has summoned or built falls apart within 5 seconds. */
    private static void worksCollapse(LivingEntity who, @Nullable LivingEntity by, ServerLevel sl) {
        Weathering.wear(sl, who.position(), 64, one -> one == who, .2f);
        for (Mob built : Construct.ofOwner(who, null)) shatter(built, sl);
        for (Mob servant : Marionette.of(who)) if (Marionette.isSummoned(servant)) shatter(servant, sl);
    }

    private static void shatter(Mob one, ServerLevel sl) {
        sl.sendParticles(ParticleTypes.ASH, one.getX(), one.getY() + 1, one.getZ(), 12, .4, .6, .4, 0);
        one.setHealth(Math.max(.1f, one.getHealth() - one.getMaxHealth() * .2f));
        if (one.getHealth() > .11f) return;
        if (Construct.isBuilt(one)) Construct.end(one);
        else Marionette.collapse(one);
    }

    /** Where something was destroyed by it the ground rots for 30 seconds: 1 Disorder every 2 seconds to enemies on it. */
    private static void rot(LivingEntity by, ServerLevel sl, Vec3 spot) {
        Later.repeat(sl, 40, 600, tick -> {
            if (!Spells.casterStillHere(by, sl)) return false;
            sl.sendParticles(ParticleTypes.WHITE_ASH, spot.x, spot.y + .2, spot.z, 40, 1.6, .1, 1.6, 0);
            sl.sendParticles(ParticleTypes.SMOKE, spot.x, spot.y + .1, spot.z, 12, 1.4, .05, 1.4, 0);
            for (LivingEntity one : Spells.enemiesAround(by, sl, spot, 3)) DisorderMeter.add(by, one, 1);
            return true;
        });
    }
}
