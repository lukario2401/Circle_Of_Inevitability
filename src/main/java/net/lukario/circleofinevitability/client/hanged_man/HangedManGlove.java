package net.lukario.circleofinevitability.client.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.uniqueness.HandGear;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManGlow;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * The Hanged Man's glove on the hand that holds it (either hand), seen by everyone, and as your own arm in first
 * person: GloveShape's leather, cuff, rope and noose, lit like the holder, with its soul eye and veins glowing in the
 * colour of the souls it holds (HangedManGlow: brighter and bluer the more it holds, a slow pulse). Soul flames drift
 * off the hand, more of them the fuller it is, and at nearly full a soul rises from it now and then.
 * Built on the shared HandGear helper. Texture: textures/item/hanged_man_model.png (tools/model_gen/hanged_man_glove).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HangedManGlove {

    public static final String TEXTURE = "textures/item/hanged_man_model.png";
    /** How strongly the eye and veins glow: empty, and the extra at 33 souls (alpha, 0..1). */
    public static final float GLOW_EMPTY = .35f, GLOW_FULL = .65f;
    /** The pulse: how deep (share of the glow) and how fast (radians a tick). */
    public static final float PULSE_DEPTH = .2f, PULSE_SPEED = .12f;
    /** Chance a tick of a soul flame off the hand: empty, and the extra at 33 souls. */
    public static final float FLAME_EMPTY = .02f, FLAME_FULL = .22f;
    /** From this share of a full glove, now and then a soul rises off the hand (chance a tick). */
    public static final float SOUL_FROM = .9f, SOUL_CHANCE = .03f;

    public static final HandGear GEAR = HandGear.of(HangedManGlow::isGlove)
            .texture(TEXTURE)
            .size(GloveShape.TEXTURE_SIZE, GloveShape.TEXTURE_SIZE)
            .shape(new HandGear.Shape() {
                @Override
                public void build(ItemStack stack, boolean rightArm, boolean slim, boolean firstPerson, float age,
                                  QuadMesh lit, QuadMesh glow) {
                    GloveShape.Arm arm = GloveShape.Arm.of(rightArm, slim);
                    GloveShape.glove(lit, arm, firstPerson, sway(age, rightArm));
                    GloveShape.glow(glow, arm, firstPerson);
                }

                @Override
                public int glow(ItemStack stack, float age) {
                    return glowColour(stack, age);
                }
            })
            .aura(HangedManGlove::aura);

    private HangedManGlove() {}

    @SubscribeEvent
    public static void onHangedManGloveSetup(FMLClientSetupEvent event) {
        GEAR.register();
    }

    /** The noose's slow swing, -1..1 (the two hands out of step). */
    static float sway(float age, boolean rightArm) {
        return Mth.sin(age * .09f + (rightArm ? 0 : 1.7f)) * .8f + Mth.sin(age * .23f) * .2f;
    }

    /** The eye and veins' colour this frame: the stack's glow colour, stronger the more souls, pulsing slowly. */
    static int glowColour(ItemStack stack, float age) {
        float level = HangedManGlow.level(stack);
        float pulse = 1 - PULSE_DEPTH * (.5f + .5f * Mth.sin(age * PULSE_SPEED));
        float alpha = Mth.clamp((GLOW_EMPTY + GLOW_FULL * level) * pulse, 0, 1);
        return Math.round(alpha * 255) << 24 | HangedManGlow.shownColour(stack) & 0xFFFFFF;
    }

    private static void aura(Player holder, ItemStack stack, boolean rightArm, boolean ownView) {
        if (ownView) return;                                  // the hand isn't where the body is in first person
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        RandomSource random = holder.getRandom();
        float level = HangedManGlow.level(stack);
        Vec3 at = HandGear.handPos(holder, rightArm, 1);
        if (random.nextFloat() < FLAME_EMPTY + FLAME_FULL * level)
            minecraft.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, at.x + (random.nextFloat() - .5f) * .15,
                    at.y - .05, at.z + (random.nextFloat() - .5f) * .15, 0, .01 + random.nextFloat() * .01, 0);
        if (level >= SOUL_FROM && random.nextFloat() < SOUL_CHANCE)
            minecraft.level.addParticle(ParticleTypes.SOUL, at.x, at.y, at.z, 0, .03, 0);
    }
}
