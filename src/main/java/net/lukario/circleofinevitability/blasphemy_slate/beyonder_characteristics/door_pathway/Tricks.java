package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.LateImage;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.ShotTurn;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 2, the Magician's tricks: small and quick, and each opens a lock. Two within four seconds are an Act (Acts). A new trick is one line in
 * TRICKS: its id (also its icon and its line in DoorGrowth), its name, its price, what the hover text says and what it does. What it does
 * returns where it happened and to whom (the Acts need that), or null when nothing happened.
 */
final class Tricks {

    @FunctionalInterface
    interface Does { @Nullable At cast(LivingEntity you, ServerLevel sl, Eye eye); }

    record At(Vec3 where, @Nullable LivingEntity target) {}
    record Trick(String id, String name, int cost, String text, Does does) {}
    record Last(String id, Vec3 where, @Nullable LivingEntity target, ServerLevel sl, long at) {}

    static final int TRICKMASTER = 8, FLASH_BLIND = 60, SCREEN = 160, FOG = 240, GREASE = 160, RIDES = 80, BEFORE_ESCAPE = 60;
    static final double WATCH = 16;
    static final float CHEAPER = .05f, MOST_CHEAPER = .4f, STRONGER = .03f;

    static final List<Trick> TRICKS = List.of(
            new Trick("flash", "Flash", 60, "Whoever looks your way within 8 blocks is blind for 3 seconds and loses you. Opens the Position lock.", Tricks::flash),
            new Trick("loud_noise", "Loud Noise", 60, "A bang where you look, up to 24 blocks away: creatures turn to it, and whoever stands close is deaf and stops what it was doing. Opens the Position lock.", Tricks::loudNoise),
            new Trick("black_screen", "Black Screen", 80, "A dark curtain for 8 seconds. No shot and no look gets through, but you and your friends do, unseen for 2 seconds. Opens the Concealment lock.", Tricks::blackScreen),
            new Trick("fog", "Fog", 90, "Fog for 15 blocks around you, 12 seconds long. Enemies see 3 blocks far in it. Opens the Concealment lock.", Tricks::fog),
            new Trick("gas_transfer", "Gas Transfer", 60, "Look at a cloud of poison, dragon's breath or potion to take it, then where it should go. It takes the poison out of your own lungs too. With nothing to take it is bad air: poison for 4 seconds. Opens the Space lock.", Tricks::gasTransfer),
            new Trick("object_manipulation", "Object Manipulation", 50, "Moves a thing within 5 blocks: a lever, a lid, an item into your hand, a shield aside. Or it bounces off somebody's head for 4. Opens the Space lock.", Tricks::objectManipulation),
            new Trick("escape_trick", "Escape Trick", 100, "Within 3 seconds after another trick you are suddenly 6 blocks away, and an image of you stays for 3 seconds. Opens the Space lock in whoever strikes it.", Tricks::escapeTrick),
            new Trick("freezing", "Freezing", 80, "A ray of 10 blocks: 6 damage, and half as fast for 3 seconds. Water freezes. Opens the lock of Seals.", Tricks::freezing),
            new Trick("tumble", "Tumble", 70, "Somebody within 12 blocks slips and lies for 1.5 seconds. Aimed at the ground it greases 5 blocks around for 8 seconds. Opens the lock of Seals.", Tricks::tumble),
            new Trick("wind", "Wind", 70, "A gale 10 blocks long: it throws everything back 8 blocks, turns arrows around and blows out fire. Opens the Door lock.", Tricks::wind),
            new Trick("electric_shock", "Electric Shock", 70, "By touch, or along whatever conducts: water, copper, iron, armour. 8 damage and half a second stunned. Opens the Door lock.", Tricks::electricShock),
            new Trick("ignition", "Ignition", 60, "You snap your fingers, and what you look at within 3 blocks burns: 4 damage and 5 seconds of fire. Candles, campfires, TNT and Creepers too. Opens the Door lock.", Tricks::ignition));

    private static final Map<UUID, Last> LAST = new HashMap<>();
    /** What somebody holds in their hand out of a cloud. */
    private static final Map<UUID, List<MobEffectInstance>> HOLDS = new HashMap<>();
    /** Whose fog, at Sequence 4 and stronger, hides everybody in it from being aimed at. */
    private static final Set<LivingEntity> THICK = new HashSet<>();

    static {
        Spells.addUnchoosableCheck((chooser, one) -> {
            if (THICK.isEmpty()) return false;
            THICK.removeIf(owner -> !Zone.isOpen(owner, "door_fog"));
            for (LivingEntity owner : THICK) if ((chooser == null || chooser != owner && !Spells.isFriend(owner, chooser)) && one.level() == owner.level() && Zone.covers(owner, "door_fog", one.position())) return true;
            return false;
        });
    }

    private Tricks() {}

    static AbilityWheel key(AbilityWheel wheel) {
        for (Trick trick : TRICKS) {
            DoorPathway.add(wheel, trick.id, trick.name, TRICKMASTER, trick.cost, (player, sl) -> cast(player, trick), trick.text)
                    .costBy((player, cost) -> Math.round(DoorPathway.price(player, trick.id, cost, cost, cost) * (Acts.follows(player, trick.id) != null ? .5f : 1) * (1 - Math.min(MOST_CHEAPER, CHEAPER * audience(player)))));
            if (trick.id.equals("loud_noise")) wheel.opens(Tricks::chooseNoise);
        }
        return wheel;
    }

