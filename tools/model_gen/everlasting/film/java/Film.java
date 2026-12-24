package film;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.particles.fx.*;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;

/**
 * Plays effects against a pretend world and writes down everything the server would send, tick by tick: every model with the pose
 * of each of its ticks, every slash, every particle, every sound. The effect classes are the real ones; only the world, the bodies
 * and a few classes that need a running game are pretend (film/stubs). ../scenes.py turns what is written here into pictures.
 */
public final class Film {
    static final sun.misc.Unsafe U;
    static { try { Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true); U = (sun.misc.Unsafe) f.get(null); } catch (Exception e) { throw new RuntimeException(e); } }
    public static long now = 1000;
    static RandomSource random = RandomSource.create(7);
    static PrintWriter out;
    static List<ServerPlayer> viewers = new ArrayList<>();
    static Map<String, int[]> count = new TreeMap<>();

    public static class World extends ServerLevel {
        World() { super(null, null, null, null, null, null, false, 0, null, false); }
        @Override public RandomSource getRandom() { return random; }
        @Override public <T extends Entity> List<T> getEntitiesOfClass(Class<T> c, net.minecraft.world.phys.AABB b, java.util.function.Predicate<? super T> p) { return new ArrayList<>(); }
        @Override public long getGameTime() { return now; }
        @Override public List<ServerPlayer> players() { return viewers; }
        @Override public <T extends ParticleOptions> int sendParticles(T p, double x, double y, double z, int n, double a, double b, double c, double s) { write(p, null, x, y, z, a, b, c, n, s); return 1; }
        @Override public <T extends ParticleOptions> int sendParticles(T p, boolean f, boolean g, double x, double y, double z, int n, double a, double b, double c, double s) { write(p, null, x, y, z, a, b, c, n, s); return 1; }
        @Override public <T extends ParticleOptions> boolean sendParticles(ServerPlayer v, T p, boolean f, boolean g, double x, double y, double z, int n, double a, double b, double c, double s) { write(p, v, x, y, z, a, b, c, n, s); return true; }
    }
    static World world;
    public static class Who extends ServerPlayer {
        Who() { super(null, null, null, null); }
        /** It goes on the spot: its place changes for whoever asks, not in the picture. */
        public void goes(Vec3 way) { at = at.add(way); }
        public boolean ground = true;
        @Override public boolean onGround() { return ground; }
        public String name; Vec3 at; float yaw, pitch; UUID id; int num;
        @Override public Vec3 position() { return at; }
        @Override public float getYRot() { return yaw; }
        @Override public float getXRot() { return pitch; }
        @Override public ServerLevel level() { return world; }
        @Override public boolean isAlive() { return true; }
        @Override public boolean hasCustomName() { return false; }
        @Override public UUID getUUID() { return id; }
        @Override public int getId() { return num; }
        @Override public RandomSource getRandom() { return random; }
        @Override public Vec3 getLookAngle() { return Vec3.directionFromRotation(pitch, yaw); }
        @Override public double distanceToSqr(Vec3 v) { return at.distanceToSqr(v); }
        @Override public double distanceToSqr(Entity e) { return at.distanceToSqr(e.position()); }
        @Override public double distanceToSqr(double x, double y, double z) { return at.distanceToSqr(x, y, z); }
        @Override public double getX(double d) { return at.x; }
        @Override public double getY(double d) { return at.y; }
        @Override public double getZ(double d) { return at.z; }
        @Override public String toString() { return name; }
    }
    public static class Beast extends net.minecraft.world.entity.animal.pig.Pig {
        Beast() { super(null, null); }
        Vec3 at; float yaw; UUID id; int num;
        @Override public Vec3 position() { return at; }
        @Override public float getYRot() { return yaw; }
        @Override public float getXRot() { return 0; }
        @Override public net.minecraft.world.level.Level level() { return world; }
        @Override public boolean isAlive() { return true; }
        @Override public boolean hasCustomName() { return false; }
        @Override public UUID getUUID() { return id; }
        @Override public int getId() { return num; }
        @Override public RandomSource getRandom() { return random; }
        @Override public Vec3 getLookAngle() { return Vec3.directionFromRotation(0, yaw); }
        @Override public double distanceToSqr(Vec3 v) { return at.distanceToSqr(v); }
        @Override public double distanceToSqr(Entity e) { return at.distanceToSqr(e.position()); }
    }
    static void set(Object o, Class<?> c, String field, Object v) throws Exception {
        Field f = c.getDeclaredField(field);
        long at = U.objectFieldOffset(f);
        if (f.getType() == float.class) U.putFloat(o, at, (Float) v); else if (f.getType() == double.class) U.putDouble(o, at, (Double) v); else U.putObject(o, at, v);
    }
    static Who who(String name, int num, Vec3 at, float yaw, float pitch) throws Exception {
        Who w = (Who) U.allocateInstance(Who.class);
        w.name = name; w.num = num; w.at = at; w.yaw = yaw; w.pitch = pitch; w.id = new UUID(5, num); w.yBodyRot = yaw;
        set(w, Entity.class, "dimensions", EntityDimensions.scalable(0.6f, 1.8f)); set(w, Entity.class, "eyeHeight", 1.62f); set(w, Entity.class, "position", at);
        return w;
    }
    static Beast beast(int num, Vec3 at, float yaw) throws Exception {
        Beast w = (Beast) U.allocateInstance(Beast.class);
        w.num = num; w.at = at; w.yaw = yaw; w.id = new UUID(6, num); w.yBodyRot = yaw;
        set(w, Entity.class, "dimensions", EntityDimensions.scalable(0.9f, 1.4f)); set(w, Entity.class, "eyeHeight", 1.3f); set(w, Entity.class, "position", at);
        return w;
    }
    static void n(String kind) { count.computeIfAbsent(kind, k -> new int[1])[0]++; }
    public static void sound(String name) { if (out != null) out.println("{\"t\":" + now + ",\"kind\":\"sound\",\"name\":\"" + name + "\"}"); }
    /** Their own body is not drawn for so long. */
    public static void hides(Entity who, int ticks) { if (out != null) out.println("{\"t\":" + now + ",\"kind\":\"hide\",\"who\":" + who.getId() + ",\"life\":" + ticks + "}"); }
    static String v(Vec3 a) { return "[" + (float) a.x + "," + (float) a.y + "," + (float) a.z + "]"; }

    static void write(ParticleOptions p, ServerPlayer viewer, double x, double y, double z, double vx, double vy, double vz, int number, double speed) {
        StringBuilder s = new StringBuilder("{\"t\":" + now + ",\"viewer\":" + (viewer == null ? "null" : "\"" + viewer + "\"") + ",\"at\":[" + (float) x + "," + (float) y + "," + (float) z + "]");
        if (p instanceof ModelFx m) {
            if (m.isClear()) { n("clear"); s.append(",\"kind\":\"clear\",\"follow\":" + m.followId() + ",\"tag\":\"" + m.tagName() + "\""); }
            else if (m.isMove()) { n("move"); s.append(",\"kind\":\"move\",\"tag\":\"" + m.tagName() + "\",\"turn\":[" + m.yaw() + "," + m.pitch() + "," + m.roll() + "]"); }
            else {
                n("model");
                s.append(",\"kind\":\"model\",\"model\":\"" + m.model().getPath() + "\",\"color\":" + (m.tintColor() & 0xFFFFFFFFL) + ",\"unshaded\":" + m.isUnshaded() + ",\"see\":" + m.isSeeThrough() + ",\"aura\":" + (m.auraColor() & 0xFFFFFFFFL) + ",\"auraBlocks\":" + m.auraBlocks()
                        + ",\"scale\":[" + m.scaleX() + "," + m.scaleY() + "," + m.scaleZ() + "],\"pivot\":[" + m.pivotX() + "," + m.pivotY() + "," + m.pivotZ() + "],\"turn\":[" + m.yaw() + "," + m.pitch() + "," + m.roll() + "],\"life\":" + m.lifetimeTicks() + ",\"delay\":" + m.delayTicks()
                        + ",\"spin\":" + m.spinDegrees() + ",\"frames\":" + m.frameCount() + ",\"smooth\":" + m.isSmooth() + ",\"follow\":" + m.followId() + ",\"offset\":" + v(m.followOffset()) + ",\"turns\":" + m.turnsWithEntity() + ",\"head\":" + m.turnsWithHead()
                        + ",\"misses\":" + m.isUnseenByWearer() + ",\"only\":" + m.isFirstPersonOnly() + ",\"tag\":\"" + m.tagName() + "\",\"keys\":" + m.keys().size() + ",\"poses\":[");
                int last = Math.min(m.lifetimeTicks(), 420);
                for (int t = 0; t <= last; t++) {
                    ModelFx.Pose q = m.poseAt(t);
                    if (t > 0) s.append(',');
                    s.append("[" + q.forward() + "," + q.up() + "," + q.right() + "," + q.yaw() + "," + q.pitch() + "," + q.roll() + "," + q.spin() + "," + q.scale() + "," + q.alpha() * m.fadeAt(t) + "," + q.frame() + "]");
                }
                s.append("]");
            }
        } else if (p instanceof SlashFx a) {
            n("slash");
            s.append(",\"kind\":\"slash\",\"pic\":\"" + a.texture().getPath() + "\",\"color\":" + (a.glowColor() & 0xFFFFFFFFL) + ",\"core\":" + (a.coreColor() & 0xFFFFFFFFL) + ",\"add\":" + a.isAdditive() + ",\"flat\":" + a.isFlat() + ",\"width\":" + a.widthBlocks() + ",\"life\":" + a.lifetimeTicks()
                    + ",\"sweep\":" + a.sweepTicks() + ",\"delay\":" + a.delayTicks() + ",\"taper\":\"" + a.taperStyle() + "\",\"spin\":" + (a.shape() == SlashFx.Shape.ARC ? a.spinDegrees() : 0) + ",\"up\":" + v(a.axes()[2]) + ",\"points\":[");
            int steps = a.shape() == SlashFx.Shape.LINE ? 12 : 48;
            for (int i = 0; i <= steps; i++) s.append((i > 0 ? "," : "") + v(a.pointAt(i / (float) steps, 0)));
            s.append("]");
        } else if (p instanceof ParticleFx a) {
            n("particle");
            int life = a.lifetimeTicks() + random.nextInt(Math.max(1, a.lifetimeRandomTicks()));
            s.append(",\"kind\":\"particle\",\"pic\":\"" + a.textures().get(random.nextInt(a.textures().size())).getPath() + "\",\"color\":" + (a.startColor() & 0xFFFFFFFFL) + ",\"end\":" + (a.finalColor() & 0xFFFFFFFFL) + ",\"size\":" + a.startSize() + ",\"endSize\":" + a.finalSize()
                    + ",\"life\":" + life + ",\"gravity\":" + a.gravityStrength() + ",\"friction\":" + a.frictionFactor() + ",\"speed\":[" + vx * speed + "," + vy * speed + "," + vz * speed + "],\"n\":" + number);
        } else s.append(",\"kind\":\"other\"");
        out.println(s.append("}"));
    }

    /** What to play. */
    public interface Scene { void play(ServerLevel sl, Who you, LivingEntity target); }

    /** One scene into folder/name.jsonl. bodies: both, you, none, worn (you, but only what is worn on you is drawn), form (the same, and the other one). who: camera or you (whose eyes). camera: eye x y z, target x y z, field of view. */
    public static void film(File folder, String name, int ticks, String bodies, boolean pig, double far, String who, double[] camera, String shots, Scene scene) throws Exception {
        Later.clear(now); count.clear(); random = RandomSource.create(name.hashCode()); set(world, net.minecraft.world.level.Level.class, "random", random);
        Who you = who("you", 1, Vec3.ZERO, 0, 0);
        LivingEntity target = pig ? beast(2, new Vec3(0, 0, far), 180) : who("other", 2, new Vec3(0, 0, far), 180, 0);
        viewers = new ArrayList<>(List.of(who("camera", 9, new Vec3(camera[0], camera[1] - 1.62, camera[2]), 0, 0), you));
        out = new PrintWriter(new File(folder, name + ".jsonl"));
        out.println("{\"kind\":\"scene\",\"start\":" + now + ",\"ticks\":" + ticks + ",\"far\":" + far + ",\"pig\":" + pig + ",\"bodies\":\"" + bodies + "\",\"camera\":[\"" + who + "\",[" + camera[0] + "," + camera[1] + "," + camera[2] + "],[" + camera[3] + "," + camera[4] + "," + camera[5] + "]," + camera[6] + "],\"shots\":[" + shots + "]}");
        long start = now;
        Later.run(world, 0, () -> scene.play(world, you, target));
        StringBuilder line = new StringBuilder();
        for (int t = 1; t <= ticks; t++) { now = start + t; Later.tick(now); }
        out.close(); out = null;
        for (var e : count.entrySet()) line.append(e.getKey()).append(' ').append(e.getValue()[0]).append("  ");
        System.out.println(name + ": " + line);
        now += 1000;
    }
    /** Once, before anything else: the game's classes load without a game. */
    public static void begin() throws Exception { net.minecraft.SharedConstants.tryDetectVersion(); Field b = net.minecraft.server.Bootstrap.class.getDeclaredField("isBootstrapped"); b.setAccessible(true); b.set(null, true); world = (World) U.allocateInstance(World.class); set(world, net.minecraft.world.level.Level.class, "random", random); }
}
