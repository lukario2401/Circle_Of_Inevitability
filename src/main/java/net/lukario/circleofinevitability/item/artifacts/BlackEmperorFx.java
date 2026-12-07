package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx;
import net.lukario.circleofinevitability.combat.Abolish;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx.*;

/**
 * How the Black Emperor's crown looks and sounds, all in one place (BlackEmperor holds the numbers, the uniqueness
 * framework the mechanics). Built on the Prince Of Abolition's own models, particles and sounds (PrinceOfAbolitionFx),
 * plus its own pictures from tools/model_gen/black_emperor/laws.py:
 *
 *   rule(rule)          black_emperor/rule_<id>     a rule of the world cracked in two (Abolish a Rule)
 *   law(rule)           black_emperor/law_<id>      a Decree.Rule under a crown in a forbidding ring (Write the Law)
 *   TABLET              black_emperor/law_tablet    a black stone tablet of the law
 *   BROKEN_LAW          black_emperor/broken_law    the cracked ring of script under an abolition
 *   LAW_RING            black_emperor/law_ring      the ground of a written law (rings, script, seals, the crown)
 *
 * Everything here only shows and sounds: nothing hurts, moves or saves anyone.
 */
public final class BlackEmperorFx {
    public static final int GOLD_ARGB = 0xFFE0B04A, FOG_ARGB = 0xFFE8E8F0, ANARCHY_ARGB = 0xFFC02870, VIOLET_ARGB = 0xFFB890E8;

    public static final ModelFx TABLET = ModelFx.of("black_emperor/law_tablet").unshaded();
    public static final ModelFx LAW_RING = ModelFx.of("black_emperor/law_ring").glow().unshaded().seeThrough();
    public static final ModelFx BROKEN_LAW = ModelFx.of("black_emperor/broken_law").glow().unshaded().seeThrough();

    private BlackEmperorFx() {}

    private static ModelFx.Pose pose() { return ModelFx.pose(); }

    /** The picture of a rule, cracked in two. */
    public static ModelFx rule(Abolish.Rule rule) {
        return ModelFx.of("black_emperor/rule_" + rule.id()).pivot(8, 8, 8).glow().unshaded().seeThrough();
    }

    /** The picture of a law (a Decree Rule), under a crown in a forbidding ring. */
    public static ModelFx law(Decree.Rule rule) {
        return ModelFx.of("black_emperor/law_" + rule.name().toLowerCase(Locale.ROOT)).pivot(8, 8, 8).glow().unshaded().seeThrough();
    }

    public static int sideColor(Abolish.Side side) { return side == Abolish.Side.OURS ? FOG_ARGB : ANARCHY_ARGB; }

    private static void sound(ServerLevel sl, Vec3 at, net.minecraftforge.registries.RegistryObject<net.minecraft.sounds.SoundEvent> s,
                              float volume, float pitch) {
        Spells.sound(sl, at, s.get(), volume, pitch);
    }

    // =====================================================================================
    // The crown itself
    // =====================================================================================

    /** Every cast: a flicker of gold and violet from the crown's points (cheap: casts come every 0.2 s). */
    public static void cast(ServerLevel sl, LivingEntity player) {
        Vec3 crown = player.getEyePosition().add(0, 0.45, 0);
        ParticleShapes.burst(sl, CROWN, crown, 1, 0.02, 0.04);
        ParticleShapes.burst(sl, GOLD_MOTE, crown, 3, 0.03, 0.06);
        ParticleShapes.burst(sl, VIOLET_MOTE, crown, 2, 0.03, 0.06);
    }

    /** A new level of Disorder: a crown in the level's color rises over the head, the seal opens under the feet. */
    public static void levelReached(ServerLevel sl, LivingEntity player, int rgb) {
        int argb = 0xFF000000 | rgb;
        ModelFx crown = CROWN_MODEL.color(argb).scale(1.4f).lifetime(40).fade(4, 14)
                .key(0, pose().up(0f).alpha(0f)).key(8, pose().up(0.6f).alpha(1f), Ease.OUT_BACK)
                .key(40, pose().up(1.4f).yaw(180f), Ease.IN);
        ParticleShapes.modelOnHead(sl, crown, player, 0.3, 0f, 0f, 0f);
        seal(sl, player.position(), 2.6, withAlpha(argb, 0xC0), 40, null);
        SpellFx.shockRing(sl, player.position(), 5, withAlpha(argb, 0xC0), 12, 4);
        ParticleShapes.ring(sl, CROWN, player.position().add(0, 0.4, 0), 1.2, 10, 0.05);
        majesty(sl, player, 4);
        Spells.sound(sl, player.position(), SoundEvents.BELL_RESONATE, 1f, 0.6f);
    }

