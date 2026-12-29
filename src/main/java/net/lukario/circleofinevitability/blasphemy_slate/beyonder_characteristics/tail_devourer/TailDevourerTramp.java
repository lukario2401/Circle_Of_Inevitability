package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Marks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * Key 1, Tramp (Sequence 9): dirty fighting and living off scraps.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerTramp implements TailDevourerPart {

    static final int BLOW_COST = LowSequenceCosts.SEQ9_LIGHT;
    static final int LOOK_COST = LowSequenceCosts.SEQ9_NORMAL;
    static final int ADAPT_COST = LowSequenceCosts.SEQ9_NORMAL;
    static final int SCROUNGE_COST = LowSequenceCosts.SEQ9_LIGHT;
    static final int GNAW_COST = 0;

    // Dirty Blow: kick, sand, headbutt, and over again
    static final double BLOW_LEAP = 4;
    static final float BLOW = 3, HEADBUTT = 5, EMPTY_HANDS = 2;
    static final int TRICKS = 3, IN_A_ROW = 100;
    static final int KNEE_TICKS = 60, SAND_TICKS = 40, STUNNED = 20;

    // Hungry Look
    static final double LOOK_RANGE = 12;
    static final int LOOK_FREEZE = 20, LOOK_TICKS = 200, LOOK_FLEE = 100;
    static final float LOOK_BONUS = 0.15f;
    /** Whatever has no more health than this, or stands no taller, runs. */
    static final float SMALL_HEALTH = 10, SMALL_HEIGHT = 1;
    private static final String LOOKED = "tail_devourer_looked";

    // Adapt
    static final int ADAPT_TICKS = 60, ADAPT_CHECK = 10;
    static final double ADAPT_STRAY = 3;
    static final int TWO_FROM = TailDevourer.DEPRIVER, ALL_FROM = TailDevourer.HYDRA;
    /** Blocks down that count as a height, and how far above the sea everything does. */
    static final int DROP = 10, MOUNTAIN = 70;
    static final int DARK_LIGHT = 4;
    static final float HOT_BIOME = 1.5f;
    private static final String ADAPTED = "tail_devourer_adapted";

    // Scrounge
    static final double SCROUNGE_REACH = 5;
    static final int INGREDIENT_ONE_IN = 6;
    private static final String SEARCHED = "tail_devourer_searched", SEARCHED_DAY = "tail_devourer_searched_day";
    private static final long DAY = 24000;

    // Gnaw
    static final float GNAW_HEALTH = 4, GNAW_FOOD = 6;

    private record Streak(int next, long until) {}

    private static final Map<UUID, Streak> STREAKS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Who is getting used to something, and to what. */
    private static final Map<UUID, Place> ADAPTING = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Players whose body is changed by what they are used to. */
    private static final Map<UUID, List<Place>> USED_TO = PlayerMap.untilLogout();

    @Override public void setUp() {
        Freeze.addImmunity(one -> one instanceof Player player && isUsedTo(player, Place.COLD));
    }

    // =========================
    // Dirty Blow
    // =========================

    static AbilityWheel.Result dirtyBlow(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = TailDevourerGlutton.prey(player, sl, BLOW_LEAP);
        if (target == null) return TailDevourer.refuse(player, "Nobody is close enough to hit.");
        dirtyBlow(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Closes in and strikes: the next trick of the row, or the first after a pause. Which one it was (0 to 2). */
    static int dirtyBlow(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        long now = sl.getGameTime();
        Streak streak = STREAKS.get(caster.getUUID());
        int trick = streak == null || now > streak.until ? 0 : streak.next;
        STREAKS.put(caster.getUUID(), new Streak((trick + 1) % TRICKS, now + IN_A_ROW));

        TailDevourerGlutton.closeIn(caster, target, BLOW_LEAP);
        TailDevourerFx.dirtyBlow(caster, target, sl, trick);
        boolean bare = caster.getMainHandItem().isEmpty() && caster.getOffhandItem().isEmpty();
        Spells.strike(caster, target, ((trick == 2 ? HEADBUTT : BLOW) + (bare ? EMPTY_HANDS : 0)) * TailDevourer.might(caster, TailDevourer.TRAMP));
        if (!target.isAlive()) return trick;
        switch (trick) {
            case 0 -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, KNEE_TICKS, 1), caster);
            case 1 -> Blind.apply(target, Spells.holdLength(target, SAND_TICKS));
            default -> Root.apply(target, Spells.holdLength(target, STUNNED), RootRestriction.EVERYTHING);
        }
        return trick;
    }

    // =========================
    // Hungry Look
    // =========================

    static AbilityWheel.Result hungryLook(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, TailDevourer.reach(player, LOOK_RANGE));
        if (target == null) return TailDevourer.refuse(player, "Nobody meets your eyes.");
        hungryLook(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** It knows what it is to be looked at like that. */
    static boolean hungryLook(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        TailDevourerFx.hungryLook(caster, target, sl);
        Root.apply(target, Spells.holdLength(target, LOOK_FREEZE), RootRestriction.EVERYTHING);
        Marks.add(target, caster, LOOKED, 1, LOOK_TICKS);
        if (isSmall(target)) Fear.apply(target, caster, LOOK_FLEE);
        return true;
    }

    static boolean isSmall(LivingEntity one) {
        return !Spells.isGreat(one) && (one.getMaxHealth() <= SMALL_HEALTH || one.getBbHeight() <= SMALL_HEIGHT);
    }

    /** What you have looked at like that, you hurt more. */
    @Override public void hurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && Marks.count(event.getEntity(), attacker, LOOKED) > 0)
            event.setAmount(event.getAmount() * (1 + LOOK_BONUS));
    }

    // =========================
    // Adapt
    // =========================

    /** What a body can get used to. 'id' is what is saved. The first that is true where it stands, and is not known yet, is learned. */
    enum Place {
        WATER("water", "the water", (one, sl) -> one.isInWater()),
        HEAT("heat", "the heat", (one, sl) -> one.isOnFire() || one.isInLava() || sl.getBlockState(one.getOnPos()).is(Blocks.MAGMA_BLOCK)
                || sl.getBiome(one.blockPosition()).value().getBaseTemperature() >= HOT_BIOME),
        COLD("cold", "the cold", (one, sl) -> one.getTicksFrozen() > 0 || inSnow(one, sl)
                || sl.getBiome(one.blockPosition()).value().coldEnoughToSnow(one.blockPosition(), sl.getSeaLevel())),
        HEIGHTS("heights", "heights", TailDevourerTramp::isHigh),
        DARK("dark", "the dark", (one, sl) -> sl.getMaxLocalRawBrightness(BlockPos.containing(one.getEyePosition())) <= DARK_LIGHT);

        final String id, words;
        final BiPredicate<LivingEntity, ServerLevel> here;

        Place(String id, String words, BiPredicate<LivingEntity, ServerLevel> here) {
            this.id = id;
            this.words = words;
            this.here = here;
        }

        static @Nullable Place byId(String id) {
            for (Place place : values()) if (place.id.equals(id)) return place;
            return null;
        }
    }

    private static boolean inSnow(LivingEntity one, ServerLevel sl) {
        BlockState under = sl.getBlockState(one.getOnPos()), at = sl.getBlockState(one.blockPosition());
        return at.is(Blocks.POWDER_SNOW) || at.is(Blocks.SNOW) || under.is(BlockTags.SNOW) || under.is(BlockTags.ICE);
    }

    /** On a mountain, or with a long drop beside it. */
    private static boolean isHigh(LivingEntity one, ServerLevel sl) {
        if (one.getY() >= sl.getSeaLevel() + MOUNTAIN && sl.canSeeSky(one.blockPosition())) return true;
        for (int side = 0; side < 4; side++) if (isDrop(sl, BlockPos.containing(Spells.spotAround(one.position(), side * 90, 2)))) return true;
        return false;
    }

    private static boolean isDrop(ServerLevel sl, BlockPos from) {
        for (int down = 0; down < DROP; down++) {
            BlockPos at = from.below(down);
            if (!sl.isLoaded(at) || !sl.getBlockState(at).getCollisionShape(sl, at).isEmpty() || !sl.getFluidState(at).isEmpty()) return false;
        }
        return true;
    }

    static AbilityWheel.Result adapt(ServerPlayer player, ServerLevel sl) {
        if (ADAPTING.containsKey(player.getUUID())) return TailDevourer.refuse(player, "You are getting used to it already.");
        List<Place> known = usedTo(player);
        Place place = null;
        boolean anything = false;
        for (Place one : Place.values()) {
            if (!one.here.test(player, sl)) continue;
            anything = true;
            if (!known.contains(one)) {
                place = one;
                break;
            }
        }
        if (place == null) return TailDevourer.refuse(player, anything ? "You are used to this already." : "There is nothing here to get used to.");
        getUsedTo(player, sl, place);
        return AbilityWheel.Result.DONE;
    }

    private static void getUsedTo(ServerPlayer player, ServerLevel sl, Place place) {
        Vec3 from = player.position();
        ADAPTING.put(player.getUUID(), place);
        TailDevourerFx.adapt(player, sl, place.id, ADAPT_TICKS);
        Later.repeat(sl, ADAPT_CHECK, ADAPT_TICKS, tick -> {
            if (ADAPTING.get(player.getUUID()) != place) return false;
            if (Spells.casterStillHere(player, sl) && player.position().distanceTo(from) <= ADAPT_STRAY) return true;
            ADAPTING.remove(player.getUUID());
            Spells.tell(player, Component.literal("You moved on before you were used to " + place.words + "."));
            return false;
        });
        Later.run(sl, ADAPT_TICKS + 1, () -> {
            if (!ADAPTING.remove(player.getUUID(), place) || !Spells.casterStillHere(player, sl)) return;
            learn(player, place);
            TailDevourerFx.adapted(player, sl, place.id);
            Spells.tell(player, Component.literal("You are used to " + place.words + "."));
        });
    }

    /** How many places a body keeps: 1, 2 from Sequence 5, all from 3. */
    static int keeps(LivingEntity one) {
        int sequence = TailDevourer.sequenceOf(one);
        return sequence <= ALL_FROM ? Place.values().length : sequence <= TWO_FROM ? 2 : 1;
    }

    /** The newest stays, the oldest goes when there are too many. Saved, kept through death. */
    static void learn(ServerPlayer player, Place place) {
        List<Place> known = new ArrayList<>(usedTo(player));
        known.remove(place);
        known.add(place);
        while (known.size() > keeps(player)) known.removeFirst();
        CompoundTag kept = kept(player);
        kept.putString(ADAPTED, String.join(",", known.stream().map(one -> one.id).toList()));
        keep(player, kept);
        carry(player, known);
    }

    /** What this player is used to, the oldest first. */
    static List<Place> usedTo(Player player) {
        String saved = kept(player).getStringOr(ADAPTED, "");
        if (saved.isEmpty()) return List.of();
        return Arrays.stream(saved.split(",")).map(Place::byId).filter(java.util.Objects::nonNull).toList();
    }

    /** Whether it helps them now (one of this Pathway only). */
    static boolean isUsedTo(Player player, Place place) {
        List<Place> places = USED_TO.get(player.getUUID());
        return places != null && places.contains(place);
    }

    private static CompoundTag kept(Player player) {
        return player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
    }

    private static void keep(Player player, CompoundTag kept) {
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    /** What each place does to the body of whoever is used to it. */
    private record Change(Place place, Holder<Attribute> attribute, Identifier id, double amount, Operation operation) {}

    private static @Nullable List<Change> changes;

    private static List<Change> changes() {                 // not a constant: Forge's own attributes are registered later than this class is read
        if (changes == null) changes = List.of(
                new Change(Place.WATER, Attributes.OXYGEN_BONUS, Physique.id("tail_devourer_breath"), 2, Operation.ADD_VALUE),       // three times as long
                new Change(Place.WATER, ForgeMod.SWIM_SPEED.getHolder().orElseThrow(), Physique.id("tail_devourer_swim"), 0.4, Operation.ADD_MULTIPLIED_BASE),
                new Change(Place.HEAT, Attributes.BURNING_TIME, Physique.id("tail_devourer_burning"), -0.5, Operation.ADD_MULTIPLIED_TOTAL),
                new Change(Place.HEIGHTS, Attributes.SAFE_FALL_DISTANCE, Physique.id("tail_devourer_falls"), 4, Operation.ADD_VALUE));
        return changes;
    }

    /** Powder snow holds a walker back by a tenth: this makes up for it. */
    private static final Identifier SNOW_STEP = Physique.id("tail_devourer_snow");
    private static final double SNOW_STEP_AMOUNT = 0.12;
    private static final int SEES = 420;

    private static void carry(ServerPlayer player, List<Place> places) {
        if (places.size() > keeps(player)) places = places.subList(places.size() - keeps(player), places.size());
        List<Place> before = USED_TO.getOrDefault(player.getUUID(), List.of());
        for (Change change : changes()) Physique.keep(player, change.attribute, change.id, change.amount, change.operation, places.contains(change.place));
        if (!places.contains(Place.COLD)) Physique.remove(player, Attributes.MOVEMENT_SPEED, SNOW_STEP);
        if (places.contains(Place.DARK)) Spells.keepEffect(player, MobEffects.NIGHT_VISION, 0, SEES * 2);
        else if (before.contains(Place.DARK)) player.removeEffect(MobEffects.NIGHT_VISION);
        if (places.isEmpty()) USED_TO.remove(player.getUUID());
        else USED_TO.put(player.getUUID(), List.copyOf(places));
    }

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        carry(player, usedTo(player));
    }

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        if (!isUsedTo(player, Place.COLD)) return;
        if (player.getTicksFrozen() > 0) player.setTicksFrozen(0);
        Physique.keep(player, Attributes.MOVEMENT_SPEED, SNOW_STEP, SNOW_STEP_AMOUNT, Operation.ADD_MULTIPLIED_TOTAL, sl.getBlockState(player.blockPosition()).is(Blocks.POWDER_SNOW));
    }

    /** Hot ground does nothing to feet that are used to the heat. */
    @Override public boolean attacked(LivingAttackEvent event) {
        return event.getEntity() instanceof Player player && (event.getSource().is(DamageTypes.HOT_FLOOR) || event.getSource().is(DamageTypes.CAMPFIRE)) && isUsedTo(player, Place.HEAT);
    }

    /** Whoever has left the Pathway is no longer used to anything. */
    @Override public void serverTick(long time) {
        if (time % 20 != 0 || USED_TO.isEmpty()) return;
        var server = ServerLifecycleHooks.getCurrentServer();
        for (UUID id : List.copyOf(USED_TO.keySet())) {
            ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(id);
            if (player != null && !TailDevourer.isTailDevourer(player, TailDevourer.TRAMP)) carry(player, List.of());
        }
    }

    // =========================
    // Scrounge
    // =========================

    /** What can be searched, and what lies in it to eat. The first that fits. */
    private enum Spot {
        BARREL(state -> state.is(Blocks.BARREL) || state.is(Blocks.CHEST) || state.is(Blocks.COMPOSTER) || state.is(Blocks.CAULDRON),
                Items.BREAD, Items.ROTTEN_FLESH, Items.COOKIE, Items.DRIED_KELP, Items.POISONOUS_POTATO, Items.BAKED_POTATO, Items.APPLE),
        BUSH(state -> state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS) || state.getBlock() instanceof VegetationBlock || state.is(BlockTags.CROPS) || state.is(BlockTags.REPLACEABLE)
                && !state.isAir() && state.getFluidState().is(Fluids.EMPTY) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.HAY_BLOCK),
                Items.SWEET_BERRIES, Items.APPLE, Items.GLOW_BERRIES, Items.SPIDER_EYE, Items.MELON_SLICE, Items.BEETROOT),
        SHORE(state -> state.is(BlockTags.SAND) || state.is(Blocks.CLAY) || state.is(Blocks.GRAVEL),
                Items.COD, Items.DRIED_KELP, Items.SALMON, Items.ROTTEN_FLESH, Items.PUFFERFISH),
        GROUND(state -> state.is(BlockTags.DIRT) || state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SNOW)
                || state.is(BlockTags.NYLIUM) || state.is(Blocks.SOUL_SOIL) || state.is(Blocks.SOUL_SAND),
                Items.CARROT, Items.POTATO, Items.BEETROOT, Items.POISONOUS_POTATO, Items.ROTTEN_FLESH);

        final java.util.function.Predicate<BlockState> fits;
        final Item[] food;

        Spot(java.util.function.Predicate<BlockState> fits, Item... food) {
            this.fits = fits;
            this.food = food;
        }

        static @Nullable Spot of(BlockState state) {
            for (Spot spot : values()) if (spot.fits.test(state)) return spot;
            return null;
        }
    }

    /** What the kitchen wants (the seasonings, and things some dishes are made of). */
    private static final Item[] INGREDIENTS = {Items.SUGAR, Items.SUGAR, Items.HONEY_BOTTLE, Items.FERMENTED_SPIDER_EYE, Items.GOLDEN_CARROT, Items.BLAZE_POWDER, Items.EGG, Items.SLIME_BALL};

    static AbilityWheel.Result scrounge(ServerPlayer player, ServerLevel sl) {
        if (!(player.pick(SCROUNGE_REACH, 1, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return TailDevourer.refuse(player, "Look at a bush, a barrel or a patch of ground.");
        Spot spot = Spot.of(sl.getBlockState(hit.getBlockPos()));
        if (spot == null) return TailDevourer.refuse(player, "There is nothing to find in that.");
        if (!search(player, sl, hit.getBlockPos())) return TailDevourer.refuse(player, "You have been through this today.");
        RandomSource random = player.getRandom();
        boolean ingredient = random.nextInt(INGREDIENT_ONE_IN) == 0;
        Item[] from = ingredient ? INGREDIENTS : spot.food;
        Block.popResourceFromFace(sl, hit.getBlockPos(), hit.getDirection(), new ItemStack(from[random.nextInt(from.length)]));
        TailDevourerFx.scrounge(player, sl, hit.getLocation(), ingredient);
        return AbilityWheel.Result.DONE;
    }

    /** Remembers that this player has searched here today. False: they had already. A spot is two blocks wide. Saved. */
    static boolean search(Player player, ServerLevel sl, BlockPos pos) {
        long today = sl.getGameTime() / DAY;
        long here = BlockPos.asLong(pos.getX() >> 1, pos.getY() >> 1, pos.getZ() >> 1) ^ sl.dimension().identifier().toString().hashCode() * 0x9E3779B97F4A7C15L;
        CompoundTag kept = kept(player);
        long[] spots = kept.getLongOr(SEARCHED_DAY, -1) == today ? kept.getLongArray(SEARCHED).orElse(new long[0]) : new long[0];
        for (long spot : spots) if (spot == here) return false;
        spots = Arrays.copyOf(spots, spots.length + 1);
        spots[spots.length - 1] = here;
        kept.putLongArray(SEARCHED, spots);
        kept.putLong(SEARCHED_DAY, today);
        keep(player, kept);
        return true;
    }

    // =========================
    // Gnaw
    // =========================

    static AbilityWheel.Result gnaw(ServerPlayer player, ServerLevel sl) {
        if (player.getFoodData().getFoodLevel() >= 20) return TailDevourer.refuse(player, "You are full. Leave the arm on.");
        if (!Spells.payBlood(player, GNAW_HEALTH, GNAW_HEALTH + 1)) return TailDevourer.refuse(player, "There is not enough left of you to bite.");
        TailDevourerFx.gnaw(player, sl);
        TailDevourerHunger.feed(player, GNAW_FOOD);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Moments
    // =========================

    @Override public void clearState(Player player) {
        STREAKS.remove(player.getUUID());
        ADAPTING.remove(player.getUUID());
        if (player instanceof ServerPlayer one && USED_TO.containsKey(player.getUUID())) carry(one, List.of());
    }

    @Override public void leaves(ServerPlayer player) {
        if (USED_TO.containsKey(player.getUUID())) carry(player, List.of());       // night vision is saved with the body
        clearState(player);
    }

    @Override public void stops() {
        STREAKS.clear();
        ADAPTING.clear();
        USED_TO.clear();
    }
}
