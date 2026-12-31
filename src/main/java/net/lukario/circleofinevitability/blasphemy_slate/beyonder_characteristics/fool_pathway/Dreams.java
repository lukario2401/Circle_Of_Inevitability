package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StructureFinder;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.WhatHappened;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Dream Divination: one more thing to dream about is one dream(...) below. */
final class Dreams {

    static final int ASLEEP = 100, AT_ONCE = 24, LOOKS_OUT = 200, SHAPES = 200, AHEAD = 600, FIVE_MINUTES = 6000, DAY = 24000;
    static final double PLACE = 24, WALL = 24;

    interface Sees { /** False: there was nothing to see. */ boolean sees(ServerPlayer you, ServerLevel sl); }

    record Dream(String id, String name, String does, Sees sees) {}

    static final Map<String, Dream> DREAMS = new LinkedHashMap<>();
    /** Who saw whom, where and when: somebody can be dreamt about for five minutes. */
    private record Seen(UUID who, String name, long tick) {}
    private static final Map<UUID, Map<UUID, Seen>> SEEN = new HashMap<>();
    private static final Until ASLEEP_NOW = new Until(), FORESEES = new Until();

    static {
        dream("a_place", "A place", "What happened here in the last five minutes, as shapes without faces.", Dreams::place);
        dream("the_other_side", "The other side of a wall", "You look out from behind the wall before you for ten seconds.", Dreams::otherSide);
        dream("a_thing", "A thing", "What the thing in your hand does, and what it takes from whoever uses it.", Dreams::thing);
        dream("somebody", "Somebody", "Where they are and what they are doing, if you have seen them in the last five minutes.", Dreams::somebody);
        dream("yourself", "Yourself", "For 30 seconds you see every attack on you half a second before it comes.", (you, sl) -> {
            FORESEES.set(you, FoolPathway.grownTime(you, 9, AHEAD));
            return true;
        });
    }

    private Dreams() {}

    private static void dream(String id, String name, String does, Sees sees) { DREAMS.put(id, new Dream(id, name, does, sees)); }

    static void choose(ServerPlayer player) {
        int many = FoolPathway.sequenceOf(player) <= 2 ? 3 : 1;
        List<String> chosen = chosen(player);
        AbilityList list = AbilityList.create("fool_dreams").title("Dream about").maxPicks(many).confirmLabel("Dream");
        List<Dream> all = List.copyOf(DREAMS.values());
        for (Dream one : all) list.row(FoolPathway.icon("dream_" + one.id), one.name, "").description(one.does).marked(chosen.contains(one.id));
        list.onPick((you, picks) -> {
            List<String> ids = new ArrayList<>();
            for (int pick : picks) if (pick >= 0) ids.add(all.get(pick).id);
            if (ids.isEmpty()) return;
            Kept.choose(you, "dream_divination", String.join(",", ids));
            FoolPathway.fire(you, "dream_divination");
        }).open(player);
    }

