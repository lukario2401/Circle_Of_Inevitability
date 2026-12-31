package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Something Is Wrong: nothing you could point at, and after a while nobody in there trusts their own eyes. */
final class SomethingIsWrong {

    static final int TICKS = 400, EYE = 80, HAUNTED = 24000, MOST = 3, LAMPS = 4;
    static double reach = 16, village = 64;
    static final float WRONG_PERSON = .25f, FAILS = .25f;
    private static final double NEXT_TO = 6;

    static final class Place {
        final UUID owner;
        final ServerLevel sl;
        /** A place stays where it is. One that goes along with somebody (a Mythical Form) is where they are. */
        Vec3 at;
        final double radius;
        final int sequence;
        long until;
        boolean walks;
        int age;
        /** Whoever ran away took it along: until when. */
        final Map<UUID, Long> takenAlong = new HashMap<>();
        /** Who stood in it a moment ago. */
        List<LivingEntity> inside = List.of();

        Place(LivingEntity you, ServerLevel sl, Vec3 at, double radius, int ticks) {
            this.owner = you.getUUID();
            this.sl = sl;
            this.at = at;
            this.radius = radius;
            this.sequence = FoolPathway.sequenceOf(you);
            this.until = sl.getGameTime() + ticks;
        }

        String tag() { return walks ? "fool_wrong_" + owner : "fool_wrong_" + BlockPos.containing(at).asLong(); }
        /** Null while they are not in this world: the place waits. */
        @Nullable LivingEntity you() { return sl.getEntity(owner) instanceof LivingEntity one && one.isAlive() ? one : null; }

        boolean holds(LivingEntity one) {
            return one.level() == sl && (one.position().distanceToSqr(at) <= radius * radius || takenAlong.getOrDefault(one.getUUID(), 0L) > sl.getGameTime());
        }

        List<LivingEntity> enemies(LivingEntity you) {
            List<LivingEntity> all = FoolPathway.foes(you, sl, at, radius);
            for (UUID id : takenAlong.keySet()) if (sl.getEntity(id) instanceof LivingEntity one && one.isAlive() && !all.contains(one) && holds(one)) all.add(one);
            return all;
        }
    }

    private static final List<Place> ALL = new ArrayList<>();
    private static boolean turning;

