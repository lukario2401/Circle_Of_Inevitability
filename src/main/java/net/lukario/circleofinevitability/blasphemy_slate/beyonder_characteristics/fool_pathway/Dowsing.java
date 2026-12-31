package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.WhatHappened;
import net.lukario.circleofinevitability.combat.Whereabouts;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Dowsing Rod: you say a name, and the stick pulls toward the nearest one. "lost" is what you have lost, "was ..." where something was that no longer exists. */
final class Dowsing {

    static final int TICKS = 1200, LOOKS_EVERY = 40;
    static final double REACH = 64, FARTHEST = 30_000_000, ARRIVED = 3;
    /** What fate may put where the stick points: this item tag, and any animal. One line in a data pack for one more. */
    static final TagKey<Item> GROWS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "fool_fate_can_put"));

    private static final class Rod {
        final String name;
        final long until;
        @Nullable Vec3 at;
        ServerLevel level;
        @Nullable Entity entity;
        boolean asks, begun;
        Rod(String name, long until, ServerLevel level) { this.name = name; this.until = until; this.level = level; }
    }

    private static final Map<UUID, Rod> RODS = new HashMap<>();
    private static final Map<UUID, String> SAID = new HashMap<>();
    private static final AbilityTextPrompt NAME = AbilityTextPrompt.create("fool_dowsing").title("Dowsing Rod").hint("diamond ore, village, a name...").otherwise((player, level, text) -> {
        if (!(player instanceof ServerPlayer you) || text.isBlank()) return;
        SAID.put(you.getUUID(), text.trim());
        FoolPathway.fire(you, "dowsing_rod");
    });

    private Dowsing() {}

    static boolean holds(ServerPlayer player) { return !SAID.containsKey(player.getUUID()); }

    /** The first press asks for the name, the name is the cast, and a press while you hold the rod puts it away. */
    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        String name = SAID.remove(player.getUUID());
        if (name == null) {
            if (RODS.remove(player.getUUID()) != null) Eyes.all(sl).clear(player, FoolPathway.tag("rod", player));
            else NAME.open(player);
            return AbilityWheel.Result.FREE;
        }
        FoolDeeds.asked(player);
        int ticks = FoolPathway.grownTime(player, 9, TICKS);
        RODS.put(player.getUUID(), new Rod(name, sl.getGameTime() + ticks, sl));
        FateFx.rod(Eyes.all(sl), player, ticks, FoolPathway.tag("rod", player));
        return AbilityWheel.Result.DONE;
    }

    static double reach(LivingEntity you) { return FoolPathway.sequenceOf(you) <= 2 ? FARTHEST : REACH * Math.pow(2, 9 - FoolPathway.sequenceOf(you)); }

    static void tick(ServerPlayer you, ServerLevel sl, long time) {
        Rod rod = RODS.get(you.getUUID());
        if (rod == null) return;
        if (sl.getGameTime() > rod.until || !you.isAlive()) {
            RODS.remove(you.getUUID());
            return;
        }
        if (!rod.asks && (!rod.begun || time % LOOKS_EVERY == 0)) looks(you, sl, rod);
        int sequence = FoolPathway.sequenceOf(you);
        if (rod.entity != null && rod.entity.isAlive()) rod.at = rod.entity.position();
        if (time % 10 != 0 || rod.at == null) return;
        if (rod.level != sl) {
            you.sendOverlayMessage(Component.literal(rod.name + ": in " + rod.level.dimension().identifier().getPath().replace('_', ' ')));
            return;
        }
        if (sequence > 8 && you.isSprinting()) return;
        double far = you.position().distanceTo(rod.at), near = Math.clamp(1 - far / 64, 0, 1);
        FateFx.rodPulls(Eyes.all(sl), you, Spells.yawOf(rod.at.subtract(you.position())), near, 12, FoolPathway.tag("rod", you));
        you.sendOverlayMessage(Component.literal(rod.name + (far > 512 ? ": far, far away" : ": " + Math.round(far) + " blocks") + (Math.abs(rod.at.y - you.getY()) > 4 && far < 512 ? rod.at.y > you.getY() ? ", above" : ", below" : "")));
        if (sequence <= 5 && time % 20 == 0) FateFx.rodWay(you, you.position(), rod.at, 24, 24);
        if (far < 48 && time % 20 == 0) FateFx.rodFound(you, rod.at, .8f, 24, "fool_found");
        if (far < ARRIVED && sequence > 1) RODS.remove(you.getUUID());
    }

    private static void looks(ServerPlayer you, ServerLevel sl, Rod rod) {
        int sequence = FoolPathway.sequenceOf(you);
        double reach = reach(you);
        boolean first = !rod.begun;
        rod.begun = true;
        String name = rod.name.toLowerCase(Locale.ROOT);
        if (name.equals("lost") && sequence <= 7) {
            answers(you, rod, lost(you, sl), first);
            return;
        }
        if (name.startsWith("was ") && sequence <= 3) {
            String wanted = name.substring(4);
            var deed = WhatHappened.near(sl, you.position(), Math.min(reach, 4096), WhatHappened.KEPT).stream().filter(one -> (one.does().startsWith("broke") || one.does().startsWith("killed") || one.does().startsWith("died")) && one.says().toLowerCase(Locale.ROOT).contains(wanted)).findFirst();
            answers(you, rod, deed.map(one -> new Whereabouts.Found(rod.name, Whereabouts.Kind.BLOCK, sl, one.at(), null, you.position().distanceTo(one.at()))).orElse(null), first);
            return;
        }
        Set<Whereabouts.Kind> kinds = EnumSet.copyOf(Whereabouts.EVERYTHING);
        if (sequence > 6) kinds.remove(Whereabouts.Kind.PLAYER);
        rod.asks = true;
        Whereabouts.find(you, rod.name, reach, sequence <= 2, kinds, found -> {
            rod.asks = false;
            Whereabouts.Found chest = found == null || found.kind().ordinal() > Whereabouts.Kind.THING.ordinal() ? inAChest(you, sl, rod.name, reach) : null;
            Whereabouts.Found best = found == null || chest != null && (found.distance() < 0 || chest.distance() < found.distance()) ? chest : found;
            if (best != null && best.entity() instanceof LivingEntity one && Information.blocked(you, one)) best = null;
            if (best == null && sequence == 0 && first) best = fatePuts(you, sl, rod.name);
            if (best != null && sequence <= 1 && best.entity() instanceof ItemEntity item && item.isAlive()) {
                item.teleportTo(sl, you.getX(), you.getY() + .5, you.getZ(), Set.of(), item.getYRot(), item.getXRot(), false);
                item.setNoPickUpDelay();
                RODS.remove(you.getUUID());
                Eyes.all(sl).clear(you, FoolPathway.tag("rod", you));
            }
            answers(you, rod, best, first);
        });
    }

    private static void answers(ServerPlayer you, Rod rod, Whereabouts.@Nullable Found found, boolean first) {
        rod.at = found == null ? null : found.at();
        rod.entity = found == null ? null : found.entity();
        if (found != null) rod.level = found.level();
        else if (first) you.sendOverlayMessage(Component.literal("The stick only trembles: there is no " + rod.name + " within its reach"));
    }

    /** What you dropped that still lies there, or the place where you died. */
    private static Whereabouts.@Nullable Found lost(ServerPlayer you, ServerLevel sl) {
        Whereabouts.Found best = null;
        for (Entity one : sl.getAllEntities()) if (one instanceof ItemEntity item && item.getOwner() == you && item.tickCount > 100) {
            double far = one.distanceTo(you);
            if (far <= reach(you) && (best == null || far < best.distance())) best = new Whereabouts.Found("lost", Whereabouts.Kind.THING, sl, one.position(), one, far);
        }
        if (best != null) return best;
        GlobalPos died = you.getLastDeathLocation().orElse(null);
        ServerLevel there = died == null ? null : sl.getServer().getLevel(died.dimension());
        return there == null ? null : new Whereabouts.Found("lost", Whereabouts.Kind.BLOCK, there, Vec3.atCenterOf(died.pos()), null, there == sl ? Math.sqrt(died.pos().distToCenterSqr(you.position())) : -1);
    }

    /** In a chest, wherever the world is loaded around you. */
    private static Whereabouts.@Nullable Found inAChest(ServerPlayer you, ServerLevel sl, String name, double reach) {
        String wanted = name.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        Whereabouts.Found best = null;
        ChunkPos middle = you.chunkPosition();
        int chunks = (int) Math.min(Whereabouts.SEEN, Math.ceil(reach / 16));
        for (int x = -chunks; x <= chunks; x++) for (int z = -chunks; z <= chunks; z++) {
            LevelChunk chunk = sl.getChunkSource().getChunkNow(middle.x() + x, middle.z() + z);
            if (chunk == null) continue;
            for (BlockEntity block : chunk.getBlockEntities().values()) if (block instanceof Container chest) {
                double far = Math.sqrt(block.getBlockPos().distToCenterSqr(you.position()));
                if (far > reach || best != null && far >= best.distance()) continue;
                for (int i = 0; i < chest.getContainerSize(); i++) {
                    ItemStack stack = chest.getItem(i);
                    if (stack.isEmpty() || !BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains(wanted) && !stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT))) continue;
                    best = new Whereabouts.Found(name, Whereabouts.Kind.BLOCK, sl, Vec3.atCenterOf(block.getBlockPos()), null, far);
                    break;
                }
            }
        }
        return best;
    }

    /** Sequence 0: there was none, and now there is one, a short walk away. */
    static Whereabouts.@Nullable Found fatePuts(ServerPlayer you, ServerLevel sl, String name) {
        String wanted = name.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        Identifier id = Identifier.tryParse(wanted);
        if (id == null) return null;
        Vec3 at = Spells.groundNear(you, sl, Spells.spotAround(you.position(), you.getYRot() + you.getRandom().nextInt(90) - 45, 12), 6);
        if (at == null) return null;
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        Entity made = null;
        if (item != null && item.builtInRegistryHolder().is(GROWS)) {
            ItemEntity thing = new ItemEntity(sl, at.x, at.y + .3, at.z, new ItemStack(item));
            thing.setUnlimitedLifetime();
            made = thing;
        } else {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (type != null && type.getCategory().isFriendly() && type.getCategory() != MobCategory.MISC) {
                made = type.create(sl, EntitySpawnReason.TRIGGERED);
                if (made != null) made.snapTo(at.x, at.y, at.z, you.getRandom().nextFloat() * 360, 0);
            }
        }
        if (made == null || !sl.addFreshEntity(made)) return null;
        return new Whereabouts.Found(name, Whereabouts.Kind.CREATURE, sl, at, made, at.distanceTo(you.position()));
    }

    /** For a test: where the rod points, or null. */
    static @Nullable Vec3 points(ServerPlayer you) { return RODS.get(you.getUUID()) instanceof Rod rod ? rod.at : null; }

    static void says(ServerPlayer you, String name) { SAID.put(you.getUUID(), name); }

    static void forget(UUID who) {
        RODS.remove(who);
        SAID.remove(who);
    }

    static void stops() {
        RODS.clear();
        SAID.clear();
    }
}
