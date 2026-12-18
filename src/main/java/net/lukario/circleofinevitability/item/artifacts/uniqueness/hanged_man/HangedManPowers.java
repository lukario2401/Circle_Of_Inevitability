package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequencePassives;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.SoulPower.Soul;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * The Hanged Man glove's soul powers. Only Beyonder mobs give souls (docs/BEYONDER_MOBS.md), and a soul's powers are
 * its Pathway's, up to its Sequence (Luka, Dec 18: "I didn't mean normal mobs i ment beyonder ones"):
 *
 *   - R casts the picked abilities of its whole soul, as Grazing takes it (AbilityCatalog.soulPowers: every key form
 *     and wheel entry up to its Sequence), through Casts.recastPaid: no Sequence gate and no spirituality cost, but
 *     a wait of its own per ability (cooldownOf).
 *   - While it is slotted it gives its Pathway's passives up to its Sequence (SequencePassives.of), once a second.
 *
 *   SoulPower power = HangedManPowers.of(soul);                       // never null
 *   List<AbilityCatalog.Power> all = HangedManPowers.abilitiesOf(soul);       // what sneak + R can offer
 *   boolean wentOff = HangedManPowers.cast(player, soul);             // R on the selected slot
 *   HangedManPowers.setSlotted(player -> ...souls in the 3 slots...)  // once, by the glove's core (part 1)
 *
 * HangedManPowerEvents runs the passives of the slotted souls. The list Luka reads: docs/HANGED_MAN_SOULS.md.
 */
public final class HangedManPowers {

    private HangedManPowers() {}

    // =========================
    // Tuning
    // =========================

    /** R's wait for a Sequence 9 soul, in ticks. 0: no wait at all (luka, 2026-12-18: "remove the cds"). */
    public static int COOLDOWN_BASE = 0;
    /** And this much longer for each Sequence stronger than 9. 0: none. */
    public static int COOLDOWN_PER_SEQUENCE = 0;
    /** What R's cast costs, as a share of the ability's own cost (0 = free; Grazing pays 3). */
    public static float COST_MULTIPLIER = 0f;
    /** How often the slotted souls' passives run (SequencePassives' own beat). */
    public static int PASSIVE_EVERY = SequencePassives.CHECK_EVERY_TICKS;

    /** The souls in the glove's three slots, for a player (set by the glove's core). Empty until it is set. */
    private static Function<ServerPlayer, List<Soul>> slotted = HangedManPowers::fromCore;

    // =========================
    // What a soul gives
    // =========================

    /**
     * Every ability a soul can cast with R: its whole soul as Grazing takes it (AbilityCatalog.soulPowers, luka
     * 2026-12-18): every key form and wheel entry of its Pathway it reaches, weakest Sequence first.
     */
    public static List<AbilityCatalog.Power> abilitiesOf(Soul soul) {
        if (soul == null || !soul.isBeyonder()) return new ArrayList<>();
        return new ArrayList<>(AbilityCatalog.soulPowers(soul.pathway(), soul.sequence()));
    }

    /**
     * What an ability does, for the sneak + R list's hover text: a wheel entry's own .description(...), a key's sneak
     * or normal form named. "" when it has none.
     */
    public static String describe(ServerPlayer player, AbilityCatalog.Power power) {
        if (power == null) return "";
        var cast = power.cast();
        if (cast.entry() != null) {
            try {
                return cast.entry().description(player);
            } catch (RuntimeException e) {
                return "";
            }
        }
        return cast.ability() == null ? "" : "The " + cast.pathway() + " key ability " + cast.ability().name()
                + (cast.sneak() ? ", its sneak form." : ".");
    }

    /** The name shown for an ability ("Door Opening", without its Pathway). */
    public static String nameOf(AbilityCatalog.Power power) {
        return power == null ? "" : AbilityCatalog.shortName(power);
    }

    /**
     * The ability R casts for this soul: the one its 'choice' names, else its best (the strongest Sequence it
     * reaches; of two, the later key). Null when its Pathway has none a soul can lend at its Sequence.
     */
    public static AbilityCatalog.Power abilityOf(Soul soul) {
        List<AbilityCatalog.Power> all = abilitiesOf(soul);
        if (all.isEmpty()) return null;
        if (soul.choice() >= 0 && soul.choice() < all.size()) return all.get(soul.choice());
        AbilityCatalog.Power best = all.get(0);
        for (AbilityCatalog.Power ability : all) if (ability.sequence() <= best.sequence()) best = ability;
        return best;
    }

