package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Control Flames: light, put out, whip, pull, a ring that goes with you, and a blast that waits. One more thing to do with a flame: one way(...) below. */
final class ControlFlames {

    static final double REACH = 30, WHIP = 8, RING = 3.5;
    static final float LASHES = 4, THROWN = 8, BURNS = 2;
    static final int WAITS = 40, RINGS = 300, AIR = 200;

    interface Do { boolean does(ServerPlayer you, ServerLevel sl, int sequence); }
    record Way(String id, String icon, String name, String says, int from, Do does) {}

    static final Map<String, Way> WAYS = new LinkedHashMap<>();
    private record Ring(LivingEntity you, ServerLevel sl, long until) {}
    private static final Map<UUID, Ring> RINGED = new HashMap<>();
    /** Fires of yours that burn only whom you want (Sequence 2), and those out of the air, which go out. */
    private static final Map<BlockPos, UUID> OWN = new HashMap<>();

    static {
        way("call", "flames_call", "Light", "A fire where you look, if anything there can burn. From Sequence 4 on out of the air, and from 3 on wherever it has burned before.", 7, ControlFlames::lights);
        way("out", "flames_out", "Put out", "Every flame within 30 blocks of where you look goes out, on somebody too.", 7, ControlFlames::putsOut);
        way("whip", "flames_whip", "Whip", "A lash of fire, 8 blocks long: 4 damage, and they burn.", 7, ControlFlames::whips);
        way("wait", "flames_wait", "Hold back", "A fireball or a blast that is about to go off waits for 2 seconds.", 7, ControlFlames::waits);
        way("pull", "flames_jump_friend", "Pull and throw", "The fire of somebody who burns comes to your hand, and you throw it on: 8 damage.", 6, ControlFlames::pulls);
        way("ring", "flames_ring", "A ring", "Flames go round with you for 15 seconds and burn whoever comes too near.", 5, (you, sl, sequence) -> {
            int ticks = FoolPathway.grownTime(you, 7, RINGS);
            RINGED.put(you.getUUID(), new Ring(you, sl, sl.getGameTime() + ticks));
            GraftFx.flameRing(Eyes.all(sl), you, ticks, FoolPathway.tag("ring", you));
            return true;
        });
    }

    private ControlFlames() {}

    private static void way(String id, String icon, String name, String says, int from, Do does) { WAYS.put(id, new Way(id, icon, name, says, from, does)); }

