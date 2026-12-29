package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntToDoubleFunction;
import java.util.function.IntUnaryOperator;

/**
 * A Uniqueness: a "tier 6" sealed artifact, the concentrated essence of a whole Pathway. It lends that Pathway's
 * abilities to whoever carries it (no Pathway, Sequence or spirituality needed), at the price of a corruption that
 * grows while it is carried. The corruption passes through levels (Low, Medium, High, Extreme...): the strongest
 * abilities wait for the higher levels, the downsides grow with them, and from one level on it can never be put away.
 * Putting it away (anywhere but on you) before then lets the corruption fade.
 *
 * Everything about one is declared in one place; UniquenessItem (the item) and Uniquenesses (the events) do the rest.
 * The Red Priest (item/artifacts/RedPriest) is the worked example:
 *
 *   public static final Uniqueness MY_ONE = Uniqueness.create("my_one", "My Uniqueness")
 *           .pathway("Wanderer")                                   // every catalog ability of this Pathway
 *           .power(UniquePower.of("my_one/extra", ...))            // plus any written for it
 *           .level("Low", 0, 0xC8A060).level("High", 50, 0xE04030) // levels from these corruption values (0..100)
 *           .gate(sequence -> sequence <= 2 ? 1 : 0)               // the level index an ability of that Sequence needs
 *           .noReturnFrom(1)                                       // from High it cannot be put away
 *           .corruption(1 / 8.0, sequence -> .05, .5)              // per second carried, per cast, recovered per second away
 *           .cooldown(4).damageTaken(.1f).damageDealt(2f).killHeal(1f)
 *           .weapon(10, -2.6f, 1.5f)                               // optional: a melee weapon too
 *           .spear()                                               // optional: held and swung like a spear
 *           .worn()                                                // optional: worn on the head (a crown), cast with its key
 *           .meter("Disorder")                                     // optional: what the corruption is called
 *           .boon(new SomeBoon(...))                               // optional: a power beyond the lent abilities
 *           .drawback(new SomeDrawback(...));
 *
 * A uniqueness that lends no abilities and has no meter (The Unlit Road, item/artifacts/UnlitRoad) is declared with
 * .worn(EquipmentSlot.FEET).armor(...).onlyWhenWorn(.4f).mode("Slumbering", ...).mode("Active", ...): right-click in
 * hand switches its modes, its boons work only while it is worn, and its downsides act at 40% strength from the
 * inventory. Its modes take the place of the meter's levels, so minLevel() on a boon or downside reads "from this mode
 * on" and Wielder.at(perMode) reads per mode. .tooltip(HiddenTooltip) hides parts of its tooltip behind keys.
 *
 *   // ModItems: public static final RegistryObject<Item> MY_ONE = MyOne.MY_ONE.register(ITEMS, properties("my_one").rarity(...));
 *
 * Then its items/<id>.json, models/item/<id>.json and texture, the lang names (item.circle_of_inevitability.<id>,
 * tooltip.circle_of_inevitability.<id>.power / .containment) and a damage type data/circle_of_inevitability/damage_type/<id>.json
 * with its death message (the downsides that hurt use it, and it is never softened by the uniqueness's own protection).
 * See docs/SEALED_ARTIFACTS.md.
 */
public final class Uniqueness {
    public static final int TIER = 6;
    public static final double MAX = 100;
    public static final String CORRUPTION = "corruption", BOUND = "bound", SELECTED = "selected",
            LEVEL_SEEN = "level_seen", GENERATION = "generation", MODE = "uniqueness_mode";

    /** A corruption level: its name, the corruption it starts at, and its colour (HUD, messages). */
    public record Level(String name, double from, int rgb) {
        public Component label() {
            return Component.literal(name).withStyle(s -> s.withColor(TextColor.fromRgb(rgb)));
        }
    }

    /** What happens around the wielder; override only what you want to see or hear. */
    public interface Effects {
        default void cast(ServerLevel level, ServerPlayer player, UniquePower power) {}

        /** The corruption rose into a new level (also the first time). */
        default void levelReached(ServerLevel level, ServerPlayer player, Level reached) {}

        /** Another power was picked in its sneak + R list. */
        default void picked(ServerLevel level, ServerPlayer player, UniquePower power) {}

        // The looks of the shared boons and downsides (each has a plain look by default; override to give yours).

        /** It changed shape into 'form' (Uniqueness.form). */
        default void formChanged(ServerLevel level, ServerPlayer player, Form form) {}

        /** A price was paid (TributeDrawback): 'coins' taken. */
        default void paid(ServerLevel level, ServerPlayer player, int coins) {}

        /** A price could not be paid and was taken in health instead (TributeDrawback). */
        default void couldNotPay(ServerLevel level, ServerPlayer player) {
            net.lukario.circleofinevitability.combat.Spells.sound(level, player.position(),
                    net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, .6f, .5f);
        }

