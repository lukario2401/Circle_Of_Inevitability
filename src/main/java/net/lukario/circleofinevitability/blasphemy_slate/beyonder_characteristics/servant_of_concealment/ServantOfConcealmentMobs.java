package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.servant_of_concealment;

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
 * (status/ConjuredWeapon), its upkeeps (Demonic Wolf Form) come out of its own bar. ServantOfConcealmentMobs.Events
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
public final class ServantOfConcealmentMobs {

    private static final int SOOTHE_MOB_COOLDOWN = 600;
    private static final int EARTH_RISE_MOB_COOLDOWN = 60;
    private static final double EARTH_RISE_MOB_FAR = 6.0;       // it rises out of the earth once this close to its target

    private ServantOfConcealmentMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        String P = ServantOfConcealment.PATHWAY;

        // ---- key 2: the Midnight Poem wheel
        entry(2, "tranquilize", "Tranquilize", ServantOfConcealmentPoems.TRANQUILIZE_SEQUENCE, ServantOfConcealmentPoems.TRANQUILIZE_COST,
                ServantOfConcealmentPoems.TRANQUILIZE_COOLDOWN, ServantOfConcealmentPoems.TRANQUILIZE_LOOK, false,
                ServantOfConcealmentPoems::tranquilize, (mob, target, sl) -> !Spells.harmfulEffects(mob).isEmpty());
        entry(2, "lullaby", "Lullaby", ServantOfConcealmentPoems.LULLABY_SEQUENCE, ServantOfConcealmentPoems.LULLABY_COST,
                ServantOfConcealmentPoems.LULLABY_COOLDOWN, ServantOfConcealmentPoems.LULLABY_RANGE, true, ServantOfConcealmentPoems::lullaby, null);
        entry(2, "pacify", "Pacify", ServantOfConcealmentPoems.PACIFY_SEQUENCE, ServantOfConcealmentPoems.PACIFY_COST,
                ServantOfConcealmentPoems.PACIFY_COOLDOWN, ServantOfConcealmentPoems.PACIFY_RANGE, true, ServantOfConcealmentPoems::pacify, null);
        entry(2, "fear", "Fear", ServantOfConcealmentPoems.FEAR_SEQUENCE, ServantOfConcealmentPoems.FEAR_COST,
                ServantOfConcealmentPoems.FEAR_COOLDOWN, ServantOfConcealmentPoems.FEAR_RANGE, true, ServantOfConcealmentPoems::fear, null);
        entry(2, "agitating", "Agitating", ServantOfConcealmentPoems.AGITATE_SEQUENCE, ServantOfConcealmentPoems.AGITATE_COST,
                ServantOfConcealmentPoems.AGITATE_COOLDOWN, ServantOfConcealmentPoems.AGITATE_RANGE, true, ServantOfConcealmentPoems::agitating, null);

