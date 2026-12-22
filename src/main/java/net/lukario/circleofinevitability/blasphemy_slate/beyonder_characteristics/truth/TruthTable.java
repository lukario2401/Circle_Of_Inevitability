package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth;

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
 * Key 5 of the Truth Pathway, Under the Table (Sequence 5): a deal in the middle of a fight. The item in the other hand
 * is offered to one enemy for a Demand; what accepts must comply. A mob weighs the price (the Mist Sphere's Contracts,
 * with this Pathway's Shade and Wants on top); a player is always asked (combat/SidePrompt). The Third Chair pays one
 * and has another comply; Skim takes a share of what others give each other. The Sealed Table is TruthSealedTable.
 *
 * A new demand: one line in Demand, its row's icon, and a case in comply(...).
 */
public final class TruthTable {

    static final int OFFER_COST = 3000;
    static final double OFFER_RANGE = 24;
    static final int QUIET_TICKS = 160;                         // the target listens this long
    static final int ASK_TICKS = 160;                           // 8 seconds to answer
    static final int REFUSED_TICKS = 600;                       // 30 seconds before the same player is asked again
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

    /** One enemy that listens right now. */
    private record Deal(UUID target, long until) {}

    private record Lent(Casts.Cast cast, long until) {}

    private record Chair(LivingEntity who, long until) {}

    private static final PlayerMap<Deal> DEAL = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final PlayerMap<Lent> LENT = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final PlayerMap<Chair> CHAIR = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final String QUIET = "truth_under_the_table", REFUSED = "truth_offer_refused_", SPARES = "truth_spares_", SKIM = "truth_skim",
            CHAIR_TIMER = "truth_third_chair", LENT_TIMER = "truth_lent";
    /** True while Skim itself heals or blesses someone. */
    private static boolean skimming;

    private TruthTable() {}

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
        if (target == null) return Truth.refuse(player, "Look at the one you want to deal with.");
        ItemStack stack = player.getOffhandItem();
        if (ItemWorth.perItem(stack) <= 0) return Truth.refuse(player, "Hold something worth having in your other hand.");
        String why = refusal(player, target);
        if (why != null) return Truth.refuse(player, why);
        LivingEntity payee = target, complier = complier(player, sl, target);
        quiet(player, sl, payee);
        openDemands(player, payee, complier, stack);
        return AbilityWheel.Result.FREE;
    }

    /** The one in the third chair does what the target is paid for; without one the target does it itself. */
    private static LivingEntity complier(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        Chair chair = CHAIR.get(player);
        return chair != null && chair.until > sl.getGameTime() && chair.who.isAlive() && chair.who.level() == sl && chair.who != target ? chair.who : target;
    }

    private static @Nullable String refusal(ServerPlayer player, LivingEntity target) {
        if (!(target instanceof ServerPlayer asked)) return null;
        if (Timers.active(target, REFUSED + player.getUUID()))
            return "They said no. Ask again in " + (Timers.left(target, REFUSED + player.getUUID()) / 20 + 1) + " s.";
        return SidePrompt.isAsked(asked) ? "They have another offer on their mind." : null;
    }

    /** It lowers its weapon and listens. A player fights on while they decide. */
    private static void quiet(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        DEAL.put(player, new Deal(target.getUUID(), sl.getGameTime() + QUIET_TICKS));
        if (target instanceof Mob mob) {
            Root.applyOwned(mob, QUIET, QUIET_TICKS, EnumSet.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES));
            mob.getNavigation().stop();
            Forgotten.apply(mob, player, QUIET_TICKS);
        }
        TruthFxHigher.offer(sl, player, target, QUIET_TICKS);
    }

    static boolean listens(ServerPlayer player, LivingEntity target) {
        Deal deal = DEAL.get(player);
        return deal != null && deal.target.equals(target.getUUID()) && deal.until > target.level().getGameTime();
    }

    private static void loud(ServerPlayer player, @Nullable LivingEntity target) {
        DEAL.remove(player);
        if (target == null) return;
        Root.removeOwned(target, QUIET);
        if (target.level() instanceof ServerLevel sl) TruthFxHigher.offerEnds(sl, player, target);
    }

    private static void openDemands(ServerPlayer player, LivingEntity payee, LivingEntity complier, ItemStack stack) {
        boolean third = payee != complier;
        AbilityList list = AbilityList.create("truth_offer").title((third ? "Pay " : "Offer to ") + name(payee))
                .hint((third ? name(complier) + " complies. " : "") + "You offer: " + stack.getCount() + " " + stack.getHoverName().getString());
        for (Demand demand : Demand.values()) {
            String blocked = blocked(player, complier, demand);
            list.row(TruthFx.SMALL + demand.icon, demand.title, blocked != null ? blocked : hint(player, payee, demand, stack))
                    .description(demand.words + " (" + demand.priceWord + ")").locked(blocked != null);
        }
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) offer(p, payee, complier, Demand.values()[picks.getFirst()]);
        }).onCancel(p -> loud(p, payee)).open(player);
    }

    /** Why this cannot be asked of it, or null. */
    static @Nullable String blocked(ServerPlayer player, LivingEntity complier, Demand demand) {
        if (!demand.bosses && Contracts.isBoss(complier)) return "not a boss";
        return switch (demand) {
            case PUT_DOWN -> complier.getMainHandItem().isEmpty() && complier.getOffhandItem().isEmpty() ? "empty hands" : null;
            case LEND -> Casts.last(complier) == null ? "it cast nothing" : null;
            default -> null;
        };
    }

    /** Reading the Room: the chance a mob accepts, or for a player only what a fair offer would be. */
    static String hint(ServerPlayer player, LivingEntity payee, Demand demand, ItemStack stack) {
        if (payee instanceof Player) {
            double ratio = ratio(player, payee, demand, stack);
            return ratio >= 1 ? "a fair offer" : ratio >= 0.5 ? "a little low" : "far too low";
        }
        return Math.round(chance(player, payee, demand, stack) * 100) + "%";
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
        if (!listens(player, payee) || !payee.isAlive() || !complier.isAlive() || payee.level() != sl || complier.level() != sl) {
            loud(player, payee);
            Truth.refuse(player, "The moment has passed.");
            return;
        }
        double worth = Contracts.worthTo(player, payee, stack);
        if (worth <= 0 || blocked(player, complier, demand) != null || !Spells.paySpirituality(player, OFFER_COST)) {
            loud(player, payee);
            return;
        }
        int count = ItemWorth.countFor(worth, stack.getCount(), price(player, payee, demand));
        if (payee instanceof ServerPlayer asked) {
            ask(player, asked, payee, demand, stack.copyWithCount(count), true, () -> accepted(player, payee, complier, demand, count, stack));
        } else if (player.getRandom().nextDouble() < chance(player, payee, demand, stack)) {
            accepted(player, payee, complier, demand, count, stack);
        } else {
            loud(player, payee);
            TruthFxHigher.declined(sl, payee);
            Spells.tell(player, Component.literal(name(payee) + " pushes it back across the table."));
        }
    }

    private static void ask(ServerPlayer player, ServerPlayer asked, LivingEntity payee, Demand demand, ItemStack item, boolean getsIt, Runnable yes) {
        List<String> lines = new ArrayList<>();
        lines.add(player.getDisplayName().getString() + (getsIt ? " offers you " + item.getCount() + " " + item.getHoverName().getString() + "." : " paid " + name(payee) + " for this."));
        lines.add("Demand: " + demand.title + ". " + demand.words);
        boolean open = SidePrompt.ask(asked, "Under the Table", lines, item, ASK_TICKS, answer -> {
            if (answer.yes() && player.isAlive() && asked.isAlive()) {
                yes.run();
                return;
            }
            Timers.start(asked, REFUSED + player.getUUID(), REFUSED_TICKS);
            loud(player, asked);
            Spells.tell(player, Component.literal(asked.getDisplayName().getString() + " says no."));
        });
        Spells.tell(player, Component.literal(open ? asked.getDisplayName().getString() + " is thinking about it." : "They have another offer on their mind."));
    }

    private static void accepted(ServerPlayer player, LivingEntity payee, LivingEntity complier, Demand demand, int count, ItemStack offered) {
        if (complier != payee && complier instanceof ServerPlayer asked) {
            CHAIR.remove(player);
            ask(player, asked, payee, demand, offered.copyWithCount(count), false, () -> settle(player, payee, complier, demand, count, offered));
        } else settle(player, payee, complier, demand, count, offered);
    }

    /** The item changes hands and the demand is met. False when the item is gone. */
    static boolean settle(ServerPlayer player, LivingEntity payee, LivingEntity complier, Demand demand, int count, ItemStack offered) {
        if (!(player.level() instanceof ServerLevel sl)) return false;
        ItemStack held = player.getOffhandItem();
        if (!ItemStack.isSameItemSameComponents(held, offered) || held.getCount() < count) {
            loud(player, payee);
            Truth.refuse(player, "You no longer hold what you offered.");
            return false;
        }
        ItemStack paid = held.split(count);
        if (payee instanceof ServerPlayer other && !other.getInventory().add(paid)) other.drop(paid, false);
        CHAIR.remove(player);
        HudTimer.hide(player, CHAIR_TIMER);
        loud(player, payee);
        Shade.raise(payee, Shade.PER_DEAL);
        if (complier != payee) Shade.raise(complier, Shade.PER_DEAL);
        TruthFxHigher.accepted(sl, player, payee, paid);
        TruthOverseer.dealMade(player, payee, "under the table");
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
                HudTimer.show(player, LENT_TIMER, last.name(), LEND_TICKS, TruthFx.GOLD);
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
        TruthAmbition.release(player, 10);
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
            TruthFxHigher.guardFalls(sl, who);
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

    private static void castLent(ServerPlayer player) {
        Lent lent = LENT.remove(player);
        HudTimer.hide(player, LENT_TIMER);
        if (!Casts.recast(player, lent.cast)) Truth.refuse(player, lent.cast.name() + " does not answer you.");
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
        for (ServerPlayer player : sl.players()) {
            if (!listens(player, victim)) continue;
            boolean own = event.getSource().getEntity() == player;
            snapOut(player, victim, own ? "You struck it. It keeps what you laid on the table." : "Someone struck it. It snaps out of it.");
            if (own) player.getOffhandItem().shrink(ItemWorth.countFor(player.getOffhandItem(), price(player, victim, Demand.LOWER_GUARD)));
        }
    }

    private static void snapOut(ServerPlayer player, LivingEntity target, String why) {
        loud(player, target);
        AbilityList open = AbilityList.openFor(player);
        if (open != null && open.id().equals("truth_offer")) player.closeContainer();
        if (target instanceof ServerPlayer asked) SidePrompt.withdraw(asked);
        TruthFxHigher.declined((ServerLevel) target.level(), target);
        Spells.tell(player, Component.literal(why));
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
        if (third == null) return Truth.refuse(player, "Look at the one who shall sit in the third chair.");
        CHAIR.put(player, new Chair(third, sl.getGameTime() + CHAIR_TICKS));
        HudTimer.show(player, CHAIR_TIMER, name(third), CHAIR_TICKS, TruthFx.GOLD);
        TruthFxHigher.thirdChair(sl, third);
        Spells.tell(player, Component.literal(name(third) + " takes the third chair. Whoever accepts your next offer is paid, and " + name(third) + " complies."));
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Skim
    // =========================

    static AbilityWheel.Result skim(ServerPlayer player, ServerLevel sl) {
        Timers.start(player, SKIM, SKIM_TICKS);
        HudTimer.show(player, SKIM, "Skimming", SKIM_TICKS, TruthFx.GOLD);
        TruthFxHigher.skimBegins(sl, player, SKIM_RADIUS, SKIM_TICKS);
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
            if (player != from && player.isAlive() && player.distanceToSqr(from) <= CUT_RADIUS * CUT_RADIUS && Truth.isTruth(player, Truth.BLASPHEMER)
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
            TruthFxHigher.skimmed(player, event.getEntity());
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
            TruthFxHigher.skimmed(player, event.getEntity());
        }
    }

    /** A trade nearby: a coin falls to you. */
    static void traded(LivingEntity merchant) {
        for (ServerPlayer player : cutTakers(merchant)) {
            if (player.getRandom().nextFloat() >= CUT_SHARE) continue;                              // a tenth of a coin each time
            ItemStack coin = new ItemStack(net.minecraft.world.item.Items.EMERALD);
            if (!player.getInventory().add(coin)) player.drop(coin, false);
        }
        for (ServerPlayer player : skimmers(merchant)) {
            ItemStack coin = new ItemStack(net.minecraft.world.item.Items.EMERALD);
            if (!player.getInventory().add(coin)) player.drop(coin, false);
            TruthFxHigher.skimmed(player, merchant);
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
                TruthFxHigher.skimmed(player, one);
            }
        });
    }

    static String name(LivingEntity who) {
        return who.getDisplayName().getString();
    }

    static void clearState(Player player) {
        DEAL.remove(player);
        LENT.remove(player);
        CHAIR.remove(player);
        Timers.clear(player, SKIM);
    }
}
