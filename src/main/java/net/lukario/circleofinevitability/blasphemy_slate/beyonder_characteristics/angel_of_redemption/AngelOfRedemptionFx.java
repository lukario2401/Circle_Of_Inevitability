package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/**
 * How the Angel Of Redemption (Circle of Inevitability) pathway looks and sounds: every model, picture and icon the
 * design doc calls for, its own particles and sounds, and the shared looks the ability code builds from. Visual (and
 * audible) only: nothing here hurts, loops or binds anyone.
 * See docs/pathways/angel_of_redemption/ANGEL_OF_REDEMPTION.md, "Models and icons" and "Particles and sounds".
 *
 * ---------- See and hear them in game ----------
 *   /angelofredemptionfx all             every model one after another
 *   /angelofredemptionfx circle_ring     just that one (press TAB after /angelofredemptionfx for the names)
 *   /angelofredemptionfx particles       every particle in a row, then the shared looks
 *   /angelofredemptionfx sound loop      one of the sounds (TAB lists them); /angelofredemptionfx sounds plays them all
 *
 * ---------- What is where ----------
 *   Key 1 Dance        DANCE_SPIRIT, DANCE_RING, SPIRIT_WALL + SPIRIT_WALL_FLOOR, MEMORY_GLIMPSE; the THORN_SIGIL on the chest
 *   Key 2 Rituals      TULIP_BUNDLE, GRAY_AMBER, ANIMAL_HIDE, LUCK_HALO
 *   Key 3 Contracts    CONTRACT_BOOK (3 frames), CONTRACT_QUILL, FATE_GLYPHS
 *   Key 4 Endurance    COMPRESSION_CORE (3 frames), ERUPT_RING, and the Mythical Form (giant(...), Form)
 *   Key 5 Fate         fragment(Fragment.X), RIVER_OF_FATE (3 frames), FATE_SYMBOL, FIXED_FATE_LINE
 *   Key 6 Circle       CIRCLE_RING, CIRCLE_OF_PLACE + CIRCLE_WALL, LOOP_ARROW, DESTINED_FATE, TRINITY_BEADS
 *   Key 7 Trinity      SUFFERING_LEDGER (3 frames), PAST_SELF, FALSE_CAUSE, HOLY_PILLAR, REDEMPTION_BELL,
 *                      INEVITABLE_CROWN + INEVITABLE_SEAL, GREAT_CYCLE
 *   Icons              icon("summoning_dance"), WHEEL_ICONS, Fragment.X.icon(), PATHWAY_ICON
 *   Particles          THORN, SIGIL, PETAL, TULIP, BEAD, LOOP, THREAD, DROP, SHARD, script(), SEAL, SCRAP, SPIRIT,
 *                      CLOVER, CRACK, MEMORY, CLOCK, BELL, RIPPLE, MARK, MOTE, HOLY_MOTE, ASH
 *   Sounds             sound(sl, at, "loop", volume, pitch), soundFor(player, ...): names in ModSounds.ANGEL_OF_REDEMPTION
 *   Shared looks       thornBurst, petals, beadRing, loopBack, fateStream, scriptRise, spiritSwirl, holyColumn,
 *                      shards, cracks, memories, ripples, motes, bells (each key's own looks are at the bottom of its
 *                      class, under "Looks and sounds")
 *
 * The models are in models/model_fx/eternal_aeon/ (each JSON's "credit" gives its size and pivot), the icons in
 * textures/gui/eternal_aeon/, the particles in textures/particle/fx/eternal_aeon/ (particles.py) and the sounds in
 * sounds/eternal_aeon/ (sounds.py and sounds_fate.py). Run tools/model_gen/eternal_aeon/generate.py to remake them all.
 *
 * To add a model: draw it in tools/model_gen/eternal_aeon/models.py (or pictures.py), run generate.py, add a
 * constant here and a line in AngelOfRedemptionFxGallery. A particle: draw it in particles.py, run it, add a
 * ParticleFx constant here (and to the gallery's particle row). A sound: an s_ function and a subtitle in sounds.py
 * (keys 1-3) or sounds_fate.py (keys 4-7), run sounds.py, add its name to ModSounds.ANGEL_OF_REDEMPTION.
 */
public final class AngelOfRedemptionFx {

    private AngelOfRedemptionFx() {}

    // =====================================================================================
    // Colors (ARGB)
    // =====================================================================================

