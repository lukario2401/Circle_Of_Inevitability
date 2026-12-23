package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pathway_fx.HangedManFx;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Every look and sound of the Hanged Man (HangedManPathway.java). The abilities only call these; colors and particles are
 * at the top. Shadows are near-black violet, profane words crimson, sin and blood dark red, the Angel's light a cold
 * grey-violet. Some models are borrowed from the Profane Presbyter (HangedManFx): the two are the same Pathway family.
 */
public final class HangedManPathwayFx {

    // =========================
    // Colors (0xAARRGGBB)
    // =========================
    public static final int SHADOW = 0xE0140A1C;
    public static final int VIOLET = 0xFF5A2A7A;
    public static final int WORD = 0xFFC0203A;
    public static final int SIN = 0xFF7A0A14;
    public static final int ANGEL = 0xFFB8A8D8;
    public static final int ROT = 0xFF5A6A2A;

    // =========================
    // Wheel icons (textures/gui/dark_angel/<name>.png, drawn by tools/model_gen/dark_angel/icons.py)
    // =========================
    static final String WHEEL = "dark_angel/";

    // =========================
    // Particles
    // =========================
    static final ParticleFx SHADOW_MIST = ParticleFx.of("fx/dark_mist_0")
            .color(0xD0140A1C).endColor(0x00080410)
            .size(0.35f).endSize(0.8f).sizeRandom(0.3f)
            .lifetime(26, 12).gravity(-0.01f).friction(0.9f)
            .spin(2f).randomRotation();
    static final ParticleFx SHADOW_MOTE = ParticleFx.of("fx/glow")
            .color(0xE07A4AA0).endColor(0x00281038)
            .size(0.07f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(20, 10).gravity(-0.02f).friction(0.92f).glow();
    static final ParticleFx GLYPH = ParticleFx.of("fx/glyph_0")
            .color(0xFFE0304A).endColor(0x00600818)
            .size(0.14f).endSize(0.06f).sizeRandom(0.3f)
            .lifetime(22, 8).gravity(-0.01f).friction(0.9f)
            .glow().spin(6f).randomRotation();
    static final ParticleFx CURSE = ParticleFx.of("fx/curse_0")
            .color(0xFFC0203A).endColor(0x00400818)
            .size(0.16f).endSize(0.05f).sizeRandom(0.3f)
            .lifetime(24, 8).gravity(-0.02f).friction(0.9f)
            .glow().spin(4f).randomRotation();
    static final ParticleFx SIN_DROP = ParticleFx.of("fx/droplet")
            .color(0xFFA01020).endColor(0xC0400810)
            .size(0.07f).endSize(0.05f).sizeRandom(0.4f)
            .lifetime(24, 10).gravity(0.06f).friction(0.98f).collide();
    static final ParticleFx ROT_MOTE = ParticleFx.of("fx/decay_ash")
            .color(0xE05A6A20).endColor(0x00202A08)
            .size(0.09f).endSize(0.04f).sizeRandom(0.4f)
            .lifetime(24, 10).gravity(0.01f).friction(0.9f)
            .spin(5f).randomRotation();
    static final ParticleFx FEATHER = ParticleFx.of("fx/feather_light")
            .color(0xFF201028).endColor(0x00100818)
            .size(0.18f).endSize(0.12f).sizeRandom(0.3f)
            .lifetime(40, 20).gravity(0.02f).friction(0.94f)
            .spin(5f).randomRotation();
    static final ParticleFx SOUL = ParticleFx.of("fx/wisp")
            .color(0xE0B8A8D8).endColor(0x00402858)
            .size(0.14f).endSize(0.05f).sizeRandom(0.3f)
            .lifetime(30, 10).gravity(-0.03f).friction(0.92f).glow();

    private HangedManPathwayFx() {}

    // =========================
    // Shared pieces
    // =========================

    static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
    }

    static void play(ServerLevel sl, Vec3 at, SoundEvent sound, float volume, float pitch) {
        Spells.sound(sl, at, sound, volume, pitch);
    }

    static void play(ServerLevel sl, Vec3 at, Holder<SoundEvent> sound, float volume, float pitch) {
        Spells.sound(sl, at, sound.value(), volume, pitch);
    }

