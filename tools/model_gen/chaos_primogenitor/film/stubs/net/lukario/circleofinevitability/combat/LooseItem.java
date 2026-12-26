package net.lukario.circleofinevitability.combat;
import net.lukario.circleofinevitability.particles.fx.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
/** Pretend: whatever the item is, a plain sword is drawn where it would be. What is stuck to it goes with it (scenes.py: bodies from 1000 on). */
public final class LooseItem {
    private static int made = 1000;
    private final ServerLevel sl; private final Body body; private final String tag; private Vec3 at, way; private boolean there = true;
    private LooseItem(ServerLevel sl, Vec3 at, Vec3 way) { this.sl = sl; this.at = at; this.way = way; body = Body.of(++made, this); tag = "loose_" + made; }
    public static LooseItem show(ServerLevel sl, ItemStack stack, Vec3 at, Vec3 way, float size, int ticks) {
        LooseItem item = new LooseItem(sl, at, way);
        ParticleShapes.modelAlong(sl, ModelFx.of("chaos_primogenitor/highest/dull_blade").pivot(8, 17, 8).glow().frames(3).scale(size * 0.62f).tag(item.tag).lifetime(ticks), at, way);
        return item;
    }
    public void to(Vec3 at, Vec3 way) { this.at = at; if (way.lengthSqr() > 1.0E-6) this.way = way; ParticleShapes.moveModelAlong(sl, tag, at, this.way); }
    public Vec3 at() { return at; }
    public Vec3 way() { return way; }
    public boolean isThere() { return there; }
    public Entity body() { return body; }
    public void end() { if (there) ParticleShapes.clearModels(sl, at, tag); there = false; }
    static final class Body extends net.minecraft.world.entity.animal.pig.Pig {
        Body() { super(null, null); }
        int num; LooseItem item;
        static Body of(int num, LooseItem item) {
            try {
                var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true);
                Body body = (Body) ((sun.misc.Unsafe) f.get(null)).allocateInstance(Body.class);
                body.num = num; body.item = item;
                return body;
            } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
        }
        @Override public int getId() { return num; }
        @Override public Vec3 position() { return item.at; }
        @Override public UUID getUUID() { return new UUID(7, num); }
        @Override public double distanceToSqr(Entity e) { return item.at.distanceToSqr(e.position()); }
        @Override public double distanceToSqr(Vec3 v) { return item.at.distanceToSqr(v); }
        @Override public float getYRot() { return 0; }
    }
}
