package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.ArtifactLock;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Open or Close Everything: the whole world, for one minute. Nobody else's word about what is open counts meanwhile. */
final class Everything {

    static final int LASTS = 1200, NEAR = 8, SCAN = 40;
    static final double AROUND = 64;

    private record State(LivingEntity owner, boolean open, long until) {}

    private static final Map<Level, State> WORLDS = new HashMap<>();
    /** The ability shut away in each enemy, until when. */
    private record Away(String key, long until) {}
    private static final Map<UUID, Away> AWAY = new HashMap<>();
    private static final String CHOSEN = "door_everything";

    private Everything() {}

    static void init() {
        net.lukario.circleofinevitability.menu.AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            if (wanted == null || !isAway(player, wanted.name())) return wanted;
            Spells.tell(player, Component.literal(wanted.name() + " is shut away."));
            return null;
        });
        // Open: the downsides of what enemies carry break out
        net.lukario.circleofinevitability.item.artifacts.Suppression.addOutbreak(player -> at(player.level()) instanceof State state && state.open && Spells.isEnemy(state.owner, player) ? 2 : 1);
        Teleport.addStop(one -> {
            State state = at(one.level());
            return state != null && !state.open && !isSide(state, one);
        });
    }

    private static @Nullable State at(Level level) {
        State state = WORLDS.isEmpty() ? null : WORLDS.get(level);
        return state == null || state.until <= level.getGameTime() ? null : state;
    }

    static boolean opens(Level level) {
        State state = at(level);
        return state != null && state.open;
    }

    /** Works of whoever has closed everything cannot be broken. */
    static boolean shutBy(LivingEntity owner) {
        State state = at(owner.level());
        return state != null && !state.open && state.owner == owner;
    }

    private static boolean isSide(State state, Entity who) { return who == state.owner || who instanceof LivingEntity one && Spells.isFriend(state.owner, one); }

    /** Nobody but that side may use this now. */
    static boolean refuses(ServerLevel sl, BlockPos pos, Entity who) {
        State state = at(sl);
        if (state == null || Openables.at(sl, pos, 0) == null) return false;
        if (state.open) return sl.getBlockState(pos).hasProperty(BlockStateProperties.OPEN) && sl.getBlockState(pos).getValue(BlockStateProperties.OPEN)
                && "door".equals(Openables.at(sl, pos, 0).id());                    // it cannot be shut
        return !isSide(state, who);
    }

    static boolean closes(ServerPlayer player) { return player.getPersistentData().getBooleanOr(CHOSEN, false); }

    static void choose(ServerPlayer player) {
        net.lukario.circleofinevitability.menu.AbilityList.create("door_everything").title("The whole world, for one minute").hint("The key does it")
                .row(DoorPathway.icon("open_everything"), "Open Everything", "").description("Every door, chest and portal stands open. Every cage, dome, root and silence of others falls. No ban holds anybody. All seven locks spring open in every enemy within 64 blocks.").marked(!closes(player))
                .row(DoorPathway.icon("close_everything"), "Close Everything", "").description("Everything is shut, and only your side gets it open, teleports or uses a sealed artifact. The last ability each enemy used is shut away for the minute.").marked(closes(player))
                .onPick((you, picks) -> { if (!picks.isEmpty()) you.getPersistentData().putBoolean(CHOSEN, picks.getFirst() == 1); }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        boolean open = !closes(player);
        State now = at(sl);
        if (now != null && now.owner != player && !DoorPathway.isDoor(player, 0)) return AbilityWheel.Result.REFUSED;
        if (open) DoorsFx.openEverything(Eyes.all(sl), player);
        else DoorsFx.closeEverything(Eyes.all(sl), player);
        net.lukario.circleofinevitability.combat.Later.run(sl, open ? DoorsFx.EVERYTHING_OPEN : DoorsFx.EVERYTHING_SHUT, () -> begins(player, sl, open));
        return AbilityWheel.Result.DONE;
    }

    static void begins(ServerPlayer player, ServerLevel sl, boolean open) {
        WORLDS.put(sl, new State(player, open, sl.getGameTime() + LASTS));
        for (ServerPlayer one : sl.players()) {
            one.sendOverlayMessage(Component.literal(open ? "Everything stands open." : "Everything is shut."));
            around(sl, one.blockPosition(), SCAN, 12, open);
        }
        if (open) for (Works.Work one : Works.all(sl, owner -> owner != player && !Spells.isFriend(player, owner))) one.endWork();
        else Zone.lengthenNear(sl, player.position(), 4096, owner -> owner == player, 2);
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), AROUND)) {
            if (open) DoorLocks.openAll(player, enemy);
            else {
                Casts.Cast last = Casts.last(enemy);
                if (last != null && enemy instanceof ServerPlayer) {
                    AWAY.put(enemy.getUUID(), new Away(last.name(), sl.getGameTime() + LASTS));
                    Spells.tell(enemy, Component.literal(last.name() + " is shut away from you."));
                } else if (last != null) AbilityLock.apply(enemy, LASTS);        // a creature has few: all of them
            }
        }
    }

    /** This ability of theirs is shut away. */
    static boolean isAway(LivingEntity who, String name) {
        Away away = AWAY.isEmpty() ? null : AWAY.get(who.getUUID());
        return away != null && away.until > who.level().getGameTime() && away.key.equals(name);
    }

    static void tick(ServerLevel sl) {
        State state = at(sl);
        if (state == null || sl.getGameTime() % 10 != 0) return;
        for (ServerPlayer one : sl.players()) {
            around(sl, one.blockPosition(), NEAR, 4, state.open);
            boolean side = isSide(state, one);
            if (state.open && side) {
                Unbound.free(one, 20, true);
                Silence.lift(one);
            }
            if (!state.open && !side) ArtifactLock.apply(one, 20);
        }
    }

    /** Doors, hatches and gates near here swing open or shut. */
    static void around(ServerLevel sl, BlockPos middle, int wide, int high, boolean open) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-wide, -high, -wide), middle.offset(wide, high, wide))) {
            if (!sl.isLoaded(pos) || !sl.getBlockState(pos).hasProperty(BlockStateProperties.OPEN)) continue;
            Openables.Thing thing = Openables.at(sl, pos, 9);
            if (thing != null && thing.id().equals("door")) Openables.swing(sl, pos.immutable(), open);
        }
    }

    static void stops() {
        WORLDS.clear();
        AWAY.clear();
    }
}
