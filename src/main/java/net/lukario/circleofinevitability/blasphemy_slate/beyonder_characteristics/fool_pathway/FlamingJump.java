package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Exile;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Flaming Jump: into one fire and out of another. */
final class FlamingJump {

    static final double STEPS = 4, FRIEND = 3, BRINGS = 3;
    static final int STAYS = 100, STRIKES = 60;
    static final float HARDER = 1.5f;
    private static final Map<UUID, Flames.Flame> PICKED = new HashMap<>();
    /** Out of the flame: the next blow does half as much again. */
    private static final Until STRIKE = new Until(), UNBURNT = new Until();

    private FlamingJump() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        double range = FoolGrowth.JUMP.at(sequence);
        if (sequence > 4 && !Flames.near(player, sl, STEPS)) return FoolPathway.refuse(player, "You need a fire to step into");
        Flames.Flame to = PICKED.remove(player.getUUID());
        if (to == null) to = Flames.aimed(player, sl, range);
        if (to == null && sequence <= 4 && sequence > 1) to = Flames.yours(player, sl, range);
        if (to == null && sequence <= 1) {
            choose(player);
            return AbilityWheel.Result.FREE;
        }
        if (to == null) return FoolPathway.refuse(player, "Look at a fire");
        jumps(player, sl, to, sequence);
        return AbilityWheel.Result.DONE;
    }

    /** Every flame you have ever seen, and at Sequence 0 also those that have gone out. */
    private static void choose(ServerPlayer player) {
        List<Flames.Flame> all = new ArrayList<>(Flames.remembered(player));
        if (FoolPathway.sequenceOf(player) > 0) all.removeIf(one -> one.sl() != player.level() || one.sl().isLoaded(one.pos()) && !Flames.burns(one.sl().getBlockState(one.pos())));
        if (all.isEmpty()) {
            player.sendOverlayMessage(Component.literal("Look at a fire"));
            return;
        }
        AbilityList list = AbilityList.create("fool_flames_seen").title("Out of which fire?");
        for (Flames.Flame one : all) list.row(FoolPathway.icon("flaming_jump"), one.pos().getX() + ", " + one.pos().getY() + ", " + one.pos().getZ(), one.sl() == player.level() ? Math.round(one.at().distanceTo(player.position())) + " blocks" : one.sl().dimension().identifier().getPath().replace('_', ' '));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            PICKED.put(you.getUUID(), all.get(picks.getFirst()));
            FoolPathway.fire(you, "flaming_jump");
        }).open(player);
    }

    static void jumps(ServerPlayer you, ServerLevel sl, Flames.Flame to, int sequence) {
        Eyes all = Eyes.all(sl);
        LivingEntity friend = sequence <= 5 ? Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(FRIEND), one -> one != you && Spells.isFriend(you, one)), you) : null;
        List<ItemEntity> things = sequence <= 3 ? sl.getEntitiesOfClass(ItemEntity.class, you.getBoundingBox().inflate(BRINGS)) : List.of();
        GraftFx.intoTheFlame(all, you);
        if (friend != null) GraftFx.intoTheFlame(all, friend);
        if (to.sl() == sl) GraftFx.flameWay(you, you.position(), to.at(), 20, FoolPathway.tag("flame_way", you));
        UNBURNT.set(you, 60);
        boolean stays = sequence <= 6 && you.isShiftKeyDown();
        Later.run(sl, GraftFx.FLAME_GONE, () -> {
            if (!you.isAlive()) return;
            Vec3 at = Teleport.standNear(you, to.sl(), to.one() != null && to.one().isAlive() ? to.one().position() : to.at(), 3);
            if (at == null) at = to.at();
            Vec3 spot = at;
            if (stays) {                                                                                 // nobody finds you in there
                UNBURNT.set(you, STAYS + 60);
                Exile.banish(you, STAYS, spot, (who, level) -> comes(you, level, sequence));
                Later.repeat(sl, 1, STAYS, tick -> {
                    if (tick > 10 && Exile.isExiled(you) && !you.isShiftKeyDown()) Exile.bringBack(you);
                    return Exile.isExiled(you);
                });
            } else if (Teleport.of(you).fallGuard(60).goTo(to.sl(), spot)) comes(you, to.sl(), sequence);
            if (friend != null && friend.isAlive() && Teleport.of(friend).fallGuard(60).goTo(to.sl(), spot)) {
                UNBURNT.set(friend, 60);
                GraftFx.outOfTheFlame(Eyes.all(to.sl()), friend);
            }
            if (to.sl() == sl) for (ItemEntity thing : things) if (thing.isAlive()) thing.setPos(spot.add(0, .3, 0));
        });
    }

    private static void comes(ServerPlayer you, ServerLevel sl, int sequence) {
        GraftFx.outOfTheFlame(Eyes.all(sl), you);
        you.clearFire();
        if (sequence <= 2) STRIKE.set(you, STRIKES);
    }

    /** No flame burns you while you do it. */
    static boolean unburnt(LivingEntity who) { return UNBURNT.is(who); }

    /** What the next blow out of the flame is worth, once. */
    static float strikes(LivingEntity you) { return STRIKE.is(you) && STRIKE.end(you.getUUID()) ? HARDER : 1; }

    /** Which flames you have seen (Sequence 1): the one you look at. */
    static void tick(ServerPlayer you, ServerLevel sl, long time) {
        if (time % 40 != 0 || FoolPathway.sequenceOf(you) > 1) return;
        Flames.Flame seen = Flames.aimed(you, sl, 30);
        if (seen != null && seen.one() == null) Flames.seen(you, sl, seen.pos());
    }

    static void forget(UUID who) {
        PICKED.remove(who);
        STRIKE.end(who);
        UNBURNT.end(who);
    }

    static void stops() {
        PICKED.clear();
        STRIKE.clear();
        UNBURNT.clear();
    }
}
