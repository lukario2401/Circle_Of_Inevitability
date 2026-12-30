package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.Substitute;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.SpiritsFx.Spirit;

/**
 * The ten spirits: where each wanders, what it does when its tooth is tapped, and its mark in the Wild Hunt. A new one is a constant in SpiritsFx.Spirit
 * (its look, name, icon and voice) and one block here. The list of teeth, the wandering at night, sealing, bursting, the hunt and the guide follow from it:
 *
 *   spirit(Spirit.MUD_SPIRIT, 600, "It wraps itself around you...", "It brings water.")
 *           .wanders("swamps", (sl, at) -> biome(sl, at, Biomes.SWAMP))
 *           .tapped(out -> { ...; return out.stays(200); })          // false: there was nothing for it to do, and nothing is paid
 *           .needed(you -> ...)                                      // from Sequence 1 on it comes by itself then
 *           .mark((you, target, sl) -> Tide.raise(you, target, 2));
 *
 * While it is out: out.each(ticks, beat), out.atEnd(...), out.hits(target, damage), out.eyes() (from Sequence 2 on only you).
 */
final class Spirits {

    static final double REACH = 24, MIRROR = 64;
    static final int HOLD = 80, MUD = 200, FLIES = 400, SHAPE = 400, DRINKS = 120, SHADOW = 240, INSIDE = 60, LAMPS = 60, FIGHTS = 1200, AWAY = 160;
    static final float WATER = 1.3f, DOMAIN = 1.3f, AUTO_EVERY = 200;

    @FunctionalInterface interface Tap { boolean comes(Out out); }
    @FunctionalInterface interface Mark { void on(LivingEntity you, LivingEntity target, ServerLevel sl); }

    static final class One {
        final Spirit look;
        final int cost;
        final String does, marks;
        String where = "";
        BiPredicate<ServerLevel, BlockPos> lives = (sl, at) -> false;
        Tap tap = out -> false;
        Mark mark = (you, target, sl) -> {};
        @Nullable Predicate<ServerPlayer> needed;
        /** In the hunt: how much harder its blow is, and whether it goes past armour or strikes again from behind. */
        float blow = 1;
        boolean pierces, twice, always;

        One(Spirit look, int cost, String does, String marks) {
            this.look = look;
            this.cost = cost;
            this.does = does;
            this.marks = marks;
        }

        One wanders(String where, BiPredicate<ServerLevel, BlockPos> rule) { this.where = where; lives = rule; return this; }
        One tapped(Tap what) { tap = what; return this; }
        One mark(Mark what) { mark = what; return this; }
        One needed(Predicate<ServerPlayer> when) { needed = when; return this; }
        One blow(float times) { blow = times; return this; }
        One pierces() { pierces = true; return this; }
        One twice() { twice = true; return this; }
        /** By day too: where it lives there is no hour. */
        One always() { always = true; return this; }
    }

    /** One spirit that has come out of its tooth. */
    static final class Out {
        final ServerPlayer you;
        final ServerLevel sl;
        final One one;
        final int sequence;
        final long began;
        long until;
        boolean over;
        @Nullable Mob body;
        private final List<Runnable> ends = new ArrayList<>();

        Out(ServerPlayer you, ServerLevel sl, One one) {
            this.you = you;
            this.sl = sl;
            this.one = one;
            this.sequence = DarknessPathway.sequenceOf(you);
            this.began = this.until = sl.getGameTime();
        }

