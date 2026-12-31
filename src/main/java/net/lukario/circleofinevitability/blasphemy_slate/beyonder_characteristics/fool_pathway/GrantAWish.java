package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.Asked;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Grant a Wish: a small star floats over whoever wishes for something. Use it once to read the wish and once more to let it come true for one of your own, or fulfil it
 * in the world, with your hands. What you earn are Wishes.
 *
 * One more wish: want("id", "icon", "what they say", worth, who can have it, when it arises, when it is fulfilled, how it comes true by itself). What is given by hand
 * is a line in GIFTS. A wish of players: a line in OWN.
 */
final class GrantAWish {

    static final double REACH = 32, HEARS = 48, FULFILS = 64;
    static final int LOOKS = 60, MOST = 6, LASTS = 24000, AGAIN = 72000, STAR = 600, REVENGE = 6000, PUPPETS = 200;
    static final float ARISES = .25f;

    interface Test { boolean is(LivingEntity one, ServerLevel sl, Wisher wisher); }
    interface Comes { void true_(LivingEntity you, LivingEntity one, ServerLevel sl, Wisher wisher); }
    record Want(String id, String icon, String words, int worth, java.util.function.Predicate<LivingEntity> who, Test arises, Test fulfilled, Comes comes) {}
    static final Map<String, Want> WANTS = new LinkedHashMap<>();
    /** What you can put into their hands: the wish, and which thing it wants. */
    interface Gift { boolean is(LivingEntity one, ItemStack stack); }
    static final Map<String, Gift> GIFTS = new LinkedHashMap<>();

    /** A wish players can pick. */
    record Own(String icon, String words, int worth, @Nullable Comes comes) {}
    static final Map<String, Own> OWN = new LinkedHashMap<>();

    static final class Wisher {
        final UUID who;
        final Want want;
        final long until;
        /** Who has read it: only they can earn it. */
        final List<UUID> read = new ArrayList<>();
        /** Whom or what it is about: a zombie, a murderer, how often the trader had sold something. */
        @Nullable UUID other;
        int count;
        String words;

        Wisher(LivingEntity one, Want want, int ticks) {
            this.who = one.getUUID();
            this.want = want;
            this.words = want.words;
            this.until = one.level().getGameTime() + ticks;
        }
    }

    private static final Map<UUID, Wisher> ALL = new HashMap<>();
    private static final Map<UUID, Map<UUID, Long>> STARS = new HashMap<>();

    private static final java.util.function.Predicate<LivingEntity> VILLAGER = one -> one instanceof Villager villager && !villager.isBaby(), ANIMAL = one -> one instanceof Animal && !(one instanceof net.minecraft.world.entity.monster.Enemy), TRADER = one -> one instanceof WanderingTrader;
    private static final Test NEVER = (one, sl, wisher) -> false;

