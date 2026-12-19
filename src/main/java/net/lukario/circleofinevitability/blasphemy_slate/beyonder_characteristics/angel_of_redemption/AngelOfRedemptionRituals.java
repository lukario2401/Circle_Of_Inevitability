package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.combat.Countdown;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Transformed;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Key 2, Ritual Spells (Alms Monk 8): Read Luck, Prophecy Spell, Misfortune Gift, Animal Hide, Substitution, Exorcism.
 * The Alms Monk prays instead of casting: tulips are its ritual herb, resin clumps stand in for gray amber. Humility
 * (AngelOfRedemption.humble) makes them cheaper and longer.
 */
final class AngelOfRedemptionRituals {

    private AngelOfRedemptionRituals() {}

    // Read Luck
    static final int READ_SEQUENCE = AngelOfRedemption.ALMS_MONK;
    static final int READ_COST = 30;
    static final int READ_TICKS = 600;
    static final double READ_RANGE = 24;
    static final double LUCKY = 10, UNLUCKY = -10;           // the halo turns gold above, ashen red below
    static final int DISASTER_MISFORTUNE = 5;                // a black flicker: Misfortune this high, or near death
    static final String READ_UNTIL = "eternal_aeon_read_luck_until";
    static final String HALO = "eternal_aeon_halo";