    static {
        AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            if (!fails(player)) return wanted;
            player.sendOverlayMessage(Component.literal("Something went wrong"));
            return null;
        });
        MobCasting.addFizzle((mob, ability, target, sl) -> fails(mob));
    }

    private SomethingIsWrong() {}

    static void init() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        makes(player, sl, player.position());
        return AbilityWheel.Result.DONE;
    }

    static void makes(LivingEntity you, ServerLevel sl, Vec3 at) {
        int sequence = FoolPathway.sequenceOf(you);
        double radius = sequence == 0 ? village : FoolPathway.grownReach(you, 4, reach);
        int ticks = sequence <= 1 && you instanceof ServerPlayer ? HAUNTED : FoolPathway.grownTime(you, 4, TICKS);
        List<Place> yours = ALL.stream().filter(one -> !one.walks && one.owner.equals(you.getUUID())).toList();
        for (Place old : yours) if (old.sl == sl && old.at.distanceTo(at) < old.radius) ends(old);
        if (yours.size() >= MOST) ends(yours.getFirst());
        ALL.add(new Place(you, sl, at, radius, ticks));
    }

    /** It goes along with you, without a price: call it again every second. */
    static void walksWith(LivingEntity you, ServerLevel sl, double radius, int ticks) {
        for (Place place : ALL) if (place.walks && place.sl == sl && place.owner.equals(you.getUUID())) {
            place.at = you.position();
            place.until = sl.getGameTime() + ticks;
            return;
        }
        Place place = new Place(you, sl, you.position(), radius, ticks);
        place.walks = true;
        ALL.add(place);
    }

    static void stopsWalking(LivingEntity you) { for (Place place : List.copyOf(ALL)) if (place.walks && place.owner.equals(you.getUUID())) ends(place); }

    static boolean has(LivingEntity you) { return ALL.stream().anyMatch(one -> !one.walks && one.owner.equals(you.getUUID())); }

    private static void ends(Place place) { if (ALL.remove(place)) Eyes.all(place.sl).clear(place.at, place.tag()); }

    // ---------- while it is wrong ----------

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Place place : List.copyOf(ALL)) {
            if (place.sl.getGameTime() >= place.until) {
                ends(place);
                continue;
            }
            int age = place.age++;
            if (!place.sl.isLoaded(BlockPos.containing(place.at))) continue;
            if (age % MysteriesFx.WRONG == 0) looks(place);
            LivingEntity you = place.you();
            if (you == null) continue;
            if (age % 10 == 5) {
                List<LivingEntity> now = FoolPathway.foes(you, place.sl, place.at, place.radius);
                for (LivingEntity one : place.inside) if (!place.walks && !now.contains(one) && !(one instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == you)) FoolDeeds.ran(you, one);
                place.inside = now;
            }
            if (place.sequence <= 3 && age % 10 == 0) for (LivingEntity one : FoolPathway.foes(you, place.sl, place.at, place.radius)) place.takenAlong.put(one.getUUID(), Math.min(place.until, place.sl.getGameTime() + TICKS));
            if (age % EYE == EYE - 1) for (LivingEntity one : place.enemies(you)) {
                FiveEyes.shut(you, one, 1);
                if (one.position().distanceTo(place.at) > place.radius) MysteriesFx.steps(Eyes.all(place.sl), one.position(), one.getYRot());
            }
            if (place.sequence == 0 && age % 40 == 0 && you instanceof ServerPlayer player) looksBack(place, player);
        }
    }

    /** Its own lamps go dim, and its own doors are open. */
    private static void looks(Place place) {
        Eyes eyes = Eyes.all(place.sl);
        MysteriesFx.wrong(eyes, place.at, Math.min(place.radius, 24), place.tag());
        List<BlockPos> lamps = LightsOut.near(place.sl, place.at, Math.min(24, place.radius), 32);
        var random = place.sl.getRandom();
        for (int i = 0; i < Math.min(LAMPS, lamps.size()); i++) MysteriesFx.lampWrong(eyes, Vec3.atCenterOf(lamps.get(random.nextInt(lamps.size()))), 30 + random.nextInt(40), place.tag());
        int far = (int) Math.min(16, place.radius);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(place.at).offset(-far, -3, -far), BlockPos.containing(place.at).offset(far, 4, far))) {
            BlockState state = place.sl.getBlockState(pos);
            if (!(state.getBlock() instanceof DoorBlock door) || state.getValue(DoorBlock.HALF) != net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER || state.getValue(DoorBlock.OPEN) || !door.type().canOpenByHand() || random.nextInt(3) > 0) continue;
            door.setOpen(null, place.sl, state, pos.immutable(), true);
            MysteriesFx.doorOpen(eyes, Vec3.atBottomCenterOf(pos), state.getValue(DoorBlock.FACING).toYRot());
        }
    }

    /** Sequence 0: what is wrong with it has eyes, and you see whoever it looks at. */
    private static void looksBack(Place place, ServerPlayer you) {
        List<LivingEntity> all = place.enemies(you);
        for (LivingEntity one : all) EntitySight.show(you, one, 45);
        if (all.isEmpty() || place.age % 80 != 1) return;
        LivingEntity one = all.get(place.sl.getRandom().nextInt(all.size()));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Vec3 eye = one.getEyePosition();
            BlockHitResult wall = place.sl.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(8)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, one));
            if (wall.getType() == HitResult.Type.MISS) continue;
            MysteriesFx.wallLooks(Eyes.all(place.sl), wall.getLocation(), Vec3.atLowerCornerOf(side.getOpposite().getUnitVec3i()), 70, place.tag());
            return;
        }
    }

    // ---------- what goes wrong ----------

    /** Is this one somebody's enemy in a place where something is wrong? */
    static @Nullable Place around(LivingEntity one) {
        for (Place place : ALL) if (place.holds(one) && place.you() instanceof LivingEntity you && you != one && Spells.isEnemy(you, one) && !FoolPathway.onlyLivesHere(you, one)) return place;
        return null;
    }

    /** One blow in four is meant for the wrong person, or for nobody. */
    static boolean wrongPerson(LivingEntity attacker, LivingEntity victim, float amount) {
        if (ALL.isEmpty() || turning || attacker.getRandom().nextFloat() >= WRONG_PERSON) return false;
        Place place = around(attacker);
        if (place == null) return false;
        LivingEntity you = place.you();
        List<LivingEntity> near = place.sl.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(NEXT_TO), one -> one.isAlive() && one != victim && one != attacker && one != you && !one.isSpectator() && !Spells.isFriend(you, one) && !Puppets.isOf(one, you));
        LivingEntity other = Spells.nearest(near, victim.position());
        if (other != null) {
            turning = true;
            try {
                FoolPathway.blaming(attacker, () -> FoolPathway.strikeFlat(you, other, amount, FoolPathway.How.PLAIN));
            } finally {
                turning = false;
            }
        }
        return true;
    }

    /** From Sequence 2 on every fourth ability in there goes wrong as well. */
    private static boolean fails(LivingEntity caster) {
        if (ALL.isEmpty() || caster.getRandom().nextFloat() >= FAILS) return false;
        Place place = around(caster);
        return place != null && place.sequence <= 2;
    }

    /** What a place does ends with them only when they are no player: a haunted house stays haunted. */
    static void forget(LivingEntity who) { for (Place place : List.copyOf(ALL)) if (place.owner.equals(who.getUUID()) && (place.sequence > 1 || !(who instanceof ServerPlayer))) ends(place); }

    /** All of theirs, haunted or not. */
    static void endsAll(LivingEntity who) { for (Place place : List.copyOf(ALL)) if (place.owner.equals(who.getUUID())) ends(place); }

    static void stops() { ALL.clear(); }
}
