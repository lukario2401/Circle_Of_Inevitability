package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.Gaze;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Valuables;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Madness;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The Night Market (key 2 of the Chaos Mist Pathway, Shadow Merchant): in the dark something answers and lays out three
 * trades. It is never named. Its rules: do not attack, do not look straight at it for more than 3 seconds, and do not
 * let a fight come near. Breaking the first two costs corruption, and it leaves.
 *
 * To add a trade: one line in TRADES (icon under textures/gui/truth, name, what it says, its price, what it gives).
 */
public final class ChaosMistPathwayNightMarket {

    static final int COST = 150;
    static final int LIGHT = 7;
    static final int TICKS = 400;                               // it waits 20 s
    static final int RISES = 28;                                // until it stands there and lays out its trades
    static final double AWAY = 3.2;
    static final int STARE = 60;
    static final double STARE_ANGLE = 9;
    static final int CORRUPTION = 12;
    static final double FIGHT_RADIUS = 12;
    static final float FIGHT_HURT = 4;
    static final int POWER_TICKS = 2400;                        // two minutes of its power

    @FunctionalInterface
    public interface Price {
        /** Takes it, or says false and takes nothing. */
        boolean pay(ServerPlayer player);
    }

    @FunctionalInterface
    public interface Gift {
        void give(ServerPlayer player, ServerLevel sl);
    }

    public record Trade(String icon, String name, String priceWord, String description, Price price, Gift gift) {}

