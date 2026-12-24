package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Keys 1 to 4 of the Tail Devourer Pathway as a Beyonder mob casts them (MobKit), and what all of Sequence 9 to 5 have in common:
 * they are hungry. MobAbilities calls register() once; keys 5 to 7 are in TailDevourerHigherMobs.
 *
 * What they teach: keep your distance and throw it a steak (9 and 8); kill the cook first (7 and 6). Any food on the ground is worth
 * more to it than you are: it goes there, and spends 2 seconds eating.
 */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class TailDevourerMobs {

    private static final String P = TailDevourer.PATHWAY;

    // The cook's drink and dish, which need no kitchen
    static final int COCKTAIL_FLIGHT = 16;
    static final double COCKTAIL_RADIUS = 5;
    static final int COCKTAIL_TICKS = 100, COCKTAIL_GOOD_TICKS = 200;
    static final float COCKTAIL_HEAL = 4;
    static final double SERVE_REACH = 24;
    static final float SERVE_HEAL = 10;
    static final int SERVE_TICKS = 300;

    // Hunger
    /** The strongest that still falls for it. */
    static final int LURED_TO = TailDevourer.DEPRIVER;
    static final double SMELLS = 14, AT_IT = 1.8;
    static final int EATS = 40;
    private static final int LOOKS_EVERY = 5, GIVES_UP = 160, SULKS = 200;
    private static final double HURRY = 1.25;
    private static final String MEAL = "tail_devourer_meal";
    private static final Set<RootRestriction> DISTRACTED = EnumSet.of(RootRestriction.ATTACK, RootRestriction.ABILITIES);

    /** What it is after. 'done' is when it has eaten it, 0 while it is on its way. */
    private record Meal(ItemEntity food, long since, long done) {}

    private static final Map<UUID, Meal> MEALS = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);
    /** Food it could not reach: it looks for no other until then. */
    private static final Map<UUID, Long> SULKING = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);

    private TailDevourerMobs() {}

    /** Once, from MobAbilities. */
    public static void register() {
        tramp();
        glutton();
        gourmet();
        chef();
    }

    // =========================
    // 1: Tramp
    // =========================

    private static void tramp() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Dirty Blow", 9, 70, 5).entry("dirty_blow").weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    TailDevourerTramp.dirtyBlow(mob, target, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Hungry Look", 9, 360, TailDevourerTramp.LOOK_RANGE).entry("hungry_look").sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return TailDevourerTramp.hungryLook(mob, target, sl);
                }));
    }

    // =========================
    // 2: Glutton
    // =========================

    private static void glutton() {
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Bite", 8, 90, 4.5).entry("bite").weight(16).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    TailDevourerGlutton.closeIn(mob, target, TailDevourerGlutton.BITE_LEAP);
                    TailDevourerGlutton.bite(mob, target, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Crunch", 8, 500, 4.5).entry("crunch").weight(6).sight()
                .when((mob, target, sl) -> !target.getMainHandItem().isEmpty())
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return TailDevourerGlutton.crunch(mob, target, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Belch", 8, 300, 5).entry("belch").weight(8).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    TailDevourerGlutton.ate(mob, Items.ROTTEN_FLESH);              // it is never empty
                    return TailDevourerGlutton.belchOut(mob, sl) > 0;
                }));
    }

    // =========================
    // 3: Gourmet
    // =========================

    private static void gourmet() {
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Season", 7, 360, TailDevourerGourmet.SEASON_RANGE).entry("season").weight(14).sight()
                .when((mob, target, sl) -> !TailDevourerGourmet.isSeasoned(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Spells.tell(target, Component.literal("It throws " + TailDevourerGourmet.season(mob, target, sl) + " at you. You are being seasoned for its pack."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Pairing", 7, 400, TailDevourerGourmet.PAIRING_RANGE).entry("pairing").weight(12).sight()
                .when((mob, target, sl) -> Pairings.harms(target) >= 2)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return Pairings.pair(mob, target, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Send It Back", 7, 500, TailDevourerGourmet.BACK_RANGE).entry("send_it_back").weight(12).sight()
                .when((mob, target, sl) -> mob.isOnFire() || !Spells.harmfulEffects(mob).isEmpty())
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return TailDevourerGourmet.sendBack(mob, target, sl) > 0;
                }));
    }

    // =========================
    // 4: Chef
    // =========================

    private static void chef() {
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Cocktail", 6, 260, 20).entry("cocktail").weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    throwCocktail(mob, target.position(), sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.SNEAK, "Serve", 6, 320, 32).entry("serve").weight(16)
                .when((mob, target, sl) -> hungryFriend(mob, sl) != null)
                .cast((mob, target, sl) -> {
                    LivingEntity friend = hungryFriend(mob, sl);
                    if (friend == null) return false;
                    MobSpells.face(mob, friend);
                    serve(mob, friend, sl);
                    Spells.tell(target, Component.literal("The cook feeds its friends. Kill the cook first."));
                    return true;
                }));
    }

    /** It breaks where its target stood when it was thrown: what is foul in it for you, what is good for its friends. */
    static void throwCocktail(Mob mob, Vec3 to, ServerLevel sl) {
        TailDevourerFx.cocktailFlies(mob, sl, to, COCKTAIL_FLIGHT, TailDevourerFx.COPPER);
        Later.run(sl, COCKTAIL_FLIGHT, () -> {
            if (!MobSpells.casterStillHere(mob, sl)) return;
            TailDevourerFx.cocktailBreaks(sl, to, COCKTAIL_RADIUS, TailDevourerFx.COPPER);
            for (LivingEntity one : MobSpells.enemiesAround(mob, sl, to, COCKTAIL_RADIUS)) {
                MobSpells.strike(mob, one, MobKit.damage(TailDevourer.CHEF) * TailDevourer.growth(mob, TailDevourer.CHEF));
                MobKit.effect(one, MobEffects.SLOWNESS, COCKTAIL_TICKS, 1);
                MobKit.effect(one, MobEffects.WEAKNESS, COCKTAIL_TICKS, 0);
            }
            for (LivingEntity one : MobKit.friends(mob, sl, to, COCKTAIL_RADIUS)) {
                if (one.position().distanceTo(to) > COCKTAIL_RADIUS) continue;        // friends() always counts the cook in
                Healing.apply(mob, one, COCKTAIL_HEAL);
                MobKit.effect(one, MobEffects.SPEED, COCKTAIL_GOOD_TICKS, 0);
            }
        });
    }

    /** A hurt one of its own near it. */
    private static @Nullable LivingEntity hungryFriend(Mob mob, ServerLevel sl) {
        LivingEntity friend = MobSpells.hurtFriend(mob, sl, SERVE_REACH, 0.8f);
        return friend == mob ? null : friend;
    }

    static void serve(Mob mob, LivingEntity friend, ServerLevel sl) {
        TailDevourerFx.serve(mob, friend, sl, TailDevourerFx.COPPER);
        TailDevourerFx.dishEaten(friend, sl, TailDevourerFx.COPPER, false);
        Healing.apply(mob, friend, SERVE_HEAL);
        MobKit.effect(friend, MobEffects.STRENGTH, SERVE_TICKS, 0);
        MobKit.effect(friend, MobEffects.RESISTANCE, SERVE_TICKS, 0);
    }

    // =========================
    // They are hungry
    // =========================

    @SubscribeEvent
    public static void onTailDevourerMobTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity().tickCount % LOOKS_EVERY != 0 || !(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
        if (isHungry(mob)) smells(mob, sl);
    }

    /** One of this Pathway, Sequence 9 to 5, and nobody's puppet. */
    static boolean isHungry(Mob mob) {
        return P.equals(Beyonders.pathwayOf(mob)) && Beyonders.sequenceOf(mob) >= LURED_TO && mob.isAlive() && !Marionette.isMarionette(mob);
    }

    /** One look at what lies around: it goes for food, eats it, or goes on with what it did. */
    static void smells(Mob mob, ServerLevel sl) {
        long now = sl.getGameTime();
        Meal meal = MEALS.get(mob.getUUID());
        if (meal != null && meal.done > 0) {
            if (now >= meal.done) hasEaten(mob, meal);
            return;
        }
        if (meal == null) {
            if (now < SULKING.getOrDefault(mob.getUUID(), 0L)) return;
            ItemEntity food = foodNear(mob, sl);
            if (food == null) return;
            meal = new Meal(food, now, 0);
            MEALS.put(mob.getUUID(), meal);
        }
        if (!meal.food.isAlive() || meal.food.level() != sl) {
            MEALS.remove(mob.getUUID());
            return;
        }
        if (now - meal.since > GIVES_UP) {
            MEALS.remove(mob.getUUID());
            SULKING.put(mob.getUUID(), now + SULKS);
            return;
        }
        mob.setTarget(null);
        if (mob.distanceTo(meal.food) <= AT_IT + mob.getBbWidth() / 2) {
            mob.getNavigation().stop();
            Root.applyOwned(mob, MEAL, EATS, RootRestriction.EVERYTHING);
            TailDevourerFx.binge(mob, sl, EATS);
            meal.food.setPickUpDelay(EATS + LOOKS_EVERY);                    // nobody snatches it from its mouth
            MEALS.put(mob.getUUID(), new Meal(meal.food, meal.since, now + EATS));
            return;
        }
        Root.applyOwned(mob, MEAL, LOOKS_EVERY * 2, DISTRACTED);
        mob.getNavigation().moveTo(meal.food, HURRY);
    }

    private static @Nullable ItemEntity foodNear(Mob mob, ServerLevel sl) {
        List<ItemEntity> food = sl.getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(SMELLS),
                item -> item.isAlive() && item.getItem().has(DataComponents.FOOD) && Spells.clearLine(mob, sl, mob.getEyePosition(), item.position().add(0, 0.25, 0)));
        return Spells.nearest(food, mob.position());
    }

    /** The whole heap is gone, and it feels better for it. */
    private static void hasEaten(Mob mob, Meal meal) {
        MEALS.remove(mob.getUUID());
        Root.removeOwned(mob, MEAL);
        if (!meal.food.isAlive()) return;
        TailDevourerGlutton.ate(mob, meal.food.getItem().getItem());
        var food = meal.food.getItem().get(DataComponents.FOOD);
        if (food != null) Healing.apply(mob, food.nutrition());
        meal.food.discard();
    }

    /** Whether it is on its way to food, or eating it. */
    static boolean isLured(LivingEntity mob) {
        return MEALS.containsKey(mob.getUUID());
    }
}
