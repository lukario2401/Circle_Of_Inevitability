package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.combat.CastCheck;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.EdgeGuard;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Reel;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.network.CForgedMovePacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.ArtifactLock;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One signature move for each forged weapon, on the key B (client/spirit_forge/SignatureMoveKeyClient).
 *
 * A new move is a line in MOVES and its method, an Act. The method is asked once a tick: at tick 0, before anything is paid, it may say why
 * the move cannot be made now and return false (refuse); from tick 1 on it does the move and returns whether there is more to come. Keep
 * what it has to remember in the Cast. Its swing stands in client/animation/SpiritForgeSwings, its look in SpiritMoveFx.
 *
 * The weapon has to stay in the hand (falling asleep does not matter): put away, dropped or dead, the move is over at once and nothing of it lands any more.
 * What it hits is paid for by the cast (Cast.strike), however many hits there are. Numbers: docs/SPIRIT_FORGE.md.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SignatureMoves {

    /** Ingots of this Sequence and stronger have one. */
    public static final int FROM_SEQUENCE = 5;
    /** Of a full bar of the ingot's Sequence. */
    public static final float COST_SHARE = .10f;
    public static final int COOLDOWN_TICKS = 160;

    /** One tick of a move. At tick 0: may it be cast (say why not)? After that: is there more to come? */
    @FunctionalInterface
    public interface Act { boolean tick(Cast cast, int tick); }

    /**
     * @param name  what the clock by the hotbar and the docs call it
     * @param swing id of its swing animation (client/animation/SpiritForgeSwings)
     * @param ticks how long that swing is
     * @param busy  for so many ticks the hands can do nothing else
     */
    public record Move(String name, String swing, int ticks, int busy, Act act) {}

    public static final Map<WeaponType, Move> MOVES = new EnumMap<>(WeaponType.class);
    static {
        //                                     name                swing              ticks busy
        MOVES.put(WeaponType.DAGGER, new Move("Shadow Step",     "spirit_move_dagger", 12,  3, SignatureMoves::shadowStep));
        MOVES.put(WeaponType.SWORD,  new Move("Crescent",        "spirit_move_sword",  20, 12, SignatureMoves::crescent));
        MOVES.put(WeaponType.RAPIER, new Move("Thousand Points", "spirit_move_rapier", 18, 14, SignatureMoves::thousandPoints));
        MOVES.put(WeaponType.KATANA, new Move("Severing Line",   "spirit_move_katana", 22, 14, SignatureMoves::severingLine));
        MOVES.put(WeaponType.SCYTHE, new Move("Reaping",         "spirit_move_scythe", 30, 18, SignatureMoves::reaping));
        MOVES.put(WeaponType.SPEAR,  new Move("Returning Lance", "spirit_move_spear",  14, 14, SignatureMoves::returningLance));
        MOVES.put(WeaponType.SHURIKEN, new Move("Ring of Stars", "spirit_move_shuriken", 18, 12, Shurikens::ring));
    }
    /** The spear comes back into the hand. */
    public static final String CATCH_SWING = "spirit_move_spear_catch";
    public static final int CATCH_TICKS = 10;

    // ---------- the numbers of each move

    static final double STEP_RANGE = 8, STEP_GAP = .9;                  // from the target's back to the middle of the player
    static final int STEP_AT = 2, STEP_FROM_BEHIND = 60;

    static final int CRESCENT_AT = 5, CRESCENT_FLIES = 10;              // blocks, one a tick
    static final double CRESCENT_WIDTH = 2.6, CRESCENT_HEIGHT = 1.2;
    static final float CRESCENT_SHARE = 1.5f;

    static final int[] POINTS_AT = {3, 5, 7, 9, 12};
    static final float[] POINTS_SHARE = {.45f, .45f, .45f, .45f, .9f};
    static final double POINTS_AIM = .5, POINTS_LEEWAY = 1.5, POINTS_ANGLE = 70;

    static final int SEVER_FROM = 4, SEVER_TO = 7, SEVER_CUT = 11, SEVER_DEEPEST = 6;
    static final double SEVER_LENGTH = 8, SEVER_WIDTH = 1.3;
    static final float SEVER_SHARE = 1.5f;

    static final int REAP_FROM = 2, REAP_TO = 11, REAP_CUT = 14;
    static final double REAP_RADIUS = 6, REAP_NEAR = 1.8, REAP_SPEED = 1.1, REAP_LEEWAY = .5;
    static final float REAP_SHARE = 1.25f;

    /** The hand is empty from here on. The client hides the weapon from the same tick (client/animation/SwingPlayer). */
    public static final int LANCE_AT = 5;
    static final int LANCE_BACK_TICKS = 60;
    static final double LANCE_RANGE = 20, LANCE_SPEED = 2, LANCE_WIDTH = .4;
    static final float LANCE_OUT = 1.2f, LANCE_BACK = .8f;

    private static final String KEY = "spirit_forge_move", WORDS = "message.circle_of_inevitability.spirit_move.";
    /** No move lasts this long: one that is still on the list then got stuck on an error. */
    private static final int LONGEST = 100;

    private static final Map<UUID, Cast> CASTS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    private SignatureMoves() {}

    /** One move on its way, and what it has to remember. */
    public static final class Cast {
        final ServerPlayer player;
        final ServerLevel level;
        final Move move;
        /** As it was when the move began; awake or asleep does not matter afterwards. */
        final ForgedWeapon weapon;
        final int slot, seq;
        final long start;
        /** Names its models, for SpiritMoveFx. */
        final String tag;
        float cost;
        /** Nothing more comes of it (only the hands may still be busy); it is over altogether. */
        boolean done, over;

        @Nullable LivingEntity target;                                  // dagger, rapier
        Vec3 at = Vec3.ZERO, dir = Vec3.ZERO;                           // sword, katana, spear: where it is and which way it goes
        List<Vec3> path = List.of();                                    // katana
        final Set<LivingEntity> struck = new HashSet<>();               // everybody hit once already
        boolean flying, returning;                                      // sword, spear; katana: the dash carries them
        double flown;
        int backTicks;

        private Cast(ServerPlayer player, Move move, ForgedWeapon weapon) {
            this.player = player; this.level = player.level(); this.move = move; this.weapon = weapon; this.seq = weapon.sequence();
            this.slot = player.getInventory().getSelectedSlot(); this.start = level.getGameTime();
            this.tag = "spirit_move_" + weapon.type().id() + "_" + player.getId() + "_" + start;
        }

        /** A hit of this move: paid for by the cast. */
        boolean strike(LivingEntity who, float share) {
            return holds() && SpiritWeapons.strikeFree(player, who, player.getMainHandItem(), share);
        }

        /** They still have that weapon in that hand, in that world, alive. */
        boolean holds() {
            if (!player.isAlive() || player.isRemoved() || player.isSpectator() || player.level() != level || player.getInventory().getSelectedSlot() != slot) return false;
            ForgedWeapon now = SpiritWeapons.of(player.getMainHandItem());
            return now != null && now.withAwake(false).equals(weapon.withAwake(false));
        }

        boolean handsBusy() { return !over && (level.getGameTime() - start < move.busy() || weapon.is(WeaponType.SPEAR) && flying); }
    }

    // =========================
    // Asking
    // =========================

    private static @Nullable Cast now(Player player) {
        Cast cast = CASTS.get(player.getUUID());
        return cast == null || cast.over || cast.player != player || cast.level.getGameTime() - cast.start > LONGEST ? null : cast;
    }

    /** Their hands are in a move, or the lance is away: no swing of a chain, no use of the weapon. Server only. */
    public static boolean busy(Player player) {
        Cast cast = now(player);
        return cast != null && cast.handsBusy() && cast.holds();
    }

    /** The lance has left the hand and is not back. Server only. */
    public static boolean lanceAway(Player player) {
        Cast cast = now(player);
        return cast != null && cast.weapon.is(WeaponType.SPEAR) && cast.flying;
    }

    /** What the move of an ingot of this Sequence costs. */
    public static float cost(int sequence) { return Beyonder.maxSpirituality(sequence) * COST_SHARE; }

    // =========================
    // The cast
    // =========================

    /** The move of the weapon in the main hand. False when it cannot be used right now: then they are told why, and it costs nothing. */
    public static boolean cast(ServerPlayer player) {
        ItemStack stack = SpiritWeapons.held(player);
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        if (weapon == null || !player.isAlive() || player.isSpectator() || player.isUsingItem() || now(player) != null
                || AttackChains.landing(player) || DetachedCamera.blocksCasts(player)) return false;
        Move move = MOVES.get(weapon.type());
        if (weapon.sequence() > FROM_SEQUENCE) return refuse(player, "too_weak", FROM_SEQUENCE);
        if (!weapon.awake()) return refuse(player, "asleep");
        if (locked(player)) return refuse(player, "locked");
        int left = Cooldowns.left(player, KEY);
        if (left > 0) return refuse(player, "cooling", name(weapon.type()), Cooldowns.seconds(left));
        float cost = player.isCreative() ? 0 : cost(weapon.sequence());
        if (SoulCore.getSpirituality(player) < cost) return refuse(player, "no_spirituality");
        Cast cast = new Cast(player, move, weapon);
        if (!move.act().tick(cast, 0)) return false;

        if (cost > 0) SoulCore.setSpirituality(player, SoulCore.getSpirituality(player) - cost);
        cast.cost = cost;
        Cooldowns.start(player, KEY, COOLDOWN_TICKS);
        HudTimer.show(player, KEY, move.name(), Cooldowns.left(player, KEY), ChainTrails.veinColour(weapon.sequence()));
        AttackChains.cancel(player);
        SpiritWeaponHits.attacked(player);
        CASTS.put(player.getUUID(), cast);
        tell(cast, CForgedMovePacket.CAST);
        SpiritMoveFx.begins(cast.level, player, weapon.type(), cast.seq);
        Later.run(cast.level, 1, () -> step(cast, 1));
        return true;
    }

    private static void step(Cast cast, int tick) {
        if (cast.over) return;
        if (!cast.holds()) {
            breakOff(cast);
            return;
        }
        if (!cast.done) cast.done = !cast.move.act().tick(cast, tick);
        if (cast.over) return;
        if (cast.done && tick >= cast.move.busy()) end(cast);
        else Later.run(cast.level, 1, () -> step(cast, tick + 1));
    }

    private static void end(Cast cast) {
        cast.over = true;
        CASTS.remove(cast.player.getUUID(), cast);
    }

    /** They put it away, dropped it, died or left: what is still in the air is gone. */
    private static void breakOff(Cast cast) {
        boolean flying = cast.flying;
        cast.flying = false;
        end(cast);
        if (flying && cast.weapon.is(WeaponType.KATANA) && cast.player.isAlive() && cast.player.level() == cast.level) {
            cast.player.setDeltaMovement(Vec3.ZERO);                       // or the speed of the dash would carry them on, far in the air
            cast.player.hurtMarked = true;
        }
        if (flying && cast.weapon.is(WeaponType.SWORD)) SpiritMoveFx.crescentEnd(cast.level, cast.tag, cast.at, cast.dir, cast.seq);
        if (flying && cast.weapon.is(WeaponType.SPEAR)) SpiritMoveFx.lanceGone(cast.level, cast.tag, cast.at, cast.seq);
        tell(cast, CForgedMovePacket.OVER);
    }

    /** It came to nothing through no fault of theirs: they get it back. */
    private static void giveBack(Cast cast) {
        end(cast);
        if (cast.cost > 0) SoulCore.setSpiritualityQuietly(cast.player, SoulCore.getSpirituality(cast.player) + cast.cost);
        Cooldowns.reset(cast.player, KEY);
        HudTimer.hide(cast.player, KEY);
        refuse(cast.player, "no_room");
        tell(cast, CForgedMovePacket.OVER);
    }

    private static void tell(Cast cast, int phase) {
        PacketHandler.sendToTrackingAndSelf(new CForgedMovePacket(cast.player.getId(), cast.weapon.type().ordinal(), phase), cast.player);
    }

    private static boolean refuse(ServerPlayer player, String why, Object... with) {
        return CastCheck.refuse(player, Component.translatable(WORDS + why, with).withStyle(ChatFormatting.GRAY));
    }

    private static Component name(WeaponType type) { return Component.translatable("spirit_move.circle_of_inevitability." + type.id()); }

    /** What keeps them from their abilities, their artifacts or from striking keeps them from this too (as SealedArtifactItem.isLocked). */
    private static boolean locked(ServerPlayer player) {
        return Root.has(player, RootRestriction.ABILITIES) || Root.has(player, RootRestriction.USE_ITEMS) || Root.has(player, RootRestriction.ATTACK)
                || ArtifactLock.has(player) || AbilityLock.isLocked(player) || DeedBans.forbids(player, Deeds.ABILITY) || Slumber.isAsleep(player);
    }

    /** No charge of a spear that is not there, no parry in the middle of a move. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onSignatureMoveUse(PlayerInteractEvent.RightClickItem event) {
        return event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND && busy(player);
    }

    // =========================
    // Dagger: Shadow Step
    // =========================

    private static boolean shadowStep(Cast c, int tick) {
        ServerPlayer player = c.player;
        if (tick == 0) {
            c.target = Spells.aimEnemy(player, c.level, STEP_RANGE);
            if (c.target == null) return refuse(player, "no_target");
            if (player.isPassenger() || Teleport.isStopped(player) || !Teleport.canGo(player)) return refuse(player, "held");
            return behind(player, c.level, c.target) != null || refuse(player, "no_room");
        }
        if (tick < STEP_AT) return true;
        Vec3 from = player.position();
        Vec3 spot = c.target.isAlive() && c.target.level() == c.level ? behind(player, c.level, c.target) : null;      // (it moved meanwhile)
        if (spot == null || !Teleport.of(player).fallGuard(40).go(c.level, spot)) {
            giveBack(c);
            return false;
        }
        Spells.faceNow(player, c.target.getBoundingBox().getCenter());
        player.forceSetRotation(player.getYRot(), false, player.getXRot(), false);       // their own game decides where they look: tell it
        SpiritWeapons.nextFromBehind(player, STEP_FROM_BEHIND);
        SpiritMoveFx.shadowStep(c.level, player, from, player.position(), c.target, c.seq);
        return false;
    }

    /** Where to come out: at its back, else a little round it, else at its sides. On the ground, or in the air when it is there itself. Null: no room. */
    private static @Nullable Vec3 behind(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        Vec3 back = Vec3.directionFromRotation(0, target.yBodyRot).scale(-1), feet = target.position(), middle = target.getBoundingBox().getCenter();
        double away = target.getBbWidth() / 2 + STEP_GAP;
        boolean flies = !EdgeGuard.groundWithin(sl, BlockPos.containing(feet), 2);
        for (double turn : new double[]{0, 30, -30, 60, -60, 90, -90})
            for (double up : new double[]{0, .5, -.5, 1, -1, -2}) {
                Vec3 spot = feet.add(Spells.turned(back, turn).scale(away)).add(0, up, 0);
                if (!Teleport.fits(player, sl, spot) || !SafeSpots.landingSafe(sl, spot)) continue;
                if (!flies && !EdgeGuard.groundWithin(sl, BlockPos.containing(spot), up == 0 ? 1 : 0)) continue;
                if (Spells.clearLine(player, sl, middle, spot.add(0, 1, 0))) return spot;
            }
        return null;
    }

    // =========================
    // Sword: Crescent
    // =========================

    private static boolean crescent(Cast c, int tick) {
        if (tick < CRESCENT_AT) return true;
        if (tick == CRESCENT_AT) {
            c.dir = c.player.getLookAngle().normalize();
            c.at = chest(c.player);
            c.flying = true;
            SpiritMoveFx.crescentStart(c.level, c.player, c.at, c.dir, c.seq, c.tag);
            return true;
        }
        int flown = tick - CRESCENT_AT;
        Vec3 wanted = c.at.add(c.dir), next = untilWall(c, wanted);
        boolean wall = next != wanted;
        for (LivingEntity one : Spells.enemiesOnLine(c.player, c.level, c.at, next, CRESCENT_WIDTH / 2))
            if (!c.struck.contains(one) && crosses(one.getBoundingBox(), c.at, next, c.dir, c.player) && visible(c, c.at, one)) {
                c.struck.add(one);
                c.strike(one, CRESCENT_SHARE);
            }
        c.at = next;
        SpiritMoveFx.crescentAt(c.level, c.tag, c.at, c.dir, c.seq, flown);
        if (!wall && flown < CRESCENT_FLIES) return true;
        c.flying = false;
        SpiritMoveFx.crescentEnd(c.level, c.tag, c.at, c.dir, c.seq);
        return false;
    }

    /** Whether the flat blade between two points goes through this body: looked at along lines side by side, a quarter of a block apart. */
    private static boolean crosses(AABB body, Vec3 from, Vec3 to, Vec3 dir, ServerPlayer player) {
        Vec3 side = dir.cross(Spells.UP);
        side = side.lengthSqr() < 1.0E-4 ? Spells.rightOf(player) : side.normalize();
        Vec3 up = side.cross(dir).normalize();
        AABB grown = body.inflate(.125);
        double wide = CRESCENT_WIDTH / 2 - .125, high = CRESCENT_HEIGHT / 2 - .125;
        for (double x = -wide; x <= wide + .01; x += .235)
            for (double y = -high; y <= high + .01; y += .2375) {
                Vec3 by = side.scale(x).add(up.scale(y)), a = from.add(by), b = to.add(by);
                if (grown.contains(a) || grown.clip(a, b).isPresent()) return true;
            }
        return false;
    }

    // =========================
    // Rapier: Thousand Points
    // =========================

    private static boolean thousandPoints(Cast c, int tick) {
        double reach = AttackChains.reach(c.player, c.weapon.type());
        if (tick == 0) {
            c.target = Spells.aimEnemy(c.player, c.level, reach + POINTS_AIM);
            return c.target != null || refuse(c.player, "no_target");
        }
        for (int i = 0; i < POINTS_AT.length; i++) {
            if (POINTS_AT[i] != tick) continue;
            LivingEntity target = c.target;
            Vec3 eye = c.player.getEyePosition();
            if (!target.isAlive() || target.level() != c.level || Spells.distanceToBody(target, eye) > reach + POINTS_LEEWAY
                    || !AttackChains.seen(c.player, c.level, eye, target)) break;
            Vec3 toIt = target.getBoundingBox().getCenter().subtract(eye);
            if (toIt.lengthSqr() > 1 && toIt.normalize().dot(c.player.getLookAngle()) < Math.cos(Math.toRadians(POINTS_ANGLE))) break;
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 15, 1), c.player);
            Vec3 moving = target.getDeltaMovement();
            SpiritMoveFx.thousandPoint(c.level, c.player, target, i, c.seq);
            c.strike(target, POINTS_SHARE[i]);
            if (i < POINTS_AT.length - 1) {                              // only the last one pushes, or the first ones would push it off the point
                target.setDeltaMovement(moving);
                target.hurtMarked = true;
            }
        }
        return tick < POINTS_AT[POINTS_AT.length - 1];
    }

    // =========================
    // Katana: Severing Line
    // =========================

    /** Blocks between two looks along the way. */
    private static final double PACE = .25;

    private static boolean severingLine(Cast c, int tick) {
        ServerPlayer player = c.player;
        int steps = SEVER_TO - SEVER_FROM;
        if (tick == 0) return !player.isPassenger() && !Root.has(player, RootRestriction.MOVE) || refuse(player, "held");
        if (tick < SEVER_FROM) return true;
        if (tick == SEVER_FROM) {
            c.dir = Spells.flatLook(player);
            c.at = player.position();
            c.path = way(player, c.level, c.dir);
            c.flying = true;
            FallGuard.protect(player, 40);
            SpiritMoveFx.severDash(c.level, player, c.at, c.path.get(c.path.size() - 1), c.seq);
        }
        if (tick < SEVER_TO) {
            // the same speed every tick, whatever the server thinks where they are: their own game moves them, a little later than here
            int i = tick - SEVER_FROM, last = c.path.size() - 1;
            Vec3 from = c.path.get(last * i / steps), to = c.path.get(last * (i + 1) / steps);
            double top = to.y;
            for (int p = last * i / steps; p <= last * (i + 1) / steps; p++) top = Math.max(top, c.path.get(p).y);
            double rise = top > from.y ? top - from.y + .02 : Math.max(to.y - from.y, -.6);
            double along = last * PACE / steps;
            player.setDeltaMovement(c.dir.x * along, rise, c.dir.z * along);          // (up comes before forward when a body moves: over the step)
            player.hurtMarked = true;
            player.fallDistance = 0;
            return true;
        }
        if (tick == SEVER_TO) {
            c.flying = false;
            player.setDeltaMovement(c.dir.x * .05, Math.min(0, player.getDeltaMovement().y), c.dir.z * .05);
            player.hurtMarked = true;
            player.fallDistance = 0;
        }
        if (tick < SEVER_CUT) return true;
        // as far along the way as they really got
        double got = player.position().subtract(c.at).dot(c.dir) + PACE;
        Set<LivingEntity> line = new LinkedHashSet<>();
        for (int p = 0; p < c.path.size() && (p == 0 || p * PACE <= got); p += 2) {
            Vec3 middle = c.path.get(p).add(0, player.getBbHeight() / 2, 0);
            for (LivingEntity one : Spells.enemiesAround(player, c.level, middle, SEVER_WIDTH)) if (visible(c, middle, one)) line.add(one);
        }
        for (LivingEntity one : line) {
            SpiritMoveFx.severCut(c.level, one, c.dir, c.seq);
            c.strike(one, SEVER_SHARE);
        }
        return false;
    }

    /**
     * The way of the dash, a spot for the feet every PACE blocks, the first one where they stand: up steps of a block and down any slope, to a wall
     * or to the edge of lava or a drop too deep. Somebody in the air flies level.
     */
    private static List<Vec3> way(ServerPlayer player, ServerLevel sl, Vec3 dir) {
        List<Vec3> way = new ArrayList<>();
        Vec3 at = player.position();
        way.add(at);
        boolean air = !EdgeGuard.groundWithin(sl, BlockPos.containing(at.add(0, .01, 0)), 1);
        for (int i = 1; i <= SEVER_LENGTH / PACE; i++) {
            Vec3 next = null;
            for (double up = 0; up <= 1 && next == null; up += PACE) {
                Vec3 spot = at.add(dir.x * PACE, up, dir.z * PACE);
                if (Teleport.fits(player, sl, spot)) next = spot;
            }
            if (next == null) break;
            if (!air) {
                double down = 0;
                while (down <= SEVER_DEEPEST && Teleport.fits(player, sl, next.add(0, -down - PACE, 0))) down += PACE;
                if (down > SEVER_DEEPEST) break;
                next = next.add(0, -down, 0);
            }
            if (sl.getFluidState(BlockPos.containing(next)).is(FluidTags.LAVA)) break;
            way.add(next);
            at = next;
        }
        return way;
    }

    // =========================
    // Scythe: Reaping
    // =========================

    private static boolean reaping(Cast c, int tick) {
        ServerPlayer player = c.player;
        if (tick == REAP_FROM) {
            Vec3 middle = player.getBoundingBox().getCenter();
            List<LivingEntity> around = Spells.enemiesAround(player, c.level, middle, REAP_RADIUS);
            around.removeIf(one -> !visible(c, middle, one));
            SpiritMoveFx.reapPull(c.level, player, around, REAP_TO - REAP_FROM, c.seq);
            for (LivingEntity one : around) {
                if (Spells.cannotBeMoved(one) || one.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) continue;
                Deeds.thrown(one, Deeds.THROWN);
                Vec3 out = one.position().subtract(player.position()).multiply(1, 0, 1);
                if (out.length() <= REAP_NEAR) continue;
                Vec3 to = out.normalize().scale(REAP_NEAR);
                Reel.in(one, () -> c.over || !c.holds() ? null : player.position().add(to)).speed(REAP_SPEED).stopAt(.3).lasts(REAP_TO - REAP_FROM).start(c.level);
            }
        }
        if (tick < REAP_CUT) return true;
        SpiritMoveFx.reapSweep(c.level, player, c.seq);
        Vec3 eye = player.getEyePosition();
        for (LivingEntity one : Spells.enemiesAround(player, c.level, eye, AttackChains.reach(player, c.weapon.type()) + REAP_LEEWAY))
            if (AttackChains.seen(player, c.level, eye, one)) c.strike(one, REAP_SHARE);
        return false;
    }

    // =========================
    // Spear: Returning Lance
    // =========================

    private static boolean returningLance(Cast c, int tick) {
        ServerPlayer player = c.player;
        if (tick < LANCE_AT) return true;
        if (tick == LANCE_AT) {
            c.at = Spells.clearStart(player, c.level, player.getEyePosition().add(Spells.rightOf(player).scale(.35)).add(0, -.15, 0));
            // to the far end of the look, not to the first enemy on it (Spells.aimFrom): it flies on through them
            Vec3 aim = Spells.aimPoint(player, c.level, LANCE_RANGE).subtract(c.at);
            c.dir = aim.lengthSqr() < 9 ? player.getLookAngle().normalize() : aim.normalize();
            c.flying = true;
            SpiritMoveFx.lanceThrow(c.level, player, player.getMainHandItem(), c.at, c.dir, c.seq, c.tag);
            return true;
        }
        if (!c.returning) {
            Vec3 wanted = c.at.add(c.dir.scale(LANCE_SPEED)), next = untilWall(c, wanted);
            pierce(c, next, LANCE_OUT);
            c.at = next;
            c.flown += LANCE_SPEED;
            SpiritMoveFx.lanceAt(c.level, c.tag, c.at, c.dir, c.seq, false);
            if (next != wanted || c.flown >= LANCE_RANGE) {
                c.returning = true;
                c.struck.clear();
            }
            return true;
        }
        Vec3 hand = chest(player), home = hand.subtract(c.at);          // home it flies through anything
        boolean here = home.length() <= LANCE_SPEED || ++c.backTicks >= LANCE_BACK_TICKS;
        if (home.lengthSqr() > 1.0E-4) c.dir = home.normalize();
        if (home.length() <= LANCE_SPEED || !here) {
            Vec3 next = here ? hand : c.at.add(c.dir.scale(LANCE_SPEED));
            pierce(c, next, LANCE_BACK);
            c.at = next;
        }
        if (!here) {
            SpiritMoveFx.lanceAt(c.level, c.tag, c.at, c.dir, c.seq, true);
            return true;
        }
        c.flying = false;
        SpiritMoveFx.lanceCaught(c.level, player, c.tag, c.seq);
        tell(c, CForgedMovePacket.LANCE_BACK);
        return false;
    }

    private static void pierce(Cast c, Vec3 to, float share) {
        for (LivingEntity one : Spells.enemiesOnLine(c.player, c.level, c.at, to, LANCE_WIDTH))
            if (c.struck.add(one) && c.strike(one, share)) SpiritMoveFx.lanceHit(c.level, one, c.dir, c.seq);
    }

    // =========================
    // Shared
    // =========================

    private static Vec3 chest(ServerPlayer player) { return player.position().add(0, player.getBbHeight() * .65, 0); }

    /** 'to', or (another Vec3) just before the block that is in the way there. */
    private static Vec3 untilWall(Cast c, Vec3 to) {
        BlockHitResult hit = c.level.clip(new ClipContext(c.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, c.player));
        return hit.getType() == HitResult.Type.MISS ? to : hit.getLocation().subtract(c.dir.scale(.05));
    }

    private static boolean visible(Cast c, Vec3 from, LivingEntity one) { return AttackChains.seen(c.player, c.level, from, one); }
}