    private static List<String> chosen(Player player) { return List.of(Kept.chosen(player, "dream_divination", "yourself").split(",")); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        if (ASLEEP_NOW.is(player)) return FoolPathway.refuse(player, "You are dreaming already");
        List<String> about = chosen(player);
        FoolDeeds.asked(player);
        if (sequence <= 2) {                                                                                    // with open eyes
            for (String one : about) sees(player, sl, one);
            FateFx.dreams(Eyes.all(sl), player, AT_ONCE, FoolPathway.tag("dream", player));
            return AbilityWheel.Result.DONE;
        }
        int ticks = sequence <= 4 ? AT_ONCE : ASLEEP;
        ASLEEP_NOW.set(player, ticks);
        FateFx.dreams(Eyes.all(sl), player, ticks, FoolPathway.tag("dream", player));
        if (sequence > 4) Root.applyOwned(player, "fool_dreams", ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
        Later.run(sl, ticks, () -> { if (player.isAlive() && ASLEEP_NOW.end(player.getUUID())) sees(player, sl, about.getFirst()); });
        return AbilityWheel.Result.DONE;
    }

    /** A blow wakes you. */
    static void struck(LivingEntity who) {
        if (!ASLEEP_NOW.is(who) || !(who.level() instanceof ServerLevel sl)) return;
        ASLEEP_NOW.end(who.getUUID());
        Root.removeOwned(who, "fool_dreams");
        FateFx.dreamEnds(Eyes.all(sl), who, FoolPathway.tag("dream", who));
    }

    static boolean sees(ServerPlayer you, ServerLevel sl, String id) {
        Dream dream = DREAMS.getOrDefault(id, DREAMS.get("yourself"));
        boolean something = dream.sees.sees(you, sl);
        if (!something) you.sendOverlayMessage(Component.literal(dream.name + ": you dream of nothing"));
        return something;
    }

    // ---------- the dreams ----------

    private static boolean place(ServerPlayer you, ServerLevel sl) {
        var deeds = WhatHappened.near(sl, you.position(), FoolPathway.grownReach(you, 9, PLACE), FoolPathway.sequenceOf(you) <= 3 ? DAY : FIVE_MINUTES);
        int n = 0;
        for (var deed : deeds) {
            if (n >= 12) break;
            String does = deed.does();
            FateFx.Shape shape = does.startsWith("struck") || does.startsWith("killed") ? FateFx.Shape.STRIKES : does.startsWith("died") ? FateFx.Shape.FALLS : does.startsWith("used") ? FateFx.Shape.TALKS : does.startsWith("opened") || does.startsWith("broke") ? FateFx.Shape.KNEELS : FateFx.Shape.STANDS;
            Later.run(sl, 1 + 6 * n, () -> FateFx.shape(you, deed.at(), you.getRandom().nextFloat() * 360, shape, SHAPES));
            you.sendSystemMessage(Component.literal("§7Somebody " + does + ", " + deed.ago(sl)));
            n++;
        }
        return n > 0;
    }

    private static boolean otherSide(ServerPlayer you, ServerLevel sl) {
        Teleport.WallPass pass = Teleport.throughWall(you, sl, WALL, FoolPathway.grownReach(you, 9, 6));
        if (pass == null) return false;
        Vec3 out = pass.exit().subtract(pass.face()).normalize();
        FateFx.looksOut(Eyes.all(sl), pass.exit(), out, LOOKS_OUT, FoolPathway.tag("looks_out", you));
        return Elsewhere.look(you, sl, pass.exit()).lasts(FoolPathway.grownTime(you, 9, LOOKS_OUT)).go();
    }

    private static boolean thing(ServerPlayer you, ServerLevel sl) {
        ItemStack stack = you.getMainHandItem();
        if (stack.isEmpty() && FoolPathway.aimedThing(you, 8) instanceof ItemEntity item) stack = item.getItem();
        if (stack.isEmpty()) return false;
        you.sendSystemMessage(Component.literal("§6" + stack.getHoverName().getString()));
        List<Component> lines = stack.getTooltipLines(Item.TooltipContext.of(sl), you, TooltipFlag.ADVANCED);
        for (int i = 1; i < Math.min(lines.size(), 14); i++) you.sendSystemMessage(lines.get(i));
        return true;
    }

    private static boolean somebody(ServerPlayer you, ServerLevel sl) {
        Map<UUID, Seen> seen = SEEN.getOrDefault(you.getUUID(), Map.of());
        Seen last = seen.values().stream().filter(one -> sl.getGameTime() - one.tick <= (FoolPathway.sequenceOf(you) <= 3 ? DAY : FIVE_MINUTES)).max(Comparator.comparingLong(Seen::tick)).orElse(null);
        if (last == null) return false;
        LivingEntity who = null;
        for (ServerLevel world : sl.getServer().getAllLevels()) if (world.getEntity(last.who) instanceof LivingEntity one) who = one;
        if (who == null || Information.blocked(you, who)) return false;
        String does = who instanceof Mob mob && mob.getTarget() != null ? "hunts " + mob.getTarget().getName().getString() : who.isSleeping() ? "sleeps" : who.isUsingItem() ? "uses " + who.getUseItem().getHoverName().getString() : who.getDeltaMovement().horizontalDistanceSqr() > .002 ? "walks" : "stands there";
        String where = who.level() == sl ? Math.round(who.distanceTo(you)) + " blocks to the " + StructureFinder.direction(you.position(), who.position()) : "in " + who.level().dimension().identifier().getPath().replace('_', ' ');
        you.sendSystemMessage(Component.literal("§6" + last.name + "§f " + does + ", " + where));
        if (FoolPathway.sequenceOf(you) <= 6) Elsewhere.look(you, (ServerLevel) who.level(), who.getEyePosition()).lasts(LOOKS_OUT).go();
        return true;
    }

    /** Half a second before it comes: FoolPassives shows it. */
    static boolean foresees(LivingEntity you) { return FORESEES.is(you); }

    /** Whoever you look at has been seen. */
    static void tick(ServerPlayer you, ServerLevel sl, long time) {
        if (time % 10 != 0) return;
        LivingEntity one = Spells.aimLiving(you, sl, 48, false, who -> true);
        if (one == null) return;
        Map<UUID, Seen> seen = SEEN.computeIfAbsent(you.getUUID(), id -> new HashMap<>());
        seen.values().removeIf(old -> sl.getGameTime() - old.tick > DAY);
        seen.put(one.getUUID(), new Seen(one.getUUID(), one.getDisplayName().getString(), sl.getGameTime()));
    }

    /** The last creature you looked at. */
    static @Nullable UUID lastSeen(LivingEntity you) { return SEEN.getOrDefault(you.getUUID(), Map.of()).values().stream().max(Comparator.comparingLong(Seen::tick)).map(Seen::who).orElse(null); }

    /** The same, if it is not longer ago than this. */
    static @Nullable UUID seenLately(LivingEntity you, int ticks) {
        return SEEN.getOrDefault(you.getUUID(), Map.of()).values().stream().filter(one -> you.level().getGameTime() - one.tick <= ticks).max(Comparator.comparingLong(Seen::tick)).map(Seen::who).orElse(null);
    }

    static void forget(UUID who) {
        SEEN.remove(who);
        ASLEEP_NOW.end(who);
        FORESEES.end(who);
    }

    static void stops() {
        SEEN.clear();
        ASLEEP_NOW.clear();
        FORESEES.clear();
    }
}
