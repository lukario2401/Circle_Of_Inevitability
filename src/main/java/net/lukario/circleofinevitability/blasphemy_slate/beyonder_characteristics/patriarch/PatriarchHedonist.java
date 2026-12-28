package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.lukario.circleofinevitability.combat.Wants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Key 2, Hedonist (Sequence 8): looks, words, scents. */
final class PatriarchHedonist {

    static final int SCENT_COST = 60, CLOUD_TICKS = 120;
    static final double CLOUD_RANGE = 12, CLOUD_RADIUS = 2;
    static final String SWEET = "patriarch_sweet_until";

    private PatriarchHedonist() {}

    /** Infatuation, with Perfume. */
    private static float smite(ServerPlayer player, LivingEntity one, float base) {
        Long perfumed = Scent.PERFUMED.get(player.getUUID());
        if (perfumed != null && perfumed > one.level().getGameTime()) base *= 1.25f;
        return Craving.add(player, one, Desire.INFATUATION, base, Patriarch.HEDONIST);
    }

    static AbilityWheel.Result captivatingLook(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 20);
        if (target == null) return Patriarch.refuse(player, "There are no eyes to meet.");
        if (smite(player, target, 40) <= 0) return Patriarch.refuse(player, "It is not moved.");
        PatriarchFx.on(sl, "gaze", target, 0.9, 20);
        Spells.sound(sl, player.position(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.8f, 0.7f);
        Later.times(sl, 20, 20, 4, step -> {
            if (!player.isAlive() || player.level() != sl || Spells.aimEnemy(player, sl, 20) != target) return;
            if (smite(player, target, 10) > 0) PatriarchFx.on(sl, "gaze", target, 0.9, 20);
        });
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result sweetTalk(ServerPlayer player, ServerLevel sl) {
        Vec3 look = player.getLookAngle();
        List<LivingEntity> listeners = Spells.enemiesInCone(player, sl, player.getEyePosition(), look, 10, 60);
        int heard = 0;
        for (LivingEntity one : listeners) if (smite(player, one, 25) > 0) heard++;
        for (Villager villager : sl.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(10),
                one -> one.position().subtract(player.position()).normalize().dot(look) > 0.4)) {
            villager.getPersistentData().putLong(SWEET, (sl.getOverworldClockTime() / 24000 + 1) * 24000);
            PatriarchFx.on(sl, "smitten", villager, 1.1, 30);
            heard++;
        }
        if (heard == 0) return Patriarch.refuse(player, "Nobody is listening.");
        PatriarchFx.at(sl, "sweet_talk", player.getEyePosition().add(look.scale(1.2)).add(0, -0.3, 0), player.getYRot(), 30);
        Spells.sound(sl, player.position(), SoundEvents.VILLAGER_YES, 0.6f, 1.3f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result headOverHeels(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 3);
        if (target == null) return Patriarch.refuse(player, "Nobody is close enough to touch.");
        if (smite(player, target, 60) <= 0) return Patriarch.refuse(player, "It is not moved.");
        player.swing(InteractionHand.MAIN_HAND, true);
        Craving.Want want = Craving.want(target, Desire.INFATUATION);
        if (want != null && want.isLost(sl)) {
            want.wanders = true;
            PatriarchFx.on(sl, "smitten", target, 1.1, 100);
        } else PatriarchFx.on(sl, "smitten", target, 1.1, 30);
        Spells.sound(sl, target.position(), SoundEvents.ALLAY_ITEM_TAKEN, 1f, 1f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result openScents(ServerPlayer player, ServerLevel sl) {
        Patriarch.SCENT_KEY.open(player);
        return AbilityWheel.Result.FREE;
    }

    static AbilityWheel.Result scent(ServerPlayer player, ServerLevel sl, Scent scent) {
        int slot = flower(player, scent.flower());
        if (slot < 0 && !player.getAbilities().instabuild) return Patriarch.refuse(player, "You have no " + new ItemStack(scent.flower()).getHoverName().getString() + ".");
        if (!player.getAbilities().instabuild) player.getInventory().getItem(slot).shrink(1);
        Vec3 spot = Spells.aimGround(player, sl, CLOUD_RANGE);
        if (scent.id().equals("perfume")) {                                   // worn, not thrown
            Scent.PERFUMED.put(player.getUUID(), sl.getGameTime() + 6000);
            spot = player.position();
        }
        cloud(player, sl, scent, spot);
        return AbilityWheel.Result.DONE;
    }

    private static int flower(ServerPlayer player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (player.getInventory().getItem(i).is(item)) return i;
        return -1;
    }

    static void cloud(ServerPlayer player, ServerLevel sl, Scent scent, Vec3 spot) {
        PatriarchFx.at(sl, "scent_" + scent.id(), spot, 0f, scent.id().equals("perfume") ? 30 : CLOUD_TICKS);
        Spells.sound(sl, spot, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("cork"), 1f, 0.8f);
        if (scent.id().equals("perfume")) return;
        Map<UUID, Integer> breathed = new HashMap<>();
        Later.times(sl, 5, 5, CLOUD_TICKS / 5, step -> {
            if (player.level() != sl) return;
            List<LivingEntity> inside = new ArrayList<>(sl.getEntitiesOfClass(LivingEntity.class,
                    new net.minecraft.world.phys.AABB(spot, spot).inflate(CLOUD_RADIUS, 1.5, CLOUD_RADIUS).move(0, 1, 0), LivingEntity::isAlive));
            for (LivingEntity one : inside) {
                boolean friend = Spells.isFriend(player, one);
                if (!friend && !Spells.isEnemy(player, one)) continue;
                scent.breathe().breathe(player, sl, one, friend, breathed.merge(one.getUUID(), 5, Integer::sum));
            }
        });
    }

    static AbilityWheel.Result readThePulse(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = AimCreature.pick(player, sl, 24, 10);
        if (target == null) return Patriarch.refuse(player, "There is no pulse to read.");
        Unnoticed.end(target);
        target.removeEffect(MobEffects.INVISIBILITY);
        Craving.Want most = Craving.strongest(target);
        Desire wants = most != null ? most.desire : Desire.natureOf(target);
        Craving.hasten(target, wants, 1200);
        String effects = String.join(", ", target.getActiveEffects().stream().map(effect -> Component.translatable(effect.getDescriptionId()).getString()).toList());
        String mood = Craving.isHelpless(target) ? "lost in wanting" : target instanceof Mob mob && mob.getTarget() != null ? "hunting " + mob.getTarget().getName().getString()
                : target.getHealth() < target.getMaxHealth() / 3 ? "afraid" : "calm";
        Item item = Wants.of(target);
        Spells.tell(player, Component.literal(target.getName().getString() + ": " + Math.round(target.getHealth()) + "/" + Math.round(target.getMaxHealth()) + " health, "
                + mood + (effects.isEmpty() ? "" : ", " + effects) + ". Wants most: " + wants.name
                + (most != null ? " " + Math.round(most.amount) : "") + (item == null ? "" : " (" + new ItemStack(item).getHoverName().getString() + ")") + "."));
        PatriarchFx.on(sl, "pulse", target, 0.6, 30);
        Spells.sound(sl, target.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("heartbeat"), 1f, 1.3f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result letDown(ServerPlayer player, ServerLevel sl) {
        int hit = 0;
        for (LivingEntity one : Spells.livingAround(player, sl, player.position(), 24)) {
            float total = Craving.total(one);
            if (total <= 0 || Spells.isFriend(player, one)) continue;
            Craving.clear(one);
            PatriarchFx.on(sl, "let_down", one, 0.5, 20);
            float damage = (float) Math.floor(total / 8) * Patriarch.growth(player, Patriarch.HEDONIST);
            if (damage > 0) Spells.strike(player, one, damage);
            hit++;
        }
        if (hit == 0) return Patriarch.refuse(player, "Nobody is hoping for anything.");
        SpellFx.steadyRing(sl, player.position().add(0, 0.2, 0), 24, Patriarch.ROSE, 12, 0);
        Spells.sound(sl, player.position(), SoundEvents.GLASS_BREAK, 0.8f, 0.6f);
        return AbilityWheel.Result.DONE;
    }
}
