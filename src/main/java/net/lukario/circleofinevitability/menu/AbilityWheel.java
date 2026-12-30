package net.lukario.circleofinevitability.menu;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * A wheel of spells on one key: a round menu of entries, each with its own Sequence, spirituality cost and
 * cooldown. Entries above the player's Sequence are greyed out, the cost and cooldown are written under each one,
 * and the last pick is saved on the player so a sneak press can cast it again without the screen:
 *
 *   private static final AbilityWheel SPELLS = AbilityWheel.create("my_pathway_spells", "Spells")
 *           .entry("fire",  "my_pathway/fire",  "Fireball", 6, 1250, 40,  MyPathway::fireball)
 *           .description("Throw a fireball that bursts where it lands, setting everything near it alight.")
 *           .entry("storm", "my_pathway/storm", "Storm",    4, 5000, 200, MyPathway::storm)
 *           .description("A storm over where you aim: lightning strikes the enemies under it every second.")
 *           .onCast((player, sl, entry) -> addStack(player, sl));        // after every cast that went off
 *
 *   // in the key's ability, once the Pathway and the Sequence of the key are checked:
 *   if (player.isShiftKeyDown()) SPELLS.quickCast(player);              // the last pick (no last pick: the wheel)
 *   else SPELLS.open(player);
 *
 * - .description("..."): right after an entry, what it does. It is shown as a tooltip when the mouse is over the
 *   entry's icon in the wheel. Give every entry one (a wheel with an entry that has none logs a warning the
 *   first time it is opened). One or two plain sentences; the cost and cooldown are already shown under the icon.
 *   .description(player -> "...") works out the text when the wheel opens (one that changes with the Sequence).
 * - key:      the entry's name in the save data. Keep it once players have used it (the last pick is saved by it).
 * - icon:     PNG in assets/circle_of_inevitability/textures/gui/ without ".png", as for AbilityMenu.
 * - sequence: the Sequence it unlocks at. cost: spirituality. cooldown: ticks before it can be cast again.
 * - the cast returns what happened:
 *     DONE     it went off: the cost is taken, the cooldown starts, onCast runs.
 *     FREE     it went off, but costs nothing and starts no cooldown (the second press of a two-part spell).
 *     REFUSED  it could not (no target, no room): nothing is taken. Tell the player why in the cast.
 *   The wheel checks the Sequence, the cooldown and that the player has the spirituality BEFORE the cast, and
 *   takes it after, so a cast only has to check what is its own (a target, room).
 * - .quickCastCooldown(false).quickCastCost(2f): a sneak recast ignores the cooldown and costs double.
 * - .free(player -> ...) after an entry: while it says true, that entry skips the cost and cooldown checks
 *   (pair it with FREE: the cast that ties off a spell already paid for).
 * - .costBy((player, cost) -> ...) after an entry: its cost worked out at the moment of casting (more for every
 *   mausoleum already standing, half against a marked enemy). 'cost' is what it would cost otherwise.
 * - .quickCastCostBy(player -> ...): the recast price read from the player (3x at Sequence 9, 1x at Sequence 5...).
 * - .noCooldownsWhen(player -> ...): while it says true for a player, none of the wheel's entries has a cooldown.
 * - .cooldownBy((player, ticks) -> ...): every entry's cooldown worked out when it starts (30% shorter while blessed).
 * - .needs(player -> gateIsOpen(player) ? "" : "The Gate of Lead is closed to you.") after an entry: what else it asks for
 *   besides the Sequence (something learned, found or worn). While it answers with a reason, the entry shows dimmed with
 *   that reason and cannot be cast; "" or null: nothing is missing.
 * - .notCopyable() after an entry: Record, Replication and the echoes (combat/Casts) never copy it.
 * - .noCooldowns(): none of the wheel's entries ever has a cooldown (spirituality is the only limit).
 * - .selectThenFire(): sneak + key opens the wheel and a pick only SELECTS the entry (nothing is cast); the key
 *   alone fires the selected entry at its normal cost. Call wheel.press(player) from the key for either mode:
 *     SPELLS.press(player);   // selectThenFire: sneak = choose, plain = fire. Otherwise: sneak = quickCast, plain = open.
 *
 * - A wheel with more than LIST_ABOVE (6) entries opens as a scrollable list (menu/AbilityList: icon, name, cost and
 *   cooldown on each row, the last pick highlighted) instead of a ring. .asList(true / false) forces either look.
 *
 * - .guests(player -> List.of(AbilityWheel.guest(...))): more entries for this player alone, after the wheel's own (an ability they
 *   took from somebody). While there are any, the wheel opens as a list for them. A guest can be the last pick, be selected and
 *   sealed like any other entry, but it is never copied and is in no catalog. For everyone else the wheel is as it was.
 *
 * Cast through Beyonder.castUnbound (a stolen ability) there is no screen: the last pick is cast at once,
 * or a random entry if there is none.
 * Saved on the player: the last pick and the cooldowns (in game time), so both survive a relog.
 * Every pick that went off is told to combat/Casts (Record, Replication and the echoes copy it from there).
 */
