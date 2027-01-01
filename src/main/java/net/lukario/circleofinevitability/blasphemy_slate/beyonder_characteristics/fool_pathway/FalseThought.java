package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.Illusions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * False Thought: what somebody takes for their own thought. One more: its words in FoolingFx.Thought, and one think(...) below: what a creature does (again and again
 * as long as it thinks so) and what a player gets.
 */
final class FalseThought {

    static final double REACH = 24, AROUND = 8, SEES = 32;
    static final int TICKS = 200, DAY = 24000, AGAIN = 200, STAYS = 24000;

    interface Does { void does(LivingEntity you, LivingEntity who, ServerLevel sl); }
    record Thinks(String creature, String player, Does mob, Does human) {}

    static final Map<FoolingFx.Thought, Thinks> THOUGHTS = new EnumMap<>(FoolingFx.Thought.class);
    private record Thinking(FoolingFx.Thought thought, LivingEntity you, LivingEntity who, long until) {}
    private static final Map<UUID, Thinking> ON = new HashMap<>();
    private record Laid(FoolingFx.Thought thought, LivingEntity you, ServerLevel sl, long until) {}
    private static final Map<BlockPos, Laid> LAID = new HashMap<>();
    /** Whose hands are empty: they can use nothing. */
    private static final Until EMPTY = new Until();