    /** The Pathway's own color: slate ash. */
    public static final int PATHWAY_COLOR = 0xFF8C93A8;
    public static final int THORN_BLACK = 0xFF1A161F;
    public static final int GRAY_AMBER = 0xFFA8916B;
    /** Every Destined Fate wears it. */
    public static final int TULIP_CRIMSON = 0xFFC2324B;
    public static final int SLATE_LIGHT = 0xFFDCE2F4;
    public static final int LUCK_GOLD = 0xFFF0C860;
    public static final int MISFORTUNE_RED = 0xFFA84A44;
    public static final int LOVE_PINK = 0xFFF49AC0;
    public static final int HOLY_GOLD = 0xFFFFF0C0;
    public static final int SEPIA = 0xFFC4A87E;
    /** The River of Fate. */
    public static final int RIVER_BLUE = 0xFF9FB4E0;
    public static final int PAPER = 0xFFEDE6D6;
    public static final int CLOVER_GREEN = 0xFF6FCF6A;

    private static final String M = "eternal_aeon/";

    // =====================================================================================
    // Box models (bottom pivots unless said otherwise; 16 pixels = 1 block at scale 1)
    // =====================================================================================

    // ---------- key 1: Dance
    public static final ModelFx DANCE_SPIRIT = ModelFx.of(M + "dance_spirit").glow().unshaded().seeThrough();
    // ---------- key 2: Ritual Spells
    public static final ModelFx TULIP_BUNDLE = ModelFx.of(M + "tulip_bundle");
    public static final ModelFx GRAY_AMBER_LUMP = ModelFx.of(M + "gray_amber");
    public static final ModelFx ANIMAL_HIDE = ModelFx.of(M + "animal_hide");
    // ---------- key 3: Contract Book (frame 0 shut .. 2 open)
    public static final ModelFx CONTRACT_BOOK = ModelFx.of(M + "contract_book").frames(3).smooth().pivot(8, 2, 8);
    public static final ModelFx CONTRACT_QUILL = ModelFx.of(M + "contract_quill");
    // ---------- key 4: Endurance (frame 0 loose .. 2 crushed)
    public static final ModelFx COMPRESSION_CORE = ModelFx.of(M + "compression_core").frames(3).smooth().pivot(8, 8, 8).glow();
    // ---------- key 5: River of Fate
    public static final ModelFx RIVER_OF_FATE = ModelFx.of(M + "river_of_fate").frames(3).pivot(8, 0, 24)
            .glow().unshaded().seeThrough();
    // ---------- key 6: The Circle
    public static final ModelFx CIRCLE_RING = ModelFx.of(M + "circle_ring").glow();
    public static final ModelFx TRINITY_BEADS = ModelFx.of(M + "trinity_beads").glow();
    public static final ModelFx INEVITABLE_CROWN = ModelFx.of(M + "inevitable_crown").glow();
    // ---------- key 7: Past, Present, Future
    public static final ModelFx SUFFERING_LEDGER = ModelFx.of(M + "suffering_ledger").frames(3).smooth().pivot(8, 2, 8);
    public static final ModelFx PAST_SELF = ModelFx.of(M + "past_self").glow().seeThrough();
    public static final ModelFx HOLY_PILLAR = ModelFx.of(M + "holy_pillar").glow().unshaded().seeThrough();
    public static final ModelFx REDEMPTION_BELL = ModelFx.of(M + "redemption_bell").pivot(8, 14, 8).glow();

    // =====================================================================================
    // Pictures (standing ones are pivoted at their middle, flat ones lie on the ground, 1 block wide at scale 1)
    // =====================================================================================

