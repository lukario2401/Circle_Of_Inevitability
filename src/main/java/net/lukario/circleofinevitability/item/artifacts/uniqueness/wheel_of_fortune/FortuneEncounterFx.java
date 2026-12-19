package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.knowledge_emperor.KnowledgeEmperorFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The look and sound of a fortuitous encounter (FortuneEncounters). Every encounter opens the same way: a golden wheel
 * of fate turns over the head, gold rings climb from the ground, coins and stars burst out, a bell and a chime ring,
 * and a player reads "Fortune smiles: <name>" over the hotbar. Then each encounter adds its own touch below.
 * Visual only: nothing here changes the world.
 */
public final class FortuneEncounterFx {

    private FortuneEncounterFx() {}

    /** Gold for the rings and circles (ARGB). */
    public static final int GOLD = 0xF0FFC83A;
    /** The tint of the golden lightning. */
    public static final int BOLT_GOLD = 0xF0FFE68A;

    static final ParticleFx COIN = ParticleFx.of("fx/coin")
            .color(0xFFFFE08A).endColor(0xC0B8862E)
            .size(0.09f).endSize(0.07f).sizeRandom(0.3f)
            .lifetime(26, 10).gravity(0.04f).friction(0.94f).spin(9f).randomRotation().glow();
    static final ParticleFx GOLD_TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFF0C8).endColor(0x00FFD98A)
            .size(0.14f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(18, 8).gravity(-0.01f).friction(0.88f).glow().spin(-10f).randomRotation();
    static final ParticleFx HORSESHOE = ParticleFx.of("fx/horseshoe")
            .color(0xFFFFE28A).endColor(0x40B8862E)
            .size(0.12f).endSize(0.09f).sizeRandom(0.3f)
            .lifetime(28, 10).gravity(0.03f).friction(0.94f).spin(5f).randomRotation().glow();
    static final ParticleFx GOLD_GLOW = ParticleFx.of("fx/glow")
            .color(0xFFFFD86A).endColor(0x00FF9A1A)
            .size(0.12f).endSize(0.03f).sizeRandom(0.4f)
            .lifetime(16, 8).gravity(-0.02f).friction(0.9f).glow();
    static final ParticleFx GREEN_GLOW = ParticleFx.of("fx/glow")
            .color(0xFFC8FF6A).endColor(0x0040FF40)
            .size(0.11f).endSize(0.03f).sizeRandom(0.4f)
            .lifetime(18, 8).gravity(0.02f).friction(0.92f).glow();

    private static final ModelFx WHEEL = KnowledgeEmperorFx.FATE_WHEEL;

    // =========================
    // Every encounter
    // =========================

    /** The opening every encounter shares, in the encounter's own colour. */
    public static void announce(ServerLevel sl, LivingEntity who, FortuneEncounters.Encounter e, double strength) {
        Vec3 feet = who.position();
        Vec3 head = feet.add(0, who.getBbHeight() + 0.9, 0);
        float size = (float) (1.4 + 0.8 * Math.min(1.0, strength));

        ModelFx wheel = WHEEL.color(e.color() | 0xFF000000).lifetime(34).spin(14f).fade(0, 10)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(8, ModelFx.pose().scale(size).alpha(1f), ModelFx.Ease.OUT_BACK);
        ParticleShapes.model(sl, wheel, head, who);
        SpellFx.risingRings(sl, feet, 1.2, 2.4, 4, GOLD);
        SpellFx.runeCircle(sl, feet, 1.6, GOLD, 34, 6f);
        ParticleShapes.burst(sl, COIN, head, 18, 0.08, 0.22);
        ParticleShapes.burst(sl, GOLD_TWINKLE, head, 14, 0.05, 0.16);
        ParticleShapes.ring(sl, GOLD_GLOW, feet.add(0, 0.2, 0), 1.4, 20, 0.08);

        Spells.sound(sl, feet, SoundEvents.BELL_BLOCK, 0.7f, 1.6f);
        Spells.sound(sl, feet, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.2f);
        Later.run(sl, 4, () -> Spells.sound(sl, feet, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.6f));
        Later.run(sl, 8, () -> Spells.sound(sl, feet, SoundEvents.PLAYER_LEVELUP, 0.6f, 1.5f));

        if (who instanceof ServerPlayer player) {
            player.sendOverlayMessage(Component.literal("Fortune smiles: ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(e.name()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
        }
    }

    // =========================
    // One per encounter
    // =========================

    static void chest(ServerLevel sl, Vec3 ground) {
        SpellFx.closingRing(sl, ground, 2.0, GOLD, 10, 0);
        Later.run(sl, 10, () -> {
            SpellFx.shockRing(sl, ground, 2.5, GOLD, 10, 0);
            ParticleShapes.burst(sl, COIN, ground.add(0, 1.0, 0), 30, 0.12, 0.3);
            Spells.sound(sl, ground, SoundEvents.AMETHYST_CLUSTER_PLACE, 1f, 0.8f);
            Spells.sound(sl, ground, SoundEvents.ITEM_PICKUP, 1f, 0.6f);
        });
    }

    static void boltLanded(ServerLevel sl, Vec3 at) {
        ParticleShapes.burst(sl, GOLD_TWINKLE, at, 16, 0.08, 0.25);
        sl.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFE68A), at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }

    static void blessing(ServerLevel sl, LivingEntity who) {
        Vec3 mid = who.position().add(0, who.getBbHeight() * 0.6, 0);
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, mid.x, mid.y, mid.z, 40, 0.4, 0.6, 0.4, 0.35);
        sl.sendParticles(ParticleTypes.HEART, mid.x, mid.y + 0.6, mid.z, 6, 0.5, 0.3, 0.5, 0.05);
        Spells.sound(sl, mid, SoundEvents.BEACON_ACTIVATE, 0.8f, 1.6f);
    }

    static void ingredient(ServerLevel sl, LivingEntity who) {
        Vec3 hand = SpellFx.handOf(who, sl);
        SpellFx.blast(sl, hand, 0.8, 0xFFE8B0FF, GOLD_TWINKLE);
        sl.sendParticles(ParticleTypes.ENCHANT, hand.x, hand.y, hand.z, 30, 0.4, 0.4, 0.4, 0.6);
        Spells.sound(sl, hand, SoundEvents.ENCHANTMENT_TABLE_USE, 1f, 0.8f);
        Spells.sound(sl, hand, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 1.2f);
    }

    static void arrival(ServerLevel sl, LivingEntity mob) {
        Vec3 feet = mob.position();
        SpellFx.risingRings(sl, feet, 1.0, mob.getBbHeight(), 3, 0xE0B8E0FF);
        ParticleShapes.burst(sl, GOLD_TWINKLE, feet.add(0, mob.getBbHeight() * 0.5, 0), 20, 0.05, 0.2);
        Spells.sound(sl, feet, SoundEvents.ZOMBIE_VILLAGER_CURE, 0.4f, 1.8f);
    }

    static void experienceDrop(ServerLevel sl, LivingEntity who) {
        Vec3 above = who.position().add(SpellFx.jitter(0.8)).add(0, who.getBbHeight() + 1.6, 0);
        ParticleShapes.burst(sl, GREEN_GLOW, above, 10, 0.02, 0.06);
        ParticleShapes.line(sl, GREEN_GLOW, above, who.position().add(0, who.getBbHeight() * 0.6, 0), 3);
        Spells.sound(sl, who.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, SpellFx.wobble(1.1f, 0.3f));
    }

    static void find(ServerLevel sl, Vec3 ground) {
        SpellFx.shockRing(sl, ground, 2.2, 0xE09CF0FF, 10, 0);
        ParticleShapes.burst(sl, GOLD_TWINKLE, ground.add(0, 0.3, 0), 20, 0.1, 0.25);
        ParticleShapes.burst(sl, HORSESHOE, ground.add(0, 0.5, 0), 6, 0.08, 0.18);
        sl.sendParticles(ParticleTypes.POOF, ground.x, ground.y + 0.2, ground.z, 12, 0.4, 0.1, 0.4, 0.04);
        Spells.sound(sl, ground, SoundEvents.ROOTED_DIRT_BREAK, 1f, 0.8f);
        Spells.sound(sl, ground, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8f, 1.4f);
    }

    static void mending(ServerLevel sl, LivingEntity who) {
        Vec3 mid = who.position().add(0, who.getBbHeight() * 0.5, 0);
        ParticleShapes.sphere(sl, GOLD_GLOW, mid, 0.9, 30);
        Spells.sound(sl, mid, SoundEvents.ANVIL_PLACE, 0.3f, 1.8f);
        Spells.sound(sl, mid, SoundEvents.ARMOR_EQUIP_GOLD.value(), 1f, 1.2f);
    }

    static void streak(ServerLevel sl, LivingEntity who) {
        Vec3 mid = who.position().add(0, who.getBbHeight() * 0.5, 0);
        ParticleShapes.spiral(sl, GOLD_TWINKLE, who.position().add(0, 0.1, 0), 3, 36, 0.3, 1.6, 1.0, 0.12);
        ParticleShapes.burst(sl, HORSESHOE, mid, 5, 0.05, 0.15);
        Spells.sound(sl, mid, SoundEvents.NOTE_BLOCK_BELL.value(), 1f, 1.8f);
    }
}
