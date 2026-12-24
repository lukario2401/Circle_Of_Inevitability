package net.lukario.circleofinevitability.combat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
/** Pretend: only what the looks ask of it (see ../../scenes.py). The ground is at 0. */
public final class Spells {
    public static final Vec3 UP = new Vec3(0, 1, 0);
    public static Vec3 groundAt(LivingEntity c, ServerLevel l, Vec3 p) { return new Vec3(p.x, 0, p.z); }
    public static Vec3 groundNear(LivingEntity c, ServerLevel l, Vec3 p, double reach) { return new Vec3(p.x, 0, p.z); }
    public static Vec3 spotAround(Vec3 c, float yaw, double d) { return c.add(Vec3.directionFromRotation(0f, yaw).scale(d)); }
    public static float yawOf(Vec3 d) { return (float) Math.toDegrees(Math.atan2(-d.x, d.z)); }
    public static float pitchOf(Vec3 d) { return (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())); }
    public static Vec3 flatLook(Entity e) { return Vec3.directionFromRotation(0f, e.getYRot()); }
    public static Vec3 rightOf(Entity e) { return flatLook(e).cross(UP).normalize(); }
    public static Vec3 turned(Vec3 d, double deg) { double r = Math.toRadians(deg), c = Math.cos(r), s = Math.sin(r); return new Vec3(d.x * c - d.z * s, d.y, d.x * s + d.z * c); }
    public static void sound(ServerLevel l, Vec3 at, SoundEvent e, float v, float p) {}
}
