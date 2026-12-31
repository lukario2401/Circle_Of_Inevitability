package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.WhatHappened;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Parasite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a Fool knows without asking: A good memory (9), Who is behind the door (8) and You know everybody (6).
 *
 * The memory is a list for each kind of thing (Kind), kept with the player, the newest first: another kind is one more line in Kind and one
 * remembers(you, kind, key, says, sl, pos) wherever it is learnt. /beyonder memory shows all of it, and a pick lets the dowsing rod lead there.
 */
public final class FoolMemory {

    /** What there is to remember, how many of each, and the icon beside it. */
    enum Kind {
        CHEST("What lies where", 60, "hide_a_thing"), SIGN("What was written", 40, "speak_the_future"), PLACE("Where you have been", 80, "dowsing_rod");

        final String title, icon;
        final int most;

        Kind(String title, int most, String icon) {
            this.title = title;
            this.most = most;
            this.icon = icon;
        }

        String key() { return "fool_memory_" + name().toLowerCase(java.util.Locale.ROOT); }
    }

    static final int LISTS = 6, LAST = 24000;
    static final double DOOR = 2.5, WIDE = 2.5, READS = 6, KNOWS = 24;
    private static final Map<UUID, BlockPos> OPEN = new HashMap<>();
    private static final Map<UUID, UUID> TOLD = new HashMap<>();

    private FoolMemory() {}

    // ---------- a good memory ----------

    static ListTag of(Player you, Kind kind) { return Kept.of(you).getListOrEmpty(kind.key()); }

    static void remembers(ServerPlayer you, Kind kind, String key, String says, ServerLevel sl, BlockPos pos) {
        ListTag all = of(you, kind).copy();
        for (int i = all.size() - 1; i >= 0; i--) if (all.getCompoundOrEmpty(i).getStringOr("key", "").equals(key)) all.remove(i);
        while (all.size() >= kind.most) all.remove(0);
        CompoundTag one = new CompoundTag();
        one.putString("key", key);
        one.putString("says", says);
        one.putString("world", sl.dimension().identifier().toString());
        one.putLong("pos", pos.asLong());
        all.add(one);
        Kept.of(you).put(kind.key(), all);
    }

    private static boolean knows(Player you, Kind kind, String key) {
        ListTag all = of(you, kind);
        for (int i = 0; i < all.size(); i++) if (all.getCompoundOrEmpty(i).getStringOr("key", "").equals(key)) return true;
        return false;
    }

    private static String at(ServerLevel sl, BlockPos pos) { return sl.dimension().identifier() + "/" + pos.asLong(); }

    static void opens(ServerPlayer you, BlockPos pos) { if (FoolPathway.isFool(you, 9) && you.level().getBlockEntity(pos) instanceof Container) OPEN.put(you.getUUID(), pos.immutable()); }

