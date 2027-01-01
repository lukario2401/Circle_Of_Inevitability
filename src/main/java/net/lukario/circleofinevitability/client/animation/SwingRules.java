package net.lukario.circleofinevitability.client.animation;

import net.lukario.circleofinevitability.client.ClientPathwayData;
import net.lukario.circleofinevitability.item.spirit_forge.AttackChains;
import net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons;
import net.lukario.circleofinevitability.item.spirit_forge.WeaponType;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Every swing rule, checked in order (the first that matches decides). To give another class or weapon its own
 * swings, add one SwingRule constant here and one register(...) line. See docs/ANIMATIONS.md.
 */
public final class SwingRules {

    /** 30 ticks = 1.5 seconds without swinging, then the sequence starts over. */
    public static final int DEFAULT_RESET_TICKS = 30;

    /**
     * Error with any sword (the minecraft:swords item tag): all eight swings, ordered so each one travels a
     * different way from the one before (right-to-left, forward, down-left, up-right, left-to-right, down, up-left,
     * the wide sweep) and no swing follows itself, also when the cycle wraps around. Starts over after the pause.
     */
    public static final SwingRule WORM_OF_TIME_SWORD = SwingRule.of(
            (player, held) -> hasPathway(player, "Error") && held.is(ItemTags.SWORDS),
            DEFAULT_RESET_TICKS,
            SwingAnimations.HORIZONTAL, SwingAnimations.STAB, SwingAnimations.DIAGONAL_DOWN, SwingAnimations.UPPERCUT,
            SwingAnimations.HORIZONTAL_REVERSE, SwingAnimations.VERTICAL_DOWN, SwingAnimations.DIAGONAL_UP,
            SwingAnimations.SPIN_SLASH);

    /** A twelve-swing imperial sword chain; resets after two seconds. */
    public static final SwingRule PRINCE_OF_ABOLITION_SWORD = SwingRule.of(
            (player, held) -> hasPathway(player, "Duke Of Entropy") && held.is(ItemTags.SWORDS),
            40,
            DukeOfEntropySwordSwings.IMPERIAL_DRAW, DukeOfEntropySwordSwings.SILK_RETURN, DukeOfEntropySwordSwings.ROYAL_LUNGE,
            DukeOfEntropySwordSwings.GUILLOTINE, DukeOfEntropySwordSwings.CROWN_LIFT, DukeOfEntropySwordSwings.ECLIPSE_SWEEP,
            DukeOfEntropySwordSwings.OBLIQUE_RISE, DukeOfEntropySwordSwings.SOVEREIGN_FALL, DukeOfEntropySwordSwings.NEEDLE_DECREE,
            DukeOfEntropySwordSwings.LOW_REPRISAL, DukeOfEntropySwordSwings.ASCENDANT_REAP, DukeOfEntropySwordSwings.ABOLITION_FINISH);

    /** The Spirit Forge's weapons: each its own chain, for every Pathway. The steps, and when they start over, are the server's (AttackChains). */
    private static final Map<WeaponType, SwingRule> FORGED = new EnumMap<>(WeaponType.class);

    private static final List<SwingRule> RULES = new ArrayList<>();

    static {
        for (WeaponType type : WeaponType.values()) {        // before the Pathways' own: a forged weapon always swings its own way
            FORGED.put(type, SwingRule.of((player, held) -> {
                ForgedWeapon weapon = SpiritWeapons.of(held);
                return weapon != null && weapon.is(type);
            }, AttackChains.RESET, AttackChains.CHAINS.get(type).stream().map(AttackChains.Step::swing).toArray(String[]::new)));
            register(FORGED.get(type));
        }
        register(WORM_OF_TIME_SWORD);
        register(PRINCE_OF_ABOLITION_SWORD);
    }

    private SwingRules() {}

    /** Adds a rule after the existing ones. Null is ignored. */
    public static void register(SwingRule rule) {
        if (rule != null) RULES.add(rule);
    }

    /** The rule of this forged weapon. */
    static SwingRule forged(WeaponType type) {
        return FORGED.get(type);
    }

    /** The first rule that matches this player and main-hand stack, or null (null = vanilla swing). Never throws. */
    public static SwingRule find(Player player, ItemStack held) {
        if (player == null || held == null) return null;
        for (SwingRule rule : RULES) {
            try {
                if (rule.matches(player, held) && !rule.sequence().isEmpty()) return rule;
            } catch (RuntimeException e) {
                // a broken rule never stops the others (or the game); it just doesn't match
            }
        }
        return null;
    }

    /** True if this client believes the player has that pathway (exact name, as used by /soul setPathway). */
    public static boolean hasPathway(Player player, String pathway) {
        return pathway.equals(pathwayOf(player));
    }

    /**
     * The player's pathway as this client knows it: the local player's from ClientPathwayData, other players'
     * from PlayerPathwayCache (both synced by PathwaySync). "none" if unknown.
     */
    public static String pathwayOf(Player player) {
        if (player == Minecraft.getInstance().player) return ClientPathwayData.getPathway();
        return PlayerPathwayCache.get(player.getUUID());
    }
}