        /** From Sequence 4 on it stays half as long again. */
        int ticks(int ticks) { return sequence <= 4 ? ticks * 3 / 2 : ticks; }
        boolean stays(int ticks) {
            until = sl.getGameTime() + ticks(ticks);
            return true;
        }
        int left() { return (int) Math.max(1, until - sl.getGameTime()); }
        /** From Sequence 2 on nobody sees them but you. */
        Eyes eyes() { return sequence <= 2 ? Eyes.only(you) : Eyes.all(sl); }
        String tag() { return DarknessPathway.tag("spirit_" + one.look.id, you); }
        void atEnd(Runnable what) { ends.add(what); }
        /** Again and again until it goes back. */
        void each(int every, Later.Beat beat) {
            Later.repeat(sl, every, left(), tick -> {
                if (over) return false;
                if (!you.isAlive() || you.level() != sl || !beat.beat(tick)) {
                    goesBack(this);
                    return false;
                }
                return true;
            }, () -> goesBack(this));
        }
        void hits(LivingEntity target, float damage, DarknessPathway.How how) { DarknessPathway.strike(you, target, DarknessPathway.grown(you, 5, damage) * harder(you, target), how); }
        /** It stands there with a body that can be struck: 20 health at Sequence 5 and a third more with each Sequence. */
        @Nullable Mob body(EntityType<? extends Mob> type, Vec3 at, float health, float damage, boolean fights) {
            Mob mob = Construct.of(type).health(health).damage(damage).lasts(left() + 5).steady().onEnd((made, why) -> goesBack(this)).build(you, sl, at, Spells.yawOf(you.position().subtract(at)));
            if (mob == null) return null;
            WildSpirits.plain(mob);
            mob.getPersistentData().putString(WildSpirits.KIND, one.look.id);
            if (!fights) {
                mob.setNoAi(true);
                mob.setNoGravity(true);
            }
            SpiritsFx.spirit(eyes(), mob, one.look, left(), tag());
            body = mob;
            return mob;
        }
    }

    static final Map<Spirit, One> ALL = new EnumMap<>(Spirit.class);
    private static final Map<UUID, List<Out>> OUT = new HashMap<>();
    /** Doors and portals that pale hands hold shut, and until when. */
    private static final Map<BlockPos, Held> HELD = new HashMap<>();
    private record Held(ServerLevel level, UUID you, long until) {}
    private static final Map<UUID, Long> CAME = new HashMap<>();

    private Spirits() {}

    private static One spirit(Spirit look, int cost, String does, String marks) {
        One one = new One(look, cost, does, marks);
        ALL.put(look, one);
        return one;
    }

    @SafeVarargs static boolean biome(ServerLevel sl, BlockPos at, ResourceKey<Biome>... any) {
        var here = sl.getBiome(at);
        for (ResourceKey<Biome> one : any) if (here.is(one)) return true;
        return false;
    }

