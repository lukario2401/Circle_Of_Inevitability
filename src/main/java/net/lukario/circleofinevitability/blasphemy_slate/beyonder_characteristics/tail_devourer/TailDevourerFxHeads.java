package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFx.*;

/**
 * The heads of the Tail Devourer on their necks (models: tools/model_gen/tail_devourer/beasts.py). Two rows of them:
 *
 *   Row.HYDRA     the Mythical Form of Sequence 3: nine necks in real size, up to 14 blocks tall
 *   Row.SHADOWS   outside of it, in a fight: the same necks a sixth as tall, dark and seen through, behind the shoulders. Only the eyes shine,
 *                 each pair in the colour of the Pathway it was eaten from. Without the ninth, which is its owner's own
 *
 *   shows(who, sl, kind, colours, asked)   call it again and again while they are to be seen; colours by slot, 0 = that one has fallen
 *   ends(who, sl)          falls(who, sl, slot)          grows(who, sl, slot, rgb)
 *   strikes(who, sl, slot, target, rgb)    that head shoots out on its neck and bites, or breathes its colour, 4 ticks later
 *
 * The slots: 0 to 7 the heads it has eaten, 8 (OWN) the one in the middle that is only a mouth. Every neck is sent for a few seconds at a
 * time, going on from where the clock is, so that a row never stands still and anyone who comes later sees it too.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class TailDevourerFxHeads {

    private TailDevourerFxHeads() {}

    // =========================
    // The heads (their frames: 0 shut, 1 half, 2 wide)
    // =========================
    enum Kind {
        SERPENT(2.0f), SHARK(1.75f), WOLF(2.0f), DRAGON(1.9f), HUMAN(2.3f);

        /** size: beside a neck of the Hydra. eyes: white, tint them. The human head has none. */
        final ModelFx head, eyes;
        final float size;

        Kind(float size) {
            String name = name().toLowerCase(java.util.Locale.ROOT);
            this.size = size;
            this.head = solid("higher/head_" + name).frames(3).smooth();
            this.eyes = name.equals("human") ? null : lying("higher/eyes_" + name).frames(3).smooth();
        }
    }

    /** Which head sits on which slot, and the number of heads. */
    private static final Kind[] KINDS = {Kind.DRAGON, Kind.WOLF, Kind.SERPENT, Kind.SHARK, Kind.WOLF, Kind.DRAGON, Kind.SHARK, Kind.SERPENT, Kind.HUMAN};
    static final int OWN = 8, SLOTS = 9;

    /** Their eyes where nobody says of which Pathway they are. */
    static final int[] SHOWN = {0xFFFFB040, 0xFF7090FF, 0xFF60FF90, 0xFFFF5050, 0xFFFF70D0, 0xFF80E0FF, 0xFFFFE070, 0xFFB070FF};

    static Kind kind(int slot) {
        return KINDS[Mth.clamp(slot, 0, OWN)];
    }

    // =========================
    // The necks: 0 in the middle, 1 to 4 to its right, the same mirrored to its left
    // =========================
    private static final ModelFx[] NECKS = new ModelFx[5], GLOWS = new ModelFx[5];

    static {
        for (int i = 0; i < NECKS.length; i++) {
            NECKS[i] = solid("higher/neck_" + i).frames(5).smooth();
            GLOWS[i] = lying("higher/neck_glow_" + i).frames(5).smooth();
        }
    }

    private static final ModelFx NECK_PIECE = solid("higher/neck_piece");
    /** How long a neck_piece is, in blocks. */
    private static final float PIECE = 0.62f;

    /** Where the head of each neck is in its frames 0 to 4: right, up, forward (blocks), yaw, pitch. Printed by beasts.py: python3 tools/model_gen/tail_devourer/beasts.py */
    private static final float[][][] TIPS = {
            {{-0.606f, 12.511f, 2.268f, 4.6f, 19.6f}, {-0.441f, 12.813f, 1.793f, -12f, 20.3f}, {0.606f, 12.889f, 1.932f, -5.4f, 16.3f}, {0.441f, 12.587f, 2.407f, 12.4f, 15.1f}, {-0.606f, 12.511f, 2.268f, 4.6f, 19.6f}},
            {{2.783f, 11.389f, 1.807f, -22.4f, 22.5f}, {3.666f, 11.364f, 2.126f, -11.8f, 18.6f}, {3.217f, 11.011f, 2.593f, 3.6f, 19.3f}, {2.334f, 11.036f, 2.274f, -8.1f, 23.7f}, {2.783f, 11.389f, 1.807f, -22.4f, 22.5f}},
            {{6.295f, 9.482f, 2.313f, -12.2f, 16.8f}, {5.625f, 9.111f, 2.636f, -4.3f, 20.5f}, {5.105f, 9.318f, 2.087f, -17.3f, 24.3f}, {5.775f, 9.689f, 1.764f, -25.8f, 21f}, {6.295f, 9.482f, 2.313f, -12.2f, 16.8f}},
            {{5.954f, 6.618f, 2.874f, -20.9f, 23.6f}, {6.568f, 6.989f, 2.516f, -29.3f, 20.5f}, {7.046f, 6.782f, 3.126f, -17.8f, 16.6f}, {6.432f, 6.411f, 3.484f, -9.7f, 20.2f}, {5.954f, 6.618f, 2.874f, -20.9f, 23.6f}},
            {{2.686f, 7.311f, 4.893f, -2.5f, 23.3f}, {1.93f, 7.336f, 4.574f, -12.7f, 27f}, {2.314f, 7.689f, 4.107f, -26.1f, 25.7f}, {3.07f, 7.664f, 4.426f, -17.4f, 22.4f}, {2.686f, 7.311f, 4.893f, -2.5f, 23.3f}}};
    /** The same for the short necks of the crown the Angel of Devouring wears (angel_neck; printed by forms.py). */
    static final float[][] CROWN = {{-0.255f, 3.742f, 0.365f, -0.5f, 13.6f}, {-0.117f, 3.927f, 0.414f, -9.7f, 8.4f}, {0.255f, 3.858f, 0.635f, 0.5f, 3.8f}, {0.117f, 3.673f, 0.586f, 9.5f, 8.6f}, {-0.255f, 3.742f, 0.365f, -0.5f, 13.6f}};

    /** The Hydra has nine places. The last two shadows would hang before their owner's face: they stand outside and higher, on longer necks of another kind. */
    private static int neckOf(Row row, int slot) {
        int which = slot == OWN ? 0 : slot / 2 + 1;
        return which == 4 && row == Row.SHADOWS ? 2 : which;
    }

    private static float longer(Row row, int slot) {
        return row == Row.SHADOWS && slot / 2 == 3 ? 1.45f : 1;
    }

    /** 1: as the model is; -1: mirrored. */
    private static int sideOf(int slot) {
        return slot % 2 == 0 ? 1 : -1;
    }

    // =========================
    // The rows
    // =========================

    /** One round of the sway in ticks, and how long a piece of it is sent for. */
    static final int ROUND = 72;
    private static final int LENGTH = 96, OVERLAP = 6;
    /** Not asked for so long: the shadows sink back. Two small ones stand in for a fallen head for half a minute. */
    private static final int FORGOTTEN = 34, TWINS = 600;
    private static final float TWIN = 0.62f, TWIN_APART = 13;
    /** A head is away from its neck for so long while it strikes; the bite or the breath is on the target at tick 4. */
    static final int STRIKES = 15, HITS = 4;

    enum Row {
        /** The neck's scale, where it stands (up and behind), how it comes. */
        HYDRA(1, 0, 0, 34, 0xFFFFFFFF),
        SHADOWS(0.17f, 0.86f, 0.34f, 9, 0xC25A4656);

        final float size, up, behind;
        final int comes, tint;

        Row(float size, float up, float behind, int comes, int tint) {
            this.size = size;
            this.up = up;
            this.behind = behind;
            this.comes = comes;
            this.tint = tint;
        }

        /** Heads of shadows are larger on their thin necks, or nobody would tell a wolf from a shark. */
        float headSize(Kind kind) {
            return size * kind.size * (this == HYDRA ? 1 : 1.3f);
        }
    }

    /** One neck of a row: which of its two tags is shown, since when, and until when its head is away. */
    private static final class Neck {
        int pieces, colour;
        long drawn = Long.MIN_VALUE / 2, away, comes;
        boolean shown, twin;
    }

    private static final class Shown {
        final Row row;
        final Neck[] necks = new Neck[SLOTS];
        long asked, begun;

        Shown(Row row, long now) {
            this.row = row;
            this.asked = this.begun = now;
            for (int i = 0; i < SLOTS; i++) necks[i] = new Neck();
        }
    }

    private static final Map<UUID, Shown> ROWS = new HashMap<>();
    /** By slot: until when two small heads stand in for the fallen one. */
    private static final Map<UUID, long[]> TWIN_UNTIL = new HashMap<>();

    @SubscribeEvent
    public static void onTailDevourerFxHeadsServerStops(ServerStoppingEvent event) {
        ROWS.clear();
        TWIN_UNTIL.clear();
    }

    /**
     * Shows this row for another moment: every tick for the Hydra, about every second for the shadows. colours: by slot, 0 = it has fallen;
     * a slot that is not in the list has no head at all. The Hydra always has its ninth.
     */
    static void shows(LivingEntity who, ServerLevel sl, Row row, List<Integer> colours) {
        long now = sl.getGameTime();
        Shown shown = ROWS.get(who.getUUID());
        if (shown == null || shown.row != row) {
            if (shown != null) ends(who, sl);
            Shown fresh = shown = new Shown(row, now);
            ROWS.put(who.getUUID(), fresh);
            if (row == Row.SHADOWS) Later.repeat(sl, 1, Integer.MAX_VALUE, t -> goesOn(who, sl, fresh));
        }
        shown.asked = now;
        long[] twins = TWIN_UNTIL.get(who.getUUID());
        for (int slot = 0; slot < SLOTS; slot++) {
            Neck neck = shown.necks[slot];
            int colour = slot == OWN ? row == Row.HYDRA ? WINE : 0 : slot < colours.size() ? colours.get(slot) : 0;
            boolean twin = colour == 0 && slot < OWN && twins != null && twins[slot] > now;
            if (twin) colour = WINE;
            if (neck.colour != colour || neck.twin != twin) {
                if (neck.colour != 0 && colour == 0) clear(who, sl, shown, slot);
                if (neck.colour == 0 || neck.twin != twin) neck.comes = now;
                neck.colour = colour;
                neck.twin = twin;
                neck.drawn = Long.MIN_VALUE / 2;
            }
        }
        if (row == Row.HYDRA) beats(who, sl, shown);
    }

    /** The shadows beat by themselves, until nobody has asked for them for a while. */
    private static boolean goesOn(LivingEntity who, ServerLevel sl, Shown shown) {
        if (ROWS.get(who.getUUID()) != shown) return false;
        if (!who.isAlive() || who.level() != sl || sl.getGameTime() - shown.asked > FORGOTTEN) {
            ends(who, sl);
            return false;
        }
        beats(who, sl, shown);
        return true;
    }

    private static void beats(LivingEntity who, ServerLevel sl, Shown shown) {
        long now = sl.getGameTime();
        for (int slot = 0; slot < SLOTS; slot++) {
            Neck neck = shown.necks[slot];
            if (neck.colour == 0 || neck.away > now) continue;
            if (now - neck.drawn >= LENGTH - slot % 3) piece(who, sl, shown, slot, now, 1);
        }
    }

    static boolean has(LivingEntity who, Row row) {
        Shown shown = ROWS.get(who.getUUID());
        return shown != null && shown.row == row;
    }

    /** They sink back where they came from. */
    static void ends(LivingEntity who, ServerLevel sl) {
        Shown shown = ROWS.remove(who.getUUID());
        if (shown == null) return;
        long now = sl.getGameTime();
        for (int slot = 0; slot < SLOTS; slot++) {
            Neck neck = shown.necks[slot];
            if (neck.colour == 0) continue;
            clear(who, sl, shown, slot);
            if (neck.away <= now && who.isAlive()) piece(who, sl, shown, slot, now, -1);
        }
    }

    private static String tag(Shown shown, int slot, int piece) {
        return "td_neck_" + shown.row.ordinal() + "_" + slot + "_" + piece % 2;
    }

    private static void clear(LivingEntity who, ServerLevel sl, Shown shown, int slot) {
        for (int i = 0; i < 2; i++) ParticleShapes.clearModels(sl, who, tag(shown, slot, i));
        shown.necks[slot].shown = false;
    }

    // =========================
    // One neck for a few seconds
    // =========================

    /** What is sent of a neck and its head: comes 1 it is there (and grows, if it is new), -1 it goes. */
    private static void piece(LivingEntity who, ServerLevel sl, Shown shown, int slot, long now, int comes) {
        Neck neck = shown.necks[slot];
        Row row = shown.row;
        boolean goes = comes < 0;
        int grows = goes ? row.comes / 2 : row.comes + (row == Row.HYDRA ? slot % 4 * 4 : slot % 3 * 2), since = (int) Math.min(grows, now - neck.comes);
        int length = goes ? grows : LENGTH;
        Growth growth = tick -> goes ? 1 - Mth.square(Mth.clamp((float) tick / grows, 0, 1)) : since >= grows ? 1 : out(Mth.clamp((float) (since + tick) / grows, 0, 1));
        String tag = goes ? "" : tag(shown, slot, ++neck.pieces), old = tag(shown, slot, neck.pieces + 1);
        if (!goes) neck.drawn = now;
        if (neck.twin) {
            for (int side = -1; side <= 1; side += 2) stands(who, sl, row, slot, neck, tag, now, length, growth, since < grows || goes, TWIN, side * TWIN_APART);
        } else stands(who, sl, row, slot, neck, tag, now, length, growth, since < grows || goes, 1, 0);
        if (goes) return;
        if (neck.shown) Later.run(sl, 2, () -> {
            if (ROWS.get(who.getUUID()) == shown && neck.drawn == now) ParticleShapes.clearModels(sl, who, old);
        });
        neck.shown = true;
    }

    /** How far a neck is out after so many ticks: 0 nothing of it, 1 all of it. */
    @FunctionalInterface
    private interface Growth {
        float at(int tick);
    }

    private static float out(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private static void stands(LivingEntity who, ServerLevel sl, Row row, int slot, Neck neck, String tag, long now, int length, Growth growth, boolean grows, float small, float turn) {
        int which = neckOf(row, slot), side = sideOf(slot);
        float k = row.size * small * longer(row, slot), head = row.headSize(kind(slot)) * (small < 1 ? 0.8f : 1);
        Vec3 at = new Vec3(0, row.up * (row == Row.HYDRA ? 1 : who.getBbHeight() / 1.8f), 0);
        boolean rises = row == Row.HYDRA;                                                         // the Hydra comes up through the ground, shadows unfold
        IntFunction<ModelFx.Pose> neckAt = t -> {
            float g = growth.at(t);
            return rises ? ModelFx.pose().up((g - 1) * 15 * k).forward(-row.behind) : ModelFx.pose().scale(Math.max(0.02f, g)).forward(-row.behind);
        };
        IntFunction<ModelFx.Pose> headAt = t -> {
            float g = growth.at(t), reach = rises ? 1 : g;
            float[] tip = tip(which, now + t);
            return ModelFx.pose().right(tip[0] * side * k * reach).up(tip[1] * k * reach + (rises ? (g - 1) * 15 * k : 0)).forward(tip[2] * k * reach - row.behind).yaw(tip[3] * side).pitch(tip[4]).scale(rises ? 1 : Math.max(0.02f, g));
        };
        Track track = new Track(now, length, grows);
        ModelFx skin = (row == Row.HYDRA ? NECKS[which] : NECKS[which].seeThrough().color(row.tint)).scale(k * side, k, k);
        send(who, sl, row, track.sways(track.keys(skin, neckAt)), tag, length, at, turn, false);
        if (row == Row.HYDRA) send(who, sl, row, glimmers(track.sways(track.keys(GLOWS[which].color(0xFFE8A0B0).scale(k * side, k, k), neckAt)), now, slot, length), tag, length, at, turn, false);
        boolean mine = row == Row.HYDRA && !grows;
        Kind kind = kind(slot);
        ModelFx skull = row == Row.HYDRA ? kind.head : kind.head.seeThrough().color(tint(226, 0x7A6070));
        send(who, sl, row, jaws(track.keys(skull.scale(head), headAt), now, slot, length), tag, length, at, turn, mine);
        if (kind.eyes != null) send(who, sl, row, jaws(track.keys(kind.eyes.color(tint(255, neck.colour)).scale(head), headAt), now, slot, length), tag, length, at, turn, mine);
    }

    /** Their owner sees only the jaws of their own Hydra, hanging at the upper edge of the view: the necks would fill it, and so would the heads while they rise. Of the shadows they see nothing. */
    private static void send(LivingEntity who, ServerLevel sl, Row row, ModelFx model, String tag, int length, Vec3 at, float turn, boolean mine) {
        ModelFx shown = model.tag(tag).shownWhileHidden().lifetime(length + (tag.isEmpty() ? 0 : OVERLAP + 8)).fade(0, tag.isEmpty() ? 4 : 0);
        ParticleShapes.modelOnTurning(sl, mine ? shown.seenByWearer() : shown.unseenByWearer(), who, at, turn, 0, 0);
    }

    // --- the keys of a sway

    /** Where a neck holds its head at this game time. */
    private static float[] tip(int which, long time) {
        return between(TIPS[which], time);
    }

    static float[] between(float[][] frames, long time) {
        float f = (time % ROUND) * 4f / ROUND, t = f - (int) f;
        float[] a = frames[(int) f], b = frames[(int) f + 1], tip = new float[a.length];
        for (int i = 0; i < tip.length; i++) tip[i] = Mth.lerp(t, a[i], b[i]);
        return tip;
    }

    /** The ticks between 'now' and its end at which something that sways with the clock needs a key: a quarter of the round each, more while it grows. */
    record Track(long now, int length, boolean grows) {
        private static final int QUARTER = ROUND / 4;

        ModelFx keys(ModelFx model, IntFunction<ModelFx.Pose> at) {
            int before = -1;
            for (int t = 0; t <= length; t++) {
                if (t != 0 && t != length && (now + t) % QUARTER != 0 && !(grows && t % 4 == 0 && t <= 48)) continue;
                model = model.during(Math.max(0, before), t, at.apply(t));
                before = t;
            }
            return model;
        }

        /** Frames 0 to 4, where 4 is 0 again. */
        ModelFx sways(ModelFx model) {
            model = model.during(0, 0, ModelFx.pose().frame((now % ROUND) / (float) QUARTER));
            int before = 0;
            for (int t = 1; t <= length; t++) {
                long time = now + t;
                if (t != length && time % QUARTER != 0) continue;
                boolean round = time % ROUND == 0;
                model = model.during(before, t, ModelFx.pose().frame(round ? 4 : (time % ROUND) / (float) QUARTER));
                if (round) model = model.during(t, t, ModelFx.pose().frame(0));
                before = t;
            }
            return model;
        }
    }

    /** Each mouth breathes, and once in a while it gapes and hisses. */
    static ModelFx jaws(ModelFx model, long now, int slot, int length) {
        int beat = 88 + slot * 7;
        int[] at = {0, beat / 2 - 8, beat / 2, beat / 2 + 14, beat / 2 + 19, beat};
        float[] open = {0.25f, 0.5f, 1.7f, 1.5f, 0.05f, 0.25f};
        long start = now + slot * 31L;
        model = model.during(0, 0, ModelFx.pose().frame(jaw(at, open, (int) (start % beat))));
        int before = 0;
        for (int t = 1; t <= length; t++) {
            int phase = (int) ((start + t) % beat);
            boolean key = t == length;
            for (int a : at) key |= phase == a % beat;
            if (!key) continue;
            model = model.during(before, t, ModelFx.pose().frame(jaw(at, open, phase)), ModelFx.Ease.IN_OUT);
            before = t;
        }
        return model;
    }

    private static float jaw(int[] at, float[] open, int phase) {
        for (int i = 1; i < at.length; i++) if (phase <= at[i]) return Mth.lerp((phase - at[i - 1]) / (float) (at[i] - at[i - 1]), open[i - 1], open[i]);
        return open[0];
    }

    /** The hidden patterns come up out of the skin now and then, one neck after another, and are gone again. */
    static ModelFx glimmers(ModelFx model, long now, int slot, int length) {
        int beat = 110, at = (int) Math.floorMod(slot * 9L - now, (long) beat);
        model = model.during(0, 0, ModelFx.pose().alpha(0.06f));
        for (int t = at; t + 24 < length; t += beat) model = model.during(t, t + 9, ModelFx.pose().alpha(0.95f), ModelFx.Ease.OUT).during(t + 9, t + 24, ModelFx.pose().alpha(0.06f), ModelFx.Ease.IN);
        return model;
    }

    // =========================
    // One falls, two come; a new one
    // =========================

    /** Where the head on this slot is now, seen from its owner's feet, and the neck's foot: their body's yaw turned in. */
    private static Vec3 placeOf(LivingEntity who, Row row, int slot, long time, boolean foot) {
        float[] tip = foot ? new float[]{0, 4.6f, 0} : tip(neckOf(row, slot), time);
        float k = row.size * (foot ? 1 : longer(row, slot));
        Vec3 ahead = Vec3.directionFromRotation(0, who.yBodyRot), right = ahead.cross(Spells.UP);
        double up = row == Row.HYDRA ? 0 : row.up * who.getBbHeight() / 1.8;
        return right.scale(tip[0] * k * sideOf(slot)).add(0, tip[1] * k + up, 0).add(ahead.scale(tip[2] * k - row.behind));
    }

    /** The head on this slot is dead: it drops, its neck folds up, and it is dust before it lies on the ground. After that two small ones come up. */
    static void falls(LivingEntity who, ServerLevel sl, int slot) {
        if (slot < 0 || slot >= OWN) return;
        long now = sl.getGameTime();
        Shown shown = ROWS.get(who.getUUID());
        Row row = shown == null ? Row.SHADOWS : shown.row;
        if (shown != null) {
            clear(who, sl, shown, slot);
            shown.necks[slot].away = now + 18;
            shown.necks[slot].colour = 0;
        }
        TWIN_UNTIL.computeIfAbsent(who.getUUID(), id -> new long[OWN])[slot] = now + TWINS;
        Kind kind = kind(slot);
        float size = row.headSize(kind) * (row == Row.HYDRA ? 1 : 1.5f);
        Vec3 at = placeOf(who, row, slot, now, false), foot = placeOf(who, row, slot, now, true), head = who.position().add(at);
        float drop = (float) Math.max(0.5, at.y - 0.2 * size);
        ModelFx skull = kind.head.color(row == Row.HYDRA ? 0xFFFFFFFF : tint(235, 0x7A6070)).seeThrough().scale(size).lifetime(22).fade(0, 9).key(0, ModelFx.pose().frame(2)).key(10, ModelFx.pose().up(-drop).pitch(64).roll(sideOf(slot) * 70).frame(0.4f), ModelFx.Ease.IN)
                .key(12, ModelFx.pose().up(-drop + 0.12f * size)).key(14, ModelFx.pose().up(-drop), ModelFx.Ease.IN);
        ParticleShapes.model(sl, skull, head, who.yBodyRot, 0, 0);
        int parts = 6;
        for (int i = 0; i < parts; i++) {                                                        // the neck comes apart, from its top down
            Vec3 from = foot.lerp(at, (i + 0.5) / parts), way = at.subtract(foot);
            float falls = (float) Math.max(0.3, from.y - 0.3);
            ParticleShapes.modelFacing(sl, NECK_PIECE.color(row == Row.HYDRA ? 0xFFFFFFFF : row.tint).seeThrough().scale(row.size * (row == Row.HYDRA ? 1.1f : 1.3f), row.size * (row == Row.HYDRA ? 1.1f : 1.3f), (float) (way.length() / parts / PIECE)).delay((parts - i) / 2).lifetime(16).fade(0, 10)
                    .key(0, ModelFx.pose().up(0)).key(3, ModelFx.pose().roll(12)).key(16, ModelFx.pose().roll(70).scale(0.5f), ModelFx.Ease.IN), who.position().add(from), way);
        }
        struck(sl, head, 1.6f * size, WINE);
        for (int i = 0; i < 5; i++) ParticleShapes.spawn(sl, tinted(PUFF, 200, 0x3A2430).size(0.3f * size).endSize(0.7f * size), who.position().add(foot.lerp(at, i / 5.0)), SpellFx.jitter(0.04));
        Later.run(sl, 10, () -> {
            Vec3 ground = head.add(0, -drop, 0);
            ParticleShapes.burst(sl, tinted(PUFF, 220, 0x3A2430).size(0.35f * size).endSize(0.9f * size), ground, 9, 0.05, 0.16);
            ParticleShapes.burst(sl, CHIP, ground, 6, 0.08, 0.26);
            leak(sl, ground, 0.4 * size, 8);
        });
    }

    /** A new one, or one that is back: a thread of its colour winds in behind the shoulders and it comes out of it with its mouth open. */
    static void grows(LivingEntity who, ServerLevel sl, int slot, int rgb) {
        long now = sl.getGameTime();
        long[] twins = TWIN_UNTIL.get(who.getUUID());
        if (twins != null && slot >= 0 && slot < OWN) twins[slot] = 0;
        Row row = has(who, Row.HYDRA) ? Row.HYDRA : Row.SHADOWS;
        if (row == Row.SHADOWS && !has(who, row)) {                                              // outside of a fight only this one shows itself
            Integer[] only = new Integer[OWN];
            Arrays.fill(only, 0);
            only[Mth.clamp(slot, 0, OWN - 1)] = rgb | 0xFF000000;
            shows(who, sl, row, List.of(only));
            Later.times(sl, 20, 20, 2, i -> { if (has(who, row)) ROWS.get(who.getUUID()).asked = sl.getGameTime(); });
        }
        Vec3 foot = who.position().add(placeOf(who, row, slot, now, true)), tip = who.position().add(placeOf(who, row, slot, now + 12, false));
        for (int i = 0; i < 4; i++) {
            Vec3 from = foot.add(SpellFx.jitter(1.6));
            streak(sl, from, foot.subtract(from), rgb, 0.45f, 8 + i, 0.6f, 0.4f);
        }
        ringFacing(sl, ROUND_WAVE.color(tint(220, rgb)).width(0.35f).lifetime(10).delay(8), foot, tip.subtract(foot), 0.55 * Math.max(1, row.size * 3));
        Later.run(sl, 12, () -> {
            struck(sl, tip, row == Row.HYDRA ? 3f : 0.9f, rgb);
            ParticleShapes.burst(sl, tinted(SPARK, 255, rgb), tip, 10, 0.05, 0.2);
        });
    }

    // =========================
    // They strike
    // =========================

    /** Ticks of a strike and how far the head is out at each (0 at home, 1 at its target). */
    private static final int[] BEATS = {0, 1, 2, 3, HITS, 6, 8, 10, 12, STRIKES};
    private static final float[] OUT = {0, -0.03f, 0.34f, 0.78f, 1, 1, 0.94f, 0.62f, 0.24f, 0};
    /** The neck stands this high over the straight line (a share of the way), the more it is drawn in the higher. */
    private static final float BOW = 0.30f, BOW_HIT = 0.09f, BOW_LEAST = 0.5f;
    /** A neck that comes from behind the shoulders goes round them this far. */
    private static final double ASIDE = 1.25;
    private static final int FEWEST_PIECES = 5, MOST_PIECES = 14;
    /** A head that breathes stops this far before its target. */
    private static final double BREATH_FROM = 2.6;
    /** How much of a strike its owner sees in first person. */
    private static final float OWN_STRIKE = 0.42f;

    /** The head on this slot shoots out on its neck. The one in the middle bites; the others breathe out what they were eaten from. */
    static void strikes(LivingEntity who, ServerLevel sl, int slot, LivingEntity target, int rgb) {
        long now = sl.getGameTime();
        Shown shown = ROWS.get(who.getUUID());
        Row row = shown == null ? Row.SHADOWS : shown.row;
        boolean hydra = row == Row.HYDRA, bites = slot == OWN;
        if (shown != null && shown.necks[slot].colour != 0) {
            clear(who, sl, shown, slot);
            shown.necks[slot].away = now + STRIKES - 1;
            shown.necks[slot].drawn = Long.MIN_VALUE / 2;
        }
        Vec3 feet = who.position(), foot = placeOf(who, row, slot, now, true), home = placeOf(who, row, slot, now, false), aim = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(feet);
        Vec3 aside = hydra ? Vec3.ZERO : Spells.rightOf(who).scale(sideOf(slot) * ASIDE);             // round their owner, not through their view
        if (!hydra) foot = foot.add(aside.scale(0.16)).add(0, -0.12, 0);
        if (slot == OWN && !hydra) home = foot.add(0, 0.9, 0);
        Vec3 way = aim.subtract(home), gone = way.normalize();
        if (way.length() < 0.5) return;
        Vec3 end = aim.subtract(gone.scale(Math.min(way.length() * 0.5, bites ? 0.5 * target.getBbWidth() + 0.5 : BREATH_FROM)));
        Kind kind = kind(slot);
        float thick = hydra ? 0.95f : 0.31f, size = hydra ? kind.size : 0.5f * kind.size;
        Strike strike = new Strike(foot, home, end, aside, aim.subtract(foot).normalize());
        int count = Mth.clamp((int) Math.round(foot.distanceTo(end) / (hydra ? 1.5 : 1.0)), FEWEST_PIECES, MOST_PIECES);
        for (int i = 0; i < count; i++) {
            double u = (i + 1.0) / count;                                                        // its pivot is its front end
            float w = thick * (1.12f - 0.3f * (float) u) * (hydra ? 1 : Math.min(1, 0.42f + 0.29f * i)), longPiece = (float) (strike.piece(u - 1.0 / count, u) * (i == 0 && !hydra ? 1 : 1.18) / PIECE);       // a shadow grows out of their back from nothing much
            ModelFx one = (hydra ? NECK_PIECE : NECK_PIECE.color(tint(236, 0x6E5262)).seeThrough()).scale(w, w, longPiece);
            on(who, sl, strike.keys(one, u, false, hydra), strike, foot, hydra);
        }
        ModelFx jaws = strike.keys(kind.head.color(hydra ? 0xFFFFFFFF : tint(246, 0xA08494)).seeThrough().scale(size), 1, true, hydra), eyes = kind.eyes == null ? null : strike.keys(kind.eyes.color(tint(255, rgb)).scale(size), 1, true, hydra);
        on(who, sl, gapes(jaws, bites), strike, foot, hydra);
        if (eyes != null) on(who, sl, gapes(eyes, bites), strike, foot, hydra);
        Vec3 mouth = feet.add(end).add(gone.scale(0.5 * size)), hit = feet.add(aim);
        if (bites) Later.run(sl, HITS, () -> {
            struck(sl, hit, 1.5f * signSize(target), BONE);
            ParticleShapes.burst(sl, CHIP, hit, 7, 0.1, 0.32);
            leak(sl, hit, 0.4 * target.getBbWidth(), 6);
            swallowed(sl, hit, who, WINE, 3, 8);
        });
        else breathes(sl, mouth, hit, gone, rgb, hydra ? 1.5f : 1);
    }

    private static ModelFx gapes(ModelFx head, boolean bites) {
        head = head.during(0, 0, ModelFx.pose().frame(0.4f)).during(0, 3, ModelFx.pose().frame(2), ModelFx.Ease.OUT);
        return bites ? head.during(3, HITS + 1, ModelFx.pose().frame(0), ModelFx.Ease.IN).during(HITS + 1, 7, ModelFx.pose().frame(0.4f)).during(7, 9, ModelFx.pose().frame(0)) : head.during(9, 13, ModelFx.pose().frame(0.2f), ModelFx.Ease.IN_OUT);
    }

    /** Their owner looks through their own heads a little: what they strike at is behind them. */
    private static void on(LivingEntity who, ServerLevel sl, ModelFx model, Strike strike, Vec3 foot, boolean hydra) {
        ModelFx shown = model.shownWhileHidden().lifetime(STRIKES).fade(hydra ? 0 : 1, hydra ? 0 : 4);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(who) > 128 * 128) continue;
            int argb = shown.tintColor();
            ParticleShapes.modelOnFor(viewer, viewer == who ? shown.seeThrough().color(tint((int) ((argb >>> 24) * OWN_STRIKE), argb)).seenByWearer() : shown, who, foot, strike.yaw, strike.pitch, 0);
        }
    }

    /** Fire, or whatever that Pathway's colour is: a cone out of the open mouth, and it washes over the target. */
    private static void breathes(ServerLevel sl, Vec3 mouth, Vec3 hit, Vec3 way, int rgb, float k) {
        int pale = blend(0.45f, rgb, 0xFFFFFF), deep = blend(0.35f, rgb, 0x140B12);
        double far = mouth.distanceTo(hit);
        Later.times(sl, HITS - 1, 1, 6, t -> {
            ParticleShapes.cone(sl, tinted(FLAME, 255, pale).size(0.26f * k).endSize(0.5f * k).lifetime(8, 4), mouth, way, 24, 4, far * 0.12, far * 0.2);
            ParticleShapes.cone(sl, tinted(PUFF, 210, t % 2 == 0 ? rgb : deep).size(0.22f * k).endSize(0.7f * k).lifetime(12, 6).gravity(0), mouth, way, 34, 3, far * 0.08, far * 0.17);
        });
        for (int i = 0; i < 3; i++) ringFacing(sl, ROUND_WAVE.color(tint(235 - 40 * i, i == 1 ? pale : rgb)).width(0.4f * k).lifetime(7).delay(HITS - 1 + i), mouth.lerp(hit, (i + 1) / 3.0), way, (0.35 + 0.3 * i) * k);
        Later.run(sl, HITS, () -> {
            struck(sl, hit, 1.7f * k, rgb);
            ParticleShapes.burst(sl, tinted(SPARK, 255, pale), hit, 9, 0.08, 0.28);
        });
    }

    /** One strike, seen from the foot of its neck and along the line to the target: where every part of the neck is at every beat. */
    private static final class Strike {
        final float yaw, pitch;
        private final Vec3 foot, home, end, aside, ahead, right, up;

        Strike(Vec3 foot, Vec3 home, Vec3 end, Vec3 aside, Vec3 line) {
            this.foot = foot;
            this.home = home;
            this.end = end;
            this.aside = aside;
            this.yaw = Spells.yawOf(line);
            this.pitch = Spells.pitchOf(line);
            this.ahead = line;
            Vec3 side = line.cross(Spells.UP);
            this.right = side.lengthSqr() < 1.0E-4 ? Spells.UP.cross(new Vec3(0, 0, 1)) : side.normalize();
            this.up = right.cross(ahead);
        }

        /** The place u of the way from the foot (0) to the head (1). */
        private Vec3 at(float out, double u) {
            Vec3 head = home.add(end.subtract(home).scale(out)), bow = foot.lerp(head, 0.45).add(aside).add(0, BOW_LEAST + foot.distanceTo(head) * Mth.lerp(Mth.clamp(out, 0, 1), BOW, BOW_HIT), 0);
            return foot.scale((1 - u) * (1 - u)).add(bow.scale(2 * u * (1 - u))).add(head.scale(u * u));
        }

        /** How long the neck is between these two places when it is all the way out. */
        double piece(double from, double to) {
            return at(1, from).distanceTo(at(1, to));
        }

        /** This part of the neck through the whole strike, its front along the neck; the head looks at its target. */
        ModelFx keys(ModelFx model, double u, boolean head, boolean hydra) {
            for (int i = 0; i < BEATS.length; i++) {
                Vec3 at = at(OUT[i], u).subtract(foot), way = at(OUT[i], Math.min(1, u + 0.02)).subtract(at(OUT[i], u - 0.06)).normalize();
                if (head) way = way.lerp(ahead, Mth.clamp(OUT[i], 0, 1) * 0.85).normalize();
                double x = way.dot(right), y = way.dot(up), z = way.dot(ahead);
                ModelFx.Pose pose = ModelFx.pose().right((float) at.dot(right)).up((float) at.dot(up)).forward((float) at.dot(ahead)).yaw((float) Math.toDegrees(Math.atan2(x, z))).pitch((float) -Math.toDegrees(Math.asin(Mth.clamp(y, -1, 1))));
                if (!hydra) pose = pose.scale(0.45f + 0.55f * Mth.clamp(OUT[i] * 1.6f, 0, 1));                                       // a shadow is as large as it dares
                model = model.key(BEATS[i], pose);
            }
            return model;
        }
    }
}
