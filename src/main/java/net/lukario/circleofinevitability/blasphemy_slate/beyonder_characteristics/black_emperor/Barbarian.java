package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Key 2, Barbarian (Sequence 8): what the law cannot solve, force will. That is also one of the rules. */
final class Barbarian {

    static final float HEAD_ON = 8, THROWN = 8, BREAKS = 12, BEHIND = 10;
    static final double RUNS = 10, GRABS_WITHIN = 3, THROWS = 10, HITS_WITHIN = 4.5;
    static final int CONTEMPT_TICKS = 120, SHIELD_GONE = 100, BLOCKS_BACK = 6000, MOST_CONTEMPT = 4;

    private static final class Scorn {
        long until;
        int blows;
    }

    private static final Map<UUID, Scorn> CONTEMPT = new HashMap<>();
    private static final Set<UUID> RUNNING = new HashSet<>();

    private Barbarian() {}

    static void init() {
        Spells.addMoveImmunity(Barbarian::isContemptuous);
        Root.addImmunity((one, what) -> isContemptuous(one));
        Fear.addImmunity(Barbarian::isContemptuous);
        Slumber.addImmunity(Barbarian::isContemptuous);
    }

    private static float strength(LivingEntity one) { return BlackEmperorPathway.growth(one, BlackEmperorPathway.BARBARIAN); }

    // ---------- Head-On ----------

    static boolean isRunning(LivingEntity one) { return !RUNNING.isEmpty() && RUNNING.contains(one.getUUID()); }

    /** A blow from the front, while one runs at it. */
    static boolean fromTheFront(LivingEntity runner, LivingEntity attacker) { return isRunning(runner) && Threats.angleOff(runner, attacker.position()) <= 60; }

    static AbilityWheel.Result headOn(ServerPlayer player, ServerLevel sl) {
        Vec3 way = Spells.flatLook(player).normalize(), start = player.position();
        boolean through = BlackEmperorPathway.isBlackEmperor(player, 6);
        Set<LivingEntity> hit = new HashSet<>();
        RUNNING.add(player.getUUID());
        BlackEmperorFx.on(sl, BlackEmperorFx.run("head_on", 14), player, -player.getBbHeight(), null);
        Spells.sound(sl, start, SoundEvents.RAVAGER_ROAR, .5f, 1.6f);
        Later.repeat(sl, 1, 14, tick -> {
            if (!Spells.casterStillHere(player, sl) || player.position().subtract(start).horizontalDistance() >= RUNS - .5) return false;
            if (through) clearTheWay(player, sl, way);
            player.setDeltaMovement(way.x * .95, player.onGround() ? .02 : Math.min(player.getDeltaMovement().y, 0), way.z * .95);
            player.hurtMarked = true;
            Vec3 body = player.getBoundingBox().getCenter();
            for (LivingEntity one : Spells.enemiesOnLine(player, sl, body, body.add(way.scale(1.8)), .7)) {
                if (!hit.add(one)) continue;
                Spells.strike(player, one, HEAD_ON * strength(player));
                Spells.push(one, player.position().subtract(way), .9, .35);
                Spells.sound(sl, one.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, .8f);
            }
            return true;
        }, () -> {
            RUNNING.remove(player.getUUID());
            player.setDeltaMovement(player.getDeltaMovement().multiply(.2, 1, .2));
            player.hurtMarked = true;
        });
        return AbilityWheel.Result.DONE;
    }

