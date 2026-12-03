package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionMarks;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourtier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.ShadowSoldier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Valuables;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.AbstractVillager;

/**
 * Everyone has a price, for real: right-click a mob with money in hand (uniqueness/Valuables) and buy it. It costs a
 * coin for every 'healthPerCoin' of its maximum health and serves the buyer for servantTicks (status/Marionette). A
 * boss (more than bossHealth maximum health) cannot be bought, but bossPrice coins Charm it: it will not fight the
 * buyer for bossCalmTicks.
 */
public final class RealBriberyBoon implements UniquenessBoon {
    private final float healthPerCoin, bossHealth;
    private final int servantTicks, bossPrice, bossCalmTicks;

    public RealBriberyBoon(float healthPerCoin, int servantTicks, float bossHealth, int bossPrice, int bossCalmTicks) {
        this.healthPerCoin = healthPerCoin;
        this.servantTicks = servantTicks;
        this.bossHealth = bossHealth;
        this.bossPrice = bossPrice;
        this.bossCalmTicks = bossCalmTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("Everyone has a price: right-click a mob with emeralds, gold or diamonds in hand to buy it "
                + "as your servant for " + servantTicks / 20 + " s (a coin per " + (int) healthPerCoin + " health). A boss takes "
                + bossPrice + " coins to leave you alone for " + bossCalmTicks / 20 + " s.");
    }

    public boolean isBoss(Mob mob) {
        return mob.getMaxHealth() > bossHealth;
    }

    public int price(Mob mob) {
        return isBoss(mob) ? bossPrice : Math.max(1, (int) Math.ceil(mob.getMaxHealth() / healthPerCoin));
    }

    /** Whether money can buy this one at all. */
    public static boolean forSale(Mob mob, ServerPlayer buyer) {
        return mob.isAlive() && !(mob instanceof AbstractVillager) && !(mob instanceof FallenCourtier)
                && !(mob instanceof ShadowSoldier) && mob.getAttribute(Attributes.ATTACK_DAMAGE) != null
                && !Marionette.isMarionetteOf(mob, buyer);
    }

    @Override
    public boolean interact(Wielder w, Entity target, InteractionHand hand) {
        ServerPlayer buyer = w.player();
        if (!(target instanceof Mob mob) || !Valuables.is(buyer.getItemInHand(hand)) || !forSale(mob, buyer)) return false;
        return buy(w, mob);
    }

    /** Pays and buys now. False (and nothing paid) if they cannot afford it or it cannot be taken. */
    public boolean buy(Wielder w, Mob mob) {
        ServerPlayer buyer = w.player();
        int price = price(mob);
        if (Valuables.carried(buyer) < price) {
            buyer.sendOverlayMessage(Component.literal(mob.getName().getString() + " costs " + price + " coins. You have "
                    + Valuables.carried(buyer) + ".").withStyle(ChatFormatting.GOLD));
            return true;
        }
        if (isBoss(mob)) {
            if (PrinceOfAbolitionMarks.put(buyer, mob, PrinceOfAbolitionMarks.Kind.CHARMED, bossCalmTicks) <= 0) return true;
            if (mob.getTarget() == buyer) mob.setTarget(null);
        } else if (!Marionette.control(mob, buyer, servantTicks)) {
            buyer.sendOverlayMessage(Component.literal("It is not for sale: you already keep as many as you can.").withStyle(ChatFormatting.GOLD));
            return true;
        }
        Valuables.take(buyer, price);
        PrinceOfAbolitionFx.coinShot(w.level(), buyer, mob.position().add(0, mob.getBbHeight() * .6, 0), true);
        buyer.sendOverlayMessage(Component.literal((isBoss(mob) ? "Paid off: " : "Bought: ") + mob.getName().getString()
                + " for " + price + " coins.").withStyle(ChatFormatting.GOLD));
        return true;
    }
}
