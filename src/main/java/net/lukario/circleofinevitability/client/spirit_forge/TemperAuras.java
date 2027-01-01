package net.lukario.circleofinevitability.client.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.animation.SwingPlayer;
import net.lukario.circleofinevitability.client.uniqueness.WornLook;
import net.lukario.circleofinevitability.item.spirit_forge.TemperColours;
import net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon;
import net.lukario.circleofinevitability.item.spirit_forge.Quality;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritForgeLook;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons;
import net.lukario.circleofinevitability.item.spirit_forge.WeaponType;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/**
 * What a forged weapon that is awake gives off in the main hand: faint motes in the colour of its Sequence that run along the blade, whatever its temper is
 * like (TEMPERS), and now and then a glint on a masterwork. Waking sends a light from the grip to the tip, falling asleep lets ash sink. Asleep: nothing.
 *
 * Seen on every player in sight up to RANGE, at most MOST a tick each; in your own view at most one, small, and never near the crosshair. Nothing while a
 * swing plays (that has its trail) or the arms are busy otherwise. Where the blade is: BladePlace. Client only, nothing is sent.
 *
 * A new temper is one line in TEMPERS, by the Pathway's name as in Tempers. To see them all without the game:
 *
 *   python3 tools/model_gen/spirit_forge/auras_preview.py out.png
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TemperAuras {
    private TemperAuras() {}

    /** Blocks from the eye; beyond half of it there are half as many. */
    private static final double RANGE = 32;
    /** Particles a tick and player, as others see them. */
    private static final int MOST = 3;

    // ---- the particles (white and gray pictures are coloured here)

    private static final ParticleFx EMBER = ParticleFx.of("fx/tail_devourer/ember").color(0xFFFFC878).endColor(0x50FF3A10).size(.05f).endSize(.014f).sizeRandom(.5f).lifetime(15, 13).gravity(-.05f).friction(.93f).glow();
    private static final ParticleFx LICK = ParticleFx.of("fx/tail_devourer/flame_0", "fx/tail_devourer/flame_1", "fx/tail_devourer/flame_2", "fx/tail_devourer/flame_3")
            .color(0xE8FFFFFF).endColor(0x90FF9A68).size(.08f).endSize(.045f).sizeRandom(.4f).lifetime(8, 5).gravity(-.05f).friction(.9f).spin(2.5f).glow();
    private static final ParticleFx SUN_MOTE = ParticleFx.of("fx/everlasting/mote").color(0xF0FFDC70).endColor(0x00FFA818).size(.065f).endSize(.025f).sizeRandom(.45f).lifetime(24, 14).gravity(-.004f).friction(.97f).glow();
    private static final ParticleFx SUN_RAY = ParticleFx.of("fx/white_angel/sun_mote").color(0xFFFFF0B8).endColor(0x30FFC030).size(.035f).endSize(.085f).sizeRandom(.3f).lifetime(12, 6).friction(.95f).spin(3).glow();
    private static final ParticleFx DARK_WISP = ParticleFx.of("fx/tail_devourer/wisp_0", "fx/tail_devourer/wisp_1", "fx/tail_devourer/wisp_2").color(0xF0A080FF).endColor(0x00503C90).size(.075f).endSize(.13f).sizeRandom(.45f).lifetime(28, 16).gravity(.012f).friction(.95f).spin(1.5f).randomRotation();
    private static final ParticleFx DARK_SPARK = ParticleFx.of("fx/wisp").color(0xD0532A8C).endColor(0x00180830).size(.05f).endSize(.03f).sizeRandom(.4f).lifetime(22, 10).gravity(.02f).friction(.95f).spin(5).randomRotation();
    private static final ParticleFx SPRAY = ParticleFx.of("fx/droplet").color(0xF0E4F7FF).endColor(0x7080C8F8).size(.030f).endSize(.014f).sizeRandom(.5f).lifetime(11, 6).gravity(.45f).friction(.98f).glow();
    private static final ParticleFx DUST = ParticleFx.of("fx/tail_devourer/grain_0", "fx/tail_devourer/grain_1").color(0xFFFFA850).endColor(0x80B04E1C).size(.028f).endSize(.03f).sizeRandom(.5f).lifetime(17, 9).gravity(.13f).friction(.97f).spin(6).randomRotation().glow();
    private static final ParticleFx DUSK_GLINT = ParticleFx.of("fx/chaos_primogenitor/glint").color(0xFFFFD890).endColor(0xB0FF8A30).size(.11f).endSize(.03f).sizeRandom(.3f).lifetime(9, 5).gravity(.13f).friction(.97f).glow();
    private static final ParticleFx CRESCENT = ParticleFx.of("fx/crescent").color(0xFFFFF0F2).endColor(0x30E0607C).size(.048f).endSize(.034f).sizeRandom(.4f).lifetime(28, 14).gravity(-.006f).friction(.96f).spin(4).randomRotation().glow();
    private static final ParticleFx MOON_DROP = ParticleFx.of("fx/second_law/drop").color(0xFFF890A4).endColor(0x20B02040).size(.042f).endSize(.022f).sizeRandom(.4f).lifetime(24, 12).gravity(-.015f).friction(.96f).glow();
    /** The Tyrant's lightning: three of these, end to end. In your own view one little picture of it. */
    private static final SlashFx BOLT = SlashFx.line("slash/smooth").color(0xFF7FC4FF).core(0xFFF4FBFF).width(.045f).taper(SlashFx.Taper.UNIFORM).lifetime(4).sweep(1);
    private static final ParticleFx BOLT_NEAR = ParticleFx.of("fx/thunder_god/arc_0", "fx/thunder_god/arc_1", "fx/thunder_god/arc_2").color(0xFFDCF0FF).endColor(0x6070B8FF).size(.035f).lifetime(3).randomRotation().glow();

    /** By Sequence: the motes of every awake weapon, and the light that runs up the blade as it wakes. */
    private static final List<Motes> VEIN = bySequence(sequence -> motes(ParticleFx.of("fx/everlasting/mote").color(0xC0000000 | SpiritForgeLook.heart(sequence))
            .endColor(SpiritForgeLook.vein(sequence)).size(.032f).endSize(.014f).sizeRandom(.4f).lifetime(14, 10).friction(.97f).glow(), 3.5f, .7f, .003f, .003f, .018f));
    private static final List<Motes> WAKING = bySequence(sequence -> motes(ParticleFx.of("fx/everlasting/mote").color(0xFF000000 | SpiritForgeLook.heart(sequence))
            .endColor(SpiritForgeLook.vein(sequence)).size(.10f).endSize(.02f).sizeRandom(.2f).lifetime(7, 4).friction(.9f).glow(), 0, .5f, .004f, .006f, .02f));
    private static final Motes ASH = motes(ParticleFx.of("fx/ash").color(0xD0A8A8AC).endColor(0x00505056).size(.04f).endSize(.025f).sizeRandom(.5f).lifetime(18, 12)
            .gravity(.045f).friction(.94f).spin(4).randomRotation(), 0, .9f, .008f, .002f, 0);
    private static final Motes MASTERWORK = motes(ParticleFx.of("fx/chaos_primogenitor/star").color(0xFFFFFFFF).endColor(0x80FFF0C8).size(.13f).endSize(.02f).lifetime(7).spin(6).glow(), .5f, .8f, 0, 0, 0);

    // ---- the tempers

    /** Particles of one kind: how many a second, how far from the blade's middle they start (1: at its edge and back), and their way in blocks a tick: any way, up (minus: down), toward the tip. */
    private record Motes(ParticleFx fx, ParticleFx near, float perTick, float aside, float any, float up, float along) {}
    /** arcs: lightning, so many a second. */
    private record Temper(float arcs, Motes... motes) {}

    private static final Map<String, Temper> TEMPERS = Map.ofEntries(
            //    Pathway                       arcs        looks        a second  aside   any way   up       to the tip
            Map.entry("Red Priest",     new Temper(0, motes(EMBER,       8,        1f,     .012f,    .024f,   .004f),  motes(LICK,       7,    1f,   .003f, .020f,  .006f))),
            Map.entry("Sun",            new Temper(0, motes(SUN_MOTE,    10,       .8f,    .024f,    .003f,   0),      motes(SUN_RAY,    3,    .9f,  .016f, .004f,  0))),
            Map.entry("Darkness",       new Temper(0, motes(DARK_WISP,   9,        .6f,    .006f,    -.007f,  0),      motes(DARK_SPARK, 4,    .9f,  .006f, -.011f, 0))),
            Map.entry("Tyrant",         new Temper(.9f, motes(SPRAY,     11,       1f,     .024f,    .040f,   .006f))),
            Map.entry("Twilight Giant", new Temper(0, motes(DUST,        20,       1f,     .008f,    -.004f,  0),      motes(DUSK_GLINT, 4,    1f,   .004f, -.008f, 0))),
            Map.entry("Moon",           new Temper(0, motes(CRESCENT,    5,        1f,     .009f,    .007f,   0),      motes(MOON_DROP,  5,    .9f,  .007f, .004f,  0))));

    /** The tempers without particles of their own: motes in their colour (TemperColours), made when first seen. */
    private static final Map<String, Temper> PLAIN = new java.util.concurrent.ConcurrentHashMap<>();

    private static Temper temperOf(String pathway) {
        Temper own = TEMPERS.get(pathway);
        if (own != null) return own;
        TemperColours.Look look = TemperColours.of(pathway);
        return look == null ? null : PLAIN.computeIfAbsent(pathway, name -> new Temper(0, motes(ParticleFx.of("fx/everlasting/mote")
                .color(0xF0000000 | look.colour()).endColor(look.colour()).size(.06f).endSize(.022f).sizeRandom(.45f).lifetime(22, 12).friction(.96f).glow(),
                11, .9f, .012f, look.up(), .002f)));
    }

    /** In your own view everything is this much smaller (and never larger than NEAR_MOST), slower, rarer and on the side of the cutting edge only (the blade is drawn over it), and gone after so many ticks: it is right before your eyes. */
    private static final float NEAR_SIZE = .42f, NEAR_MOST = .03f, NEAR_SPEED = .35f, NEAR_RATE = .5f, NEAR_ASIDE = 2f;
    private static final int NEAR_TICKS = 11;
    /** Nothing within this angle of the crosshair (a tangent), and nothing nearer than that (blocks). */
    private static final double CLEAR = .36, NEAREST = .42;

    /** How long waking and falling asleep take (ticks). */
    private static final int WAKES = 9, SLEEPS = 4;
    /** How much of its holder's movement a particle takes along, as others see it. */
    private static final double CARRIED = .4;

    private static Motes motes(ParticleFx fx, float aSecond, float aside, float any, float up, float along) {
        ParticleFx near = fx.size(Math.min(NEAR_MOST, fx.startSize() * NEAR_SIZE)).endSize(Math.min(NEAR_MOST, fx.finalSize() * NEAR_SIZE)).gravity(fx.gravityStrength() * NEAR_SPEED).friction(1)
                .lifetime(Math.min(NEAR_TICKS, fx.lifetimeTicks()), 2);
        return new Motes(fx, near, aSecond / 20, aside, any, up, along);
    }

    private static List<Motes> bySequence(IntFunction<Motes> look) { return IntStream.rangeClosed(0, 9).mapToObj(look).toList(); }

    // ---- who holds one

    /** A player with a forged weapon in the main hand. */
    private static final class Hand {
        ForgedWeapon weapon;
        /** Ticks that waking (+) or falling asleep (-) still takes. */
        int turning;
        /** Drawn since the last tick, and how their arms swung there. */
        boolean drawn;
        float stride, pace;

        // what it is right now, for the particles of this tick
        Player holder;
        boolean ownView, right, crouching;
        double turn, wide, driftX, driftY, driftZ, size;
        Vec3 from, look, aside, above;

        void holds(ForgedWeapon now) {
            if (now == weapon) return;
            if (weapon == null || now.awake() != weapon.awake()) {
                boolean same = weapon != null && weapon.withAwake(now.awake()).equals(now);       // the same weapon, and not another one taken in hand
                turning = !same ? 0 : now.awake() ? WAKES : -SLEEPS;
            } else if (!now.equals(weapon)) turning = 0;
            weapon = now;
        }
    }

    private static final Map<Integer, Hand> HANDS = new HashMap<>();           // by entity id
    private static final int LIMIT = 128;                                      // above this many all are forgotten; those who are there come back a tick later

    @SubscribeEvent
    public static void onTemperAurasTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.isPaused()) return;
        Entity eyes = minecraft.getCameraEntity() == null ? minecraft.player : minecraft.getCameraEntity();
        if (HANDS.size() > LIMIT) HANDS.clear();
        for (Player player : minecraft.level.players()) {
            ForgedWeapon weapon = SpiritWeapons.of(player.getMainHandItem());
            if (weapon == null) {
                if (!HANDS.isEmpty()) HANDS.remove(player.getId());
                continue;
            }
            Hand hand = HANDS.computeIfAbsent(player.getId(), id -> new Hand());
            hand.holds(weapon);
            boolean drawn = hand.drawn;
            hand.drawn = false;
            if (!weapon.awake() && hand.turning == 0) continue;
            boolean ownView = player == minecraft.player && eyes == player && minecraft.options.getCameraType().isFirstPerson();
            double far = ownView ? 0 : player.distanceToSqr(eyes);
            if (far > RANGE * RANGE || !(ownView || drawn && !WornLook.hidesHeld(player.getId()))) {
                hand.turning = 0;                                              // nobody saw it
                continue;
            }
            if (busy(player, ownView)) continue;                               // waking waits for the arm
            place(hand, player, ownView, minecraft);
            giveOff(hand, weapon, minecraft.level.getRandom(), ownView ? NEAR_RATE : far > RANGE * RANGE / 4 ? .5f : 1);
        }
    }

    /** The weapon isn't where a resting arm holds it. */
    private static boolean busy(Player player, boolean ownView) {
        return player.isSpectator() || player.isInvisible() || player.swinging || player.isUsingItem() || player.isSleeping() || player.isFallFlying() || player.isSwimming()
                || SwingPlayer.handEmpty(player) || SwingPlayer.poseFor(player, 1) != null
                || ownView && player.getAttackStrengthScale(.5f) < .95f;       // after a blow the game lowers it for a moment
    }

    private static void giveOff(Hand hand, ForgedWeapon weapon, RandomSource random, float much) {
        int left = hand.ownView ? 1 : MOST;
        if (hand.turning != 0) left = turns(hand, weapon, random, left);
        if (!weapon.awake()) return;
        Temper temper = weapon.temper().isPresent() ? temperOf(weapon.temper().get().pathway()) : null;
        if (temper != null) {
            if (left == MOST || hand.ownView && left > 0) {
                if (random.nextFloat() < temper.arcs / 20 * much) left = arc(hand, random);
            }
            for (Motes motes : temper.motes)
                if (left > 0 && random.nextFloat() < motes.perTick * much) left -= give(hand, motes, random.nextFloat(), random);
        }
        Motes vein = VEIN.get(Mth.clamp(weapon.sequence(), 0, 9));
        if (left > 0 && random.nextFloat() < vein.perTick * much) left -= give(hand, vein, random.nextFloat(), random);
        if (left > 0 && weapon.quality() == Quality.MASTERWORK && random.nextFloat() < MASTERWORK.perTick * much) give(hand, MASTERWORK, .15f + .8f * random.nextFloat(), random);
    }

    /** A tick of waking (a light from the grip to the tip) or falling asleep (ash). How many particles may still come. */
    private static int turns(Hand hand, ForgedWeapon weapon, RandomSource random, int left) {
        boolean wakes = hand.turning > 0;
        int count = Math.min(left, wakes && !hand.ownView ? 2 : left);
        for (int i = 0; i < count; i++) {
            float way = (WAKES - hand.turning + (i + random.nextFloat()) / count) / WAKES;
            give(hand, wakes ? WAKING.get(Mth.clamp(weapon.sequence(), 0, 9)) : ASH, wakes ? way * 1.6f - .6f : random.nextFloat(), random);
        }
        hand.turning += wakes ? -1 : 1;
        return left - count;
    }

    /** Lightning from one place on the blade to another, over its side. How many particles may still come. */
    private static int arc(Hand hand, RandomSource random) {
        float a = random.nextFloat() * .65f, b = a + .22f + random.nextFloat() * .13f;
        if (hand.ownView) {
            Vec3 at = at(hand, (a + b) / 2, 0);
            if (at != null) ParticleShapes.spawn(hand.holder.level(), BOLT_NEAR, at, new Vec3(hand.driftX, hand.driftY, hand.driftZ));
            return 0;
        }
        int side = random.nextBoolean() ? 1 : -1;
        Vec3 from = at(hand, a, side), one = near(at(hand, a + (b - a) * .42, side * 2.3), .03, random), two = near(at(hand, a + (b - a) * .58, side * .5), .03, random), to = at(hand, b, side * 1.5);
        ParticleShapes.slashBetween(hand.holder.level(), BOLT, from, one);
        ParticleShapes.slashBetween(hand.holder.level(), BOLT, one, two);
        ParticleShapes.slashBetween(hand.holder.level(), BOLT, two, to);
        return 0;
    }

    private static Vec3 near(Vec3 at, double far, RandomSource random) {
        return at.add((random.nextFloat() - .5) * 2 * far, (random.nextFloat() - .5) * 2 * far, (random.nextFloat() - .5) * 2 * far);
    }

    /** One particle at that share of the blade (BladePlace). 1, or 0 when it would be in the way. */
    private static int give(Hand hand, Motes motes, float share, RandomSource random) {
        double aside = motes.aside * (hand.ownView ? -NEAR_ASIDE * (.7 + .3 * random.nextFloat()) : (random.nextBoolean() ? 1 : -1) * (.5 + .5 * random.nextFloat()));
        Vec3 at = at(hand, share, aside);
        if (at == null) return 0;
        double speed = hand.ownView ? NEAR_SPEED : 1, any = motes.any * 2 * speed;
        double x = (random.nextFloat() - .5) * any, y = (random.nextFloat() - .5) * any + motes.up * speed * (.6 + .8 * random.nextFloat()), z = (random.nextFloat() - .5) * any;
        if (motes.along != 0) {
            Vec3 on = at(hand, share > .9f ? share - .1f : share + .1f, aside);
            if (on != null) {
                Vec3 way = on.subtract(at);
                double k = (share > .9f ? -1 : 1) * motes.along * speed / Math.max(1e-4, way.length());
                x += way.x * k;
                y += way.y * k;
                z += way.z * k;
            }
        }
        hand.holder.level().addParticle(hand.ownView ? motes.near : motes.fx, at.x, at.y, at.z, x + hand.driftX, y + hand.driftY, z + hand.driftZ);
        return 1;
    }

    // ---- where it is

    private static void place(Hand hand, Player player, boolean ownView, Minecraft minecraft) {
        hand.holder = player;
        hand.ownView = ownView;
        hand.right = player.getMainArm() == HumanoidArm.RIGHT;
        double carried = ownView ? 1 : CARRIED;                                // what is before your eyes goes along with them
        hand.driftX = (player.getX() - player.xo) * carried;
        hand.driftY = (player.getY() - player.yo) * carried;
        hand.driftZ = (player.getZ() - player.zo) * carried;
        if (ownView) {
            hand.look = player.getViewVector(1);
            float yaw = player.getViewYRot(1) * Mth.DEG_TO_RAD;
            hand.aside = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
            hand.above = hand.aside.cross(hand.look);
            hand.from = player.getEyePosition(1);
            // the hand is always drawn with a view 70 degrees high, the world with the player's own (RevolverClient.muzzle)
            hand.wide = Math.tan(Math.toRadians(minecraft.options.fov().get() / 2.0)) / Math.tan(Math.toRadians(35));
            return;
        }
        hand.from = player.position();
        hand.crouching = player.isCrouching();
        hand.size = player.getScale();
        // as HumanoidModel: half of the walking swing is left to an arm that holds something, the same of sitting, and breathing
        float side = hand.right ? 1 : -1;
        hand.turn = -side * .5f * Mth.cos(hand.stride * .6662f) * Math.min(1, hand.pace) - (player.isPassenger() ? Mth.PI / 10 : 0) + side * .05f * Mth.sin(player.tickCount * .067f);
    }

    /** In the world; null in your own view where it would be in the way. */
    private static Vec3 at(Hand hand, double share, double aside) {
        WeaponType type = hand.weapon.type();
        if (!hand.ownView) {
            Vec3 on = BladePlace.inHand(type, share, aside, hand.right, hand.holder.yBodyRot, hand.crouching, hand.turn);
            return hand.size == 1 ? hand.from.add(on) : hand.from.add(on.scale(hand.size));
        }
        Vec3 seen = BladePlace.inView(type, share, aside, hand.right);
        if (seen.z < NEAREST || Math.hypot(seen.x, seen.y) < CLEAR * seen.z) return null;
        return hand.from.add(hand.look.scale(seen.z)).add(hand.aside.scale(seen.x * hand.wide)).add(hand.above.scale(seen.y * hand.wide));
    }

    /** How the arms swing, and that this player is drawn at all: last, so nobody who is hidden (the event was cancelled) is given away. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onTemperAurasRender(RenderLivingEvent.Pre<?, ?, ?> event) {
        if (HANDS.isEmpty() || !(event.getState() instanceof AvatarRenderState state)) return;
        Hand hand = HANDS.get(state.id);
        if (hand == null) return;
        hand.drawn = true;
        hand.stride = state.walkAnimationPos;
        hand.pace = state.walkAnimationSpeed;
    }

    @SubscribeEvent
    public static void onTemperAurasLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) { HANDS.clear(); }
}
