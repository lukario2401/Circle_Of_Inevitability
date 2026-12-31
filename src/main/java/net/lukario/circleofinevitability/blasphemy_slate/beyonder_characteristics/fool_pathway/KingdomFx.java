package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/** Key 6, the Realm of Mysteries: the Curtain (Sequence 1), and the kingdom it opens into, a palace in the gray fog with nothing in it but rooms and doors (Sequence 0). Visual only. */
public final class KingdomFx {

    private KingdomFx() {}

    // =========================
    // The Curtain
    // =========================

    /** It reaches the ground at this tick: nobody gets in or out from then on. */
    public static final int CURTAIN_DOWN = 16;

    /** A thin shadow falls round a place like a curtain, 'wide' blocks from side to side, for 'ticks'. */
    public static void curtain(Eyes eyes, Vec3 at, double wide, int ticks, String tag) {
        float times = (float) wide / 4.2f, high = Math.max(1, (float) Math.sqrt(times));
        eyes.at(SHELF.run("curtain_falls", CURTAIN_DOWN + 1).scale(times, high, times).tag(tag), at, 0);
        eyes.at(SHELF.living("curtain", ticks - CURTAIN_DOWN, 7).scale(times, high, times).delay(CURTAIN_DOWN).fade(1, 0).tag(tag), at, 0);
        eyes.at(SHELF.living("curtain_top", ticks - CURTAIN_DOWN, 9).scale(times, high, times).delay(CURTAIN_DOWN - 4).fade(5, 0).tag(tag), at, 0);
        FoolSounds.play(eyes, at.add(0, 2, 0), "curtain", 2.8f, 1f);
        eyes.later(CURTAIN_DOWN, () -> eyes.ring(GLOOM, at.add(0, .3, 0), wide / 2, 60, .03));
    }

    /** It is over: the velvet is drawn up. */
    public static void curtainRises(Eyes eyes, Vec3 at, double wide, String tag) {
        float times = (float) wide / 4.2f, high = Math.max(1, (float) Math.sqrt(times));
        eyes.clear(at, tag);
        eyes.at(SHELF.back("curtain_falls", 14).scale(times, high, times), at, 0);
        FoolSounds.play(eyes, at.add(0, 2, 0), "curtain", 2f, 1.3f);
    }

    /** For whoever stands inside: velvet at both sides of what they see. */
    public static void inside(ServerPlayer player, int ticks) {
        FoolHud.veil(player, FoolHud.Veil.VELVET, ticks);
    }

    /** They push against it, or shoot: 'at' is the place on the velvet, 'back' the way they are given back. */
    public static void stops(Eyes eyes, Vec3 at, Vec3 back) {
        eyes.facing(SHELF.run("curtain_stops", 18).scale(1.3f), at, back);
        eyes.about(GLOOM, at, 1, 1, 4);
        FoolSounds.play(eyes, at, "curtain_stops", 1.1f, 1f);
    }

    /** One can walk through at this tick, until 'ticks' are over. */
    public static final int PARTED = 14;

