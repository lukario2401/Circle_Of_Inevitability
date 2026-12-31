package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StructureFinder;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shape the Dream: what happens in somebody's dream. A new shape is a value in DreamsFx.Dream (its picture, its name, its Sequence) and one line in SHAPES:
 * what it is in words, and what it does to the sleeper. sleep.onWake is what happens as soon as they wake.
 */
final class DreamShapes {

    static final double REACH = 64;
    static final int CHASED = 60, FALLS = 40, SLOW = 120, FRIEND = 400, FRIEND_PLAYER = 80, WALKS = 160, NO_MORNING = 400, FOLLOWS = 200, NEXT = 40;
    static final float FALL = 14, DEATH = 50, FOLLOWER = 20;

    @FunctionalInterface interface Shape { void on(LivingEntity you, Sleepers.Sleep sleep, ServerLevel sl); }

    private record One(String does, Shape shape) {}

    private static final Map<DreamsFx.Dream, One> SHAPES = new EnumMap<>(DreamsFx.Dream.class);
    private static final Map<UUID, Long> SHAPED = new HashMap<>();
    /** Whom somebody takes for a friend, and until when. */
    private record Trust(UUID friend, long until) {}
    private static final Map<UUID, Trust> TRUST = new HashMap<>();
    /** Whose next ability has only happened in their head. */
    private static final Map<UUID, Long> IN_THEIR_HEAD = new HashMap<>();
    private static final int HEAD = 1200;

