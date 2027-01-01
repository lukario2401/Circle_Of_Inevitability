package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.client.ClientPathwayData;
import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

/**
 * The traits a Beyonder Characteristic gives a weapon at the quench, each with its drawback, and resonance with the
 * holder's own Pathway. SpiritWeapons calls the hooks, only while the weapon is awake. Spirit Forge, part 5.
 *
 * A new temper: one line in TEMPERS (the Pathway's exact name, as in SequenceCommands.PATHWAYS, a trait, a drawback, see
 * TemperEffect for what there is) and its two texts, temper.circle_of_inevitability.<pathway_in_lower_case>.trait and .drawback.
 */
public final class Tempers {

    // ---- Numbers: first guesses, for testing

    /** A trait's strength when ingot and Characteristic are of Sequence 9, and at Sequence 0. Even steps between. */
    public static float WEAKEST = .4f, STRONGEST = 1f;
    /** Resonance: the trait, the drawback and the cost of a hit are multiplied by these. */
    public static float RESONANCE_TRAIT = 1.25f, RESONANCE_DRAWBACK = .5f, RESONANCE_COST = .75f;

    /** One temper. Shares of a trait are at full strength. */
    record Line(String pathway, TemperEffect trait, TemperEffect drawback) {
        String key(String what) {
            return "temper." + CircleOfInevitability.MOD_ID + "." + pathway.toLowerCase(Locale.ROOT).replace(' ', '_') + "." + what;
        }
    }

    static final List<Line> TEMPERS = List.of(
            //       Pathway           trait                                                 drawback
            new Line("Red Priest",     new TemperEffect.SetOnFire(8, 2),                     new TemperEffect.HotGrip(.25f, 1, 40)),
            new Line("Sun",            new TemperEffect.MoreAgainst(.5f, Tempers::isSpirit), new TemperEffect.Glow(100)),
            new Line("Darkness",       new TemperEffect.MoreInTheDark(.4f),                  new TemperEffect.WeakInSunlight(.2f)),
            new Line("Tyrant",         new TemperEffect.Lightning(5, 12),                    new TemperEffect.RainStrike(.03f, 4)),
            new Line("Twilight Giant", new TemperEffect.Might(.25f, .5f),                    new TemperEffect.Slow(.1f)),
            new Line("Moon",           new TemperEffect.Leech(2),                            new TemperEffect.Hunger(.3f, .2f, 80)));

    private static final Map<String, Line> BY_PATHWAY = TEMPERS.stream().collect(Collectors.toMap(Line::pathway, Function.identity()));

    // ---- What the world and the dice say; the game tests put their own here
    static ToDoubleFunction<LivingEntity> darkness = Darkness::of;
    static Predicate<LivingEntity> sunlight = Darkness::inSunlight;
    static Predicate<LivingEntity> rain = one -> one.level().isRainingAt(BlockPos.containing(one.getEyePosition()));
    static BiPredicate<RandomSource, Float> roll = (random, chance) -> random.nextFloat() < chance;

    /** The temper each player has felt since onTick, for onEnd. */
    private static final PlayerMap<Line> ACTIVE = PlayerMap.untilLogout();
    private static boolean answering;

    private Tempers() {}

    // =========================
    // Which tempers there are
    // =========================

    public static boolean exists(String pathway) { return BY_PATHWAY.containsKey(pathway); }
    /** Every Pathway whose Characteristic tempers a weapon, in the order of the table. */
    public static List<String> pathways() { return TEMPERS.stream().map(Line::pathway).toList(); }

    /** What this stack would temper a weapon with; null when it is no Characteristic or its Pathway has no temper. */
    public static ForgedWeapon.@Nullable Temper of(ItemStack characteristic) {
        BeyonderCharacteristic is = characteristic.get(ModDataComponents.CHARACTERISTIC.get());
        return is == null || !exists(is.pathway()) ? null : new ForgedWeapon.Temper(is.pathway(), is.sequence());
    }

    private static @Nullable Line line(ForgedWeapon weapon) {
        return weapon == null || weapon.temper().isEmpty() ? null : BY_PATHWAY.get(weapon.temper().get().pathway());
    }

    // =========================
    // Strength and resonance
    // =========================

    /** How strong its trait is, before resonance. Ingot and Characteristic are of one Sequence (Craftsman.mayTemper); of an older weapon the weaker decides. 0 without a temper. */
    public static float strength(ForgedWeapon weapon) {
        if (line(weapon) == null) return 0f;
        int weaker = Math.clamp(Math.max(weapon.sequence(), weapon.temper().get().sequence()), 0, 9);
        return WEAKEST + (STRONGEST - WEAKEST) * (9 - weaker) / 9f;
    }