    /** It parts for you and for those you let in. */
    public static void opens(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.comes("curtain_opens", PARTED, ticks).fade(1, 6).tag(tag), at, yaw);
        FoolSounds.play(eyes, at.add(0, 1.6, 0), "curtain_opens", 1.3f, 1f);
    }

    /** An enemy in there has shut an eye at this tick. */
    public static final int EYE_BEHIND_SHUTS = 24;

    /** Every 6 seconds: high up in the velvet an enormous gray eye looks in and shuts. */
    public static void eyeBehind(Eyes eyes, Vec3 at, double wide) {
        float side = eyes.level().getRandom().nextInt(360);
        eyes.at(SHELF.run("eye_behind", 32).scale((float) Math.clamp(wide / 14, 1, 2.6)).fade(2, 3), at.add(ahead(side, wide * .42)).add(0, Math.max(3.6, wide * .24), 0), side + 180);
        FoolSounds.play(eyes, at.add(0, 3, 0), "eye_opens", 1.4f, .55f);
    }

    /** A straight length of velvet, for a room or a stage: 'pieces' of 3 blocks side by side, the front of all along 'yaw'. */
    public static void wall(Eyes eyes, Vec3 middle, float yaw, int pieces, int ticks, String tag) {
        for (int i = 0; i < pieces; i++) eyes.at(SHELF.living("curtain_wall", ticks, 7).fade(6, 8).tag(tag), beside(middle, yaw, 0, (i - (pieces - 1) / 2.0) * 3), yaw);
    }

    // =========================
    // The palace
    // =========================

    /** The kingdom stands at this tick: move everybody into their rooms then. */
    public static final int KINGDOM = 40;

    /** The Curtain opens into the complete Realm of Mysteries. */
    public static void kingdomComes(Eyes eyes, LivingEntity who, double radius, String tag) {
        Vec3 at = who.position();
        curtain(eyes, at, radius * 2, KINGDOM + 20, tag);
        eyes.at(SHELF.comes("advance", KINGDOM - 6, KINGDOM + 14).scale(1.8f).fade(2, 10).tag(tag), at.add(0, 6, 0), who.yBodyRot);
        for (int i = 0; i < 8; i++) eyes.later(i * 4, () -> eyes.about(HAZE.size(.8f).endSize(2), at.add(0, .8, 0), radius, 1.4, 8));
        FoolSounds.play(eyes, at.add(0, 3, 0), "kingdom", 4f, 1f);
    }

    /** Two minutes are over, or somebody has found you. */
    public static void kingdomEnds(Eyes eyes, Vec3 at) {
        eyes.at(SHELF.back("curtain_falls", 26).scale(4, 2, 4), at, 0);
        eyes.about(HAZE.size(.8f).endSize(2), at.add(0, 1, 0), 10, 2, 30);
        FoolSounds.play(eyes, at.add(0, 2, 0), "kingdom_ends", 3f, 1f);
    }

    /**
     * A room without blocks: floor, walls with windows into the fog, columns in the corners, a ring of small flames. 'cells' of 4 blocks to a side, its floor's middle at
     * 'at'. The side along 'yaw' has the doors and gets arches instead of walls.
     */
    public static void room(Eyes eyes, Vec3 at, float yaw, int cells, int ticks, String tag) {
        double half = (cells - 1) / 2.0, edge = cells * 2;
        for (int x = 0; x < cells; x++) {
            for (int z = 0; z < cells; z++) eyes.at(SHELF.still("palace_floor", 0, ticks).fade(8, 10).tag(tag), beside(at, yaw, (z - half) * 4, (x - half) * 4), yaw);
        }
        for (int side = 0; side < 4; side++) {
            float out = yaw + side * 90;
            ModelFx wall = SHELF.still(side == 0 ? "palace_arch" : "palace_wall", 0, ticks).fade(8, 10).tag(tag);
            for (int i = 0; i < cells; i++) eyes.at(wall, beside(at, out, edge, (i - half) * 4), out + 180);
            eyes.at(SHELF.living("palace_column", ticks, 6).fade(8, 10).tag(tag), beside(at, out, edge, edge), out);
        }
        eyes.at(SHELF.living("palace_light", ticks, 8).fade(8, 10).tag(tag), at.add(0, 4, 0), yaw);
    }

    /** The high seat in your own room. */
    public static void throne(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living("throne", ticks, 8).fade(8, 10).tag(tag), at, yaw);
    }

    // =========================
    // The doors
    // =========================

    /** What a door is tied to. The id is the last part of the icon and of the model door_&lt;id&gt;; 'RIGHT' is the only one that throws no shadow. */
    public enum Door {
        /** The middle of the sea, out there in the world. */
        WET("wet", "The wet door"),
        /** The same room, again. */
        LOW("low", "The low door"),
        /** A room full of fire. */
        WARM("warm", "The warm door"),
        /** Themselves: a likeness steps out and strikes first. */
        GLASS("glass", "The door of glass"),
        /** The moment they came in. */
        AJAR("ajar", "The door that is ajar"),
        /** A room in which nothing works. */
        SILENT("silent", "The silent door"),
        /** A wall. It closes an eye. */
        PAINTED("painted", "The painted door"),
        /** You. */
        RIGHT("right", "The right one");

        public final String id, title;

        Door(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    /** It stands there, shut, for 'ticks'. */
    public static void door(Eyes eyes, Vec3 at, float yaw, Door door, int ticks, String tag) {
        eyes.at(SHELF.still("door_" + door.id, 0, ticks).fade(4, 6).tag(tag), at, yaw);
    }

    /** It is open at this tick. */
    public static final int DOOR_OPEN = 12;

    /** Somebody opens it, and it stays open for 'ticks'. The painted one runs down the wall instead. */
    public static void doorOpens(Eyes eyes, Vec3 at, float yaw, Door door, int ticks, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.comes("door_" + door.id, DOOR_OPEN, ticks).fade(0, 6).tag(tag), at, yaw);
        Vec3 middle = at.add(0, 1.2, 0);
        if (door != Door.SILENT && door != Door.PAINTED) FoolSounds.play(eyes, middle, "door_opens", 1f, 1f);
        eyes.later(door == Door.PAINTED ? 0 : 6, () -> {
            FoolSounds.play(eyes, middle, "door_" + door.id, 1.1f, 1f);
            switch (door) {
                case WET -> eyes.cone(DROP.size(.16f), middle, ahead(yaw, 1), 50, 30, .1, .4);
                case WARM -> eyes.cone(FLAME, middle, ahead(yaw, 1), 50, 26, .06, .25);
                case GLASS -> eyes.cone(GLASS, middle, ahead(yaw, 1), 40, 12, .05, .2);
                case AJAR -> eyes.cone(GRAY_LIGHT, middle, ahead(yaw, 1), 40, 14, .03, .12);
                case RIGHT -> eyes.cone(GILT, middle, ahead(yaw, 1), 40, 14, .03, .12);
                case PAINTED -> eyes.about(DROP.color(0xFF6B3E26).endColor(0x606B3E26), middle, 1, 1.8, 14);
                default -> eyes.about(HAZE, middle, 1, 1.6, 6);
            }
        });
    }

    /** They change their places at this tick: put the other door there then. */
    public static final int DOORS_CHANGED = 10;

    /** A door sinks into the floor in fog, and another is there. */
    public static void doorsChange(Eyes eyes, Vec3 at, float yaw, Door next, int ticks, String tag) {
        eyes.at(SHELF.run("doors_change", 20), at, yaw);
        eyes.later(DOORS_CHANGED, () -> {
            eyes.clear(at, tag);
            door(eyes, at, yaw, next, ticks, tag);
        });
        FoolSounds.play(eyes, at.add(0, 1, 0), "doors_change", .9f, 1f);
    }

    /** Whoever breaks one open with force gets everything behind it at once. */
    public static void doorBreaks(Eyes eyes, Vec3 at, float yaw, String tag) {
        eyes.clear(at, tag);
        Vec3 middle = at.add(0, 1.2, 0), out = ahead(yaw, 1);
        eyes.at(SHELF.run("door_breaks", 20), at, yaw);
        eyes.cone(DROP.size(.16f), middle, out, 60, 20, .2, .6);
        eyes.cone(FLAME, middle, out, 60, 20, .15, .5);
        eyes.cone(SPLINTER, middle, out, 70, 20, .15, .5);
        FoolSounds.play(eyes, middle, "door_breaks", 2f, 1f);
    }

    /** The likeness strikes at this tick. */
    public static final int LIKENESS_STRIKES = 11;

    /** Behind the door of glass: a gray copy steps out and strikes first. */
    public static void likeness(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(SHELF.run("likeness_steps", 20).scale(size), at, yaw);
        eyes.later(LIKENESS_STRIKES, () -> eyes.burst(GLASS, at.add(ahead(yaw, 1.4)).add(0, 1.2, 0), 14, .08, .3));
        FoolSounds.play(eyes, at.add(0, 1, 0), "door_glass", .9f, 1.2f);
    }

    /** They stand outside again at this tick. */
    public static final int OUTSIDE = 34;

    /** They have not found you in two minutes: gray steps of light lead out of the room up into nothing. */
    public static void notFound(Eyes eyes, LivingEntity one) {
        eyes.at(SHELF.comes("not_found", OUTSIDE - 6, OUTSIDE + 8).fade(1, 8), one.position(), one.yBodyRot);
        FoolSounds.play(eyes, chest(one), "kingdom_ends", 1f, 1.2f);
    }
}
