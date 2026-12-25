package net.lukario.circleofinevitability.client.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.uniqueness.HandGear;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.HourglassLook;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * The Last Hourglass in the hand that holds it (either hand), seen by everyone, and in your own first-person view:
 * HourglassShape's cracked glass, corroded bronze frame and grey, living sand, held by the middle and standing upright.
 * Sealed, the glass is whole and the sand barely moves. Unsealed, the glass bursts into shards that ribbons of sand hold
 * in the air, and the sand above sinks from Hour to Hour until at Midnight none is left and the heap below burns in its
 * cracks. While Ragnarok runs the sand races and ash rises off it. HourglassLook paints the states onto the stack, so
 * every player sees the same hourglass; HourglassMotion eases from one to the next, for each holder and hand.
 *
 * Built on the shared HandGear helper (steady, so a repaint never bobs the hourglass in first person). A little sand
 * falls off it as particles, more once it is broken, and ash and sparks rise while the end runs. Inventory, dropped
 * hourglasses and item frames use the item models (items/last_hourglass.json).
 * Texture: textures/item/last_hourglass_model.png (tools/model_gen/last_hourglass/hourglass.py).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LastHourglassGear {

    public static final String TEXTURE = "textures/item/last_hourglass_model.png";
    /** How strongly what glows in it shines (alpha 0..1: cracks, sheen, glints, embers), and how much that breathes. */
    public static final float GLOW = .86f, GLOW_BREATH = .08f, GLOW_SPEED = .05f;
    /** The left hand's hourglass runs on a clock this far ahead (ticks), so that two never move as one. */
    private static final float LEFT_AHEAD = 137;

    /** Grains that trickle off it, ash that rises off it at the end, and the sparks in that ash. */
    public static final ParticleFx GRAIN = ParticleFx.of("fx/second_law/dust", "fx/second_law/flake")
            .color(0xE0A8A59C).endColor(0x006A6862)
            .size(.022f).sizeRandom(.5f).lifetime(18, 12).gravity(.35f).friction(.96f).randomRotation();
    public static final ParticleFx ASH = ParticleFx.of("fx/ash").color(0xD08C8A84).endColor(0x004A4843)
            .size(.035f).sizeRandom(.5f).lifetime(30, 20).gravity(-.03f).friction(.95f).spin(4).randomRotation();
    public static final ParticleFx SPARK = ParticleFx.of("fx/spark").color(0xFFE8894A).endColor(0x00C8552B)
            .size(.03f).endSize(.008f).sizeRandom(.4f).lifetime(24, 14).gravity(-.04f).friction(.95f).glow();
    /** The chance of a grain each tick: whole glass, broken glass; and of ash and of a spark while the end runs. */
    public static final float GRAIN_WHOLE = .06f, GRAIN_BROKEN = .4f, ASH_CHANCE = .7f, SPARK_CHANCE = .25f;
    /** How far in front of the hand its middle is, and how tall the air is that grains fall from (blocks). */
    private static final double FORWARD = .27, TALL = .5;

    /** How each holder's hourglass is moving, by entity id and arm. */
    private static final Map<Integer, HourglassMotion> MOTIONS = new HashMap<>();
    /** Above this many, all of them are forgotten: each starts again from what its stack shows. */
    private static final int LIMIT = 256;

    public static final HandGear GEAR = HandGear.of(HourglassLook::isHourglass)
            .texture(TEXTURE)
            .size(HourglassShape.TEXTURE_WIDTH, HourglassShape.TEXTURE_HEIGHT)
            .steady()
            .shape(new HandGear.Shape() {
                @Override
                public void build(ItemStack stack, boolean rightArm, boolean slim, boolean firstPerson, float age,
                                  QuadMesh lit, QuadMesh glow) {
                    build(null, stack, rightArm, slim, firstPerson, age, lit, glow);
                }

                @Override
                public void build(Player holder, ItemStack stack, boolean rightArm, boolean slim, boolean firstPerson,
                                  float age, QuadMesh lit, QuadMesh glow) {
                    HourglassShape.Look look = look(holder, stack, rightArm, age);
                    float clock = age + (rightArm ? 0 : LEFT_AHEAD);
                    HourglassShape.hourglass(lit, glow, HourglassShape.inHand(rightArm, slim, firstPerson, clock), clock, look);
                }

                @Override
                public int glow(ItemStack stack, float age) {
                    return glowColour(age);
                }
            })
            .aura(LastHourglassGear::aura);

    private LastHourglassGear() {}

    @SubscribeEvent
    public static void onLastHourglassGearSetup(FMLClientSetupEvent event) {
        GEAR.register();
    }

    /** What the hourglass on this stack is easing toward. */
    public static HourglassMotion.Target target(ItemStack stack) {
        return HourglassMotion.target(HourglassLook.hour(stack), HourglassLook.unsealed(stack), HourglassLook.running(stack),
                HourglassLook.sealing(stack));
    }

    /** How it looks this frame in this arm of 'holder' (nobody: settled, without easing). */
    private static HourglassShape.Look look(Player holder, ItemStack stack, boolean rightArm, float age) {
        HourglassMotion.Target target = target(stack);
        if (holder == null) return HourglassMotion.settled(target, age);
        if (MOTIONS.size() > LIMIT) MOTIONS.clear();
        return MOTIONS.computeIfAbsent(holder.getId() * 2 + (rightArm ? 0 : 1), key -> new HourglassMotion()).step(age, target);
    }

    /** The glow's strength this frame (ARGB; its colours are in the texture). */
    static int glowColour(float age) {
        return Math.round(Mth.clamp(GLOW + GLOW_BREATH * Mth.sin(age * GLOW_SPEED), 0, 1) * 255) << 24 | 0xFFFFFF;
    }

    private static void aura(Player holder, ItemStack stack, boolean rightArm, boolean ownView) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || ownView) return;         // the hand isn't where the body is in first person
        RandomSource random = holder.getRandom();
        boolean broken = HourglassLook.unsealed(stack), running = HourglassLook.running(stack);
        Vec3 hand = HandGear.handPos(holder, rightArm, 1);
        double yaw = Math.toRadians(holder.yBodyRot), x = hand.x - Math.sin(yaw) * FORWARD, z = hand.z + Math.cos(yaw) * FORWARD;
        double wide = broken ? .42 : .3;
        if (random.nextFloat() < (broken ? GRAIN_BROKEN : GRAIN_WHOLE))
            add(minecraft, GRAIN, x, hand.y - .1 + random.nextFloat() * TALL * (broken ? 1 : .3), z, wide, 0, random);
        if (!running) return;
        if (random.nextFloat() < ASH_CHANCE) add(minecraft, ASH, x, hand.y + random.nextFloat() * TALL * .5, z, wide, .02, random);
        if (random.nextFloat() < SPARK_CHANCE) add(minecraft, SPARK, x, hand.y - .15, z, wide * .7, .03, random);
    }

    private static void add(Minecraft minecraft, ParticleFx type, double x, double y, double z, double wide, double up,
                            RandomSource random) {
        minecraft.level.addParticle(type, x + (random.nextFloat() - .5f) * wide, y, z + (random.nextFloat() - .5f) * wide,
                (random.nextFloat() - .5f) * .01, up, (random.nextFloat() - .5f) * .01);
    }

    /** Leaving a world forgets how every hourglass there was moving. FORGE bus (the class itself listens on the MOD bus). */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Leave {
        private Leave() {}

        @SubscribeEvent
        public static void onLastHourglassLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            MOTIONS.clear();
        }
    }
}
