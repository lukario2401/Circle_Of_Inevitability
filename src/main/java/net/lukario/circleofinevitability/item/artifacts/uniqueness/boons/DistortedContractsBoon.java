package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolition;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.projectile.Projectile;

/**
 * Distorted Contracts: the bonds of others bend toward the wielder. A projectile about to hit them is turned back on
 * whoever sent it, and is theirs now (at most once every shotCooldownTicks); once a second, another's tamed animal or
 * summoned vex within 'radius' blocks has its contract distorted: a pet becomes the wielder's, a vex turns on its
 * summoner (at most one every contractCooldownTicks).
 */
public final class DistortedContractsBoon implements UniquenessBoon {
    public static final String SHOT_READY = "contracts_shot_ready", PET_READY = "contracts_pet_ready";

    private final double radius;
    private final int shotCooldownTicks, contractCooldownTicks;

    public DistortedContractsBoon(double radius, int shotCooldownTicks, int contractCooldownTicks) {
        this.radius = radius;
        this.shotCooldownTicks = shotCooldownTicks;
        this.contractCooldownTicks = contractCooldownTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("Distorted Contracts: projectiles that would hit you turn back on their sender (every "
                + shotCooldownTicks / 20.0 + " s), and others' pets and summoned vexes near you become yours.");
    }

    @Override
    public boolean deflects(Wielder w, Projectile shot) {
        long now = w.level().getGameTime();
        Entity sender = shot.getOwner();
        if (sender == w.player() || now < w.state().getLongOr(SHOT_READY, 0L)) return false;
        w.state().putLong(SHOT_READY, now + shotCooldownTicks);
        PrinceOfAbolition.distortShot(w.player(), w.level(), shot);
        return true;
    }

    @Override
    public void second(Wielder w) {
        long now = w.level().getGameTime();
        if (now < w.state().getLongOr(PET_READY, 0L)) return;
        ServerPlayer player = w.player();
        for (Mob mob : w.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius), Mob::isAlive)) {
            if (mob instanceof TamableAnimal pet && pet.isTame() && !pet.isOwnedBy(player)) {
                pet.setOrderedToSit(false);
                pet.tame(player);
                pet.setTarget(null);
            } else if (mob instanceof Vex vex && vex.getOwner() != null && vex.getOwner() != player) {
                LivingEntity summoner = vex.getOwner();
                vex.setOwner(null);
                vex.setTarget(summoner);
            } else continue;
            w.state().putLong(PET_READY, now + contractCooldownTicks);
            PrinceOfAbolitionFx.distortShot(w.level(), player, mob.position().add(0, mob.getBbHeight() / 2, 0), player.position());
            player.sendOverlayMessage(Component.literal("Its contract bends: " + mob.getName().getString() + " is yours now.").withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
    }
}