    public static final ModelFx THORN_SIGIL = ModelFx.of(M + "thorn_sigil").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx FATE_GLYPHS = ModelFx.of(M + "fate_glyphs").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx LOOP_ARROW = ModelFx.of(M + "loop_arrow").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx DESTINED_FATE = ModelFx.of(M + "destined_fate").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx FALSE_CAUSE = ModelFx.of(M + "false_cause").pivot(8, 8, 8).glow().unshaded().seeThrough();
    public static final ModelFx MEMORY_GLIMPSE = ModelFx.of(M + "memory_glimpse").pivot(8, 8, 8).glow().unshaded().seeThrough();
    // ---------- flat
    public static final ModelFx DANCE_RING = ModelFx.of(M + "dance_ring").glow().unshaded().seeThrough();
    public static final ModelFx SPIRIT_WALL_FLOOR = ModelFx.of(M + "spirit_wall_floor").glow().unshaded().seeThrough();
    public static final ModelFx LUCK_HALO = ModelFx.of(M + "luck_halo").glow().unshaded().seeThrough();
    public static final ModelFx ERUPT_RING = ModelFx.of(M + "erupt_ring").glow().unshaded().seeThrough();
    public static final ModelFx FATE_SYMBOL = ModelFx.of(M + "fate_symbol").glow().unshaded().seeThrough();
    public static final ModelFx CIRCLE_OF_PLACE = ModelFx.of(M + "circle_of_place").glow().unshaded().seeThrough();
    public static final ModelFx GREAT_CYCLE = ModelFx.of(M + "great_cycle").glow().unshaded().seeThrough();
    public static final ModelFx INEVITABLE_SEAL = ModelFx.of(M + "inevitable_seal").glow().unshaded().seeThrough();
    // ---------- walls round a zone (1 block across at scale 1: .scale(2r, height, 2r))
    public static final ModelFx SPIRIT_WALL = ModelFx.of(M + "spirit_wall").glow().unshaded().seeThrough();
    public static final ModelFx CIRCLE_WALL = ModelFx.of(M + "circle_wall").glow().unshaded().seeThrough();
    // ---------- a line from one point to another (modelAlong, .scale(width, length, width))
    public static final ModelFx FIXED_FATE_LINE = ModelFx.of(M + "fixed_fate_line").glow().unshaded().seeThrough();

    // =====================================================================================
    // Fate Fragments and the Mythical Creature Form
    // =====================================================================================

    /** The six kinds of Fate Fragment: each has its crystal model and its body-slot icon. */
    public enum Fragment {
        FORTUNE, MISFORTUNE, YOUTH, FLIGHT, VIGOR, DEATH;

        private final ModelFx model = ModelFx.of(M + "fate_fragment_" + name().toLowerCase(Locale.ROOT)).glow();

        public ModelFx model() { return model; }

        /** textures/gui/eternal_aeon/fragment_<kind>.png */
        public String icon() { return AngelOfRedemptionFx.icon("fragment_" + name().toLowerCase(Locale.ROOT)); }

        /** The color its particles take (shards, streams). */
        public int color() {
            return switch (this) {
                case FORTUNE -> LUCK_GOLD;
                case MISFORTUNE -> MISFORTUNE_RED;
                case YOUTH -> 0xFF9AE6A8;
                case FLIGHT -> 0xFFC4E8FF;
                case VIGOR -> 0xFFF0905A;
                case DEATH -> 0xFF6E6A7C;
            };
        }
    }

    /** The Mythical Creature Form's shapes, by the Sequence that unlocks them. */
    public enum Form {
        INCOMPLETE("giant_incomplete", 4), SINNER("giant_sinner", 2), REDEMPTION("giant_redemption", 1), AEON("giant_aeon", 0);

        private final ModelFx model;
        public final int sequence;

        Form(String file, int sequence) {
            this.model = ModelFx.of(M + file).pivot(8, -16, 8).glow();
            this.sequence = sequence;
        }

        public ModelFx model() { return model; }

        /** The strongest shape a Beyonder of this Sequence takes (Sequence 3 still wears the incomplete one). */
        public static Form forSequence(int sequence) {
            if (sequence <= 0) return AEON;
            if (sequence == 1) return REDEMPTION;
            if (sequence == 2) return SINNER;
            return INCOMPLETE;
        }
    }

    // =====================================================================================
    // Icons (textures/gui/eternal_aeon/<name>.png, drawn by tools/model_gen/eternal_aeon/icons.py)
    // =====================================================================================

    static final String WHEEL = "eternal_aeon/";
    public static final String PATHWAY_ICON = "pathway_icons/eternal_aeon";

    public static String icon(String name) {
        return WHEEL + name;
    }

    /** Every wheel entry's icon, in the order of the design doc (keys 1 to 7). "contract" is the Contract rows'. */
    public static final List<String> WHEEL_ICONS = List.of(
            "summoning_dance", "borrowed_power", "enigmatic_dance", "wall_of_spirituality", "memory_dance", "rhythm_step",
            "read_luck", "prophecy_spell", "misfortune_gift", "animal_hide", "substitution", "exorcism",
            "sign_a_contract", "annul_a_contract", "contract",
            "endure", "mental_compression", "strength_compression", "erupt", "mythical_form",
            "fate_observation", "fate_appropriation", "fate_exchange", "magnified_fate", "fate_ritual",
            "circle_of_self", "circle_of_another", "circle_of_place", "close_the_circle", "present_state",
            "reenactment", "return_to_the_past", "sins_come_due", "false_cause", "fixed_fate", "a_new_possibility",
            "through_the_river", "it_is_inevitable", "the_great_cycle", "every_suffering");