    static {
        think(FoolingFx.Thought.ALREADY_DEAD, "It lets go of you for 10 seconds and looks for somebody else", "You are gone from their screen for 5 seconds, and the chat says how you died", (you, who, sl) -> {
            LoseTrack.forget((Mob) who, you);
            Forgotten.apply((Mob) who, you, 200);
        }, (you, who, sl) -> {
            ((ServerPlayer) who).sendSystemMessage(Component.literal(you.getName().getString() + " fell out of the world"));
            gone((ServerPlayer) who, you, 100);
        });
        think(FoolingFx.Thought.TRAITOR, "It strikes whoever of its own kind stands nearest", "For 5 seconds their friends look like you", (you, who, sl) -> {
            LivingEntity other = Spells.nearest(sl.getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(16), one -> one != who && one.isAlive() && one.getType() == who.getType()), who);
            if (other == null) other = FoolPathway.nextTo(you, who, sl, 16);
            if (other != null) Taunt.apply(who, other, 160);
        }, (you, who, sl) -> { for (ServerPlayer friend : sl.players()) if (friend != who && friend != you && Spells.isFriend(who, friend) && friend.distanceTo(who) < 48) FoolingFx.image(Eyes.only((ServerPlayer) who), friend.position(), friend.getYRot(), 1, 100, FoolPathway.tag("traitor", friend)); });
        think(FoolingFx.Thought.BEHIND_ME, "It turns around for 2 seconds", "Steps and breathing right behind them", (you, who, sl) -> {
            Vec3 behind = who.position().subtract(Spells.flatLook(who).scale(4));
            Later.repeat(sl, 1, FoolPathway.great(who) ? 20 : 40, tick -> {
                if (!who.isAlive()) return false;
                Spells.faceNow(who, behind.add(0, 1.5, 0));
                ((Mob) who).getNavigation().stop();
                return true;
            });
            LoseTrack.forget((Mob) who, you);
        }, (you, who, sl) -> Illusions.footsteps((ServerPlayer) who, 6));
        think(FoolingFx.Thought.EMPTY_HANDS, "It puts its weapon away", "For 2 seconds they can neither see nor use what they are holding", (you, who, sl) -> Disarm.apply(who, 200), (you, who, sl) -> {
            who.stopUsingItem();
            EMPTY.set(who, 40);
            FoolHud.veil((ServerPlayer) who, FoolHud.Veil.values()[0], 40);
        });
        think(FoolingFx.Thought.SAVE_MYSELF, "It runs, 24 blocks at least", "Their health bar shows half a heart for 5 seconds", (you, who, sl) -> Fear.apply(who, you, 160), (you, who, sl) -> {
            ServerPlayer player = (ServerPlayer) who;
            Later.repeat(sl, 4, 100, tick -> {
                if (!player.isAlive()) return false;
                player.connection.send(new ClientboundSetHealthPacket(tick >= 96 ? player.getHealth() : 1, player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()));
                return true;
            }, () -> { if (player.isAlive()) player.connection.send(new ClientboundSetHealthPacket(player.getHealth(), player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel())); });
        });
        think(FoolingFx.Thought.HAVE_WON, "It stops fighting and celebrates", "They see your body and your things on the ground, and pick up paper", (you, who, sl) -> {
            LoseTrack.forget((Mob) who, you);
            int ticks = FoolPathway.holdFor(who, "have_won", FoolPathway.great(who) ? 40 : 80);
            if (ticks > 0) Root.applyOwned(who, "fool_have_won", ticks, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK));
            Later.repeat(sl, 10, Math.max(10, ticks), tick -> {
                if (!who.isAlive()) return false;
                who.setDeltaMovement(who.getDeltaMovement().x, .3, who.getDeltaMovement().z);
                who.hurtMarked = true;
                return true;
            });
        }, (you, who, sl) -> {
            gone((ServerPlayer) who, you, 60);
            ItemEntity paper = new ItemEntity(sl, you.getX(), you.getY() + .3, you.getZ(), new ItemStack(Items.PAPER, 3));
            sl.addFreshEntity(paper);
        });
    }

    private FalseThought() {}

    static void init() {}

    private static void think(FoolingFx.Thought thought, String creature, String player, Does mob, Does human) { THOUGHTS.put(thought, new Thinks(creature, player, mob, human)); }

    /** Somebody is not on this one's screen for a while. */
    private static void gone(ServerPlayer who, LivingEntity you, int ticks) {
        who.connection.send(new ClientboundRemoveEntitiesPacket(you.getId()));
        Later.run((ServerLevel) who.level(), ticks, () -> {
            if (!who.isAlive() || !you.isAlive() || you.level() != who.level()) return;
            ((ServerLevel) you.level()).getChunkSource().removeEntity(you);
            ((ServerLevel) you.level()).getChunkSource().addEntity(you);
        });
    }

    static void choose(ServerPlayer player) {
        String chosen = Kept.chosen(player, "false_thought", "already_dead");
        AbilityList list = AbilityList.create("fool_thoughts").title("Let them think").hint("It works on whoever has an eye closed");
        for (FoolingFx.Thought one : FoolingFx.Thought.values()) {
            Thinks says = THOUGHTS.get(one);
            list.row(FoolPathway.icon("thought_" + one.id), one.words, "").description("A creature: " + says.creature + ".\nA player: " + says.player + ".").marked(one.id.equals(chosen));
        }
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            Kept.choose(you, "false_thought", FoolingFx.Thought.values()[picks.getFirst()].id);
            FoolPathway.fire(you, "false_thought");
        }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        FoolingFx.Thought thought = FoolingFx.Thought.ALREADY_DEAD;
        for (FoolingFx.Thought one : FoolingFx.Thought.values()) if (one.id.equals(Kept.chosen(player, "false_thought", "already_dead"))) thought = one;
        double reach = FoolPathway.grownReach(player, 4, REACH);
        LivingEntity target = Spells.aimEnemy(player, sl, reach);
        if (target == null && sequence <= 1 && player.pick(reach, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS) {
            LAID.put(hit.getBlockPos().immutable(), new Laid(thought, player, sl, sl.getGameTime() + STAYS));
            FoolingFx.hiddenLine(player, Vec3.atBottomCenterOf(hit.getBlockPos()), 1, 60, "fool_laid_" + hit.getBlockPos().asLong());
            return AbilityWheel.Result.DONE;
        }
        List<LivingEntity> all = new ArrayList<>();
        if (target != null) all.add(target);
        if (target != null && sequence <= 3) for (LivingEntity one : FoolPathway.foes(player, sl, target.position(), AROUND)) if (!all.contains(one)) all.add(one);
        if (sequence == 0) for (LivingEntity one : FoolPathway.foes(player, sl, player.position(), SEES)) if (!all.contains(one) && one.hasLineOfSight(player)) all.add(one);
        boolean one = false;
        for (LivingEntity who : all) if (FiveEyes.of(who, player) > 0) one |= thinks(player, who, thought);
        return one ? AbilityWheel.Result.DONE : FoolPathway.refuse(player, all.isEmpty() ? "Look at somebody" : "Their eyes are open: they would know that it is not theirs");
    }

    static boolean thinks(LivingEntity you, LivingEntity who, FoolingFx.Thought thought) {
        if (who instanceof Player && !Config.foolThoughtsFoolPlayers || !(who.level() instanceof ServerLevel sl)) return false;
        if (FoolMatchups.knowsThoughts(who)) {
            Spells.tell(you, net.minecraft.network.chat.Component.literal("They know which thoughts are their own"));
            return false;
        }
        FoolingFx.thought(Eyes.all(sl), who, thought, 60, FoolPathway.tag("thought", who));
        long until = sl.getGameTime() + (who instanceof Mob && FoolPathway.sequenceOf(you) <= 2 ? DAY : FoolPathway.grownTime(you, 4, TICKS));
        Thinking now = new Thinking(thought, you, who, until);
        ON.put(who.getUUID(), now);
        Later.run(sl, FoolingFx.THOUGHT_IN, () -> { if (ON.get(who.getUUID()) == now) does(now); });
        return true;
    }

    /** They do what it says, and that closes an eye. */
    private static void does(Thinking one) {
        if (!one.who.isAlive() || !(one.who.level() instanceof ServerLevel sl)) return;
        Thinks what = THOUGHTS.get(one.thought);
        if (one.who instanceof ServerPlayer) what.human.does(one.you, one.who, sl);
        else if (one.who instanceof Mob) what.mob.does(one.you, one.who, sl);
        FiveEyes.fallsFor(one.you, one.who, "thought");
    }

    static void tick(MinecraftServer server, long time) {
        if (!LAID.isEmpty() && time % 5 == 0) for (var laid : List.copyOf(LAID.entrySet())) {
            Laid one = laid.getValue();
            if (one.until < one.sl.getGameTime() || !one.you.isAlive()) LAID.remove(laid.getKey());
            else for (LivingEntity who : one.sl.getEntitiesOfClass(LivingEntity.class, new AABB(laid.getKey()).inflate(.3), who -> Spells.isEnemy(one.you, who))) touches(who, laid.getKey());
        }
        if (ON.isEmpty() || time % AGAIN != 0) return;
        for (Thinking one : List.copyOf(ON.values())) {
            if (!one.who.isAlive() || one.until <= one.who.level().getGameTime()) ON.remove(one.who.getUUID(), one);
            else if (one.who instanceof Mob && one.you.isAlive()) does(one);
        }
    }

    /** Whoever touches the thing thinks it, once. */
    static void touches(LivingEntity who, BlockPos what) {
        Laid laid = LAID.get(what);
        if (laid == null || laid.sl != who.level() || !Spells.isEnemy(laid.you, who)) return;
        LAID.remove(what);
        thinks(laid.you, who, laid.thought);
    }

    /** Another thought that is not theirs comes on top: both are gone. */
    static boolean cancels(LivingEntity who) { return ON.remove(who.getUUID()) != null; }

    static boolean handsAreEmpty(LivingEntity who) { return EMPTY.is(who); }

    static FoolingFx.@Nullable Thought thinksNow(LivingEntity who) { return ON.get(who.getUUID()) instanceof Thinking one ? one.thought : null; }

    static void forget(UUID who) {
        ON.remove(who);
        EMPTY.end(who);
    }

    static void stops() {
        ON.clear();
        LAID.clear();
        EMPTY.clear();
    }
}
