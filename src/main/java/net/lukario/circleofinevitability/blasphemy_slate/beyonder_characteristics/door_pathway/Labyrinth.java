package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Space-Time Labyrinth: a real maze of SIDE by SIDE cells laid over a circle, with one way from every cell to every other. Only the lost are
 * held by its walls: whoever crosses one is back where they stood, a dead end leads back to where they began, and the door in the farthest cell leads out.
 */
final class Labyrinth implements Works.Work {

    static final double RADIUS = 24, LARGE = 48, REACH = 48, HIGH = 12, AT_THE_DOOR = 1.8;
    static final int LASTS = 400, PLAYERS = 200, BOSSES = 160, SIDE = 8;
    static final float DAYS = .5f, GREAT_DAYS = .25f;
    private static final int[][] WAYS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    private static final List<Labyrinth> STANDING = new ArrayList<>();

    /** One who is lost: where they began, where they last stood rightly, and in which cell. */
    private static final class Lost {
        final LivingEntity one;
        final Vec3 began;
        final int first, until;
        Vec3 good;
        int cell;

        Lost(LivingEntity one, Vec3 at, int cell, int until) {
            this.one = one;
            this.began = this.good = at;
            this.first = this.cell = cell;
            this.until = until;
        }
    }

    private final LivingEntity owner;
    private final ServerLevel sl;
    private final Vec3 centre;
    private final double radius, size;
    private final int lasts, exit;
    /** For each cell, which of the four ways are open. */
    private final boolean[][] ways = new boolean[SIDE * SIDE][4];
    private final Vec3 door, outward;
    private final Map<UUID, Lost> lost = new HashMap<>();
    private final Set<UUID> been = new HashSet<>();
    private final Works.Reading reading = new Works.Reading();
    private int age;
    private boolean over;

    private Labyrinth(LivingEntity owner, ServerLevel sl, Vec3 centre, double radius, int lasts, RandomSource random) {
        this.owner = owner;
        this.sl = sl;
        this.centre = centre;
        this.radius = radius;
        this.size = radius * 2 / SIDE;
        this.lasts = lasts;
        int middle = nearest(centre);
        digs(middle, random);
        int[] far = distances(middle);
        int best = middle, way = 0;
        for (int cell = 0; cell < far.length; cell++) for (int i = 0; i < 4; i++) if (exists(cell) && next(cell, i) < 0 && far[cell] > far[best]) {
            best = cell;
            way = i;
        }
        this.exit = best;
        this.outward = new Vec3(WAYS[way][0], 0, WAYS[way][1]);
        this.door = ground(middleOf(best).add(outward.scale(size / 2 - .3)));
    }

    static void init() { Works.add(sl -> STANDING.stream().filter(one -> one.sl == sl).toList()); }

    // ---------- the maze ----------

    /** In the circle. */
    static boolean exists(int cell) {
        double x = cell % SIDE - SIDE / 2 + .5, z = cell / SIDE - SIDE / 2 + .5;
        return x * x + z * z <= SIDE * SIDE / 4.0;
    }

    /** The cell on that side, or -1. */
    private static int next(int cell, int way) {
        int x = cell % SIDE + WAYS[way][0], z = cell / SIDE + WAYS[way][1];
        if (x < 0 || z < 0 || x >= SIDE || z >= SIDE) return -1;
        return exists(z * SIDE + x) ? z * SIDE + x : -1;
    }

    private Vec3 middleOf(int cell) { return centre.add((cell % SIDE - SIDE / 2 + .5) * size, 0, (cell / SIDE - SIDE / 2 + .5) * size); }

    private int cellAt(Vec3 at) {
        int x = (int) Math.floor((at.x - centre.x) / size) + SIDE / 2, z = (int) Math.floor((at.z - centre.z) / size) + SIDE / 2;
        return x < 0 || z < 0 || x >= SIDE || z >= SIDE || !exists(z * SIDE + x) ? -1 : z * SIDE + x;
    }

