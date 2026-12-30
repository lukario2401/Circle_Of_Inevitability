package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Devoured;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The bullets a Broker's connections can get, traded for with the believers of all kinds of deities: the six that Jebus Lata of the School of
 * Truth carried ("Lord of the Mysteries 2: Circle of Inevitability", chapter 716, "Bullets") and the one that drinks life (chapter 715).
 * What the book says of one is what it does here; of Poison, Putrid and Weakening it tells only the name and the look.
 * Anyone may use them (item/revolver/SpecialBullet). They are sold in ChaosMistPathwayContacts.
 */
public final class ChaosMistPathwayBullets {

    static final float LIFE_SHARE = 0.2f, LIFE_MOST = 100f;
    static final double IMPLOSION_RADIUS = 7;
    static final float IMPLOSION_DAMAGE = 24;
    /** Weakening: it does this much less, and takes this much more. */
    static final int WEAK_TICKS = 240;
    static final float WEAK_LESS = 0.4f, WEAK_MORE = 0.2f;
    static final int POISON_TICKS = 200, POISON_LEVEL = 3;
    /** Putrid: how long it rots, how much of its maximum health is gone meanwhile, and how much of what it wears the acid eats at once. */
    static final int ROT_TICKS = 200;
    static final float ROT_DEPTH = 0.2f, ACID = 0.08f;
    /** Deprivation: the book's own quarter of an hour. */
    static final int DEPRIVED_TICKS = 18000;
    /** Impregnating: ticks until the birth, what each second takes (spirituality, strength), and the birth itself. */
    static final int CARRIES_TICKS = 160;
    static final float TEARS_SPIRITUALITY = 0.03f, TEARS_STRENGTH = 0.06f, BIRTH_SHARE = 0.1f, BIRTH_MOST = 50f;
    /** What is born serves whoever fired for so long; so many at once. */
    static final int CHILD_TICKS = 1200, CHILDREN = 3;

    private static final String WEAK = "weakening_bullet", CARRIED = "impregnating_bullet", LOST_CLOCK = "deprivation_bullet";

    private ChaosMistPathwayBullets() {}

    private static boolean gone(@Nullable LivingEntity target) {
        return target == null || !target.isAlive();
    }

    // =========================
    // Life-Drinking
    // =========================

    /** Takes a fifth of the target's health and gives it to the shooter. */
    public static void drink(LivingEntity shooter, ServerLevel sl, Vec3 at, @Nullable LivingEntity target) {
        if (gone(target)) return;
        float before = target.getHealth();
        Spells.strikeTrue(shooter, target, Math.min(LIFE_MOST, before * LIFE_SHARE));
        float taken = Math.max(0, before - target.getHealth());
        if (taken > 0) Healing.apply(shooter, taken);
        ChaosMistPathwayFx.drained(sl, target, shooter);
    }

    // =========================
    // Implosion
    // =========================

    /** Drags enemies together where it ends, then bursts. */
    public static void implode(LivingEntity shooter, ServerLevel sl, Vec3 at, @Nullable LivingEntity target) {
        int ticks = 16;
        ChaosMistPathwayFx.implosion(sl, at, IMPLOSION_RADIUS, ticks);
        for (int t = 0; t < ticks; t += 4) Later.run(sl, t, () -> {
            for (LivingEntity enemy : Spells.enemiesAround(shooter, sl, at, IMPLOSION_RADIUS)) Spells.pull(enemy, at, 0.7, 0.1);
        });
        Later.run(sl, ticks, () -> {
            for (LivingEntity enemy : Spells.enemiesAround(shooter, sl, at, IMPLOSION_RADIUS * 0.6)) Spells.strike(shooter, enemy, IMPLOSION_DAMAGE);
        });
    }

    // =========================
    // Weakening
    // =========================

    /** Dark green flames in the bones: its blows are weak, and everything hurts it more. */
    public static void weaken(LivingEntity shooter, ServerLevel sl, Vec3 at, @Nullable LivingEntity target) {
        if (gone(target)) return;
        Enfeebled.apply(target, WEAK, WEAK_LESS, WEAK_TICKS);
        Vulnerable.add(target, WEAK_MORE, WEAK_MORE, WEAK_TICKS);
        ChaosMistPathwayFx.weakened(sl, target, WEAK_TICKS);
    }

    // =========================
    // Poison
    // =========================

