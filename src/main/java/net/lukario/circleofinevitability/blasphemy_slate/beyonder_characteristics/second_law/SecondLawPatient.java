package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.BodyPose;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.WeaponCoat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 1, Patient (Sequence 9): fighting by being sick near people. Every cast has a form for any caster, so that a Beyonder
 * mob can use it: burst, spitAt, coat (and taintAimed), lieDown.
 */
public final class SecondLawPatient implements SecondLawPart {

    // Open an Ulcer: what bursts is wider with every Sequence, and so is the aura
    static final int ULCER_COST = LowSequenceCosts.SEQ9_LIGHT;
    static final float ULCER_BLOOD = 2f;
    static final double ULCER_RADIUS = 4, ULCER_AURA = 2, ULCER_WIDER = 0.5;
    static final int ULCER_TICKS = 120, ULCER_EVERY = 5;

    // Spit
    static final int SPIT_COST = LowSequenceCosts.SEQ9_LIGHT, SPIT_COLONIES = 1;
    static final double SPIT_RANGE = 16;
    static final float SPIT_DAMAGE = 3f;
    static final int SPIT_BLIND = 20;
    /** It hits the face of whoever looks at least this much toward the caster (1 straight at them, 0 sideways). */
    static final double SPIT_FACE = 0.5;

    // Taint
    static final int TAINT_COST = LowSequenceCosts.SEQ9_LIGHT;
    static final int COAT_HITS = 5, COAT_TICKS = 6000;
    static final float COAT_DAMAGE = 2f;
    static final double TAINT_REACH = 6, TAINT_WATER_RADIUS = 4;
    static final int TAINT_TICKS = 6000;
    /** One Beyonder's tainted chests and waters: a new one past this takes the place of the oldest. */
    static final int TAINT_MOST = 12;
    private static final int WATER_EVERY = 10, SPOILED_EVERY = 200;

    // Sickbed
    static final int SICKBED_COST = LowSequenceCosts.SEQ9_NORMAL;
    static final int SICKBED_TICKS = 100;
    static final float SICKBED_HEAL = 2f;
    static final int SICKBED_COLONIES = 1;
    /** Mobs this near lose interest, unless the caster hit them this recently (ticks). */
    static final double SICKBED_FORGET = 32;
    static final int SICKBED_JUST_HIT = 100;
    /** Moving this far gets the caster up, and so does one blow for this share of its health. */
    static final double SICKBED_MOVED = 0.6;
    static final float SICKBED_STRUCK = 0.15f;
    private static final int SICKBED_FORGET_EVERY = 10, SICKBED_IGNORED = 30;

    private static final String COAT = "second_law_taint", BED_TIMER = "second_law_sickbed", ULCER_TIMER = "second_law_ulcer";
    private static final String TAG = "coi_second_law_taint", OWNER = "owner", UNTIL = "until";
    private static final int RGB = 0xB7C23A;

    /** A chest or a water that makes ill. */
    private record Spot(UUID owner, ResourceKey<Level> level, BlockPos at, boolean water, long until) {}

    /** Where they lie, and which time it is that they do: a later one is not ended by an earlier one's clock. */
    private record Bed(ServerLevel level, Vec3 at, int number) {}

    private static final List<Spot> SPOTS = new ArrayList<>();
    private static final Map<UUID, Bed> BEDS = new HashMap<>();
    private static final Map<UUID, Integer> ULCERS = new HashMap<>();
    /** Players who see the count of their coated hits. */
    private static final Set<UUID> COATED = new HashSet<>();
    private static int casts;

    @Override public void setUp() {
        AbilityGuide.addNotes(SecondLaw.PATHWAY, SecondLawGuide::notes);
    }

    // =========================
    // Open an Ulcer
    // =========================

    static AbilityWheel.Result openAnUlcer(ServerPlayer player, ServerLevel sl) {
        return burst(player, sl) ? AbilityWheel.Result.DONE : SecondLaw.refuse(player, "You are too weak to open another wound.");
    }

