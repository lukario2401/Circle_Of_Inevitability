package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pathway_fx.FerryManFx;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.screen.ScreenAnchor;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * How the Pale Emperor (Death) pathway looks and sounds: both abilities of key 1 and every entry of the six wheels,
 * Pallor, the Legion, the growth at higher Sequences, the marks it leaves on others, the statuses and the passives
 * that show. Visual only: nothing here hurts, holds, pulls, hides, raises or heals anyone. The ability code does that,
 * at the ticks named by the constants below (..._CLOSES, ..._OPEN, ..._ARRIVES...), with Later.run.
 * See docs/pathways/pale_emperor/PALE_EMPEROR.md: the design, and under "Looks, sounds and pictures" this class entry
 * by entry.
 *
 * ---------- See them in game ----------
 *   /paleemperorfx all             every display one after another (/paleemperorfx all 2 = twice over)
 *   /paleemperorfx door            just that one (press TAB after /paleemperorfx for the names)
 * Displays that need a target use the nearest mob within 12 blocks, or you when there is none (PaleEmperorFxGallery).
 *
 * ---------- What is where ----------
 *   Shared        legionJoin / legionRebel / legionMark / legionCounter / legionCounterHide; pallor / pallorDead /
 *                 pallorEnd; withering; spiritFade
 *   Key 1 Sight   spiritVision / spiritVisionSees / spiritVisionEnd; eyeOfDeath / deathRead / eyeOfDeathEnd
 *   Key 2         graspingSpirits (closes at GRASP_CLOSES); illusoryEye / illusoryEyeSees / eyeChime / illusoryEyeEnd;
 *   Spirits       frostShadow / frostScytheSwing / frozen / frostShadowEnd; earthSpirit / swampDrag / earthSpiritEnd;
 *                 goddessOfTheLake / lakeRipple / lakeDraws / lakeEnd; paleGirl / paleGirlChill / paleGirlEnd
 *   Key 3 Dead    resurrection / rise; languageOfTheDead (CHANT_TICKS) / spiritPulled; spiritSwap / spiritSwapTakes /
 *                 spiritSwapEnd; witheringWind / crumble
 *   Key 4         doorMark; doorToTheUnderworld (open at DOOR_OPEN) / doorPull / pulledIn / spatOut / doorEnd;
 *   Underworld    internalStow / internalUnleash / internalUnderworld; deathEnvoy (reaches at ENVOY_REACHES) /
 *                 envoyExtract; sealing / sealingEnd; spiritStep
 *   Key 5 Body    zombieDisguise / zombieDisguiseEnd; spiritBody / spiritBodyEnd; reincarnation / dieAndRise;
 *                 featheredSerpent(..., SerpentStage.X, ...) / serpentGaze / serpentHiss / featheredSerpentEnd
 *   Key 6 Death   ferrymansGaze / gazeWithers / gazeMet / ferrymansGazeEnd; handLeft / claimed / handRight /
 *                 servantRestored; ferryAcrossTheStyx (arrives at FERRY_ARRIVES) / styxPool / styxPoolEnd;
 *                 absoluteDeath / absoluteDeathPulse / absoluteDeathEnd; nationOfTheDead / nationRise / nationEnd;
 *                 paleWhiteFlame / flameStruck / paleFire / paleFireEnd; kingOfTheDead / kingMark;
 *                 deathKnightRises / deathKnight / deathKnightStrike; styxServantRises / styxServant / styxServantGaze
 *   Key 7 Pale    decreeWarn / decree / decreeStruck; paleWorld / paleWorldEnd; soulControl; featherSeal /
 *   Emperor       featherSealed / featherSealEnd; paleDeath / unmade; eternalSleep / eternalSleepEnd; endpoint /
 *                 endpointPulse / endpointRise / endpointEnd; cycleOfReincarnation / cycleMark / cycleReturn / cycleRise
 *   Passives      huntedChime, undying, freshDead
 *   Statuses      status(player, Status.X, ticks), statusForever, statusEnd (pictures in textures/gui/pale_emperor/)
 *   Wheel icons   WHEEL_SPIRIT_VISION ... WHEEL_CYCLE_OF_REINCARNATION (textures/gui/ability_menus/pale_emperor/)
 *
 * Every timed look takes a 'tag' (make one per cast: tagFor("name")) and has an ...End that takes it away early.
 * Looks that show only to one player take a ServerPlayer viewer.
 *
 * Reused from the Ferry Man's set (pathway_fx/FerryManFx): the underworld arm (the Door's bloody arms), the pale
 * wings and crown (the crowned Feathered Serpent, King of the Dead) and the chains (Sealing).
 *
 * The models are in models/model_fx/pale_emperor/ (tools/model_gen/pale_emperor/: models.py, pictures.py; each JSON's
 * "credit" gives its size and pivot), the particles in textures/particle/fx/pale_emperor/ (particles.py), the
 * pictures in textures/gui/pale_emperor/ and textures/gui/ability_menus/pale_emperor/ (icons.py) and the sounds in
 * sounds/pale_emperor/ (sounds.py, ModSounds.PALE_EMPEROR). Run tools/model_gen/pale_emperor/generate.py to remake
 * them all.
 */
public final class PaleEmperorFx {

    private PaleEmperorFx() {}

    private static ModelFx.Pose pose() {
        return ModelFx.pose();
    }

    // =====================================================================================
    // Colors (ARGB)
    // =====================================================================================

    /** The Pathway's own color. */
    public static final int PATHWAY_COLOR = 0xFFC9D8C5;
    public static final int BONE = 0xFFE8E4D0;
    public static final int SCALE_GREEN = 0xFF2F5D3A;
    public static final int OIL = 0xFFD9CF7A;
    public static final int PALE_FLAME_WHITE = 0xFFF2F6EE;
    public static final int FLAME_RIM = 0xFF6ED282;
    public static final int SPIRIT = 0xFFC8ECE2;
    public static final int FROST = 0xFFB0DEF6;
    public static final int FROST_DEEP = 0xFF5A8CC8;
    public static final int MUD = 0xFF604A2C;
    public static final int LAKE = 0xFF78AAD2;
    public static final int BLOOD = 0xFF961E1E;
    public static final int STYX = 0xFF103626;
    public static final int ASH_GREY = 0xFF969696;
    /** Undead and evil seen with Spirit Vision. */
    public static final int SICKLY_GREEN = 0xFF8CE05A;

    /** How long something "until ended" is shown at most (an hour): show it again after that. */
    public static final int FOREVER = 72000;

    // =====================================================================================
    // The particles everything shares
    // =====================================================================================

    private static final ParticleFx SPIRIT_MOTE = ParticleFx.of("fx/glow")
            .color(0xFFE0FFF4).endColor(0x00305A48)
            .size(0.08f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(26, 10).gravity(-0.012f).friction(0.92f).glow();
    private static final ParticleFx WISP = ParticleFx.of("fx/wisp")
            .color(0xC0D8F4EA).endColor(0x00406A58)
            .size(0.16f).endSize(0.1f).sizeRandom(0.3f)
            .lifetime(30, 10).gravity(-0.015f).friction(0.93f).glow().randomRotation();
    private static final ParticleFx GHOST_HAND = ParticleFx.of("fx/pale_emperor/ghost_hand")
            .color(0xE0E0F4EC).endColor(0x00809C90)
            .size(0.12f).endSize(0.1f).sizeRandom(0.3f)
            .lifetime(20, 8).gravity(-0.02f).friction(0.9f).glow();
    private static final ParticleFx FROST_STAR = ParticleFx.of("fx/pale_emperor/frost_star")
            .color(0xFFE8F6FF).endColor(0x005A8CC8)
            .size(0.08f).endSize(0.05f).sizeRandom(0.4f)
            .lifetime(24, 10).gravity(0.008f).friction(0.94f).glow().spin(4f).randomRotation();
    private static final ParticleFx ICE_SHARD = ParticleFx.of("fx/pale_emperor/ice_shard")
            .color(0xFFDDF2FF).endColor(0x605A8CC8)
            .size(0.1f).endSize(0.07f).sizeRandom(0.4f)
            .lifetime(18, 8).gravity(0.05f).friction(0.95f).glow().spin(10f).randomRotation().collide();
    private static final ParticleFx SNOW = ParticleFx.of("fx/flake")
            .color(0xFFF4F4F4).endColor(0x80A0A0A0)
            .size(0.06f).endSize(0.05f).sizeRandom(0.5f)
            .lifetime(36, 12).gravity(0.01f).friction(0.96f).spin(5f).randomRotation();
    private static final ParticleFx MUD_CLOD = ParticleFx.of("fx/rock")
            .color(0xFF604A2C).endColor(0xC03A2C1A)
            .size(0.08f).endSize(0.07f).sizeRandom(0.5f)
            .lifetime(20, 8).gravity(0.06f).friction(0.96f).spin(10f).randomRotation().collide();
    private static final ParticleFx MUD_BUBBLE = ParticleFx.of("fx/bubble")
            .color(0xE07A6440).endColor(0x00403020)
            .size(0.08f).endSize(0.12f).sizeRandom(0.5f)
            .lifetime(14, 8).gravity(-0.01f).friction(0.9f);
    private static final ParticleFx BLOOD_DROP = ParticleFx.of("fx/droplet")
            .color(0xFFB02020).endColor(0xC0601010)
            .size(0.06f).endSize(0.05f).sizeRandom(0.3f)
            .lifetime(18, 6).gravity(0.06f).friction(0.97f).collide();
    private static final ParticleFx LAKE_SPARK = ParticleFx.of("fx/sparkle")
            .color(0xFFF0F8FF).endColor(0x0078AAD2)
            .size(0.07f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(20, 10).gravity(-0.005f).friction(0.9f).glow().randomRotation();
    private static final ParticleFx FOG = ParticleFx.of("fx/smoke")
            .color(0x70C8D8E0).endColor(0x00A0B4C0)
            .size(0.5f).endSize(1.4f).sizeRandom(0.4f)
            .lifetime(50, 16).gravity(-0.002f).friction(0.95f).spin(1f).randomRotation();
    private static final ParticleFx GLYPH = ParticleFx.of("fx/pale_emperor/grave_glyph_0", "fx/pale_emperor/grave_glyph_1",
                    "fx/pale_emperor/grave_glyph_2")
            .color(0xFFB4F0C0).endColor(0x002F5D3A)
            .size(0.1f).endSize(0.08f).sizeRandom(0.3f)
            .lifetime(24, 8).gravity(-0.01f).friction(0.92f).glow();
    private static final ParticleFx SKULL = ParticleFx.of("fx/skull")
            .color(0xFFE8E4D0).endColor(0x00788070)
            .size(0.12f).endSize(0.1f).sizeRandom(0.3f)
            .lifetime(24, 8).gravity(-0.015f).friction(0.92f).glow();
    private static final ParticleFx BONE_BIT = ParticleFx.of("fx/pale_emperor/bone")
            .color(0xFFE8E4D0).endColor(0xC0B8B09C)
            .size(0.08f).endSize(0.07f).sizeRandom(0.4f)
            .lifetime(22, 8).gravity(0.06f).friction(0.96f).spin(12f).randomRotation().collide();
    private static final ParticleFx GRAVE_MIST = ParticleFx.of("fx/smoke")
            .color(0xA0304A3C).endColor(0x00101A14)
            .size(0.35f).endSize(1.0f).sizeRandom(0.4f)
            .lifetime(30, 12).gravity(-0.006f).friction(0.92f).spin(2f).randomRotation();
    private static final ParticleFx DARK = ParticleFx.of("fx/smoke")
            .color(0xD0060A08).endColor(0x00000000)
            .size(0.3f).endSize(0.9f).sizeRandom(0.3f)
            .lifetime(24, 10).gravity(0f).friction(0.9f).spin(2f).randomRotation();
    private static final ParticleFx GREY_ASH = ParticleFx.of("fx/ash")
            .color(0xFFB4B4B4).endColor(0x00606060)
            .size(0.06f).endSize(0.05f).sizeRandom(0.5f)
            .lifetime(30, 12).gravity(0.012f).friction(0.95f).spin(6f).randomRotation();
    private static final ParticleFx GREY_MOTE = ParticleFx.of("fx/glow")
            .color(0xC0C8C8C8).endColor(0x00585858)
            .size(0.07f).endSize(0.03f).sizeRandom(0.4f)
            .lifetime(26, 10).gravity(0.005f).friction(0.93f);
    private static final ParticleFx FLAME_TONGUE = ParticleFx.of("fx/pale_emperor/flame_0", "fx/pale_emperor/flame_1")
            .color(0xFFF8FCF4).endColor(0x006ED282)
            .size(0.16f).endSize(0.24f).sizeRandom(0.4f)
            .lifetime(14, 8).gravity(-0.02f).friction(0.9f).glow();
    private static final ParticleFx FLAME_MOTE = ParticleFx.of("fx/glow")
            .color(0xFFFFFFFF).endColor(0x006ED282)
            .size(0.09f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(18, 8).gravity(-0.02f).friction(0.92f).glow();
    private static final ParticleFx DOOR_MARK_BIT = ParticleFx.of("fx/pale_emperor/door_mark")
            .color(0xFFC8F0D0).endColor(0x002F5D3A)
            .size(0.12f).endSize(0.1f)
            .lifetime(20, 6).gravity(-0.01f).friction(0.9f).glow();
    private static final ParticleFx CHAIN_LINK = ParticleFx.of("fx/chain_link")
            .color(0xFF9A9A9A).endColor(0x80505050)
            .size(0.1f).endSize(0.09f).sizeRandom(0.3f)
            .lifetime(18, 6).gravity(0.04f).friction(0.94f).spin(8f).randomRotation();
    private static final ParticleFx PADLOCK = ParticleFx.of("fx/padlock")
            .color(0xFFDCBE5A).endColor(0x00806020)
            .size(0.14f).endSize(0.12f)
            .lifetime(22, 0).gravity(0f).friction(0.9f).glow();
    private static final ParticleFx SCALE = ParticleFx.of("fx/scale")
            .color(0xFF3C7A4C).endColor(0x801A341E)
            .size(0.09f).endSize(0.08f).sizeRandom(0.3f)
            .lifetime(24, 8).gravity(0.04f).friction(0.95f).spin(8f).randomRotation();
    private static final ParticleFx FEATHER = ParticleFx.of("fx/pale_emperor/feather")
            .color(0xFFF4F0E4).endColor(0x80D9CF7A)
            .size(0.12f).endSize(0.11f).sizeRandom(0.3f)
            .lifetime(40, 12).gravity(0.008f).friction(0.96f).spin(4f).randomRotation();
    private static final ParticleFx TALLY = ParticleFx.of("fx/pale_emperor/tally")
            .color(0xFFE8E4D0).endColor(0x006ED282)
            .size(0.12f).endSize(0.1f)
            .lifetime(30, 0).gravity(-0.01f).friction(0.9f).glow();
    private static final ParticleFx SLEEP = ParticleFx.of("fx/sleep_z")
            .color(0xFFE6E6EE).endColor(0x00808090)
            .size(0.1f).endSize(0.14f).sizeRandom(0.3f)
            .lifetime(34, 8).gravity(-0.02f).friction(0.94f).glow();
    /** The faint dark edge of a domain (Absolute Death): smaller and fainter than DARK, so a sphere of it reads as a haze. */
    private static final ParticleFx DOMAIN_MIST = ParticleFx.of("fx/smoke")
            .color(0x70101814).endColor(0x00000000)
            .size(0.25f).endSize(0.7f).sizeRandom(0.3f)
            .lifetime(30, 10).friction(0.9f).spin(2f).randomRotation();
    private static final ParticleFx STYX_MIST = ParticleFx.of("fx/smoke")
            .color(0xB0103626).endColor(0x00040C08)
            .size(0.4f).endSize(1.1f).sizeRandom(0.4f)
            .lifetime(30, 12).gravity(-0.004f).friction(0.92f).spin(2f).randomRotation();
    private static final ParticleFx STYX_DROP = ParticleFx.of("fx/droplet")
            .color(0xFF2A6A50).endColor(0x80103626)
            .size(0.07f).endSize(0.05f).sizeRandom(0.4f)
            .lifetime(18, 8).gravity(0.06f).friction(0.97f).collide();
    private static final ParticleFx RIFT = ParticleFx.of("fx/rift_crack")
            .color(0xFFC8F0D0).endColor(0x002F5D3A)
            .size(0.14f).endSize(0.1f).sizeRandom(0.3f)
            .lifetime(14, 6).gravity(0f).friction(0.9f).glow().randomRotation();
    private static final ParticleFx SPARK = ParticleFx.of("fx/spark")
            .color(0xFFFFFFFF).endColor(0x006ED282)
            .size(0.06f).endSize(0.02f)
            .lifetime(8, 6).gravity(0.02f).friction(0.86f).glow();
    private static final ParticleFx GLASS = ParticleFx.of("fx/sliver")
            .color(0xFFFFFFFF).endColor(0x00C9D8C5)
            .size(0.08f).endSize(0.05f).sizeRandom(0.5f)
            .lifetime(16, 8).gravity(0.04f).friction(0.94f).glow().spin(12f).randomRotation();
    private static final ParticleFx MARK_DOT = ParticleFx.of("fx/glow")
            .color(0xFFFFFFFF).endColor(0x00FFFFFF)
            .size(0.05f).endSize(0.04f).lifetime(8, 0).gravity(0f).friction(0f).glow();

    // =====================================================================================
    // Lines
    // =====================================================================================

    private static final SlashFx SOUL_CORD = SlashFx.line("slash/smooth")
            .color(0xA0C8ECE2).core(0xE0FFFFFF).width(0.06f).taper(SlashFx.Taper.UNIFORM).lifetime(8).sweep(2);
    private static final SlashFx WIND_LINE = SlashFx.line("slash/streaks")
            .color(0x70DCDCDC).core(0x90FFFFFF).width(0.3f).taper(SlashFx.Taper.COMET).lifetime(10).sweep(4);
    private static final SlashFx GAZE_LINE = SlashFx.line("slash/dashed_fine")
            .color(0xC0101010).core(0xE0C9D8C5).width(0.06f).taper(SlashFx.Taper.UNIFORM).lifetime(10).sweep(2)
            .translucent();
    private static final SlashFx ICE_ARC = SlashFx.arc("slash/crystal")
            .color(0xB0B0DEF6).core(0xE0FFFFFF).radius(3.2f).arc(200).width(0.9f).taper(SlashFx.Taper.CRESCENT)
            .layers(2).spread(0.3f).lifetime(10).sweep(3);
    private static final SlashFx GRASP_LINE = SlashFx.line("slash/smooth")
            .color(0x90E0F4EC).core(0xC0FFFFFF).width(0.08f).taper(SlashFx.Taper.CRESCENT).lifetime(10).sweep(4);

    // =====================================================================================
    // Models (each JSON's credit says its size and pivot)
    // =====================================================================================

    // ---------- worn (modelOnTurning, pivot at the feet)
    public static final ModelFx FROST_SPIRIT = ModelFx.of("pale_emperor/frost_spirit").pivot(8, -16, 8).glow().unshaded().seeThrough();
    public static final ModelFx FROST_SHELL = ModelFx.of("pale_emperor/frost_shell").pivot(8, -16, 8).glow().seeThrough();
    public static final ModelFx PALE_GIRL = ModelFx.of("pale_emperor/pale_girl").pivot(8, -16, 8).glow().seeThrough();
    public static final ModelFx SPIRIT_BODY = ModelFx.of("pale_emperor/spirit_body").pivot(8, -16, 8).glow().unshaded().seeThrough();
    public static final ModelFx ZOMBIE_GUISE = ModelFx.of("pale_emperor/zombie_guise").pivot(8, -16, 8);
    public static final ModelFx SERPENT_HALF = ModelFx.of("pale_emperor/feathered_serpent_half").frames(2).smooth().pivot(8, -16, 8).glow();
    public static final ModelFx SERPENT = ModelFx.of("pale_emperor/feathered_serpent").frames(3).smooth().pivot(8, -16, 8).glow();
    public static final ModelFx SERPENT_COIL = ModelFx.of("pale_emperor/feathered_serpent_coil").pivot(8, -16, 8).glow();
    public static final ModelFx DEATH_KNIGHT = ModelFx.of("pale_emperor/death_knight").frames(2).smooth().pivot(8, -16, 8).glow();
    public static final ModelFx STYX_SERVANT = ModelFx.of("pale_emperor/styx_servant").frames(2).smooth().pivot(8, -16, 8).glow();
    // ---------- held and placed
    public static final ModelFx FROST_SCYTHE = ModelFx.of("pale_emperor/frost_scythe").glow().seeThrough();
    public static final ModelFx SPIRIT_HAND = ModelFx.of("pale_emperor/spirit_hand").frames(3).smooth().glow().seeThrough();
    public static final ModelFx EARTH_HAND = ModelFx.of("pale_emperor/earth_hand").frames(3).smooth().glow();
    public static final ModelFx FERRYMAN_HAND_LEFT = ModelFx.of("pale_emperor/ferryman_hand_left").glow();
    public static final ModelFx FERRYMAN_HAND_RIGHT = ModelFx.of("pale_emperor/ferryman_hand_right").glow().unshaded();
    public static final ModelFx ILLUSORY_EYE = ModelFx.of("pale_emperor/illusory_eye").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx LAKE_FIGURE = ModelFx.of("pale_emperor/lake_figure").glow().unshaded().seeThrough();
    public static final ModelFx UNDERWORLD_DOOR = ModelFx.of("pale_emperor/underworld_door").frames(3).smooth().glow();
    public static final ModelFx TOOTHY_TENTACLE = ModelFx.of("pale_emperor/toothy_tentacle").frames(3).smooth().glow();
    public static final ModelFx FACE_VINE = ModelFx.of("pale_emperor/face_vine").glow();
    public static final ModelFx STYX_BOAT = ModelFx.of("pale_emperor/styx_boat").glow();
    // ---------- pictures (standing ones are pivoted at their middle)
    public static final ModelFx DEATH_EYE = ModelFx.of("pale_emperor/death_eye").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx BOTTOMLESS_EYE = ModelFx.of("pale_emperor/bottomless_eye").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx DOOR_MARK = ModelFx.of("pale_emperor/door_mark").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx DEATH_IMPRINT = ModelFx.of("pale_emperor/death_imprint").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx FEATHER_SEAL_BIRD = ModelFx.of("pale_emperor/feather_seal_bird").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx FEATHER_SEAL_SERPENT = ModelFx.of("pale_emperor/feather_seal_serpent").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx SLEEP_SIGIL = ModelFx.of("pale_emperor/sleep_sigil").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx SOUL_FIGURE = ModelFx.of("pale_emperor/soul_figure").glow().unshaded().seeThrough();
    public static final ModelFx SPIRIT_RIFT = ModelFx.of("pale_emperor/spirit_rift").glow().unshaded().seeThrough();
    public static final ModelFx ENVOY_ARM = ModelFx.of("pale_emperor/envoy_arm").glow().unshaded().seeThrough();
    public static final ModelFx DECREE_LINE = ModelFx.of("pale_emperor/decree_line").glow().unshaded().seeThrough();
    public static final ModelFx PALE_FLAME = ModelFx.of("pale_emperor/pale_flame").glow().unshaded().seeThrough();
    // ---------- flat on the ground (1 block wide at scale 1: scale them to the width)
    public static final ModelFx FROST_DOMAIN = ModelFx.of("pale_emperor/frost_domain").glow().unshaded().seeThrough();
    public static final ModelFx SWAMP = ModelFx.of("pale_emperor/swamp").glow().seeThrough();
    public static final ModelFx LAKE_SURFACE = ModelFx.of("pale_emperor/lake_surface").glow().unshaded().seeThrough();
    public static final ModelFx RIPPLE_RING = ModelFx.of("pale_emperor/ripple_ring").glow().unshaded().seeThrough();
    public static final ModelFx DEAD_SCRIPT = ModelFx.of("pale_emperor/dead_script").glow().unshaded().seeThrough();
    public static final ModelFx SEAL_SIGIL = ModelFx.of("pale_emperor/seal_sigil").glow().unshaded().seeThrough();
    public static final ModelFx DEATH_CIRCLE = ModelFx.of("pale_emperor/death_circle").glow().unshaded().seeThrough();
    public static final ModelFx NATION_CIRCLE = ModelFx.of("pale_emperor/nation_circle").glow().unshaded().seeThrough();
    public static final ModelFx KING_SIGIL = ModelFx.of("pale_emperor/king_sigil").glow().unshaded().seeThrough();
    public static final ModelFx GRAVE_CRACK = ModelFx.of("pale_emperor/grave_crack").glow().seeThrough();
    public static final ModelFx ENDPOINT_CIRCLE = ModelFx.of("pale_emperor/endpoint_circle").glow().unshaded().seeThrough();
    public static final ModelFx CYCLE_WHEEL = ModelFx.of("pale_emperor/cycle_wheel").glow().unshaded().seeThrough();
    public static final ModelFx PALE_DEATH_RING = ModelFx.of("pale_emperor/pale_death_ring").glow().unshaded().seeThrough();
    public static final ModelFx STYX_POOL = ModelFx.of("pale_emperor/styx_pool").glow().seeThrough();
    public static final ModelFx PALE_FLOOR = ModelFx.of("pale_emperor/pale_floor").glow().unshaded().seeThrough();
    // ---------- walls and domes round a zone (1 block across at scale 1: .scale(2r, height, 2r))
    public static final ModelFx NECROPOLIS = ModelFx.of("pale_emperor/necropolis").glow().unshaded().seeThrough();
    public static final ModelFx PALE_DOME = ModelFx.of("pale_emperor/pale_dome").glow().unshaded().seeThrough();

    // =====================================================================================
    // Sounds and small helpers
    // =====================================================================================

    /** One of the Pale Emperor's sounds (sounds/pale_emperor/, ModSounds.PALE_EMPEROR), heard by everyone near. */
    public static void sound(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        Spells.sound(sl, at, ModSounds.paleEmperor(name), volume, pitch);
    }

    /** A sound only this player hears, coming from 'at'. */
    public static void soundFor(ServerPlayer player, Vec3 at, String name, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.paleEmperor(name)),
                SoundSource.PLAYERS, at.x, at.y, at.z, volume, pitch, player.getRandom().nextLong()));
    }

