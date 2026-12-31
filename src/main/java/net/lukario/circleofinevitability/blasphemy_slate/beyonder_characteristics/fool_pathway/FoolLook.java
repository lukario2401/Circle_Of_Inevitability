package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.ModelShelf;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;

/**
 * What all displays of the Fool Pathway share: its colours and its dust. The gray of the fog, black, an old yellow, paper, and a little of a clown's red; no
 * starlight and no crimson moon, those belong to others. Everything is a model, particles are only dust round it. The places on a body are in particles/fx/FxPlaces.
 */
final class FoolLook {

    static final ModelShelf SHELF = FoolModels.SHELF;

    static final int FOG = 0xFFB9BCC4, BLACK = 0xFF15131A, OLD_YELLOW = 0xFFC9A227, PAPER = 0xFFEFE6D2, RED = 0xFFB3272D, CLEAR = 0xFFF4EFE0;

    /** The gray fog, in rags. */
    static final ParticleFx HAZE = ParticleFx.of("fx/smoke").color(0x80B9BCC4).endColor(0x00B9BCC4).size(.3f).endSize(.8f).sizeRandom(.35f)
            .lifetime(28, 14).gravity(-.006f).friction(.9f).spin(2f).randomRotation();
    /** Black velvet, what a thread leaves, the dark behind a door. */
    static final ParticleFx GLOOM = HAZE.color(0xB015131A).endColor(0x0015131A);
    static final ParticleFx DUST_CLOUD = HAZE.color(0x90766C60).endColor(0x00766C60);
    static final ParticleFx STEAM = HAZE.color(0x90F0F0F4).endColor(0x00F0F0F4).gravity(-.015f);
    /** Old gold: fate, a Lie, a Permission. */
    static final ParticleFx GILT = ParticleFx.of("fx/glow").color(OLD_YELLOW).endColor(0x00705818).size(.07f).endSize(.02f).sizeRandom(.5f)
            .lifetime(20, 12).gravity(-.005f).friction(.92f).glow();
    static final ParticleFx GLEAM = GILT.color(CLEAR).endColor(0x00B9BCC4);
    static final ParticleFx GRAY_LIGHT = GILT.color(0xFFDADDE6).endColor(0x00787C88);
    static final ParticleFx RED_LIGHT = GILT.color(0xFFE0403C).endColor(0x00500C10);
    static final ParticleFx EMBER = GILT.color(0xFFFFB04A).endColor(0x00C03010).gravity(-.03f);
    static final ParticleFx SPARK = ParticleFx.of("fx/spark").color(0xFFFFE7A6).endColor(0x00C9A227).size(.09f).endSize(.02f).sizeRandom(.5f)
            .lifetime(8, 5).gravity(.02f).friction(.88f).glow().randomRotation();
    /** Torn paper. */
    static final ParticleFx SCRAP = ParticleFx.of("fx/paper").color(PAPER).endColor(0x00EFE6D2).size(.1f).endSize(.08f).sizeRandom(.5f)
            .lifetime(30, 14).gravity(.03f).friction(.93f).spin(12f).randomRotation();
    /** Confetti, one colour of it: see confetti(...). */
    private static final ParticleFx[] CONFETTI = {SCRAP.color(0xFFC9343A).endColor(0x00C9343A), SCRAP.color(0xFFE2B93B).endColor(0x00E2B93B), SCRAP.color(0xFF4FA0B9).endColor(0x004FA0B9),
            SCRAP.color(0xFF7FA35A).endColor(0x007FA35A), SCRAP};
    static final ParticleFx DROP = ParticleFx.of("fx/droplet").color(0xE0B9C6D0).endColor(0x60B9C6D0).size(.09f).endSize(.05f).sizeRandom(.5f)
            .lifetime(20, 10).gravity(.06f).friction(.96f);
    static final ParticleFx BLOOD = DROP.color(0xF0901C22).endColor(0x60901C22);
    /** Wax, and skin that runs. */
    static final ParticleFx WAX = DROP.color(0xFFE3BFA0).endColor(0x80E3BFA0).gravity(.04f);
    static final ParticleFx CHALK = HAZE.color(0x90F2F0EA).endColor(0x00F2F0EA).size(.18f).endSize(.4f);
    static final ParticleFx FLAME = ParticleFx.of("fx/glow").color(0xFFFFA63C).endColor(0x00B02408).size(.16f).endSize(.04f).sizeRandom(.5f)
            .lifetime(14, 8).gravity(-.05f).friction(.9f).glow();
    static final ParticleFx THREAD_BIT = ParticleFx.of("fx/hair").color(0xFF1C1822).endColor(0x001C1822).size(.14f).endSize(.1f).sizeRandom(.4f)
            .lifetime(22, 10).gravity(.012f).friction(.92f).spin(6f).randomRotation();
    static final ParticleFx TWINE = ParticleFx.of("fx/stitch").color(0xFFC08A5A).endColor(0x00C08A5A).size(.1f).endSize(.07f).sizeRandom(.4f)
            .lifetime(20, 10).gravity(.03f).friction(.93f).spin(9f).randomRotation();
    static final ParticleFx SPLINTER = ParticleFx.of("fx/splinter").color(0xFF6E5236).endColor(0x006E5236).size(.1f).endSize(.07f).sizeRandom(.5f)
            .lifetime(20, 10).gravity(.05f).friction(.94f).spin(18f).randomRotation();
    static final ParticleFx GLASS = SPLINTER.color(0xD0DCE8EC).endColor(0x00DCE8EC);
    static final ParticleFx ROCK = ParticleFx.of("fx/rock").color(0xFF77706A).endColor(0xFF4F4A46).size(.14f).endSize(.1f).sizeRandom(.6f)
            .lifetime(26, 10).gravity(.07f).friction(.96f).spin(12f).randomRotation();
    static final ParticleFx FROST = ParticleFx.of("fx/flake").color(0xFFF0F6FA).endColor(0x00F0F6FA).size(.08f).endSize(.05f).sizeRandom(.5f)
            .lifetime(24, 10).gravity(.02f).friction(.93f).spin(6f).randomRotation();
    static final ParticleFx COIN = ParticleFx.of("fx/coin").color(0xFFE2B93B).endColor(0x00C9A227).size(.1f).endSize(.08f).sizeRandom(.3f)
            .lifetime(24, 8).gravity(.05f).friction(.95f).spin(20f).randomRotation();
    static final ParticleFx NOTE = ParticleFx.of("fx/note").color(FOG).endColor(0x00B9BCC4).size(.13f).endSize(.1f).sizeRandom(.3f)
            .lifetime(26, 10).gravity(-.02f).friction(.92f);

    private FoolLook() {}

    /** Dust in the colour of an authority. */
    static ParticleFx dust(Authority authority) {
        return GILT.color(authority.argb()).endColor(authority.rgb);
    }

    /** Confetti of all colours: the i-th kind. */
    static ParticleFx confetti(int i) {
        return CONFETTI[Math.floorMod(i, CONFETTI.length)];
    }
}