public final class AbilityWheel {
    private static final java.util.Map<String, AbilityWheel> REGISTRY = new java.util.LinkedHashMap<>();
    public static java.util.Collection<AbilityWheel> registered() { return java.util.List.copyOf(REGISTRY.values()); }
    public static AbilityWheel find(String id) { return REGISTRY.get(id); }
    public String id() { return id; }
    public String title() { return title; }
    private String pathway;
    private java.util.function.ToIntFunction<Player> sequenceBy;
    /** Temporary casting gates, without modifying the player's real Sequence or passives. */
    public AbilityWheel sequenceBy(java.util.function.ToIntFunction<Player> rule) { sequenceBy=rule; return this; }
    /** Explicit ownership for inspection/catalogs; existing wheels infer it from their id/icon. */
    public AbilityWheel pathway(String name) { pathway=name; return this; }
    public String pathway() {
        if(pathway!=null)return pathway;
        for(var a:net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities.ALL) {
            String slug=net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames.slug(a.pathway());
            if(id.startsWith(slug+"_") || entries.stream().anyMatch(e->e.icon.contains("/"+slug+"/")))return a.pathway();
        }
        return "none";
    }

    public enum Result { DONE, FREE, REFUSED }

    @FunctionalInterface
    public interface Cast {
        Result cast(ServerPlayer player, ServerLevel sl);
    }

    /** Runs after an entry went off with DONE. */
    @FunctionalInterface
    public interface CastDone {
        void run(ServerPlayer player, ServerLevel sl, Entry entry);
    }

    /** A cooldown worked out when it starts: 'ticks' is the entry's own cooldown. */
    @FunctionalInterface
    public interface CooldownRule {
        int cooldown(ServerPlayer player, int ticks);
    }

    /** An entry's cost worked out when it is cast: 'cost' is what it costs otherwise (already times a recast price). */
    @FunctionalInterface
    public interface CostRule {
        int cost(ServerPlayer player, int cost);
    }

    public static final class Entry {
        private final String key;
        private final String icon;
        private final String name;
        private final int sequence;
        private final int cost;
        private final int cooldown;
        private final Cast cast;
        private Predicate<ServerPlayer> free;
        private CostRule costBy;
        private java.util.function.BiPredicate<Player, String> waived;
        private boolean copyable = true;
        private java.util.function.Function<ServerPlayer, String> needs;
        private java.util.function.Function<ServerPlayer, String> description = player -> "";
        private boolean described;
        private java.util.function.Consumer<ServerPlayer> opens;
        private String group = "";

        private Entry(String key, String icon, String name, int sequence, int cost, int cooldown, Cast cast) {
            this.key = key;
            this.icon = icon;
            this.name = name;
            this.sequence = sequence;
            this.cost = cost;
            this.cooldown = cooldown;
            this.cast = cast;
        }

