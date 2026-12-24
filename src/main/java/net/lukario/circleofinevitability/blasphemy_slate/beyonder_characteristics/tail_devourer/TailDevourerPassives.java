package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.network.CSunLabelPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.ritual.Worship;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Parasite;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Traits;
import net.lukario.circleofinevitability.status.Traits.Trait;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a Tail Devourer is without casting anything (a plain effect is in SequencePassives, what hunger does in TailDevourerHunger).
 *
 *   9 Iron Stomach          raw, rotten and poisonous food is just food
 *   9 One Desire            fear lasts half as long and persuasion sinks in half as deep (none at all while Ravenous: TailDevourerHunger)
 *   8 Strong Teeth          sneak + right-click eats a bone, coal, iron, gold or a diamond, a minute each; two more hearts for good
 *   7 Refined Palate        food fills a quarter more (dishes last longer: Dishes)
 *   6 Knife Skills          a fifth of all armour does not count
 *   5 Sense of Danger       the worst enemy near them glows, and they read what is worst about it
 *   4 Partial Godhood       four more hearts, water is their home
 *   4 Nothing Lives in Me   a parasite, a planted Secret and a disease are food after 3 seconds
 *   3 Prayers               those to the Primordial Hunger, from 256 blocks; they may answer
 *   2 Crumbs                small shots and energy vanish into them
 *   1 Cleanser              whatever is foul on them lasts 2 seconds
 *   1 Nothing Is Left       whoever they kill stays dead and leaves no body
 *   0 Everything Comes to You   chance is rolled twice between them and an enemy (combat/Leaning)
 */
final class TailDevourerPassives implements TailDevourerPart {

    // =========================
    // Numbers
    // =========================

    // 9: One Desire
    static final double DESIRE_HALVES = 0.5;

    // 8: Strong Teeth
    static final int TEETH_HEALTH = 4, TEETH_TICKS = 1200;
    static final float BONE_HEALTH = 2, IRON_ARMOUR = 2, GOLD_HEARTS = 4, DIAMOND_ARMOUR = 4, COAL_BURNS_SECONDS = 4;
    /** The right button repeats while it is held: one bite for so many ticks. */
    private static final int BITES_EVERY = 12;
    private static final String TEETH = "tail_devourer_teeth";
    private static final Identifier HEARTS_ID = Physique.id("tail_devourer_hearts");

    // 7: Refined Palate
    static final float PALATE = 0.25f;

    // 6: Knife Skills: how much of the armour still counts
    static final float ARMOUR_LEFT = 0.8f;

    // 5: Sense of Danger
    static final double DANGER = 32;
    private static final int DANGER_SHOWN = 30;

    // 4: Partial Godhood
    static final int GODHOOD_HEALTH = 8;
    private static final Identifier SWIMS_ID = Physique.id("tail_devourer_swims"), GLIDES_ID = Physique.id("tail_devourer_water");
    private static final double SWIMS_FASTER = 0.8;

    // 4: Nothing Lives in Me
    static final int DIGESTS_GUESTS = 60;
    static final float GUEST_FEEDS = 3;

    // 3: Prayers
    static final double PRAYER_HEARING = 256;
    static final int PRAYER_COST = 1500, PRAYER_LEVELS = 5, PRAYER_GIFT = 12000, PRAYER_PROMPT = 200;
    static final float PRAYER_FEEDS = 6;
    private static final String DEITY = ":the_primordial_hunger", PRAYER = "tail_devourer_prayer";

    // 2: Crumbs
    static final float CRUMB = 15;
    static final double CRUMBS_WITHIN = 4;
    /** Small bites in one stream (a beam) feed once for so many ticks. */
    private static final int CRUMBS_EVERY = 5;

    // 1: Cleanser
    static final int CLEANSED_AFTER = 40;

    // 1: Nothing Is Left: how long nothing can bring one back that was struck dead
    private static final int GONE_TICKS = 5;

    // =========================
    // Strong Teeth: what each does
    // =========================

    private record Hard(Trait trait, String name, int rgb) {}

