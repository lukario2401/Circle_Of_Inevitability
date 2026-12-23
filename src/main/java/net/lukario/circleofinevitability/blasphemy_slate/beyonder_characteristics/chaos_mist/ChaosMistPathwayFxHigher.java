package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayFx.above;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayFx.chest;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayFx.play;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayFx.shade;

/** The looks and sounds of keys 4 to 6 of the Chaos Mist Pathway: Ambition, the Mythical Form, Under the Table, Overseer, Vortex. */
final class ChaosMistPathwayFxHigher {

    private static ModelFx ground(String name) { return ModelFx.of("truth/" + name).pivot(8, 0, 8); }

    private static ModelFx floating(String name) { return ModelFx.of("truth/" + name).pivot(8, 8, 8); }

    // Ground things stand on their pivot, floating things turn round their middle.
    static final ModelFx CROWN = ground("ambition_crown").frames(2).smooth().seeThrough();
    static final ModelFx BRAND = floating("ambition_brand").glow().unshaded().seeThrough();
    static final ModelFx FIST = floating("reach_fist").seeThrough();
    static final ModelFx UNBOUND = floating("unbound").frames(3).smooth();
    static final ModelFx OFFER_TABLE = ground("offer_table").seeThrough();
    static final ModelFx DEALING_HAND = ground("dealing_hand").frames(2).smooth().seeThrough();
    static final ModelFx THIRD_CHAIR = ground("third_chair");
    static final ModelFx SEALED_TABLE = ground("sealed_table").seeThrough();
    static final ModelFx UNKNOWN_HAND = ground("unknown_hand").frames(3).smooth().seeThrough();
    static final ModelFx PURSE = floating("skim_purse").frames(2).smooth();
    static final ModelFx EYE = floating("overseer_eye").frames(3).smooth().glow();
    static final ModelFx HALO = floating("overseer_halo").glow().unshaded().seeThrough();
    static final ModelFx PANEL = floating("protection_panel").glow().unshaded().seeThrough();
    static final ModelFx CORE = floating("vortex_core").frames(4).seeThrough().glow();
    static final ModelFx KNOT = floating("vortex_knot").frames(2).smooth().glow();
    static final ModelFx THREAD = ground("vortex_thread").glow().unshaded().seeThrough();
    static final ModelFx FOG_INCOMPLETE = ground("fog_incomplete").frames(3).smooth().seeThrough().unshaded().unseenByWearer();
    static final ModelFx FOG_BODY = ground("fog_body").frames(4).smooth().seeThrough().unshaded().unseenByWearer();
    static final ModelFx FOG_FACE = floating("fog_face").frames(2).smooth().seeThrough().unshaded().unseenByWearer();
    static final ModelFx FOG_GIANT = ground("fog_giant").frames(4).smooth().seeThrough().unshaded().unseenByWearer();

    /** Soft banks of fog. (ChaosMistPathwayFx.MIST is a small puff: close to the eye it is a wall of squares.) */
    private static final ParticleFx FOG = ParticleFx.of("fx/fog_bank").color(0x66D4D4DA).endColor(0x00A8A8B0).size(0.55f).endSize(1.3f)
            .sizeRandom(0.35f).lifetime(26, 12).gravity(-0.006f).friction(0.9f).spin(0.8f).randomRotation();
    private static final ParticleFx FAR_FOG = FOG.color(0x70D8D8DE).endColor(0x00B4B4BC).gravity(0f).friction(0.98f).spin(0.4f).lifetime(30, 15);

    private static final String FOG_TAG = "truth_fog", FACE_TAG = "truth_fog_face", GIANT_TAG = "truth_fog_giant", OFFER_TAG = "truth_offer", TABLE_TAG = "truth_sealed_table", PURSE_TAG = "truth_skim",
            HALO_TAG = "truth_overseer", VORTEX_TAG = "truth_vortex";

    private ChaosMistPathwayFxHigher() {}

    /** Frame after frame round and round for 'ticks', one every 'beat'. */
    private static ModelFx looping(ModelFx model, int frames, int ticks, int beat) {
        ModelFx out = model.lifetime(ticks);
        for (int t = 0, i = 0; t <= ticks && i < 24; t += beat, i++) out = out.key(t, ModelFx.pose().frame(i % frames));
        return out;
    }