    /** It is shut again: what lies in it now is what you remember. */
    static void shuts(ServerPlayer you) {
        BlockPos pos = OPEN.remove(you.getUUID());
        if (pos == null || !you.level().isLoaded(pos) || !(you.level().getBlockEntity(pos) instanceof Container chest)) return;
        Map<String, Integer> holds = new LinkedHashMap<>();
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!stack.isEmpty()) holds.merge(stack.getHoverName().getString(), stack.getCount(), Integer::sum);
        }
        List<String> all = new ArrayList<>();
        holds.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(LISTS).forEach(one -> all.add(one.getValue() + " " + one.getKey()));
        remembers(you, Kind.CHEST, at(you.level(), pos), all.isEmpty() ? "Nothing" : String.join(", ", all) + (holds.size() > LISTS ? " and " + (holds.size() - LISTS) + " more" : ""), you.level(), pos);
    }

    private static void reads(ServerPlayer you, ServerLevel sl) {
        if (!(you.pick(READS, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS || !(sl.getBlockEntity(hit.getBlockPos()) instanceof SignBlockEntity sign)) return;
        StringBuilder says = new StringBuilder();
        for (Component line : sign.getText(sign.isFacingFrontText(you)).getMessages(false)) if (!line.getString().isBlank()) says.append(says.isEmpty() ? "" : " ").append(line.getString().strip());
        if (!says.isEmpty() && !knows(you, Kind.SIGN, at(sl, hit.getBlockPos()))) remembers(you, Kind.SIGN, at(sl, hit.getBlockPos()), "\"" + says + "\"", sl, hit.getBlockPos());
    }

    private static String plain(String id) {
        String name = id.substring(id.indexOf(':') + 1).replace('_', ' ').replace('/', ' ');
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    /** The first time in a biome, and every old building. */
    private static void places(ServerPlayer you, ServerLevel sl) {
        BlockPos pos = you.blockPosition();
        sl.getBiome(pos).unwrapKey().ifPresent(biome -> {
            String id = biome.identifier().toString();
            if (!knows(you, Kind.PLACE, id)) remembers(you, Kind.PLACE, id, plain(id), sl, pos);
        });
        var registry = sl.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (var one : sl.structureManager().getAllStructuresAt(pos).keySet()) {
            Identifier id = registry.getKey(one);
            if (id == null) continue;
            var start = sl.structureManager().getStructureWithPieceAt(pos, one);
            if (!start.isValid()) continue;
            String key = id + "/" + start.getChunkPos();
            if (!knows(you, Kind.PLACE, key)) remembers(you, Kind.PLACE, key, plain(id.toString()), sl, pos);
        }
    }

    /** /beyonder memory: the kinds first, then all of one kind. */
    public static boolean shows(ServerPlayer you) {
        if (!FoolPathway.isFool(you, 9)) return false;
        AbilityList list = AbilityList.create("fool_memory").title("What you remember").hint("You forget nothing. A pick shows all of it");
        for (Kind kind : Kind.values()) list.row(FoolPathway.icon(kind.icon), kind.title, of(you, kind).size() + "").locked(of(you, kind).isEmpty());
        boolean faces = FoolPathway.sequenceOf(you) <= 6;
        if (faces) list.row(FoolPathway.icon("take_a_face"), "Whom you have seen", TakeAFace.faces(you).size() + "").description("Take a Face lists them.");
        list.onPick((player, picks) -> { if (!picks.isEmpty() && picks.getFirst() >= 0 && picks.getFirst() < Kind.values().length) shows(player, Kind.values()[picks.getFirst()]); }).open(you);
        return true;
    }

    private static void shows(ServerPlayer you, Kind kind) {
        ListTag all = of(you, kind);
        AbilityList list = AbilityList.create("fool_memory_" + kind.name().toLowerCase(java.util.Locale.ROOT)).title(kind.title).hint("The newest first");
        String here = you.level().dimension().identifier().toString();
        for (int i = all.size() - 1; i >= 0; i--) {
            CompoundTag one = all.getCompoundOrEmpty(i);
            BlockPos pos = BlockPos.of(one.getLongOr("pos", 0));
            String world = one.getStringOr("world", "");
            list.row(FoolPathway.icon(kind.icon), one.getStringOr("says", ""), pos.toShortString() + (world.equals(here) ? ", " + Math.round(Math.sqrt(pos.distToCenterSqr(you.position()))) + " blocks" : " in " + plain(world)));
        }
        list.onPick((player, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0 || picks.getFirst() >= all.size()) return;
            CompoundTag one = all.getCompoundOrEmpty(all.size() - 1 - picks.getFirst());
            player.sendSystemMessage(Component.literal(one.getStringOr("says", "") + ": " + BlockPos.of(one.getLongOr("pos", 0)).toShortString() + (one.getStringOr("world", "").equals(player.level().dimension().identifier().toString()) ? "" : " in " + plain(one.getStringOr("world", "")))));
        }).open(you);
    }

    // ---------- who is behind the door ----------

    static double behind(int sequence) { return sequence > 8 ? 0 : sequence > 5 ? 4 : 16; }

    /** Whoever stands behind the wall or the door right in front of you. */
    static List<LivingEntity> behindIt(LivingEntity you, ServerLevel sl) {
        List<LivingEntity> all = new ArrayList<>();
        double deep = behind(FoolPathway.sequenceOf(you));
        if (deep <= 0 || !(you.pick(DOOR, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return all;
        Vec3 from = hit.getLocation(), way = you.getLookAngle();
        if (Math.abs(way.y) > .8) return all;
        way = way.multiply(1, 0, 1).normalize();
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(from, from.add(way.scale(deep))).inflate(WIDE), one -> one != you && one.isAlive() && !one.isSpectator() && !Guise.isFace(one))) {
            Vec3 there = one.getBoundingBox().getCenter().subtract(from);
            double far = there.dot(way);
            if (far < 0 || far > deep || there.subtract(way.scale(far)).length() > WIDE || you.hasLineOfSight(one) || Information.blocked(you, one)) continue;
            all.add(one);
        }
        return all;
    }

    private static void door(ServerPlayer you, ServerLevel sl, int sequence) {
        List<LivingEntity> all = behindIt(you, sl);
        for (LivingEntity one : all) EntitySight.show(you, one, 15);
        if (sequence > 3 || !all.isEmpty() || !you.isShiftKeyDown() || !(you.pick(DOOR, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;
        WhatHappened.Deed last = null;
        for (WhatHappened.Deed one : WhatHappened.near(sl, hit.getLocation().add(you.getLookAngle().multiply(1, 0, 1).normalize().scale(4)), 6, LAST)) if (one.who() != you && (last == null || one.time() > last.time())) last = one;
        if (last != null) you.sendOverlayMessage(Component.literal("Nobody now. " + last.says() + " in there, " + last.ago(sl)));
    }

    // ---------- you know everybody ----------

    /** What is not what it looks like, in words, or null: a face, a puppet, somebody inside, a thing. */
    static @Nullable String really(LivingEntity you, Entity one) {
        int sequence = FoolPathway.sequenceOf(you);
        if (sequence > 6) return null;
        if (Guise.isFace(one)) return Guise.bodyOf(one) instanceof LivingEntity body ? body == you ? null : "That is " + body.getName().getString() : sequence <= 2 ? "Nobody is behind this" : null;
        if (one instanceof LivingEntity && Guise.of(one) != null && one != you) return "That is " + one.getName().getString();
        if (Likeness.bodyOf(one) instanceof Mob body) return "That is " + body.getType().getDescription().getString();
        if (Likeness.faceOf(one) != null) return "That is " + one.getType().getDescription().getString();
        if (sequence > 5) return null;
        if (Marionette.isMarionette(one) && !Marionette.isMarionetteOf(one, you)) return "Somebody holds its threads" + (one.level() instanceof ServerLevel sl && one instanceof Mob mob && Marionette.sideOf(mob) instanceof LivingEntity master ? ": " + master.getName().getString() : "");
        return Parasite.isHost(one) ? "Somebody else looks out of these eyes" : null;
    }

    private static void everybody(ServerPlayer you, ServerLevel sl) {
        Entity one = FoolPathway.aimedThing(you, KNOWS);
        String says = one == null ? null : really(you, one);
        if (says == null) {
            TOLD.remove(you.getUUID());
            return;
        }
        if (one.getUUID().equals(TOLD.put(you.getUUID(), one.getUUID())) && you.tickCount % 40 != 0) return;
        you.sendOverlayMessage(Component.literal(says));
    }

    // ---------- time ----------

    static void tick(ServerPlayer you, ServerLevel sl, int sequence) {
        if (you.tickCount % 10 == 4) {
            if (sequence <= 8) door(you, sl, sequence);
            if (sequence <= 6) everybody(you, sl);
        }
        if (you.tickCount % 20 == 9) reads(you, sl);
        if (you.tickCount % 200 == 11 && !you.isSpectator()) places(you, sl);
    }

    static void forget(UUID who) {
        OPEN.remove(who);
        TOLD.remove(who);
    }

    static void stops() {
        OPEN.clear();
        TOLD.clear();
    }
}