        /** A block near the bearer decayed (EntropyDrawback). */
        default void decayed(ServerLevel level, net.minecraft.core.BlockPos pos) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.ASH, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5,
                    6, .3, .2, .3, .01);
        }

        /** A killing blow was cheated (LoopholeBoon); 'attacker' may be null. */
        default void cheatedDeath(ServerLevel level, ServerPlayer player, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity attacker) {
            net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropyFx.untouchable(level, player);
        }

        /** A mob would have targeted the bearer and did not (HierarchyBoon). Called at most once a second per mob. */
        default void refusedTarget(ServerLevel level, ServerPlayer player, net.minecraft.world.entity.Mob mob) {}

        /** A kill paid its tax (ImperialTaxBoon): 'coins' fell from 'victim'. */
        default void taxed(ServerLevel level, ServerPlayer player, net.minecraft.world.entity.LivingEntity victim, int coins) {}

        /** A blow found the gap in 'victim's armor (ArmorLoopholeBoon). */
        default void armorLoophole(ServerLevel level, ServerPlayer player, net.minecraft.world.entity.LivingEntity victim) {}
    }

    private static final List<Uniqueness> ALL = new ArrayList<>();

    private final String id;
    private final String name;
    private final List<String> pathways = new ArrayList<>();
    private final java.util.Set<String> alsoLent = new java.util.HashSet<>();
    private final java.util.Map<String, java.util.Set<Integer>> wheelKeysOf = new java.util.HashMap<>();
    private final List<UniquePower> extraPowers = new ArrayList<>();
    private final java.util.Map<String, Integer> powerModes = new java.util.HashMap<>();
    private final List<Level> levels = new ArrayList<>();
    private final List<UniquenessDrawback> drawbacks = new ArrayList<>();
    private IntUnaryOperator gate = sequence -> 0;
    private int noReturnFrom = Integer.MAX_VALUE;
    private double gainPerSecond = 1 / 8.0;
    private IntToDoubleFunction perCast = sequence -> 0;
    private double recoverPerSecond = .5;
    private int cooldown = 4;
    private float damageTaken = 1f, damageDealt = 1f, killHeal = 0f;
    private float attackDamage = -1, attackSpeed, extraReach;
    private boolean spear, worn, modes, onlyWhenWorn;
    private net.minecraft.world.entity.EquipmentSlot wornSlot = net.minecraft.world.entity.EquipmentSlot.HEAD;
    private float armor = -1, toughness, knockbackResistance, inventoryShare = 1f;
    private int modeSwitchCooldown = 20 * 3;
    private int[] turnSeconds;
    private boolean glides;
    private net.lukario.circleofinevitability.item.tooltip.HiddenTooltip tooltip;
    private String meter = "Corruption";
    private float dealtMin = -1, dealtMax, dealtSkew = 1, takenMin = -1, takenMax, takenSkew = 1;
    private final List<UniquenessBoon> boons = new ArrayList<>();
    private String hudIcon = "";
    private Effects effects = new Effects() {};
    private List<UniquePower> powers;
    private java.util.function.Function<ServerPlayer, List<UniquePower>> playerPowers;
    private java.util.function.BiFunction<ServerPlayer, UniquePower, UniquePower> redirect;
    private String noMeterHint;
    private boolean keyFromInventory;
    private boolean powersExplainRefusals;
    private RegistryObject<Item> item;

    private Uniqueness(String id, String name) {
        this.id = id;
        this.name = name;
    }

    /** 'id' is the item id and the saved-state key; 'name' is used in messages. */
    public static Uniqueness create(String id, String name) {
        Uniqueness uniqueness = new Uniqueness(id, name);
        ALL.add(uniqueness);
        return uniqueness;
    }

    public static List<Uniqueness> all() {
        return List.copyOf(ALL);
    }

    // ---------- declaring

    /** Lends every copyable ability of this Pathway (its keys and wheel entries). Can be called more than once. */
    public Uniqueness pathway(String pathway) { pathways.add(pathway); return this; }

    /**
     * Lends every copyable ability of a Pathway whose keys are partly wheels: the keys listed in 'wheelKeys' open
     * wheels (their entries are lent one by one), every other key is lent as itself, sneak form too.
     */
    public Uniqueness pathway(String pathway, int... wheelKeys) {
        pathways.add(pathway);
        wheelKeysOf.put(pathway, java.util.Arrays.stream(wheelKeys).boxed().collect(java.util.stream.Collectors.toSet()));
        return this;
    }

    /**
     * Lends these wheel entries of its Pathways too, although they are .notCopyable() for everybody else: the Pathway has to see to it that
     * they work for somebody who only borrows them (as black_emperor/Lent does). An entry that opens a list of its own to choose from
     * (AbilityWheel.opens) is lent twice: the ability, and its choice.
     */
    public Uniqueness lendsToo(String... entryKeys) { alsoLent.addAll(List.of(entryKeys)); return this; }

    /** Lends one more ability, written for it. */
    public Uniqueness power(UniquePower power) { extraPowers.add(power); return this; }

    /**
     * Lends one more ability that works only in one mode (a uniqueness with modes, such as one that turns by itself):
     * the Uniqueness key casts the selected ability of the mode it is in, and the list greys out the others.
     */
    public Uniqueness power(UniquePower power, int mode) {
        extraPowers.add(power);
        powerModes.put(power.id(), mode);
        return this;
    }

    /** The only mode this ability works in, or -1 for every mode. */
    public int powerMode(UniquePower power) {
        return powerModes.getOrDefault(power.id(), -1);
    }

    /** The abilities that work in this mode, in list order. */
    public List<UniquePower> powersIn(int mode) {
        List<UniquePower> list = new ArrayList<>();
        for (UniquePower power : powers()) if (powerMode(power) < 0 || powerMode(power) == mode) list.add(power);
        return list;
    }

    /** The next corruption level: from this corruption on (0..100). Declare them lowest first; the first starts at 0. */
    public Uniqueness level(String name, double from, int rgb) { levels.add(new Level(name, from, rgb)); return this; }

    /** The index of the level an ability of that Sequence needs (0 = usable from the start). */
    public Uniqueness gate(IntUnaryOperator levelForSequence) { this.gate = levelForSequence; return this; }

    /** From this level index on it is bound: it cannot be put away and its corruption no longer fades. */
    public Uniqueness noReturnFrom(int levelIndex) { this.noReturnFrom = levelIndex; return this; }

    /** Corruption gained each second carried, per cast by the ability's Sequence, and lost each second put away. */
    public Uniqueness corruption(double perSecondCarried, IntToDoubleFunction perCastBySequence, double recoverPerSecond) {
        this.gainPerSecond = perSecondCarried;
        this.perCast = perCastBySequence;
        this.recoverPerSecond = recoverPerSecond;
        return this;
    }

    /** Ticks between casts, whatever the ability (UniquePower.ownCooldown can add to it). */
    public Uniqueness cooldown(int ticks) { this.cooldown = Math.max(0, ticks); return this; }

    /** While carried: the share of damage the wielder still takes (0.1 = 90% less), except from the uniqueness itself. */
    public Uniqueness damageTaken(float share) { this.damageTaken = share; return this; }

    /** While carried: everything the wielder hits is hit this many times as hard. */
    public Uniqueness damageDealt(float multiplier) { this.damageDealt = multiplier; return this; }

    /** While carried: each kill heals this share of the victim's maximum health (1 = all of it). */
    public Uniqueness killHeal(float shareOfVictimMaxHealth) { this.killHeal = shareOfVictimMaxHealth; return this; }

    /** Makes the item a melee weapon in the main hand: attack damage (total), attack speed modifier, extra reach. */
    public Uniqueness weapon(float attackDamage, float attackSpeedModifier, float extraReach) {
        this.attackDamage = attackDamage;
        this.attackSpeed = attackSpeedModifier;
        this.extraReach = extraReach;
        return this;
    }

    /** Held and swung like a vanilla spear: raised arm, stabbing attacks. */
    public Uniqueness spear() { this.spear = true; return this; }

    public boolean isSpear() { return spear; }

    /** Worn on the head instead of held (a crown): it counts as carried there, and the Uniqueness key casts it. */
    public Uniqueness worn() { this.worn = true; return this; }

    /** Worn in this slot (FEET: boots, CHEST...): drawn by the model registered in client/uniqueness/UniquenessClient. */
    public Uniqueness worn(net.minecraft.world.entity.EquipmentSlot slot) { this.worn = true; this.wornSlot = slot; return this; }

    public boolean isWorn() { return worn; }

    public net.minecraft.world.entity.EquipmentSlot wornSlot() { return wornSlot; }

    /** Where an armour bonus (armorWhile) holds: held in either hand, or anywhere on the player. */
    public enum Carry {
        HANDS("held in either hand"), INVENTORY("anywhere in your inventory");
        private final String words;
        Carry(String words) { this.words = words; }
        public String words() { return words; }
    }

    private Carry carryArmorWhere;
    private float carryArmor, carryToughness;

    /**
     * Armour and toughness while it is held in a hand or anywhere on the player (UniquenessArmor applies it every
     * tick, once however many copies there are, and takes it away the tick the condition stops).
     */
    public Uniqueness armorWhile(Carry where, float armor, float toughness) {
        this.carryArmorWhere = where;
        this.carryArmor = armor;
        this.carryToughness = toughness;
        return this;
    }

    public Carry carryArmorWhere() { return carryArmorWhere; }
    public float carryArmor() { return carryArmor; }
    public float carryToughness() { return carryToughness; }

    /** The abilities of its own, beyond the Pathway's. */
    public List<UniquePower> ownPowers() { return List.copyOf(extraPowers); }

    /** The Pathways whose abilities it lends. */
    public List<String> pathways() { return List.copyOf(pathways); }

    /** "Sequence 1-2 needs High, Sequence 0 needs Extreme", or "" if every ability is open from the first level. */
    public String gatesText() {
        StringBuilder gates = new StringBuilder();
        for (int i = 1; i < levels.size(); i++) {
            List<Integer> sequences = new ArrayList<>();
            for (int sequence = 0; sequence <= 9; sequence++) if (requiredLevel(sequence) == i) sequences.add(sequence);
            if (sequences.isEmpty()) continue;
            if (!gates.isEmpty()) gates.append(", ");
            gates.append("Sequence ").append(sequences.size() == 1 ? sequences.getFirst()
                    : sequences.getFirst() + "-" + sequences.getLast()).append(" needs ").append(levels.get(i).name());
        }
        return gates.toString();
    }

    /** The disordered scales in words (damageDealt(min, max, skew)), or "" when its damage is fixed. */
    public String scalesText() {
        if (dealtMin < 0) return "";
        return "Disordered Scales: your blows deal x" + dealtMin + " to x" + dealtMax + " (about x"
                + String.format(java.util.Locale.ROOT, "%.1f", dealtMin + (dealtMax - dealtMin) / (1 + dealtSkew)) + ")"
                + (takenMin >= 0 ? "; hits on you are cut to " + Math.round(takenMin * 100) + "-" + Math.round(takenMax * 100)
                + "% (about " + Math.round(100 * (takenMin + (takenMax - takenMin) / (1 + takenSkew))) + "%)" : "") + ".";
    }

    /** Armour points, toughness and knockback resistance (0..1) while worn. */
    public Uniqueness armor(float armor, float toughness, float knockbackResistance) {
        this.armor = armor;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        return this;
    }

    /**
     * Its powers (boons, protection, might, healing on kills) work only while it is worn; merely carried (in the
     * inventory), its downsides still act, at 'inventoryShare' of their strength (Wielder.strength).
     */
    public Uniqueness onlyWhenWorn(float inventoryShare) {
        this.onlyWhenWorn = true;
        this.inventoryShare = inventoryShare;
        return this;
    }

    public boolean onlyWhenWorn() { return onlyWhenWorn; }

    private java.util.function.ToDoubleFunction<net.minecraft.world.entity.player.Player> potency;

    /**
     * How much of its might reaches this player now, 0..1 (1 if not set): a sealed one (The Death Lantern, anywhere but
     * the off hand) gives that share of its protection, might, kill healing and corruption growth, casts that much
     * slower, and its downsides act at that share (Wielder.strength). Read on the server, every time it is needed.
     */
    public Uniqueness potency(java.util.function.ToDoubleFunction<net.minecraft.world.entity.player.Player> potency) {
        this.potency = potency;
        return this;
    }

    public float potency(net.minecraft.world.entity.player.Player player) {
        return potency == null ? 1f : (float) Math.clamp(potency.applyAsDouble(player), 0, 1);
    }

    /** A might multiplier at this potency: x1.75 at half potency is x1.375. */
    public static float atPotency(float multiplier, float potency) {
        return 1 + (multiplier - 1) * potency;
    }

    public float inventoryShare() { return inventoryShare; }

    /**
     * Gives it a mode instead of a meter: no corruption grows, the first mode declared is the one it starts in, and
     * right-click in hand switches to the next (sneak + right-click: the one before). Each mode is a level, so
     * minLevel() and Wielder.at() read modes. The mode is kept on the item.
     */
    public Uniqueness mode(String name, int rgb) {
        this.modes = true;
        levels.add(new Level(name, levels.size(), rgb));
        return this;
    }

    public boolean hasModes() { return modes; }

    private boolean castsInModes;

    /**
     * It has modes and abilities to cast (The Fate Spindle: Sealed, Unsealed). The Uniqueness key casts the picked
     * ability, sneak + key opens the list, and only sneak + right-click in hand switches the mode. An ability declared
     * with .power(power, mode) answers in that mode alone and is greyed out in the others; the rest answer in every
     * mode. Each mode keeps its own pick, but picking one that answers in every mode picks it for all of them.
     */
    public Uniqueness castsInModes() { this.castsInModes = true; return this; }

    /** True if its modes are switched only by sneak + right-click, and its key casts (castsInModes). */
    public boolean isCastInModes() { return castsInModes && modes; }

    /** Ticks after a switch before the mode can be switched again (3 s if not set). */
    public Uniqueness modeSwitchCooldown(int ticks) { this.modeSwitchCooldown = Math.max(0, ticks); return this; }

    public int modeSwitchCooldown() { return modeSwitchCooldown; }

    /**
     * Its modes turn by themselves, like a circle (The Unbroken Circle): mode 0 lasts secondsPerMode[0] seconds worn
     * (or carried, if it is not onlyWhenWorn), then mode 1, ... and after the last, mode 0 again (one whole circle).
     * Right-click in hand no longer switches it. Every boon hears UniquenessBoon.turned and every downside
     * UniquenessDrawback.modeSwitched at each turn. The HUD counts down the seconds left in the current mode.
     */
    public Uniqueness turns(int... secondsPerMode) { this.turnSeconds = secondsPerMode.clone(); return this; }

    public boolean turnsByItself() { return turnSeconds != null; }

    /** How long mode 'mode' lasts when it turns by itself (seconds). */
    public int turnSeconds(int mode) {
        return turnSeconds == null || turnSeconds.length == 0 ? 0 : turnSeconds[Math.min(mode, turnSeconds.length - 1)];
    }

    /** Worn in the chest slot, it lets the wearer glide like an elytra (and never wears out). */
    public Uniqueness glides() { this.glides = true; return this; }

    /** The mode index of this stack (0 when it has none, or for an empty stack). */
    public int mode(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        int mode = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getIntOr(MODE, 0);
        return Math.clamp(mode, 0, Math.max(0, levels.size() - 1));
    }

    /** Puts this stack in a mode; every mode past the first makes it shimmer (unless noModeGlint), then onModeSet runs. */
    public void setMode(ItemStack stack, int mode) {
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack,
                tag -> tag.putInt(MODE, mode));
        if (mode > 0 && !noModeGlint) stack.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        else stack.remove(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        if (onModeSet != null) onModeSet.accept(stack, mode);
    }

    private java.util.function.ObjIntConsumer<ItemStack> onModeSet;
    private boolean noModeGlint;

    /**
     * Runs on the stack each time it is put in a mode (The Fool's Mask unsealed: another worn look, set with
     * DataComponents.EQUIPPABLE). Keep it to the stack: it also runs where no player is at hand.
     */
    public Uniqueness onModeSet(java.util.function.ObjIntConsumer<ItemStack> onModeSet) { this.onModeSet = onModeSet; return this; }

    /** Modes past the first do not make it shimmer (a worn look that shows its mode by itself). */
    public Uniqueness noModeGlint() { this.noModeGlint = true; return this; }

    /** Hides parts of the tooltip behind keys (Shift, Alt, Ctrl) instead of the plain lore. */
    public Uniqueness tooltip(net.lukario.circleofinevitability.item.tooltip.HiddenTooltip tooltip) { this.tooltip = tooltip; return this; }

    public net.lukario.circleofinevitability.item.tooltip.HiddenTooltip tooltip() { return tooltip; }

    /** What its corruption is called on the HUD, in messages and in the ability list ("Corruption" if not set). */
    public Uniqueness meter(String name) { this.meter = name; return this; }

    public String meter() { return meter; }

    /**
     * The standard meter (StandardMeter) that The Red Priest, The Justiciar, The Black Emperor and The Death Lantern
     * share: it is called 'meter', its four levels 'levelNames' start at 0, 25, 50 and 75 in the colours 'rgbs',
     * Sequence 0 needs the last level and Sequence 1-2 the third, there is no return from the last, it grows 1/8 a
     * second carried (+0.5 / 0.25 / 0.1 / 0.05 per cast by Sequence 0 / 1-2 / 3-4 / 5+), fades 0.5 a second put
     * away, and it casts every 0.2 s. Call it instead of .meter/.level/.gate/.noReturnFrom/.corruption/.cooldown.
     */
    public Uniqueness standardMeter(String meter, String[] levelNames, int... rgbs) {
        return StandardMeter.apply(this, meter, levelNames, rgbs);
    }

    private java.util.function.DoubleToIntFunction hiddenMeter;

    /**
     * Hides the meter's number and level from its bearer (The Death Lantern): the HUD shows only the meter's name and
     * its picture in a colour that follows the meter ('colour' gives 0xRRGGBB for a value 0..100), the level messages
     * only say that the colour changed, the ability list and the tooltip name no number and no current level. The
     * bearer has to judge it by the colour.
     */
    public Uniqueness hiddenMeter(java.util.function.DoubleToIntFunction colour) { this.hiddenMeter = colour; return this; }

    /** True if the meter is read by colour alone (hiddenMeter). */
    public boolean meterHidden() { return hiddenMeter != null; }

    /** The colour of this meter value: the hiddenMeter colour, or else the colour of its level. */
    public int meterColour(double corruption) {
        return hiddenMeter != null ? hiddenMeter.applyAsInt(Math.clamp(corruption, 0, MAX)) : level(levelAt(corruption)).rgb();
    }

    /**
     * Instead of a flat damageDealt: every blow is multiplied by a roll between min and max. skew < 1 leans the rolls
     * toward max, > 1 toward min (the average is min + (max - min) / (1 + skew)).
     */
    public Uniqueness damageDealt(float min, float max, float skew) {
        dealtMin = min; dealtMax = max; dealtSkew = skew;
        return this;
    }

    /** Instead of a flat damageTaken: the share of each hit still taken is rolled between min and max (as above). */
    public Uniqueness damageTaken(float min, float max, float skew) {
        takenMin = min; takenMax = max; takenSkew = skew;
        return this;
    }

    /** A power beyond the lent abilities (UniquenessBoon): it works while the uniqueness is carried or bound. */
    public Uniqueness boon(UniquenessBoon boon) { boons.add(boon); return this; }

    public List<UniquenessBoon> boons() { return List.copyOf(boons); }

    private static float roll(net.minecraft.util.RandomSource random, float min, float max, float skew) {
        return min + (max - min) * (float) Math.pow(random.nextFloat(), skew);
    }

    /** The multiplier on one blow the wielder deals (rolled if declared so). */
    public float rollDealt(net.minecraft.util.RandomSource random) {
        return dealtMin >= 0 ? roll(random, dealtMin, dealtMax, dealtSkew) : damageDealt;
    }

    /** The share of one hit the wielder still takes (rolled if declared so). */
    public float rollTaken(net.minecraft.util.RandomSource random) {
        return takenMin >= 0 ? roll(random, takenMin, takenMax, takenSkew) : damageTaken;
    }

    /** The picture next to the corruption counter on the HUD (textures/gui/<image>.png). */
    public Uniqueness hudIcon(String image) { this.hudIcon = image; return this; }

    public String hudIcon() { return hudIcon; }

    /**
     * Abilities that differ from player to player (The Key With No Door: every ability its bearer has seen cast), added
     * after the fixed ones. Ask for them with powers(player); powers() still lists only the fixed ones.
     */
    public Uniqueness playerPowers(java.util.function.Function<ServerPlayer, List<UniquePower>> more) { this.playerPowers = more; return this; }

    /**
     * Turns a cast into another just before it goes off, before its cooldown or any downside is asked (The Key With No
     * Door: while you walk the spirit world, its key only takes you out). Return 'power' to leave it as it is.
     */
    public Uniqueness redirect(java.util.function.BiFunction<ServerPlayer, UniquePower, UniquePower> redirect) { this.redirect = redirect; return this; }

    /** The ability that really goes off when 'power' is cast (redirect). */
    public UniquePower redirected(ServerPlayer player, UniquePower power) {
        if (redirect == null || power == null) return power;
        UniquePower to = redirect.apply(player, power);
        return to == null ? power : to;
    }

    /**
     * It has no meter at all (The Key With No Door): nothing grows, no counter by the hotbar, no level messages, no
     * meter in the ability list (whose hint line is 'pickerHint' instead). Pair it with .corruption(0, s -> 0, 0).
     */
    public Uniqueness noMeter(String pickerHint) { this.noMeterHint = pickerHint; return this; }

    public boolean hasNoMeter() { return noMeterHint != null; }

    public String noMeterHint() { return noMeterHint == null ? "" : noMeterHint; }

    /** The Uniqueness key also finds it anywhere in the inventory, not only in a hand (after every worn and held one). */
    public Uniqueness keyFromInventory() { this.keyFromInventory = true; return this; }

    public boolean answersKeyFromInventory() { return keyFromInventory; }

    private boolean passive;

    /**
     * It lends nothing to cast (The Fool's Mask): every power it has is a boon that is always on or goes off by itself.
     * The Uniqueness key passes it by (R and sneak + R go to the next Uniqueness on you, and with none left R says that
     * this one works by itself), right-click in hand puts on one that is worn (swapping what is worn there, like
     * armour), and the tooltip (MeterTooltip) talks of powers instead of abilities to cast. Its meter still grows while
     * it is carried, and still gates its boons by their minLevel. Declare no .pathway or .power with it. With .mode(...)
     * (The Fool's Mask: Sealed, Unsealed) sneak + right-click in hand switches its mode.
     */
    public Uniqueness passive() { this.passive = true; return this; }

    /** True if it lends nothing to cast: everything it does happens by itself (passive). */
    public boolean isPassive() { return passive; }

    /**
     * Its powers say themselves why they did not go off ("ready again in 8 s", "aim at a creature"...), so a power that
     * returns false is not followed by the generic "found nothing to act on", which would cover their own reason on
     * the action bar (The Key With No Door: a second cast while resting showed only the generic line).
     */
    public Uniqueness powersExplainRefusals() { this.powersExplainRefusals = true; return this; }

    public boolean explainsRefusals() { return powersExplainRefusals; }

    public Uniqueness drawback(UniquenessDrawback drawback) { drawbacks.add(drawback); return this; }

    private float suppresses;

    /**
     * It holds back other sealed artifacts' downsides on its bearer (item/artifacts/Suppression): 'worn' (0..1) while
     * worn (or carried, for one that need not be worn), that x inventoryShare from the inventory. Never its own.
     */
    public Uniqueness suppresses(float worn) { this.suppresses = Math.clamp(worn, 0f, 1f); return this; }

    public float suppresses() { return suppresses; }

    public Uniqueness effects(Effects effects) { this.effects = effects; return this; }

    // ---------- a list and a guard of its own (The Key With No Door's forms; both unset by default)

    private java.util.function.BiConsumer<ServerPlayer, ItemStack> picker;
    private java.util.function.BiFunction<ServerPlayer, UniquePower, Component> guard;

    /**
     * Opens this list instead of the usual one when its bearer sneaks + uses it (or presses sneak + R). 'stack' is the
     * copy they used (EMPTY when the list was opened without one). Unset, the usual list opens.
     */
    public Uniqueness picker(java.util.function.BiConsumer<ServerPlayer, ItemStack> picker) { this.picker = picker; return this; }

    public java.util.function.BiConsumer<ServerPlayer, ItemStack> picker() { return picker; }

    private java.util.function.BiConsumer<ServerPlayer, ItemStack> chooserList;

    /**
     * What opens when this one is clicked in the multi-Uniqueness chooser (UniquenessKey: "which one does R use?").
     * Unset, the chooser opens its sneak + R list (picker). For a sneak + R that does something on its own and is not
     * a list (the Mist Sphere weaves its Vortex when an enemy is near), so picking it in a list never sets off a power.
     */
    public Uniqueness chooserList(java.util.function.BiConsumer<ServerPlayer, ItemStack> list) { this.chooserList = list; return this; }

    public java.util.function.BiConsumer<ServerPlayer, ItemStack> chooserList() { return chooserList; }

    private boolean castsOnlyFromKey;

    /**
     * A plain right-click with it in hand does nothing (no cast, no effects): only the Uniqueness key (R) casts it.
     * Sneak + right-click still works (useScreen or its list). The Hanged Man's glove.
     */
    public Uniqueness castsOnlyFromKey() { this.castsOnlyFromKey = true; return this; }

    public boolean keyOnly() { return castsOnlyFromKey; }

    private java.util.function.BiConsumer<ServerPlayer, ItemStack> useScreen;

    /**
     * Opens this when its bearer sneaks + right-clicks the item itself, so sneak + R and sneak + right-click can do two
     * different things (The Hanged Man: sneak + right-click sets the souls, sneak + R picks the ability). 'stack' is
     * the copy they used. Unset, sneak + right-click does what sneak + R does (picker, or the usual list).
     */
    public Uniqueness useScreen(java.util.function.BiConsumer<ServerPlayer, ItemStack> screen) { this.useScreen = screen; return this; }

    public java.util.function.BiConsumer<ServerPlayer, ItemStack> useScreen() { return useScreen; }

    /**
     * Asked before every cast from the item or the key, after redirect and before any cooldown or downside: non-null
     * refuses the cast with that message (nothing is spent). Unlike a downside's blocksCast it also holds for the
     * exempt (creative, the Unshadowed helmet). Unset, nothing is refused.
     */
    public Uniqueness guard(java.util.function.BiFunction<ServerPlayer, UniquePower, Component> guard) { this.guard = guard; return this; }

    /** The guard's refusal of this cast now, or null. */
    public Component refusal(ServerPlayer player, UniquePower power) {
        if (guard == null || player == null || power == null) return null;
        try {
            return guard.apply(player, power);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("The guard of {} failed", id, e);
            return null;
        }
    }

    private java.util.function.Function<ServerPlayer, Component> whenLocked;

    /**
     * Something keeps the player from using any artifact (a silence, a root), and this uniqueness may know what: its own words
     * then stand over the hotbar in place of the general line in the chat. Null leaves that line. It only says why: the
     * lock itself is not this one's to lift (The Fate Spindle: the silence after its Words of Fate, with the seconds left).
     */
    public Uniqueness whenLocked(java.util.function.Function<ServerPlayer, Component> why) { this.whenLocked = why; return this; }

    /** Its own words for the lock on this player now, or null. */
    public Component whyLocked(ServerPlayer player) {
        return whenLocked == null || player == null ? null : whenLocked.apply(player);
    }

    /** Registers its item (one per uniqueness: there is only one of each in the world, in spirit). */
    public RegistryObject<Item> register(DeferredRegister<Item> items, Item.Properties properties) {
        if (attackDamage >= 0) {
            var modifiers = ItemAttributeModifiers.builder()
                    .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, attackDamage - 1,
                            AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                    .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, attackSpeed,
                            AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            if (extraReach > 0) modifiers.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(
                    Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, id + "_reach"), extraReach,
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            properties = properties.attributes(modifiers.build());
        }
        if (armor >= 0) {
            var slotGroup = EquipmentSlotGroup.bySlot(wornSlot);
            Identifier armorId = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, id + "_armor");
            properties = properties.attributes(ItemAttributeModifiers.builder()
                    .add(Attributes.ARMOR, new AttributeModifier(armorId, armor, AttributeModifier.Operation.ADD_VALUE), slotGroup)
                    .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(armorId, toughness, AttributeModifier.Operation.ADD_VALUE), slotGroup)
                    .add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(armorId, knockbackResistance,
                            AttributeModifier.Operation.ADD_VALUE), slotGroup)
                    .build());
        }
        if (worn) properties = properties.component(net.minecraft.core.component.DataComponents.EQUIPPABLE,
                net.minecraft.world.item.equipment.Equippable.builder(wornSlot)
                        .setAsset(ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID,
                                Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, id)))
                        .setEquipSound(SoundEvents.ARMOR_EQUIP_GOLD).build());
        if (glides) properties = properties.component(net.minecraft.core.component.DataComponents.GLIDER, net.minecraft.util.Unit.INSTANCE);
        Item.Properties finalProperties = properties;
        item = items.register(id, () -> new UniquenessItem(finalProperties, this));
        return item;
    }

    // ---------- reading

    public String id() { return id; }

    /** True if it lends every ability of this Pathway. */
    public boolean lendsPathway(String pathway) { return pathways.contains(pathway); }

    /** Its item (after register). */
    public Item item() { return item.get(); }

    public String name() { return name; }

    /** True for a stack of this uniqueness (never for an empty stack). */
    public boolean is(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof UniquenessItem item && item.uniqueness() == this;
    }

    /** The stack of this uniqueness the player wears in its slot (wornSlot), or ItemStack.EMPTY when it is not worn there. */
    public ItemStack wornStack(net.minecraft.world.entity.player.Player player) {
        if (player == null) return ItemStack.EMPTY;
        ItemStack worn = player.getItemBySlot(wornSlot);
        return is(worn) ? worn : ItemStack.EMPTY;
    }

    /** True while the player wears this uniqueness in its slot (wornSlot: a crown on the head, boots on the feet...). */
    public boolean wornBy(net.minecraft.world.entity.player.Player player) {
        return !wornStack(player).isEmpty();
    }
    public List<Level> levels() { return List.copyOf(levels); }
    public List<UniquenessDrawback> drawbacks() { return List.copyOf(drawbacks); }
    public Effects effects() { return effects; }
    public int cooldown() { return cooldown; }
    public float damageTaken() { return damageTaken; }
    public float damageDealt() { return damageDealt; }
    public float killHeal() { return killHeal; }
    public int noReturnFrom() { return noReturnFrom; }
    public double gainPerSecond() { return gainPerSecond; }
    public double recoverPerSecond() { return recoverPerSecond; }
    public double perCast(int sequence) { return Math.max(0, perCast.applyAsDouble(sequence)); }

    public Level level(int index) {
        return levels.isEmpty() ? new Level("Corrupted", 0, 0xC03030) : levels.get(Math.clamp(index, 0, levels.size() - 1));
    }

    /** The level index of this corruption. */
    public int levelAt(double corruption) {
        int index = 0;
        for (int i = 0; i < levels.size(); i++) if (corruption >= levels.get(i).from()) index = i;
        return index;
    }

    /** The level index an ability of this Sequence needs. */
    public int requiredLevel(int sequence) {
        return Math.clamp(gate.applyAsInt(sequence), 0, Math.max(0, levels.size() - 1));
    }

    /** Everything it lends, strongest Sequence first: at each Sequence its own abilities, then the Pathway's. */
    public List<UniquePower> powers() {
        if (powers == null) {
            List<UniquePower> list = new ArrayList<>(extraPowers);
            for (String pathway : pathways) {
                // A Pathway whose keys open wheels lends the wheels' entries one by one, not the keys themselves
                // (a key cast unbound would only fire a random entry of its wheel).
                var catalog = AbilityCatalog.all();          // (loads every Pathway's wheels first)
                boolean wheels = net.lukario.circleofinevitability.menu.AbilityWheel.registered().stream()
                        .anyMatch(wheel -> wheel.pathway().equals(pathway));
                catalog.values().stream()
                        .filter(p -> p.cast().pathway().equals(pathway) && p.cast().copyable())
                        .filter(p -> p.cast().entry() != null || (wheelKeysOf.containsKey(pathway)
                                ? !wheelKeysOf.get(pathway).contains(p.cast().key()) : !wheels))
                        .sorted(Comparator.comparing(AbilityCatalog.Power::name))
                        .forEach(p -> list.add(UniquePower.fromCatalog(p)));
                for (var wheel : net.lukario.circleofinevitability.menu.AbilityWheel.registered()) if (wheel.pathway().equals(pathway))
                    for (var entry : wheel.entries()) if (!entry.copyable() && alsoLent.contains(entry.key())) list.addAll(UniquePower.fromEntry(wheel, entry));
            }
            list.sort(Comparator.comparingInt(UniquePower::sequence));   // stable: own abilities stay first
            powers = List.copyOf(list);
        }
        return powers;
    }

    public UniquePower power(String powerId) {
        for (UniquePower power : powers()) if (power.id().equals(powerId)) return power;
        return null;
    }

    /** Everything it lends this player: the fixed powers(), then its playerPowers for them. */
    public List<UniquePower> powers(ServerPlayer player) {
        if (playerPowers == null || player == null) return powers();
        List<UniquePower> list = new ArrayList<>(powers());
        try {
            List<UniquePower> more = playerPowers.apply(player);
            if (more != null) list.addAll(more);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("The abilities {} lends one player failed", id, e);
        }
        return list;
    }

    /** One of the abilities it lends this player (powers(player)), by id. */
    public UniquePower power(ServerPlayer player, String powerId) {
        if (playerPowers == null) return power(powerId);
        for (UniquePower power : powers(player)) if (power.id().equals(powerId)) return power;
        return null;
    }

    // ---------- the wielder's corruption (saved per player, survives relogging)

    public CompoundTag state(ServerPlayer player) {
        return SealedArtifactItem.state(player, id);
    }

    public double corruption(ServerPlayer player) {
        return state(player).getDoubleOr(CORRUPTION, 0);
    }

    public void setCorruption(ServerPlayer player, double value) {
        state(player).putDouble(CORRUPTION, Math.clamp(value, 0, MAX));
    }

    public void addCorruption(ServerPlayer player, double amount) {
        setCorruption(player, corruption(player) + amount);
    }

    public boolean bound(ServerPlayer player) {
        return state(player).getBooleanOr(BOUND, false);
    }

    public Wielder wielder(ServerLevel level, ServerPlayer player, ItemStack carried) {
        double corruption = corruption(player);
        return new Wielder(this, level, player, carried, corruption, modes ? mode(carried) : levelAt(corruption), state(player));
    }

    public ResourceKey<DamageType> damageType() {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, id));
    }

    /** Damage dealt by the uniqueness to its own wielder: never softened by its protection. */
    public DamageSource damage(ServerLevel level) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(damageType()));
    }

    /** The selected ability (shared by every copy on this player), or else the strongest one the corruption reaches. */
    public UniquePower selected(ServerPlayer player) {
        UniquePower power = power(player, state(player).getStringOr(SELECTED, ""));
        if (power != null) return power;
        int now = levelAt(corruption(player));
        List<UniquePower> all = powers(player);
        for (UniquePower each : all) if (requiredLevel(each.sequence()) <= now) return each;
        return all.isEmpty() ? null : all.getLast();
    }

    /** The ability last selected for this mode, else the first that works in it (null: none does). Each mode keeps its own. */
    public UniquePower selectedIn(ServerPlayer player, int mode) {
        UniquePower power = power(state(player).getStringOr(SELECTED + "_" + mode, ""));
        if (power != null && (powerMode(power) < 0 || powerMode(power) == mode)) return power;
        List<UniquePower> here = powersIn(mode);
        return here.isEmpty() ? null : here.getFirst();
    }

    /** Selects an ability for one mode (selectedIn): the key casts it whenever the uniqueness is in that mode. */
    public void selectIn(ServerPlayer player, int mode, UniquePower power) {
        state(player).putString(SELECTED + "_" + mode, power.id());
        if (isCastInModes() && powerMode(power) < 0)                    // one that answers in every mode: the pick of all of them
            for (int i = 0; i < levels.size(); i++) state(player).putString(SELECTED + "_" + i, power.id());
    }

    public void select(ServerPlayer player, UniquePower power) {
        state(player).putString(SELECTED, power.id());
    }

    // ---------- once a second (UniquenessItem.carriedTick)

    /**
     * Grows or fades the corruption, binds it at the level of no return, shows the HUD counter and runs every
     * downside's second(). 'carried' is the stack on the player, or EMPTY.
     */
    public void second(ServerLevel level, ServerPlayer player, ItemStack carried) {
        if (modes) {
            if (turnsByItself()) turn(level, player, carried);
            tickPowers(new Wielder(this, level, player, carried, 0, mode(carried), state(player)));
            return;
        }
        CompoundTag state = state(player);
        double corruption = corruption(player);
        boolean bound = bound(player);
        if (carried.isEmpty() && bound) carried = UniquenessItem.recall(this, level, player);
        if (!carried.isEmpty()) corruption += net.lukario.circleofinevitability.item.artifacts.Suppression.scale(player, id, gainPerSecond * potency(player));
        else corruption -= recoverPerSecond;
        corruption = Math.clamp(corruption, 0, MAX);
        state.putDouble(CORRUPTION, corruption);
        int now = levelAt(corruption);
        // It cannot take root in whoever wears the Unshadowed helmet (Suppression.complete); the corruption still grows,
        // so the stronger powers still wake.
        if (!carried.isEmpty() && !bound && now >= noReturnFrom && !net.lukario.circleofinevitability.item.artifacts.Suppression.complete(player)) {
            state.putBoolean(BOUND, true);
            player.sendSystemMessage(Component.literal(name + " has taken root in you. You can no longer put it away.")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            Spells.sound(level, player.position(), SoundEvents.WITHER_SPAWN, .5f, .6f);
        }
        int seen = state.getIntOr(LEVEL_SEEN, -1);
        if (now != seen && (!carried.isEmpty() || corruption <= 0) && !hasNoMeter()) {
            state.putInt(LEVEL_SEEN, now);
            if (now > seen && !carried.isEmpty() && meterHidden()) {
                int colour = meterColour(corruption);
                player.sendSystemMessage(Component.literal(name + ": its " + meter.toLowerCase(java.util.Locale.ROOT) + " shifts colour.")
                        .withStyle(style -> style.withColor(TextColor.fromRgb(colour))));
                effects.levelReached(level, player, level(now));
            } else if (now > seen && !carried.isEmpty()) {
                player.sendSystemMessage(Component.literal(name + ": " + meter.toLowerCase(java.util.Locale.ROOT) + " is ").append(level(now).label())
                        .append(Component.literal(".")).withStyle(ChatFormatting.GRAY));
                effects.levelReached(level, player, level(now));
            }
        }
        showHud(player, corruption, !carried.isEmpty());
        tickPowers(new Wielder(this, level, player, carried, corruption, now, state));
    }

    // ---------- modes that turn by themselves (turns)

    public static final String TURN_LEFT = "turn_left", CIRCLES = "circles";

    /** One second of a turning uniqueness: count down while it works for them, turn to the next mode at 0. */
    private void turn(ServerLevel level, ServerPlayer player, ItemStack carried) {
        String hud = id + "_turn";
        if (carried.isEmpty()) {
            HudCounter.hide(player, hud);
            return;
        }
        CompoundTag state = state(player);
        int mode = mode(carried);
        int left = state.getIntOr(TURN_LEFT, turnSeconds(mode));
        Wielder wielder = new Wielder(this, level, player, carried, 0, mode, state);
        if (wielder.empowered()) {
            if (--left <= 0) {
                mode = (mode + 1) % levels.size();
                turnTo(level, player, carried, mode);
                left = turnSeconds(mode);
            }
            state.putInt(TURN_LEFT, left);
        }
        Level now = level(mode);
        // Standing still (not worn): the counter goes grey instead of growing a longer label.
        HudCounter.show(player, hud, hudIcon, now.name(), Math.max(0, left), turnSeconds(mode), wielder.empowered() ? now.rgb() : 0x808080);
    }

    /**
     * Turns 'carried' into mode 'to' now (a turning uniqueness's own clock, a downside resetting it, a command, a test):
     * the message, the look, every downside's modeSwitched and every boon's turned. Turning into mode 0 from the last
     * mode closes a circle (state CIRCLES counts them).
     */
    public void turnTo(ServerLevel level, ServerPlayer player, ItemStack carried, int to) {
        int from = mode(carried);
        setMode(carried, to);
        CompoundTag state = state(player);
        state.putInt(TURN_LEFT, turnSeconds(to));
        if (to == 0 && from == levels.size() - 1) state.putInt(CIRCLES, state.getIntOr(CIRCLES, 0) + 1);
        Level mode = level(to);
        player.sendOverlayMessage(Component.literal(name + ": ").append(mode.label()));
        effects.levelReached(level, player, mode);
        Wielder wielder = new Wielder(this, level, player, carried, 0, to, state);
        for (UniquenessDrawback drawback : drawbacks)
            if (UniquenessItem.active(drawback, wielder)) {
                drawback.modeSwitched(wielder, to);
                drawback.turned(wielder, from, to);
            }
        for (UniquenessBoon boon : boons)
            if (boon.worksFor(wielder)) boon.turned(wielder, from, to);
    }

    /** Every boon's and downside's second(). */
    private void tickPowers(Wielder wielder) {
        ServerPlayer player = wielder.player();
        for (UniquenessBoon boon : boons) {
            try {
                if (boon.worksFor(wielder)) boon.second(wielder);
                else boon.idle(wielder);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A {} power failed", id, e);
            }
        }
        for (UniquenessDrawback drawback : drawbacks) {
            try {
                // Suppressed (item/artifacts/Suppression): a suffering wielder's downsides run fewer of their seconds.
                if (wielder.suffering() && !net.lukario.circleofinevitability.item.artifacts.Suppression.dilate(player, id,
                        id + "/" + drawback.getClass().getSimpleName())) continue;
                drawback.second(wielder);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A {} downside failed", id, e);
            }
            if (!player.isAlive()) return;
        }
    }

    /** The corruption counter next to the hotbar: "High 63/100" in the level's colour, with the meter's picture. */
    public void showHud(ServerPlayer player, double corruption, boolean carried) {
        String key = id + "_corruption";
        if (hasNoMeter() || (!carried && corruption <= 0)) {
            HudCounter.hide(player, key);
            return;
        }
        if (meterHidden()) {                                   // no number, no level: the name and picture in its colour
            HudCounter.show(player, key, hudIcon, meter, 0, HudCounter.COLOUR_ONLY, meterColour(corruption));
            return;
        }
        Level level = level(levelAt(corruption));
        HudCounter.show(player, key, hudIcon, level.name(), (int) Math.floor(corruption), (int) MAX, level.rgb());
    }

    /** Forgets this player's corruption (death, a test). */
    public void reset(ServerPlayer player) {
        CompoundTag state = state(player);
        state.putDouble(CORRUPTION, 0);
        state.putBoolean(BOUND, false);
        state.putInt(LEVEL_SEEN, -1);
        HudCounter.hide(player, id + "_corruption");
    }

    // ---------- forms (a second shape on top of its meter: The Justiciar's sword and brass book)

    public static final String FORM = "uniqueness_form";

    /**
     * One shape it can take, kept on the item: its name, its colour, and whether it is still a weapon in that shape
     * (a book is not: its attack damage and speed are taken off the stack while it is one).
     */
    public record Form(String name, int rgb, boolean weapon, String hint) {
        public Component label() {
            return Component.literal(name).withStyle(s -> s.withColor(TextColor.fromRgb(rgb)));
        }
    }

    private final List<Form> forms = new ArrayList<>();
    private final java.util.Map<String, Integer> powerForms = new java.util.HashMap<>();
    private final java.util.IdentityHashMap<Object, Integer> partForms = new java.util.IdentityHashMap<>();
    private int formSwitchCooldown = 20 * 3;

    /**
     * Gives it another shape (declare the first, the one it starts in, first). Unlike modes, forms sit beside the meter:
     * the corruption and its levels go on as before. The ability list (sneak + use) gets a first row that changes the
     * form; abilities, boons and downsides declared with a form (power/boon/drawback(form, ...)) work only in it, the
     * rest in every form. The item model can read the form: custom model data flag 0 is on in every form past the first.
     */
    public Uniqueness form(String name, int rgb, boolean weapon, String hint) {
        forms.add(new Form(name, rgb, weapon, hint));
        return this;
    }

    public boolean hasForms() { return forms.size() > 1; }

    public List<Form> forms() { return List.copyOf(forms); }

    public Form form(int index) {
        return forms.isEmpty() ? new Form(name, 0xFFFFFF, true, "") : forms.get(Math.clamp(index, 0, forms.size() - 1));
    }

    /** Ticks after a change of form before it can change again (3 s if not set). */
    public Uniqueness formSwitchCooldown(int ticks) { this.formSwitchCooldown = Math.max(0, ticks); return this; }

    public int formSwitchCooldown() { return formSwitchCooldown; }

    /** Lends one more ability of its own that answers only in this form. */
    public Uniqueness power(int form, UniquePower power) {
        extraPowers.add(power);
        powerForms.put(power.id(), form);
        return this;
    }

    /** A boon that works only in this form (outside it, it is idle, as if put away). */
    public Uniqueness boon(int form, UniquenessBoon boon) {
        boons.add(boon);
        partForms.put(boon, form);
        return this;
    }

    /** A downside that acts only in this form. */
    public Uniqueness drawback(int form, UniquenessDrawback drawback) {
        drawbacks.add(drawback);
        partForms.put(drawback, form);
        return this;
    }

    /** The only form this ability answers in, or -1 for every form. */
    public int powerForm(UniquePower power) {
        return powerForms.getOrDefault(power.id(), -1);
    }

    /** The only form this boon or downside works in, or -1 for every form. */
    public int partForm(Object boonOrDrawback) {
        return partForms.getOrDefault(boonOrDrawback, -1);
    }

    /** True if this boon or downside works in the form the wielder's stack is in now. */
    public boolean inForm(Object boonOrDrawback, Wielder wielder) {
        int only = partForm(boonOrDrawback);
        return only < 0 || only == wielder.form();
    }

    /** True if this ability answers in 'form'. */
    public boolean answersIn(UniquePower power, int form) {
        int only = powerForm(power);
        return only < 0 || only == form;
    }

    /** The form index of this stack (0 when it has none, or for an empty stack). */
    public int form(ItemStack stack) {
        if (stack.isEmpty() || forms.size() < 2) return 0;
        int form = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getIntOr(FORM, 0);
        return Math.clamp(form, 0, forms.size() - 1);
    }

    /** Puts this stack in a form: the saved index, the model flag, and its weapon stats on or off. */
    public void setForm(ItemStack stack, int form) {
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack,
                tag -> tag.putInt(FORM, form));
        if (form > 0) stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                new net.minecraft.world.item.component.CustomModelData(List.of(), List.of(true), List.of(), List.of()));
        else stack.remove(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
        var attributes = net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS;
        if (form(form).weapon()) stack.set(attributes, new ItemStack(stack.getItem()).get(attributes));
        else stack.set(attributes, ItemAttributeModifiers.EMPTY);
    }

    /** The ability last picked in this form, else the strongest one the meter reaches that answers in it. */
    public UniquePower selectedInForm(ServerPlayer player, int form) {
        UniquePower power = power(state(player).getStringOr(SELECTED + "_form_" + form, ""));
        if (power != null && answersIn(power, form)) return power;
        int now = levelAt(corruption(player));
        UniquePower fallback = null;
        for (UniquePower each : powers()) {
            if (!answersIn(each, form)) continue;
            if (requiredLevel(each.sequence()) <= now) return each;
            fallback = each;
        }
        return fallback;
    }

    /** Picks the ability use casts while it is in this form (each form keeps its own pick). */
    public void selectInForm(ServerPlayer player, int form, UniquePower power) {
        state(player).putString(SELECTED + "_form_" + form, power.id());
    }

    // ---------- tooltip

    public List<Component> lore() {
        if (tooltip != null) return List.of();              // drawn by the HiddenTooltip instead
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("tooltip.circle_of_inevitability." + id + ".power"));
        lines.add(Component.literal("Tier VI · Uniqueness · every " + String.join(" and ", pathways) + " ability")
                .withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal(worn
                ? "Wear it. Uniqueness key (R): cast the selected ability. Sneak + key: choose one. Right-click in hand works too."
                : "Right-click: cast the selected ability. Sneak + right-click: choose one."));
        StringBuilder gates = new StringBuilder();
        for (int i = 1; i < levels.size(); i++) {
            int index = i;
            List<Integer> sequences = new ArrayList<>();
            for (int sequence = 0; sequence <= 9; sequence++) if (requiredLevel(sequence) == index) sequences.add(sequence);
            if (sequences.isEmpty()) continue;
            if (!gates.isEmpty()) gates.append(", ");
            gates.append("Sequence ").append(sequences.size() == 1 ? sequences.getFirst()
                    : sequences.getFirst() + "-" + sequences.getLast()).append(" needs ").append(levels.get(i).name());
        }
        if (!gates.isEmpty()) lines.add(Component.literal(gates + ".").withStyle(ChatFormatting.RED));
        if (noReturnFrom < levels.size())
            lines.add(Component.literal("From " + levels.get(noReturnFrom).name() + " it can never be put away.")
                    .withStyle(ChatFormatting.DARK_RED));
        if (dealtMin >= 0)
            lines.add(Component.literal("+ Disordered scales: your blows deal x" + dealtMin + " to x" + dealtMax + " (about x"
                    + String.format(java.util.Locale.ROOT, "%.1f", dealtMin + (dealtMax - dealtMin) / (1 + dealtSkew)) + ")"
                    + (takenMin >= 0 ? "; hits on you are cut to " + Math.round(takenMin * 100) + "-" + Math.round(takenMax * 100)
                    + "% (about " + Math.round(100 * (takenMin + (takenMax - takenMin) / (1 + takenSkew))) + "%)" : "") + ".")
                    .withStyle(ChatFormatting.GOLD));
        for (UniquenessBoon boon : boons)
            lines.add(Component.literal("+ ").append(boon.describe()).withStyle(ChatFormatting.GOLD));
        for (UniquenessDrawback drawback : drawbacks)
            lines.add(Component.literal("• ").append(drawback.describe()).withStyle(ChatFormatting.DARK_RED));
        lines.add(Component.translatable("tooltip.circle_of_inevitability." + id + ".containment"));
        return lines;
    }
}
