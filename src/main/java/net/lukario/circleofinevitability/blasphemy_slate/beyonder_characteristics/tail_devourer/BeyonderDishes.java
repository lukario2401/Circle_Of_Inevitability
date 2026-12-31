package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What is left of a characteristic when it has been cooked: one small trait of that Pathway for good, at about half the strength its
 * own Beyonders have it, and one small aftertaste. One line for each of the 35 other Pathways:
 *
 *   course("Sun", good("sun", "Fire hurts you half as much.").hurt(...), louder("sun"));
 *
 * Where a Pathway has a plain passive (SequencePassives) the trait is that one at half strength; the others have one written for them.
 * Every aftertaste is a trait of its own, so that a second dish with the same bill is a second bill.
 */
final class BeyonderDishes {

    // =========================
    // Numbers
    // =========================
    private static final float SHORTER = 0.5f, NIGHT_VISION_LIGHT = 7;
    private static final int LEECH = 2, STEP_ASIDE_EVERY = 400, CARRIED = 100;
    private static final float HEAVY_BLOW = 0.25f, STEP = 4;
    private static final int GARDEN_EVERY = 10;
    private static final double GARDEN = 4;
    private static final int LUCKY_ONE_IN = 10, CLUMSY_ONE_IN = 20, MISSES_ONE_IN = 8;
    /** The Hermit's whispers come about every so many seconds. */
    private static final int WHISPERS_EVERY = 240;
    private static final float HUNGRIER = 0.02f;

    /** The aftertastes: slower, louder, less healing, dearer, clumsier. */
    private static final double SLOWER = -0.03, HANDS_SLOWER = -0.03, LOUDER = 1.25, DEARER = 0.05;
    private static final float LESS_HEALING = 0.05f;
    private static final int ONE_SHOT_IN = 8;

    /** One Pathway's dish. */
    record Course(String pathway, Traits.Trait gift, Traits.Trait aftertaste) {}

    private static final List<Course> ALL = new ArrayList<>();

    private static void course(String pathway, Traits.Trait gift, Traits.Trait aftertaste) {
        ALL.add(new Course(pathway, gift.good(), aftertaste));
    }

    private static Traits.Trait good(String id, String text) {
        return Traits.trait("beyonder_dish_" + id, text);
    }

    private static Traits.Trait bad(String id, String text) {
        return Traits.trait("beyonder_dish_" + id + "_after", text);
    }

    // =========================
    // The aftertastes many of them share
    // =========================

