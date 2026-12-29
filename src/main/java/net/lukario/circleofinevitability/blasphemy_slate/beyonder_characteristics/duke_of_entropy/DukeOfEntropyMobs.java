package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropyFx.Bribe;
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
 * Duke Of Entropy abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * The Duke Of Entropy's abilities are written for any caster (its caster a LivingEntity, its aim the caster's facing), so a mob
 * casts the code a player does: the wheel entries through MobSpells.aimedEntry, the keys' parts (verdict, brainwash,
 * bruteForce, ironWill, distortShot / distortIntent, seal / gate, paces, disorder / unbind) once the mob has paid. Its
 * marks are its own (DukeOfEntropyMarks), its mausoleums stand for it (and bring it back once), and Sequence Might
 * and the mausoleums' bonus count on its blows and the blows it takes, as for a player. DukeOfEntropyMobs.Events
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
public final class DukeOfEntropyMobs {

    private static final int VERDICT_MOB_COOLDOWN = 80;
    private static final int BRAINWASH_MOB_COOLDOWN = 400;
    private static final int BRUTE_MOB_COOLDOWN = 100;
    private static final int IRON_MOB_COOLDOWN = 400;
    private static final int DISTORT_MOB_COOLDOWN = 200;
    private static final int SEAL_MOB_COOLDOWN = 600;
    private static final int PACES_MOB_COOLDOWN = 240;
    private static final int DISORDER_MOB_COOLDOWN = 240;
    private static final double PACES_MOB_FAR = 8.0;            // it strides toward a target further than this

    private DukeOfEntropyMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        String P = DukeOfEntropy.PATHWAY;

