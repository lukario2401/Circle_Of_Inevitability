package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Parasite;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Small as a Bookmark: a flat piece of flesh that slips under doors, lies in a picture frame and travels in a pocket (status/Parasite carries you there). Whatever
 * you strike or cast makes you large again. From Sequence 0 on an enemy goes between the pages instead.
 */
final class Bookmark {

    static final int TICKS = 2400, BOOK = 100, LEAP = 40;
    static final double REACH = 16, SMALL = -.92;
    private static final String HOLD = "fool_in_a_frame";

    private static final class Is {
        long until;
        boolean pocket;
        @Nullable Entity frame;
    }

    private static final Map<UUID, Is> SMALLS = new HashMap<>();
    /** Fresh out of a pocket: the next blow does twice as much. */
    private static final Until LEAPT = new Until();

    static {
        Spells.addUnchoosableCheck((chooser, target) -> !SMALLS.isEmpty() && SMALLS.containsKey(target.getUUID()) && chooser != target && !(chooser != null && chooser.distanceTo(target) < 2));
        AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            if (wanted != null && is(player) && !wanted.key().equals("small_as_a_bookmark")) grows(player, true);
            return wanted;
        });
    }

    private Bookmark() {}

    static void init() {}

    static boolean is(LivingEntity who) { return SMALLS.containsKey(who.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (is(player)) {
            grows(player, true);
            return AbilityWheel.Result.FREE;
        }
        int sequence = FoolPathway.sequenceOf(player);
        LivingEntity enemy = sequence == 0 ? Spells.aimEnemy(player, sl, REACH) : null;
        if (enemy != null) {
            int ticks = FoolPathway.hold(player, enemy, "book", 0, BOOK);
            if (ticks == 0 || Spells.cannotBeMoved(enemy)) return FoolPathway.refuse(player, "The book will not shut on them now");
            String tag = FoolPathway.tag("book", enemy);
            Vec3 at = enemy.position();
            float yaw = enemy.yBodyRot, size = Math.max(1, enemy.getBbHeight() / 1.8f);
            FacesFx.bookShuts(Eyes.all(sl), enemy, ticks + FacesFx.BOOK_SHUT, tag);
            Later.run(sl, FacesFx.BOOK_SHUT, () -> {
                if (enemy.isAlive() && enemy.level() == sl) Exile.banish(enemy, ticks, null, (who, level) -> FacesFx.bookOpens(Eyes.all(level), at, yaw, size, tag));
            });
            return AbilityWheel.Result.DONE;
        }
        shrinks(player, sl, sequence);
        return AbilityWheel.Result.DONE;
    }

    private static void shrinks(ServerPlayer you, ServerLevel sl, int sequence) {
        TakeAFace.off(you, true);
        NoFace.ends(you);
        int ticks = sequence <= 1 ? Integer.MAX_VALUE / 2 : FoolPathway.grownTime(you, 3, TICKS);
        FacesFx.shrinks(Eyes.all(sl), you, ticks, FoolPathway.tag("bookmark", you));
        Is is = new Is();
        is.until = sl.getGameTime() + ticks;
        SMALLS.put(you.getUUID(), is);
        size(you, true);
        HiddenBody.hide(you, 40);
        for (Mob mob : LoseTrack.chasing(you, 48)) LoseTrack.forget(mob, you);
    }

    private static void size(LivingEntity you, boolean small) {
        Physique.keep(you, Attributes.SCALE, Physique.id("fool_bookmark"), SMALL, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, small);
        Physique.keep(you, Attributes.STEP_HEIGHT, Physique.id("fool_bookmark"), .5, AttributeModifier.Operation.ADD_VALUE, small);
    }

    /** A body again. 'shows': with the look of it. */
    static void grows(LivingEntity you, boolean shows) {
        Is is = SMALLS.remove(you.getUUID());
        if (is == null) return;
        if (is.pocket && you instanceof ServerPlayer player && Parasite.isInside(player)) {
            Parasite.leave(player, Parasite.End.LEFT);
            if (FoolPathway.sequenceOf(you) <= 2) LEAPT.set(you, LEAP);
        }
        size(you, false);
        HiddenBody.show(you);
        Root.removeOwned(you, HOLD);
        if (you instanceof ServerPlayer player) player.fudgePositionAfterSizeChange(player.getDimensions(player.getPose()).scale((float) (1 + SMALL)));
        if (you.level() instanceof ServerLevel sl) {
            if (is.frame != null) Eyes.all(sl).clear(is.frame.position(), FoolPathway.tag("in_frame", you));
            if (shows) FacesFx.growsBack(Eyes.all(sl), you, FoolPathway.tag("bookmark", you));
            else Eyes.all(sl).clear(you, FoolPathway.tag("bookmark", you));
        }
    }

    static void tick(ServerPlayer you, ServerLevel sl) {
        Is is = SMALLS.get(you.getUUID());
        if (is == null) return;
        if (sl.getGameTime() >= is.until || is.frame != null && is.frame.isRemoved() || is.pocket && !Parasite.isInside(you)) {
            grows(you, true);
            return;
        }
        if (is.pocket) return;
        if (you.tickCount % 10 == 0) HiddenBody.hide(you, 40);
        if (is.frame != null) return;
        // under a door, through a keyhole
        if (you.horizontalCollision && you.tickCount % 4 == 0 && Teleport.throughWall(you, sl, 1, .5) instanceof Teleport.WallPass pass && gap(sl, you, pass.exit())) Teleport.of(you).go(sl, pass.exit());
        // from Sequence 1 on: flat as a shadow on the wall
        if (FoolPathway.sequenceOf(you) <= 1 && you.horizontalCollision) {
            you.setDeltaMovement(you.getDeltaMovement().x, .2, you.getDeltaMovement().z);
            you.hurtMarked = true;
            you.fallDistance = 0;
            if (you.tickCount % 10 == 0) FacesFx.shadow(Eyes.all(sl), you.position().add(0, .5, 0), Spells.flatLook(you).scale(-1), 14, FoolPathway.tag("shadow", you));
        }
    }

    /** Only what has a gap: a door, a trapdoor, a gate, bars. Not a wall. */
    private static boolean gap(ServerLevel sl, ServerPlayer you, Vec3 exit) {
        for (double part = .1; part < 1; part += .2) {
            var pos = net.minecraft.core.BlockPos.containing(you.position().add(0, .05, 0).lerp(exit, part));
            var state = sl.getBlockState(pos);
            if (state.getCollisionShape(sl, pos).isEmpty()) continue;
            if (!(state.is(net.minecraft.tags.BlockTags.DOORS) || state.is(net.minecraft.tags.BlockTags.TRAPDOORS) || state.is(net.minecraft.tags.BlockTags.FENCE_GATES) || state.is(net.minecraft.tags.BlockTags.FENCES) || state.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock)) return false;
        }
        return true;
    }

    /** Small you, a hand on somebody or on a picture frame: into the pocket, into the frame. Or somebody picks you up. */
    static boolean touches(ServerPlayer hand, Entity target) {
        if (SMALLS.isEmpty() || !(hand.level() instanceof ServerLevel sl)) return false;
        if (target instanceof ServerPlayer small && is(small) && !is(hand)) return pocket(small, hand);
        if (!is(hand) || SMALLS.get(hand.getUUID()).pocket) return false;
        if (target instanceof LivingEntity carrier && !Guise.isFace(carrier)) return pocket(hand, carrier);
        if (!(target instanceof ItemFrame frame)) return false;
        Is is = SMALLS.get(hand.getUUID());
        is.frame = frame;
        Vec3 at = frame.position();
        hand.teleportTo(at.x, at.y - .1, at.z);
        Root.applyOwned(hand, HOLD, (int) Math.min(12000, is.until - sl.getGameTime()), Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
        FacesFx.bookmark(Eyes.all(sl), at, frame.getYRot(), (int) Math.min(12000, is.until - sl.getGameTime()), FoolPathway.tag("in_frame", hand));
        return true;
    }

    static boolean pocket(ServerPlayer small, LivingEntity carrier) {
        Is is = SMALLS.get(small.getUUID());
        if (is == null || is.pocket) return false;
        int ticks = (int) Math.max(1, Math.min(Integer.MAX_VALUE / 4, is.until - small.level().getGameTime()));
        is.pocket = true;
        if (Parasite.enter(small, carrier, ticks, POCKET)) {
            small.sendOverlayMessage(Component.literal("You lie in a pocket. Small as a Bookmark gets you out"));
            return true;
        }
        is.pocket = false;
        return false;
    }

    private static final Parasite.Hooks POCKET = new Parasite.Hooks() {
        @Override public boolean allowsKey(int key) { return key == 4; }
    };

    /** What you strike or cast makes you large again first. Twice as much, right out of a pocket. */
    static float strikes(LivingEntity you) {
        if (is(you)) grows(you, true);
        return LEAPT.end(you.getUUID()) ? 2 : 1;
    }

    static void forget(LivingEntity who) {
        grows(who, false);
        LEAPT.end(who.getUUID());
    }

    static void stops() {
        SMALLS.clear();
        LEAPT.clear();
    }
}