    static {
        // somebody after a bad night comes first
        want("raid_stops", "asks_raid_stops", "I wish the raid would stop.", 2, VILLAGER, (one, sl, wisher) -> sl.getRaidAt(one.blockPosition()) != null && sl.getRaidAt(one.blockPosition()).isActive(), (one, sl, wisher) -> sl.getRaidAt(one.blockPosition()) == null || sl.getRaidAt(one.blockPosition()).isOver() || sl.getRaidAt(one.blockPosition()).isStopped(),
                (you, one, sl, wisher) -> { if (sl.getRaidAt(one.blockPosition()) instanceof net.minecraft.world.entity.raid.Raid raid) {
                    for (var raider : List.copyOf(raid.getAllRaiders())) if (!Spells.isBoss(raider)) raider.discard();
                    raid.stop();
                } });
        want("come_back", "asks_come_back", "I wish they would come back. They are a zombie now.", 2, VILLAGER, (one, sl, wisher) -> {
            ZombieVillager lost = Spells.nearest(sl.getEntitiesOfClass(ZombieVillager.class, one.getBoundingBox().inflate(REACH), LivingEntity::isAlive), one.position());
            wisher.other = lost == null ? null : lost.getUUID();
            return lost != null;
        }, NEVER, (you, one, sl, wisher) -> { if (sl.getEntity(wisher.other) instanceof ZombieVillager lost) isBack(lost, sl); });
        want("bread", "asks_bread", "I wish I had some bread.", 1, VILLAGER, (one, sl, wisher) -> !((Villager) one).getInventory().hasAnyMatching(stack -> stack.is(Items.BREAD)), (one, sl, wisher) -> ((Villager) one).getInventory().hasAnyMatching(stack -> stack.is(Items.BREAD)), (you, one, sl, wisher) -> ((Villager) one).getInventory().addItem(new ItemStack(Items.BREAD, 3)));
        want("emerald", "asks_emerald", "I wish I had an emerald.", 1, VILLAGER, (one, sl, wisher) -> true, NEVER, (you, one, sl, wisher) -> {});
        want("bed", "asks_bed", "I wish I had a bed of my own.", 1, VILLAGER, (one, sl, wisher) -> !one.getBrain().hasMemoryValue(MemoryModuleType.HOME), (one, sl, wisher) -> one.getBrain().hasMemoryValue(MemoryModuleType.HOME), (you, one, sl, wisher) -> bed(one, sl));
        want("lamp", "asks_lamp", "I wish there were a lamp before my door.", 1, VILLAGER, (one, sl, wisher) -> LightsOut.near(sl, one.position(), 6, 1).isEmpty(), (one, sl, wisher) -> !LightsOut.near(sl, one.position(), 6, 1).isEmpty(), (you, one, sl, wisher) -> {
            for (Direction side : Direction.Plane.HORIZONTAL) if (free(sl, one.blockPosition().relative(side))) {
                sl.setBlockAndUpdate(one.blockPosition().relative(side), Blocks.LANTERN.defaultBlockState());
                return;
            }
        });
        want("sell_last", "asks_sell_last", "I wish I could sell the last piece and go home.", 1, TRADER, (one, sl, wisher) -> {
            wisher.count = sold(one);
            return true;
        }, (one, sl, wisher) -> sold(one) > wisher.count, (you, one, sl, wisher) -> {
            var offers = ((AbstractVillager) one).getOffers();
            if (!offers.isEmpty()) sl.addFreshEntity(new ItemEntity(sl, one.getX(), one.getY() + .5, one.getZ(), offers.getLast().getResult().copy()));
            MysteriesFx.isThere(Eyes.all(sl), one);
            one.discard();                                                                               // it is at home
        });
        want("wolf_gone", "asks_wolf_gone", "It wishes the wolf would go away.", 1, ANIMAL, (one, sl, wisher) -> !(one instanceof Wolf) && wolf(one, sl, 16) != null, (one, sl, wisher) -> wolf(one, sl, 20) == null, (you, one, sl, wisher) -> {
            for (Wolf wolf : sl.getEntitiesOfClass(Wolf.class, one.getBoundingBox().inflate(20), wolf -> wolf.isAlive() && !wolf.isTame())) {
                LoseTrack.forget(wolf, one);
                Vec3 far = Teleport.standNear(wolf, sl, one.position().add(wolf.position().subtract(one.position()).multiply(1, 0, 1).normalize().scale(40)), 6);
                if (far != null) Teleport.of(wolf).go(sl, far);
            }
        });
        want("young", "asks_young", "It wishes it had young.", 1, ANIMAL, (one, sl, wisher) -> !((Animal) one).isBaby() && partner(one, sl) != null && young(one, sl) == null, (one, sl, wisher) -> young(one, sl) != null, (you, one, sl, wisher) -> { if (partner(one, sl) instanceof Animal other) ((Animal) one).spawnChildFromBreeding(sl, other); });
        want("food", "asks_food", "It wishes for something to eat.", 1, ANIMAL, (one, sl, wisher) -> true, NEVER, (you, one, sl, wisher) -> Healing.apply(one, one.getMaxHealth()));
        // somebody who dies near you, or has just died
        want("last_quick", "asks_last_wish", "I wish it were over quickly.", 1, one -> false, NEVER, NEVER, (you, one, sl, wisher) -> { if (one instanceof Mob) Spells.execute(you, one); });
        want("last_revenge", "asks_last_wish", "The one who died here wished for revenge on this one.", 1, one -> false, NEVER, NEVER, (you, one, sl, wisher) -> FoolPathway.strikeFlat(you, one, FoolGrowth.MIRACLE.floatAt(FoolPathway.sequenceOf(you)), FoolPathway.How.TRUE));
        want("last_things", "asks_last_wish", "The one who died here wished that this one had their things.", 1, one -> false, NEVER, NEVER, (you, one, sl, wisher) -> {});
        want("written", "asks_written", "", 3, one -> false, NEVER, NEVER, (you, one, sl, wisher) -> {});
        GIFTS.put("bread", (one, stack) -> stack.is(Items.BREAD));
        GIFTS.put("emerald", (one, stack) -> stack.is(Items.EMERALD));
        GIFTS.put("food", (one, stack) -> one instanceof Animal animal && animal.isFood(stack));

        GIFTS.put("last_things", (one, stack) -> true);

        OWN.put("well", new Own("wish_well", "I wish I were well again.", 1, (you, one, sl, wisher) -> {
            Healing.apply(one, one.getMaxHealth());
            Spells.cleanse(one);
            MysteriesFx.well(Eyes.all(sl), one);
        }));
        OWN.put("eat", new Own("asks_food", "I wish I had something to eat.", 1, (you, one, sl, wisher) -> { if (one instanceof Player player) player.getFoodData().eat(20, 1); }));
        OWN.put("home", new Own("asks_bed", "I wish I were at home.", 2, (you, one, sl, wisher) -> {
            if (!(one instanceof ServerPlayer player)) return;
            var home = player.getRespawnConfig() == null ? sl.getServer().getRespawnData() : player.getRespawnConfig().respawnData();
            ServerLevel there = sl.getServer().getLevel(home.dimension());
            if (there == null) return;
            net.lukario.circleofinevitability.combat.SafeSpots.load(there, Vec3.atBottomCenterOf(home.pos()));
            Vec3 at = Teleport.standNear(player, there, Vec3.atBottomCenterOf(home.pos()).add(0, .6, 0), 5);
            Teleport.of(player).ignoringTeleportRoots().fallGuard(60).goTo(there, at == null ? Vec3.atBottomCenterOf(home.pos()).add(0, 1, 0) : at);
        }));
        OWN.put("written", new Own("asks_written", "", 3, null));
    }