    static double wider(LivingEntity caster) {
        return ULCER_WIDER * (SecondLaw.PATIENT - SecondLaw.sequenceOf(caster));
    }

    /** It gives up a heart, everything round it falls ill, and for a while whoever comes near does too. False: it has no heart to give. */
    static boolean burst(LivingEntity caster, ServerLevel sl) {
        if (!(caster instanceof Player player && player.getAbilities().instabuild)) {
            if (!Spells.payBlood(caster, ULCER_BLOOD, 0)) return false;
            Colonies.bled(caster, ULCER_BLOOD, false);
        }
        double radius = ULCER_RADIUS + wider(caster), aura = ULCER_AURA + wider(caster);
        SecondLawFx.ulcer(sl, caster, radius, aura, ULCER_TICKS);
        Cases.infectAround(caster, sl, caster.position(), radius, true);
        int number = ++casts;
        ULCERS.put(caster.getUUID(), number);                    // a new one takes the place of the one still open
        if (caster instanceof Player player) HudTimer.show(player, ULCER_TIMER, "Ulcer", ULCER_TICKS, RGB);
        Later.repeat(sl, ULCER_EVERY, ULCER_TICKS, tick -> {
            if (ULCERS.getOrDefault(caster.getUUID(), 0) != number || !Spells.casterStillHere(caster, sl)) return false;
            Cases.infectAround(caster, sl, caster.position(), aura, true);
            return true;
        }, () -> ULCERS.remove(caster.getUUID(), number));
        return true;
    }

    // =========================
    // Spit
    // =========================

    static AbilityWheel.Result spit(ServerPlayer player, ServerLevel sl) {
        return spitAt(player, sl) ? AbilityWheel.Result.DONE : SecondLaw.refuse(player, Colonies.tooFew(SPIT_COLONIES));
    }

    /** A glob where it looks. False: no Colony left. */
    static boolean spitAt(LivingEntity caster, ServerLevel sl) {
        if (!Colonies.spend(caster, SPIT_COLONIES)) return false;
        SecondLawFx.spit(caster, sl, SPIT_RANGE, target -> spatOn(caster, target));
        return true;
    }

    static void spatOn(LivingEntity caster, LivingEntity target) {
        Cases.infect(target, caster, true);                      // before the blow: what it kills has died ill
        Vec3 toCaster = caster.getEyePosition().subtract(target.getEyePosition()).normalize();
        if (target.getLookAngle().dot(toCaster) >= SPIT_FACE) Blind.apply(target, SPIT_BLIND);
        Spells.strike(caster, target, SPIT_DAMAGE * SecondLaw.growth(caster, SecondLaw.PATIENT));
    }

    // =========================
    // Taint
    // =========================

    static AbilityWheel.Result taint(ServerPlayer player, ServerLevel sl) {
        String tainted = taintAimed(player, sl);
        if (tainted == null) coat(player, sl);
        else Spells.tell(player, Component.literal("You have tainted the " + tainted + " for " + TAINT_TICKS / 1200 + " minutes."));
        return AbilityWheel.Result.DONE;
    }

    /** The next hits of its hand or weapon infect, and hurt more. */
    static void coat(LivingEntity caster, ServerLevel sl) {
        WeaponCoat.armAny(caster, COAT, COAT_HITS, COAT_TICKS, (attacker, target, amount, level) -> {
            Cases.infect(target, attacker, true);
            int left = WeaponCoat.charges(attacker, COAT);
            SecondLawFx.coatedHit(level, target);
            SecondLawFx.coated(level, attacker, left);
            showCoat(attacker, left);
            return amount + COAT_DAMAGE * SecondLaw.growth(attacker, SecondLaw.PATIENT);
        });
        SecondLawFx.coated(sl, caster, COAT_HITS);
        showCoat(caster, COAT_HITS);
    }

    static int coatedHits(LivingEntity caster) {
        return WeaponCoat.charges(caster, COAT);
    }