        /** It has a list of its own to choose from (opens). */
        public boolean asksFirst() { return opens != null; }
        public void asks(ServerPlayer player) { if (opens != null) opens.accept(player); }
        public String key() { return key; }
        public String icon() { return icon; }
        public String name() { return name; }
        public int sequence() { return sequence; }
        public int cost() { return cost; }
        public int cooldown() { return cooldown; }
        /** False for an entry that only works for its own Pathway: combat/Casts never copies it (see notCopyable). */
        public boolean copyable() { return copyable; }
        /** The hover text for this player now ("" = none). */
        public String description(ServerPlayer player) {
            String text = description.apply(player);
            return text == null ? "" : text;
        }
        /** True once .description(...) was given for this entry. */
        public boolean described() { return described; }
        /** What this player still lacks for it besides the Sequence (see needs), or "". */
        public String missing(Player player) {
            if (needs == null || !(player instanceof ServerPlayer one) || free != null && free.test(one)) return "";
            String why = needs.apply(one);
            return why == null ? "" : why;
        }

        private boolean isFree(ServerPlayer player) {
            return free != null && free.test(player);
        }

        /** What it costs this player now, at 'multiplier' times its own cost (a recast's price). */
        /** What it costs this player now, before Spells.costFor. */
        public int costFor(ServerPlayer player, float multiplier) {
            if (waived != null && waived.test(player, key)) return 0;
            int base = Math.round(cost * Math.max(0f, multiplier));
            return costBy == null ? base : Math.max(0, costBy.cost(player, base));
        }
    }

    private final String id;
    private final String title;
    private int radius = 72;
    private final List<Entry> entries = new ArrayList<>();
    private CastDone onCast;
    private boolean quickCastCooldown = true;        // false: a sneak recast neither waits for nor starts a cooldown
    private float quickCastCost = 1f;                // a sneak recast costs this many times the entry's cost
    private ToDoubleFunction<Player> quickCastCostBy; // ...or this, read from the player (null: quickCastCost)
    private Predicate<Player> noCooldowns;           // true: no entry has a cooldown for this player
    private CooldownRule cooldownBy;                 // null: every entry's own cooldown
    private boolean selectThenFire;                  // true: picks only select, the plain key fires (press)
    private Predicate<ServerPlayer> castsWhileSilenced; // true: picks from the wheel go through a root's ABILITIES
    private AbilityMenu menu;                        // built the first time it is opened
    private Boolean asList;                          // null: a list when there are more than LIST_ABOVE entries
    private boolean warned;                          // the missing-description warning is logged once

    /** A wheel with more entries than this opens as a scrollable list instead of a ring (unless .asList(false)). */
    public static final int LIST_ABOVE = 6;

    private AbilityWheel(String id, String title) {
        this.id = id;
        this.title = title;
    }

    public static AbilityWheel create(String id, String title) {
        AbilityWheel wheel = new AbilityWheel(id, title);
        REGISTRY.put(id, wheel);
        return wheel;
    }

    private java.util.function.Function<Player, List<Entry>> guests = player -> List.of();

    /** More entries for one player, worked out each time they are needed (see guest). Keep it cheap: it runs on every press. */
    public AbilityWheel guests(java.util.function.Function<Player, List<Entry>> rule) {
        this.guests = rule;
        return this;
    }

    /**
     * An entry that belongs to a player and not to a wheel. key: unlike any of the wheel's own, and the same each time (the last pick is
     * saved by it). cost: checked before the cast and taken when it is DONE; a cast that pays for itself answers FREE.
     * group: what stands beside its cost in the list.
     */
    public static Entry guest(String key, String icon, String name, int sequence, int cost, String description, String group, Cast cast) {
        Entry entry = new Entry(key, icon, name, sequence, cost, 0, cast);
        entry.copyable = false;
        entry.description = player -> description;
        entry.described = true;
        entry.group = group;
        return entry;
    }

    /** The same as another wheel's entry: its icon, its name, its price for this player. Only the cast is another. */
    public static Entry guest(String key, Entry like, String description, String group, Cast cast) {
        Entry entry = guest(key, like.icon, like.name, 9, like.cost, description, group, cast);
        entry.costBy = like.costBy;
        entry.free = like.free;
        return entry;
    }

    /** What stands on this wheel for this player besides its own entries. */
    public List<Entry> guestsOf(Player player) {
        return guests.apply(player);
    }

    /** Everything this player sees on it: its own entries, then the guests. */
    public List<Entry> entriesFor(Player player) {
        List<Entry> all = new ArrayList<>(entries);
        all.addAll(guestsOf(player));
        return all;
    }