    /** The passives a slotted soul gives: its Pathway's own, up to its Sequence. */
    public static List<SequencePassives.Passive> passivesOf(Soul soul) {
        if (soul == null || !soul.isBeyonder()) return List.of();
        return SequencePassives.of(soul.pathway(), soul.sequence());
    }

    /** R's wait for this soul, in ticks. */
    public static int cooldownOf(Soul soul) {
        int stronger = soul != null && soul.isBeyonder() ? 9 - soul.sequence() : 0;
        return COOLDOWN_BASE + Math.max(0, stronger) * COOLDOWN_PER_SEQUENCE;
    }

    /** Everything about one soul's power, for the soul screen, the HUD and the casts. Never null. */
    public static SoulPower of(Soul soul) {
        AbilityCatalog.Power ability = abilityOf(soul);
        String abilityName = ability == null ? null : nameOf(ability);
        List<SequencePassives.Passive> passives = passivesOf(soul);
        List<String> passiveNames = new ArrayList<>();
        for (SequencePassives.Passive passive : passives) passiveNames.add(passive.name());

        String who = soul != null && soul.isBeyonder() ? soul.pathway() + ", Sequence " + soul.sequence() : "No Pathway";
        String name = ability != null ? abilityName : passiveNames.isEmpty() ? "Empty soul" : "Passives only";
        StringBuilder description = new StringBuilder(who).append(": ");
        description.append(ability != null ? "R casts " + abilityName + "." : "nothing to cast with R.");
        if (!passiveNames.isEmpty()) description.append(" While slotted: ").append(String.join(", ", passiveNames)).append('.');

        return new SoulPower(name, description.toString(), abilityName, List.copyOf(passiveNames),
                cooldownOf(soul), (player, sl, s) -> tickPassives(player, passives), (player, sl, s) -> castAbility(player, sl, s));
    }

    // =========================
    // The slots (the glove's core tells us what is in them)
    // =========================

    /**
     * Once, from the glove's core: how to read the souls in a player's 3 slots (each Soul with its slot index; a lost
     * or empty slot left out). The passives in HangedManPowerEvents run from it.
     */
    public static void setSlotted(Function<ServerPlayer, List<Soul>> source) {
        slotted = source == null ? player -> List.of() : source;
    }

    /** The source setSlotted was given (a test puts its own in and the real one back after). */
    public static Function<ServerPlayer, List<Soul>> slottedSource() {
        return slotted;
    }

    /** The glove's core as a Soul: its kind, health, Pathway and Sequence, and the slot it sits in. */
    public static Soul toSoul(HangedManSoul soul, int slot) {
        return new Soul(soul.entityType(), soul.maxHealth(), soul.pathway(), soul.sequence(), -1, slot);
    }

    /** As toSoul(soul, slot), set to cast the ability whose AbilityCatalog id is 'ability' (its best one if none). */
    public static Soul toSoul(HangedManSoul soul, int slot, String ability) {
        Soul plain = toSoul(soul, slot);
        List<AbilityCatalog.Power> all = abilitiesOf(plain);
        for (int i = 0; i < all.size(); i++) if (all.get(i).id().equals(ability)) return plain.choosing(i);
        return plain;
    }

    /**
     * R: every picked ability (HangedManSouls.picks, up to 3) fires at once, each with its own wait. True if any went
     * off. With nothing picked, says how to pick.
     */
    public static boolean castPicks(ServerPlayer player) {
        List<HangedManSouls.Pick> picks = HangedManSouls.picks(player);
        if (picks.isEmpty()) {
            player.sendOverlayMessage(Component.literal(HangedManSouls.slotted(player).isEmpty()
                    ? "The Hanged Man: no souls in its slots. Sneak + right-click the glove to put some in."
                    : "The Hanged Man: no abilities picked. Sneak + R to pick up to " + HangedManSouls.MAX_PICKS + "."));
            return false;
        }
        boolean any = false;
        for (HangedManSouls.Pick pick : picks) {
            HangedManSoul soul = HangedManSouls.soul(player, pick.soul());
            if (soul == null) continue;
            try {
                any |= cast(player, toSoul(soul, slotOf(player, soul), pick.ability()), pickCooldownKey(pick));
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("The Hanged Man: {} failed", pick.ability(), e);
            }
        }
        return any;
    }

    /** The wait of one picked ability: per soul and ability, so three picks never wait on each other. */
    public static String pickCooldownKey(HangedManSouls.Pick pick) {
        return "hanged_man_pick_" + pick.soul() + "_" + pick.ability();
    }