    /** A puff of shadow where something sinks or rises. */
    static void shadowPuff(ServerLevel sl, Vec3 feet, double size) {
        ParticleShapes.burst(sl, SHADOW_MIST, feet.add(0, 0.6, 0), (int) (10 * size), 0.04, 0.12 * size);
        ParticleShapes.burst(sl, SHADOW_MOTE, feet.add(0, 0.8, 0), (int) (8 * size), 0.05, 0.15 * size);
    }

    /** Profane words flying from the speaker's mouth to someone. */
    static void words(ServerLevel sl, LivingEntity speaker, LivingEntity target) {
        Vec3 from = speaker.getEyePosition();
        ParticleShapes.line(sl, GLYPH, from, chest(target), 2.5);
        ParticleShapes.burst(sl, CURSE, chest(target), 6, 0.04, 0.12);
        play(sl, speaker.position(), SoundEvents.SCULK_CLICKING, 0.8f, 0.6f);
    }

    // =========================
    // Key 1: Profane Language
    // =========================

    static void binding(ServerLevel sl, LivingEntity speaker, LivingEntity target, int ticks) {
        words(sl, speaker, target);
        SpellFx.runeCircle(sl, target.position(), 1.2, WORD, ticks, 4f);
        play(sl, target.position(), SoundEvents.CHAIN_PLACE, 1f, 0.6f);
    }

    static void rot(ServerLevel sl, LivingEntity speaker, LivingEntity target) {
        words(sl, speaker, target);
        ParticleShapes.burst(sl, ROT_MOTE, chest(target), 18, 0.05, 0.25);
        play(sl, target.position(), SoundEvents.ITEM_BREAK, 0.8f, 0.6f);
    }

    static void silence(ServerLevel sl, LivingEntity speaker, LivingEntity target) {
        words(sl, speaker, target);
        SpellFx.closingRing(sl, target.position(), 2.5, WORD, 10, 0);
        play(sl, target.position(), SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.5f, 1.6f);
    }

    static void forgetting(ServerLevel sl, LivingEntity speaker, LivingEntity target) {
        words(sl, speaker, target);
        ParticleShapes.spiral(sl, SHADOW_MOTE, target.getEyePosition(), 3, 18, 0.2, 0.8, 1.5, 0.1);
        play(sl, target.position(), SoundEvents.ENDERMAN_AMBIENT, 0.6f, 0.5f);
    }

    static void sermon(ServerLevel sl, LivingEntity speaker, Vec3 direction, double range) {
        ParticleShapes.cone(sl, GLYPH, speaker.getEyePosition(), direction, 30, (int) (range * 6), 0.4, 0.7);
        ParticleShapes.cone(sl, CURSE, speaker.getEyePosition(), direction, 30, (int) (range * 3), 0.3, 0.6);
        play(sl, speaker.position(), SoundEvents.WARDEN_ROAR, 0.6f, 1.4f);
        play(sl, speaker.position(), SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.8f, 0.5f);
    }

    static void drained(ServerLevel sl, LivingEntity from, LivingEntity to) {
        ParticleShapes.line(sl, SIN_DROP, chest(from), chest(to), 2.0);
    }

    static void speakMyName(ServerLevel sl, LivingEntity speaker, int ticks) {
        SpellFx.runeCircle(sl, speaker.position(), 2.0, WORD, ticks, 2f);
        ParticleShapes.ring(sl, GLYPH, speaker.position().add(0, 2.2, 0), 0.8, 12, 0.02);
        play(sl, speaker.position(), SoundEvents.BELL_RESONATE, 0.8f, 0.5f);
    }

    static void nameStack(ServerLevel sl, LivingEntity speaker, int stacks) {
        ParticleShapes.ring(sl, GLYPH, speaker.position().add(0, 2.2, 0), 0.5 + stacks * 0.06, 4 + stacks, 0.02);
    }

    // =========================
    // Key 2: Shadow
    // =========================

    static void shadowStep(ServerLevel sl, Vec3 from, Vec3 to) {
        shadowPuff(sl, from, 1.0);
        shadowPuff(sl, to, 1.0);
        play(sl, from, SoundEvents.ENDERMAN_TELEPORT, 0.7f, 0.5f);
        play(sl, to, SoundEvents.ENDERMAN_TELEPORT, 0.7f, 0.6f);
    }

    static final ModelFx SHADOW_SERVANT = HangedManFx.TRINITY_BODY.color(0xC0140A1C);