    private static void showCoat(LivingEntity caster, int left) {
        if (!(caster instanceof Player player)) return;
        if (left > 0) {
            COATED.add(player.getUUID());
            HudCounter.show(player, COAT, SecondLawFx.WHEEL + "taint", "Tainted hits", left, COAT_HITS, RGB);
        } else if (COATED.remove(player.getUUID())) HudCounter.hide(player, COAT);
    }

    /** Food on the ground, a chest or water it looks at becomes infectious. Returns which it was, or null if it looks at neither. */
    static @Nullable String taintAimed(LivingEntity caster, ServerLevel sl) {
        Vec3 from = caster.getEyePosition(), to = from.add(caster.getLookAngle().scale(TAINT_REACH));
        BlockHitResult block = sl.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, caster));
        // food may lie under water: only solid ground hides it
        BlockHitResult ground = sl.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, caster));
        ItemEntity food = foodOn(sl, from, ground.getType() == HitResult.Type.MISS ? to : ground.getLocation());
        long until = sl.getGameTime() + TAINT_TICKS;
        if (food != null) {
            food.setItem(tainted(food.getItem(), caster.getUUID(), until));
            SecondLawFx.tainted(sl, food.position());
            return "food";
        }
        if (block.getType() == HitResult.Type.MISS) return null;
        BlockPos at = block.getBlockPos();
        boolean water = sl.getFluidState(at).is(FluidTags.WATER);
        if (sl.getBlockEntity(at) instanceof Container) water = false;                     // a chest under water is a chest
        else if (!water) return null;
        SPOTS.removeIf(spot -> spot.level.equals(sl.dimension()) && spot.at.equals(at) && spot.owner.equals(caster.getUUID()));
        List<Spot> mine = SPOTS.stream().filter(spot -> spot.owner.equals(caster.getUUID())).toList();
        if (mine.size() >= TAINT_MOST) SPOTS.remove(mine.getFirst());
        SPOTS.add(new Spot(caster.getUUID(), sl.dimension(), at.immutable(), water, until));
        SecondLawFx.tainted(sl, Vec3.atCenterOf(at));
        return water ? "water" : "chest";
    }

    /** The food lying nearest to the start of this line. */
    private static @Nullable ItemEntity foodOn(ServerLevel sl, Vec3 from, Vec3 to) {
        // a little past the end: what lies on the ground looked at is not in front of it
        List<ItemEntity> on = sl.getEntitiesOfClass(ItemEntity.class, new AABB(from, to).inflate(0.5), item -> isFood(item.getItem())
                && (item.getBoundingBox().inflate(0.3).clip(from, to).isPresent() || item.getBoundingBox().inflate(0.3).contains(from)));
        return Spells.nearest(on, from);
    }

    private static boolean isFood(ItemStack stack) {
        return stack.has(DataComponents.FOOD);
    }

    /** A copy of the food that makes ill whoever eats it, until that game time. */
    static ItemStack tainted(ItemStack food, UUID owner, long until) {
        ItemStack copy = food.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, copy, all -> {
            CompoundTag tag = new CompoundTag();
            tag.putString(OWNER, owner.toString());
            tag.putLong(UNTIL, until);
            all.put(TAG, tag);
        });
        return copy;
    }

    private static CompoundTag taintOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag().getCompoundOrEmpty(TAG);
    }

    /** Food someone of this Pathway has tainted. */
    static boolean isTainted(ItemStack stack) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && taintOf(stack).getLongOr(UNTIL, 0) > server.overworld().getGameTime();
    }

    private static @Nullable LivingEntity owner(UUID id) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return null;
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) return player;
        for (ServerLevel level : server.getAllLevels()) if (level.getEntity(id) instanceof LivingEntity living && living.isAlive()) return living;
        return null;
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class TaintEvents {
        private TaintEvents() {}

        /** Whoever eats it catches the Strain. */
        @SubscribeEvent
        public static void onSecondLawTaintedFood(LivingEntityUseItemEvent.Finish event) {
            if (event.getEntity().level().isClientSide() || !isTainted(event.getItem())) return;
            try {
                Cases.infect(event.getEntity(), owner(UUID.fromString(taintOf(event.getItem()).getStringOr(OWNER, ""))), true);
            } catch (IllegalArgumentException broken) {
                CircleOfInevitability.LOGGER.warn("Tainted food without an owner");
            }
        }

        /** Whoever opens the chest catches the Strain. */
        @SubscribeEvent
        public static void onSecondLawTaintedChest(PlayerContainerEvent.Open event) {
            touchesChest(event.getEntity(), event.getContainer());
        }

        /** It may have been tainted while they stood at it: then they had their hands in it. */
        @SubscribeEvent
        public static void onSecondLawTaintedChestClosed(PlayerContainerEvent.Close event) {
            touchesChest(event.getEntity(), event.getContainer());
        }
    }

    static void touchesChest(Player player, AbstractContainerMenu menu) {
        if (!(player.level() instanceof ServerLevel sl) || SPOTS.isEmpty()) return;
        long now = sl.getGameTime();
        for (Spot spot : List.copyOf(SPOTS)) {
            if (spot.water || spot.until <= now || !spot.level.equals(sl.dimension()) || !sl.isLoaded(spot.at)) continue;
            if (sl.getBlockEntity(spot.at) instanceof Container chest && isOf(menu, chest)) Cases.infect(player, owner(spot.owner), true);
        }
    }

    /** Whether this window shows that chest, or a large chest it is half of. */
    private static boolean isOf(AbstractContainerMenu menu, Container chest) {
        for (Slot slot : menu.slots) {
            if (slot.container == chest || slot.container instanceof CompoundContainer both && both.contains(chest)) return true;
        }
        return false;
    }

    /** Whoever is in the water near a tainted spot, and what is over or gone. */
    private static void spots(long time) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        SPOTS.removeIf(spot -> spot.until <= time || isGone(server.getLevel(spot.level), spot));
        for (Spot spot : List.copyOf(SPOTS)) {
            ServerLevel sl = server.getLevel(spot.level);
            if (spot.water && sl != null && sl.isLoaded(spot.at)) wade(sl, spot);
        }
    }

    private static void wade(ServerLevel sl, Spot spot) {
        LivingEntity owner = null;
        Vec3 at = Vec3.atCenterOf(spot.at);
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(spot.at).inflate(TAINT_WATER_RADIUS), LivingEntity::isInWater)) {
            if (Spells.distanceToBody(one, at) > TAINT_WATER_RADIUS) continue;
            if (owner == null) owner = owner(spot.owner);
            if (owner == null) return;
            Cases.infect(one, owner, true);
        }
    }

    private static boolean isGone(@Nullable ServerLevel sl, Spot spot) {
        if (sl == null) return true;
        if (!sl.isLoaded(spot.at)) return false;
        return spot.water ? !sl.getFluidState(spot.at).is(FluidTags.WATER) : !(sl.getBlockEntity(spot.at) instanceof Container);
    }

    /** Food whose taint is over is plain food again, and lies in one pile with the rest. */
    private static void cleanFood(Player player, long time) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            long until = stack.isEmpty() ? 0 : taintOf(stack).getLongOr(UNTIL, 0);
            if (until == 0 || until > time) continue;
            CustomData.update(DataComponents.CUSTOM_DATA, stack, all -> all.remove(TAG));
        }
    }

    // =========================
    // Sickbed
    // =========================

    static AbilityWheel.Result sickbed(ServerPlayer player, ServerLevel sl) {
        if (inBed(player)) {
            getUp(player);
            return AbilityWheel.Result.FREE;
        }
        if (player.isPassenger() || !player.onGround() && sl.noCollision(player, player.getBoundingBox().move(0, -1, 0))) {
            return SecondLaw.refuse(player, "There is nothing here to lie down on.");
        }
        lieDown(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static boolean inBed(LivingEntity caster) {
        return BEDS.containsKey(caster.getUUID());
    }

    /** It lies where it stands, mends and breeds, and what hunts it turns away. False: it lies already. */
    static boolean lieDown(LivingEntity caster, ServerLevel sl) {
        if (inBed(caster)) return false;
        Bed bed = new Bed(sl, caster.position(), ++casts);
        BEDS.put(caster.getUUID(), bed);
        BodyPose.hold(caster, bedPose(caster));
        SecondLawFx.sickbed(sl, caster, SICKBED_TICKS);
        if (caster instanceof Player player) HudTimer.show(player, BED_TIMER, "Sickbed", SICKBED_TICKS, RGB);
        Later.repeat(sl, 1, SICKBED_TICKS + 1, tick -> {
            if (BEDS.get(caster.getUUID()) != bed) return false;
            if (!Spells.casterStillHere(caster, sl) || caster.position().distanceTo(bed.at) > SICKBED_MOVED) return false;
            if (caster instanceof Mob mob) mob.getNavigation().stop();
            if (tick % SICKBED_FORGET_EVERY == 0) loseInterest(caster);
            if (tick > 0 && tick % 20 == 0) breathe(caster, sl);
            return true;
        }, () -> {
            if (BEDS.get(caster.getUUID()) == bed) getUp(caster);
        });
        return true;
    }

    /** A player lies flat and can still be hit there; the sleeping body is nearly nothing (0.2 blocks), but the only one a mob can lie in. */
    static Pose bedPose(LivingEntity caster) {
        return caster instanceof Player ? Pose.SWIMMING : Pose.SLEEPING;
    }

    private static void breathe(LivingEntity caster, ServerLevel sl) {
        caster.heal(SICKBED_HEAL);
        Colonies.add(caster, SICKBED_COLONIES);
        SecondLawFx.sickbedBreath(sl, caster);
    }

    private static void loseInterest(LivingEntity caster) {
        for (Mob mob : LoseTrack.chasing(caster, SICKBED_FORGET)) {
            if (mob.getLastHurtByMob() == caster && mob.tickCount - mob.getLastHurtByMobTimestamp() <= SICKBED_JUST_HIT) continue;
            LoseTrack.forget(mob, caster);
            LoseTrack.ignore(mob, caster, SICKBED_IGNORED, 0);
        }
    }

    static void getUp(LivingEntity caster) {
        if (BEDS.remove(caster.getUUID()) == null) return;
        BodyPose.release(caster);
        if (caster instanceof Player player) HudTimer.hide(player, BED_TIMER);
        if (caster.level() instanceof ServerLevel sl) SecondLawFx.sickbedEnd(sl, caster);
    }

    // =========================
    // Events
    // =========================

    /** Struck hard, it cannot stay down. */
    @Override public void damaged(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (inBed(victim) && event.getAmount() >= victim.getMaxHealth() * SICKBED_STRUCK) getUp(victim);
    }

    /** A coat that has dried shows no longer. */
    @Override public void second(ServerPlayer player, ServerLevel sl) {
        if (COATED.contains(player.getUUID()) && coatedHits(player) == 0) showCoat(player, 0);
    }

    @Override public void serverTick(long time) {
        if (time % WATER_EVERY == 0 && !SPOTS.isEmpty()) spots(time);
        if (time % SPOILED_EVERY != 0) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) for (ServerPlayer player : server.getPlayerList().getPlayers()) cleanFood(player, time);
    }

    @Override public void clearState(Player player) {
        getUp(player);
        ULCERS.remove(player.getUUID());
        HudTimer.hide(player, ULCER_TIMER);
        WeaponCoat.disarm(player, COAT);
        showCoat(player, 0);
    }

    /** What they have tainted stays for its time, and works again when they are back. */
    @Override public void leaves(ServerPlayer player) {
        getUp(player);
        ULCERS.remove(player.getUUID());
        COATED.remove(player.getUUID());
    }

    @Override public void stops() {
        SPOTS.clear();
        BEDS.clear();
        ULCERS.clear();
        COATED.clear();
    }
}