    // Prophecy Spell
    static final int PROPHECY_SEQUENCE = AngelOfRedemption.ALMS_MONK;
    static final int PROPHECY_COST = 120;
    static final double PROPHECY_REACH = 4;
    static final int PROPHECY_FROZEN = 400;
    static final int PROPHECY_QUESTIONS = 3;
    static final Set<EntityType<?>> LONG_DEAD = Set.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.HUSK,
            EntityTypes.STRAY, EntityTypes.DROWNED, EntityTypes.ZOMBIE_VILLAGER);

    // Misfortune Gift
    static final int GIFT_SEQUENCE = AngelOfRedemption.ALMS_MONK;
    static final int GIFT_COST = 150;
    static final int GIFT_KEEPS = 72000, GIFT_KEEPS_ASCETIC = 312000;   // 3 in-game days, 13 for an Ascetic
    static final int GIFT_FALLS_MIN = 12000, GIFT_FALLS_MAX = 24000;    // theirs falls half a day to a day later
    static final String GIFT = "eternal_aeon_gift";
    static final String GIFTS = "eternal_aeon_gifts";                    // the giver's record of gifts not yet passed

    // Animal Hide
    static final int HIDE_SEQUENCE = AngelOfRedemption.ALMS_MONK;
    static final int HIDE_COST = 300;
    static final int HIDE_RITE = 5, HIDE_RITE_ASCETIC = 1;   // seconds of prayer
    static final double HIDE_REACH = 3, HIDE_REACH_ASCETIC = 10;
    static final int HIDE_MOB_TICKS = 400, HIDE_PLAYER_TICKS = 200, HIDE_SELF_TICKS = 6000;
    static final String DISGUISE = "eternal_aeon_disguised_until";
    static final Map<Item, EntityType<? extends Mob>> HIDES = new LinkedHashMap<>();

    static {
        HIDES.put(Items.LEATHER, EntityTypes.COW);
        HIDES.put(Items.RABBIT_HIDE, EntityTypes.RABBIT);
        HIDES.put(Items.FEATHER, EntityTypes.CHICKEN);
        HIDES.put(Items.ARMADILLO_SCUTE, EntityTypes.ARMADILLO);
        HIDES.put(Items.TURTLE_SCUTE, EntityTypes.TURTLE);
        // any wool: a sheep (see hideFor)
    }

    // Substitution
    static final int SUB_SEQUENCE = AngelOfRedemption.ALMS_MONK;
    static final int SUB_COST = 250;
    static final double SUB_REACH = 4;
    static final double SUB_BED = 32;
    static final int SUB_TICKS = 12000;
    static final String SUB_WHO = "eternal_aeon_substitute";
    static final String SUB_UNTIL = "eternal_aeon_substitute_until";

    // Exorcism
    static final int EXORCISM_SEQUENCE = AngelOfRedemption.ALMS_MONK;
    static final int EXORCISM_COST = 400;                    // Sequence 8 holds 400
    static final int EXORCISM_RITE = 6;
    static final double EXORCISM_RANGE = 12;
    static final float WEAK_UNDEAD = 20f;                    // undead with this much max health or less are banished
    static final float STRONG_UNDEAD_LOSS = 0.3f;

    static {
        Misfortune.addRedirect(AngelOfRedemptionRituals::substituteFor);
    }

    // =========================
    // Read Luck
    // =========================

    static AbilityWheel.Result readLuck(ServerPlayer player, ServerLevel sl) {
        int ticks = AngelOfRedemption.ritualTicks(player, Math.round(READ_TICKS * AngelOfRedemption.power(player, READ_SEQUENCE)));
        player.getPersistentData().putLong(READ_UNTIL, sl.getGameTime() + ticks);
        showHalos(player, sl);
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.TULIP_BUNDLE, player.position().add(Spells.flatLook(player)).add(0, 1, 0),
                player.getYRot(), AngelOfRedemptionFx.TULIP_CRIMSON, 0.6f, 30);
        readLuckLook(sl, player);
        return AbilityWheel.Result.DONE;
    }

    static boolean reading(Player player) {
        return player.getPersistentData().getLongOr(READ_UNTIL, 0L) > player.level().getGameTime();
    }

    private static void showHalos(ServerPlayer player, ServerLevel sl) {
        for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(READ_RANGE),
                e -> e != player && e.isAlive() && !e.isInvisible())) {
            halo(sl, near, 45, 1f);
            fortuneLook(player, near);
        }
    }

    /** The color of a creature's fortune: gold, ashen red, black (a disaster coming), pink (love), or a faint slate. */
    static int fortuneColor(LivingEntity entity) {
        double luck = Luck.balance(entity);                  // Luck minus Hex
        int misfortune = Misfortune.level(entity);
        // a nearly full Misfortune bar is a disaster on its way too
        if (misfortune >= DISASTER_MISFORTUNE || net.lukario.circleofinevitability.fate.LuckUse.misfortune(entity) >= 80
                || entity.getHealth() < entity.getMaxHealth() / 4) return AngelOfRedemptionFx.THORN_BLACK;
        if (entity instanceof Animal animal && animal.isInLove()) return AngelOfRedemptionFx.LOVE_PINK;
        if (luck > LUCKY) return AngelOfRedemptionFx.LUCK_GOLD;
        if (luck < UNLUCKY || misfortune > 0) return AngelOfRedemptionFx.MISFORTUNE_RED;
        return AngelOfRedemptionFx.SLATE_LIGHT;
    }

    /** A luck halo over a creature for 'ticks' (Read Luck, Luck Intuition). */
    static void halo(ServerLevel sl, LivingEntity entity, int ticks, float size) {
        haloColored(sl, entity, ticks, size, fortuneColor(entity));
    }

    private static void haloColored(ServerLevel sl, LivingEntity entity, int ticks, float size, int color) {
        float width = (float) Math.max(0.5, entity.getBbWidth()) * size;
        AngelOfRedemptionFx.wear(sl, entity, AngelOfRedemptionFx.LUCK_HALO.color(color).scale(width).fade(3, 6),
                new Vec3(0, entity.getBbHeight() + 0.25, 0), ticks, HALO);
    }

    // =========================
    // Prophecy Spell
    // =========================

    static AbilityWheel.Result prophecySpell(ServerPlayer player, ServerLevel sl) {
        LivingEntity dead = Spells.aimLiving(player, sl, PROPHECY_REACH, false, e -> LONG_DEAD.contains(e.getType()));
        if (dead == null) {
            Spells.tell(player, Component.literal("Look at an undead within " + (int) PROPHECY_REACH + " blocks: a zombie, skeleton, husk, stray or drowned."));
            return AbilityWheel.Result.REFUSED;
        }
        if (dead.isOnFire()) {
            Spells.tell(player, Component.literal("It is burning: a cremated body has nothing to say."));
            return AbilityWheel.Result.REFUSED;
        }
        List<Predicate<ItemStack>> needs = List.of(s -> s.is(Items.RED_TULIP) || s.is(Items.ORANGE_TULIP) || s.is(Items.WHITE_TULIP) || s.is(Items.PINK_TULIP),
                s -> s.is(Items.SPIDER_EYE), s -> s.is(Items.FEATHER));
        if (!player.isCreative()) {
            for (Predicate<ItemStack> need : needs)
                if (find(player, need) < 0) {
                    Spells.tell(player, Component.literal("The concoction needs a tulip, a spider eye and a feather."));
                    return AbilityWheel.Result.REFUSED;
                }
            for (Predicate<ItemStack> need : needs) player.getInventory().getItem(find(player, need)).shrink(1);
        }
        if (dead instanceof Mob mob) mob.setTarget(null);
        Root.apply(dead, PROPHECY_FROZEN, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK);
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.TULIP_BUNDLE, dead.getEyePosition(), player.getYRot(), AngelOfRedemptionFx.TULIP_CRIMSON, 0.5f, 30);
        prophecyLook(sl, player, dead);
        askTheDead(player, dead);
        return AbilityWheel.Result.DONE;
    }

    /** The questions it can answer: things Minecraft already knows about the future. */
    private static final List<String> QUESTIONS = List.of(
            "When will the weather turn?",
            "When does the next night fall, and will its moon be full?",
            "How many nights until the phantoms come for me?",
            "When will the wandering trader next try to come?",
            "What fate awaits a named player?");

    private static void askTheDead(ServerPlayer player, LivingEntity dead) {
        AbilityList list = AbilityList.create("eternal_aeon_prophecy").title("Ask the dead three questions")
                .maxPicks(PROPHECY_QUESTIONS).confirmLabel("Ask")
                .hint("Only the future, and one thing per question.");
        for (String question : QUESTIONS) list.row(AngelOfRedemptionFx.icon("prophecy_spell"), question, "");
        list.onPick((asker, picks) -> {
            if (!(asker.level() instanceof ServerLevel sl)) return;
            answerLook(sl, dead);
            boolean named = false;
            for (int pick : picks) {
                if (pick == 4) named = true;
                else say(asker, dead, answer(asker, sl, pick));
            }
            if (named) AbilityTextPrompt.create("eternal_aeon_prophecy_name").title("Whose fate?").hint("A player's name")
                    .otherwise((who, level, text) -> say(who, dead, fateOf(who, text.trim())))
                    .open(asker);
        });
        list.open(player);
    }

    private static void say(ServerPlayer player, LivingEntity dead, String answer) {
        player.sendSystemMessage(Component.literal("§7" + dead.getType().getDescription().getString() + " rasps: §f" + answer));
    }

    static String answer(ServerPlayer player, ServerLevel sl, int question) {
        long clock = sl.getOverworldClockTime();
        long day = Math.floorMod(clock, 24000L);
        return switch (question) {
            case 0 -> {
                var weather = sl.getWeatherData();
                if (weather.isThundering()) yield "The storm breaks in " + minutes(weather.getThunderTime()) + ".";
                if (weather.isRaining()) yield "The rain stops in " + minutes(weather.getRainTime()) + ".";
                int clear = weather.getClearWeatherTime() > 0 ? weather.getClearWeatherTime() : weather.getRainTime();
                yield "Rain comes in " + minutes(clear) + ".";
            }
            case 1 -> {
                long untilNight = day < 13000 ? 13000 - day : 24000 - day + 13000;
                long nightNumber = (clock + untilNight) / 24000L;
                boolean full = Math.floorMod(nightNumber, 8L) == 0;
                yield (day >= 13000 && day < 23000 ? "It is night now. The next one" : "Night") + " falls in " + minutes(untilNight)
                        + ", and its moon will " + (full ? "be full." : "not be full.");
            }
            case 2 -> {
                int since = player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
                if (since >= 72000) yield "They come for you tonight.";
                long nights = (72000 - since + 23999) / 24000;
                yield "They come after " + nights + (nights == 1 ? " more night" : " more nights") + " without sleep.";
            }
            case 3 -> {
                var trader = sl.getServer().overworld().getDataStorage().computeIfAbsent(net.minecraft.world.level.saveddata.WanderingTraderData.TYPE);
                yield "The trader tries to come in " + minutes(trader.spawnDelay()) + ", with a " + trader.spawnChance() + "% chance.";
            }
            default -> "Ask me something else.";
        };
    }

    static String fateOf(ServerPlayer asker, String name) {
        ServerPlayer other = asker.level().getServer().getPlayerList().getPlayerByName(name);
        if (other == null) return "I do not know that name.";
        if (Misfortune.level(other) >= DISASTER_MISFORTUNE || net.lukario.circleofinevitability.fate.LuckUse.misfortune(other) >= 80
                || other.getHealth() < other.getMaxHealth() / 4) return "A death is drawing near them.";
        double luck = Luck.balance(other);
        if (net.lukario.circleofinevitability.fate.LuckUse.fortune(other) >= 80) return "A stroke of fortune is close for them.";
        if (luck > LUCKY) return "Fortune walks with them.";
        if (luck < UNLUCKY || Misfortune.level(other) > 0) return "Misfortune follows them.";
        return "Their road is quiet, for now.";
    }

    private static String minutes(long ticks) {
        long seconds = Math.max(0, ticks / 20);
        return seconds < 90 ? seconds + " seconds" : (seconds + 30) / 60 + " minutes";
    }

    // =========================
    // Misfortune Gift
    // =========================

    static AbilityWheel.Result misfortuneGift(ServerPlayer player, ServerLevel sl) {
        // the Hex bar is the bad luck to give away (Luck no longer cancels it out)
        double luck = -net.lukario.circleofinevitability.fate.LuckUse.hex(player);
        int levels = Misfortune.level(player);
        if (luck >= 0 && levels <= 0) {
            Spells.tell(player, Component.literal("You have no bad luck to give away."));
            return AbilityWheel.Result.REFUSED;
        }
        ItemStack gift = player.getOffhandItem();
        if (gift.isEmpty() || isGift(gift)) {
            Spells.tell(player, Component.literal("Hold something in your off hand to pray your misfortune into."));
            return AbilityWheel.Result.REFUSED;
        }
        int resin = find(player, s -> s.is(Items.RESIN_CLUMP));
        if (resin < 0 && !player.isCreative()) {
            Spells.tell(player, Component.literal("The prayer needs a resin clump."));
            return AbilityWheel.Result.REFUSED;
        }
        if (resin >= 0 && !player.isCreative()) player.getInventory().getItem(resin).shrink(1);
        double carried = Math.min(0, luck);
        long keeps = sl.getGameTime() + (Beyonder.hasSequence(player, AngelOfRedemption.ASCETIC) ? GIFT_KEEPS_ASCETIC : GIFT_KEEPS);
        String id = UUID.randomUUID().toString().substring(0, 8);
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("giver", player.getStringUUID());
        tag.putDouble("luck", carried);
        tag.putInt("levels", Math.max(0, levels));
        tag.putLong("until", keeps);
        CustomData.update(DataComponents.CUSTOM_DATA, gift, all -> all.put(GIFT, tag));
        List<String> record = new ArrayList<>(records(player));
        record.add(id + "\t" + carried + "\t" + Math.max(0, levels) + "\t" + keeps);
        player.getPersistentData().putString(GIFTS, String.join("\n", record));
        if (carried < 0) net.lukario.circleofinevitability.fate.LuckUse.cleanse(player, -carried);             // your Hex lifts at once
        net.lukario.circleofinevitability.fate.LuckUse.clearMisfortune(player);                                  // the curse and its bar go into the gift
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.GRAY_AMBER_LUMP, player.position().add(Spells.flatLook(player).scale(0.7)).add(0, 1, 0),
                player.getYRot(), AngelOfRedemptionFx.MISFORTUNE_RED, 0.6f, 30);
        giftLook(sl, player);
        Spells.tell(player, Component.literal("Your misfortune is in the " + gift.getHoverName().getString()
                + ". Let someone take it who should not."));
        return AbilityWheel.Result.DONE;
    }

    static boolean isGift(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(GIFT);
    }

    private static List<String> records(Player player) {
        String saved = player.getPersistentData().getStringOr(GIFTS, "");
        return saved.isEmpty() ? List.of() : List.of(saved.split("\n"));
    }

    private static final Set<String> PASSED_WHILE_AWAY = new HashSet<>();

    /** Someone took a Gift: if it was not theirs to take, its misfortune is theirs, half a day to a day later. */
    static void taken(LivingEntity taker, ItemStack stack, UUID thrower) {
        if (!(taker.level() instanceof ServerLevel sl) || !isGift(stack)) return;
        CompoundTag tag = stack.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(GIFT);
        String giver = tag.getStringOr("giver", "");
        if (giver.equals(taker.getStringUUID()) || (thrower != null && thrower.equals(taker.getUUID()))) return;   // it is theirs
        CustomData.update(DataComponents.CUSTOM_DATA, stack, all -> all.remove(GIFT));
        if (tag.getLongOr("until", 0L) <= sl.getGameTime()) return;      // it sank back into its giver already
        takenLook(sl, taker);
        double luck = tag.getDoubleOr("luck", 0);
        int levels = tag.getIntOr("levels", 0);
        String id = tag.getStringOr("id", "");
        try {
            ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(UUID.fromString(giver));
            if (owner != null) forget(owner, id);
            else PASSED_WHILE_AWAY.add(id);
        } catch (IllegalArgumentException ignored) {}
        int delay = GIFT_FALLS_MIN + taker.getRandom().nextInt(GIFT_FALLS_MAX - GIFT_FALLS_MIN + 1);
        Later.run(sl, delay, () -> {
            if (!taker.isAlive()) return;
            if (luck < 0) net.lukario.circleofinevitability.fate.LuckUse.curse(taker, -luck);
            if (levels > 0) Misfortune.add(taker, (Player) null, levels, Misfortune.MAX_LEVEL, 6000);
        });
    }

    private static void forget(Player giver, String id) {
        List<String> kept = records(giver).stream().filter(line -> !line.startsWith(id + "\t")).toList();
        giver.getPersistentData().putString(GIFTS, String.join("\n", kept));
    }

    /** Once a second for the giver: a gift not passed on in time sinks back into them for good. */
    private static void giftsTick(ServerPlayer player, ServerLevel sl) {
        List<String> lines = records(player);
        if (lines.isEmpty()) return;
        List<String> kept = new ArrayList<>();
        for (String line : lines) {
            String[] p = line.split("\t");
            if (p.length < 4 || PASSED_WHILE_AWAY.remove(p[0])) continue;
            if (Long.parseLong(p[3]) > sl.getGameTime()) {
                kept.add(line);
                continue;
            }
            double luck = Double.parseDouble(p[1]);
            int levels = Integer.parseInt(p[2]);
            if (luck < 0) net.lukario.circleofinevitability.fate.LuckUse.curse(player, -luck);
            if (levels > 0) Misfortune.add(player, (Player) null, levels, Misfortune.MAX_LEVEL, 6000);
            Spells.tell(player, Component.literal("Nobody took your gift. Its misfortune sinks back into you."));
        }
        player.getPersistentData().putString(GIFTS, String.join("\n", kept));
    }

    // =========================
    // Animal Hide
    // =========================

    static AbilityWheel.Result animalHide(ServerPlayer player, ServerLevel sl) {
        if (disguised(player)) {
            Transformed.end(player);
            Unnoticed.end(player);
            player.getPersistentData().remove(DISGUISE);
            hideLook(sl, player, false);
            return AbilityWheel.Result.FREE;
        }
        if (Countdown.isRunning(player)) {
            Spells.tell(player, Component.literal("You are already in the middle of a rite."));
            return AbilityWheel.Result.REFUSED;
        }
        boolean appropriator = Beyonder.hasSequence(player, AngelOfRedemption.FATE_APPROPRIATOR);
        int slot = hideSlot(player);
        if (slot < 0 && !appropriator && !player.isCreative()) {
            Spells.tell(player, Component.literal("You need a hide: leather, rabbit hide, wool, a feather, or a scute."));
            return AbilityWheel.Result.REFUSED;
        }
        EntityType<? extends Mob> animal = slot < 0 ? EntityTypes.COW : hideFor(player.getInventory().getItem(slot));
        boolean ascetic = Beyonder.hasSequence(player, AngelOfRedemption.ASCETIC);
        double reach = ascetic ? HIDE_REACH_ASCETIC : HIDE_REACH;
        LivingEntity target = Spells.aimLiving(player, sl, reach, false, e -> !(e instanceof net.minecraft.world.entity.decoration.ArmorStand));
        if (slot >= 0 && !appropriator && !player.isCreative()) player.getInventory().getItem(slot).shrink(1);
        if (target == null) {                                              // on yourself: a disguise
            int ticks = AngelOfRedemption.ritualTicks(player, HIDE_SELF_TICKS);
            if (!Transformed.into(player, animal, ticks, false)) return AbilityWheel.Result.REFUSED;
            Unnoticed.hide(player, ticks);
            player.getPersistentData().putLong(DISGUISE, sl.getGameTime() + ticks);
            AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.ANIMAL_HIDE, player.position().add(0, 1, 0), player.getYRot(), 0xFFFFFFFF, 1f, 20);
            hideLook(sl, player, true);
            Spells.tell(player, Component.literal("You wear the hide. Hostile creatures ignore you until you strike. Pick it again to take it off."));
            return AbilityWheel.Result.DONE;
        }
        if (Spells.isBoss(target)) {
            Spells.tell(player, Component.literal("It is too great to wear a hide."));
            return AbilityWheel.Result.REFUSED;
        }
        int rite = AngelOfRedemption.riteSeconds(player, ascetic ? HIDE_RITE_ASCETIC : HIDE_RITE);
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.ANIMAL_HIDE, target.position().add(0, target.getBbHeight() + 0.4, 0), player.getYRot(), 0xFFFFFFFF, 0.8f, rite * 20);
        Countdown.seconds(rite).colors(0xDCE2F4, 0xC2324B)
                .onSecond(left -> riteLook(sl, player, rite - left))
                .keepWhile(() -> target.isAlive() && target.distanceTo(player) <= reach + 1)
                .onFinish(() -> {
                    int ticks = AngelOfRedemption.ritualTicks(player, target instanceof Player ? HIDE_PLAYER_TICKS : HIDE_MOB_TICKS);
                    if (Transformed.into(target, animal, ticks)) hideLook(sl, target, true);
                    else Spells.tell(player, Component.literal("The hide will not take."));
                })
                .onCancel(() -> Spells.tell(player, Component.literal("The rite was broken.")))
                .start(player);
        return AbilityWheel.Result.DONE;
    }

    static boolean disguised(ServerPlayer player) {
        return player.getPersistentData().getLongOr(DISGUISE, 0L) > player.level().getGameTime() && Transformed.isTransformed(player);
    }

    private static int hideSlot(Player player) {
        if (hideFor(player.getOffhandItem()) != null) return net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND;
        return find(player, stack -> hideFor(stack) != null);
    }

    static EntityType<? extends Mob> hideFor(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(ItemTags.WOOL)) return EntityTypes.SHEEP;
        return HIDES.get(stack.getItem());
    }

    static String hideDescription(ServerPlayer player) {
        boolean ascetic = player != null && Beyonder.hasSequence(player, AngelOfRedemption.ASCETIC);
        return "Wrap a creature in an animal hide (leather, rabbit hide, wool, a feather or a scute) and pray"
                + (ascetic ? " for a moment: thrown up to 10 blocks," : " for " + AngelOfRedemption.riteSeconds(player, HIDE_RITE) + " seconds within 3 blocks:")
                + " it becomes that animal, mute and powerless, for 20 seconds (a player for 10). Aim at nothing to wear it yourself: hostile creatures ignore you. Pick it again to take it off.";
    }

    // =========================
    // Substitution
    // =========================

    static AbilityWheel.Result substitution(ServerPlayer player, ServerLevel sl) {
        LivingEntity stand = Spells.aimLiving(player, sl, SUB_REACH, false,
                e -> e instanceof AbstractVillager || e instanceof TamableAnimal t && t.isTame() || Spells.isFriend(player, e));
        if (stand == null) {
            Spells.tell(player, Component.literal("Look at a villager, a tame animal or an ally within " + (int) SUB_REACH + " blocks."));
            return AbilityWheel.Result.REFUSED;
        }
        var respawn = player.getRespawnConfig();
        if (respawn == null || respawn.respawnData().dimension() != sl.dimension()
                || Vec3.atCenterOf(respawn.respawnData().pos()).distanceTo(player.position()) > SUB_BED) {
            Spells.tell(player, Component.literal("It must live in your house: stay within " + (int) SUB_BED + " blocks of your bed."));
            return AbilityWheel.Result.REFUSED;
        }
        int emeralds = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(Items.EMERALD)) { emeralds += stack.getCount(); stack.setCount(0); }
        }
        if (emeralds == 0 && !player.isCreative()) {
            Spells.tell(player, Component.literal("You must spend all your money on it, and you carry no emeralds."));
            return AbilityWheel.Result.REFUSED;
        }
        int ticks = AngelOfRedemption.ritualTicks(player, SUB_TICKS);
        player.getPersistentData().putString(SUB_WHO, stand.getStringUUID());
        player.getPersistentData().putLong(SUB_UNTIL, sl.getGameTime() + ticks);
        AngelOfRedemptionFx.fateLine(sl, player.getEyePosition(), stand.getEyePosition(), 0.15f, AngelOfRedemptionFx.GRAY_AMBER, 40);
        AngelOfRedemptionFx.sigilOnChest(sl, stand, 60, AngelOfRedemptionFx.tagFor("substitute"));
        substitutionLook(sl, player, stand);
        Spells.tell(player, Component.literal("For " + ticks / 1200 + " minutes " + stand.getName().getString() + " lives as you."));
        return AbilityWheel.Result.DONE;
    }

    /** The one living as this creature now (Substitution), or null. */
    static LivingEntity substituteOf(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return null;
        if (player.getPersistentData().getLongOr(SUB_UNTIL, 0L) <= sl.getGameTime()) return null;
        try {
            Entity stand = sl.getEntity(UUID.fromString(player.getPersistentData().getStringOr(SUB_WHO, "")));
            return stand instanceof LivingEntity living && living.isAlive() ? living : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static LivingEntity substituteFor(LivingEntity target) {
        return substituteOf(target);
    }

    /** Once a second: mobs that lost sight of you hunt your substitute instead. */
    private static void substitutionTick(ServerPlayer player, ServerLevel sl) {
        LivingEntity stand = substituteOf(player);
        if (stand == null) {
            if (player.getPersistentData().contains(SUB_WHO)) {
                player.getPersistentData().remove(SUB_WHO);
                player.getPersistentData().remove(SUB_UNTIL);
                Spells.tell(player, Component.literal("You live as yourself again."));
            }
            return;
        }
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32), m -> m.getTarget() == player))
            if (!mob.hasLineOfSight(player)) mob.setTarget(stand);
    }

    // =========================
    // Exorcism
    // =========================

    static AbilityWheel.Result exorcism(ServerPlayer player, ServerLevel sl) {
        if (Countdown.isRunning(player)) {
            Spells.tell(player, Component.literal("You are already in the middle of a rite."));
            return AbilityWheel.Result.REFUSED;
        }
        float power = AngelOfRedemption.power(player, EXORCISM_SEQUENCE);
        String tag = AngelOfRedemptionFx.tagFor("exorcism");
        Vec3 spot = player.position();
        int rite = AngelOfRedemption.riteSeconds(player, EXORCISM_RITE);
        AngelOfRedemptionFx.floor(sl, AngelOfRedemptionFx.DANCE_RING, spot, EXORCISM_RANGE, AngelOfRedemptionFx.HOLY_GOLD, rite * 20 + 10, 1f, tag);
        Countdown.seconds(rite).colors(0xFFF0C0, 0xC2324B)
                .onSecond(left -> riteLook(sl, player, rite - left))
                .keepWhile(player::isAlive)
                .onFinish(() -> exorcise(player, sl, power))
                .onCancel(() -> {
                    net.lukario.circleofinevitability.particles.fx.ParticleShapes.clearModels(sl, spot, tag);
                    Spells.tell(player, Component.literal("The rite was broken."));
                })
                .start(player);
        return AbilityWheel.Result.DONE;
    }

    static int exorcise(ServerPlayer player, ServerLevel sl, float power) {
        String trueName = player.getOffhandItem().is(Items.NAME_TAG) && player.getOffhandItem().has(DataComponents.CUSTOM_NAME)
                ? player.getOffhandItem().getHoverName().getString() : null;
        int banished = 0;
        for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(EXORCISM_RANGE),
                e -> e != player && e.isAlive() && e.distanceTo(player) <= EXORCISM_RANGE)) {
            if (Spells.isFriend(player, near)) {                           // allies: freed from strings and spirits
                if (near instanceof Mob mob && Marionette.isMarionette(mob) && !Marionette.isMarionetteOf(mob, player)) Marionette.release(mob);
                if (near instanceof ServerPlayer friend && AngelOfRedemptionDance.possessing(friend) != null) AngelOfRedemptionDance.endPossession(friend, sl, true);
                if (Fear.isAfraid(near)) Fear.end(near);
                continue;
            }
            boolean named = trueName != null && !Spells.isBoss(near) && (near.hasCustomName() && near.getCustomName().getString().equals(trueName)
                    || masterNamed(sl, near, trueName));
            if (named || AngelOfRedemptionDance.spiritLike(near) && !Marionette.isMarionetteOf(near, player)) {
                banish(sl, near);
                banished++;
            } else if (near.is(EntityTypeTags.UNDEAD) && !(near instanceof Player)) {
                if (near.getMaxHealth() <= WEAK_UNDEAD * power) {
                    banish(sl, near);
                    banished++;
                } else Spells.strikeTrue(player, near, near.getMaxHealth() * STRONG_UNDEAD_LOSS);
            }
        }
        AngelOfRedemptionFx.floor(sl, AngelOfRedemptionFx.ERUPT_RING, player.position(), EXORCISM_RANGE, AngelOfRedemptionFx.HOLY_GOLD, 24, 0f, null);
        exorcismLook(sl, player);
        Spells.tell(player, Component.literal(banished == 0 ? "Nothing here answers to your rite." : "Exorcised " + banished + "."));
        return banished;
    }

    private static boolean masterNamed(ServerLevel sl, LivingEntity summon, String name) {
        UUID master = Marionette.masterId(summon);
        if (master == null) return false;
        ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(master);
        return owner != null && owner.getName().getString().equals(name);
    }

    private static void banish(ServerLevel sl, LivingEntity entity) {
        banishLook(sl, entity);
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.THORN_SIGIL, entity.position().add(0, entity.getBbHeight() / 2, 0), 0f, AngelOfRedemptionFx.HOLY_GOLD, 0.7f, 16);
        if (Dispel.isConjured(entity)) Dispel.unmake(entity);
        else entity.discard();
    }

    // =========================
    // Ticks, events, helpers
    // =========================

    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (reading(player)) {
            if ((sl.getGameTime() / 20) % 2 == 0) showHalos(player, sl);
            if (Beyonder.hasSequence(player, AngelOfRedemption.CONTRACTEE)) {
                LivingEntity seen = Spells.aimLiving(player, sl, READ_RANGE, false, e -> true);
                if (seen != null)
                    player.sendOverlayMessage(Component.literal(seen.getName().getString() + ": luck " + Math.round(Luck.balance(seen))
                            + ", Misfortune " + Misfortune.level(seen)));
            }
        }
        giftsTick(player, sl);
        substitutionTick(player, sl);
    }

    /** Reading luck: the moment you choose to fight something, its halo darkens (your choice is part of its future now). */
    static void hurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !reading(player)) return;
        if (event.getEntity().level() instanceof ServerLevel sl) haloColored(sl, event.getEntity(), 60, 1f, AngelOfRedemptionFx.THORN_BLACK);
    }

    static int find(Player player, Predicate<ItemStack> which) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (!inventory.getItem(i).isEmpty() && which.test(inventory.getItem(i))) return i;
        return -1;
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(READ_UNTIL);
        player.getPersistentData().remove(DISGUISE);
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class GiftEvents {

        @SubscribeEvent
        public static void onGiftPickedUp(EntityItemPickupEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            ItemStack stack = event.getItem().getItem();
            if (!isGift(stack)) return;
            Entity thrower = event.getItem().getOwner();
            taken(event.getEntity(), stack, thrower == null ? null : thrower.getUUID());
        }

        /** A mob that snatched a Gift (a piglin bartering, a fox, a zombie) holds it in a hand. */
        @SubscribeEvent
        public static void onGiftHeld(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || mob.tickCount % 20 != 0) return;
            if (isGift(mob.getMainHandItem())) taken(mob, mob.getMainHandItem(), null);
            if (isGift(mob.getOffhandItem())) taken(mob, mob.getOffhandItem(), null);
        }
    }
    // =========================
    // Looks and sounds (particles in AngelOfRedemptionFx, sounds in sounds/eternal_aeon/)
    // =========================

    /** Read Luck: clovers and beads spill round the reader. */
    static void readLuckLook(ServerLevel sl, ServerPlayer player) {
        Vec3 chest = AngelOfRedemption.chest(player);
        ParticleShapes.burst(sl, AngelOfRedemptionFx.CLOVER, chest, 10, 0.05, 0.14);
        AngelOfRedemptionFx.beadRing(sl, player, 9, AngelOfRedemptionFx.LUCK_GOLD);
        AngelOfRedemptionFx.sound(sl, player.position(), "read_luck", 1f, 1f);
    }

    /** What the reader alone sees over a creature's head: its fortune as a clover, a crack, a thorn, a petal or a mote. */
    static void fortuneLook(ServerPlayer reader, LivingEntity entity) {
        int color = fortuneColor(entity);
        ParticleFx look = color == AngelOfRedemptionFx.LUCK_GOLD ? AngelOfRedemptionFx.CLOVER
                : color == AngelOfRedemptionFx.MISFORTUNE_RED ? AngelOfRedemptionFx.CRACK
                : color == AngelOfRedemptionFx.THORN_BLACK ? AngelOfRedemptionFx.THORN.gravity(0.02f).color(0xFF2A2230)
                : color == AngelOfRedemptionFx.LOVE_PINK ? AngelOfRedemptionFx.PETAL.color(AngelOfRedemptionFx.LOVE_PINK)
                : AngelOfRedemptionFx.MOTE;
        Vec3 head = entity.position().add(0, entity.getBbHeight() + 0.5, 0);
        for (int i = 0; i < 2; i++)
            ParticleShapes.spawnFor(reader, look, head.add((entity.getRandom().nextDouble() - 0.5) * 0.6, 0, (entity.getRandom().nextDouble() - 0.5) * 0.6),
                    new Vec3(0, 0.02, 0));
    }

    /** The concoction poured into an undead's mouth: a tulip, drops, and its spirit stirring. */
    static void prophecyLook(ServerLevel sl, ServerPlayer player, LivingEntity dead) {
        Vec3 mouth = dead.getEyePosition().add(0, -0.15, 0);
        ParticleShapes.spawn(sl, AngelOfRedemptionFx.TULIP, mouth.add(0, 0.6, 0));
        for (int i = 0; i < 8; i++)
            ParticleShapes.spawn(sl, AngelOfRedemptionFx.DROP.color(AngelOfRedemptionFx.SEPIA), mouth.add(0, 0.5 + i * 0.05, 0), new Vec3(0, -0.04, 0));
        AngelOfRedemptionFx.spiritSwirl(sl, mouth, 5, 1.2, false);
        AngelOfRedemptionFx.sound(sl, dead.position(), "prophecy_spell", 1f, 1f);
    }

    /** The dead answers. */
    static void answerLook(ServerLevel sl, LivingEntity dead) {
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.SPIRIT, dead.getEyePosition(), 3, 0.2, 0.03);
        AngelOfRedemptionFx.sound(sl, dead.position(), "prophecy_answer", 1f, 1f);
    }

    /** Bad luck prayed into the item in the off hand. */
    static void giftLook(ServerLevel sl, ServerPlayer player) {
        Vec3 hand = player.position().add(Spells.flatLook(player).scale(0.5)).add(Spells.rightOf(player).scale(-0.35)).add(0, 1, 0);
        for (int i = 0; i < 12; i++) {
            Vec3 from = hand.add((sl.getRandom().nextDouble() - 0.5) * 2, 0.6 + sl.getRandom().nextDouble(), (sl.getRandom().nextDouble() - 0.5) * 2);
            ParticleShapes.spawn(sl, AngelOfRedemptionFx.ASH, from, hand.subtract(from).scale(0.06));
        }
        AngelOfRedemptionFx.cracks(sl, hand, AngelOfRedemptionFx.MISFORTUNE_RED, 4, 0.25);
        AngelOfRedemptionFx.sound(sl, player.position(), "misfortune_gift", 1f, 1f);
    }

    /** Someone took a gift that was not theirs: its misfortune clings to them. */
    static void takenLook(ServerLevel sl, LivingEntity taker) {
        AngelOfRedemptionFx.cracks(sl, AngelOfRedemption.chest(taker), AngelOfRedemptionFx.MISFORTUNE_RED, 6, 0.4);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.ASH, taker.position().add(0, taker.getBbHeight(), 0), 10, 0.4, 0.02);
        AngelOfRedemptionFx.sound(sl, taker.position(), "misfortune_taken", 0.8f, 1f);
    }

    private static final int HIDE_BROWN = 0xFF8B5A3C;

    /** A hide pulled over (or shed): scraps of hide and a rustle. */
    static void hideLook(ServerLevel sl, LivingEntity entity, boolean on) {
        Vec3 middle = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
        ParticleShapes.burst(sl, AngelOfRedemptionFx.SCRAP.color(HIDE_BROWN).endColor(0x008B5A3C), middle, on ? 14 : 10, 0.04, 0.12);
        if (on) AngelOfRedemptionFx.sigilOnChest(sl, entity, 20, AngelOfRedemptionFx.tagFor("hide"));
        AngelOfRedemptionFx.sound(sl, entity.position(), on ? "animal_hide" : "animal_hide_end", 1f, 1f);
    }

    /** One second of a rite (Exorcism, Animal Hide): the chant and a bell, a little higher each second. */
    static void riteLook(ServerLevel sl, ServerPlayer player, int second) {
        AngelOfRedemptionFx.beadRing(sl, player, 6, AngelOfRedemptionFx.SLATE_LIGHT);
        AngelOfRedemptionFx.sound(sl, player.position(), "rite_chant", 0.8f, 0.94f + second * 0.04f);
    }

    /** Two lives bound into one: the River runs from you into the one who lives as you. */
    static void substitutionLook(ServerLevel sl, ServerPlayer player, LivingEntity stand) {
        AngelOfRedemptionFx.fateStream(sl, AngelOfRedemption.chest(player), AngelOfRedemption.chest(stand), AngelOfRedemptionFx.GRAY_AMBER, 5);
        AngelOfRedemptionFx.beadRing(sl, stand, 8, AngelOfRedemptionFx.GRAY_AMBER);
        AngelOfRedemptionFx.sound(sl, stand.position(), "substitution", 1f, 1f);
    }

    /** The Exorcism's release: holy light out of the ring. */
    static void exorcismLook(ServerLevel sl, ServerPlayer player) {
        AngelOfRedemptionFx.holyColumn(sl, player.position(), 2.5, 6, 40);
        ParticleShapes.ring(sl, AngelOfRedemptionFx.HOLY_MOTE.gravity(0f), player.position().add(0, 0.4, 0), 1, 36, 0.45);
        AngelOfRedemptionFx.ripples(sl, player.position().add(0, 0.2, 0), AngelOfRedemptionFx.HOLY_GOLD, 3);
        AngelOfRedemptionFx.sound(sl, player.position(), "exorcism", 1f, 1f);
    }

    /** A spirit or undead unmade: it rises away in holy light. */
    static void banishLook(ServerLevel sl, LivingEntity entity) {
        Vec3 middle = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
        for (int i = 0; i < 6; i++)
            ParticleShapes.spawn(sl, AngelOfRedemptionFx.SPIRIT, middle.add((sl.getRandom().nextDouble() - 0.5) * 0.6, 0, (sl.getRandom().nextDouble() - 0.5) * 0.6),
                    new Vec3(0, 0.12 + sl.getRandom().nextDouble() * 0.08, 0));
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.HOLY_MOTE, middle, 10, 0.4, 0.05);
        AngelOfRedemptionFx.sound(sl, entity.position(), "banish", 0.8f, 1f);
    }
}