    private static Traits.Trait changes(Traits.Trait trait, Holder<Attribute> attribute, double share) {
        return trait.attribute(attribute, share, Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static Traits.Trait slower(String id) {
        return changes(bad(id, "You are 3% slower."), Attributes.MOVEMENT_SPEED, SLOWER);
    }

    private static Traits.Trait slowHands(String id) {
        return changes(bad(id, "You attack 3% slower."), Attributes.ATTACK_SPEED, HANDS_SLOWER);
    }

    private static Traits.Trait oneHeartFewer(String id) {
        return bad(id, "You have one heart fewer.").attribute(Attributes.MAX_HEALTH, -2, Operation.ADD_VALUE);
    }

    private static Traits.Trait louder(String id, String text) {
        return DishRules.noticed(bad(id, text), LOUDER, mob -> true);
    }

    private static Traits.Trait healsLess(String id) {
        return bad(id, "Healing does 5% less for you.").heals((one, event, strength) -> event.setAmount(event.getAmount() * (1 - LESS_HEALING * strength)));
    }

    private static Traits.Trait dearer(String id, String text) {
        return DishRules.prices(bad(id, text), DEARER);
    }

    private static Traits.Trait hungrier(String id) {
        return bad(id, "You get hungry a little faster.").second((one, strength) -> { if (one instanceof Player player) player.causeFoodExhaustion(HUNGRIER * strength); });
    }

    // =========================
    // Traits other classes ask for
    // =========================

    static final Traits.Trait LIGHT_FINGERS = good("error", "One kill in five drops one thing more."),
            CARRIED_ON = good("ferry_man", "Whatever you kill carries you on: Speed for 5 seconds."),
            FLESH_FOR_FLESH = good("profane_presbyter", "Each kill gives you back a heart.");
    private static final Traits.Trait POISON_PASSES = good("abyss", "Poison lasts half as long on you."),
            CONSTITUTION = good("second_law", "Hunger, nausea and weakness last half as long on you."),
            STEPS_ASIDE = good("planeswalker", "A blow for a quarter of your health puts you 4 blocks away, once every 20 seconds.").damaged((one, event, strength) -> stepAside(one, event.getAmount()));

    /** When each player last stepped aside. */
    private static final Map<UUID, Long> STEPPED = PlayerMap.untilLogout();
    private static final Set<Holder<MobEffect>> SICKNESS = Set.of(MobEffects.HUNGER, MobEffects.NAUSEA, MobEffects.WEAKNESS);

    static {
        // A plain passive of the Pathway, at half strength
        course("Abyss", POISON_PASSES, healsLess("abyss"));
        course("Sun", good("sun", "Fire hurts you half as much.").hurt((one, event, strength) -> { if (event.getSource().is(DamageTypeTags.IS_FIRE)) less(event, 0.5f); }),
                louder("sun", "You glow a little. Mobs notice you from a quarter further."));
        course("Tyrant", good("tyrant", "Your breath lasts twice as long, and you swim faster.").attribute(Attributes.OXYGEN_BONUS, 1, Operation.ADD_VALUE)
                .attribute(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.2, Operation.ADD_VALUE), slower("tyrant"));
        course("Moon", good("moon", "Your wounds close by themselves, half a heart every 4 seconds.").second((one, strength) -> { if (Signatures.every(one, 4)) Signatures.mend(one, strength); }),
                bad("moon", "Your blows do 3% less in daylight.").strikes((one, event, strength) -> { if (Signatures.inTheSun(one)) less(event, 0.03f); }));
        course("Left Hand Of Decay", good("left_hand_of_decay", "Under half your health you mend, half a heart every 2 seconds.")
                .second((one, strength) -> { if (one.getHealth() < one.getMaxHealth() / 2 && Signatures.every(one, 2)) Signatures.mend(one, strength); }), dearer("left_hand_of_decay", "You smell of the grave. Villagers charge you 5% more."));
        course("Twilight Giant", good("twilight_giant", "Everything hurts you 10% less.").hurt((one, event, strength) -> less(event, 0.1f)), slower("twilight_giant"));
        course("Servant Of Concealment", good("servant_of_concealment", "You see in the dark.").second((one, strength) -> seeInTheDark(one)),
                bad("servant_of_concealment", "In daylight everything hurts you 3% more.").hurt((one, event, strength) -> { if (Signatures.inTheSun(one)) less(event, -0.03f); }));
        course("Chained", good("chained", "Your blows do 1.5 more damage.").attribute(Attributes.ATTACK_DAMAGE, 1.5, Operation.ADD_VALUE),
                bad("chained", "Under a full moon everything hurts you 10% more.").hurt((one, event, strength) -> { if (one.level() instanceof ServerLevel sl && Spells.isFullMoonNight(sl)) less(event, -0.1f); }));
        course("Duke Of Entropy", DishRules.prices(good("duke_of_entropy", "Villagers sell to you 15% cheaper."), -0.15), DishRules.experience(bad("duke_of_entropy", "Experience comes 5% slower."), -0.05));
        course("Justiciar", changes(good("justiciar", "You attack 8% faster."), Attributes.ATTACK_SPEED, 0.08), louder("justiciar", "You cannot sneak around the law. Mobs notice you from a quarter further."));
        course("Hermit", good("hermit", "Spirituality comes back 10% faster.").second((one, strength) -> Signatures.inspire(one, 0.1f * strength)),
                bad("hermit", "Something whispers. Every few minutes your head swims for a moment.").second((one, strength) -> whisper(one)));
        course("Paragon", changes(good("paragon", "You dig 10% faster."), Attributes.BLOCK_BREAK_SPEED, 0.1), slowHands("paragon"));
        course("Condenser", good("condenser", "Falls hurt you half as much.").attribute(Attributes.FALL_DAMAGE_MULTIPLIER, -0.5, Operation.ADD_MULTIPLIED_TOTAL),
                changes(bad("condenser", "You are heavier: you jump 5% lower."), Attributes.JUMP_STRENGTH, -0.05));
        course("Sublunary Eye", changes(good("sublunary_eye", "You are 10% faster."), Attributes.MOVEMENT_SPEED, 0.1), oneHeartFewer("sublunary_eye"));
        course("Death", DishRules.noticed(good("death", "The undead notice you from half as far."), 0.5, mob -> mob.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD)), healsLess("death"));
        course("Chaos Mist", good("chaos_mist", "You need no sleep. Phantoms never come for you.").second((one, strength) -> { if (one instanceof ServerPlayer player) player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST)); }),
                dearer("chaos_mist", "Everything has its price: villagers charge you 5% more."));
        course("Eternal Edict", good("eternal_edict", "Fate is a little kinder to you in small things.").attribute(Attributes.LUCK, 0.5, Operation.ADD_VALUE),
                bad("eternal_edict", "What is meant for you finds you: everything hurts you 3% more.").hurt((one, event, strength) -> less(event, -0.03f)));
        course("Second Law", CONSTITUTION, hungrier("second_law"));
        course("Everlasting", good("everlasting", "You have one more heart.").attribute(Attributes.MAX_HEALTH, 2, Operation.ADD_VALUE), louder("everlasting", "You talk to yourself. Mobs notice you from a quarter further."));
        course("Eternal Aeon", good("eternal_aeon", "You walk up a whole block without jumping.").attribute(Attributes.STEP_HEIGHT, 0.4, Operation.ADD_VALUE), slowHands("eternal_aeon"));