    static void shadowServant(ServerLevel sl, LivingEntity caster) {
        shadowPuff(sl, caster.position(), 1.4);
        play(sl, caster.position(), SoundEvents.WARDEN_EMERGE, 0.5f, 1.6f);
    }

    /** The servant's claws land up close (it has flown there: FollowerSummon.lunges). */
    static void shadowServantStrike(ServerLevel sl, LivingEntity target, Vec3 at) {
        ParticleShapes.burst(sl, SHADOW_MIST, chest(target), 8, 0.03, 0.12);
        ParticleShapes.burst(sl, SHADOW_MOTE, chest(target), 6, 0.05, 0.2);
        play(sl, target.position(), SoundEvents.PHANTOM_BITE, 0.6f, 0.6f);
    }

    static void shadowTheft(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        ParticleShapes.line(sl, SHADOW_MIST, target.position().add(0, 0.1, 0), caster.position().add(0, 0.6, 0), 2.0);
        shadowPuff(sl, target.position(), 1.2);
        play(sl, target.position(), SoundEvents.SOUL_ESCAPE, 1f, 0.5f);
    }

    static void shadowClaws(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, SHADOW_MOTE, chest(target), 6, 0.04, 0.12);
    }

    static void shadowWorld(ServerLevel sl, LivingEntity caster, boolean entering) {
        shadowPuff(sl, caster.position(), 2.0);
        SpellFx.shockRing(sl, caster.position(), 4.0, VIOLET, 12, 0);
        play(sl, caster.position(), entering ? SoundEvents.ZOMBIE_VILLAGER_CONVERTED : SoundEvents.WARDEN_EMERGE, 0.6f, 0.5f);
    }

    static void shadowWorldTrail(ServerLevel sl, LivingEntity caster) {
        ParticleShapes.burst(sl, SHADOW_MOTE, caster.position().add(0, 0.2, 0), 2, 0.02, 0.05);
    }

    static void shadowOfTheSun(ServerLevel sl, LivingEntity caster, int ticks) {
        SpellFx.blast(sl, chest(caster), 3.0, VIOLET, SHADOW_MOTE);
        SpellFx.runeCircle(sl, caster.position(), 3.0, SHADOW, ticks, 1.5f);
        play(sl, caster.position(), SoundEvents.BEACON_DEACTIVATE, 1f, 0.5f);
    }

    static void shadowOfTheSunPulse(ServerLevel sl, LivingEntity caster) {
        ParticleShapes.ring(sl, SHADOW_MIST, caster.position().add(0, 0.2, 0), 3.0, 12, 0.02);
    }

    // =========================
    // Key 3: Degeneration
    // =========================

    static void degenerate(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        ParticleShapes.line(sl, ROT_MOTE, caster.getEyePosition(), chest(target), 2.0);
        ParticleShapes.burst(sl, ROT_MOTE, chest(target), 14, 0.05, 0.2);
        play(sl, target.position(), SoundEvents.ZOMBIE_INFECT, 0.8f, 0.6f);
    }

    static void rebellingFlesh(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, SIN_DROP, chest(target), 6, 0.05, 0.12);
        ParticleShapes.burst(sl, ROT_MOTE, chest(target), 4, 0.04, 0.1);
        play(sl, target.position(), SoundEvents.SLIME_SQUISH, 0.6f, 0.6f);
    }

    static void turncoat(ServerLevel sl, LivingEntity servant, LivingEntity owner) {
        ParticleShapes.line(sl, CURSE, chest(servant), chest(owner), 2.0);
        ParticleShapes.burst(sl, CURSE, servant.getEyePosition(), 8, 0.04, 0.12);
        play(sl, servant.position(), SoundEvents.RAVAGER_ROAR, 0.8f, 0.6f);
    }

    static void traitorWeapon(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, CURSE, chest(target), 12, 0.05, 0.2);
        play(sl, target.position(), SoundEvents.ANVIL_LAND, 0.4f, 0.5f);
    }

    static void backlash(ServerLevel sl, LivingEntity caster, int ticks) {
        SpellFx.runeCircle(sl, caster.position(), 1.5, ROT, ticks, -3f);
        play(sl, caster.position(), SoundEvents.ENCHANTMENT_TABLE_USE, 1f, 0.5f);
    }

    static void backlashSprung(ServerLevel sl, LivingEntity caster, LivingEntity attacker) {
        ParticleShapes.line(sl, ROT_MOTE, chest(caster), chest(attacker), 3.0);
        SpellFx.blast(sl, chest(attacker), 1.2, ROT, ROT_MOTE);
        play(sl, attacker.position(), SoundEvents.SHIELD_BREAK.value(), 1f, 0.5f);
    }

    static void massDegeneration(ServerLevel sl, LivingEntity caster, double radius) {
        SpellFx.shockRing(sl, caster.position(), radius, ROT, 20, 0);
        SpellFx.shockRing(sl, caster.position(), radius * 0.6, SIN, 16, 4);
        ParticleShapes.burst(sl, ROT_MOTE, chest(caster), 60, 0.1, 0.6);
        play(sl, caster.position(), SoundEvents.WITHER_SPAWN, 0.6f, 0.6f);
    }

    // =========================
    // Key 4: Sin and Sacrifice
    // =========================

    static void sinBond(ServerLevel sl, LivingEntity bearer, LivingEntity ally) {
        ParticleShapes.line(sl, SIN_DROP, chest(bearer), chest(ally), 3.0);
        ParticleShapes.line(sl, CURSE, chest(bearer), chest(ally), 1.0);
        play(sl, bearer.position(), SoundEvents.CHAIN_PLACE, 1f, 0.5f);
    }

    static void sinBondPulse(ServerLevel sl, LivingEntity bearer, LivingEntity ally) {
        ParticleShapes.line(sl, SIN_DROP, chest(bearer), chest(ally), 0.8);
    }

    static void bloodSacrifice(ServerLevel sl, LivingEntity caster) {
        ParticleShapes.burst(sl, SIN_DROP, chest(caster), 30, 0.08, 0.3);
        SpellFx.runeCircle(sl, caster.position(), 1.8, SIN, 30, 6f);
        play(sl, caster.position(), SoundEvents.PLAYER_HURT, 0.8f, 0.6f);
        play(sl, caster.position(), SoundEvents.WARDEN_HEARTBEAT, 1f, 0.8f);
    }

    static void scapegoat(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        words(sl, caster, target);
        SpellFx.runeCircle(sl, target.position(), 1.0, SIN, 40, 3f);
        play(sl, target.position(), SoundEvents.GOAT_SCREAMING_AMBIENT, 0.9f, 0.6f);
    }

    static void scapegoatTaken(ServerLevel sl, LivingEntity caster, LivingEntity goat) {
        ParticleShapes.line(sl, SIN_DROP, chest(caster), chest(goat), 3.0);
        SpellFx.blast(sl, chest(goat), 1.5, SIN, SIN_DROP);
        play(sl, goat.position(), SoundEvents.TOTEM_USE, 0.8f, 0.5f);
    }

    static void sinReturned(ServerLevel sl, LivingEntity caster, double radius) {
        SpellFx.blast(sl, chest(caster), radius * 0.7, SIN, SIN_DROP);
        SpellFx.shockRing(sl, caster.position(), radius, SIN, 14, 0);
        play(sl, caster.position(), SoundEvents.GENERIC_EXPLODE.value(), 1f, 0.6f);
        play(sl, caster.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.7f, 0.6f);
    }

    static void sacrificeForHope(ServerLevel sl, LivingEntity caster, double radius) {
        SpellFx.risingRings(sl, caster.position(), radius * 0.4, 6, 5, ANGEL);
        SpellFx.shockRing(sl, caster.position(), radius, SIN, 20, 0);
        ParticleShapes.burst(sl, FEATHER, chest(caster), 40, 0.1, 0.4);
        play(sl, caster.position(), SoundEvents.BEACON_POWER_SELECT, 1f, 0.5f);
        play(sl, caster.position(), SoundEvents.TOTEM_USE, 0.8f, 0.6f);
    }

    static void healed(ServerLevel sl, LivingEntity ally) {
        ParticleShapes.burst(sl, SOUL, chest(ally), 10, 0.05, 0.12);
    }
    // =========================
    // Key 5: Depraved Dependents
    // =========================

    static void soulKept(ServerLevel sl, LivingEntity victim, LivingEntity keeper) {
        ParticleShapes.line(sl, SOUL, chest(victim), chest(keeper), 2.0);
        play(sl, victim.position(), SoundEvents.SOUL_ESCAPE, 0.8f, 0.7f);
    }

    static void dependentRises(ServerLevel sl, LivingEntity dependent) {
        shadowPuff(sl, dependent.position(), 1.2);
        SpellFx.risingRings(sl, dependent.position(), 0.9, dependent.getBbHeight(), 3, VIOLET);
        play(sl, dependent.position(), SoundEvents.ZOMBIE_VILLAGER_CURE, 0.5f, 0.5f);
    }

    static void dependentAura(ServerLevel sl, LivingEntity dependent) {
        ParticleShapes.burst(sl, SHADOW_MIST, dependent.position().add(0, 0.3, 0), 2, 0.01, 0.04);
        ParticleShapes.burst(sl, SHADOW_MOTE, chest(dependent), 2, 0.02, 0.05);
    }

    static void commanded(ServerLevel sl, LivingEntity dependent, LivingEntity target) {
        ParticleShapes.line(sl, CURSE, dependent.getEyePosition(), chest(target), 1.0);
        play(sl, dependent.position(), SoundEvents.EVOKER_PREPARE_ATTACK, 0.5f, 0.6f);
    }

    static void devoured(ServerLevel sl, LivingEntity dependent, LivingEntity eater) {
        ParticleShapes.line(sl, SOUL, chest(dependent), chest(eater), 3.0);
        shadowPuff(sl, dependent.position(), 1.0);
        play(sl, eater.position(), SoundEvents.GENERIC_EAT.value(), 0.8f, 0.5f);
    }

    static void releaseAll(ServerLevel sl, LivingEntity caster) {
        SpellFx.shockRing(sl, caster.position(), 5.0, VIOLET, 16, 0);
        ParticleShapes.burst(sl, SOUL, chest(caster), 40, 0.1, 0.4);
        play(sl, caster.position(), SoundEvents.WITHER_SPAWN, 0.4f, 1.2f);
    }

    // =========================
    // Key 6: Ocean of Darkness
    // =========================

    static void seaOfDarkness(ServerLevel sl, Vec3 ground, double radius, int ticks) {
        SpellFx.shockRing(sl, ground, radius, VIOLET, 20, 0);
        SpellFx.shockRing(sl, ground, radius * 0.6, VIOLET, 16, 4);
        seaSurface(sl, ground, radius);
        for (int i = 0; i < 120; i++) seaMist(sl, ground, radius, 0.6);
        play(sl, ground, SoundEvents.AMBIENT_UNDERWATER_ENTER, 1.2f, 0.5f);
        play(sl, ground, SoundEvents.WARDEN_EMERGE, 0.6f, 0.5f);
    }

    /** The sea's surface: a slow violet rune circle at its edge and a darker one inside. Laid again every 2 seconds. */
    private static void seaSurface(ServerLevel sl, Vec3 ground, double radius) {
        SpellFx.runeCircle(sl, ground, radius, VIOLET, 45, 0.6f);
        SpellFx.runeCircle(sl, ground.add(0, 0.02, 0), radius * 0.55, 0xD03A1A52, 45, -0.9f);
    }

    private static void seaMist(ServerLevel sl, Vec3 ground, double radius, double height) {
        double a = sl.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(sl.getRandom().nextDouble()) * radius;
        ParticleShapes.spawn(sl, SHADOW_MIST, ground.add(Math.cos(a) * r, 0.1 + sl.getRandom().nextDouble() * height, Math.sin(a) * r));
    }

    /** Every 10 ticks while the sea lasts: a carpet of dark mist, a few rising wisps, and the surface again every 2 seconds. */
    static void seaPulse(ServerLevel sl, Vec3 ground, double radius, int ticksLeft) {
        for (int i = 0; i < 45; i++) seaMist(sl, ground, radius, 0.7);
        for (int i = 0; i < 6; i++) seaMist(sl, ground, radius, 3.0);
        if (ticksLeft % 40 < 10 && ticksLeft > 20) seaSurface(sl, ground, radius);
        if (ticksLeft % 60 < 10) SpellFx.steadyRing(sl, ground, radius, 0x905A2A7A, 30, 0);
    }

    static void swallowed(ServerLevel sl, Vec3 at) {
        ParticleShapes.burst(sl, SHADOW_MIST, at, 6, 0.02, 0.08);
        play(sl, at, SoundEvents.GENERIC_SPLASH, 0.6f, 0.5f);
    }

    static void drowning(ServerLevel sl, LivingEntity enemy) {
        ParticleShapes.burst(sl, SHADOW_MIST, enemy.position().add(0, 0.2, 0), 6, 0.02, 0.06);
        ParticleShapes.burst(sl, ParticleFx.of("fx/bubble").color(0xC0402858).endColor(0x00100818).size(0.08f).lifetime(16, 6).gravity(-0.05f),
                chest(enemy), 4, 0.02, 0.06);
        play(sl, enemy.position(), SoundEvents.PLAYER_HURT_DROWN, 0.6f, 0.6f);
    }

    static void returned(ServerLevel sl, Vec3 from, LivingEntity target) {
        ParticleShapes.line(sl, SHADOW_MOTE, from, chest(target), 3.0);
        ParticleShapes.burst(sl, SHADOW_MIST, chest(target), 5, 0.03, 0.1);
        play(sl, target.position(), SoundEvents.ARROW_HIT, 0.8f, 0.5f);
    }

    // =========================
    // Key 7: Fallen Angel
    // =========================

    static void form(ServerLevel sl, LivingEntity caster) {
        SpellFx.blast(sl, chest(caster), 2.5, VIOLET, FEATHER);
        ParticleShapes.burst(sl, FEATHER, chest(caster), 30, 0.08, 0.3);
        play(sl, caster.position(), SoundEvents.ENDER_DRAGON_FLAP, 1f, 0.6f);
        play(sl, caster.position(), SoundEvents.BEACON_ACTIVATE, 0.8f, 0.5f);
    }

    static void formAura(ServerLevel sl, LivingEntity caster, double radius) {
        ParticleShapes.burst(sl, FEATHER, chest(caster), 2, 0.02, 0.06);
        ParticleShapes.ring(sl, SHADOW_MOTE, caster.position().add(0, 0.1, 0), radius, 10, 0.01);
    }

    static void stripped(ServerLevel sl, LivingEntity enemy) {
        ParticleShapes.burst(sl, ROT_MOTE, chest(enemy), 8, 0.04, 0.12);
        play(sl, enemy.position(), SoundEvents.BEACON_DEACTIVATE, 0.5f, 1.4f);
    }

    static void awakenDepravity(ServerLevel sl, LivingEntity caster, double radius) {
        SpellFx.shockRing(sl, caster.position(), radius, SIN, 30, 0);
        SpellFx.shockRing(sl, caster.position(), radius * 0.6, VIOLET, 24, 6);
        SpellFx.blast(sl, chest(caster), 4.0, SIN, CURSE);
        play(sl, caster.position(), SoundEvents.WITHER_SPAWN, 1f, 0.5f);
        play(sl, caster.position(), SoundEvents.SCULK_SHRIEKER_SHRIEK, 1f, 0.4f);
    }

    static void depraved(ServerLevel sl, LivingEntity enemy) {
        ParticleShapes.burst(sl, CURSE, enemy.getEyePosition(), 8, 0.03, 0.1);
    }

    static void monsterRises(ServerLevel sl, LivingEntity monster) {
        shadowPuff(sl, monster.position(), 1.6);
        SpellFx.risingRings(sl, monster.position(), 1.0, monster.getBbHeight(), 3, SHADOW);
        play(sl, monster.position(), SoundEvents.WARDEN_EMERGE, 0.5f, 1.2f);
    }

    static void monsterFalls(ServerLevel sl, LivingEntity monster) {
        shadowPuff(sl, monster.position(), 1.2);
    }

    static void divineGrazing(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        ParticleShapes.line(sl, SOUL, chest(target), chest(caster), 3.0);
        SpellFx.blast(sl, chest(target), 1.5, ANGEL, SOUL);
        play(sl, target.position(), SoundEvents.SOUL_ESCAPE, 1.2f, 0.4f);
        play(sl, caster.position(), SoundEvents.BELL_RESONATE, 0.8f, 0.6f);
    }

    static void grazedCast(ServerLevel sl, LivingEntity caster) {
        ParticleShapes.burst(sl, SOUL, chest(caster), 10, 0.05, 0.15);
    }
}
