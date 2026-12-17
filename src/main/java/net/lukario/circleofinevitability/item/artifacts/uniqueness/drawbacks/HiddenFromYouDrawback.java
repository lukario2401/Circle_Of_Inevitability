package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.network.CConcealPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

import java.util.Comparator;

/**
 * Hidden From You: the darkness turns on its wielder. Now and then ('chance' a second, by mode) a hostile mob within
 * 'radius' (one that is hunting them first) vanishes from their eyes only, for 'ticks': it is not drawn on their screen
 * (the same client side as status/Concealment), though it is still there, can still hit them and can still be hit.
 * Everyone else sees it. Only one mob at a time.
 */
public final class HiddenFromYouDrawback implements UniquenessDrawback {
    static final String ID = "hidden_from_you_id", UNTIL = "hidden_from_you_until";
    /** The client forgets a hiding after 30 ticks without a reminder (ClientConcealment), so each reminder covers this. */
    private static final int REMIND = 30;

    private final float[] chance;
    private final double radius;
    private final int ticks;

    public HiddenFromYouDrawback(float[] chance, double radius, int ticks) {
        this.chance = chance;
        this.radius = radius;
        this.ticks = ticks;
    }

    @Override
    public Component describe() {
        return Component.literal("Hidden From You: now and then a hostile mob near you vanishes from your eyes alone for "
                + ticks / 20 + " s. It is still there, and it can still hit you.");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        CompoundTag state = w.state();
        long now = w.level().getGameTime();
        int id = state.getIntOr(ID, -1);
        if (id >= 0) {                                            // one is hidden from them now: remind, or show it again
            Entity mob = w.level().getEntity(id);
            Timers.Holder timer = Timers.of(state, now);
            if (mob == null || !mob.isAlive() || !timer.active(UNTIL) || !w.suffering()) {
                if (mob == null || !Concealment.isHidden(mob)) PacketHandler.sendToPlayer(new CConcealPacket(id, 0), player);
                state.remove(ID);
                timer.clear(UNTIL);
            } else {
                PacketHandler.sendToPlayer(new CConcealPacket(id, Math.min(REMIND, timer.left(UNTIL))), player);
            }
            return;
        }
        if (!w.suffering() || !w.roll(w.at(chance)) || !UniquenessItem.bites(this, w)) return;
        Mob mob = Spells.enemiesAround(player, w.level(), player.position(), radius).stream()
                .filter(e -> e instanceof Mob && e instanceof Enemy && !Spells.isBoss(e)).map(e -> (Mob) e)
                .min(Comparator.<Mob>comparingInt(m -> m.getTarget() == player ? 0 : 1)
                        .thenComparingDouble(player::distanceToSqr).thenComparingInt(Entity::getId))
                .orElse(null);
        if (mob == null) return;
        state.putInt(ID, mob.getId());
        Timers.of(state, now).start(UNTIL, ticks);
        PacketHandler.sendToPlayer(new CConcealPacket(mob.getId(), Math.min(REMIND, ticks)), player);
        w.reveal(this);
    }
}