    private static final Trait BONE = Traits.trait("teeth_bone", "One more heart.").good().attribute(Attributes.MAX_HEALTH, BONE_HEALTH, Operation.ADD_VALUE)
            .given((one, strength) -> one.heal(BONE_HEALTH));
    private static final Trait COAL = Traits.trait("teeth_coal", "Your blows burn.").good()
            .strikes((one, event, strength) -> {
                if (Spells.isMelee(event.getSource(), event.getEntity())) event.getEntity().igniteForSeconds(COAL_BURNS_SECONDS);
            });
    private static final Trait IRON = Traits.trait("teeth_iron", "2 more armour.").good().attribute(Attributes.ARMOR, IRON_ARMOUR, Operation.ADD_VALUE);
    private static final Trait GOLD = Traits.trait("teeth_gold", "2 extra hearts.").good().attribute(Attributes.MAX_ABSORPTION, GOLD_HEARTS, Operation.ADD_VALUE)
            .given((one, strength) -> one.setAbsorptionAmount(one.getAbsorptionAmount() + GOLD_HEARTS))
            .ends((one, strength) -> one.setAbsorptionAmount(Math.min(one.getAbsorptionAmount(), one.getMaxAbsorption())));
    private static final Trait DIAMOND = Traits.trait("teeth_diamond", "4 more armour.").good().attribute(Attributes.ARMOR, DIAMOND_ARMOUR, Operation.ADD_VALUE);

    /** What strong teeth can eat. One line here adds another. */
    private static final Map<Item, Hard> HARD = Map.of(
            Items.BONE, new Hard(BONE, "Bone", 0xE8E2D0),
            Items.COAL, new Hard(COAL, "Coal", 0xE0702A),
            Items.CHARCOAL, new Hard(COAL, "Coal", 0xE0702A),
            Items.IRON_INGOT, new Hard(IRON, "Iron", 0xD8D8D8),
            Items.GOLD_INGOT, new Hard(GOLD, "Gold", 0xF5C542),
            Items.DIAMOND, new Hard(DIAMOND, "Diamond", 0x6FE3E0));

    // =========================
    // State
    // =========================

