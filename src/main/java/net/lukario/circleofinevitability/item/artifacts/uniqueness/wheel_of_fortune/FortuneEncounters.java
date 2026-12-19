package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.combat.ChainLightning;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Weighted;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Fortuitous encounters: what happens when someone's Fortune bar reaches 100 (Wheel of Fortune, part 5). Fortune drops
 * back to 0 and one encounter is picked by weight from the ones that fit where they stand (lightning needs a foe near,
 * mending needs something worn out, a mob only gets the ones a mob can use). Each one has its own golden look and
 * sound (FortuneEncounterFx) and a line over the hotbar naming it.
 *
 *   FortuneEncounters.hookIntoBars();               // Fortune reaching 100 on anyone (players and mobs) fires one
 *                                                   // (WheelOfFortuneWiring calls it; part 5's section)
 *   FortuneEncounters.checkFull(entity);            // Fortune >= 100: back to 0 and an encounter (also checked for
 *                                                   // players every half second by FortuneEncounterEvents)
 *   FortuneEncounters.trigger(player, 0.5);         // a smaller one now (Cash in): every number scales with strength
 *   FortuneEncounters.run(player, "treasure", 1);   // one named encounter, if it fits (tests, other powers)
 *   FortuneEncounters.add(new Encounter(...));      // a new encounter in the pool, from any class
 *   FortuneEncounters.addListener((who, e, s) -> ...);   // told after each one (the HUD's popup, tests)
 *
 * Strength: 1 is a full encounter. The die dormant in the inventory gives half (strengthFor); Cash in passes its own.
 * Anything from 0.1 to 2 is taken.
 *
 * The pool (weights out of about 114 when all fit):
 *  - treasure   16  a chest springs up in front of you, 3 + 5 x strength stacks of loot (gold, iron, emeralds,
 *                   diamonds, pearls, golden food, very rarely an enchanted golden apple); no room: they burst out
 *  - lightning  14  golden lightning on the nearest foe within 24 blocks, branching to 1 + 2 x strength foes near it,
 *                   40 x strength damage each (only with a foe near)
 *  - blessing   16  healed (fully at strength 1), harmful effects cleansed, Regeneration II, Absorption, Resistance and
 *                   Luck (players and mobs)
 *  - ingredient  6  a Beyonder characteristic of a random Pathway, Sequence 9 (Sequence 8 one time in 4 at full
 *                   strength); weight scales with strength, so a small encounter rarely gives one
 *  - helper     10  a friendly stranger: an iron golem (wolves under strength 0.75) fights for you for 30 + 30 x
 *                   strength seconds
 *  - xp         14  experience rains down: 30 + 70 x strength points over 2 seconds
 *  - find       12  a lucky find bursts out of the ground: 2 + 3 x strength handfuls of gems and gold
 *  - mending     8  everything worn or held is mended (fully at strength 1); only when something is worn out
 *  - streak     10  a lucky streak: +40 x strength Luck, Speed and Haste for 30 seconds (players and mobs)
 *  - free_cast   8  a loaded roll: the die rolls at once on 4, 5 or 6, free (only for someone carrying the die;
 *                   Hooks.freeCast, which part 9 may replace)
 */
public final class FortuneEncounters {

    private FortuneEncounters() {}

    // =========================
    // Numbers
    // =========================

    /** Strength is clamped to this range. */
    public static final double MIN_STRENGTH = WheelOfFortuneTuning.ENCOUNTER_MIN_STRENGTH, MAX_STRENGTH = WheelOfFortuneTuning.ENCOUNTER_MAX_STRENGTH;

