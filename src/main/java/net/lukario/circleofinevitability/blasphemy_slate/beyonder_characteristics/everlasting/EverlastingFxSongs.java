package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFx.*;

/**
 * What the eight melodies look like (key 4 of the Everlasting Pathway); called through EverlastingFx.songBar and its neighbours.
 * A song goes on for minutes and out of several mouths at once, so a bar (2 seconds) is worth no more than about ten models, a dozen
 * lines and a dozen particles for each mouth; only the climax does more. What stands round the singer from bar to bar (bells, banners,
 * drums, the moon, the sun) is stuck to them under one tag a melody and is taken away when the song ends.
 *
 *   Dirge        a lead bell more hangs over them every bar and tolls, lead tears fall      climax: one great bell comes down over their head
 *   Serenade     flowers open in the grass, petals drift                                    climax: they stand in one great blossom
 *   Anthem       a bronze standard more behind them every bar, pillars of light, lightning  climax: thunder strikes all round
 *   Capriccio    notes of quicksilver dart about them                                       climax: the notes whirl outward in spirals
 *   War Song     two drums beat, red rain, a spear more in the ground every bar             climax: a ring of spears, two crossed swords
 *   Lullaby      a moon hangs over them, closed eyes sink through the air                   climax: a great eye falls shut
 *   Aria         a sun climbs higher and grows brighter every bar                           climax: it stands at its zenith
 *   The Unsung   no ring, no word: light bends toward the mouth, a door is almost there     climax: the Formless Door opens, a black wave
 */
final class EverlastingFxSongs {

    /** One round: four bars and the climax (EverlastingMelodies.BAR, EverlastingSongs). */
    private static final int BAR = 40, BARS = 4;
    /** The emblem over the singer is sent anew every round; this is longer than a round, so it never goes out between two. */
    private static final int EMBLEM_STAYS = BAR * (BARS + 1) + 60;
    private static final float EMBLEM_TURNS = 2.5f;
    /** How far over the head of whoever sings its sign turns: over the words they sing, not in them. */
    private static final double EMBLEM_OVER = 1.8;
    private static final String EMBLEM_TAG = "ev_emblem_", SONG_TAG = "ev_song_";

    private static final ModelFx BELL_LEAD = solid("bell_lead").pivot(8, 24, 8), STANDARD = solid("standard_bronze").frames(4).smooth().seeThrough(), DRUM = solid("drum"), STICK = solid("drumstick");
    private static final ModelFx SPEAR = solid("spear_red"), SWORD = solid("sword_mixed"), MOON = middle("moon").unshaded();
    private static final ModelFx[] NOTES = {middle("note_one").unshaded(), middle("note_two").unshaded()};

    private EverlastingFxSongs() {}

    // =========================
    // Every song
    // =========================

    static void starts(ServerLevel sl, LivingEntity singer, Heaven heaven) {
        ParticleShapes.clearModels(sl, singer, SONG_TAG + heaven.id);
        emblemOver(sl, singer, heaven, true);
        flatRing(sl, RING_SCRIPT_FLAT.color(tint(230, glowOf(heaven))), singer.position(), 2.6, 24, 0);
        ParticleShapes.burst(sl, GLYPHS.color(tint(255, glowOf(heaven))), brow(singer), 10, 0.04, 0.14);
        play(sl, singer.position(), "song_starts", 0.9f, 1f);
    }

    /** It goes on turning where the one before it is by now. */
    private static void emblemOver(ServerLevel sl, LivingEntity singer, Heaven heaven, boolean first) {
        String tag = EMBLEM_TAG + heaven.id;
        ParticleShapes.clearModels(sl, singer, tag);
        ModelFx sign = emblem(heaven).tag(tag).aura(tint(70, glowOf(heaven)), 0.05f, 3).scale(0.85f * signSize(singer)).lifetime(EMBLEM_STAYS).fade(first ? 4 : 0, 12).spin(EMBLEM_TURNS);
        if (first) sign = sign.key(0, ModelFx.pose().up(-1f).scale(0.15f)).key(12, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK);
        ParticleShapes.modelOn(sl, sign, singer, over(singer, EMBLEM_OVER), sl.getGameTime() * EMBLEM_TURNS % 360, 0, 0);
    }

    /** One bar at exactly its own pitch: the next one takes over where it ends (never EverlastingFx.play, which varies the pitch a little). */
    private static void bar(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        Spells.sound(sl, at, ModSounds.everlasting(name), volume, pitch);
    }

    static void bar(ServerLevel sl, LivingEntity mouth, Heaven heaven, int bar, int swell, double radius, boolean second) {
        bar(sl, mouth.position(), "song_" + heaven.id + "_" + (bar + 1), (second ? 0.8f : 1.6f) + 0.15f * swell, 1f);
        if (bar == 0) emblemOver(sl, mouth, heaven, false);
        if (heaven != Heaven.FORMLESS) {
            int glow = glowOf(heaven);
            voiceRings(sl, mouth, heaven == Heaven.LEAD ? 0x9FB0C6 : heaven.rgb, false);
            fronts(sl, mouth.position(), radius, tint(second ? 90 : 135 + 25 * swell, glow), 24, 3, 0.7f + 0.15f * swell);
            scriptRing(sl, mouth.position(), 2.2 + 0.7 * bar, 0.4f, tint(second ? 110 : 185, glow), 34, 2);
        }
        switch (heaven.id) {
            case "lead" -> dirge(sl, mouth, bar);
            case "tin" -> serenade(sl, mouth, bar);
            case "bronze" -> anthem(sl, mouth, bar);
            case "iron" -> capriccio(sl, mouth, bar);
            case "mixed" -> warSong(sl, mouth, bar);
            case "silver" -> lullaby(sl, mouth, bar);
            case "gold" -> aria(sl, mouth, bar);
            default -> unsung(sl, mouth, bar);
        }
    }

