package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel;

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
 * Every look and sound of the Dark Angel (DarkAngel.java). The abilities only call these; colors and particles are
 * at the top. Shadows are near-black violet, profane words crimson, sin and blood dark red, the Angel's light a cold
 * grey-violet. Some models are borrowed from the Profane Presbyter (HangedManFx): the two are the same Pathway family.
 */
public final class DarkAngelFx {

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

    private DarkAngelFx() {}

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

    static void shadowServantStrike(ServerLevel sl, LivingEntity target, Vec3 from) {
        ParticleShapes.line(sl, SHADOW_MOTE, from, chest(target), 3.0);
        ParticleShapes.burst(sl, SHADOW_MIST, chest(target), 5, 0.03, 0.1);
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
}
