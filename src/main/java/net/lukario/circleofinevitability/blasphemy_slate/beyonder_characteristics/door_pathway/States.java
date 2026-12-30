package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.ReplicationFx.Page;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.ReplicationFx.State;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobForm;
import net.lukario.circleofinevitability.combat.AirSwings;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Glide;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Traits;
import net.lukario.circleofinevitability.status.Traits.Trait;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Copy a State: what something is, written on a brown page. Each state is one line: what it is copied from, its good side and its bad side
 * (status/Traits), and the words for the list. Reading it makes you that for 60 seconds.
 */
final class States {

    /** 'bad' null: there is nothing bad about it, so it is nothing to put on an enemy. */
    record One(State state, Predicate<LivingEntity> from, String text, Traits.Trait good, Traits.@Nullable Trait bad) {}

    static final int TAKES = 60, LASTS = 1200, COST = 9000;
    static final double REACH = 8, FEELS = 24;
    static final float SHOUT = 30, DIVE = 12;
    private static final String SOURCE = "door_state/";
    /** What each one is now, the oldest first. */
    private static final Map<UUID, Map<State, Long>> NOW = new HashMap<>();
    private static final Set<UUID> SHOUTED = new HashSet<>(), SHUT = new HashSet<>();
    private static final Map<UUID, Vec3> STOOD = new HashMap<>();

