package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.MysteriesFx.Miracle;
import net.lukario.circleofinevitability.combat.Confiscated;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Deafened;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Struck by a Miracle: the least likely thing that can happen to somebody. One more miracle: a value in MysteriesFx.Miracle (its look, its icon) and one line in the static block. */
final class StruckByAMiracle {

    static final double REACH = 32, WIDE = 4, SAW = 32;
    static final int PINS = 40, UNDER = 20, DARK = 40, UNUSABLE = 200, DRIVES = 24, JUMPS = 3;

    /** What came down, on whom, and everybody it hit. */
    record Hit(LivingEntity you, ServerLevel sl, LivingEntity target, Vec3 at, List<LivingEntity> all, float damage, float yaw) {
        void strikes(LivingEntity one) { FoolPathway.strike(you, one, damage, FoolPathway.How.THROUGH); }
    }
    interface Then { void does(Hit hit); }
    record Is(String says, Then then) {}
    static final Map<Miracle, Is> MIRACLES = new EnumMap<>(Miracle.class);

    static {
        miracle(Miracle.TRAIN, "It drives on for 24 blocks and takes everybody in its way along.", StruckByAMiracle::drives);
        miracle(Miracle.ANCHOR, "It pins the target down for 2 seconds.", hit -> holds(hit, hit.target, "anchor", PINS, Set.of(RootRestriction.MOVE, RootRestriction.TELEPORT)));
        miracle(Miracle.WAVE, "It washes everybody 12 blocks away from you and puts out every fire.", hit -> {
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(hit.at).offset(-12, -4, -12), BlockPos.containing(hit.at).offset(12, 6, 12))) if (hit.sl.getBlockState(pos).getBlock() instanceof BaseFireBlock) hit.sl.removeBlock(pos, false);
            for (LivingEntity one : hit.all) {
                one.clearFire();
                Vec3 away = one.position().subtract(hit.you.position()).multiply(1, 0, 1);
                Vec3 flat = away.lengthSqr() < .01 ? Spells.flatLook(hit.you) : away.normalize();
                Later.repeat(hit.sl, 1, 10, tick -> goesAlong(one, flat.scale(1.25), tick < 2 ? .35 : one.getDeltaMovement().y));
            }
        });
        miracle(Miracle.WHALE, "It is twice as wide as the others, and nobody gets up for a second.", hit -> { for (LivingEntity one : hit.all) holds(hit, one, "whale", UNDER, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK)); });
        miracle(Miracle.LIGHTNING, "It jumps to three more enemies.", hit -> {
            Set<LivingEntity> had = new HashSet<>(hit.all);
            LivingEntity from = hit.target;
            for (int i = 0; i < JUMPS; i++) {
                List<LivingEntity> near = FoolPathway.foes(hit.you, hit.sl, from.position(), 12);
                near.removeAll(had);
                LivingEntity to = Spells.nearest(near, from.position());
                if (to == null) return;
                had.add(to);
                LivingEntity last = from;
                Later.run(hit.sl, 3 * i + 1, () -> {
                    if (!to.isAlive()) return;
                    MysteriesFx.jumps(Eyes.all(hit.sl), last, to);
                    hit.strikes(to);
                });
                from = to;
            }
        });
        miracle(Miracle.BELL, "Under it, it is dark and deaf for 2 seconds.", hit -> {
            Blind.apply(hit.target, DARK);
            Deafened.apply(hit.target, DARK);
        });
        miracle(Miracle.PIANO, "Everybody who sees it closes an eye.", hit -> { for (LivingEntity one : FoolPathway.foes(hit.you, hit.sl, hit.at, 24)) if (one == hit.target || one.hasLineOfSight(hit.target)) FiveEyes.fallsFor(hit.you, one, "piano"); });
        miracle(Miracle.WEAPON, "It can't be used for 10 seconds. A player's weapon stays whole.", hit -> {
            if (hit.target instanceof Player) Confiscated.take(hit.target, Set.of(EquipmentSlot.MAINHAND), UNUSABLE, hit.at);
            else hit.target.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        });
    }

    /** From Sequence 1 on: the two that come next. */
    private static final Map<UUID, Miracle[]> NEXT = new HashMap<>();
    /** The key was held: the second one. */
    static boolean second;

    private StruckByAMiracle() {}

    private static void miracle(Miracle miracle, String says, Then then) { MIRACLES.put(miracle, new Is(says, then)); }

    private static Miracle[] next(LivingEntity you) {
        return NEXT.computeIfAbsent(you.getUUID(), id -> {
            Miracle one = Miracle.any(you.getRandom()), other = one;
            while (other == one) other = Miracle.any(you.getRandom());
            return new Miracle[]{one, other};
        });
    }

    /** While it is the ability on the key, the two are in the corner of your screen: a tap takes the first, holding the key the second. */
    static void shows(ServerPlayer you) {
        boolean picks = FoolPathway.sequenceOf(you) <= 1 && FoolPathway.MYSTERIES_KEY.lastPick(you) != null && FoolPathway.MYSTERIES_KEY.lastPick(you).key().equals("struck_by_a_miracle");
        if (picks) FoolHud.nextMiracles(you, next(you)[0], next(you)[1]);
        else FoolHud.hideMiracles(you);
    }

    /** For the tests, and for whoever knows what will happen. */
    static void puts(LivingEntity you, Miracle first, Miracle second) { NEXT.put(you.getUUID(), new Miracle[]{first, second}); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, FoolPathway.grownReach(player, 2, REACH));
        if (target == null) return FoolPathway.refuse(player, "Look at an enemy");
        Miracle miracle = NEXT.containsKey(player.getUUID()) || FoolPathway.sequenceOf(player) <= 1 ? next(player)[second ? 1 : 0] : Miracle.any(player.getRandom());
        NEXT.remove(player.getUUID());
        strikes(player, sl, target, miracle);
        shows(player);
        return AbilityWheel.Result.DONE;
    }

    static void strikes(LivingEntity you, ServerLevel sl, LivingEntity target, Miracle miracle) {
        Vec3 way = target.position().subtract(you.position()).multiply(1, 0, 1);
        float yaw = way.lengthSqr() < .01 ? you.getYRot() : Spells.yawOf(way.normalize());
        MysteriesFx.struck(Eyes.all(sl), target, miracle, yaw);
        Vec3[] last = {target.position()};
        Later.run(sl, miracle.strikes, () -> {
            if (!you.isAlive() || you.level() != sl) return;
            if (target.isAlive() && target.level() == sl) last[0] = target.position();
            double wide = miracle == Miracle.WHALE ? WIDE * 2 : WIDE;
            List<LivingEntity> all = new ArrayList<>(FoolPathway.foes(you, sl, last[0], wide));
            if (target.isAlive() && target.level() == sl && !all.contains(target)) all.add(target);
            Hit hit = new Hit(you, sl, target, last[0], all, FoolGrowth.MIRACLE.floatAt(FoolPathway.sequenceOf(you)), yaw);
            for (LivingEntity one : all) hit.strikes(one);
            MIRACLES.get(miracle).then.does(hit);
            if (FoolPathway.sequenceOf(you) == 0 && seen(you, sl, last[0])) Wishes.earns(you, 1);
        });
    }

    /** Somebody who has nothing to do with it and will tell the story. */
    private static boolean seen(LivingEntity you, ServerLevel sl, Vec3 at) {
        return !sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(SAW), one -> one != you && one.isAlive() && !one.isSpectator() && (one instanceof AbstractVillager || one instanceof Player) && !Spells.isEnemy(you, one) | FoolPathway.onlyLivesHere(you, one)
                && sl.clip(new net.minecraft.world.level.ClipContext(one.getEyePosition(), at.add(0, 1, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, one)).getType() == net.minecraft.world.phys.HitResult.Type.MISS).isEmpty();
    }

    private static void holds(Hit hit, LivingEntity one, String trick, int ticks, Set<RootRestriction> how) {
        int time = one.isAlive() ? FoolPathway.hold(hit.you, one, trick, 2, ticks) : 0;
        if (time > 0) Root.applyOwned(one, "fool_" + trick, time, how);
    }

    private static boolean goesAlong(LivingEntity one, Vec3 way, double up) {
        if (!one.isAlive() || Spells.cannotBeMoved(one)) return false;
        one.setDeltaMovement(way.x, up, way.z);
        one.hurtMarked = true;
        return true;
    }

    /** One block a tick. Whoever stands in its way is struck once, and taken along. */
    private static void drives(Hit hit) {
        Vec3 way = Vec3.directionFromRotation(0, hit.yaw);
        Set<LivingEntity> on = new HashSet<>(hit.all);
        Later.repeat(hit.sl, 1, DRIVES, tick -> {
            Vec3 front = hit.at.add(way.scale(tick));
            for (LivingEntity one : FoolPathway.foes(hit.you, hit.sl, front, 2.5)) if (on.add(one)) hit.strikes(one);
            for (LivingEntity one : on) goesAlong(one, way.scale(1.1), Math.min(.1, one.getDeltaMovement().y));
            return true;
        });
    }

    static void forget(UUID who) { NEXT.remove(who); }

    static void stops() { NEXT.clear(); }
}