    static {
        spirit(Spirit.SEVERED_HANDS, 500, "Two pale hands hold something fast for 4 seconds, up to 24 blocks away: an enemy, a door, a portal. Things that lie there or fall, and friends, they bring to you.", "They take the weapon out of a hand for 2 seconds.")
                .wanders("plains", (sl, at) -> biome(sl, at, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW)).tapped(Spirits::hands)
                .needed(you -> closest(you, 5) != null).mark((you, target, sl) -> Disarm.apply(target, 40));
        spirit(Spirit.MUD_SPIRIT, 600, "It wraps itself around you, you sink into the ground and move through it three times as fast as you run, for 10 seconds. Tap it again to come up.", "2 Tide.")
                .wanders("swamps", (sl, at) -> biome(sl, at, Biomes.SWAMP, Biomes.MANGROVE_SWAMP)).tapped(Spirits::mud).mark((you, target, sl) -> Tide.raise(you, target, 2));
        spirit(Spirit.FEATHER_SPIRIT, 700, "You fly for 20 seconds, and no fall hurts you.", "It throws them 5 blocks up.")
                .wanders("windswept hills", (sl, at) -> biome(sl, at, Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_FOREST, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_SAVANNA)).tapped(Spirits::feather)
                .needed(you -> you.fallDistance > 6 && !Flight.has(you)).mark((you, target, sl) -> {
                    if (Spells.cannotBeMoved(target)) return;
                    target.setDeltaMovement(target.getDeltaMovement().x, .95, target.getDeltaMovement().z);
                    target.hurtMarked = true;
                });
        spirit(Spirit.SHAPESHIFTING_SPIRIT, 800, "It takes your shape and your place. The next enemy who strikes you strikes the spirit, and you stand 4 blocks behind them.", "They strike each other next.")
                .wanders("dark forests", (sl, at) -> biome(sl, at, Biomes.DARK_FOREST, Biomes.PALE_GARDEN)).tapped(Spirits::shape)
                .needed(you -> you.getHealth() < you.getMaxHealth() * .4f && closest(you, 8) != null).mark((you, target, sl) -> {
                    LivingEntity other = Spells.nearest(Spells.enemiesAround(you, sl, target.position(), 10).stream().filter(one -> one != target).toList(), target);
                    if (other != null) Taunt.apply(target, other, DarknessPathway.great(target) ? 40 : 80);
                });
        spirit(Spirit.TERROR_BANSHEE, 900, "A beautiful face, a rotten body and the wings of an eagle. She drinks an enemy's mind for 6 seconds: 3 damage and a twentieth of its spirituality every second, and Horror.", "Horror for 4 seconds.")
                .wanders("high peaks", (sl, at) -> biome(sl, at, Biomes.JAGGED_PEAKS, Biomes.FROZEN_PEAKS, Biomes.STONY_PEAKS, Biomes.SNOWY_SLOPES)).tapped(Spirits::banshee)
                .needed(you -> closest(you, 16) != null).mark((you, target, sl) -> Moods.horror(you, target, 80));
        spirit(Spirit.SHADOW, 600, "It lies down over your own shadow. As long as you stand in the dark, nobody sees you, for 12 seconds.", "It puts out what they carry.")
                .wanders("deep caves", (sl, at) -> at.getY() < 16 && sl.dimensionType().hasSkyLight() && sl.getBrightness(net.minecraft.world.level.LightLayer.SKY, at) == 0).always().tapped(Spirits::shadow).mark((you, target, sl) -> {
                    LightsOut.keepOut(target, 200);
                    target.clearFire();
                });
        spirit(Spirit.WRAITH, 1000, "It goes into an enemy. For 3 seconds, players and bosses 1, you decide where that body walks and whom it strikes: look there.", "The blow ignores armour.")
                .wanders("mansions and other ruins", WildSpirits::isRuin).tapped(Spirits::wraith).pierces();
        spirit(Spirit.LAMPLIGHTER, 700, "It collects every light within 16 blocks. Then it throws them all at one enemy: 1 damage for each light, 12 at most.", "It blinds for 2 seconds.")
                .wanders("villages", (sl, at) -> sl.isVillage(at)).tapped(Spirits::lamplighter).mark((you, target, sl) -> Blind.apply(target, 40));
        spirit(Spirit.EVIL_SPIRIT, 3000, "It fights for you for 60 seconds, with 60 health and 12 damage. If your Night falls below 3 it turns on you.", "Its blow does double.")
                .wanders("soul sand valleys", (sl, at) -> biome(sl, at, Biomes.SOUL_SAND_VALLEY)).always().tapped(Spirits::evil).needed(you -> closest(you, 16) != null && you.getHealth() < you.getMaxHealth() * .7f && Night.of(you) >= 3).blow(2);
        spirit(Spirit.INTANGIBLE_SPIRIT, 6000, "It wraps itself around you and carries you into the Mirror World for 8 seconds. Nobody reaches you there. Tap it again, or wait, and you come out of the glass, ice or still water nearest to where you look, up to 64 blocks away.", "It strikes a second time from behind.")
                .wanders("ice spikes", (sl, at) -> biome(sl, at, Biomes.ICE_SPIKES)).tapped(Spirits::mirror).needed(you -> you.getHealth() < you.getMaxHealth() * .25f && closest(you, 16) != null).twice();
    }

    private static @Nullable LivingEntity closest(ServerPlayer you, double radius) {
        return Spells.nearest(Spells.enemiesAround(you, you.level(), you.position(), radius).stream().filter(one -> one instanceof Mob mob ? mob.getTarget() == you : Provoked.within(you, one, 200)).toList(), you);
    }

    // ---------- what each of them does ----------