    static final List<One> ALL = List.of(
            new One(State.BLAZE, is(EntityTypes.BLAZE), "You do not burn, and your blows set things alight. Water hurts you.",
                    good("blaze", "You do not burn, and your blows set things alight.").tick((one, strength) -> one.clearFire()).attacked((one, event, strength) -> event.getSource().is(DamageTypeTags.IS_FIRE))
                            .strikes((one, event, strength) -> event.getEntity().igniteForSeconds(5)),
                    bad("blaze", "Water hurts you.").second((one, strength) -> water(one, 2))),
            new One(State.ENDERMAN, is(EntityTypes.ENDERMAN), "You are not there when a shot arrives. Rain hurts you.",
                    good("enderman", "You are not there when a shot arrives.").attacked(States::steps), bad("enderman", "Rain and water hurt you.").second((one, strength) -> water(one, 2))),
            new One(State.IRON_GOLEM, is(EntityTypes.IRON_GOLEM), "You take half the damage, nothing pushes you, and your fist throws things 6 blocks up. You are slow.",
                    good("golem", "Half the damage, nothing pushes you, and your fist throws.").hurt((one, event, strength) -> event.setAmount(event.getAmount() * .5f)).knocked((one, event, strength) -> event.setStrength(0)).strikes(States::throwsUp),
                    bad("golem", "You are slow.").attribute(Attributes.MOVEMENT_SPEED, -.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)),
            new One(State.SHULKER, is(EntityTypes.SHULKER), "You take 80% less damage while you do not move.",
                    good("shulker", "80% less damage while you do not move.").hurt((one, event, strength) -> { if (SHUT.contains(one.getUUID())) event.setAmount(event.getAmount() * .2f); }).tick(States::shell), null),
            new One(State.WARDEN, is(EntityTypes.WARDEN), "You see nothing, but you feel everything that moves within 24 blocks, and you can shout once for 30 damage: strike at the air.",
                    good("warden", "You feel everything that moves within 24 blocks.").tick(States::feels), bad("warden", "You see nothing.").second(States::blind)),
            new One(State.SPIDER, one -> one instanceof Spider, "You climb every wall, and no web holds you.", good("spider", "You climb every wall.").tick(States::climbs), null),
            new One(State.PHANTOM, is(EntityTypes.PHANTOM), "You glide while you hold the jump key, and whatever you dive into takes 12 damage.", good("phantom", "You glide, and you dive.").tick(States::glides), null),
            new One(State.GUARDIAN, one -> one instanceof Guardian, "You breathe water and swim three times as fast, and whoever strikes you takes 4 damage.",
                    good("guardian", "You breathe water, and you have thorns.").attribute(ForgeMod.SWIM_SPEED.getHolder().orElseThrow(), 2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                            .tick((one, strength) -> one.setAirSupply(one.getMaxAirSupply())).hurt(States::thorns), null),
            new One(State.MYTHICAL, States::inForm, "One arm of theirs: your blows do 60% more, and enemies within 8 blocks go mad and attack whoever is nearest, sometimes you.",
                    good("mythical", "Your blows do 60% more, and enemies near you go mad.").strikes((one, event, strength) -> event.setAmount(event.getAmount() * 1.6f)).second((one, strength) -> mad(one, false)),
                    bad("mythical", "What goes mad near you attacks you too.").second((one, strength) -> mad(one, true))));

    static { AirSwings.on(States::shouts); }

    private States() {}

    static void init() {}

    private static Predicate<LivingEntity> is(EntityType<?> type) { return one -> one.getType() == type; }
    private static Traits.Trait good(String id, String text) { return Traits.trait("door_state_" + id, text).good(); }
    private static Traits.Trait bad(String id, String text) { return Traits.trait("door_state_" + id + "_bad", text); }

    static @Nullable One named(String id) {
        for (One one : ALL) if (one.state.id.equals(id)) return one;
        return null;
    }

    static Book.@Nullable What what(String id) {
        One one = named(id);
        return one == null ? null : new Book.What(Book.STATE + id, "State: " + one.state.title, DoorPathway.icon("state_" + id), 4, COST, null);
    }

    static @Nullable One of(LivingEntity who) {
        for (One one : ALL.reversed()) if (one.from.test(who)) return one;
        return null;
    }

    private static boolean inForm(LivingEntity one) { return one instanceof Player player ? Form.current(player) != null : MobForm.current(one) != null || GiantForm.isGiant(one); }

    // ---------- copying it ----------

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        double reach = DoorPathway.grownReach(player, 4, REACH);
        LivingEntity from = eye.first(player, reach, .4, one -> of(one) != null);
        if (from == null) return DoorPathway.refuse(player, "There is nothing here whose state is worth copying.");
        if (!Book.hasRoom(player, Page.BROWN)) return DoorPathway.refuse(player, "You have no brown page left.");
        One one = of(from);
        ServerLevel sl = eye.level();
        ReplicationFx.copiesState(Eyes.all(sl), from, TAKES);
        Later.repeat(sl, 5, TAKES, tick -> {
            boolean near = player.isAlive() && from.isAlive() && from.level() == player.level() && player.distanceTo(from) <= reach + 3;
            if (near && tick < TAKES - 5) return true;
            if (!near || !Book.add(player, Book.what(Book.STATE + one.state.id), 4)) {
                if (player.isAlive()) Spells.tell(player, Component.literal("It is too far away. The cast of it falls apart."));
                ReplicationFx.recordFails(Eyes.all(sl), player);
                return false;
            }
            ReplicationFx.recorded(Eyes.all(sl), player, from.getBoundingBox().getCenter(), Page.BROWN);
            DoorLocks.open(player, from, Authority.REPLICATION);
            player.sendOverlayMessage(Component.literal("What a " + one.state.title + " is stands in your book."));
            return false;
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- being it ----------

    /** A page is read: for yourself, for the friend before you (3), or against an enemy (1). */
    static boolean reads(ServerPlayer player, String id) {
        One one = named(id);
        if (one == null) return false;
        int sequence = DoorPathway.sequenceOf(player);
        Eye eye = Eye.of(player);
        LivingEntity friend = sequence <= 3 ? eye.first(player, 4, .3, other -> Spells.isFriend(player, other)) : null;
        LivingEntity enemy = sequence <= 1 && friend == null && one.bad != null ? eye.enemy(player, 16) : null;
        int ticks = DoorPathway.grownTime(player, 4, LASTS);
        if (enemy != null) {
            Traits.give(enemy, one.bad, SOURCE + id, DoorLocks.great(enemy) ? ticks / 2 : ticks, 1);
            shows(enemy, one.state, ticks);
            DoorLocks.open(player, enemy, Authority.REPLICATION);
        } else gives(friend != null ? friend : player, one, ticks, sequence == 0 ? 3 : sequence <= 2 ? 2 : 1, sequence > 0);
        return true;
    }

    static void gives(LivingEntity who, One one, int ticks, int most, boolean both) {
        Map<State, Long> now = NOW.computeIfAbsent(who.getUUID(), id -> new LinkedHashMap<>());
        now.values().removeIf(until -> until <= who.level().getGameTime());
        now.remove(one.state);
        while (now.size() >= most) ends(who, now.keySet().iterator().next());
        NOW.computeIfAbsent(who.getUUID(), id -> new LinkedHashMap<>()).put(one.state, who.level().getGameTime() + ticks);
        Traits.give(who, one.good, SOURCE + one.state.id, ticks, 1);
        if (both && one.bad != null) Traits.give(who, one.bad, SOURCE + one.state.id, ticks, 1);
        SHOUTED.remove(who.getUUID());
        shows(who, one.state, ticks);
        Spells.tell(who, Component.literal(one.text));
    }

    private static void shows(LivingEntity who, State state, int ticks) { ReplicationFx.state(Eyes.all((ServerLevel) who.level()), who, state, ticks, tag(who, state)); }

    private static String tag(LivingEntity who, State state) { return "door_state_" + state.id + "_" + who.getId(); }

    static boolean is(LivingEntity who, State state) { return NOW.getOrDefault(who.getUUID(), Map.of()).getOrDefault(state, 0L) > who.level().getGameTime(); }

    static void ends(LivingEntity who, State state) {
        Map<State, Long> now = NOW.get(who.getUUID());
        if (now != null) now.remove(state);
        Traits.takeAll(who, SOURCE + state.id);
        if (who.level() instanceof ServerLevel sl) ReplicationFx.stateEnds(Eyes.all(sl), who, tag(who, state));
    }

    /** Once a second. */
    static void second(ServerPlayer player) {
        Map<State, Long> now = NOW.isEmpty() ? null : NOW.get(player.getUUID());
        if (now == null) return;
        for (State state : List.copyOf(now.keySet())) if (now.get(state) <= player.level().getGameTime()) ends(player, state);
        if (now.isEmpty()) forget(player.getUUID());
    }

    static void forget(UUID who) {
        NOW.remove(who);
        SHOUTED.remove(who);
        SHUT.remove(who);
        STOOD.remove(who);
    }

    static void stops() {
        NOW.clear();
        SHOUTED.clear();
        SHUT.clear();
        STOOD.clear();
    }

    // ---------- what they do ----------

    private static void water(LivingEntity one, float damage) {
        if (one.isInWaterOrRain() && one.level() instanceof ServerLevel sl) one.hurtServer(sl, one.damageSources().drown(), damage);
    }

    private static boolean steps(LivingEntity one, LivingAttackEvent event, float strength) {
        if (!(event.getSource().getDirectEntity() instanceof Projectile shot) || !(one.level() instanceof ServerLevel sl)) return false;
        Vec3 from = one.position(), side = SafeSpots.randomStandSpot(sl, from, 2, 5, sl.getRandom());
        if (side != null && Teleport.of(one).fallGuard(20).go(sl, side)) SpaceFx.blink(Eyes.all(sl), from, side);
        else if (shot.getDeltaMovement().lengthSqr() < .01) return false;
        return true;
    }

    private static void throwsUp(LivingEntity one, LivingHurtEvent event, float strength) {
        LivingEntity who = event.getEntity();
        if (!Spells.isMelee(event.getSource(), who) || Spells.cannotBeMoved(who) || !(who.level() instanceof ServerLevel sl)) return;
        Later.run(sl, 1, () -> {
            who.setDeltaMovement(who.getDeltaMovement().x, 1.1, who.getDeltaMovement().z);
            who.hurtMarked = true;
        });
    }

    private static void shell(LivingEntity one, float strength) {
        Vec3 before = STOOD.put(one.getUUID(), one.position());
        boolean stands = before != null && before.distanceToSqr(one.position()) < 1.0E-4;
        if (stands == SHUT.contains(one.getUUID())) return;
        if (stands) SHUT.add(one.getUUID());
        else SHUT.remove(one.getUUID());
        int left = (int) (NOW.getOrDefault(one.getUUID(), Map.of()).getOrDefault(State.SHULKER, 0L) - one.level().getGameTime());
        if (left > 0) ReplicationFx.shulkerShell(Eyes.all((ServerLevel) one.level()), one, stands, left, tag(one, State.SHULKER));
    }

    private static void feels(LivingEntity one, float strength) {
        if (one.tickCount % 5 != 0 || !(one instanceof ServerPlayer player)) return;
        for (LivingEntity other : Spells.livingAround(player, player.level(), player.position(), FEELS))
            if (other.getDeltaMovement().multiply(1, 0, 1).lengthSqr() > 1.0E-4 || other.walkAnimation.speed() > .05f) EntitySight.show(player, other, 15);
    }

    private static void blind(LivingEntity one, float strength) {
        if (one instanceof ServerPlayer player) SightLimit.set(player, "door_state_warden", 3, 0x05070C, 30);
        else Blind.apply(one, 30);
    }

    /** Whoever is a Warden shouts by striking at the air, once. */
    private static void shouts(ServerPlayer player) {
        if (!is(player, State.WARDEN) || !SHOUTED.add(player.getUUID())) return;
        Deeds.of(EntityTypes.WARDEN).does().does(player, player.level(), player.getEyePosition(), player.getLookAngle(), null, SHOUT / 30);
    }

    private static void climbs(LivingEntity one, float strength) {
        one.addEffect(new MobEffectInstance(MobEffects.WEAVING, 10, 0, true, false, false));
        boolean wall = one instanceof ServerPlayer player ? player.getLastClientInput().forward() && !player.level().noCollision(player, player.getBoundingBox().move(Spells.flatLook(player).scale(.15))) : one.horizontalCollision;
        if (!wall || one.onClimbable() || one.isPassenger()) return;
        Vec3 into = Spells.flatLook(one);
        one.setDeltaMovement(into.x * .1, one.isShiftKeyDown() ? 0 : .22, into.z * .1);
        one.fallDistance = 0;
        one.hurtMarked = true;
    }

    private static void glides(LivingEntity one, float strength) {
        if (!(one instanceof ServerPlayer player)) return;
        if (Glide.isGliding(player)) {
            if (!player.getLastClientInput().jump() || player.onGround()) Glide.end(player);
        } else if (player.getLastClientInput().jump() && !player.onGround() && player.fallDistance > .4 && !player.isInWater() && !player.getAbilities().flying && !player.isPassenger())
            Glide.start(player, 60, .95, .05, 1.8, (glider, passed) -> { for (LivingEntity struck : passed) DoorPathway.strike(glider, struck, DIVE, false); });
    }

    private static void thorns(LivingEntity one, LivingHurtEvent event, float strength) {
        if (event.getSource().getDirectEntity() instanceof LivingEntity by && by != one && by.level() instanceof ServerLevel sl) by.hurtServer(sl, one.damageSources().thorns(one), 4);
    }

    private static void mad(LivingEntity one, boolean you) {
        if (!(one.level() instanceof ServerLevel sl)) return;
        List<LivingEntity> near = Spells.enemiesAround(one, sl, one.position(), 8);
        if (!you) Taunt.brawl(near, 40, sl.getRandom());
        else for (LivingEntity mob : near) if (sl.getRandom().nextInt(5) == 0) Taunt.apply(mob, one, 40);
    }
}
