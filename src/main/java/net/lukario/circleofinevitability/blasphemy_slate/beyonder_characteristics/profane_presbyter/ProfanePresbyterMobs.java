package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Profane Presbyter abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * The Profane Presbyter's abilities are written for any caster (its caster a LivingEntity, its aim the caster's facing),
 * so a mob runs the code a player does once it has paid (MobSpells.aimedCore), or through MobSpells.paidCore for the
 * ones that pay inside. As for a player, casting brings it out of its shadow first. ProfanePresbyterMobs.Events keeps its
 * casts going as a player's tick does (the shadow, the cloak, the armor, the bodies).
 *
 *   1  Divination (9), Ritual Circle (9, sneak: paid in health, when its bar runs low)
 *   2  Whispers (8), Listen (8, sneak)
 *   3  Shadow Binding (7), Shadow Lurking (7, sneak: its first blow from the shadow is an ambush)
 *   4  Flesh Bomb (6), Flesh Cloak (6, sneak)
 *   6  Cull of Spiritual Flesh (4), Black Armor (4, sneak)
 *   7  Degeneration (3), Trinity Body (3, sneak)
 *
 * Left out: Grazing (5: the souls of a player's kills, kept in slots and cast from a wheel).
 */
public final class ProfanePresbyterMobs {

    private static final String P = ProfanePresbyter.PATHWAY;

    private ProfanePresbyterMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        // ---- key 1: Divination / Ritual Circle
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.NORMAL)
                .cost(ProfanePresbyter.DIVINATION_COST).cooldown(ProfanePresbyter.MARK_TICKS + 200).range(ProfanePresbyter.DIVINATION_RADIUS)
                .cast(cast(MobSpells.aimedCore(ProfanePresbyter::divination))));
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.SNEAK).named("Ritual Circle")
                .cooldown(ProfanePresbyter.RITUAL_TICKS + 400).range(16.0)                // its price is health, not spirituality
                .when((mob, target, sl) -> !ProfanePresbyter.isActive(mob, ProfanePresbyter.RITUAL_UNTIL)
                        && mob.getHealth() > ProfanePresbyter.RITUAL_PRICE * 3f && !MobSpells.hurt(mob, 0.5f))
                .cast(MobSpells.aimedCore(ProfanePresbyter::ritualCircle)));

        // ---- key 2: Whispers / Listen
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.NORMAL)
                .cost(ProfanePresbyter.WHISPERS_COST).cooldown(ProfanePresbyter.WHISPERS_TICKS + 60).weight(14)
                .range(ProfanePresbyter.WHISPERS_RANGE).sight()
                .cast(cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    ProfanePresbyter.whispers(mob, sl, target);
                    return true;
                })));
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.SNEAK).named("Listen")
                .cost(ProfanePresbyter.LISTEN_COST).cooldown(ProfanePresbyter.LISTEN_TICKS + 300).weight(4).range(ProfanePresbyter.LISTEN_RADIUS)
                .when((mob, target, sl) -> !ProfanePresbyter.isActive(mob, ProfanePresbyter.LISTEN_UNTIL))
                .cast(cast(MobSpells.aimedCore(ProfanePresbyter::listen))));

        // ---- key 3: Shadow Binding / Shadow Lurking
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.NORMAL)
                .cost(ProfanePresbyter.BINDING_COST).cooldown(160).weight(14).range(ProfanePresbyter.BINDING_RANGE).sight()
                .cast(cast(MobSpells.aimedCore(ProfanePresbyter::shadowBinding))));
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.SNEAK).named("Shadow Lurking")
                .cost(ProfanePresbyter.LURK_COST).cooldown(ProfanePresbyter.LURK_TICKS + 200).range(16.0)
                .when((mob, target, sl) -> !ProfanePresbyter.isActive(mob, ProfanePresbyter.LURK_UNTIL) && mob.distanceTo(target) > 4.0)
                .cast(MobSpells.aimedCore(ProfanePresbyter::lurk)));                     // (not cast(): it does not bring it out)

        // ---- key 4: Flesh Bomb / Flesh Cloak
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.NORMAL)
                .cost(ProfanePresbyter.BOMB_COST).cooldown(140).weight(14).range(ProfanePresbyter.BOMB_RANGE).sight()
                .cast(cast(MobSpells.aimedCore(ProfanePresbyter::fleshBomb))));
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.SNEAK).named("Flesh Cloak")
                .cost(ProfanePresbyter.CLOAK_COST).cooldown(ProfanePresbyter.CLOAK_TICKS + 200).range(12.0)
                .when((mob, target, sl) -> !ProfanePresbyter.isActive(mob, ProfanePresbyter.CLOAK_UNTIL))   // never to take it off
                .cast(MobSpells.paidCore(ProfanePresbyter::fleshCloak)));

        // ---- key 6: Cull of Spiritual Flesh / Black Armor
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.NORMAL)
                .cost(ProfanePresbyter.CULL_COST).cooldown(160).range(ProfanePresbyter.CULL_REACH).sight()
                .cast(cast(MobSpells.aimedCore(ProfanePresbyter::cull))));
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.SNEAK).named("Black Armor")
                .cost(ProfanePresbyter.ARMOR_COST).cooldown(ProfanePresbyter.ARMOR_TICKS + 200).range(12.0)
                .when((mob, target, sl) -> !ProfanePresbyter.isActive(mob, ProfanePresbyter.ARMOR_UNTIL))   // never to take it off
                .cast(MobSpells.paidCore(ProfanePresbyter::blackArmor)));

        // ---- key 7: Degeneration / Trinity Body
        MobAbilities.register(MobAbility.of(P, 7, MobAbility.NORMAL)
                .cost(ProfanePresbyter.DEGENERATION_COST).cooldown(ProfanePresbyter.DEGENERATION_TICKS + 100)
                .range(ProfanePresbyter.DEGENERATION_RANGE).sight()
                .cast(cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    ProfanePresbyter.degeneration(mob, sl, target);
                    return true;
                })));
        MobAbilities.register(MobAbility.of(P, 7, MobAbility.SNEAK).named("Trinity Body")
                .cost(ProfanePresbyter.TRINITY_COST).cooldown(ProfanePresbyter.TRINITY_TICKS + 400).range(16.0)
                .when((mob, target, sl) -> !ProfanePresbyter.isActive(mob, ProfanePresbyter.TRINITY_UNTIL))
                .cast(MobSpells.paidCore(ProfanePresbyter::trinityBody)));
    }

    /** Casting brings it out of its shadow first, as for a player. */
    private static MobAbility.Cast cast(MobAbility.Cast cast) {
        return (mob, target, sl) -> {
            ProfanePresbyter.riseFromShadow(mob, sl);
            return cast.run(mob, target, sl);
        };
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Events {

        /** A Profane Presbyter mob: its shadow, its cloak, its armor and its other bodies run out as a player's do. */
        @SubscribeEvent
        public static void onProfanePresbyterMobTick(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
            if (!P.equals(Beyonders.pathwayOf(mob))) return;
            ProfanePresbyter.lurkTick(mob, sl);
            ProfanePresbyter.cloakTick(mob, sl);
            ProfanePresbyter.armorTick(mob, sl);
            ProfanePresbyter.trinityTick(mob, sl);
        }
    }
}