    /** How far from the middle of the screen the icons sit, in GUI pixels (default 72). */
    public AbilityWheel radius(int pixels) {
        this.radius = pixels;
        return this;
    }

    /** true: always opens as a scrollable list; false: always a ring. Unset: a list above LIST_ABOVE entries. */
    public AbilityWheel asList(boolean list) {
        this.asList = list;
        return this;
    }

    /**
     * Picks entry 'index' in the wheel 'wheelId' this player has open, ring or list, as the screen would (for tests:
     * they need not know which look the wheel has).
     */
    public static void pickOpen(ServerPlayer player, String wheelId, int index) {
        AbilityList list = AbilityList.openFor(player);
        if (list != null && list.id().equals(wheelId)) AbilityList.handleChoice(player, wheelId, List.of(index));
        else AbilityMenu.handleChoice(player, wheelId, index);
    }

    /** True when this wheel opens as a list rather than a ring. */
    public boolean showsAsList() {
        return asList != null ? asList : entries.size() > LIST_ABOVE;
    }

    public AbilityWheel entry(String key, String icon, String name, int sequence, int cost, int cooldownTicks, Cast cast) {
        Entry entry = new Entry(key, icon, name, sequence, cost, Math.max(0, cooldownTicks), cast);
        entry.group = group;
        entries.add(entry);
        return this;
    }

    private String group = "";

    /** The entries added after this belong together: a wheel that opens as a list says so beside each one's cost. */
    public AbilityWheel group(String name) {
        group = name == null ? "" : name;
        return this;
    }

    /** What the entry added last does: shown as a tooltip when the mouse is over its icon in the wheel. */
    public AbilityWheel description(String text) {
        String fixed = text == null ? "" : text;
        return description(player -> fixed);
    }

    /**
     * What else happens when the entry added last is picked in a selectThenFire wheel: open the list its use chooses from. It is selected
     * all the same, and the key fires it as always.
     */
    public AbilityWheel opens(java.util.function.Consumer<ServerPlayer> what) {
        if (!entries.isEmpty()) entries.get(entries.size() - 1).opens = what;
        return this;
    }

    /** The same, worked out for the player each time the wheel opens (text that changes with the Sequence...). */
    public AbilityWheel description(java.util.function.Function<ServerPlayer, String> text) {
        if (!entries.isEmpty()) {
            Entry entry = entries.get(entries.size() - 1);
            entry.description = text == null ? player -> "" : text;
            entry.described = text != null;
        }
        return this;
    }

    /** While this says true, the entry added last skips the cost and cooldown checks. */
    public AbilityWheel free(Predicate<ServerPlayer> when) {
        if (!entries.isEmpty()) entries.get(entries.size() - 1).free = when;
        return this;
    }

    /**
     * The entry added last is never copied by another (combat/Casts: Record, Replication, the echoes): it needs its own
     * Pathway's state or tick, or copying it makes no sense (a copier copying).
     */
    public AbilityWheel notCopyable() {
        if (!entries.isEmpty()) entries.get(entries.size() - 1).copyable = false;
        return this;
    }

    /**
     * What the entry added last asks for besides its Sequence: why this player cannot use it yet, or "" (or null) when nothing is
     * missing. Shown in place of its cost, and said when it is tried.
     */
    public AbilityWheel needs(java.util.function.Function<ServerPlayer, String> why) {
        if (!entries.isEmpty()) entries.get(entries.size() - 1).needs = why;
        return this;
    }

    /**
     * The entry added last costs what this says when it is cast: (player, cost) -> new cost. 'cost' is what it would
     * cost otherwise (already times a recast's price). Shown under its icon too.
     */
    /** Every entry added so far costs nothing while this says true for the player and the entry's key. */
    public AbilityWheel waivedWhen(java.util.function.BiPredicate<Player, String> rule) {
        for (Entry entry : entries) entry.waived = rule;
        return this;
    }

    /** The cost of the entry added last, worked out at the moment of casting. */
    public AbilityWheel costBy(CostRule rule) {
        if (!entries.isEmpty()) entries.get(entries.size() - 1).costBy = rule;
        return this;
    }

