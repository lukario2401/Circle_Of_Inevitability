package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.status.ConjuredWeapon;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Darkness abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * The Knight's abilities are written for any caster (its caster a LivingEntity, its aim the caster's facing), so a mob
 * casts the code a player does: every wheel entry through MobSpells.aimedEntry, Nightmare Limbs, the Requiem and the
 * Soothing Requiem once the mob has paid. Its Sword of Darkness and Mantle of Darkness strike with its own melee blows
 * (status/ConjuredWeapon), its upkeeps (Demonic Wolf Form) come out of its own bar. DarknessPathwayMobs.Events
 * keeps its casts going as a player's tick does.
 *
 *   2  Midnight Poem (8): Tranquilize, Lullaby, Pacify, Fear, Agitating (6)
 *   3  Nightmare Limbs (7)
 *   4  Requiem (6), Soothing Requiem (6, sneak: when something is wrong with it)
 *   5  Spirit Commanding (5): Terror Banshee, Earthen Spirit (and rising out of it near its target), Command Spirits (1)
 *   6  Nightwatcher (4): Night Domain, Hair Entanglement, Curse of Misfortune (an area from 1), Demonic Wolf Form
 *   7  Darkness and Concealment (3): Sword of Darkness, Nightmare World, Concealed State (2), Secret Concealment (2),
 *      Concealed World (2), Mantle of Darkness (1), Eternal Rest (0), Destination of All Things (0)
 *
 * Left out: Night Sight (Spirit Vision and Dowsing show a player where things are), Nightmare State and Dream
 * Invasion (a soul out of its body, steered by a player, and a menu), Gale Spirit (a player's flight).
 */
public final class DarknessPathwayMobs {

    private static final int SOOTHE_MOB_COOLDOWN = 600;
    private static final int EARTH_RISE_MOB_COOLDOWN = 60;
    private static final double EARTH_RISE_MOB_FAR = 6.0;       // it rises out of the earth once this close to its target

    private DarknessPathwayMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        String P = DarknessPathway.PATHWAY;

        // ---- key 2: the Midnight Poem wheel
        entry(2, "tranquilize", "Tranquilize", DarknessPathwayPoems.TRANQUILIZE_SEQUENCE, DarknessPathwayPoems.TRANQUILIZE_COST,
                DarknessPathwayPoems.TRANQUILIZE_COOLDOWN, DarknessPathwayPoems.TRANQUILIZE_LOOK, false,
                DarknessPathwayPoems::tranquilize, (mob, target, sl) -> !Spells.harmfulEffects(mob).isEmpty());
        entry(2, "lullaby", "Lullaby", DarknessPathwayPoems.LULLABY_SEQUENCE, DarknessPathwayPoems.LULLABY_COST,
                DarknessPathwayPoems.LULLABY_COOLDOWN, DarknessPathwayPoems.LULLABY_RANGE, true, DarknessPathwayPoems::lullaby, null);
        entry(2, "pacify", "Pacify", DarknessPathwayPoems.PACIFY_SEQUENCE, DarknessPathwayPoems.PACIFY_COST,
                DarknessPathwayPoems.PACIFY_COOLDOWN, DarknessPathwayPoems.PACIFY_RANGE, true, DarknessPathwayPoems::pacify, null);
        entry(2, "fear", "Fear", DarknessPathwayPoems.FEAR_SEQUENCE, DarknessPathwayPoems.FEAR_COST,
                DarknessPathwayPoems.FEAR_COOLDOWN, DarknessPathwayPoems.FEAR_RANGE, true, DarknessPathwayPoems::fear, null);
        entry(2, "agitating", "Agitating", DarknessPathwayPoems.AGITATE_SEQUENCE, DarknessPathwayPoems.AGITATE_COST,
                DarknessPathwayPoems.AGITATE_COOLDOWN, DarknessPathwayPoems.AGITATE_RANGE, true, DarknessPathwayPoems::agitating, null);

        // ---- key 3: Nightmare Limbs
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.NORMAL).named("Nightmare Limbs")
                .cost(DarknessPathway.LIMBS_COST)
                .cooldown(Math.max(DarknessPathway.LIMBS_COOLDOWN, DarknessPathway.LIMBS_TICKS + 100))
                .range(DarknessPathway.LIMBS_REACH + 2.0)
                .when((mob, target, sl) -> !DarknessPathway.isActive(mob, DarknessPathway.LIMBS_UNTIL))
                .cast(MobSpells.aimedCore(DarknessPathway::nightmareLimbs)));

        // ---- key 4: Requiem / Soothing Requiem
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.NORMAL)
                .cost(DarknessPathway.REQUIEM_COST)
                .cooldown(Math.max(DarknessPathway.REQUIEM_COOLDOWN, DarknessPathway.REQUIEM_TICKS + 100))
                .range(DarknessPathway.REQUIEM_RADIUS - 2.0)
                .cast(MobSpells.aimedCore(DarknessPathway::requiem)));
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.SNEAK).named("Soothing Requiem")
                .cost(DarknessPathway.SOOTHE_COST).cooldown(SOOTHE_MOB_COOLDOWN)
                .when((mob, target, sl) -> !Spells.harmfulEffects(mob).isEmpty()
                        || mob.getHealth() < mob.getMaxHealth() * 0.5f)
                .cast(MobSpells.aimedCore(DarknessPathway::soothingRequiem)));

        // ---- key 5: the Spirit Commanding wheel (Gale Spirit is a player's flight)
        entry(5, "terror_banshee", "Terror Banshee", DarknessPathwaySpirits.BANSHEE_SEQUENCE, DarknessPathwaySpirits.BANSHEE_COST,
                Math.max(DarknessPathwaySpirits.BANSHEE_COOLDOWN, DarknessPathwaySpirits.BANSHEE_TICKS),
                DarknessPathwaySpirits.BANSHEE_RADIUS, false, DarknessPathwaySpirits::terrorBanshee, null);
        entry(5, "earthen_spirit", "Earthen Spirit", DarknessPathwaySpirits.EARTH_SEQUENCE, DarknessPathwaySpirits.EARTH_COST,
                DarknessPathwaySpirits.EARTH_COOLDOWN, DarknessPathwaySpirits.EARTH_RISE_RANGE, false,
                DarknessPathwaySpirits::earthenSpirit,
                (mob, target, sl) -> !DarknessPathway.isActive(mob, DarknessPathwaySpirits.EARTH_UNTIL)
                        && mob.distanceTo(target) > EARTH_RISE_MOB_FAR);
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.NORMAL).entry("earthen_rise").named("Earthen Spirit (rising)")
                .sequence(DarknessPathwaySpirits.EARTH_SEQUENCE).cooldown(EARTH_RISE_MOB_COOLDOWN)        // free
                .range(EARTH_RISE_MOB_FAR).weight(30)
                .when((mob, target, sl) -> DarknessPathway.isActive(mob, DarknessPathwaySpirits.EARTH_UNTIL))
                .cast(MobSpells.aimedEntry(DarknessPathwaySpirits::earthenSpirit)));
        entry(5, "command_spirits", "Command Spirits", DarknessPathwaySpirits.COMMAND_SEQUENCE, DarknessPathwaySpirits.COMMAND_COST,
                DarknessPathwaySpirits.COMMAND_COOLDOWN, 24.0, false, DarknessPathwaySpirits::commandSpirits,
                (mob, target, sl) -> Marionette.of(mob).size() < BeyonderMobRules.MAX_SUMMONS);

        // ---- key 6: the Nightwatcher wheel
        entry(6, "night_domain", "Night Domain", DarknessPathwayNightwatcher.DOMAIN_SEQUENCE, DarknessPathwayNightwatcher.DOMAIN_COST,
                DarknessPathwayNightwatcher.DOMAIN_COOLDOWN, DarknessPathwayNightwatcher.DOMAIN_RADIUS - 4.0, false,
                DarknessPathwayNightwatcher::nightDomain,
                (mob, target, sl) -> !Zone.isOpen(mob, DarknessPathwayNightwatcher.DOMAIN_ZONE));       // never to lift it
        entry(6, "hair_entanglement", "Hair Entanglement", DarknessPathwayNightwatcher.HAIR_SEQUENCE, DarknessPathwayNightwatcher.HAIR_COST,
                DarknessPathwayNightwatcher.HAIR_COOLDOWN, DarknessPathwayNightwatcher.HAIR_RANGE, true,
                DarknessPathwayNightwatcher::hairEntanglement, null);
        entry(6, "curse_of_misfortune", "Curse of Misfortune", DarknessPathwayNightwatcher.CURSE_SEQUENCE, DarknessPathwayNightwatcher.CURSE_COST,
                DarknessPathwayNightwatcher.CURSE_COOLDOWN, DarknessPathwayNightwatcher.CURSE_RANGE, true,
                DarknessPathwayNightwatcher::curseOfMisfortune, null);
        entry(6, "demonic_wolf", "Demonic Wolf Form", DarknessPathwayNightwatcher.WOLF_SEQUENCE, DarknessPathwayNightwatcher.WOLF_COST,
                DarknessPathwayNightwatcher.WOLF_COOLDOWN, 16.0, false, DarknessPathwayNightwatcher::demonicWolf,
                (mob, target, sl) -> !DarknessPathwayNightwatcher.isWolf(mob));                           // never to leave it

        // ---- key 7: the Darkness and Concealment wheel
        entry(7, "sword_of_darkness", "Sword of Darkness", DarknessPathwayDarkness.SWORD_SEQUENCE, DarknessPathwayDarkness.SWORD_COST,
                DarknessPathwayDarkness.SWORD_COOLDOWN, 12.0, false, DarknessPathwayDarkness::swordOfDarkness,
                (mob, target, sl) -> !ConjuredWeapon.isDrawn(mob, DarknessPathwayDarkness.SWORD));
        entry(7, "nightmare_world", "Nightmare World", DarknessPathwayDarkness.WORLD_SEQUENCE, DarknessPathwayDarkness.WORLD_COST,
                DarknessPathwayDarkness.WORLD_COOLDOWN, DarknessPathwayDarkness.WORLD_RADIUS - 4.0, false,
                DarknessPathwayDarkness::nightmareWorld,
                (mob, target, sl) -> !Dome.isRaised(mob, DarknessPathwayDarkness.WORLD_DOME));
        entry(7, "concealed_state", "Concealed State", DarknessPathwayDarkness.CONCEAL_SEQUENCE, DarknessPathwayDarkness.CONCEAL_COST,
                DarknessPathwayDarkness.CONCEAL_COOLDOWN, DarknessPathwayDarkness.CONCEAL_RANGE, true,
                DarknessPathwayDarkness::concealedState, null);
        entry(7, "secret_concealment", "Secret Concealment", DarknessPathwayDarkness.SECRET_SEQUENCE, DarknessPathwayDarkness.SECRET_COST,
                Math.max(DarknessPathwayDarkness.SECRET_COOLDOWN, DarknessPathwayDarkness.SECRET_TICKS), 24.0, false,
                DarknessPathwayDarkness::secretConcealment,
                (mob, target, sl) -> !Zone.isOpen(mob, DarknessPathwayDarkness.SECRET_ZONE));
        entry(7, "concealed_world", "Concealed World", DarknessPathwayDarkness.CW_SEQUENCE, DarknessPathwayDarkness.CW_COST,
                DarknessPathwayDarkness.CW_COOLDOWN, DarknessPathwayDarkness.CW_RADIUS - 2.0, false,
                DarknessPathwayDarkness::concealedWorld,
                (mob, target, sl) -> !Dome.isRaised(mob, DarknessPathwayDarkness.CW_DOME));
        entry(7, "mantle_of_darkness", "Mantle of Darkness", DarknessPathwayDarkness.MANTLE_SEQUENCE, DarknessPathwayDarkness.MANTLE_COST,
                DarknessPathwayDarkness.MANTLE_COOLDOWN, 12.0, false, DarknessPathwayDarkness::mantleOfDarkness,
                (mob, target, sl) -> !ConjuredWeapon.isDrawn(mob, DarknessPathwayDarkness.MANTLE));
        entry(7, "eternal_rest", "Eternal Rest", DarknessPathwayDarkness.REST_SEQUENCE, DarknessPathwayDarkness.REST_COST,
                DarknessPathwayDarkness.REST_COOLDOWN, DarknessPathwayDarkness.REST_RANGE, true, DarknessPathwayDarkness::eternalRest, null);
        entry(7, "destination_of_all_things", "Destination of All Things", DarknessPathwayDarkness.DESTINATION_SEQUENCE,
                DarknessPathwayDarkness.DESTINATION_COST, DarknessPathwayDarkness.DESTINATION_COOLDOWN,
                DarknessPathwayDarkness.DESTINATION_RANGE, true, DarknessPathwayDarkness::destination, null);
    }

    /** One wheel entry as an ability of its own (aimed at its target; a refusal spends nothing). */
    private static void entry(int key, String entry, String name, int sequence, int cost, int cooldown, double range,
                              boolean sight, MobSpells.Entry cast, MobAbility.When when) {
        MobAbility ability = MobAbility.of(DarknessPathway.PATHWAY, key, MobAbility.NORMAL).entry(entry).named(name)
                .sequence(sequence).cost(cost).cooldown(Math.max(100, cooldown))
                .range(range).cast(MobSpells.aimedEntry(cast));
        if (sight) ability.sight();
        if (when != null) ability.when(when);
        MobAbilities.register(ability);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Events {

        /** A Darkness mob: what a player's tick does for its casts (the limbs, spirits, wolf, darkness). */
        @SubscribeEvent
        public static void onDarknessPathwayMobTick(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
            if (!DarknessPathway.PATHWAY.equals(Beyonders.pathwayOf(mob))) return;
            DarknessPathway.limbsTick(mob, sl);
            DarknessPathwaySpirits.tick(mob, sl);
            DarknessPathwayNightwatcher.tick(mob, sl);
            DarknessPathwayDarkness.tick(mob, sl);
        }
    }
}
