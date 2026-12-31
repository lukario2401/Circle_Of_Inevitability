package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chained.ChainedMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.twilight_giant.TwilightGiantMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.paragon.ParagonMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.servant_of_concealment.ServantOfConcealmentMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hermit.HermitMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropyMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wanderer.WandererMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.error.ErrorPathwayMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest.RedPriestPathwayMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyterMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.moon.MoonMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.frenzied_mage.FrenziedMageMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.miracle_invoker.MiracleInvokerMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.demoness.DemonessMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.planeswalker.PlaneswalkerMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.condenser.CondenserMobs;
import net.lukario.circleofinevitability.combat.Casts;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Every ability a Beyonder mob can cast (MobAbility), by Pathway. A mob casts one only if it is of that Pathway and
 * at that Sequence or stronger (and has the spirituality: MobCasting).
 *
 * Each Pathway keeps its mob versions in one class next to its player abilities (justiciar/JusticiarPathwayMobs,
 * planeswalker/PlaneswalkerMobs, condenser/CondenserMobs), with a register() that this class calls once.
 *
 * To give mobs another ability of a Pathway that already has a ...Mobs class: one more MobAbilities.register(...)
 * in its register(). To give mobs a Pathway that has none yet: write its ...Mobs class the same way, add one line
 * to the static block below. (Mobs are rolled as every Pathway already: BeyonderMobRules.MOB_PATHWAYS.)
 */
public final class MobAbilities {

    private static final List<MobAbility> ALL = new ArrayList<>();      // (before the static block: it fills this)
    private static final Map<String, Float> CHEAPEST = new HashMap<>(); // cheapestCost, by "Pathway/sequence"

    static {
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.Mother.registerMobs();
        JusticiarPathwayMobs.register();
        PlaneswalkerMobs.register();
        CondenserMobs.register();
        ChainedMobs.register();
        TwilightGiantMobs.register();
        ParagonMobs.register();
        ServantOfConcealmentMobs.register();
        HermitMobs.register();
        DukeOfEntropyMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolMobs.register();
        WandererMobs.register();
        ErrorPathwayMobs.register();
        RedPriestPathwayMobs.register();
        ProfanePresbyterMobs.register();
        MoonMobs.register();
        FrenziedMageMobs.register();
        MiracleInvokerMobs.register();
        DemonessMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.TyrantMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sun.SunMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecayMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.ferry_man.FerryManMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathwayMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathwayMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerHigherMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorHigherMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeonMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.AbyssMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wheel_of_fortune.WheelOfFortunePathwayMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_tower.WhiteTowerMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary.VisionaryMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEyeMobs.register();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.PatriarchMobs.register();
    }

    private MobAbilities() {}

    private static boolean filled;                                      // MobAutoKit ran (or is running)

    /**
     * Once, the first time anything asks: every ability of every Pathway that has no hand-made mob version yet gets a
     * short one (MobAutoKit), so a mob knows all its Pathway's powers, wheels included.
     */
    private static void fill() {
        if (filled) return;
        filled = true;
        try {
            MobAutoKit.fill();
        } catch (RuntimeException | LinkageError e) {
            CircleOfInevitability.LOGGER.error("Could not fill in the mob abilities", e);
        }
    }

    /** The registered ones of a Pathway as they stand, without filling (for MobAutoKit). */
    static List<MobAbility> registeredOf(String pathway) {
        List<MobAbility> found = new ArrayList<>();
        for (MobAbility ability : ALL) {
            if (ability.pathway().equals(pathway)) found.add(ability);
        }
        return found;
    }

    /**
     * Adds a mob ability (one with the same Pathway, key and form is replaced). Refused, with a line in the log, if
     * it has no cast() or its Pathway does not exist.
     */
    public static void register(MobAbility ability) {
        if (ability == null || ability.cast() == null) {
            CircleOfInevitability.LOGGER.error("A mob ability without a cast() was not registered: {}", ability);
            return;
        }
        if (!SequenceCommands.PATHWAYS.contains(ability.pathway())) {
            CircleOfInevitability.LOGGER.error("A mob ability of a Pathway that does not exist was not registered: {}", ability);
            return;
        }
        ALL.removeIf(one -> one.id().equals(ability.id()));
        ALL.add(ability);
        CHEAPEST.clear();
    }

    /** The cost of the cheapest mob ability that Pathway knows at that Sequence (0 if none). Remembered. */
    public static float cheapestCost(String pathway, int sequence) {
        if (pathway == null || sequence < 0) return 0f;
        fill();
        return CHEAPEST.computeIfAbsent(pathway + "/" + sequence, key -> {
            float cheapest = Float.MAX_VALUE;
            for (MobAbility ability : ALL) {
                if (ability.pathway().equals(pathway) && sequence <= ability.sequence() && ability.cost() > 0f) {
                    cheapest = Math.min(cheapest, ability.cost());
                }
            }
            return cheapest == Float.MAX_VALUE ? 0f : cheapest;
        });
    }

    /** Every mob ability, in the order they were registered. */
    public static List<MobAbility> all() {
        fill();
        return List.copyOf(ALL);
    }

    /** The mob abilities of one Pathway (empty for one that has none). */
    public static List<MobAbility> of(String pathway) {
        fill();
        List<MobAbility> found = new ArrayList<>();
        for (MobAbility ability : ALL) {
            if (ability.pathway().equals(pathway)) found.add(ability);
        }
        return found;
    }

    /** The one with that id ("Justiciar/1/sneak", MobAbility.id), or null. */
    public static MobAbility byId(String id) {
        if (id == null) return null;
        fill();
        id = net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames.migrateId(id);      // an id from before a rename still works
        for (MobAbility ability : ALL) {
            if (ability.id().equals(id) || ability.storageId().equals(id)) return ability;
        }
        return null;
    }

    /**
     * The mob version of what was cast (combat/Casts), for the abilities that copy a power seen (Door'
     * Replication, Record): a wheel pick by its entry, a key by its key and form; a key whose mob versions are wheel
     * entries (a mob's own cast of one) gives one of them. Null when that power has no mob version.
     */
    public static MobAbility forCast(Casts.Cast cast) {
        if (cast == null || cast.pathway() == null) return null;
        fill();
        if (cast.entry() != null) {
            for (MobAbility ability : ALL) {
                if (ability.pathway().equals(cast.pathway()) && ability.entry().equals(cast.entry().key())) return ability;
            }
            return null;
        }
        MobAbility exact = byId(cast.pathway() + "/" + cast.key() + (cast.sneak() ? "/sneak" : ""));
        if (exact != null) return exact;
        for (MobAbility ability : ALL) {
            if (ability.pathway().equals(cast.pathway()) && ability.key() == cast.key() && !ability.entry().isEmpty()) return ability;
        }
        return null;
    }

    /** What this mob's Pathway and Sequence let it cast (spirituality, cooldowns and range aside). Empty for no Beyonder. */
    public static List<MobAbility> knownBy(LivingEntity mob) {
        List<MobAbility> found = new ArrayList<>();
        String pathway = BeyonderMobs.pathway(mob);
        int sequence = BeyonderMobs.sequence(mob);
        if (pathway == null || sequence < 0) return found;
        fill();
        for (MobAbility ability : ALL) {
            if (ability.pathway().equals(pathway) && sequence <= ability.sequence()) found.add(ability);
        }
        return found;
    }
}
