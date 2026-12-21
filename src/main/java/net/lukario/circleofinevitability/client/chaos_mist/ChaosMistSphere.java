package net.lukario.circleofinevitability.client.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.uniqueness.HandGear;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistLook;
import net.minecraft.client.Minecraft;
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
 * The Chaos Mist's Mist Sphere in the hand that holds it (either hand), seen by everyone, and in your own first-person
 * view: SphereShape's glass sphere with pale white fog shifting inside, held in the fingers and floating a little up
 * and down in them. More fog the fuller its holder's Gray bar, and a brighter heart; while the Vortex is woven the fog
 * races, and it churns while its holder is mist (ChaosMistLook paints all of this onto the stack, so every player sees
 * the same sphere). At 60 Gray and more, thin wisps leak out of it; in the Vortex mist pours off it.
 *
 * Built on the shared HandGear helper (steady, so the once-a-second repaint never bobs the sphere in first person).
 * Inventory, dropped spheres and item frames use the item models (items/chaos_mist.json: an animated icon in the
 * inventory, a glass orb with crossed fog planes elsewhere).
 * Texture: textures/item/chaos_mist_model.png (tools/model_gen/chaos_mist/sphere.py).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ChaosMistSphere {

    public static final String TEXTURE = "textures/item/chaos_mist_model.png";
    /** How fast the fog moves: calm, while the holder is mist, while the Vortex is woven. */
    public static final float SWIRL_CALM = 1f, SWIRL_MIST = 2.2f, SWIRL_VORTEX = 4f;
    /** How strongly the heart glows (alpha 0..1): with an empty bar, and the extra a full bar adds; how much it pulses. */
    public static final float GLOW_EMPTY = .45f, GLOW_FULL = .5f, GLOW_PULSE = .12f;
    /** Gray from which wisps leak out of the sphere, and their chance a tick (more in the Vortex). */
    public static final int LEAK_FROM = 60;
    public static final float LEAK_CHANCE = .12f, VORTEX_LEAK_CHANCE = .6f;

    public static final HandGear GEAR = HandGear.of(ChaosMistLook::isSphere)
            .texture(TEXTURE)
            .size(SphereShape.TEXTURE_SIZE, SphereShape.TEXTURE_SIZE)
            .steady()
            .shape(new HandGear.Shape() {
                @Override
                public void build(ItemStack stack, boolean rightArm, boolean slim, boolean firstPerson, float age,
                                  QuadMesh lit, QuadMesh glow) {
                    float radius = firstPerson ? SphereShape.FIRST_PERSON_RADIUS : SphereShape.RADIUS;
                    float[] at = SphereShape.inHand(rightArm, slim, radius, age);
                    // each hand's sphere drifts on its own clock, so two spheres never move as one
                    SphereShape.sphere(lit, glow, at[0], at[1], at[2], radius, age + (rightArm ? 0 : 137), look(stack));
                }

                @Override
                public int glow(ItemStack stack, float age) {
                    return glowColour(stack, age);
                }

                @Override
                public int tint(Player holder, ItemStack stack, float age) {
                    return 0xFF000000 | ChaosMistLook.shownFog(stack);
                }
            })
            .aura(ChaosMistSphere::aura);

    private ChaosMistSphere() {}

    @SubscribeEvent
    public static void onChaosMistSphereSetup(FMLClientSetupEvent event) {
        GEAR.register();
    }

    /** How the sphere on this stack looks: its Gray, and how fast its fog moves. */
    public static SphereShape.Look look(ItemStack stack) {
        float swirl = ChaosMistLook.vortex(stack) ? SWIRL_VORTEX : ChaosMistLook.mist(stack) ? SWIRL_MIST : SWIRL_CALM;
        return new SphereShape.Look(ChaosMistLook.gray(stack) / (float) ChaosMistLook.FULL, swirl);
    }

    /** The heart's colour and strength this frame (ARGB). */
    static int glowColour(ItemStack stack, float age) {
        float gray = ChaosMistLook.gray(stack) / (float) ChaosMistLook.FULL;
        float pulse = GLOW_PULSE * Mth.sin(age * (ChaosMistLook.vortex(stack) ? .3f : .08f));
        float alpha = Mth.clamp(GLOW_EMPTY + GLOW_FULL * gray + pulse, 0, 1);
        return Math.round(alpha * 255) << 24 | ChaosMistLook.shownGlow(stack);
    }

    private static void aura(Player holder, ItemStack stack, boolean rightArm, boolean ownView) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || ownView) return;            // the hand isn't where the body is in first person
        RandomSource random = holder.getRandom();
        boolean vortex = ChaosMistLook.vortex(stack);
        float chance = vortex ? VORTEX_LEAK_CHANCE : ChaosMistLook.gray(stack) >= LEAK_FROM ? LEAK_CHANCE : 0;
        if (chance <= 0 || random.nextFloat() >= chance) return;
        Vec3 at = HandGear.handPos(holder, rightArm, 1);
        double speed = vortex ? .05 : .015;
        minecraft.level.addParticle(vortex ? ChaosMistFx.WHITE_MIST : ChaosMistFx.WISP,
                at.x + (random.nextFloat() - .5f) * .15, at.y - .12 + random.nextFloat() * .1, at.z + (random.nextFloat() - .5f) * .15,
                (random.nextFloat() - .5f) * speed, .01 + random.nextFloat() * speed * .5, (random.nextFloat() - .5f) * speed);
    }
}