    private static AbilityWheel.Result cast(ServerPlayer player, Trick trick) { return does(player, trick) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED; }

    /** Creatures of this Pathway do them as well. */
    static boolean does(LivingEntity you, Trick trick) {
        Eye eye = Eye.of(you);
        At at = trick.does.cast(you, eye.level(), eye);
        if (at == null) return false;
        Last before = LAST.get(you.getUUID());
        Last now = new Last(trick.id, at.where, at.target, eye.level(), eye.level().getGameTime());
        LAST.put(you.getUUID(), now);
        if (before != null) Acts.play(you, before, now, eye);
        return true;
    }

    static @Nullable Trick named(String id) { return TRICKS.stream().filter(one -> one.id.equals(id)).findFirst().orElse(null); }

    static @Nullable Last last(LivingEntity you) { return LAST.get(you.getUUID()); }

    /** From Sequence 8 on the last trick rides along with the Keyhole. */
    static DoorsFx.Rides rides(LivingEntity you) {
        Last last = LAST.get(you.getUUID());
        if (last == null || you.level().getGameTime() - last.at > RIDES) return DoorsFx.Rides.NOTHING;
        return switch (last.id) {
            case "freezing" -> DoorsFx.Rides.FROST;
            case "ignition" -> DoorsFx.Rides.FIRE;
            case "electric_shock" -> DoorsFx.Rides.SHOCK;
            default -> DoorsFx.Rides.NOTHING;
        };
    }

    // ---------- the audience ----------