    // =====================================================================================
    // Boons
    // =====================================================================================

    /** The Loophole: the killing blow finds no hold; the one who struck it is caught in the crack. */
    public static void loophole(ServerLevel sl, LivingEntity player, LivingEntity attacker) {
        untouchable(sl, player);
        ParticleShapes.burst(sl, KEYHOLE, chestOf(player), 12, 0.06, 0.18);
        ModelFx mark = VERDICT_MARK.color(0xF0E0B04A).scale(1.2f).lifetime(26).fade(2, 12)
                .key(0, pose().scale(0.3f).alpha(0f)).key(6, pose().scale(1f).alpha(1f), Ease.OUT_BACK)
                .key(26, pose().scale(1.4f).up(0.6f), Ease.IN);
        ParticleShapes.model(sl, mark, player.getEyePosition().add(0, 0.9, 0), player.getYRot() + 180f, 0f, 0f);
        sound(sl, player.position(), ModSounds.ABOLITION_EXPLOIT, 1.2f, 0.8f);
        if (attacker != null && attacker != player) {
            ParticleShapes.slashBetween(sl, THREAD, chestOf(player), chestOf(attacker));
            compromised(sl, attacker, 100, "black_emperor_loophole");
        }
    }

    /** Hierarchy: a lesser one looks away from you; a small gold crown flickers over its head. */
    public static void hierarchy(ServerLevel sl, LivingEntity mob) {
        ParticleShapes.spawn(sl, CROWN, headOf(mob).add(0, 0.5, 0), new Vec3(0, -0.04, 0));
    }

    // =====================================================================================
    // Downsides
    // =====================================================================================

    /** Tribute paid: coins slip up out of you into the crown. */
    public static void tribute(ServerLevel sl, LivingEntity player, int coins) {
        Vec3 chest = chestOf(player);
        for (int i = 0; i < Math.min(6, Math.max(1, coins)); i++) {
            double a = i * Math.PI * 2 / 6 + sl.getRandom().nextDouble();
            Vec3 from = chest.add(Math.cos(a) * 0.5, -0.2, Math.sin(a) * 0.5);
            ParticleShapes.spawn(sl, COIN, from, new Vec3(-Math.cos(a) * 0.04, 0.16, -Math.sin(a) * 0.04));
        }
        ParticleShapes.burst(sl, GOLD_MOTE, player.getEyePosition().add(0, 0.45, 0), 4, 0.03, 0.06);
    }

    /** Tribute short: the price is taken from you instead (keyholes, and a crack of violet). */
    public static void tributeShort(ServerLevel sl, LivingEntity player) {
        ParticleShapes.burst(sl, KEYHOLE.color(0xFFC02870), chestOf(player), 6, 0.05, 0.12);
        ParticleShapes.burst(sl, TWIST, chestOf(player), 3, 0.03, 0.06);
    }

    /** The ground decays under you (Entropy): a grey patch of entropy on the block's top. */
    public static void decay(ServerLevel sl, BlockPos pos) {
        ModelFx patch = ENTROPY_FIELD.color(0xC0FFFFFF).scale(1.1f).lifetime(40).fade(4, 20).spin(0.5f);
        ParticleShapes.model(sl, patch, Vec3.atBottomCenterOf(pos).add(0, 1.02, 0), sl.getRandom().nextFloat() * 360f, 0f, 0f);
        ParticleShapes.burst(sl, ASH_DUST, Vec3.atCenterOf(pos).add(0, 0.6, 0), 3, 0.02, 0.04);
    }

    // =====================================================================================
    // The Fallen Court
    // =====================================================================================