    private static final AbilityTextPrompt WRITES = AbilityTextPrompt.create("fool_wish").title("What do you wish for?").hint("I wish ...").otherwise((player, level, text) -> {
        Wisher wisher = ALL.get(player.getUUID());
        if (text.isBlank() || wisher == null) return;
        wisher.words = "\"" + text.strip() + "\"";
        for (UUID id : wisher.read) if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer you) you.sendSystemMessage(Component.literal(player.getName().getString() + " wishes: " + wisher.words + " Fulfil it in any way you like, then use Grant a Wish on them again."));
    });

    private GrantAWish() {}

    static void init() {}

    private static void want(String id, String icon, String words, int worth, java.util.function.Predicate<LivingEntity> who, Test arises, Test fulfilled, Comes comes) { WANTS.put(id, new Want(id, icon, words, worth, who, arises, fulfilled, comes)); }

    // ---------- what they are about ----------

    private static boolean free(ServerLevel sl, BlockPos pos) { return sl.getBlockState(pos).isAir() && sl.getBlockState(pos.below()).isFaceSturdy(sl, pos.below(), Direction.UP); }

    private static void bed(LivingEntity one, ServerLevel sl) {
        for (BlockPos pos : BlockPos.withinManhattan(one.blockPosition(), 4, 1, 4)) for (Direction side : Direction.Plane.HORIZONTAL) if (free(sl, pos) && free(sl, pos.relative(side))) {
            BlockState bed = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, side);
            sl.setBlock(pos.relative(side), bed.setValue(BedBlock.PART, BedPart.HEAD), 2 | 16);
            sl.setBlock(pos, bed.setValue(BedBlock.PART, BedPart.FOOT), 3);
            return;
        }
    }

    private static int sold(LivingEntity one) {
        int all = 0;
        for (MerchantOffer offer : ((AbstractVillager) one).getOffers()) all += offer.getUses();
        return all;
    }

    private static @Nullable Wolf wolf(LivingEntity one, ServerLevel sl, double blocks) { return Spells.nearest(sl.getEntitiesOfClass(Wolf.class, one.getBoundingBox().inflate(blocks), wolf -> wolf.isAlive() && !wolf.isTame()), one.position()); }
    private static @Nullable Animal partner(LivingEntity one, ServerLevel sl) { return Spells.nearest(sl.getEntitiesOfClass(Animal.class, one.getBoundingBox().inflate(16), other -> other != one && other.getType() == one.getType() && other.isAlive() && !other.isBaby()), one.position()); }
    private static @Nullable Animal young(LivingEntity one, ServerLevel sl) { return Spells.nearest(sl.getEntitiesOfClass(Animal.class, one.getBoundingBox().inflate(16), other -> other.getType() == one.getType() && other.isAlive() && other.isBaby()), one.position()); }

    /** The one who had become a zombie is a villager again, at once. */
    private static void isBack(ZombieVillager lost, ServerLevel sl) {
        lost.convertTo(net.minecraft.world.entity.EntityTypes.VILLAGER, net.minecraft.world.entity.ConversionParams.single(lost, false, false), villager -> {
            villager.setVillagerData(lost.getVillagerData());
            villager.refreshBrain(sl);
            net.minecraftforge.event.ForgeEventFactory.onLivingConvert(lost, villager);
        });
    }

    // ---------- who wishes for what ----------

    static @Nullable Wisher of(LivingEntity one) {
        Wisher wisher = ALL.get(one.getUUID());
        if (wisher != null && wisher.until <= one.level().getGameTime()) {
            ALL.remove(one.getUUID());
            return null;
        }
        return wisher;
    }

    /** The same one has the same wish only once in three days. */
    private static boolean had(LivingEntity one, Want want) {
        long before = one.getPersistentData().getLongOr("fool_wished_" + want.id, Long.MIN_VALUE), now = one.level().getGameTime();
        return before != Long.MIN_VALUE && now >= before && now - before < AGAIN;
    }

    static @Nullable Wisher wishes(LivingEntity one, ServerLevel sl, String id) {
        Want want = WANTS.get(id);
        if (had(one, want)) return null;
        Wisher wisher = new Wisher(one, want, LASTS);
        if (want.arises != NEVER && !want.arises.is(one, sl, wisher)) return null;
        ALL.put(one.getUUID(), wisher);
        return wisher;
    }

    private static void arises(LivingEntity one, ServerLevel sl) {
        List<Want> all = new ArrayList<>();
        for (Want want : WANTS.values()) if (want.who.test(one) && !had(one, want) && want.arises.is(one, sl, new Wisher(one, want, LASTS))) {
            all.add(want);
            if (want.worth > 1) break;                                                                   // after a bad night nobody thinks of bread
        }
        if (!all.isEmpty()) wishes(one, sl, all.getLast().worth > 1 ? all.getLast().id : all.get(sl.getRandom().nextInt(all.size())).id);
    }

    static void tick(ServerPlayer you, ServerLevel sl) {
        if (you.tickCount % LOOKS != 7 || !FoolPathway.isFool(you, 2)) return;
        Wishes.shows(you);
        int stars = 0;
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(HEARS), one -> one != you && one.isAlive())) {
            Wisher wisher = of(one);
            boolean near = one.distanceTo(you) <= REACH;
            if (wisher == null && near && stars < MOST && one instanceof Mob mob && !Puppets.is(mob) && mob.getTarget() == null && sl.getRandom().nextFloat() < ARISES) {
                arises(one, sl);
                wisher = of(one);
            }
            if (wisher == null) continue;
            if (wisher.want.fulfilled.is(one, sl, wisher)) {
                fulfilled(you, one, sl, wisher);
                continue;
            }
            if (!near || ++stars > MOST) continue;
            Map<UUID, Long> shown = STARS.computeIfAbsent(you.getUUID(), id -> new HashMap<>());
            if (shown.getOrDefault(one.getUUID(), 0L) > sl.getGameTime()) continue;
            shown.put(one.getUUID(), sl.getGameTime() + STAR);
            MysteriesFx.wishSeen(you, one, STAR, FoolPathway.tag("star", one));
        }
        if (you.tickCount % PUPPETS < LOOKS && FoolPathway.sequenceOf(you) <= 1) puppets(you, sl);
    }

    /** From Sequence 1 on your puppets see wishes too, and fulfil them for you: one of them, now and then. */
    private static void puppets(ServerPlayer you, ServerLevel sl) {
        for (Mob puppet : Puppets.near(you, FULFILS)) for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, puppet.getBoundingBox().inflate(8), one -> one.isAlive() && !(one instanceof Player))) {
            Wisher wisher = of(one);
            if (wisher == null || wisher.want.id.startsWith("last_")) continue;
            puppet.getNavigation().moveTo(one, 1.1);
            puppet.swing(InteractionHand.MAIN_HAND);
            wisher.want.comes.true_(you, one, sl, wisher);
            wisher.read.add(you.getUUID());
            fulfilled(you, one, sl, wisher);
            return;
        }
    }

    /** It is so. Whoever had read the wish has earned what it is worth. */
    static void fulfilled(ServerPlayer you, LivingEntity one, ServerLevel sl, Wisher wisher) {
        if (ALL.remove(one.getUUID()) == null) return;
        one.getPersistentData().putLong("fool_wished_" + wisher.want.id, sl.getGameTime());
        Eyes.only(you).clear(one, FoolPathway.tag("star", one));
        STARS.values().forEach(shown -> shown.remove(one.getUUID()));
        if (!wisher.read.contains(you.getUUID())) return;
        MysteriesFx.wishGranted(Eyes.all(sl), one);
        FoolDeeds.wish(you, one, wisher.count < 0 ? -wisher.count : wisher.want.worth);
        Wishes.earns(you, wisher.count < 0 ? -wisher.count : wisher.want.worth);
    }

    private static @Nullable ServerPlayer reader(ServerLevel sl, Wisher wisher) {
        for (UUID id : wisher.read) if (sl.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer you && FoolPathway.isFool(you, 2)) return you;
        return null;
    }

    // ---------- reading and granting ----------

    /** Reading costs nothing, and neither does asking a player. */
    static boolean reads(ServerPlayer player) {
        LivingEntity one = aimed(player, player.level());
        if (one == null) return false;
        Wisher wisher = of(one);
        return wisher == null ? one instanceof Player : !wisher.read.contains(player.getUUID()) || wisher.want.id.equals("written") && wisher.count == 0;
    }

    private static @Nullable LivingEntity aimed(ServerPlayer player, ServerLevel sl) { return Spells.aimLiving(player, sl, FoolPathway.grownReach(player, 2, REACH), false, one -> one != player && (one instanceof Player || of(one) != null)); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity one = aimed(player, sl);
        if (one == null) return FoolPathway.refuse(player, "Look at somebody who has a star over them, or at another player");
        Wisher wisher = of(one);
        if (wisher == null) {
            if (!(one instanceof ServerPlayer other)) return AbilityWheel.Result.REFUSED;
            if (had(other, WANTS.get("written"))) return FoolPathway.refuse(player, "They have wished for something in the last three days");
            asks(player, other);
            player.sendOverlayMessage(Component.literal("You ask " + other.getName().getString() + " what they wish for"));
            return AbilityWheel.Result.FREE;
        }
        if (!wisher.read.contains(player.getUUID())) {
            wisher.read.add(player.getUUID());
            player.sendSystemMessage(Component.literal(one.getName().getString() + ": " + wisher.words + " It is worth " + wisher.want.worth + (wisher.want.worth == 1 ? " Wish." : " Wishes.") + " Fulfil it, or use this again and let it come true for 1 of yours."));
            return AbilityWheel.Result.FREE;
        }
        if (one instanceof ServerPlayer other && wisher.want.id.equals("written") && wisher.count == 0) {
            Asked.of("fool_came_true", 600).option(FoolPathway.icon("wish_there"), "Yes", "It has come true", it -> { if (of(it) == wisher) fulfilled(player, it, it.level(), wisher); }).option(FoolPathway.icon("wish_limit"), "Not yet", "", it -> {}).ask(other, player.getDisplayName().copy().append(" asks whether your wish has come true."));
            player.sendOverlayMessage(Component.literal("You ask whether it has come true"));
            return AbilityWheel.Result.FREE;
        }
        if (!Wishes.pays(player, 1)) return FoolPathway.refuse(player, "You have no Wish of your own to spend. Fulfil it with your hands");
        comesTrue(player, one, sl, wisher);
        return AbilityWheel.Result.DONE;
    }

    private static void comesTrue(ServerPlayer you, LivingEntity one, ServerLevel sl, Wisher wisher) {
        if (wisher.count < 0 && OWN.values().stream().filter(own -> own.words.equals(wisher.words)).findFirst().orElse(null) instanceof Own own && own.comes != null) own.comes.true_(you, one, sl, wisher);
        else wisher.want.comes.true_(you, one, sl, wisher);
        fulfilled(you, one, one.level() instanceof ServerLevel there ? there : sl, wisher);
    }

    // ---------- what players wish for ----------

    /** They pick one from a list, or write it down themselves. */
    private static void asks(ServerPlayer you, ServerPlayer other) {
        Asked asked = Asked.of("fool_wish", 1200);
        OWN.forEach((id, own) -> asked.option(FoolPathway.icon(own.icon), own.comes == null ? "Something else" : own.words, own.comes == null ? "Write it down" : "", one -> own(you, one, id)));
        asked.ask(other, you.getDisplayName().copy().append(" asks what you wish for."));
    }

    /** From now on they wish for this, and 'you' knows it. A count below zero is its worth: it is one of the list. */
    static @Nullable Wisher own(ServerPlayer you, ServerPlayer one, String id) {
        Want written = WANTS.get("written");
        if (had(one, written)) return null;
        Own own = OWN.get(id);
        Wisher wisher = new Wisher(one, written, LASTS);
        wisher.read.add(you.getUUID());
        if (own.comes != null) {
            wisher.words = own.words;
            wisher.count = -own.worth;
        }
        ALL.put(one.getUUID(), wisher);
        if (own.comes == null) WRITES.open(one);
        else you.sendSystemMessage(Component.literal(one.getName().getString() + ": " + own.words + " Use Grant a Wish on them to let it come true."));
        return wisher;
    }

    /** Somebody prays, wherever they are: a Fool of Sequence 0 hears it when they say their name (or the Fool's) and that they wish for something. */
    static void prays(ServerPlayer who, String text) {
        String said = text.toLowerCase(java.util.Locale.ROOT);
        if (!said.contains("wish")) return;
        for (ServerPlayer you : who.level().getServer().getPlayerList().getPlayers()) {
            if (you == who || !FoolPathway.isFool(you, 0) || !said.contains("fool") && !said.contains(you.getGameProfile().name().toLowerCase(java.util.Locale.ROOT)) || had(who, WANTS.get("written"))) continue;
            String id = said.contains("home") ? "home" : said.contains("eat") || said.contains("food") || said.contains("bread") ? "eat" : said.contains("well") || said.contains("heal") ? "well" : "written";
            Wisher wisher = new Wisher(who, WANTS.get("written"), LASTS);
            wisher.read.add(you.getUUID());
            wisher.words = id.equals("written") ? "\"" + text.strip() + "\"" : OWN.get(id).words;
            if (!id.equals("written")) wisher.count = -OWN.get(id).worth;
            ALL.put(who.getUUID(), wisher);
            Component says = Component.literal(who.getName().getString() + " prays to you: \"" + text.strip() + "\"");
            if (id.equals("written")) you.sendSystemMessage(says);
            else Asked.of("fool_prayer_" + who.getId(), 1200).option(FoolPathway.icon("wish_there"), "Let it come true", "1 of your Wishes", it -> {
                if (of(who) != wisher || !who.isAlive()) return;
                if (Wishes.pays(it, 1)) comesTrue(it, who, who.level(), wisher);
                else FoolPathway.refuse(it, "You have no Wish of your own to spend");
            }).option(FoolPathway.icon("wish_limit"), "Leave it", "", it -> {}).ask(you, says);
        }
    }

    // ---------- fulfilling one with your hands ----------

    /** You hold out what they wish for. True: they have taken it. */
    static boolean gives(ServerPlayer you, Entity target, InteractionHand hand) {
        if (ALL.isEmpty() || !(target instanceof LivingEntity one) || !(of(one) instanceof Wisher wisher) || !(GIFTS.get(wisher.want.id) instanceof Gift gift) || !wisher.read.contains(you.getUUID())) return false;
        ItemStack held = you.getItemInHand(hand);
        if (held.isEmpty() || !gift.is(one, held)) return false;
        if (one instanceof Player player) player.getInventory().placeItemBackInInventory(held.copyWithCount(1));
        else if (one instanceof Villager villager) villager.getInventory().addItem(held.copyWithCount(1));
        held.consume(1, you);
        you.swing(hand, true);
        fulfilled(you, one, you.level(), wisher);
        return true;
    }

    /** A zombie is a villager again: whoever wished for it, near there, has them back. */
    static void turned(LivingEntity before, LivingEntity after) {
        if (ALL.isEmpty() || !(before instanceof ZombieVillager) || !(after.level() instanceof ServerLevel sl)) return;
        for (Wisher wisher : List.copyOf(ALL.values())) if (before.getUUID().equals(wisher.other) && wisher.want.id.equals("come_back") && sl.getEntity(wisher.who) instanceof LivingEntity one && reader(sl, wisher) instanceof ServerPlayer you) fulfilled(you, one, sl, wisher);
    }

    // ---------- the last wish ----------

    private static boolean mourned(LivingEntity one) { return one instanceof AbstractVillager || one instanceof Player || one instanceof TamableAnimal pet && pet.isTame(); }

    /** Somebody is badly hurt near you: they wish it were over quickly. */
    static void hurt(LivingEntity one, float amount) {
        if (!mourned(one) || one.getHealth() - amount <= 0 || one.getHealth() - amount > one.getMaxHealth() * .2f || of(one) != null || had(one, WANTS.get("last_quick")) || !(one.level() instanceof ServerLevel sl)) return;
        if (fool(one, sl) != null) ALL.put(one.getUUID(), new Wisher(one, WANTS.get("last_quick"), 400));
    }

    /** Somebody has died near you. */
    static void died(LivingEntity one, @Nullable Entity by, ServerLevel sl) {
        Wisher wisher = ALL.get(one.getUUID());
        if (wisher != null) {
            ServerPlayer you = reader(sl, wisher);
            if (you != null && (wisher.want.id.equals("last_quick") || wisher.want.id.equals("last_revenge"))) fulfilled(you, one, sl, wisher);
            ALL.remove(one.getUUID());
        }
        if (!mourned(one) || fool(one, sl) == null || by instanceof ServerPlayer you && FoolPathway.isFool(you, 2)) return;
        // revenge: the star is over whoever did it. Their things: it is over whoever was nearest to them
        if (by instanceof LivingEntity killer && killer != one && !(killer instanceof Player) && killer.isAlive() && of(killer) == null) ALL.put(killer.getUUID(), new Wisher(killer, WANTS.get("last_revenge"), REVENGE));
        else if (Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(REACH), other -> other != one && other.isAlive() && mourned(other) && of(other) == null && !FoolPathway.isFool(other, 2)), one.position()) instanceof LivingEntity heir) ALL.put(heir.getUUID(), new Wisher(heir, WANTS.get("last_things"), REVENGE));
    }

    private static @Nullable ServerPlayer fool(LivingEntity one, ServerLevel sl) {
        for (ServerPlayer you : sl.players()) if (you != one && you.distanceTo(one) <= REACH && FoolPathway.isFool(you, 2)) return you;
        return null;
    }

    static void forget(UUID who) {
        STARS.remove(who);
        ALL.remove(who);
    }

    static void stops() {
        ALL.clear();
        STARS.clear();
    }
}