    /** Strong poison, for whatever has blood. It leaves half a heart, as poison does, and milk ends it. */
    public static void poison(LivingEntity shooter, ServerLevel sl, Vec3 at, @Nullable LivingEntity target) {
        if (gone(target)) return;
        target.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, POISON_LEVEL - 1), shooter);
        ChaosMistPathwayFx.poisoned(sl, target, POISON_TICKS);
    }

    // =========================
    // Putrid
    // =========================

    /** Acid on what it wears, rot under it: no healing, less health, armour and weapons falling to pieces. */
    public static void putrefy(LivingEntity shooter, ServerLevel sl, Vec3 at, @Nullable LivingEntity target) {
        if (gone(target)) return;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack worn = target.getItemBySlot(slot);
            if (slot.isArmor() && worn.isDamageableItem()) worn.hurtAndBreak(Math.max(1, Math.round(worn.getMaxDamage() * ACID)), target, slot);
        }
        Decay.apply(target, ROT_TICKS, ROT_DEPTH);
        ChaosMistPathwayFx.putrid(sl, target, ROT_TICKS);
    }

    // =========================
    // Deprivation
    // =========================

    /** One power of whoever it so much as grazes is gone, and nobody knows which it will be. */
    public static void deprive(LivingEntity shooter, ServerLevel sl, Vec3 at, @Nullable LivingEntity target) {
        if (gone(target)) return;
        List<AbilityCatalog.Power> powers = Devoured.leftTo(target);
        ChaosMistPathwayFx.deprived(sl, target, !powers.isEmpty());
        if (powers.isEmpty()) {
            Spells.tell(shooter, Component.literal(target.getName().getString() + " has no power to lose."));
            return;
        }
        AbilityCatalog.Power lost = powers.get(target.getRandom().nextInt(powers.size()));
        Devoured.takeFrom(target, lost, DEPRIVED_TICKS, null);
        String name = AbilityCatalog.shortName(lost);
        Spells.tell(shooter, Component.literal(target.getName().getString() + " has lost " + name + "."));
        Spells.tell(target, Component.literal(name + " is gone from you for " + DEPRIVED_TICKS / 1200 + " minutes."));
        if (target instanceof Player player) HudTimer.show(player, LOST_CLOCK, "Lost: " + name, DEPRIVED_TICKS, 0x8D8C92);
    }

    // =========================
    // Impregnating (the Great Mother's boon)
    // =========================

    private static final Implanted.Kind LIFE = Implanted.kind(CARRIED).grows(10, CARRIES_TICKS - 10).lasts(CARRIES_TICKS + 200)
            .every(20, ChaosMistPathwayBullets::tears)
            .onStage((one, sl) -> {
                if (one.isRipe()) birth(one, sl);
                else ChaosMistPathwayFx.quickens(sl, one.host());
            })
            .onEnd((one, how) -> Enfeebled.remove(one.host(), CARRIED))
            .register();

    private static final Offspring.Kind CHILD = Offspring.kind("impregnating_bullet_child")
            .born(0.4f, 400).takes(0.5f, 0.5f).weaker(2).most(parent -> 40)
            .register();

    /** Whatever is alive carries a life that grows in seconds and is made of its own strength. Milk and every cleansing end it. */
    public static void conceive(LivingEntity shooter, ServerLevel sl, Vec3 at, @Nullable LivingEntity target) {
        if (gone(target)) return;
        ChaosMistPathwayFx.earth(sl, target, 10);
        if (BodyKind.isLiving(target) && Implanted.find(target, null, LIFE) == null) Implanted.plant(shooter, target, LIFE);
    }

    /** What has been born for this one and still serves. */
    public static List<Offspring.Child> children(LivingEntity shooter) {
        return Offspring.of(shooter, CHILD);
    }

    /** Once a second: it takes part of its host's powers for itself. */
    private static void tears(Implanted one, ServerLevel sl) {
        LivingEntity host = one.host();
        int seconds = one.age() / 20;
        Enfeebled.apply(host, CARRIED, Math.min(0.5f, 0.1f + TEARS_STRENGTH * seconds), 30);
        host.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, seconds > 4 ? 1 : 0, false, false), one.owner());
        float torn = Math.min(Spells.spiritualityOf(host), Spells.maxSpiritualityOf(host) * TEARS_SPIRITUALITY);
        if (torn > 0) Spells.takeSpirituality(host, torn);
        ChaosMistPathwayFx.carries(sl, host);
    }

    /** An animal has young, as animals do. Anything else is torn by it, and what a creature bears stands by whoever fired, for a minute. */
    private static void birth(Implanted one, ServerLevel sl) {
        LivingEntity host = one.host(), shooter = one.owner();
        one.remove();
        Vec3 beside = Spells.freeSpotNear(host, sl, host.position(), Vec3.directionFromRotation(0, host.getRandom().nextFloat() * 360), host.getBbWidth() / 2 + 0.6);
        Vec3 at = beside == null ? host.position() : beside;
        ChaosMistPathwayFx.born(sl, at);
        if (host instanceof Animal animal && animal.getTarget() == null) {
            var young = animal.getBreedOffspring(sl, animal);
            if (young == null) return;
            young.setBaby(true);
            young.snapTo(at.x, at.y, at.z, host.getYRot(), 0);
            sl.addFreshEntity(young);
            return;
        }
        if (host instanceof Mob && !Spells.isNaturalBoss(host) && children(shooter).size() < CHILDREN
                && Offspring.get(Offspring.born(shooter, host, sl, at, CHILD)) instanceof Offspring.Child child) Later.run(sl, CHILD_TICKS, () -> {
            if (!Offspring.of(child.parent(), CHILD).contains(child)) return;
            if (child.body() != null && child.body().level() instanceof ServerLevel now) ChaosMistPathwayFx.earth(now, child.body(), 14);
            Offspring.letGo(child);
        });
        Spells.strikeTrue(shooter, host, Math.min(BIRTH_MOST, host.getMaxHealth() * BIRTH_SHARE));
    }
}
