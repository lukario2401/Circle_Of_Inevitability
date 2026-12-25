package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * HidesIn: somebody steps into a block of some kind (wood, stone, a mirror, a wall of books), is gone, and can go from there into another
 * one. Nobody sees, finds or hurts them, they hang still where they went in, and they look out of it: the body waits unseen in front of the
 * block, so the view stays free. For players and mobs:
 *
 *   private static final HidesIn STONE = HidesIn.blocks("my_class_stone", state -> state.is(BlockTags.BASE_STONE_OVERWORLD))    // once, in a static field
 *           .castsFromInside("my_stone_key")                    // wheel entries that do not bring them out (the one that does all this!)
 *           .onIn((who, sl, at) -> MyFx.sinksIn(who, sl, at))   // also when they go from one into the next
 *           .everySecond((who, sl, at) -> Healing.apply(who, 2))
 *           .onOut((who, sl, at, why) -> ...);
 *
 *   BlockPos at = STONE.aimed(player, sl, 6);                   // the block of that kind they look at, or null
 *   STONE.enter(player, sl, at)                                 // in, or over from the one they are in. False: no room before it, held, forbidden
 *   STONE.enter(player, sl, at, () -> wallStillStands())        // something that is no block (a combat/Wall): it holds as long as this says so
 *   STONE.where(player)    STONE.isIn(player)    STONE.leave(player)    HidesIn.anywhere(player)
 *
 * WHAT BRINGS THEM OUT: leave(...), a jump, an attack, any cast that is not in castsFromInside, a pull or a teleport that takes them away
 * from the block, whatever ends Concealment, and above all the block itself: broken, burned, or changed into something else (Why.GONE).
 * There is no time limit: whoever looks for them cuts the tree down. A Decree against CONCEALMENT or a TELEPORT root keeps them out.
 * No price, no look and no sound of its own. Not saved: whoever logs out stands before the block when they are back.
 *
 * Its neighbours: status/Concealment (hidden, but free to walk), status/Phase (out of the world, flying), combat/Transit (inside a shot).
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HidesIn {

    /** Why somebody is out again. */
    public enum Why { LEFT, JUMPED, ACTED, GONE, PULLED, DIED }

    @FunctionalInterface
    public interface Inside {
        void run(LivingEntity who, ServerLevel sl, BlockPos at);
    }

    @FunctionalInterface
    public interface Out {
        void run(LivingEntity who, ServerLevel sl, BlockPos at, Why why);
    }

    /** How far from their spot counts as pulled away. */
    private static final double PULLED = 2;
    private static final int LEASE = 40, FALL_GUARD = 60, BEAT = 20;
    private static final Set<RootRestriction> STILL = EnumSet.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.USE_ITEMS, RootRestriction.BLOCKS);
    /** On whoever is inside: they fell as others do before. */
    private static final String FELL = "circle_of_inevitability_hides_in_fell";

    private static final class Stay {
        final HidesIn kind;
        final LivingEntity who;
        final ServerLevel sl;
        BlockPos at;
        Vec3 spot;
        BooleanSupplier holds;
        int age;
        boolean jumpReleased;

        Stay(HidesIn kind, LivingEntity who, ServerLevel sl) {
            this.kind = kind;
            this.who = who;
            this.sl = sl;
        }
    }

    private static final Map<UUID, Stay> STAYS = new HashMap<>();

    static {
        Casts.addListener((caster, sl, cast) -> {
            Stay stay = STAYS.get(caster.getUUID());
            if (stay != null && (cast.entry() == null || !stay.kind.quiet.contains(cast.entry().key()))) end(stay, Why.ACTED);
        });
    }

    private final String name;
    private final Predicate<BlockState> kind;
    private Set<String> quiet = Set.of();
    private Inside onIn = (who, sl, at) -> {}, everySecond = (who, sl, at) -> {};
    private Out onOut = (who, sl, at, why) -> {};

    private HidesIn(String name, Predicate<BlockState> kind) {
        this.name = name;
        this.kind = kind;
    }

    // =========================
    // API
    // =========================

    /** 'name' is the root's that holds them still: start it with your Pathway. */
    public static HidesIn blocks(String name, Predicate<BlockState> kind) {
        return new HidesIn(name, kind);
    }

    public HidesIn castsFromInside(String... entryKeys) { quiet = Set.of(entryKeys); return this; }
    public HidesIn onIn(Inside action) { onIn = action; return this; }
    public HidesIn everySecond(Inside action) { everySecond = action; return this; }
    public HidesIn onOut(Out action) { onOut = action; return this; }

    public boolean fits(BlockState state) {
        return kind.test(state);
    }

    /** The block of this kind the crosshair is on, or one right beside where it ends. */
    public @Nullable BlockPos aimed(LivingEntity who, ServerLevel sl, double range) {
        Vec3 eye = who.getEyePosition();
        BlockHitResult hit = sl.clip(new ClipContext(eye, eye.add(who.getLookAngle().scale(range)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, who));
        if (hit.getType() == HitResult.Type.MISS) return null;
        BlockPos at = hit.getBlockPos();
        if (fits(sl.getBlockState(at))) return at.immutable();
        for (Direction side : Direction.values()) if (fits(sl.getBlockState(at.relative(side)))) return at.relative(side).immutable();
        return null;
    }

    public boolean enter(LivingEntity who, ServerLevel sl, BlockPos at) {
        return fits(sl.getBlockState(at)) && enter(who, sl, at, () -> fits(sl.getBlockState(at)));
    }

    /** Into something there that holds them for as long as 'holds' says true. */
    public boolean enter(LivingEntity who, ServerLevel sl, BlockPos at, BooleanSupplier holds) {
        if (!who.isAlive() || who.level() != sl || !Teleport.canGo(who)) return false;
        Vec3 spot = before(who, sl, at);
        if (spot == null) return false;
        Concealment.hide(who, LEASE);
        if (!Concealment.isHidden(who)) return false;
        if (who.position().distanceToSqr(spot) > 1.0E-4 && !Teleport.of(who).go(sl, spot)) {
            if (!isIn(who)) Concealment.reveal(who);
            return false;
        }
        Stay stay = STAYS.get(who.getUUID());
        if (stay != null && (stay.kind != this || stay.sl != sl || stay.who != who)) {
            end(stay, Why.LEFT);
            Concealment.hide(who, LEASE);
            stay = null;
        }
        if (stay == null) {
            stay = new Stay(this, who, sl);
            if (!who.isNoGravity()) who.getPersistentData().putBoolean(FELL, true);
            STAYS.put(who.getUUID(), stay);
        }
        stay.at = at.immutable();
        stay.spot = spot;
        stay.holds = holds;
        who.stopRiding();
        who.setNoGravity(true);
        who.setDeltaMovement(Vec3.ZERO);
        Root.applyOwned(who, name, LEASE, STILL);
        onIn.run(who, sl, stay.at);
        return true;
    }

    public boolean isIn(Entity who) {
        return where(who) != null;
    }

    /** The block of this kind they are in, or null. */
    public @Nullable BlockPos where(Entity who) {
        Stay stay = STAYS.get(who.getUUID());
        return stay == null || stay.kind != this ? null : stay.at;
    }

    /** In a block of any kind. */
    public static boolean anywhere(Entity who) {
        return STAYS.containsKey(who.getUUID());
    }

    public void leave(LivingEntity who) {
        Stay stay = STAYS.get(who.getUUID());
        if (stay != null && stay.kind == this) end(stay, Why.LEFT);
    }

    // =========================
    // How it goes
    // =========================

    /** Where the body waits: beside the block, on the side they come from. */
    private static @Nullable Vec3 before(LivingEntity who, ServerLevel sl, BlockPos at) {
        if (who.position().distanceTo(Vec3.atBottomCenterOf(at)) <= 1.6 && Teleport.fits(who, sl, who.position())) return who.position();
        List<Vec3> spots = new ArrayList<>();
        for (Direction side : Direction.Plane.HORIZONTAL) for (int down = 0; down < 2; down++) spots.add(Vec3.atBottomCenterOf(at.relative(side).below(down)));
        spots.add(Vec3.atBottomCenterOf(at.above()));
        spots.add(Vec3.atBottomCenterOf(at.below()).add(0, 1 - who.getBbHeight() - 0.05, 0));
        Vec3 best = null;
        for (Vec3 spot : spots)
            if (Teleport.fits(who, sl, spot) && (best == null || spot.distanceToSqr(who.position()) < best.distanceToSqr(who.position()))) best = spot;
        return best != null ? best : Teleport.standNear(who, sl, Vec3.atBottomCenterOf(at), 2);
    }

    private static void end(Stay stay, Why why) {
        if (!STAYS.remove(stay.who.getUUID(), stay)) return;
        LivingEntity who = stay.who;
        Root.removeOwned(who, stay.kind.name);
        fallsAgain(who);
        Concealment.reveal(who);
        FallGuard.protect(who, FALL_GUARD);
        stay.kind.onOut.run(who, stay.sl, stay.at, why);
    }

    private static void fallsAgain(LivingEntity who) {
        if (!who.getPersistentData().getBooleanOr(FELL, false)) return;
        who.getPersistentData().remove(FELL);
        who.setNoGravity(false);
    }

    private static void tick(Stay stay) {
        LivingEntity who = stay.who;
        if (!who.isAlive() || who.isRemoved()) end(stay, Why.DIED);
        else if (!Concealment.isHidden(who)) end(stay, Why.ACTED);
        else if (who.level() != stay.sl || who.position().distanceTo(stay.spot) > PULLED) end(stay, Why.PULLED);
        else if (!stay.holds.getAsBoolean()) end(stay, Why.GONE);
        else if (jumps(stay)) end(stay, Why.JUMPED);
        else if (++stay.age % BEAT == 0) {
            Concealment.hide(who, LEASE);
            Root.applyOwned(who, stay.kind.name, LEASE, STILL);
            stay.kind.everySecond.run(who, stay.sl, stay.at);
        }
    }

    /** A fresh press: whoever held the key as they went in has to let go of it first. */
    private static boolean jumps(Stay stay) {
        if (!(stay.who instanceof ServerPlayer player)) return false;
        boolean pressed = player.getLastClientInput().jump();
        if (!pressed) stay.jumpReleased = true;
        return pressed && stay.jumpReleased;
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onHidesInServerTick(TickEvent.ServerTickEvent.Post event) {
        if (!STAYS.isEmpty()) for (Stay stay : new ArrayList<>(STAYS.values())) tick(stay);
    }

    @SubscribeEvent
    public static void onHidesInDeath(LivingDeathEvent event) {
        Stay stay = STAYS.get(event.getEntity().getUUID());
        if (stay != null) end(stay, Why.DIED);
    }

    @SubscribeEvent
    public static void onHidesInLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Stay stay = STAYS.get(event.getEntity().getUUID());
        if (stay != null) end(stay, Why.LEFT);
    }

    /** After a server that stopped without warning. */
    @SubscribeEvent
    public static void onHidesInLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (!STAYS.containsKey(player.getUUID())) fallsAgain(player);
    }

    @SubscribeEvent
    public static void onHidesInServerStopped(ServerStoppedEvent event) {
        STAYS.clear();
    }
}
