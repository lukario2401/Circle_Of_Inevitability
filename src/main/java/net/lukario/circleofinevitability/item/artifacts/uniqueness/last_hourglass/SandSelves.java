package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sand Selves (unsealed and in hand): every SELF_EVERY_INFECTIONS new infections shape a second holder out of sand, at most
 * SELVES_MOST. Each fights beside them (SandSelf, a status/Marionette summon, so it takes no marionette's place), and a
 * killing blow is one Self's death instead of theirs.
 *
 *   SandSelves.count(player)               // how many stand by them now
 *   SandSelves.takeBlow(player, source)    // the nearest dies in their place; SavedByTheGlass asks this by itself
 *   SandSelves.isSelf(entity)              // anyone's
 *   SandSelves.look((self, holder) -> ...) // what a Self looks like, once (HourglassWiring); unset: combat/Likeness
 *
 * The same creature counts again only after SELF_SAME_AGAIN_SECONDS, and while all of them stand only one more is stored.
 * They end when it is sealed, on the holder's death, logout or a new dimension (LastHourglass.onEnd), when it leaves their
 * hands for SELVES_AWAY_SECONDS, and at once when it is no longer on them. Never saved.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SandSelves {
    /** Its line in the tooltip. The save itself is not a boon's: see SavedByTheGlass. */
    static final UniquenessBoon BOON = new UniquenessBoon() {
        @Override public int minLevel() { return LastHourglass.UNSEALED; }

        @Override public Component describe() {
            return Component.literal("Sand Selves: every " + HourglassTuning.SELF_EVERY_INFECTIONS + " new infections shape a second you out"
                    + " of sand, " + HourglassTuning.SELVES_MOST + " at most. They fight beside you, and a killing blow takes one of them"
                    + " before One Virus is spent.");
        }
    };

    /** What a Self looks like: asked once for each, as soon as it is in the world. Its own body can't be seen. */
    @FunctionalInterface
    public interface Look {
        /** False: it can't be dressed, and does not come. */
        boolean dress(Mob self, ServerPlayer holder);
    }

    /** Ticks between two looks after them. */
    static final int TEND_EVERY = 10;
    /** Longer than any game: they do not run out by themselves. */
    private static final int FOREVER = 1_000_000_000;
    /** Someone who drowned comes back with at least this share of their air. */
    private static final float AIR_SHARE = 1 / 3f;

    private static Look look = (self, holder) -> Likeness.wear(self, holder) != null;

    /** What the sand of one holder has shaped, and how far the next one is. */
    private static final class Sand {
        final List<SandSelf> standing = new ArrayList<>();
        /** Until when a creature does not count again (game time). */
        final Map<UUID, Long> counted = new HashMap<>();
        int infections;
        /** Ticks since it was last in their hands. */
        int away;
    }

    private static final Map<UUID, Sand> SAND = new HashMap<>();

    private SandSelves() {}

    // =========================
    // Asking
    // =========================

    /** How many stand by this player now. */
    public static int count(@Nullable ServerPlayer player) {
        return of(player).size();
    }

    /** Those that stand, oldest first. */
    public static List<Mob> of(@Nullable ServerPlayer player) {
        Sand sand = player == null ? null : SAND.get(player.getUUID());
        List<Mob> found = new ArrayList<>();
        if (sand != null) for (SandSelf self : sand.standing) if (self.isAlive()) found.add(self);
        return found;
    }

    public static boolean isSelf(@Nullable Entity e) {
        return e instanceof SandSelf;
    }

    public static void look(Look dress) {
        look = dress;
    }

    // =========================
    // Taking shape
    // =========================

    /** LivingSand.onInfected: someone new is sick with this player's sand. A Self's own touch counts too. */
    static void infected(ServerPlayer player, LivingEntity victim) {
        if (!LastHourglass.awake(player) || !LastHourglass.unsealed(player) || !player.isAlive() || isSelf(victim) || HourglassPrices.isBystander(player, victim)) return;
        Sand sand = SAND.computeIfAbsent(player.getUUID(), id -> new Sand());
        long now = player.level().getGameTime();
        sand.counted.values().removeIf(until -> until <= now);
        if (sand.counted.putIfAbsent(victim.getUUID(), now + HourglassTuning.SELF_SAME_AGAIN_SECONDS * 20L) != null) return;
        sand.infections = Math.min(sand.infections + 1, HourglassTuning.SELF_EVERY_INFECTIONS);
        shape(player, sand);
    }

    /** One more, if the sand is enough and there is room for it. Else the sand waits. */
    private static void shape(ServerPlayer player, Sand sand) {
        if (sand.infections < HourglassTuning.SELF_EVERY_INFECTIONS || !(player.level() instanceof ServerLevel sl)) return;
        sand.standing.removeIf(self -> !self.isAlive());
        if (sand.standing.size() >= HourglassTuning.SELVES_MOST) return;
        Vec3 right = Spells.rightOf(player);
        Vec3 side = switch (sand.standing.size()) {
            case 0 -> right;
            case 1 -> right.scale(-1);
            default -> Spells.flatLook(player).scale(-1);
        };
        Vec3 feet = Spells.freeSpotNear(player, sl, player.position(), side, 2);
        SandSelf self = feet == null ? null : stand(player, sl, feet);
        if (self == null) return;
        sand.infections = 0;
        sand.standing.add(self);
        HourglassFx.selfRises(player, self);
        Spells.tell(player, Component.literal("The sand gets up beside you. It has your face."));
    }

    private static @Nullable SandSelf stand(ServerPlayer player, ServerLevel sl, Vec3 feet) {
        SandSelf self = new SandSelf(sl, player);
        self.snapTo(feet.x, feet.y, feet.z, player.getYRot(), 0);
        self.setYHeadRot(player.getYRot());
        if (!sl.addFreshEntity(self)) return null;
        if (Marionette.summon(self, player, FOREVER) && look.dress(self, player)) return self;
        self.discard();
        return null;
    }

    // =========================
    // Dying for them
    // =========================

    /**
     * The nearest of them dies in the player's place: they keep the health they had before the blow and stay where they are
     * (fallen out of the world, they come up where it is safe). False if there is none, or this blow is not one a stand-in may
     * catch: /kill, a piercing blow, the hourglass's own price, a Decree against Stand-ins, anybody's One Way.
     */
    public static boolean takeBlow(ServerPlayer player, DamageSource source) {
        Mob nearest = of(player).stream().filter(self -> self.level() == player.level()).min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (!(nearest instanceof SandSelf self) || !(player.level() instanceof ServerLevel sl)) return false;
        DeathSaves.Check check = DeathSaves.check(player, source).price(LastHourglass.UNIQUENESS).voidToo().rules(Decree.Rule.STAND_INS);
        if (!check.ok() || OneWay.holds(player)) return false;                   // (One Way kills whoever cheated a death in it a tick later)
        boolean fallen = source.is(DamageTypes.FELL_OUT_OF_WORLD) || player.getY() < sl.getMinY();
        Vec3 up = null;
        if (fallen) {
            up = Teleport.canGo(player) && !Teleport.isStopped(player) ? StandBack.spotNear(player, player.position()) : null;
            if (up == null) return false;
        }
        if (!check.claim()) return false;

        DeathSaves.undoBlow(player);
        if (up != null && !StandBack.place(player, up)) {                        // (asked above: something new stopped it)
            player.setHealth(0);
            return false;
        }
        player.clearFire();
        player.resetFallDistance();
        player.setAirSupply(Math.max(player.getAirSupply(), Math.round(player.getMaxAirSupply() * AIR_SHARE)));
        DeathSaves.grace(player, DeathSaves.GRACE);
        HourglassFx.selfTakesBlow(player, self);
        gone(self);
        Spells.tell(player, Component.literal("One of you is dead. It was made of sand."));
        SavedByTheGlass.tell(player, SavedByTheGlass.By.SAND_SELF);
        return true;
    }

    // =========================
    // Falling apart
    // =========================

    /** It falls to sand and has saved nobody. */
    static void crumble(SandSelf self) {
        HourglassFx.selfCrumbles(self);
        gone(self);
    }

    private static void gone(SandSelf self) {
        Sand sand = SAND.get(self.owner);
        if (sand != null) sand.standing.remove(self);
        Likeness.takeOff(self);
        Marionette.forget(self);
        self.discard();
    }

    /** All of them, and what was stored for the next. Safe to call at any time. */
    public static void end(ServerPlayer player) {
        Sand sand = SAND.remove(player.getUUID());
        if (sand != null) List.copyOf(sand.standing).forEach(SandSelves::crumble);
    }

    // =========================
    // Looking after them
    // =========================

    @SubscribeEvent
    public static void onSandSelvesTick(TickEvent.PlayerTickEvent.Post event) {
        if (!SAND.isEmpty() && event.player() instanceof ServerPlayer player && player.tickCount % TEND_EVERY == 0) tend(player);
    }

    /** What TEND_EVERY ticks change for this holder. */
    static void tend(ServerPlayer player) {
        Sand sand = SAND.get(player.getUUID());
        if (sand == null || !player.isAlive() || !(player.level() instanceof ServerLevel sl)) return;
        if (!LastHourglass.unsealed(player)) {                                  // sealed, or not on them at all
            end(player);
            return;
        }
        boolean awake = LastHourglass.awake(player);
        sand.away = awake ? 0 : sand.away + TEND_EVERY;
        boolean tooLong = sand.away >= HourglassTuning.SELVES_AWAY_SECONDS * 20;
        for (SandSelf self : List.copyOf(sand.standing)) {
            if (!self.isAlive()) sand.standing.remove(self);
            else if (tooLong || self.level() != sl) crumble(self);
            else if (self.distanceTo(player) > HourglassTuning.SELF_STRAYS) catchUp(self, player, sl);
        }
        if (awake) shape(player, sand);
    }

    private static void catchUp(SandSelf self, ServerPlayer player, ServerLevel sl) {
        if (!player.onGround()) return;
        Vec3 beside = Spells.freeSpotNear(player, sl, player.position(), Spells.flatLook(player).scale(-1), 2);
        if (beside != null) Teleport.of(self).fallGuard(40).go(sl, beside);
    }

    @SubscribeEvent
    public static void onSandSelvesServerStops(ServerStoppingEvent event) {
        for (Sand sand : List.copyOf(SAND.values())) List.copyOf(sand.standing).forEach(SandSelves::gone);
        SAND.clear();
    }
}
