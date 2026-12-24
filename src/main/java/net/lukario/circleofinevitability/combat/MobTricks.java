package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.bestiary.Bestiary;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.bestiary.BestiaryPowers;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.bestiary.Creature;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * MobTricks: the one thing an ordinary creature can do that others cannot (the creeper bursts, the enderman teleports, the blaze throws
 * fire), taken from it, and used by somebody else. The list of creatures and what their power does for a player is the Eternal Aeon's
 * Bestiary: 14 of them.
 *
 *   AbilityCatalog.Power trick = MobTricks.of(mob);          // null: it has none, or it is a Beyonder
 *   MobTricks.take(mob, 900);                                // it cannot do it for 45 seconds; MobTricks.FOREVER: never again, saved with it
 *   MobTricks.giveBack(mob);     MobTricks.isTaken(mob)
 *   MobTricks.byId("creature/minecraft:creeper")             // the same Power from its saved id
 *   MobTricks.use(player, id, 1f, 1f)                        // the player does it: at so many times its cost, its blows so strong
 *
 * What its owner loses: creeper: it does not swell, and nothing makes it burst. Enderman: no teleport. Blaze, ghast, witch, breeze: they
 * throw nothing. Evoker: no fangs. Spider: no walls. Slime: it hardly gets off the ground. Phantom: it sinks. Wither skeleton: its blows do
 * not wither. Elder guardian: no beam. Warden: no boom. Bat: only its sense is gone, nothing that shows.
 * The Power cannot be cast through Casts.recast: it is no ability of a Pathway. Use use(...).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MobTricks {

    public static final int FOREVER = -1;
    public static final String PREFIX = "creature/";

    private static final String TAKEN = "circle_of_inevitability_trick_taken";
    private static final double SINKS = 0.12, JUMPS = 0.35;
    /** They throw nothing any more. */
    private static final Set<EntityType<?>> THROWERS = Set.of(EntityTypes.BLAZE, EntityTypes.GHAST, EntityTypes.WITCH, EntityTypes.BREEZE);

    private static final Map<String, AbilityCatalog.Power> POWERS = new HashMap<>();
    /** Players who have used one: the lasting ones (wall crawl, elastic body, withering touch) are worked for them here. */
    private static final Map<UUID, Boolean> USERS = PlayerMap.untilLogout();
    /** Victim and tick of the last blow by a wither skeleton that lost its touch. */
    private static final Map<UUID, Long> SPARED = new HashMap<>();

    private MobTricks() {}

    // =========================
    // Asking
    // =========================

    /** Its trick, whether or not it still has it. Null for a Beyonder mob, a player and whatever has none. */
    public static AbilityCatalog.@Nullable Power of(LivingEntity mob) {
        if (net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders.isBeyonder(mob)) return null;
        return byId(PREFIX + BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()));
    }

    /** Null when no such creature is in the Bestiary. */
    public static AbilityCatalog.@Nullable Power byId(String id) {
        if (!id.startsWith(PREFIX)) return null;
        AbilityCatalog.Power known = POWERS.get(id);
        if (known != null) return known;
        Creature creature = Bestiary.byKey(id.substring(PREFIX.length()));
        if (creature == null || creature.type() == null) return null;
        String icon = "minecraft:textures/item/" + BuiltInRegistries.ENTITY_TYPE.getKey(creature.type()).getPath() + "_spawn_egg.png";
        String name = creature.power().name();
        AbilityWheel.Entry entry = AbilityWheel.guest(id, icon, name, creature.status(), creature.power().cost(), creature.power().description(), "",
                (player, sl) -> creature.power().cast().cast(player, sl, creature.status()) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED);
        Casts.Cast cast = new Casts.Cast(new UUID(0, 0), "", "none", 0, false, null, entry, null, "", Vec3.ZERO, 0);
        AbilityCatalog.Power power = new AbilityCatalog.Power(id, creature.name() + ": " + name, icon, creature.status(), cast);
        POWERS.put(id, power);
        return power;
    }

    public static boolean isTaken(Entity mob) {
        long until = mob.getPersistentData().getLongOr(TAKEN, 0L);
        return until == FOREVER || until > mob.level().getGameTime();
    }

    /** Its trick, if it has one and still has it. */
    public static AbilityCatalog.@Nullable Power left(LivingEntity mob) {
        return isTaken(mob) ? null : of(mob);
    }

    // =========================
    // Taking it
    // =========================

    /** False when it has none. A longer time stays. */
    public static boolean take(LivingEntity mob, int ticks) {
        if (mob.level().isClientSide() || of(mob) == null) return false;
        if (mob.getPersistentData().getLongOr(TAKEN, 0L) == FOREVER) return true;
        long until = ticks == FOREVER ? FOREVER : mob.level().getGameTime() + ticks;
        mob.getPersistentData().putLong(TAKEN, until);
        if (mob instanceof Creeper creeper) {
            defuse(creeper);
            if (ticks != FOREVER && creeper.level() instanceof ServerLevel sl) Later.run(sl, ticks, () -> { if (creeper.isAlive() && !isTaken(creeper)) giveBack(creeper); });
        }
        return true;
    }

    public static void giveBack(LivingEntity mob) {
        mob.getPersistentData().remove(TAKEN);
        if (mob instanceof Creeper creeper && creeper.goalSelector.getAvailableGoals().stream().noneMatch(goal -> goal.getGoal() instanceof SwellGoal))
            creeper.goalSelector.addGoal(2, new SwellGoal(creeper));
    }

    private static void defuse(Creeper creeper) {
        creeper.goalSelector.removeAllGoals(goal -> goal instanceof SwellGoal);
        creeper.setSwellDir(-1);
    }

    // =========================
    // Using it
    // =========================

    /** This player does what the creature did, at 'cost' times its spirituality, its blows at 'strength'. True if it went off. */
    public static boolean use(ServerPlayer player, String id, float cost, float strength) {
        Creature creature = Bestiary.byKey(id.substring(PREFIX.length()));
        if (creature == null || !(player.level() instanceof ServerLevel sl)) return false;
        float price = creature.power().cost() * cost;
        if (SoulCore.getSpirituality(player) < Spells.costFor(player, price)) {
            Spells.paySpirituality(player, price);                       // takes nothing, only says so
            return false;
        }
        if (!Echo.weaker(player, strength, () -> creature.power().cast().cast(player, sl, creature.status()))) return false;
        Spells.paySpirituality(player, price);
        USERS.put(player.getUUID(), true);
        return true;
    }

    // =========================
    // Events: what its owner cannot do
    // =========================

    @SubscribeEvent
    public static void onTrickTick(LivingEvent.LivingTickEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.level().isClientSide()) return;
        if (mob instanceof Spider spider) {
            if (isTaken(spider)) spider.setClimbing(false);
        } else if (mob.is(EntityTypes.PHANTOM) && isTaken(mob)) mob.setDeltaMovement(mob.getDeltaMovement().add(0, -SINKS, 0));
    }

    @SubscribeEvent
    public static void onTrickJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.is(EntityTypes.SLIME) && isTaken(mob)) mob.setDeltaMovement(mob.getDeltaMovement().multiply(1, JUMPS, 1));
    }

    @SubscribeEvent
    public static boolean onTrickTeleport(EntityTeleportEvent.EnderEntity event) {
        return event.getEntityLiving().is(EntityTypes.ENDERMAN) && isTaken(event.getEntityLiving());
    }

    /** What they would throw never leaves their hand. A creeper that is loaded again has its fuse back: out with it. */
    @SubscribeEvent
    public static boolean onTrickJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return false;
        Entity entity = event.getEntity();
        if (entity instanceof Creeper creeper && isTaken(creeper)) defuse(creeper);
        if (event.loadedFromDisk()) return false;
        if (entity instanceof EvokerFangs fangs) return fangs.getOwner() != null && isTaken(fangs.getOwner());
        return entity instanceof Projectile shot && shot.getOwner() != null && THROWERS.contains(shot.getOwner().getType()) && isTaken(shot.getOwner());
    }

    @SubscribeEvent
    public static boolean onTrickBlast(ExplosionEvent.Start event) {
        return !event.getLevel().isClientSide() && event.getExplosion().getDirectSourceEntity() instanceof Creeper creeper && isTaken(creeper);
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onTrickAttack(LivingAttackEvent event) {
        DamageSource source = event.getSource();
        Entity by = source.getEntity();
        if (by == null || by instanceof ServerPlayer || by.level().isClientSide() || !isTaken(by)) return false;
        if (by.is(EntityTypes.WARDEN)) return source.is(DamageTypes.SONIC_BOOM);
        if (by.is(EntityTypes.ELDER_GUARDIAN)) return !source.is(DamageTypes.THORNS);
        if (by.is(EntityTypes.WITHER_SKELETON)) SPARED.put(event.getEntity().getUUID(), by.level().getGameTime());
        return false;
    }

    @SubscribeEvent
    public static void onTrickEffect(MobEffectEvent.Applicable event) {
        if (SPARED.isEmpty() || !event.getEffectInstance().is(MobEffects.WITHER)) return;
        if (SPARED.getOrDefault(event.getEntity().getUUID(), -1L) == event.getEntity().level().getGameTime()) event.setResult(Result.DENY);
    }

    // =========================
    // Events: what lasts on whoever used it
    // =========================

    private static boolean uses(Entity player) {
        return !USERS.isEmpty() && USERS.containsKey(player.getUUID());
    }

    @SubscribeEvent
    public static void onTrickPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && uses(player)) BestiaryPowers.tick(player);
    }

    @SubscribeEvent
    public static void onTrickHit(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof ServerPlayer player && uses(player) && Spells.isMelee(source, event.getEntity())) BestiaryPowers.hit(player, event.getEntity());
    }

    @SubscribeEvent
    public static boolean onTrickFall(LivingFallEvent event) {
        return event.getEntity() instanceof ServerPlayer player && uses(player) && BestiaryPowers.fall(player, event.getDistance());
    }

    @SubscribeEvent
    public static void onTrickServerTick(TickEvent.ServerTickEvent.Post event) {
        if (SPARED.isEmpty()) return;
        long now = event.server().overworld().getGameTime();
        SPARED.values().removeIf(at -> at < now);
    }
}