    static void choose(ServerPlayer player) {
        int sequence = FoolPathway.sequenceOf(player);
        AbilityList list = AbilityList.create("fool_flames").title("The flames shall...");
        List<Way> all = List.copyOf(WAYS.values());
        for (Way one : all) list.row(FoolPathway.icon(one.icon), one.name, sequence > one.from ? "Sequence " + one.from : "").description(one.says).locked(sequence > one.from).marked(one.id.equals(Kept.chosen(player, "control_flames", "whip")));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            Kept.choose(you, "control_flames", all.get(picks.getFirst()).id);
            FoolPathway.fire(you, "control_flames");
        }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        Way way = WAYS.getOrDefault(Kept.chosen(player, "control_flames", "whip"), WAYS.get("whip"));
        if (sequence > way.from) way = WAYS.get("whip");
        return way.does.does(player, sl, sequence) ? AbilityWheel.Result.DONE : FoolPathway.refuse(player, "There is nothing that burns, or that can");
    }

    static double reach(LivingEntity you) { return FoolPathway.grownReach(you, 7, REACH); }

    /** Fire, or from Sequence 1 on frost: fire and frost have changed places. */
    static void burns(LivingEntity you, LivingEntity one, float damage, int seconds) {
        boolean cold = FoolPathway.sequenceOf(you) <= 1;
        if (damage > 0) FoolPathway.strikeFlat(you, one, damage, FoolPathway.How.PLAIN);
        if (!cold) one.igniteForSeconds(seconds);
        else {
            one.setTicksFrozen(Math.max(one.getTicksFrozen(), one.getTicksRequiredToFreeze() + 40 * seconds));
            Tempo.apply(one, "fool_cold_flames", .6, 20 * seconds);
        }
    }

    private static boolean lights(ServerPlayer you, ServerLevel sl, int sequence) {
        LivingEntity target = Spells.aimEnemy(you, sl, reach(you));
        if (target != null && sequence <= 4) {                                                           // out of the air, on them
            GraftFx.flameRises(Eyes.all(sl), target.position(), 1, true);
            burns(you, target, FoolPathway.grown(you, 7, LASHES), 6);
            return true;
        }
        if (!(you.pick(reach(you), 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return false;
        List<BlockPos> where = new ArrayList<>(List.of(hit.getBlockPos().relative(hit.getDirection())));
        if (sequence <= 3) for (BlockPos old : Flames.burnedNear(sl, hit.getLocation(), 8)) if (where.size() < 12) where.add(old);
        boolean lit = false;
        for (BlockPos pos : where) {
            BlockState at = sl.getBlockState(pos), below = sl.getBlockState(pos.below());
            if (at.is(BlockTags.CAMPFIRES) && !at.getValue(BlockStateProperties.LIT)) sl.setBlockAndUpdate(pos, at.setValue(BlockStateProperties.LIT, true));
            else if (sl.getBlockState(hit.getBlockPos()).is(BlockTags.CAMPFIRES) && pos == where.getFirst()) sl.setBlockAndUpdate(hit.getBlockPos(), sl.getBlockState(hit.getBlockPos()).setValue(BlockStateProperties.LIT, true));
            else {
                if (!at.isAir() || !(sequence <= 4 || below.isFlammable(sl, pos.below(), Direction.UP) || below.is(BlockTags.INFINIBURN_OVERWORLD) || Flames.near(you, sl, 5) && below.isFaceSturdy(sl, pos.below(), Direction.UP))) continue;
                BlockState fire = BaseFireBlock.getState(sl, pos);
                if (!fire.canSurvive(sl, pos)) continue;
                sl.setBlockAndUpdate(pos, fire);
                OWN.put(pos.immutable(), you.getUUID());
                if (!below.is(BlockTags.INFINIBURN_OVERWORLD) && !below.isFlammable(sl, pos.below(), Direction.UP)) keepsBurning(sl, pos.immutable(), fire);
            }
            Flames.lit(you, sl, pos);
            GraftFx.flameRises(Eyes.all(sl), Vec3.atBottomCenterOf(pos), 1, sequence <= 4);
            if (sequence <= 1) GraftFx.coldFlames(Eyes.all(sl), Vec3.atBottomCenterOf(pos), 1, AIR, "fool_cold_" + pos.asLong());
            lit = true;
        }
        return lit;
    }

    /** A flame out of the air burns for ten seconds, on whatever it stands. */
    private static void keepsBurning(ServerLevel sl, BlockPos pos, BlockState fire) {
        Later.repeat(sl, 10, AIR, tick -> {
            if (sl.isLoaded(pos) && sl.getBlockState(pos).isAir() && fire.canSurvive(sl, pos) && OWN.containsKey(pos)) sl.setBlockAndUpdate(pos, fire);
            return OWN.containsKey(pos);
        }, () -> {
            if (OWN.remove(pos) != null && sl.isLoaded(pos) && sl.getBlockState(pos).is(BlockTags.FIRE)) sl.removeBlock(pos, false);
        });
    }

    private static boolean putsOut(ServerPlayer you, ServerLevel sl, int sequence) {
        Eyes all = Eyes.all(sl);
        int n = 0;
        for (Flames.Flame one : Flames.around(you, sl, you.position(), reach(you))) {
            if (one.one() instanceof LivingEntity body) {
                if (!Spells.isEnemy(you, body)) body.clearFire();
                else continue;
            } else {
                BlockState state = sl.getBlockState(one.pos());
                if (state.is(BlockTags.FIRE)) sl.removeBlock(one.pos(), false);
                else if (state.is(BlockTags.CAMPFIRES)) sl.setBlockAndUpdate(one.pos(), state.setValue(BlockStateProperties.LIT, false));
                else continue;
                OWN.remove(one.pos());
            }
            if (n++ < 12) GraftFx.flameDies(all, one.at(), 1);
        }
        if (you.isOnFire()) {
            you.clearFire();
            n++;
        }
        return n > 0;
    }

    private static boolean whips(ServerPlayer you, ServerLevel sl, int sequence) {
        if (sequence > 4 && !Flames.near(you, sl, reach(you)) && !FoolPassives.spark(you)) return false;
        Vec3 end = FoolPathway.aimedEnd(you, sl, you.getEyePosition(), FoolPathway.grownReach(you, 7, WHIP));
        GraftFx.whip(Eyes.all(sl), you, end);
        Later.run(sl, GraftFx.WHIP_SNAPS, () -> {
            List<LivingEntity> hit = new ArrayList<>(Spells.enemiesOnLine(you, sl, you.getEyePosition(), end, .6));
            for (LivingEntity one : hit) burns(you, one, FoolPathway.grown(you, 7, LASHES), 4);
        });
        return true;
    }

    /** Fireballs, lit TNT, a creeper that hisses: they stand still for two seconds. At Sequence 0 a flame obeys you, whoever lit it: it goes back to them. */
    private static boolean waits(ServerPlayer you, ServerLevel sl, int sequence) {
        int ticks = FoolPathway.grownTime(you, 7, WAITS);
        boolean any = false;
        for (Entity one : sl.getEntities(you, you.getBoundingBox().inflate(reach(you)), one -> one instanceof AbstractHurtingProjectile || one instanceof PrimedTnt || one instanceof Creeper creeper && creeper.getSwellDir() > 0)) {
            any = true;
            GraftFx.flameWaits(Eyes.all(sl), one.position(), 1, ticks, FoolPathway.tag("waits", one));
            if (one instanceof Creeper creeper) {
                Intentions.breakOff(creeper, sl, ticks);
                continue;
            }
            if (sequence == 0 && one instanceof AbstractHurtingProjectile ball && ball.getOwner() instanceof LivingEntity owner && Spells.isEnemy(you, owner)) {
                Graft.projectileBack(ball, owner, you);
                continue;
            }
            Vec3 way = one.getDeltaMovement(), at = one.position();
            int fuse = one instanceof PrimedTnt tnt ? tnt.getFuse() : 0;
            Later.repeat(sl, 1, ticks, tick -> {
                if (one.isRemoved()) return false;
                one.setPos(at);
                one.setDeltaMovement(Vec3.ZERO);
                if (one instanceof PrimedTnt tnt) tnt.setFuse(Math.max(2, fuse));
                return true;
            }, () -> { if (!one.isRemoved()) one.setDeltaMovement(way); });
        }
        return any;
    }

    private static boolean pulls(ServerPlayer you, ServerLevel sl, int sequence) {
        LivingEntity burning = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(reach(you)), one -> one != you && one.isOnFire()), you);
        if (burning == null) return false;
        LivingEntity aimed = Spells.aimEnemy(you, sl, reach(you)), target = aimed != null ? aimed : FoolPathway.nextTo(you, burning, sl, reach(you)) instanceof LivingEntity other ? other : burning;
        burning.clearFire();
        GraftFx.flamePulled(Eyes.all(sl), burning, you);
        Later.run(sl, GraftFx.FIRE_PULLED, () -> {
            if (!you.isAlive() || !target.isAlive()) return;
            Vec3 from = you.getEyePosition(), to = target.getBoundingBox().getCenter();
            int ticks = Math.max(3, (int) (from.distanceTo(to) / 1.5));
            GraftFx.flameBall(Eyes.all(sl), from, to, ticks);
            Later.run(sl, ticks, () -> { if (target.isAlive()) burns(you, target, FoolPathway.grown(you, 6, THROWN), 5); });
        });
        return true;
    }

    /** Your own fire burns only those you want to burn (Sequence 2), and at 0 so does every other. */
    static boolean spares(LivingEntity who, DamageSource source) {
        if (!source.is(DamageTypeTags.IS_FIRE) || source.getEntity() != null) return false;
        if (FoolPathway.isFool(who, 0)) return true;
        if (OWN.isEmpty() || !(who.level() instanceof ServerLevel sl)) return false;
        for (BlockPos pos : BlockPos.betweenClosed(who.blockPosition().offset(-1, 0, -1), who.blockPosition().offset(1, 1, 1))) if (OWN.get(pos) instanceof UUID by && sl.getPlayerByUUID(by) instanceof Player you && FoolPathway.isFool(you, 2) && !Spells.isEnemy(you, who)) return true;
        return false;
    }

    static void tick(long time) {
        if (RINGED.isEmpty() || time % 10 != 0) return;
        for (Ring ring : List.copyOf(RINGED.values())) {
            if (ring.until <= ring.sl.getGameTime() || !ring.you.isAlive() || ring.you.level() != ring.sl) {
                RINGED.remove(ring.you.getUUID(), ring);
                continue;
            }
            for (LivingEntity one : FoolPathway.foes(ring.you, ring.sl, ring.you.position(), RING)) burns(ring.you, one, FoolPathway.grown(ring.you, 7, BURNS), 2);
        }
    }

    static void forget(UUID who) { RINGED.remove(who); }

    static void stops() {
        RINGED.clear();
        OWN.clear();
    }
}