    private static float wobble(float pitch) {
        return pitch * (0.95f + ThreadLocalRandom.current().nextFloat() * 0.1f);
    }

    static Vec3 chestOf(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
    }

    static Vec3 headOf(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() + 0.1, 0);
    }

    static Vec3 handOf(LivingEntity player, ServerLevel sl) {
        Vec3 hand = SpellFx.handOf(player, sl);
        return hand == null ? chestOf(player) : hand;
    }

    /** One block the way a yaw looks, level with the ground. */
    static Vec3 ahead(float yaw) {
        double angle = Math.toRadians(yaw);
        return new Vec3(-Math.sin(angle), 0, Math.cos(angle));
    }

    static float yawToward(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    private static int withAlpha(int argb, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (argb & 0x00FFFFFF);
    }

    private static float randomYaw(ServerLevel sl) {
        return sl.getRandom().nextFloat() * 360f;
    }

    /** The top of the first solid block under 'from', at most 'down' blocks down (or 'down' blocks down if none is). */
    static Vec3 groundBelow(ServerLevel sl, Vec3 from, int down) {
        net.minecraft.core.BlockPos.MutableBlockPos at = net.minecraft.core.BlockPos.containing(from).mutable();
        for (int i = 0; i <= down; i++, at.move(0, -1, 0)) {
            if (!sl.getBlockState(at).getCollisionShape(sl, at).isEmpty()) return new Vec3(from.x, at.getY() + 1.0, from.z);
        }
        return from.add(0, -down, 0);
    }

    /** A random spot on the ground within 'radius' of 'center'. */
    static Vec3 within(Vec3 center, double radius, double up) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double a = random.nextDouble() * Math.PI * 2, far = Math.sqrt(random.nextDouble()) * radius;
        return center.add(Math.cos(a) * far, up, Math.sin(a) * far);
    }

    /** A flash of a standing picture at a spot, facing a yaw: pops up, then fades. */
    private static void flash(ServerLevel sl, ModelFx picture, Vec3 at, float yaw, int color, float size, int ticks) {
        ModelFx one = picture.color(color).scale(size).lifetime(ticks).fade(0, Math.max(2, ticks / 2))
                .key(0, pose().scale(0.3f).alpha(0f))
                .key(4, pose().scale(1.1f).alpha(1f), Ease.OUT_BACK)
                .key(ticks, pose().scale(0.9f).alpha(0f), Ease.IN);
        ParticleShapes.model(sl, one, at, yaw, 0f, 0f);
    }

    /** A flat picture lying on the ground, 'radius' wide, popping open and turning, for 'ticks'. */
    private static void floor(ServerLevel sl, ModelFx picture, Vec3 ground, double radius, int color, int ticks, float spin,
                              String tag, int delay) {
        ModelFx seal = picture.color(color).scale((float) (radius * 2.0)).delay(delay).lifetime(ticks)
                .fade(0, Math.min(14, ticks / 2)).spin(spin)
                .key(0, pose().scale(0.2f).alpha(0f))
                .key(10, pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        if (tag != null) seal = seal.tag(tag);
        ParticleShapes.model(sl, seal, ground.add(0, 0.05, 0), randomYaw(sl), 0f, 0f);
    }

    /** A model worn by an entity for 'ticks' under 'tag' (what was worn under that tag before is taken off). */
    private static void wear(ServerLevel sl, Entity entity, ModelFx model, int ticks, String tag) {
        ParticleShapes.clearModels(sl, entity, tag);
        if (ticks <= 0) return;
        ParticleShapes.modelOnTurning(sl, model.lifetime(ticks).tag(tag), entity, Vec3.ZERO, 0f, 0f, 0f);
    }

    /** A beam picture model laid from one point to another, 'width' wide, for 'ticks', growing out over 'grow' ticks. */
    private static void beam(ServerLevel sl, ModelFx beam, Vec3 from, Vec3 to, float width, int color, int ticks, int grow) {
        Vec3 way = to.subtract(from);
        float length = (float) Math.max(0.1, way.length());
        ModelFx one = beam.color(color).scale(width, length, width).lifetime(ticks).fade(0, Math.max(2, ticks - grow - 1))
                .key(0, pose().scale(0.05f))
                .key(Math.max(1, grow), pose().scale(1f), Ease.OUT);
        ParticleShapes.modelAlong(sl, one, from, way);
    }

    /** Points only 'viewer' sees along a line (a thread, a gaze). */
    private static void lineFor(ServerPlayer viewer, ParticleFx dot, Vec3 from, Vec3 to, double perBlock) {
        Vec3 way = to.subtract(from);
        int count = Math.max(1, (int) Math.ceil(way.length() * perBlock));
        for (int i = 0; i <= count; i++) ParticleShapes.spawnFor(viewer, dot, from.add(way.scale((double) i / count)), Vec3.ZERO);
    }

    /** Particles drawn in toward 'center' from a ring 'radius' out: something pulls. */
    private static void drawIn(ServerLevel sl, ParticleFx particle, Vec3 center, double radius, int count, double speed) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            Vec3 from = center.add(Math.cos(a) * radius, random.nextDouble() * 1.5, Math.sin(a) * radius);
            ParticleShapes.spawn(sl, particle, from, center.subtract(from).normalize().scale(speed));
        }
    }

    /** A tag of its own for one cast of a look: tagFor("door"). */
    public static String tagFor(String name) {
        return "pe_fx_" + name + "_" + java.util.UUID.randomUUID();
    }

    // =====================================================================================
    // Statuses: a picture in the row above the hotbar and a clock beside it
    // =====================================================================================

    public enum Status {
        // what the Pale Emperor holds
        SPIRIT_VISION("spirit_vision", "Spirit Vision", 0xC9D8C5),
        EYE_OF_DEATH("eye_of_death", "Eye of Death", 0xB4B4B4),
        ILLUSORY_EYE("illusory_eye", "Illusory Eye", 0xC8ECE2),
        FROST_SHADOW("frost_shadow", "Frost Shadow", 0xB0DEF6),
        PALE_GIRL("pale_girl", "Pale Girl", 0xECEEEC),
        SPIRIT_SWAP("spirit_swap", "Spirit Swap", 0x78AAA0),
        INTERNAL_UNDERWORLD("internal_underworld", "Internal Underworld", 0xC9D8C5),
        ZOMBIE_DISGUISE("zombie_disguise", "Zombie Disguise", 0x6E8C64),
        SPIRIT_BODY("spirit_body", "Spirit Body", 0xC8ECE2),
        REINCARNATION("reincarnation", "Reincarnation", 0x6ED282),
        FEATHERED_SERPENT("feathered_serpent", "Feathered Serpent", 0x3C7A4C),
        SERPENT_AFTERMATH("serpent_aftermath", "Spent", 0x8A8A8A),
        FERRYMANS_GAZE("ferrymans_gaze", "Ferryman's Gaze", 0xC9D8C5),
        NATION_OF_THE_DEAD("nation_of_the_dead", "Nation of the Dead", 0x9AA49A),
        KING_OF_THE_DEAD("king_of_the_dead", "King of the Dead", 0xE8E4D0),
        PALE_WORLD("pale_world", "Pale World", 0xC8C8C8),
        ENDPOINT("endpoint", "Endpoint", 0xE8E8E8),
        CYCLE("cycle", "Cycle of Reincarnation", 0x6ED282),
        // what is done to others (when they are players)
        PALLOR("pallor", "Pallor", 0xA0A0A0),
        GRASPED("grasped", "Grasped", 0xC8ECE2),
        MIRED("mired", "Mired", 0x7A6440),
        DRAWN("drawn", "Drawn to the Lake", 0x78AAD2),
        SEEN_BY_DEATH("seen_by_death", "Seen by Death", 0xB4B4B4),
        SPIRIT_DRAWN("spirit_drawn", "Spirit Drawn Out", 0xC8ECE2),
        BEHIND_THE_DOOR("behind_the_door", "Behind the Door", 0xC83C3C),
        SEALED("sealed", "Sealed", 0xDCBE5A),
        WITHERING("withering", "Withering", 0x8A8A8A),
        DEATH_NEAR("death_near", "Death Comes Closer", 0x5A5A5A),
        STYX_WATER("styx_water", "Styx Water", 0x2A6A50),
        ABSOLUTE_DEATH("absolute_death", "Absolute Death", 0x6A6A6A),
        FEATHER_SEALED("feather_sealed", "Feather Sealed", 0xF4F0E4),
        ETERNAL_SLEEP("eternal_sleep", "Eternal Sleep", 0xC8C8D0),
        MET_THE_GAZE("met_the_gaze", "Met Death's Eyes", 0xC83C3C),
        PALE_FIRE("pale_fire", "Pale Fire", 0xF2F6EE);

        final String image;
        final String label;
        final int rgb;

        Status(String image, String label, int rgb) {
            this.image = image;
            this.label = label;
            this.rgb = rgb;
        }

        String id() {
            return "pe_status_" + name().toLowerCase();
        }
    }

    /** Shows the status's picture (in the row above the hotbar, rows of nine) and a clock beside the hotbar. */
    public static void status(LivingEntity player, Status status, int ticks) {
        status(player, status, status.label, ticks);
    }

    /** The same with a label of its own ("Pallor 3"). */
    public static void status(LivingEntity player, Status status, String label, int ticks) {
        if (!(player instanceof Player viewer)) return;
        int slot = status.ordinal();
        ScreenImages.show(viewer, status.id(), "pale_emperor/" + status.image, ScreenAnchor.BOTTOM, 103 + (slot % 9) * 18,
                -21 - (slot / 9) * 18, 16, ticks);
        HudTimer.show(viewer, status.id(), label, ticks, status.rgb);
    }

    /** Only the picture, no clock: for what lasts until it is ended (Internal Underworld, a form...). */
    public static void statusForever(LivingEntity player, Status status) {
        if (!(player instanceof Player viewer)) return;
        int slot = status.ordinal();
        ScreenImages.show(viewer, status.id(), "pale_emperor/" + status.image, ScreenAnchor.BOTTOM, 103 + (slot % 9) * 18,
                -21 - (slot / 9) * 18, 16, FOREVER);
        HudTimer.hide(viewer, status.id());
    }

    /** It ended early. */
    public static void statusEnd(LivingEntity player, Status status) {
        if (!(player instanceof Player viewer)) return;
        ScreenImages.hide(viewer, status.id());
        HudTimer.hide(viewer, status.id());
    }

    // =====================================================================================
    // Pictures laid over the whole screen (textures/gui/pale_emperor/screen_*.png)
    // =====================================================================================

    private static final String SCREEN = "pale_emperor/screen_";

    private static void screen(LivingEntity who, String id, String image, int ticks) {
        if (who instanceof Player viewer) ScreenImages.showFullScreen(viewer, "pe_screen_" + id, SCREEN + image, ticks);
    }

    private static void screenEnd(LivingEntity who, String id) {
        if (who instanceof Player viewer) ScreenImages.hide(viewer, "pe_screen_" + id, 10);
    }

    // =====================================================================================
    // The wheels' pictures (textures/gui/ability_menus/pale_emperor/, for AbilityWheel.entry's icon)
    // =====================================================================================

    private static final String WHEEL = "ability_menus/pale_emperor/";
    // key 1: Sight (one ability, a normal and a sneak cast)
    public static final String WHEEL_SPIRIT_VISION = WHEEL + "spirit_vision";
    public static final String WHEEL_EYE_OF_DEATH = WHEEL + "eye_of_death";
    // key 2: Spirit Channeling
    public static final String WHEEL_GRASPING_SPIRITS = WHEEL + "grasping_spirits";
    public static final String WHEEL_ILLUSORY_EYE = WHEEL + "illusory_eye";
    public static final String WHEEL_FROST_SHADOW = WHEEL + "frost_shadow";
    public static final String WHEEL_EARTH_SPIRIT = WHEEL + "earth_spirit";
    public static final String WHEEL_GODDESS_OF_THE_LAKE = WHEEL + "goddess_of_the_lake";
    public static final String WHEEL_PALE_GIRL = WHEEL + "pale_girl";
    // key 3: The Dead
    public static final String WHEEL_RESURRECTION = WHEEL + "resurrection";
    public static final String WHEEL_LANGUAGE_OF_THE_DEAD = WHEEL + "language_of_the_dead";
    public static final String WHEEL_SPIRIT_SWAP = WHEEL + "spirit_swap";
    public static final String WHEEL_WITHERING_WIND = WHEEL + "withering_wind";
    // key 4: Underworld
    public static final String WHEEL_DOOR_TO_THE_UNDERWORLD = WHEEL + "door_to_the_underworld";
    public static final String WHEEL_INTERNAL_UNDERWORLD = WHEEL + "internal_underworld";
    public static final String WHEEL_UNLEASH_THE_DEAD = WHEEL + "unleash_the_dead";
    public static final String WHEEL_DEATH_ENVOY = WHEEL + "death_envoy";
    public static final String WHEEL_SEALING = WHEEL + "sealing";
    public static final String WHEEL_SPIRIT_STEP = WHEEL + "spirit_step";
    // key 5: Body of the Dead
    public static final String WHEEL_ZOMBIE_DISGUISE = WHEEL + "zombie_disguise";
    public static final String WHEEL_SPIRIT_BODY = WHEEL + "spirit_body";
    public static final String WHEEL_REINCARNATION = WHEEL + "reincarnation";
    public static final String WHEEL_FEATHERED_SERPENT = WHEEL + "feathered_serpent";
    // key 6: Death
    public static final String WHEEL_FERRYMANS_GAZE = WHEEL + "ferrymans_gaze";
    public static final String WHEEL_HANDS_OF_THE_FERRYMAN = WHEEL + "hands_of_the_ferryman";
    public static final String WHEEL_FERRY_ACROSS_THE_STYX = WHEEL + "ferry_across_the_styx";
    public static final String WHEEL_ABSOLUTE_DEATH = WHEEL + "absolute_death";
    public static final String WHEEL_NATION_OF_THE_DEAD = WHEEL + "nation_of_the_dead";
    public static final String WHEEL_PALE_WHITE_FLAME = WHEEL + "pale_white_flame";
    public static final String WHEEL_KING_OF_THE_DEAD = WHEEL + "king_of_the_dead";
    // key 7: Pale Emperor
    public static final String WHEEL_DEATH_DECREE = WHEEL + "death_decree";
    public static final String WHEEL_PALE_WORLD = WHEEL + "pale_world";
    public static final String WHEEL_SOUL_CONTROL = WHEEL + "soul_control";
    public static final String WHEEL_FEATHER_SEAL = WHEEL + "feather_seal";
    public static final String WHEEL_PALE_DEATH = WHEEL + "pale_death";
    public static final String WHEEL_ETERNAL_SLEEP = WHEEL + "eternal_sleep";
    public static final String WHEEL_ENDPOINT = WHEEL + "endpoint";
    public static final String WHEEL_CYCLE_OF_REINCARNATION = WHEEL + "cycle_of_reincarnation";

    // =====================================================================================
    // The Legion
    // =====================================================================================

    private static final String LEGION_COUNTER = "pale_emperor_legion";

    /** A servant joins the Legion (raised, taken, called): grave mist round it and a pale-green skull rising off it. */
    public static void legionJoin(ServerLevel sl, LivingEntity servant) {
        ParticleShapes.burst(sl, GRAVE_MIST, servant.position().add(0, 0.4, 0), 6, 0.01, 0.04);
        ParticleShapes.spawn(sl, SKULL.color(0xFFB4F0C0), headOf(servant), new Vec3(0, 0.03, 0));
        ParticleShapes.ring(sl, SPIRIT_MOTE, servant.position().add(0, 0.1, 0), 0.8, 10, 0.02);
        sound(sl, servant.position(), "legion_join", 0.8f, wobble(1.0f));
    }

    /** A servant turns on its master (Rebellion): a red flare in its eyes and a snarl. */
    public static void legionRebel(ServerLevel sl, LivingEntity servant) {
        ParticleShapes.burst(sl, SPARK.color(0xFFFF5A4A).endColor(0x00801010), headOf(servant), 10, 0.04, 0.1);
        ParticleShapes.burst(sl, DARK, chestOf(servant), 5, 0.01, 0.04);
        sound(sl, servant.position(), "legion_rebel", 1.0f, wobble(1.0f));
    }

    /** The small pale-green soul flame over a servant's head that says it is in the Legion, for 'ticks'. */
    public static void legionMark(ServerLevel sl, LivingEntity servant, int ticks, String tag) {
        ParticleShapes.clearModels(sl, servant, tag);
        ModelFx flame = PALE_FLAME.color(0xC0C8F0D0).scale(0.32f).lifetime(ticks).fade(6, 10).tag(tag);
        ParticleShapes.modelOn(sl, flame, servant, new Vec3(0, servant.getBbHeight() + 0.15, 0), 0f, 0f, 0f);
    }

    /** The Legion counter beside the hotbar ("Legion 4/6"); call it again whenever the number changes. */
    public static void legionCounter(Player owner, int count, int cap) {
        HudCounter.show(owner, LEGION_COUNTER, "pale_emperor/legion", "Legion", count, cap, 0xC9D8C5);
    }

    public static void legionCounterHide(Player owner) {
        HudCounter.hide(owner, LEGION_COUNTER);
    }

    // =====================================================================================
    // Pallor: a world drained of color, levels 1 to 5
    // =====================================================================================

    /**
     * Pallor on an entity at 'level' (1 to 5) for 'ticks': grey ash drifts off it, and a player sees the color drain
     * from their screen (screen_pallor_1 to 5) with "Pallor 3" beside the hotbar. Call it again when the level changes.
     */
    public static void pallor(ServerLevel sl, LivingEntity victim, int level, int ticks) {
        int lv = Math.max(1, Math.min(5, level));
        ParticleShapes.burst(sl, GREY_ASH, chestOf(victim), 3 + lv * 2, 0.01, 0.04);
        ParticleShapes.burst(sl, GREY_MOTE, chestOf(victim), 2 + lv, 0.01, 0.03);
        screen(victim, "pallor", "pallor_" + lv, ticks);
        status(victim, Status.PALLOR, "Pallor " + lv, ticks);
        sound(sl, victim.position(), "pallor", 0.5f + lv * 0.08f, 1.15f - lv * 0.06f);
    }

    /** Pallor 5, dead color: the victim goes grey all over for a moment and the world falls silent round it. */
    public static void pallorDead(ServerLevel sl, LivingEntity victim, int ticks) {
        ParticleShapes.burst(sl, GREY_ASH, chestOf(victim), 30, 0.03, 0.1);
        ParticleShapes.ring(sl, GREY_MOTE, victim.position().add(0, 0.1, 0), 1.0, 16, 0.08);
        flash(sl, DEATH_EYE, headOf(victim).add(0, 0.6, 0), randomYaw(sl), 0xE0D0D0D0, 1.2f, 20);
        screen(victim, "pallor", "pallor_5", ticks);
        status(victim, Status.PALLOR, "Pallor 5", ticks);
        sound(sl, victim.position(), "pallor_dead", 1.1f, 1.0f);
    }

    public static void pallorEnd(LivingEntity victim) {
        screenEnd(victim, "pallor");
        statusEnd(victim, Status.PALLOR);
    }

    /** Something withers (Decay's tick from the Pale Emperor's powers): grey ash crumbling off it. */
    public static void withering(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, GREY_ASH, chestOf(target), 6, 0.01, 0.04);
        ParticleShapes.spawn(sl, SNOW.color(0xFFA0A0A0), headOf(target), new Vec3(0, -0.02, 0));
    }

    /** A spirit, servant or summon dissolves: pale mist and a fading moan. */
    public static void spiritFade(ServerLevel sl, Vec3 at) {
        ParticleShapes.burst(sl, WISP, at, 6, 0.01, 0.05);
        ParticleShapes.burst(sl, SPIRIT_MOTE, at, 12, 0.02, 0.06);
        sound(sl, at, "spirit_fade", 0.8f, wobble(1.0f));
    }

    // =====================================================================================
    // Key 1: Spirit Vision, Eye of Death
    // =====================================================================================

    /** Spirit Vision opens: the edges of the Collector's sight turn pale-green and dim, wisps drift in it. */
    public static void spiritVision(ServerLevel sl, ServerPlayer player, int ticks, String tag) {
        screen(player, "vision", "spirit_vision", ticks);
        status(player, Status.SPIRIT_VISION, ticks);
        ParticleShapes.modelOnFor(player, RIPPLE_RING.color(0x60C9D8C5).scale(3f).lifetime(ticks).fade(10, 10).spin(0.6f).tag(tag),
                player, new Vec3(0, 0.06, 0), 0f, 0f, 0f);
        for (int i = 0; i < 8; i++) {
            ParticleShapes.spawnFor(player, WISP, within(player.position(), 3, 1 + i * 0.2), new Vec3(0, 0.01, 0));
        }
        sound(sl, player.getEyePosition(), "spirit_vision", 0.9f, 1.0f);
    }

    /**
     * Something seen with Spirit Vision, for the Collector alone (call it every 10 ticks): a pale outline through walls,
     * sickly green for the undead and the evil.
     */
    public static void spiritVisionSees(ServerPlayer viewer, LivingEntity seen, boolean undeadOrEvil) {
        SpellFx.markFor(viewer, seen, undeadOrEvil ? SICKLY_GREEN : 0xFFE0F0EA, 12);
    }

    public static void spiritVisionEnd(ServerLevel sl, ServerPlayer player, String tag) {
        screenEnd(player, "vision");
        statusEnd(player, Status.SPIRIT_VISION);
        ParticleShapes.clearModels(sl, player, tag);
        sound(sl, player.getEyePosition(), "spirit_vision_end", 0.6f, 1.0f);
    }

    /** Eye of Death: the Gravedigger presses on their eyes and they turn grey, then colorless; their sight goes grey. */
    public static void eyeOfDeath(ServerLevel sl, ServerPlayer player, int ticks, String tag) {
        ModelFx eyes = DEATH_EYE.color(0xF0D8D8D8).scale(0.55f).lifetime(ticks).fade(6, 8).tag(tag)
                .key(0, pose().scale(0.2f).alpha(0f))
                .key(10, pose().scale(1f).alpha(1f), Ease.OUT);
        ParticleShapes.modelOnHead(sl, eyes, player, -0.25, 0f, 0f, 0f);
        ParticleShapes.burst(sl, GREY_MOTE, player.getEyePosition(), 8, 0.01, 0.03);
        screen(player, "death_sight", "death_sight", ticks);
        status(player, Status.EYE_OF_DEATH, ticks);
        sound(sl, player.getEyePosition(), "eye_of_death", 0.9f, 1.0f);
    }

    /** The enemy looked at is read and its node found: a grey eye over it and a grey outline, for the reader alone. */
    public static void deathRead(ServerPlayer viewer, LivingEntity target, int ticks) {
        ParticleShapes.modelFor(viewer, DEATH_EYE.color(0xD0C8C8C8).scale(0.8f).lifetime(ticks).fade(6, 10)
                        .key(0, pose().scale(0.3f).alpha(0f)).key(6, pose().scale(1f).alpha(1f), Ease.OUT_BACK),
                headOf(target).add(0, 0.6, 0), viewer.getYRot() + 180f, 0f, 0f);
        SpellFx.markFor(viewer, target, 0xFFB4B4B4, ticks);
        status(target, Status.SEEN_BY_DEATH, ticks);
        soundFor(viewer, target.position(), "death_read", 0.8f, 1.0f);
    }

    public static void eyeOfDeathEnd(ServerLevel sl, ServerPlayer player, String tag) {
        ParticleShapes.clearModels(sl, player, tag);
        screenEnd(player, "death_sight");
        statusEnd(player, Status.EYE_OF_DEATH);
    }

    // =====================================================================================
    // Key 2: Spirit Channeling
    // =====================================================================================

    public static final int GRASP_TICKS = 70;
    /** The tick the spirits' hands have closed on the target (hold it from here). */
    public static final int GRASP_CLOSES = 14;

    /**
     * Grasping Spirits: 'hands' pale hands rise out of the ground round the target, reach in and close on it at
     * GRASP_CLOSES, hold, and sink at the end. Whispers rise round it.
     */
    public static void graspingSpirits(ServerLevel sl, LivingEntity target, int hands) {
        Vec3 ground = target.position();
        for (int i = 0; i < hands; i++) {
            float around = i * 360f / hands + 20f;
            double angle = Math.toRadians(around);
            Vec3 at = ground.add(-Math.sin(angle) * 0.9, 0, Math.cos(angle) * 0.9);
            ModelFx hand = SPIRIT_HAND.color(0xE0F0F8F4).scale(1.1f).delay(i * 2).lifetime(GRASP_TICKS).fade(0, 8)
                    .key(0, pose().frame(0).up(-1.3f).alpha(0f))
                    .key(8, pose().up(0f).alpha(1f), Ease.OUT)                             // rises
                    .during(8, GRASP_CLOSES, pose().frame(2), Ease.IN)                    // and closes
                    .during(GRASP_TICKS - 16, GRASP_TICKS, pose().up(-1.3f), Ease.IN);    // sinks
            // around + 180: the palm looks back at the middle; pitch 22.5: it leans in
            ParticleShapes.model(sl, i % 2 == 0 ? hand : hand.mirrored(), at, around + 180f, 22.5f, 0f);
        }
        ParticleShapes.ring(sl, GHOST_HAND, ground.add(0, 0.2, 0), 1.3, 8, -0.02);
        ParticleShapes.burst(sl, WISP, chestOf(target), 5, 0.01, 0.03);
        sound(sl, ground, "spirits_answer", 1.0f, wobble(1.0f));
        Later.run(sl, GRASP_CLOSES, () -> {
            ParticleShapes.burst(sl, SPIRIT_MOTE, chestOf(target), 14, 0.02, 0.06);
            status(target, Status.GRASPED, 40);
            sound(sl, target.position(), "spirit_grasp", 1.0f, wobble(1.0f));
        });
    }

    public static final int EYE_OPENS = 12;

    /**
     * Illusory Eye: a great, nearly transparent eye floats up to 'spot' (in the air) and hangs there for 'ticks',
     * looking straight down without blinking, a faint ring 'radius' wide on the ground under it showing how far it sees.
     */
    public static void illusoryEye(ServerLevel sl, Vec3 spot, double radius, int ticks, String tag) {
        ModelFx eye = ILLUSORY_EYE.color(0xD8FFFFFF).scale(2.6f).lifetime(ticks).fade(0, 14).tag(tag)
                .key(0, pose().scale(0.2f).alpha(0f).up(-1.5f))
                .key(EYE_OPENS, pose().scale(1f).alpha(1f).up(0f), Ease.OUT_BACK);
        for (int t = EYE_OPENS; t + 40 <= ticks; t += 40) {                                  // a slow bob
            eye = eye.during(t, t + 20, pose().up(0.25f), Ease.IN_OUT).during(t + 20, t + 40, pose().up(0f), Ease.IN_OUT);
        }
        ParticleShapes.model(sl, eye, spot, randomYaw(sl), 0f, 0f);
        Vec3 ground = groundBelow(sl, spot, 16);
        ParticleShapes.model(sl, RIPPLE_RING.color(0x50C8ECE2).scale((float) (radius * 2)).lifetime(ticks).fade(16, 14)
                .spin(0.3f).tag(tag), ground.add(0, 0.06, 0), 0f, 0f, 0f);
        ParticleShapes.burst(sl, WISP, spot, 8, 0.01, 0.04);
        sound(sl, spot, "illusory_eye", 1.0f, 1.0f);
    }

    /** Something the Illusory Eye sees: a glow round it for the caster alone (call it every 10 ticks). */
    public static void illusoryEyeSees(ServerPlayer viewer, LivingEntity seen) {
        SpellFx.markFor(viewer, seen, 0xFFDCF4EC, 12);
    }

    /** Something new walks into the Eye's sight: a soft chime only the caster hears, from where it is. */
    public static void eyeChime(ServerPlayer viewer, Vec3 at) {
        soundFor(viewer, at, "eye_chime", 0.9f, 1.0f);
    }

    public static void illusoryEyeEnd(ServerLevel sl, Vec3 spot, String tag) {
        ParticleShapes.clearModels(sl, spot, tag);
        spiritFade(sl, spot);
    }

    // ---------- Frost Shadow

    /** The tick the frost spirit has risen behind its caller and the domain has spread. */
    public static final int FROST_RISEN = 16;
    /** A swing of the frost scythe takes this long; the blade passes at SCYTHE_HITS. */
    public static final int SCYTHE_SWING = 10;
    public static final int SCYTHE_HITS = 4;

    private static ModelFx heldScythe(int ticks) {
        // held at the right side, the haft leaning back, the blade high over the shoulder
        return FROST_SCYTHE.scale(1.15f).lifetime(ticks).fade(4, 8)
                .key(0, pose().right(0.6f).forward(0.15f).up(0.9f).pitch(-22.5f).roll(10f).alpha(0f))
                .key(6, pose().alpha(1f), Ease.OUT);
    }

    /**
     * Frost Shadow: a frost spirit rises behind the caller, ice armour forms over them, a colossal frost scythe comes
     * to their hand and the ground freezes 'radius' blocks round them, all for 'ticks'.
     */
    public static void frostShadow(ServerLevel sl, LivingEntity caller, double radius, int ticks, String tag) {
        ParticleShapes.clearModels(sl, caller, tag);
        ModelFx spirit = FROST_SPIRIT.color(0xB0FFFFFF).lifetime(ticks).fade(0, 14).tag(tag)
                .key(0, pose().up(-3f).alpha(0f).forward(-0.4f))
                .key(FROST_RISEN, pose().up(0f).alpha(1f), Ease.OUT);
        ParticleShapes.modelOnTurning(sl, spirit, caller, Vec3.ZERO, 0f, 0f, 0f);
        ParticleShapes.modelOnTurning(sl, FROST_SHELL.lifetime(ticks).fade(10, 10).tag(tag), caller, Vec3.ZERO, 0f, 0f, 0f);
        ParticleShapes.modelOnTurning(sl, heldScythe(ticks).tag(tag + "_scythe"), caller, Vec3.ZERO, 0f, 0f, 0f);
        floor(sl, FROST_DOMAIN, caller.position(), radius, 0xE0FFFFFF, ticks, 0.2f, tag, 4);
        ParticleShapes.burst(sl, FROST_STAR, chestOf(caller), 24, 0.04, 0.12);
        ParticleShapes.ring(sl, FOG.color(0x80D8ECFF), caller.position().add(0, 0.3, 0), radius * 0.6, 16, 0.05);
        Later.run(sl, FROST_RISEN, () -> SpellFx.shockRing(sl, caller.position(), radius, 0xC0B0DEF6, 14, 0));
        sound(sl, caller.position(), "frost_shadow", 1.2f, 1.0f);
    }

    /** One swing of the frost scythe: the held scythe sweeps round in a great arc of ice; 'ticksLeft' it is held after. */
    public static void frostScytheSwing(ServerLevel sl, LivingEntity caller, int ticksLeft, String tag) {
        String held = tag + "_scythe";
        ParticleShapes.clearModels(sl, caller, held);
        ModelFx swing = FROST_SCYTHE.scale(1.15f).lifetime(SCYTHE_SWING).fade(0, 3).tag(held)
                .key(0, pose().right(0.6f).up(0.9f).pitch(-45f).yaw(70f))
                .key(SCYTHE_HITS, pose().right(-0.2f).forward(0.8f).pitch(70f).yaw(-30f), Ease.IN)
                .key(SCYTHE_SWING, pose().right(-0.5f).forward(0.5f).pitch(80f).yaw(-70f), Ease.OUT);
        ParticleShapes.modelOnTurning(sl, swing, caller, Vec3.ZERO, 0f, 0f, 0f);
        ParticleShapes.slash(sl, ICE_ARC, chestOf(caller), caller.getYRot(), 0f, -12f);
        Vec3 front = chestOf(caller).add(Spells.flatLook(caller).scale(2.5));
        Later.run(sl, SCYTHE_HITS, () -> ParticleShapes.cone(sl, ICE_SHARD, front, Spells.flatLook(caller), 120, 14, 0.08, 0.2));
        sound(sl, caller.position(), "frost_scythe", 1.0f, wobble(1.0f));
        if (ticksLeft > 6) {
            Later.run(sl, SCYTHE_SWING, () -> {
                if (caller.isAlive()) ParticleShapes.modelOnTurning(sl, heldScythe(ticksLeft).tag(held), caller, Vec3.ZERO, 0f, 0f, 0f);
            });
        }
    }

    /** Something struck by the scythe freezes for a moment: rime bursts over it. */
    public static void frozen(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, FROST_STAR, chestOf(target), 12, 0.02, 0.06);
        ParticleShapes.burst(sl, ICE_SHARD, chestOf(target), 6, 0.04, 0.1);
        ParticleShapes.spawn(sl, FOG.color(0xA0E0F2FF), chestOf(target), Vec3.ZERO);
    }

    /** Frost Shadow ends: the spirit sinks, the ice shatters off its caller and the domain thaws. */
    public static void frostShadowEnd(ServerLevel sl, LivingEntity caller, String tag) {
        ParticleShapes.clearModels(sl, caller, tag);
        ParticleShapes.clearModels(sl, caller, tag + "_scythe");
        ParticleShapes.clearModels(sl, caller.position(), tag);
        ParticleShapes.burst(sl, ICE_SHARD, chestOf(caller), 26, 0.06, 0.18);
        ParticleShapes.burst(sl, FROST_STAR, chestOf(caller), 16, 0.03, 0.1);
        sound(sl, caller.position(), "frost_end", 1.0f, 1.0f);
    }

    // ---------- Earth Spirit

    /** The tick the stone hand has risen and closed round the enemy (drag it under from here). */
    public static final int EARTH_GRASPS = 18;

    /**
     * Earth Spirit: the caller's blood drips from their hand, the ground at 'spot' softens into swamp 'radius' blocks
     * round for 'ticks', and a weathered stone hand rises under 'target' (null: in the middle) and closes on it.
     */
    public static void earthSpirit(ServerLevel sl, LivingEntity caller, Vec3 spot, LivingEntity target, double radius,
                                   int ticks, String tag) {
        Vec3 hand = handOf(caller, sl);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, BLOOD_DROP, hand, new Vec3(0, -0.02, 0));
        floor(sl, SWAMP, spot, radius, 0xFFFFFFFF, ticks, 0.05f, tag, 6);
        Vec3 under = target == null ? spot : target.position();
        ModelFx stone = EARTH_HAND.scale(1.3f).delay(4).lifetime(Math.min(ticks, 60)).fade(0, 8).tag(tag)
                .key(0, pose().frame(0).up(-1.8f))
                .key(10, pose().up(-0.2f), Ease.OUT)
                .during(10, EARTH_GRASPS - 4, pose().frame(2), Ease.IN);
        ParticleShapes.model(sl, stone, under.subtract(Spells.flatLook(caller).scale(0.4)), caller.getYRot() + 180f, 12f, 0f);
        ParticleShapes.burst(sl, MUD_CLOD, spot.add(0, 0.3, 0), 18, 0.06, 0.16);
        for (int i = 0; i < 4; i++) {
            int at = i * 8;
            Later.run(sl, at, () -> {
                for (int k = 0; k < 4; k++) ParticleShapes.spawn(sl, MUD_BUBBLE, within(spot, radius * 0.8, 0.1), Vec3.ZERO);
            });
        }
        sound(sl, spot, "earth_spirit", 1.2f, 1.0f);
    }

    /** The hand drags someone under: mud closes over them as they sink (Burial takes them down from here). */
    public static void swampDrag(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, MUD_CLOD, target.position().add(0, 0.3, 0), 14, 0.05, 0.12);
        ParticleShapes.ring(sl, MUD_BUBBLE, target.position().add(0, 0.1, 0), 0.7, 10, 0.03);
        status(target, Status.MIRED, 60);
        sound(sl, target.position(), "swamp_drag", 1.0f, wobble(1.0f));
    }

    public static void earthSpiritEnd(ServerLevel sl, Vec3 spot, String tag) {
        ParticleShapes.clearModels(sl, spot, tag);
        ParticleShapes.burst(sl, MUD_CLOD, spot.add(0, 0.3, 0), 8, 0.03, 0.08);
    }

    // ---------- Goddess of the Lake

    public static final int LAKE_SPREAD = 14;

    /**
     * Goddess of the Lake: a foggy lake shimmering with light spreads over 'spot', 'radius' blocks round, for 'ticks';
     * ripples run out from its middle and three illusory figures float up out of it and sink back, one after another.
     */
    public static void goddessOfTheLake(ServerLevel sl, Vec3 spot, double radius, int ticks, String tag) {
        floor(sl, LAKE_SURFACE, spot, radius, 0xFFFFFFFF, ticks, 0f, tag, 0);
        for (int t = LAKE_SPREAD; t < ticks - 20; t += 30) Later.run(sl, t, () -> lakeRipple(sl, spot, radius));
        for (int i = 0; i < 3; i++) {
            Vec3 at = within(spot, radius * 0.55, 0);
            int start = LAKE_SPREAD + i * 40;
            int life = Math.max(30, Math.min(110, ticks - start));
            ModelFx figure = LAKE_FIGURE.color(0xC0FFFFFF).scale(1.1f).delay(start).lifetime(life).fade(14, 18).tag(tag)
                    .key(0, pose().up(-2f).alpha(0f))
                    .key(24, pose().up(0.1f).alpha(1f), Ease.OUT)
                    .during(life - 24, life, pose().up(-2f), Ease.IN);
            ParticleShapes.model(sl, figure, at, randomYaw(sl), 0f, 0f);
        }
        ParticleShapes.ring(sl, FOG, spot.add(0, 0.4, 0), radius * 0.7, 20, 0.02);
        ParticleShapes.burst(sl, LAKE_SPARK, spot.add(0, 0.5, 0), 24, 0.04, 0.12);
        sound(sl, spot, "lake", 1.2f, 1.0f);
    }

    /** One ripple running out over the lake (goddessOfTheLake plays them; call it for more). */
    public static void lakeRipple(ServerLevel sl, Vec3 spot, double radius) {
        ModelFx ring = RIPPLE_RING.color(0xC0E8F4FF).lifetime(30)
                .key(0, pose().scale(0.5f))
                .key(30, pose().scale((float) (radius * 2)), Ease.OUT)
                .during(0, 30, pose().alpha(0f), Ease.IN);
        ParticleShapes.model(sl, ring, spot.add(0, 0.08, 0), randomYaw(sl), 0f, 0f);
        for (int k = 0; k < 4; k++) ParticleShapes.spawn(sl, LAKE_SPARK, within(spot, radius * 0.8, 0.2), Vec3.ZERO);
        sound(sl, spot, "lake_ripple", 0.6f, wobble(1.0f));
    }

    /** An enemy drawn toward the lake's middle: light ripples at its feet and its fear rises off it as mist. */
    public static void lakeDraws(ServerLevel sl, LivingEntity target, Vec3 middle) {
        ModelFx ring = RIPPLE_RING.color(0xA0C8E4FF).lifetime(14).key(0, pose().scale(0.4f)).key(14, pose().scale(2f), Ease.OUT)
                .during(0, 14, pose().alpha(0f), Ease.IN);
        ParticleShapes.model(sl, ring, target.position().add(0, 0.08, 0), randomYaw(sl), 0f, 0f);
        Vec3 way = middle.subtract(target.position()).multiply(1, 0, 1);
        if (way.lengthSqr() > 0.01) ParticleShapes.spawn(sl, LAKE_SPARK, chestOf(target), way.normalize().scale(0.08));
        status(target, Status.DRAWN, 20);
    }

    public static void lakeEnd(ServerLevel sl, Vec3 spot, String tag) {
        ParticleShapes.clearModels(sl, spot, tag);
        ParticleShapes.burst(sl, FOG, spot.add(0, 0.4, 0), 8, 0.02, 0.05);
    }

    // ---------- Pale Girl

    /** Pale Girl: a nearly illusory girl with jet-black lips clings to the bearer's back for 'ticks'; their breath frosts. */
    public static void paleGirl(ServerLevel sl, LivingEntity bearer, int ticks, String tag) {
        ModelFx girl = PALE_GIRL.color(0xD8FFFFFF).lifetime(ticks).fade(16, 16)
                .key(0, pose().up(0.6f).forward(-0.6f).alpha(0f))
                .key(16, pose().up(0f).forward(0f).alpha(1f), Ease.OUT);
        wear(sl, bearer, girl, ticks, tag);
        ParticleShapes.burst(sl, FOG.color(0x90E8F0F0), chestOf(bearer), 6, 0.01, 0.03);
        status(bearer, Status.PALE_GIRL, ticks);
        sound(sl, bearer.position(), "pale_girl", 0.9f, 1.0f);
    }

    /** The bearer shrugs off a nightmare, or someone strikes them and is chilled: frost off the one it touched. */
    public static void paleGirlChill(ServerLevel sl, LivingEntity touched) {
        ParticleShapes.burst(sl, FROST_STAR, chestOf(touched), 8, 0.02, 0.05);
        ParticleShapes.burst(sl, FOG.color(0x80E8F0F0), chestOf(touched), 3, 0.01, 0.02);
    }

    public static void paleGirlEnd(ServerLevel sl, LivingEntity bearer, String tag) {
        ParticleShapes.clearModels(sl, bearer, tag);
        statusEnd(bearer, Status.PALE_GIRL);
        ParticleShapes.burst(sl, WISP, chestOf(bearer), 5, 0.01, 0.04);
        sound(sl, bearer.position(), "pale_girl_end", 0.7f, 1.0f);
    }

    // =====================================================================================
    // Key 3: The Dead
    // =====================================================================================

    /** The tick a body has climbed out of the ground after resurrection(...) (make it a servant here). */
    public static final int RESURRECTION_RISES = 24;

    /** Resurrection, one body: the ground cracks open where it lies and bony hands claw out; it stands at RESURRECTION_RISES. */
    public static void resurrection(ServerLevel sl, Vec3 corpse) {
        floor(sl, GRAVE_CRACK, corpse, 0.9, 0xFFFFFFFF, RESURRECTION_RISES + 30, 0f, null, 0);
        ModelFx hand = SPIRIT_HAND.color(0xFFE8E4D0).scale(0.9f).lifetime(RESURRECTION_RISES + 4).fade(0, 6)
                .key(0, pose().frame(2).up(-1.1f))
                .key(10, pose().up(-0.3f).frame(0), Ease.OUT)
                .during(14, 20, pose().frame(1), Ease.IN_OUT);
        ParticleShapes.model(sl, hand, corpse, randomYaw(sl), 10f, 0f);
        ParticleShapes.burst(sl, BONE_BIT, corpse.add(0, 0.3, 0), 8, 0.04, 0.1);
        ParticleShapes.burst(sl, GRAVE_MIST, corpse.add(0, 0.2, 0), 6, 0.01, 0.03);
        sound(sl, corpse, "resurrection", 1.0f, wobble(1.0f));
    }

    /** A body stands up as a servant (or one skeleton claws out of empty ground): earth and bones off it, its eyes lit. */
    public static void rise(ServerLevel sl, LivingEntity servant) {
        ParticleShapes.burst(sl, MUD_CLOD, servant.position().add(0, 0.3, 0), 10, 0.04, 0.1);
        ParticleShapes.burst(sl, GRAVE_MIST, servant.position().add(0, 0.5, 0), 6, 0.01, 0.04);
        ParticleShapes.spawn(sl, FLAME_MOTE, headOf(servant).add(-0.12, -0.25, 0), Vec3.ZERO);
        ParticleShapes.spawn(sl, FLAME_MOTE, headOf(servant).add(0.12, -0.25, 0), Vec3.ZERO);
        sound(sl, servant.position(), "rise", 0.9f, wobble(1.0f));
    }

    /** The chant of the Language of the Dead takes this long (hold it while the target stays in sight). */
    public static final int CHANT_TICKS = 30;
    /** A spirit is pulled out of its body over this many ticks after spiritPulled(...). */
    public static final int PULL_TICKS = 16;

    /** The Language of the Dead: grave-script turns under the speaker and its letters flow from their mouth to the target. */
    public static void languageOfTheDead(ServerLevel sl, LivingEntity speaker, LivingEntity target, int ticks, String tag) {
        floor(sl, DEAD_SCRIPT, speaker.position(), 1.6, 0xE0B4F0C0, ticks + 6, 2f, tag, 0);
        Vec3 mouth = speaker.getEyePosition().subtract(0, 0.15, 0);
        for (int t = 0; t < ticks; t += 3) {
            Later.run(sl, t, () -> {
                if (!target.isAlive()) return;
                Vec3 way = chestOf(target).subtract(mouth);
                ParticleShapes.spawn(sl, GLYPH, mouth, way.scale(1.0 / 18));
            });
        }
        ParticleShapes.model(sl, DEAD_SCRIPT.color(0x90B4F0C0).scale(1.4f).lifetime(ticks + 6).fade(4, 8).spin(-3f).tag(tag),
                chestOf(target).add(0, -0.4, 0), 0f, 0f, 0f);
        sound(sl, speaker.position(), "chant", 1.0f, wobble(1.0f));
    }

    /**
     * A target's Spirit is urged out of its body: a pale figure of it is drawn toward the speaker on a cord of light.
     * whole = it is taken (it slides all the way out and back in, now the speaker's); otherwise it is half pulled out
     * and snaps back.
     */
    public static void spiritPulled(ServerLevel sl, LivingEntity speaker, LivingEntity target, boolean whole) {
        float toward = yawToward(target.position(), speaker.position());
        float far = whole ? 1.6f : 0.8f;
        ModelFx soul = SOUL_FIGURE.color(0xD0E0FFF4).scale(target.getBbHeight() * 1.05f).lifetime(PULL_TICKS + 14).fade(4, 8)
                .key(0, pose().alpha(0f))
                .key(4, pose().alpha(1f))
                .key(PULL_TICKS, pose().forward(far), Ease.OUT)
                .key(PULL_TICKS + 10, pose().forward(0f), Ease.IN);                 // and back into the body
        ParticleShapes.model(sl, soul, target.position(), toward, 0f, 0f);
        SpellFx.tether(sl, SOUL_CORD, target, speaker, PULL_TICKS);
        ParticleShapes.burst(sl, SPIRIT_MOTE, chestOf(target), 10, 0.02, 0.06);
        status(target, Status.SPIRIT_DRAWN, PULL_TICKS + 30);
        sound(sl, target.position(), "spirit_pulled", 1.0f, wobble(1.0f));
        if (whole) Later.run(sl, PULL_TICKS + 10, () -> legionJoin(sl, target));
    }

    /** Spirit Swap: the caster's spirit and a servant's trade places along a curve of light; the servant carries a faint outline. */
    public static void spiritSwap(ServerLevel sl, LivingEntity caster, LivingEntity servant, int ticks, String tag) {
        SpellFx.tether(sl, SOUL_CORD, caster, servant, 10);
        ParticleShapes.model(sl, SOUL_FIGURE.color(0xC0E0FFF4).scale(1.9f).lifetime(14).fade(2, 8)
                .key(14, pose().forward((float) caster.distanceTo(servant)), Ease.IN_OUT), caster.position(),
                yawToward(caster.position(), servant.position()), 0f, 0f);
        ParticleShapes.model(sl, SOUL_FIGURE.color(0xC0A0C8C0).scale(servant.getBbHeight()).lifetime(14).fade(2, 8)
                .key(14, pose().forward((float) caster.distanceTo(servant)), Ease.IN_OUT), servant.position(),
                yawToward(servant.position(), caster.position()), 0f, 0f);
        wear(sl, servant, SPIRIT_BODY.color(0x90C8ECE2).scale(servant.getBbHeight() / 1.8f).fade(6, 8), ticks, tag);
        status(caster, Status.SPIRIT_SWAP, ticks);
        sound(sl, caster.position(), "spirit_swap", 1.0f, 1.0f);
    }

    /** The swapped servant takes what was meant for its master: a pale flash on it. */
    public static void spiritSwapTakes(ServerLevel sl, LivingEntity servant) {
        ParticleShapes.burst(sl, SPIRIT_MOTE, chestOf(servant), 14, 0.03, 0.08);
        ParticleShapes.burst(sl, WISP, chestOf(servant), 3, 0.01, 0.03);
    }

    public static void spiritSwapEnd(ServerLevel sl, LivingEntity caster, LivingEntity servant, String tag) {
        if (servant != null) ParticleShapes.clearModels(sl, servant, tag);
        statusEnd(caster, Status.SPIRIT_SWAP);
    }

    /** Withering Wind: a cold, silent gust fills a cone 'length' blocks long, 'halfAngle' degrees each side of the look. */
    public static void witheringWind(ServerLevel sl, LivingEntity caster, double length, double halfAngle) {
        Vec3 from = caster.getEyePosition().subtract(0, 0.3, 0);
        Vec3 look = caster.getLookAngle();
        ParticleShapes.cone(sl, GREY_ASH, from, look, halfAngle * 2, (int) (length * 6), length * 0.04, length * 0.08);
        ParticleShapes.cone(sl, SNOW, from, look, halfAngle * 2, (int) (length * 3), length * 0.03, length * 0.07);
        ParticleShapes.cone(sl, FOG.color(0x50D0D0D0), from, look, halfAngle * 1.6, (int) length, length * 0.02, length * 0.05);
        for (int i = 0; i < 5; i++) {
            Vec3 dir = ParticleShapes.randomDirectionInCone(sl.getRandom(), look, halfAngle * 1.6);
            ParticleShapes.slashBetween(sl, WIND_LINE.delay(i), from.add(dir.scale(1.5)), from.add(dir.scale(length * 0.9)));
        }
        sound(sl, from, "withering_wind", 1.2f, 1.0f);
    }

    /** Something weak crumbles like snow under the wind (or anything else of the Pale Emperor's that ends a body). */
    public static void crumble(ServerLevel sl, LivingEntity body) {
        Vec3 chest = chestOf(body);
        for (int i = 0; i < 24; i++) {
            ParticleShapes.spawn(sl, SNOW.color(0xFFE8E8E8), within(body.position(), body.getBbWidth() * 0.6, body.getBbHeight() * (i / 24.0)),
                    new Vec3(0, -0.02, 0));
        }
        ParticleShapes.burst(sl, GREY_ASH, chest, 20, 0.02, 0.07);
        sound(sl, body.position(), "crumble", 1.0f, wobble(1.0f));
    }

    // =====================================================================================
    // Key 4: Underworld
    // =====================================================================================

    /** The Door's mark glows on the palm (then the palm is slammed down): DOOR_MARK_SLAMS ticks later the Door opens. */
    public static final int DOOR_MARK_SLAMS = 8;
    /** The tick the Door stands open after doorToTheUnderworld(...) (the pull starts here). */
    public static final int DOOR_OPEN = 14;

    /** The Door's mark imprinted on the caster's palm: a small glowing mark held out in front of their hand. */
    public static void doorMark(ServerLevel sl, LivingEntity caster) {
        Vec3 hand = handOf(caster, sl).add(Spells.flatLook(caster).scale(0.3));
        flash(sl, DOOR_MARK, hand, caster.getYRot() + 180f, 0xFFC8F0D0, 0.5f, DOOR_MARK_SLAMS + 4);
        ParticleShapes.burst(sl, DOOR_MARK_BIT, hand, 3, 0.01, 0.03);
        sound(sl, hand, "door_mark", 0.9f, 1.0f);
    }

    private static ModelFx doorOf(int ticks, float scale) {
        return UNDERWORLD_DOOR.scale(scale).lifetime(ticks).fade(4, 10)
                .key(0, pose().frame(0).scale(0.3f).alpha(0f))
                .key(4, pose().scale(1f).alpha(1f), Ease.OUT_BACK)                  // slammed down
                .during(4, DOOR_OPEN, pose().frame(2), Ease.OUT)                     // and swings open
                .during(ticks - 12, ticks - 2, pose().frame(0), Ease.IN);            // and shuts at the end
    }

    /**
     * The Door to the Underworld, slammed down flat at 'ground' and standing open for 'ticks': it swings open at
     * DOOR_OPEN, bloody arms, toothy tentacles and vines with baby faces reach out round it, and the air is pulled in
     * toward it (call doorPull every 10 ticks for that). battlefield = from Undying: bigger, and more reaching out.
     */
    public static void doorToTheUnderworld(ServerLevel sl, Vec3 ground, float yaw, int ticks, boolean battlefield, String tag) {
        float scale = battlefield ? 2.4f : 1.4f;
        ParticleShapes.model(sl, doorOf(ticks, scale).tag(tag), ground.add(0, 0.04, 0), yaw, 0f, 0f);
        ParticleShapes.burst(sl, DARK, ground.add(0, 0.3, 0), 14, 0.05, 0.14);
        SpellFx.shockRing(sl, ground, battlefield ? 8 : 4, 0xC0962020, 10, 0);
        int reachers = battlefield ? 8 : 4;
        for (int i = 0; i < reachers; i++) {
            float around = yaw + i * 360f / reachers + 15f;
            double angle = Math.toRadians(around);
            double out = (battlefield ? 2.6 : 1.4) + (i % 2) * 0.5;
            Vec3 at = ground.add(-Math.sin(angle) * out, 0, Math.cos(angle) * out);
            int life = Math.max(30, ticks - DOOR_OPEN);
            if (i % 3 == 0) {
                ModelFx tentacle = TOOTHY_TENTACLE.scale(battlefield ? 1.4f : 1f).delay(DOOR_OPEN + i).lifetime(life).fade(0, 8).tag(tag)
                        .key(0, pose().frame(0).up(-2f))
                        .key(10, pose().up(0f), Ease.OUT)
                        .during(10, 20, pose().frame(1), Ease.IN_OUT)
                        .during(24, 30, pose().frame(2), Ease.IN)
                        .during(30, 38, pose().frame(1), Ease.OUT)
                        .during(life - 12, life, pose().up(-2f), Ease.IN);
                ParticleShapes.model(sl, tentacle, at, around + 180f, 22.5f, 0f);
            } else if (i % 3 == 1) {
                ModelFx vine = FACE_VINE.scale(battlefield ? 1.3f : 1f).delay(DOOR_OPEN + i).lifetime(life).fade(0, 8).tag(tag)
                        .key(0, pose().up(-1.8f).roll(-10f))
                        .key(12, pose().up(0f).roll(8f), Ease.OUT)
                        .during(12, 32, pose().roll(-8f), Ease.IN_OUT)
                        .during(32, 52, pose().roll(8f), Ease.IN_OUT)
                        .during(life - 12, life, pose().up(-1.8f), Ease.IN);
                ParticleShapes.model(sl, vine, at, around, 0f, 0f);
            } else {
                Later.run(sl, DOOR_OPEN + i, () -> FerryManFx.underworldArm(sl, at, around + 180f, tag));
            }
        }
        sound(sl, ground, "door_slam", 1.5f, battlefield ? 0.85f : 1.0f);
        Later.run(sl, DOOR_OPEN, () -> sound(sl, ground, "door_suction", 1.3f, 1.0f));
        Later.run(sl, DOOR_OPEN + 2, () -> sound(sl, ground, "arms_reach", 1.2f, wobble(1.0f)));
    }

    /** The Door's pull, once (call it every 10 ticks while it stands open): dust and mist drawn in to it. */
    public static void doorPull(ServerLevel sl, Vec3 ground, double radius) {
        drawIn(sl, DARK, ground.add(0, 0.2, 0), radius, 10, radius * 0.08);
        drawIn(sl, GREY_MOTE, ground.add(0, 0.2, 0), radius * 0.7, 8, radius * 0.06);
        ParticleShapes.spiral(sl, GRAVE_MIST, ground.add(0, 0.15, 0), 3, 9, 0.5, radius * 0.5, 0.6, -0.12);
    }

    /** Someone is pulled in behind the Door: a burst of black at the Door and, for a player, the dark behind it. */
    public static void pulledIn(ServerLevel sl, LivingEntity victim, Vec3 door, int ticks) {
        ParticleShapes.burst(sl, DARK, chestOf(victim), 16, 0.03, 0.1);
        ParticleShapes.burst(sl, BLOOD_DROP, door.add(0, 0.4, 0), 8, 0.05, 0.12);
        screen(victim, "door", "behind_the_door", ticks);
        status(victim, Status.BEHIND_THE_DOOR, ticks);
        sound(sl, door, "pulled_in", 1.0f, wobble(1.0f));
    }

    /** Spat back out of the Door with its toll paid: thrown out in a spray of red mist. */
    public static void spatOut(ServerLevel sl, LivingEntity victim) {
        ParticleShapes.burst(sl, BLOOD_DROP, chestOf(victim), 14, 0.06, 0.14);
        ParticleShapes.burst(sl, DARK, chestOf(victim), 8, 0.03, 0.08);
        screenEnd(victim, "door");
        statusEnd(victim, Status.BEHIND_THE_DOOR);
        sound(sl, victim.position(), "spat_out", 1.0f, wobble(1.0f));
    }

    /** The Door shuts early: what reaches out of it sinks and it slams. */
    public static void doorEnd(ServerLevel sl, Vec3 ground, float yaw, boolean battlefield, String tag) {
        ParticleShapes.clearModels(sl, ground.add(0, 0.04, 0), tag);
        ParticleShapes.model(sl, UNDERWORLD_DOOR.scale(battlefield ? 2.4f : 1.4f).lifetime(14).fade(0, 6)
                .key(0, pose().frame(2)).during(0, 8, pose().frame(0), Ease.IN), ground.add(0, 0.04, 0), yaw, 0f, 0f);
        ParticleShapes.burst(sl, DARK, ground.add(0, 0.3, 0), 10, 0.03, 0.08);
        Later.run(sl, 8, () -> sound(sl, ground, "door_close", 1.2f, 1.0f));
    }

    /** Internal Underworld: a servant is drawn in a stream of soul light into the Door's mark on the caster's brow. */
    public static void internalStow(ServerLevel sl, LivingEntity caster, LivingEntity servant) {
        Vec3 brow = caster.getEyePosition().add(Spells.flatLook(caster).scale(0.25)).add(0, 0.15, 0);
        ParticleShapes.line(sl, SPIRIT_MOTE, chestOf(servant), brow, 4);
        ParticleShapes.burst(sl, GRAVE_MIST, chestOf(servant), 6, 0.01, 0.04);
        browMark(sl, caster, 14);
        sound(sl, caster.position(), "internal_stow", 0.9f, wobble(1.0f));
    }

    /** The stowed servants step back out where the caster aims: the mark on the brow flashes and the Door's mark opens there. */
    public static void internalUnleash(ServerLevel sl, LivingEntity caster, Vec3 spot) {
        Vec3 brow = caster.getEyePosition().add(Spells.flatLook(caster).scale(0.25)).add(0, 0.15, 0);
        browMark(sl, caster, 12);
        ParticleShapes.line(sl, SPIRIT_MOTE, brow, spot.add(0, 1, 0), 3);
        ModelFx mark = DOOR_MARK.color(0xC0C8F0D0).scale(2.4f).lifetime(24).fade(0, 12)          // the mark, lying open on the ground
                .key(0, pose().scale(0.2f).alpha(0f))
                .key(8, pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ParticleShapes.model(sl, mark, spot.add(0, 0.06, 0), caster.getYRot(), 90f, 0f);
        ParticleShapes.burst(sl, GRAVE_MIST, spot.add(0, 0.5, 0), 12, 0.02, 0.06);
        sound(sl, spot, "internal_unleash", 1.0f, 1.0f);
    }

    /**
     * The Door's mark flashing on the caster's brow. Worn on the head, so the caster does not see it in first person
     * (a mark a hand's breadth from the eyes would fill the whole screen); everyone else does.
     */
    private static void browMark(ServerLevel sl, LivingEntity caster, int ticks) {
        ModelFx mark = DOOR_MARK.color(0xFFC8F0D0).scale(0.3f).lifetime(ticks).fade(0, Math.max(2, ticks / 2))
                .key(0, pose().forward(0.3f).scale(0.3f).alpha(0f))
                .key(4, pose().scale(1.1f).alpha(1f), Ease.OUT_BACK)
                .key(ticks, pose().scale(0.9f).alpha(0f), Ease.IN);
        ParticleShapes.modelOnHead(sl, mark, caster, -0.15, 0f, 0f, 0f);
    }

    /** How many are held inside: the status picture stays while any are, with the count as a counter. */
    public static void internalUnderworld(Player caster, int held, int capacity) {
        if (held <= 0) {
            statusEnd(caster, Status.INTERNAL_UNDERWORLD);
            HudCounter.hide(caster, "pale_emperor_internal");
            return;
        }
        statusForever(caster, Status.INTERNAL_UNDERWORLD);
        HudCounter.show(caster, "pale_emperor_internal", "pale_emperor/internal_underworld", "Inside", held, capacity, 0xC9D8C5);
    }

    /** The tick the illusory arm reaches the target after deathEnvoy(...) (its pale palm shows the way before). */
    public static final int ENVOY_REACHES = 6;

    /** Death Envoy: the caster's arm turns illusory and reaches out to the target, a pale palm closing on it. */
    public static void deathEnvoy(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        Vec3 shoulder = caster.getEyePosition().subtract(0, 0.4, 0).add(Spells.rightOf(caster).scale(0.35));
        beam(sl, ENVOY_ARM, shoulder, chestOf(target), 0.5f, 0xE0FFFFFF, ENVOY_REACHES + 14, ENVOY_REACHES);
        ModelFx palm = SPIRIT_HAND.color(0xE0F0FFF8).scale(0.8f).lifetime(ENVOY_REACHES + 14).fade(0, 6)
                .key(0, pose().frame(0)).during(ENVOY_REACHES - 2, ENVOY_REACHES + 2, pose().frame(2), Ease.IN);
        Vec3 way = chestOf(target).subtract(shoulder).normalize();
        ParticleShapes.modelAlong(sl, palm, chestOf(target).subtract(way.scale(0.6)), way);
        sound(sl, caster.position(), "death_envoy", 1.0f, 1.0f);
    }

    /** The Spirit Body is torn out by the envoy's hand: a pale shape wrenched half out of the target. squashed = it is crushed. */
    public static void envoyExtract(ServerLevel sl, LivingEntity caster, LivingEntity target, boolean squashed) {
        spiritPulled(sl, caster, target, false);
        if (squashed) {
            ParticleShapes.burst(sl, SPIRIT_MOTE, chestOf(target), 30, 0.05, 0.14);
            ParticleShapes.burst(sl, GLASS, chestOf(target), 14, 0.05, 0.12);
        }
        sound(sl, target.position(), "envoy_extract", 1.0f, squashed ? 0.8f : 1.0f);
    }

    /** Sealing: a sealed ring with chains under the target and four chains of the Underworld on it, for 'ticks'. */
    public static void sealing(ServerLevel sl, LivingEntity target, int ticks, String tag) {
        Vec3 ground = target.position();
        ParticleShapes.model(sl, SEAL_SIGIL.color(0xE0E8E4D0).scale(2.6f).lifetime(ticks).fade(4, 10).spin(0.8f).tag(tag)
                .key(0, pose().scale(0.2f).alpha(0f)).key(8, pose().scale(1f).alpha(1f), Ease.OUT_BACK), ground.add(0, 0.05, 0), 0f, 0f, 0f);
        Vec3 heart = chestOf(target);
        for (int i = 0; i < 4; i++) {
            double angle = Math.toRadians(45 + i * 90);
            Vec3 from = ground.add(-Math.sin(angle) * 2.2, 0, Math.cos(angle) * 2.2);
            FerryManFx.chain(sl, from, heart.add(from.subtract(heart).normalize().scale(0.4)));
        }
        ParticleShapes.spawn(sl, PADLOCK, headOf(target).add(0, 0.3, 0), Vec3.ZERO);
        status(target, Status.SEALED, ticks);
        sound(sl, ground, "sealing", 1.1f, 1.0f);
    }

    public static void sealingEnd(ServerLevel sl, LivingEntity target, String tag) {
        ParticleShapes.clearModels(sl, target.position().add(0, 0.05, 0), tag);
        ParticleShapes.burst(sl, CHAIN_LINK, chestOf(target), 8, 0.04, 0.1);
        statusEnd(target, Status.SEALED);
    }

    /** Spirit Step: a tear opens on each side of the wall (or at both ends of the blink) and the walker slips through. */
    public static void spiritStep(ServerLevel sl, LivingEntity walker, Vec3 from, Vec3 to) {
        float yaw = yawToward(from, to);
        for (Vec3 at : List.of(from, to)) {
            ModelFx rift = SPIRIT_RIFT.scale(2.4f).lifetime(22).fade(0, 8)
                    .key(0, pose().scale(0.1f)).key(5, pose().scale(1f), Ease.OUT_BACK)
                    .during(14, 22, pose().scale(0.1f), Ease.IN);
            ParticleShapes.model(sl, rift, at, yaw, 0f, 0f);
            ParticleShapes.burst(sl, RIFT, at.add(0, 1, 0), 6, 0.02, 0.05);
            ParticleShapes.burst(sl, GRAVE_MIST, at.add(0, 1, 0), 5, 0.01, 0.03);
        }
        sound(sl, from, "spirit_step", 1.0f, 1.0f);
        sound(sl, to, "spirit_step", 0.7f, 1.1f);
    }

    // =====================================================================================
    // Key 5: Body of the Dead
    // =====================================================================================

    /** Zombie Disguise: grave rags and grey-green dead skin over the player for 'ticks'; flies of rot drift off them. */
    public static void zombieDisguise(ServerLevel sl, LivingEntity wearer, int ticks, String tag) {
        wear(sl, wearer, ZOMBIE_GUISE.fade(8, 8), ticks, tag);
        ParticleShapes.burst(sl, GRAVE_MIST, chestOf(wearer), 8, 0.01, 0.04);
        ParticleShapes.burst(sl, MUD_CLOD, chestOf(wearer), 5, 0.02, 0.05);
        status(wearer, Status.ZOMBIE_DISGUISE, ticks);
        sound(sl, wearer.position(), "zombie_disguise", 0.9f, 1.0f);
    }

    public static void zombieDisguiseEnd(ServerLevel sl, LivingEntity wearer, String tag) {
        ParticleShapes.clearModels(sl, wearer, tag);
        ParticleShapes.burst(sl, GRAVE_MIST, chestOf(wearer), 6, 0.01, 0.04);
        statusEnd(wearer, Status.ZOMBIE_DISGUISE);
    }

    /** Spirit Body: the body turns half spirit, an empty outline of light round it with a cord rising from its head. */
    public static void spiritBody(ServerLevel sl, LivingEntity wearer, int ticks, String tag) {
        wear(sl, wearer, SPIRIT_BODY.color(0xE0FFFFFF).fade(10, 10), ticks, tag);
        ParticleShapes.burst(sl, WISP, chestOf(wearer), 6, 0.01, 0.04);
        ParticleShapes.burst(sl, SPIRIT_MOTE, chestOf(wearer), 14, 0.02, 0.06);
        status(wearer, Status.SPIRIT_BODY, ticks);
        sound(sl, wearer.position(), "spirit_body", 1.0f, 1.0f);
    }

    public static void spiritBodyEnd(ServerLevel sl, LivingEntity wearer, String tag) {
        ParticleShapes.clearModels(sl, wearer, tag);
        ParticleShapes.burst(sl, SPIRIT_MOTE, chestOf(wearer), 10, 0.02, 0.05);
        statusEnd(wearer, Status.SPIRIT_BODY);
        sound(sl, wearer.position(), "spirit_body_end", 0.8f, 1.0f);
    }

    /** Reincarnation is set: a death imprint flashes over the Undying, and the ward waits for 'ticks'. */
    public static void reincarnation(ServerLevel sl, LivingEntity undying, int ticks) {
        flash(sl, DEATH_IMPRINT, headOf(undying).add(0, 0.8, 0), undying.getYRot() + 180f, 0xFFC8F0D0, 0.9f, 30);
        ParticleShapes.ring(sl, SPIRIT_MOTE, undying.position().add(0, 0.1, 0), 1.0, 14, 0.02);
        status(undying, Status.REINCARNATION, ticks);
        sound(sl, undying.position(), "reincarnation", 1.0f, 1.0f);
    }

    /**
     * The Undying dies and rises on the same spot: the ground cracks, a pillar of pale light, and the death imprint
     * with one tally mark for each rising so far ('imprints').
     */
    public static void dieAndRise(ServerLevel sl, LivingEntity undying, int imprints) {
        Vec3 ground = undying.position();
        floor(sl, GRAVE_CRACK, ground, 1.3, 0xFFFFFFFF, 50, 0f, null, 0);
        SpellFx.risingRings(sl, ground, 1.4, 3.0, 4, 0xC0C8F0D0);
        flash(sl, DEATH_IMPRINT, headOf(undying).add(0, 0.9, 0), undying.getYRot() + 180f, 0xFFE8E4D0, 1.1f, 40);
        for (int i = 0; i < Math.max(1, imprints); i++) {
            Vec3 at = headOf(undying).add(Spells.rightOf(undying).scale((i - (imprints - 1) / 2.0) * 0.35)).add(0, 0.2, 0);
            ParticleShapes.spawn(sl, TALLY, at, new Vec3(0, 0.01, 0));
        }
        ParticleShapes.burst(sl, GRAVE_MIST, ground.add(0, 0.5, 0), 14, 0.02, 0.06);
        sound(sl, ground, "die_and_rise", 1.2f, 1.0f);
    }

    /**
     * How far the Feathered Serpent has formed: HALF at Undying (coiled round its Beyonder), GROWN at Ferryman (5 blocks),
     * COMPLETE at Death Consul (8 blocks), CROWNED at Pale Emperor (it coils, and grows wings and a crown).
     */
    public enum SerpentStage { HALF, GROWN, COMPLETE, CROWNED }

    /** The tick the serpent has fully formed after featheredSerpent(...). */
    public static final int SERPENT_FORMED = 30;

    /**
     * Feathered Serpent: the Mythical Creature Form coils round the Beyonder for 'ticks' (GiantForm makes them bigger;
     * the model is sized to match). It hisses now and then on its own; serpentHiss(...) plays one more.
     */
    public static void featheredSerpent(ServerLevel sl, LivingEntity beyonder, SerpentStage stage, int ticks, String tag) {
        ParticleShapes.clearModels(sl, beyonder, tag);
        float grown = Math.max(0.5f, beyonder.getBbHeight() / 1.8f);                       // bigger with GiantForm
        ModelFx body;
        if (stage == SerpentStage.HALF || stage == SerpentStage.GROWN) {
            float size = (stage == SerpentStage.HALF ? 1.5f : 2.8f) * grown;
            body = SERPENT_HALF.scale(size).lifetime(ticks).fade(6, 14)
                    .key(0, pose().scale(0.3f).alpha(0f).spin(-180f))
                    .key(SERPENT_FORMED, pose().scale(1f).alpha(1f).spin(0f), Ease.OUT);
            for (int t = SERPENT_FORMED + 30; t + 20 < ticks; t += 70) {                   // it rears and hisses now and then
                body = body.during(t, t + 8, pose().frame(1), Ease.OUT).during(t + 14, t + 24, pose().frame(0), Ease.IN_OUT);
            }
        } else {
            float size = 2.7f * grown;
            body = SERPENT.scale(size).lifetime(ticks).fade(6, 14)
                    .key(0, pose().scale(0.3f).alpha(0f).up(-2f))
                    .key(SERPENT_FORMED, pose().scale(1f).alpha(1f).up(0f), Ease.OUT);
            for (int t = SERPENT_FORMED + 30; t + 30 < ticks; t += 80) {
                body = body.during(t, t + 10, pose().frame(1), Ease.OUT)
                        .during(t + 10, t + 16, pose().frame(2), Ease.OUT)
                        .during(t + 20, t + 32, pose().frame(0), Ease.IN_OUT);
            }
            if (stage == SerpentStage.CROWNED) {
                ParticleShapes.modelOnTurning(sl, SERPENT_COIL.scale(2.4f * grown).lifetime(ticks).fade(10, 14).spin(0.6f).tag(tag),
                        beyonder, Vec3.ZERO, 0f, 0f, 0f);
                FerryManFx.wings(sl, beyonder, ticks, tag + "_wings");
                FerryManFx.crown(sl, beyonder, ticks, tag + "_crown");
            }
        }
        ParticleShapes.modelOnTurning(sl, body.tag(tag), beyonder, Vec3.ZERO, 0f, 0f, 0f);
        ParticleShapes.burst(sl, SCALE, chestOf(beyonder), 20, 0.04, 0.12);
        ParticleShapes.burst(sl, FEATHER, chestOf(beyonder).add(0, 0.6, 0), 14, 0.03, 0.08);
        ParticleShapes.burst(sl, FLAME_MOTE, headOf(beyonder), 8, 0.02, 0.05);
        status(beyonder, Status.FEATHERED_SERPENT, ticks);
        sound(sl, beyonder.position(), "serpent_form", 1.4f, stage == SerpentStage.HALF ? 1.1f : 0.9f);
    }

    /** One who looks at the serpent within 8 blocks starts to rot: grey ash and dark scales of rot off it. */
    public static void serpentGaze(ServerLevel sl, LivingEntity looker) {
        ParticleShapes.burst(sl, GREY_ASH, chestOf(looker), 5, 0.01, 0.04);
        ParticleShapes.spawn(sl, GRAVE_MIST, chestOf(looker), Vec3.ZERO);
    }

    public static void serpentHiss(ServerLevel sl, LivingEntity beyonder) {
        ParticleShapes.burst(sl, FLAME_MOTE, headOf(beyonder).add(0, 1, 0), 6, 0.03, 0.08);
        sound(sl, beyonder.position(), "serpent_hiss", 1.2f, wobble(1.0f));
    }

    /** The form ends: scales and feathers shed and fall. aftermath = the Beyonder is left weak (status for 'weakTicks'). */
    public static void featheredSerpentEnd(ServerLevel sl, LivingEntity beyonder, boolean aftermath, int weakTicks, String tag) {
        ParticleShapes.clearModels(sl, beyonder, tag);
        FerryManFx.foldWings(sl, beyonder, tag + "_wings");
        FerryManFx.takeCrown(sl, beyonder, tag + "_crown");
        ParticleShapes.burst(sl, SCALE, chestOf(beyonder), 26, 0.05, 0.14);
        ParticleShapes.burst(sl, FEATHER, chestOf(beyonder).add(0, 0.8, 0), 18, 0.03, 0.08);
        statusEnd(beyonder, Status.FEATHERED_SERPENT);
        if (aftermath) status(beyonder, Status.SERPENT_AFTERMATH, weakTicks);
        sound(sl, beyonder.position(), "serpent_end", 1.0f, 1.0f);
    }

    // =====================================================================================
    // Key 6: Death
    // =====================================================================================

    /** Ferryman's Gaze: the eyes turn bottomless for 'ticks', a black eye over the brow and dark drifting off it. */
    public static void ferrymansGaze(ServerLevel sl, LivingEntity ferryman, int ticks, String tag) {
        ModelFx eyes = BOTTOMLESS_EYE.scale(0.6f).lifetime(ticks).fade(6, 8).tag(tag)
                .key(0, pose().scale(0.2f).alpha(0f))
                .key(8, pose().scale(1f).alpha(1f), Ease.OUT);
        ParticleShapes.modelOnHead(sl, eyes, ferryman, -0.25, 0f, 0f, 0f);
        ParticleShapes.burst(sl, DARK, ferryman.getEyePosition(), 10, 0.01, 0.04);
        status(ferryman, Status.FERRYMANS_GAZE, ticks);
        sound(sl, ferryman.position(), "ferrymans_gaze", 1.2f, 1.0f);
    }

    /** One looked at withers (call it each second): grey ash and a faint dark line from the eyes. */
    public static void gazeWithers(ServerLevel sl, LivingEntity ferryman, LivingEntity target) {
        withering(sl, target);
        ParticleShapes.slashBetween(sl, GAZE_LINE, ferryman.getEyePosition(), target.getEyePosition());
    }

    /** One who looked back meets the bottomless eyes: a black line between their eyes and the light goes out of theirs. */
    public static void gazeMet(ServerLevel sl, LivingEntity ferryman, LivingEntity victim) {
        ParticleShapes.slashBetween(sl, GAZE_LINE.width(0.12f).lifetime(16), ferryman.getEyePosition(), victim.getEyePosition());
        ParticleShapes.burst(sl, DARK, victim.getEyePosition(), 12, 0.02, 0.06);
        ParticleShapes.burst(sl, GREY_ASH, chestOf(victim), 10, 0.02, 0.06);
        status(victim, Status.MET_THE_GAZE, 40);
        sound(sl, victim.position(), "gaze_met", 1.0f, wobble(1.0f));
    }

    public static void ferrymansGazeEnd(ServerLevel sl, LivingEntity ferryman, String tag) {
        ParticleShapes.clearModels(sl, ferryman, tag);
        statusEnd(ferryman, Status.FERRYMANS_GAZE);
    }

    /** Hands of the Ferryman, the left hand: Death comes closer. One small imprint over the target per touch ('touches'). */
    public static void handLeft(ServerLevel sl, LivingEntity ferryman, LivingEntity target, int touches, int ticks) {
        Vec3 way = chestOf(target).subtract(handOf(ferryman, sl));
        ModelFx hand = FERRYMAN_HAND_LEFT.scale(0.9f).lifetime(18).fade(0, 6)
                .key(0, pose().forward(-0.6f).alpha(0f)).key(5, pose().forward(0f).alpha(1f), Ease.OUT);
        ParticleShapes.modelAlong(sl, hand.pivot(8, 8, 8), chestOf(target).subtract(way.normalize().scale(0.5)), way);
        ParticleShapes.burst(sl, GREY_ASH, chestOf(target), 10, 0.02, 0.06);
        SpellFx.overHead(sl, target, DEATH_IMPRINT.color(0xE0C8C8C8).scale(0.3f).lifetime(ticks).fade(4, 8), Math.min(3, touches),
                "pe_fx_death_near");
        status(target, Status.DEATH_NEAR, ticks);
        sound(sl, target.position(), "hand_left", 1.0f, 1.0f - Math.min(3, touches) * 0.06f);
    }

    /** The third touch: Death claims the target. A great toll, its spirit dragged down into the ground. */
    public static void claimed(ServerLevel sl, LivingEntity target) {
        ParticleShapes.clearModels(sl, target, "pe_fx_death_near");
        ModelFx soul = SOUL_FIGURE.color(0xC0C8C8C8).scale(target.getBbHeight()).lifetime(22).fade(0, 8)
                .key(22, pose().up(-2f), Ease.IN);
        ParticleShapes.model(sl, soul, target.position(), randomYaw(sl), 0f, 0f);
        floor(sl, DEATH_CIRCLE, target.position(), 1.2, 0xE0E8E4D0, 30, 4f, null, 0);
        ParticleShapes.burst(sl, DARK, chestOf(target), 20, 0.03, 0.1);
        statusEnd(target, Status.DEATH_NEAR);
        sound(sl, target.position(), "claimed", 1.3f, 1.0f);
    }

    /** Hands of the Ferryman, the right hand: Death is reversed. A pale hand over the healed, ash rising back into them. */
    public static void handRight(ServerLevel sl, LivingEntity healed) {
        ModelFx hand = FERRYMAN_HAND_RIGHT.scale(0.9f).lifetime(26).fade(4, 10)
                .key(0, pose().up(0.6f).alpha(0f).pitch(90f)).key(8, pose().up(0f).alpha(1f), Ease.OUT);
        ParticleShapes.model(sl, hand, headOf(healed).add(0, 0.7, 0), healed.getYRot(), 0f, 0f);
        for (int i = 0; i < 12; i++) {
            ParticleShapes.spawn(sl, FLAME_MOTE, within(healed.position(), 1.0, 0.1), new Vec3(0, 0.06, 0));
        }
        SpellFx.risingRings(sl, healed.position(), 0.9, 2.0, 3, 0xC0F2F6EE);
        sound(sl, healed.position(), "hand_right", 1.0f, 1.0f);
    }

    /** A servant that fell in the last 10 seconds stands up whole again. */
    public static void servantRestored(ServerLevel sl, LivingEntity servant) {
        handRight(sl, servant);
        rise(sl, servant);
    }

    /** The boat leaves after this many ticks and arrives at FERRY_ARRIVES. */
    public static final int FERRY_LEAVES = 10;
    public static final int FERRY_ARRIVES = 30;

    /**
     * Ferry Across the Styx: a pool of the Styx opens at 'from' and the pale boat slides out of it, carries its
     * passengers off at FERRY_LEAVES and comes out at 'to' at FERRY_ARRIVES, where another pool opens. Both pools stay
     * 'poolTicks'. Passengers that are players see the black water round them on the way.
     */
    public static void ferryAcrossTheStyx(ServerLevel sl, Vec3 from, Vec3 to, List<? extends LivingEntity> passengers,
                                          int poolTicks, String tag) {
        float yaw = yawToward(from, to);
        styxPool(sl, from, 3.0, poolTicks, tag);
        ModelFx leave = STYX_BOAT.scale(1.1f).lifetime(FERRY_LEAVES + 12).fade(4, 8)
                .key(0, pose().up(-1.2f).alpha(0f))
                .key(8, pose().up(-0.15f).alpha(1f), Ease.OUT)
                .during(FERRY_LEAVES, FERRY_LEAVES + 12, pose().forward(3f).up(-1.2f), Ease.IN);
        ParticleShapes.model(sl, leave, from, yaw, 0f, 0f);
        for (LivingEntity p : passengers) screen(p, "styx", "styx_crossing", FERRY_ARRIVES - FERRY_LEAVES + 6);
        sound(sl, from, "styx_boat", 1.2f, 1.0f);
        Later.run(sl, FERRY_LEAVES, () -> sound(sl, from, "styx_crossing", 1.0f, 1.0f));
        Later.run(sl, FERRY_ARRIVES - 10, () -> {
            styxPool(sl, to, 3.0, poolTicks, tag);
            ModelFx arrive = STYX_BOAT.scale(1.1f).lifetime(34).fade(0, 12)
                    .key(0, pose().forward(-3f).up(-1.2f).alpha(0f))
                    .key(10, pose().forward(0f).up(-0.15f).alpha(1f), Ease.OUT)
                    .during(22, 34, pose().up(-1.2f), Ease.IN);
            ParticleShapes.model(sl, arrive, to, yaw, 0f, 0f);
            sound(sl, to, "styx_boat", 1.0f, 1.05f);
        });
    }

    /** A pool of the River Styx 'radius' blocks round 'ground' for 'ticks': black-green water, drowned faces drifting under it. */
    public static void styxPool(ServerLevel sl, Vec3 ground, double radius, int ticks, String tag) {
        floor(sl, STYX_POOL, ground, radius, 0xFFFFFFFF, ticks, 0.15f, tag, 0);
        ParticleShapes.burst(sl, STYX_MIST, ground.add(0, 0.3, 0), 10, 0.02, 0.06);
        ParticleShapes.burst(sl, STYX_DROP, ground.add(0, 0.3, 0), 12, 0.06, 0.14);
        sound(sl, ground, "styx_pool", 0.9f, wobble(1.0f));
    }

    public static void styxPoolEnd(ServerLevel sl, Vec3 ground, String tag) {
        ParticleShapes.clearModels(sl, ground.add(0, 0.05, 0), tag);
        ParticleShapes.burst(sl, STYX_MIST, ground.add(0, 0.3, 0), 6, 0.01, 0.04);
    }

    /**
     * Absolute Death: all vitality stripped from a sphere 'radius' blocks round 'center' for 'ticks': the death circle
     * under it, a shell of dark motes (absoluteDeathPulse every 20 ticks) and life draining out of the air.
     */
    public static void absoluteDeath(ServerLevel sl, Vec3 center, Vec3 ground, double radius, int ticks, String tag) {
        floor(sl, DEATH_CIRCLE, ground, radius, 0xE0E8E4D0, ticks, 0.4f, tag, 0);
        drawIn(sl, FLAME_MOTE.color(0xFFB4F0C0), center, radius, 30, radius * 0.07);
        SpellFx.closingRing(sl, ground, radius, 0xC0101010, 14, 0);
        absoluteDeathPulse(sl, center, radius);
        sound(sl, center, "absolute_death", 1.5f, 1.0f);
    }

    /** The sphere's edge, once (call it every 20 ticks while it holds). */
    public static void absoluteDeathPulse(ServerLevel sl, Vec3 center, double radius) {
        ParticleShapes.sphere(sl, DOMAIN_MIST, center, radius, (int) (radius * 10));
        ParticleShapes.sphere(sl, GREY_MOTE, center, radius * 0.95, (int) (radius * 6));
    }

    public static void absoluteDeathEnd(ServerLevel sl, Vec3 ground, String tag) {
        ParticleShapes.clearModels(sl, ground.add(0, 0.05, 0), tag);
    }

    /**
     * Nation of the Dead: a city of the dead rises round the Consul, 'radius' blocks, for 'ticks': its great circle on
     * the ground, the grey skyline of the necropolis at the edge, fog and tolling bells.
     */
    public static void nationOfTheDead(ServerLevel sl, Vec3 center, double radius, int ticks, String tag) {
        floor(sl, NATION_CIRCLE, center, radius, 0xC0C9D8C5, ticks, 0.1f, tag, 0);
        float w = (float) (radius * 2);
        float height = (float) Math.min(14, radius * 0.5);
        ModelFx city = NECROPOLIS.scale(w, height, w).lifetime(ticks).fade(0, 20).tag(tag)
                .key(0, pose().up(-height).alpha(0f))
                .key(40, pose().up(0f).alpha(1f), Ease.OUT);
        ParticleShapes.model(sl, city, center, randomYaw(sl), 0f, 0f);
        ParticleShapes.ring(sl, FOG.color(0x80B4BEB4), center.add(0, 0.5, 0), radius * 0.9, 40, -0.03);
        SpellFx.shockRing(sl, center, radius, 0xC0C9D8C5, 24, 0);
        sound(sl, center, "nation_of_the_dead", 2.0f, 1.0f);
    }

    /** A weak thing dies at once inside the Nation and rises as a servant. */
    public static void nationRise(ServerLevel sl, LivingEntity risen) {
        crumble(sl, risen);
        Later.run(sl, 8, () -> rise(sl, risen));
    }

    public static void nationEnd(ServerLevel sl, Vec3 center, double radius, String tag) {
        ParticleShapes.clearModels(sl, center.add(0, 0.05, 0), tag);
        ParticleShapes.clearModels(sl, center, tag);
        ParticleShapes.ring(sl, FOG.color(0x80B4BEB4), center.add(0, 0.5, 0), radius * 0.8, 24, 0.03);
        sound(sl, center, "nation_end", 1.5f, 1.0f);
    }

    /** The tick the pale-white flame has reached the end of its cone. */
    public static final int FLAME_REACHES = 8;

    /**
     * Pale-White Flame: the Consul spits pale-white flame in a cone 'length' blocks long, 'halfAngle' degrees each
     * side. serpent = from the Feathered Serpent's jaws (bigger and brighter).
     */
    public static void paleWhiteFlame(ServerLevel sl, LivingEntity consul, double length, double halfAngle, boolean serpent) {
        Vec3 mouth = consul.getEyePosition().subtract(0, 0.2, 0).add(consul.getLookAngle().scale(0.5));
        Vec3 look = consul.getLookAngle();
        ParticleShapes.cone(sl, FLAME_TONGUE, mouth, look, halfAngle * 2, (int) (length * 8), length / FLAME_REACHES * 0.6,
                length / FLAME_REACHES * 1.1);
        ParticleShapes.cone(sl, FLAME_MOTE, mouth, look, halfAngle * 2, (int) (length * 5), length / FLAME_REACHES * 0.5,
                length / FLAME_REACHES);
        int columns = serpent ? 7 : 5;
        for (int i = 1; i <= columns; i++) {                                            // walls of flame racing out
            double along = length * i / (columns + 1);
            int delay = (int) (FLAME_REACHES * (double) i / columns);
            Vec3 at = mouth.add(look.scale(along)).subtract(0, 1.2, 0);
            float size = (float) (0.8 + along * Math.tan(Math.toRadians(halfAngle)) * 0.6);
            ModelFx tongue = PALE_FLAME.scale(size).delay(delay).lifetime(14).fade(0, 8)
                    .key(0, pose().scale(0.3f)).key(4, pose().scale(1f), Ease.OUT);
            ParticleShapes.model(sl, tongue, at, randomYaw(sl), 0f, 0f);
        }
        sound(sl, mouth, "pale_flame", serpent ? 2.0f : 1.4f, serpent ? 0.85f : 1.0f);
    }

    /** Something caught in the flame: white fire licking off it. */
    public static void flameStruck(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, FLAME_TONGUE, chestOf(target), 8, 0.03, 0.08);
        ParticleShapes.burst(sl, GREY_ASH, chestOf(target), 6, 0.02, 0.05);
    }

    /** The pale fire left on the ground 'radius' round 'ground' for 'ticks' (it hurts and gives Pallor; nothing burns). */
    public static void paleFire(ServerLevel sl, Vec3 ground, double radius, int ticks, String tag) {
        int count = (int) Math.max(4, Math.min(14, radius * radius * 1.2));
        for (int i = 0; i < count; i++) {
            Vec3 at = within(ground, radius * 0.85, 0.02);
            float size = 0.9f + ThreadLocalRandom.current().nextFloat() * 0.9f;
            ModelFx flame = PALE_FLAME.scale(size).delay(i % 6).lifetime(ticks).fade(6, 12).tag(tag)
                    .key(0, pose().scale(0.2f)).key(8, pose().scale(1f), Ease.OUT);
            ParticleShapes.model(sl, flame, at, randomYaw(sl), 0f, 0f);
        }
        floor(sl, PALE_FLOOR, ground, radius, 0xA0E8F4EC, ticks, 0f, tag, 0);
        sound(sl, ground, "pale_fire", 1.0f, 1.0f);
    }

    public static void paleFireEnd(ServerLevel sl, Vec3 ground, String tag) {
        ParticleShapes.clearModels(sl, ground, tag);
        ParticleShapes.clearModels(sl, ground.add(0, 0.05, 0), tag);
    }

    /**
     * King of the Dead: the crown of the dead settles on the Consul, the king's sigil under them, for 'ticks'; the fresh
     * dead round them rise (rise(...) for each) and two Death Knights climb out (deathKnightRises).
     */
    public static void kingOfTheDead(ServerLevel sl, LivingEntity king, int ticks, String tag) {
        floor(sl, KING_SIGIL, king.position(), 2.6, 0xE0E8E4D0, ticks, 0.5f, tag, 0);
        FerryManFx.crown(sl, king, ticks, tag + "_crown");
        SpellFx.shockRing(sl, king.position(), 12, 0xC0E8E4D0, 20, 0);
        ParticleShapes.burst(sl, SKULL, chestOf(king), 10, 0.04, 0.1);
        status(king, Status.KING_OF_THE_DEAD, ticks);
        sound(sl, king.position(), "king_of_the_dead", 2.0f, 1.0f);
    }

    /** A servant under the King: a pale rune circle at its feet while the boon holds. */
    public static void kingMark(ServerLevel sl, LivingEntity servant, int ticks, String tag) {
        SpellFx.circleUnder(sl, servant, 0.8, 0xB0B4F0C0, ticks, tag);
    }

    public static final int KNIGHT_RISES = 30;

    /** A Death Knight climbs out of a small Door at 'ground' and stands at KNIGHT_RISES (put its construct there then). */
    public static void deathKnightRises(ServerLevel sl, Vec3 ground, float yaw) {
        ParticleShapes.model(sl, doorOf(KNIGHT_RISES + 16, 0.9f), ground.add(0, 0.04, 0), yaw, 0f, 0f);
        ModelFx knight = DEATH_KNIGHT.lifetime(KNIGHT_RISES + 2).fade(0, 2)
                .key(0, pose().up(-2.6f).alpha(0f))
                .key(DOOR_OPEN, pose().up(-2.4f).alpha(1f))
                .key(KNIGHT_RISES, pose().up(0f), Ease.OUT);
        ParticleShapes.model(sl, knight, ground, yaw, 0f, 0f);
        Later.run(sl, DOOR_OPEN, () -> sound(sl, ground, "death_knight", 1.2f, 1.0f));
    }

    /** The Death Knight's look worn by its construct for 'ticks' (its sword raised, at rest). */
    public static void deathKnight(ServerLevel sl, LivingEntity construct, int ticks, String tag) {
        wear(sl, construct, DEATH_KNIGHT.scale(construct.getBbHeight() / 2.5f).fade(0, 10), ticks, tag);
    }

    /** The Death Knight strikes: its look swings the greatsword down, then goes on for 'ticksLeft'. */
    public static void deathKnightStrike(ServerLevel sl, LivingEntity construct, int ticksLeft, String tag) {
        ModelFx swing = DEATH_KNIGHT.scale(construct.getBbHeight() / 2.5f).lifetime(Math.max(12, ticksLeft)).fade(0, 10)
                .key(0, pose().frame(0)).key(4, pose().frame(1), Ease.IN).key(12, pose().frame(0), Ease.IN_OUT);
        wear(sl, construct, swing, Math.max(12, ticksLeft), tag);
        ParticleShapes.burst(sl, FLAME_MOTE, chestOf(construct).add(Spells.flatLook(construct)), 6, 0.04, 0.1);
    }

    /** A Styx Servant rises out of a pool of the Styx at 'ground', standing at KNIGHT_RISES. */
    public static void styxServantRises(ServerLevel sl, Vec3 ground, float yaw, String tag) {
        styxPool(sl, ground, 1.8, KNIGHT_RISES + 20, tag);
        ModelFx servant = STYX_SERVANT.lifetime(KNIGHT_RISES + 2).fade(0, 2)
                .key(0, pose().up(-3.2f).alpha(0f))
                .key(6, pose().alpha(1f))
                .key(KNIGHT_RISES, pose().up(0f), Ease.OUT);
        ParticleShapes.model(sl, servant, ground, yaw, 0f, 0f);
        sound(sl, ground, "styx_servant", 1.2f, 1.0f);
    }

    /** The Styx Servant's look worn by its construct for 'ticks'. */
    public static void styxServant(ServerLevel sl, LivingEntity construct, int ticks, String tag) {
        wear(sl, construct, STYX_SERVANT.scale(construct.getBbHeight() / 3f).fade(0, 10), ticks, tag);
    }

    /** The Styx Servant's gaze withers what it looks at: a dark line from its pale eyes. */
    public static void styxServantGaze(ServerLevel sl, LivingEntity servant, LivingEntity target) {
        ParticleShapes.slashBetween(sl, GAZE_LINE.color(0xA0103626).core(0xE0B4F0C0), servant.getEyePosition(), target.getEyePosition());
        withering(sl, target);
    }

    // =====================================================================================
    // Key 7: Pale Emperor
    // =====================================================================================

    /** The pale line shows for this many ticks before the Decree fires. */
    public static final int DECREE_WARN = 4;

    /** The warning: a thin, faint pale line along the Emperor's look, from 'from' to 'to' (where a wall stops it). */
    public static void decreeWarn(ServerLevel sl, Vec3 from, Vec3 to) {
        beam(sl, DECREE_LINE, from, to, 0.12f, 0x80FFFFFF, DECREE_WARN + 2, 1);
        sound(sl, from, "decree_warn", 0.8f, 1.0f);
    }

    /** The Death Decree fires: the line burns bright and wide, grave-script along it, and whatever stands on it dies. */
    public static void decree(ServerLevel sl, Vec3 from, Vec3 to) {
        beam(sl, DECREE_LINE, from, to, 0.7f, 0xFFFFFFFF, 16, 1);
        ParticleShapes.line(sl, GLYPH, from, to, 1.5);
        ParticleShapes.line(sl, FLAME_MOTE, from, to, 3);
        sound(sl, from, "decree", 1.8f, 1.0f);
    }

    /** One struck by the Decree: a death imprint flashes over it and grey ash bursts from it. */
    public static void decreeStruck(ServerLevel sl, LivingEntity target) {
        flash(sl, DEATH_IMPRINT, headOf(target).add(0, 0.6, 0), randomYaw(sl), 0xFFF2F6EE, 0.9f, 20);
        ParticleShapes.burst(sl, GREY_ASH, chestOf(target), 16, 0.03, 0.09);
    }

    /**
     * Pale World: a world devoid of color 'radius' blocks round 'center' for 'ticks': a dome of grey haze with ash
     * drifting through it over a grey floor. The color draining from those inside is Pallor's (pallor(...)).
     */
    public static void paleWorld(ServerLevel sl, Vec3 center, double radius, int ticks, String tag) {
        float w = (float) (radius * 2);
        ModelFx dome = PALE_DOME.scale(w).lifetime(ticks).fade(0, 20).tag(tag)
                .key(0, pose().scale(0.05f).alpha(0f))
                .key(24, pose().scale(1f).alpha(1f), Ease.OUT);
        ParticleShapes.model(sl, dome, center, randomYaw(sl), 0f, 0f);
        floor(sl, PALE_FLOOR, center, radius, 0xFFFFFFFF, ticks, 0f, tag, 6);
        SpellFx.shockRing(sl, center, radius, 0xC0D0D0D0, 24, 0);
        ParticleShapes.ring(sl, GREY_ASH, center.add(0, 3, 0), radius * 0.7, 40, 0.02);
        sound(sl, center, "pale_world", 2.0f, 1.0f);
    }

    public static void paleWorldEnd(ServerLevel sl, Vec3 center, String tag) {
        ParticleShapes.clearModels(sl, center, tag);
        ParticleShapes.clearModels(sl, center.add(0, 0.05, 0), tag);
        sound(sl, center, "pale_world_end", 1.5f, 1.0f);
    }

    /** The tick the spirit is in the Emperor's hand after soulControl(...). */
    public static final int SOUL_TAKEN = 24;

    /**
     * Soul Control: the target's Spirit Body is drawn up out of it to the Emperor's raised hand. taken = it becomes
     * theirs (it goes back down into the body, joined to the Legion); otherwise the body collapses, the spirit snaps
     * back half torn, and the target is left in chaos.
     */
    public static void soulControl(ServerLevel sl, LivingEntity emperor, LivingEntity target, boolean taken) {
        Vec3 hand = emperor.getEyePosition().add(0, 0.6, 0).add(Spells.flatLook(emperor).scale(0.4));
        float facing = yawToward(target.position(), emperor.position());
        ModelFx soul = SOUL_FIGURE.color(0xE0E0FFF4).scale(target.getBbHeight()).lifetime(SOUL_TAKEN + 18).fade(4, 10)
                .key(0, pose().alpha(0f))
                .key(6, pose().alpha(1f).up(0.3f))
                .key(SOUL_TAKEN, pose().up(1.6f), Ease.OUT)
                .key(SOUL_TAKEN + 12, pose().up(0f), Ease.IN);
        ParticleShapes.model(sl, soul, target.position(), facing, 0f, 0f);
        // a great spirit hand reaches down over the target and closes on the spirit as it comes up (not on the Emperor:
        // a hand over your own head would hang in your face in first person)
        ModelFx grab = SPIRIT_HAND.color(0xE0F0F0F0).scale(1.3f).lifetime(SOUL_TAKEN + 14).fade(0, 8)
                .key(0, pose().frame(0).up(1.2f).alpha(0f))
                .key(10, pose().up(0f).alpha(1f), Ease.OUT)
                .during(SOUL_TAKEN - 6, SOUL_TAKEN, pose().frame(2), Ease.IN);
        ParticleShapes.model(sl, grab, target.position().add(0, target.getBbHeight() + 2.7, 0), facing, 180f, 0f);
        SpellFx.tether(sl, SOUL_CORD, target, emperor, SOUL_TAKEN);
        status(target, Status.SPIRIT_DRAWN, SOUL_TAKEN + 20);
        sound(sl, target.position(), "soul_control", 1.3f, 1.0f);
        Later.run(sl, SOUL_TAKEN + 12, () -> {
            if (!target.isAlive()) return;
            if (taken) {
                legionJoin(sl, target);
            } else {
                ParticleShapes.burst(sl, GREY_MOTE, headOf(target), 14, 0.03, 0.08);
                ParticleShapes.burst(sl, SPIRIT_MOTE, chestOf(target), 10, 0.04, 0.1);
            }
        });
        ParticleShapes.burst(sl, SPIRIT_MOTE, hand, 6, 0.01, 0.03);
    }

    /** The tick the Feather Seal's symbols reach their targets and fuse, after featherSeal(...). */
    public static final int FEATHER_SEAL_FUSES = 30;
    private static final int FEATHER_SEAL_DRAWN = 16;

    /**
     * Feather Seal: the Emperor draws a symbol in light (bird = a long-feathered bird, otherwise a coiled Feathered
     * Serpent); the light round each target is drawn in, then a copy of the symbol flies to each and fuses at
     * FEATHER_SEAL_FUSES.
     */
    public static void featherSeal(ServerLevel sl, LivingEntity emperor, List<? extends LivingEntity> targets, boolean bird) {
        ModelFx symbol = bird ? FEATHER_SEAL_BIRD : FEATHER_SEAL_SERPENT;
        Vec3 front = emperor.getEyePosition().add(Spells.flatLook(emperor).scale(1.6));
        ModelFx drawn = symbol.color(0xFFFFFFFF).scale(1.8f).lifetime(FEATHER_SEAL_DRAWN + 6).fade(0, 6)
                .key(0, pose().scale(0.2f).alpha(0f).spin(-90f))
                .key(FEATHER_SEAL_DRAWN, pose().scale(1f).alpha(1f).spin(0f), Ease.OUT);
        ParticleShapes.model(sl, drawn, front, emperor.getYRot() + 180f, 0f, 0f);
        ParticleShapes.burst(sl, FEATHER, front, 10, 0.03, 0.08);
        for (LivingEntity t : targets) {
            drawIn(sl, DARK, chestOf(t), 2.5, 10, 0.12);                                         // the light round it absorbed
            Later.run(sl, FEATHER_SEAL_DRAWN, () -> {
                if (!t.isAlive()) return;
                SpellFx.homing(sl, symbol.color(0xFFFFFFFF).scale(0.8f).lifetime(FEATHER_SEAL_FUSES - FEATHER_SEAL_DRAWN + 6)
                        .fade(0, 4).spin(12f), front, t, FEATHER_SEAL_FUSES - FEATHER_SEAL_DRAWN);
            });
        }
        sound(sl, emperor.position(), "feather_seal_draw", 1.2f, 1.0f);
    }

    /** The symbol fused: it stands round the sealed one, turning, for 'ticks' (it gains Pallor each second meanwhile). */
    public static void featherSealed(ServerLevel sl, LivingEntity target, boolean bird, int ticks, String tag) {
        ModelFx symbol = (bird ? FEATHER_SEAL_BIRD : FEATHER_SEAL_SERPENT).color(0xD0FFFFFF).scale(target.getBbHeight() * 1.2f)
                .lifetime(ticks).fade(4, 10).spin(2f).tag(tag);
        ParticleShapes.modelOn(sl, symbol, target, new Vec3(0, target.getBbHeight() * 0.55, 0), 0f, 0f, 0f);
        ParticleShapes.burst(sl, FEATHER, chestOf(target), 12, 0.03, 0.08);
        status(target, Status.FEATHER_SEALED, ticks);
        sound(sl, target.position(), "feather_seal_fuse", 1.1f, 1.0f);
    }

    public static void featherSealEnd(ServerLevel sl, LivingEntity target, String tag) {
        ParticleShapes.clearModels(sl, target, tag);
        ParticleShapes.burst(sl, FEATHER, chestOf(target), 8, 0.03, 0.08);
        statusEnd(target, Status.FEATHER_SEALED);
    }

    /** Pale Death: everything borrowed and kept alive ends. A broken ring round the target bursts outward like glass. */
    public static void paleDeath(ServerLevel sl, LivingEntity target) {
        ModelFx ring = PALE_DEATH_RING.color(0xFFF2F6EE).lifetime(16)
                .key(0, pose().scale(1.2f))
                .key(16, pose().scale(5f), Ease.OUT)
                .during(4, 16, pose().alpha(0f), Ease.IN);
        ParticleShapes.model(sl, ring, target.position().add(0, 0.06, 0), randomYaw(sl), 0f, 0f);
        ParticleShapes.model(sl, ring.scale(0.8f), chestOf(target), randomYaw(sl), -90f, 0f);
        ParticleShapes.burst(sl, GLASS, chestOf(target), 24, 0.05, 0.16);
        sound(sl, target.position(), "pale_death", 1.4f, 1.0f);
    }

    /** A summon, marionette or clone dies with its maker under Pale Death: it goes pale and comes apart. */
    public static void unmade(ServerLevel sl, LivingEntity thing) {
        ParticleShapes.burst(sl, GLASS, chestOf(thing), 12, 0.04, 0.1);
        ParticleShapes.burst(sl, GREY_ASH, chestOf(thing), 12, 0.02, 0.06);
    }

    /** Eternal Sleep: a closed eye under a crescent sinks over the sleeper; a player's eyes close (screen_eternal_sleep). */
    public static void eternalSleep(ServerLevel sl, LivingEntity sleeper, int ticks, String tag) {
        ModelFx sigil = SLEEP_SIGIL.color(0xE0E6E6EE).scale(1.1f).lifetime(ticks).fade(10, 14).tag(tag)
                .key(0, pose().up(1.2f).alpha(0f))
                .key(20, pose().up(0f).alpha(1f), Ease.OUT);
        ParticleShapes.modelOn(sl, sigil, sleeper, new Vec3(0, sleeper.getBbHeight() + 0.7, 0), 0f, 0f, 0f);
        for (int t = 0; t < Math.min(ticks, 200); t += 20) {
            Later.run(sl, t, () -> {
                if (sleeper.isAlive()) ParticleShapes.spawn(sl, SLEEP, headOf(sleeper), new Vec3(0.01, 0.02, 0));
            });
        }
        screen(sleeper, "sleep", "eternal_sleep", ticks);
        status(sleeper, Status.ETERNAL_SLEEP, ticks);
        sound(sl, sleeper.position(), "eternal_sleep", 1.4f, 1.0f);
    }

    public static void eternalSleepEnd(ServerLevel sl, LivingEntity sleeper, String tag) {
        ParticleShapes.clearModels(sl, sleeper, tag);
        screenEnd(sleeper, "sleep");
        statusEnd(sleeper, Status.ETERNAL_SLEEP);
    }

    /**
     * Endpoint: the final destination of all things, 'radius' blocks round the Death for 'ticks': a great circle whose
     * lines all run in to an hourglass, turning slowly inward, and motes drawn in to it (endpointPulse every 20 ticks).
     */
    public static void endpoint(ServerLevel sl, Vec3 center, double radius, int ticks, String tag) {
        floor(sl, ENDPOINT_CIRCLE, center, radius, 0xC0E8E8E8, ticks, -0.3f, tag, 0);
        SpellFx.closingRing(sl, center, radius, 0xC0E8E8E8, 20, 0);
        endpointPulse(sl, center, radius);
        sound(sl, center, "endpoint", 2.0f, 1.0f);
    }

    /** The Endpoint's pull, once (every 20 ticks while it holds). */
    public static void endpointPulse(ServerLevel sl, Vec3 center, double radius) {
        ParticleShapes.spiral(sl, GREY_MOTE, center.add(0, 0.2, 0), 4, (int) (radius * 3), 1.0, radius, 0.7, -0.15);
        drawIn(sl, GREY_ASH, center, radius, (int) (radius * 1.5), radius * 0.05);
    }

    /** A mob that died inside the Endpoint rises as a servant. */
    public static void endpointRise(ServerLevel sl, LivingEntity risen) {
        rise(sl, risen);
        sound(sl, risen.position(), "endpoint_rise", 0.9f, wobble(1.0f));
    }

    public static void endpointEnd(ServerLevel sl, Vec3 center, String tag) {
        ParticleShapes.clearModels(sl, center.add(0, 0.05, 0), tag);
        ParticleShapes.burst(sl, GREY_MOTE, center.add(0, 0.5, 0), 20, 0.04, 0.1);
    }

    /**
     * Cycle of Reincarnation: the Death opens their own Cycle: a feathered serpent swallowing its tail turns under them,
     * and each ally in 'allies' gets a small Door's mark over their head for 'ticks' (cycleMark).
     */
    public static void cycleOfReincarnation(ServerLevel sl, LivingEntity death, List<? extends LivingEntity> allies, int ticks, String tag) {
        floor(sl, CYCLE_WHEEL, death.position(), 3.0, 0xFFE8E4D0, 80, 1.2f, null, 0);
        SpellFx.shockRing(sl, death.position(), 48, 0x90C8F0D0, 30, 0);
        for (LivingEntity ally : allies) {
            ParticleShapes.line(sl, SPIRIT_MOTE, chestOf(death), chestOf(ally), 1.5);
            cycleMark(sl, ally, ticks, tag);
        }
        sound(sl, death.position(), "cycle", 2.0f, 1.0f);
    }

    /** The small Door's mark an ally in the Cycle carries over their head. */
    public static void cycleMark(ServerLevel sl, LivingEntity ally, int ticks, String tag) {
        SpellFx.overHead(sl, ally, DOOR_MARK.color(0xC0C8F0D0).scale(0.28f).lifetime(ticks).fade(6, 10).spin(2f), 1, tag);
        status(ally, Status.CYCLE, ticks);
    }

    /** The tick a carried-back ally rises after cycleReturn(...) (5 seconds). */
    public static final int CYCLE_RISES = 100;

    /** An ally who would have died is carried back through the Underworld to a Door at the Death's feet. */
    public static void cycleReturn(ServerLevel sl, LivingEntity ally, Vec3 door, float yaw) {
        ParticleShapes.burst(sl, SPIRIT_MOTE, chestOf(ally), 20, 0.04, 0.1);
        ParticleShapes.model(sl, doorOf(CYCLE_RISES + 20, 0.8f), door.add(0, 0.04, 0), yaw, 0f, 0f);
        ParticleShapes.line(sl, SPIRIT_MOTE, chestOf(ally), door.add(0, 0.5, 0), 1.5);
        statusEnd(ally, Status.CYCLE);
        sound(sl, door, "cycle_return", 1.2f, 1.0f);
    }

    /** The ally steps out of the Door, alive. */
    public static void cycleRise(ServerLevel sl, LivingEntity ally) {
        SpellFx.risingRings(sl, ally.position(), 1.0, 2.2, 3, 0xC0C8F0D0);
        ParticleShapes.burst(sl, FLAME_MOTE, chestOf(ally), 16, 0.03, 0.08);
        ParticleShapes.burst(sl, GRAVE_MIST, ally.position().add(0, 0.5, 0), 8, 0.02, 0.05);
    }

    // =====================================================================================
    // Passives
    // =====================================================================================

    /** Gatekeeper's Senses: something starts hunting the Gatekeeper from out of sight; a chime only they hear, from there. */
    public static void huntedChime(ServerPlayer gatekeeper, Vec3 hunterAt) {
        soundFor(gatekeeper, hunterAt, "hunted_chime", 0.9f, 1.0f);
        lineFor(gatekeeper, MARK_DOT.color(0xC0C9D8C5).endColor(0x00C9D8C5).lifetime(14, 0), gatekeeper.getEyePosition(),
                gatekeeper.getEyePosition().add(hunterAt.subtract(gatekeeper.getEyePosition()).normalize().scale(2.5)), 4.0);
    }

    /** Undying: a blow that would kill leaves the Beyonder on one heart; their heart stops a moment and starts again. */
    public static void undying(ServerLevel sl, LivingEntity undying) {
        ParticleShapes.ring(sl, GREY_MOTE, undying.position().add(0, 0.1, 0), 1.2, 18, 0.06);
        ParticleShapes.burst(sl, SPIRIT_MOTE, chestOf(undying), 12, 0.02, 0.06);
        flash(sl, DEATH_IMPRINT, headOf(undying).add(0, 0.6, 0), undying.getYRot() + 180f, 0xC0C8C8C8, 0.7f, 18);
        sound(sl, undying.position(), "undying", 1.1f, 1.0f);
    }

    /** Source of the Undead: something died near the Death and its body lies free to raise: pale wisps over the spot. */
    public static void freshDead(ServerLevel sl, Vec3 at) {
        ParticleShapes.burst(sl, WISP, at.add(0, 0.4, 0), 4, 0.01, 0.03);
        ParticleShapes.spawn(sl, SKULL.color(0xC0B4F0C0), at.add(0, 0.8, 0), new Vec3(0, 0.02, 0));
    }
}