    // Every number lives in WheelOfFortuneTuning ("Fortuitous encounters"); these names are kept for the code below.
    public static final int TREASURE_BASE_STACKS = WheelOfFortuneTuning.ENCOUNTER_TREASURE_STACKS, TREASURE_EXTRA_STACKS = WheelOfFortuneTuning.ENCOUNTER_TREASURE_EXTRA_STACKS;
    public static final double LIGHTNING_SEARCH = WheelOfFortuneTuning.ENCOUNTER_LIGHTNING_SEARCH, LIGHTNING_BRANCH_REACH = WheelOfFortuneTuning.ENCOUNTER_LIGHTNING_BRANCH_REACH;
    public static final float LIGHTNING_DAMAGE = WheelOfFortuneTuning.ENCOUNTER_LIGHTNING_DAMAGE;
    public static final int LIGHTNING_EXTRA_BRANCHES = WheelOfFortuneTuning.ENCOUNTER_LIGHTNING_EXTRA_BRANCHES;
    public static final int BLESSING_REGEN_TICKS = WheelOfFortuneTuning.ENCOUNTER_BLESSING_REGEN_TICKS, BLESSING_ABSORB_TICKS = WheelOfFortuneTuning.ENCOUNTER_BLESSING_ABSORB_TICKS,
            BLESSING_RESIST_TICKS = WheelOfFortuneTuning.ENCOUNTER_BLESSING_RESIST_TICKS, BLESSING_LUCK_TICKS = WheelOfFortuneTuning.ENCOUNTER_BLESSING_LUCK_TICKS;
    public static final double INGREDIENT_HIGHER_CHANCE = WheelOfFortuneTuning.ENCOUNTER_INGREDIENT_HIGHER_CHANCE;
    public static final int HELPER_BASE_TICKS = WheelOfFortuneTuning.ENCOUNTER_HELPER_TICKS, HELPER_EXTRA_TICKS = WheelOfFortuneTuning.ENCOUNTER_HELPER_EXTRA_TICKS;
    public static final double HELPER_GOLEM_FROM = WheelOfFortuneTuning.ENCOUNTER_HELPER_GOLEM_FROM;
    public static final int XP_BASE = WheelOfFortuneTuning.ENCOUNTER_XP, XP_EXTRA = WheelOfFortuneTuning.ENCOUNTER_XP_EXTRA, XP_DROPS = WheelOfFortuneTuning.ENCOUNTER_XP_DROPS, XP_GAP = WheelOfFortuneTuning.ENCOUNTER_XP_GAP;
    public static final int FIND_BASE = WheelOfFortuneTuning.ENCOUNTER_FIND, FIND_EXTRA = WheelOfFortuneTuning.ENCOUNTER_FIND_EXTRA;
    public static final double STREAK_LUCK = WheelOfFortuneTuning.ENCOUNTER_STREAK_LUCK;
    public static final int STREAK_TICKS = WheelOfFortuneTuning.ENCOUNTER_STREAK_TICKS;

    // =========================
    // The pool
    // =========================

    @FunctionalInterface
    public interface Fits {
        boolean test(LivingEntity who, ServerLevel sl);
    }

    @FunctionalInterface
    public interface Happen {
        void run(LivingEntity who, ServerLevel sl, double strength);
    }

    @FunctionalInterface
    public interface Listener {
        void fired(LivingEntity who, Encounter encounter, double strength);
    }

    /**
     * One encounter: an id for code, a name shown to the player, a base weight, whether it fits now, what it does.
     * The weight a pick uses is weight(strength): base x (strength when scaled, else 1).
     */
    public record Encounter(String id, String name, int color, double weight, boolean weightScales, Fits fits, Happen happen) {
        public double weight(double strength) {
            return weightScales ? weight * Math.min(1.0, strength) : weight;
        }
    }

    /** Hooks other parts fill in (WheelOfFortuneWiring). */
    public static final class Hooks {
        private Hooks() {}
        /**
         * A free Cast for a die holder: by default the die rolls at once on a lucky face (4, 5 or 6), with no cooldown.
         * Part 9 may replace it (to also clear Cast's cooldown). Null = the free_cast encounter never comes.
         */
        public static volatile Predicate<ServerPlayer> freeCast =
                player -> WheelOfFortune.roll(player, 4 + player.getRandom().nextInt(3), true) > 0;
    }