    /** The (first) slot a core soul sits in, or -1. */
    public static int slotOf(ServerPlayer player, HangedManSoul soul) {
        HangedManSoul[] slots = HangedManSouls.slots(player);
        for (int i = 0; i < slots.length; i++) if (slots[i] != null && slots[i].id().equals(soul.id())) return i;
        return -1;
    }

    /** The default slot source: the souls the core says are on (one per mob kind), each with its slot. */
    public static List<Soul> fromCore(ServerPlayer player) {
        List<Soul> on = new ArrayList<>();
        for (HangedManSoul soul : HangedManSouls.slotted(player)) on.add(toSoul(soul, slotOf(player, soul)));
        return on;
    }

    /**
     * Plugs the powers into the core's hooks: R on a slotted soul casts its Pathway ability (HangedManSouls.useSelected
     * goes through Hooks.isActive / castActive). Called once from HangedManPowerEvents' static block.
     */
    public static void hookIntoCore() {
        HangedManSouls.Hooks.isActive = soul -> soul != null && of(toSoul(soul, 0)).castable();
        HangedManSouls.Hooks.castActive = (player, soul) -> cast(player, toSoul(soul, slotOf(player, soul)));
    }

    /** The Beyonder souls slotted for this player right now (never null). */
    public static List<Soul> slotted(ServerPlayer player) {
        try {
            List<Soul> all = slotted.apply(player);
            if (all == null || all.isEmpty()) return List.of();
            List<Soul> beyonders = new ArrayList<>(all.size());
            for (Soul soul : all) if (soul != null && soul.isBeyonder()) beyonders.add(soul);
            return beyonders;
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("Reading the Hanged Man's slots failed", e);
            return List.of();
        }
    }

    // =========================
    // R and the passives
    // =========================

    /** The cooldown key of a soul's R ("hanged_man_soul_2": one per slot, so three souls never wait on each other). */
    public static String cooldownKey(Soul soul) {
        return "hanged_man_soul_" + Math.max(0, soul.slot());
    }

    /**
     * R on the selected slot: casts the soul's ability if its wait is over (otherwise the player is told when).
     * True when it went off; a refusal (no target, no room) costs nothing and the ability has said why.
     */
    public static boolean cast(ServerPlayer player, Soul soul) {
        return soul != null && cast(player, soul, cooldownKey(soul));
    }

    /** As cast(player, soul), waiting under 'key'. */
    public static boolean cast(ServerPlayer player, Soul soul, String key) {
        if (player == null || soul == null || !(player.level() instanceof ServerLevel sl)) return false;
        SoulPower power = of(soul);
        if (!power.castable()) {
            player.sendSystemMessage(Component.literal(soul.isBeyonder()
                    ? soul.pathway() + " Sequence " + soul.sequence() + " has no ability a soul can lend. Its passives still work while it is slotted."
                    : "This soul has no Pathway."));
            return false;
        }
        boolean waits = power.cooldown() > 0;
        if (waits && !Cooldowns.ready(player, key, power.name())) return false;
        boolean went = power.cast().cast(player, sl, soul);
        if (went && waits) Cooldowns.start(player, key, power.cooldown());
        return went;
    }

    /** The cast itself, as Grazing casts a grazed power (Casts.recastPaid): free here (COST_MULTIPLIER), no Sequence gate. */
    static boolean castAbility(ServerPlayer player, ServerLevel sl, Soul soul) {
        AbilityCatalog.Power ability = abilityOf(soul);
        if (ability == null) return false;
        boolean went;
        try {
            went = Casts.recastPaid(player, ability.cast(), COST_MULTIPLIER);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("A Hanged Man soul's ability failed: {}", ability.name(), e);
            went = false;
        }
        if (went) {
            net.minecraft.world.phys.Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.4, 0);
            sl.sendParticles(ParticleTypes.SOUL, hand.x, hand.y, hand.z, 8, 0.15, 0.15, 0.15, 0.02);
            Spells.sound(sl, player.position(), SoundEvents.SOUL_ESCAPE.value(), 0.6f, 0.8f);
        }
        return went;
    }

    /** One beat of a slotted soul's passives (HangedManPowerEvents calls it every PASSIVE_EVERY ticks). */
    static void tickPassives(ServerPlayer player, List<SequencePassives.Passive> passives) {
        for (SequencePassives.Passive passive : passives) {
            try {
                SequencePassives.runFor(player, passive);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A Hanged Man soul's passive failed: {}", passive.name(), e);
            }
        }
    }
}