    private int nearest(Vec3 at) {
        int cell = cellAt(at), best = 0;
        if (cell >= 0) return cell;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < SIDE * SIDE; i++) if (exists(i) && middleOf(i).subtract(at).horizontalDistanceSqr() < least) {
            least = middleOf(i).subtract(at).horizontalDistanceSqr();
            best = i;
        }
        return best;
    }

    /** One way from everywhere to everywhere. */
    private void digs(int from, RandomSource random) {
        Set<Integer> seen = new HashSet<>(Set.of(from));
        ArrayDeque<Integer> path = new ArrayDeque<>(List.of(from));
        while (!path.isEmpty()) {
            int cell = path.peek();
            List<Integer> free = new ArrayList<>();
            for (int way = 0; way < 4; way++) if (next(cell, way) >= 0 && !seen.contains(next(cell, way))) free.add(way);
            if (free.isEmpty()) {
                path.pop();
                continue;
            }
            int way = free.get(random.nextInt(free.size())), to = next(cell, way);
            ways[cell][way] = ways[to][(way + 2) % 4] = true;
            seen.add(to);
            path.push(to);
        }
    }

    private int[] distances(int from) {
        int[] far = new int[SIDE * SIDE];
        Arrays.fill(far, -1);
        far[from] = 0;
        ArrayDeque<Integer> next = new ArrayDeque<>(List.of(from));
        while (!next.isEmpty()) {
            int cell = next.poll();
            for (int way = 0; way < 4; way++) if (ways[cell][way] && far[next(cell, way)] < 0) {
                far[next(cell, way)] = far[cell] + 1;
                next.add(next(cell, way));
            }
        }
        return far;
    }

    private boolean open(int from, int to) {
        if (from == to) return true;
        for (int way = 0; way < 4; way++) if (ways[from][way] && next(from, way) == to) return true;
        return false;
    }

    private int doors(int cell) {
        int open = 0;
        for (boolean way : ways[cell]) if (way) open++;
        return open;
    }

    /** A straight line that crosses no wall. */
    private boolean clear(Vec3 from, Vec3 to) {
        int cell = cellAt(from), steps = Math.max(1, (int) Math.ceil(from.distanceTo(to) / .25));
        if (cell < 0) return false;
        for (int i = 1; i <= steps; i++) {
            int now = cellAt(from.lerp(to, i / (double) steps));
            if (now < 0 || !open(cell, now)) return false;
            cell = now;
        }
        return true;
    }

    private Vec3 ground(Vec3 spot) {
        Vec3 at = Spells.groundNear(owner, sl, spot, 5);
        return at == null ? spot : new Vec3(spot.x, at.y, spot.z);
    }

    private void draw() {
        Eyes eyes = Eyes.all(sl);
        String tag = tag();
        SealsFx.labyrinth(eyes, centre, radius, lasts, tag);
        int pieces = Math.max(1, (int) Math.round(size / 3));
        Set<Long> posts = new HashSet<>();
        for (int cell = 0; cell < SIDE * SIDE; cell++) {
            if (!exists(cell)) continue;
            for (int way = 0; way < 4; way++) {
                int to = next(cell, way);
                if (ways[cell][way] || to >= 0 && way >= 2) continue;                       // a wall between two cells is drawn once
                Vec3 out = new Vec3(WAYS[way][0], 0, WAYS[way][1]), along = new Vec3(-out.z, 0, out.x), edge = middleOf(cell).add(out.scale(size / 2));
                boolean leads = cell == exit && out.equals(outward);
                for (int i = 0; i < pieces; i++) {
                    double aside = (i + .5) * size / pieces - size / 2;
                    if (leads && Math.abs(aside) < size / pieces * .6) continue;
                    SealsFx.mazeWall(eyes, ground(edge.add(along.scale(aside))), Spells.yawOf(out), size / pieces, lasts, tag);
                }
                for (int end = -1; end <= 1; end += 2) {
                    Vec3 post = edge.add(along.scale(end * size / 2));
                    if (posts.add(Math.round(post.x - centre.x) * 1000 + Math.round(post.z - centre.z))) SealsFx.mazePost(eyes, ground(post), lasts, tag);
                }
            }
        }
        SealsFx.mazeDoor(eyes, door, Spells.yawOf(outward) + 180, lasts - SealsFx.MAZE_STANDS, tag);
    }

    // ---------- casting ----------

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        Vec3 at = eye.ground(player, REACH);
        if (at == null) return DoorPathway.refuse(player, "There is no ground there for a maze.");
        set(player, eye.level(), at);
        return AbilityWheel.Result.DONE;
    }

    static Labyrinth set(LivingEntity you, ServerLevel sl, Vec3 at) {
        for (Labyrinth old : List.copyOf(STANDING)) if (old.owner == you) old.end();
        Labyrinth maze = new Labyrinth(you, sl, at, DoorPathway.sequenceOf(you) == 0 ? LARGE : RADIUS, DoorPathway.grownTime(you, 1, LASTS), you.getRandom());
        STANDING.add(maze);
        maze.draw();
        maze.catches();
        return maze;
    }

    /** Whoever is in it now, and has not been. Whoever knows every way (a Door Beyonder of Sequence 1) is not lost. */
    private void catches() {
        for (LivingEntity one : Spells.enemiesAround(owner, sl, centre, radius + 1)) {
            Vec3 at = one.position();
            if (been.contains(one.getUUID()) || at.subtract(centre).horizontalDistance() > radius || Math.abs(at.y - centre.y) > HIGH || reading.spares(one) || DoorPathway.isDoor(one, 1) || Zone.escapes(owner, one)) continue;
            been.add(one.getUUID());
            int ticks = DoorPathway.holdFor(owner, one, "labyrinth", DoorPathway.grownTime(owner, 1, Spells.isBoss(one) ? BOSSES : one instanceof Player ? PLAYERS : LASTS));
            if (ticks == 0) continue;
            if (one.isPassenger()) one.stopRiding();
            int cell = nearest(at);
            if (cellAt(at) != cell) {
                Vec3 in = Teleport.standNear(one, sl, ground(middleOf(cell)), 3);
                if (in != null && DoorLocks.takes(one, sl, in, 0)) at = in;
            }
            lost.put(one.getUUID(), new Lost(one, at, cell, age + ticks));
            DoorLocks.open(owner, one, Authority.SEALS);
        }
    }

    // ---------- while it stands ----------

    static void tick() { for (Labyrinth one : List.copyOf(STANDING)) one.beat(); }

    private void beat() {
        if (++age > lasts || !owner.isAlive() || owner.isRemoved() || reading.isTurned()) {
            end();
            return;
        }
        if (age % 10 == 0) catches();
        for (Lost one : List.copyOf(lost.values())) {
            if (!one.one.isAlive() || one.one.isRemoved() || one.one.level() != sl || age > one.until || reading.spares(one.one)) frees(one);
            else walks(one);
        }
    }

    private void walks(Lost it) {
        LivingEntity one = it.one;
        if (age % 5 == 1) {
            Tempo.apply(one, "door_labyrinth", .5, 10);
            Root.applyOwned(one, "door_labyrinth", 10, Set.of(RootRestriction.TELEPORT));
        }
        if (age % 10 == 0 && one instanceof Mob mob && mob.getTarget() != null && blocked(mob, mob.getTarget())) mob.setTarget(null);
        Vec3 at = one.position();
        if (at.subtract(centre).horizontalDistance() > radius + size || Math.abs(at.y - centre.y) > HIGH * 2) {          // something stronger has taken it out
            frees(it);
            return;
        }
        int cell = cellAt(at);
        if (cell < 0 || !open(it.cell, cell)) {
            back(one, it.good);
            return;
        }
        boolean entered = cell != it.cell;
        it.cell = cell;
        it.good = at;
        if (cell == exit && at.subtract(door).horizontalDistance() < AT_THE_DOOR + one.getBbWidth() / 2) leaves(it);
        else if (entered && cell != exit && cell != it.first && doors(cell) == 1) {
            back(one, it.began);
            it.cell = it.first;
            it.good = it.began;
            SealsFx.loops(one instanceof ServerPlayer player ? Eyes.only(player) : Eyes.all(sl), one);
        }
    }

    private static void back(LivingEntity one, Vec3 to) {
        one.teleportTo(to.x, to.y, to.z);
        one.setDeltaMovement(0, Math.min(0, one.getDeltaMovement().y), 0);
        one.hurtMarked = true;
    }

    private void leaves(Lost it) {
        LivingEntity one = it.one;
        frees(it);
        Vec3 out = Teleport.standNear(one, sl, ground(door.add(outward.scale(2.5))), 4);
        if (out != null) DoorLocks.takes(one, sl, out, 40);
        SealsFx.mazeLeft(Eyes.all(sl), door, Spells.yawOf(outward) + 180);
        if (DoorPathway.sequenceOf(owner) > 0) return;
        one.setHealth(Math.max(1, one.getHealth() * (1 - (DoorLocks.great(one) ? GREAT_DAYS : DAYS))));
        if (one instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("You have walked for days."));
    }

    private void frees(Lost it) {
        lost.remove(it.one.getUUID());
        Tempo.remove(it.one, "door_labyrinth");
        Root.removeOwned(it.one, "door_labyrinth");
    }

    private boolean blocked(LivingEntity attacker, LivingEntity victim) { return attacker != victim && !clear(attacker.position(), victim.position()); }

    /** One who is lost strikes and shoots nobody through a wall. */
    static boolean blocks(LivingEntity attacker, LivingEntity victim) {
        for (Labyrinth one : STANDING) if (one.lost.containsKey(attacker.getUUID())) return one.blocked(attacker, victim);
        return false;
    }

    static @Nullable Labyrinth of(LivingEntity who) {
        for (Labyrinth one : STANDING) if (one.lost.containsKey(who.getUUID())) return one;
        return null;
    }

    Vec3 door() { return door; }

    /** The way from where this one is to the door, cell by cell: for tests, and for whoever knows every way. */
    List<Vec3> wayOut(LivingEntity who) {
        int[] far = distances(exit);
        List<Vec3> path = new ArrayList<>();
        int cell = nearest(who.position());
        while (cell != exit) {
            for (int way = 0; way < 4; way++) if (ways[cell][way] && far[next(cell, way)] < far[cell]) {
                cell = next(cell, way);
                break;
            }
            path.add(middleOf(cell));
        }
        return path;
    }

    private void end() {
        if (over) return;
        over = true;
        STANDING.remove(this);
        for (Lost one : List.copyOf(lost.values())) frees(one);
        Eyes.all(sl).clear(centre, tag());
    }

    private String tag() { return Space.tag("maze", owner); }

    static void forget(LivingEntity who) {
        for (Labyrinth one : List.copyOf(STANDING)) {
            if (one.owner == who) one.end();
            else if (one.lost.get(who.getUUID()) instanceof Lost it) one.frees(it);
        }
    }

    static void stops() { STANDING.clear(); }

    // ---------- as a work (combat/Works) ----------

    @Override public String kind() { return "cage"; }
    @Override public LivingEntity owner() { return owner; }
    @Override public String name() { return tag(); }
    @Override public Vec3 center() { return centre; }
    @Override public double radius() { return radius; }
    @Override public boolean covers(Vec3 at) { return at.subtract(centre).horizontalDistance() <= radius && Math.abs(at.y - centre.y) <= HIGH; }
    @Override public Works.Reading reading() { return reading; }
    @Override public void endWork() { end(); }
}