    /**
     * The price of a recast read from the player, instead of one fixed quickCastCost: player -> 3.0 at Sequence 9,
     * 1.0 from Sequence 5 (the Duke Of Entropy's wheels).
     */
    public AbilityWheel quickCastCostBy(ToDoubleFunction<Player> multiplier) {
        this.quickCastCostBy = multiplier;
        return this;
    }

    /** While this says true for a player, none of the entries has a cooldown for them, from the wheel or recast. */
    public AbilityWheel noCooldownsWhen(Predicate<Player> when) {
        this.noCooldowns = when;
        return this;
    }

    /** None of the entries ever has a cooldown, for anyone: spirituality is the only limit. */
    public AbilityWheel noCooldowns() {
        return noCooldownsWhen(player -> true);
    }

    /**
     * Sneak + key chooses, the key alone fires: picking from the wheel only selects the entry (it becomes the last
     * pick, nothing is cast or paid), and press(player) without sneaking casts it at its normal cost. With nothing
     * selected yet the plain key opens the wheel to choose.
     */
    public AbilityWheel selectThenFire() {
        this.selectThenFire = true;
        return this;
    }

    public boolean selectsThenFires() { return selectThenFire; }

    /**
     * The wheel's key was pressed: what it does depends on how the wheel is set up. selectThenFire: sneak opens
     * the wheel to choose, plain fires the selected entry (fire). Otherwise: sneak casts the last pick again
     * (quickCast), plain opens the wheel.
     */
    public void press(Player player) {
        if (selectThenFire) {
            if (player.isShiftKeyDown() && !Beyonder.isCastingUnbound(player)) open(player);
            else fire(player);
        } else if (player.isShiftKeyDown()) quickCast(player);
        else open(player);
    }

    /**
     * Casts the selected entry (the last pick) at its normal cost, with every check. With nothing selected (or the
     * selection above the player's Sequence) the wheel opens to choose. Cast unbound it behaves like open.
     */
    public void fire(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        Entry entry = lastPick(player);
        if (entry == null || !unlocked(player, entry) || Beyonder.isCastingUnbound(player)) {
            open(player);
            return;
        }
        cast(serverPlayer, entry);
    }

    /** Makes this entry the selected one (the last pick) without casting it, and says so above the hotbar. */
    public void select(ServerPlayer player, Entry entry) {
        if (!unlocked(player, entry)) {
            player.sendSystemMessage(Component.literal(entry.name + " needs Sequence " + entry.sequence + "."));
            return;
        }
        player.getPersistentData().putString(id + "_last", entry.key);
        player.sendOverlayMessage(Component.literal(title + ": " + entry.name + " selected"));
        if (entry.opens != null) entry.opens.accept(player);
    }

    /**
     * Every entry's cooldown worked out when it starts: (player, ticks) -> new ticks, 'ticks' being the entry's own.
     * Shown under the icons too. For "your cooldowns are 30% shorter while this lasts".
     */
    public AbilityWheel cooldownBy(CooldownRule rule) {
        this.cooldownBy = rule;
        return this;
    }

    /** The cooldown this entry starts for this player now. */
    public int cooldownFor(ServerPlayer player, Entry entry) {
        int own = cooldownBy == null ? entry.cooldown : Math.max(0, Math.min(entry.cooldown, cooldownBy.cooldown(player, entry.cooldown)));
        return Cooldowns.scaled(player, own);                    // every Cooldowns.addScale rule (a Divine Kingdom's enemies)
    }

    /**
     * false: quickCast ignores cooldowns. It casts the last pick even while that pick is cooling down, and starts
     * no cooldown of its own (the cost is still paid). Picking from the wheel keeps its cooldowns as before.
     */
    public AbilityWheel quickCastCooldown(boolean on) {
        this.quickCastCooldown = on;
        return this;
    }

    /**
     * A sneak recast (quickCast) costs this many times the entry's own cost: quickCastCost(2f) = twice as much.
     * Pair it with quickCastCooldown(false) for "no cooldown, but double the price". Picking from the wheel pays
     * the normal cost.
     */
    public AbilityWheel quickCastCost(float multiplier) {
        this.quickCastCost = Math.max(0f, multiplier);
        return this;
    }