    private static final List<Encounter> POOL = new CopyOnWriteArrayList<>();
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    static {
        add(new Encounter("treasure", "A treasure chest", 0xFFFFD45A, 16, false,
                (w, sl) -> w instanceof Player, FortuneEncounters::treasure));
        add(new Encounter("lightning", "Heaven's favour", 0xFFFFF0A0, 14, false,
                (w, sl) -> w instanceof Player p && !Spells.foesAround(p, sl, w.position(), LIGHTNING_SEARCH).isEmpty(),
                FortuneEncounters::lightning));
        add(new Encounter("blessing", "A blessing", 0xFFFFE6B0, 16, false,
                (w, sl) -> true, FortuneEncounters::blessing));
        add(new Encounter("ingredient", "A rare Beyonder ingredient", 0xFFE8B0FF, 6, true,
                (w, sl) -> w instanceof Player && !SequenceCommands.PATHWAYS.isEmpty(), FortuneEncounters::ingredient));
        add(new Encounter("helper", "A friendly stranger", 0xFFB8E0FF, 10, false,
                (w, sl) -> w instanceof Player, FortuneEncounters::helper));
        add(new Encounter("xp", "A shower of experience", 0xFFB8FF7A, 14, false,
                (w, sl) -> w instanceof Player, FortuneEncounters::experience));
        add(new Encounter("find", "A lucky find", 0xFF9CF0FF, 12, false,
                (w, sl) -> w instanceof Player, FortuneEncounters::find));
        add(new Encounter("mending", "Fortune mends", 0xFFFFC890, 8, false,
                (w, sl) -> hasWornOut(w), FortuneEncounters::mending));
        add(new Encounter("streak", "A lucky streak", 0xFFFFE04A, 10, false,
                (w, sl) -> true, FortuneEncounters::streak));
        add(new Encounter("free_cast", "A loaded roll", 0xFFFFFFFF, 8, false,
                (w, sl) -> w instanceof ServerPlayer p && Hooks.freeCast != null && WheelOfFortune.carries(p),
                FortuneEncounters::freeCast));
    }

    /** Puts an encounter in the pool (a later one with the same id replaces it). */
    public static void add(Encounter encounter) {
        POOL.removeIf(e -> e.id().equals(encounter.id()));
        POOL.add(encounter);
    }

    /** Every encounter in the pool, fitting or not. */
    public static List<Encounter> pool() {
        return List.copyOf(POOL);
    }

    /** The encounter with this id, or null. */
    public static Encounter byId(String id) {
        for (Encounter e : POOL) if (e.id().equals(id)) return e;
        return null;
    }

    /** The encounters that fit this entity where it stands now, with a weight above 0 at this strength. */
    public static List<Encounter> fitting(LivingEntity who, ServerLevel sl, double strength) {
        List<Encounter> out = new ArrayList<>();
        double s = clamp(strength);
        for (Encounter e : POOL) {
            if (e.weight(s) > 0 && e.fits().test(who, sl)) out.add(e);
        }
        return out;
    }

    /** Told after each encounter. */
    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    // =========================
    // Firing
    // =========================

    /** One encounter now, picked by weight among those that fit. Returns it, or null when none fits (or client side). */
    public static Encounter trigger(LivingEntity who, double strength) {
        return trigger(who, strength, who.getRandom().nextDouble());
    }

    /** The same with a roll from 0 to just under 1 of your own (a test's). */
    public static Encounter trigger(LivingEntity who, double strength, double roll01) {
        if (!(who.level() instanceof ServerLevel sl) || !who.isAlive()) return null;
        double s = clamp(strength);
        Encounter picked = pick(who, sl, s, roll01);
        if (picked == null) return null;
        fire(who, sl, picked, s);
        return picked;
    }

    /** Which encounter a roll from 0 to just under 1 would bring now, without bringing it (null when none fits). */
    public static Encounter pick(LivingEntity who, ServerLevel sl, double strength, double roll01) {
        double s = clamp(strength);
        return Weighted.pickAt(fitting(who, sl, s), e -> e.weight(s), roll01);
    }

    /** The encounter with this id now, if it fits. Returns true when it happened. */
    public static boolean run(LivingEntity who, String id, double strength) {
        if (!(who.level() instanceof ServerLevel sl) || !who.isAlive()) return false;
        Encounter e = byId(id);
        if (e == null || !e.fits().test(who, sl)) return false;
        fire(who, sl, e, clamp(strength));
        return true;
    }

    private static boolean hooked;

    /**
     * Joins encounters to the bars: Fortune rising to WheelOfFortuneTuning.ENCOUNTER_AT on anyone fires one a tick later
     * (not inside the bar's own change, so every other listener sees the full bar first). Safe to call more than once.
     */
    public static synchronized void hookIntoBars() {
        if (hooked) return;
        hooked = true;
        // Since 2026-12-19 (luka) Fortune is a level that brings good events by itself (status/GoodFortune); a full bar no
        // longer fires one encounter. GoodFortune's ENCOUNTER events come here instead:
        net.lukario.circleofinevitability.status.GoodFortune.Hooks.encounter = (who, strength) -> trigger(who, strength) != null;
    }

