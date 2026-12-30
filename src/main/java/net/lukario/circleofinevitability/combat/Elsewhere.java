package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Anchors;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Elsewhere: a player's eyes are in another place for a while, in another world too, and their body stays behind. They look round there and
 * cast from there as if they stood there; nobody there sees them and nothing there can touch them. For a veil that shows a far place, a
 * crystal that looks through somebody's window, a dreamer who walks. (The detached camera is for views near the body: it only sees what is
 * loaded around it, and nothing is cast through it unless its ability says so.)
 *
 *   Elsewhere.look(player, otherLevel, there)            // feet; a free spot near it is found
 *           .lasts(600)                                  // 30 seconds (default)
 *           .endsOn(player -> player.getLastClientInput().jump())      // default: the jump key
 *           .onBack(() -> ...)                           // once, however it ends
 *           .go();                                       // false: they cannot go now
 *   Elsewhere.isAway(player)      Elsewhere.ticksLeft(player)      Elsewhere.home(player)       // where the body stands
 *   Elsewhere.back(player);
 *
 * A SOUL THAT WALKS: with .roams(blocks) they are not held at the spot. They fly from there, through walls too, at most so far from where
 * they began, and what stays behind lies down (.lies()) or is what you make of it:
 *
 *   Elsewhere.look(player, level, player.position()).roams(96).lies().wakesWhenStruck().go();        // the first blow on the body ends it
 *   Elsewhere.look(...).body(kit -> kit.onBeat(body -> ...))         // more for the body: anything a FalseBody can
 *            .survives(player -> true)                               // the body fell: true = they live on, with a fifth of their health
 *   Elsewhere.wakeHere(player);                                      // they come to where their eyes are, and the body is gone
 *   Elsewhere.body(player)                                           // what stands or lies for them, or null
 *
 * WHAT STAYS BEHIND is a likeness of them that stands there (combat/FalseBody): creatures that hunted them go for it, and whoever strikes it
 * strikes them. What it has lost they have lost when they are back, and when it falls they are back at once. While away they cannot walk,
 * strike or use things. A death, a logout or a stopped server brings them home (the place is saved with them).
 * Used by the Door Pathway's Dimension Sight and Peephole. The guide: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Elsewhere {

    private static final String HOME = "coi_elsewhere_home", HOLD = "coi_elsewhere";

    private static final class Away {
        ServerPlayer player;
        ServerLevel home;
        Vec3 at, there;
        float yaw, pitch, health;
        long began, until;
        @Nullable LivingEntity body;
        double roams;
        boolean wakesWhenStruck;
        Vec3 last;
        java.util.function.Predicate<ServerPlayer> survives;
        java.util.function.Predicate<ServerPlayer> ends;
        Runnable back;
    }

    private static final Map<UUID, Away> AWAY = new HashMap<>();

    private final ServerPlayer player;
    private final ServerLevel to;
    private final Vec3 there;
    private int ticks = 600;
    private java.util.function.Predicate<ServerPlayer> ends = one -> one.getLastClientInput().jump();
    private Runnable back = () -> {};
    private double roams;
    private boolean lies, wakesWhenStruck;
    private java.util.function.UnaryOperator<FalseBody> body = kit -> kit;
    private java.util.function.Predicate<ServerPlayer> survives = one -> false;

    private Elsewhere(ServerPlayer player, ServerLevel to, Vec3 there) {
        this.player = player;
        this.to = to;
        this.there = there;
    }

    public static Elsewhere look(ServerPlayer player, ServerLevel to, Vec3 there) { return new Elsewhere(player, to, there); }

    public Elsewhere lasts(int ticks) { this.ticks = ticks; return this; }
    public Elsewhere endsOn(java.util.function.Predicate<ServerPlayer> when) { this.ends = when; return this; }
    public Elsewhere onBack(Runnable action) { this.back = action; return this; }

    /** They fly from there, through walls too, at most so many blocks away. */
    public Elsewhere roams(double blocks) { this.roams = blocks; return this; }
    /** The body lies down instead of standing. */
    public Elsewhere lies() { this.lies = true; return this; }
    /** The first blow on the body brings them back. */
    public Elsewhere wakesWhenStruck() { this.wakesWhenStruck = true; return this; }
    /** Anything more the body shall do or be. */
    public Elsewhere body(java.util.function.UnaryOperator<FalseBody> with) { this.body = with; return this; }
    /** Asked when the body has fallen: true, and they live on with a fifth of their health instead of dying of it. */
    public Elsewhere survives(java.util.function.Predicate<ServerPlayer> rule) { this.survives = rule; return this; }

    public boolean go() {
        if (isAway(player) || !player.isAlive() || player.isPassenger() || player.isSleeping() || !(player.level() instanceof ServerLevel home)) return false;
        SafeSpots.load(to, there);
        Vec3 spot = roams > 0 ? there : Teleport.standNear(player, to, there, 4);                 // a soul needs no ground
        if (spot == null) spot = there;
        Away away = new Away();
        away.player = player;
        away.home = home;
        away.at = player.position();
        away.there = spot;
        away.yaw = player.getYRot();
        away.pitch = player.getXRot();
        away.health = Math.max(1, player.getHealth());
        away.began = home.getServer().getTickCount();
        away.until = away.began + ticks;
        away.ends = ends;
        away.back = back;
        away.roams = roams;
        away.wakesWhenStruck = wakesWhenStruck;
        away.last = spot;
        away.survives = survives;
        FalseBody kit = FalseBody.leave(player);
        away.body = body.apply(lies ? kit : kit.stands()).lasts(ticks + 100).health(away.health).draws(24).onDestroyed(killer -> Later.run(home, 1, () -> back(player))).at(home, away.at);
        CompoundTag tag = new CompoundTag();
        tag.putString("world", Anchors.dimensionOf(home));
        tag.putDouble("x", away.at.x);
        tag.putDouble("y", away.at.y);
        tag.putDouble("z", away.at.z);
        player.getPersistentData().put(HOME, tag);
        AWAY.put(player.getUUID(), away);
        move(player, to, spot, away.yaw, away.pitch);
        Concealment.hide(player, ticks + 20);
        Invulnerable.grant(player, ticks + 20);
        if (roams > 0) {
            Root.applyOwned(player, HOLD, ticks + 20, Set.of(RootRestriction.TELEPORT, RootRestriction.USE_ITEMS));
            Flight.grant(player, ticks + 20);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            WallWalk.start(player, HOLD);
        } else Root.applyOwned(player, HOLD, ticks + 20, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT, RootRestriction.USE_ITEMS));
        return true;
    }

    public static boolean isAway(@Nullable LivingEntity one) { return one != null && !AWAY.isEmpty() && AWAY.containsKey(one.getUUID()); }

    public static int ticksLeft(LivingEntity one) {
        Away away = AWAY.get(one.getUUID());
        return away == null ? 0 : (int) Math.max(0, away.until - away.home.getServer().getTickCount());
    }

    /** Where the body stands, or null when they are not away. */
    public static @Nullable Vec3 home(LivingEntity one) {
        Away away = AWAY.get(one.getUUID());
        return away == null ? null : away.at;
    }

    public static @Nullable ServerLevel homeLevel(LivingEntity one) {
        Away away = AWAY.get(one.getUUID());
        return away == null ? null : away.home;
    }

    /** What stands or lies for them where they left, or null. */
    public static @Nullable LivingEntity body(LivingEntity one) {
        Away away = AWAY.get(one.getUUID());
        return away == null ? null : away.body;
    }

    /** They wake up where their eyes are, not where their body is. False: they are not away, or cannot stand there. */
    public static boolean wakeHere(ServerPlayer player) {
        Away away = AWAY.get(player.getUUID());
        if (away == null || !(player.level() instanceof ServerLevel here)) return false;
        Vec3 spot = Teleport.standNear(player, here, player.position(), 6);
        if (spot == null) return false;
        away.home = here;
        away.at = spot;
        away.yaw = player.getYRot();
        away.pitch = player.getXRot();
        back(player);
        return true;
    }

    /** Back into the body, now. */
    public static void back(ServerPlayer player) {
        Away away = AWAY.remove(player.getUUID());
        if (away == null) return;
        if (away.roams > 0) player.noPhysics = false;
        player.getPersistentData().remove(HOME);
        Root.removeOwned(player, HOLD);
        Concealment.reveal(player);
        Invulnerable.end(player);
        float left = away.body == null ? away.health : away.body.isAlive() ? away.body.getHealth() : 0;
        move(player, away.home, away.at, away.yaw, away.pitch);
        if (away.roams > 0) {
            WallWalk.stop(player, HOLD);
            Flight.end(player);
        }
        if (away.body != null) FalseBody.end(away.body);
        if (left <= 0 && player.isAlive() && away.survives.test(player)) {
            player.setHealth(Math.max(1, player.getMaxHealth() * .2f));
            away.back.run();
            return;
        }
        float lost = away.health - left;
        if (lost > .01f && player.isAlive()) {
            player.invulnerableTime = 0;
            player.hurtServer(away.home, player.damageSources().magic(), lost);
        }
        away.back.run();
    }

    private static void move(ServerPlayer player, ServerLevel to, Vec3 at, float yaw, float pitch) {
        if (player.level() == to) player.connection.teleport(at.x, at.y, at.z, yaw, pitch);
        else player.teleport(new TeleportTransition(to, at, Vec3.ZERO, yaw, pitch, TeleportTransition.DO_NOTHING));
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
    }

    @SubscribeEvent
    public static void onElsewhereTick(TickEvent.PlayerTickEvent.Post event) {
        if (AWAY.isEmpty() || !(event.player() instanceof ServerPlayer player)) return;
        Away away = AWAY.get(player.getUUID());
        if (away == null) return;
        long now = player.level().getServer().getTickCount();
        if (now >= away.until || !player.isAlive() || now - away.began > 10 && away.ends.test(player) || away.body != null && (!away.body.isAlive() || away.wakesWhenStruck && away.body.getHealth() < away.health - .01f)) {
            back(player);
            return;
        }
        if (away.roams <= 0) return;
        if (player.position().distanceToSqr(away.there) <= away.roams * away.roams) away.last = player.position();
        else player.connection.teleport(away.last.x, away.last.y, away.last.z, player.getYRot(), player.getXRot());
    }

    /** Their hands are at home. (No ATTACK root: that would stop what they cast from there as well.) */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.listener.Priority.HIGH)
    public static boolean onElsewhereStrikes(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        return !event.getEntity().level().isClientSide() && isAway(event.getEntity());
    }

    @SubscribeEvent
    public static void onElsewhereOut(PlayerEvent.PlayerLoggedOutEvent event) { AWAY.remove(event.getEntity().getUUID()); }

    /** They left while their eyes were elsewhere: home. */
    @SubscribeEvent
    public static void onElsewhereIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.getPersistentData().get(HOME) instanceof CompoundTag tag)) return;
        player.getPersistentData().remove(HOME);
        Root.removeOwned(player, HOLD);
        Concealment.reveal(player);
        Flight.end(player);
        ServerLevel home = Teleport.levelNamed(player.level().getServer(), tag.getStringOr("world", ""));
        if (home != null) move(player, home, new Vec3(tag.getDoubleOr("x", 0), tag.getDoubleOr("y", 0), tag.getDoubleOr("z", 0)), player.getYRot(), player.getXRot());
    }

    @SubscribeEvent
    public static void onElsewhereStop(ServerStoppedEvent event) { AWAY.clear(); }
}
