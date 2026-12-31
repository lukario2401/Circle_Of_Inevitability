package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.Asked;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What is said in the chat. Prayers (Sequence 3): whoever writes the three lines of the honorific name is heard, in one message or in three within half a minute;
 * a friend only has to write your name. You see where they are, and send them a thing, a card or yourself. The lines: LINES.
 *
 * Careful what you say (Sequence 0): a small thing you mention happens. One more: a line in WORDS.
 */
public final class FoolPrayers {

    static final List<String> LINES = List.of(
            "The Fool that doesn't belong to this era",
            "The mysterious ruler above the gray fog",
            "The King of Yellow and Black who wields good luck");
    static final int WITHIN = 600, WAITS = 1200, AGAIN = 200, YOURSELF = 8000, WORDS_REST = 200;
    static final double NEAR = 32;

    /** One small thing that happens because you have mentioned it. */
    interface Happens { void now(ServerPlayer you, ServerLevel sl, String said); }
    static final Map<String, Happens> WORDS = new LinkedHashMap<>();

    static {
        WORDS.put("rain", (you, sl, said) -> weather(sl, true, false));
        WORDS.put("storm", (you, sl, said) -> weather(sl, true, true));
        WORDS.put("sun", (you, sl, said) -> weather(sl, false, false));
        WORDS.put("luck", (you, sl, said) -> {
            boolean named = false;
            for (ServerPlayer one : sl.getServer().getPlayerList().getPlayers()) if (one != you && said.contains(one.getGameProfile().name().toLowerCase(java.util.Locale.ROOT))) named |= one.addEffect(new MobEffectInstance(MobEffects.LUCK, 2400, 1));
            if (!named) for (LivingEntity one : Spells.alliesAround(you, sl, you.position(), NEAR)) one.addEffect(new MobEffectInstance(MobEffects.LUCK, 2400, 0));
        });
        WORDS.put("hungry", (you, sl, said) -> sl.addFreshEntity(new ItemEntity(sl, you.getX(), you.getY() + 1.5, you.getZ(), new ItemStack(Items.BREAD, 2))));
        WORDS.put("tired", (you, sl, said) -> you.resetStat(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST)));
        WORDS.put("quiet", (you, sl, said) -> { for (var one : sl.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, you.getBoundingBox().inflate(NEAR), one -> one instanceof net.minecraft.world.entity.animal.Animal && !one.isSilent())) {
            one.setSilent(true);
            Later.run(sl, 1200, () -> one.setSilent(false));
        } });
        WORDS.put("flowers", (you, sl, said) -> {
            for (var pos : net.minecraft.core.BlockPos.betweenClosed(you.blockPosition().offset(-3, -1, -3), you.blockPosition().offset(3, 1, 3))) if (you.getRandom().nextInt(6) == 0 && sl.getBlockState(pos).isAir() && net.minecraft.world.level.block.Blocks.POPPY.defaultBlockState().canSurvive(sl, pos)) sl.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.POPPY.defaultBlockState());
        });
    }

    private record Said(int lines, long until) {}
    private static final Map<UUID, Said> SAID = new HashMap<>();
    /** Who prays to whom, until when: at Sequence 0 all are answered at once. */
    private static final Map<UUID, Map<UUID, Long>> PRAYING = new HashMap<>();
    private static final Until SPOKE = new Until();

    private FoolPrayers() {}

    static void init() { Digestion.addListener((player, sequence) -> { if (sequence == 3 && FoolPathway.isFool(player, 3)) tells(player); }); }

    /** What others have to say. */
    static void tells(ServerPlayer player) { player.sendSystemMessage(Component.literal("Whoever writes these three lines in the chat is heard by you:\n" + String.join("\n", LINES) + "\nFriends only need to write your name.")); }

    private static String plain(String text) { return text.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_]+", " ").trim(); }

    static void says(ServerPlayer who, String text) {
        String said = " " + plain(text) + " ";
        long now = who.level().getServer().overworld().getGameTime();
        Said before = SAID.get(who.getUUID());
        int lines = before != null && before.until > now ? before.lines : 0, first = lines;
        for (int i = 0; i < LINES.size(); i++) if (said.contains(" " + plain(LINES.get(i)) + " ")) lines |= 1 << i;
        boolean whole = lines == (1 << LINES.size()) - 1;
        if (whole) SAID.remove(who.getUUID());
        else if (lines != first) SAID.put(who.getUUID(), new Said(lines, now + WITHIN));
        for (ServerPlayer you : who.level().getServer().getPlayerList().getPlayers()) {
            if (you == who || !FoolPathway.isFool(you, 3) || FoolPathway.sequenceOf(you) > 2 && you.level() != who.level()) continue;
            if (whole || Spells.isFriend(you, who) && said.contains(" " + plain(you.getGameProfile().name()) + " ")) heard(you, who, now, FoolPathway.sequenceOf(you) <= 2 && !whole ? text.strip() : "");
            else if (FoolPathway.sequenceOf(you) <= 2 && said.contains(" wish ") && praying(you).contains(who)) you.sendSystemMessage(Component.literal(who.getGameProfile().name() + ", in a prayer: \"" + text.strip() + "\""));
        }
        words(who, said);
    }

    // ---------- careful what you say ----------

    private static void words(ServerPlayer you, String said) {
        if (!Config.foolWordsComeTrue || !FoolPathway.isFool(you, 0) || !minds(you) || SPOKE.is(you)) return;
        for (var one : WORDS.entrySet()) if (said.contains(" " + one.getKey() + " ") || said.contains(" " + one.getKey() + "s ")) {
            SPOKE.set(you, WORDS_REST);
            ServerLevel sl = you.level();
            Later.run(sl, 20, () -> {
                if (!you.isAlive() || you.level() != sl) return;
                one.getValue().now(you, sl, said);
                you.sendOverlayMessage(Component.literal("You have said it, and so it is"));
            });
            return;
        }
    }

    /** /beyonder words on|off. */
    static boolean minds(ServerPlayer you) { return !Kept.chosen(you, "words", "on").equals("off"); }

    public static boolean words(ServerPlayer you, boolean on) {
        if (!FoolPathway.isFool(you, 0)) return false;
        Kept.choose(you, "words", on ? "on" : "off");
        you.sendSystemMessage(Component.literal(on ? "What you say happens. Be careful." : "What you say are only words."));
        return true;
    }

    private static void weather(ServerLevel sl, boolean rain, boolean thunder) {
        sl.getServer().getWeatherData().setClearWeatherTime(rain ? 0 : 6000);
        sl.getServer().getWeatherData().setRaining(rain);
        sl.getServer().getWeatherData().setRainTime(rain ? 6000 : 0);
        sl.getServer().getWeatherData().setThundering(thunder);
        sl.getServer().getWeatherData().setThunderTime(thunder ? 6000 : 0);
    }

    // ---------- prayers ----------

    static List<ServerPlayer> praying(ServerPlayer you) {
        long now = you.level().getServer().overworld().getGameTime();
        List<ServerPlayer> all = new ArrayList<>();
        Map<UUID, Long> mine = PRAYING.getOrDefault(you.getUUID(), Map.of());
        for (ServerPlayer one : you.level().getServer().getPlayerList().getPlayers()) if (mine.getOrDefault(one.getUUID(), 0L) > now && one.isAlive()) all.add(one);
        return all;
    }

    private static void heard(ServerPlayer you, ServerPlayer who, long now, String text) {
        Map<UUID, Long> mine = PRAYING.computeIfAbsent(you.getUUID(), id -> new HashMap<>());
        if (mine.getOrDefault(who.getUUID(), 0L) - WAITS + AGAIN > now) return;
        mine.put(who.getUUID(), now + WAITS);
        String name = who.getGameProfile().name();
        FormsFx.prays(Eyes.all(who.level()), who, you);
        who.sendOverlayMessage(Component.literal("Above the gray fog somebody has heard you."));
        Asked asked = Asked.of("prayer_" + name, WAITS)
                .option(FoolPathway.icon("sleight_of_hand"), "What is in your hand", "Free", one -> { if (who.isAlive()) thing(one, who); })
                .option(FoolPathway.icon("throw_a_card"), "A card", "Its price", one -> { if (who.isAlive()) card(one, who); })
                .option(FoolPathway.icon("prayers"), "Yourself", YOURSELF + "", one -> comes(one, who));
        if (FoolPathway.sequenceOf(you) == 0 && praying(you).size() > 1) asked
                .option(FoolPathway.icon("throw_a_card"), "A card, for all of them", "Free", one -> praying(one).forEach(each -> cards(one, each)));
        asked.ask(you, Component.literal(name + " prays to you, at " + who.blockPosition().toShortString() + (who.level() == you.level() ? "." : " in another world.") + (text.isEmpty() ? "" : " \"" + text + "\"")));
    }

    static void thing(ServerPlayer you, ServerPlayer who) {
        ItemStack held = you.getMainHandItem();
        if (held.isEmpty()) {
            FoolPathway.refuse(you, "There is nothing in your hand");
            return;
        }
        if (SleightOfHand.isLent(held)) {
            FoolPathway.refuse(you, "It is only borrowed");
            return;
        }
        ItemStack gift = held.copyAndClear();
        who.getInventory().placeItemBackInInventory(gift);
        MysteriesFx.isThere(Eyes.all(who.level()), who);
        who.sendOverlayMessage(Component.literal("Something falls out of the gray fog into your hands."));
        answered(you, who);
    }

    /** It comes true for whoever threatens them, or for them when they are against you. */
    static void card(ServerPlayer you, ServerPlayer who) {
        if (!Spells.paySpirituality(you, FoolPathway.price(you, "throw_a_card", 30))) return;
        cards(you, who);
    }

    private static void cards(ServerPlayer you, ServerPlayer who) {
        ServerLevel sl = who.level();
        LivingEntity target = Spells.isEnemy(you, who) ? who : Spells.nearest(Spells.enemiesAround(who, sl, who.position(), NEAR), who.position());
        answered(you, who);
        if (target == null) {
            FoolPathway.refuse(you, "Nobody threatens them");
            return;
        }
        CardsFx.Card card = Deck.first(you);
        CardsFx.shows(Eyes.all(sl), card, target.getEyePosition().add(0, 1, 0), target.getYHeadRot(), 1, 20, FoolPathway.tag("prayer_card", target));
        Later.run(sl, 20, () -> {
            if (!target.isAlive()) return;
            if (you.level() == sl) Deck.hits(you, target, sl, card, 1, target.getEyePosition().add(0, 1, 0));
            else target.hurtServer(sl, sl.damageSources().indirectMagic(you, you), FoolGrowth.CARD.floatAt(FoolPathway.sequenceOf(you)));
        });
    }

    static void comes(ServerPlayer you, ServerPlayer who) {
        if (!who.isAlive() || !you.isAlive()) return;
        Vec3 there = Teleport.standNear(you, who.level(), who.position().add(Spells.flatLook(who).scale(2)), 4);
        if (there == null || Teleport.isStopped(you)) {
            FoolPathway.refuse(you, "Nothing leads there");
            return;
        }
        if (!Spells.paySpirituality(you, YOURSELF)) return;
        answered(you, who);
        ServerLevel sl = who.level();
        if (sl == you.level() ? Teleport.of(you).fallGuard(60).go(sl, there) : Teleport.of(you).fallGuard(60).goTo(sl, there)) FormsFx.emblem(Eyes.all(sl), you, null, 50, FoolPathway.tag("emblem", you));
    }

    private static void answered(ServerPlayer you, ServerPlayer who) { if (PRAYING.containsKey(you.getUUID())) PRAYING.get(you.getUUID()).remove(who.getUUID()); }

    static void forget(UUID who) {
        SAID.remove(who);
        PRAYING.remove(who);
        PRAYING.values().forEach(all -> all.remove(who));
        SPOKE.end(who);
    }

    static void stops() {
        SAID.clear();
        PRAYING.clear();
        SPOKE.clear();
    }
}
