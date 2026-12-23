package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Soaked;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The ways a Strain can travel besides contact, which every case has anyway (Cases). They work during the whole case, in
 * Incubation and in the undead too. What travels by itself leaves the harmless alone if the owner's Strain spares them.
 */
final class Carriers {

    /** Air: how near, and for how many seconds in a row. */
    static final double AIR_REACH = 3;
    static final int AIR_SECONDS = 2;
    /** Water: everyone wet this near. */
    static final double WATER_REACH = 16;
    /** Tainted goods: how long they stay tainted (ticks), how near counts as touching, and at most so many blocks at once. */
    static final int GOODS_TICKS = 6000, GOODS_MOST = 200;
    static final double GOODS_TOUCH = 0.6;
    /** Vermin: how many leave one body, how long they live (ticks), and at most so many for one owner. */
    static final int VERMIN = 2, VERMIN_TICKS = 600, VERMIN_MOST = 12;

    private static final String GOODS = "coi_second_law_goods", OWNER = "owner", TOUCHED_BY = "by", UNTIL = "until", SICK_VERMIN = "coi_second_law_vermin";

    /** Air: who breathes the same air as this one, and for how many seconds. */
    private static final Map<Case, Map<UUID, Integer>> BREATHING = new HashMap<>();
    /** Chests and the like a sick one touched. */
    private record Touched(UUID owner, UUID by, long until) {}
    private static final Map<GlobalPos, Touched> BLOCKS = new HashMap<>();

    static {
        Trait.carrier("air", "Air", 8, "Anyone who stays within 3 blocks of the sick for 2 seconds catches it.")
                .second(Carriers::breathe)
                .ends(BREATHING::remove);

        Trait.carrier("water", "Water", 8, "Anyone wet within 16 blocks of the sick catches it: rain and rivers are yours.")
                .second(Carriers::wash);

        Trait.carrier("blood", "Blood", 7, "Whoever the victim strikes catches it, and whoever strikes the victim.")
                .struck((c, blow) -> { if (blow.getSource().getEntity() instanceof LivingEntity attacker) Cases.infect(attacker, c.owner(), false); })
                .strikes((c, blow) -> Cases.infect(blow.getEntity(), c.owner(), false));

        Trait.carrier("tainted_goods", "Tainted Goods", 7, "The first to pick up or open something the victim touched catches it.")
                .starts(Carriers::touchThings)
                .second(Carriers::touchThings)
                .died(c -> c.victim.getPersistentData().store(GOODS, UUIDUtil.CODEC, c.owner));                // what it drops: Events.onSickDrops

        Trait.carrier("vermin", "Vermin", 6, "A dead victim releases two sick silverfish that hunt for you.")
                .died(Carriers::release);
    }

    private Carriers() {}

    static void init() {}

    // =========================
    // Air and water
    // =========================

    private static void breathe(Case c) {
        LivingEntity owner = c.owner();
        if (owner == null) return;
        Map<UUID, Integer> before = BREATHING.getOrDefault(c, Map.of()), now = new HashMap<>();
        for (LivingEntity near : Spells.livingAround(owner, c.level(), c.victim.position(), AIR_REACH)) {
            if (near == c.victim || !Cases.canCatch(near, owner)) continue;
            int seconds = before.getOrDefault(near.getUUID(), 0) + 1;
            if (seconds > AIR_SECONDS) Cases.infect(near, owner, false);            // the first look only finds it there
            else now.put(near.getUUID(), seconds);
        }
        BREATHING.put(c, now);
    }

    private static void wash(Case c) {
        LivingEntity owner = c.owner();
        if (owner == null) return;
        for (LivingEntity near : Spells.livingAround(owner, c.level(), c.victim.position(), WATER_REACH)) {
            if (near != c.victim && Soaked.isWet(near)) Cases.infect(near, owner, false);
        }
    }

    // =========================
    // Tainted goods
    // =========================