        // ---- key 1: Verdict / Brainwash
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.NORMAL)
                .cost(DukeOfEntropy.VERDICT_COST).cooldown(VERDICT_MOB_COOLDOWN).weight(14)
                .range(DukeOfEntropy.VERDICT_RANGE).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    DukeOfEntropy.verdict(mob, sl, target);
                    return true;
                }));
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.SNEAK).named("Brainwash")
                .cost(DukeOfEntropy.BRAINWASH_COST).cooldown(BRAINWASH_MOB_COOLDOWN)
                .range(DukeOfEntropy.BRAINWASH_RANGE).sight()
                .when((mob, target, sl) -> target.getMaxHealth() <= DukeOfEntropy.BOSS_HEALTH)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    DukeOfEntropy.brainwash(mob, sl, target);
                    return true;
                }));

        // ---- key 2: Brute Force / Iron Will
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.NORMAL)
                .cost(DukeOfEntropy.BRUTE_COST).cooldown(BRUTE_MOB_COOLDOWN).weight(14)
                .range(DukeOfEntropy.BRUTE_REACH).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    DukeOfEntropy.bruteForce(mob, sl, target, DukeOfEntropy.range(mob, DukeOfEntropy.BRUTE_REACH));
                    return true;
                }));
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.SNEAK).named("Iron Will")
                .cost(DukeOfEntropy.IRON_COST).cooldown(IRON_MOB_COOLDOWN)
                .when((mob, target, sl) -> !Spells.harmfulEffects(mob).isEmpty())
                .cast(MobSpells.aimedCore(DukeOfEntropy::ironWill)));

        // ---- key 3: the Bribe wheel
        entry(3, "weaken", "Weaken", DukeOfEntropyBribes.BRIBE_SEQUENCE, DukeOfEntropyBribes.WEAKEN_COST,
                DukeOfEntropyBribes.WEAKEN_COOLDOWN, DukeOfEntropyBribes.BRIBE_RANGE, true,
                (mob, sl) -> DukeOfEntropyBribes.bribe(mob, sl, Bribe.WEAKEN), null);
        entry(3, "charm", "Charm", DukeOfEntropyBribes.BRIBE_SEQUENCE, DukeOfEntropyBribes.CHARM_COST,
                DukeOfEntropyBribes.CHARM_COOLDOWN, DukeOfEntropyBribes.BRIBE_RANGE, true,
                (mob, sl) -> DukeOfEntropyBribes.bribe(mob, sl, Bribe.CHARM),
                (mob, target, sl) -> target.getMaxHealth() <= DukeOfEntropy.BOSS_HEALTH);
        entry(3, "arrogance", "Arrogance", DukeOfEntropyBribes.BRIBE_SEQUENCE, DukeOfEntropyBribes.ARROGANCE_COST,
                DukeOfEntropyBribes.ARROGANCE_COOLDOWN, DukeOfEntropyBribes.BRIBE_RANGE, true,
                (mob, sl) -> DukeOfEntropyBribes.bribe(mob, sl, Bribe.ARROGANCE), null);
        entry(3, "connect", "Connect", DukeOfEntropyBribes.BRIBE_SEQUENCE, DukeOfEntropyBribes.CONNECT_COST,
                Math.max(DukeOfEntropyBribes.CONNECT_COOLDOWN, DukeOfEntropyBribes.CONNECT_TICKS), DukeOfEntropyBribes.CONNECT_RANGE,
                true, DukeOfEntropyBribes::connect, null);
        entry(3, "coin_shot", "Coin Shot", DukeOfEntropyBribes.BRIBE_SEQUENCE, DukeOfEntropyBribes.COIN_COST,
                DukeOfEntropyBribes.COIN_COOLDOWN, DukeOfEntropyBribes.COIN_RANGE, true, DukeOfEntropyBribes::coinShot, null);

        // ---- key 4: Distort / Seal (a gate from Earl of the Fallen)
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.NORMAL)
                .cost(DukeOfEntropy.DISTORT_COST).cooldown(DISTORT_MOB_COOLDOWN)
                .range(DukeOfEntropy.DISTORT_RANGE).sight()
                .cast(DukeOfEntropyMobs::distort));
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.SNEAK).named("Seal")
                .cost(DukeOfEntropy.SEAL_COST)
                .cooldown(Math.max(SEAL_MOB_COOLDOWN, DukeOfEntropy.SEAL_TICKS + 200))
                .range(DukeOfEntropy.SEAL_RADIUS)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    if (Beyonder.hasSequence(mob, DukeOfEntropy.GATE_SEQUENCE)) {
                        Vec3 middle = DukeOfEntropy.gateSpot(mob, sl);
                        if (middle == null) return false;
                        DukeOfEntropy.gate(mob, sl, middle);
                    } else {
                        DukeOfEntropy.seal(mob, sl);
                    }
                    return true;
                }));

        // ---- key 5: Paces (normal) / Disorder (sneak), as the key has them
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.NORMAL).named("Paces")
                .cost(DukeOfEntropy.PACES_COST).cooldown(PACES_MOB_COOLDOWN)
                .range(DukeOfEntropy.PACES_RANGE).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > PACES_MOB_FAR && !DukeOfEntropy.isHeld(mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    double range = DukeOfEntropy.range(mob, Beyonder.hasSequence(mob, DukeOfEntropy.PACES_EARL_SEQUENCE)
                            ? DukeOfEntropy.PACES_EARL_RANGE : DukeOfEntropy.PACES_RANGE);
                    Vec3 to = Spells.blinkSpot(mob, sl, Math.min(range, mob.distanceTo(target)));
                    if (to == null) return false;
                    DukeOfEntropy.paces(mob, sl, to);
                    return true;
                }));
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.SNEAK).named("Disorder")
                .cost(DukeOfEntropy.DISORDER_COST).cooldown(DISORDER_MOB_COOLDOWN)
                .range(DukeOfEntropy.DISORDER_RANGE).sight()
                .cast((mob, target, sl) -> {
                    if (DukeOfEntropy.isHeld(mob)) {
                        DukeOfEntropy.unbind(mob, sl);
                        return true;
                    }
                    MobSpells.face(mob, target);
                    DukeOfEntropy.disorder(mob, sl, target, DukeOfEntropy.duration(mob, DukeOfEntropy.DISORDER_TICKS));
                    DukeOfEntropy.untouchable(mob, sl);
                    return true;
                }));

        // ---- key 6: the Fallen wheel
        entry(6, "raise_mausoleum", "Raise Mausoleum", DukeOfEntropyFallen.RAISE_SEQUENCE, DukeOfEntropyFallen.RAISE_COST,
                600, DukeOfEntropyFallen.RAISE_RANGE + 8.0, false, DukeOfEntropyFallen::raiseMausoleum,
                (mob, target, sl) -> DukeOfEntropyMausoleums.count(mob) < 3);                // a few, not all nine
        entry(6, "corrosion", "Corrosion", DukeOfEntropyFallen.CORROSION_SEQUENCE, DukeOfEntropyFallen.CORROSION_COST,
                DukeOfEntropyFallen.CORROSION_COOLDOWN, DukeOfEntropyFallen.CORROSION_RADIUS, false, DukeOfEntropyFallen::corrosion, null);
        entry(6, "step", "Step", DukeOfEntropyFallen.STEP_SEQUENCE, DukeOfEntropyFallen.STEP_COST,
                Math.max(200, DukeOfEntropyFallen.STEP_COOLDOWN), DukeOfEntropyFallen.STEP_RANGE, false, DukeOfEntropyFallen::step,
                (mob, target, sl) -> DukeOfEntropyMausoleums.count(mob) > 0 && mob.getHealth() < mob.getMaxHealth() * 0.4f);
        entry(6, "majesty", "Majesty", DukeOfEntropyFallen.MAJESTY_SEQUENCE, DukeOfEntropyFallen.MAJESTY_COST,
                DukeOfEntropyFallen.MAJESTY_COOLDOWN, DukeOfEntropyFallen.MAJESTY_RADIUS, false, DukeOfEntropyFallen::majesty, null);
        entry(6, "bestowment", "Bestowment", DukeOfEntropyFallen.BESTOW_SEQUENCE, DukeOfEntropyFallen.BESTOW_COST,
                DukeOfEntropyFallen.BESTOW_COOLDOWN, DukeOfEntropyFallen.BESTOW_RANGE, true, DukeOfEntropyFallen::bestowment, null);
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.NORMAL).entry("exploit").named("Exploit")
                .sequence(DukeOfEntropyFallen.EXPLOIT_SEQUENCE).cost(DukeOfEntropyFallen.EXPLOIT_COST)
                .cooldown(DukeOfEntropyFallen.EXPLOIT_COOLDOWN)
                .range(DukeOfEntropyFallen.STRIP_RANGE).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    DukeOfEntropyFallen.strip(mob, sl, target);
                    return true;
                }));
        entry(6, "magnify", "Magnify", DukeOfEntropyFallen.MAGNIFY_SEQUENCE, DukeOfEntropyFallen.MAGNIFY_COST,
                Math.max(DukeOfEntropyFallen.MAGNIFY_COOLDOWN, DukeOfEntropyFallen.MAGNIFY_TICKS), 8.0, false,
                DukeOfEntropyFallen::magnify, null);
        entry(6, "mausoleum_salvo", "Mausoleum Salvo", DukeOfEntropyFallen.SALVO_SEQUENCE, DukeOfEntropyFallen.SALVO_COST,
                DukeOfEntropyFallen.SALVO_COOLDOWN, DukeOfEntropyFallen.SALVO_RANGE, true, DukeOfEntropyFallen::salvo,
                (mob, target, sl) -> DukeOfEntropyMausoleums.count(mob) > 0);
        entry(6, "mausoleum_blast", "Mausoleum Blast", DukeOfEntropyFallen.BLAST_SEQUENCE, DukeOfEntropyFallen.BLAST_COST,
                DukeOfEntropyFallen.BLAST_COOLDOWN, DukeOfEntropyFallen.BLAST_REACH, false, DukeOfEntropyFallen::blast,
                (mob, target, sl) -> DukeOfEntropyMausoleums.count(mob) > 0);

        // ---- key 7: the Sovereign wheel
        entry(7, "ruin", "Ruin", DukeOfEntropySovereign.RUIN_SEQUENCE, DukeOfEntropySovereign.RUIN_COST,
                DukeOfEntropySovereign.RUIN_COOLDOWN, DukeOfEntropySovereign.RUIN_RANGE, true, DukeOfEntropySovereign::ruin, null);
        entry(7, "frenzy", "Frenzy", DukeOfEntropySovereign.FRENZY_SEQUENCE, DukeOfEntropySovereign.FRENZY_COST,
                DukeOfEntropySovereign.FRENZY_COOLDOWN, DukeOfEntropySovereign.FRENZY_RANGE, false, DukeOfEntropySovereign::frenzy, null);
        entry(7, "entropy", "Entropy", DukeOfEntropySovereign.ENTROPY_SEQUENCE, DukeOfEntropySovereign.ENTROPY_COST,
                Math.max(DukeOfEntropySovereign.ENTROPY_COOLDOWN, DukeOfEntropySovereign.ENTROPY_TICKS), DukeOfEntropySovereign.ENTROPY_RANGE,
                true, DukeOfEntropySovereign::entropy, null);
        entry(7, "abolition", "Abolition", DukeOfEntropySovereign.ABOLITION_SEQUENCE, DukeOfEntropySovereign.ABOLITION_COST,
                Math.max(DukeOfEntropySovereign.ABOLITION_COOLDOWN, DukeOfEntropySovereign.ABOLITION_TICKS + 200),
                DukeOfEntropySovereign.ABOLITION_RADIUS - 2.0, false, DukeOfEntropySovereign::abolition,
                (mob, target, sl) -> !Dome.isRaised(mob, DukeOfEntropySovereign.ABOLITION_DOME));   // never to close it
        entry(7, "exile", "Exile", DukeOfEntropySovereign.EXILE_SEQUENCE, DukeOfEntropySovereign.EXILE_COST,
                DukeOfEntropySovereign.EXILE_COOLDOWN, DukeOfEntropySovereign.EXILE_RANGE, true, DukeOfEntropySovereign::exile, null);
        entry(7, "inversion", "Inversion", DukeOfEntropySovereign.INVERSION_SEQUENCE, DukeOfEntropySovereign.INVERSION_COST,
                Math.max(DukeOfEntropySovereign.INVERSION_COOLDOWN, DukeOfEntropySovereign.INVERSION_TICKS),
                DukeOfEntropySovereign.INVERSION_RADIUS - 4.0, false, DukeOfEntropySovereign::inversion, null);
        entry(7, "coronation", "Coronation", DukeOfEntropySovereign.CORONATION_SEQUENCE, DukeOfEntropySovereign.CORONATION_COST,
                Math.max(DukeOfEntropySovereign.CORONATION_COOLDOWN, DukeOfEntropySovereign.CORONATION_TICKS), 16.0, false,
                DukeOfEntropySovereign::coronation,
                (mob, target, sl) -> !DukeOfEntropySovereign.isCrowned(mob) && DukeOfEntropyMausoleums.count(mob) > 0);
        entry(7, "decree", "Decree", DukeOfEntropySovereign.DECREE_SEQUENCE, DukeOfEntropySovereign.DECREE_COST,
                DukeOfEntropySovereign.DECREE_COOLDOWN, DukeOfEntropySovereign.DECREE_RANGE, true, DukeOfEntropySovereign::decree, null);
    }

    /** One wheel entry as an ability of its own (aimed at its target; a refusal spends nothing). */
    private static void entry(int key, String entry, String name, int sequence, int cost, int cooldown, double range,
                              boolean sight, MobSpells.Entry cast, MobAbility.When when) {
        MobAbility ability = MobAbility.of(DukeOfEntropy.PATHWAY, key, MobAbility.NORMAL).entry(entry).named(name)
                .sequence(sequence).cost(cost).cooldown(Math.max(100, cooldown))
                .range(range).cast(MobSpells.aimedEntry(cast));
        if (sight) ability.sight();
        if (when != null) ability.when(when);
        MobAbilities.register(ability);
    }

    /** Distort: a projectile near its line of sight is turned back; else a shell is flipped (2); else its target's intent. */
    private static boolean distort(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        double range = DukeOfEntropy.range(mob, DukeOfEntropy.DISTORT_RANGE);
        Projectile shot = DukeOfEntropy.aimedProjectile(mob, sl, range);
        if (shot != null) {
            DukeOfEntropy.distortShot(mob, sl, shot);
            return true;
        }
        if (Beyonder.hasSequence(mob, DukeOfEntropy.FLIP_SEQUENCE)) {
            Dome.Raised shell = DukeOfEntropy.aimedShell(mob, sl, range);
            if (shell != null) {
                Dome.flip(shell.owner(), shell.name());
                DukeOfEntropyFx.shellFlip(sl, shell.center(), shell.radius());
                return true;
            }
        }
        DukeOfEntropy.distortIntent(mob, sl, target);
        return true;
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Events {

        /** A Duke Of Entropy mob: what a player's tick does for its casts (Unbound, its orders and mausoleums). */
        @SubscribeEvent
        public static void onDukeOfEntropyMobTick(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
            if (!DukeOfEntropy.PATHWAY.equals(Beyonders.pathwayOf(mob))) return;
            if (DukeOfEntropy.isActive(mob, DukeOfEntropy.UNBOUND_UNTIL)) DukeOfEntropy.shakeHolds(mob);
            if (mob.tickCount % 20 == 0) {
                DukeOfEntropyOrders.tick(mob);
                DukeOfEntropyMausoleums.ownerTick(mob, sl);
            }
        }
    }
}