    /** Glass, leaves, fences and wooden doors: they come back after 5 minutes. */
    private static void clearTheWay(ServerPlayer player, ServerLevel sl, Vec3 way) {
        BlockPos feet = BlockPos.containing(player.position().add(way.scale(1.1)));
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 2, 1))) {
            BlockState state = sl.getBlockState(pos);
            if (Threats.angleOff(player, Vec3.atCenterOf(pos)) > 75 || !isFlimsy(state)) continue;
            BlockPos at = pos.immutable();
            sl.levelEvent(2001, at, net.minecraft.world.level.block.Block.getId(state));
            EatenBlocks.eat(player, sl, at, BLOCKS_BACK);
        }
    }

    static boolean isFlimsy(BlockState state) {
        return state.getBlock() instanceof TransparentBlock || state.getBlock() instanceof IronBarsBlock && !state.is(net.minecraft.world.level.block.Blocks.IRON_BARS)
                || state.getBlock() instanceof FenceBlock || state.is(BlockTags.LEAVES) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.WOODEN_DOORS) || state.is(BlockTags.WOODEN_TRAPDOORS);
    }

    // ---------- Thrown Out ----------

    static AbilityWheel.Result thrownOut(ServerPlayer player, ServerLevel sl) {
        LivingEntity one = Spells.aimEnemy(player, sl, GRABS_WITHIN + 1);
        if (one == null || Spells.distanceToBody(one, player.getEyePosition()) > GRABS_WITHIN + .5) return BlackEmperorPathway.refuse(player, "Nobody is close enough to take hold of.");
        if (Spells.isBoss(one) || Spells.cannotBeMoved(one)) return BlackEmperorPathway.refuse(player, one.getName().getString() + " cannot be thrown.");
        player.swing(InteractionHand.MAIN_HAND, true);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("grip", 12), one, -one.getBbHeight() * .5, player);
        Spells.sound(sl, one.position(), SoundEvents.IRON_GOLEM_ATTACK, 1f, .8f);
        Vec3 way = Spells.flatLook(player).normalize();
        double lift = Math.clamp(.42 + player.getLookAngle().y * .5, .3, .9);
        Deeds.thrown(one, 40);
        one.setDeltaMovement(way.x * THROWS / 8.5, lift, way.z * THROWS / 8.5);
        one.hurtMarked = true;
        float damage = THROWN * strength(player);
        Set<LivingEntity> hit = new HashSet<>(Set.of(one));
        Later.repeat(sl, 1, 40, tick -> {
            if (!one.isAlive() || one.level() != sl || !Spells.casterStillHere(player, sl)) return false;
            if (tick < 2) return true;
            for (LivingEntity other : Spells.enemiesAround(player, sl, one.getBoundingBox().getCenter(), 1.6)) if (hit.add(other)) {
                Spells.strike(player, other, damage);
                Spells.push(other, one.position().subtract(way), .5, .25);
            }
            return !one.horizontalCollision && !(tick > 4 && (one.onGround() || one.isInWater())) && hit.size() < 6;
        }, () -> {
            if (!one.isAlive() || one.level() != sl) return;
            BlackEmperorFx.at(sl, BlackEmperorFx.run("impact", 16), one.position(), player.getYRot());
            Spells.sound(sl, one.position(), SoundEvents.GENERIC_BIG_FALL, 1f, .8f);
            if (Spells.casterStillHere(player, sl)) Spells.strike(player, one, damage);
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- Break It Down ----------

    static AbilityWheel.Result breakItDown(ServerPlayer player, ServerLevel sl) {
        Vec3 eye = player.getEyePosition(), way = player.getLookAngle(), reach = eye.add(way.scale(HITS_WITHIN));
        List<Wall.Raised> walls = Wall.crossedBy(sl, eye, reach).stream().filter(one -> Spells.isEnemy(player, one.owner())).toList();
        List<Dome.Raised> domes = Dome.crossedBy(sl, eye, reach).stream().filter(one -> Spells.isEnemy(player, one.owner())).toList();
        LivingEntity target = Spells.firstEnemyOnLine(player, sl, eye, Spells.aimPoint(player, sl, HITS_WITHIN), .4);
        BlockPos door = closedDoor(sl, eye, way);
        if (target == null && walls.isEmpty() && domes.isEmpty() && door == null) return BlackEmperorPathway.refuse(player, "There is nothing here to break.");
        player.swing(InteractionHand.MAIN_HAND, true);
        float damage = BREAKS * strength(player);
        if (target != null) {
            boolean shielded = target.isBlocking() || target.getOffhandItem().is(Items.SHIELD) || target.getMainHandItem().is(Items.SHIELD);
            target.stopUsingItem();
            DeedBans.forbid(target, Deeds.BLOCKS, SHIELD_GONE);
            if (target instanceof Player other) other.getCooldowns().addCooldown(new ItemStack(Items.SHIELD), SHIELD_GONE);
            if (shielded) BlackEmperorFx.on(sl, BlackEmperorFx.run("broken_shield", 18), target, -target.getBbHeight(), player);
            Spells.strike(player, target, damage);
        }
        Vec3 breach = null;
        // a hundred points of damage bring down any conjured thing, and here a blow counts three times
        float share = Math.min(1, damage * 3 / 100);
        if (!walls.isEmpty()) {
            for (Wall.Raised one : walls) Wall.wearNear(sl, reach, 64, owner -> owner == one.owner(), share);
            breach = eye.add(way.scale(2));
        }
        if (!domes.isEmpty()) {
            for (Dome.Raised one : domes) Dome.wearNear(sl, one.center(), 2, owner -> owner == one.owner(), share);
            breach = eye.add(way.scale(2));
        }
        if (door != null) {
            open(sl, door);
            breach = Vec3.atCenterOf(door);
        }
        if (breach != null) {
            BlackEmperorFx.at(sl, BlackEmperorFx.run("wall_breach", 18), breach.add(0, -1.5, 0), player.getYRot() + 180);
            for (LivingEntity one : Spells.enemiesOnLine(player, sl, breach, breach.add(Spells.flatLook(player).scale(4)), 1))
                if (one != target) Spells.strike(player, one, BEHIND * strength(player));
        }
        Spells.sound(sl, reach, breach != null ? SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR : SoundEvents.PLAYER_ATTACK_CRIT, 1f, .8f);
        return AbilityWheel.Result.DONE;
    }

    /** A door, a gate or a trapdoor that is shut, of iron too. */
    private static @Nullable BlockPos closedDoor(ServerLevel sl, Vec3 eye, Vec3 way) {
        for (double far = 0; far <= HITS_WITHIN; far += .25) {
            BlockPos pos = BlockPos.containing(eye.add(way.scale(far)));
            BlockState state = sl.getBlockState(pos);
            if (isDoor(state) && !state.getValue(BlockStateProperties.OPEN)) return pos;
            if (state.isSolidRender()) return null;
        }
        return null;
    }

    private static boolean isDoor(BlockState state) {
        return state.hasProperty(BlockStateProperties.OPEN) && (state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES));
    }

    private static void open(ServerLevel sl, BlockPos pos) {
        sl.setBlock(pos, sl.getBlockState(pos).setValue(BlockStateProperties.OPEN, true), 3);     // a door's other half follows by itself
    }

    // ---------- Contempt ----------

    static AbilityWheel.Result contempt(ServerPlayer player, ServerLevel sl) {
        Root.remove(player);
        Fear.end(player);
        Slumber.wake(player);
        Taunt.remove(player);
        Scorn scorn = new Scorn();
        scorn.until = sl.getGameTime() + CONTEMPT_TICKS;
        CONTEMPT.put(player.getUUID(), scorn);
        DeedBans.forbid(player, Deeds.BLOCKS, CONTEMPT_TICKS);
        player.stopUsingItem();
        for (var effect : List.of(MobEffects.SLOWNESS, MobEffects.LEVITATION, MobEffects.WEAKNESS, MobEffects.MINING_FATIGUE)) player.removeEffect(effect);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("contempt", 30), player, -player.getBbHeight(), null);
        Spells.sound(sl, player.position(), SoundEvents.CHAIN_BREAK, 1.2f, .7f);
        return AbilityWheel.Result.DONE;
    }

    static boolean isContemptuous(LivingEntity one) { return scorn(one) != null; }

    private static @Nullable Scorn scorn(LivingEntity one) {
        Scorn scorn = CONTEMPT.isEmpty() ? null : CONTEMPT.get(one.getUUID());
        return scorn != null && scorn.until > one.level().getGameTime() ? scorn : null;
    }

    /** What it does not let near: whatever slows, lifts or weakens. */
    static boolean scorns(LivingEntity one, net.minecraft.core.Holder<MobEffect> effect) {
        return (effect == MobEffects.SLOWNESS || effect == MobEffects.LEVITATION || effect == MobEffects.WEAKNESS || effect == MobEffects.MINING_FATIGUE) && isContemptuous(one);
    }

    static void took(LivingEntity one, ServerLevel sl) {
        Scorn scorn = scorn(one);
        if (scorn == null || scorn.blows >= MOST_CONTEMPT) return;
        scorn.blows++;
        BlackEmperorFx.on(sl, BlackEmperorFx.still("contempt_count", scorn.blows, 40), one, .4, null);
    }

    /** How much harder the next blow is, and it is used up. */
    static float release(LivingEntity one) {
        Scorn scorn = scorn(one);
        if (scorn == null || scorn.blows == 0) return 1;
        float more = 1 + .25f * scorn.blows;
        scorn.blows = 0;
        return more;
    }

    static void forget(LivingEntity who) {
        CONTEMPT.remove(who.getUUID());
        RUNNING.remove(who.getUUID());
    }

    static void stops() {
        CONTEMPT.clear();
        RUNNING.clear();
    }
}
