package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Fog and Frost: gray fog in which nobody but you sees anything, nobody thinks and every Lie is believed. */
final class FogAndFrost {

    static double radius = 12, village = 64;
    static final int TICKS = 600, BEAT = 10, PEOPLE = 100;
    static final double SEES = 3;
    static final float COLD = 3;
    static final int GRAY = 0x9A9FA8;

    private static final class Fog {
        final LivingEntity you;
        final ServerLevel sl;
        final Vec3 at;
        final double radius;
        final int sequence;
        final long until;
        int age;

        Fog(LivingEntity you, ServerLevel sl, Vec3 at, double radius, int ticks) {
            this.you = you;
            this.sl = sl;
            this.at = at;
            this.radius = radius;
            this.sequence = FoolPathway.sequenceOf(you);
            this.until = sl.getGameTime() + ticks;
        }

        boolean holds(LivingEntity one) { return one.level() == sl && holds(one.position()); }
        boolean holds(Vec3 spot) { return spot.distanceToSqr(at) <= radius * radius; }
        String tag() { return FoolPathway.tag("fog_and_frost", you); }
    }

    private static final List<Fog> ALL = new ArrayList<>();

    static {
        Teleport.addTurn((who, to, feet) -> {
            Fog fog = leaves(who, to, feet);
            return fog == null ? feet : to != fog.sl ? null : back(fog, who);
        });
    }

    private FogAndFrost() {}

    static void init() {}

    static boolean stands(LivingEntity you) { return ALL.stream().anyMatch(fog -> fog.you == you); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        pours(player, sl, player.position());
        return AbilityWheel.Result.DONE;
    }

    static void pours(LivingEntity you, ServerLevel sl, Vec3 at) {
        for (Fog old : List.copyOf(ALL)) if (old.you == you) ends(old);
        int ticks = FoolPathway.grownTime(you, 3, TICKS);
        Fog fog = new Fog(you, sl, at, FoolPathway.sequenceOf(you) == 0 ? village : FoolPathway.grownReach(you, 3, radius), ticks + HistoryFx.FOG_THERE);
        HistoryFx.fogAndFrost(Eyes.all(sl), at, fog.radius, ticks + HistoryFx.FOG_THERE, fog.tag());
        ALL.add(fog);
    }

    private static void ends(Fog fog) {
        if (!ALL.remove(fog)) return;
        Eyes.all(fog.sl).clear(fog.at, fog.tag());
        for (ServerPlayer one : fog.sl.players()) SightLimit.lift(one, "fool_fog");
    }

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Fog fog : List.copyOf(ALL)) {
            if (fog.sl.getGameTime() >= fog.until || !fog.you.isAlive() || fog.you.isRemoved()) {
                ends(fog);
                continue;
            }
            int age = ++fog.age;
            if (age < HistoryFx.FOG_THERE || age % BEAT != 0) continue;
            for (ServerPlayer one : fog.sl.players()) if (fog.holds(one)) {
                if (one == fog.you) HistoryFx.thinFog(one, BEAT + 10);
                else if (!one.isSpectator()) SightLimit.set(one, "fool_fog", SEES, GRAY, BEAT * 2);
            }
            List<LivingEntity> foes = FoolPathway.foes(fog.you, fog.sl, fog.at, fog.radius);
            for (LivingEntity one : foes) {
                Tempo.apply(one, "fool_frost", .67, BEAT * 2);
                if (one instanceof Mob mob) Blind.apply(mob, BEAT * 2, SEES);
                if (age % 40 == 0) HistoryFx.cold(Eyes.all(fog.sl), one, 45, FoolPathway.tag("cold", one));
                if (age % 20 == 0) FoolPathway.strikeFlat(fog.you, one, FoolPathway.grown(fog.you, 3, COLD), FoolPathway.How.STILL);
            }
            for (Lies.Lie lie : Lies.of(fog.you)) if (lie.sl == fog.sl && fog.holds(lie.at())) for (LivingEntity one : foes)
                if (one != lie.body && one.isAlive() && !lie.isTrueFor(one) && Spells.clearLine(one, fog.sl, one.getEyePosition(), lie.at().add(0, 1, 0))) lie.believe(one);
            if (fog.sequence <= 2 && age % PEOPLE == 0) walks(fog, foes);
        }
    }

    /** People walk through it whom you have fought, right past somebody: whoever sees one closes an eye. */
    private static void walks(Fog fog, List<LivingEntity> foes) {
        if (foes.isEmpty()) return;
        LivingEntity one = foes.get(fog.sl.getRandom().nextInt(foes.size()));
        float yaw = fog.sl.getRandom().nextInt(360);
        Vec3 way = Vec3.directionFromRotation(0, yaw);
        HistoryFx.grayPerson(Eyes.all(fog.sl), one.position().subtract(way.scale(5)).add(way.yRot(1.57f).scale(2)), yaw, 10, 80);
        for (LivingEntity sees : foes) if (sees.distanceTo(one) <= 8) FiveEyes.fallsFor(fog.you, sees, "gray_people");
    }

    // ---------- nobody thinks, nobody leaves ----------

    /** Nobody opens an eye in the fog of whoever has shut it. */
    static boolean noEyeOpens(LivingEntity who) {
        if (!ALL.isEmpty()) for (Fog fog : ALL) if (fog.age >= HistoryFx.FOG_THERE && fog.holds(who) && Spells.isEnemy(fog.you, who)) return true;
        return false;
    }

    private static @Nullable Fog leaves(LivingEntity who, ServerLevel to, Vec3 feet) {
        if (!ALL.isEmpty()) for (Fog fog : ALL) if (fog.sequence <= 1 && fog.age >= HistoryFx.FOG_THERE && fog.holds(who) && (to != fog.sl || !fog.holds(feet)) && Spells.isEnemy(fog.you, who)) return fog;
        return null;
    }

    private static Vec3 back(Fog fog, LivingEntity who) {
        var random = fog.sl.getRandom();
        Vec3 wanted = fog.at.add(Vec3.directionFromRotation(0, random.nextInt(360)).scale(fog.radius * .7 * random.nextDouble())), found = Teleport.standNear(who, fog.sl, wanted, 4);
        Later.run(fog.sl, 1, () -> HistoryFx.comesOutInIt(Eyes.all(fog.sl), who));
        return found == null ? fog.at : found;
    }

    /** From Sequence 1 on an Enderman, a pearl or a fruit takes nobody out either: where they come out instead, or null. */
    static @Nullable Vec3 blinks(LivingEntity who, Vec3 to) { return who.level() instanceof ServerLevel sl && leaves(who, sl, to) instanceof Fog fog ? back(fog, who) : null; }

    /** At Sequence 0 whoever dies in it can be called up at once. */
    static void died(LivingEntity who) {
        if (!ALL.isEmpty() && who instanceof Mob mob) for (Fog fog : ALL) if (fog.sequence == 0 && fog.holds(who) && fog.you instanceof ServerPlayer you && !CallItUp.is(mob) && !Puppets.is(mob) && !Marionette.diedSummoned(mob) && Acquaintances.slain(you, mob) instanceof Acquaintances.Known known) {
            CallItUp.next(you, known);
            you.sendOverlayMessage(Component.literal(known.name() + " has died in your fog. You can call it up"));
        }
    }

    static void forget(LivingEntity who) { for (Fog fog : List.copyOf(ALL)) if (fog.you == who) ends(fog); }

    static void stops() { ALL.clear(); }
}
