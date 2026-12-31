package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The Star: for three seconds you are one. */
final class TheStar {

    static final double REACH = 32;
    static final float BURN = 20, GOES_OUT = 250, GLOW = 10, BREAKS = .25f;

    private static final class Star {
        final LivingEntity you;
        boolean broken;
        Star(LivingEntity you) { this.you = you; }
    }

    private static final Map<UUID, Star> STARS = new HashMap<>();

    private TheStar() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (STARS.containsKey(player.getUUID())) return FoolPathway.refuse(player, "You are one already");
        shines(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void shines(LivingEntity you, ServerLevel sl) {
        Star star = new Star(you);
        STARS.put(you.getUUID(), star);
        Eyes all = Eyes.all(sl);
        String tag = FoolPathway.tag("star", you);
        StarFx.begins(all, you);
        Later.run(sl, StarFx.STAR, () -> {
            if (star.broken || !you.isAlive()) return;
            StarFx.burns(all, you, REACH, StarFx.BURNS, tag);
            Later.repeat(sl, 1, StarFx.BURNS, tick -> {
                if (star.broken || !you.isAlive() || you.level() != sl) return false;
                for (LivingEntity one : FoolPathway.foes(you, sl, you.position(), REACH)) {
                    Spells.pull(one, you.position(), .35, .02);
                    if (tick % 20 != 0) continue;
                    StarFx.burnsThem(all, one, you, 24, FoolPathway.tag("star_burns", one));
                    one.invulnerableTime = 0;
                    FoolPathway.strikeFlat(you, one, BURN, FoolPathway.How.THROUGH);
                }
                return true;
            }, () -> goesOut(star, sl, tag));
        });
    }

    private static void goesOut(Star star, ServerLevel sl, String tag) {
        LivingEntity you = star.you;
        if (star.broken || !you.isAlive() || you.level() != sl) {
            STARS.remove(you.getUUID(), star);
            return;
        }
        Eyes all = Eyes.all(sl);
        Vec3 at = you.position();
        StarFx.goesOut(all, you, REACH, tag);
        Later.run(sl, StarFx.GOES_OUT, () -> {
            STARS.remove(you.getUUID(), star);
            if (star.broken || !you.isAlive()) return;
            for (LivingEntity one : FoolPathway.foes(you, sl, at, REACH)) {
                one.invulnerableTime = 0;
                FoolPathway.strikeFlat(you, one, GOES_OUT, FoolPathway.How.THROUGH);
            }
            StarFx.groundGlows(all, at, REACH, StarFx.GROUND_GLOWS, tag + "_glow");
            Later.repeat(sl, 20, StarFx.GROUND_GLOWS, tick -> {
                for (LivingEntity one : FoolPathway.foes(you, sl, at, REACH)) if (one.onGround()) FoolPathway.strikeFlat(you, one, GLOW, FoolPathway.How.PLAIN);
                return you.isAlive();
            });
        });
    }

    /** One blow that takes a quarter of your health puts it out in your own hands. */
    static void struck(LivingEntity you, float amount) {
        if (STARS.isEmpty() || !(STARS.get(you.getUUID()) instanceof Star star) || star.broken || amount < you.getMaxHealth() * BREAKS) return;
        star.broken = true;
        STARS.remove(you.getUUID());
        StarFx.breaks(Eyes.all((ServerLevel) you.level()), you, FoolPathway.tag("star", you));
        Later.run((ServerLevel) you.level(), 1, () -> { if (you.isAlive()) you.setHealth(Math.max(1, you.getHealth() / 2)); });
    }

    static boolean is(LivingEntity who) { return STARS.containsKey(who.getUUID()); }

    static void forget(UUID who) { STARS.remove(who); }

    static void stops() { STARS.clear(); }
}