    /** A courtier climbs out of the ground: a jet seal opens and a door of fog stands for a moment. */
    public static void courtRises(ServerLevel sl, Vec3 at) {
        seal(sl, at, 1.4, 0xD02A1F3D, 30, null);
        SpellFx.shockRing(sl, at, 2.2, 0xC0B890E8, 10, 0);
        ParticleShapes.burst(sl, JET_SMOKE, at.add(0, 0.5, 0), 8, 0.1, 0.1);
        sound(sl, at, ModSounds.ABOLITION_DOOR_RISE, 1f, 0.8f);
    }

    /** It holds out its palm: a coin mark over its head while it waits (until paid or turned). */
    public static void courtDemands(ServerLevel sl, LivingEntity courtier, int ticks, String tag) {
        ModelFx mark = BRIBE_MARK.color(0xE0E0B04A).scale(0.5f).lifetime(ticks).fade(4, 10).tag(tag)
                .key(0, pose().scale(0.2f).alpha(0f)).key(6, pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ParticleShapes.modelOn(sl, mark, courtier, new Vec3(0, courtier.getBbHeight() + 0.55, 0), 0f, 0f, 0f);
    }

    /** Paid: a coin flies from the payer into its palm, and the mark over it goes out. */
    public static void courtPaid(ServerLevel sl, LivingEntity payer, LivingEntity courtier, String tag) {
        ModelFx coin = COIN_MODEL.scale(0.4f).lifetime(12).fade(1, 3).key(0, pose().roll(0f)).key(10, pose().roll(1080f));
        SpellFx.homing(sl, coin, chestOf(payer), courtier, 10);
        Later.run(sl, 10, () -> {
            ParticleShapes.clearModels(sl, courtier, tag);
            ParticleShapes.burst(sl, COIN, chestOf(courtier), 8, 0.06, 0.16);
            ParticleShapes.burst(sl, GOLD_MOTE, chestOf(courtier), 6, 0.03, 0.06);
        });
        sound(sl, payer.position(), ModSounds.ABOLITION_BRIBE, 0.9f, 1.1f);
    }

    /** Unpaid, it turns: the coin mark breaks into a red disorder glyph that stays over it. */
    public static void courtTurns(ServerLevel sl, LivingEntity courtier, int ticks, String tag) {
        ParticleShapes.clearModels(sl, courtier, tag);
        ModelFx glyph = DISORDER_GLYPH.color(0xF0C02838).scale(0.6f).lifetime(ticks).fade(4, 10).tag(tag)
                .key(0, pose().scale(1.6f).alpha(0f)).key(6, pose().scale(1f).alpha(1f), Ease.OUT_BACK)
                .during(6, Math.max(7, ticks), pose().spin(-ticks * 6f));
        ParticleShapes.modelOn(sl, glyph, courtier, new Vec3(0, courtier.getBbHeight() + 0.6, 0), 0f, 0f, 0f);
        ParticleShapes.burst(sl, KEYHOLE.color(0xFFC02838), headOf(courtier), 6, 0.05, 0.12);
        sound(sl, courtier.position(), ModSounds.ABOLITION_DISORDER, 1f, 0.7f);
    }

    /** The Earl of the Fallen bids all near it kneel: a gold ring and the seal under it. */
    public static void courtKneel(ServerLevel sl, LivingEntity earl, double radius) {
        seal(sl, earl.position(), radius * 0.5, 0xC0E0B04A, 24, null);
        SpellFx.shockRing(sl, earl.position(), radius, 0xE0E0B04A, 10, 0);
        ParticleShapes.ring(sl, CROWN, earl.position().add(0, 0.4, 0), radius * 0.6, 10, 0.03);
    }

    /** It leaves (its time is up, or it is unmade): fog takes it. */
    public static void courtLeaves(ServerLevel sl, LivingEntity courtier, String tag) {
        ParticleShapes.clearModels(sl, courtier, tag);
        ParticleShapes.sphere(sl, FOG_PUFF, chestOf(courtier), 0.8, 16);
    }

    // =====================================================================================
    // Abolish a Rule
    // =====================================================================================

    /** The tick the rule's picture breaks (the abolition is in force from here). */
    public static final int ABOLISH_BREAKS = 12;

    /**
     * The rule's picture stands before the bearer, a crack runs through it and it shatters; the cracked ring of the law
     * lies under them (it follows them) for 'ticks', with the broken rule small over their head.
     */
    public static void abolish(ServerLevel sl, LivingEntity player, Abolish.Rule rule, Abolish.Side side, double radius,
                               int ticks, String tag) {
        int color = sideColor(side);
        Vec3 front = player.getEyePosition().add(Spells.flatLook(player).scale(1.6));
        ModelFx big = rule(rule).color(color).scale(1.6f).lifetime(ABOLISH_BREAKS + 10).fade(2, 8)
                .key(0, pose().scale(0.3f).alpha(0f)).key(6, pose().scale(1f).alpha(1f), Ease.OUT_BACK)
                .key(ABOLISH_BREAKS - 2, pose().scale(1.05f)).key(ABOLISH_BREAKS, pose().scale(0.92f), Ease.IN)
                .key(ABOLISH_BREAKS + 10, pose().scale(1.5f).alpha(0f), Ease.OUT);
        ParticleShapes.model(sl, big, front, player.getYRot() + 180f, 0f, 0f);
        sound(sl, player.position(), ModSounds.ABOLITION_DECREE, 1.2f, 0.7f);
        Later.run(sl, ABOLISH_BREAKS, () -> {
            ParticleShapes.burst(sl, SPARK, front, 14, 0.1, 0.3);
            ParticleShapes.burst(sl, side == Abolish.Side.OURS ? ASH_MOTE : TWIST, front, 10, 0.08, 0.2);
            ParticleShapes.burst(sl, SECTION, front, 6, 0.06, 0.16);
            sound(sl, front, ModSounds.ABOLITION_SEAL_BREAK, 1.3f, 0.9f);
            sound(sl, front, ModSounds.ABOLITION_ABOLITION, 0.8f, 1.4f);
            int life = Math.max(20, ticks - ABOLISH_BREAKS);
            ModelFx ring = BROKEN_LAW.color(withAlpha(color, 0xB0)).scale((float) (radius * 2)).lifetime(life).fade(6, 14)
                    .spin(side == Abolish.Side.OURS ? 0.4f : -0.4f).tag(tag)
                    .key(0, pose().scale(0.1f).alpha(0f)).key(10, pose().scale(1f).alpha(1f), Ease.OUT);
            ParticleShapes.modelOn(sl, ring, player, new Vec3(0, 0.06, 0), 0f, 0f, 0f);
            ModelFx small = rule(rule).color(withAlpha(color, 0xE0)).scale(0.45f).lifetime(life).fade(4, 10).tag(tag)
                    .during(0, life, pose().yaw(life * 3f));
            ParticleShapes.modelOn(sl, small, player, new Vec3(0, player.getBbHeight() + 0.85, 0), 0f, 0f, 0f);
            SpellFx.shockRing(sl, player.position(), radius, withAlpha(color, 0xC0), 12, 0);
        });
    }

    /** Every second while it holds: motes drift up along the edge. */
    public static void abolishPulse(ServerLevel sl, Vec3 center, double radius, Abolish.Side side) {
        ParticleShapes.ring(sl, side == Abolish.Side.OURS ? ASH_MOTE : TWIST, center.add(0, 0.3, 0), radius,
                (int) Math.min(24, radius * 2), 0.02);
    }

    /** One falls under it: the cracked rule flickers over its head. */
    public static void abolishTouches(ServerLevel sl, LivingEntity entity, Abolish.Rule rule, Abolish.Side side) {
        ModelFx glyph = rule(rule).color(sideColor(side)).scale(0.5f).lifetime(24).fade(3, 10)
                .key(0, pose().scale(0.2f).alpha(0f)).key(5, pose().scale(1f).alpha(1f), Ease.OUT_BACK)
                .key(24, pose().up(0.5f), Ease.IN);
        ParticleShapes.modelOn(sl, glyph, entity, new Vec3(0, entity.getBbHeight() + 0.6, 0), 0f, 0f, 0f);
    }

    /** The rule holds again: the ring and the small picture go, fog round the bearer. */
    public static void abolishEnd(ServerLevel sl, LivingEntity player, String tag) {
        ParticleShapes.clearModels(sl, player, tag);
        ParticleShapes.ring(sl, FOG_PUFF, player.position().add(0, 0.3, 0), 1.5, 10, 0.02);
        sound(sl, player.position(), ModSounds.ABOLITION_EXILE_RETURN, 0.8f, 1.2f);
    }

    // =====================================================================================
    // Write the Law
    // =====================================================================================

    /** The tick the tablets stand risen (the Decree is in force from here). */
    public static final int LAW_RISES = 16;

    /** Where the tablets of a law stand: four round the edge, facing in. */
    public static List<Vec3> tabletSpots(Vec3 center, double radius) {
        double r = Math.max(2, radius - 1);
        return List.of(center.add(r, 0, 0), center.add(0, 0, r), center.add(-r, 0, 0), center.add(0, 0, -r));
    }

    /**
     * The bearer speaks the law: the word stands before them, the seal and the script ring open on the ground, and four
     * black tablets rise round the edge, each with one of the laws turning over it, for 'ticks'.
     */
    public static void writeLaw(ServerLevel sl, LivingEntity player, Vec3 center, double radius, List<Decree.Rule> laws,
                                int ticks, String tag) {
        ModelFx word = DECREE_WORD.color(0xF0FFE08A).scale(1.1f).lifetime(18).fade(3, 8)
                .key(0, pose().scale(0.3f).alpha(0f)).key(6, pose().scale(1f).alpha(1f), Ease.OUT_BACK)
                .key(18, pose().scale(1.6f).up(1f), Ease.IN);
        ParticleShapes.model(sl, word, player.getEyePosition().add(Spells.flatLook(player).scale(1.4)), player.getYRot() + 180f, 0f, 0f);
        sound(sl, player.position(), ModSounds.ABOLITION_DECREE, 1.6f, 0.85f);
        Spells.sound(sl, player.position(), SoundEvents.BELL_BLOCK, 1.2f, 0.5f);
        ModelFx script = LAW_RING.color(0xD0E0B04A).scale((float) (radius * 2)).lifetime(ticks).fade(8, 14)
                .tag(tag).key(0, pose().scale(0.2f).alpha(0f)).key(14, pose().scale(1f).alpha(1f), Ease.OUT);
        ParticleShapes.model(sl, script, center.add(0, 0.05, 0), 0f, 0f, 0f);
        SpellFx.closingRing(sl, center, radius, 0xC0E0B04A, LAW_RISES, 0);
        List<Vec3> spots = tabletSpots(center, radius);
        for (int i = 0; i < spots.size(); i++) {
            Vec3 at = spots.get(i);
            float yaw = yawToward(at, center);
            ModelFx tablet = TABLET.scale(2.6f).lifetime(ticks).fade(0, 14).delay(i * 2).tag(tag)
                    .key(0, pose().up(-2.8f)).key(LAW_RISES, pose().up(0f), Ease.OUT_BACK);
            ParticleShapes.model(sl, tablet, at, yaw, 0f, 0f);
            Decree.Rule law = laws.get(i % laws.size());
            ModelFx glyph = law(law).color(0xF0FFE08A).scale(1.9f).lifetime(Math.max(20, ticks - LAW_RISES)).delay(LAW_RISES)
                    .fade(6, 12).tag(tag).during(0, Math.max(20, ticks - LAW_RISES), pose().yaw(ticks * 1.5f));
            ParticleShapes.model(sl, glyph, at.add(0, 3.9, 0), yaw, 0f, 0f);
            Later.run(sl, i * 2 + 4, () -> {
                ParticleShapes.burst(sl, STONE_CHIP, at.add(0, 0.3, 0), 10, 0.1, 0.2);
                sound(sl, at, ModSounds.ABOLITION_DOOR_RISE, 0.9f, 0.7f);
            });
        }
    }

    /** Every second while it stands: section signs drift up from the edge. */
    public static void lawPulse(ServerLevel sl, Vec3 center, double radius) {
        ParticleShapes.ring(sl, SECTION, center.add(0, 0.4, 0), radius, (int) Math.min(20, radius * 1.5), 0.02);
    }

    /**
     * A law broken: the law flares red over the breaker, a gold chain runs from the nearest tablet to it, and the gavel
     * falls (PrinceOfAbolitionFx.verdict: it lands at VERDICT_LANDS).
     */
    public static void lawBroken(ServerLevel sl, LivingEntity judge, LivingEntity breaker, Decree.Rule rule, Vec3 center, double radius) {
        ModelFx glyph = law(rule).color(0xF0FF6050).scale(0.8f).lifetime(28).fade(2, 10)
                .key(0, pose().scale(1.8f).alpha(0f)).key(5, pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ParticleShapes.modelOn(sl, glyph, breaker, new Vec3(0, breaker.getBbHeight() + 1.0, 0), 0f, 0f, 0f);
        Vec3 nearest = null;
        for (Vec3 spot : tabletSpots(center, radius))
            if (nearest == null || spot.distanceToSqr(breaker.position()) < nearest.distanceToSqr(breaker.position())) nearest = spot;
        if (nearest != null) ParticleShapes.slashBetween(sl, COIN_TRAIL.width(0.1f), nearest.add(0, 2.4, 0), chestOf(breaker));
        verdict(sl, judge, breaker);
    }

    /** The law is lifted: the tablets crumble where they stood. */
    public static void lawEnd(ServerLevel sl, Vec3 center, double radius, String tag) {
        ParticleShapes.clearModels(sl, center, tag);
        for (Vec3 at : tabletSpots(center, radius)) {
            ParticleShapes.burst(sl, STONE_CHIP, at.add(0, 1.5, 0), 14, 0.3, 0.2);
            ParticleShapes.burst(sl, ASH_DUST, at.add(0, 1, 0), 6, 0.2, 0.05);
        }
        sound(sl, center, ModSounds.ABOLITION_MAUSOLEUM_CRUMBLE, 1.2f, 1.0f);
    }

    // =====================================================================================
    // Edicts (BlackEmperorEdicts) and the newer boons
    // =====================================================================================

    /** Bribe Death: coins stream from the hand to the target, a gold gavel falls, and it is gone. */
    public static void bribeDeath(ServerLevel sl, LivingEntity player, LivingEntity target, int coins) {
        coinShot(sl, player, chestOf(target), true);
        ParticleShapes.burst(sl, COIN, chestOf(target), Math.min(24, 6 + coins), 0.08, 0.25);
        ModelFx mark = VERDICT_MARK.color(0xF0E0B04A).scale(1.1f).lifetime(24).fade(2, 12)
                .key(0, pose().scale(0.3f).alpha(0f)).key(6, pose().scale(1f).alpha(1f), Ease.OUT_BACK)
                .key(24, pose().scale(1.5f).up(0.8f), Ease.IN);
        ParticleShapes.model(sl, mark, headOf(target).add(0, 0.6, 0), player.getYRot(), 0f, 0f);
        SpellFx.shockRing(sl, target.position(), 2.5, 0xD0E0B04A, 10, 0);
        ParticleShapes.burst(sl, JET_SMOKE, chestOf(target), 10, 0.03, 0.08);
        sound(sl, target.position(), ModSounds.ABOLITION_BRIBE, 1.2f, 0.7f);
        sound(sl, target.position(), ModSounds.ABOLITION_VERDICT, 1.0f, 0.6f);
    }

    /** Annulment: the crown's clock runs backwards over the wearer; keyholes fold back into them. */
    public static void annulment(ServerLevel sl, LivingEntity player, boolean mended) {
        Vec3 chest = chestOf(player);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10;
            Vec3 from = chest.add(Math.cos(a) * 1.4, (i % 3) * 0.3 - 0.3, Math.sin(a) * 1.4);
            ParticleShapes.spawn(sl, KEYHOLE.color(FOG_ARGB), from, chest.subtract(from).scale(0.12));
        }
        ParticleShapes.ring(sl, SECTION, player.position().add(0, 0.2, 0), 2.0, 14, -0.08);
        ParticleShapes.burst(sl, mended ? GOLD_MOTE : VIOLET_MOTE, chest, 12, 0.03, 0.1);
        seal(sl, player.position(), 2.0, 0xA0E8E8F0, 30, null);
        sound(sl, player.position(), ModSounds.ABOLITION_ABOLITION, 1.1f, 1.4f);
        Spells.sound(sl, player.position(), SoundEvents.BELL_RESONATE, 0.8f, 1.6f);
    }

    /** The Loyal Court: a gold seal, a ring of crowns, a bell. (Each courtier's own rising is courtRises.) */
    public static void loyalCourt(ServerLevel sl, LivingEntity player) {
        seal(sl, player.position(), 3.0, 0xC0E0B04A, 40, null);
        ParticleShapes.ring(sl, CROWN, player.position().add(0, 0.4, 0), 2.5, 12, 0.02);
        Spells.sound(sl, player.position(), SoundEvents.BELL_BLOCK, 1.2f, 0.7f);
        sound(sl, player.position(), ModSounds.ABOLITION_MAJESTY, 1.0f, 0.8f);
    }

    /** Usurp: a gold thread from its head to yours, a crown slides along it; it is left grey for 'ticks'. */
    public static void usurp(ServerLevel sl, LivingEntity player, LivingEntity target, int ticks) {
        ParticleShapes.slashBetween(sl, THREAD, headOf(target), headOf(player));
        ParticleShapes.line(sl, GOLD_MOTE, headOf(target), headOf(player), 3);
        ModelFx crown = CROWN_MODEL.scale(0.8f).lifetime(20).fade(2, 6)
                .key(0, pose().alpha(0f)).key(4, pose().alpha(1f));
        ParticleShapes.modelOnHead(sl, crown, player, 0.4, 0f, 0f, 0f);
        compromised(sl, target, ticks, "black_emperor_usurp");
        ParticleShapes.burst(sl, ASH_DUST, chestOf(target), 10, 0.03, 0.08);
        sound(sl, player.position(), ModSounds.ABOLITION_CORONATION, 1.0f, 1.2f);
    }

    /** Redefine: its name is struck out; a grey seal under it, cogs off its head for 'ticks'. */
    public static void redefine(ServerLevel sl, LivingEntity player, LivingEntity target, int ticks) {
        ParticleShapes.line(sl, ASH_MOTE, player.getEyePosition(), headOf(target), 2);
        disorder(sl, player, target, ticks, "black_emperor_redefine");
        ParticleShapes.burst(sl, SECTION, headOf(target), 8, 0.05, 0.12);
        SpellFx.shockRing(sl, target.position(), 1.8, 0xC0A0A0AA, 10, 0);
        sound(sl, target.position(), ModSounds.ABOLITION_SEAL_BREAK, 1.1f, 0.8f);
    }

    /** Pour Out Disorder: the crown cracks open and violet bursts out across 'radius'. */
    public static void pourOut(ServerLevel sl, LivingEntity player, double radius) {
        levelReached(sl, player, ANARCHY_ARGB & 0xFFFFFF);
        SpellFx.shockRing(sl, player.position(), radius, 0xE0C02870, 14, 0);
        SpellFx.shockRing(sl, player.position(), radius * 0.6, 0xC0B890E8, 12, 4);
        ParticleShapes.burst(sl, TWIST, chestOf(player), 20, 0.15, 0.4);
        ParticleShapes.burst(sl, COG, chestOf(player), 16, 0.1, 0.35);
        ParticleShapes.ring(sl, VIOLET_MOTE, player.position().add(0, 0.3, 0), 0.8, 24, radius / 10.0);
        sound(sl, player.position(), ModSounds.ABOLITION_ENTROPY, 1.4f, 0.7f);
        sound(sl, player.position(), ModSounds.ABOLITION_FRENZY, 1.0f, 0.8f);
    }

    /** Imperial Tax: coins jump out of the fallen with a chime. */
    public static void taxed(ServerLevel sl, LivingEntity victim, int coins) {
        ParticleShapes.burst(sl, COIN, chestOf(victim), Math.min(12, 3 + coins), 0.08, 0.2);
        Spells.sound(sl, victim.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.6f);
    }

    /** A Loophole in Their Armor: a keyhole opens where the blow lands. */
    public static void armorLoophole(ServerLevel sl, LivingEntity victim) {
        ParticleShapes.burst(sl, KEYHOLE, chestOf(victim), 6, 0.04, 0.12);
        ParticleShapes.burst(sl, SPARK, chestOf(victim), 8, 0.1, 0.25);
        sound(sl, victim.position(), ModSounds.ABOLITION_EXPLOIT, 0.9f, 1.3f);
    }
}
