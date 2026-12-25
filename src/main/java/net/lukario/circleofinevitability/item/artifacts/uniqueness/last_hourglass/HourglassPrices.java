package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.NightSlept;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.AgeableWaterCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

/**
 * What the hourglass takes from its holder (part 10): the four downsides, the four prices of its unsealed half, and what
 * they share. Each is a UniquenessDrawback of its own with one tooltip line; the numbers are HourglassTuning's part 10.
 *
 *  sealed and unsealed
 *   1. One Way for you too    OneWayForYouDrawback   no natural healing with a foe near (sealed only: 2 below replaces it)
 *   2. Slow start             SlowStartDrawback      30% less damage in the first 10 s of a fight
 *   3. Aging                  AgingDrawback          1 Rot for each minute of fighting
 *   4. Everything decays      EverythingDecaysDrawback   food rots, gear wears twice as fast in a fight
 *  unsealed
 *   1. Lost for good          LostForGoodPrice       a heart of max health for each time the glass saves you
 *   2. No healing at all      NoHealingPrice         nothing heals you, golden apples half
 *   3. It spares nobody       SparesNobodyPrice      animals and villagers near you catch the disease
 *   4. Every Hour ages you    HoursAgePrice          5 Rot at each new Hour
 *
 * Dormant (carried, not in a hand) each is at half strength: Wielder.strength(), which is LastHourglass.power. Creative
 * players, spectators and whoever Wielder.exempt spares pay nothing. The Rot of 3 and 4 is held (Rot.hold, key AGING),
 * the hearts of 1 are a lasting drain (MaxHealthDrain.last, id LOST): putting the glass away, logging out and dying give
 * back neither. A full night's sleep does (rested), with or without the glass on you.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HourglassPrices {

    public static final OneWayForYouDrawback ONE_WAY = new OneWayForYouDrawback();
    public static final SlowStartDrawback SLOW_START = new SlowStartDrawback();
    public static final AgingDrawback AGES = new AgingDrawback();
    public static final EverythingDecaysDrawback DECAYS = new EverythingDecaysDrawback();
    public static final LostForGoodPrice LOST_FOR_GOOD = new LostForGoodPrice();
    public static final NoHealingPrice NO_HEALING = new NoHealingPrice();
    public static final SparesNobodyPrice SPARES_NOBODY = new SparesNobodyPrice();
    public static final HoursAgePrice HOURS_AGE = new HoursAgePrice();

    /** The name their Rot is held under (Rot.held(player, AGING)). */
    public static final String AGING = "last_hourglass";
    /** The lost hearts (MaxHealthDrain.lasting(player, LOST)). */
    public static final Identifier LOST = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "last_hourglass_lost");
    /** On a bystander the glass made sick (SparesNobodyPrice). */
    private static final String BYSTANDER = "circle_of_inevitability_last_hourglass_bystander";

    /** Refused healing is shown this often at most (ticks). */
    private static final int REFUSED_EVERY = 60;
    private static final PlayerMap<Long> REFUSED = PlayerMap.untilLogout();
    /** Until when (game time) the healing of a golden apple they ate lasts. It is the apple's: a new dimension keeps it. */
    private static final PlayerMap<Long> APPLE = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    private HourglassPrices() {}

    /** Called once by HourglassWiring. */
    static void connect(Uniqueness glass) {
        glass.drawback(ONE_WAY).drawback(SLOW_START).drawback(AGES).drawback(DECAYS)
                .drawback(LOST_FOR_GOOD).drawback(NO_HEALING).drawback(SPARES_NOBODY).drawback(HOURS_AGE);
        SavedByTheGlass.onSaved((player, by) -> LOST_FOR_GOOD.saved(player));
        Hours.onTurn((player, hour) -> HOURS_AGE.turned(player, hour));
        NightSlept.onSlept(HourglassPrices::rested);
    }

    // =========================
    // For the other parts
    // =========================

    /**
     * True for an animal or villager that is nobody's enemy, or one that caught the disease only because it stood near
     * the holder: its sickness counts for nothing (it feeds no Sand Self, shapes no husk). Ask it with the victim of
     * LivingSand.onInfected or onSickDeath.
     */
    public static boolean isBystander(@Nullable Player player, @Nullable LivingEntity victim) {
        return victim != null && (victim.getPersistentData().getBooleanOr(BYSTANDER, false)
                || isHarmless(victim) && !HourglassFoes.isFoe(player, victim));
    }

    /** Slept the night through: the aging is gone and the lost hearts are back. Also for someone who put the glass away. */
    public static void rested(ServerPlayer player) {
        float aged = Rot.release(player, AGING);
        double lost = MaxHealthDrain.lasting(player, LOST);
        if (lost > 0) MaxHealthDrain.clear(player, LOST);
        if (aged > 0 || lost > 0) {
            AgingDrawback.forget(player);
            HourglassFx.rested(player);
            tell(player, lost > 0 ? "You slept the night through. What the hourglass took is yours again."
                    : "You slept the night through. The hourglass lets go of your years.");
        }
    }

    // =========================
    // What they share
    // =========================

    /** The hourglass on them as its downsides see it, or null without one. */
    static @Nullable Wielder wielder(@Nullable LivingEntity who) {
        if (!(who instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return null;
        ItemStack stack = SealedArtifacts.carried(player, LastHourglass.ID);
        return stack.isEmpty() ? null : LastHourglass.UNIQUENESS.wielder(level, player, stack);
    }

    /** As wielder, and null too when this one does not act on them now (its mode, creative, suppressed). */
    static @Nullable Wielder bitten(@Nullable LivingEntity who, UniquenessDrawback price) {
        Wielder w = wielder(who);
        return w != null && UniquenessItem.bites(price, w) ? w : null;
    }

    /** This much Rot, held until they sleep the night through. Returns how much they aged (0: at AGING_STOPS_AT). */
    static float age(ServerPlayer player, float amount) {
        float aged = Rot.hold(player, AGING, amount, HourglassTuning.AGING_STOPS_AT);
        if (aged > 0) HourglassFx.ages(player);
        return aged;
    }

    static void tell(ServerPlayer player, String text) {
        player.sendOverlayMessage(Component.literal(text).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    /** A heal of theirs came to nothing: seen now and then. */
    static void refused(ServerPlayer player) {
        if (player.getHealth() >= player.getMaxHealth()) return;
        long now = player.level().getGameTime();
        Long last = REFUSED.get(player);
        if (last != null && now >= last && now - last < REFUSED_EVERY) return;
        REFUSED.put(player, now);
        HourglassFx.noHealing(player);
    }

    /** Within the time of a golden apple they ate. */
    static boolean goldenApple(ServerPlayer player) {
        Long until = APPLE.get(player);
        return until != null && player.level().getGameTime() <= until;
    }

    /** They ate a golden apple (Items.GOLDEN_APPLE or the enchanted one). The event below; for tests. */
    static void ateApple(ServerPlayer player, boolean enchanted) {
        long until = player.level().getGameTime() + 5 + 20L * (enchanted ? HourglassTuning.ENCHANTED_APPLE_SECONDS : HourglassTuning.GOLDEN_APPLE_SECONDS);
        APPLE.merge(player.getUUID(), until, Math::max);
    }

    /** An animal or a villager, not a monster. */
    static boolean isHarmless(LivingEntity e) {
        return (e instanceof Animal || e instanceof WaterAnimal || e instanceof AgeableWaterCreature || e instanceof AbstractVillager) && !(e instanceof Enemy);
    }

    /** Someone's: tamed, owned, on a lead, or given a name. */
    static boolean belongsToSomeone(LivingEntity e) {
        return e.hasCustomName() || e instanceof TamableAnimal pet && pet.isTame()
                || e instanceof OwnableEntity owned && owned.getOwnerReference() != null
                || e instanceof Mob mob && mob.getLeashHolder() != null;
    }

    /** May this one catch the disease only for standing near? Never a foe, a friend, a pet, a boss or a player. */
    static boolean mayCatchIt(ServerPlayer player, LivingEntity e) {
        return e.isAlive() && isHarmless(e) && !belongsToSomeone(e) && !Spells.isFriend(player, e) && !HourglassFoes.isFoe(player, e)
                && !HourglassFoes.isBoss(e) && !LivingSand.isSick(player, e);
    }

    /** Makes a bystander sick. False if it did not take. */
    static boolean infectBystander(ServerPlayer player, LivingEntity e) {
        boolean before = e.getPersistentData().getBooleanOr(BYSTANDER, false);
        e.getPersistentData().putBoolean(BYSTANDER, true);          // first: LivingSand tells its listeners at once
        boolean caught = LivingSand.infect(player, e);
        if (!caught && !before) e.getPersistentData().remove(BYSTANDER);
        return caught;
    }

    // =========================
    // Events
    // =========================

    /** Unsealed: nothing heals them, whoever does it (a spell's healing never reaches UniquenessDrawback.healed). */
    @SubscribeEvent
    public static boolean onHourglassHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !LastHourglass.unsealed(player)) return false;
        Wielder w = bitten(player, NO_HEALING);
        if (w == null) return false;
        float left = event.getAmount() * NoHealingPrice.share(w.strength(), goldenApple(player) && Healing.isFrom(MobEffects.REGENERATION));
        w.reveal(NO_HEALING);
        if (left <= 0) {
            refused(player);
            return true;
        }
        event.setAmount(left);
        return false;
    }

    @SubscribeEvent
    public static void onHourglassSlowBlow(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == victim) return;
        if (!SlowStartDrawback.isSlow(player, victim)) return;
        Wielder w = bitten(player, SLOW_START);
        if (w != null) event.setAmount(event.getAmount() * SLOW_START.share(w));
    }

    /** Noted for everyone: the glass may be picked up or cracked open while the apple still works. */
    @SubscribeEvent
    public static void onHourglassAppleEaten(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getItem().is(Items.ENCHANTED_GOLDEN_APPLE)) ateApple(player, true);
        else if (event.getItem().is(Items.GOLDEN_APPLE)) ateApple(player, false);
    }
}
