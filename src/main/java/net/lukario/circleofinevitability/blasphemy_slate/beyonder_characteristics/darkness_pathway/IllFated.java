package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityTeleportEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ill-Fated Ground: a place where everything goes wrong for your enemies. Their shots bend away, what they drink works half as long, ladders give way, pearls crack,
 * food does not fill, and they get more and more Misfortune. One place for each of you at a time.
 */
final class IllFated {

    static final double REACH = 48, WIDE = 16, HIGH = 12, FOLLOWS = 64;
    static final int LASTS = 600, EVERY = 40, MOST = 15, RUNG = 200, AGAIN = 1200;

    private static final class Ground {
        final LivingEntity you;
        final ServerLevel sl;
        final double radius;
        final long begun, until;
        final boolean follows;
        Vec3 at;
        long shown;
        int turn;

        Ground(LivingEntity you, ServerLevel sl, Vec3 at, double radius, int ticks, boolean follows) {
            this.you = you;
            this.sl = sl;
            this.at = at;
            this.radius = radius;
            this.follows = follows;
            begun = shown = sl.getGameTime();
            until = begun + ticks;
        }

        boolean has(LivingEntity one) { return one.level() == sl && Math.abs(one.getY() - at.y) <= HIGH && one.position().subtract(at).horizontalDistance() <= radius; }

        String tag() { return DarknessPathway.tag("ill_fated" + turn % 2, you); }

        int left() { return (int) (until - sl.getGameTime()); }
    }

    private static final List<Ground> GROUNDS = new ArrayList<>();
    /** What they had in their stomach while they still chewed. */
    private static final Map<UUID, float[]> STOMACHS = new HashMap<>();

    static { EffectDuration.addRule((who, effect) -> isDrinking(who) && effect.getEffect().value().isBeneficial() && isOn(who) && runsOut(who) ? .5 : 1); }

    private IllFated() {}

    static void init() {}

    /** Somebody stands on ground that means them ill. */
    static boolean isOn(LivingEntity who) {
        if (GROUNDS.isEmpty()) return false;
        for (Ground ground : GROUNDS) if (ground.has(who) && Spells.isEnemy(ground.you, who)) return true;
        return false;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.aimGround(player, sl, REACH);
        if (at == null) return DarknessPathway.refuse(player, "Look at the ground that shall be ill-fated.");
        int sequence = DarknessPathway.sequenceOf(player);
        opens(player, sl, at, sequence == 0 ? WIDE * 3 : sequence == 1 ? WIDE * 1.5 : WIDE, sequence == 0 ? Math.max(LASTS, untilDawn(sl)) : LASTS);
        return AbilityWheel.Result.DONE;
    }

    private static int untilDawn(ServerLevel sl) { return (int) (24000 - Math.floorMod(sl.getOverworldClockTime(), 24000L)); }

    static void opens(LivingEntity you, ServerLevel sl, Vec3 at, double radius, int ticks) {
        ends(you);
        Ground ground = new Ground(you, sl, at, radius, ticks, DarknessPathway.sequenceOf(you) <= 1);
        GROUNDS.add(ground);
        MisfortuneFx.illGround(Eyes.all(sl), at, radius, ticks, ground.tag());
    }

    static void ends(LivingEntity you) {
        for (Ground ground : List.copyOf(GROUNDS)) if (ground.you == you) {
            GROUNDS.remove(ground);
            Eyes.all(ground.sl).clear(ground.at, ground.tag());
        }
    }

    /** Where it lies now, for whoever asks: null when you have none. */
    static @org.jetbrains.annotations.Nullable Vec3 where(LivingEntity you) {
        for (Ground ground : GROUNDS) if (ground.you == you) return ground.at;
        return null;
    }

    static void tick() {
        if (GROUNDS.isEmpty()) return;
        for (Ground ground : List.copyOf(GROUNDS)) {
            long now = ground.sl.getGameTime(), age = now - ground.begun;
            if (now >= ground.until || !ground.you.isAlive() || ground.you.isRemoved()) {
                ends(ground.you);
                continue;
            }
            if (age % 5 != 0) continue;
            boolean beat = age > 0 && age % EVERY == 0;
            if (beat && ground.follows) follows(ground);
            if (now - ground.shown >= AGAIN) shows(ground, ground.at);                                                    // whoever has come meanwhile sees it too
            for (LivingEntity one : Spells.enemiesAround(ground.you, ground.sl, ground.at, ground.radius + HIGH)) {
                if (!ground.has(one)) continue;
                if (beat && Misfortune.level(one) < MOST) Curse.gives(ground.you, one, 1, MOST);
                gives(ground, one);
            }
        }
    }

