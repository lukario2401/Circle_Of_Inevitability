package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.ObjIntConsumer;

/**
 * Sand Husks (part 7, unsealed, from Noon): an enemy that dies sick with the holder's disease gets up as a husk of ash
 * that fights for the holder and infects what it hits. HUSKS_MOST at most, each for HUSK_SECONDS (dormant: half as many,
 * for half as long; those already up stay up).
 *
 *   SandHusks.isHusk(entity)            // anyone's
 *   SandHusks.of(player)  count(player)  ownerOf(husk)
 *   SandHusks.raise(player, dead)       // gets it up now, without asking for Noon or the disease. False: it can't
 *   SandHusks.crumble(husk)             // falls to ash, as when its time is up
 *   SandHusks.Hooks.standing            // for the look (part 9): told once a second for each husk, with the ticks it has left
 *
 * Who never becomes one: a player, a boss, an animal or villager that only caught it, a summon or projection, a slime
 * (it splits), a creeper (its husk would blow up the land), a husk, and whatever a husk killed or infected (BITTEN), so
 * husks never breed husks.
 *
 * It takes its turn last among those who use the dead: it waits HUSK_RISES_AFTER ticks and then needs the body to be on
 * combat/Fallen's list still. A Death servant, Grave Call, a Legion that raised it, or The Years Fall that left dust, took
 * it off by then; and a soul that went into The Hanged Man or The Death Lantern is claimed (Fallen.isClaimed). The other way
 * round, a husk leaves no body (Fallen.addBodiless): no soul, no servant, no kill to remember.
 *
 * Underneath it is a Marionette summon: the holder's friend everywhere (so no part of the hourglass counts it a foe), and
 * gone without a trace when its time is up. No Strain takes it (Cases.addSafe). It ends with the unsealed half
 * (LastHourglass.onEnd), and one found in a saved chunk never enters the world again (onHuskLoads). Nothing is kept in
 * static fields but the one that is being bitten right now.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SandHusks implements UniquenessBoon {

    public static final SandHusks BOON = new SandHusks();

    /** What another part may listen to. */
    public static final class Hooks {
        private Hooks() {}

        /** Once a second for each husk that stands (server): the husk and its ticks left. For a look that is reminded, as Projection's. */
        public static ObjIntConsumer<Mob> standing = (husk, ticksLeft) -> {};
    }

    /** On a husk: {Owner}. */
    private static final String TAG = "circle_of_inevitability_sand_husk", OWNER = "Owner";
    /** On a creature that a husk infected (and nobody else since). */
    private static final String BITTEN = "circle_of_inevitability_sand_husk_bitten";
    /** They leave no husk: slimes split when they die, and a creeper of ash would blow up the land, and an evoker's vexes serve nobody. */
    private static final Set<EntityType<?>> NEVER = Set.of(EntityTypes.SLIME, EntityTypes.MAGMA_CUBE, EntityTypes.CREEPER, EntityTypes.EVOKER);
    /** Ticks between checks that it may still stand. */
    private static final int CHECK_EVERY = 10;
    /** How far from where it died its body may lie on Fallen's list (it may have been thrown). */
    private static final double BODY_REACH = 8;

    /** The one a husk is infecting right now (within one call). */
    private static @Nullable LivingEntity biting;

    private SandHusks() {}

    /** Once, from HourglassWiring. */
    static void connect() {
        LivingSand.onSickDeath(SandHusks::sickDeath);
        LivingSand.onInfected(SandHusks::infected);
        LastHourglass.onEnd((player, why) -> crumbleAll(player));
        Fallen.addBodiless(SandHusks::isHusk);
        Cases.addSafe(SandHusks::isHusk);
    }

    @Override
    public int minLevel() { return LastHourglass.UNSEALED; }

    @Override
    public Component describe() {
        return Component.literal("Sand Husks, from Noon: an enemy that dies sick gets up as a husk of ash that fights for you and infects, "
                + HourglassTuning.HUSKS_MOST + " at most, for " + HourglassTuning.HUSK_SECONDS + " s.");
    }

    // =========================
    // Asking
    // =========================

    public static boolean isHusk(@Nullable Entity e) {
        return e != null && e.getPersistentData().contains(TAG);
    }

    private static @Nullable UUID ownerId(@Nullable Entity husk) {
        return isHusk(husk) ? husk.getPersistentData().getCompoundOrEmpty(TAG).read(OWNER, UUIDUtil.CODEC).orElse(null) : null;
    }

    /** Whom it fights for, or null: no husk, or they are not on the server. */
    public static @Nullable ServerPlayer ownerOf(@Nullable Entity husk) {
        UUID id = ownerId(husk);
        return id == null || !(husk.level() instanceof ServerLevel sl) ? null : sl.getServer().getPlayerList().getPlayer(id);
    }

    /** Those that stand for this player in their world. */
    public static List<Mob> of(@Nullable ServerPlayer player) {
        if (player == null) return List.of();
        List<Mob> husks = new ArrayList<>(Marionette.of(player));
        husks.removeIf(mob -> !player.getUUID().equals(ownerId(mob)));
        return husks;
    }

    /** How many follow this player now. */
    public static int count(@Nullable ServerPlayer player) {
        return of(player).size();
    }

    /** How many may stand for them at their power: all of them, or half (rounded up) dormant. */
    static int most(ServerPlayer player) {
        return (int) Math.ceil(HourglassTuning.HUSKS_MOST * LastHourglass.power(player));
    }

    // =========================
    // Getting up
    // =========================

    /** LivingSand.onSickDeath: from Noon it gets up again in a moment, if it is one that can. */
    static void sickDeath(ServerPlayer player, LivingEntity victim, @Nullable DamageSource source) {
        if (!(victim.level() instanceof ServerLevel sl) || !HourglassPlague.isNoon(player) || !canBecome(victim)) return;
        if (!wasFoe(player, victim) || victim.getPersistentData().contains(BITTEN) || source != null && isHusk(source.getEntity())) return;
        if (!HourglassPlague.takes(player, victim)) return;
        Later.run(sl, Math.max(1, HourglassTuning.HUSK_RISES_AFTER), () -> raise(player, victim));
    }

    /** What it was, whoever killed it: a mob that is no boss, no summon and none of NEVER. */
    static boolean canBecome(LivingEntity dead) {
        return dead instanceof Mob && !HourglassFoes.isBoss(dead) && !NEVER.contains(dead.getType()) && !Fallen.leavesNoBody(dead)
                && !Marionette.isSummoned(dead) && !Marionette.diedSummoned(dead) && !Projection.is(dead) && !SandSelves.isSelf(dead);
    }

    /** HourglassFoes.isFoe for one that is dead by now. */
    private static boolean wasFoe(ServerPlayer player, LivingEntity dead) {
        return Spells.isFoe(player, dead) && !Spells.isFriend(player, dead) && !MobFriends.isFriendMob(dead);
    }

    /** 'fallen' gets up as a husk of theirs. False if it can't (sealed, too many, a boss, a player, or something else took the body). */
    public static boolean raise(ServerPlayer player, LivingEntity fallen) {
        if (!(fallen.level() instanceof ServerLevel sl) || !Spells.casterStillHere(player, sl) || !LastHourglass.unsealed(player)) return false;
        if (!canBecome(fallen) || Fallen.isClaimed(fallen) || count(player) >= most(player)) return false;
        for (Fallen.Body body : Fallen.near(sl, fallen.position(), BODY_REACH, Fallen.KEEP_TICKS)) {
            if (!body.id().equals(fallen.getUUID())) continue;
            Mob husk = Fallen.rise(body, player, sl, HourglassPlague.ticks(player, HourglassTuning.HUSK_SECONDS));
            if (husk == null) return false;
            becomes(player, sl, husk, body.maxHealth());
            return true;
        }
        return false;
    }

    private static void becomes(ServerPlayer player, ServerLevel sl, Mob husk, float hadHealth) {
        CompoundTag tag = new CompoundTag();
        tag.store(OWNER, UUIDUtil.CODEC, player.getUUID());
        husk.getPersistentData().put(TAG, tag);
        husk.setCanPickUpLoot(false);
        AttributeInstance most = husk.getAttribute(Attributes.MAX_HEALTH);
        if (most != null) most.setBaseValue(Math.max(HourglassTuning.HUSK_HEALTH_LEAST, hadHealth * HourglassTuning.HUSK_HEALTH));
        husk.setHealth(husk.getMaxHealth());
        ash(sl, husk, 30);
        HourglassFx.huskRises(player, husk);
        Hooks.standing.accept(husk, Marionette.ticksLeft(husk));
    }

    /** The plain look: ash falling off it. The rest is HourglassFx's. */
    private static void ash(ServerLevel sl, Mob husk, int flakes) {
        sl.sendParticles(ParticleTypes.WHITE_ASH, husk.getX(), husk.getY(.6), husk.getZ(), flakes,
                husk.getBbWidth() * .4, husk.getBbHeight() * .3, husk.getBbWidth() * .4, .02);
    }

    // =========================
    // Falling to ash
    // =========================

    /** It falls to ash and is gone: no body, no drops. */
    public static void crumble(Mob husk) {
        if (husk.isRemoved()) return;
        if (husk.level() instanceof ServerLevel sl) ash(sl, husk, 40);
        HourglassFx.huskCrumbles(husk);
        Marionette.forget(husk);
        husk.discard();
    }

    /** Every husk of theirs falls. Those left behind in another world lose their master and vanish by themselves (Marionette). */
    static void crumbleAll(ServerPlayer player) {
        for (Mob husk : of(player)) crumble(husk);
    }

    // =========================
    // Infecting
    // =========================

    /** A husk of the player's struck this enemy: it may fall ill, and one that fell ill this way leaves no husk. True if it did. */
    static boolean infects(ServerPlayer player, LivingEntity victim) {
        if (!HourglassFoes.isFoe(player, victim)) return false;
        if (player.getRandom().nextFloat() >= HourglassTuning.HUSK_INFECTS * LastHourglass.power(player)) return false;
        LivingEntity before = biting;
        biting = victim;
        try {
            if (!HourglassPlague.infect(player, victim)) return false;
        } finally {
            biting = before;
        }
        victim.getPersistentData().putBoolean(BITTEN, true);
        return true;
    }

    /** LivingSand.onInfected: it caught it from someone else this time, so it may leave a husk again. */
    static void infected(ServerPlayer player, LivingEntity victim) {
        if (victim != biting) victim.getPersistentData().remove(BITTEN);
    }

    // =========================
    // Events
    // =========================

    /** Each tick: its time, no fire; twice a second: whether the one it serves still holds the open glass. */
    @SubscribeEvent
    public static void onHuskTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob husk) || !(husk.level() instanceof ServerLevel sl) || !isHusk(husk) || !husk.isAlive()) return;
        int left = Marionette.ticksLeft(husk);                          // Marionette counts it down, and takes it at 0
        if (left <= 2 || !Marionette.isSummoned(husk)) {
            crumble(husk);
            return;
        }
        if (husk.isOnFire()) husk.clearFire();                          // ash does not burn (nor in the sun)
        if (husk.tickCount % CHECK_EVERY != 0) return;
        ServerPlayer owner = ownerOf(husk);
        if (owner == null || !Spells.casterStillHere(owner, sl) || !LastHourglass.unsealed(owner)
                || husk instanceof Zombie && !husk.is(EntityTypes.DROWNED) && husk.isUnderWater()) {
            crumble(husk);                                              // (a zombie left under water would turn into a wild drowned)
            return;
        }
        ash(sl, husk, 2);
        if (husk.tickCount % 20 == 0) Hooks.standing.accept(husk, left);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHuskStrikes(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0f || !isHusk(event.getSource().getEntity())) return;
        ServerPlayer owner = ownerOf(event.getSource().getEntity());
        if (owner == null || !HourglassFoes.isFoe(owner, victim)) return;
        Hours.engage(owner, victim);                                    // their servant's blow counts as theirs
        infects(owner, victim);
    }

    /** Killed, it falls to ash at once instead of lying there. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHuskDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Mob husk && husk.level() instanceof ServerLevel sl && isHusk(husk)) Later.run(sl, 1, () -> crumble(husk));
    }

    @SubscribeEvent(priority = Priority.LOWEST)                       // after whoever adds to them
    public static void onHuskDrops(LivingDropsEvent event) {
        if (isHusk(event.getEntity())) event.getDrops().clear();
    }

    @SubscribeEvent
    public static void onHuskExperience(LivingExperienceDropEvent event) {
        if (isHusk(event.getEntity())) event.setDroppedExperience(0);
    }

    /** Out of a saved chunk: it never comes back into the world. */
    @SubscribeEvent
    public static boolean onHuskLoads(EntityJoinLevelEvent event) {
        return event.loadedFromDisk() && isHusk(event.getEntity());
    }
}
