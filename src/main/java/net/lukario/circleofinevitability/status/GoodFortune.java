package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.fate.DisasterBalance;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Fortune, the mirror of status/Misfortune (luka, 2026-12-19): an entity's good fortune, in levels, kept in
 * fate/FortuneBars' FORTUNE bar (0 to 100). Every second it may bring a good event, as often as Misfortune brings a
 * mishap at the same level (fate/DisasterBalance), and each event uses some of it up (cost). 10 is a lot; more is even
 * better: events come more often, stronger, and new ones join.
 *
 *   GLIMMER        1  Speed for a while, and a little experience for a player
 *   MEND           2  a quick heal
 *   KEEN_EDGE      3  its next blow lands half again as hard (the mirror of a fumble)
 *   STEADY         4  Resistance and a little absorption
 *   ENCOUNTER      5  a fortuitous encounter (the Wheel of Fortune's, Hooks.encounter) at strength level / 10;
 *                     a creature with no encounter gets Regeneration and absorption instead
 *   GOLDEN_STREAK 20  Strength, Speed, Haste and Regeneration II for half a minute
 *   GUARDIAN      40  Resistance III, a big absorption and fire resistance
 *   MIRACLE       70  healed in full, every harmful effect gone, and an encounter at full strength
 *   BOUNTY       100  a miracle and two more encounters
 *
 *   GoodFortune.level(e)   GoodFortune.amount(e)   GoodFortune.addSpared(e -> ...)   GoodFortune.befall(e, Boon.MEND)
 *   Fortune is added with FortuneBars.add(e, Bar.FORTUNE, levels) (or LuckUse.addFortune).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GoodFortune {

    public enum Boon {
        GLIMMER(1, 1), MEND(2, 1), KEEN_EDGE(3, 1), STEADY(4, 1), ENCOUNTER(5, 2),
        GOLDEN_STREAK(20, 5), GUARDIAN(40, 8), MIRACLE(70, 16), BOUNTY(100, 25);

        public final int fromLevel;
        /** How much Fortune it uses up. */
        public final double cost;

        Boon(int fromLevel, double cost) {
            this.fromLevel = fromLevel;
            this.cost = cost;
        }
    }

    /** Hooks other parts fill in (the Wheel of Fortune's encounters). Defaults do nothing. */
    public static final class Hooks {
        /** A fortuitous encounter for 'who' at 'strength' (1 = a full one). False when none came. */
        public static volatile BiPredicate<LivingEntity, Double> encounter = (who, strength) -> false;

        private Hooks() {}
    }

    private static final String TAG = "circle_of_inevitability_good_fortune";
    private static final String NEXT = "next", KEEN = "keen";
    /** KEEN_EDGE: the next blow this much harder. */
    public static float KEEN_BOOST = .5f;

    private static final List<Predicate<LivingEntity>> SPARED = new ArrayList<>();

    private GoodFortune() {}

    public static double amount(LivingEntity entity) {
        return entity == null ? 0 : FortuneBars.get(entity, FortuneBars.Bar.FORTUNE);
    }

    public static int level(LivingEntity entity) {
        return (int) Math.floor(amount(entity) + 1e-9);
    }

    /** Those this says true for are not touched by their own Fortune (the Wheel of Fortune's holder). */
    public static void addSpared(Predicate<LivingEntity> spared) {
        SPARED.add(spared);
    }

    public static boolean spared(LivingEntity entity) {
        for (Predicate<LivingEntity> spared : SPARED) if (spared.test(entity)) return true;
        return false;
    }

    /** The encounter strength at this level: level / 10, from 0.1 up to 2. */
    public static double strength(int level) {
        return Math.clamp(level / 10.0, .1, 2);
    }

    /** One good event now, and its cost taken off. */
    public static void befall(LivingEntity who, Boon boon) {
        if (!(who.level() instanceof ServerLevel sl) || !who.isAlive()) return;
        int level = Math.max(1, level(who));
        switch (boon) {
            case GLIMMER -> {
                who.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 0));
                if (who instanceof Player) sl.addFreshEntity(new ExperienceOrb(sl, who.getX(), who.getY() + .5, who.getZ(), 3 + level));
            }
            case MEND -> Deeds.quietly(() -> who.heal(4 + level * .5f));                 // luck's doing, not theirs: no law punishes it, no jinx answers it
            case KEEN_EDGE -> {
                CompoundTag tag = who.getPersistentData().getCompoundOrEmpty(TAG);
                tag.putBoolean(KEEN, true);
                who.getPersistentData().put(TAG, tag);
            }
            case STEADY -> {
                who.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 0));
                who.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 0));
            }
            case ENCOUNTER -> encounter(who, strength(level));
            case GOLDEN_STREAK -> {
                for (var effect : List.of(MobEffects.STRENGTH, MobEffects.SPEED, MobEffects.HASTE, MobEffects.REGENERATION))
                    who.addEffect(new MobEffectInstance(effect, 600, 1));
            }
            case GUARDIAN -> {
                who.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 2));
                who.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 3));
                who.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
            }
            case MIRACLE, BOUNTY -> {
                who.setHealth(who.getMaxHealth());
                who.getActiveEffects().stream().filter(e -> !e.getEffect().value().isBeneficial()).map(MobEffectInstance::getEffect)
                        .toList().forEach(who::removeEffect);
                encounter(who, 2);
                if (boon == Boon.BOUNTY) {
                    encounter(who, 2);
                    encounter(who, 2);
                }
            }
        }
        look(sl, who, boon);
        if (who instanceof ServerPlayer player && boon.fromLevel >= 5)
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Fortune smiles: " + title(boon)));
        FortuneBars.spend(who, FortuneBars.Bar.FORTUNE, Math.min(boon.cost, amount(who)));
    }

    private static void encounter(LivingEntity who, double strength) {
        if (Hooks.encounter.test(who, strength)) return;
        who.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));      // nothing else fits: a blessing
        who.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1));
    }

    public static String title(Boon boon) {
        return switch (boon) {
            case GLIMMER -> "A glimmer";
            case MEND -> "Mended";
            case KEEN_EDGE -> "A keen edge";
            case STEADY -> "Steady";
            case ENCOUNTER -> "An encounter";
            case GOLDEN_STREAK -> "Golden streak";
            case GUARDIAN -> "Guardian";
            case MIRACLE -> "A miracle";
            case BOUNTY -> "Bounty";
        };
    }

    private static void look(ServerLevel sl, LivingEntity who, Boon boon) {
        Vec3 at = who.position().add(0, who.getBbHeight() * .6, 0);
        int n = boon.fromLevel >= 20 ? 30 : 8;
        sl.sendParticles(boon.fromLevel >= 20 ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.HAPPY_VILLAGER,
                at.x, at.y, at.z, n, .4, .5, .4, .05);
        Spells.sound(sl, at, SoundEvents.AMETHYST_BLOCK_CHIME, .7f, boon.fromLevel >= 20 ? 1.9f : 1.4f);
    }

    private static Boon roll(LivingEntity who, int level) {
        List<Boon> allowed = new ArrayList<>();
        for (Boon boon : Boon.values()) if (boon.fromLevel <= level) allowed.add(boon);
        if (level >= 7 && who.getRandom().nextInt(100) < 50) {           // a lot of Fortune: the bigger ones more often
            List<Boon> big = allowed.stream().filter(b -> b.fromLevel >= 5).toList();
            return big.get(who.getRandom().nextInt(big.size()));
        }
        return allowed.get(who.getRandom().nextInt(allowed.size()));
    }

    @SubscribeEvent
    public static void onGoodFortuneTick(LivingEvent.LivingTickEvent event) {
        LivingEntity who = event.getEntity();
        if (who.level().isClientSide() || who.tickCount % 5 != 0 || !who.isAlive()) return;
        int level = level(who);
        if (level <= 0 || spared(who)) return;
        if (who instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        CompoundTag tag = who.getPersistentData().getCompoundOrEmpty(TAG);
        long now = who.level().getGameTime();
        if (now < tag.getLongOr(NEXT, 0L)) return;
        tag.putLong(NEXT, now + 20);
        who.getPersistentData().put(TAG, tag);
        if (who.getRandom().nextFloat() >= DisasterBalance.chance(level, false)) return;
        tag.putLong(NEXT, now + DisasterBalance.recovery(level, false));
        who.getPersistentData().put(TAG, tag);
        befall(who, roll(who, level));
    }

    // KEEN_EDGE: its next blow lands harder
    @SubscribeEvent
    public static void onGoodFortuneHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide()) return;
        CompoundTag tag = attacker.getPersistentData().getCompoundOrEmpty(TAG);
        if (!tag.getBooleanOr(KEEN, false)) return;
        tag.remove(KEEN);
        attacker.getPersistentData().put(TAG, tag);
        event.setAmount(event.getAmount() * (1 + KEEN_BOOST));
    }
}
