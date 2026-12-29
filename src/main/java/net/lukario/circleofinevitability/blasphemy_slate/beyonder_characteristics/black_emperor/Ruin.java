package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.DamageWard;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Gravity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Key 7, Duke of Entropy (Sequence 2): Let It Fall Apart, Twist the Rule, To the Moon. */
final class Ruin {

    static final double REACH = 48, GROUND = 24, JUMP = 256, CRATER = 8, SEES = 320;
    static final int DECAYS = 400, ROTS = 600, BLOCKS_BACK = 6000, COMES_APART = 100, ON_THE_MOON = 400, WEARS = 9;
    static final float WORK_FALLS = 80, LANDS = 80;
    private static final String FIELD = "black_emperor_rotten_ground", MOON = "black_emperor_moon";
    /** Where the walls of a rotten place crumble: so many tries a second. */
    private static final int CRUMBLES = 14;

    /** Somebody who stands on the moon, and where they came from. */
    private record Up(ServerPlayer who, Vec3 from, long until) {}

    private static final Map<UUID, Up> UP = new HashMap<>();
    /** Works that are coming apart already. */
    private static final Set<Object> FALLING = new HashSet<>();

    private Ruin() {}

    // ---------- Let It Fall Apart ----------

    static AbilityWheel.Result letItFallApart(ServerPlayer you, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(you, sl, REACH);
        if (target != null) return somebody(you, target, sl);
        Works.Work work = Works.aimed(you, sl, REACH);
        if (work != null && !Spells.isFriend(you, work.owner()) && FALLING.add(work)) return work(you, work, sl);
        return ground(you, Spells.aimGround(you, sl, REACH), sl);
    }

    private static AbilityWheel.Result somebody(ServerPlayer you, LivingEntity target, ServerLevel sl) {
        BlackEmperorSounds.play(sl, target.position(), BlackEmperorSounds.OUT_OF_TUNE, 1f, .7f);
        Later.repeat(sl, 20, DECAYS, tick -> {
            if (!target.isAlive() || target.level() != sl || !Spells.casterStillHere(you, sl)) return false;
            if (tick % 40 == 0) BlackEmperorFx.on(sl, BlackEmperorFx.run("fall_apart", 38), target, -target.getBbHeight(), you);
            DisorderMeter.add(you, target, 1);
            if (target.isAlive()) EntropyMeter.add(you, target, 3);
            if (!target.isAlive()) BlackEmperorFx.at(sl, BlackEmperorFx.still("ash_heap", 0, 100), target.position(), target.getYRot());
            return target.isAlive();
        });
        return AbilityWheel.Result.DONE;
    }

    private static AbilityWheel.Result work(ServerPlayer you, Works.Work work, ServerLevel sl) {
        LivingEntity maker = work.owner();
        you.sendOverlayMessage(Component.literal(maker.getName().getString() + "'s " + work.kind() + " comes apart."));
        BlackEmperorFx.at(sl, BlackEmperorFx.run("falling_dome", COMES_APART), work.center(), you.getYRot());
        BlackEmperorSounds.play(sl, work.center(), BlackEmperorSounds.OUT_OF_TUNE, 1.4f, .5f);
        Later.run(sl, COMES_APART, () -> {
            FALLING.remove(work);
            if (!Works.all(sl, owner -> owner == maker).contains(work)) return;                 // it was over before
            work.endWork();
            if (!maker.isAlive() || maker.level() != sl || !Spells.casterStillHere(you, sl)) return;
            BlackEmperorFx.at(sl, BlackEmperorFx.run("house_falls", 26), maker.position(), maker.getYRot());
            Spells.sound(sl, maker.position(), SoundEvents.GENERIC_EXPLODE.value(), 1.2f, .5f);
            Spells.strike(you, maker, WORK_FALLS * BlackEmperorPathway.growth(you, 2));
        });
        return AbilityWheel.Result.DONE;
    }