    static void climax(ServerLevel sl, LivingEntity mouth, Heaven heaven, int swell, double radius, boolean second) {
        bar(sl, mouth.position(), "song_" + heaven.id + "_5", (second ? 1f : 2.2f) + 0.2f * swell, 1f);
        float grown = (second ? 0.75f : 1f) + 0.1f * swell;
        if (heaven != Heaven.FORMLESS) {
            voiceRings(sl, mouth, heaven == Heaven.LEAD ? 0x9FB0C6 : heaven.rgb, true);
            fronts(sl, mouth.position(), radius, tint(second ? 150 : 235, glowOf(heaven)), 20, 5, 1f + 0.2f * swell);
            scriptRing(sl, mouth.position(), Math.min(radius * 0.4, 8), 0.7f, tint(220, glowOf(heaven)), 36, 6);
        }
        switch (heaven.id) {
            case "lead" -> greatBell(sl, mouth, grown);
            case "tin" -> greatBlossom(sl, mouth, grown);
            case "bronze" -> thunder(sl, mouth, grown, radius);
            case "iron" -> whirl(sl, mouth, grown, radius);
            case "mixed" -> spears(sl, mouth, grown);
            case "silver" -> eyeCloses(sl, mouth, grown);
            case "gold" -> zenith(sl, mouth, grown);
            default -> doorOpens(sl, mouth, grown, radius);
        }
    }

    static void ends(ServerLevel sl, LivingEntity singer, Heaven heaven, boolean broken) {
        ParticleShapes.clearModels(sl, singer, EMBLEM_TAG + heaven.id);
        ParticleShapes.clearModels(sl, singer, SONG_TAG + heaven.id);
        if (heaven == Heaven.MIXED) ParticleShapes.clearModels(sl, singer.position(), inTheGround(singer));
        Vec3 at = singer.position().add(over(singer, EMBLEM_OVER));
        ModelFx sign = emblem(heaven).scale(0.85f * signSize(singer));
        float yaw = sl.getGameTime() * EMBLEM_TURNS % 360;
        if (broken) {                                                                         // it tips over, falls and bursts
            ParticleShapes.model(sl, sign.lifetime(13).fade(0, 2).key(4, ModelFx.pose().roll(24).up(0.1f), ModelFx.Ease.OUT).key(13, ModelFx.pose().roll(150).up(-1.4f).right(0.7f), ModelFx.Ease.IN), at, yaw, 0, 0);
            Later.run(sl, 12, () -> {
                ParticleShapes.burst(sl, sparkOf(heaven), at.add(0, -1.3, 0), 14, 0.08, 0.3);
                ParticleShapes.burst(sl, GLYPHS.color(RED_SCRIPT), at.add(0, -1.3, 0), 6, 0.05, 0.18);
            });
            flatRing(sl, RING_THIN_FLAT.color(tint(220, RED_SCRIPT)), singer.position(), 2.4, 14, 12);
            play(sl, singer.position(), "song_breaks", 1.1f, 1f);
            return;
        }
        ParticleShapes.model(sl, sign.lifetime(24).fade(0, 16).spin(6f).key(24, ModelFx.pose().up(1.1f).scale(0.5f), ModelFx.Ease.IN), at, yaw, 0, 0);
        ParticleShapes.burst(sl, GLYPHS.color(tint(255, glowOf(heaven))), at, 6, 0.02, 0.08);
        play(sl, singer.position(), "song_ends", 0.8f, 1f);
    }

    /** Ticks from the beginning of this bar until the climax has begun: how long what is added now stays. */
    private static int untilClimax(int bar) {
        return BAR * (BARS - bar) + 16;
    }

    private static ModelFx keeps(ModelFx model, Heaven heaven) {
        return model.tag(SONG_TAG + heaven.id);
    }

    /** The tag of what stands in the ground and not on the singer. */
    private static String inTheGround(LivingEntity singer) {
        return SONG_TAG + singer.getUUID();
    }

    private static Vec3 round(double degrees, double far, double up) {
        return new Vec3(Math.cos(Math.toRadians(degrees)) * far, up, Math.sin(Math.toRadians(degrees)) * far);
    }

    // =========================
    // Lead: Dirge
    // =========================

    private static void dirge(ServerLevel sl, LivingEntity mouth, int bar) {
        int stays = untilClimax(bar);
        ModelFx bell = keeps(BELL_LEAD, Heaven.LEAD).scale(1.15f + 0.12f * bar).lifetime(stays).fade(5, 10).key(0, ModelFx.pose().up(2.2f)).key(8, ModelFx.pose().up(0), ModelFx.Ease.OUT);
        ParticleShapes.modelOn(sl, tolls(bell, 12, stays, 20, 24), mouth, round(45 + 90 * bar, 3.1, mouth.getBbHeight() + 2.9), 90 * bar - 45, 0, 0);
        for (int i = 0; i < 3; i++) {
            Vec3 at = somewhere(sl, mouth, 2, 9);
            ParticleShapes.model(sl, TEAR.scale(0.7f + 0.2f * i).delay(4 + i * 10).lifetime(11).fade(2, 0).key(0, ModelFx.pose().up(5.5f)).key(11, ModelFx.pose().up(0.3f), ModelFx.Ease.IN), at, 0, 0, 0);
            flatRing(sl, RING_THIN_FLAT.color(tint(210, 0x9FB0C6)), at, 0.8, 12, 14 + i * 10);
        }
        ParticleShapes.burst(sl, sparkOf(Heaven.LEAD), brow(mouth).add(0, 2, 0), 4, 0.02, 0.08);
    }