    private static boolean hands(Out out) {
        ServerPlayer you = out.you;
        LivingEntity target = Spells.aimEnemy(you, out.sl, REACH);
        if (target != null) {
            int ticks = DarknessPathway.holdFor(target, "hands", out.ticks(DarknessPathway.great(target) ? HOLD / 2 : HOLD));
            if (ticks == 0) return false;
            Later.run(out.sl, SpiritsFx.TOOTH_ANSWERS, () -> {
                if (!target.isAlive()) return;
                Root.applyOwned(target, "darkness_hands", ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT));
                SpiritsFx.handsHold(out.eyes(), target, ticks, DarknessPathway.tag("hands", target));
                Tide.touched(you, target);
            });
            return out.stays(HOLD);
        }
        LivingEntity friend = Spells.aimAlly(you, out.sl, REACH);
        Entity thing = friend != null && friend != you ? friend : Spells.nearest(Spells.looseThingsAround(you, out.sl, Spells.aimPoint(you, out.sl, REACH), 2), Spells.aimPoint(you, out.sl, REACH));
        Vec3 before = you.position().add(Spells.flatLook(you).scale(1.6));
        if (thing != null) {
            int fly = 14;
            SpiritsFx.handsBring(out.eyes(), thing.position(), before, fly);
            Vec3 from = thing.position();
            Later.repeat(out.sl, 1, fly, tick -> {
                if (thing.isRemoved()) return false;
                Vec3 at = from.lerp(before, Math.min(1, (tick + 1.0) / fly)).add(0, .3, 0);
                thing.teleportTo(at.x, at.y, at.z);
                thing.setDeltaMovement(Vec3.ZERO);
                thing.fallDistance = 0;
                return true;
            });
            return out.stays(20);
        }
        var hit = you.pick(REACH, 1, false);
        if (!(hit instanceof net.minecraft.world.phys.BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK && !out.sl.getBlockState(block.getBlockPos()).is(Blocks.NETHER_PORTAL)) return false;
        BlockPos pos = block.getBlockPos();
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) if (opens(out.sl, near) && (near.equals(pos) || !opens(out.sl, pos))) pos = near.immutable();
        if (!opens(out.sl, pos)) return false;
        long until = out.sl.getGameTime() + out.ticks(HOLD);
        var state = out.sl.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN)) {
            if (state.getBlock() instanceof DoorBlock door) door.setOpen(you, out.sl, state, pos, false);
            else out.sl.setBlock(pos, state.setValue(BlockStateProperties.OPEN, false), 10);
        }
        Held held = new Held(out.sl, you.getUUID(), until);
        HELD.put(pos, held);
        if (state.getBlock() instanceof DoorBlock) {
            HELD.put(pos.above(), held);
            HELD.put(pos.below(), held);
        }
        SpiritsFx.handsHold(out.eyes(), Vec3.atCenterOf(pos), you.getYRot(), 1, out.ticks(HOLD), out.tag());
        return out.stays(HOLD);
    }

    private static boolean opens(ServerLevel sl, BlockPos pos) {
        var block = sl.getBlockState(pos).getBlock();
        return block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock || block == Blocks.NETHER_PORTAL || block == Blocks.END_PORTAL;
    }

    /** Pale hands hold this door shut for everybody but whoever sent them. */
    static boolean holdsShut(Entity who, BlockPos pos) {
        Held held = HELD.isEmpty() ? null : HELD.get(pos);
        return held != null && held.level == who.level() && held.until > who.level().getGameTime() && !held.you.equals(who.getUUID());
    }

    /** ...and nobody goes through this portal. */
    static boolean holdsPortal(Entity who) {
        if (HELD.isEmpty()) return false;
        for (Map.Entry<BlockPos, Held> one : HELD.entrySet()) if (holdsShut(who, one.getKey()) && one.getKey().distToCenterSqr(who.position()) < 36) return true;
        return false;
    }

    private static boolean mud(Out out) {
        ServerPlayer you = out.you;
        if (WallWalk.isOn(you) || !out.sl.getBlockState(you.blockPosition().below()).isSolid() || you.getY() - 3 < out.sl.getMinY()) return false;
        out.stays(MUD);
        SpiritsFx.mudCloses(out.eyes(), you.position());
        SpiritsFx.mudCarries(out.eyes(), you, out.left(), out.tag());
        WallWalk.start(you, "darkness_mud");
        you.teleportTo(you.getX(), you.getY() - 2, you.getZ());
        fast(you, true);
        out.each(5, tick -> {
            fast(you, true);
            you.setAirSupply(you.getMaxAirSupply());
            return tick < 10 || WallWalk.insideBlocks(you);
        });
        out.atEnd(() -> {
            fast(you, false);
            WallWalk.stop(you, "darkness_mud");
            out.eyes().clear(you, out.tag());
            FallGuard.protect(you, 100);
            SpiritsFx.mudCloses(out.eyes(), you.position());
        });
        return true;
    }

    private static void fast(ServerPlayer you, boolean on) {
        you.getAbilities().setFlyingSpeed(on ? .16f : .05f);
        you.onUpdateAbilities();
    }

    private static boolean feather(Out out) {
        out.stays(FLIES);
        Flight.grant(out.you, out.left());
        FallGuard.protect(out.you, out.left() + 100);
        SpiritsFx.wings(out.eyes(), out.you, out.left(), out.tag());
        return true;
    }

    private static boolean shape(Out out) {
        ServerPlayer you = out.you;
        if (Substitute.isArmed(you)) return false;
        out.stays(SHAPE);
        SpiritsFx.shapeshifts(out.eyes(), you);
        Substitute.arm(you, out.left(), 1, (saved, source, amount, level) -> {
            Vec3 at = you.position();
            SpiritsFx.shapeshifterFades(Eyes.all(out.sl), at, you.yBodyRot, 1);
            if (source.getEntity() instanceof LivingEntity one && one != you && one.level() == out.sl) {
                Vec3 behind = Teleport.standNear(you, out.sl, one.position().subtract(Spells.flatLook(one).scale(4)), 3);
                if (behind != null && Teleport.of(you).fallGuard(40).go(out.sl, behind)) Spells.faceNow(you, one.getEyePosition());
                if (one instanceof Mob mob) net.lukario.circleofinevitability.combat.LoseTrack.forget(mob, you);
            }
            goesBack(out);
        });
        out.atEnd(() -> Substitute.disarm(you));
        return true;
    }

    private static boolean banshee(Out out) {
        ServerPlayer you = out.you;
        LivingEntity target = Spells.aimEnemy(you, out.sl, REACH);
        if (target == null) target = closest(you, 16);
        if (target == null) return false;
        LivingEntity who = target;
        out.stays(DRINKS);
        Vec3 at = who.position().add(Spells.rightOf(who).scale(1.6)).add(0, .6, 0);
        if (out.body(EntityTypes.VEX, at, health(you), 0, false) == null) return false;
        out.each(10, tick -> {
            if (!who.isAlive() || who.level() != out.sl || out.body == null || !out.body.isAlive()) return false;
            Vec3 beside = who.position().add(Spells.rightOf(who).scale(1.6)).add(0, .6, 0);
            out.body.setPos(beside.x, beside.y, beside.z);
            Spells.faceNow(out.body, who.getEyePosition());
            SpiritsFx.bansheeDrinks(out.eyes(), beside.add(0, 1.4, 0), who);
            if (tick % 20 != 0) return true;
            out.hits(who, 3, DarknessPathway.How.HALF_TRUE);
            Spells.giveSpirituality(you, Spells.takeSpirituality(who, Spells.maxSpiritualityOf(who) / 20));
            Moods.horror(you, who, 30);
            return true;
        });
        return true;
    }

    private static boolean shadow(Out out) {
        out.stays(SHADOW);
        SpiritsFx.shadowLies(Eyes.only(out.you), out.you, out.left(), out.tag());
        out.each(2, tick -> {
            if (LightsOut.light(out.you) < 8) {
                HiddenBody.hide(out.you, 6);
                Unnoticed.hide(out.you, 6);
            }
            return true;
        });
        return true;
    }

    private static boolean wraith(Out out) {
        LivingEntity target = Spells.aimEnemy(out.you, out.sl, REACH);
        if (target == null || BodyKind.of(target) == BodyKind.CONSTRUCT) return false;
        int ticks = DarknessPathway.holdFor(target, "wraith", DarknessPathway.great(target) ? 20 : out.ticks(INSIDE));
        if (ticks == 0) return false;
        out.until = out.sl.getGameTime() + ticks;
        SpiritsFx.wraithIn(out.eyes(), target, ticks, DarknessPathway.tag("wraith", target));
        Root.applyOwned(target, "darkness_wraith", ticks, Set.of(RootRestriction.ATTACK, RootRestriction.ABILITIES));
        out.each(2, tick -> steers(out, target, tick));
        return true;
    }

    /** It walks where you look, and strikes whoever of your enemies is there. */
    private static boolean steers(Out out, LivingEntity target, int tick) {
        if (!target.isAlive() || target.level() != out.sl) return false;
        Vec3 there = Spells.aimGround(out.you, out.sl, REACH * 2), way = there == null ? Vec3.ZERO : there.subtract(target.position()).multiply(1, 0, 1);
        LivingEntity other = Spells.nearest(Spells.enemiesAround(out.you, out.sl, target.position(), 3).stream().filter(one -> one != target).toList(), target);
        if (target instanceof Mob mob) mob.setTarget(null);
        if (other != null) Spells.faceNow(target, other.getEyePosition());
        if (way.length() > .8) {
            Vec3 step = way.normalize().scale(.24);
            if (target instanceof Player) {
                target.setDeltaMovement(step.x, target.horizontalCollision ? .42 : target.getDeltaMovement().y, step.z);
                target.hurtMarked = true;
            } else target.move(net.minecraft.world.entity.MoverType.SELF, step.scale(2).add(0, target.horizontalCollision ? .6 : -.2, 0));
        }
        if (other == null || tick % 10 != 0) return true;
        target.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        float blow = target.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 2 : (float) target.getAttributeValue(Attributes.ATTACK_DAMAGE);
        DarknessPathway.strike(out.you, other, Math.max(2, blow) * harder(out.you, other), DarknessPathway.How.PLAIN);
        if (other instanceof Mob mob && mob.isAlive()) Taunt.apply(mob, target, 60);
        return true;
    }

    private static boolean lamplighter(Out out) {
        LivingEntity target = Spells.aimEnemy(out.you, out.sl, REACH);
        if (target == null) return false;
        List<BlockPos> lamps = LightsOut.near(out.sl, out.you.position(), 16, 64);
        if (lamps.isEmpty()) return false;
        out.until = out.sl.getGameTime() + LAMPS;
        Vec3 at = out.you.position().add(Spells.rightOf(out.you).scale(1.4)).add(0, .2, 0), hand = at.add(0, 1.6, 0);
        SpiritsFx.spiritAt(out.eyes(), at, out.you.getYRot(), out.one.look, LAMPS, out.tag());
        for (int i = 0; i < lamps.size(); i++) {
            BlockPos lamp = lamps.get(i);
            Later.run(out.sl, 6 + i / 3, () -> {
                SpiritsFx.lampCollected(out.eyes(), Vec3.atCenterOf(lamp), hand);
                if (net.lukario.circleofinevitability.Config.darknessPutsOutLights) LightsOut.out(out.you, out.sl, lamp, Lamps.OUT);
            });
        }
        int lights = Math.min(12, lamps.size());
        Later.run(out.sl, 30, () -> {
            if (!target.isAlive() || target.level() != out.sl || !out.you.isAlive()) return;
            SpiritsFx.lampsThrown(out.eyes(), hand, target, lights);
            Later.run(out.sl, SpiritsFx.lampsFly(hand.distanceTo(target.position())), () -> { if (target.isAlive()) out.hits(target, lights, DarknessPathway.How.PLAIN); });
        });
        out.each(20, tick -> true);
        return true;
    }

    private static boolean evil(Out out) {
        ServerPlayer you = out.you;
        Vec3 at = Teleport.standNear(you, out.sl, you.position().add(Spells.flatLook(you).scale(2)), 3);
        out.stays(FIGHTS);
        int grown = Math.max(0, 4 - out.sequence);
        Mob mob = at == null ? null : out.body(EntityTypes.HUSK, at, 60 * (1 + grown / 3f), 12 * (1 + .15f * grown), true);
        if (mob == null) return false;
        if (mob.getAttribute(Attributes.MOVEMENT_SPEED) != null) mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.36);
        LivingEntity target = Spells.aimEnemy(you, out.sl, REACH);
        if (target != null) mob.setTarget(target);
        out.each(20, tick -> {
            if (!mob.isAlive()) return false;
            if (Night.of(you) >= 3 || tick == 0) return true;
            if (!Marionette.isTurned(mob)) {
                Marionette.turnOn(mob, out.left());
                you.sendOverlayMessage(net.minecraft.network.chat.Component.literal("It is too bright. The Evil Spirit turns on you."));
            }
            return true;
        });
        return true;
    }

    private static boolean mirror(Out out) {
        ServerPlayer you = out.you;
        if (!Teleport.canGo(you) || Phase.isPhased(you)) return false;
        out.stays(AWAY);
        Later.run(out.sl, SpiritsFx.TOOTH_ANSWERS, () -> { if (!out.over && you.isAlive()) Phase.enter(you, out.left(), "darkness_mirror"); });       // not at once: the cast itself would end it
        SpiritsFx.mirrorOpens(out.eyes(), you.position(), you.getYRot());
        out.each(2, tick -> tick <= SpiritsFx.TOOTH_ANSWERS + 2 || Phase.isPhased(you) && "darkness_mirror".equals(Phase.source(you)));
        out.atEnd(() -> {
            BlockPos glass = Spells.reflectionAimed(you, out.sl, MIRROR, MIRROR / 4);
            Vec3 there = glass == null ? null : Teleport.standNear(you, out.sl, Vec3.atBottomCenterOf(glass).add(0, 1, 0), 3);
            if (Phase.isPhased(you)) Phase.leave(you);
            if (there != null) Teleport.of(you).fallGuard(60).go(out.sl, there);
            SpiritsFx.mirrorOpens(Eyes.all(out.sl), you.position(), you.getYRot());
        });
        return true;
    }

    // ---------- out and back ----------

    static float health(LivingEntity you) { return Math.round(20 * Math.pow(4 / 3.0, Math.max(0, 5 - DarknessPathway.sequenceOf(you)))); }

    /** 30% harder against whoever stands in the water, and in your Domain. */
    static float harder(LivingEntity you, LivingEntity target) { return (Tide.of(target) > 0 ? WATER : 1) * (NightDomain.holds(you, you) ? DOMAIN : 1); }

    /** The one that does small things for you without a tap: steers a crescent, keeps watch, says a line. The n-th kind in your teeth, or a Shadow. */
    static Spirit helper(LivingEntity you, int n) {
        List<Spirit> all = you instanceof ServerPlayer player ? List.copyOf(Teeth.all(player).keySet()) : List.of();
        return all.isEmpty() ? Spirit.SHADOW : all.get(n % all.size());
    }

    /** A blow of a spirit that acts by itself. */
    static void strikes(LivingEntity you, LivingEntity target, float damage) { DarknessPathway.strike(you, target, DarknessPathway.grown(you, 5, damage) * harder(you, target), DarknessPathway.How.PLAIN); }

    /** The Banshee in your teeth sings along with the Threat of Horror. A creature of this Pathway always has one. */
    static boolean singsAlong(LivingEntity you) { return DarknessPathway.sequenceOf(you) <= 5 && (!(you instanceof ServerPlayer player) || Teeth.has(player, Spirit.TERROR_BANSHEE)); }

    /** How many can be out at once. */
    static int most(int sequence) { return sequence >= 5 ? 2 : sequence == 4 ? 3 : sequence == 3 ? 4 : sequence == 2 ? 6 : sequence == 1 ? 8 : 99; }

    static List<Out> out(LivingEntity you) { return OUT.getOrDefault(you.getUUID(), List.of()).stream().filter(one -> !one.over).toList(); }

    static @Nullable Out out(LivingEntity you, Spirit spirit) {
        for (Out one : out(you)) if (one.one.look == spirit) return one;
        return null;
    }

    /** It comes out of its tooth. False: there is nothing for it to do. */
    static boolean comes(ServerPlayer you, ServerLevel sl, Spirit spirit) {
        One one = ALL.get(spirit);
        Out out = new Out(you, sl, one);
        if (!one.tap.comes(out)) {
            if (out.body != null) out.body.discard();
            return false;
        }
        OUT.computeIfAbsent(you.getUUID(), id -> new ArrayList<>()).add(out);
        Entity to = out.body != null ? out.body : you;
        SpiritsFx.taps(out.eyes(), you, spirit, to.position().add(0, 1, 0));
        return true;
    }

    static void goesBack(Out out) {
        if (out.over) return;
        out.over = true;
        if (OUT.get(out.you.getUUID()) instanceof List<Out> all) all.remove(out);
        out.ends.forEach(Runnable::run);
        if (out.body == null) return;
        SpiritsFx.spiritFades(out.eyes(), out.body.position().add(0, 1, 0));
        out.eyes().clear(out.body, out.tag());
        if (out.body.isAlive()) out.body.discard();
    }

    static void tick(net.minecraft.server.MinecraftServer server) {
        if (OUT.isEmpty() && HELD.isEmpty()) return;
        for (List<Out> all : List.copyOf(OUT.values())) for (Out one : List.copyOf(all)) if (one.sl.getGameTime() > one.until || !one.you.isAlive() || one.you.isRemoved()) goesBack(one);
        OUT.values().forEach(all -> all.removeIf(one -> one.over));
        OUT.values().removeIf(List::isEmpty);
        for (Iterator<Held> it = HELD.values().iterator(); it.hasNext(); ) {
            Held held = it.next();
            if (held.until <= held.level.getGameTime()) it.remove();
        }
    }

    // ---------- by themselves ----------

    /** From Sequence 1 on they come when you need them. At Sequence 0 some work without a tap at all. */
    static void second(ServerPlayer you, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(you);
        if (sequence > 1 || DreamWalk.walks(you) || you.isSpectator()) return;
        if (sequence == 0 && Teeth.has(you, Spirit.FEATHER_SPIRIT) && !you.isCreative()) {
            Flight.grant(you, 60);
            FallGuard.protect(you, 60);
        }
        if (sequence == 0 && Teeth.has(you, Spirit.MUD_SPIRIT) && you.isShiftKeyDown() && you.getXRot() > 70 && you.onGround() && out(you, Spirit.MUD_SPIRIT) == null) comes(you, sl, Spirit.MUD_SPIRIT);
        if (CAME.getOrDefault(you.getUUID(), 0L) > sl.getGameTime()) return;
        for (One one : ALL.values()) {
            if (one.needed == null || !Teeth.has(you, one.look) || out(you, one.look) != null || out(you).size() >= most(sequence) || !one.needed.test(you)) continue;
            int price = TapTooth.price(you, one);
            if (Spells.spiritualityOf(you) < price || !comes(you, sl, one.look)) continue;
            Spells.paySpirituality(you, price);
            CAME.put(you.getUUID(), sl.getGameTime() + (long) AUTO_EVERY);
            return;
        }
    }

    /** At Sequence 0 the Shapeshifter in your teeth stands before you all the time: nobody strikes you first. */
    static boolean nobodyBegins(LivingEntity mob, LivingEntity you) {
        return you instanceof Player player && DarknessPathway.isDarkness(player, 0) && Teeth.has(player, Spirit.SHAPESHIFTING_SPIRIT) && !Provoked.within(mob, you, 1200);
    }

    static void forget(LivingEntity you) {
        for (Out one : out(you)) goesBack(one);
        CAME.remove(you.getUUID());
    }

    static void stops() {
        OUT.clear();
        HELD.clear();
        CAME.clear();
    }
}
