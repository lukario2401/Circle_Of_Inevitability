package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** The Curtain: a cage nobody sees into (combat/Dome and combat/Seclusion). At Sequence 0 it opens into your kingdom (Kingdom). */
final class TheCurtain {

    static double wide = 24;
    static final int TICKS = 800, EYE = 120;
    static final float MORE = 1.2f;
    static final String NAME = "fool_curtain";

    private static final class Drawn {
        final LivingEntity you;
        final ServerLevel sl;
        final Vec3 at;
        final double wide;
        int age;

        Drawn(LivingEntity you, ServerLevel sl, Vec3 at, double wide) {
            this.you = you;
            this.sl = sl;
            this.at = at;
            this.wide = wide;
        }

        boolean holds(LivingEntity one) { return one.level() == sl && one.position().distanceTo(at) <= wide / 2; }
        String tag() { return FoolPathway.tag("curtain", you); }
    }

    private static final List<Drawn> ALL = new ArrayList<>();

    static { Information.addBlocker(one -> one instanceof LivingEntity who && behind(who)); }

    private TheCurtain() {}

    static void init() {}

    static boolean stands(LivingEntity you) { return ALL.stream().anyMatch(one -> one.you == you); }

    /** One press opens it, or brings everybody back out of your kingdom. */
    static boolean open(ServerPlayer player) { return stands(player) || Kingdom.of(player) != null; }

    /** In a curtain of anybody: nothing that asks about them gets an answer. */
    private static boolean behind(LivingEntity who) { return !ALL.isEmpty() && ALL.stream().anyMatch(one -> one.you == who && one.holds(who)); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (Kingdom.of(player) instanceof Kingdom.Palace palace) {
            Kingdom.ends(palace);
            return AbilityWheel.Result.FREE;
        }
        if (stands(player)) {
            Dome.close(player, NAME);
            return AbilityWheel.Result.FREE;
        }
        if (FoolPathway.sequenceOf(player) == 0) return Kingdom.comes(player, sl) ? AbilityWheel.Result.DONE : FoolPathway.refuse(player, "There is no room for a palace over this place");
        falls(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void falls(LivingEntity you, ServerLevel sl) {
        double across = FoolPathway.grownReach(you, 1, wide);
        int ticks = FoolPathway.grownTime(you, 1, TICKS);
        Drawn drawn = new Drawn(you, sl, you.position(), across);
        KingdomFx.curtain(Eyes.all(sl), drawn.at, across, ticks + KingdomFx.CURTAIN_DOWN, drawn.tag());
        Later.run(sl, KingdomFx.CURTAIN_DOWN, () -> {
            if (!you.isAlive() || you.level() != sl) return;
            ALL.add(drawn);
            Seclusion.at(drawn.at, across / 2).lasts(ticks).silent().open(you, sl, NAME);
            Dome.at(drawn.at, across / 2).lasts(ticks).keepsEnemiesIn().outsiders(one -> one != you && !Spells.isFriend(you, one) && !Puppets.isOf(one, you)).stopsProjectiles()
                    .onStopped((what, at) -> KingdomFx.stops(Eyes.all(sl), at, drawn.at.add(0, 1, 0).subtract(at).normalize()))
                    .onEnd(() -> {
                        ALL.remove(drawn);
                        Seclusion.close(you, NAME);
                        KingdomFx.curtainRises(Eyes.all(sl), drawn.at, across, drawn.tag());
                    }).raise(you, sl, NAME);
        });
    }

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Drawn drawn : List.copyOf(ALL)) {
            drawn.age++;
            if (drawn.age % 40 == 1) for (ServerPlayer one : drawn.sl.players()) if (drawn.holds(one)) KingdomFx.inside(one, 45);
            if (drawn.age % EYE != EYE - KingdomFx.EYE_BEHIND_SHUTS) continue;
            KingdomFx.eyeBehind(Eyes.all(drawn.sl), drawn.at, drawn.wide);
            Later.run(drawn.sl, KingdomFx.EYE_BEHIND_SHUTS, () -> { if (ALL.contains(drawn)) for (LivingEntity one : FoolPathway.foes(drawn.you, drawn.sl, drawn.at, drawn.wide / 2)) FiveEyes.shut(drawn.you, one, 1); });
        }
    }

    /** Inside your blows do a fifth more. */
    static float strikes(LivingEntity you, LivingEntity victim) {
        if (Kingdom.inside(you, victim)) return MORE;
        if (!ALL.isEmpty()) for (Drawn drawn : ALL) if (drawn.you == you && drawn.holds(you) && drawn.holds(victim)) return MORE;
        return 1;
    }

    static void stops() { ALL.clear(); }
}