    // =====================================================================================
    // Small helpers the ability code can call
    // =====================================================================================

    private static ModelFx.Pose pose() {
        return ModelFx.pose();
    }

    /** A tag of its own for one cast of a look: tagFor("circle"). */
    public static String tagFor(String name) {
        return "ea_fx_" + name + "_" + java.util.UUID.randomUUID();
    }

    /** A standing picture flashed at a spot facing a yaw: pops up, then fades. */
    public static void flash(ServerLevel sl, ModelFx picture, Vec3 at, float yaw, int color, float size, int ticks) {
        ModelFx one = picture.color(color).scale(size).lifetime(ticks).fade(0, Math.max(2, ticks / 2))
                .key(0, pose().scale(0.3f).alpha(0f))
                .key(4, pose().scale(1.1f).alpha(1f), Ease.OUT_BACK)
                .key(ticks, pose().scale(0.9f).alpha(0f), Ease.IN);
        ParticleShapes.model(sl, one, at, yaw, 0f, 0f);
    }

    /** A flat picture on the ground, 'radius' blocks out, opening and turning slowly for 'ticks'. */
    public static void floor(ServerLevel sl, ModelFx picture, Vec3 ground, double radius, int color, int ticks, float spin, String tag) {
        ModelFx one = picture.color(color).scale((float) (radius * 2.0)).lifetime(ticks)
                .fade(0, Math.min(14, ticks / 2)).spin(spin)
                .key(0, pose().scale(0.2f).alpha(0f))
                .key(10, pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        if (tag != null) one = one.tag(tag);
        ParticleShapes.model(sl, one, ground.add(0, 0.05, 0), 0f, 0f, 0f);
    }

    /** A model worn by an entity for 'ticks' under 'tag' (what was worn under that tag before is taken off). */
    public static void wear(ServerLevel sl, Entity entity, ModelFx model, Vec3 offset, int ticks, String tag) {
        ParticleShapes.clearModels(sl, entity, tag);
        if (ticks <= 0) return;
        ParticleShapes.modelOnTurning(sl, model.lifetime(ticks).tag(tag), entity, offset, 0f, 0f, 0f);
    }

    /** A model played through its frames (0 to the last) over 'ticks', at a spot facing a yaw. */
    public static void unfold(ServerLevel sl, ModelFx model, Vec3 at, float yaw, float scale, int open, int ticks) {
        ModelFx one = model.scale(scale).lifetime(ticks).fade(4, 8)
                .key(0, pose().frame(0f))
                .key(open, pose().frame(model.frameCount() - 1f), Ease.OUT);
        ParticleShapes.model(sl, one, at, yaw, 0f, 0f);
    }

    /** The black thorn sigil glowing on an entity's chest (dances, a fated target). */
    public static void sigilOnChest(ServerLevel sl, Entity entity, int ticks, String tag) {
        ModelFx sigil = THORN_SIGIL.scale(0.45f).fade(4, 8).key(0, pose().forward(0.32f));
        wear(sl, entity, sigil, new Vec3(0, entity.getBbHeight() * 0.68, 0), ticks, tag);
    }

    /** A Circle drawn round an entity: the thorn hoop at its waist, sized to it, turning slowly. */
    public static void circleRound(ServerLevel sl, Entity entity, int ticks, String tag) {
        float size = (float) Math.max(0.6, entity.getBbWidth() * 1.2);
        ModelFx ring = CIRCLE_RING.scale(size).fade(6, 10).spin(1.5f)
                .key(0, pose().scale(0.2f)).key(10, pose().scale(1f), Ease.OUT_BACK);
        ParticleShapes.clearModels(sl, entity, tag);
        ParticleShapes.modelOn(sl, ring.lifetime(ticks).tag(tag), entity, new Vec3(0, entity.getBbHeight() * 0.45, 0), 0f, 0f, 0f);
    }

    /** A Fate Fragment floating over a spot, turning. */
    public static void fragment(ServerLevel sl, Fragment kind, Vec3 at, int ticks) {
        ModelFx shard = kind.model().scale(0.8f).lifetime(ticks).fade(4, 8).spin(3f)
                .during(0, ticks, pose().up(0.4f), Ease.IN_OUT);
        ParticleShapes.model(sl, shard, at, 0f, 0f, 0f);
    }

    /** The Mythical Creature Form worn by an entity, sized by its height (it grows with GiantForm). */
    public static void giant(ServerLevel sl, Entity entity, Form form, int ticks, String tag) {
        float size = entity.getBbHeight() / 1.8f;
        ModelFx body = form.model().scale(size).fade(10, 10);
        if (form == Form.AEON) body = body.spin(0.5f);
        wear(sl, entity, body, Vec3.ZERO, ticks, tag);
    }

    /** The River of Fate flowing out behind an entity. */
    public static void river(ServerLevel sl, Entity entity, int ticks, String tag) {
        ModelFx ribbon = RIVER_OF_FATE.fade(6, 10).during(0, ticks, pose().frame(2f));
        wear(sl, entity, ribbon, new Vec3(0, 0.05, 0), ticks, tag);
    }

    /** A line of fate from one point to another (Fixed Fate), 'width' blocks wide. */
    public static void fateLine(ServerLevel sl, Vec3 from, Vec3 to, float width, int color, int ticks) {
        Vec3 way = to.subtract(from);
        float length = (float) Math.max(0.1, way.length());
        ModelFx one = FIXED_FATE_LINE.color(color).scale(width, length, width).lifetime(ticks).fade(0, Math.max(2, ticks / 3))
                .key(0, pose().scale(0.05f)).key(6, pose().scale(1f), Ease.OUT);
        ParticleShapes.modelAlong(sl, one, from, way);
    }

    // =====================================================================================
    // Particles (textures/particle/fx/eternal_aeon/, drawn by tools/model_gen/eternal_aeon/particles.py)
    // Each is a ready look; .color(...), .size(...), .lifetime(...) make variants (every method returns a copy).
    // =====================================================================================

    private static final String P = "fx/eternal_aeon/";

    /** A black thorn flung out, falling (thornBurst). */
    public static final ParticleFx THORN = ParticleFx.of(P + "thorn").color(THORN_BLACK).endColor(0x401A161F)
            .size(0.13f).endSize(0.09f).sizeRandom(0.3f).lifetime(18, 10).gravity(0.4f).friction(0.92f).spin(16f).randomRotation();
    /** The thorn sigil, small and glowing: the pathway's mark flaring up. */
    public static final ParticleFx SIGIL = ParticleFx.of(P + "thorn_sigil").color(TULIP_CRIMSON).endColor(0x00C2324B)
            .size(0.2f).endSize(0.34f).lifetime(18, 6).friction(0.8f).glow();
    /** A tulip petal drifting down, tumbling. */
    public static final ParticleFx PETAL = ParticleFx.of(P + "petal_0", P + "petal_1", P + "petal_0", P + "petal_1",
                    P + "petal_0", P + "petal_1").color(TULIP_CRIMSON).endColor(0x80C2324B)
            .size(0.11f).sizeRandom(0.3f).lifetime(50, 25).gravity(0.035f).friction(0.95f).spin(5f).randomRotation();
    /** A tulip head, floating up and fading (rites that need a tulip). */
    public static final ParticleFx TULIP = ParticleFx.of(P + "tulip").color(TULIP_CRIMSON).endColor(0x00C2324B)
            .size(0.16f).endSize(0.12f).lifetime(30, 10).gravity(-0.012f).friction(0.9f);
    /** A prayer bead. */
    public static final ParticleFx BEAD = ParticleFx.of(P + "bead").color(SLATE_LIGHT).endColor(0x00DCE2F4)
            .size(0.07f).lifetime(22, 6).friction(0.82f).glow();
    /** A loop arrow turning backwards (time running back). */
    public static final ParticleFx LOOP = ParticleFx.of(P + "loop").color(SLATE_LIGHT).endColor(0x008C93A8)
            .size(0.26f).endSize(0.06f).lifetime(18, 6).friction(0.86f).spin(-20f).glow().randomRotation();
    /** A thread of the River of Fate. */
    public static final ParticleFx THREAD = ParticleFx.of(P + "fate_thread").color(RIVER_BLUE).endColor(0x009FB4E0)
            .size(0.22f).sizeRandom(0.3f).lifetime(22, 8).friction(0.9f).glow().randomRotation();
    /** A drop of the River of Fate. */
    public static final ParticleFx DROP = ParticleFx.of(P + "fate_drop").color(RIVER_BLUE).endColor(0x409FB4E0)
            .size(0.075f).sizeRandom(0.3f).lifetime(20, 10).gravity(0.06f).friction(0.94f).glow();
    /** A crystal shard: a Fate Fragment (tint it with Fragment.color()). */
    public static final ParticleFx SHARD = ParticleFx.of(P + "shard").color(0xFFFFFFFF).endColor(0x00FFFFFF)
            .size(0.1f).sizeRandom(0.35f).lifetime(20, 10).gravity(0.15f).friction(0.9f).spin(12f).glow().randomRotation();
    /** The wax seal of a signed Contract. */
    public static final ParticleFx SEAL = ParticleFx.of(P + "seal").color(TULIP_CRIMSON).endColor(0x00C2324B)
            .size(0.3f).endSize(0.16f).lifetime(26).friction(0.7f);
    /** A torn scrap of paper. */
    public static final ParticleFx SCRAP = ParticleFx.of(P + "scrap").color(PAPER).endColor(0x00EDE6D6)
            .size(0.09f).sizeRandom(0.3f).lifetime(30, 12).gravity(0.12f).friction(0.93f).spin(10f).randomRotation();
    /** A spirit wisp rising. */
    public static final ParticleFx SPIRIT = ParticleFx.of(P + "spirit_0", P + "spirit_1", P + "spirit_0", P + "spirit_1")
            .color(0xC8DCE2F4).endColor(0x00DCE2F4).size(0.24f).endSize(0.16f).sizeRandom(0.2f)
            .lifetime(30, 12).gravity(-0.025f).friction(0.9f).glow();
    /** A four-leaf clover: good luck. */
    public static final ParticleFx CLOVER = ParticleFx.of(P + "clover").color(CLOVER_GREEN).endColor(0x00F0C860)
            .size(0.1f).lifetime(26, 10).gravity(-0.015f).friction(0.9f).spin(4f).glow().randomRotation();
    /** A crack of misfortune, a snap, something breaking. */
    public static final ParticleFx CRACK = ParticleFx.of(P + "crack").color(MISFORTUNE_RED).endColor(0x00A84A44)
            .size(0.14f).endSize(0.24f).lifetime(12, 6).glow().randomRotation();
    /** A memory: a small sepia photograph drifting up. */
    public static final ParticleFx MEMORY = ParticleFx.of(P + "memory").color(SEPIA).endColor(0x00C4A87E)
            .size(0.13f).sizeRandom(0.2f).lifetime(40, 14).gravity(-0.012f).friction(0.92f).spin(2f).randomRotation();
    /** A clock face whose hands run back. */
    public static final ParticleFx CLOCK = ParticleFx.of(P + "clock").color(SLATE_LIGHT).endColor(0x00DCE2F4)
            .size(0.18f).lifetime(24, 6).friction(0.85f).spin(-24f).glow();
    /** A tiny bell (ankle bells, tolls). */
    public static final ParticleFx BELL = ParticleFx.of(P + "bell").color(HOLY_GOLD).endColor(0x00FFF0C0)
            .size(0.09f).lifetime(18, 8).gravity(-0.01f).friction(0.88f).glow();
    /** A ring of light that grows while it fades. */
    public static final ParticleFx RIPPLE = ParticleFx.of(P + "ripple").color(SLATE_LIGHT).endColor(0x00DCE2F4)
            .size(0.12f).endSize(1.1f).lifetime(16, 4).friction(1f).glow();
    /** The end mark: a thorny X (an end named). */
    public static final ParticleFx MARK = ParticleFx.of(P + "mark").color(TULIP_CRIMSON).endColor(0x00C2324B)
            .size(0.3f).endSize(0.2f).lifetime(30).glow();
    /** A small glowing mote of slate light (the shared fx/glow). */
    public static final ParticleFx MOTE = ParticleFx.of("fx/glow").color(SLATE_LIGHT).endColor(0x008C93A8)
            .size(0.07f).endSize(0.02f).sizeRandom(0.4f).lifetime(22, 10).gravity(-0.012f).friction(0.92f).glow();
    /** A holy spark (the shared fx/sparkle). */
    public static final ParticleFx HOLY_MOTE = ParticleFx.of("fx/sparkle").color(HOLY_GOLD).endColor(0x00FFF0C0)
            .size(0.1f).endSize(0.03f).sizeRandom(0.3f).lifetime(24, 12).gravity(-0.03f).friction(0.94f).glow().randomRotation();
    /** Ash falling (the shared fx/ash). */
    public static final ParticleFx ASH = ParticleFx.of("fx/ash").color(0xFF55505E).endColor(0x0055505E)
            .size(0.06f).sizeRandom(0.4f).lifetime(30, 14).gravity(0.03f).friction(0.95f).randomRotation();

    private static final ParticleFx[] SCRIPTS = {
            ParticleFx.of(P + "script_0"), ParticleFx.of(P + "script_1"), ParticleFx.of(P + "script_2")};

    /** One letter of the contract script, chosen at random, rising and fading in 'color'. */
    public static ParticleFx script(RandomSource random, int color) {
        return SCRIPTS[random.nextInt(SCRIPTS.length)].color(color).endColor(color & 0x00FFFFFF)
                .size(0.1f).sizeRandom(0.2f).lifetime(30, 12).gravity(-0.02f).friction(0.9f).glow();
    }

    // =====================================================================================
    // Sounds (sounds/eternal_aeon/, made by tools/model_gen/eternal_aeon/sounds.py; names in ModSounds.ANGEL_OF_REDEMPTION)
    // =====================================================================================

    /** One of the pathway's own sounds at a spot, heard by everyone near. Pitch gets a small random wobble. */
    public static void sound(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        sl.playSound(null, at.x, at.y, at.z, ModSounds.angelOfRedemption(name), SoundSource.PLAYERS, volume,
                pitch * (0.96f + sl.getRandom().nextFloat() * 0.08f));
    }

    /** The same at an entity, at full volume and its own pitch. */
    public static void sound(ServerLevel sl, Entity at, String name) {
        sound(sl, at.position(), name, 1f, 1f);
    }

    /** Only this player hears it, where they stand (readings, visions, their own counters). */
    public static void soundFor(ServerPlayer player, String name, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.angelOfRedemption(name)),
                SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }

