package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.LoomPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Connection;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Loom and the Web of the Eternal Edict Pathway (key 7, Fate's Attendant, Sequence 3): a sentence is woven into
 * someone's fate, "when the Husk strikes me, the sky falls on it", and comes true by itself. What it can say, and what
 * then happens, is combat/FateWeave; a new half is one line there and shows on the loom at once. Here is whom it can be
 * laid on, what it costs, how many one weaver can hold, and what a weave that is too great does to them.
 *
 * The Loom opens a screen (client/blade_of_fate/LoomScreen). The server remembers whose fates it sent and checks
 * everything that comes back (woven).
 */
public final class EternalEdictLoom {

    static final double LOOM_RANGE = 32, LOOM_REACH = 64;
    static final int FATES = 8;                                 // as many as the screen lists
    public static final int LEAST = 20000, MOST = 45000;        // what one weave costs at least and at most
    /** From this price on a weave is too great for Sequence 3 and hurts the weaver. */
    public static final int GREAT = 35000;
    static final float BACKLASH_SHARE = 0.15f;
    static final int BACKLASH_TICKS = 1200;
    static final Identifier BACKLASH_ID = Physique.id("blade_of_fate_backlash");
    private static final String BACKLASH = "blade_of_fate_backlash";

    static final int WEB_COST = 25000;
    public static final float WEB_PRICE = 1.5f;                 // a weave laid on the whole web costs this much more
    static final int WEB_TICKS = 600, WEB_MOST = 40;
    private static final String WEB = "blade_of_fate_web";

    private static final int RGB = EternalEdictFx.SILVER & 0xFFFFFF, RED = EternalEdictFx.CUT & 0xFFFFFF;

    /** What one press of Weave made: one weave, or one on everyone in the web. */
    record Held(UUID id, String name, String sentence, boolean good, List<FateWeave.Weave> weaves) {
        boolean isOver() { return weaves.stream().allMatch(FateWeave.Weave::isOver); }
        List<FateWeave.Weave> left() { return weaves.stream().filter(weave -> !weave.isOver()).toList(); }
    }

    private record Web(List<UUID> caught, long until) {}

    /** Whose fates each weaver's screen shows, in the order they were sent. There as long as the screen is open. */
    private static final PlayerMap<List<UUID>> SHOWN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT);
    private static final PlayerMap<Web> WEBS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);
    /** Outlives a relog, as the weaves do. */
    private static final Map<UUID, List<Held>> HELD = new HashMap<>();

    static {
        FateWeave.addLook("sky", (h, at, ticks) -> EternalEdictFxHighest.skyFalls(h.sl, at, ticks));
        FateWeave.addLook("heart", (h, at, ticks) -> EternalEdictFxHighest.heartStops(h.sl, h.target));
        FateWeave.addListener((weave, moment, target) -> {
            if (moment == FateWeave.Moment.CAME_TRUE && target != null && target.level() instanceof ServerLevel sl)
                EternalEdictFxHighest.cameTrue(sl, target, weave.then().good());
        });
    }

    private EternalEdictLoom() {}

    // =========================
    // What a weaver can do
    // =========================

    /** 3 to 0; a weaker one (a lent power) weaves as Sequence 3. */
    static int sequence(LivingEntity weaver) {
        for (int s = 0; s < EternalEdict.FATES_ATTENDANT; s++) if (Beyonder.hasSequence(weaver, s)) return s;
        return EternalEdict.FATES_ATTENDANT;
    }

    /** How many weaves they can hold at once. */
    static int slots(int sequence) { return 9 - 2 * sequence; }

    /** How often one comes true (0: as often as it happens). */
    static int times(int sequence) { return sequence == 0 ? 0 : 4 - sequence; }

    /** How long one waits, without threads: 2 minutes, and one more for each Sequence. */
    static int lasts(int sequence) { return 2400 + 1200 * (3 - sequence); }

    static double webRadius(int sequence) { return new double[]{64, 48, 32, 24}[sequence]; }

    /** What it takes to weave these two together. The screen shows the same. */
    public static int price(FateWeave.When when, FateWeave.Then then, boolean web) {
        int price = Math.clamp(Math.round(then.price() * when.rarity() / 100f) * 100, LEAST, MOST);
        return web ? Math.round(price * WEB_PRICE) : price;
    }

    static String timesText(int times) {
        return times == 0 ? "as often as it happens" : times == 1 ? "once" : times == 2 ? "twice" : times + " times";
    }

    static String description(ServerPlayer player) {
        int s = player == null ? 3 : sequence(player);
        return "Weave a sentence into someone's fate: when this happens to them, then that follows. For the enemy or friend you look at, yourself, "
                + "or anyone you hold threads of. It waits " + lasts(s) / 1200 + " minutes and comes true " + timesText(times(s)) + "; each thread you hold makes it 10% stronger and longer. "
                + "You hold " + slots(s) + " at once. 20,000 to 45,000 spirituality, shown before you weave."
                + (s == 3 ? " From 35,000 on it is too great for you yet: 15% of your health is gone for a minute." : "");
    }

    static String webDescription(ServerPlayer player) {
        int s = player == null ? 3 : sequence(player);
        return "Tie together the fates of everything hostile within " + (int) webRadius(s) + " blocks for 30 seconds. "
                + "The next weave you lay on any of them on the Loom is laid on all of them, for one and a half times its price, and counts as one.";
    }

    // =========================
    // Opening
    // =========================

    static AbilityWheel.Result openLoom(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> fates = fates(player, sl);
        SHOWN.put(player, fates.stream().map(LivingEntity::getUUID).toList());
        send(player, fates);
        EternalEdictFxHighest.loomOpens(sl, player);
        return AbilityWheel.Result.FREE;                        // paid when something is woven
    }

    /** Whom they can weave for: one of the web, the enemy or friend looked at, themself, and whom they hold threads of. */
    static List<LivingEntity> fates(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> all = new ArrayList<>();
        LivingEntity enemy = Spells.aimEnemy(player, sl, LOOM_RANGE), friend = Spells.aimAlly(player, sl, LOOM_RANGE);
        List<LivingEntity> web = web(player);
        add(all, player, enemy);
        if (!web.isEmpty() && (enemy == null || !web.contains(enemy))) add(all, player, Spells.nearest(web, player));
        add(all, player, friend);
        all.add(player);
        for (FateThreads.Hold hold : FateThreads.of(player)) {
            if (all.size() >= FATES) break;
            add(all, player, Connection.find(sl.getServer(), hold.target()));
        }
        return all;
    }

    private static void add(List<LivingEntity> all, ServerPlayer player, @Nullable LivingEntity one) {
        if (one != null && one != player && !all.contains(one) && FateWeave.canLay(player, one)) all.add(one);
    }

    private static void send(ServerPlayer player, List<LivingEntity> fates) {
        List<LivingEntity> web = web(player);
        List<LoomPacket.Fate> sent = new ArrayList<>();
        for (LivingEntity one : fates) {
            int side = one == player ? LoomPacket.YOU : Spells.isFriend(player, one) ? LoomPacket.FRIEND : LoomPacket.ENEMY;
            sent.add(new LoomPacket.Fate(nameOf(one), BuiltInRegistries.ENTITY_TYPE.getKey(one.getType()).toString(), side, one instanceof Player,
                    one.getHealth() / one.getMaxHealth(), Math.round(one.getMaxHealth()), one == player ? 0 : FateThreads.count(player, one), web.contains(one) ? web.size() : 0));
        }
        List<LoomPacket.Woven> woven = new ArrayList<>();
        for (Held held : held(player)) {
            List<FateWeave.Weave> left = held.left();
            woven.add(new LoomPacket.Woven(held.id, held.name + (left.size() > 1 ? " (" + left.size() + ")" : ""), held.sentence, held.good,
                    left.stream().mapToInt(FateWeave.Weave::timesLeft).max().orElse(0), left.stream().mapToInt(FateWeave.Weave::ticksLeft).max().orElse(0) / 20));
        }
        int s = sequence(player);
        PacketHandler.sendToPlayer(new LoomPacket(sent, woven, s, slots(s), times(s), lasts(s) / 20, SoulCore.getSpirituality(player), Spells.costFor(player, 1f)), player);
    }

    /** How a sentence calls them: "the Husk", but "Steve". */
    public static String nameOf(LivingEntity one) {
        String name = one.getDisplayName().getString();
        return one instanceof Player || one.hasCustomName() ? name : "the " + name;
    }

    /** What this one has woven on the Loom and is still waiting, oldest first. */
    static List<Held> held(Player player) {
        return held(player.getUUID());
    }

    private static List<Held> held(UUID weaver) {
        List<Held> all = HELD.get(weaver);
        if (all == null) return List.of();
        all.removeIf(Held::isOver);
        if (all.isEmpty()) HELD.remove(weaver);
        return List.copyOf(all);
    }

    // =========================
    // From the screen
    // =========================

    /** Weave was pressed: whose fate (its number on the screen), and the two halves. */
    public static void woven(ServerPlayer player, int fate, String when, String then) {
        List<UUID> shown = SHOWN.get(player);
        closed(player);
        if (shown == null || fate < 0 || fate >= shown.size() || !ready(player)) return;
        LivingEntity target = Connection.find(((ServerLevel) player.level()).getServer(), shown.get(fate));
        if (target == null && shown.get(fate).equals(player.getUUID())) target = player;
        if (target == null) EternalEdict.refuse(player, "They are gone. There is nothing to weave into.");
        else weave(player, target, when, then);
    }

    /** The small x beside something woven. The screen is still open and is shown what is left. */
    public static void unpicked(ServerPlayer player, UUID id) {
        if (!SHOWN.has(player)) return;
        for (Held held : held(player)) if (held.id.equals(id)) held.left().forEach(FateWeave::unpick);
        // the same fates under the same numbers: only the list beside them has changed
        List<LivingEntity> fates = new ArrayList<>();
        List<UUID> still = new ArrayList<>();
        for (UUID one : SHOWN.get(player)) {
            LivingEntity who = one.equals(player.getUUID()) ? player : Connection.find(((ServerLevel) player.level()).getServer(), one);
            if (who == null || !who.isAlive()) continue;
            fates.add(who);
            still.add(one);
        }
        SHOWN.put(player, still);
        send(player, fates);
    }

    /** The screen is gone. */
    public static void closed(ServerPlayer player) {
        if (SHOWN.remove(player) != null && player.level() instanceof ServerLevel sl) EternalEdictFxHighest.loomCloses(sl, player);
    }

    private static boolean ready(ServerPlayer player) {
        if (!player.isAlive() || !Beyonder.hasSequence(player, EternalEdict.FATES_ATTENDANT) || !(player.level() instanceof ServerLevel)) return false;
        if (!Root.has(player, RootRestriction.ABILITIES)) return true;
        EternalEdict.refuse(player, "You are held. Your hands do not reach the loom.");
        return false;
    }

    // =========================
    // Weaving
    // =========================

    /** Why this cannot be woven, or null when it can. */
    static @Nullable String wrong(ServerPlayer player, LivingEntity target, FateWeave.@Nullable When when, FateWeave.@Nullable Then then) {
        if (when == null || then == null) return "The sentence is not finished.";
        boolean self = target == player, friend = self || Spells.isFriend(player, target);
        if (then.sequence() < sequence(player)) return "You cannot weave that before Sequence " + then.sequence() + ".";
        if (then.good() != friend) return friend ? "You would not do that to a friend." : "That is not for an enemy.";
        if (self && (when.selfWords() == null || then.selfWords() == null)) return "That cannot be said of yourself.";
        if (!FateWeave.canLay(player, target)) return "Nothing holds in the fate of " + nameOf(target) + ".";
        if (!self && FateThreads.count(player, target) == 0 && !webbed(player, target)
                && (target.level() != player.level() || target.distanceTo(player) > LOOM_REACH || !Spells.canBeChosen(player, target)))
            return capital(nameOf(target)) + " is out of your reach, and you hold no thread of " + (target instanceof Player ? "them." : "it.");
        int slots = slots(sequence(player));
        return held(player).size() >= slots ? "You hold " + slots + " weaves, and no more. Unpick one first." : null;
    }

    /** Lays it, and pays. False, with the reason said, when it was not woven. */
    static boolean weave(ServerPlayer player, LivingEntity target, String whenId, String thenId) {
        FateWeave.When when = FateWeave.when(whenId);
        FateWeave.Then then = FateWeave.then(thenId);
        String wrong = wrong(player, target, when, then);
        if (wrong != null) {
            EternalEdict.refuse(player, wrong);
            return false;
        }
        boolean web = webbed(player, target);
        List<LivingEntity> targets = web ? web(player) : List.of(target);
        int price = price(when, then, web);
        if (!Spells.paySpirituality(player, price)) return false;
        String name = web ? "each of them" : nameOf(target);
        boolean person = !web && target instanceof Player;
        Held held = new Held(UUID.randomUUID(), web ? "The web" : target == player ? "You" : capital(nameOf(target)),
                FateWeave.sentence(when, then, name, target == player, person), then.good(), new ArrayList<>());
        for (LivingEntity one : targets) lay(player, one, when, then, held);
        HELD.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).add(held);
        if (web) endWeb(player);
        player.sendSystemMessage(Component.literal("Woven: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(held.sentence).withStyle(then.good() ? ChatFormatting.AQUA : ChatFormatting.WHITE)));
        if (sequence(player) == EternalEdict.FATES_ATTENDANT && price >= GREAT) backlash(player);
        return true;
    }

    private static void lay(ServerPlayer player, LivingEntity one, FateWeave.When when, FateWeave.Then then, Held held) {
        int s = sequence(player);
        float grip = one == player ? 1 : EternalEdict.grip(player, one);
        String name = nameOf(one), happened = FateWeave.named(then.words(), name), mine = then.selfWords();
        FateWeave.Weave weave = FateWeave.on(one).by(player).when(when.id()).then(then.id()).times(times(s)).lasts(Math.round(lasts(s) * grip))
                .strength(EternalEdict.growth(player, EternalEdict.FATES_ATTENDANT) * grip)
                .onTrue(h -> {
                    boolean own = h.target == h.weaver && mine != null;
                    if (h.weaver instanceof ServerPlayer weaver)
                        weaver.sendOverlayMessage(Component.literal("It was woven: " + (own ? mine : happened) + ".").withStyle(then.good() ? ChatFormatting.AQUA : ChatFormatting.WHITE));
                    if (h.target != h.weaver) Spells.tell(h.target, Component.literal("What was woven into your fate comes true."));
                })
                .onEnd(end -> {
                    held(player.getUUID());                     // what is over is not kept, even if they never come back
                    if (end == FateWeave.End.TIME && find(player) instanceof ServerPlayer weaver && held.isOver())
                        Spells.tell(weaver, Component.literal("A thread runs out: \"" + held.sentence + "\""));
                }).lay();
        if (weave == null) return;
        held.weaves.add(weave);
        if (one.level() instanceof ServerLevel sl) EternalEdictFxHighest.woven(sl, player, one, then.good());
        if (one != player) Spells.tell(one, Component.literal(then.good() ? player.getDisplayName().getString() + " weaves something good into your fate."
                : "Something has been woven into your fate."));
    }

    /** The body this weaver has now (a relog gives them a new one). */
    private static @Nullable LivingEntity find(ServerPlayer player) {
        return player.level() instanceof ServerLevel sl ? Connection.find(sl.getServer(), player.getUUID()) : null;
    }

    private static String capital(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** Too great a weave: the threads snap back, and a part of the weaver's life is gone for a minute. Never more than one part. */
    private static void backlash(ServerPlayer player) {
        if (MaxHealthDrain.drained(player, BACKLASH_ID) <= 0) MaxHealthDrain.drain(player, BACKLASH_ID, player.getMaxHealth() * BACKLASH_SHARE);
        Timers.start(player, BACKLASH, BACKLASH_TICKS);
        HudTimer.show(player, BACKLASH, "Backlash", BACKLASH_TICKS, RED);
        Spells.tell(player, Component.literal("The weave is too great for you. 15% of your health is gone for a minute."));
        if (player.level() instanceof ServerLevel sl) EternalEdictFxHighest.backlash(sl, player);
    }

    // =========================
    // The Web
    // =========================

    static AbilityWheel.Result theWeb(ServerPlayer player, ServerLevel sl) {
        double radius = webRadius(sequence(player));
        List<LivingEntity> caught = Spells.enemiesAround(player, sl, player.position(), radius);
        // what is hostile, or has been picked out by a thread: no herd of cows takes up the web
        caught.removeIf(one -> !Spells.isFoe(player, one) && FateThreads.count(player, one) == 0 || !Spells.canBeChosen(player, one) || !FateWeave.canLay(player, one));
        if (caught.isEmpty()) return EternalEdict.refuse(player, "There is no enemy within " + (int) radius + " blocks to catch.");
        caught.sort(Comparator.comparingDouble(one -> one.distanceToSqr(player)));
        if (caught.size() > WEB_MOST) caught = new ArrayList<>(caught.subList(0, WEB_MOST));
        WEBS.put(player, new Web(caught.stream().map(LivingEntity::getUUID).toList(), sl.getGameTime() + WEB_TICKS));
        for (LivingEntity one : caught) EntitySight.show(player, one, WEB_TICKS);
        HudTimer.show(player, WEB, caught.size() == 1 ? "1 in the web" : caught.size() + " in the web", WEB_TICKS, RGB);
        EternalEdictFxHighest.web(sl, player, caught, radius, WEB_TICKS);
        player.sendOverlayMessage(Component.literal("Your next weave on any of them is laid on all " + (caught.size() == 1 ? "of it" : caught.size()) + ".").withStyle(ChatFormatting.GRAY));
        return AbilityWheel.Result.DONE;
    }

    /** Whoever is caught in this one's web now and still can be woven for. */
    static List<LivingEntity> web(Player player) {
        Web web = WEBS.get(player);
        if (web == null || !(player.level() instanceof ServerLevel sl)) return List.of();
        List<LivingEntity> all = new ArrayList<>();
        if (web.until > sl.getGameTime()) for (UUID id : web.caught)
            if (sl.getEntity(id) instanceof LivingEntity one && FateWeave.canLay(player, one) && !Spells.isFriend(player, one)) all.add(one);
        if (all.isEmpty()) endWeb(player);
        return all;
    }

    private static boolean webbed(Player player, LivingEntity one) {
        return WEBS.has(player) && web(player).contains(one);
    }

    private static void endWeb(Player player) {
        if (WEBS.remove(player) != null) HudTimer.hide(player, WEB);
    }

    // =========================
    // Events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 20 != 0 || MaxHealthDrain.drained(player, BACKLASH_ID) <= 0 || Timers.active(player, BACKLASH)) return;
        MaxHealthDrain.clear(player, BACKLASH_ID);
        HudTimer.hide(player, BACKLASH);
    }

    /** True stops the blow. (What is woven listens for itself: FateWeave.) */
    static boolean attacked(LivingAttackEvent event) {
        return false;
    }

    static void hurt(LivingHurtEvent event) {}

    /** What is woven stays: only its own end, or five minutes without the weaver, undoes it. The backlash runs out by itself. */
    static void clearState(Player player) {
        if (player instanceof ServerPlayer one) closed(one);
        endWeb(player);
    }

    /** For tests: nothing of this weaver's is left. */
    static void forget(ServerPlayer player) {
        held(player).forEach(held -> held.left().forEach(FateWeave::unpick));
        HELD.remove(player.getUUID());
        MaxHealthDrain.clear(player, BACKLASH_ID);
        Timers.clear(player, BACKLASH);
        clearState(player);
    }
}