    /** True when the weapon's temper is of this player's own Pathway. Server and client. */
    public static boolean resonates(@Nullable Player player, ForgedWeapon weapon) {
        Line line = line(weapon);
        return line != null && player != null && line.pathway.equals(pathwayOf(player));
    }

    /** SoulCore knows a Pathway only on the server; a client knows its own player's (CSyncPathwayPacket). */
    private static String pathwayOf(Player player) {
        if (!player.level().isClientSide()) return SoulCore.getPathway(player);
        return player.isLocalPlayer() ? ClientPathwayData.getPathway() : "none";
    }

    private static TemperEffect.Power power(Player player, ForgedWeapon weapon) {
        return resonates(player, weapon) ? new TemperEffect.Power(strength(weapon) * RESONANCE_TRAIT, RESONANCE_DRAWBACK, RESONANCE_TRAIT)
                : new TemperEffect.Power(strength(weapon), 1f, 1f);
    }

    /** A spirit to the Sun: the undead, a summon, a marionette. */
    static boolean isSpirit(LivingEntity entity) {
        return entity.is(EntityTypeTags.UNDEAD) || Marionette.isSummoned(entity) || Marionette.isMarionette(entity);
    }

    // =========================
    // Hooks
    // =========================

    /** After a hit landed. 'dealt' is what it was hit for. */
    public static void onHit(ServerPlayer player, LivingEntity target, ItemStack stack, ForgedWeapon weapon, float dealt) {
        Line line = line(weapon);
        if (line == null || answering) return;
        TemperEffect.Power power = power(player, weapon);
        answering = true;
        try {
            line.trait.hit(player, target, dealt, power);
            line.drawback.hit(player, target, dealt, power);
        } finally {
            answering = false;
        }
    }

    /** True while a temper answers a hit: damage it deals now (the Tyrant's lightning) is no hit of the weapon. */
    public static boolean isAnswering() { return answering; }

    /** Every tick it is awake in the main hand. */
    public static void onTick(ServerPlayer player, ItemStack stack, ForgedWeapon weapon) {
        Line line = line(weapon);
        if (ACTIVE.get(player) != line) onEnd(player);                          // another weapon since the last tick
        if (line == null || !player.isAlive()) return;
        ACTIVE.put(player, line);
        TemperEffect.Power power = power(player, weapon);
        line.trait.tick(player, power);
        line.drawback.tick(player, power);
    }

    /** It fell asleep, was put away or its holder is gone: take back whatever onTick gave. */
    public static void onEnd(ServerPlayer player) {
        Line line = ACTIVE.remove(player);
        if (line == null) return;
        line.trait.end(player);
        line.drawback.end(player);
    }

    /** The whole hit is multiplied by this. */
    public static float damageFactor(ServerPlayer player, LivingEntity target, ForgedWeapon weapon) {
        Line line = line(weapon);
        if (line == null || answering) return 1f;
        TemperEffect.Power power = power(player, weapon);
        return line.trait.damage(player, target, power) * line.drawback.damage(player, target, power);
    }

    /** Blocks of reach on top of the weapon's own. Server and client. */
    public static float reachBonus(Player player, ForgedWeapon weapon) {
        Line line = line(weapon);
        if (line == null) return 0f;
        TemperEffect.Power power = power(player, weapon);
        return line.trait.reach(power) + line.drawback.reach(power);
    }

    /** What a hit's cost is multiplied by (resonance: .75). */
    public static float costFactor(Player player, ForgedWeapon weapon) { return resonates(player, weapon) ? RESONANCE_COST : 1f; }

    // =========================
    // Texts
    // =========================

    /** What its temper does, a line each: temper, trait, drawback and, when it is the holder's own Pathway, resonance. Empty without a temper. */
    public static List<Component> describe(ForgedWeapon weapon, @Nullable Player holder) {
        List<Component> lines = new ArrayList<>();
        Line line = line(weapon);
        if (line == null) return lines;
        lines.add(Component.translatable("tooltip.circle_of_inevitability.temper", line.pathway, weapon.temper().get().sequence()).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(line.key("trait")).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(line.key("drawback")).withStyle(ChatFormatting.DARK_RED));
        if (resonates(holder, weapon)) lines.add(Component.translatable("tooltip.circle_of_inevitability.temper_resonance").withStyle(ChatFormatting.LIGHT_PURPLE));
        return lines;
    }
}