    /** When each player bit something hard last, was fed by a crumb last, and since when something lives in them or is foul on them. */
    private static final Map<UUID, Long> BIT = PlayerMap.untilLogout(), CRUMBS = PlayerMap.untilLogout();
    private static final Map<UUID, Long> GUESTS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH), FOUL = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Whoever was struck dead by a Sequence 1: until when nothing brings it back. */
    private static final Map<UUID, Long> GONE = new HashMap<>();

    @Override public void setUp() {
        EffectDuration.addRule((one, effect) -> isJustFood(one, effect) ? 0 : 1);
        Fear.addDurationScale(one -> TailDevourer.isTailDevourer(one, TailDevourer.TRAMP) ? DESIRE_HALVES : 1);
        Resonance.addGain((speaker, listener) -> TailDevourer.isTailDevourer(listener, TailDevourer.TRAMP) ? DESIRE_HALVES : 1);
        Implanted.addImmunity((owner, host) -> !(host instanceof Player) && TailDevourer.isTailDevourer(host, TailDevourer.SEA_MONSTER));
        Worship.onPrayer(TailDevourerPassives::prayed);
        Leaning.addRule(one -> TailDevourer.isTailDevourer(one, TailDevourer.TAIL_DEVOURER));
        OneWay.addRule(new OneWay.Rule() {
            @Override public boolean holds(LivingEntity one) {
                return !GONE.isEmpty() && GONE.containsKey(one.getUUID());
            }
        });
    }

    // =========================
    // Every tick and every second
    // =========================

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        EntitySight.tick(player);
        if (TailDevourer.isTailDevourer(player, TailDevourer.SEA_MONSTER) && player.isInWater()) player.setAirSupply(player.getMaxAirSupply());
        if (TailDevourer.isTailDevourer(player, TailDevourer.ANGEL)) eatCrumbs(player, sl);
    }

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        if (!player.isAlive() || player.isSpectator()) return;
        if (TailDevourer.isTailDevourer(player, TailDevourer.DEPRIVER)) senseDanger(player, sl);
        if (TailDevourer.isTailDevourer(player, TailDevourer.SEA_MONSTER)) digestGuests(player, sl);
        if (TailDevourer.isTailDevourer(player, TailDevourer.JUICES)) cleanse(player);
    }

    /** The body, for every player: it must also change back when somebody leaves the Pathway. */
    @Override public void serverTick(long time) {
        if (!GONE.isEmpty()) GONE.values().removeIf(until -> time > until);
        if (time % 20 != 0 || ServerLifecycleHooks.getCurrentServer() == null) return;
        for (ServerPlayer player : ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers()) keepBody(player);
    }

    static void keepBody(ServerPlayer player) {
        boolean mine = TailDevourer.PATHWAY.equals(SoulCore.getPathway(player));
        int health = mine ? healthOf(TailDevourer.sequenceOf(player)) : 0;
        boolean god = mine && TailDevourer.isTailDevourer(player, TailDevourer.SEA_MONSTER);
        Physique.keep(player, Attributes.MAX_HEALTH, HEARTS_ID, health, Operation.ADD_VALUE, health > 0);
        Physique.keep(player, ForgeMod.SWIM_SPEED.getHolder().orElseThrow(), SWIMS_ID, SWIMS_FASTER, Operation.ADD_MULTIPLIED_BASE, god);
        Physique.keep(player, Attributes.WATER_MOVEMENT_EFFICIENCY, GLIDES_ID, 1, Operation.ADD_VALUE, god);
    }

    /** Two hearts from Sequence 8, four more from 4. */
    static int healthOf(int sequence) {
        return (sequence <= TailDevourer.GLUTTON ? TEETH_HEALTH : 0) + (sequence <= TailDevourer.SEA_MONSTER ? GODHOOD_HEALTH : 0);
    }

    // =========================
    // 9: Iron Stomach
    // =========================

    /** This harmful effect comes from the bite they are just swallowing. A potion is no food. */
    private static boolean isJustFood(LivingEntity one, MobEffectInstance effect) {
        return !effect.getEffect().value().isBeneficial() && one.isUsingItem() && one.getUseItemRemainingTicks() <= 0
                && one.getUseItem().has(DataComponents.FOOD) && TailDevourer.isTailDevourer(one, TailDevourer.TRAMP);
    }

    // =========================
    // 8: Strong Teeth, 7: Refined Palate, 6: Knife Skills
    // =========================

    /** Bites one of these off the stack. False: nobody can eat that, or they are still chewing. */
    static boolean biteHard(ServerPlayer player, ServerLevel sl, ItemStack stack) {
        Hard hard = HARD.get(stack.getItem());
        if (hard == null || !TailDevourer.isTailDevourer(player, TailDevourer.GLUTTON)) return false;
        long now = sl.getGameTime();
        if (now - BIT.getOrDefault(player.getUUID(), -100L) < BITES_EVERY) return false;
        BIT.put(player.getUUID(), now);
        if (!player.hasInfiniteMaterials()) stack.shrink(1);
        Traits.give(player, hard.trait, TEETH, TEETH_TICKS, 1);
        HudTimer.show(player, TEETH + "_" + hard.name, hard.name, TEETH_TICKS, hard.rgb);
        TailDevourerFx.dishEaten(player, sl, hard.rgb, false);
        Spells.tell(player, Component.literal(hard.name + ": " + hard.trait.text));
        return true;
    }

    /** What these points of food are worth on top to a fine tongue. */
    static void savour(LivingEntity one, ItemStack eaten) {
        FoodProperties food = eaten.get(DataComponents.FOOD);
        if (food == null || !(one instanceof Player) || !TailDevourer.isTailDevourer(one, TailDevourer.GOURMET) || !TailDevourerHunger.plainFoodFills(one)) return;
        TailDevourerHunger.feed(one, food.nutrition() * PALATE);
    }

    @Override public void hurt(LivingHurtEvent event) {
        LivingEntity struck = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity by) || by == struck || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR) || Spells.strikeOn(struck).truly()) return;
        if (struck.getArmorValue() > 0 && TailDevourer.isTailDevourer(by, TailDevourer.CHEF)) event.setAmount(pastTheArmour(struck, event.getAmount()));
    }

    /** The damage that comes to as much as if the armour counted for a fifth less. */
    static float pastTheArmour(LivingEntity target, float damage) {
        float armour = target.getArmorValue(), toughness = target.getAttribute(Attributes.ARMOR_TOUGHNESS) == null ? 0 : (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float all = CombatRules.getDamageAfterAbsorb(target, damage, target.damageSources().generic(), armour, toughness);
        float less = CombatRules.getDamageAfterAbsorb(target, damage, target.damageSources().generic(), armour * ARMOUR_LEFT, toughness);
        return all <= 0 ? damage : damage * less / all;
    }

    // =========================
    // 5: Sense of Danger
    // =========================

    private static void senseDanger(ServerPlayer player, ServerLevel sl) {
        LivingEntity worst = mostThreatening(player, sl);
        if (worst == null) return;
        EntitySight.show(player, worst, DANGER_SHOWN);
        String what = dangerOf(worst);
        if (!what.isEmpty()) PacketHandler.sendToPlayer(new CSunLabelPacket(worst.getId(), what, DANGER_SHOWN), player);
    }

    /** The enemy within 32 blocks that could do the most to them, walls or not: the strongest Beyonder first, then whoever is after them, then the biggest. */
    static @Nullable LivingEntity mostThreatening(ServerPlayer player, ServerLevel sl) {
        LivingEntity worst = null;
        double most = 0;
        for (LivingEntity one : Spells.foesAround(player, sl, player.position(), DANGER)) {
            if (!Spells.isEnemy(player, one)) continue;
            double threat = threat(one, player);
            if (threat <= most) continue;
            most = threat;
            worst = one;
        }
        return worst;
    }

    /** A Beyonder's Sequence counts most, then whether it is after them, then how hard it bites and how much it lives through. */
    private static double threat(LivingEntity one, ServerPlayer player) {
        double threat = Beyonders.isBeyonder(one) ? (10 - Beyonders.sequenceOf(one)) * 100 : 1;
        if (one instanceof Mob mob && mob.getTarget() == player) threat += 60;
        if (one.getAttribute(Attributes.ATTACK_DAMAGE) != null) threat += one.getAttributeValue(Attributes.ATTACK_DAMAGE);
        return threat + one.getMaxHealth() / 20;
    }

    /** The name of what Deprive would take from it first, "" for a plain creature. */
    static String dangerOf(LivingEntity one) {
        AbilityCatalog.Power worst = TailDevourerDepriver.mostDangerous(one);
        return worst == null ? "" : AbilityCatalog.shortName(worst);
    }

    // =========================
    // 4: Nothing Lives in Me
    // =========================

    private static void digestGuests(ServerPlayer player, ServerLevel sl) {
        int guests = guests(player);
        if (guests == 0) {
            GUESTS.remove(player.getUUID());
            return;
        }
        long now = sl.getGameTime();
        if (now - GUESTS.computeIfAbsent(player.getUUID(), id -> now) < DIGESTS_GUESTS - 20) return;       // looked at once a second
        GUESTS.remove(player.getUUID());
        digestGuests(player);
        TailDevourerHunger.feed(player, guests * GUEST_FEEDS);
        TailDevourerFxHigher.digested(player, sl, TailDevourerFx.WINE);
        Spells.tell(player, Component.literal("Something lived in you. You have digested it."));
    }

    private static int guests(LivingEntity one) {
        return (Parasite.isHost(one) ? 1 : 0) + Implanted.in(one).size() + Cases.of(one).size();
    }

    static void digestGuests(LivingEntity one) {
        ServerPlayer parasite = Parasite.parasiteIn(one);
        if (parasite != null) {
            Spells.tell(parasite, Component.literal("Something in there is digesting you. Out."));
            Parasite.leave(parasite, Parasite.End.OUT_OF_POWER);
        }
        List.copyOf(Implanted.in(one)).forEach(Implanted::remove);
        Cases.cure(one);
    }

    // =========================
    // 3: Prayers
    // =========================

    /** Someone prayed at a Ritual Table: every Hydra near hears it, if it was meant for the Hunger. */
    private static void prayed(ServerPlayer worshipper, String deity) {
        if (!deity.endsWith(DEITY) || !(worshipper.level() instanceof ServerLevel sl)) return;
        boolean[] answered = {false};
        for (ServerPlayer hydra : List.copyOf(sl.players())) {
            if (hydra == worshipper || !TailDevourer.isTailDevourer(hydra, TailDevourer.HYDRA)
                    || hydra.distanceToSqr(worshipper) > PRAYER_HEARING * PRAYER_HEARING) continue;
            SidePrompt.ask(hydra, "A prayer to the Primordial Hunger", List.of(worshipper.getDisplayName().getString() + " prays, "
                            + Math.round(hydra.distanceTo(worshipper)) + " blocks from you.",
                    "Answer? You give " + PRAYER_COST + " spirituality: they are fed, what is foul on them is eaten, and they taste of some creature for 10 minutes."
                            + " You get " + PRAYER_LEVELS + " levels of theirs and " + (int) PRAYER_FEEDS + " food."), null, PRAYER_PROMPT, answer -> {
                if (!answer.yes()) return;
                if (answered[0]) TailDevourer.refuse(hydra, "Someone else has answered it.");
                else answered[0] = answerPrayer(hydra, worshipper);
            });
        }
    }

    static boolean answerPrayer(ServerPlayer hydra, ServerPlayer worshipper) {
        if (!worshipper.isAlive() || worshipper.isRemoved() || !(worshipper.level() instanceof ServerLevel sl)) {
            TailDevourer.refuse(hydra, "The prayer has ended.");
            return false;
        }
        if (!Spells.paySpirituality(hydra, PRAYER_COST)) return false;
        int levels = Math.min(PRAYER_LEVELS, worshipper.experienceLevel);
        worshipper.giveExperienceLevels(-levels);
        hydra.giveExperienceLevels(levels);
        TailDevourerHunger.feed(hydra, PRAYER_FEEDS);
        Spells.cleanse(worshipper);
        Cleansing.cleanseStatuses(worshipper);
        worshipper.getFoodData().eat(20, 0.5f);
        if (!TailDevourerHunger.plainFoodFills(worshipper)) TailDevourerHunger.fill(worshipper);
        Tastes.Taste gift = giftFor(worshipper);
        Traits.give(worshipper, gift.gift(), PRAYER, PRAYER_GIFT, 1);
        HudTimer.show(worshipper, PRAYER, gift.name(), PRAYER_GIFT, gift.rgb());
        TailDevourerFx.taste(worshipper, sl, gift.rgb());
        Spells.tell(worshipper, Component.literal("Something has eaten what was wrong with you. You taste of " + gift.name() + ": " + gift.gift().text));
        return true;
    }

    /** Any creature's good part that lasts. */
    private static Tastes.Taste giftFor(ServerPlayer worshipper) {
        List<Tastes.Taste> lasting = Tastes.all().stream().filter(taste -> taste.gift() != TasteTraits.MEAL && !Traits.has(worshipper, taste.gift())).toList();
        return lasting.isEmpty() ? Tastes.byId("zombie") : lasting.get(worshipper.getRandom().nextInt(lasting.size()));
    }

    // =========================
    // 2: Crumbs
    // =========================

    /** Small shots in the air near them never get there. */
    static void eatCrumbs(LivingEntity one, ServerLevel sl) {
        for (Projectile shot : Spells.hostileShotsAround(one, sl, one.getBoundingBox().getCenter(), CRUMBS_WITHIN)) {
            Maw.Taken taken = Maw.recognise(shot);
            if (taken == null || taken.power() >= CRUMB) continue;
            crumb(one, sl, taken);
            Maw.takeOut(shot);
        }
    }

    private static void crumb(LivingEntity one, ServerLevel sl, Maw.Taken taken) {
        TailDevourerFxHigher.swallowed(one, sl, taken.from(), Maw.rgbOf(taken.element(), TailDevourerFx.WINE));
        long now = sl.getGameTime();
        if (now - CRUMBS.getOrDefault(one.getUUID(), -100L) < CRUMBS_EVERY) return;
        CRUMBS.put(one.getUUID(), now);
        TailDevourerHunger.feed(one, 1);
    }

    @Override public boolean attacked(LivingAttackEvent event) {
        LivingEntity one = event.getEntity();
        if (event.getAmount() >= CRUMB || !(one.level() instanceof ServerLevel sl) || !TailDevourer.isTailDevourer(one, TailDevourer.ANGEL)) return false;
        Maw.Taken taken = Maw.recognise(one, event.getSource(), event.getAmount());
        if (taken == null || taken.by() == null || taken.by() == one) return false;       // a campfire is no enemy's shot
        crumb(one, sl, taken);
        if (taken.shot() != null) Maw.takeOut(taken.shot());
        return true;
    }

    // =========================
    // 1: Cleanser
    // =========================

    /** Curses, Corruption, Rot and everything else that is foul: two seconds, then it is only food. */
    private static void cleanse(ServerPlayer player) {
        if (!Foulness.isFoul(player) && SoulCore.getCorruption(player) <= 0) {
            FOUL.remove(player.getUUID());
            return;
        }
        long now = player.level().getGameTime();
        if (now - FOUL.computeIfAbsent(player.getUUID(), id -> now) < CLEANSED_AFTER - 20 || OneWay.stops(player, player)) return;      // looked at once a second
        FOUL.remove(player.getUUID());
        cleanser(player);
    }

    static void cleanser(LivingEntity one) {
        Foulness.drawnFrom(one);
        if (SoulCore.getCorruption(one) > 0) SoulCore.setCorruption(one, 0);
    }

    // =========================
    // 1: Nothing Is Left
    // =========================

    /** The blow that kills: from now on no ward, stand-in or totem brings it back. One that is above them is not theirs to end. */
    @Override public void damaged(LivingDamageEvent event) {
        LivingEntity struck = event.getEntity();
        if (event.getAmount() < struck.getHealth() || !(event.getSource().getEntity() instanceof LivingEntity by) || by == struck) return;
        if (endsForGood(by, struck)) GONE.put(struck.getUUID(), struck.level().getServer().overworld().getGameTime() + GONE_TICKS);
    }

    private static boolean endsForGood(LivingEntity by, LivingEntity struck) {
        return TailDevourer.isTailDevourer(by, TailDevourer.JUICES) && !SequenceGap.stronger(struck, by);
    }

    @Override public void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity by) || by == dead || !(dead.level() instanceof ServerLevel sl) || !endsForGood(by, dead)) return;
        noBody(dead, sl);
        Later.run(sl, 1, () -> noBody(dead, sl));                       // its death may only be written down after this
    }

    private static void noBody(LivingEntity dead, ServerLevel sl) {
        for (Fallen.Body body : Fallen.near(sl, dead.position(), 4, 40)) if (body.id().equals(dead.getUUID())) Fallen.take(body);
    }

    // =========================
    // Moments
    // =========================

    @Override public void clearState(Player player) {
        for (Map<UUID, Long> known : List.of(BIT, CRUMBS, GUESTS, FOUL)) known.remove(player.getUUID());
        EntitySight.clear(player);
        Traits.takeAll(player, TEETH);
        for (Hard hard : HARD.values()) HudTimer.hide(player, TEETH + "_" + hard.name);
    }

    @Override public void stops() {
        for (Map<UUID, Long> known : List.of(BIT, CRUMBS, GUESTS, FOUL, GONE)) known.clear();
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class PassiveEvents {
        private PassiveEvents() {}

        @SubscribeEvent
        public static void onTailDevourerSavours(LivingEntityUseItemEvent.Finish event) {
            if (!event.getEntity().level().isClientSide()) savour(event.getEntity(), event.getItem());
        }

        @SubscribeEvent
        public static boolean onTailDevourerBitesHard(PlayerInteractEvent.RightClickItem event) {
            if (!event.getEntity().isShiftKeyDown() || !(event.getEntity() instanceof ServerPlayer player) || !biteHard(player, player.level(), event.getItemStack())) return false;
            event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
            return true;
        }
    }
}
