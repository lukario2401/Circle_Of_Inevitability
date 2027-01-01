package net.lukario.circleofinevitability.client.spirit_forge.station;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.gear.GearMesh;
import net.lukario.circleofinevitability.client.spirit_forge.ForgeMesh;
import net.lukario.circleofinevitability.client.spirit_forge.SpiritForgeLooks;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.particles.fx.LiveLooks;
import net.lukario.circleofinevitability.particles.fx.LiveMesh;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What moves and shines at the four stations: bellows, coals and flames; the hammer; tongs, chain, winch and signs; crystals, runes and the ring. They are in
 * gear/spirit_forge/&lt;station&gt;.mesh.json (tools/model_gen/spirit_forge/fire_stations.py and spirit_stations.py say how each is meant to move). What stands
 * still is the block model, and the minigame itself (melt, billet, blade, water) is drawn by the shapes beside this class.
 *
 * All measures are in pixels (16 a block, (0, 0, 0) the middle of the block's floor, y up, the front at -z), degrees and ticks. A mesh or a part that is missing is
 * not drawn and harms nothing. A station of your own: a class like these, and StationParts.set in register().
 */
public final class ForgeStationParts {
    private ForgeStationParts() {}

    private static final List<Moving> ALL = List.of(new Crucible(), new Anvil(), new Basin(), new Altar());

    /** Once, in client setup. */
    public static void register() {
        for (Moving one : ALL) StationParts.set(one.id, one);
        LiveLooks.add(new Air());
    }

    // =========================
    // The crucible
    // =========================

    private static final class Crucible extends Moving {
        /** How far the bellows stand open, and how far they close. The bag between the boards gets flat with them; the handle turns back by half, so that the grip stays level. */
        private static final float OPEN = 27, CLOSES = 24, GRIP_TURNS = 12;
        /** Coals: cold ash, the heat from which on they glow, and the least heat they have while the fire burns. */
        private static final int ASH = 0x2E2826;
        private static final float GLOWS_FROM = .15f, GLOWS = .28f, FIRE_LEAST = .38f;
        /** Flames are this much hotter than the fire, and never hotter than that. How much of their light lies on top, how long they take to come and go. */
        private static final float FLAME_OVER = .08f, FLAME_MOST = .78f, FLAME_SHINE = .35f, FLAME_COMES = 8;
        /** The flames round the pot are this high, and flicker by two waves (how much, how fast); those in the furnace by this share of it. */
        private static final float TOP = .975f, WAVE = .10f, WAVE_SPEED = .53f, RIPPLE = .075f, RIPPLE_SPEED = 1.37f, FURNACE = .35f;
        /** Embers at the mouth of the furnace, smoke behind the pot: where, and the chance of one each tick. */
        private static final float[] MOUTH = {0, 4.5f, -6.2f}, BEHIND = {0, 16, 5};
        private static final float EMBERS = .10f, EMBERS_PUMPED = .5f, SMOKES = .07f;

        private static final class Fire extends Kept {
            final Eased flames = new Eased();
        }

        Crucible() { super("spirit_crucible"); }

        @Override Kept keep() { return new Fire(); }

        @Override
        void draw(StationView view, Kept kept, Brush brush) {
            float pump = LiveMesh.clamp(view.pump);
            brush.pose.turn("bellows_top", -CLOSES * pump, 0, 0).turn("handle", GRIP_TURNS * pump, 0, 0).scale("bellows_bag", 1, tan(OPEN - CLOSES * pump) / tan(OPEN), 1);
            brush.solid("bellows_bag", "bellows_top", "handle");

            float heat = view.burning ? Math.max(FIRE_LEAST, view.heat) : view.heat;
            brush.solid(LiveMesh.mix(ASH, ForgePen.hot(0, heat), LiveMesh.smooth(GLOWS_FROM, GLOWS, heat)), ForgePen.shine(heat), "coals");

            float there = ((Fire) kept).flames.step(view.burning ? 1 : 0, kept.ticks, 1 / FLAME_COMES);
            if (there <= 0) return;
            float flicker = WAVE * LiveMesh.sin(view.time * WAVE_SPEED) + RIPPLE * LiveMesh.sin(view.time * RIPPLE_SPEED + 1);
            int colour = ForgePen.hot(0, Math.min(FLAME_MOST, heat + FLAME_OVER));
            brush.pose.scale("flames", 1, there * (1 + FURNACE * flicker), 1);
            brush.shines(colour, there, FLAME_SHINE * there, "flames");
            brush.pose = brush.mesh.pose().scale("flames_top", 1, there * (TOP + flicker), 1);         // it hangs on the others, but its foot has to stay at the pot
            brush.shines(colour, there, FLAME_SHINE * there, "flames_top");
        }

        @Override
        void air(ClientLevel level, StationView view, RandomSource random) {
            if (!view.burning) return;
            if (random.nextFloat() < EMBERS + EMBERS_PUMPED * view.pump) puff(level, view, EMBER, MOUTH, 5, .012, -.012, random);
            if (random.nextFloat() < SMOKES) puff(level, view, SMOKE, BEHIND, 3, .02, 0, random);
        }

        private static float tan(float degrees) { return (float) Math.tan(Math.toRadians(degrees)); }
    }

    // =========================
    // The anvil
    // =========================

    private static final class Anvil extends Moving {
        /** The blow, as fire_stations.py has it in swing(k, x, z, up): turned this far about (1, -1, -1), then moved by this and where the cell is, along an arc that leads round the edge of the anvil. */
        private static final float TURN = 120, AXIS = (float) (1 / Math.sqrt(3)), MOVE_X = 3.5f, MOVE_Y = 14.65f, MOVE_Z = 1.85f, ARC_Y = 5, ARC_Z = -9;
        /** The hammer never falls back to its fork faster than this (ticks), and it changes over to another cell this fast. */
        private static final float RETURNS = 7, AIMS = .35f;

        private static final class Arm extends Kept {
            final Eased x = new Eased(), z = new Eased(), up = new Eased();
            float swung;
        }

        Anvil() { super("spirit_anvil"); }

        @Override Kept keep() { return new Arm(); }

        @Override
        void draw(StationView view, Kept kept, Brush brush) {
            Arm arm = (Arm) kept;
            // the next blow may come before it is back: then it goes on from where it is
            float before = arm.swung - kept.ticks / RETURNS, k = arm.swung = LiveMesh.clamp(Math.max(view.hammer, before));
            if (k <= 0 || before <= 0) {
                arm.x.jump(view.hammerX);
                arm.z.jump(view.hammerZ);
                arm.up.jump(view.hammerUp);
            }
            float x = arm.x.to(view.hammerX, kept.ticks, AIMS), z = arm.z.to(view.hammerZ, kept.ticks, AIMS), up = arm.up.to(view.hammerUp, kept.ticks, AIMS);
            Vector3f hand = brush.mesh.pivot("hammer");
            if (hand == null) return;
            if (k > 0) {
                float arc = (float) Math.sin(Math.PI * k);
                brush.place.translate(k * (x + MOVE_X), k * (MOVE_Y + up) + ARC_Y * arc, k * (z + MOVE_Z) + ARC_Z * arc)
                        .translate(hand.x, hand.y, hand.z).rotate((float) Math.toRadians(TURN * k), AXIS, -AXIS, -AXIS).translate(-hand.x, -hand.y, -hand.z);
            }
            brush.solid("hammer");
        }
    }

    // =========================
    // The basin
    // =========================

    private static final class Basin extends Moving {
        /** Where the tongs hold the blade's end while they are up; from there to the ring the chain is hooked into; where the chain leaves the pulley (spirit_stations.py: GRIP, RING, HANG). */
        private static final float[] GRIP = {0, 26, -.3f}, RING = {0, 2.4f, 1.9f}, HANG = {0, 28.7f, 1.6f};
        /** How long the chain is made, how much of it is out while the tongs are up, and how far the winch turns for a pixel of it. */
        private static final float CHAIN = 9, CHAIN_UP = .3f, WINCH = 62;
        /** How long the tongs take down to the blade and up again. */
        private static final float REACHES = 5;
        /** The signs: how long they take to come and go, how clearly they are seen and how much light lies on them, how much of it comes and goes, and how fast. */
        private static final float SIGNS_COME = 12, SIGNS = .85f, SIGNS_SHINE = .32f, PULSE = .16f, PULSE_SPEED = .1f;
        /** Their colour by the Pathway of the Characteristic, as its temper looks on a blade (TemperAuras). Another Pathway: the colour of the spirit in the blade. */
        private static final Map<String, Integer> TEMPERS = Map.of("Red Priest", 0xFF7A3C, "Sun", 0xFFD45A, "Darkness", 0xA080FF, "Tyrant", 0x7FC4FF, "Twilight Giant", 0xFFA850, "Moon", 0xF890A4);

        private static final class Crane extends Kept {
            final Eased down = new Eased(), signs = new Eased();
            /** Where the blade was held last: from there the tongs go up again. */
            float x = GRIP[0], y = GRIP[1], z = GRIP[2], leanX, leanY;
            int colour;
        }

        Basin() { super("spirit_basin"); }

        @Override Kept keep() { return new Crane(); }

        @Override
        void draw(StationView view, Kept kept, Brush brush) {
            Crane crane = (Crane) kept;
            if (view.held) {
                crane.x = view.gripX;
                crane.y = view.gripY;
                crane.z = view.gripZ;
                crane.leanX = view.leanX;
                crane.leanY = view.leanY;
            }
            float down = LiveMesh.smooth(0, 1, crane.down.step(view.held ? 1 : 0, kept.ticks, 1 / REACHES)), leanX = crane.leanX * down, leanY = crane.leanY * down;
            float x = LiveMesh.lerp(down, GRIP[0], crane.x), y = LiveMesh.lerp(down, GRIP[1], crane.y), z = LiveMesh.lerp(down, GRIP[2], crane.z);

            // the blade's own turn: toward the smith first, then to the side. The chain goes straight to the ring wherever that is
            Vector3f way = new Vector3f(RING).rotateX(rad(-leanY)).rotateZ(rad(leanX)).add(x - HANG[0], y - HANG[1], z - HANG[2]);
            float out = Math.max(.01f, way.length());
            brush.pose.move("cradle", x - GRIP[0], y - GRIP[1], z - GRIP[2]).turn("cradle", -leanY, 0, leanX)
                    .turn("chain", (float) -Math.toDegrees(Math.asin(way.z / out)), 0, (float) Math.toDegrees(Math.atan2(way.x, -way.y))).scale("chain", 1, out / CHAIN, 1)
                    .turn("winch", WINCH * (out - CHAIN_UP), 0, 0);
            brush.solid("cradle", "chain", "winch");

            if (view.charged) crane.colour = TEMPERS.getOrDefault(view.temper, view.vein);
            float signs = crane.signs.step(view.charged ? 1 : 0, kept.ticks, 1 / SIGNS_COME), pulse = PULSE * LiveMesh.sin(view.time * PULSE_SPEED);
            brush.shines(crane.colour, signs * (SIGNS + .5f * pulse), signs * (SIGNS_SHINE + pulse), "sigils");
        }
    }

    // =========================
    // The altar
    // =========================

    private static final class Altar extends Moving {
        private static final int RUNES = 8;
        private static final String[] RUNE = new String[RUNES];
        /** Each rune comes while the work goes from this much before its turn to that much after it (1: a whole rune), its light: clear, and on top; what a flare adds to the newest. */
        private static final float RUNE_FROM = .25f, RUNE_TO = .75f, RUNE_CLEAR = .95f, RUNE_SHINE = .25f, RUNE_FLARES = .65f, RUNE_WHITE = .6f;
        /** The ring of the finished weapon: how long it takes to come and go, how fast it turns, how clear it is and how much light lies on it. */
        private static final float RING_COMES = 30, RING_TURNS = 1, RING_CLEAR = .85f, RING_SHINE = .3f;
        /** The crystals: how high and how fast they bob, how fast they turn. */
        private static final float BOBS = .4f, BOB_SPEED = .06f, CRYSTAL_TURNS = .8f;
        /** Their colour while nothing lies here and how long they take to change it; how bright they are (1: as the sheet has them) idle, with a blade, awake, in a flare; light on top awake and in a flare. */
        private static final int IDLE = 0xB58CFF;
        private static final float TAKES_COLOUR = 20, IDLE_BRIGHT = .6f, BRIGHT = .78f, AWAKE_BRIGHT = .14f, FLARE_BRIGHT = .2f, OWN = .75f, AWAKE_SHINE = .18f, FLARE_SHINE = .4f;
        /** A thread of smoke over the candles now and then: where, and the chance each tick. */
        private static final float[][] CANDLES = {{6.6f, 16.4f, 6.8f}, {4.8f, 15.4f, 7}, {-6.5f, 16.5f, 6.8f}, {-3.1f, 15.8f, 7}};
        private static final float CANDLE_SMOKES = .035f;

        static {
            for (int i = 0; i < RUNES; i++) RUNE[i] = "rune_" + i;
        }

        private static final class Rite extends Kept {
            final Eased ring = new Eased(), colour = new Eased(), runes = new Eased();
            /** How many runes are lit, and a part of the next. It stays while they fade. */
            float lit;
        }

        Altar() { super("spirit_altar"); }

        @Override Kept keep() { return new Rite(); }

        @Override
        void draw(StationView view, Kept kept, Brush brush) {
            Rite rite = (Rite) kept;
            brush.solid("cradle");

            boolean busy = view.sequence >= 0 || view.finished;
            float own = LiveMesh.smooth(0, 1, rite.colour.step(busy ? 1 : 0, kept.ticks, 1 / TAKES_COLOUR)), awake = LiveMesh.clamp(Math.max(view.awake, view.finished ? 1 : 0)), flare = LiveMesh.clamp(view.flare);
            float bob = BOBS * LiveMesh.sin(view.time * BOB_SPEED), turn = view.time * CRYSTAL_TURNS % 360;
            brush.pose.move("crystal_left", 0, bob, 0).turn("crystal_left", 0, turn, 0).move("crystal_right", 0, -bob, 0).turn("crystal_right", 0, -turn, 0);
            float bright = LiveMesh.lerp(own, IDLE_BRIGHT, BRIGHT) + AWAKE_BRIGHT * awake + FLARE_BRIGHT * flare;
            int crystal = LiveMesh.mix(IDLE, view.vein, own);
            brush.solid(ForgePen.shade(crystal, bright), LiveMesh.lerp(awake, OWN, 1), "crystal_left", "crystal_right");
            brush.glow(crystal, AWAKE_SHINE * awake + FLARE_SHINE * flare, "crystal_left", "crystal_right");

            // from the smith's left, one for each eighth of the work; the last one flares with the signs over the blade. All of them are lit once it is done
            float there = rite.runes.step(view.awake > 0 || view.finished ? 1 : 0, kept.ticks, 1 / RING_COMES * 2);
            if (view.finished) rite.lit = RUNES;
            else if (view.awake > 0) rite.lit = view.done * RUNES;
            float lit = rite.lit;
            int newest = Math.min(RUNES, Math.round(lit)) - 1;
            for (int i = 0; i < RUNES && there > 0; i++) {
                float its = there * LiveMesh.smooth(i + RUNE_FROM, i + RUNE_TO, lit), now = i == newest ? flare : 0;
                if (its > 0) brush.shines(LiveMesh.mix(view.vein, 0xFFFFFF, RUNE_WHITE * now), its * RUNE_CLEAR, its * (RUNE_SHINE + RUNE_FLARES * now), RUNE[i]);
            }

            float ring = LiveMesh.smooth(0, 1, rite.ring.step(view.finished ? 1 : 0, kept.ticks, 1 / RING_COMES));
            if (ring <= 0) return;
            brush.pose.turn("ring", 0, view.time * RING_TURNS % 360, 0);
            brush.shines(view.vein, ring * RING_CLEAR, ring * RING_SHINE, "ring");
        }

        @Override
        void air(ClientLevel level, StationView view, RandomSource random) {
            if (random.nextFloat() < CANDLE_SMOKES) puff(level, view, THREAD, CANDLES[random.nextInt(CANDLES.length)], 0, .012, 0, random);
        }
    }

    // =========================
    // What they have in common
    // =========================

    /** What is kept of one station from frame to frame. */
    private static class Kept {
        private LiveLooks.@Nullable Worn meshes;
        private @Nullable GearMesh of;
        private float last = Float.NaN;
        /** Ticks since it was drawn last; very many when that was long ago or never. */
        float ticks;
        /** The game time it was drawn last. */
        private long seen = Long.MIN_VALUE / 2;
    }

    private abstract static class Moving implements StationPart {
        private static final float LONG_AGO = 1000;

        final String id;
        /** By the view, which each station has one of for as long as the game draws it. */
        private final Map<StationView, Kept> all = new WeakHashMap<>();
        private boolean failed;

        Moving(String id) { this.id = id; }

        Kept keep() { return new Kept(); }
        abstract void draw(StationView view, Kept kept, Brush brush);
        /** Once a tick, while it is seen from near by: smoke, sparks. */
        void air(ClientLevel level, StationView view, RandomSource random) {}

        /** Should it fail, the parts of this station are not drawn any more, and the minigame goes on without them. */
        @Override
        public final void submit(StationView view, PoseStack pose, SubmitNodeCollector collector) {
            if (failed) return;
            try {
                GearMesh mesh = GearMesh.of(SpiritForgeLooks.meshFile(id));
                if (mesh == null) return;
                Kept kept = all.computeIfAbsent(view, one -> keep());
                kept.ticks = Float.isNaN(kept.last) || view.time < kept.last ? LONG_AGO : view.time - kept.last;
                kept.last = view.time;
                ClientLevel level = Minecraft.getInstance().level;
                if (level != null) kept.seen = level.getGameTime();
                if (kept.meshes == null || kept.of != mesh) {                  // new, or the resources were loaded again
                    kept.meshes = new LiveLooks.Worn(mesh.texture());
                    kept.of = mesh;
                }
                kept.meshes.begin(pose, view.light);
                draw(view, kept, new Brush(kept.meshes, mesh, view.light));
                kept.meshes.submit(collector, 1);
            } catch (RuntimeException | LinkageError e) {
                failed = true;
                CircleOfInevitability.LOGGER.error("The moving parts of {} could not be drawn and are not any more", id, e);
            }
        }
    }

    /** Draws parts of one mesh, posed as 'pose' is, in the meshes of LiveLooks: solid first, half clear after it, light last. */
    private static final class Brush {
        private static final QuadMesh LIT = GearMesh.sheet(), GLOW = GearMesh.sheet();

        final GearMesh mesh;
        GearMesh.Pose pose;
        /** From the mesh's pixels to where the camera sees them. */
        final Matrix4f place;
        private final LiveLooks.Worn to;
        private final ForgePen pen;

        Brush(LiveLooks.Worn to, GearMesh mesh, int light) {
            this.to = to;
            this.mesh = mesh;
            pose = mesh.pose();
            place = new Matrix4f(ForgeMesh.at(to.solid)).translate(8, 0, 8);
            pen = new ForgePen(to.solid, to.soft, to.glow, light, 1);
        }

        /** As they are painted, lit by the world. */
        void solid(String... parts) { solid(0xFFFFFF, 1, parts); }

        /** In this colour. own: how much light they give themselves, where their sheet has them shine at all: 0 none, 1 they are never dark. */
        void solid(int rgb, float own, String... parts) {
            build(parts);
            pen.lit(0);
            put(LIT, to.solid, 0xFF000000 | rgb);
            pen.lit(own);
            put(GLOW, to.solid, 0xFF000000 | rgb);
        }

        /** Half clear, hiding nothing. */
        void soft(int rgb, float alpha, String... parts) { all(to.soft, rgb, alpha, parts); }

        /** Light laid over whatever is there. */
        void glow(int rgb, float alpha, String... parts) { all(to.glow, rgb, alpha, parts); }

        void shines(int rgb, float clear, float shine, String... parts) {
            soft(rgb, clear, parts);
            glow(rgb, shine, parts);
        }

        private void all(LiveMesh into, int rgb, float alpha, String... parts) {
            if (alpha <= .004f) return;
            build(parts);
            put(LIT, into, ForgePen.clear(rgb, alpha));
            put(GLOW, into, ForgePen.clear(rgb, alpha));
        }

        private void build(String... parts) {
            LIT.clear();
            GLOW.clear();
            pose.only(parts).build(place, LIT, GLOW);
        }

        private static void put(QuadMesh faces, LiveMesh into, int argb) {
            faces.emit((x, y, z, u, v, nx, ny, nz) -> into.raw(x, y, z, u, v, nx, ny, nz, argb));
        }
    }

    private static float rad(float degrees) { return (float) Math.toRadians(degrees); }

    // =========================
    // What is in the air
    // =========================

    private static final ParticleFx EMBER = ParticleFx.of("fx/spark").color(0xFFFFC45A).endColor(0x00FF5A14).size(.03f).endSize(.01f).sizeRandom(.4f)
            .lifetime(12, 10).gravity(-.01f).friction(.94f).glow().randomRotation();
    private static final ParticleFx SMOKE = ParticleFx.of("fx/smoke").color(0x38605A58).endColor(0x00605A58).size(.09f).endSize(.30f).sizeRandom(.3f)
            .lifetime(34, 16).gravity(-.01f).friction(.95f).randomRotation();
    private static final ParticleFx THREAD = ParticleFx.of("fx/smoke").color(0x40B8B4B8).endColor(0x00B8B4B8).size(.018f).endSize(.05f).sizeRandom(.3f)
            .lifetime(22, 10).gravity(-.006f).friction(.95f).randomRotation();

    /** One of these at a spot of the block, somewhere within 'wide' of it, going up and to the back (+) or front (-) this fast. */
    private static void puff(ClientLevel level, StationView view, ParticleFx type, float[] at, float wide, double up, double back, RandomSource random) {
        float turn = rad(180 - view.facing.toYRot());
        Vector3f p = new Vector3f(at[0] + (random.nextFloat() - .5f) * wide, at[1], at[2]).rotateY(turn), way = new Vector3f(0, 0, (float) back).rotateY(turn);
        BlockPos block = view.at;
        level.addParticle(type, block.getX() + .5 + p.x / 16, block.getY() + p.y / 16, block.getZ() + .5 + p.z / 16,
                way.x + (random.nextFloat() - .5f) * .006, up * (.7 + .6 * random.nextFloat()), way.z + (random.nextFloat() - .5f) * .006);
    }

    /** Ticks for the smoke and the sparks of the stations that are being drawn. It draws nothing itself. */
    private static final class Air implements LiveLooks.Look {
        /** Nothing further away than this (blocks), and nothing that was not drawn for so many ticks. */
        private static final double NEAR = 24;
        private static final int SEEN = 2;

        @Override public boolean isShown() { return false; }
        @Override public void draw(LiveLooks.Frame frame) {}

        @Override
        public void tick(ClientLevel level) {
            var eyes = Minecraft.getInstance().getCameraEntity();
            if (eyes == null) return;
            for (Moving one : ALL) {
                for (Map.Entry<StationView, Kept> entry : one.all.entrySet()) {
                    StationView view = entry.getKey();
                    if (Math.abs(level.getGameTime() - entry.getValue().seen) <= SEEN && view.at.distToCenterSqr(eyes.position()) < NEAR * NEAR) one.air(level, view, level.getRandom());
                }
            }
        }
    }
}
