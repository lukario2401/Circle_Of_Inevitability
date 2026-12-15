package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.JusticiarCourt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

/**
 * The docket: from 'minLevel', every everySeconds[level] seconds the court names a Convict among the living within
 * 'radius' blocks (a monster if there is one). It stands Charged; the wielder has 'deadlineSeconds' to carry out the
 * sentence. Killed in time: the meter falls by 'reward'. Still alive at the deadline: the court turns on the wielder
 * (damage[level] nothing softens, Weakness II for 30 s, and the meter rises by 'penalty'). A Convict that dies by
 * another hand, or slips out of reach, closes the case with neither.
 */
public final class DocketDrawback implements UniquenessDrawback {
    private static final String CLOCK = "docket_clock", CONVICT = "docket_convict", DEADLINE = "docket_deadline";

    private final int minLevel;
    private final String levelName;
    private final int[] everySeconds;
    private final int deadlineSeconds;
    private final float[] damage;
    private final double penalty, reward, radius;

    public DocketDrawback(int minLevel, String levelName, int[] everySeconds, int deadlineSeconds, float[] damage,
                          double penalty, double reward, double radius) {
        this.minLevel = minLevel;
        this.levelName = levelName;
        this.everySeconds = everySeconds;
        this.deadlineSeconds = deadlineSeconds;
        this.damage = damage;
        this.penalty = penalty;
        this.reward = reward;
        this.radius = radius;
    }

    @Override
    public int minLevel() { return minLevel; }

    @Override
    public Component describe() {
        return Component.literal("The docket (from " + levelName + "): every " + everySeconds[minLevel] + " s or less a Convict is named near you. "
                + "Kill it within " + deadlineSeconds + " s (-" + (int) reward + " meter), or the court turns on you ("
                + damage[minLevel] + "+ damage, Weakness, +" + (int) penalty + " meter).");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        String timer = w.key("docket");
        if (!UniquenessItem.active(this, w)) {
            close(w);
            w.state().putInt(CLOCK, 0);
            return;
        }
        String convictId = w.state().getStringOr(CONVICT, "");
        if (convictId.isEmpty()) {
            int clock = w.state().getIntOr(CLOCK, 0) + 1;
            if (clock < w.at(everySeconds)) {
                w.state().putInt(CLOCK, clock);
                return;
            }
            LivingEntity convict = choose(w);
            if (convict == null) {
                w.state().putInt(CLOCK, clock - 5);                          // no one near: ask again in 5 s
                return;
            }
            w.state().putInt(CLOCK, 0);
            name(w, convict);
            return;
        }
        Entity found = w.level().getEntity(UUID.fromString(convictId));
        long left = w.state().getLongOr(DEADLINE, 0L) - w.level().getGameTime();
        if (!(found instanceof LivingEntity convict) || !convict.isAlive() || convict.distanceToSqr(player) > radius * radius * 4) {
            close(w);
            player.sendOverlayMessage(Component.literal("The case is closed without you.").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (left > 0) {
            HudTimer.show(player, timer, "Convict: " + convict.getName().getString(), (int) left, 0xF0D68C);
            return;
        }
        close(w);
        if (!UniquenessItem.bites(this, w)) return;
        w.reveal(this);
        float amount = w.at(damage);
        HandOfOrderFx.speak(w.level(), player, HandOfOrderFx.Word.VIOLATION);
        HandOfOrderFx.violation(w.level(), player, 3);
        w.uniqueness().addCorruption(player, penalty);
        Later.run(w.level(), 8, () -> {
            if (!player.isAlive()) return;
            player.invulnerableTime = 0;
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), amount);
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 30, 1));
            player.sendSystemMessage(Component.literal("The sentence went uncarried. The court finds against you.")
                    .withStyle(ChatFormatting.RED));
        });
    }

    /** A living thing near the wielder that is not theirs: a monster if there is one, else anything. */
    private LivingEntity choose(Wielder w) {
        ServerPlayer player = w.player();
        AABB box = player.getBoundingBox().inflate(radius);
        List<LivingEntity> near = w.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive()
                && !(e instanceof ArmorStand) && !(e instanceof Player) && !Spells.isFriend(player, e)
                && e.distanceToSqr(player) <= radius * radius);
        if (near.isEmpty()) return null;
        List<LivingEntity> monsters = near.stream().filter(e -> e instanceof Enemy).toList();
        List<LivingEntity> pool = monsters.isEmpty() ? near : monsters;
        return pool.get(player.getRandom().nextInt(pool.size()));
    }

    private void name(Wielder w, LivingEntity convict) {
        ServerPlayer player = w.player();
        int ticks = deadlineSeconds * 20;
        w.state().putString(CONVICT, convict.getUUID().toString());
        w.state().putLong(DEADLINE, w.level().getGameTime() + ticks);
        JusticiarCourt.charge(w.level(), player, convict, ticks);
        HandOfOrderFx.speak(w.level(), convict, HandOfOrderFx.Word.DEATH);
        HudTimer.show(player, w.key("docket"), "Convict: " + convict.getName().getString(), ticks, 0xF0D68C);
        player.sendSystemMessage(Component.literal("The docket names " + convict.getName().getString() + ". Carry out the sentence within "
                + deadlineSeconds + " seconds.").withStyle(ChatFormatting.GOLD));
    }

    private void close(Wielder w) {
        if (!w.state().getStringOr(CONVICT, "").isEmpty()) HudTimer.hide(w.player(), w.key("docket"));
        w.state().putString(CONVICT, "");
        w.state().putLong(DEADLINE, 0L);
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        if (!victim.getUUID().toString().equals(w.state().getStringOr(CONVICT, ""))) return;
        close(w);
        w.uniqueness().addCorruption(w.player(), -reward);
        w.player().sendOverlayMessage(Component.literal("Sentence carried out.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    @Override
    public void died(Wielder w) {
        close(w);
        w.state().putInt(CLOCK, 0);
    }
}