    /** Frame after frame there and back again: no jump from the last to the first. */
    private static int thereAndBack(int step, int frames) {
        int at = Math.floorMod(step, frames * 2 - 2);
        return at < frames ? at : frames * 2 - 2 - at;
    }

    private static void mist(ServerLevel sl, Vec3 at, int count, double speed) {
        ParticleShapes.burst(sl, FOG, at, count, 0.01, speed);
    }

    /** Mist that rolls away from the body along the ground: whoever stands in it still sees. */
    private static void mistAround(ServerLevel sl, LivingEntity who, int count, double speed) {
        ParticleShapes.ring(sl, FOG, who.position().add(0, 0.25, 0), 0.7 + who.getBbWidth() / 2, count, speed);
    }

    // =========================
    // Key 4: Ambition
    // =========================

    static void named(ServerLevel sl, ServerPlayer who, LivingEntity target) {
        ParticleShapes.modelOnFor(who, CROWN.scale(0.8f).lifetime(50).fade(4, 14)
                .key(0, ModelFx.pose().up(1.2f).scale(0.4f)).key(12, ModelFx.pose().up(0).scale(1f).frame(1), ModelFx.Ease.OUT_BACK), target, above(target, 0.75), who.getYRot() + 180, 0, 0);
        ambitious(sl, who);
        brand(who, target);
    }

    /** The one who wants it wears the crown already. */
    static void ambitious(ServerLevel sl, LivingEntity who) {
        ParticleShapes.modelOnTurning(sl, CROWN.scale(0.5f).lifetime(36).fade(4, 12).seenByWearer()
                .key(0, ModelFx.pose().up(0.8f)).key(14, ModelFx.pose().up(0), ModelFx.Ease.OUT_BOUNCE), who, above(who, 0.25), 0, 0, 0);
        ParticleShapes.ring(sl, ChaosMistPathwayFx.COIN, chest(who), 0.7, 8, 0.03);
        play(sl, who.position(), SoundEvents.ARMOR_EQUIP_GOLD, 1f, 0.6f);
        play(sl, who.position(), SoundEvents.WARDEN_HEARTBEAT, 1f, 1.2f);
    }

    /** Only the one who wants it sees it. */
    static void brand(ServerPlayer who, LivingEntity target) {
        ParticleShapes.modelOnFor(who, BRAND.scale(0.5f).lifetime(44).fade(4, 6), target, above(target, 0.45), who.getYRot() + 180, 0, 0);
    }

    static void reached(ServerLevel sl, ServerPlayer who) {
        ParticleShapes.burst(sl, ChaosMistPathwayFx.COIN, chest(who), 14, 0.06, 0.22);
        play(sl, who.position(), SoundEvents.PLAYER_LEVELUP, 0.6f, 0.6f);
    }

    static void unbound(ServerLevel sl, LivingEntity who, double radius) {
        ParticleShapes.modelOn(sl, UNBOUND.scale(1.3f).lifetime(16).fade(0, 8).seenByWearer()
                .key(0, ModelFx.pose().frame(0)).key(10, ModelFx.pose().frame(2).scale(1.5f), ModelFx.Ease.OUT), who, new Vec3(0, who.getBbHeight() / 2, 0), who.getYRot(), 0, 0);
        SpellFx.shockRing(sl, who.position(), radius, ChaosMistPathwayFx.PALE, 8, 0);
        ParticleShapes.ring(sl, ChaosMistPathwayFx.SHACKLE, who.position().add(0, who.getBbHeight() * 0.45, 0), 0.9, 18, 0.3);
        play(sl, who.position(), SoundEvents.CHAIN_BREAK, 1.2f, 0.6f);
        play(sl, who.position(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.5f, 0.8f);
    }

    static void reach(ServerLevel sl, LivingEntity who, int step) {
        Vec3 ahead = Spells.flatLook(who).scale(0.8);
        ParticleShapes.modelOnTurning(sl, FIST.scale(0.7f + step * 0.25f).lifetime(10).fade(1, 4).seenByWearer()
                .key(0, ModelFx.pose().forward(-0.4f)).key(5, ModelFx.pose().forward(1.3f), ModelFx.Ease.OUT), who, ahead.add(0, 1.0, 0), 0, 0, step * 30 - 30);
        mistAround(sl, who, 6, 0.05);
        play(sl, who.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 0.7f + step * 0.15f);
    }

    static void reachHit(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, ChaosMistPathwayFx.SPARK.endColor(0x00E0B04A), chest(target), 8, 0.04, 0.25);
        play(sl, target.position(), SoundEvents.PLAYER_ATTACK_STRONG, 0.9f, 0.7f);
    }