    /**
     * If Fortune has reached 100: back to 0 and a full encounter (at strengthFor). Returns true when it fired. Safe to
     * call often; FortuneEncounterEvents calls it for every player twice a second.
     */
    public static boolean checkFull(LivingEntity who) {
        if (true) return false;                                   // retired 2026-12-19: status/GoodFortune brings the events
        if (who == null || who.isRemoved() || who.level().isClientSide() || !who.isAlive()) return false;
        if (FortuneBars.get(who, FortuneBars.Bar.FORTUNE) < WheelOfFortuneTuning.ENCOUNTER_AT) return false;
        FortuneBars.set(who, FortuneBars.Bar.FORTUNE, 0);          // first, so nothing below can fire it twice
        return trigger(who, strengthFor(who)) != null;
    }

    /** How strong a full encounter is for this entity: half while the die only sleeps in their inventory, else 1. */
    public static double strengthFor(LivingEntity who) {
        if (who instanceof ServerPlayer player && WheelOfFortune.carries(player)) return WheelOfFortune.power(player);
        return 1.0;
    }

    private static void fire(LivingEntity who, ServerLevel sl, Encounter e, double s) {
        FortuneEncounterFx.announce(sl, who, e, s);
        e.happen().run(who, sl, s);
        for (Listener l : LISTENERS) l.fired(who, e, s);
    }

    private static double clamp(double strength) {
        if (!Double.isFinite(strength)) return 1.0;
        return Math.max(MIN_STRENGTH, Math.min(MAX_STRENGTH, strength));
    }

    // =========================
    // Treasure
    // =========================

    /** One kind of loot: the item, how many (min..max), and its weight. */
    public record Loot(Item item, int min, int max, int weight) {}

    public static final List<Loot> TREASURE = List.of(
            new Loot(Items.GOLD_INGOT, 2, 6, 14),
            new Loot(Items.IRON_INGOT, 3, 8, 14),
            new Loot(Items.EMERALD, 1, 4, 10),
            new Loot(Items.DIAMOND, 1, 2, 5),
            new Loot(Items.ENDER_PEARL, 1, 3, 7),
            new Loot(Items.GOLDEN_CARROT, 2, 5, 9),
            new Loot(Items.GOLDEN_APPLE, 1, 2, 5),
            new Loot(Items.EXPERIENCE_BOTTLE, 2, 6, 8),
            new Loot(Items.NAME_TAG, 1, 1, 3),
            new Loot(Items.ARROW, 8, 16, 8),
            new Loot(Items.ENCHANTED_GOLDEN_APPLE, 1, 1, 1));

    public static final List<Loot> FIND = List.of(
            new Loot(Items.DIAMOND, 1, 2, 4),
            new Loot(Items.EMERALD, 1, 3, 8),
            new Loot(Items.GOLD_NUGGET, 4, 12, 12),
            new Loot(Items.LAPIS_LAZULI, 3, 8, 10),
            new Loot(Items.AMETHYST_SHARD, 2, 5, 8),
            new Loot(Items.RAW_GOLD, 1, 3, 8));

