package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Beyonder mobs of the Chaos Mist Pathway would rather deal than fight: right-click a calm one (it hunts nobody, and you have
 * not struck it for a minute) and it offers three of the Night Market's trades. Each one is gone for ten minutes once
 * bought. What it offers changes every day. A new trade: ChaosMistPathwayNightMarket.TRADES.
 */
final class ChaosMistPathwayTrader {

    static final int OFFERS = 3;
    static final int SOLD_OUT = 12000;
    static final double REACH = 6;
    private static final String SOLD = "truth_sold_";

    private ChaosMistPathwayTrader() {}

    static boolean isCalm(Mob mob, ServerPlayer player) {
        return mob.isAlive() && mob.getTarget() == null && !Provoked.within(mob, player, ChaosMistPathway.AURA_PROVOKED);
    }

    /** What this one has to offer today. */
    static List<ChaosMistPathwayNightMarket.Trade> offers(Mob mob) {
        List<ChaosMistPathwayNightMarket.Trade> all = new ArrayList<>(ChaosMistPathwayNightMarket.TRADES);
        Collections.shuffle(all, new Random(mob.getUUID().getLeastSignificantBits() ^ mob.level().getGameTime() / 24000));
        return List.copyOf(all.subList(0, Math.min(OFFERS, all.size())));
    }

    static boolean interact(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND || player.isShiftKeyDown()
                || !(event.getTarget() instanceof Mob mob) || !ChaosMistPathway.isChaosMistPathway(mob, ChaosMistPathway.BROKER)) return false;
        if (!isCalm(mob, player)) return false;
        open(player, mob);
        event.setCancellationResult(InteractionResult.SUCCESS);
        return true;
    }

    static void open(ServerPlayer player, Mob mob) {
        List<ChaosMistPathwayNightMarket.Trade> offers = offers(mob);
        AbilityList list = AbilityList.create("truth_trader").title(mob.getDisplayName().getString()).hint("\"Why fight, when we can deal?\"");
        for (ChaosMistPathwayNightMarket.Trade trade : offers) list.row(ChaosMistPathwayFx.SMALL + trade.icon(), trade.name(), sold(mob, trade) ? "sold" : trade.priceWord())
                .description(trade.description()).locked(sold(mob, trade));
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) buy(p, mob, offers.get(picks.getFirst()));
        }).open(player);
        ChaosMistPathwayFx.play((ServerLevel) player.level(), mob.position(), "coins", 0.8f, 1f);
    }

    private static boolean sold(Mob mob, ChaosMistPathwayNightMarket.Trade trade) {
        return Timers.active(mob, SOLD + trade.name());
    }

    static boolean buy(ServerPlayer player, Mob mob, ChaosMistPathwayNightMarket.Trade trade) {
        if (sold(mob, trade) || mob.level() != player.level() || mob.distanceTo(player) > REACH || !isCalm(mob, player)) {
            player.sendOverlayMessage(Component.literal("It is not dealing with you any more.").withStyle(ChatFormatting.GRAY));
            return false;
        }
        if (!trade.price().pay(player)) {
            player.sendOverlayMessage(Component.literal("You cannot pay " + trade.priceWord() + ".").withStyle(ChatFormatting.GRAY));
            return false;
        }
        Timers.start(mob, SOLD + trade.name(), SOLD_OUT);
        trade.gift().give(player, (ServerLevel) player.level());
        ChaosMistPathwayFx.play((ServerLevel) player.level(), mob.position(), "deal", 1f, 1f);
        return true;
    }
}
