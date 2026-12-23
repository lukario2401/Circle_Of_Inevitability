package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathwayFx.Bribe;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Black Emperor abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * The Black Emperor's abilities are written for any caster (its caster a LivingEntity, its aim the caster's facing), so a mob
 * casts the code a player does: the wheel entries through MobSpells.aimedEntry, the keys' parts (verdict, brainwash,
 * bruteForce, ironWill, distortShot / distortIntent, seal / gate, paces, disorder / unbind) once the mob has paid. Its
 * marks are its own (BlackEmperorPathwayMarks), its mausoleums stand for it (and bring it back once), and Sequence Might
 * and the mausoleums' bonus count on its blows and the blows it takes, as for a player. BlackEmperorPathwayMobs.Events
 * keeps its casts going as a player's tick does.
 *
 *   1  Verdict (9), Brainwash (9, sneak)
 *   2  Brute Force (8), Iron Will (8, sneak: when something is wrong with it)
 *   3  Bribe (7): Weaken, Charm, Arrogance, Connect, Coin Shot (an actual Bribe when it holds gold or an emerald)
 *   4  Distort (6: a projectile turned back, or the target's intent; a shell flipped from 2), Seal (6, sneak; a gate
 *      from 4)
 *   5  Paces (5: toward a target far off), Disorder (5, sneak; it frees itself when held)
 *   6  The Fallen (8): Raise Mausoleum, Corrosion (6), Step (6), Majesty (5), Bestowment (4), Exploit (4: strips its
 *      target's states), Magnify (4), Mausoleum Salvo (4), Mausoleum Blast (4)
 *   7  Sovereign (6): Ruin, Frenzy (3), Entropy (2), Abolition (1), Exile (1), Inversion (0), Coronation (0), Decree (0)
 *
 * Simplified: Exploit only strips (hanging in the air and stretching a state are a player's flight). A mob pays what an
 * ability costs: Connect's half price and the recast rules are a player's.
 */
public final class BlackEmperorPathwayMobs {

    private static final int VERDICT_MOB_COOLDOWN = 80;
    private static final int BRAINWASH_MOB_COOLDOWN = 400;
    private static final int BRUTE_MOB_COOLDOWN = 100;
    private static final int IRON_MOB_COOLDOWN = 400;
    private static final int DISTORT_MOB_COOLDOWN = 200;
    private static final int SEAL_MOB_COOLDOWN = 600;
    private static final int PACES_MOB_COOLDOWN = 240;
    private static final int DISORDER_MOB_COOLDOWN = 240;
    private static final double PACES_MOB_FAR = 8.0;            // it strides toward a target further than this

    private BlackEmperorPathwayMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        String P = BlackEmperorPathway.PATHWAY;

        // ---- key 1: Verdict / Brainwash
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.NORMAL)
                .cost(BlackEmperorPathway.VERDICT_COST).cooldown(VERDICT_MOB_COOLDOWN).weight(14)
                .range(BlackEmperorPathway.VERDICT_RANGE).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    BlackEmperorPathway.verdict(mob, sl, target);
                    return true;
                }));
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.SNEAK).named("Brainwash")
                .cost(BlackEmperorPathway.BRAINWASH_COST).cooldown(BRAINWASH_MOB_COOLDOWN)
                .range(BlackEmperorPathway.BRAINWASH_RANGE).sight()
                .when((mob, target, sl) -> target.getMaxHealth() <= BlackEmperorPathway.BOSS_HEALTH)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    BlackEmperorPathway.brainwash(mob, sl, target);
                    return true;
                }));

        // ---- key 2: Brute Force / Iron Will
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.NORMAL)
                .cost(BlackEmperorPathway.BRUTE_COST).cooldown(BRUTE_MOB_COOLDOWN).weight(14)
                .range(BlackEmperorPathway.BRUTE_REACH).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    BlackEmperorPathway.bruteForce(mob, sl, target, BlackEmperorPathway.range(mob, BlackEmperorPathway.BRUTE_REACH));
                    return true;
                }));
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.SNEAK).named("Iron Will")
                .cost(BlackEmperorPathway.IRON_COST).cooldown(IRON_MOB_COOLDOWN)
                .when((mob, target, sl) -> !Spells.harmfulEffects(mob).isEmpty())
                .cast(MobSpells.aimedCore(BlackEmperorPathway::ironWill)));

        // ---- key 3: the Bribe wheel
        entry(3, "weaken", "Weaken", BlackEmperorPathwayBribes.BRIBE_SEQUENCE, BlackEmperorPathwayBribes.WEAKEN_COST,
                BlackEmperorPathwayBribes.WEAKEN_COOLDOWN, BlackEmperorPathwayBribes.BRIBE_RANGE, true,
                (mob, sl) -> BlackEmperorPathwayBribes.bribe(mob, sl, Bribe.WEAKEN), null);
        entry(3, "charm", "Charm", BlackEmperorPathwayBribes.BRIBE_SEQUENCE, BlackEmperorPathwayBribes.CHARM_COST,
                BlackEmperorPathwayBribes.CHARM_COOLDOWN, BlackEmperorPathwayBribes.BRIBE_RANGE, true,
                (mob, sl) -> BlackEmperorPathwayBribes.bribe(mob, sl, Bribe.CHARM),
                (mob, target, sl) -> target.getMaxHealth() <= BlackEmperorPathway.BOSS_HEALTH);
        entry(3, "arrogance", "Arrogance", BlackEmperorPathwayBribes.BRIBE_SEQUENCE, BlackEmperorPathwayBribes.ARROGANCE_COST,
                BlackEmperorPathwayBribes.ARROGANCE_COOLDOWN, BlackEmperorPathwayBribes.BRIBE_RANGE, true,
                (mob, sl) -> BlackEmperorPathwayBribes.bribe(mob, sl, Bribe.ARROGANCE), null);
        entry(3, "connect", "Connect", BlackEmperorPathwayBribes.BRIBE_SEQUENCE, BlackEmperorPathwayBribes.CONNECT_COST,
                Math.max(BlackEmperorPathwayBribes.CONNECT_COOLDOWN, BlackEmperorPathwayBribes.CONNECT_TICKS), BlackEmperorPathwayBribes.CONNECT_RANGE,
                true, BlackEmperorPathwayBribes::connect, null);
        entry(3, "coin_shot", "Coin Shot", BlackEmperorPathwayBribes.BRIBE_SEQUENCE, BlackEmperorPathwayBribes.COIN_COST,
                BlackEmperorPathwayBribes.COIN_COOLDOWN, BlackEmperorPathwayBribes.COIN_RANGE, true, BlackEmperorPathwayBribes::coinShot, null);

        // ---- key 4: Distort / Seal (a gate from Earl of the Fallen)
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.NORMAL)
                .cost(BlackEmperorPathway.DISTORT_COST).cooldown(DISTORT_MOB_COOLDOWN)
                .range(BlackEmperorPathway.DISTORT_RANGE).sight()
                .cast(BlackEmperorPathwayMobs::distort));
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.SNEAK).named("Seal")
                .cost(BlackEmperorPathway.SEAL_COST)
                .cooldown(Math.max(SEAL_MOB_COOLDOWN, BlackEmperorPathway.SEAL_TICKS + 200))
                .range(BlackEmperorPathway.SEAL_RADIUS)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    if (Beyonder.hasSequence(mob, BlackEmperorPathway.GATE_SEQUENCE)) {
                        Vec3 middle = BlackEmperorPathway.gateSpot(mob, sl);
                        if (middle == null) return false;
                        BlackEmperorPathway.gate(mob, sl, middle);
                    } else {
                        BlackEmperorPathway.seal(mob, sl);
                    }
                    return true;
                }));

        // ---- key 5: Paces (normal) / Disorder (sneak), as the key has them
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.NORMAL).named("Paces")
                .cost(BlackEmperorPathway.PACES_COST).cooldown(PACES_MOB_COOLDOWN)
                .range(BlackEmperorPathway.PACES_RANGE).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > PACES_MOB_FAR && !BlackEmperorPathway.isHeld(mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    double range = BlackEmperorPathway.range(mob, Beyonder.hasSequence(mob, BlackEmperorPathway.PACES_EARL_SEQUENCE)
                            ? BlackEmperorPathway.PACES_EARL_RANGE : BlackEmperorPathway.PACES_RANGE);
                    Vec3 to = Spells.blinkSpot(mob, sl, Math.min(range, mob.distanceTo(target)));
                    if (to == null) return false;
                    BlackEmperorPathway.paces(mob, sl, to);
                    return true;
                }));
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.SNEAK).named("Disorder")
                .cost(BlackEmperorPathway.DISORDER_COST).cooldown(DISORDER_MOB_COOLDOWN)
                .range(BlackEmperorPathway.DISORDER_RANGE).sight()
                .cast((mob, target, sl) -> {
                    if (BlackEmperorPathway.isHeld(mob)) {
                        BlackEmperorPathway.unbind(mob, sl);
                        return true;
                    }
                    MobSpells.face(mob, target);
                    BlackEmperorPathway.disorder(mob, sl, target, BlackEmperorPathway.duration(mob, BlackEmperorPathway.DISORDER_TICKS));
                    BlackEmperorPathway.untouchable(mob, sl);
                    return true;
                }));

        // ---- key 6: the Fallen wheel
        entry(6, "raise_mausoleum", "Raise Mausoleum", BlackEmperorPathwayFallen.RAISE_SEQUENCE, BlackEmperorPathwayFallen.RAISE_COST,
                600, BlackEmperorPathwayFallen.RAISE_RANGE + 8.0, false, BlackEmperorPathwayFallen::raiseMausoleum,
                (mob, target, sl) -> BlackEmperorPathwayMausoleums.count(mob) < 3);                // a few, not all nine
        entry(6, "corrosion", "Corrosion", BlackEmperorPathwayFallen.CORROSION_SEQUENCE, BlackEmperorPathwayFallen.CORROSION_COST,
                BlackEmperorPathwayFallen.CORROSION_COOLDOWN, BlackEmperorPathwayFallen.CORROSION_RADIUS, false, BlackEmperorPathwayFallen::corrosion, null);
        entry(6, "step", "Step", BlackEmperorPathwayFallen.STEP_SEQUENCE, BlackEmperorPathwayFallen.STEP_COST,
                Math.max(200, BlackEmperorPathwayFallen.STEP_COOLDOWN), BlackEmperorPathwayFallen.STEP_RANGE, false, BlackEmperorPathwayFallen::step,
                (mob, target, sl) -> BlackEmperorPathwayMausoleums.count(mob) > 0 && mob.getHealth() < mob.getMaxHealth() * 0.4f);
        entry(6, "majesty", "Majesty", BlackEmperorPathwayFallen.MAJESTY_SEQUENCE, BlackEmperorPathwayFallen.MAJESTY_COST,
                BlackEmperorPathwayFallen.MAJESTY_COOLDOWN, BlackEmperorPathwayFallen.MAJESTY_RADIUS, false, BlackEmperorPathwayFallen::majesty, null);
        entry(6, "bestowment", "Bestowment", BlackEmperorPathwayFallen.BESTOW_SEQUENCE, BlackEmperorPathwayFallen.BESTOW_COST,
                BlackEmperorPathwayFallen.BESTOW_COOLDOWN, BlackEmperorPathwayFallen.BESTOW_RANGE, true, BlackEmperorPathwayFallen::bestowment, null);
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.NORMAL).entry("exploit").named("Exploit")
                .sequence(BlackEmperorPathwayFallen.EXPLOIT_SEQUENCE).cost(BlackEmperorPathwayFallen.EXPLOIT_COST)
                .cooldown(BlackEmperorPathwayFallen.EXPLOIT_COOLDOWN)
                .range(BlackEmperorPathwayFallen.STRIP_RANGE).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    BlackEmperorPathwayFallen.strip(mob, sl, target);
                    return true;
                }));
        entry(6, "magnify", "Magnify", BlackEmperorPathwayFallen.MAGNIFY_SEQUENCE, BlackEmperorPathwayFallen.MAGNIFY_COST,
                Math.max(BlackEmperorPathwayFallen.MAGNIFY_COOLDOWN, BlackEmperorPathwayFallen.MAGNIFY_TICKS), 8.0, false,
                BlackEmperorPathwayFallen::magnify, null);
        entry(6, "mausoleum_salvo", "Mausoleum Salvo", BlackEmperorPathwayFallen.SALVO_SEQUENCE, BlackEmperorPathwayFallen.SALVO_COST,
                BlackEmperorPathwayFallen.SALVO_COOLDOWN, BlackEmperorPathwayFallen.SALVO_RANGE, true, BlackEmperorPathwayFallen::salvo,
                (mob, target, sl) -> BlackEmperorPathwayMausoleums.count(mob) > 0);
        entry(6, "mausoleum_blast", "Mausoleum Blast", BlackEmperorPathwayFallen.BLAST_SEQUENCE, BlackEmperorPathwayFallen.BLAST_COST,
                BlackEmperorPathwayFallen.BLAST_COOLDOWN, BlackEmperorPathwayFallen.BLAST_REACH, false, BlackEmperorPathwayFallen::blast,
                (mob, target, sl) -> BlackEmperorPathwayMausoleums.count(mob) > 0);

        // ---- key 7: the Sovereign wheel
        entry(7, "ruin", "Ruin", BlackEmperorPathwaySovereign.RUIN_SEQUENCE, BlackEmperorPathwaySovereign.RUIN_COST,
                BlackEmperorPathwaySovereign.RUIN_COOLDOWN, BlackEmperorPathwaySovereign.RUIN_RANGE, true, BlackEmperorPathwaySovereign::ruin, null);
        entry(7, "frenzy", "Frenzy", BlackEmperorPathwaySovereign.FRENZY_SEQUENCE, BlackEmperorPathwaySovereign.FRENZY_COST,
                BlackEmperorPathwaySovereign.FRENZY_COOLDOWN, BlackEmperorPathwaySovereign.FRENZY_RANGE, false, BlackEmperorPathwaySovereign::frenzy, null);
        entry(7, "entropy", "Entropy", BlackEmperorPathwaySovereign.ENTROPY_SEQUENCE, BlackEmperorPathwaySovereign.ENTROPY_COST,
                Math.max(BlackEmperorPathwaySovereign.ENTROPY_COOLDOWN, BlackEmperorPathwaySovereign.ENTROPY_TICKS), BlackEmperorPathwaySovereign.ENTROPY_RANGE,
                true, BlackEmperorPathwaySovereign::entropy, null);
        entry(7, "abolition", "Abolition", BlackEmperorPathwaySovereign.ABOLITION_SEQUENCE, BlackEmperorPathwaySovereign.ABOLITION_COST,
                Math.max(BlackEmperorPathwaySovereign.ABOLITION_COOLDOWN, BlackEmperorPathwaySovereign.ABOLITION_TICKS + 200),
                BlackEmperorPathwaySovereign.ABOLITION_RADIUS - 2.0, false, BlackEmperorPathwaySovereign::abolition,
                (mob, target, sl) -> !Dome.isRaised(mob, BlackEmperorPathwaySovereign.ABOLITION_DOME));   // never to close it
        entry(7, "exile", "Exile", BlackEmperorPathwaySovereign.EXILE_SEQUENCE, BlackEmperorPathwaySovereign.EXILE_COST,
                BlackEmperorPathwaySovereign.EXILE_COOLDOWN, BlackEmperorPathwaySovereign.EXILE_RANGE, true, BlackEmperorPathwaySovereign::exile, null);
        entry(7, "inversion", "Inversion", BlackEmperorPathwaySovereign.INVERSION_SEQUENCE, BlackEmperorPathwaySovereign.INVERSION_COST,
                Math.max(BlackEmperorPathwaySovereign.INVERSION_COOLDOWN, BlackEmperorPathwaySovereign.INVERSION_TICKS),
                BlackEmperorPathwaySovereign.INVERSION_RADIUS - 4.0, false, BlackEmperorPathwaySovereign::inversion, null);
        entry(7, "coronation", "Coronation", BlackEmperorPathwaySovereign.CORONATION_SEQUENCE, BlackEmperorPathwaySovereign.CORONATION_COST,
                Math.max(BlackEmperorPathwaySovereign.CORONATION_COOLDOWN, BlackEmperorPathwaySovereign.CORONATION_TICKS), 16.0, false,
                BlackEmperorPathwaySovereign::coronation,
                (mob, target, sl) -> !BlackEmperorPathwaySovereign.isCrowned(mob) && BlackEmperorPathwayMausoleums.count(mob) > 0);
        entry(7, "decree", "Decree", BlackEmperorPathwaySovereign.DECREE_SEQUENCE, BlackEmperorPathwaySovereign.DECREE_COST,
                BlackEmperorPathwaySovereign.DECREE_COOLDOWN, BlackEmperorPathwaySovereign.DECREE_RANGE, true, BlackEmperorPathwaySovereign::decree, null);
    }

    /** One wheel entry as an ability of its own (aimed at its target; a refusal spends nothing). */
    private static void entry(int key, String entry, String name, int sequence, int cost, int cooldown, double range,
                              boolean sight, MobSpells.Entry cast, MobAbility.When when) {
        MobAbility ability = MobAbility.of(BlackEmperorPathway.PATHWAY, key, MobAbility.NORMAL).entry(entry).named(name)
                .sequence(sequence).cost(cost).cooldown(Math.max(100, cooldown))
                .range(range).cast(MobSpells.aimedEntry(cast));
        if (sight) ability.sight();
        if (when != null) ability.when(when);
        MobAbilities.register(ability);
    }

    /** Distort: a projectile near its line of sight is turned back; else a shell is flipped (2); else its target's intent. */
    private static boolean distort(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        double range = BlackEmperorPathway.range(mob, BlackEmperorPathway.DISTORT_RANGE);
        Projectile shot = BlackEmperorPathway.aimedProjectile(mob, sl, range);
        if (shot != null) {
            BlackEmperorPathway.distortShot(mob, sl, shot);
            return true;
        }
        if (Beyonder.hasSequence(mob, BlackEmperorPathway.FLIP_SEQUENCE)) {
            Dome.Raised shell = BlackEmperorPathway.aimedShell(mob, sl, range);
            if (shell != null) {
                Dome.flip(shell.owner(), shell.name());
                BlackEmperorPathwayFx.shellFlip(sl, shell.center(), shell.radius());
                return true;
            }
        }
        BlackEmperorPathway.distortIntent(mob, sl, target);
        return true;
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Events {

        /** A Black Emperor mob: what a player's tick does for its casts (Unbound, its orders and mausoleums). */
        @SubscribeEvent
        public static void onBlackEmperorPathwayMobTick(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
            if (!BlackEmperorPathway.PATHWAY.equals(Beyonders.pathwayOf(mob))) return;
            if (BlackEmperorPathway.isActive(mob, BlackEmperorPathway.UNBOUND_UNTIL)) BlackEmperorPathway.shakeHolds(mob);
            if (mob.tickCount % 20 == 0) {
                BlackEmperorPathwayOrders.tick(mob);
                BlackEmperorPathwayMausoleums.ownerTick(mob, sl);
            }
        }
    }
}