    static {
        shape(DreamsFx.Dream.THE_CHASE, "Something runs after them. They wake up in Horror with 3 more Tide, and for 6 seconds they are a third slower.", (you, sleep, sl) -> {
            LivingEntity who = sleep.who;
            sleep.onWake.add(() -> {
                Moods.horror(you, who, 60);
                Tide.raise(you, who, 3);
                Tempo.apply(who, "darkness_chased", 2 / 3.0, DarknessPathway.great(who) ? SLOW / 2 : SLOW);
            });
            wakesIn(sleep, sl, CHASED);
        });
        shape(DreamsFx.Dream.THE_FALL, "They fall and never reach the ground. Just before they do, they wake up: 14 damage that no armour helps against.", (you, sleep, sl) -> {
            sleep.onWake.add(() -> hurts(you, sleep.who, DarknessPathway.grown(you, 7, FALL)));
            wakesIn(sleep, sl, FALLS);
        });
        shape(DreamsFx.Dream.CONFESSION, "They tell you what they hide: a creature what it carries, what hurts it and where it lives, a villager its best trade for one emerald, a player who they are.", (you, sleep, sl) -> {
            if (you instanceof ServerPlayer player) Later.run(sl, 20, () -> { if (sleep.who.isAlive()) confesses(player, sleep.who, sl); });
        });
        shape(DreamsFx.Dream.HOME, "They dream that everything is good. No noise wakes them. A friend is healed by 2 a second in it.", (you, sleep, sl) -> {
            sleep.deaf = Long.MAX_VALUE;
            if (Spells.isEnemy(you, sleep.who)) {                                                                       // a blow still does
                sleep.deaf = 0;
                return;
            }
            float each = DarknessPathway.sequenceOf(you) <= 6 ? 3 : 2;
            Later.repeat(sl, 20, sleep.left(), tick -> {
                if (!sleep.who.isAlive() || Sleepers.of(sleep.who) != sleep) return false;
                Healing.apply(you, sleep.who, each);
                return true;
            });
        });
        shape(DreamsFx.Dream.AN_OLD_FRIEND, "You are somebody they trust. After waking, a creature fights for you for 20 seconds, and a player cannot strike you for 4.", (you, sleep, sl) -> sleep.onWake.add(() -> {
            LivingEntity who = sleep.who;
            if (who instanceof Mob mob && !DarknessPathway.great(mob)) Marionette.control(mob, you, FRIEND);
            else if (who instanceof Mob mob) Forgotten.apply(mob, you, FRIEND_PLAYER);
            TRUST.put(who.getUUID(), new Trust(you.getUUID(), who.level().getGameTime() + FRIEND_PLAYER));
        }));
        shape(DreamsFx.Dream.SLEEPWALK, "They get up with closed eyes and walk where you look, for 8 seconds.", (you, sleep, sl) -> {
            LivingEntity who = sleep.who;
            Sleepers.longer(sleep, DarknessPathway.great(who) ? WALKS / 2 : WALKS);
            Later.repeat(sl, 1, DarknessPathway.great(who) ? WALKS / 2 : WALKS, tick -> {
                if (!who.isAlive() || Sleepers.of(who) != sleep || !(you instanceof ServerPlayer player) || !you.isAlive() || you.level() != sl) return false;
                Vec3 way = Spells.aimGround(player, sl, REACH).subtract(who.position()), step = new Vec3(way.x, 0, way.z);
                if (step.length() < 1) return true;
                step = step.normalize().scale(.17);
                who.setYRot(Spells.yawOf(step));
                if (who instanceof Player) {
                    who.setDeltaMovement(step.x, who.getDeltaMovement().y, step.z);
                    who.hurtMarked = true;
                } else who.move(MoverType.SELF, step.add(0, who.horizontalCollision ? .5 : -.2, 0));
                return true;
            });
        });
        shape(DreamsFx.Dream.NEVER_WOKE_UP, "They wake up, but only into the next dream. The first ability they use afterwards happened in their head: it is paid for and does nothing.",
                (you, sleep, sl) -> sleep.onWake.add(() -> IN_THEIR_HEAD.put(sleep.who.getUUID(), sl.getServer().overworld().getGameTime() + HEAD)));
        shape(DreamsFx.Dream.THEIR_OWN_DEATH, "They dream that they die. A creature with less than a third of its health does. Everybody else takes 50 damage, players and bosses never more than a quarter of their health.", (you, sleep, sl) -> Later.run(sl, 30, () -> {
            LivingEntity who = sleep.who;
            if (!who.isAlive() || Sleepers.of(who) != sleep) return;
            boolean great = DarknessPathway.great(who);
            if (!great && who.getHealth() < who.getMaxHealth() / 3) Spells.execute(you, who);
            else hurts(you, who, great ? Math.min(DEATH, who.getMaxHealth() / 4) : DEATH);
        }));
        shape(DreamsFx.Dream.NO_MORNING, "The dream has no end. When you or anybody else strikes them, the blow hits and the dream goes on, for 20 seconds.", (you, sleep, sl) -> {
            int ticks = DarknessPathway.great(sleep.who) ? NO_MORNING / 2 : NO_MORNING;
            Sleepers.longer(sleep, ticks);
            sleep.deaf = sl.getGameTime() + ticks;
            sleep.locked = true;
        });
        AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            if (!onlyInTheirHead(player)) return wanted;
            player.sendOverlayMessage(Component.literal("You wake up. You had only dreamed that you did it."));
            return null;
        });
        MobCasting.addFizzle((mob, ability, target, sl) -> onlyInTheirHead(mob));
    }

    private DreamShapes() {}

    private static void shape(DreamsFx.Dream dream, String does, Shape shape) { SHAPES.put(dream, new One(does, shape)); }

    static String says(DreamsFx.Dream dream) { return SHAPES.get(dream).does; }

    private static void wakesIn(Sleepers.Sleep sleep, ServerLevel sl, int ticks) { Later.run(sl, Math.min(ticks, Math.max(1, sleep.left() - 1)), () -> { if (Sleepers.of(sleep.who) == sleep) Sleepers.wake(sleep.who); }); }

    /** From Sequence 1 on no ward helps against a dream. */
    private static void hurts(LivingEntity you, LivingEntity who, float damage) {
        BlackHair.quietly(() -> DarknessPathway.strike(you, who, damage * DarknessMatchups.cruel(who), DarknessPathway.sequenceOf(you) <= 1 ? DarknessPathway.How.TRUE : DarknessPathway.How.HALF_TRUE));
    }

    private static boolean onlyInTheirHead(LivingEntity who) {
        if (IN_THEIR_HEAD.isEmpty()) return false;
        Long until = IN_THEIR_HEAD.remove(who.getUUID());
        return until != null && until > who.level().getServer().overworld().getGameTime();
    }

    // ---------- choosing ----------

    static DreamsFx.Dream chosen(ServerPlayer player) {
        String id = Kept.chosen(player, "dream", DreamsFx.Dream.THE_CHASE.id);
        for (DreamsFx.Dream dream : DreamsFx.Dream.values()) if (dream.id.equals(id) && DarknessPathway.sequenceOf(player) <= dream.from) return dream;
        return DreamsFx.Dream.THE_CHASE;
    }

    /** At Sequence 0 two at once: the second one you chose. */
    private static List<DreamsFx.Dream> both(ServerPlayer player) {
        DreamsFx.Dream first = chosen(player);
        if (DarknessPathway.sequenceOf(player) > 0) return List.of(first);
        String id = Kept.chosen(player, "dream_too", "");
        for (DreamsFx.Dream dream : DreamsFx.Dream.values()) if (dream.id.equals(id) && dream != first) return List.of(first, dream);
        return List.of(first);
    }

    static void choose(ServerPlayer player) {
        int sequence = DarknessPathway.sequenceOf(player);
        AbilityList list = AbilityList.create("darkness_dreams_list").title("What shall they dream?").hint(sequence == 0 ? "The last two you pick come at once" : "The key gives it to whoever you look at");
        List<DreamsFx.Dream> all = List.of(DreamsFx.Dream.values()), now = both(player);
        for (DreamsFx.Dream dream : all) list.row(DarknessPathway.icon(dream.id), dream.title, sequence > dream.from ? "Sequence " + dream.from : "").description(SHAPES.get(dream).does).locked(sequence > dream.from).marked(now.contains(dream));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            DreamsFx.Dream dream = all.get(picks.getFirst()), before = chosen(you);
            if (DarknessPathway.sequenceOf(you) > dream.from) return;
            if (dream != before) Kept.choose(you, "dream_too", before.id);
            Kept.choose(you, "dream", dream.id);
        }).open(player);
    }

    // ---------- shaping ----------

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimLiving(player, sl, REACH, true, one -> one != player && Sleepers.isAsleep(one));
        if (target == null) return DarknessPathway.refuse(player, "Look at somebody who dreams or sleeps, within " + (int) REACH + " blocks.");
        Sleepers.Sleep sleep = Sleepers.adopt(player, target);
        if (sleep == null) return DarknessPathway.refuse(player, "Its sleep has no dreams.");
        if (!canShape(player, sleep)) return DarknessPathway.refuse(player, DarknessPathway.sequenceOf(player) > 5 ? "One shape is enough for this dream." : "This dream has its shape already.");
        for (DreamsFx.Dream dream : both(player)) shapes(player, sleep, dream, sl);
        return AbilityWheel.Result.DONE;
    }

    /** One shape for a dream, from Sequence 5 on two, one after the other. */
    private static boolean canShape(LivingEntity you, Sleepers.Sleep sleep) {
        if (sleep.dreams.isEmpty()) return true;
        int sequence = DarknessPathway.sequenceOf(you);
        return sequence <= 5 && sleep.dreams.size() < (sequence == 0 ? 4 : 2) && SHAPED.getOrDefault(sleep.who.getUUID(), 0L) + NEXT <= sleep.who.level().getGameTime();
    }

    static void shapes(LivingEntity you, Sleepers.Sleep sleep, DreamsFx.Dream dream, ServerLevel sl) {
        shapesOne(you, sleep, dream, sl);
        if (DarknessPathway.sequenceOf(you) <= 4) for (LivingEntity one : sleep.with) if (one != sleep.who && Sleepers.of(one) instanceof Sleepers.Sleep other && one.level() == sl) shapesOne(you, other, dream, sl);
    }

    private static void shapesOne(LivingEntity you, Sleepers.Sleep sleep, DreamsFx.Dream dream, ServerLevel sl) {
        LivingEntity who = sleep.who;
        if (DarknessMatchups.fails(who, dream)) {
            Spells.tell(you, Component.literal("They are a master of dreams themselves. Only a nightmare holds them."));
            return;
        }
        sleep.dreams.add(dream);
        SHAPED.put(who.getUUID(), sl.getGameTime());
        DreamsFx.shaped(Eyes.all(sl), who, dream, Math.max(20, sleep.left()), Dreaming.tag(who));
        if (DarknessPathway.sequenceOf(you) <= 3 && sleep.dreams.size() == 1 && Spells.isEnemy(you, who)) sleep.onWake.add(() -> follows(you, who));
        SHAPES.get(dream).shape.on(you, sleep, sl);
        if (you instanceof ServerPlayer player && (dream == DreamsFx.Dream.CONFESSION || dream == DreamsFx.Dream.THE_CHASE || dream == DreamsFx.Dream.THE_FALL)) net.lukario.circleofinevitability.advancing.Acting.did(player, "dream_told");
    }

    /** From Sequence 3 on what they dreamed of follows them out, stands beside them for 10 seconds, and strikes once. */
    private static void follows(LivingEntity you, LivingEntity who) {
        if (!(who.level() instanceof ServerLevel sl) || !who.isAlive()) return;
        String tag = DarknessPathway.tag("follows", who);
        DreamsFx.followsOut(Eyes.all(sl), who, FOLLOWS, tag);
        Later.run(sl, 40 + who.getRandom().nextInt(FOLLOWS - 60), () -> {
            if (!who.isAlive() || who.level() != sl) return;
            DreamsFx.followerStrikes(Eyes.all(sl), who, tag);
            Later.run(sl, DreamsFx.FOLLOWER_HITS, () -> { if (who.isAlive()) DarknessPathway.strike(you, who, FOLLOWER, DarknessPathway.How.PLAIN); });
        });
    }

    /** From Sequence 7 on whoever goes under in a Lullaby dreams what you have chosen. */
    static void lulled(LivingEntity you, LivingEntity who) {
        if (you instanceof ServerPlayer player && who.level() instanceof ServerLevel sl && Poems.isLulled(who) && Sleepers.of(who) instanceof Sleepers.Sleep sleep && sleep.dreams.isEmpty()) shapesOne(player, sleep, chosen(player), sl);
    }

    /** You are somebody they trust: they cannot strike you. */
    static boolean trusts(LivingEntity attacker, LivingEntity victim) {
        return !TRUST.isEmpty() && TRUST.get(attacker.getUUID()) instanceof Trust trust && trust.friend.equals(victim.getUUID()) && trust.until > victim.level().getGameTime();
    }

    // ---------- Confession ----------

    /** Where a creature is at home: one more is one line. */
    private static final Map<EntityType<?>, String> HOMES = Map.ofEntries(Map.entry(EntityTypes.VILLAGER, "#village"), Map.entry(EntityTypes.IRON_GOLEM, "#village"), Map.entry(EntityTypes.PILLAGER, "pillager_outpost"), Map.entry(EntityTypes.VINDICATOR, "mansion"),
            Map.entry(EntityTypes.EVOKER, "mansion"), Map.entry(EntityTypes.WITCH, "swamp_hut"), Map.entry(EntityTypes.GUARDIAN, "monument"), Map.entry(EntityTypes.ELDER_GUARDIAN, "monument"), Map.entry(EntityTypes.DROWNED, "#ocean_ruin"),
            Map.entry(EntityTypes.WARDEN, "ancient_city"), Map.entry(EntityTypes.BLAZE, "fortress"), Map.entry(EntityTypes.WITHER_SKELETON, "fortress"), Map.entry(EntityTypes.PIGLIN, "bastion_remnant"), Map.entry(EntityTypes.PIGLIN_BRUTE, "bastion_remnant"),
            Map.entry(EntityTypes.SHULKER, "end_city"), Map.entry(EntityTypes.BREEZE, "trial_chambers"), Map.entry(EntityTypes.HUSK, "desert_pyramid"), Map.entry(EntityTypes.SILVERFISH, "stronghold"));

    private static void confesses(ServerPlayer you, LivingEntity who, ServerLevel sl) {
        String name = who.getName().getString();
        if (who instanceof ServerPlayer player) {
            Casts.Cast last = Casts.last(player);
            you.sendSystemMessage(Component.literal(name + ": " + SoulCore.getPathway(player) + ", Sequence " + (int) SoulCore.getSequence(player) + ", " + Math.round(player.getHealth()) + " of " + Math.round(player.getMaxHealth()) + " health."
                    + (last == null ? "" : " Last used: " + last.name() + ".")));
            return;
        }
        if (who instanceof Villager villager && !villager.getOffers().isEmpty()) {
            MerchantOffer best = villager.getOffers().stream().filter(one -> !one.getResult().is(Items.EMERALD)).max(Comparator.comparingInt(one -> one.getCostA().is(Items.EMERALD) ? one.getCostA().getCount() : 0)).orElse(null);
            if (best != null) {
                villager.getOffers().addFirst(new MerchantOffer(new ItemCost(Items.EMERALD), best.getResult().copy(), 1, 0, 0));
                you.sendSystemMessage(Component.literal(name + " mumbles: \"" + best.getResult().getCount() + " " + best.getResult().getHoverName().getString() + ", for one emerald. Once.\""));
                return;
            }
        }
        List<String> carries = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = who.getItemBySlot(slot);
            if (!stack.isEmpty()) carries.add(stack.getHoverName().getString());
        }
        you.sendSystemMessage(Component.literal(name + " mumbles: \"I carry " + (carries.isEmpty() ? "nothing" : String.join(", ", carries)) + ". " + fears(who) + "\""));
        String home = HOMES.get(who.getType());
        if (home != null && StructureFinder.exists(sl, List.of(home))) StructureFinder.nearest(sl, who.position(), List.of(home), found -> {
            if (found != null && !you.isRemoved()) you.sendSystemMessage(Component.literal("\"Home is " + Math.round(found.distance()) + " blocks to the " + StructureFinder.direction(who.position(), found.center()) + ", at " + found.at().getX() + " " + found.at().getZ() + ".\""));
        });
    }

    private static String fears(LivingEntity who) {
        if (!who.fireImmune() && who.getArmorValue() > 0) return "My armour has " + who.getArmorValue() + " points: what goes through it hurts most.";
        return switch (BodyKind.of(who)) {
            case UNDEAD -> "Healing burns me, and holy things.";
            case SPIRIT -> "Only what reaches spirits hurts me.";
            case CONSTRUCT -> "I do not bleed, and I do not sleep. Break me apart.";
            default -> who.fireImmune() ? "Water and cold hurt me most." : "Fire hurts me most.";
        };
    }

    static void sweep(long now) {
        SHAPED.values().removeIf(at -> now - at > 1200);
        TRUST.values().removeIf(trust -> trust.until <= now);
        IN_THEIR_HEAD.values().removeIf(until -> until <= now);
    }

    static void stops() {
        SHAPED.clear();
        TRUST.clear();
        IN_THEIR_HEAD.clear();
    }
}
