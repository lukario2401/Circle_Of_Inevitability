package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Trial by Combat: a ring around two. Whoever did more damage in it was right, and whoever leaves it has lost. */
final class Trial {

    static final double RADIUS = 6, CALLS_WITHIN = 8;
    static final int LASTS = 300;
    static final float MOST = 20, BOSS_MOST = .03f;
    private static final List<Trial> ALL = new ArrayList<>();

    private final LivingEntity you;
    private final LivingEntity them;
    private final ServerLevel sl;
    private final Vec3 middle;
    private final long until;
    private final String tag;
    private float yours, theirs;

    private Trial(LivingEntity you, LivingEntity them, ServerLevel sl) {
        this.you = you;
        this.them = them;
        this.sl = sl;
        this.middle = Spells.groundAt(you, sl, you.position().add(them.position()).scale(.5));
        this.until = sl.getGameTime() + LASTS;
        this.tag = "black_emperor_trial_" + you.getId();
        ModelFx ring = BlackEmperorModels.of("trial_ring").glow().lifetime(LASTS).fade(2, 8).tag(tag);
        for (int k = 0; k < 4; k++) ring = ring.key(k * 5, ModelFx.pose().frame(k));
        ParticleShapes.model(sl, ring, middle, 0f, 0f, 0f);
        Spells.sound(sl, middle, SoundEvents.BELL_BLOCK, 1.5f, .6f);
    }

    static AbilityWheel.Result call(ServerPlayer player, ServerLevel sl) {
        if (of(player) != null) return BlackEmperorPathway.refuse(player, "One trial at a time.");
        LivingEntity target = Spells.aimEnemy(player, sl, CALLS_WITHIN);
        if (target == null) return BlackEmperorPathway.refuse(player, "Nobody stands trial here.");
        if (of(target) != null) return BlackEmperorPathway.refuse(player, target.getName().getString() + " stands trial already.");
        if (OnGuard.against(target, "trial")) return OnGuard.refuse(player, target);
        OnGuard.fooled(target, "trial", LASTS);
        begins(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** For a creature too (BlackEmperorMobs). */
    static void begins(LivingEntity you, LivingEntity them, ServerLevel sl) { ALL.add(new Trial(you, them, sl)); }

    private static void tells(LivingEntity one, String what) { if (one instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal(what)); }

    private void results() {
        long left = until - sl.getGameTime();
        tells(you, "You " + Math.round(yours) + "   They " + Math.round(theirs) + "   " + left / 20 + " s");
        tells(them, "You " + Math.round(theirs) + "   They " + Math.round(yours) + "   " + left / 20 + " s");
    }

    static @Nullable Trial of(LivingEntity one) {
        for (Trial trial : ALL) if (trial.you == one || trial.them == one) return trial;
        return null;
    }

    /** What comes from outside does half to either of the two. */
    static float softens(LivingEntity victim, @Nullable LivingEntity attacker) {
        Trial trial = ALL.isEmpty() ? null : of(victim);
        return trial == null || attacker == victim || attacker == trial.you || attacker == trial.them ? 1 : .5f;
    }

    static void counts(LivingEntity victim, @Nullable LivingEntity attacker, float amount) {
        Trial trial = ALL.isEmpty() || attacker == null ? null : of(victim);
        if (trial == null) return;
        float counted = Loopholes.justThrough(victim) ? amount * 2 : amount;
        if (attacker == trial.you && victim == trial.them) trial.yours += counted;
        else if (attacker == trial.them && victim == trial.you) trial.theirs += counted;
    }

    static void tick() {
        if (!ALL.isEmpty()) for (Trial trial : List.copyOf(ALL)) trial.step();
    }

    private void step() {
        long left = until - sl.getGameTime();
        if (!Spells.casterStillHere(you, sl) || !them.isAlive() || them.isRemoved()) {
            close();
            return;
        }
        if (outside(you)) verdict(them, you);
        else if (outside(them)) verdict(you, them);
        else if (left <= 0) {
            if (yours > theirs) verdict(you, them);
            else if (theirs > yours) verdict(them, you);
            else {
                close();
                for (LivingEntity one : List.of(you, them)) tells(one, "The trial ends even.");
            }
        } else if (left % 20 == 0) {
            int tilt = yours == theirs ? 2 : yours > theirs ? yours - theirs > 10 ? 4 : 3 : theirs - yours > 10 ? 0 : 1;
            ParticleShapes.model(sl, BlackEmperorModels.of("trial_scales").glow().lifetime(21).fade(0, 1).key(0, ModelFx.pose().frame(tilt)), middle.add(0, 3.4, 0), you.getYRot() + 180, 0f, 0f);
            results();
        }
    }

    private boolean outside(LivingEntity one) {
        return one.level() != sl || one.position().subtract(middle).horizontalDistance() > RADIUS + .6;
    }

    private void verdict(LivingEntity winner, LivingEntity loser) {
        close();
        float more = Math.min(MOST, Math.abs(yours - theirs));
        if (Spells.isBoss(loser)) more = Math.min(more, loser.getMaxHealth() * BOSS_MOST);
        BlackEmperorFx.on(sl, BlackEmperorFx.still("trial_right", 0, 40), winner, .5, loser);
        if (loser.level() == sl) BlackEmperorFx.on(sl, BlackEmperorFx.still("trial_wrong", 0, 40), loser, .5, winner);
        Spells.sound(sl, middle, SoundEvents.ANVIL_LAND, 1f, .7f);
        tells(winner, "You were right: " + Math.round(more) + ".");
        tells(loser, "You were wrong: " + Math.round(more) + ".");
        if (more <= 0) return;
        float difference = more;
        net.lukario.circleofinevitability.combat.PassedOn.run(() -> {                    // a verdict, not a blow: nobody objects to it or turns it aside
            if (loser instanceof Player) Spells.strikeWhole(winner, loser, difference);
            else Spells.strikeTrue(winner, loser, difference);
        });
        Healing.apply(winner, more);
    }

    private void close() {
        ALL.remove(this);
        ParticleShapes.clearModels(sl, middle, tag);
    }

    static void stops() { ALL.clear(); }
}