    static List<LivingEntity> watchers(LivingEntity you) {
        List<LivingEntity> out = new ArrayList<>();
        boolean images = DoorPathway.isDoor(you, 2);
        for (LivingEntity one : you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(WATCH), one -> one != you && one.isAlive() && !one.isSpectator())) {
            if (FalseBody.isFalse(one)) {
                if (images && you.getUUID().equals(FalseBody.ownerId(one))) out.add(one);
                continue;
            }
            Vec3 way = you.getEyePosition().subtract(one.getEyePosition());
            if (one instanceof Mob mob && mob.getTarget() == you || way.lengthSqr() > .01 && one.getLookAngle().dot(way.normalize()) > .85 && one.hasLineOfSight(you)) out.add(one);
        }
        return out;
    }

    static int audience(LivingEntity you) { return DoorPathway.isDoor(you, TRICKMASTER) ? watchers(you).size() : 0; }

    /** Damage of a trick or an Act now. */
    static float damage(LivingEntity you, float damage) {
        float more = DoorPathway.isDoor(you, 5) ? 1 + STRONGER * Math.min(8, audience(you)) : 1;
        return DoorPathway.grown(you, TRICKMASTER, damage) * more;
    }

    private static double reach(LivingEntity you, double blocks) { return DoorPathway.grownReach(you, TRICKMASTER, blocks); }

    private static int time(LivingEntity you, int ticks) { return DoorPathway.grownTime(you, TRICKMASTER, ticks); }

    private static String tag(String what, LivingEntity who) { return "door_" + what + "_" + who.getId(); }

    private static void loses(LivingEntity who, LivingEntity you, int ticks) {
        if (!(who instanceof Mob mob)) return;
        LoseTrack.forget(mob, you);
        Forgotten.apply(mob, you, ticks);
    }

    private static @Nullable At nobody(LivingEntity you, String why) {
        if (you instanceof ServerPlayer player) DoorPathway.refuse(player, why);
        return null;
    }

    // ---------- Position: Flash, Loud Noise ----------

    private static At flash(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        TricksFx.flash(Eyes.all(sl), you);
        LivingEntity first = null;
        List<LivingEntity> blinded = new ArrayList<>();
        for (LivingEntity one : Spells.enemiesAround(you, sl, eye.at(), reach(you, 8))) {
            Vec3 way = eye.at().subtract(one.getEyePosition());
            if (one.getLookAngle().dot(way.normalize()) < .1 || !eye.sees(you, one.getEyePosition())) continue;
            DoorLocks.open(you, one, Authority.POSITION);
            int ticks = DoorPathway.hold(you, one, "flash", TRICKMASTER, FLASH_BLIND);
            if (ticks == 0) continue;
            Blind.apply(one, ticks);
            loses(one, you, ticks);
            TricksFx.blinded(Eyes.all(sl), one, ticks, tag("blinded", one));
            blinded.add(one);
            if (first == null) first = one;
        }
        if (sequence <= 7) for (LivingEntity one : blinded) if (one instanceof Mob mob) {
            LivingEntity near = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(10), other -> other != mob && other.isAlive() && Spells.isEnemy(you, other)), mob);
            if (near != null) Taunt.apply(mob, near, Math.max(20, Blind.ticksLeft(mob)));
        }
        if (sequence <= 1 && you instanceof ServerPlayer player) LateImage.show(player, 20, FLASH_BLIND + 120);
        return new At(eye.at(), first);
    }

    /** What a Loud Noise can sound like. 'way': creatures run after it (1), from it (-1), or only turn to it (0). One more is one line. */
    record Noise(String name, String text, @Nullable SoundEvent sound, int way) {}

    static final List<Noise> NOISES = List.of(
            new Noise("A bang", "Creatures turn to it.", null, 0),
            new Noise("A Creeper's hiss", "Creatures run from it.", SoundEvents.CREEPER_PRIMED, -1),
            new Noise("The Warden", "Creatures run from it.", SoundEvents.WARDEN_ROAR, -1),
            new Noise("Footsteps", "Creatures run after it.", SoundEvents.STONE_STEP, 1),
            new Noise("Your own voice", "Creatures run after it.", SoundEvents.PLAYER_HURT, 1),
            new Noise("A bell", "Creatures run after it.", SoundEvents.BELL_BLOCK, 1));

    static void chooseNoise(ServerPlayer player) {
        if (!DoorPathway.isDoor(player, 7)) return;
        int now = player.getPersistentData().getIntOr("door_noise", 0);
        AbilityList list = AbilityList.create("door_noise").title("What does it sound like?");
        for (int i = 0; i < NOISES.size(); i++) list.row(DoorPathway.icon("loud_noise"), NOISES.get(i).name, "").description(NOISES.get(i).text).marked(i == now);
        list.onPick((you, picks) -> { if (!picks.isEmpty()) you.getPersistentData().putInt("door_noise", picks.getFirst()); }).open(player);
    }

    private static At loudNoise(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        Noise noise = sequence <= 7 ? NOISES.get(Math.clamp(you.getPersistentData().getIntOr("door_noise", 0), 0, NOISES.size() - 1)) : NOISES.getFirst();
        Vec3 at = eye.point(you, reach(you, 24));
        TricksFx.loudNoise(Eyes.all(sl), at);
        if (noise.sound != null) Later.times(sl, 0, 8, 3, i -> Spells.sound(sl, at, noise.sound, 1.6f, 1f));
        LivingEntity first = Spells.nearest(Spells.enemiesAround(you, sl, at, 4), at);
        for (LivingEntity one : Spells.enemiesAround(you, sl, at, reach(you, 16))) {
            boolean close = one.position().distanceTo(at) <= 4.5;
            if (close || one instanceof Mob) DoorLocks.open(you, one, Authority.POSITION);
            if (close) {
                Intentions.breakOff(one, sl, 10);
                one.stopUsingItem();
            }
            int ticks = DoorPathway.hold(you, one, "loud_noise", TRICKMASTER, 80);
            if (ticks == 0) continue;
            if (close) {
                Deafened.apply(one, ticks);
                TricksFx.deafened(Eyes.all(sl), one, ticks, tag("deaf", one));
            }
            if (one instanceof Mob mob) turns(mob, you, at, noise.way, ticks, sl);
            if (sequence <= 1) {
                Silence.apply(one, 120);
                Deafened.apply(one, 120);
            }
        }
        return new At(at, first);
    }

    private static void turns(Mob mob, LivingEntity you, Vec3 at, int way, int ticks, ServerLevel sl) {
        loses(mob, you, ticks);
        Later.repeat(sl, 5, ticks, tick -> {
            if (!mob.isAlive()) return false;
            mob.getLookControl().setLookAt(at.x, at.y, at.z);
            if (way > 0) mob.getNavigation().moveTo(at.x, at.y, at.z, 1.2);
            else if (way < 0) {
                Vec3 off = mob.position().subtract(at).multiply(1, 0, 1).normalize().scale(8).add(mob.position());
                mob.getNavigation().moveTo(off.x, off.y, off.z, 1.35);
            } else mob.getNavigation().stop();
            return true;
        });
    }

    // ---------- Concealment: Black Screen, Fog ----------

    private static At blackScreen(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you), ticks = time(you, SCREEN);
        if (sequence == 0) return night(you, sl, eye, ticks);
        Vec3 at = eye.ground(you, reach(you, 6));
        float yaw = eye.yaw();
        String name = "door_screen_" + sl.getGameTime(), tag = name + you.getId();
        TricksFx.blackScreen(Eyes.all(sl), at, yaw + 180, ticks, tag);
        int[] swallowed = {0};
        Later.run(sl, TricksFx.CURTAIN_DOWN, () -> {
            if (!you.isAlive() || you.level() != sl) return;
            Wall.at(at, yaw, 5, 4).lasts(ticks - TricksFx.CURTAIN_DOWN).stopsProjectiles().onBlock(spot -> {
                swallowed[0]++;
                TricksFx.curtainSwallows(Eyes.all(sl), spot, Vec3.directionFromRotation(0, yaw));
            }).onEnd(() -> {
                TricksFx.blackScreenEnd(Eyes.all(sl), at, yaw + 180, tag);
                if (sequence <= 4) spits(you, sl, at.add(0, 2, 0), Math.min(24, swallowed[0]));
            }).raise(you, sl, name);
            hides(you, sl, at);
        });
        Later.repeat(sl, 2, ticks, tick -> {
            if (tick < TricksFx.CURTAIN_DOWN) return true;
            if (!Wall.isRaised(you, name)) return false;
            List<LivingEntity> side = new ArrayList<>(Spells.alliesAround(you, sl, at, 4));
            if (you.position().distanceTo(at) < 4) side.add(you);
            for (LivingEntity one : side) if (Math.abs(one.position().subtract(at).dot(Vec3.directionFromRotation(0, yaw))) < .6 && Math.abs(one.position().subtract(at).dot(Vec3.directionFromRotation(0, yaw + 90))) < 2.8) Unnoticed.hide(one, 40);
            if (tick % 10 == 0) hides(you, sl, at);
            return true;
        });
        return new At(at, null);
    }

    /** Whoever has the curtain between you and them loses you. */
    private static void hides(LivingEntity you, ServerLevel sl, Vec3 at) {
        for (LivingEntity one : Spells.enemiesAround(you, sl, at, 24)) {
            if (Wall.crossedBy(sl, one.getEyePosition(), you.getEyePosition()).stream().noneMatch(wall -> wall.owner() == you && wall.name().startsWith("door_screen_"))) continue;
            DoorLocks.open(you, one, Authority.CONCEALMENT);
            if (one instanceof Mob mob && mob.getTarget() == you) loses(mob, you, 40);
        }
    }

    /** What the curtain has swallowed comes out again when it falls. */
    private static void spits(LivingEntity you, ServerLevel sl, Vec3 at, int many) {
        LivingEntity near = Spells.nearest(Spells.enemiesAround(you, sl, at, 24), at);
        if (near == null || many == 0) return;
        Later.times(sl, 1, 1, many, i -> {
            Arrow arrow = new Arrow(sl, you, new ItemStack(Items.ARROW), null);
            arrow.setPos(at.x + sl.getRandom().nextGaussian(), at.y, at.z + sl.getRandom().nextGaussian());
            arrow.pickup = net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup.DISALLOWED;
            Vec3 way = near.getBoundingBox().getCenter().subtract(arrow.position());
            arrow.shoot(way.x, way.y + way.horizontalDistance() * .08, way.z, 2f, 3f);
            sl.addFreshEntity(arrow);
        });
    }

    private static At night(LivingEntity you, ServerLevel sl, Eye eye, int ticks) {
        Vec3 at = eye.away() ? eye.at() : you.position();
        TricksFx.nightFalls(Eyes.all(sl), at, 32, ticks, tag("night", you));
        Zone.at(at, 32).height(20).depth(12).lasts(ticks).every(20).onInside((one, inside) -> {
            DoorLocks.open(you, one, Authority.CONCEALMENT);
            Blind.apply(one, 30);
            loses(one, you, 30);
        }).open(you, sl, "door_night");
        return new At(at, null);
    }

    private static At fog(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you), ticks = time(you, FOG);
        double radius = reach(you, 15);
        Vec3 at = eye.away() ? Spells.groundAt(you, sl, eye.at()) : you.position();
        String tag = tag("fog", you);
        TricksFx.fog(Eyes.all(sl), at, radius, ticks, tag);
        Zone.at(at, radius).height(8).depth(4).lasts(ticks).every(10).onInside((one, inside) -> {
            DoorLocks.open(you, one, Authority.CONCEALMENT);
            if (one instanceof ServerPlayer player) SightLimit.set(player, "door_fog", 6, 0xB9BECB, 20);
            else if (one instanceof Mob mob) {
                Blind.apply(mob, 20, 3);
                if (mob.getTarget() == you && mob.distanceTo(you) > 3) mob.setTarget(null);
                if (sequence == 0) {
                    loses(mob, you, 200);
                    mob.setTarget(null);
                    if (mob.getNavigation().isDone()) {
                        Vec3 off = mob.position().subtract(at).multiply(1, 0, 1).normalize().scale(16).add(mob.position());
                        mob.getNavigation().moveTo(off.x, off.y, off.z, 1);
                    }
                }
            }
        }).onEnd(() -> Eyes.all(sl).clear(at, tag)).open(you, sl, "door_fog");
        if (sequence <= 4) THICK.add(you);
        return new At(at, null);
    }

    // ---------- Space: Gas Transfer, Object Manipulation, Escape Trick ----------

    private static @Nullable At gasTransfer(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        double reach = reach(you, 15);
        List<MobEffectInstance> held = HOLDS.get(you.getUUID());
        if (held == null) {
            AreaEffectCloud cloud = cloudAt(sl, eye, reach);
            if (cloud != null) {
                held = new ArrayList<>();
                for (MobEffectInstance one : effectsOf(cloud)) held.add(one);
                HOLDS.put(you.getUUID(), held);
                TricksFx.gas(Eyes.all(sl), cloud.position(), eye.hand(), .6, 30, tag("gas_held", you));
                cloud.discard();
                Spells.tell(you, net.minecraft.network.chat.Component.literal("You hold it. Use the trick again where it should go."));
                return new At(cloud.position(), null);
            }
            if (sequence <= 2 && movesField(you, sl, eye)) return new At(eye.point(you, 32), null);
        }
        LivingEntity target = eye.enemy(you, reach);
        if (held == null && sequence <= 5 && target != null) {
            TricksFx.lungsEmpty(Eyes.all(sl), target);
            DoorLocks.open(you, target, Authority.SPACE);
            if (DoorPathway.holdFor(you, target, "lungs", 100) > 0)
                Later.times(sl, 20, 20, 5, i -> { if (target.isAlive() && you.isAlive()) DoorPathway.strike(you, target, damage(you, 3), true); });
            return new At(target.position(), target);
        }
        HOLDS.remove(you.getUUID());
        Vec3 to = target != null ? target.position() : eye.ground(you, reach);
        List<MobEffectInstance> own = new ArrayList<>();
        for (MobEffectInstance one : List.copyOf(you.getActiveEffects())) if (one.is(MobEffects.POISON) || one.is(MobEffects.WITHER) || one.is(MobEffects.NAUSEA) || one.is(MobEffects.HUNGER)) {
            own.add(new MobEffectInstance(one));
            you.removeEffect(one.getEffect());
        }
        List<MobEffectInstance> gas = held != null && !held.isEmpty() ? held : !own.isEmpty() ? own : List.of(new MobEffectInstance(MobEffects.POISON, time(you, 80), 0));
        TricksFx.gas(Eyes.all(sl), eye.hand(), to, 3, 100, tag("gas", you) + sl.getGameTime());
        Later.run(sl, TricksFx.GAS_ARRIVES, () -> {
            if (you.isAlive() && you.level() == sl) Zone.at(to, 3).height(3).lasts(100).onEnter(one -> {
                for (MobEffectInstance effect : gas) one.addEffect(new MobEffectInstance(effect), you);
                DoorLocks.open(you, one, Authority.SPACE);
            }).open(you, sl, "door_gas");
        });
        return new At(to, target);
    }

    private static @Nullable AreaEffectCloud cloudAt(ServerLevel sl, Eye eye, double reach) {
        for (double far = 0; far <= reach; far += .75) {
            Vec3 at = eye.at().add(eye.look().scale(far));
            for (AreaEffectCloud one : sl.getEntitiesOfClass(AreaEffectCloud.class, new AABB(at, at).inflate(1.2, 1.5, 1.2))) return one;
        }
        return null;
    }

    private static List<MobEffectInstance> effectsOf(AreaEffectCloud cloud) {
        List<MobEffectInstance> out = new ArrayList<>();
        var inside = cloud.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        if (inside != null) inside.forEachEffect(one -> out.add(new MobEffectInstance(one.getEffect(), Math.max(60, one.getDuration() / 4), one.getAmplifier())), 1);
        if (out.isEmpty()) out.add(new MobEffectInstance(MobEffects.INSTANT_DAMAGE, 1, 0));                     // dragon's breath
        return out;
    }

    /** From Sequence 2 on: somebody else's field you look into, or stand in, lies where you look and serves you. */
    private static boolean movesField(LivingEntity you, ServerLevel sl, Eye eye) {
        Vec3 to = eye.ground(you, 32);
        for (Zone zone : Zone.near(sl, you.position(), 32, owner -> Spells.isEnemy(you, owner))) {
            if (!zone.covers(you.position()) && !zone.covers(to)) continue;
            Vec3 from = zone.center();
            Vec3 lands = zone.covers(to) ? Spells.groundAt(you, sl, zone.owner().position()) : to;                // looked at: back to whoever made it
            if (!zone.moveTo(lands)) continue;
            zone.reading().favour(you);
            TricksFx.gas(Eyes.all(sl), from, lands, Math.min(6, zone.radius()), 60, tag("field", you));
            return true;
        }
        return false;
    }

    private static @Nullable At objectManipulation(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        double reach = sequence <= 5 ? 16 : 5;
        LivingEntity target = eye.enemy(you, reach);
        if (target != null) {
            boolean blocks = target.isBlocking();
            if (blocks) {
                target.stopUsingItem();
                if (target instanceof net.minecraft.world.entity.player.Player player) player.getCooldowns().addCooldown(player.getUseItem().isEmpty() ? player.getOffhandItem() : player.getUseItem(), 60);
            }
            DoorLocks.open(you, target, Authority.SPACE);
            if (sequence > 2) throwsAt(you, sl, eye.hand(), target, damage(you, 4));
            else {
                List<LivingEntity> all = Spells.enemiesAround(you, sl, target.position(), 4);
                if (all.isEmpty()) all = List.of(target);
                List<LivingEntity> of = all;
                Later.times(sl, 0, 2, 10, i -> {
                    LivingEntity one = of.get(i % of.size());
                    if (one.isAlive() && one.level() == sl && you.isAlive()) throwsAt(you, sl, eye.hand(), one, damage(you, 6));
                });
            }
            return new At(target.position(), target);
        }
        BlockHitResult hit = sl.clip(new net.minecraft.world.level.ClipContext(eye.at(), eye.at().add(eye.look().scale(reach)), net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, you));
        Vec3 at = hit.getLocation();
        ItemEntity thing = Spells.nearest(sl.getEntitiesOfClass(ItemEntity.class, new AABB(eye.at(), at).inflate(1), one -> one.isAlive() && eye.angle(one.position()) < 25 || one.position().distanceTo(at) < 1.5), at);
        if (thing != null && you instanceof ServerPlayer player) {
            TricksFx.strings(Eyes.all(sl), thing.position(), you.getEyePosition().subtract(thing.position()));
            ItemStack stack = thing.getItem().copy();
            if (player.getMainHandItem().isEmpty()) {
                player.setItemSlot(EquipmentSlot.MAINHAND, stack);
                thing.discard();
            } else if (player.getInventory().add(stack)) thing.discard();
            else thing.setItem(stack);
            return new At(thing.position(), null);
        }
        if (hit.getType() != HitResult.Type.BLOCK) return nobody(you, "There is nothing here to move.");
        BlockPos pos = hit.getBlockPos();
        BlockState state = sl.getBlockState(pos);
        boolean lid = state.getBlock() instanceof LeverBlock || state.getBlock() instanceof ButtonBlock || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.DOORS);
        if (lid && you instanceof ServerPlayer player && !Openables.holds(sl, pos, you)) {
            TricksFx.strings(Eyes.all(sl), at, eye.look().scale(-1));
            net.lukario.circleofinevitability.camera.CameraInteractions.during(player, () -> state.useWithoutItem(sl, player, hit));
            return new At(at, null);
        }
        if (sequence <= 5 && you instanceof ServerPlayer player && player.mayBuild() && sl.mayInteract(player, pos) && state.getDestroySpeed(sl, pos) >= 0 && state.getDestroySpeed(sl, pos) < 30 && sl.getBlockEntity(pos) == null) {
            TricksFx.strings(Eyes.all(sl), Vec3.atCenterOf(pos), eye.look().scale(-1));
            for (LivingEntity one : Spells.enemiesAround(you, sl, Vec3.atCenterOf(pos.above()), 1.5)) DoorLocks.open(you, one, Authority.SPACE);
            for (ItemStack drop : net.minecraft.world.level.block.Block.getDrops(state, sl, pos, null, you, player.getMainHandItem())) if (!player.getInventory().add(drop)) player.drop(drop, false);
            sl.removeBlock(pos, false);
            return new At(at, null);
        }
        return nobody(you, "There is nothing here to move.");
    }

    private static void throwsAt(LivingEntity you, ServerLevel sl, Vec3 from, LivingEntity target, float damage) {
        TricksFx.strings(Eyes.all(sl), target.getEyePosition().add(0, .4, 0), target.getEyePosition().subtract(from));
        DoorPathway.strike(you, target, damage, false);
    }

    private static @Nullable At escapeTrick(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        Last last = LAST.get(you.getUUID());
        if (sequence > 5 && (last == null || sl.getGameTime() - last.at > BEFORE_ESCAPE || last.id.equals("escape_trick"))) return nobody(you, "It needs another trick first, no more than 3 seconds ago.");
        ServerLevel home = (ServerLevel) you.level();
        Vec3 from = you.position(), to = Spells.blinkSpot(you, home, sequence <= 7 ? 12 : 6);
        if (to == null || !Teleport.of(you).fallGuard(60).go(home, to)) return nobody(you, "There is nowhere to go.");
        TricksFx.escape(Eyes.all(home), from, to);
        for (Mob mob : LoseTrack.chasing(you, 24)) LoseTrack.ignore(mob, you, 40, 2);
        if (you instanceof ServerPlayer player) for (int i = 0; i < (sequence <= 2 ? 3 : 1); i++) image(player, home, from, sequence <= 2 ? i * 120 : -1);
        return new At(from, null);
    }

    /** An image of you that opens a lock in whoever strikes it. 'runs': the way it runs off, or -1. */
    static @Nullable LivingEntity image(ServerPlayer you, ServerLevel sl, Vec3 at, int runs) { return image(you, sl, at, runs, time(you, 60)); }

    static @Nullable LivingEntity image(ServerPlayer you, ServerLevel sl, Vec3 at, int runs, int lasts) {
        LivingEntity image = FalseBody.leave(you).stands().lasts(lasts).health(1).draws(24).most(24).onDestroyed(killer -> {
            if (killer != null && Spells.isEnemy(you, killer)) DoorLocks.open(you, killer, Authority.SPACE);
        }).onEnd((one, why) -> { if (why == FalseBody.End.DESTROYED) TricksFx.imageStruck(Eyes.all(sl), one.position()); }).at(sl, at);
        if (image != null && runs >= 0) {
            Vec3 way = Vec3.directionFromRotation(0, you.getYRot() + runs).scale(.25);
            image.setYRot(you.getYRot() + runs);
            Later.repeat(sl, 1, 40, tick -> {
                if (!image.isAlive()) return false;
                Vec3 next = image.position().add(way);
                if (Teleport.fits(image, sl, next)) image.teleportTo(next.x, next.y, next.z);
                return true;
            });
        }
        return image;
    }

    // ---------- Seals: Freezing, Tumble ----------

    private static At freezing(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        double reach = reach(you, 10);
        LivingEntity target = eye.enemy(you, reach);
        if (target != null && sequence <= 1 && Freeze.isFrozen(target)) {
            Freeze.thaw(target);                                                                                    // let go
            return new At(target.position(), target);
        }
        Vec3 end = target != null ? target.getBoundingBox().getCenter() : eye.point(you, reach);
        TricksFx.freezing(Eyes.all(sl), eye.hand(), end);
        water(you, sl, eye, end);
        if (target == null) return new At(end, null);
        DoorPathway.strike(you, target, damage(you, 6), false);
        DoorLocks.open(you, target, Authority.SEALS);
        if (!target.isAlive()) return new At(end, target);
        boolean great = DoorLocks.great(target);
        if (sequence <= 3) {
            int ticks = sequence <= 1 ? DoorPathway.holdFor(you, target, "freezing", great ? 60 : 200) : DoorPathway.holdFor(you, target, "freezing", great ? 15 : 30);
            if (ticks > 0) Freeze.apply(target, ticks);
        } else {
            int ticks = DoorPathway.hold(you, target, "freezing", TRICKMASTER, 60);
            if (ticks > 0) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 2), you);
                TricksFx.frozenFeet(Eyes.all(sl), target, ticks, tag("feet", target));
            }
        }
        return new At(target.position(), target);
    }

    private static void water(LivingEntity you, ServerLevel sl, Eye eye, Vec3 end) {
        double far = end.distanceTo(eye.at());
        for (double at = 0; at <= far; at += .5) {
            BlockPos pos = BlockPos.containing(eye.at().add(eye.look().scale(at)));
            if (!sl.getFluidState(pos).is(FluidTags.WATER)) continue;
            for (BlockPos one : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 0, 2)))
                if (sl.getBlockState(one).is(Blocks.WATER) && sl.getFluidState(one).isSource() && sl.getBlockState(one.above()).isAir()) {
                    sl.setBlock(one, Blocks.FROSTED_ICE.defaultBlockState(), 3);
                    sl.scheduleTick(one.immutable(), Blocks.FROSTED_ICE, 200);
                }
            return;
        }
    }

    private static @Nullable At tumble(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        if (sequence <= 1) {
            Vec3 middle = eye.away() ? eye.ground(you, 12) : you.position();
            TricksFx.groundGives(Eyes.all(sl), middle, 12);
            LivingEntity first = null;
            for (LivingEntity one : Spells.enemiesAround(you, sl, middle, 12)) {
                slips(you, one, sl);
                if (first == null) first = one;
            }
            return new At(middle, first);
        }
        LivingEntity target = eye.enemy(you, reach(you, 12));
        if (target != null) {
            slips(you, target, sl);
            return new At(target.position(), target);
        }
        Vec3 at = eye.ground(you, reach(you, 12));
        int ticks = time(you, GREASE);
        String tag = tag("grease", you);
        TricksFx.grease(Eyes.all(sl), at, 5, ticks, tag);
        Zone.at(at, 5).height(1.5).lasts(ticks).every(5).onInside((one, inside) -> {
            DoorLocks.open(you, one, Authority.SEALS);
            if (one.onGround() && one.getDeltaMovement().horizontalDistance() > .02 || inside == 0) slips(you, one, sl);
        }).onEnd(() -> Eyes.all(sl).clear(at, tag)).open(you, sl, "door_grease");
        return new At(at, null);
    }

    private static void slips(LivingEntity you, LivingEntity one, ServerLevel sl) {
        DoorLocks.open(you, one, Authority.SEALS);
        int ticks = DoorPathway.sequenceOf(you) <= 3 ? DoorPathway.holdFor(you, one, "tumble", DoorLocks.great(one) ? 30 : 60) : DoorPathway.hold(you, one, "tumble", TRICKMASTER, 30);
        if (ticks == 0) return;
        TricksFx.slips(Eyes.all(sl), one, ticks, tag("slips", one));
        Root.applyOwned(one, "door_tumble", ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK));
    }

    // ---------- Door: Wind, Electric Shock, Ignition ----------

    private static At wind(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        double long_ = sequence == 0 ? 24 : reach(you, 10);
        if (sequence == 0) TricksFx.galeEye(Eyes.all(sl), you, long_, 40, tag("gale", you));
        else TricksFx.wind(Eyes.all(sl), you, long_);
        List<LivingEntity> blown = sequence == 0 ? Spells.enemiesAround(you, sl, eye.at(), long_) : Spells.enemiesInCone(you, sl, eye.at(), eye.look(), long_, 35);
        for (LivingEntity one : blown) {
            DoorLocks.open(you, one, Authority.DOOR);
            if (sequence <= 4) {
                one.stopUsingItem();
                if (DoorPathway.hold(you, one, "wind", 4, 60) > 0) Disarm.apply(one, DoorLocks.great(one) ? 30 : 60);
            }
            Spells.push(one, eye.at(), 1.9, .35);
        }
        for (Projectile shot : Spells.hostileShotsAround(you, sl, eye.at(), long_)) {
            Vec3 to = shot.position().subtract(eye.at());
            if (sequence > 0 && to.length() > 2 && to.normalize().dot(eye.look()) < .75) continue;
            ShotTurn.send(shot, you, shot.getOwner() != null ? shot.getOwner().getEyePosition().subtract(shot.position()) : to);
            shot.setOwner(you);
        }
        you.clearFire();
        for (LivingEntity friend : Spells.alliesAround(you, sl, eye.at(), long_)) friend.clearFire();
        int far = (int) Math.ceil(long_);
        BlockPos middle = BlockPos.containing(eye.at());
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-far, -4, -far), middle.offset(far, 4, far))) {
            BlockState state = sl.getBlockState(pos);
            boolean fire = state.is(BlockTags.FIRE), door = sequence <= 4 && state.hasProperty(BlockStateProperties.OPEN) && state.is(BlockTags.WOODEN_DOORS);
            if (!fire && !door) continue;
            Vec3 to = Vec3.atCenterOf(pos).subtract(eye.at());
            if (to.length() > long_ || sequence > 0 && to.normalize().dot(eye.look()) < .75) continue;
            if (fire) sl.removeBlock(pos.immutable(), false);
            else if (!Openables.holds(sl, pos, you)) Openables.swing(sl, pos.immutable(), true);
        }
        return new At(blown.isEmpty() ? eye.at().add(eye.look().scale(3)) : blown.getFirst().position(), blown.isEmpty() ? null : blown.getFirst());
    }

    static boolean conducts(LivingEntity one, ServerLevel sl) {
        if (one.isInWaterOrRain() || one instanceof net.minecraft.world.entity.animal.golem.AbstractGolem) return true;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(one.getItemBySlot(slot).getItem()).getPath();
            if (id.startsWith("iron_") || id.startsWith("golden_") || id.startsWith("copper_") || id.startsWith("chainmail_") || id.startsWith("netherite_")) return true;
        }
        for (BlockPos pos : BlockPos.betweenClosed(one.blockPosition().offset(-1, -1, -1), one.blockPosition().offset(1, 1, 1))) {
            String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(sl.getBlockState(pos).getBlock()).getPath();
            if (id.contains("copper") || id.contains("iron") || id.contains("chain") || id.contains("rail") || id.contains("lightning_rod")) return true;
        }
        return false;
    }

    private static @Nullable At electricShock(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        LivingEntity target = eye.enemy(you, reach(you, 16));
        if (target != null && sequence > 4 && target.distanceTo(you) > 4 && !conducts(target, sl)) target = null;
        if (target == null) return nobody(you, sequence > 4 ? "It needs somebody you can touch, or something that conducts: water, copper, iron, armour." : "There is nobody here.");
        List<LivingEntity> hit = new ArrayList<>(List.of(target));
        for (int i = 0, most = sequence <= 4 ? 4 : 0; i < most; i++) {
            LivingEntity last = hit.getLast(), next = Spells.nearest(Spells.enemiesAround(you, sl, last.position(), 8).stream().filter(one -> !hit.contains(one)).toList(), last);
            if (next == null) break;
            hit.add(next);
        }
        Vec3 from = eye.hand();
        for (LivingEntity one : hit) {
            Vec3 body = one.getBoundingBox().getCenter();
            TricksFx.shock(Eyes.all(sl), from, body);
            from = body;
            shocks(you, one, sl, damage(you, 8) + (sequence == 0 ? 10 * DoorLocks.count(you, one) : 0), 10);
        }
        return new At(target.position(), target);
    }

    static void shocks(LivingEntity you, LivingEntity one, ServerLevel sl, float damage, int stun) {
        DoorPathway.strike(you, one, damage, false);
        DoorLocks.open(you, one, Authority.DOOR);
        int ticks = one.isAlive() ? DoorPathway.hold(you, one, "shock", TRICKMASTER, stun) : 0;
        if (ticks == 0) return;
        TricksFx.shocked(Eyes.all(sl), one, ticks, tag("shocked", one));
        Root.applyOwned(one, "door_shock", ticks, RootRestriction.EVERYTHING);
    }

    private static @Nullable At ignition(LivingEntity you, ServerLevel sl, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        double reach = sequence <= 4 ? 64 : 3 + .3 * (8 - sequence);
        TricksFx.snap(Eyes.all(sl), you);
        if (sequence == 0) {
            List<LivingEntity> all = Spells.enemiesInSight(you, sl, reach, 70);
            Later.run(sl, TricksFx.SNAPS, () -> { for (LivingEntity one : all) burns(you, one, sl); });
            if (!all.isEmpty()) return new At(all.getFirst().position(), all.getFirst());
        }
        LivingEntity target = eye.enemy(you, Math.max(reach, 3.5));
        if (target != null) {
            Later.run(sl, TricksFx.SNAPS, () -> burns(you, target, sl));
            return new At(target.position(), target);
        }
        BlockHitResult hit = eye.block(you, Math.max(reach, 4));
        Vec3 at = hit.getLocation();
        if (hit.getType() == HitResult.Type.BLOCK) lights(you, sl, hit);
        TricksFx.ignites(Eyes.all(sl), at, .6f);
        return new At(at, null);
    }

    static void burns(LivingEntity you, LivingEntity one, ServerLevel sl) {
        if (!one.isAlive() || one.level() != sl || !you.isAlive()) return;
        TricksFx.ignites(Eyes.all(sl), one.position(), Math.max(.8f, one.getBbWidth()));
        DoorPathway.strike(you, one, damage(you, 4), false);
        DoorLocks.open(you, one, Authority.DOOR);
        one.igniteForSeconds(5);
        if (one instanceof Creeper creeper) creeper.ignite();
        // from Sequence 4 on water does not help
        if (DoorPathway.sequenceOf(you) <= 4 && one.isInWaterOrRain()) Later.times(sl, 20, 20, 5, i -> { if (one.isAlive() && one.isInWaterOrRain() && you.isAlive()) DoorPathway.strike(you, one, 1, false); });
    }

    private static void lights(LivingEntity you, ServerLevel sl, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        BlockState state = sl.getBlockState(pos);
        boolean may = !(you instanceof ServerPlayer player) || player.mayBuild() && sl.mayInteract(player, pos);
        if (!may) return;
        if (state.is(Blocks.TNT)) {
            if (TntBlock.prime(sl, pos)) sl.removeBlock(pos, false);
        } else if (state.hasProperty(BlockStateProperties.LIT) && (state.is(BlockTags.CANDLES) || state.is(BlockTags.CAMPFIRES) || state.is(BlockTags.CANDLE_CAKES))
                && !(state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)))
            sl.setBlock(pos, state.setValue(BlockStateProperties.LIT, true), 11);
        else {
            BlockPos on = pos.relative(hit.getDirection());
            if (sl.getBlockState(on).isAir() && net.minecraft.world.level.block.BaseFireBlock.canBePlacedAt(sl, on, hit.getDirection()))
                sl.setBlock(on, net.minecraft.world.level.block.BaseFireBlock.getState(sl, on), 11);
        }
    }

    static void forget(UUID who) {
        LAST.remove(who);
        HOLDS.remove(who);
    }

    static void stops() {
        LAST.clear();
        HOLDS.clear();
        THICK.clear();
    }
}
