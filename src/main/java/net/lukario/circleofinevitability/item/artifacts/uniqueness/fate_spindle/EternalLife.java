package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictJudgement;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Anchors;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

/**
 * Eternal Life (sealed and unsealed, awake or carried): once in ETERNAL_LIFE_EVERY_SECONDS a killing blow does not kill. They are out of
 * the world for ETERNAL_LIFE_AWAY_SECONDS and come back at their anchor (FateAnchor), in any dimension, with half their health.
 *
 * It is no death: what they wear, carry and have learnt never leaves them. On the way nothing hurts, finds or robs them, and they can
 * drop, use and pick up nothing (status/Exile, and the events below).
 *
 * The return is written into the player's own data before anything else changes: when, how healthy, the anchor as it was, where they died.
 * So whoever logs out, or a server that stops or falls over, finds them still on the way, and it ends once: tick() is the only one who
 * brings them back, and takes the note away first. A real death on the way (/kill) takes it away too.
 *
 * Where they come out, the first of these that is safe: the anchor; the nearest spot within 8 blocks of it; where they died; their
 * respawn point; the world's spawn (whereTo). They are told if it is not the anchor, and why. Where a Decree or a stop holds them they
 * stand up where they fell.
 *
 *   EternalLife.isAway(entity)     // on the way now: leave them alone
 *   EternalLife.ready(player)      // it is not waiting
 *
 * The pathway's own Eternal Life is asked later (NORMAL). When that one would catch the blow, this one steps aside and keeps its wait.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EternalLife {
    /** Its line in the tooltip, and the anchor that shows itself to its owner. The save itself is not a boon's: see SpindleSaves. */
    static final UniquenessBoon BOON = new UniquenessBoon() {
        @Override
        public Component describe() {
            return Component.literal("Eternal Life: every " + SpindleTuning.ETERNAL_LIFE_EVERY_SECONDS / 60 + " min, death only takes you out of the world for "
                    + SpindleTuning.ETERNAL_LIFE_AWAY_SECONDS + " s. You come back at the anchor of your fate with half your health and everything you had,"
                    + " or where you died if you set none.");
        }

        @Override
        public void second(Wielder wielder) {
            FateAnchor.beat(wielder.player());
        }
    };

    /** In the Uniqueness's saved state of the player: until when it waits. */
    private static final String READY = "eternal_life_ready";
    /** In the player's own data, not kept through death: the return that is still to come. */
    static final String AWAY = "circle_of_inevitability_fate_spindle_away";
    private static final String DUE = "Due", HEALTH = "Health", ANCHOR = "Anchor", DIED = "Died", DIMENSION = "Dim", X = "X", Y = "Y", Z = "Z";
    private static final String TIMER = "fate_spindle_eternal_life";
    /** The Exile lasts so much longer than the way: its own end would only put them back where they wait. */
    private static final int SPARE = 20;
    /** Whoever logs in with their time long over still has a second to go: their game has to be there to see it. */
    private static final int RESUME_LEAST = 20;
    /** Out of the void again, tried so often. */
    private static final int VOID_EVERY = 10;

    /** A place in any dimension, written as status/Anchors writes it. */
    record Spot(String dimension, Vec3 at) {}

    /** Where they can come out. */
    enum Where { ANCHOR, BESIDE_IT, WHERE_THEY_DIED, HOME, WORLD_SPAWN }

    record Place(ServerLevel level, Vec3 at, Where where, String words) {}

    private EternalLife() {}

    // =========================
    // Asking
    // =========================

    /** True while they are out of the world on their way back to life. */
    public static boolean isAway(@Nullable Entity entity) {
        return entity instanceof ServerPlayer && entity.getPersistentData().contains(AWAY);
    }

    /** True when it is not waiting. */
    public static boolean ready(ServerPlayer player) {
        return !SpindleSaves.timer(player).active(READY);
    }

    // =========================
    // Dying
    // =========================

    /** They are dying of 'source': true, and they are on their way. False: nothing was spent. */
    static boolean save(ServerPlayer player, DamageSource source) {
        float power = FateSpindle.power(player);
        if (power <= 0 || !ready(player) || !(player.level() instanceof ServerLevel sl)) return false;
        DeathSaves.Check check = DeathSaves.check(player, source).price(FateSpindle.UNIQUENESS).voidToo().rules(Decree.Rule.RESURRECTION);
        if (!check.ok() || EternalEdictJudgement.wouldNotDie(player, source)) return false;
        boolean safe = SpindleSaves.isSafeHere(player, sl);
        if (!safe && SpindleSaves.isHeld(player)) return false;                     // nothing could take them out of the void
        if (!check.claim()) return false;

        Vec3 died = player.position();
        int ticks = SpindleTuning.ETERNAL_LIFE_AWAY_SECONDS * 20;
        float health = Math.min(1, SpindleTuning.ETERNAL_LIFE_HEALTH * power);
        write(player, sl.getGameTime() + ticks, health, died);                      // first of all: whatever happens now, they return
        SpindleSaves.timer(player).start(READY, SpindleTuning.ETERNAL_LIFE_EVERY_SECONDS * 20);
        StandBack.up(player, health, 0);
        TheFork.end(player);                                                        // that moment is gone
        if (player.containerMenu != player.inventoryMenu) player.closeContainer();    // (alive again: what lay in it goes back into the bag)
        player.stopUsingItem();
        player.stopRiding();
        player.ejectPassengers();
        Vec3 rest = safe ? null : footing(player, sl, died);
        if (rest != null) Teleport.of(player).ignoringTeleportRoots().go(sl, rest);     // (null: tick() finds them a place in another world)
        hold(player, ticks);
        HudTimer.show(player, TIMER, "The river carries you", ticks, FateSpindle.UNSEALED_RGB);
        FateSpindleFx.eternalLifeBegins(player, died, ticks);
        Spells.tell(player, Component.literal("You die, but a thread of you stays in the river. It brings you back in "
                + SpindleTuning.ETERNAL_LIFE_AWAY_SECONDS + " seconds."));
        return true;
    }

    /** Ready again at once: tests, and a save that did not happen after all. */
    static void refund(ServerPlayer player) {
        SpindleSaves.timer(player).clear(READY);
        forget(player);
    }

    /** Out of the world where they are now: unseen, unhurt, unable to do anything. */
    private static void hold(ServerPlayer player, int ticks) {
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        if (!Exile.banish(player, ticks + SPARE, player.position(), null)) Invulnerable.grant(player, ticks + SPARE);     // (creative)
        DeathSaves.grace(player, ticks);                                            // a Decree against concealment leaves them in plain sight
    }

    // =========================
    // The note of it
    // =========================

    private static void write(ServerPlayer player, long due, float health, Vec3 died) {
        CompoundTag tag = new CompoundTag();
        tag.putLong(DUE, due);
        tag.putFloat(HEALTH, health);
        tag.put(DIED, write(new Spot(Anchors.dimensionOf(player.level()), died)));
        Anchors.Anchor anchor = FateAnchor.of(player);
        if (anchor != null) tag.put(ANCHOR, write(new Spot(anchor.dimension(), anchor.at())));
        player.getPersistentData().put(AWAY, tag);
    }

    private static CompoundTag write(Spot spot) {
        CompoundTag tag = new CompoundTag();
        tag.putString(DIMENSION, spot.dimension);
        tag.putDouble(X, spot.at.x);
        tag.putDouble(Y, spot.at.y);
        tag.putDouble(Z, spot.at.z);
        return tag;
    }

    private static @Nullable Spot read(CompoundTag away, String name) {
        if (!away.contains(name)) return null;
        CompoundTag tag = away.getCompoundOrEmpty(name);
        return new Spot(tag.getStringOr(DIMENSION, ""), new Vec3(tag.getDoubleOr(X, 0), tag.getDoubleOr(Y, 0), tag.getDoubleOr(Z, 0)));
    }

    /** The return will not come. */
    private static void forget(ServerPlayer player) {
        if (!isAway(player)) return;
        player.getPersistentData().remove(AWAY);
        HudTimer.hide(player, TIMER);
    }

    // =========================
    // On the way
    // =========================

    static void tick(ServerPlayer player) {
        if (!isAway(player) || !player.isAlive() || !(player.level() instanceof ServerLevel sl)) return;
        long left = player.getPersistentData().getCompoundOrEmpty(AWAY).getLongOr(DUE, 0) - sl.getGameTime();
        if (left <= 0) comeBack(player, sl);
        else if (player.getY() < sl.getMinY()) {
            if (left % VOID_EVERY == 0) outOfTheVoid(player, sl, (int) left);
        } else if (!Exile.isExiled(player) && !Invulnerable.isGranted(player)) hold(player, (int) left);       // something let them out too early
    }

    /** Fell out of the world, and there was no ground near: they wait where they will come out. (Not while they die: another dimension.) */
    private static void outOfTheVoid(ServerPlayer player, ServerLevel sl, int left) {
        Vec3 near = footing(player, sl, player.position());
        Place place = near == null ? whereTo(player, sl.getServer(), player.getPersistentData().getCompoundOrEmpty(AWAY)) : null;
        boolean went = place == null ? Teleport.of(player).ignoringTeleportRoots().go(sl, near)
                : Teleport.of(player).ignoringTeleportRoots().goTo(place.level, place.at);
        if (went) hold(player, left);
    }

    /** They logged in, and are still on the way: the rest of it, or if it is over, the return a second from now. */
    static void resume(ServerPlayer player) {
        if (!isAway(player)) return;
        if (!player.isAlive()) {                                                    // died for real just before they left
            forget(player);
            return;
        }
        CompoundTag tag = player.getPersistentData().getCompoundOrEmpty(AWAY);
        long now = player.level().getGameTime();
        // never longer than the whole way: a world that fell over may have gone back in time
        int left = (int) Math.clamp(tag.getLongOr(DUE, 0) - now, RESUME_LEAST, SpindleTuning.ETERNAL_LIFE_AWAY_SECONDS * 20L);
        tag.putLong(DUE, now + left);
        player.getPersistentData().put(AWAY, tag);
        hold(player, left);                                                         // before the Exile's own end puts them back into the world
        HudTimer.show(player, TIMER, "The river carries you", left, FateSpindle.UNSEALED_RGB);
    }

    // =========================
    // Coming back
    // =========================

    private static void comeBack(ServerPlayer player, ServerLevel sl) {
        CompoundTag away = player.getPersistentData().getCompoundOrEmpty(AWAY);
        float health = away.getFloatOr(HEALTH, SpindleTuning.ETERNAL_LIFE_HEALTH);
        forget(player);                                                             // first: it happens once, whatever comes of it
        Exile.bringBack(player);                                                    // (its holds go with it: what holds them now is real)
        Invulnerable.end(player);
        Place place = null;
        if (Teleport.canGo(player) && !Teleport.isStopped(player)) {
            try {
                place = whereTo(player, sl.getServer(), away);
            } catch (RuntimeException e) {                                          // a world that can't be read
                CircleOfInevitability.LOGGER.error("The Fate Spindle: no place to come back to", e);
            }
        }
        boolean there = place != null && Teleport.of(player).fallGuard(StandBack.GRACE).goTo(place.level, place.at);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        StandBack.up(player, health, StandBack.GRACE);
        DeathSaves.grace(player, StandBack.GRACE);
        FateSpindleFx.eternalLifeReturns(player, player.position());
        Spells.tell(player, Component.literal((there ? place.words : "Something holds you here: you stand up where you fell.")
                + " It will not carry you again for " + SpindleTuning.ETERNAL_LIFE_EVERY_SECONDS / 60 + " minutes."));
    }

    static Place whereTo(ServerPlayer player, MinecraftServer server, CompoundTag away) {
        Spot died = read(away, DIED);
        return whereTo(player, server, read(away, ANCHOR), died == null ? new Spot(Anchors.dimensionOf(player.level()), player.position()) : died);
    }

    /** The first safe place of those the class comment lists. There always is one: nobody is left between the worlds. */
    static Place whereTo(ServerPlayer player, MinecraftServer server, @Nullable Spot anchor, Spot died) {
        String why = "You never set an anchor";
        if (anchor != null) {
            ServerLevel level = Teleport.levelNamed(server, anchor.dimension);
            if (level == null) why = "The world of your anchor is gone";
            else {
                SafeSpots.load(level, anchor.at, StandBack.SEARCH);
                if (FateAnchor.holds(player, level, anchor.at)) return new Place(level, anchor.at, Where.ANCHOR, "The river gives you back at your anchor.");
                Vec3 near = SafeSpots.closest(player, level, anchor.at, StandBack.SEARCH, true);
                if (near == null) near = footing(player, level, anchor.at);         // (on slabs, on the water)
                if (near != null) return new Place(level, near, Where.BESIDE_IT, "Your anchor is blocked, or no longer safe: the river gives you back beside it.");
                why = "There is nowhere safe left at your anchor";
            }
        }
        ServerLevel there = Teleport.levelNamed(server, died.dimension);
        Vec3 at = there == null ? null : footing(player, there, died.at);
        if (at != null) return new Place(there, at, Where.WHERE_THEY_DIED, why + ": the river gives you back where you died.");

        var respawn = player.getRespawnConfig();
        ServerLevel home = respawn == null ? null : server.getLevel(respawn.respawnData().dimension());
        at = home == null ? null : footing(player, home, Vec3.atBottomCenterOf(respawn.respawnData().pos()).add(0, 0.6, 0));
        if (at != null) return new Place(home, at, Where.HOME, why + ", nor where you died: the river gives you back where you would have woken.");

        ServerLevel first = server.overworld();
        BlockPos spawn = first.getRespawnData().pos();
        at = footing(player, first, Vec3.atBottomCenterOf(spawn));
        if (at == null) at = Vec3.atBottomCenterOf(first.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, spawn));
        return new Place(first, at, Where.WORLD_SPAWN, why + ", nor where you died: the river gives you back where the world begins.");
    }

    /** 'at' if they can stand there, else the nearest spot within 8 blocks of it that will do. Never one over the void. */
    private static @Nullable Vec3 footing(ServerPlayer player, ServerLevel level, Vec3 at) {
        Vec3 spot = StandBack.spotNear(player, level, at);
        return spot != null && SafeSpots.overGround(level, spot) ? spot : null;
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onEternalLifeLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) resume(player);
    }

    /** LOWEST: they are really dead (/kill), and nothing brings them back any more. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onEternalLifeDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) forget(player);
    }

    /** Exile keeps everything from them but the void. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onEternalLifeVoid(LivingAttackEvent event) {
        return event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD) && isAway(event.getEntity());
    }

    /** Something thrown is on its way back into the bag. */
    private static boolean givingBack;

    /**
     * Nothing they have leaves them on the way: it goes back into the bag. Only what finds no room there falls after all (the bag
     * throws it itself, and that throw comes by here too). HIGHEST: nobody else takes it for a throw.
     */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onEternalLifeToss(ItemTossEvent event) {
        if (givingBack || !isAway(event.getPlayer())) return false;
        givingBack = true;
        try {
            event.getPlayer().getInventory().placeItemBackInInventory(event.getEntity().getItem().copy());
        } finally {
            givingBack = false;
        }
        return true;
    }

    /** Nor does anything come to them. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onEternalLifePickup(EntityItemPickupEvent event) {
        return isAway(event.getEntity());
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onEternalLifePickupXp(PlayerXpEvent.PickupXp event) {
        return isAway(event.getEntity());
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onEternalLifeInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        return isAway(event.getEntity());
    }

    @SubscribeEvent
    public static void onEternalLifeMenu(PlayerContainerEvent.Open event) {
        if (isAway(event.getEntity()) && event.getEntity() instanceof ServerPlayer player) player.closeContainer();
    }
}
