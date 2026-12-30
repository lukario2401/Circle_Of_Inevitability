package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

import java.util.ArrayList;
import java.util.List;

/**
 * EffectBan: one effect does not exist round somebody for a while. Whoever has it loses it, and nobody gets it there: "Regeneration" is crossed out.
 *
 *   EffectBan.round(player, 24, MobEffects.REGENERATION, 1200)      // 24 blocks round them, wherever they go, for a minute
 *   EffectBan.isBanned(entity, effect)      EffectBan.end(owner)
 *
 * It holds for everybody, its owner too. It ends with its owner. Not saved. The guide: docs/SPELL_KIT.md
 */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class EffectBan {

    private record Ban(LivingEntity owner, double radius, Holder<MobEffect> effect, long until) {
        boolean holds(Entity one) { return one.level() == owner.level() && one.distanceToSqr(owner) <= radius * radius; }
    }

    private static final List<Ban> BANS = new ArrayList<>();

    private EffectBan() {}

    public static void round(LivingEntity owner, double radius, Holder<MobEffect> effect, int ticks) {
        BANS.removeIf(ban -> ban.owner == owner && ban.effect.equals(effect));
        BANS.add(new Ban(owner, radius, effect, owner.level().getGameTime() + ticks));
        sweeps();
    }

    public static boolean isBanned(LivingEntity one, Holder<MobEffect> effect) {
        for (Ban ban : BANS) if (ban.effect.equals(effect) && ban.holds(one)) return true;
        return false;
    }

    public static void end(LivingEntity owner) { BANS.removeIf(ban -> ban.owner == owner); }

    private static void sweeps() {
        BANS.removeIf(ban -> !ban.owner.isAlive() || ban.owner.isRemoved() || ban.until <= ban.owner.level().getGameTime());
        for (Ban ban : List.copyOf(BANS)) {
            if (!(ban.owner.level() instanceof ServerLevel sl)) continue;
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, ban.owner.getBoundingBox().inflate(ban.radius), one -> one.hasEffect(ban.effect) && ban.holds(one))) one.removeEffect(ban.effect);
        }
    }

    @SubscribeEvent
    public static void onEffectBanTick(TickEvent.ServerTickEvent.Post event) { if (!BANS.isEmpty() && event.server().getTickCount() % 10 == 0) sweeps(); }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onEffectBanned(MobEffectEvent.Applicable event) {
        if (!BANS.isEmpty() && !event.getEntity().level().isClientSide() && isBanned(event.getEntity(), event.getEffectInstance().getEffect())) event.setResult(net.minecraftforge.common.util.Result.DENY);
    }

    @SubscribeEvent
    public static void onEffectBanStopped(ServerStoppedEvent event) { BANS.clear(); }
}
