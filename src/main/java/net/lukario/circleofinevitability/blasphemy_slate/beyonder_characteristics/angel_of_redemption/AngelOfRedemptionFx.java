package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/**
 * How the Angel Of Redemption (Circle of Inevitability) pathway looks: every model, picture and icon the design doc calls
 * for, ready for the ability code. Visual only: nothing here hurts, loops or binds anyone.
 * See docs/pathways/angel_of_redemption/ANGEL_OF_REDEMPTION.md, "Models and icons".
 *
 * ---------- See them in game ----------
 *   /angelofredemptionfx all             every model one after another
 *   /angelofredemptionfx circle_ring     just that one (press TAB after /angelofredemptionfx for the names)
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
 *
 * The models are in models/model_fx/eternal_aeon/ (each JSON's "credit" gives its size and pivot), the icons in
 * textures/gui/eternal_aeon/. Run tools/model_gen/eternal_aeon/generate.py to remake them all.
 *
 * To add a model: draw it in tools/model_gen/eternal_aeon/models.py (or pictures.py), run generate.py, add a
 * constant here and a line in AngelOfRedemptionFxGallery.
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
}