    /** Swings from one side to the other, 'beat' ticks each way. */
    private static ModelFx tolls(ModelFx bell, int first, int until, int beat, float wide) {
        for (int t = first, i = 0; t < until && i < 24; t += beat, i++) bell = bell.key(t, ModelFx.pose().roll(i % 2 == 0 ? wide : -wide), ModelFx.Ease.IN_OUT);
        return bell;
    }

    /** It comes down over their head and stops there, and everything round it is pressed to the ground. */
    private static void greatBell(ServerLevel sl, LivingEntity mouth, float grown) {
        float size = 3.6f * grown;
        double rim = mouth.getBbHeight() + 1.5 + 1.4 * size;                                  // its foot stays over them
        ModelFx bell = keeps(BELL_LEAD, Heaven.LEAD).scale(size).lifetime(48).fade(4, 14).key(0, ModelFx.pose().up(9f)).key(8, ModelFx.pose().up(0), ModelFx.Ease.IN)
                .key(11, ModelFx.pose().up(0.35f), ModelFx.Ease.OUT).key(14, ModelFx.pose().up(0), ModelFx.Ease.IN);
        ParticleShapes.modelOn(sl, tolls(bell, 22, 46, 10, 9), mouth, new Vec3(0, rim, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        Vec3 at = mouth.position();
        Later.run(sl, 8, () -> {
            for (int i = 0; i < 2; i++) flatRing(sl, RING_SHOCK_FLAT.color(tint(230 - i * 60, 0x9FB0C6)), at, WIDEST_SHEET - 2 * i, 15, i * 4);
            for (int i = 0; i < 6; i++) {                                                     // the weight of it, seen: lines come straight down
                Vec3 down = at.add(round(i * 60 + 20, 3.4 + 1.6 * (i % 2), 0));
                ParticleShapes.slashBetween(sl, THREAD.color(tint(190, 0xB4C2D4)).width(0.16f).taper(SlashFx.Taper.COMET).delay(i).lifetime(9), down.add(0, 5.5, 0), down.add(0, 0.1, 0));
            }
            ParticleShapes.ring(sl, sparkOf(Heaven.LEAD), at.add(0, 0.4, 0), 2.6, 14, 0.22);
        });
    }

    // =========================
    // Tin: Serenade
    // =========================

    private static void serenade(ServerLevel sl, LivingEntity mouth, int bar) {
        if (bar == 0) blossom(sl, mouth, 1.7f, 50);
        for (int i = 0; i < 2 + bar; i++) {
            Vec3 at = somewhere(sl, mouth, 1.8, 6);
            ParticleShapes.model(sl, BLOSSOM.scale(0.9f + 0.5f * sl.getRandom().nextFloat()).delay(i * 6).lifetime(70).fade(2, 18).key(0, ModelFx.pose().frame(0).scale(0.2f))
                    .key(8, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(24, ModelFx.pose().frame(3), ModelFx.Ease.OUT_BACK).key(70, ModelFx.pose().spin(40)), at, sl.getRandom().nextFloat() * 360, 0, 0);
        }
        if (bar % 2 == 1) {
            ParticleShapes.modelOn(sl, tolls(BELL_TIN.scale(0.95f).lifetime(40).fade(3, 8).key(0, ModelFx.pose().scale(0.3f)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK), 9, 38, 7, 26),
                    mouth, round(bar * 90 + 30, 1.9, mouth.getBbHeight() + 0.9), 0, 0, 0);
        }
        for (int i = 0; i < 9; i++) ParticleShapes.spawn(sl, PETAL, mouth.position().add(round(i * 40, 1.5 + 0.35 * i, 2.6 + 0.2 * (i % 3))), round(i * 40 + 90, 0.07, -0.01));
    }

    private static void greatBlossom(ServerLevel sl, LivingEntity mouth, float grown) {
        float turn = sl.getRandom().nextFloat() * 72;
        ModelFx great = BLOSSOM.lifetime(60).fade(3, 18).spin(0.6f).key(0, ModelFx.pose().frame(0.5f).scale(0.2f)).key(16, ModelFx.pose().frame(3).scale(1f), ModelFx.Ease.OUT_BACK).key(60, ModelFx.pose().scale(1.08f));
        ParticleShapes.modelOn(sl, great.unseenByWearer().scale(4.4f * grown), mouth, new Vec3(0, 0.03, 0), turn, 0, 0);
        ParticleShapes.modelOn(sl, great.firstPersonOnly().scale(4.4f * grown, 1.2f, 4.4f * grown), mouth, new Vec3(0, 0.03, 0), turn, 0, 0);      // for whoever stands in it the petals lie low
        flatRing(sl, RING_SOUND_FLAT.color(tint(230, 0xFFC6DA)), mouth.position(), WIDEST_SHEET, 26, 6);
        Later.run(sl, 9, () -> ParticleShapes.ring(sl, PETAL.gravity(0.05f), mouth.position().add(0, 1, 0), 1.2, 26, 0.34));
        Later.run(sl, 16, () -> ParticleShapes.ring(sl, MOTE.color(0xFFFFC6DA), mouth.position().add(0, 0.6, 0), 1.8, 12, 0.1));
    }

    // =========================
    // Bronze: Anthem
    // =========================

    private static void anthem(ServerLevel sl, LivingEntity mouth, int bar) {
        int stays = untilClimax(bar) + 30;
        float x = (bar % 2 == 0 ? 1 : -1) * (1.15f + 0.6f * bar);                             // one more behind them, right, left, right, left
        ModelFx standard = keeps(STANDARD, Heaven.BRONZE).unseenByWearer().scale(1.05f + 0.06f * bar).lifetime(stays).fade(3, 12)
                .key(0, ModelFx.pose().forward(-1.1f - 0.2f * bar).right(x).up(-2.6f)).key(9, ModelFx.pose().up(0), ModelFx.Ease.OUT_BACK);
        for (int t = 9, i = 0; t < stays; t += 11, i++) standard = standard.key(t + 11, ModelFx.pose().frame(i % 2 == 0 ? 3 : 0), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOnTurning(sl, standard, mouth, Vec3.ZERO, -Math.signum(x) * 8, 0, 0);
        Vec3 at = mouth.position();
        for (int i = 0; i < 4; i++) {                                                         // pillars of light, like a hall
            Vec3 foot = at.add(round(45 + 90 * i, 3.6, 0));
            ParticleShapes.slashBetween(sl, THREAD.color(tint(120 + 25 * bar, 0xFFD79A)).width(0.5f).delay(4).lifetime(28).sweep(6), foot, foot.add(0, 5, 0));
        }
        bolts(sl, at, 1 + bar / 2, 4.5, 0.55f);
        ParticleShapes.ring(sl, sparkOf(Heaven.BRONZE), at.add(0, 0.3, 0), 1.8, 6, 0.1);
    }

    private static void bolts(ServerLevel sl, Vec3 round, int count, double far, float width) {
        float start = sl.getRandom().nextFloat() * 360;
        for (int i = 0; i < count; i++) {
            Vec3 foot = round.add(round(start + i * 360.0 / count, far, 0)), top = foot.add(SpellFx.jitter(1.6)).add(0, 7, 0);
            ParticleShapes.slashBetween(sl, LINE_THUNDER.color(0xF0FFC27A).core(0xF0FFF7E4).width(width).delay(2 + i * 2).lifetime(8).sweep(2), top, foot);
        }
    }

    private static void thunder(ServerLevel sl, LivingEntity mouth, float grown, double radius) {
        Vec3 at = mouth.position();
        bolts(sl, at, 7, Math.min(radius * 0.32, 8), 0.95f * grown);
        for (int i = 0; i < 2; i++) flatRing(sl, RING_SHOCK_FLAT.color(tint(240 - 60 * i, 0xFFD79A)), at, WIDEST_SHEET - 2 * i, 13, 2 + i * 4);
        ParticleShapes.modelOn(sl, emblem(Heaven.BRONZE).aura(0x80FFC27A, 0.05f, 3).scale(2.6f * grown).lifetime(34).fade(2, 14).key(0, ModelFx.pose().up(-1.2f).scale(0.3f)).key(8, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK)
                .key(34, ModelFx.pose().up(0.8f)), mouth, over(mouth, 2.6), mouth.getYRot(), 0, 0);
        Later.run(sl, 4, () -> ParticleShapes.ring(sl, sparkOf(Heaven.BRONZE), at.add(0, 0.8, 0), 1.6, 22, 0.6));
    }

    // =========================
    // Iron: Capriccio
    // =========================

    private static void capriccio(ServerLevel sl, LivingEntity mouth, int bar) {
        for (int i = 0; i < 3 + bar / 2; i++) {                                               // here, there, back again: never the way one would think
            ModelFx note = NOTES[(i + bar) % 2].color(0xFFFFFFFF).aura(0x60B8F0FF, 0.04f, 2).scale(1f).delay(i * 3).lifetime(37 - i * 3).fade(2, 6).spin(9f).key(0, ModelFx.pose().scale(0.2f).up(0.4f));
            for (int t = 5; t < 36 - i * 3; t += 6) {
                double a = sl.getRandom().nextDouble() * Math.TAU, r = 1.3 + sl.getRandom().nextDouble() * 1.7;
                note = note.key(t, ModelFx.pose().scale(1f).forward((float) (Math.cos(a) * r)).right((float) (Math.sin(a) * r)).up(0.1f + sl.getRandom().nextFloat() * 1.5f), ModelFx.Ease.OUT);
            }
            ParticleShapes.modelOn(sl, note, mouth, new Vec3(0, mouth.getBbHeight() * 0.6, 0), 0, 0, 0);
        }
        float start = sl.getRandom().nextFloat() * 360;
        for (int i = 0; i < 2; i++) {
            ParticleShapes.slash(sl, ARC_QUICK.color(0xE0CDECF5).width(0.5f).taper(SlashFx.Taper.COMET).radius(1.4f).endRadius(2.6f).arc(bar % 2 == 0 ? 280 : -280).delay(i * 8).lifetime(16).sweep(8), mouth.position().add(0, 0.7 + 0.9 * i, 0), start + i * 180, i * 14 - 7, 0);
        }
        if (bar % 2 == 0) ParticleShapes.modelOnTurning(sl, WINGED_RING.scale(1.1f).lifetime(24).fade(2, 12).key(0, ModelFx.pose().scale(0.3f)).key(8, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(24, ModelFx.pose().up(1.1f)), mouth, new Vec3(0, 0.45, 0), 0, 0, 0);
        for (int i = 0; i < 5; i++) ParticleShapes.spawn(sl, NOTE, mouth.position().add(SpellFx.jitter(2)).add(0, 1.6, 0), SpellFx.jitter(0.12));
    }

    /** The notes break out and whirl away in spirals. */
    private static void whirl(ServerLevel sl, LivingEntity mouth, float grown, double radius) {
        float far = (float) Math.min(radius * 0.4, 9);
        Vec3 at = mouth.position();
        for (int i = 0; i < 3; i++) {
            ParticleShapes.slash(sl, ARC_QUICK.color(0xF0CDECF5).core(0x90FFFFFF).width(1f * grown).radius(0.8f).endRadius(far).arc(420).delay(i * 3).lifetime(26).sweep(13), at.add(0, 0.5 + 0.9 * i, 0), i * 120, 0, 0);
        }
        for (int i = 0; i < 6; i++) {
            ModelFx note = NOTES[i % 2].aura(0x60B8F0FF, 0.04f, 2).scale(0.95f * grown).lifetime(32).fade(2, 10).spin(14f);
            for (int step = 0; step <= 8; step++) {                                           // outward and round
                double a = Math.toRadians(i * 60 + step * 50), r = 0.9 + (far - 1) * step / 8.0;
                note = note.key(step * 4, ModelFx.pose().forward((float) (Math.cos(a) * r)).right((float) (Math.sin(a) * r)).up(0.25f * step));
            }
            ParticleShapes.model(sl, note, at.add(0, 0.9, 0), 0, 0, 0);
        }
        for (int i = 0; i < 2; i++) ParticleShapes.model(sl, WINGED_RING.scale(2.6f * grown).delay(i * 5).lifetime(24).fade(1, 14).key(0, ModelFx.pose().scale(0.2f)).key(24, ModelFx.pose().scale(1.2f).spin(200).up(0.8f + i), ModelFx.Ease.OUT), at.add(0, 1 + 0.6 * i, 0), mouth.getYRot() + i * 90, 0, 0);
        ParticleShapes.burst(sl, sparkOf(Heaven.IRON), chest(mouth), 18, 0.2, 0.55);
    }

    // =========================
    // Mixed metal: War Song
    // =========================

    private static void warSong(ServerLevel sl, LivingEntity mouth, int bar) {
        if (bar == 0) drums(sl, mouth);
        Vec3 at = mouth.position();
        for (int i = 0; i < 10; i++) {                                                        // red rain
            Vec3 drop = at.add(round(sl.getRandom().nextInt(360), 1.5 + sl.getRandom().nextDouble() * 6.5, 0));
            ParticleShapes.slashBetween(sl, THREAD.color(tint(200, 0xE0483A)).width(0.045f).taper(SlashFx.Taper.COMET).delay(i * 3).lifetime(6).sweep(3), drop.add(0.3, 5.5, 0), drop.add(0, 2.2, 0));
        }
        Vec3 foot = Spells.groundAt(mouth, sl, at.add(round(35 + bar * 97, 3.1 + 0.4 * (bar % 2), 0.2)));
        spear(sl, inTheGround(mouth), foot, 1f, 6, untilClimax(bar), bar);
        ParticleShapes.burst(sl, sparkOf(Heaven.MIXED), at.add(0, 0.6, 0), 5, 0.06, 0.2);
    }

    /** Two drums beside the singer, beaten by nobody, twice as fast in the last two bars. */
    private static void drums(ServerLevel sl, LivingEntity mouth) {
        int stays = untilClimax(0) + 34;
        for (int side = -1; side <= 1; side += 2) {
            float x = side * (1.25f + 0.3f * wide(mouth));
            ModelFx drum = keeps(DRUM, Heaven.MIXED).scale(0.9f).lifetime(stays).fade(5, 10).during(0, 0, ModelFx.pose().right(x).forward(0.45f).up(-0.8f)).during(0, 7, ModelFx.pose().up(0), ModelFx.Ease.OUT_BACK);
            ModelFx stick = keeps(STICK, Heaven.MIXED).scale(0.95f).lifetime(stays).fade(5, 10).during(0, 0, ModelFx.pose().right(x + side * 0.55f).forward(0.45f).up(0.95f).roll(side * -20));
            int beat = side > 0 ? 9 : 19, count = 0;
            while (beat < stays - 8 && count++ < 14) {                                        // up, down, and the drum jumps
                stick = stick.during(beat - 6, beat - 3, ModelFx.pose().roll(side * 12), ModelFx.Ease.OUT).during(beat - 3, beat, ModelFx.pose().roll(side * -52), ModelFx.Ease.IN).during(beat, beat + 3, ModelFx.pose().roll(side * -20), ModelFx.Ease.OUT);
                drum = drum.during(beat, beat + 1, ModelFx.pose().scale(1.07f)).during(beat + 1, beat + 5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
                beat += beat < BAR * 2 ? 20 : 10;
            }
            ParticleShapes.modelOnTurning(sl, drum, mouth, new Vec3(0, 0.02, 0), 0, 0, 0);
            ParticleShapes.modelOnTurning(sl, stick, mouth, new Vec3(0, 0.02, 0), 0, 0, 0);
        }
    }

    private static void spear(ServerLevel sl, String tag, Vec3 foot, float size, int falls, int stays, int which) {
        float lean = 7 + which * 5 % 11;
        ParticleShapes.model(sl, SPEAR.tag(tag).scale(size).lifetime(stays).fade(1, 9).key(0, ModelFx.pose().up(8f).roll(lean)).key(falls, ModelFx.pose().up(-0.15f), ModelFx.Ease.IN)
                .key(falls + 2, ModelFx.pose().roll(lean + 7)).key(falls + 4, ModelFx.pose().roll(lean - 3)).key(falls + 7, ModelFx.pose().roll(lean)), foot, which * 77, 0, 0);
    }

    private static void spears(ServerLevel sl, LivingEntity mouth, float grown) {
        Vec3 at = mouth.position();
        for (int i = 0; i < 8; i++) spear(sl, "", Spells.groundAt(mouth, sl, at.add(round(i * 45, 4.6 * grown, 0.2))), 1.25f * grown, 6 + i / 2, 40, i);
        float size = 1.35f * grown;                                                           // two swords meet over their head, points up
        for (int side = -1; side <= 1; side += 2) {
            ParticleShapes.modelOnTurning(sl, SWORD.scale(size).lifetime(38).fade(1, 10).key(0, ModelFx.pose().right(side * 2.6f).up(1.9f * size).roll(180 + side * 80)).key(7, ModelFx.pose().right(side * 0.62f * size).roll(180 + side * 34), ModelFx.Ease.IN)
                    .key(9, ModelFx.pose().roll(180 + side * 40), ModelFx.Ease.OUT).key(12, ModelFx.pose().roll(180 + side * 35), ModelFx.Ease.IN_OUT).key(38, ModelFx.pose().up(1.9f * size + 0.5f)), mouth, new Vec3(0, mouth.getBbHeight() + 0.4, side * 0.02), 0, 0, 0);
        }
        Later.run(sl, 7, () -> {
            ParticleShapes.burst(sl, sparkOf(Heaven.MIXED), at.add(0, mouth.getBbHeight() + 2.2, 0), 16, 0.1, 0.4);
            flatRing(sl, RING_SHOCK_FLAT.color(tint(235, 0xFF7A5C)), at, WIDEST_SHEET, 14, 0);
            for (int i = 0; i < 6; i++) {
                Vec3 from = at.add(round(i * 60 + 15, 2, 0.9)), to = at.add(round(i * 60 + 45, 6.5, 1.2));
                ParticleShapes.slashBetween(sl, LINE_INK.color(0xE0C23A2E).width(0.5f).delay(i).lifetime(10).sweep(2), from, to);
            }
        });
    }

    // =========================
    // Silver: Lullaby
    // =========================

    private static void lullaby(ServerLevel sl, LivingEntity mouth, int bar) {
        int stays = untilClimax(0);
        if (bar == 0) {
            ParticleShapes.modelOn(sl, keeps(MOON, Heaven.SILVER).aura(0x60C9DCFF, 0.07f, 3).scale(2.1f).lifetime(stays).fade(14, 14).key(0, ModelFx.pose().up(-1f).right(1.4f)).key(stays, ModelFx.pose().up(0.7f).right(-1.4f), ModelFx.Ease.IN_OUT),
                    mouth, over(mouth, 2.9).add(Spells.flatLook(mouth).scale(-0.8)), mouth.getYRot(), 0, 0);
        }
        for (int i = 0; i < 2 + bar / 2; i++) {                                               // eyes that are already shut sink through the air
            Vec3 at = mouth.position().add(round(sl.getRandom().nextInt(360), 2.4 + sl.getRandom().nextDouble() * 4, 2.6 + sl.getRandom().nextDouble()));
            facing(sl, LID.scale(0.65f + 0.15f * sl.getRandom().nextInt(3)).delay(i * 9).lifetime(40).fade(10, 14).key(0, ModelFx.pose().up(0.5f).roll(-7)).key(40, ModelFx.pose().up(-1.3f).roll(7), ModelFx.Ease.IN_OUT), at);
        }
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, sparkOf(Heaven.SILVER), mouth.position().add(round(i * 60 + bar * 25, 1.5 + i * 0.6, 3)), new Vec3(0, -0.035, 0));
    }

    /** Over them hangs one great eye. It looks at everyone, and then it is tired. */
    private static void eyeCloses(ServerLevel sl, LivingEntity mouth, float grown) {
        Vec3 at = mouth.position().add(0, mouth.getBbHeight() + 2.6 * grown, 0);
        facing(sl, EYE.color(0xFFDCE6FF).scale(3.4f * grown).lifetime(34).fade(5, 5).key(0, ModelFx.pose().frame(3)).key(8, ModelFx.pose()).key(14, ModelFx.pose().frame(1.4f), ModelFx.Ease.IN_OUT).key(18, ModelFx.pose().frame(2.3f), ModelFx.Ease.IN_OUT).key(31, ModelFx.pose().frame(0), ModelFx.Ease.IN), at);
        facing(sl, LID.scale(1.75f * grown).delay(28).lifetime(26).fade(6, 14).key(26, ModelFx.pose().up(-0.7f), ModelFx.Ease.IN_OUT), at);
        flatRing(sl, RING_THIN_FLAT.color(0xE0DCE6F5), mouth.position(), WIDEST_SHEET, 30, 26);
        Later.run(sl, 28, () -> {
            for (int i = 0; i < 18; i++) ParticleShapes.spawn(sl, sparkOf(Heaven.SILVER), mouth.position().add(round(i * 20, 1 + 0.35 * i, 3.6)), new Vec3(0, -0.05, 0));
        });
    }

    // =========================
    // Gold: Aria of the Rising Sun
    // =========================

    private static double sunHeight(int bar) {
        return 0.9 + 0.85 * bar;
    }

    private static float sunSize(int bar) {
        return 0.55f + 0.17f * bar;
    }

    private static void aria(ServerLevel sl, LivingEntity mouth, int bar) {
        sunClimbs(sl, mouth, Math.max(0, bar - 1), bar, BAR + 6, bar == 0, 1f);
        flatRing(sl, RING_THIN_FLAT.color(tint(120 + 35 * bar, 0xFFE9A0)), mouth.position(), 2.5 + bar, 26, 0);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, sparkOf(Heaven.GOLD), mouth.position().add(round(i * 60 + bar * 20, 1.4 + 0.3 * bar, 0.2)), new Vec3(0, 0.09 + 0.01 * i, 0));
    }

    /** The sun over the singer goes from the height of one bar to that of another. Its light turns its face to everyone who looks. */
    private static void sunClimbs(ServerLevel sl, LivingEntity mouth, int from, int to, int stays, boolean rises, float grown) {
        ParticleShapes.clearModels(sl, mouth, SONG_TAG + Heaven.GOLD.id);
        Vec3 at = over(mouth, 1.6);
        float a = sunSize(from), b = sunSize(to) * grown;
        ModelFx.Pose low = ModelFx.pose().up((float) sunHeight(from) - (rises ? 0.9f : 0)).scale(rises ? 0.2f : a), high = ModelFx.pose().up((float) sunHeight(to)).scale(b);
        ParticleShapes.modelOn(sl, keeps(SUN, Heaven.GOLD).lifetime(stays).fade(rises ? 4 : 0, 8).spin(2f).key(0, low).key(18, high, ModelFx.Ease.IN_OUT), mouth, at, sl.getGameTime() * 2f % 360, 0, 0);
        float shine = Math.min(b * (2.2f + 0.35f * to), 4f), before = Math.min(a * (2.2f + 0.35f * from), 4f);       // no wider than twelve blocks
        ModelFx light = keeps(CORONA, Heaven.GOLD).color(tint(150 + 25 * to, 0xFFFFFF)).lifetime(stays).fade(rises ? 4 : 0, 8).key(0, low.scale(rises ? 0.4f : before).roll(0)).key(18, high.scale(shine).roll(16), ModelFx.Ease.IN_OUT)
                .key(stays, ModelFx.pose().roll(44));
        showOn(sl, mouth, light, at);
    }

    private static void zenith(ServerLevel sl, LivingEntity mouth, float grown) {
        sunClimbs(sl, mouth, 3, 4, 46, false, 2f * grown);
        Vec3 at = mouth.position().add(over(mouth, 1.6)).add(0, sunHeight(4), 0);
        Later.run(sl, 13, () -> {                                                             // it flares up
            facing(sl, CORONA.color(0xC0FFFFFF).scale(4.6f * grown).lifetime(24).fade(1, 18).key(0, ModelFx.pose().scale(0.3f)).key(24, ModelFx.pose().scale(1f).roll(30), ModelFx.Ease.OUT), at);
            for (int i = 0; i < 8; i++) {                                                     // and its rays strike the ground
                Vec3 foot = mouth.position().add(round(i * 45 + 10, 4.5 + 2 * (i % 2), 0));
                ParticleShapes.slashBetween(sl, THREAD.color(tint(170, 0xFFE08A)).width(0.4f).taper(SlashFx.Taper.COMET).delay(i % 3).lifetime(18).sweep(4), at, foot);
            }
            flatRing(sl, RING_THIN_FLAT.color(0xF0FFE08A), mouth.position(), WIDEST_SHEET, 18, 3);
            ParticleShapes.burst(sl, sparkOf(Heaven.GOLD), at, 20, 0.15, 0.5);
        });
    }

    // =========================
    // Formless: The Unsung
    // =========================

    private static void unsung(ServerLevel sl, LivingEntity mouth, int bar) {
        Vec3 lips = mouth(mouth);
        for (int i = 0; i < 5 + bar; i++) {                                                   // light goes the wrong way, into the mouth
            Vec3 way = round(i * 360.0 / (5 + bar) + bar * 31, 3.4 + 0.6 * (i % 3), 0.9 * Math.sin(i * 2.1)), bent = way.scale(0.45).add(0, 0.55, 0);
            ParticleShapes.slashBetween(sl, THREAD.color(tint(150, i % 2 == 0 ? 0xFFFFFF : LILAC)).width(0.045f).delay(i % 4 * 3).lifetime(12).sweep(6), lips.add(way), lips.add(bent));
            ParticleShapes.slashBetween(sl, THREAD.color(tint(190, i % 2 == 0 ? 0xFFFFFF : LILAC)).width(0.045f).taper(SlashFx.Taper.COMET).delay(i % 4 * 3 + 5).lifetime(10).sweep(4), lips.add(bent), lips);
        }
        ParticleShapes.modelOnTurning(sl, RING_VOID_FLAT.scale(7f + bar).lifetime(34).fade(12, 4).key(0, ModelFx.pose().scale(1f)).key(34, ModelFx.pose().scale(0.12f).spin(60), ModelFx.Ease.IN), mouth, new Vec3(0, 0.07, 0), bar * 40, 0, 0);
        ModelFx almost = lying("gate_formless").color(tint(60 + 25 * bar, 0xFFFFFF)).unseenByWearer().delay(10).lifetime(12).fade(3, 7).key(0, ModelFx.pose().forward(-1.9f).yaw(180));   // for half a second there is a door behind them
        ParticleShapes.modelOnTurning(sl, almost, mouth, Vec3.ZERO, 0, 0, 0);
        ParticleShapes.spawn(sl, sparkOf(Heaven.FORMLESS), lips, SpellFx.jitter(0.05));
    }

    private static void doorOpens(ServerLevel sl, LivingEntity mouth, float grown, double radius) {
        Vec3 look = Spells.flatLook(mouth), at = Spells.groundAt(mouth, sl, mouth.position().add(look.scale(-2.2)));
        voidDoor(sl, at, mouth.getYRot(), 1.35f * grown, 56);
        Vec3 center = mouth.position();
        Later.run(sl, 12, () -> {                                                             // the silence itself rolls out, black
            for (int i = 1; i <= 5; i++) {
                double r = radius * i / 5;
                ring(sl, ARC_INK.color(tint(250 - 25 * i, 0x0C0820)).width(1.3f).delay(i * 4).lifetime(12), center, r);
                ring(sl, ARC_SOUND.color(tint(150 - 15 * i, 0xEDE6FF)).width(0.5f).delay(i * 4 + 1).lifetime(9), center, r - 0.6);
            }
            for (int i = 0; i < 3; i++) flatRing(sl, RING_VOID_FLAT, center, WIDEST_SHEET, 20, i * 5);
            ParticleShapes.burst(sl, sparkOf(Heaven.FORMLESS).size(0.13f), at.add(0, 2, 0), 16, 0.1, 0.4);
        });
        scriptRing(sl, center, Math.min(radius * 0.4, 8), 0.7f, tint(220, 0xFFFFFF), 40, 14);
    }

    // =========================
    // On whoever it reaches: a model, a line or two and a few sparks, for up to twenty of them at once
    // =========================

    static void strikes(ServerLevel sl, LivingEntity target, Heaven heaven, boolean climax) {
        float size = signSize(target);
        Vec3 eyes = new Vec3(0, target.getEyeHeight(), 0);
        ParticleShapes.burst(sl, sparkOf(heaven), brow(target), climax ? 7 : 3, 0.03, climax ? 0.18 : 0.09);
        switch (heaven.id) {
            case "lead" -> {
                if (climax) weight(sl, target, 40, 1f);                                       // it is held down for as long
                else ParticleShapes.modelOn(sl, TEAR.scale(0.6f * size).lifetime(9).fade(1, 1).key(0, ModelFx.pose().up(2.2f)).key(8, ModelFx.pose().up(0.1f), ModelFx.Ease.IN), target, over(target, 0), 0, 0, 0);
            }
            case "tin" -> {
                for (int i = 0; i < (climax ? 6 : 2); i++) ParticleShapes.spawn(sl, PETAL, head(target).add(SpellFx.jitter(0.5)).add(0, 0.7, 0), SpellFx.jitter(0.04));
                if (climax) blossom(sl, target, 1.3f, 40);
            }
            case "bronze" -> {
                Vec3 foot = target.position();
                if (climax) ParticleShapes.slashBetween(sl, LINE_THUNDER.color(0xF0FFC27A).core(0xF0FFF7E4).width(0.9f).lifetime(8).sweep(2), foot.add(SpellFx.jitter(1.2)).add(0, 7, 0), foot);
                flatRing(sl, RING_SHOCK_FLAT.color(tint(climax ? 235 : 130, 0xFFD79A)), foot, (climax ? 2.4 : 1.1) * wide(target), 11, climax ? 2 : 0);
            }
            case "iron" -> {
                ParticleShapes.modelOn(sl, orbiting(NOTES[climax ? 1 : 0].scale(0.42f * size).lifetime(18).fade(2, 5).spin(12f), 0.55 * wide(target), sl.getRandom().nextInt(360), climax ? 720 : 360, 18, 0, 0.3), target, over(target, 0.15), 0, 0, 0);
                if (climax) ParticleShapes.slash(sl, ARC_QUICK.color(0xE0CDECF5).width(0.5f).radius(0.6f * wide(target)).endRadius(1.7f * wide(target)).arc(400).lifetime(16).sweep(8), chest(target), sl.getRandom().nextInt(360), 0, 0);
            }
            case "mixed" -> {
                if (climax) showOn(sl, target, popping(sign("strike").color(0xFFFF6A5E).aura(0x60FF3A30, 0.05f, 2), 0.7f * size, 40), over(target, 0.5));
                else flatRing(sl, RING_THIN_FLAT.color(tint(190, 0xE0604A)), target.position(), 1.1 * wide(target), 12, 0);
            }
            case "silver" -> showOn(sl, target, LID.scale((climax ? 0.62f : 0.36f) * size).lifetime(climax ? 44 : 30).fade(6, 12).key(0, ModelFx.pose().forward(0.4f * wide(target)).up(climax ? 0.75f : 0.45f).scale(0.8f))
                    .key(climax ? 20 : 30, ModelFx.pose().up(climax ? 0.05f : 0.2f).scale(1f), ModelFx.Ease.IN_OUT), eyes);
            case "gold" -> {
                if (climax) sun(sl, target.position().add(over(target, 0.5)), 0.6f * size, 20);
                else showOn(sl, target, CORONA.scale(0.9f * size).lifetime(22).fade(5, 10).key(0, ModelFx.pose().scale(0.3f)).key(22, ModelFx.pose().scale(1f).roll(40), ModelFx.Ease.OUT), over(target, 0.1));     // the sun that rises in its mind
            }
            default -> {
                showOn(sl, target, RING_VOID.scale((climax ? 2.4f : 1.3f) * size).lifetime(climax ? 18 : 12).fade(3, 2).key(0, ModelFx.pose().scale(1f)).key(climax ? 18 : 12, ModelFx.pose().scale(0.08f).roll(60), ModelFx.Ease.IN), eyes);
                if (climax) flatRing(sl, RING_VOID_FLAT, target.position(), 2.2 * wide(target), 18, 16);
            }
        }
    }

    static void helps(ServerLevel sl, LivingEntity friend, Heaven heaven, boolean climax) {
        Vec3 foot = friend.position();
        for (int i = 0; i < (climax ? 6 : 3); i++) ParticleShapes.spawn(sl, sparkOf(heaven), foot.add(SpellFx.jitter(0.7)).add(0, 0.5, 0), new Vec3(0, 0.09, 0));
        switch (heaven.id) {
            case "tin" -> blossom(sl, friend, climax ? 1.7f : 0.95f, climax ? 46 : 30);
            case "iron" -> ParticleShapes.modelOnTurning(sl, WINGED_RING.unseenByWearer().scale((climax ? 1.3f : 0.8f) * wide(friend)).lifetime(22).fade(2, 10).key(0, ModelFx.pose().scale(0.4f)).key(8, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(22, ModelFx.pose().up(0.5f)), friend, new Vec3(0, 0.3, 0), 0, 0, 0);
            default -> {
                flatRing(sl, RING_SCRIPT_FLAT.color(tint(climax ? 230 : 150, glowOf(heaven))), foot, (climax ? 1.7 : 1.1) * wide(friend), 20, 0);
                if (!climax) return;
                ParticleShapes.modelOn(sl, emblem(heaven).unseenByWearer().aura(tint(80, glowOf(heaven)), 0.05f, 2).scale(0.5f * signSize(friend)).lifetime(34).fade(3, 10).spin(5f).key(0, ModelFx.pose().scale(0.2f)).key(7, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK),
                        friend, over(friend, 0.55), 0, 0, 0);
            }
        }
    }
}
