package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.ShadowSoldier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Lawless: the wielder is a criminal. Iron golems within 'radius' blocks attack them and villagers flee from them; from
 * noTradeFrom villagers refuse to trade; from patrolFrom an illager patrol comes for them every patrolSeconds.
 */
public final class LawlessDrawback implements UniquenessDrawback {
    public static final String PATROL_AT = "lawless_patrol_at";
    private static final List<EntityType<? extends Mob>> PATROL = List.of(EntityTypes.VINDICATOR, EntityTypes.PILLAGER,
            EntityTypes.PILLAGER, EntityTypes.PILLAGER);

    private final int radius, noTradeFrom, patrolFrom, patrolSeconds;
    private final String noTradeName, patrolName;

    public LawlessDrawback(int radius, int noTradeFrom, String noTradeName, int patrolFrom, String patrolName, int patrolSeconds) {
        this.radius = radius;
        this.noTradeFrom = noTradeFrom;
        this.noTradeName = noTradeName;
        this.patrolFrom = patrolFrom;
        this.patrolName = patrolName;
        this.patrolSeconds = patrolSeconds;
    }

    @Override
    public Component describe() {
        return Component.literal("Lawless: iron golems attack you and villagers flee; at " + noTradeName
                + " no villager trades with you; at " + patrolName + " illager patrols hunt you.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w)) return;
        ServerPlayer player = w.player();
        if (w.level().getGameTime() / 20 % 2 == 0) {
            for (Mob mob : w.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius), Mob::isAlive)) {
                if (mob instanceof IronGolem golem && golem.getTarget() != player) golem.setTarget(player);
                else if (mob instanceof AbstractVillager villager && villager.distanceToSqr(player) < 64) {
                    Vec3 away = villager.position().subtract(player.position()).normalize().scale(6).add(villager.position());
                    villager.getNavigation().moveTo(away.x, away.y, away.z, .7);
                }
            }
        }
        if (w.corruptionLevel() < patrolFrom) return;
        long now = w.level().getGameTime();
        long at = w.state().getLongOr(PATROL_AT, 0L);
        if (at == 0L || at > now + patrolSeconds * 20L) {
            w.state().putLong(PATROL_AT, now + patrolSeconds * 20L);
            return;
        }
        if (now < at) return;
        w.state().putLong(PATROL_AT, now + patrolSeconds * 20L);
        patrol(w);
    }

    /** An illager patrol arrives now, a little way off, already hunting them. Returns how many came. */
    public int patrol(Wielder w) {
        ServerPlayer player = w.player();
        Vec3 near = ShadowSoldier.spotNear(w.level(), player.position(), 14, 22, player.getRandom());
        if (near == null) return 0;
        int came = 0;
        for (EntityType<? extends Mob> type : PATROL) {
            Mob mob = type.create(w.level(), EntitySpawnReason.PATROL);
            if (mob == null) continue;
            mob.snapTo(near.x + player.getRandom().nextGaussian(), near.y, near.z + player.getRandom().nextGaussian(), 0, 0);
            mob.setTarget(player);
            if (w.level().addFreshEntity(mob)) came++;
        }
        if (came > 0) player.sendSystemMessage(Component.literal("A patrol has come to bring a criminal to justice.").withStyle(ChatFormatting.RED));
        return came;
    }

    @Override
    public boolean refusesMenu(Wielder w, AbstractContainerMenu menu) {
        if (!(menu instanceof MerchantMenu) || w.corruptionLevel() < noTradeFrom) return false;
        w.player().sendOverlayMessage(Component.literal("\"We do not deal with criminals.\"").withStyle(ChatFormatting.RED));
        return true;
    }
}