    /** 'count' stacks rolled from 'table'. */
    public static List<ItemStack> roll(List<Loot> table, int count, LivingEntity who) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Loot loot = Weighted.pick(table, Loot::weight, who.getRandom()::nextInt);
            if (loot == null) continue;
            int n = loot.min() + who.getRandom().nextInt(Math.max(1, loot.max() - loot.min() + 1));
            out.add(new ItemStack(loot.item(), n));
        }
        return out;
    }

    private static void treasure(LivingEntity who, ServerLevel sl, double s) {
        List<ItemStack> loot = roll(TREASURE, TREASURE_BASE_STACKS + (int) Math.round(TREASURE_EXTRA_STACKS * s), who);
        BlockPos spot = chestSpot(who, sl);
        if (spot != null) {
            Direction facing = Direction.fromYRot(who.getYRot()).getOpposite();
            BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
            sl.setBlockAndUpdate(spot, chest);
            if (sl.getBlockEntity(spot) instanceof ChestBlockEntity box) {
                int size = box.getContainerSize();
                List<Integer> slots = new ArrayList<>();
                for (int i = 0; i < size; i++) slots.add(i);
                java.util.Collections.shuffle(slots, new java.util.Random(who.getRandom().nextLong()));
                int next = 0;
                for (ItemStack stack : loot) {
                    if (next < slots.size()) box.setItem(slots.get(next++), stack);
                    else burst(sl, Vec3.atCenterOf(spot).add(0, 0.6, 0), stack);
                }
                box.setChanged();
                FortuneEncounterFx.chest(sl, Vec3.atBottomCenterOf(spot));
                return;
            }
        }
        // no room for a chest: the loot bursts out at their feet
        Vec3 at = who.position().add(0, 0.6, 0);
        for (ItemStack stack : loot) burst(sl, at, stack);
        FortuneEncounterFx.chest(sl, who.position());
    }

    /** Air with solid ground under it, two blocks in front first, then beside and behind; null when there is none. */
    static BlockPos chestSpot(LivingEntity who, ServerLevel sl) {
        Vec3 look = who.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x);
        Vec3[] tries = {flat.scale(2), flat.scale(2).add(side), flat.scale(2).subtract(side), side.scale(2),
                side.scale(-2), flat.scale(-2), flat.scale(1.2)};
        for (Vec3 offset : tries) {
            BlockPos column = BlockPos.containing(who.position().add(offset));
            for (int dy = 1; dy >= -2; dy--) {
                BlockPos pos = column.above(dy);
                BlockPos below = pos.below();
                if (sl.getBlockState(pos).isAir() && sl.getBlockState(below).isFaceSturdy(sl, below, Direction.UP)) {
                    return pos;
                }
            }
        }
        return null;
    }

    /** An item thrown up out of a spot, a little to one side. */
    static void burst(ServerLevel sl, Vec3 at, ItemStack stack) {
        ItemEntity item = new ItemEntity(sl, at.x, at.y, at.z, stack);
        double a = sl.getRandom().nextDouble() * Math.PI * 2;
        item.setDeltaMovement(Math.cos(a) * 0.12, 0.32 + sl.getRandom().nextDouble() * 0.12, Math.sin(a) * 0.12);
        item.setPickUpDelay(10);
        sl.addFreshEntity(item);
    }

    // =========================
    // The others
    // =========================

    private static void lightning(LivingEntity who, ServerLevel sl, double s) {
        if (!(who instanceof Player player)) return;
        LivingEntity foe = Spells.nearest(Spells.foesAround(player, sl, who.position(), LIGHTNING_SEARCH), who);
        if (foe == null) return;
        int branches = 1 + (int) Math.round(LIGHTNING_EXTRA_BRANCHES * Math.min(1.0, s));
        ChainLightning.around(foe.position(), LIGHTNING_BRANCH_REACH)
                .most(branches)
                .damage((float) (LIGHTNING_DAMAGE * s))
                .tint(FortuneEncounterFx.BOLT_GOLD)
                .stun(20)
                .onHit((enemy, at) -> FortuneEncounterFx.boltLanded(sl, at))
                .strike(who, sl);
        Spells.sound(sl, foe.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2f, 1.4f);
    }

    private static void blessing(LivingEntity who, ServerLevel sl, double s) {
        float missing = who.getMaxHealth() - who.getHealth();
        who.heal((float) (missing * Math.min(1.0, s)));
        if (s >= 1.0) Spells.cleanse(who);
        int absorb = Math.max(0, (int) Math.round(2 * s) - 1);
        who.addEffect(new MobEffectInstance(MobEffects.REGENERATION, (int) (BLESSING_REGEN_TICKS * s), 1));
        who.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, (int) (BLESSING_ABSORB_TICKS * s), absorb));
        who.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, (int) (BLESSING_RESIST_TICKS * s), 0));
        who.addEffect(new MobEffectInstance(MobEffects.LUCK, (int) (BLESSING_LUCK_TICKS * s), 0));
        FortuneEncounterFx.blessing(sl, who);
    }

    private static void ingredient(LivingEntity who, ServerLevel sl, double s) {
        if (!(who instanceof Player player)) return;
        List<String> pathways = SequenceCommands.PATHWAYS;
        String pathway = pathways.get(who.getRandom().nextInt(pathways.size()));
        boolean higher = s >= 1.0 && who.getRandom().nextDouble() < INGREDIENT_HIGHER_CHANCE;
        int sequence = higher ? Beyonder.WEAKEST_SEQUENCE - 1 : Beyonder.WEAKEST_SEQUENCE;
        ItemStack stack = BeyonderCharacteristicItem.of(pathway, sequence);
        give(player, sl, stack);
        FortuneEncounterFx.ingredient(sl, who);
    }

    private static void helper(LivingEntity who, ServerLevel sl, double s) {
        if (!(who instanceof Player player)) return;
        int ticks = (int) (HELPER_BASE_TICKS + HELPER_EXTRA_TICKS * Math.min(1.0, s));
        float yaw = who.getYRot();
        Vec3 look = who.getLookAngle();
        Vec3 ahead = who.position().add(look.x * 2.5, 0, look.z * 2.5);
        Vec3 feet = Spells.groundNear(who, sl, ahead, 3);
        if (feet == null) feet = who.position();
        List<Mob> came = new ArrayList<>();
        if (s >= HELPER_GOLEM_FROM) {
            Mob golem = Marionette.spawnSummon(EntityTypes.IRON_GOLEM, player, sl, feet, yaw + 180f, ticks);
            if (golem != null) came.add(golem);
        } else {
            for (int i = 0; i < 2; i++) {
                Vec3 at = feet.add((i == 0 ? -0.8 : 0.8) * Math.cos(Math.toRadians(yaw)), 0,
                        (i == 0 ? -0.8 : 0.8) * Math.sin(Math.toRadians(yaw)));
                Mob wolf = Marionette.spawnSummon(EntityTypes.WOLF, player, sl, at, yaw + 180f, ticks);
                if (wolf != null) came.add(wolf);
            }
        }
        for (Mob mob : came) FortuneEncounterFx.arrival(sl, mob);
    }

    private static void experience(LivingEntity who, ServerLevel sl, double s) {
        if (!(who instanceof Player player)) return;
        int total = (int) Math.round(XP_BASE + XP_EXTRA * s);
        int each = Math.max(1, total / XP_DROPS);
        int last = total - each * (XP_DROPS - 1);
        Later.times(sl, 0, XP_GAP, XP_DROPS, i -> {
            if (!player.isAlive() || player.level() != sl) return;
            player.giveExperiencePoints(i == XP_DROPS - 1 ? Math.max(0, last) : each);
            FortuneEncounterFx.experienceDrop(sl, player);
        });
    }

    private static void find(LivingEntity who, ServerLevel sl, double s) {
        int count = FIND_BASE + (int) Math.round(FIND_EXTRA * s);
        Vec3 at = who.position().add(0, 0.2, 0);
        for (ItemStack stack : roll(FIND, count, who)) burst(sl, at, stack);
        FortuneEncounterFx.find(sl, who.position());
    }

    private static boolean hasWornOut(LivingEntity who) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = who.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.isDamageableItem() && stack.isDamaged()) return true;
        }
        return false;
    }

    private static void mending(LivingEntity who, ServerLevel sl, double s) {
        double share = Math.min(1.0, s);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = who.getItemBySlot(slot);
            if (stack.isEmpty() || !stack.isDamageableItem() || !stack.isDamaged()) continue;
            stack.setDamageValue((int) Math.round(stack.getDamageValue() * (1.0 - share)));
        }
        FortuneEncounterFx.mending(sl, who);
    }

    private static void streak(LivingEntity who, ServerLevel sl, double s) {
        FortuneBars.add(who, FortuneBars.Bar.LUCK, STREAK_LUCK * s);
        int ticks = Math.max(100, (int) (STREAK_TICKS * Math.min(1.0, s)));
        who.addEffect(new MobEffectInstance(MobEffects.SPEED, ticks, 0));
        who.addEffect(new MobEffectInstance(MobEffects.HASTE, ticks, 0));
        FortuneEncounterFx.streak(sl, who);
    }

    private static void freeCast(LivingEntity who, ServerLevel sl, double s) {
        Predicate<ServerPlayer> hook = Hooks.freeCast;
        if (hook != null && who instanceof ServerPlayer player) hook.test(player);
    }

    /** Into their inventory, or at their feet when it is full. */
    static void give(Player player, ServerLevel sl, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) burst(sl, player.position().add(0, 0.6, 0), stack);
    }
}
