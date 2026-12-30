package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.particles.fx.ModelShelf;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;

/**
 * What all displays of the Darkness Pathway share: its colours and its dust. The black of deep water, the crimson of the moon, old silver for letters and bells,
 * pencil grey for what is concealed; no blue and no starlight, those belong to the Door. Everything is a model, particles are only dust round it. The places on
 * a body are in particles/fx/FxPlaces.
 */
final class DarknessLook {

    static final ModelShelf SHELF = DarknessModels.SHELF;

    static final int BLACK = 0xFF08080D, CRIMSON = 0xFFE61D37, SILVER = 0xFFC9CEDB, PENCIL = 0xFF8B8E98, PALE = 0xFFE4DCEB, DUSK = 0xFFE58A4C;

    /** Black water that is thrown up and falls. */
    static final ParticleFx DROP = ParticleFx.of("fx/droplet").color(0xF0100E18).endColor(0x90100E18).size(.09f).endSize(.05f).sizeRandom(.5f)
            .lifetime(20, 10).gravity(.06f).friction(.96f);
    /** The crimson light on it. */
    static final ParticleFx GLEAM = ParticleFx.of("fx/glow").color(CRIMSON).endColor(0x00700A18).size(.07f).endSize(.02f).sizeRandom(.5f)
            .lifetime(20, 12).gravity(-.005f).friction(.92f).glow();
    static final ParticleFx SILVER_DUST = GLEAM.color(SILVER).endColor(0x00808698);
    /** The dark itself, in rags. */
    static final ParticleFx GLOOM = ParticleFx.of("fx/smoke").color(0xC00A090F).endColor(0x000A090F).size(.32f).endSize(.8f).sizeRandom(.35f)
            .lifetime(26, 14).gravity(-.008f).friction(.9f).spin(2f).randomRotation();
    static final ParticleFx MIST = GLOOM.color(0x70706E7C).endColor(0x00706E7C);
    static final ParticleFx DUST_CLOUD = GLOOM.color(0x90625A54).endColor(0x00625A54);
    static final ParticleFx STRAND = ParticleFx.of("fx/hair").color(0xFF0C0A12).endColor(0x000C0A12).size(.16f).endSize(.12f).sizeRandom(.4f)
            .lifetime(22, 10).gravity(.01f).friction(.92f).spin(6f).randomRotation();
    /** What an eraser leaves. */
    static final ParticleFx CRUMB = ParticleFx.of("fx/sliver").color(0xFF9A9CA6).endColor(0x409A9CA6).size(.06f).endSize(.04f).sizeRandom(.5f)
            .lifetime(24, 10).gravity(.045f).friction(.95f).spin(14f).randomRotation();
    /** Pencil lead. */
    static final ParticleFx LEAD = CRUMB.color(0xFF26262C).endColor(0x4026262C);
    /** Of a soul. */
    static final ParticleFx SOUL = GLEAM.color(PALE).endColor(0x009C94AE).gravity(-.02f);
    static final ParticleFx PETAL = ParticleFx.of("fx/petal").color(0xFFD6D0DC).endColor(0x00D6D0DC).size(.1f).endSize(.08f).sizeRandom(.4f)
            .lifetime(30, 12).gravity(.014f).friction(.93f).spin(8f).randomRotation();
    static final ParticleFx RED_PETAL = PETAL.color(0xFFC01830).endColor(0x00700A18);
    static final ParticleFx FEATHER = ParticleFx.of("fx/feather_light").color(0xFFF0EAF2).endColor(0x00F0EAF2).size(.12f).endSize(.1f).sizeRandom(.4f)
            .lifetime(34, 14).gravity(.008f).friction(.92f).spin(5f).randomRotation();
    static final ParticleFx CRACK = ParticleFx.of("fx/rift_crack").color(CRIMSON).endColor(0x00500812).size(.15f).endSize(.08f).sizeRandom(.4f)
            .lifetime(14, 6).gravity(0f).friction(.85f).glow().randomRotation();
    static final ParticleFx BAD_LUCK = ParticleFx.of("fx/star5").color(0xFF17101C).endColor(0x608E3A5C).size(.12f).endSize(.06f).sizeRandom(.4f)
            .lifetime(22, 8).gravity(.03f).friction(.93f).spin(10f).randomRotation();
    static final ParticleFx SPLINTER = ParticleFx.of("fx/splinter").color(0xFFD9D4C8).endColor(0x00D9D4C8).size(.1f).endSize(.07f).sizeRandom(.5f)
            .lifetime(20, 10).gravity(.05f).friction(.94f).spin(18f).randomRotation();
    static final ParticleFx ROCK = ParticleFx.of("fx/rock").color(0xFF6A625C).endColor(0xFF4A4440).size(.14f).endSize(.1f).sizeRandom(.6f)
            .lifetime(26, 10).gravity(.07f).friction(.96f).spin(12f).randomRotation();
    static final ParticleFx EMBER = GLEAM.color(0xFFFF8A5C).endColor(0x00E61D37).gravity(-.03f);
    static final ParticleFx SPARK = ParticleFx.of("fx/spark").color(0xFFFFC6CC).endColor(0x00E61D37).size(.09f).endSize(.02f).sizeRandom(.5f)
            .lifetime(8, 5).gravity(.02f).friction(.88f).glow().randomRotation();
    static final ParticleFx DUSK_DUST = GLEAM.color(DUSK).endColor(0x00B0502C).gravity(-.012f);
    static final ParticleFx SNOW = ParticleFx.of("fx/flake").color(0xFFF4F4F8).endColor(0x00F4F4F8).size(.08f).endSize(.05f).sizeRandom(.5f)
            .lifetime(24, 10).gravity(.02f).friction(.93f).spin(6f).randomRotation();
    static final ParticleFx NOTE = ParticleFx.of("fx/note").color(SILVER).endColor(0x00C9CEDB).size(.13f).endSize(.1f).sizeRandom(.3f)
            .lifetime(26, 10).gravity(-.02f).friction(.92f);

    private DarknessLook() {}

    /** Dust in the colour of an authority. */
    static ParticleFx dust(Authority authority) {
        return GLEAM.color(authority.argb()).endColor(authority.rgb);
    }
}