    /** From Sequence 1 on it goes where the most Misfortune is. */
    private static void follows(Ground ground) {
        LivingEntity worst = null;
        double most = 0;
        for (LivingEntity one : Spells.enemiesAround(ground.you, ground.sl, ground.at, ground.radius + FOLLOWS)) {
            double has = Misfortune.amount(one);
            if (has > most) {
                worst = one;
                most = has;
            }
        }
        if (worst == null || worst.position().distanceTo(ground.at) < 2) return;
        Vec3 there = Spells.groundNear(ground.you, ground.sl, worst.position(), 6);
        if (there != null) shows(ground, there);
    }

    private static void shows(Ground ground, Vec3 there) {
        Eyes.all(ground.sl).clear(ground.at, ground.tag());
        ground.turn++;
        ground.at = there;
        ground.shown = ground.sl.getGameTime();
        MisfortuneFx.illGroundStands(Eyes.all(ground.sl), there, ground.radius, ground.left(), ground.tag());
    }

    /** The ladder breaks under them. */
    private static void gives(Ground ground, LivingEntity one) {
        BlockPos rung = one.blockPosition();
        if (!one.onClimbable() || !ground.sl.getBlockState(rung).is(BlockTags.CLIMBABLE)) return;
        Broken.goes(ground.you, ground.sl, List.of(rung, rung.below(), rung.above()).stream().filter(pos -> ground.sl.getBlockState(pos).is(BlockTags.CLIMBABLE)).toList(), Vec3.atCenterOf(rung), RUNG);
        one.setDeltaMovement(one.getDeltaMovement().x, -.5, one.getDeltaMovement().z);
        one.hurtMarked = true;
        wrong(ground.sl, Vec3.atCenterOf(rung), Spells.flatLook(one), MisfortuneFx.Wrong.RUNG_BREAKS);
    }

    private static void wrong(ServerLevel sl, Vec3 at, Vec3 way, MisfortuneFx.Wrong what) { MisfortuneFx.goesWrong(Eyes.all(sl), at, way, what); }

    // ---------- what goes wrong ----------

    /** A shot that leaves an ill-fated hand flies wide. */
    static void shoots(Projectile shot, ServerLevel sl) {
        if (GROUNDS.isEmpty() || shot.tickCount > 0 || shot instanceof ThrownEnderpearl || shot instanceof FishingHook || !(shot.getOwner() instanceof LivingEntity one) || !isOn(one)) return;
        Vec3 way = shot.getDeltaMovement();
        if (way.lengthSqr() < 1e-4) return;
        shot.setDeltaMovement(Spells.turned(way, (sl.getRandom().nextBoolean() ? 1 : -1) * (15 + sl.getRandom().nextInt(20))));
        wrong(sl, shot.position(), way, MisfortuneFx.Wrong.ARROW_BENDS);
    }

    static void throwsPearl(EntityTeleportEvent.EnderPearl event) {
        if (GROUNDS.isEmpty() || !(event.getEntity() instanceof LivingEntity one) || !(one.level() instanceof ServerLevel sl) || !isOn(one)) return;
        Vec3 wanted = new Vec3(event.getTargetX(), event.getTargetY(), event.getTargetZ()), there = SafeSpots.randomStandSpot(sl, wanted, 6, 12, sl.getRandom());
        wrong(sl, wanted, wanted.subtract(one.position()), MisfortuneFx.Wrong.PEARL_CRACKS);
        if (there == null) there = one.position();
        event.setTargetX(there.x);
        event.setTargetY(there.y);
        event.setTargetZ(there.z);
    }

    private static boolean isDrinking(LivingEntity who) { return who.isUsingItem() && who.getUseItem().has(DataComponents.POTION_CONTENTS); }

    private static boolean runsOut(LivingEntity who) {
        if (who.level() instanceof ServerLevel sl) wrong(sl, who.getEyePosition(), Spells.flatLook(who), MisfortuneFx.Wrong.POTION_RUNS_OUT);
        return true;
    }

    /** What a potion heals at once is half as much too. */
    static float heals(LivingEntity who, float amount) { return !GROUNDS.isEmpty() && isDrinking(who) && isOn(who) ? amount / 2 : amount; }

    static void chews(LivingEntity who) {
        if (!GROUNDS.isEmpty() && who instanceof ServerPlayer player && player.getUseItem().has(DataComponents.FOOD) && isOn(player))
            STOMACHS.put(player.getUUID(), new float[]{player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()});
    }

    static void swallows(LivingEntity who) {
        if (STOMACHS.isEmpty() || !(who instanceof ServerPlayer player)) return;
        float[] had = STOMACHS.remove(player.getUUID());
        if (had == null || !isOn(player)) return;
        player.getFoodData().setFoodLevel((int) had[0]);
        player.getFoodData().setSaturation(had[1]);
        wrong(player.level(), player.getEyePosition(), Spells.flatLook(player), MisfortuneFx.Wrong.POTION_RUNS_OUT);
    }

    static void forget(LivingEntity who) {
        ends(who);
        STOMACHS.remove(who.getUUID());
    }

    static void stops() {
        GROUNDS.clear();
        STOMACHS.clear();
    }
}
