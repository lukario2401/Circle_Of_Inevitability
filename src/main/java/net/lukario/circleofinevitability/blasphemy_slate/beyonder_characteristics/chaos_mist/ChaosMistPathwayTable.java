package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contracts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ItemWorth;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Shade;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Key 5 of the Chaos Mist Pathway, Under the Table (Sequence 5): a deal in the middle of a fight. The item in the other hand
 * is offered to one enemy for a Demand; what accepts must comply. A mob weighs the price (the Mist Sphere's Contracts,
 * with this Pathway's Shade and Wants on top); a player is always asked (combat/SidePrompt). The Third Chair pays one
 * and has another comply; Skim takes a share of what others give each other. The Sealed Table is ChaosMistPathwaySealedTable.
 *
 * A new demand: one line in Demand, its row's icon, and a case in comply(...).
 */
public final class ChaosMistPathwayTable {

    static final int OFFER_COST = 3000;
    static final double OFFER_RANGE = 24;
    static final int QUIET_TICKS = 160;                         // the target listens this long
    static final int ASK_TICKS = 160;                           // 8 seconds to answer
    static final int REFUSED_TICKS = 600;                       // 30 seconds before the same player is asked again
    static final int HEARD_TICKS = 600;                         // an offer that is not made stills the same mob once in 30 seconds
    static final int DEVOUT = 20;                               // below this Shade it hardly listens
    static final double SURE = 0.95, DEVOUT_CHANCE = 0.05, BOSS_SHARE = 0.5;

    static final int SPARE_TICKS = 600;
    static final int DISARM_TICKS = 400;
    static final int LEAVE_TICKS = 1200;
    static final double LEAVE_RADIUS = 24;
    static final int LEND_TICKS = 1200;
    static final int STAND_TICKS = 600;

    static final int CHAIR_COST = 5000;
    static final int CHAIR_TICKS = 1200;

    static final int SKIM_COST = 20000;
    static final int SKIM_TICKS = 300;
    static final double SKIM_RADIUS = 32;
    static final float SKIM_SHARE = 0.25f;

    /** What can be asked. 'weight' times the creature's price is what it costs. */
    enum Demand {
        LET_GO("demand_let_go", "Let me go", "low price", 0.5, true, "Its holds, marks and hunt on you end, and it ignores you for 30 seconds or until you strike it."),
        LOWER_GUARD("demand_lower_guard", "Lower your guard", "medium price", 1, true, "It drops its shields, wards and barriers."),
        PUT_DOWN("demand_put_down", "Put it down", "medium price", 1, false, "It drops what it holds. It cannot take it back for 20 seconds."),
        LEAVE("demand_leave", "Leave", "medium price", 1, false, "It walks away and does not come back to this place for a minute."),
        LEND("demand_lend", "Lend me that", "high price", 2, false, "You may cast the last ability it used, once, within a minute: pick Make an Offer again to cast it."),
        STAND("demand_stand", "Stand with me", "high price", 2, false, "It fights for you for 30 seconds. A player cannot harm you for that time.");

        final String icon, title, priceWord, words;
        final double weight;
        final boolean bosses;

        Demand(String icon, String title, String priceWord, double weight, boolean bosses, String words) {
            this.icon = icon;
            this.title = title;
            this.priceWord = priceWord;
            this.weight = weight;
            this.bosses = bosses;
            this.words = words;
        }
    }

    /** One enemy that listens right now, the table before it, and the player who is asked about it (null: nobody yet). */
    private record Deal(UUID target, long until, ChaosMistPathwayFxHigher.Place table, @Nullable ServerPlayer asked) {}

    private record Lent(Casts.Cast cast, long until) {}

    private record Chair(LivingEntity who, long until) {}

    private static final PlayerMap<Deal> DEAL = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final PlayerMap<Lent> LENT = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final PlayerMap<Chair> CHAIR = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final String QUIET = "truth_under_the_table", REFUSED = "truth_offer_refused_", SPARES = "truth_spares_", HEARD = "truth_heard_an_offer", SKIM = "truth_skim",
            CHAIR_TIMER = "truth_third_chair", LENT_TIMER = "truth_lent";
    /** True while Skim itself heals or blesses someone. */
    private static boolean skimming;

    private ChaosMistPathwayTable() {}

    // =========================
    // Make an Offer
    // =========================

    static boolean hasLent(Player player) {
        Lent lent = LENT.get(player);
        return lent != null && lent.until > player.level().getGameTime();
    }

    static String offerDescription(@Nullable ServerPlayer player) {
        return (player != null && hasLent(player) ? "You were lent " + LENT.get(player).cast.name() + ": pick this to cast it. " : "")
                + "The fight goes quiet around the enemy you look at. Offer it the item in your other hand and choose a demand; you see how likely it is to accept. "
                + "If it accepts it must comply. Do not hurt it while it listens, or the item is lost. Players are asked first.";
    }

    static AbilityWheel.Result makeAnOffer(ServerPlayer player, ServerLevel sl) {
        if (hasLent(player)) {
            castLent(player);
            return AbilityWheel.Result.FREE;
        }
        LivingEntity target = Spells.aimEnemy(player, sl, OFFER_RANGE);
        if (target == null) target = AimCreature.pick(player, sl, OFFER_RANGE, 6);
        if (target == null) return ChaosMistPathway.refuse(player, "Look at the one you want to deal with.");
        ItemStack stack = player.getOffhandItem();
        if (ItemWorth.perItem(stack) <= 0) return ChaosMistPathway.refuse(player, "Hold something worth having in your other hand.");
        LivingEntity payee = target, complier = complier(player, sl, target);
        String why = refusal(player, payee, complier);
        if (why != null) return ChaosMistPathway.refuse(player, why);
        quiet(player, sl, payee);
        openDemands(player, payee, complier, stack);
        return AbilityWheel.Result.FREE;
    }

    /** The one in the third chair does what the target is paid for; without one the target does it itself. */
    private static LivingEntity complier(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        Chair chair = CHAIR.get(player);
        if (chair == null || chair.until <= sl.getGameTime() || chair.who == target) return target;
        if (here(sl, chair.who)) return chair.who;
        emptyChair(player);
        return target;
    }

    /** Why one of the two cannot be asked now, or null. Only players are asked. */
    private static @Nullable String refusal(ServerPlayer player, LivingEntity payee, LivingEntity complier) {
        for (LivingEntity one : payee == complier ? List.of(payee) : List.of(payee, complier)) {
            if (!(one instanceof ServerPlayer asked)) continue;
            if (Timers.active(one, REFUSED + player.getUUID()))
                return name(one) + " said no. Ask again in " + (Timers.left(one, REFUSED + player.getUUID()) / 20 + 1) + " s.";
            if (SidePrompt.isAsked(asked)) return name(one) + " has another question to answer.";
        }
        return null;
    }

    /** It lowers its weapon and listens. A player fights on while they decide. */
    private static void quiet(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        Deal old = DEAL.get(player);
        if (old != null && sl.getEntity(old.target) instanceof LivingEntity before) loud(player, before, true);
        if (target instanceof Mob mob) {
            if (Timers.active(mob, HEARD)) Spells.tell(player, Component.literal(name(mob) + " has heard you out already: it listens, but it does not stand still for it."));
            else {
                Timers.start(mob, HEARD, HEARD_TICKS);
                hold(player, mob, QUIET_TICKS);
            }
        }
        Deal deal = new Deal(target.getUUID(), sl.getGameTime() + QUIET_TICKS, ChaosMistPathwayFxHigher.offer(sl, player, target, QUIET_TICKS + ASK_TICKS), null);
        DEAL.put(player, deal);
        Later.run(sl, QUIET_TICKS, () -> {
            if (DEAL.get(player) == deal) giveUp(player, target, "The moment has passed.");
        });
    }

    private static void hold(ServerPlayer player, Mob mob, int ticks) {
        Root.applyOwned(mob, QUIET, ticks, EnumSet.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES));
        mob.getNavigation().stop();
        Forgotten.apply(mob, player, ticks);
    }

    static boolean listens(ServerPlayer player, LivingEntity target) {
        Deal deal = DEAL.get(player);
        return deal != null && deal.target.equals(target.getUUID()) && deal.until > target.level().getGameTime();
    }

    /** The quiet is over. 'again': nothing came of it, so it knows you again too. */
    private static void loud(ServerPlayer player, LivingEntity target, boolean again) {
        Deal deal = DEAL.remove(player);
        Root.removeOwned(target, QUIET);
        if (again && deal != null && target instanceof Mob mob && !spares(mob, player)) Forgotten.remember(mob, player);
        if (deal != null && target.level() instanceof ServerLevel sl) ChaosMistPathwayFxHigher.offerEnds(sl, player, deal.table);
    }

    /** Whatever is open about this deal closes, and nothing was given. */
    private static void giveUp(ServerPlayer player, LivingEntity target, String why) {
        Deal deal = DEAL.get(player);
        loud(player, target, true);
        if (AbilityList.handleChoice(player, "truth_offer", List.of())) player.closeContainer();
        if (deal != null && deal.asked != null) SidePrompt.withdraw(deal.asked);
        Spells.tell(player, Component.literal(why));
    }

    /** The one who made the offer is gone (death, logout): nobody is left with a question about it. */
    static void gone(ServerPlayer player) {
        Deal deal = DEAL.get(player);
        if (deal != null && player.level() instanceof ServerLevel sl && sl.getEntity(deal.target) instanceof LivingEntity target) loud(player, target, true);
        DEAL.remove(player);
        if (deal != null && deal.asked != null) SidePrompt.withdraw(deal.asked);
        emptyChair(player);
        if (LENT.remove(player) != null) HudTimer.hide(player, LENT_TIMER);
        HudTimer.hide(player, SKIM);
        Timers.clear(player, SKIM);
    }

    private static void openDemands(ServerPlayer player, LivingEntity payee, LivingEntity complier, ItemStack stack) {
        boolean third = payee != complier;
        AbilityList list = AbilityList.create("truth_offer").title((third ? "Pay " : "Offer to ") + name(payee))
                .hint((third ? name(complier) + " complies. " : "") + "You hold " + words(stack) + ".");
        for (Demand demand : Demand.values()) {
            String blocked = blocked(player, complier, demand);
            list.row(ChaosMistPathwayFx.SMALL + demand.icon, demand.title, blocked != null ? blocked : hint(player, payee, demand, stack))
                    .description(demand.words + " (" + demand.priceWord + ")").locked(blocked != null);
        }
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) offer(p, payee, complier, Demand.values()[picks.getFirst()]);
        }).onCancel(p -> loud(p, payee, true)).open(player);
    }

    /** "12 x Diamond", or only the name of a single thing. */
    static String words(ItemStack stack) {
        return (stack.getCount() == 1 ? "" : stack.getCount() + " x ") + stack.getHoverName().getString();
    }

    /** Why this cannot be asked of it, or null. */
    static @Nullable String blocked(ServerPlayer player, LivingEntity complier, Demand demand) {
        if (!demand.bosses && Contracts.isBoss(complier)) return "a boss will not";
        return switch (demand) {
            case PUT_DOWN -> complier.getMainHandItem().isEmpty() && complier.getOffhandItem().isEmpty() ? "empty hands" : null;
            case LEND -> {
                Casts.Cast last = Casts.last(complier);
                yield last == null ? "it cast nothing" : last.copyable() ? null : last.name() + " cannot be lent";
            }
            default -> null;
        };
    }

    /** Reading the Room: the chance a mob accepts, or for a player only what a fair offer would be. */
    static String hint(ServerPlayer player, LivingEntity payee, Demand demand, ItemStack stack) {
        String price = words(stack.copyWithCount(count(player, payee, demand, stack)));
        if (payee instanceof Player) {
            double ratio = ratio(player, payee, demand, stack);
            return price + ": " + (ratio >= 1 ? "a fair offer" : ratio >= 0.5 ? "a little low" : "far too low");
        }
        return Math.round(chance(player, payee, demand, stack) * 100) + "% chance for " + price;
    }

    /** How many of the stack it takes: never more than the demand is worth. */
    private static int count(ServerPlayer player, LivingEntity payee, Demand demand, ItemStack stack) {
        return ItemWorth.countFor(Contracts.worthTo(player, payee, stack), stack.getCount(), price(player, payee, demand));
    }

    static double price(ServerPlayer player, LivingEntity payee, Demand demand) {
        return Math.max(1, Contracts.price(payee, player) * demand.weight);
    }

    private static double ratio(ServerPlayer player, LivingEntity payee, Demand demand, ItemStack stack) {
        return Contracts.worthTo(player, payee, stack) * stack.getCount() / price(player, payee, demand);
    }

    static double chance(ServerPlayer player, LivingEntity payee, Demand demand, ItemStack stack) {
        double chance = SURE * Math.min(1, Math.pow(ratio(player, payee, demand, stack), 1.5));
        if (Contracts.isBoss(payee)) chance *= BOSS_SHARE;
        return Shade.of(payee) < DEVOUT ? Math.min(chance, DEVOUT_CHANCE) : chance;
    }

    /** The demand is spoken: paid, asked, and answered. */
    static void offer(ServerPlayer player, LivingEntity payee, LivingEntity complier, Demand demand) {
        ItemStack stack = player.getOffhandItem();
        if (!(player.level() instanceof ServerLevel sl)) return;
        String why = !listens(player, payee) || !here(sl, payee) || !here(sl, complier) ? "The moment has passed." : refusal(player, payee, complier);
        double worth = Contracts.worthTo(player, payee, stack);
        if (why == null && worth <= 0) why = "You no longer hold what you offered.";
        if (why == null && blocked(player, complier, demand) != null) why = "That cannot be asked of it any more.";
        if (why != null) {
            loud(player, payee, true);
            ChaosMistPathway.refuse(player, why);
            return;
        }
        if (!Spells.paySpirituality(player, OFFER_COST)) {
            loud(player, payee, true);
            return;
        }
        Timers.clear(payee, HEARD);                             // a real offer: the next one is heard in quiet again
        ItemStack offered = stack.copyWithCount(count(player, payee, demand, stack));
        if (payee instanceof ServerPlayer asked) {
            ask(player, asked, payee, demand, offered, () -> accepted(player, payee, complier, demand, offered));
        } else if (player.getRandom().nextDouble() < chance(player, payee, demand, stack)) {
            accepted(player, payee, complier, demand, offered);
        } else {
            loud(player, payee, true);
            ChaosMistPathwayFxHigher.declined(sl, payee);
            Spells.tell(player, Component.literal(name(payee) + " pushes it back across the table."));
        }
    }

    private static boolean here(ServerLevel sl, LivingEntity one) {
        return one.isAlive() && !one.isRemoved() && one.level() == sl;
    }

    /** Asks a player, and keeps the table standing until they have answered. */
    private static void ask(ServerPlayer player, ServerPlayer asked, LivingEntity payee, Demand demand, ItemStack item, Runnable yes) {
        String title = asked == payee ? player.getDisplayName().getString() + " offers you " + words(item) + "."
                : player.getDisplayName().getString() + " paid " + name(payee) + " for this.";
        boolean open = SidePrompt.ask(asked, "Under the Table", List.of(title, "Demand: " + demand.title + ". " + demand.words), item, ASK_TICKS, answer -> {
            Deal deal = DEAL.get(player);
            if (deal == null || deal.asked != asked) return;    // it was called off, and said so
            if (answer.yes()) {
                yes.run();
                return;
            }
            loud(player, payee, true);
            emptyChair(player);
            if (answer == SidePrompt.Answer.NONE) {
                Spells.tell(player, Component.literal(name(asked) + " is gone. The deal is off."));
                return;
            }
            Timers.start(asked, REFUSED + player.getUUID(), REFUSED_TICKS);
            Spells.tell(player, Component.literal(name(asked) + (answer == SidePrompt.Answer.NO ? " says no." : " does not answer.")));
        });
        if (!open) {                                            // someone else's question came first
            loud(player, payee, true);
            Spells.giveSpirituality(player, Spells.costFor(player, OFFER_COST));
            Spells.tell(player, Component.literal(name(asked) + " has another question to answer."));
            return;
        }
        Deal deal = DEAL.get(player);
        if (deal != null) DEAL.put(player, new Deal(deal.target, player.level().getGameTime() + ASK_TICKS + 5, deal.table, asked));
        if (payee instanceof Mob mob) hold(player, mob, ASK_TICKS);
        Spells.tell(player, Component.literal(name(asked) + " is thinking about it."));
    }

    private static void accepted(ServerPlayer player, LivingEntity payee, LivingEntity complier, Demand demand, ItemStack offered) {
        if (complier != payee && complier instanceof ServerPlayer asked) {
            ask(player, asked, payee, demand, offered, () -> settle(player, payee, complier, demand, offered.getCount(), offered));
        } else settle(player, payee, complier, demand, offered.getCount(), offered);
    }

    /** The item changes hands and the demand is met. False when the item is gone. */
    static boolean settle(ServerPlayer player, LivingEntity payee, LivingEntity complier, Demand demand, int count, ItemStack offered) {
        if (!(player.level() instanceof ServerLevel sl)) return false;
        ItemStack held = player.getOffhandItem();
        boolean there = here(sl, player) && here(sl, payee) && here(sl, complier);      // a player may have thought about it for a while
        if (!there || !ItemStack.isSameItemSameComponents(held, offered) || held.getCount() < count) {
            loud(player, payee, true);
            ChaosMistPathway.refuse(player, there ? "You no longer hold what you offered." : "The moment has passed.");
            return false;
        }
        ItemStack paid = held.split(count);
        if (payee instanceof ServerPlayer other && !other.getInventory().add(paid)) other.drop(paid, false);
        emptyChair(player);
        loud(player, payee, false);
        Shade.raise(payee, Shade.PER_DEAL);
        if (complier != payee) Shade.raise(complier, Shade.PER_DEAL);
        ChaosMistPathwayFxHigher.accepted(sl, player, payee, paid);
        ChaosMistPathwayOverseer.dealMade(player, payee, "under the table");
        comply(player, sl, complier, demand);
        Spells.tell(player, Component.literal(name(complier) + ": \"" + demand.title + "\". Done."));
        return true;
    }

    // =========================
    // What it does
    // =========================

    static void comply(ServerPlayer player, ServerLevel sl, LivingEntity who, Demand demand) {
        switch (demand) {
            case LET_GO -> letGo(player, who, Spells.holdLength(who, SPARE_TICKS));
            case LOWER_GUARD -> lowerGuard(who);
            case PUT_DOWN -> Disarm.apply(who, DISARM_TICKS);
            case LEAVE -> leave(player, sl, who);
            case LEND -> {
                Casts.Cast last = Casts.last(who);
                if (last == null) return;
                LENT.put(player, new Lent(last, sl.getGameTime() + LEND_TICKS));
                HudTimer.show(player, LENT_TIMER, last.name(), LEND_TICKS, ChaosMistPathwayFx.GOLD);
                Spells.tell(player, Component.literal("You may cast " + last.name() + " once: pick Make an Offer."));
            }
            case STAND -> {
                spare(who, player, STAND_TICKS);
                if (who instanceof Mob mob) HelpingHand.send(mob, player, foeFor(player, sl, mob), STAND_TICKS, 200);
                else Spells.tell(who, Component.literal("You stand with " + player.getDisplayName().getString() + " for 30 seconds. Your blows do not hurt them."));
            }
        }
    }

    private static @Nullable LivingEntity foeFor(ServerPlayer player, ServerLevel sl, Mob helper) {
        List<LivingEntity> foes = new ArrayList<>(Spells.enemiesAround(player, sl, player.position(), OFFER_RANGE));
        foes.remove(helper);
        return Spells.nearest(foes, helper);
    }

    static void letGo(ServerPlayer player, LivingEntity who, int ticks) {
        ChaosMistPathwayAmbition.release(player, 10);
        player.removeEffect(MobEffects.GLOWING);
        if (Taunt.targetOf(who) == player) Taunt.remove(who);
        if (who instanceof Mob mob) {
            LoseTrack.forget(mob, player);
            Forgotten.apply(mob, player, ticks);
        }
        spare(who, player, ticks);
    }

    /** 'who' cannot harm 'spared' for a while (it ends when the spared one strikes it). */
    static void spare(LivingEntity who, LivingEntity spared, int ticks) {
        Timers.start(who, SPARES + spared.getUUID(), ticks);
    }

    static boolean spares(LivingEntity who, LivingEntity spared) {
        return Timers.active(who, SPARES + spared.getUUID());
    }

    static void lowerGuard(LivingEntity who) {
        Dispel.statuses(who);
        for (var effect : List.of(MobEffects.RESISTANCE, MobEffects.ABSORPTION, MobEffects.FIRE_RESISTANCE)) who.removeEffect(effect);
        who.setAbsorptionAmount(0);
        who.stopUsingItem();
        if (who.level() instanceof ServerLevel sl) {
            net.lukario.circleofinevitability.combat.Dome.closeNear(sl, who.position(), 12, owner -> owner == who);
            if (who instanceof Player player) player.getCooldowns().addCooldown(new ItemStack(net.minecraft.world.item.Items.SHIELD), 100);
            ChaosMistPathwayFxHigher.guardFalls(sl, who);
        }
    }

    private static void leave(ServerPlayer player, ServerLevel sl, LivingEntity who) {
        Vec3 place = player.position();
        if (who instanceof Mob mob) {
            LoseTrack.forget(mob, player);
            Forgotten.apply(mob, player, LEAVE_TICKS);
        } else Spells.tell(who, Component.literal("You agreed to leave. For a minute this place pushes you out."));
        spare(who, player, LEAVE_TICKS);
        Later.repeat(sl, 10, LEAVE_TICKS, tick -> {
            if (!who.isAlive() || who.level() != sl) return false;
            Vec3 away = who.position().subtract(place);
            if (away.horizontalDistance() > LEAVE_RADIUS) return true;
            Vec3 out = away.horizontalDistance() < 0.1 ? new Vec3(1, 0, 0) : new Vec3(away.x, 0, away.z).normalize();
            if (who instanceof Mob mob) {
                Vec3 goal = place.add(out.scale(LEAVE_RADIUS + 6));
                mob.setTarget(null);
                mob.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.2);
            } else Spells.push(who, place, 0.55, 0.1);
            return true;
        });
    }

    /** Once. What does not go off (no one in sight, no room) is still yours. */
    private static void castLent(ServerPlayer player) {
        Lent lent = LENT.get(player);
        if (lent == null || !Casts.recast(player, lent.cast)) return;
        LENT.remove(player);
        HudTimer.hide(player, LENT_TIMER);
    }

    // =========================
    // What breaks a deal
    // =========================

    static boolean attacked(LivingAttackEvent event) {
        return event.getSource().getEntity() instanceof LivingEntity attacker && attacker != event.getEntity() && spares(attacker, event.getEntity());
    }

    static void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof Player attacker && spares(victim, attacker)) {
            Timers.clear(victim, SPARES + attacker.getUUID());
            if (victim instanceof Mob mob) Forgotten.remember(mob, attacker);
        }
        if (DEAL.isEmpty() || !(victim.level() instanceof ServerLevel sl)) return;
        for (ServerPlayer player : List.copyOf(sl.players())) {
            if (!listens(player, victim)) continue;
            boolean own = event.getSource().getEntity() == player;
            snapOut(player, victim, own ? "You struck it. It keeps what you laid on the table." : "Someone struck it. It snaps out of it.");
            if (own) player.getOffhandItem().shrink(ItemWorth.countFor(player.getOffhandItem(), price(player, victim, Demand.LOWER_GUARD)));
        }
    }

    private static void snapOut(ServerPlayer player, LivingEntity target, String why) {
        giveUp(player, target, why);
        ChaosMistPathwayFxHigher.declined((ServerLevel) target.level(), target);
    }

    /** Someone else says its name in chat. */
    static void said(ServerPlayer speaker, String words) {
        if (DEAL.isEmpty()) return;
        String lower = words.toLowerCase(java.util.Locale.ROOT);
        for (ServerPlayer player : speaker.level().players().stream().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).toList()) {
            Deal deal = DEAL.get(player);
            if (deal == null || player == speaker || !(speaker.level() instanceof ServerLevel sl)) continue;
            if (sl.getEntity(deal.target) instanceof LivingEntity target && lower.contains(target.getName().getString().toLowerCase(java.util.Locale.ROOT)))
                snapOut(player, target, speaker.getDisplayName().getString() + " called its name. It snaps out of it.");
        }
    }

    // =========================
    // Third Chair
    // =========================

    static AbilityWheel.Result thirdChair(ServerPlayer player, ServerLevel sl) {
        LivingEntity third = AimCreature.pick(player, sl, OFFER_RANGE, 6);
        if (third == null) return ChaosMistPathway.refuse(player, "Look at the one who shall sit in the third chair.");
        CHAIR.put(player, new Chair(third, sl.getGameTime() + CHAIR_TICKS));
        HudTimer.show(player, CHAIR_TIMER, "Third chair", CHAIR_TICKS, ChaosMistPathwayFx.GOLD);
        ChaosMistPathwayFxHigher.thirdChair(sl, player, third);
        Spells.tell(player, Component.literal(name(third) + " takes the third chair. Pay someone else now, and " + name(third) + " complies."));
        return AbilityWheel.Result.DONE;
    }

    private static void emptyChair(ServerPlayer player) {
        if (CHAIR.remove(player) != null) HudTimer.hide(player, CHAIR_TIMER);
    }

    // =========================
    // Skim
    // =========================

    static AbilityWheel.Result skim(ServerPlayer player, ServerLevel sl) {
        Timers.start(player, SKIM, SKIM_TICKS);
        HudTimer.show(player, SKIM, "Skimming", SKIM_TICKS, ChaosMistPathwayFx.GOLD);
        ChaosMistPathwayFxHigher.skimBegins(sl, player, SKIM_RADIUS, SKIM_TICKS);
        return AbilityWheel.Result.DONE;
    }

    /** Whoever skims what happens at 'from'; friends and the skimmer themself are left alone. */
    private static List<ServerPlayer> skimmers(LivingEntity from) {
        if (skimming || !(from.level() instanceof ServerLevel sl)) return List.of();
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : sl.players()) {
            if (player != from && player.isAlive() && Timers.active(player, SKIM) && player.distanceToSqr(from) <= SKIM_RADIUS * SKIM_RADIUS
                    && !Spells.isFriend(player, from)) out.add(player);
        }
        return out;
    }

    // Passive: A Cut of Everything (Sequence 2). The same as Skim, smaller, and nobody loses anything by it.
    static final float CUT_SHARE = 0.1f;
    static final double CUT_RADIUS = 24;

    /** Whoever has a cut of what happens at 'from'. Who skims it already takes more than that. */
    static List<ServerPlayer> cutTakers(LivingEntity from) {
        if (skimming || !(from.level() instanceof ServerLevel sl)) return List.of();
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : sl.players()) {
            if (player != from && player.isAlive() && player.distanceToSqr(from) <= CUT_RADIUS * CUT_RADIUS && ChaosMistPathway.isChaosMistPathway(player, ChaosMistPathway.BLASPHEMER)
                    && (!Timers.active(player, SKIM) || Spells.isFriend(player, from))) out.add(player);
        }
        return out;
    }

    private static void take(Runnable gain) {
        skimming = true;
        try {
            gain.run();
        } finally {
            skimming = false;
        }
    }

    static void healed(LivingHealEvent event) {
        for (ServerPlayer player : cutTakers(event.getEntity())) take(() -> Healing.apply(player, event.getAmount() * CUT_SHARE));
        float taken = event.getAmount() * SKIM_SHARE;
        if (taken < 0.05f) return;
        for (ServerPlayer player : skimmers(event.getEntity())) {
            event.setAmount(Math.max(0, event.getAmount() - taken));
            take(() -> Healing.apply(player, taken));
            ChaosMistPathwayFxHigher.skimmed(player, event.getEntity());
        }
    }

    /** A blessing on someone else: you get a quarter of its time too. Absorption counts (absorbed power). */
    static void blessed(MobEffectEvent.Added event) {
        MobEffectInstance effect = event.getEffectInstance();
        if (effect == null || !effect.getEffect().value().isBeneficial() || effect.isInfiniteDuration() || effect.getDuration() < 20) return;
        net.minecraft.core.Holder<MobEffect> kind = effect.getEffect();
        for (ServerPlayer player : cutTakers(event.getEntity())) {
            MobEffectInstance own = player.getEffect(kind);                                      // never worse than what you have
            int ticks = Math.round(effect.getDuration() * CUT_SHARE);
            if (ticks >= 20 && (own == null || own.getAmplifier() < effect.getAmplifier() || own.getDuration() < ticks))
                take(() -> player.addEffect(new MobEffectInstance(kind, ticks, effect.getAmplifier())));
        }
        for (ServerPlayer player : skimmers(event.getEntity())) {
            take(() -> player.addEffect(new MobEffectInstance(kind, Math.max(40, Math.round(effect.getDuration() * SKIM_SHARE)), effect.getAmplifier())));
            ChaosMistPathwayFxHigher.skimmed(player, event.getEntity());
        }
    }

    /** A trade of others nearby: a coin falls to you. */
    static void traded(LivingEntity merchant, Player buyer) {
        for (ServerPlayer player : cutTakers(merchant)) {
            if (player == buyer || player.getRandom().nextFloat() >= CUT_SHARE) continue;                              // a tenth of a coin each time
            ItemStack coin = new ItemStack(net.minecraft.world.item.Items.EMERALD);
            if (!player.getInventory().add(coin)) player.drop(coin, false);
        }
        for (ServerPlayer player : skimmers(merchant)) {
            if (player == buyer) continue;
            ItemStack coin = new ItemStack(net.minecraft.world.item.Items.EMERALD);
            if (!player.getInventory().add(coin)) player.drop(coin, false);
            ChaosMistPathwayFxHigher.skimmed(player, merchant);
        }
    }

    /** Something was summoned: a quarter of its life is yours. */
    static void joined(LivingEntity one) {
        if (!(one.level() instanceof ServerLevel sl) || skimmers(one).isEmpty()) return;
        Later.run(sl, 1, () -> {
            if (!one.isAlive() || !Marionette.isSummoned(one)) return;
            for (ServerPlayer player : skimmers(one)) {
                float taken = one.getMaxHealth() * SKIM_SHARE;
                one.setHealth(Math.max(1, one.getHealth() - taken));
                take(() -> Healing.apply(player, taken));
                ChaosMistPathwayFxHigher.skimmed(player, one);
            }
        });
    }

    static String name(LivingEntity who) {
        return who.getDisplayName().getString();
    }

    static void clearState(Player player) {
        if (player instanceof ServerPlayer one) gone(one);
    }
}