        // Written for this dish
        course("Wanderer", good("wanderer", "Space is a little shorter for you: you reach half a block further.").attribute(Attributes.BLOCK_INTERACTION_RANGE, 0.5, Operation.ADD_VALUE)
                .attribute(Attributes.ENTITY_INTERACTION_RANGE, 0.5, Operation.ADD_VALUE), slower("wanderer"));
        course("Error", LIGHT_FINGERS, dearer("error", "Nobody trusts your hands. Villagers charge you 5% more."));
        course("Fool", good("fool", "You do 8% more to whoever is looking somewhere else.").strikes((one, event, strength) -> { if (event.getEntity().getLookAngle().dot(one.position().subtract(event.getEntity().position())) < 0) less(event, -0.08f); }),
                oneHeartFewer("fool"));
        course("Miracle Invoker", good("miracle_invoker", "One shot in eight goes right past you.").attacked((one, event, strength) -> event.getSource().is(DamageTypeTags.IS_PROJECTILE) && one.getRandom().nextInt(MISSES_ONE_IN) == 0),
                oneHeartFewer("miracle_invoker"));
        course("Frenzied Mage", good("frenzied_mage", "Under half your health your blows do 10% more.").strikes((one, event, strength) -> { if (one.getHealth() < one.getMaxHealth() / 2) less(event, -0.1f); }),
                healsLess("frenzied_mage"));
        course("Ferry Man", CARRIED_ON, slower("ferry_man"));
        course("Red Priest", good("red_priest", "You do 10% more to whatever burns.").strikes((one, event, strength) -> { if (event.getEntity().isOnFire()) less(event, -0.1f); }),
                bad("red_priest", "Wet, your blows do 5% less.").strikes((one, event, strength) -> { if (one.isInWaterOrRain()) less(event, 0.05f); }));
        course("Demoness", good("demoness", "You sneak twice as fast.").attribute(Attributes.SNEAKING_SPEED, 0.3, Operation.ADD_VALUE), oneHeartFewer("demoness"));
        course("Profane Presbyter", FLESH_FOR_FLESH, bad("profane_presbyter", "In daylight healing does 10% less for you.")
                .heals((one, event, strength) -> { if (Signatures.inTheSun(one)) event.setAmount(event.getAmount() * 0.9f); }));
        course("Mother", good("mother", "Plants near you grow by themselves now and then.").second((one, strength) -> garden(one)), hungrier("mother"));
        course("Visionary", good("visionary", "You see how much life is left in whatever you strike.").strikes((one, event, strength) -> readLife(one, event.getEntity())), slowHands("visionary"));
        course("White Tower", DishRules.experience(good("white_tower", "10% more experience."), 0.1), slower("white_tower"));
        course("Planeswalker", STEPS_ASIDE, louder("planeswalker", "Doors creak where you walk. Mobs notice you from a quarter further."));
        course("Door", good("door", "One shot in eight goes through you as if a door stood open.").hurt((one, event, strength) -> {
                    if (event.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile && one.getRandom().nextInt(ONE_SHOT_IN) == 0) event.setAmount(0);
                }), slower("door"));
        course("Darkness", good("darkness", "At night your blows do 6% more.").strikes((one, event, strength) -> { if (Nocturnality.isNight(one)) less(event, -0.06f); }),
                bad("darkness", "In daylight everything hurts you 3% more.").hurt((one, event, strength) -> { if (Signatures.inTheSun(one)) less(event, -0.03f); }));
        course("Wheel Of Fortune", good("wheel_of_fortune", "One blow in ten does half again as much.").strikes((one, event, strength) -> { if (one.getRandom().nextInt(LUCKY_ONE_IN) == 0) less(event, -0.5f); }),
                bad("wheel_of_fortune", "One blow in twenty does half.").strikes((one, event, strength) -> { if (one.getRandom().nextInt(CLUMSY_ONE_IN) == 0) less(event, 0.5f); }));
        course("Hanged Man", good("hanged_man", "A twentieth of what your blows do comes back as health.")
                .strikes((one, event, strength) -> Signatures.mend(one, Math.min(event.getAmount(), event.getEntity().getHealth()) * 0.05f * strength)), oneHeartFewer("hanged_man"));
        course("Chaos Primogenitor", good("chaos_primogenitor", "All healing does a tenth more for you.").heals((one, event, strength) -> event.setAmount(event.getAmount() * (1 + 0.1f * strength))),
                hungrier("chaos_primogenitor"));
        course("Patriarch", good("patriarch", "Monsters and animals do 5% less to you.").hurt((one, event, strength) -> {
                    if (event.getSource().getEntity() instanceof net.minecraft.world.entity.Mob) event.setAmount(event.getAmount() * (1 - 0.05f * strength));
                }), hungrier("patriarch"));
        course("Black Emperor", good("black_emperor", "You deal 4% more damage to players and Beyonders.").strikes((one, event, strength) -> {
                    if (event.getEntity() instanceof Player || net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.isBeyonder(event.getEntity())) event.setAmount(event.getAmount() * (1 + 0.04f * strength));
                }), healsLess("black_emperor"));

