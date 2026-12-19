package net.lukario.circleofinevitability.client.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.uniqueness.HandGear;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneFrenzy;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneLook;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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

/**
 * The Wheel of Fortune's die in the hand that holds it (either hand), seen by everyone, and in your own first-person
 * view: DieShape's ivory and gold die with glowing pips, held in the fingers. It turns slowly with the face it last
 * rolled on top, and when it rolls (WheelRollPacket -> ClientWheelRolls -> ClientDieRolls) it is tossed out of the
 * hand, spins and lands back on the rolled face, its pips flashing (DieMotion). The ivory shifts toward gold with Luck and toward a dark
 * violet with Hex, the pips glow gold or violet the same way (WheelOfFortuneLook paints both onto the stack). At 100
 * Luck gold glints rise off it, at 100 Hex violet witch-motes; landing a roll throws a small burst (gold for 4 to 6,
 * violet for 1 or 2, smoke for 3).
 *
 * Built on the shared HandGear helper (steady, so the once-a-second repaint never bobs the die in first person).
 * Inventory, dropped dice and item frames use the item model (models/item/wheel_of_fortune.json).
 * Texture: textures/item/wheel_of_fortune_model.png (tools/model_gen/wheel_of_fortune/die.py).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WheelOfFortuneDie {

    public static final String TEXTURE = "textures/item/wheel_of_fortune_model.png";
    /** The die's side (pixels): in third person, and in your own first-person view (a little bigger, it is closer). */
    public static final float SIZE = 4f, FIRST_PERSON_SIZE = 4.5f;
    /** How far the die sits into the fingers: share of its side above the bottom of the hand. */
    public static final float GRIP = .2f;
    /** How far in front of the arm's centre it sits (pixels, toward -z, the front). */
    public static final float FORWARD = 1.6f;
    /** How strongly the pips glow (alpha 0..1): plain, and the extra at full Luck or Hex. A flash adds to this. */
    public static final float GLOW_PLAIN = .6f, GLOW_FULL = .35f;
    /** How far a landing flash turns the pips toward white. */
    public static final float FLASH_WHITE = .55f;
    /** Bar level from which the die gives off glints (gold, Luck) or motes (violet, Hex), and the chance a tick. */
    public static final int SPARKLE_FROM = 100;
    public static final float SPARKLE_CHANCE = .07f;
    /** Particles in the burst when a roll lands. */
    public static final int BURST = 7;

    public static final HandGear GEAR = HandGear.of(WheelOfFortuneLook::isDie)
            .texture(TEXTURE)
            .size(DieShape.TEXTURE_SIZE, DieShape.TEXTURE_SIZE)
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
                    ClientDieRolls.Roll roll = ClientDieRolls.of(holder);
                    DieMotion.Pose pose = DieMotion.pose(age, roll.face(), roll.start(), roll.seed() + (rightArm ? 0 : 5),
                            WheelOfFortuneFrenzy.spin(stack));
                    float size = firstPerson ? FIRST_PERSON_SIZE : SIZE;
                    float[] at = inHand(rightArm, slim, size, pose.lift(), pose.forward());
                    DieShape.die(lit, glow, at[0], at[1], at[2], size, pose.turn());
                }

                @Override
                public int glow(Player holder, ItemStack stack, float age) {
                    ClientDieRolls.Roll roll = ClientDieRolls.of(holder);
                    float flash = DieMotion.pose(age, roll.face(), roll.start(), roll.seed()).flash();
                    return pipColour(stack, flash);
                }

                @Override
                public int tint(Player holder, ItemStack stack, float age) {
                    return 0xFF000000 | WheelOfFortuneLook.shownBody(stack);
                }
            })
            .aura(WheelOfFortuneDie::aura);

    private WheelOfFortuneDie() {}

    @SubscribeEvent
    public static void onWheelOfFortuneDieSetup(FMLClientSetupEvent event) {
        GEAR.register();
        ClientDieRolls.listen();
    }

    /**
     * Where the die's centre sits in the arm's pixels (HandGear: y down, the hand is the bottom of the arm, front -z):
     * under the middle of the hand, a little forward, sunk GRIP of its side into the fingers; then lifted 'lift' and
     * tossed 'forward' pixels (DieMotion's roll).
     */
    public static float[] inHand(boolean rightArm, boolean slim, float size, float lift, float forward) {
        float width = slim ? 3 : 4;
        float minX = rightArm ? 1 - width : -1, maxX = minX + width;
        return new float[]{(minX + maxX) / 2, 10 + size * (.5f - GRIP) - lift, -FORWARD - forward};
    }

    /** The pips' colour and strength this frame (ARGB): the painted pip colour, brighter the stronger the bars. */
    static int pipColour(ItemStack stack, float flash) {
        float strength = Math.max(WheelOfFortuneLook.luck(stack), WheelOfFortuneLook.hex(stack)) / (float) WheelOfFortuneLook.FULL;
        float alpha = Mth.clamp(GLOW_PLAIN + GLOW_FULL * strength + flash * (1 - GLOW_PLAIN), 0, 1);
        int rgb = WheelOfFortuneLook.shownPips(stack);
        float w = FLASH_WHITE * Mth.clamp(flash, 0, 1);
        int r = Math.round((rgb >> 16 & 255) + (255 - (rgb >> 16 & 255)) * w);
        int g = Math.round((rgb >> 8 & 255) + (255 - (rgb >> 8 & 255)) * w);
        int b = Math.round((rgb & 255) + (255 - (rgb & 255)) * w);
        return Math.round(alpha * 255) << 24 | r << 16 | g << 8 | b;
    }

    private static void aura(Player holder, ItemStack stack, boolean rightArm, boolean ownView) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        boolean landed = ClientDieRolls.justLanded(holder);
        if (ownView) return;                                    // the hand isn't where the body is in first person
        RandomSource random = holder.getRandom();
        Vec3 at = HandGear.handPos(holder, rightArm, 1);
        if (WheelOfFortuneLook.luck(stack) >= SPARKLE_FROM && random.nextFloat() < SPARKLE_CHANCE)
            spark(minecraft, ParticleTypes.WAX_ON, at, random, .02);
        if (WheelOfFortuneLook.hex(stack) >= SPARKLE_FROM && random.nextFloat() < SPARKLE_CHANCE)
            spark(minecraft, ParticleTypes.WITCH, at, random, .01);
        if (!landed) return;
        int face = ClientDieRolls.of(holder).face();
        ParticleOptions burst = face >= 4 ? ParticleTypes.WAX_ON : face <= 2 ? ParticleTypes.WITCH : ParticleTypes.SMOKE;
        for (int i = 0; i < BURST; i++) spark(minecraft, burst, at, random, .05);
    }

    private static void spark(Minecraft minecraft, ParticleOptions type, Vec3 at, RandomSource random, double speed) {
        minecraft.level.addParticle(type, at.x + (random.nextFloat() - .5f) * .2, at.y - .1 + random.nextFloat() * .1,
                at.z + (random.nextFloat() - .5f) * .2, (random.nextFloat() - .5f) * speed, speed + random.nextFloat() * speed,
                (random.nextFloat() - .5f) * speed);
    }

    /** Leaving a world forgets every roll seen there. FORGE bus (the class itself listens on the MOD bus). */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Leave {
        private Leave() {}

        @SubscribeEvent
        public static void onWheelOfFortuneDieLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientDieRolls.clear();
        }
    }
}