    // =====================================================================================
    // Shared looks (particles only; each key's own looks are at the bottom of its class)
    // =====================================================================================

    private static Vec3 randomIn(RandomSource random, double spread) {
        return new Vec3((random.nextDouble() - 0.5) * 2 * spread, (random.nextDouble() - 0.5) * 2 * spread,
                (random.nextDouble() - 0.5) * 2 * spread);
    }

    /** Glowing motes in a small cloud around a spot. */
    public static void motes(ServerLevel sl, ParticleFx mote, Vec3 at, int count, double spread, double speed) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++)
            ParticleShapes.spawn(sl, mote, at.add(randomIn(random, spread)), randomIn(random, speed));
    }

    /** Black thorns flung out of a spot, with the sigil flaring where they came from. */
    public static void thornBurst(ServerLevel sl, Vec3 at, int count, double speed) {
        ParticleShapes.burst(sl, THORN, at, count, speed * 0.5, speed);
        ParticleShapes.spawn(sl, SIGIL, at);
    }

    /** Tulip petals drifting down over a disc 'radius' blocks round a spot, from 'height' above it. */
    public static void petals(ServerLevel sl, Vec3 at, double radius, double height, int count) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * radius;
            ParticleShapes.spawn(sl, PETAL, at.add(Math.cos(a) * r, height * (0.5 + random.nextDouble() * 0.5), Math.sin(a) * r),
                    new Vec3((random.nextDouble() - 0.5) * 0.04, 0, (random.nextDouble() - 0.5) * 0.04));
        }
    }

    /** Prayer beads in a ring round an entity's waist, sliding round it ('count' beads). */
    public static void beadRing(ServerLevel sl, Entity entity, int count, int color) {
        double radius = Math.max(0.5, entity.getBbWidth() * 0.9);
        Vec3 waist = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
        double turn = sl.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double a = turn + Math.PI * 2 * i / count;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            ParticleShapes.spawn(sl, BEAD.color(color), waist.add(out.scale(radius)), new Vec3(-out.z, 0, out.x).scale(0.12));
        }
    }

    /**
     * The loop look: something is sent back. Loop arrows turn backwards round it, motes are drawn back in and a clock
     * runs back over its head. Particles only: the caller plays the "loop" sound (loopBack(sl, entity) does both).
     */
    public static void loopLook(ServerLevel sl, Entity entity) {
        RandomSource random = sl.getRandom();
        Vec3 middle = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
        double r = Math.max(0.6, entity.getBbWidth());
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            ParticleShapes.spawn(sl, LOOP, middle.add(Math.cos(a) * r, (random.nextDouble() - 0.5) * entity.getBbHeight(), Math.sin(a) * r));
        }
        for (int i = 0; i < 14; i++) {                                         // motes drawn back to where it is
            Vec3 from = randomIn(random, 1).normalize().scale(r + 1.2);
            ParticleShapes.spawn(sl, MOTE, middle.add(from), from.scale(-0.08));
        }
        ParticleShapes.spawn(sl, CLOCK, entity.position().add(0, entity.getBbHeight() + 0.5, 0));
    }

    /** The loop look and its sound: what a Circle shows each time it sends someone back. */
    public static void loopBack(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel sl)) return;
        loopLook(sl, entity);
        sound(sl, entity.position(), "loop", 0.8f, 1f);
    }

    /** Drops and threads of the River of Fate flowing from one point to another ('perBlock' drops a block). */
    public static void fateStream(ServerLevel sl, Vec3 from, Vec3 to, int color, double perBlock) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        if (length < 0.01) return;
        Vec3 dir = way.scale(1 / length);
        RandomSource random = sl.getRandom();
        int count = Math.max(2, (int) (length * perBlock));
        for (int i = 0; i < count; i++) {
            Vec3 at = from.add(way.scale(random.nextDouble())).add(randomIn(random, 0.15));
            ParticleShapes.spawn(sl, (i % 3 == 0 ? THREAD : DROP.gravity(0f)).color(color), at, dir.scale(0.05 + random.nextDouble() * 0.08));
        }
    }

    /** Letters of the contract script rising round a spot. */
    public static void scriptRise(ServerLevel sl, Vec3 at, int count, double spread, int color) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++)
            ParticleShapes.spawn(sl, script(random, color), at.add(randomIn(random, spread)), new Vec3(0, 0.02 + random.nextDouble() * 0.03, 0));
    }

    /** Spirit wisps swirling round a spot: in towards it (a spirit arriving) or out of it (one leaving). */
    public static void spiritSwirl(ServerLevel sl, Vec3 at, int count, double radius, boolean inward) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count + random.nextDouble() * 0.4;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 side = new Vec3(-out.z, 0, out.x);
            double y = (random.nextDouble() - 0.3) * 1.4;
            if (inward) ParticleShapes.spawn(sl, SPIRIT, at.add(out.scale(radius)).add(0, y, 0), out.scale(-radius / 28).add(side.scale(0.06)));
            else ParticleShapes.spawn(sl, SPIRIT, at.add(out.scale(0.3)).add(0, y, 0), out.scale(radius / 26).add(side.scale(0.06)).add(0, 0.03, 0));
        }
    }

    /** Holy light rising in a column 'radius' blocks round a spot, sparks and bells, 'height' blocks up. */
    public static void holyColumn(ServerLevel sl, Vec3 ground, double radius, double height, int count) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * radius;
            Vec3 at = ground.add(Math.cos(a) * r, random.nextDouble() * height * 0.4, Math.sin(a) * r);
            ParticleShapes.spawn(sl, i % 5 == 0 ? BELL : HOLY_MOTE, at, new Vec3(0, height / 24 * (0.6 + random.nextDouble() * 0.6), 0));
        }
    }

    /** Crystal shards bursting from a spot in a Fate Fragment's color. */
    public static void shards(ServerLevel sl, Vec3 at, int color, int count, double speed) {
        ParticleShapes.burst(sl, SHARD.color(color).endColor(color & 0x00FFFFFF), at, count, speed * 0.4, speed);
    }

    /** Cracks flashing round a spot. */
    public static void cracks(ServerLevel sl, Vec3 at, int color, int count, double spread) {
        motes(sl, CRACK.color(color).endColor(color & 0x00FFFFFF), at, count, spread, 0.01);
    }

    /** Sepia memories drifting up round a spot. */
    public static void memories(ServerLevel sl, Vec3 at, int count, double spread) {
        motes(sl, MEMORY, at, count, spread, 0.02);
    }

    /** Rings of light spreading at a spot, one after another ('count' of them, 3 ticks apart). */
    public static void ripples(ServerLevel sl, Vec3 at, int color, int count) {
        for (int i = 0; i < count; i++) {
            int delay = i * 3;
            if (delay == 0) ParticleShapes.spawn(sl, RIPPLE.color(color).endColor(color & 0x00FFFFFF), at);
            else net.lukario.circleofinevitability.combat.Later.run(sl, delay,
                    () -> ParticleShapes.spawn(sl, RIPPLE.color(color).endColor(color & 0x00FFFFFF), at));
        }
    }

    /** Tiny bells jingling up round a spot (the dancers' ankle bells). */
    public static void bells(ServerLevel sl, Vec3 at, int count, double spread) {
        motes(sl, BELL, at, count, spread, 0.04);
    }
}