        EffectDuration.addRule((one, effect) -> effect.is(MobEffects.POISON) && Traits.has(one, POISON_PASSES) || SICKNESS.contains(effect.getEffect()) && Traits.has(one, CONSTITUTION) ? SHORTER : 1);
    }

    private BeyonderDishes() {}

    static List<Course> all() {
        return List.copyOf(ALL);
    }

    /** null for a Pathway nobody has a recipe for (your own). */
    static @Nullable Course of(String pathway) {
        for (Course course : ALL) if (course.pathway.equals(pathway)) return course;
        return null;
    }

    // =========================
    // What they do
    // =========================

    /** This share less of the blow (a minus: more). */
    private static void less(LivingHurtEvent event, float share) {
        Signatures.more(event, -share);
    }

    private static void seeInTheDark(LivingEntity one) {
        if (one.level().getMaxLocalRawBrightness(one.blockPosition()) < NIGHT_VISION_LIGHT) Spells.keepEffect(one, MobEffects.NIGHT_VISION, 0, 600);
    }

    private static void whisper(LivingEntity one) {
        if (one.getRandom().nextInt(WHISPERS_EVERY) == 0) one.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120));
    }

    private static void garden(LivingEntity one) {
        if (Signatures.every(one, GARDEN_EVERY) && one.level() instanceof ServerLevel sl) Spells.growPlants(one, sl, one.position(), GARDEN, 2);
    }

    /** Once the blow has landed: "Husk  12 of 20". */
    private static void readLife(LivingEntity one, LivingEntity struck) {
        if (!(one instanceof ServerPlayer player) || !(one.level() instanceof ServerLevel sl)) return;
        Later.run(sl, 1, () -> {
            if (struck.isAlive()) player.sendOverlayMessage(Component.literal(struck.getDisplayName().getString() + "  " + Mth.ceil(struck.getHealth()) + " of " + Mth.ceil(struck.getMaxHealth())));
        });
    }

    private static void stepAside(LivingEntity one, float damage) {
        if (!(one instanceof ServerPlayer player) || !(one.level() instanceof ServerLevel sl) || damage < one.getMaxHealth() * HEAVY_BLOW) return;
        long now = sl.getGameTime();
        if (now - STEPPED.getOrDefault(player.getUUID(), -(long) STEP_ASIDE_EVERY) < STEP_ASIDE_EVERY) return;
        STEPPED.put(player.getUUID(), now);
        Later.run(sl, 1, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            Vec3 way = Spells.turned(Spells.flatLook(player), 90 + player.getRandom().nextInt(180));
            Vec3 spot = Spells.freeSpotNear(player, sl, player.position(), way, STEP);
            if (spot != null) Teleport.of(player).go(sl, spot);
        });
    }

    /** Somebody has killed something. */
    static void killed(LivingEntity killer) {
        if (Traits.has(killer, CARRIED_ON)) killer.addEffect(new MobEffectInstance(MobEffects.SPEED, CARRIED, 0));
        if (Traits.has(killer, FLESH_FOR_FLESH)) Signatures.mend(killer, LEECH);
    }
}