    /**
     * While this says true for a player, a pick from the wheel is not stopped by a root with ABILITIES (status/Silence):
     * spells that need no voice. Let the key through too: Silence.addCastsThrough((player, key) -> ...).
     */
    public AbilityWheel castsWhileSilenced(Predicate<ServerPlayer> when) {
        this.castsWhileSilenced = when;
        return this;
    }

    public AbilityWheel onCast(CastDone action) {
        this.onCast = action;
        return this;
    }

    // =========================
    // Using it
    // =========================

    /** Opens the wheel. Cast unbound (stolen), it casts the last pick (or a random entry) at once instead. */
    public void open(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || entries.isEmpty()) return;
        if (Beyonder.isCastingUnbound(player)) {
            Entry entry = lastPick(player);
            if (entry == null) entry = entries.get(player.getRandom().nextInt(entries.size()));
            cast(serverPlayer, entry);
            return;
        }
        if (showsAsList() || !guestsOf(player).isEmpty()) list(serverPlayer).open(serverPlayer);
        else menu().open(serverPlayer);
    }

    /**
     * Casts the last pick again (with no cooldown when quickCastCooldown(false)). With no last pick the wheel
     * opens; a last pick above the player's Sequence is refused with a message.
     */
    public void quickCast(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        Entry entry = lastPick(player);
        if (entry == null || !unlocked(player, entry)) {
            open(player);
            return;
        }
        float multiplier = quickCastCostBy != null ? (float) quickCastCostBy.applyAsDouble(player) : quickCastCost;
        cast(serverPlayer, entry, !quickCastCooldown, multiplier);
    }

    /** True while none of the entries has a cooldown for this player (noCooldownsWhen). */
    public boolean noCooldowns(Player player) {
        return noCooldowns != null && noCooldowns.test(player);
    }

    /** Casts one entry with every check, its cooldown included. */
    public Result cast(ServerPlayer player, Entry entry) {
        return cast(player, entry, false);
    }

    /**
     * Casts one entry: checks its Sequence, cooldown and cost, runs it, and on DONE takes the cost, starts the
     * cooldown and runs onCast. The entry becomes the last pick if it went off.
     * ignoreCooldown: the cooldown is neither checked nor started (the cost is still checked and taken).
     */
    public Result cast(ServerPlayer player, Entry entry, boolean ignoreCooldown) {
        return cast(player, entry, ignoreCooldown, 1f);
    }

    /** The same, paying 'costMultiplier' times the entry's cost (a sneak recast with quickCastCost). */
    public Result cast(ServerPlayer player, Entry entry, boolean ignoreCooldown, float costMultiplier) {
        return net.lukario.circleofinevitability.combat.CastContext.run(player,"wheel/"+id+"/"+entry.key(),
                ()->castChecked(player,entry,ignoreCooldown,costMultiplier));
    }
    /** A cast that goes wrong: what comes out instead of 'wanted' (itself: all is well; null: nothing). It is paid for all the same. */
    @FunctionalInterface
    public interface Twist {
        Entry twist(ServerPlayer player, ServerLevel level, AbilityWheel wheel, Entry wanted);
    }

    private static final List<Twist> TWISTS = new ArrayList<>();

    /** Once, in a static block: asked right before an entry that costs something is cast (black_emperor/Misfires). */
    public static void addTwist(Twist twist) { TWISTS.add(twist); }

    /** What this entry does, once more: no price, no checks, nothing remembered (an ability that happens again, or late). */
    public Result again(ServerPlayer player, Entry entry) {
        if (!(player.level() instanceof ServerLevel sl)) return Result.REFUSED;
        return net.lukario.circleofinevitability.combat.CastContext.run(player, "wheel/" + id + "/" + entry.key(),
                () -> Casts.copied(player, () -> entry.cast.cast(player, sl)));
    }


    private static final List<java.util.function.BiFunction<ServerPlayer, Entry, String>> REFUSALS = new ArrayList<>();

    /** Once, in a static block: a reason why this player cannot cast this entry of any wheel now, or null (a world where nothing works twice). */
    public static void addRefusal(java.util.function.BiFunction<ServerPlayer, Entry, String> rule) { REFUSALS.add(rule); }

    private Result castChecked(ServerPlayer player, Entry entry, boolean ignoreCooldown, float costMultiplier) {
        if (!(player.level() instanceof ServerLevel sl)) return Result.REFUSED;
        int cost = entry.costFor(player, costMultiplier);
        if (noCooldowns(player)) ignoreCooldown = true;
        if (!unlocked(player, entry)) {
            player.sendSystemMessage(Component.literal(entry.name + " needs Sequence " + entry.sequence + "."));
            return Result.REFUSED;
        }
        String missing = entry.missing(player);
        if (!missing.isEmpty()) {
            player.sendSystemMessage(Component.literal(missing));
            return Result.REFUSED;
        }
        for (var rule : REFUSALS) {
            String why = rule.apply(player, entry);
            if (why == null || why.isEmpty()) continue;
            player.sendSystemMessage(Component.literal(why));
            return Result.REFUSED;
        }
        boolean free = entry.isFree(player);
        if (!free) {
            int wait = ignoreCooldown ? 0 : cooldownLeft(player, entry);
            if (wait > 0) {
                player.sendSystemMessage(Component.literal(entry.name + " is ready again in " + seconds(wait) + "."));
                return Result.REFUSED;
            }
            if (SoulCore.getSpirituality(player) < Spells.costFor(player, cost)) {
                Spells.paySpirituality(player, cost);            // takes nothing, only says so
                return Result.REFUSED;
            }
        }

        boolean skipCooldown = ignoreCooldown;
        if (net.lukario.circleofinevitability.combat.HeldActions.defer(player, () -> {
            if (!net.lukario.circleofinevitability.root.Root.has(player, net.lukario.circleofinevitability.root.RootRestriction.ABILITIES))
                cast(player, entry, skipCooldown, costMultiplier);
        })) return Result.REFUSED;

        Entry does = entry;
        if (!free && cost > 0) for (Twist twist : TWISTS) if (does != null) does = twist.twist(player, sl, this, does);
        Entry out = does;
        Result result = out == null ? Result.DONE : net.lukario.circleofinevitability.combat.NextCast.run(player, () -> out.cast.cast(player, sl));
        if (out != entry && (result == null || result == Result.REFUSED)) result = Result.DONE;     // it went wrong, and is paid for
        if (result == null || result == Result.REFUSED) return Result.REFUSED;

        player.getPersistentData().putString(id + "_last", entry.key);
        if (result == Result.DONE) {
            if (!free) {
                Spells.paySpirituality(player, cost);
                int cooldown = cooldownFor(player, entry);
                if (cooldown > 0 && !ignoreCooldown) player.getPersistentData().putLong(id + "_ready_" + entry.key, sl.getGameTime() + cooldown);
            }
            if (onCast != null) onCast.run(player, sl, entry);
        }
        Casts.wheelCast(player, this, entry);
        return result;
    }

    // =========================
    // Asking about it
    // =========================

    /** The entry the player last cast from this wheel, or null. */
    public Entry lastPick(Player player) {
        return entryFor(player, player.getPersistentData().getStringOr(id + "_last", ""));
    }

    /** The entry with this key that this player has, a guest too, or null. */
    public Entry entryFor(Player player, String key) {
        Entry own = entry(key);
        if (own != null || key.isEmpty()) return own;
        for (Entry guest : guestsOf(player)) if (guest.key.equals(key)) return guest;
        return null;
    }

    /** The entry with this key, or null. */
    public Entry entry(String key) {
        for (Entry entry : entries) {
            if (entry.key.equals(key)) return entry;
        }
        return null;
    }

    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    /** The entries the player's Sequence has unlocked. */
    public List<Entry> unlocked(Player player) {
        List<Entry> open = new ArrayList<>();
        for (Entry entry : entries) {
            if (unlocked(player, entry)) open.add(entry);
        }
        return open;
    }

    public boolean unlocked(Player player, Entry entry) {
        return Beyonder.hasSequence(player, entry.sequence) || sequenceBy != null && sequenceBy.applyAsInt(player) <= entry.sequence;
    }

    /** Ticks until the entry can be cast again (0 = ready). */
    public int cooldownLeft(Player player, Entry entry) {
        long ready = player.getPersistentData().getLongOr(id + "_ready_" + entry.key, 0L);
        long left = ready - player.level().getGameTime();
        if (left > entry.cooldown * 4L + 20) {                // a save from another world's clock: forget it
            player.getPersistentData().remove(id + "_ready_" + entry.key);
            return 0;
        }
        return (int) Math.max(0, left);
    }

    /** That one entry is ready again now (a form that lets it fire without a pause, a refund). */
    public void resetCooldown(Player player, String key) {
        player.getPersistentData().remove(id + "_ready_" + key);
    }

    /** Forgets the cooldowns and the last pick (a respec, a new Pathway). */
    public void reset(Player player) {
        CompoundTag data = player.getPersistentData();
        data.remove(id + "_last");
        for (Entry entry : entries) data.remove(id + "_ready_" + entry.key);
    }

    // =========================
    // Inside
    // =========================

    private AbilityMenu menu() {
        if (menu != null) return menu;
        AbilityMenu built = AbilityMenu.create(id).title(title).ring(radius);
        if (castsWhileSilenced != null) built.castsWhileSilenced(castsWhileSilenced);
        for (Entry entry : entries) {
            built.option(entry.icon, entry.name, 0, 0, (player, sl) -> {
                        if (selectThenFire) select(player, entry);
                        else cast(player, entry);
                    })
                    .details(player -> details(player, entry))
                    .description(entry::description)
                    .lockedWhen(player -> !unlocked(player, entry) || !entry.missing(player).isEmpty());
        }
        warnUndescribed();
        menu = built;
        return menu;
    }

    /** The wheel as a scrollable list, built fresh each time so its rows show this player's costs and cooldowns. */
    private AbilityList list(ServerPlayer player) {
        warnUndescribed();
        Entry last = lastPick(player);
        AbilityList list = AbilityList.create(id).title(title);
        if (castsWhileSilenced != null) list.castsWhileSilenced(castsWhileSilenced);
        List<Entry> shown = entriesFor(player);
        for (Entry entry : shown) {
            list.row(entry.icon, entry.name, (entry.group.isEmpty() ? "" : entry.group + " \u00b7 ") + details(player, entry))
                    .description(entry.description(player))
                    .locked(!unlocked(player, entry) || !entry.missing(player).isEmpty())
                    .marked(last != null && last.key.equals(entry.key));
        }
        return list.onPick((picker, picks) -> {
            Entry entry = shown.get(picks.getFirst());
            if (entryFor(picker, entry.key) == null) return;                     // a guest that has left meanwhile
            if (selectThenFire) select(picker, entry);
            else cast(picker, entry);
        });
    }

    private void warnUndescribed() {
        if (warned) return;
        warned = true;
        List<String> undescribed = new ArrayList<>();
        for (Entry entry : entries) if (!entry.described) undescribed.add(entry.key);
        if (!undescribed.isEmpty())
            net.lukario.circleofinevitability.CircleOfInevitability.LOGGER.warn(
                    "Ability wheel '{}' has entries with no .description(...) (no hover text): {}", id, undescribed);
    }

    /** "Sequence 5" while locked, "1250 · 2s" (cost · cooldown) when ready, "ready in 3s" while cooling down. */
    private String details(ServerPlayer player, Entry entry) {
        if (!unlocked(player, entry)) return "Sequence " + entry.sequence;
        if (!entry.missing(player).isEmpty()) return entry.missing(player);
        if (entry.isFree(player)) return "free now";
        int cost = Math.round(Spells.costFor(player, entry.costFor(player, 1f)));
        if (noCooldowns(player)) return String.valueOf(cost);
        int wait = cooldownLeft(player, entry);
        if (wait > 0) return "ready in " + seconds(wait);
        int cooldown = cooldownFor(player, entry);
        return cooldown > 0 ? cost + " · " + seconds(cooldown) : String.valueOf(cost);
    }

    private static String seconds(int ticks) {
        int tenths = (int) Math.ceil(ticks / 2.0);                // 20 ticks = 1 s, rounded up to a tenth
        return tenths % 10 == 0 ? (tenths / 10) + "s" : (tenths / 10) + "." + (tenths % 10) + "s";
    }
}
