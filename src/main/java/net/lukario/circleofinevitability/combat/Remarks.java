package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Remarks: say the one thing that fits this creature best right now, and make it count. A list of things that can be said, each
 * with when it fits, how much it matters, how it is worded and what it does; of those that fit the weightiest is said, and the last
 * two said to a creature are not said again. For commentators, hecklers, judges, a mob that mocks. For players and mobs, from any class:
 *
 *   Remarks.Remark said = Remarks.TAUNTS.make(speaker, target, sl, 1f);     // picks, says it (SpokenWords) and does it; null: nothing fits
 *   Remarks.TAUNTS.best(speaker, target, sl)                                 // only picks
 *   Remarks.PRAISE.make(speaker, friend, sl, 1f)                             // 2f: the second level of each
 *
 * A new remark is one chain, once, in a static block:
 *   Remarks.TAUNTS.add("soaked", (speaker, target, sl) -> target.isInWaterOrRain(),
 *           (speaker, target, sl, strength) -> target.setTicksFrozen(100), "You should have brought an umbrella.", "Wet.");
 *   Remarks.TAUNTS.add("soaked", 125, ...)      // how much it matters: 100 is usual, the built-in ones have 140 (it casts) to 0 (nothing else fits)
 *   Remarks.TAUNTS.addFirst(...)                // before all the others
 *   Remarks list = Remarks.create();            // a list of your own; .repeats(): the same may be said again at once
 *
 * To ask when it fits: Intentions.of(target, sl) (what it is about to do), and what it did lately:
 *   Remarks.lately(entity, Remarks.Deed.MISSED, 100)      // in the last 5 s: STRUCK (by hand), SHOT, MISSED (or was blocked), DUG
 * To hold it: Remarks.hold(speaker, target, 40)           // shorter for bosses and players (Spells.holdLength), unless a rule says otherwise:
 *   Remarks.addHold((speaker, target, ticks) -> isMine(target) ? ticks : 0);
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Remarks {
    @FunctionalInterface public interface Fits { boolean fits(LivingEntity speaker, LivingEntity target, ServerLevel sl); }
    @FunctionalInterface public interface Does { void run(LivingEntity speaker, LivingEntity target, ServerLevel sl, float strength); }
    /** How long a hold of this speaker lasts on this one, or 0: nothing to say about it. The longest answer counts. */
    @FunctionalInterface public interface Hold { int ticks(LivingEntity speaker, LivingEntity target, int ticks); }

    public record Remark(String id, int weight, Fits fits, Does does, List<String> words) {}

    /** What somebody did a moment ago. */
    public enum Deed { STRUCK, SHOT, MISSED, DUG }

    /** The weight of a remark that does not say one, and the colour of the words. */
    public static final int USUAL = 100, VOICE = 0xFFF1C9;

    // =========================
    // What the built-in ones do (ticks, blocks, shares)
    // =========================
    static final int HUSHED = 40, HELD = 30, BURNS = 100, BLEEDS = 100, PRESSED = 30, WADES = 100, MISSES = 100, MISSED_LATELY = 100,
            EMPTY_HANDED = 40, WEAKER = 120, AFRAID = 80, BETRAYED = 100, FORGETS = 60, EXPOSED = 120, DULL = 80, PRAISED = 600, DOING = 80;
    static final float LOW_HEALTH = 0.4f, MISS_CHANCE = 0.4f, WEAKER_BY = 0.15f, EXPOSED_BY = 0.15f, FLAME = 1, WOUND = 1, WOUNDED_BLOW = 2, LANDING = 3,
            WOUNDED_FRIEND = 0.6f, BETTER_SHOTS = 0.2f, KEEPS_IT = 0.085f;
    static final double ALONE = 12, CROWD = 8, AIRBORNE = 2, FALL_SPEED = 1.2, STILL = 0.02;
    static final int A_CROWD = 3;

    private static final String SAID = "circle_of_inevitability_remarks_said", CLUMSY = "remarks_clumsy", BELITTLED = "remarks_belittled",
            AIM = "circle_of_inevitability_remarks_aim", AIM_LEVEL = "circle_of_inevitability_remarks_aim_level";
    private static final Map<UUID, Map<Deed, Long>> DEEDS = PlayerMap.clearedOn(PlayerMap.Clear.DEATH, PlayerMap.Clear.LOGOUT);
    private static final int DEEDS_KEPT = 256, DEEDS_LAST = 600;
    private static final List<Hold> HOLDS = new CopyOnWriteArrayList<>();

    /** What is said to an enemy. */
    public static final Remarks TAUNTS = create();
    /** What is said to a friend about what they are doing. */
    public static final Remarks PRAISE = create().repeats();

    private final List<Remark> all = new CopyOnWriteArrayList<>();
    private boolean repeats;

    private Remarks() {}

    public static Remarks create() { return new Remarks(); }

    /** The same remark may be made to the same creature again and again. */
    public Remarks repeats() {
        repeats = true;
        return this;
    }

    public Remarks add(String id, Fits fits, Does does, String... words) { return add(id, USUAL, fits, does, words); }

    /** 'weight': of all that fit, the one that matters most is said; of two that matter the same, the one added first. */
    public Remarks add(String id, int weight, Fits fits, Does does, String... words) {
        if (words.length == 0) throw new IllegalArgumentException("A remark needs words: " + id);
        int at = 0;
        while (at < all.size() && all.get(at).weight >= weight) at++;
        all.add(at, new Remark(id, weight, fits, does, List.copyOf(Arrays.asList(words))));
        return this;
    }

    public Remarks addFirst(String id, Fits fits, Does does, String... words) {
        return add(id, all.isEmpty() ? USUAL : Math.max(USUAL, all.getFirst().weight + 1), fits, does, words);
    }

    /** The weightiest first. */
    public List<Remark> all() { return List.copyOf(all); }

    /** What fits it best now and was not among the last two things it heard; null: nothing fits. */
    public @Nullable Remark best(LivingEntity speaker, LivingEntity target, ServerLevel sl) {
        List<String> said = repeats ? List.of() : said(target);
        Remark again = null;
        for (Remark remark : all) {
            if (!remark.fits.fits(speaker, target, sl)) continue;
            if (!said.contains(remark.id)) return remark;
            if (again == null) again = remark;
        }
        return again;
    }

    /** Picks the best, says it aloud and does what it does. 'strength' 1: as it is meant. Null: nothing fits, nothing was said. */
    public @Nullable Remark make(LivingEntity speaker, LivingEntity target, ServerLevel sl, float strength) {
        Remark remark = best(speaker, target, sl);
        if (remark == null) return null;
        List<String> said = said(target);
        target.getPersistentData().putString(SAID, said.isEmpty() ? remark.id : remark.id + "," + said.getFirst());
        SpokenWords.say(speaker, remark.words.get(speaker.getRandom().nextInt(remark.words.size())), VOICE);
        remark.does.run(speaker, target, sl, strength);
        return remark;
    }

    /** The last two things said to it, the newest first. */
    private static List<String> said(LivingEntity target) {
        String said = target.getPersistentData().getStringOr(SAID, "");
        return said.isEmpty() ? List.of() : List.of(said.split(","));
    }

    // =========================
    // Holds and deeds
    // =========================

    /** Once, in a static block: whose holds are not shortened. */
    public static void addHold(Hold rule) { HOLDS.add(rule); }

    /** How long a hold lasts on this one: shorter on bosses and players, unless a rule knows better. */
    public static int hold(LivingEntity speaker, LivingEntity target, int ticks) {
        int longest = Spells.holdLength(target, ticks);
        for (Hold rule : HOLDS) longest = Math.max(longest, rule.ticks(speaker, target, ticks));
        return longest;
    }

    /** Did it do that within the last so many ticks (30 s are remembered). */
    public static boolean lately(LivingEntity who, Deed deed, int ticks) {
        Long at = DEEDS.getOrDefault(who.getUUID(), Map.of()).get(deed);
        return at != null && who.level().getGameTime() - at <= ticks;
    }

    /** It did that now. Called by itself for what the game tells; call it for a miss of your own making. */
    public static void note(@Nullable Entity who, Deed deed) {
        if (!(who instanceof LivingEntity) || !(who.level() instanceof ServerLevel sl)) return;
        long now = sl.getGameTime();
        if (DEEDS.size() > DEEDS_KEPT) DEEDS.values().removeIf(deeds -> deeds.values().stream().allMatch(at -> now - at > DEEDS_LAST || at > now));
        DEEDS.computeIfAbsent(who.getUUID(), id -> new EnumMap<>(Deed.class)).put(deed, now);
    }

    @SubscribeEvent
    public static void onRemarksHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        if (Spells.isMelee(event.getSource(), victim)) note(attacker, Deed.STRUCK);
        if (event.getSource().is(DamageTypeTags.IS_PROJECTILE) && Timers.active(attacker, AIM)) {
            event.setAmount(event.getAmount() * (1 + BETTER_SHOTS * attacker.getPersistentData().getIntOr(AIM_LEVEL, 1)));
        }
    }

    @SubscribeEvent
    public static void onRemarksBlocked(ShieldBlockEvent event) {
        if (event.getBlockedDamage() > 0) note(event.getDamageSource().getEntity(), Deed.MISSED);
    }

    @SubscribeEvent
    public static void onRemarksShot(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && event.getEntity() instanceof Projectile shot && !shot.level().isClientSide()) note(shot.getOwner(), Deed.SHOT);
    }

    @SubscribeEvent
    public static void onRemarksShotLands(ProjectileImpactEvent event) {
        if (event.getRayTraceResult().getType() == HitResult.Type.BLOCK && !event.getProjectile().level().isClientSide()) note(event.getProjectile().getOwner(), Deed.MISSED);
    }

    @SubscribeEvent
    public static void onRemarksDig(PlayerEvent.BreakSpeed event) {
        note(event.getEntity(), Deed.DUG);
    }

    // =========================
    // To an enemy
    // =========================

    static {
        Falter.addListener((attacker, victim, name) -> note(attacker, Deed.MISSED));

        TAUNTS.add("casts", 140, (speaker, target, sl) -> Intentions.preparing(target, sl) != null,
                (speaker, target, sl, strength) -> Intentions.breakOff(target, sl, hold(speaker, target, HUSHED)),
                "I can see that one coming.", "Must you?", "No. Do not even start.");
        TAUNTS.add("runs", 130, (speaker, target, sl) -> Intentions.of(target, sl).kind() == Intentions.Kind.FLEE,
                (speaker, target, sl, strength) -> Root.apply(target, hold(speaker, target, HELD), RootRestriction.MOVE, RootRestriction.JUMP),
                "Leaving already?", "We were just getting started.", "The other way is no better.");
        TAUNTS.add("burns", 120, (speaker, target, sl) -> target.isOnFire() && !target.fireImmune(), Remarks::fansTheFlames,
                "You are on fire, by the way.", "Something smells done.");
        TAUNTS.add("wounded", 110, (speaker, target, sl) -> target.getHealth() < target.getMaxHealth() * LOW_HEALTH, (speaker, target, sl, strength) -> {
            Spells.strike(speaker, target, WOUNDED_BLOW * strength);
            Bleeding.apply(target, speaker, BLEEDS, WOUND * strength);
        }, "You are bleeding out, you know.", "That looks bad. Is it bad?", "I would sit down if I were you.");
        TAUNTS.add("airborne", 100, Remarks::isAirborne, Remarks::comesDown,
                "What goes up...", "The ground misses you.");
        TAUNTS.add("wades", 90, (speaker, target, sl) -> target.isInWater(),
                (speaker, target, sl, strength) -> Weight.put(target, 1, WADES),
                "Can you even swim?", "You look heavy.");
        TAUNTS.add("missed", 80, (speaker, target, sl) -> lately(target, Deed.MISSED, MISSED_LATELY),
                (speaker, target, sl, strength) -> Falter.apply(target, CLUMSY, MISS_CHANCE, MISSES),
                "Was that your best?", "So close. No, it was not.", "I am over here.");
        TAUNTS.add("armed", 70, (speaker, target, sl) -> !target.getMainHandItem().isEmpty(),
                (speaker, target, sl, strength) -> letsGo(target, sl, hold(speaker, target, EMPTY_HANDED)),
                "You hold that like a spoon.", "Is that meant to be a grip?");
        TAUNTS.add("great", 60, (speaker, target, sl) -> Spells.isBoss(target),
                (speaker, target, sl, strength) -> Enfeebled.apply(target, BELITTLED, WEAKER_BY, WEAKER),
                "I expected more.", "They told me you were terrible. They were right.");
        TAUNTS.add("alone", 50, (speaker, target, sl) -> ownKind(target, sl, ALONE).isEmpty() && !Fear.isImmune(target),
                (speaker, target, sl, strength) -> Fear.apply(target, speaker, hold(speaker, target, AFRAID)),
                "Nobody is coming.", "Only you, then?", "It is quiet out here, is it not?");
        TAUNTS.add("crowd", 40, (speaker, target, sl) -> ownKind(target, sl, CROWD).size() >= A_CROWD,
                (speaker, target, sl, strength) -> Taunt.apply(nearestMob(target, sl), target, BETRAYED),
                "They would leave you here.", "One of them has said something about you.");
        TAUNTS.add("hunts", 30, (speaker, target, sl) -> target instanceof Mob mob && mob.getTarget() == speaker,
                (speaker, target, sl, strength) -> Forgotten.apply((Mob) target, speaker, hold(speaker, target, FORGETS)),
                "You keep looking at me.", "Behind you.");
        TAUNTS.add("still", 20, (speaker, target, sl) -> target.getKnownMovement().horizontalDistance() < STILL,
                (speaker, target, sl, strength) -> Vulnerable.add(target, EXPOSED_BY, EXPOSED_BY, EXPOSED),
                "Do something.", "Take your time.", "Are you stuffed?");
        TAUNTS.add("dull", 0, (speaker, target, sl) -> true,
                (speaker, target, sl, strength) -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DULL, 0), speaker),
                "How dull.", "I have seen better.", "Yes, yes.");
    }

    /** It burns on, and hotter: each second a little more than fire does. */
    private static void fansTheFlames(LivingEntity speaker, LivingEntity target, ServerLevel sl, float strength) {
        target.igniteForTicks(Math.max(0, target.getRemainingFireTicks()) + BURNS);
        Later.times(sl, 20, 20, BURNS / 20, i -> {
            if (target.isAlive() && target.isOnFire() && Spells.casterStillHere(speaker, sl)) Spells.strike(speaker, target, FLAME * strength);
        });
    }

    private static boolean isAirborne(LivingEntity speaker, LivingEntity target, ServerLevel sl) {
        return !target.onGround() && !target.isInWater() && !target.onClimbable() && !target.isPassenger()
                && sl.noCollision(target, target.getBoundingBox().expandTowards(0, -AIRBORNE, 0));
    }

    /** Down it goes, flyers too, and it feels the ground. */
    private static void comesDown(LivingEntity speaker, LivingEntity target, ServerLevel sl, float strength) {
        if (Spells.cannotBeMoved(target)) return;
        Weight.put(target, 2, PRESSED);
        Later.repeat(sl, 1, PRESSED, tick -> {
            if (!target.isAlive() || target.isRemoved() || target.level() != sl) return false;
            if (target.onGround() || target.isInWater()) {
                if (target.onGround() && Spells.casterStillHere(speaker, sl)) Spells.strike(speaker, target, LANDING * strength);
                return false;
            }
            Vec3 way = target.getDeltaMovement();
            target.setDeltaMovement(way.x * 0.5, -FALL_SPEED, way.z * 0.5);
            target.hurtMarked = true;
            return true;
        });
    }

    /** What it holds lies before it for a moment. A player picks it up again; a mob takes it back by itself. */
    private static void letsGo(LivingEntity target, ServerLevel sl, int ticks) {
        if (!(target instanceof Mob mob)) {
            Disarm.apply(target, ticks);
            return;
        }
        ItemStack held = mob.getMainHandItem();
        Vec3 front = mob.getEyePosition().add(Spells.flatLook(mob).scale(0.6)).add(0, -0.4, 0);
        mob.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ItemEntity item = new ItemEntity(sl, front.x, front.y, front.z, held);
        item.setPickUpDelay(ticks + 5);
        sl.addFreshEntity(item);
        Later.run(sl, ticks, () -> {
            if (item.isRemoved()) return;
            if (mob.isAlive() && !mob.isRemoved()) {
                if (!mob.getMainHandItem().isEmpty()) return;                        // it found something else: this one stays where it is
                mob.setItemInHand(InteractionHand.MAIN_HAND, item.getItem());
                item.discard();
            } else if (mob.getRandom().nextFloat() >= KEEPS_IT) item.discard();     // no surer loot than its death would have given
        });
    }

    /** Its own side near it, without it. */
    private static List<LivingEntity> ownKind(LivingEntity target, ServerLevel sl, double radius) {
        List<LivingEntity> own = Spells.alliesAround(target, sl, target.position(), radius);
        own.removeIf(one -> one == target || !(one instanceof Mob));
        return own;
    }

    private static LivingEntity nearestMob(LivingEntity target, ServerLevel sl) {
        return Spells.nearest(ownKind(target, sl, CROWD), target);
    }

    // =========================
    // To a friend
    // =========================

    static {
        PRAISE.add("shoots", 140, (speaker, friend, sl) -> Threats.drawing(friend) || lately(friend, Deed.SHOT, DOING), (speaker, friend, sl, strength) -> {
            Timers.start(friend, AIM, PRAISED);
            friend.getPersistentData().putInt(AIM_LEVEL, level(strength));
        }, "Beautifully aimed.", "Right between the eyes, I should think.");
        PRAISE.add("hurt", 130, (speaker, friend, sl) -> friend.getHealth() < friend.getMaxHealth() * WOUNDED_FRIEND, better(MobEffects.REGENERATION),
                "You have looked worse.", "It hardly shows.", "You are taking this very well.");
        PRAISE.add("strikes", 120, (speaker, friend, sl) -> lately(friend, Deed.STRUCK, DOING), better(MobEffects.STRENGTH),
                "Now that was a blow.", "They felt that one. So did I.");
        PRAISE.add("digs", 110, (speaker, friend, sl) -> lately(friend, Deed.DUG, DOING), better(MobEffects.HASTE),
                "Honest work.", "The stone is afraid of you.");
        PRAISE.add("runs", 100, (speaker, friend, sl) -> friend.isSprinting() || friend instanceof Mob && friend.getKnownMovement().horizontalDistance() > 0.1, better(MobEffects.SPEED),
                "Look at them go.", "The road can hardly keep up.");
        PRAISE.add("idles", 0, (speaker, friend, sl) -> true, better(MobEffects.LUCK),
                "Something good is about to happen to you.", "You are doing nothing extremely well.");
    }

    private static int level(float strength) {
        return Math.clamp(Math.round(strength), 1, 3);
    }

    private static Does better(Holder<MobEffect> effect) {
        return (speaker, friend, sl, strength) -> Support.effect(speaker, friend, new MobEffectInstance(effect, PRAISED, level(strength) - 1));
    }
}
