package net.lukario.circleofinevitability.combat;

import com.mojang.math.Transformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * An item in the air that nobody holds: any item, drawn as itself (a mod's sword too, with its glint), wherever you move it. Only a
 * picture: it cannot be picked up, hit or stood on, and the item itself stays where it is. Good for a weapon that fights by itself,
 * for what a thief holds up, for a tool that works alone.
 *
 *   LooseItem sword = LooseItem.show(sl, one.getMainHandItem(), hand, look, 1f, 240);     // for 12 seconds, its tip along 'look'
 *   Later.repeat(sl, 2, 240, tick -> {                                                    // glides from place to place by itself
 *       sword.to(one.position().add(...), way);
 *       return sword.isThere();
 *   });
 *   ParticleShapes.modelOn(sl, SPARK, sword.body(), Vec3.ZERO, 0, 0, 0);                  // a look that goes with it
 *   sword.end();
 *
 * It is gone after its time, and it is never saved with the world. Used by the Chaos Primogenitor Pathway (a weapon with a will of its own).
 */
public final class LooseItem {

    /** The client lets it glide from place to place in so many ticks: move it about that often. */
    private static final int GLIDES = 3;
    /** Swords and tools are drawn from lower left to upper right: so far they are turned, that their tip points straight ahead. */
    private static final float SLANT = 45f;
    /** ...and so far about their own length, so that nobody sees such a flat thing only from its edge. */
    private static final float LEANS = 65f;

    private final Picture picture;

    private LooseItem(Picture picture) {
        this.picture = picture;
    }

    /** Such an item at a spot (its middle), its tip pointing along 'way', with 'size' 1 it is a block long, for so many ticks. The stack is copied: change yours as you like. */
    public static LooseItem show(ServerLevel sl, ItemStack stack, Vec3 at, Vec3 way, float size, int ticks) {
        Picture picture = new Picture(sl, stack, size, ticks);
        LooseItem item = new LooseItem(picture);
        item.to(at, way);
        sl.addFreshEntity(picture);
        return item;
    }

    /** It goes there, its tip along 'way'. Call it every 2 or 3 ticks and it flies smoothly. */
    public void to(Vec3 at, Vec3 way) {
        picture.setPos(at.x, at.y, at.z);
        if (way.lengthSqr() < 1.0E-6) return;
        picture.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        picture.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
    }

    public Vec3 at() {
        return picture.position();
    }

    /** Where its tip points. */
    public Vec3 way() {
        return picture.getLookAngle();
    }

    /** Not over yet. */
    public boolean isThere() {
        return !picture.isRemoved();
    }

    /** The entity that carries the picture: for a look that goes along with it. */
    public Entity body() {
        return picture;
    }

    /** It is gone now. */
    public void end() {
        picture.discard();
    }

    /** The game's own item display, that knows when it ends. */
    private static final class Picture extends Display.ItemDisplay {
        private final int ticks;

        private Picture(ServerLevel sl, ItemStack stack, float size, int ticks) {
            super(EntityTypes.ITEM_DISPLAY, sl);
            this.ticks = ticks;
            setNoGravity(true);
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, sl.registryAccess());
            Quaternionf turned = new Quaternionf().rotateZ((float) Math.toRadians(LEANS)).rotateX((float) Math.toRadians(90)).rotateZ((float) Math.toRadians(-SLANT));
            out.store(TAG_TRANSFORMATION, Transformation.EXTENDED_CODEC, new Transformation(new Vector3f(), turned, new Vector3f(size), new Quaternionf()));
            out.putInt(TAG_POS_ROT_INTERPOLATION_DURATION, GLIDES);
            readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), out.buildResult()));
            getSlot(0).set(stack.copy());                                           // after the reading, which empties it
        }

        @Override
        public void tick() {
            super.tick();
            if (tickCount > ticks) discard();
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }
}