    // =========================
    // The Mythical Form
    // =========================

    /** A half-second look is drawn anew every beat, and lives on a while should a beat come late. */
    private static final int BEAT = 10, LATE = 16;

    static void fogBegins(ServerLevel sl, ServerPlayer who) {
        mistAround(sl, who, 26, 0.14);
        ParticleShapes.ring(sl, ChaosMistPathwayFx.SHADE, who.position().add(0, 0.3, 0), 0.9, 12, 0.12);
        play(sl, who.position(), SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 1f, 0.6f);
        play(sl, who.position(), SoundEvents.SOUL_ESCAPE, 1f, 0.5f);
        fogBeat(sl, who, true);
    }

    /** One beat of a fog on the body: the last look goes as the next one stands there, so nothing blinks. */
    private static void fogLook(ServerLevel sl, ServerPlayer who, ModelFx fog, String tag, int frames, Vec3 offset, float down, float yaw, float turn, boolean first) {
        int now = who.tickCount / BEAT;
        if (!first) ParticleShapes.clearModels(sl, who, tag);
        ParticleShapes.modelOn(sl, fog.lifetime(BEAT + LATE).fade(first ? 5 : 0, 6).tag(tag).key(0, ModelFx.pose().up(-down).yaw(0).frame(thereAndBack(now, frames)))
                .key(BEAT, ModelFx.pose().yaw(turn).frame(thereAndBack(now + 1, frames))), who, offset, yaw, 0, 0);
    }

    static void fogBeat(ServerLevel sl, ServerPlayer who, boolean first) {
        boolean body = ChaosMistPathwayForm.isBody(who);
        fogLook(sl, who, (body ? FOG_BODY.scale(1.1f) : FOG_INCOMPLETE).turning(), FOG_TAG, body ? 4 : 3, Vec3.ZERO, 0, 0, 0, first);
        if (body && who.tickCount / BEAT % 3 == 0) {
            float side = who.getRandom().nextFloat() * 120 - 60;    // the face is never where it was
            ParticleShapes.modelOnTurning(sl, FOG_FACE.scale(0.6f).lifetime(34).fade(8, 10).tag(FACE_TAG).key(0, ModelFx.pose().frame(0)).key(20, ModelFx.pose().frame(1)),
                    who, new Vec3(0, 0.5 + who.getRandom().nextFloat() * 0.8, 0), side, 0, side / 6);
        }
        mistAround(sl, who, body ? 4 : 3, 0.02);
    }

    static void fogEnds(ServerLevel sl, Player who) {
        for (String tag : List.of(FOG_TAG, FACE_TAG, GIANT_TAG)) ParticleShapes.clearModels(sl, who, tag);
        mistAround(sl, who, 24, 0.12);
        play(sl, who.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.9f, 0.5f);
    }

    // The full form: a great fog, and the Chaos Mist itself.

    static void giantBegins(ServerLevel sl, ServerPlayer who, boolean mist) {
        ParticleShapes.sphere(sl, FAR_FOG.size(1.2f).endSize(2.4f), chest(who), mist ? 5 : 2.8, 70);
        ParticleShapes.ring(sl, ChaosMistPathwayFx.SHADE, who.position().add(0, 0.3, 0), 1.5, 20, 0.3);
        SpellFx.shockRing(sl, who.position(), mist ? 16 : 8, ChaosMistPathwayFx.PALE, 16, 0);
        play(sl, who.position(), "fog_form", 1.6f, mist ? 0.7f : 1f);
        giantBeat(sl, who, mist, true);
    }

    static void giantBeat(ServerLevel sl, ServerPlayer who, boolean mist, boolean first) {
        // hung above the ground and lowered from there: its light is that of the air it hangs in
        float down = mist ? 2.8f : 1.6f;
        fogLook(sl, who, FOG_GIANT.scale(mist ? 5.4f : 2.7f), GIANT_TAG, 4, new Vec3(0, 0.8, 0), down, who.tickCount / BEAT * 6f % 360, 6, first);
        Vec3 middle = chest(who);
        double wide = mist ? 7 : 3.5;
        for (int i = 0; i < (mist ? 12 : 6); i++) {
            double angle = who.getRandom().nextDouble() * Math.PI * 2;
            Vec3 at = middle.add(Math.cos(angle) * wide, who.getRandom().nextDouble() * wide - wide / 3, Math.sin(angle) * wide);
            ParticleFx bank = i % 4 == 0 ? FAR_FOG.color(0x58303038).endColor(0x00202028) : FAR_FOG;
            ParticleShapes.burst(sl, bank.size(mist ? 1.6f : 0.9f).endSize(mist ? 3f : 2f), at, 1, 0.01, 0.04);
        }
    }