    private static AbilityWheel.Result ground(ServerPlayer you, Vec3 at, ServerLevel sl) {
        BlackEmperorSounds.play(sl, at, BlackEmperorSounds.OUT_OF_TUNE, 1.4f, .5f);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("rotten_ground", ROTS), at.add(0, .05, 0), you.getYRot());
        Zone.at(at, GROUND).height(16).depth(8).lasts(ROTS).every(20)
                .onInside((one, inside) -> {
                    if (inside % 100 == 0) DisorderMeter.add(you, one, 1);
                    if (one.isAlive()) EntropyMeter.add(you, one, 1);
                })
                .onPulse(left -> crumbles(you, sl, at))
                .onEnd(() -> ROTTING.remove(you.getUUID()))
                .open(you, sl, FIELD);
        ROTTING.put(you.getUUID(), you);
        return AbilityWheel.Result.DONE;
    }

    /** A few blocks that have air beside them are gone for five minutes. Never the ones somebody stands on. */
    private static void crumbles(ServerPlayer you, ServerLevel sl, Vec3 middle) {
        RandomSource random = sl.getRandom();
        for (int k = 0; k < CRUMBLES; k++) {
            double turn = random.nextDouble() * Math.PI * 2, far = Math.sqrt(random.nextDouble()) * GROUND;
            BlockPos pos = BlockPos.containing(middle.x + Math.cos(turn) * far, middle.y + 10, middle.z + Math.sin(turn) * far);
            for (int down = 0; down < 14; down++, pos = pos.below()) {
                BlockState state = sl.getBlockState(pos);
                if (state.isAir() || !state.getFluidState().isEmpty()) continue;
                if (you.blockPosition().distSqr(pos) > 9) EatenBlocks.eat(you, sl, pos, BLOCKS_BACK);
                break;
            }
        }
    }

    /** Whose ground rots somewhere. */
    private static final Map<UUID, ServerPlayer> ROTTING = new HashMap<>();

    /** In such a place, or full of Entropy: how much more their things wear at each blow. */
    static int wear(LivingEntity one) {
        for (ServerPlayer you : ROTTING.values()) if (you.level() == one.level() && Zone.covers(you, FIELD, one.position()) && Spells.isEnemy(you, one)) return WEARS;
        return EntropyMeter.of(one) >= EntropyMeter.WEARS ? 4 : 0;
    }

    static void tick() {
        if (!UP.isEmpty()) for (UUID id : Set.copyOf(UP.keySet())) stands(id);
    }

    // ---------- Twist the Rule ----------

    static AbilityWheel.Result twistTheRule(ServerPlayer you, ServerLevel sl) {
        Works.Work work = Works.aimed(you, sl, REACH);
        if (work == null) return BlackEmperorPathway.refuse(you, "There is no field, dome, law, creed or wall of anybody here.");
        if (work.reading().reader() == you || work.reading().spares(you)) return BlackEmperorPathway.refuse(you, "You have read this one already.");
        LivingEntity maker = work.owner();
        boolean mine = SequenceGap.of(you, maker) >= 0;
        if (mine) work.reading().favour(you);
        else work.reading().except(you);
        Vec3 at = work.covers(you.position()) ? you.position().add(Spells.flatLook(you).scale(3)) : work.center();
        BlackEmperorFx.at(sl, BlackEmperorFx.run("twisted_tablet", 50), at, you.getYRot() + 180);
        BlackEmperorSounds.play(sl, at, BlackEmperorSounds.PAGE, 1.4f, .6f);
        you.sendOverlayMessage(Component.literal(mine ? "The " + work.kind() + " of " + maker.getName().getString() + " reads in your favour now."
                : "\"Nobody may\" means nobody but you. The rest of it is too strong to be read another way."));
        if (maker instanceof ServerPlayer they && they != you) they.sendOverlayMessage(Component.literal("Somebody has read your " + work.kind() + " again."));
        return AbilityWheel.Result.DONE;
    }

    // ---------- To the Moon ----------

    static boolean isUp(LivingEntity who) { return UP.containsKey(who.getUUID()); }

    static AbilityWheel.Result toTheMoon(ServerPlayer you, ServerLevel sl) {
        if (isUp(you)) {
            comesDown(you, sl);
            return AbilityWheel.Result.FREE;
        }
        if (!Teleport.canGo(you) || Teleport.isStopped(you)) return BlackEmperorPathway.refuse(you, "Something holds you on the ground.");
        if (looksAtTheMoon(you, sl)) {
            Vec3 from = you.position();
            leaps(you, sl);
            Later.run(sl, 8, () -> {
                if (you.isAlive() && you.level() == sl && Teleport.of(you).go(sl, new Vec3(from.x, Math.max(sl.getMaxY(), from.y) + 60, from.z))) {
                    UP.put(you.getUUID(), new Up(you, from, sl.getGameTime() + ON_THE_MOON));
                    HudTimer.show(you, MOON, "On the moon", ON_THE_MOON, BlackEmperorPathway.GOLD & 0xFFFFFF);
                    you.sendOverlayMessage(Component.literal("Look at where you want to come down, and use the key again."));
                }
            });
            return AbilityWheel.Result.DONE;
        }
        Vec3 at = target(you, sl, JUMP);
        if (at == null) return BlackEmperorPathway.refuse(you, "There is no ground there to come down on.");
        leaps(you, sl);
        Later.run(sl, 8, () -> falls(you, sl, at));
        return AbilityWheel.Result.DONE;
    }

    private static void leaps(ServerPlayer you, ServerLevel sl) {
        BlackEmperorFx.at(sl, BlackEmperorFx.run("moon_jump", 18), you.position(), you.getYRot());
        Spells.sound(sl, you.position(), SoundEvents.WIND_CHARGE_BURST.value(), 1.5f, .5f);
        FallGuard.protect(you, 200);
        you.setDeltaMovement(0, 2.6, 0);
        you.hurtMarked = true;
    }

    /** Within so many degrees of it, at night, under the open sky. */
    static boolean looksAtTheMoon(ServerPlayer you, ServerLevel sl) {
        if (!sl.dimensionType().hasSkyLight() || !sl.isDarkOutside()) return false;
        double angle = Math.toRadians(sl.environmentAttributes().getValue(EnvironmentAttributes.MOON_ANGLE, you.blockPosition()));
        return new Vec3(-Math.sin(angle), Math.cos(angle), 0).dot(you.getLookAngle()) > .985 && Spells.aimPoint(you, sl, 200).distanceTo(you.getEyePosition()) > 199;
    }

    private static @Nullable Vec3 target(ServerPlayer you, ServerLevel sl, double range) {
        Vec3 eye = you.getEyePosition(), at = Spells.aimPoint(you, sl, range);
        SafeSpots.load(sl, at);
        at = Spells.aimPoint(you, sl, range);
        if (at.distanceTo(eye) > range - .5) at = Spells.groundAt(you, sl, at);
        return SafeSpots.landing(you, sl, at, 4, true);
    }

    /** A moment high over it, and then all of him. */
    private static void falls(ServerPlayer you, ServerLevel sl, Vec3 at) {
        if (!you.isAlive() || you.level() != sl || !Teleport.of(you).fallGuard(120).go(sl, at.add(0, 12, 0))) return;
        Gravity.clear(you, MOON);
        Later.repeat(sl, 1, 40, tick -> {
            if (!Spells.casterStillHere(you, sl)) return false;
            if (tick < 39 && you.getY() > at.y + .6 && !(tick > 2 && you.onGround())) {
                you.setDeltaMovement(0, -2, 0);
                you.hurtMarked = true;
                return true;
            }
            you.teleportTo(at.x, at.y, at.z);
            you.resetFallDistance();
            BlackEmperorFx.at(sl, BlackEmperorFx.run("moon_crater", 40), at, you.getYRot());
            Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 2f, .5f);
            for (LivingEntity one : Spells.enemiesAround(you, sl, at, CRATER)) {
                Spells.strike(you, one, LANDS * BlackEmperorPathway.growth(you, 2));
                Spells.push(one, at, 1.1, .5);
            }
            return false;
        });
    }

    private static void comesDown(ServerPlayer you, ServerLevel sl) {
        Up up = UP.remove(you.getUUID());
        HudTimer.hide(you, MOON);
        Gravity.clear(you, MOON);
        Concealment.reveal(you);
        DamageWard.end(you, MOON);
        Vec3 at = target(you, sl, SEES);
        if (at == null || you.getLookAngle().y > -.1) at = up == null ? null : up.from;
        if (at != null) falls(you, sl, at);
    }

    private static void stands(UUID id) {
        Up up = UP.get(id);
        ServerPlayer you = up.who;
        if (you.isRemoved() || !(you.level() instanceof ServerLevel sl)) UP.remove(id);
        else {
            long left = up.until - sl.getGameTime();
            if (left <= 0) {
                comesDown(you, sl);
                return;
            }
            Vec3 feet = new Vec3(up.from.x, Math.max(sl.getMaxY(), up.from.y) + 60, up.from.z);
            if (you.position().distanceToSqr(feet) > 9) you.teleportTo(feet.x, feet.y, feet.z);
            Gravity.set(you, MOON, 0, 5);
            Vec3 moves = you.getDeltaMovement();
            if (Math.abs(moves.y) > .02) {
                you.setDeltaMovement(0, 0, 0);
                you.hurtMarked = true;
            }
            you.resetFallDistance();
            if (left % 10 != 0) return;
            Concealment.hide(you, 20);
            DamageWard.grant(you, MOON, 20, (source, amount) -> true);
            if (left % 40 == 0) ParticleShapes.model(sl, BlackEmperorModels.of("moon").glow().lifetime(44).fade(0, 4), feet.add(0, -5.9, 0), 0, 0f, 0f);
        }
    }

    static void forget(LivingEntity who) {
        if (UP.remove(who.getUUID()) == null) return;
        Gravity.clear(who, MOON);
        DamageWard.end(who, MOON);
    }

    static void stops() {
        UP.clear();
        FALLING.clear();
        ROTTING.clear();
    }
}
