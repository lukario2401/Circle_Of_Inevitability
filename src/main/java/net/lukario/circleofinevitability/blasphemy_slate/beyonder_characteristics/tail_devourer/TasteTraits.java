package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Dodge;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerSet;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.status.AttackTempo;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.Traits;
import net.lukario.circleofinevitability.status.Traits.Trait;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;

/**
 * What the creatures of Tastes do to whoever has eaten of them: for each a good part and an aftertaste, as status/Traits. They work on
 * anyone, players and mobs, whatever their Pathway: a dish is for friends too and a cocktail for enemies. Every number is what a
 * strength of 1 does (a bite, a plain dish); blazing food is 1.5, a cocktail's aftertaste 3.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability", bus = Mod.EventBusSubscriber.Bus.FORGE)
final class TasteTraits {

    // =========================
    // Numbers
    // =========================

    static final double CLIMB_SPEED = 0.2;
    static final float SUN_SLOWS = 0.10f;
    static final float SHOTS_MORE = 0.30f, HEALTH_LESS = 4;
    static final float STEADY_HEALTH = 4, SUN_BURNS_SECONDS = 2;
    static final float BURST_AT = 0.25f, BURST_DAMAGE = 10, FIRE_MORE = 0.5f;
    static final double BURST_RADIUS = 3;
    static final double BOUNCES_FROM = 1.5, BOUNCE_MOST = 1.2;
    static final float BLINK_CHANCE = 0.2f, WATER_HURTS = 1;
    static final double BLINK_BLOCKS = 4;
    static final float SETS_ALIGHT_SECONDS = 4;
    static final float HARMFUL_SHORTER = 0.5f, HELPFUL_SHORTER = 0.25f;
    static final float SPINES = 3, DRY_SLOWER = 0.10f;
    static final int LIFT_TICKS = 40;
    static final double SINKS = 6;
    static final double GLIDE_SPEED = 0.65, GLIDE_SINK = 0.08, GLIDE_DIVE = 0.6;
    static final double AIR_JUMP = 0.5;
    static final float BLOWS_LESS = 0.10f;
    static final int WITHER_TICKS = 80;
    static final double SENSES = 32, HEARD_WITHIN = 32;
    /** How many of the moving things and of the listeners are looked after at once. */
    private static final int SENSED_MOST = 20, LISTENERS_MOST = 12;
    static final float MEAL_HEALS = 8;
    /** Exhaustion a second for a plain player with a hollow belly: at a run, and otherwise. A Tail Devourer has its own (TailDevourerHunger). */
    private static final float HOLLOW_RUNNING = 0.55f, HOLLOW_IDLE = 0.05f;

    private static final int SENSED_COLOUR = 0xFF2FB7B0;
    private static final Identifier NOTICED = Physique.id("taste_noticed"), SINKING = Physique.id("taste_sinks");
    private static final String DRY = "taste_dry_handed";

    /** Players who glide now, who have used their jump in the air, and who held the jump key a tick ago. */
    private static final Set<UUID> GLIDING = PlayerSet.untilLogout(), JUMPED = PlayerSet.untilLogout(), HOLDS_JUMP = PlayerSet.untilLogout();
    private static final Map<UUID, Integer> IN_AIR = PlayerMap.untilLogout();
    /** Whose burst is going off right now: a burst never sets off another of its own. */
    private static final Set<UUID> BURSTING = new HashSet<>();

    // =========================
    // The good parts
    // =========================

    static final Trait CLIMBS = Traits.trait("taste_climbs", "You climb any wall.").good().tick(TasteTraits::climb);

    static final Trait SHARPSHOOTER = Traits.trait("taste_sharpshooter", "Your shots do 30% more.").good()
            .strikes((one, event, strength) -> {
                if (event.getSource().is(DamageTypeTags.IS_PROJECTILE)) event.setAmount(event.getAmount() * (1 + SHOTS_MORE * strength));
            });

    static final Trait STEADY = Traits.trait("taste_steady", "Nothing knocks you back, and you have 2 more hearts.").good()
            .attribute(Attributes.KNOCKBACK_RESISTANCE, 1, Operation.ADD_VALUE)
            .attribute(Attributes.MAX_HEALTH, STEADY_HEALTH, Operation.ADD_VALUE)
            .knocked((one, event, strength) -> event.setStrength(0));

    static final Trait VOLATILE = Traits.trait("taste_volatile", "A heavy blow bursts out of you: 10 damage within 3 blocks.").good().damaged(TasteTraits::burst);

    static final Trait BOUNCY = Traits.trait("taste_bouncy", "Falls do not hurt, you bounce.").good().lands(TasteTraits::bounce);

    static final Trait BLINKS = Traits.trait("taste_blinks", "One blow in five misses, because you are 4 blocks away.").good().attacked(TasteTraits::blinks);

    static final Trait FIREPROOF = Traits.trait("taste_fireproof", "Fire and lava do not burn you, and your blows set enemies alight.").good()
            .attacked((one, event, strength) -> event.getSource().is(DamageTypeTags.IS_FIRE))
            .second((one, strength) -> one.clearFire())
            .strikes((one, event, strength) -> {
                if (Spells.isMelee(event.getSource(), event.getEntity())) event.getEntity().igniteForSeconds(SETS_ALIGHT_SECONDS * strength);
            });

    static final Trait STRONG_STOMACH = Traits.trait("taste_strong_stomach", "Harmful effects on you last half as long.").good();

    static final Trait SPINY = Traits.trait("taste_spiny", "You breathe water, and whoever strikes you takes 3 damage.").good()
            .tick((one, strength) -> {
                if (one.isInWater()) one.setAirSupply(one.getMaxAirSupply());
            })
            .hurt(TasteTraits::pricks);

    static final Trait LIFTS = Traits.trait("taste_lifts", "Your blows lift an enemy for 2 seconds.").good()
            .strikes((one, event, strength) -> {
                LivingEntity struck = event.getEntity();
                if (Spells.isMelee(event.getSource(), struck) && !Spells.isBoss(struck))
                    struck.addEffect(new MobEffectInstance(MobEffects.LEVITATION, Math.round(LIFT_TICKS * strength), 0), one);
            });

    static final Trait GLIDES = Traits.trait("taste_glides", "Hold the jump key while you fall, and you glide.").good().tick(TasteTraits::glide);

    static final Trait AIR_JUMPS = Traits.trait("taste_air_jumps", "You can jump again in the air.").good().tick(TasteTraits::airJump);

    static final Trait WITHERS = Traits.trait("taste_withers", "Your blows wither for 4 seconds.").good()
            .strikes((one, event, strength) -> {
                if (Spells.isMelee(event.getSource(), event.getEntity()))
                    event.getEntity().addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS, strength >= 1.5f ? 1 : 0), one);
            });

    static final Trait SENSES_ALL = Traits.trait("taste_senses", "You see everything that moves within 32 blocks, through walls.").good().second(TasteTraits::senses);

    static final Trait MEAL = Traits.trait("taste_meal", "4 hearts at once.").good().given((one, strength) -> one.heal(MEAL_HEALS * strength));

    // =========================
    // The aftertastes
    // =========================

    static final Trait SUN_SHY = Traits.trait("taste_sun_shy", "Daylight slows you by 10%.")
            .attributeWhile(Attributes.MOVEMENT_SPEED, -SUN_SLOWS, Operation.ADD_MULTIPLIED_TOTAL, TasteTraits::inTheSun);

    static final Trait BRITTLE = Traits.trait("taste_brittle", "You have 2 hearts fewer.").attribute(Attributes.MAX_HEALTH, -HEALTH_LESS, Operation.ADD_VALUE);

    static final Trait SUN_BURNT = Traits.trait("taste_sun_burnt", "The sun burns you without a helmet.")
            .second((one, strength) -> {
                if (inTheSun(one) && one.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && !one.isInWaterOrRain()) one.igniteForSeconds(SUN_BURNS_SECONDS * strength);
            });

    static final Trait FLAMMABLE = Traits.trait("taste_flammable", "Fire hurts you half again as much.")
            .hurt((one, event, strength) -> {
                if (event.getSource().is(DamageTypeTags.IS_FIRE)) event.setAmount(event.getAmount() * (1 + FIRE_MORE * strength));
            });

    static final Trait LIGHT_FOOTED = Traits.trait("taste_light_footed", "You are knocked back twice as far.")
            .knocked((one, event, strength) -> event.setStrength(event.getStrength() * (1 + strength)));

    static final Trait WATER_BURNS = Traits.trait("taste_water_burns", "Water burns you.")
            .second((one, strength) -> {
                if (one.isInWaterOrRain()) one.hurt(one.damageSources().drown(), WATER_HURTS * strength);
            });

    static final Trait HOLLOW = Traits.trait("taste_hollow", "You get hungry twice as fast.")
            .second((one, strength) -> {
                if (one instanceof ServerPlayer player && !TailDevourer.isTailDevourer(player, TailDevourer.TRAMP))
                    player.causeFoodExhaustion(strength * (player.isSprinting() ? HOLLOW_RUNNING : HOLLOW_IDLE));
            });

    static final Trait THIN_BLOODED = Traits.trait("taste_thin_blooded", "Helpful effects on you last a quarter less.");

    static final Trait DRY_HANDED = Traits.trait("taste_dry_handed", "On dry land you attack 10% slower.")
            .second((one, strength) -> {
                if (one.isInWaterOrRain()) AttackTempo.remove(one, DRY);
                else AttackTempo.apply(one, DRY, Math.max(0.1, 1 - DRY_SLOWER * strength), 30);
            })
            .ends((one, strength) -> AttackTempo.remove(one, DRY));

    static final Trait SINKS_LIKE_STONE = Traits.trait("taste_sinks", "You sink in water.")
            .tick((one, strength) -> Physique.keep(one, Attributes.GRAVITY, SINKING, SINKS * strength, Operation.ADD_MULTIPLIED_TOTAL, one.isInWater()))
            .ends((one, strength) -> Physique.remove(one, Attributes.GRAVITY, SINKING));

    static final Trait NOTICEABLE = Traits.trait("taste_noticeable", "Mobs notice you from twice as far.");

    static final Trait WEAK_WRISTS = Traits.trait("taste_weak_wrists", "Your blows do 10% less.")
            .strikes((one, event, strength) -> event.setAmount(event.getAmount() * Math.max(0.1f, 1 - BLOWS_LESS * strength)));

    static final Trait UNMENDING = Traits.trait("taste_unmending", "You do not heal by yourself.").heals(TasteTraits::noNaturalHealing);

    static final Trait LOUD = Traits.trait("taste_loud", "Everything within 32 blocks hears you.").second(TasteTraits::heard);

    static {
        EffectDuration.addRule((one, effect) -> {
            boolean helps = effect.getEffect().value().isBeneficial();
            float strength = Traits.strength(one, helps ? THIN_BLOODED : STRONG_STOMACH);
            return strength <= 0 ? 1 : Math.max(0.1, 1 - (helps ? HELPFUL_SHORTER : HARMFUL_SHORTER) * strength);
        });
    }

    private TasteTraits() {}

    // =========================
    // How they work
    // =========================

    static boolean inTheSun(LivingEntity one) {
        return one.level() instanceof ServerLevel sl && Spells.inDaylight(sl, one.blockPosition());
    }

    /** Up the wall it walks against. Sneaking, it holds on where it is. */
    private static void climb(LivingEntity one, float strength) {
        Vec3 into = one instanceof ServerPlayer player ? wallAhead(player) : one.horizontalCollision ? Spells.flatLook(one) : null;
        if (into == null || one.onClimbable() || one.isPassenger()) return;
        one.setDeltaMovement(into.x * 0.1, one.isShiftKeyDown() ? 0 : CLIMB_SPEED * Math.min(2, strength), into.z * 0.1);
        one.fallDistance = 0;
        one.hurtMarked = true;
    }

    /** The way they are walking when a wall is right there, else null (their own game knows what they bump into, the server does not). */
    private static Vec3 wallAhead(ServerPlayer player) {
        if (player.isSpectator() || player.getAbilities().flying) return null;
        var keys = player.getLastClientInput();
        Vec3 way = Spells.flatLook(player).scale((keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0))
                .add(Spells.rightOf(player).scale((keys.right() ? 1 : 0) - (keys.left() ? 1 : 0)));
        if (way.lengthSqr() < 1.0E-4) return null;
        way = way.normalize();
        return player.level().noBlockCollision(player, player.getBoundingBox().deflate(0.01).move(way.scale(0.2))) ? null : way;
    }

    private static void burst(LivingEntity one, LivingDamageEvent event, float strength) {
        if (event.getAmount() < one.getMaxHealth() * BURST_AT || !(one.level() instanceof ServerLevel sl) || !BURSTING.add(one.getUUID())) return;
        try {
            Vec3 middle = one.getBoundingBox().getCenter();
            TailDevourerFxHigher.creeperBurst(one, sl);
            for (LivingEntity near : Spells.enemiesAround(one, sl, middle, BURST_RADIUS)) {
                Spells.strike(one, near, BURST_DAMAGE * strength);
                Spells.push(near, middle, 0.6, 0.25);
            }
        } finally {
            BURSTING.remove(one.getUUID());
        }
    }

    private static void bounce(LivingEntity one, LivingFallEvent event, float strength) {
        double fell = event.getDistance();
        event.setDistance(0);
        if (fell < BOUNCES_FROM || one.isShiftKeyDown() || !(one.level() instanceof ServerLevel sl)) return;
        double up = Math.min(BOUNCE_MOST, 0.25 + fell * 0.06);
        Later.run(sl, 1, () -> {                                    // the landing itself still stops it this tick
            if (!one.isAlive()) return;
            Vec3 now = one instanceof ServerPlayer player ? player.getKnownMovement() : one.getDeltaMovement();
            one.setDeltaMovement(now.x, up, now.z);
            one.hurtMarked = true;
        });
    }

    private static boolean blinks(LivingEntity one, LivingAttackEvent event, float strength) {
        if (!Dodge.catchable(event.getSource()) || !(one.level() instanceof ServerLevel sl) || !Leaning.comes(one.getRandom(), BLINK_CHANCE * strength, one, event.getSource().getEntity())) return false;
        Vec3 from = event.getSource().getEntity() == null ? one.position().subtract(Spells.flatLook(one)) : event.getSource().getEntity().position();
        Vec3 away = one.position().subtract(from).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-4) away = Spells.flatLook(one).scale(-1);
        Vec3 spot = Spells.freeSpotNear(one, sl, one.position(), away.normalize(), BLINK_BLOCKS);
        Vec3 stood = one.position();
        if (spot == null || !Teleport.of(one).fallGuard(40).go(sl, spot)) return false;
        TailDevourerFxHigher.enderBlink(sl, stood, one.position());
        return true;
    }

    private static void pricks(LivingEntity one, LivingHurtEvent event, float strength) {
        if (Spells.isMelee(event.getSource(), one) && event.getSource().getEntity() instanceof LivingEntity by)
            by.hurt(one.damageSources().thorns(one), SPINES * strength);
    }

    /** Players only: a mob does not know how. It only falls softly. */
    private static void glide(LivingEntity one, float strength) {
        if (!(one instanceof ServerPlayer player)) {
            Vec3 now = one.getDeltaMovement();
            if (!one.onGround() && now.y < -GLIDE_SINK) one.setDeltaMovement(now.x, -GLIDE_SINK, now.z);
            one.fallDistance = 0;
            return;
        }
        boolean on = player.getLastClientInput().jump() && !player.onGround() && !player.isInWater() && !player.isPassenger() && !player.isFallFlying()
                && !player.getAbilities().flying && (GLIDING.contains(player.getUUID()) || player.fallDistance > 0.6);
        if (!on) {
            GLIDING.remove(player.getUUID());
            return;
        }
        GLIDING.add(player.getUUID());
        Vec3 look = player.getLookAngle(), flat = Spells.flatLook(player);
        double dive = Math.max(0, -look.y);
        player.setDeltaMovement(flat.x * GLIDE_SPEED * (1 + dive), -Math.min(GLIDE_DIVE, GLIDE_SINK + dive * 0.5), flat.z * GLIDE_SPEED * (1 + dive));
        player.fallDistance = 0;
        player.hurtMarked = true;
    }

    /** Once between two landings, when the jump key goes down again. */
    private static void airJump(LivingEntity one, float strength) {
        if (!(one instanceof ServerPlayer player)) return;
        UUID id = player.getUUID();
        boolean holds = player.getLastClientInput().jump(), held = holds ? !HOLDS_JUMP.add(id) : HOLDS_JUMP.remove(id);
        if (player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger() || player.getAbilities().flying || player.isFallFlying()) {
            JUMPED.remove(id);
            IN_AIR.remove(id);
            return;
        }
        int ticks = IN_AIR.merge(id, 1, Integer::sum);
        if (!holds || held || ticks < 3 || !JUMPED.add(id)) return;
        Vec3 now = player.getKnownMovement();
        player.setDeltaMovement(now.x * 1.1, AIR_JUMP * Math.min(2, 0.8 + 0.2 * strength), now.z * 1.1);
        player.fallDistance = 0;
        player.hurtMarked = true;
    }

    private static void senses(LivingEntity one, float strength) {
        if (!(one instanceof ServerPlayer player) || !(one.level() instanceof ServerLevel sl)) return;
        sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SENSES), near -> near != player && near.isAlive() && !near.isSpectator()
                        && near.distanceToSqr(player) <= SENSES * SENSES && moves(near)).stream()
                .sorted(Comparator.comparingDouble(player::distanceToSqr)).limit(SENSED_MOST)
                .forEach(near -> SpellFx.markFor(player, near, SENSED_COLOUR, 20));
    }

    private static boolean moves(LivingEntity one) {
        Vec3 way = one instanceof ServerPlayer player ? player.getKnownMovement() : one.getDeltaMovement();
        return way.horizontalDistanceSqr() > 1.0E-4 || Math.abs(way.y) > 0.1;
    }

    /** The food bar's own healing calls heal(...) like everything else: only who called tells them apart. */
    private static void noNaturalHealing(LivingEntity one, LivingHealEvent event, float strength) {
        if (one instanceof Player && StackWalker.getInstance().walk(calls -> calls.limit(24).anyMatch(call -> call.getClassName().equals("net.minecraft.world.food.FoodData"))))
            event.setAmount(0);
    }

    /** Hostile things with nothing to do come and look, two at a time a second's walk. */
    private static void heard(LivingEntity one, float strength) {
        if (one.isSpectator() || one instanceof Player player && player.isCreative()) return;
        List<Mob> idle = one.level().getEntitiesOfClass(Mob.class, new AABB(one.position(), one.position()).inflate(HEARD_WITHIN),
                mob -> mob != one && mob instanceof Enemy && mob.getTarget() == null && mob.isAlive() && !mob.isNoAi() && mob.getNavigation().isDone());
        idle.stream().filter(mob -> mob.distanceToSqr(one) > 9).sorted(Comparator.comparingDouble(one::distanceToSqr)).limit(LISTENERS_MOST)
                .forEach(mob -> mob.getNavigation().moveTo(one, 1));
    }

    // =========================
    // Noticed from twice as far
    // =========================

    @SubscribeEvent
    public static void onTasteVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity().level().isClientSide() || event.getLookingEntity() == null) return;
        float strength = Traits.strength(event.getEntity(), NOTICEABLE);
        if (strength > 0) event.modifyVisibility(1 + strength);
    }

    /** Whoever goes for them from that far keeps after them: it would lose sight of them again at once. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onTasteTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        float strength = event.getNewTarget() == null ? 0 : Traits.strength(event.getNewTarget(), NOTICEABLE);
        Physique.keep(mob, Attributes.FOLLOW_RANGE, NOTICED, strength, Operation.ADD_MULTIPLIED_TOTAL, strength > 0);
    }
}