    /** Everything it may lay on its table. */
    public static final List<Trade> TRADES = new ArrayList<>(List.of(
            new Trade("characteristic", "A stolen Characteristic", "30 coins", "A Sequence 8 Characteristic of some Pathway. It does not say whose it was.", coins(30),
                    (player, sl) -> hand(player, BeyonderCharacteristicItem.of(any(player, SequenceCommands.PATHWAYS), 8))),
            new Trade("ingredients", "Things from below", "12 coins", "4 echo shards and 2 netherite scraps, still cold.", coins(12), (player, sl) -> {
                hand(player, new ItemStack(Items.ECHO_SHARD, 4));
                hand(player, new ItemStack(Items.NETHERITE_SCRAP, 2));
            }),
            new Trade("enchanted_book", "A golden fruit", "half your health and 30 coins", "An enchanted golden apple. It wants half the life you have now, and gold for the gold.",
                    player -> Valuables.carried(player) >= 30 && health(0.5f).pay(player) && coins(30).pay(player),
                    (player, sl) -> hand(player, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE))),
            new Trade("shadow", "Its strength", "8 levels", "Two minutes of its strength: Strength III and Haste II.", levels(8),
                    power(MobEffects.STRENGTH, 2, MobEffects.HASTE, 1)),
            new Trade("concealed", "Its hide", "8 levels", "Two minutes in its hide: Resistance II and Fire Resistance.", levels(8),
                    power(MobEffects.RESISTANCE, 1, MobEffects.FIRE_RESISTANCE, 0)),
            new Trade("discerning", "Its eyes and feet", "5 levels", "Two minutes of its eyes and feet: Night Vision and Speed III.", levels(5),
                    power(MobEffects.NIGHT_VISION, 0, MobEffects.SPEED, 2)),
            new Trade("tithe", "Forgetting", "10 coins", "It eats 20 of your corruption, and seems to like it.", coins(10),
                    (player, sl) -> SoulCore.setCorruption(player, Math.max(0, SoulCore.getCorruption(player) - 20))),
            new Trade("life_drinking_bullet", "A charm against dying", "a quarter of your health and 10 coins", "A totem of undying. Somebody else's.",
                    player -> Valuables.carried(player) >= 10 && health(0.25f).pay(player) && coins(10).pay(player),
                    (player, sl) -> hand(player, new ItemStack(Items.TOTEM_OF_UNDYING)))));

    /** One stranger at its table. */
    private static final class Stall {
        final Vec3 feet;
        final List<Trade> trades;
        final long until;

        Stall(Vec3 feet, List<Trade> trades, long until) {
            this.feet = feet;
            this.trades = trades;
            this.until = until;
        }
    }

    private static final PlayerMap<Stall> OPEN = PlayerMap.untilLogout();
    private static final String GAZE = "truth_night_market", TIMER = "truth_night_market";

    private ChaosMistPathwayNightMarket() {}

    static boolean isOpen(Player player) {
        return OPEN.has(player);
    }

    static AbilityWheel.Result nightMarket(ServerPlayer player, ServerLevel sl) {
        Stall open = OPEN.get(player);
        if (open != null) {
            show(player, open);
            return AbilityWheel.Result.FREE;
        }
        if (Darkness.of(player) < 1f && Darkness.lightAt(player) > LIGHT) return ChaosMistPathway.refuse(player, "Nothing answers while there is light.");
        Vec3 wanted = player.position().add(Spells.flatLook(player).scale(AWAY));
        Vec3 feet = Spells.groundNear(player, sl, wanted, 3);
        if (feet == null) feet = wanted;
        List<Trade> trades = new ArrayList<>(TRADES);
        Collections.shuffle(trades, new Random(player.getRandom().nextLong()));
        Stall stall = new Stall(feet, List.copyOf(trades.subList(0, 3)), sl.getGameTime() + TICKS);
        OPEN.put(player, stall);
        Vec3 toPlayer = player.position().subtract(feet);
        ChaosMistPathwayFx.stranger(sl, feet, Spells.yawOf(toPlayer), TICKS);
        HudTimer.show(player, TIMER, "It waits", TICKS, ChaosMistPathwayFx.GRAY);
        Later.run(sl, RISES, () -> {                                     // it is seen before what it brings is
            if (OPEN.get(player) == stall && player.level() == sl) show(player, stall);
        });
        return AbilityWheel.Result.DONE;
    }

    private static void show(ServerPlayer player, Stall stall) {
        AbilityList list = AbilityList.create("truth_night_market").title("...").hint("Do not attack. Do not stare.");
        for (Trade trade : stall.trades) list.row(ChaosMistPathwayFx.SMALL + trade.icon, trade.name, trade.priceWord).description(trade.description);
        list.onPick((p, picks) -> {
            if (!picks.isEmpty() && OPEN.get(p) == stall) trade(p, (ServerLevel) p.level(), stall, stall.trades.get(picks.getFirst()));
        }).open(player);
    }

    /** One trade, and it is gone. */
    private static boolean trade(ServerPlayer player, ServerLevel sl, Stall stall, Trade trade) {
        if (!trade.price.pay(player)) {
            ChaosMistPathway.refuse(player, "It looks at what you have, and waits.");
            return false;
        }
        trade.gift.give(player, sl);
        ChaosMistPathwayFx.traded(sl, player, stall.feet);
        leave(player, sl, false);
        return true;
    }

    static void leave(ServerPlayer player, ServerLevel sl, boolean offended) {
        Stall stall = OPEN.remove(player);
        if (stall == null) return;
        Gaze.forget(player, GAZE);
        HudTimer.hide(player, TIMER);
        ChaosMistPathwayFx.strangerLeaves(sl, stall.feet, offended);
        if (!offended) return;
        SoulCore.setCorruption(player, SoulCore.getCorruption(player) + CORRUPTION);
        Madness.add(player, player, 4);
        Spells.tell(player, Component.literal("It is offended. Something of it stays in you."));
    }

    static void tick(ServerPlayer player, ServerLevel sl) {
        Stall stall = OPEN.get(player);
        if (stall == null || player.tickCount % 5 != 0) return;
        if (!player.isAlive() || sl.getGameTime() >= stall.until || player.position().distanceTo(stall.feet) > 16) {
            leave(player, sl, false);
            return;
        }
        // with its trades on the screen there is no telling where they look
        boolean staring = sl.getGameTime() > stall.until - TICKS + RISES + 5 && AbilityList.openFor(player) == null && Gaze.looking(player, stall.feet.add(0, 1.6, 0), STARE_ANGLE, 16);
        if (Gaze.stare(player, GAZE, staring, 5, STARE) >= 1f) leave(player, sl, true);
    }

    /** A blow of its customer offends it; a fight nearby hurts it and them, and it goes. */
    static void hurt(LivingHurtEvent event) {
        if (OPEN.isEmpty() || !(event.getEntity().level() instanceof ServerLevel sl) || !(event.getSource().getEntity() != null)) return;
        for (var id : List.copyOf(OPEN.keySet())) {
            if (!(sl.getPlayerByUUID(id) instanceof ServerPlayer player)) continue;
            Stall stall = OPEN.get(id);
            if (event.getSource().getEntity() == player) {
                leave(player, sl, true);
            } else if (stall.feet.distanceTo(event.getEntity().position()) <= FIGHT_RADIUS) {
                leave(player, sl, false);
                Spells.tell(player, Component.literal("The noise of the fight tears at it, and at you."));
                if (event.getEntity() != player) player.hurtServer(sl, sl.damageSources().magic(), FIGHT_HURT);
                else event.setAmount(event.getAmount() + FIGHT_HURT);
            }
        }
    }

    // =========================
    // Prices and gifts
    // =========================

    private static Price coins(int coins) {
        return player -> Valuables.carried(player) >= coins && Valuables.take(player, coins) == 0;
    }

    private static Price levels(int levels) {
        return player -> {
            if (player.experienceLevel < levels && !player.isCreative()) return false;
            player.giveExperienceLevels(-levels);
            return true;
        };
    }

    private static Price health(float share) {
        return player -> {
            float taken = player.getHealth() * share;
            if (player.getHealth() - taken < 1f) return false;
            player.setHealth(player.getHealth() - taken);
            return true;
        };
    }

    private static Gift power(Holder<MobEffect> first, int firstLevel, Holder<MobEffect> second, int secondLevel) {
        return (player, sl) -> {
            player.addEffect(new MobEffectInstance(first, POWER_TICKS, firstLevel));
            player.addEffect(new MobEffectInstance(second, POWER_TICKS, secondLevel));
        };
    }

    private static void hand(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static <T> T any(ServerPlayer player, List<T> list) {
        return list.get(player.getRandom().nextInt(list.size()));
    }

    static void clearState(Player player) {
        OPEN.remove(player);
        HudTimer.hide(player, TIMER);
    }
}
