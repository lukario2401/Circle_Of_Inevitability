package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Passages: doorways that stand somewhere for a while and lead into each other. Whoever walks into one comes out of another, and shots,
 * potions and thrown items fly through as well. For doors of light, mirrors, burrows, a row of standing stones.
 *
 *   private static final Passages.Kind DOORS = Passages.kind("my_doors")
 *           .lasts(400)                                  // ticks each stands (default 400)
 *           .most(owner -> 3)                            // so many at once for an owner; one more, and the oldest goes
 *           .health(owner -> 20)                         // damage until it breaks (default 0: nothing breaks it)
 *           .carries((door, one) -> ...)                 // on top of its rules: false, and this one cannot use it (default: everybody)
 *           .turnsEnemyShots(owner -> true)              // an enemy's shot comes out facing whoever shot it, and is the owner's now
 *           .onPass((door, who, exit) -> ...)            // somebody has come through (exit is null when it leads somewhere fixed)
 *           .look(new Passages.Look() { ... });          // what is seen: each part is optional
 *   Passages.Passage door = DOORS.open(player, sl, feet, yaw);
 *   DOORS.open(player, sl, feet, yaw).leadsTo(otherLevel, there)     // always out there instead, in another world too
 *   Passages.of(player, "my_doors")          // theirs that stand now, the oldest first
 *   door.close()    Passages.closeAll(player, "my_doors")    door.damage(8, attacker)
 *
 * WHERE ONE COMES OUT. The owner and their friends: the one nearest to where they look, the newest if none is in view. It glows for them
 * before they go (Look.glows, every 10 ticks). An enemy: the one farthest from the owner. A friend's shot: as its shooter would. With a
 * single passage and nowhere it leads, nothing happens. Whoever has just come out, or stood there when it opened, has to step away first.
 * Somebody a Teleport root or a Decree holds does not come through.
 *
 * It stands upright: a frame 1.2 wide and 2.2 high at 'feet', facing 'yaw'. Hit it with a blow at thin air (combat/AirSwings) or a shot
 * to break it. It ends when its owner dies, leaves or changes world (.staysWithoutOwner() to keep it). Not saved.
 * The Door Pathway's standing Doors (door_pathway/StandingDoors) are the example. The guide: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Passages {

    public static final double HALF_WIDTH = .6, HIGH = 2.2, DEEP = .3;
    /** Off by no more than this: it is "in view" (degrees). */
    public static double IN_VIEW = 50;

    /** What is seen of it. */
    public interface Look {
        default void stands(Passage door) {}
        /** Somebody goes through. */
        default void swings(Passage door) {}
        /** This player would come out here. Every 10 ticks. */
        default void glows(ServerPlayer viewer, Passage door) {}
        default void ends(Passage door) {}
        default void breaks(Passage door) {}
        /** Once a second. */
        default void beat(Passage door) {}
    }

    @FunctionalInterface
    public interface Passed { void passed(Passage door, Entity who, @Nullable Passage exit); }

    public static final class Kind {
        final String id;
        int lasts = 400;
        boolean ownerless;
        ToIntFunction<LivingEntity> most = owner -> Integer.MAX_VALUE;
        ToDoubleFunction<LivingEntity> health = owner -> 0;
        java.util.function.BiPredicate<Passage, Entity> carries = (door, one) -> true;
        Predicate<LivingEntity> turns = owner -> false;
        Passed onPass = (door, who, exit) -> {};
        Look look = new Look() {};

        private Kind(String id) { this.id = id; }

        public Kind lasts(int ticks) { lasts = ticks; return this; }
        public Kind most(ToIntFunction<LivingEntity> many) { most = many; return this; }
        public Kind health(ToDoubleFunction<LivingEntity> damage) { health = damage; return this; }
        public Kind carries(java.util.function.BiPredicate<Passage, Entity> who) { carries = who; return this; }
        public Kind turnsEnemyShots(Predicate<LivingEntity> owners) { turns = owners; return this; }
        public Kind onPass(Passed action) { onPass = action; return this; }
        public Kind look(Look seen) { look = seen; return this; }
        public Kind staysWithoutOwner() { ownerless = true; return this; }

        public Passage open(LivingEntity owner, ServerLevel sl, Vec3 feet, float yaw) { return open(owner, sl, feet, yaw, lasts); }

        public Passage open(LivingEntity owner, ServerLevel sl, Vec3 feet, float yaw, int ticks) {
            List<Passage> theirs = of(owner, id);
            int room = Math.max(1, most.applyAsInt(owner));
            for (int i = 0; i <= theirs.size() - room; i++) theirs.get(i).close();
            Passage door = new Passage(this, owner, sl, feet, yaw, ticks);
            for (Entity near : sl.getEntities((Entity) null, door.frame().inflate(.6), one -> true)) door.touching.add(near.getUUID());
            STANDING.add(door);
            look.stands(door);
            return door;
        }
    }

    private static final Map<String, Kind> KINDS = new HashMap<>();

    /** Once, in a constant. */
    public static Kind kind(String id) { return KINDS.computeIfAbsent(id, Kind::new); }

    public static final class Passage {
        public final Kind kind;
        public final LivingEntity owner;
        public final ServerLevel level;
        public final Vec3 at;
        public final float yaw;
        public final String tag;
        /** Yours to keep something in: its model, what it is made of. */
        public Object data;
        private final long opened;
        private long until;
        private float damage;
        private boolean gone;
        private @Nullable ServerLevel toLevel;
        private @Nullable Vec3 to;
        private final Set<UUID> touching = new HashSet<>();

        private Passage(Kind kind, LivingEntity owner, ServerLevel level, Vec3 at, float yaw, int ticks) {
            this.kind = kind;
            this.owner = owner;
            this.level = level;
            this.at = at;
            this.yaw = yaw;
            this.opened = level.getGameTime();
            this.until = opened + ticks;
            this.tag = kind.id + "_" + owner.getId() + "_" + (++made);
        }

        /** Whoever enters comes out there, whatever else stands. */
        public Passage leadsTo(ServerLevel sl, Vec3 feet) {
            toLevel = sl;
            to = feet;
            return this;
        }

        public Vec3 middle() { return at.add(0, 1.1, 0); }
        /** The way it faces. */
        public Vec3 front() { return Vec3.directionFromRotation(0, yaw); }
        public int ticksLeft() { return gone ? 0 : (int) Math.max(0, until - level.getGameTime()); }
        public boolean stands() { return !gone; }

        /** The box a body has to touch. */
        public AABB frame() {
            Vec3 front = front();
            double x = Math.abs(front.z) * HALF_WIDTH + Math.abs(front.x) * DEEP, z = Math.abs(front.x) * HALF_WIDTH + Math.abs(front.z) * DEEP;
            return new AABB(at.x - x, at.y, at.z - z, at.x + x, at.y + HIGH, at.z + z);
        }

        public void close() {
            if (gone) return;
            gone = true;
            STANDING.remove(this);
            kind.look.ends(this);
        }

        /** It takes this much; true if it broke. */
        public boolean damage(double amount, @Nullable LivingEntity by) {
            double whole = kind.health.applyAsDouble(owner);
            if (gone || whole <= 0 || by != null && !Spells.isEnemy(owner, by)) return false;
            damage += (float) amount;
            if (damage < whole) return false;
            gone = true;
            STANDING.remove(this);
            kind.look.breaks(this);
            return true;
        }

        /** Where somebody comes out in front of it: on the side it faces if there is room. */
        public Vec3 spot(Entity who) {
            for (double side : new double[]{.9, -.9}) {
                Vec3 there = at.add(front().scale(side));
                if (Teleport.fits(who, level, there)) return there;
            }
            return at;
        }
    }

    private static final List<Passage> STANDING = new ArrayList<>();
    private static int made;

    private Passages() {}

    public static List<Passage> of(LivingEntity owner, String kind) {
        List<Passage> out = new ArrayList<>();
        for (Passage one : STANDING) if (one.owner.getUUID().equals(owner.getUUID()) && one.kind.id.equals(kind)) out.add(one);
        return out;
    }

    /** All that stand in this level, whoever's. */
    public static List<Passage> all(ServerLevel sl) {
        List<Passage> out = new ArrayList<>();
        for (Passage one : STANDING) if (one.level == sl) out.add(one);
        return out;
    }

    public static void closeAll(LivingEntity owner, String kind) { for (Passage one : of(owner, kind)) one.close(); }

    /** The one of their own this one looks at, no more than so many degrees off, or null. */
    public static @Nullable Passage aimed(LivingEntity who, LivingEntity owner, String kind, double degrees, double range, @Nullable Passage not) {
        Passage best = null;
        double least = degrees;
        for (Passage one : of(owner, kind)) {
            if (one == not || one.level != who.level() || one.middle().distanceTo(who.getEyePosition()) > range) continue;
            double off = Threats.angleOff(who, one.middle());
            if (off <= least) {
                least = off;
                best = one;
            }
        }
        return best;
    }

    /** Its look of somebody going through, for an ability that brings one here by itself. */
    public static void swing(Passage door) { door.kind.look.swings(door); }

    /** Where this one would come out, or null. */
    public static @Nullable Passage exitFor(Passage in, Entity who) {
        LivingEntity body = who instanceof Projectile shot && shot.getOwner() instanceof LivingEntity one ? one : who instanceof LivingEntity one ? one : in.owner;
        List<Passage> others = new ArrayList<>(of(in.owner, in.kind.id));
        others.removeIf(one -> one == in || one.level != in.level || one.to != null);
        if (others.isEmpty()) return null;
        if (Spells.isEnemy(in.owner, body)) {
            Passage far = others.getFirst();
            for (Passage one : others) if (one.at.distanceToSqr(in.owner.position()) > far.at.distanceToSqr(in.owner.position())) far = one;
            return far;
        }
        Passage seen = aimed(body, in.owner, in.kind.id, IN_VIEW, 256, in);
        return seen != null && others.contains(seen) ? seen : others.getLast();
    }

    // ---------- going through ----------

    private static void tick(Passage door) {
        ServerLevel sl = door.level;
        boolean left = !door.owner.isAlive() || door.owner.isRemoved() || door.owner.level() != sl;
        if (sl.getGameTime() >= door.until || left && !door.kind.ownerless) {
            door.close();
            return;
        }
        long age = sl.getGameTime();
        if (age % 20 == 0) door.kind.look.beat(door);
        AABB frame = door.frame();
        Set<UUID> now = new HashSet<>();
        for (Entity one : sl.getEntities((Entity) null, frame.inflate(4), Entity::isAlive)) {
            if (one instanceof Projectile || one instanceof ItemEntity) {
                Vec3 from = one.position(), to = from.add(one.getDeltaMovement());
                boolean flies = one.getDeltaMovement().lengthSqr() > .01;
                if (flies && (frame.contains(from) || frame.clip(from, to).isPresent())) {
                    now.add(one.getUUID());
                    if (!door.touching.contains(one.getUUID())) shoots(door, one, now);
                }
            } else if (one instanceof LivingEntity body && !body.isSpectator() && !body.isPassenger() && frame.intersects(body.getBoundingBox())) {
                now.add(one.getUUID());
                if (!door.touching.contains(one.getUUID())) walks(door, body);
            }
            if (door.gone) return;
        }
        door.touching.clear();
        door.touching.addAll(now);
    }

    private static @Nullable Passage passing;

    /** The one somebody is stepping through at this moment, or null: so a rule about teleports can tell whose Door it is. */
    public static @Nullable Passage now() { return passing; }

    private static void walks(Passage door, LivingEntity who) {
        Passage before = passing;
        passing = door;
        try {
            goes(door, who);
        } finally {
            passing = before;
        }
    }

    private static final List<java.util.function.ToIntFunction<Passage>> DELAYS = new ArrayList<>();

    /** Once, in a static block: so many ticks after it opened this passage does not carry anybody yet. */
    public static void addDelay(java.util.function.ToIntFunction<Passage> rule) { DELAYS.add(rule); }

    private static boolean isLate(Passage door) {
        for (var rule : DELAYS) if (door.level.getGameTime() - door.opened < rule.applyAsInt(door)) return true;
        return false;
    }

    private static void goes(Passage door, LivingEntity who) {
        if (!door.kind.carries.test(door, who) || net.lukario.circleofinevitability.status.Construct.isBuilt(who) || isLate(door)) return;     // what is only a thing that somebody conjured stays where it is
        if (door.to != null && door.toLevel != null) {
            door.kind.look.swings(door);
            if (door.toLevel == door.level ? Teleport.of(who).fallGuard(20).go(door.toLevel, door.to) : Teleport.of(who).fallGuard(20).goTo(door.toLevel, door.to)) door.kind.onPass.passed(door, who, null);
            return;
        }
        Passage exit = exitFor(door, who);
        if (exit == null) return;
        exit.touching.add(who.getUUID());
        if (!Teleport.of(who).fallGuard(20).go(door.level, exit.spot(who))) return;
        door.kind.look.swings(door);
        exit.kind.look.swings(exit);
        door.kind.onPass.passed(door, who, exit);
    }

    private static void shoots(Passage door, Entity shot, Set<UUID> now) {
        if (!door.kind.carries.test(door, shot) || isLate(door)) return;
        boolean enemy = shot instanceof Projectile p && p.getOwner() instanceof LivingEntity shooter && Spells.isEnemy(door.owner, shooter);
        if (enemy && !door.kind.turns.test(door.owner)) {
            if (door.damage(4 * shot.getDeltaMovement().length(), (LivingEntity) ((Projectile) shot).getOwner())) shot.discard();
            return;
        }
        double speed = shot.getDeltaMovement().length();
        if (door.to != null && door.toLevel != null) {                      // it leads to one place: the shot flies on from there
            farAway(door, shot, speed);
            return;
        }
        Passage exit = exitFor(door, shot);
        if (exit == null) return;
        Vec3 way;
        if (enemy) {
            LivingEntity shooter = (LivingEntity) ((Projectile) shot).getOwner();
            for (Passage one : of(door.owner, door.kind.id)) if (one != door && one.level == door.level
                    && one.at.distanceToSqr(shooter.position()) < exit.at.distanceToSqr(shooter.position())) exit = one;       // the one that faces them
            way = shooter.getBoundingBox().getCenter().subtract(exit.middle()).normalize();
            ((Projectile) shot).setOwner(door.owner);
        } else {
            LivingEntity body = shot instanceof Projectile p && p.getOwner() instanceof LivingEntity one ? one : null;
            LivingEntity foe = body == null ? null : Spells.nearest(Spells.enemiesAround(body, exit.level, exit.at, 16), exit.middle());
            // it flies on as it flew, seen from the door; at whoever stands before the exit if there is somebody
            way = foe != null ? foe.getBoundingBox().getCenter().subtract(exit.middle()).normalize() : exit.front();
        }
        exit.touching.add(shot.getUUID());
        now.add(shot.getUUID());
        Vec3 out = exit.middle().add(way.scale(.8));
        shot.teleportTo(out.x, out.y, out.z);
        shot.setDeltaMovement(way.scale(Math.max(.3, speed)));
        shot.hurtMarked = true;
        door.kind.look.swings(door);
        exit.kind.look.swings(exit);
        door.kind.onPass.passed(door, shot, exit);
    }

    private static void farAway(Passage door, Entity shot, double speed) {
        LivingEntity body = shot instanceof Projectile p && p.getOwner() instanceof LivingEntity one ? one : door.owner;
        Vec3 out = door.to.add(0, 1.2, 0);
        LivingEntity foe = Spells.nearest(Spells.enemiesAround(body, door.toLevel, out, 24), out);
        Vec3 way = foe != null ? foe.getBoundingBox().getCenter().subtract(out).normalize() : shot.getDeltaMovement().normalize();
        Vec3 flies = way.scale(Math.max(.3, speed));
        Entity there = door.toLevel == door.level ? shot : shot.teleport(new net.minecraft.world.level.portal.TeleportTransition(door.toLevel, out, flies, shot.getYRot(), shot.getXRot(),
                net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
        if (there == null) return;
        there.teleportTo(out.x + way.x * .8, out.y + way.y * .8, out.z + way.z * .8);
        there.setDeltaMovement(flies);
        there.hurtMarked = true;
        door.kind.look.swings(door);
        door.kind.onPass.passed(door, there, null);
    }

    // ---------- the clock ----------

    @SubscribeEvent
    public static void onPassagesTick(TickEvent.ServerTickEvent.Post event) {
        if (STANDING.isEmpty()) return;
        for (Passage door : List.copyOf(STANDING)) if (!door.gone) tick(door);
        if (event.server().getTickCount() % 10 == 0) glow(event.server());
    }

    private static void glow(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Passage near = null;
            for (Passage one : STANDING) if (one.level == player.level() && one.to == null && one.at.distanceToSqr(player.position()) < 16
                    && (player == one.owner || Spells.isFriend(one.owner, player))) near = one;
            Passage exit = near == null ? null : exitFor(near, player);
            if (exit != null) exit.kind.look.glows(player, exit);
        }
    }

    /** A blow at thin air that meets the frame of an enemy's door. */
    static void strikes(ServerPlayer player) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(4));
        for (Passage one : List.copyOf(STANDING)) if (one.level == player.level() && Spells.isEnemy(one.owner, player)
                && (one.frame().contains(eye) || one.frame().clip(eye, end).isPresent())) {
            one.damage(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE), player);
            return;
        }
    }

    static { AirSwings.on(Passages::strikes); }

    @SubscribeEvent
    public static void onPassagesStop(ServerStoppedEvent event) { STANDING.clear(); }
}