    /** What lies at its feet and the chests it stands against. */
    private static void touchThings(Case c) {
        ServerLevel sl = c.level();
        AABB reach = c.victim.getBoundingBox().inflate(GOODS_TOUCH);
        for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, reach)) taint(item, c.owner, c.victim.getUUID());
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(reach.getMinPosition()), BlockPos.containing(reach.getMaxPosition()))) {
            if (sl.isLoaded(pos) && sl.getBlockEntity(pos) instanceof Container) taint(sl, pos, c.owner, c.victim.getUUID());
        }
    }

    static void taint(ItemEntity item, UUID owner, UUID by) {
        CompoundTag tag = new CompoundTag();
        tag.store(OWNER, UUIDUtil.CODEC, owner);
        tag.store(TOUCHED_BY, UUIDUtil.CODEC, by);
        tag.putLong(UNTIL, item.level().getGameTime() + GOODS_TICKS);
        item.getPersistentData().put(GOODS, tag);
    }

    private static void taint(ServerLevel sl, BlockPos pos, UUID owner, UUID by) {
        long now = sl.getGameTime();
        GlobalPos at = GlobalPos.of(sl.dimension(), pos.immutable());
        if (BLOCKS.size() >= GOODS_MOST && !BLOCKS.containsKey(at)) {
            BLOCKS.values().removeIf(touched -> touched.until < now);
            if (BLOCKS.size() >= GOODS_MOST) return;
        }
        BLOCKS.put(at, new Touched(owner, by, now + GOODS_TICKS));
    }

    /** Someone takes it: the first one catches the Strain, and then it is clean. */
    static void take(LivingEntity taker, ItemEntity item) {
        CompoundTag tag = item.getPersistentData().getCompoundOrEmpty(GOODS);
        if (tag.isEmpty() || taker.getUUID().equals(tag.read(TOUCHED_BY, UUIDUtil.CODEC).orElse(null))) return;
        item.getPersistentData().remove(GOODS);
        UUID owner = tag.read(OWNER, UUIDUtil.CODEC).orElse(null);
        if (owner != null && tag.getLongOr(UNTIL, 0) > taker.level().getGameTime()) Cases.infect(taker, find(taker, owner), false);
    }

    private static void open(LivingEntity opener, ServerLevel sl, BlockPos pos) {
        GlobalPos at = GlobalPos.of(sl.dimension(), pos);
        Touched touched = BLOCKS.get(at);
        if (touched == null || touched.by.equals(opener.getUUID())) return;
        BLOCKS.remove(at);
        if (touched.until > sl.getGameTime()) Cases.infect(opener, find(opener, touched.owner), false);
    }

    private static @Nullable LivingEntity find(LivingEntity near, UUID owner) {
        if (!(near.level() instanceof ServerLevel sl)) return null;
        LivingEntity player = sl.getServer().getPlayerList().getPlayer(owner);
        if (player != null) return player;
        return sl.getEntity(owner) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    // =========================
    // Vermin
    // =========================

    private static void release(Case c) {
        LivingEntity owner = c.owner();
        if (owner == null || owner.level() != c.level()) return;
        long out = Marionette.of(owner).stream().filter(Carriers::isSickVermin).count();
        for (int i = 0; i < VERMIN && out + i < VERMIN_MOST; i++) {
            Vec3 at = c.victim.position().add(c.victim.getRandom().nextDouble() - 0.5, 0.1, c.victim.getRandom().nextDouble() - 0.5);
            if (!Spells.fits(c.victim, c.level(), at)) at = c.victim.position();
            Mob vermin = Marionette.spawnSummon(EntityTypes.SILVERFISH, owner, c.level(), at, c.victim.getYRot(), VERMIN_TICKS);
            if (vermin != null) vermin.getPersistentData().store(SICK_VERMIN, UUIDUtil.CODEC, c.owner);
        }
    }

    /** One of the silverfish that came out of a body: it serves the Strain's owner and its bite infects. */
    static boolean isSickVermin(LivingEntity entity) {
        return entity instanceof Silverfish && entity.getPersistentData().contains(SICK_VERMIN);
    }

    // =========================
    // Events (the moments a Trait has no word for)
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        private Events() {}

        @SubscribeEvent
        public static void onVerminBite(LivingHurtEvent event) {
            if (event.getEntity().level().isClientSide() || !(event.getSource().getEntity() instanceof Silverfish vermin) || !isSickVermin(vermin)) return;
            UUID owner = vermin.getPersistentData().read(SICK_VERMIN, UUIDUtil.CODEC).orElse(null);
            if (owner != null) Cases.infect(event.getEntity(), find(vermin, owner), true);
        }

        /** What the sick leave behind when they die. */
        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onSickDrops(LivingDropsEvent event) {
            LivingEntity dead = event.getEntity();
            if (dead.level().isClientSide() || !dead.getPersistentData().contains(GOODS)) return;
            UUID owner = dead.getPersistentData().read(GOODS, UUIDUtil.CODEC).orElse(null);
            dead.getPersistentData().remove(GOODS);
            if (owner != null) for (ItemEntity item : event.getDrops()) taint(item, owner, dead.getUUID());
        }

        /** What a sick player throws away. */
        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onSickToss(ItemTossEvent event) {
            if (event.getPlayer().level().isClientSide()) return;
            for (Case c : Cases.of(event.getPlayer())) if (c.has("tainted_goods")) taint(event.getEntity(), c.owner, c.victim.getUUID());
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onGoodsPickedUp(EntityItemPickupEvent event) {
            if (!event.getEntity().level().isClientSide()) take(event.getEntity(), event.getItem());
        }

        /** Mobs have no such event: whoever stands over a tainted thing as it vanishes has taken it. */
        @SubscribeEvent
        public static void onGoodsGone(EntityLeaveLevelEvent event) {
            if (!(event.getEntity() instanceof ItemEntity item) || !(item.level() instanceof ServerLevel sl) || item.getRemovalReason() != Entity.RemovalReason.DISCARDED
                    || !item.getPersistentData().contains(GOODS)) return;
            List<Mob> takers = sl.getEntitiesOfClass(Mob.class, item.getBoundingBox().inflate(1.5), mob -> mob.isAlive() && mob.canPickUpLoot());
            Mob taker = Spells.nearest(takers, item);
            if (taker != null) take(taker, item);
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onGoodsOpened(PlayerInteractEvent.RightClickBlock event) {
            if (!(event.getEntity().level() instanceof ServerLevel sl) || !(sl.getBlockEntity(event.getPos()) instanceof Container)) return;
            open(event.getEntity(), sl, event.getPos());
            for (Case c : List.copyOf(Cases.of(event.getEntity()))) if (c.has("tainted_goods")) taint(sl, event.getPos(), c.owner, c.victim.getUUID());
        }

        @SubscribeEvent
        public static void onGoodsServerStops(ServerStoppingEvent event) {
            BLOCKS.clear();
        }
    }
}
