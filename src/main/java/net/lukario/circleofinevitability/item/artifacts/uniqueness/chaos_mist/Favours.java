package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.HealthDrop;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

import static net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistTuning.*;

/**
 * Debts and Favours (part 7, system 3): what mobs owe the holder and what the holder owes them, per player.
 *
 * Favours owed to you. A mob paid more than its price (Under the Table, part 2) owes favours:
 *
 *   int owed = Favours.fromOverpay(player, mob, worth, price);   // worth >= 125% of price: 1, +1 per further 50%, up to 3
 *   Favours.owe(player, mob, 1);                                 // any other reason a mob should owe one
 *   Favours.owed(player, mob.getUUID()) / total(player) / favours(player)
 *   Favours.spend(player, mob.getUUID());                         // one favour used
 *   Favours.callForHelp(player, attacker);                        // every owing mob near comes (one favour each)
 *
 * When a blow takes the holder below FAVOUR_CALL_BELOW (40%) of their health (combat/HealthDrop), every mob that owes
 * them a favour within FAVOUR_CALL_RADIUS (32 blocks; 16 when the sphere is only carried) comes to help: one helper
 * per favour, a mob owing two comes once and keeps the other for next time. A helper (combat/HelpingHand) fights for
 * them for FAVOUR_HELP_SECONDS, first whatever struck the blow, then leaves them alone for FAVOUR_CALM_SECONDS. Each
 * favour repaid is a deal kept: GRAY_PER_FAVOUR_REPAID Gray. No new call for FAVOUR_CALL_COOLDOWN_SECONDS. A favour
 * fades FAVOUR_FADE_SECONDS (20 minutes) after it was last owed, and goes when its mob dies.
 *
 * Debts you owe. A deal short of the mob's price that it still took goes through on credit (LedgerLinks hears part 2):
 *
 *   Favours.credit(player, mob, worth, price);                         // worth >= 60% of price: you owe the rest
 *   double left = Favours.settle(player, mob.getUUID(), worth);       // an item offered to that mob pays the debt first
 *   Favours.payWithGray(player, mob.getUUID());                        // from the ledger: Gray instead of items
 *   Favours.debts(player) / debt(player, id) / grayToPay(debt)
 *   Favours.onDefault((player, debt) -> ...);                          // a debt came due unpaid
 *
 * A debt comes due DEBT_DUE_SECONDS (10 minutes) after it was made. Paid in items: GRAY_PER_DEBT_PAID Gray. Paid with
 * Gray: DEBT_GRAY_PER_PRICE per whole price owed (5 to 40). Left to come due: DEBT_DEFAULT_HEX Hex, DEBT_DEFAULT_GRAY_LOST
 * Gray gone, and the mob (if near) comes after you for DEBT_DEFAULT_GRUDGE_SECONDS. A debt to a mob that died is gone.
 *
 * Both lists live in the sphere's saved per-player state (persisted player data, kept through death and relogs) and
 * show in the Gray Ledger (GrayLedger), which hears every change. connect() (ChaosMistWiring) adds the 40% call.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Favours {

    private Favours() {}

    /** The sphere's id: its saved state (SealedArtifactItem.state) is where both lists live. */
    static final String ARTIFACT = "chaos_mist";
    static final String FAVOURS = "chaos_mist_favours", DEBTS = "chaos_mist_debts";
    static final String CALL_UNTIL = "chaos_mist_favour_call_until";
    /** On a mob that owes or is owed: its death is looked up in the ledgers. */
    static final String MARK = "chaos_mist_in_ledger";
    private static final int TICK_EVERY = 20;

    /** One mob's favours owed to a player. 'until' is the game time it fades. */
    public record Favour(UUID mob, String name, String type, int count, long until) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.store("Mob", UUIDUtil.CODEC, mob);
            tag.putString("Name", name);
            tag.putString("Type", type);
            tag.putInt("Count", count);
            tag.putLong("Until", until);
            return tag;
        }

        static @Nullable Favour load(CompoundTag tag) {
            UUID id = tag.read("Mob", UUIDUtil.CODEC).orElse(null);
            int count = tag.getIntOr("Count", 0);
            if (id == null || count <= 0) return null;
            return new Favour(id, tag.getStringOr("Name", "?"), tag.getStringOr("Type", ""), count, tag.getLongOr("Until", 0L));
        }
    }

    /**
     * What a player owes one mob: 'owed' in ItemWorth's units (what pays it off in items), 'share' the same as a share of
     * the price (what it costs in Gray), 'due' the game time it comes due.
     */
    public record Debt(UUID mob, String name, String type, double owed, double share, long due) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.store("Mob", UUIDUtil.CODEC, mob);
            tag.putString("Name", name);
            tag.putString("Type", type);
            tag.putDouble("Owed", owed);
            tag.putDouble("Share", share);
            tag.putLong("Due", due);
            return tag;
        }

        static @Nullable Debt load(CompoundTag tag) {
            UUID id = tag.read("Mob", UUIDUtil.CODEC).orElse(null);
            double owed = tag.getDoubleOr("Owed", 0);
            if (id == null || !(owed > 0)) return null;
            return new Debt(id, tag.getStringOr("Name", "?"), tag.getStringOr("Type", ""), owed,
                    tag.getDoubleOr("Share", 0), tag.getLongOr("Due", 0L));
        }
    }

    private static final List<BiConsumer<ServerPlayer, Debt>> DEFAULT_LISTENERS = new CopyOnWriteArrayList<>();
    private static boolean connected;

    /** The 40% call for help. Once, from ChaosMistWiring.connect(). */
    public static synchronized void connect() {
        if (connected) return;
        connected = true;
        HealthDrop.below(FAVOUR_CALL_BELOW, (victim, source, attacker) -> {
            if (victim instanceof ServerPlayer player && ChaosMist.carries(player)) callForHelp(player, attacker);
        });
    }

    /** Told when a debt comes due unpaid (after its cost is taken). Part 2 may end the deal with that mob. */
    public static void onDefault(BiConsumer<ServerPlayer, Debt> listener) {
        if (listener != null) DEFAULT_LISTENERS.add(listener);
    }

    // =========================
    // Favours owed to you
    // =========================

    /** Every favour owed to this player that has not faded, oldest first. */
    public static List<Favour> favours(ServerPlayer player) {
        long now = player.level().getGameTime();
        ListTag list = state(player).getListOrEmpty(FAVOURS);
        List<Favour> out = new ArrayList<>(list.size());
        boolean faded = false;
        for (int i = 0; i < list.size(); i++) {
            Favour favour = Favour.load(list.getCompoundOrEmpty(i));
            if (favour == null || favour.until() <= now) faded = true;
            else out.add(favour);
        }
        if (faded) saveFavours(player, out);
        return out;
    }

    /** Favours this mob owes this player (0 if none). */
    public static int owed(ServerPlayer player, UUID mob) {
        for (Favour favour : favours(player)) if (favour.mob().equals(mob)) return favour.count();
        return 0;
    }

    /** Every favour owed to this player, all mobs together. */
    public static int total(ServerPlayer player) {
        int sum = 0;
        for (Favour favour : favours(player)) sum += favour.count();
        return sum;
    }

    /** 'mob' owes 'player' 'count' more favours (up to FAVOURS_PER_MOB), and its fade clock starts again. Returns what it owes now. */
    public static int owe(ServerPlayer player, Mob mob, int count) {
        if (player == null || mob == null) return 0;
        if (count <= 0 || !mob.isAlive()) return owed(player, mob.getUUID());
        long until = player.level().getGameTime() + FAVOUR_FADE_SECONDS * 20L;
        List<Favour> list = favours(player);
        int now = count;
        for (int i = 0; i < list.size(); i++) {
            Favour old = list.get(i);
            if (!old.mob().equals(mob.getUUID())) continue;
            now = old.count() + count;
            list.remove(i);
            break;
        }
        now = Math.min(Math.max(1, FAVOURS_PER_MOB), now);
        list.add(new Favour(mob.getUUID(), nameOf(mob), typeOf(mob), now, until));
        mob.getPersistentData().putBoolean(MARK, true);
        saveFavours(player, list);
        if (mob.level() instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.WAX_ON, mob.getX(), mob.getY() + mob.getBbHeight() + .2, mob.getZ(), 6, .3, .2, .3, 0);
        player.sendOverlayMessage(Component.literal(nameOf(mob) + " owes you " + (now == 1 ? "a favour" : now + " favours"))
                .withStyle(ChatFormatting.GRAY));
        return now;
    }

    /** How many favours a deal of 'worth' for a mob whose price is 'price' leaves owed (0 below FAVOUR_OVERPAY_AT). */
    public static int favoursFor(double worth, double price) {
        if (!(worth > 0)) return 0;
        if (!(price > 0)) return 1;                                     // it asked nothing and was paid anyway
        double ratio = worth / price;
        if (ratio < FAVOUR_OVERPAY_AT) return 0;
        int extra = FAVOUR_EXTRA_EVERY > 0 ? (int) Math.floor((ratio - FAVOUR_OVERPAY_AT) / FAVOUR_EXTRA_EVERY + 1e-9) : 0;
        return Math.min(Math.max(1, FAVOURS_PER_DEAL), 1 + extra);
    }

    /** A deal of 'worth' for a mob whose price is 'price': the favours it leaves owed are owed. Returns how many it added. */
    public static int fromOverpay(ServerPlayer player, Mob mob, double worth, double price) {
        int count = favoursFor(worth, price);
        if (count > 0) owe(player, mob, count);
        return count;
    }

    /** One favour of this mob used. False if it owed none. */
    public static boolean spend(ServerPlayer player, UUID mob) {
        List<Favour> list = favours(player);
        for (int i = 0; i < list.size(); i++) {
            Favour old = list.get(i);
            if (!old.mob().equals(mob)) continue;
            if (old.count() <= 1) list.remove(i);
            else list.set(i, new Favour(old.mob(), old.name(), old.type(), old.count() - 1, old.until()));
            saveFavours(player, list);
            return true;
        }
        return false;
    }

    /** Takes every favour this mob owes this player away (you broke a deal with it), its debts kept. */
    public static void forgetFavours(ServerPlayer player, UUID mob) {
        List<Favour> list = favours(player);
        if (list.removeIf(f -> f.mob().equals(mob))) saveFavours(player, list);
    }

    /** Takes every favour and debt between this mob and this player away (it died; a test). */
    public static void forget(ServerPlayer player, UUID mob) {
        List<Favour> list = favours(player);
        if (list.removeIf(f -> f.mob().equals(mob))) saveFavours(player, list);
        List<Debt> debts = debts(player);
        if (debts.removeIf(d -> d.mob().equals(mob))) saveDebts(player, debts);
    }

    /** True while a call for help waits out FAVOUR_CALL_COOLDOWN_SECONDS. */
    public static boolean callCoolingDown(ServerPlayer player) {
        return Timers.kept(player).active(CALL_UNTIL);
    }

    /**
     * Every mob near that owes this player a favour comes to help (one helper per favour, up to FAVOUR_HELPERS_PER_CALL,
     * nearest first), first against 'attacker' (may be null). Spends one favour per helper, pays Gray for each, starts
     * the cooldown when any came. Returns how many came. Ignores the cooldown: the 40% call checks it first.
     */
    public static int callForHelp(ServerPlayer player, @Nullable LivingEntity attacker) {
        if (!(player.level() instanceof ServerLevel sl) || !player.isAlive()) return 0;
        if (callCoolingDown(player)) return 0;
        double radius = ChaosMist.awake(player) ? FAVOUR_CALL_RADIUS : FAVOUR_CALL_RADIUS_DORMANT;
        List<Mob> owing = new ArrayList<>();
        for (Favour favour : favours(player)) {
            if (!(sl.getEntity(favour.mob()) instanceof Mob mob) || !mob.isAlive()) continue;
            if (mob == attacker || HelpingHand.isHelping(mob)) continue;           // it cannot help against itself
            if (mob.distanceToSqr(player) > radius * radius) continue;
            owing.add(mob);
        }
        owing.sort(Comparator.comparingDouble(m -> m.distanceToSqr(player)));
        int came = 0;
        for (Mob mob : owing) {
            if (came >= FAVOUR_HELPERS_PER_CALL) break;
            if (!HelpingHand.send(mob, player, attacker, FAVOUR_HELP_SECONDS * 20, FAVOUR_CALM_SECONDS * 20)) continue;
            spend(player, mob.getUUID());
            came++;
            sl.sendParticles(ParticleTypes.WHITE_ASH, mob.getX(), mob.getY() + mob.getBbHeight() / 2, mob.getZ(), 14, .4, .5, .4, .02);
        }
        if (came == 0) return 0;
        Timers.kept(player).start(CALL_UNTIL, FAVOUR_CALL_COOLDOWN_SECONDS * 20);
        GrayBar.add(player, GRAY_PER_FAVOUR_REPAID * came * ChaosMist.rate(player));
        sl.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, .7f, 1.4f);
        player.sendOverlayMessage(Component.literal(came == 1 ? "A favour is repaid: help is coming" : came + " favours repaid: help is coming")
                .withStyle(ChatFormatting.GRAY));
        GrayLedger.changed(player);
        return came;
    }

    // =========================
    // Debts you owe
    // =========================

    /** Every debt this player owes, soonest due first. */
    public static List<Debt> debts(ServerPlayer player) {
        ListTag list = state(player).getListOrEmpty(DEBTS);
        List<Debt> out = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            Debt debt = Debt.load(list.getCompoundOrEmpty(i));
            if (debt != null) out.add(debt);
        }
        out.sort(Comparator.comparingLong(Debt::due));
        return out;
    }

    /** This player's debt to this mob, or null. */
    public static @Nullable Debt debt(ServerPlayer player, UUID mob) {
        for (Debt debt : debts(player)) if (debt.mob().equals(mob)) return debt;
        return null;
    }

    /**
     * A deal of 'worth' for a mob whose price is 'price', short of the price but at least DEBT_CREDIT_FLOOR of it, goes
     * through on credit: the player owes the rest, due in DEBT_DUE_SECONDS. True if it did (the caller accepts the deal);
     * false when it is paid in full (no debt needed) or too short. A second debt to the same mob is added to the first.
     */
    public static boolean credit(ServerPlayer player, Mob mob, double worth, double price) {
        if (player == null || mob == null || !(price > 0) || worth >= price) return false;
        double share = (price - worth) / price;
        if (share > 1 - DEBT_CREDIT_FLOOR + 1e-9) return false;
        long due = player.level().getGameTime() + DEBT_DUE_SECONDS * 20L;
        List<Debt> list = debts(player);
        double owed = price - worth;
        for (int i = 0; i < list.size(); i++) {
            Debt old = list.get(i);
            if (!old.mob().equals(mob.getUUID())) continue;
            owed += old.owed();
            share = Math.min(1, share + old.share());
            due = Math.min(due, old.due());                              // the older debt's day still stands
            list.remove(i);
            break;
        }
        list.add(new Debt(mob.getUUID(), nameOf(mob), typeOf(mob), owed, share, due));
        mob.getPersistentData().putBoolean(MARK, true);
        saveDebts(player, list);
        player.sendOverlayMessage(Component.literal("On credit: you owe " + nameOf(mob) + " the rest")
                .withStyle(ChatFormatting.DARK_GRAY));
        return true;
    }

    /**
     * 'worth' offered to a mob this player owes: it pays the debt first. Returns the worth left over for the deal
     * itself (all of it when there is no debt). A debt paid off in full is a deal kept (GRAY_PER_DEBT_PAID Gray).
     */
    public static double settle(ServerPlayer player, UUID mob, double worth) {
        if (!(worth > 0)) return Math.max(0, worth);
        List<Debt> list = debts(player);
        for (int i = 0; i < list.size(); i++) {
            Debt old = list.get(i);
            if (!old.mob().equals(mob)) continue;
            if (worth >= old.owed() - 1e-9) {
                list.remove(i);
                saveDebts(player, list);
                GrayBar.add(player, GRAY_PER_DEBT_PAID * ChaosMist.rate(player));
                player.sendOverlayMessage(Component.literal("Your debt to " + old.name() + " is paid").withStyle(ChatFormatting.GRAY));
                return worth - old.owed();
            }
            double left = old.owed() - worth;
            list.set(i, new Debt(old.mob(), old.name(), old.type(), left, old.share() * left / old.owed(), old.due()));
            saveDebts(player, list);
            return 0;
        }
        return worth;
    }

    /** What paying this debt off with Gray costs (DEBT_GRAY_PER_PRICE per whole price, DEBT_GRAY_MIN to DEBT_GRAY_MAX). */
    public static int grayToPay(Debt debt) {
        int cost = (int) Math.ceil(debt.share() * DEBT_GRAY_PER_PRICE - 1e-9);
        return Math.clamp(cost, DEBT_GRAY_MIN, Math.max(DEBT_GRAY_MIN, DEBT_GRAY_MAX));
    }

    /** Pays this player's debt to this mob with Gray. False if there is none or the Gray bar holds too little. */
    public static boolean payWithGray(ServerPlayer player, UUID mob) {
        Debt debt = debt(player, mob);
        if (debt == null) return false;
        int cost = grayToPay(debt);
        if (GrayBar.get(player) < cost) return false;
        GrayBar.add(player, -cost);
        List<Debt> list = debts(player);
        list.removeIf(d -> d.mob().equals(mob));
        saveDebts(player, list);
        player.sendOverlayMessage(Component.literal("Your debt to " + debt.name() + " is paid in mist (" + cost + " Gray)")
                .withStyle(ChatFormatting.GRAY));
        return true;
    }

    /** The debt came due unpaid: its cost is taken and it is gone. Public for tests and for part 2. */
    public static void defaultOn(ServerPlayer player, Debt debt) {
        List<Debt> list = debts(player);
        if (!list.removeIf(d -> d.mob().equals(debt.mob()))) return;
        saveDebts(player, list);
        FortuneBars.add(player, FortuneBars.Bar.HEX, DEBT_DEFAULT_HEX);
        GrayBar.add(player, -DEBT_DEFAULT_GRAY_LOST);
        if (player.level() instanceof ServerLevel sl && sl.getEntity(debt.mob()) instanceof Mob mob && mob.isAlive()
                && mob.distanceToSqr(player) <= 48 * 48) {
            if (HelpingHand.isHelping(mob)) HelpingHand.end(mob);
            Taunt.apply(mob, player, DEBT_DEFAULT_GRUDGE_SECONDS * 20);
            sl.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + mob.getBbHeight(), mob.getZ(), 10, .3, .2, .3, .01);
        }
        player.sendSystemMessage(Component.literal("Your debt to " + debt.name() + " came due. The mist takes its share.")
                .withStyle(ChatFormatting.DARK_GRAY));
        for (BiConsumer<ServerPlayer, Debt> listener : DEFAULT_LISTENERS) {
            try {
                listener.accept(player, debt);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.warn("Chaos Mist: a debt default listener failed", e);
            }
        }
    }

    // =========================
    // Internals
    // =========================

    static CompoundTag state(ServerPlayer player) {
        return SealedArtifactItem.state(player, ARTIFACT);
    }

    private static void saveFavours(ServerPlayer player, List<Favour> favours) {
        ListTag list = new ListTag();
        for (Favour favour : favours) list.add(favour.save());
        state(player).put(FAVOURS, list);
        GrayLedger.changed(player);
    }

    private static void saveDebts(ServerPlayer player, List<Debt> debts) {
        ListTag list = new ListTag();
        for (Debt debt : debts) list.add(debt.save());
        state(player).put(DEBTS, list);
        GrayLedger.changed(player);
    }

    static String nameOf(Entity mob) {
        return mob.getDisplayName().getString();
    }

    static String typeOf(Entity mob) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
    }

    // Fading favours and debts coming due, once a second, carried or not (a debt does not wait for the sphere).
    @SubscribeEvent
    public static void onFavoursPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        Player p = event.player();
        if (!(p instanceof ServerPlayer player) || player.level().isClientSide()) return;
        if ((player.level().getGameTime() + player.getId()) % TICK_EVERY != 0) return;
        check(player);
    }

    /** The once-a-second work: faded favours dropped, debts due defaulted. Public for tests (test players do not tick). */
    public static void check(ServerPlayer player) {
        CompoundTag state = state(player);
        if (state.contains(FAVOURS)) favours(player);                       // prunes and tells the ledger
        if (!state.contains(DEBTS)) return;
        long now = player.level().getGameTime();
        for (Debt debt : debts(player)) if (debt.due() <= now) defaultOn(player, debt);
    }

    // A mob that dies owes nothing and is owed nothing.
    @SubscribeEvent
    public static void onFavoursMobDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead instanceof Mob) || !(dead.level() instanceof ServerLevel sl)) return;
        if (!dead.getPersistentData().getBooleanOr(MARK, false)) return;
        for (ServerPlayer player : sl.getServer().getPlayerList().getPlayers()) forget(player, dead.getUUID());
    }
}