    static void giantEnds(ServerLevel sl, LivingEntity who) {
        ParticleShapes.sphere(sl, FAR_FOG.size(1.2f).endSize(2.4f), chest(who), 2.8, 40);
        play(sl, who.position(), "fog_form", 1f, 1.4f);
    }

    static void staredTooLong(ServerLevel sl, LivingEntity who) {
        shade(sl, who.getEyePosition().add(Spells.flatLook(who).scale(-0.2)).add(0, 0.5, 0), 10, 0.05);
        play(sl, who.position(), "whispers", 1f, 1.2f);
    }

    static void passedThrough(ServerLevel sl, LivingEntity who) {
        mistAround(sl, who, 8, 0.06);
        play(sl, who.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.4f, 1.5f);
    }

    // =========================
    // Key 5: Under the Table
    // =========================

    /** Where a table stands, and which way. */
    record Place(Vec3 at, float yaw) {}

    static Place offer(ServerLevel sl, ServerPlayer who, LivingEntity target, int ticks) {
        Vec3 way = target.position().subtract(who.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? Spells.flatLook(who) : way.normalize();
        Place table = new Place(target.position().subtract(way.scale(1.1 + target.getBbWidth() / 2)), Spells.yawOf(way) + 180);
        ParticleShapes.model(sl, OFFER_TABLE.lifetime(ticks).fade(6, 8).tag(OFFER_TAG + who.getStringUUID())
                .key(0, ModelFx.pose().up(-0.6f)).key(8, ModelFx.pose().up(0), ModelFx.Ease.OUT), table.at, table.yaw, 0, 0);
        SpellFx.closingRing(sl, target.position(), 3.5, ChaosMistPathwayFx.DARK, 16, 0);
        shade(sl, table.at.add(0, 0.3, 0), 12, 0.05);
        play(sl, target.position(), SoundEvents.WOOL_PLACE, 1f, 0.5f);
        play(sl, target.position(), SoundEvents.AMBIENT_CAVE, 0.4f, 1.4f);
        return table;
    }

    /** The table sinks back. */
    static void offerEnds(ServerLevel sl, ServerPlayer who, Place table) {
        ParticleShapes.clearModels(sl, table.at, OFFER_TAG + who.getStringUUID());
        ParticleShapes.model(sl, OFFER_TABLE.lifetime(14).fade(0, 12).key(0, ModelFx.pose().up(0)).key(14, ModelFx.pose().up(-0.5f), ModelFx.Ease.IN), table.at, table.yaw, 0, 0);
    }

    static void accepted(ServerLevel sl, ServerPlayer who, LivingEntity payee, ItemStack paid) {
        ParticleShapes.modelOnTurning(sl, DEALING_HAND.scale(0.8f).lifetime(24).fade(3, 6).key(0, ModelFx.pose().forward(1.2f).frame(0))
                .key(12, ModelFx.pose().forward(0.4f).frame(1), ModelFx.Ease.OUT), payee, new Vec3(0, payee.getBbHeight() * 0.55, 0), 0, 0, 0);
        if (!paid.isEmpty()) {
            Vec3 at = chest(payee);
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(paid)), at.x, at.y, at.z, 10, 0.2, 0.2, 0.2, 0.05);
        }
        ParticleShapes.burst(sl, ChaosMistPathwayFx.COIN, chest(payee), 6, 0.05, 0.18);
        play(sl, payee.position(), SoundEvents.VILLAGER_TRADE, 0.8f, 0.5f);
        play(sl, payee.position(), SoundEvents.CHAIN_PLACE, 0.6f, 1.6f);
    }

    static void declined(ServerLevel sl, LivingEntity target) {
        shade(sl, chest(target), 8, 0.08);
        play(sl, target.position(), SoundEvents.WOOD_BREAK, 0.6f, 0.6f);
    }

    static void guardFalls(ServerLevel sl, LivingEntity who) {
        for (int i = 0; i < 3; i++) ParticleShapes.modelOn(sl, PANEL.scale(0.6f).lifetime(16).fade(0, 8)
                .during(0, 14, ModelFx.pose().up(-1.1f).pitch(70), ModelFx.Ease.IN), who, Vec3.directionFromRotation(0, i * 120).scale(0.9).add(0, 1.1, 0), i * 120, 0, 0);
        play(sl, who.position(), SoundEvents.SHIELD_BREAK, 0.9f, 0.7f);
    }

    /** The chair stands beside it, turned to the one who makes the deal. */
    static void thirdChair(ServerLevel sl, ServerPlayer who, LivingEntity third) {
        Vec3 way = who.position().subtract(third.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? Spells.flatLook(third) : way.normalize();
        Vec3 beside = new Vec3(way.z, 0, -way.x).scale(0.7 + third.getBbWidth() / 2);
        ParticleShapes.model(sl, THIRD_CHAIR.scale(1.1f).lifetime(50).fade(6, 14).key(0, ModelFx.pose().up(-0.7f)).key(12, ModelFx.pose().up(0), ModelFx.Ease.OUT),
                third.position().add(beside), Spells.yawOf(way), 0, 0);
        shade(sl, third.position().add(0, 0.4, 0), 14, 0.07);
        play(sl, third.position(), SoundEvents.ARMOR_STAND_PLACE, 1f, 0.6f);
    }

    static void sealedTable(ServerLevel sl, ServerPlayer who, ItemStack laid, int ticks) {
        Vec3 at = who.position().add(Spells.flatLook(who).scale(1.4));
        ParticleShapes.model(sl, SEALED_TABLE.lifetime(ticks + 40).fade(10, 14).tag(TABLE_TAG + who.getStringUUID()).key(0, ModelFx.pose().up(-0.8f)).key(14, ModelFx.pose().up(0), ModelFx.Ease.OUT),
                at, who.getYRot() + 180, 0, 0);
        shade(sl, at.add(Spells.flatLook(who).scale(0.9)).add(0, 0.8, 0), 24, 0.04);
        play(sl, at, SoundEvents.VAULT_CLOSE_SHUTTER, 0.8f, 0.5f);
        play(sl, at, SoundEvents.SCULK_BLOCK_SPREAD, 0.7f, 0.6f);
    }

    static void unknownHand(ServerLevel sl, ServerPlayer who) {
        Vec3 look = Spells.flatLook(who), at = who.position().add(look.scale(2.3)).add(0, 0.94, 0);
        ParticleShapes.model(sl, UNKNOWN_HAND.lifetime(40).fade(8, 10).key(0, ModelFx.pose().forward(-0.7f).frame(0)).key(14, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT)
                .key(22, ModelFx.pose().forward(0.15f).frame(2)).key(38, ModelFx.pose().forward(-0.8f).frame(0), ModelFx.Ease.IN), at, who.getYRot() + 180, 0, 0);
        play(sl, at, SoundEvents.BOOK_PAGE_TURN, 1f, 0.5f);
        play(sl, at, SoundEvents.WARDEN_NEARBY_CLOSE, 0.4f, 0.8f);
    }

    static void tableBroken(ServerLevel sl, Player who, Vec3 seat) {
        ParticleShapes.clearModels(sl, seat, TABLE_TAG + who.getStringUUID());
        play(sl, seat, SoundEvents.WOODEN_DOOR_OPEN, 0.8f, 0.5f);
    }

    static void blowMoved(ServerLevel sl, LivingEntity saved, @Nullable LivingEntity other) {
        shade(sl, chest(saved), 30, 0.16);
        if (other != null) ParticleShapes.line(sl, ChaosMistPathwayFx.SHADE, chest(saved), chest(other), 3);
        play(sl, saved.position(), SoundEvents.SOUL_ESCAPE, 1f, 0.5f);
        play(sl, saved.position(), SoundEvents.VAULT_OPEN_SHUTTER, 1f, 0.6f);
    }

    static void skimBegins(ServerLevel sl, ServerPlayer who, double radius, int ticks) {
        ParticleShapes.clearModels(sl, who, PURSE_TAG);
        ParticleShapes.modelOnTurning(sl, looping(PURSE.scale(0.55f), 2, ticks, 14).key(0, ModelFx.pose().right(0.75f)).fade(4, 8).tag(PURSE_TAG).spin(2f).unseenByWearer(), who, new Vec3(0, 1.1, 0), 0, 0, 0);
        SpellFx.shockRing(sl, who.position(), Math.min(radius, 20), ChaosMistPathwayFx.GOLD, 18, 0);
        play(sl, who.position(), SoundEvents.BUNDLE_INSERT, 1f, 0.6f);
        play(sl, who.position(), SoundEvents.VILLAGER_WORK_LIBRARIAN, 0.6f, 0.6f);
    }

    static void skimmed(ServerPlayer who, LivingEntity from) {
        ServerLevel sl = (ServerLevel) who.level();
        ParticleShapes.line(sl, ChaosMistPathwayFx.COIN, chest(from), chest(from).lerp(chest(who), 0.8), 0.6);    // not into the skimmer's eyes
        play(sl, who.position(), SoundEvents.BUNDLE_INSERT, 0.7f, 1.4f);
    }

    // =========================
    // Key 6: Overseer
    // =========================

    static void oversee(ServerLevel sl, ServerPlayer who, double radius) {
        ParticleShapes.clearModels(sl, who, HALO_TAG);
        ParticleShapes.modelOn(sl, EYE.scale(0.6f).lifetime(60).fade(8, 16).unseenByWearer().during(10, 48, ModelFx.pose().yaw(360), ModelFx.Ease.IN_OUT).key(0, ModelFx.pose().frame(0)).key(16, ModelFx.pose().frame(2), ModelFx.Ease.OUT)
                .key(44, ModelFx.pose().frame(2)).key(58, ModelFx.pose().frame(0)), who, above(who, 1.95), who.getYRot(), 0, 0);
        ParticleShapes.modelOnTurning(sl, HALO.lifetime(100).fade(10, 20).spin(1.2f).tag(HALO_TAG), who, above(who, 0.35), 0, 0, 0);
        for (int i = 0; i < 3; i++) SpellFx.shockRing(sl, who.position().add(0, 0.1, 0), 12 + i * 12, ChaosMistPathwayFx.PALE, 24, i * 5);
        play(sl, who.position(), SoundEvents.BELL_RESONATE, 1f, 0.6f);
        play(sl, who.position(), SoundEvents.BEACON_ACTIVATE, 0.8f, 0.6f);
    }

    static void allSecrets(ServerLevel sl, ServerPlayer who, Vec3 center, double radius) {
        ParticleShapes.modelOn(sl, EYE.scale(0.95f).lifetime(36).fade(3, 12).unseenByWearer().key(0, ModelFx.pose().frame(0)).key(6, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BACK),
                who, above(who, 2.1), who.getYRot(), 0, 0);
        SpellFx.shockRing(sl, who.position(), Math.min(48, radius), 0xFFFFFFFF, 14, 0);
        play(sl, who.position(), SoundEvents.ENDER_EYE_DEATH, 1f, 0.5f);
        play(sl, who.position(), SoundEvents.GLASS_BREAK, 1f, 0.6f);
    }

    static void exposed(ServerLevel sl, LivingEntity one) {
        ParticleShapes.burst(sl, ChaosMistPathwayFx.SPARK, chest(one), 12, 0.05, 0.25);
        play(sl, one.position(), SoundEvents.GLASS_BREAK, 0.7f, 1.1f);
    }

    static void word(ServerLevel sl, LivingEntity who, LivingEntity target, ChaosMistPathwayOverseer.Word word) {
        ModelFx sign = floating(word.icon).glow().unshaded().seeThrough();
        sign = sign.scale(0.9f).lifetime(28).fade(2, 10).seenByWearer().key(0, ModelFx.pose().scale(1.8f)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.IN);
        if (word != ChaosMistPathwayOverseer.Word.EXILE) ParticleShapes.modelOn(sl, sign, target, above(target, 0.7), who.getYRot() + 180, 0, 0);
        else ParticleShapes.model(sl, sign, target.position().add(above(target, 0.7)), who.getYRot() + 180, 0, 0);     // it stays where the target was
        if (word == ChaosMistPathwayOverseer.Word.RELEASE) ParticleShapes.ring(sl, ChaosMistPathwayFx.SHACKLE, target.position().add(0, target.getBbHeight() * 0.45, 0), 0.9, 14, 0.25);
        if (target != who) ChaosMistPathwayFx.words(sl, who, target);
        SpellFx.shockRing(sl, target.position(), 2, ChaosMistPathwayFx.PALE, 8, 0);
        play(sl, target.position(), SoundEvents.BELL_BLOCK, 0.9f, 0.5f);
        switch (word) {
            case HALT -> play(sl, target.position(), SoundEvents.IRON_DOOR_CLOSE, 1f, 0.6f);
            case SILENCE -> play(sl, target.position(), SoundEvents.WOOL_PLACE, 1.2f, 0.5f);
            case EXILE -> play(sl, target.position(), SoundEvents.ENDERMAN_TELEPORT, 0.9f, 0.5f);
            case RELEASE -> play(sl, target.position(), SoundEvents.CHAIN_BREAK, 1f, 1.1f);
        }
    }

    static void defied(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, ChaosMistPathwayFx.SPARK, chest(target), 10, 0.05, 0.25);
        play(sl, target.position(), SoundEvents.SHIELD_BLOCK, 1f, 0.8f);
    }

    static void lookThrough(ServerPlayer who, LivingEntity eyes) {
        ParticleShapes.modelOnFor(who, EYE.scale(0.6f).lifetime(20).fade(3, 8).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(2)), eyes, above(eyes, 0.5), who.getYRot(), 0, 0);
        SpellFx.soundFor(who, who.position(), SoundEvents.ENDER_EYE_LAUNCH, 0.7f, 0.5f);
    }

    /** One panel turns up on the side the blow came from. */
    private static void panel(ServerLevel sl, LivingEntity who, @Nullable LivingEntity attacker, float scale) {
        Vec3 way = attacker == null ? Spells.flatLook(who) : attacker.position().subtract(who.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 1.0E-4 ? Spells.flatLook(who) : way.normalize();
        ParticleShapes.modelOn(sl, PANEL.scale(scale).lifetime(14).fade(1, 9).seenByWearer().key(0, ModelFx.pose().scale(0.7f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK),
                who, way.scale(1.1).add(0, 1.05, 0), Spells.yawOf(way), 0, 0);
    }

    static void reflected(ServerLevel sl, ServerPlayer who, @Nullable LivingEntity attacker) {
        panel(sl, who, attacker, 0.8f);
        if (attacker != null) ParticleShapes.line(sl, ChaosMistPathwayFx.SPARK, chest(who), chest(attacker), 2);
        play(sl, who.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7f, 1.4f);
    }

    static void barrier(ServerLevel sl, ServerPlayer who, LivingEntity attacker, int left) {
        panel(sl, who, attacker, 1.4f);
        SpellFx.shockRing(sl, who.position(), 3, ChaosMistPathwayFx.PALE, 8, 0);
        ParticleShapes.line(sl, ChaosMistPathwayFx.SPARK, chest(who), chest(attacker), 4);
        play(sl, who.position(), left > 0 ? SoundEvents.SHIELD_BLOCK.value() : SoundEvents.GLASS_BREAK, 1f, 0.6f);
        play(sl, who.position(), SoundEvents.BELL_BLOCK, 0.9f, 0.7f);
    }

    static void barrierBack(ServerPlayer who) {
        SpellFx.soundFor(who, who.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.2f);
    }

    static void protectionLost(ServerLevel sl, ServerPlayer who) {
        guardFalls(sl, who);
        shade(sl, chest(who), 20, 0.12);
    }

    static void trace(ServerPlayer viewer, LivingEntity one) {
        SpellFx.markFor(viewer, one, ChaosMistPathwayFx.GRAY, 24);
    }

    // =========================
    // Key 6: the Vortex
    // =========================

    static void vortex(ServerLevel sl, ServerPlayer weaver, List<LivingEntity> parties, int ticks) {
        core(sl, weaver, ticks);
        for (LivingEntity one : parties) {
            if (one == weaver || !(one.level() instanceof ServerLevel there)) continue;
            ParticleShapes.clearModels(there, one, VORTEX_TAG);
            ParticleShapes.modelOn(there, looping(KNOT.scale(0.5f + one.getBbWidth() * 0.8f), 2, ticks, 34).fade(6, 12).spin(4f).tag(VORTEX_TAG), one, new Vec3(0, one.getBbHeight() * 0.5, 0), 0, 0, 0);
        }
        SpellFx.closingRing(sl, weaver.position(), 10, ChaosMistPathwayFx.GRAY, 20, 0);
        SpellFx.shockRing(sl, weaver.position(), 12, ChaosMistPathwayFx.DARK, 20, 12);
        mistAround(sl, weaver, 40, 0.3);
        play(sl, weaver.position(), SoundEvents.RESPAWN_ANCHOR_CHARGE, 1f, 0.5f);
        play(sl, weaver.position(), SoundEvents.ELYTRA_FLYING, 0.3f, 0.5f);
    }

    /** What turns round the weaver. A weaver who is fog is small and in the middle of it: they do not see it themselves. */
    static void core(ServerLevel sl, ServerPlayer weaver, int ticks) {
        ParticleShapes.clearModels(sl, weaver, VORTEX_TAG);
        ModelFx core = looping(CORE.scale(1.8f), 4, ticks, 34).fade(12, 16).spin(3f).tag(VORTEX_TAG);
        ParticleShapes.modelOn(sl, ChaosMistPathwayForm.isFog(weaver) ? core.unseenByWearer() : core.seenByWearer(), weaver, new Vec3(0, 0.15, 0), 0, 0, 0);
    }

    /**
     * One thread, stretched from the first party to the second, with a spark running the way it flows. Drawn anew every
     * few ticks because they move; the old one ('tag') goes as the new one stands, so it never blinks.
     */
    static void thread(ServerLevel sl, LivingEntity from, LivingEntity to, int color, String tag, int every) {
        Vec3 a = from.position().add(0, from.getBbHeight() * 0.5, 0), b = to.position().add(0, to.getBbHeight() * 0.5, 0), way = b.subtract(a);
        double full = way.length();
        if (full < 0.5) return;
        way = way.scale(1 / full);
        a = a.add(way.scale(Math.min(from.getBbWidth() / 2 + (from instanceof Player ? 0.8 : 0.1), full / 4)));     // from skin to skin, and never before a player's eyes
        b = b.subtract(way.scale(Math.min(to.getBbWidth() / 2 + (to instanceof Player ? 0.8 : 0.1), full / 4)));
        ParticleShapes.clearModels(sl, a, tag);
        ParticleShapes.modelAlong(sl, THREAD.scale(0.6f, (float) a.distanceTo(b), 0.6f).color(color).lifetime(every + 10).fade(0, 6).tag(tag), a, way);
        double part = (sl.getGameTime() % 40) / 40.0;
        ParticleFx spark = ChaosMistPathwayFx.SPARK.color(color).endColor(color & 0xFFFFFF);
        ParticleShapes.burst(sl, spark, a.lerp(b, part), 1, 0.01, 0.01);
        ParticleShapes.burst(sl, spark, a.lerp(b, (part + 0.5) % 1), 1, 0.01, 0.01);
    }

    static void woundMoves(ServerLevel sl, LivingEntity from, LivingEntity to) {
        if (to.level() == sl) ParticleShapes.line(sl, ChaosMistPathwayFx.SPARK, chest(from), chest(to), 2);
        play(sl, to.position(), SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH, 0.6f, 0.7f);
    }

    static void untied(ServerLevel sl, LivingEntity one) {
        ParticleShapes.clearModels(sl, one, VORTEX_TAG);
    }

    static void vortexEnds(ServerLevel sl, LivingEntity weaver) {
        mistAround(sl, weaver, 30, 0.25);
        play(sl, weaver.position(), SoundEvents.RESPAWN_ANCHOR_DEPLETE, 0.8f, 0.6f);
    }

    static void stepped(ServerLevel sl, Vec3 from, Vec3 to) {
        mist(sl, from.add(0, 1, 0), 16, 0.1);
        mist(sl, to.add(0, 1, 0), 16, 0.1);
        play(sl, to, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.9f, 0.7f);
    }

    static void becomesMist(ServerLevel sl, LivingEntity weaver) {
        ParticleShapes.sphere(sl, FOG.size(0.8f).endSize(1.6f), chest(weaver), 1.6, 50);
        SpellFx.shockRing(sl, weaver.position(), 6, ChaosMistPathwayFx.PALE, 14, 0);
        play(sl, weaver.position(), SoundEvents.TOTEM_USE, 0.8f, 0.6f);
        Later.run(sl, 10, () -> mistAround(sl, weaver, 30, 0.15));
    }

    static void hears(ServerPlayer weaver) {
        SpellFx.soundFor(weaver, weaver.position(), SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD.value(), 0.7f, 0.8f);
    }

    static void answered(ServerLevel sl, LivingEntity worshipper) {
        mist(sl, chest(worshipper), 30, 0.12);
        play(sl, worshipper.position(), SoundEvents.BELL_RESONATE, 0.8f, 0.7f);
    }
}