        // ---- key 3: Nightmare Limbs
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.NORMAL).named("Nightmare Limbs")
                .cost(ServantOfConcealment.LIMBS_COST)
                .cooldown(Math.max(ServantOfConcealment.LIMBS_COOLDOWN, ServantOfConcealment.LIMBS_TICKS + 100))
                .range(ServantOfConcealment.LIMBS_REACH + 2.0)
                .when((mob, target, sl) -> !ServantOfConcealment.isActive(mob, ServantOfConcealment.LIMBS_UNTIL))
                .cast(MobSpells.aimedCore(ServantOfConcealment::nightmareLimbs)));

        // ---- key 4: Requiem / Soothing Requiem
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.NORMAL)
                .cost(ServantOfConcealment.REQUIEM_COST)
                .cooldown(Math.max(ServantOfConcealment.REQUIEM_COOLDOWN, ServantOfConcealment.REQUIEM_TICKS + 100))
                .range(ServantOfConcealment.REQUIEM_RADIUS - 2.0)
                .cast(MobSpells.aimedCore(ServantOfConcealment::requiem)));
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.SNEAK).named("Soothing Requiem")
                .cost(ServantOfConcealment.SOOTHE_COST).cooldown(SOOTHE_MOB_COOLDOWN)
                .when((mob, target, sl) -> !Spells.harmfulEffects(mob).isEmpty()
                        || mob.getHealth() < mob.getMaxHealth() * 0.5f)
                .cast(MobSpells.aimedCore(ServantOfConcealment::soothingRequiem)));

        // ---- key 5: the Spirit Commanding wheel (Gale Spirit is a player's flight)
        entry(5, "terror_banshee", "Terror Banshee", ServantOfConcealmentSpirits.BANSHEE_SEQUENCE, ServantOfConcealmentSpirits.BANSHEE_COST,
                Math.max(ServantOfConcealmentSpirits.BANSHEE_COOLDOWN, ServantOfConcealmentSpirits.BANSHEE_TICKS),
                ServantOfConcealmentSpirits.BANSHEE_RADIUS, false, ServantOfConcealmentSpirits::terrorBanshee, null);
        entry(5, "earthen_spirit", "Earthen Spirit", ServantOfConcealmentSpirits.EARTH_SEQUENCE, ServantOfConcealmentSpirits.EARTH_COST,
                ServantOfConcealmentSpirits.EARTH_COOLDOWN, ServantOfConcealmentSpirits.EARTH_RISE_RANGE, false,
                ServantOfConcealmentSpirits::earthenSpirit,
                (mob, target, sl) -> !ServantOfConcealment.isActive(mob, ServantOfConcealmentSpirits.EARTH_UNTIL)
                        && mob.distanceTo(target) > EARTH_RISE_MOB_FAR);
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.NORMAL).entry("earthen_rise").named("Earthen Spirit (rising)")
                .sequence(ServantOfConcealmentSpirits.EARTH_SEQUENCE).cooldown(EARTH_RISE_MOB_COOLDOWN)        // free
                .range(EARTH_RISE_MOB_FAR).weight(30)
                .when((mob, target, sl) -> ServantOfConcealment.isActive(mob, ServantOfConcealmentSpirits.EARTH_UNTIL))
                .cast(MobSpells.aimedEntry(ServantOfConcealmentSpirits::earthenSpirit)));
        entry(5, "command_spirits", "Command Spirits", ServantOfConcealmentSpirits.COMMAND_SEQUENCE, ServantOfConcealmentSpirits.COMMAND_COST,
                ServantOfConcealmentSpirits.COMMAND_COOLDOWN, 24.0, false, ServantOfConcealmentSpirits::commandSpirits,
                (mob, target, sl) -> Marionette.of(mob).size() < BeyonderMobRules.MAX_SUMMONS);

        // ---- key 6: the Nightwatcher wheel
        entry(6, "night_domain", "Night Domain", ServantOfConcealmentNightwatcher.DOMAIN_SEQUENCE, ServantOfConcealmentNightwatcher.DOMAIN_COST,
                ServantOfConcealmentNightwatcher.DOMAIN_COOLDOWN, ServantOfConcealmentNightwatcher.DOMAIN_RADIUS - 4.0, false,
                ServantOfConcealmentNightwatcher::nightDomain,
                (mob, target, sl) -> !Zone.isOpen(mob, ServantOfConcealmentNightwatcher.DOMAIN_ZONE));       // never to lift it
        entry(6, "hair_entanglement", "Hair Entanglement", ServantOfConcealmentNightwatcher.HAIR_SEQUENCE, ServantOfConcealmentNightwatcher.HAIR_COST,
                ServantOfConcealmentNightwatcher.HAIR_COOLDOWN, ServantOfConcealmentNightwatcher.HAIR_RANGE, true,
                ServantOfConcealmentNightwatcher::hairEntanglement, null);
        entry(6, "curse_of_misfortune", "Curse of Misfortune", ServantOfConcealmentNightwatcher.CURSE_SEQUENCE, ServantOfConcealmentNightwatcher.CURSE_COST,
                ServantOfConcealmentNightwatcher.CURSE_COOLDOWN, ServantOfConcealmentNightwatcher.CURSE_RANGE, true,
                ServantOfConcealmentNightwatcher::curseOfMisfortune, null);
        entry(6, "demonic_wolf", "Demonic Wolf Form", ServantOfConcealmentNightwatcher.WOLF_SEQUENCE, ServantOfConcealmentNightwatcher.WOLF_COST,
                ServantOfConcealmentNightwatcher.WOLF_COOLDOWN, 16.0, false, ServantOfConcealmentNightwatcher::demonicWolf,
                (mob, target, sl) -> !ServantOfConcealmentNightwatcher.isWolf(mob));                           // never to leave it

        // ---- key 7: the Darkness and Concealment wheel
        entry(7, "sword_of_darkness", "Sword of Darkness", ServantOfConcealmentDarkness.SWORD_SEQUENCE, ServantOfConcealmentDarkness.SWORD_COST,
                ServantOfConcealmentDarkness.SWORD_COOLDOWN, 12.0, false, ServantOfConcealmentDarkness::swordOfDarkness,
                (mob, target, sl) -> !ConjuredWeapon.isDrawn(mob, ServantOfConcealmentDarkness.SWORD));
        entry(7, "nightmare_world", "Nightmare World", ServantOfConcealmentDarkness.WORLD_SEQUENCE, ServantOfConcealmentDarkness.WORLD_COST,
                ServantOfConcealmentDarkness.WORLD_COOLDOWN, ServantOfConcealmentDarkness.WORLD_RADIUS - 4.0, false,
                ServantOfConcealmentDarkness::nightmareWorld,
                (mob, target, sl) -> !Dome.isRaised(mob, ServantOfConcealmentDarkness.WORLD_DOME));
        entry(7, "concealed_state", "Concealed State", ServantOfConcealmentDarkness.CONCEAL_SEQUENCE, ServantOfConcealmentDarkness.CONCEAL_COST,
                ServantOfConcealmentDarkness.CONCEAL_COOLDOWN, ServantOfConcealmentDarkness.CONCEAL_RANGE, true,
                ServantOfConcealmentDarkness::concealedState, null);
        entry(7, "secret_concealment", "Secret Concealment", ServantOfConcealmentDarkness.SECRET_SEQUENCE, ServantOfConcealmentDarkness.SECRET_COST,
                Math.max(ServantOfConcealmentDarkness.SECRET_COOLDOWN, ServantOfConcealmentDarkness.SECRET_TICKS), 24.0, false,
                ServantOfConcealmentDarkness::secretConcealment,
                (mob, target, sl) -> !Zone.isOpen(mob, ServantOfConcealmentDarkness.SECRET_ZONE));
        entry(7, "concealed_world", "Concealed World", ServantOfConcealmentDarkness.CW_SEQUENCE, ServantOfConcealmentDarkness.CW_COST,
                ServantOfConcealmentDarkness.CW_COOLDOWN, ServantOfConcealmentDarkness.CW_RADIUS - 2.0, false,
                ServantOfConcealmentDarkness::concealedWorld,
                (mob, target, sl) -> !Dome.isRaised(mob, ServantOfConcealmentDarkness.CW_DOME));
        entry(7, "mantle_of_darkness", "Mantle of Darkness", ServantOfConcealmentDarkness.MANTLE_SEQUENCE, ServantOfConcealmentDarkness.MANTLE_COST,
                ServantOfConcealmentDarkness.MANTLE_COOLDOWN, 12.0, false, ServantOfConcealmentDarkness::mantleOfDarkness,
                (mob, target, sl) -> !ConjuredWeapon.isDrawn(mob, ServantOfConcealmentDarkness.MANTLE));
        entry(7, "eternal_rest", "Eternal Rest", ServantOfConcealmentDarkness.REST_SEQUENCE, ServantOfConcealmentDarkness.REST_COST,
                ServantOfConcealmentDarkness.REST_COOLDOWN, ServantOfConcealmentDarkness.REST_RANGE, true, ServantOfConcealmentDarkness::eternalRest, null);
        entry(7, "destination_of_all_things", "Destination of All Things", ServantOfConcealmentDarkness.DESTINATION_SEQUENCE,
                ServantOfConcealmentDarkness.DESTINATION_COST, ServantOfConcealmentDarkness.DESTINATION_COOLDOWN,
                ServantOfConcealmentDarkness.DESTINATION_RANGE, true, ServantOfConcealmentDarkness::destination, null);
    }

    /** One wheel entry as an ability of its own (aimed at its target; a refusal spends nothing). */
    private static void entry(int key, String entry, String name, int sequence, int cost, int cooldown, double range,
                              boolean sight, MobSpells.Entry cast, MobAbility.When when) {
        MobAbility ability = MobAbility.of(ServantOfConcealment.PATHWAY, key, MobAbility.NORMAL).entry(entry).named(name)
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
        public static void onServantOfConcealmentMobTick(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
            if (!ServantOfConcealment.PATHWAY.equals(Beyonders.pathwayOf(mob))) return;
            ServantOfConcealment.limbsTick(mob, sl);
            ServantOfConcealmentSpirits.tick(mob, sl);
            ServantOfConcealmentNightwatcher.tick(mob, sl);
            ServantOfConcealmentDarkness.tick(mob, sl);
        }
    }
}
