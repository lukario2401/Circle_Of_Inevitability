package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.uniqueness.HandGear;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleLook;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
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
 * The Fate Spindle in the hand that holds it (either hand), seen by everyone, and in your own first-person view:
 * SpindleShape's drop spindle, held by the grip under its eye. Sealed, the eye is sewn shut and the thread wound tight. Unsealed, the
 * stitches tear, the eye opens and looks about, and the threads float round it as if under water; who of the three women
 * leads shows on them (drops of water, a small cloth, a black thread and a blade). While a fate is played on it the threads are
 * strings. FateSpindleLook paints the states onto the stack, so every player sees the same spindle; SpindleMotion eases
 * from one to the next, for each holder and hand.
 *
 * The eye notices things: in someone else's hand it leans toward you when you stand before it, in your own it glances where you
 * turn. Far off it is drawn with half the points and without its small things.
 *
 * Built on the shared HandGear helper (steady, so a repaint never bobs the spindle in first person). A few glints and bits of
 * thread drift off it as particles. Inventory, dropped spindles and item frames use the item models (items/fate_spindle.json).
 * Texture: textures/item/fate_spindle_model.png (tools/model_gen/fate_spindle/spindle.py).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FateSpindleGear {

    public static final String TEXTURE = "textures/item/fate_spindle_model.png";
    /** How strongly what shines on it shines (alpha 0..1: the iris, loose threads, glints), and how much that breathes. */
    public static final float GLOW = .92f, GLOW_BREATH = .05f, GLOW_SPEED = .045f;
    /** Nearer than this it is drawn with everything on it (blocks). */
    private static final double FINE = 20;
    /** Nearer than this, and before it, the eye leans toward who watches it (blocks); and how far to the side still counts (1: 45 degrees). */
    private static final double NOTICES = 14, NOTICES_ASIDE = 1.6;
    /** How fast its holder must turn for the eye to look all the way there (degrees a tick). */
    private static final float TURNS = 14;
    /** The left hand's spindle runs on a clock this far ahead (ticks), so that two never move as one. */
    private static final float LEFT_AHEAD = 171;

    /** A glint of moonlight, a bit of thread, a drop, and a note while it is played. */
    public static final ParticleFx GLINT = ParticleFx.of("fx/sparkle").color(0xF0F6FAFF).endColor(0x008FB4D8)
            .size(.035f).endSize(.012f).sizeRandom(.4f).lifetime(26, 14).gravity(-.004f).friction(.94f).glow();
    public static final ParticleFx SNIPPET = ParticleFx.of("fx/sliver").color(0xE0E6EEF8).endColor(0x00D8E2EE)
            .size(.045f).endSize(.03f).sizeRandom(.4f).lifetime(40, 20).gravity(.006f).friction(.94f).spin(3).randomRotation().glow();
    public static final ParticleFx DROP = ParticleFx.of("fx/droplet").color(0xF0CFE2F4).endColor(0x408FB4D8)
            .size(.03f).endSize(.018f).sizeRandom(.3f).lifetime(18, 8).gravity(.35f).friction(.98f).glow();
    public static final ParticleFx NOTE = ParticleFx.of("fx/note").color(0xE0E6EEF8).endColor(0x008FB4D8)
            .size(.05f).endSize(.035f).sizeRandom(.3f).lifetime(28, 12).gravity(-.012f).friction(.93f).glow();
    /** The chance of a glint each tick (sealed, unsealed); of a bit of thread; of a drop while the Gatherer leads; of a note while it is played. */
    public static final float GLINT_SEALED = .02f, GLINT_FREE = .10f, SNIPPET_CHANCE = .035f, DROP_CHANCE = .16f, NOTE_CHANCE = .10f;
    /** How far before the hand its shaft is, and how far under the hand the cop is (blocks). */
    private static final double FORWARD = .16, BELOW = .24;

    /** How each holder's spindle is moving, by entity id and arm. */
    private static final Map<Integer, SpindleMotion> MOTIONS = new HashMap<>();
    /** Above this many, all of them are forgotten: each starts again from what its stack shows. */
    private static final int LIMIT = 256;

    public static final HandGear GEAR = HandGear.of(FateSpindleLook::isSpindle)
            .texture(TEXTURE)
            .size(SpindleShape.TEXTURE_WIDTH, SpindleShape.TEXTURE_HEIGHT)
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
                    float clock = age + (rightArm ? 0 : LEFT_AHEAD);
                    SpindleShape.Look look = look(holder, stack, rightArm, firstPerson, clock);
                    SpindleShape.spindle(lit, glow, SpindleShape.inHand(rightArm, slim, firstPerson, clock), clock, look,
                            firstPerson || near(holder), firstPerson);
                }

                @Override
                public int glow(ItemStack stack, float age) {
                    return glowColour(age);
                }
            })
            .aura(FateSpindleGear::aura);

    private FateSpindleGear() {}

    @SubscribeEvent
    public static void onFateSpindleGearSetup(FMLClientSetupEvent event) {
        GEAR.register();
    }

    /** What the spindle on this stack is easing toward. */
    public static SpindleMotion.Target target(ItemStack stack) {
        return SpindleMotion.target(FateSpindleLook.unsealed(stack), FateSpindleLook.leads(stack), FateSpindleLook.sealing(stack),
                FateSpindleLook.playing(stack));
    }

    /** How it looks this frame in this arm of 'holder' (nobody: settled, without easing). */
    private static SpindleShape.Look look(Player holder, ItemStack stack, boolean rightArm, boolean firstPerson, float age) {
        SpindleMotion.Target target = target(stack);
        if (holder == null) return SpindleMotion.settled(target, age);
        if (MOTIONS.size() > LIMIT) MOTIONS.clear();
        SpindleMotion motion = MOTIONS.computeIfAbsent(holder.getId() * 2 + (rightArm ? 0 : 1), key -> new SpindleMotion());
        if (firstPerson) {
            // toward -x is toward the outer side: for the right hand, the way you go when you turn right
            float turn = Mth.clamp(Mth.wrapDegrees(holder.getYRot() - holder.yRotO) / TURNS, -1, 1);
            return motion.step(age, target, rightArm ? -turn : turn, Mth.clamp((holder.getXRot() - holder.xRotO) / TURNS, -1, 1));
        }
        Entity watcher = Minecraft.getInstance().getCameraEntity();
        if (watcher == null || watcher == holder) return motion.step(age, target);
        Vec3 to = watcher.getEyePosition().subtract(holder.getEyePosition());
        double yaw = Math.toRadians(holder.yBodyRot), before = -Math.sin(yaw) * to.x + Math.cos(yaw) * to.z, aside = -Math.cos(yaw) * to.x - Math.sin(yaw) * to.z;
        if (before < .5 || before > NOTICES || Math.abs(aside) > before * NOTICES_ASIDE) return motion.step(age, target);
        float side = (float) Mth.clamp(aside / before, -1, 1), up = (float) Mth.clamp((to.y + .55) / before, -1, 1);   // it is held half a block lower
        return motion.step(age, target, rightArm ? -side : side, -up);
    }

    private static boolean near(Player holder) {
        Entity watcher = Minecraft.getInstance().getCameraEntity();
        return holder == null || watcher == null || holder.distanceToSqr(watcher) < FINE * FINE;
    }

    /** The glow's strength this frame (ARGB; its colours are in the texture). */
    static int glowColour(float age) {
        return Math.round(Mth.clamp(GLOW + GLOW_BREATH * Mth.sin(age * GLOW_SPEED), 0, 1) * 255) << 24 | 0xFFFFFF;
    }

    private static void aura(Player holder, ItemStack stack, boolean rightArm, boolean ownView) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || ownView) return;         // the hand isn't where the body is in first person
        RandomSource random = holder.getRandom();
        boolean open = FateSpindleLook.unsealed(stack);
        Vec3 hand = HandGear.handPos(holder, rightArm, 1);
        double yaw = Math.toRadians(holder.yBodyRot), x = hand.x - Math.sin(yaw) * FORWARD, z = hand.z + Math.cos(yaw) * FORWARD, y = hand.y - BELOW;
        double wide = open ? .55 : .24;
        if (random.nextFloat() < (open ? GLINT_FREE : GLINT_SEALED)) add(minecraft, GLINT, x, y + (random.nextFloat() - .3f) * .5, z, wide, .006, random);
        if (FateSpindleLook.playing(stack) && random.nextFloat() < NOTE_CHANCE) add(minecraft, NOTE, x, y + .2, z, .5, .02, random);
        if (!open) return;
        if (random.nextFloat() < SNIPPET_CHANCE) add(minecraft, SNIPPET, x, y + random.nextFloat() * .3, z, wide, .008, random);
        if (FateSpindleLook.leads(stack) == FateSpindleLook.GATHERER && random.nextFloat() < DROP_CHANCE)
            add(minecraft, DROP, x, y + (random.nextFloat() - .5f) * .3, z, wide, 0, random);
    }

    private static void add(Minecraft minecraft, ParticleFx type, double x, double y, double z, double wide, double up,
                            RandomSource random) {
        minecraft.level.addParticle(type, x + (random.nextFloat() - .5f) * wide, y, z + (random.nextFloat() - .5f) * wide,
                (random.nextFloat() - .5f) * .012, up, (random.nextFloat() - .5f) * .012);
    }

    /** Leaving a world forgets how every spindle there was moving. FORGE bus (the class itself listens on the MOD bus). */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Leave {
        private Leave() {}

        @SubscribeEvent
        public static void onFateSpindleLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            MOTIONS.clear();
        }
    }
}
