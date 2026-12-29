package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelShelf;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * What all displays of the Door Pathway share: its colours, its dust, and a few places on a body. Everything is a model, particles are only dust round it.
 */
final class DoorLook {

    static final ModelShelf SHELF = DoorModels.SHELF;

    static final int NIGHT = 0xFF12163A, STARLIGHT = 0xFFDCE6FF, BRASS = 0xFFB98F45, FROST = 0xFFBEECFF, FIRE = 0xFFFF9A3C, LIGHTNING = 0xFFCDE4FF, GAS = 0xFF8FBF4A, INK = 0xFF14142A;

    static final ParticleFx STAR = ParticleFx.of("fx/star4").color(0xFFFFFFFF).endColor(0x00DCE6FF).size(.13f).endSize(.02f).sizeRandom(.5f)
            .lifetime(16, 10).gravity(0f).friction(.9f).glow().spin(8f).randomRotation();
    static final ParticleFx DUST = ParticleFx.of("fx/glow").color(0xFFDCE6FF).endColor(0x008FA4E8).size(.07f).endSize(.02f).sizeRandom(.4f)
            .lifetime(22, 12).gravity(-.01f).friction(.92f).glow();
    static final ParticleFx GOLD = DUST.color(0xFFF4D79A).endColor(0x00B98F45);
    static final ParticleFx WORM = ParticleFx.of("fx/star_worm").color(0xFFE8EEFF).endColor(0x00B98F45).size(.1f).endSize(.06f).sizeRandom(.3f)
            .lifetime(26, 10).gravity(0f).friction(.92f).glow().spin(10f).randomRotation();
    static final ParticleFx SMOKE = ParticleFx.of("fx/smoke").color(0xB012163A).endColor(0x0012163A).size(.3f).endSize(.8f).sizeRandom(.3f)
            .lifetime(26, 12).gravity(-.01f).friction(.9f).spin(2f).randomRotation();
    static final ParticleFx SPLINTER = ParticleFx.of("fx/splinter").color(0xFFD9B27A).endColor(0x00B98F45).size(.1f).endSize(.07f).sizeRandom(.5f)
            .lifetime(20, 10).gravity(.05f).friction(.94f).spin(18f).randomRotation();
    static final ParticleFx PAGE = ParticleFx.of("fx/page").color(0xFFF3E6C4).endColor(0x00F3E6C4).size(.12f).endSize(.1f).sizeRandom(.3f)
            .lifetime(28, 10).gravity(.01f).friction(.93f).spin(9f).randomRotation();
    static final ParticleFx INK_DROP = ParticleFx.of("fx/droplet").color(INK).endColor(0x0014142A).size(.06f).endSize(.03f).sizeRandom(.4f).lifetime(16, 8).gravity(.05f).friction(.94f);
    static final ParticleFx CRACK = ParticleFx.of("fx/rift_crack").color(0xFFDCE6FF).endColor(0x008E6BFF).size(.15f).endSize(.08f).sizeRandom(.4f)
            .lifetime(14, 6).gravity(0f).friction(.85f).glow().randomRotation();
    static final ParticleFx LINK = ParticleFx.of("fx/chain_link").color(0xFFD6E2F4).endColor(0x00A9BBD6).size(.1f).endSize(.08f).sizeRandom(.3f)
            .lifetime(22, 8).gravity(.05f).friction(.93f).glow().spin(14f).randomRotation();
    static final ParticleFx FLAKE = ParticleFx.of("fx/flake").color(0xFFFFFFFF).endColor(0x00BEECFF).size(.08f).endSize(.04f).sizeRandom(.5f)
            .lifetime(22, 10).gravity(.02f).friction(.92f).glow().spin(6f).randomRotation();
    static final ParticleFx EMBER = DUST.color(0xFFFFD28A).endColor(0x00FF5A1E).gravity(-.03f);
    static final ParticleFx SPARK = ParticleFx.of("fx/spark").color(0xFFFFFFFF).endColor(0x006FA8FF).size(.09f).endSize(.02f).sizeRandom(.5f)
            .lifetime(8, 5).gravity(.02f).friction(.88f).glow().randomRotation();
    static final ParticleFx WIND = ParticleFx.of("fx/wisp").color(0x90E8EEFF).endColor(0x00DCE6FF).size(.2f).endSize(.4f).sizeRandom(.4f)
            .lifetime(14, 6).gravity(0f).friction(.95f).spin(6f).randomRotation();
    static final ParticleFx CURTAIN_SMOKE = SMOKE.color(0xC0100E22).endColor(0x00100E22);

    private DoorLook() {}

    /** Stars in the colour of an authority. */
    static ParticleFx stars(Authority authority) {
        return STAR.color(authority.argb()).endColor(authority.rgb);
    }

    /** Dust in the colour of an authority. */
    static ParticleFx dust(Authority authority) {
        return DUST.color(authority.argb()).endColor(authority.rgb);
    }

    static ModelFx.Pose pose() {
        return ModelFx.pose();
    }

    static Vec3 chest(Entity one) {
        return one.position().add(0, one.getBbHeight() * .6, 0);
    }

    static Vec3 top(Entity one) {
        return one.position().add(0, one.getBbHeight(), 0);
    }

    static Vec3 hand(LivingEntity one, Eyes eyes) {
        Vec3 hand = SpellFx.handOf(one, eyes.level());
        return hand == null ? chest(one) : hand;
    }

    /** What is built for a person (1.8 high) grows and shrinks with a body: a little more than half for a chicken, five times for a giant. */
    static float bodySize(Entity one) {
        return Math.clamp(Math.max(one.getBbHeight() / 1.8f, one.getBbWidth() / .75f), .5f, 6f);
    }

    /** The same for what lies on the ground round a body or hangs over it. */
    static float wideSize(Entity one) {
        return Math.clamp(one.getBbWidth() / .6f, .7f, 6f);
    }

    static Vec3 ahead(float yaw, double far) {
        return Vec3.directionFromRotation(0f, yaw).scale(far);
    }

    static float yaw(Vec3 from, Vec3 to) {
        return Spells.yawOf(to.subtract(from));
    }

    /** A name for models that have to be taken away again. */
    static String tag(String what) {
        return "door_" + what + "_" + UUID.randomUUID();
    }
}
