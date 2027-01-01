package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HungerDrain;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Weight;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Depravity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.client.ClientPathwayData;
import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

/**
 * The traits a Beyonder Characteristic gives a weapon at the quench, each with its drawback, and resonance with the
 * holder's own Pathway. SpiritWeapons calls the hooks, only while the weapon is awake. Spirit Forge, part 5.
 *
 * A new temper: one line in TEMPERS (the Pathway's exact name, as in SequenceCommands.PATHWAYS, a trait, a drawback, see
 * TemperEffect for what there is) and its two texts, temper.circle_of_inevitability.<pathway_in_lower_case>.trait and .drawback.
 */
public final class Tempers {

    // ---- Numbers: first guesses, for testing

    /** A trait's strength when ingot and Characteristic are of Sequence 9, and at Sequence 0. Even steps between. */
    public static float WEAKEST = .4f, STRONGEST = 1f;
    /** Resonance: the trait, the drawback and the cost of a hit are multiplied by these. */
    public static float RESONANCE_TRAIT = 1.25f, RESONANCE_DRAWBACK = .5f, RESONANCE_COST = .75f;

    /** One temper. Shares of a trait are at full strength. */
    record Line(String pathway, TemperEffect trait, TemperEffect drawback) {
        String key(String what) {
            return "temper." + CircleOfInevitability.MOD_ID + "." + pathway.toLowerCase(Locale.ROOT).replace(' ', '_') + "." + what;
        }
    }

    // ---- What the world and the dice say; the game tests put their own here
    static ToDoubleFunction<LivingEntity> darkness = Darkness::of;
    static Predicate<LivingEntity> sunlight = Darkness::inSunlight;
    static Predicate<LivingEntity> rain = one -> one.level().isRainingAt(BlockPos.containing(one.getEyePosition()));
    static BiPredicate<RandomSource, Float> roll = (random, chance) -> random.nextFloat() < chance;

    static final List<Line> TEMPERS = List.of(
            //       Pathway           trait                                                 drawback
            new Line("Red Priest",     new TemperEffect.SetOnFire(8, 2),                     new TemperEffect.HotGrip(.25f, 1, 40)),
            new Line("Sun",            new TemperEffect.MoreAgainst(.5f, Tempers::isSpirit), new TemperEffect.Glow(100)),
            new Line("Darkness",       new TemperEffect.MoreInTheDark(.4f),                  new TemperEffect.WeakInSunlight(.2f)),
            new Line("Tyrant",         new TemperEffect.Lightning(5, 12),                    new TemperEffect.RainStrike(.03f, 4)),
            new Line("Twilight Giant", new TemperEffect.Might(.25f, .5f),                    new TemperEffect.Slow(.1f)),
            new Line("Moon",           new TemperEffect.Leech(2),                            new TemperEffect.Hunger(.3f, .2f, 80)),
            // a falling star; restless feet
            new Line("Wanderer",       new TemperEffect.Every(4, true, (p, t, d, w) -> smite(p, t, 10 * w.trait())),
                    TemperEffect.weakerWhen(.2f, (p, t) -> still(p))),
            // theft that sometimes turns on the thief
            new Line("Error",          TemperEffect.onHit((p, t, d, w) -> refill(p, .012f * w.trait())),
                    TemperEffect.onHit((p, t, d, w) -> { if (roll.test(p.getRandom(), .1f * w.drawback())) TemperEffect.drainSpirit(p, .03f); })),
            new Line("Justiciar",      TemperEffect.moreWhen(.35f, (p, t) -> t.getHealth() > p.getHealth()),
                    TemperEffect.weakerWhen(.2f, (p, t) -> t.getHealth() < t.getMaxHealth() * .3f)),
            new Line("Fool",           new TemperEffect.Every(5, true, (p, t, d, w) -> TemperEffect.effect(t, MobEffects.SLOWNESS, 3 * w.trait(), 3)),
                    TemperEffect.chance(.12f, .5f)),
            new Line("Miracle Invoker", new TemperEffect.Every(1, false, (p, t, d, w) -> { if (roll.test(p.getRandom(), .06f * w.trait())) Healing.apply(p, 6); }),
                    TemperEffect.now(200, (p, w) -> TemperEffect.drainSpirit(p, .02f * w.drawback()))),
            new Line("Frenzied Mage",  TemperEffect.moreWhen(.45f, (p, t) -> p.getHealth() < p.getMaxHealth() * .5f),
                    TemperEffect.onHit((p, t, d, w) -> { if (roll.test(p.getRandom(), .15f * w.drawback())) TemperEffect.bleedSelf(p, 1); })),
            new Line("Ferry Man",      TemperEffect.moreWhen(.5f, (p, t) -> t.getHealth() < t.getMaxHealth() * .35f),
                    TemperEffect.stat(Attributes.MOVEMENT_SPEED, "drag", -.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true, ServerPlayer::isInWater)),
            new Line("Demoness",       TemperEffect.onHit((p, t, d, w) -> { t.setTicksFrozen(t.getTicksRequiredToFreeze() + Math.round(60 * w.trait()));
                        TemperEffect.effect(t, MobEffects.SLOWNESS, 2 * w.trait(), 1); }),
                    TemperEffect.now(40, (p, w) -> notice(p, 12 * w.drawback()))),
            new Line("Profane Presbyter", TemperEffect.onHit((p, t, d, w) -> NoHeal.apply(t, Math.round(100 * w.trait()))),
                    TemperEffect.weakerWhen(.2f, (p, t) -> p.getHealth() >= p.getMaxHealth())),
            new Line("Abyss",          TemperEffect.onHit((p, t, d, w) -> Corrosion.apply(t, p, 1.5f * w.trait(), .25f * w.trait(), 100)),
                    TemperEffect.now(300, (p, w) -> TemperEffect.effect(p, MobEffects.DARKNESS, 4 * w.drawback(), 0))),
            new Line("Mother",         TemperEffect.onHit((p, t, d, w) -> TemperEffect.effect(t, MobEffects.POISON, 5 * w.trait(), 1)),
                    TemperEffect.stat(Attributes.JUMP_STRENGTH, "rooted", -.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true, p -> true)),
            new Line("Visionary",      new TemperEffect.Every(6, true, (p, t, d, w) -> Fear.apply(t, p, Math.round(60 * w.trait()))),
                    TemperEffect.now(400, (p, w) -> TemperEffect.effect(p, MobEffects.NAUSEA, 6 * w.drawback(), 0))),
            new Line("White Tower",    new Study(.06f, 5),
                    TemperEffect.stat(Attributes.BLOCK_BREAK_SPEED, "absent", -.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true, p -> true)),
            new Line("Left Hand Of Decay", TemperEffect.onHit((p, t, d, w) -> Decay.apply(t, Math.round(80 * w.trait()), .15f * w.trait())),
                    TemperEffect.now(600, (p, w) -> TemperEffect.effect(p, MobEffects.POISON, 4 * w.drawback(), 0))),
            new Line("Servant Of Concealment", new TemperEffect.Every(4, true, (p, t, d, w) -> Blind.apply(t, Math.round(50 * w.trait()))),
                    TemperEffect.stat(Attributes.MOVEMENT_SPEED, "sunstruck", -.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true, p -> sunlight.test(p))),
            new Line("Chained",        new TemperEffect.Every(4, true, (p, t, d, w) -> TemperEffect.effect(t, MobEffects.SLOWNESS, 2.5f * w.trait(), 5)),
                    TemperEffect.stat(Attributes.ATTACK_SPEED, "shackled", -.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true, p -> true)),
            new Line("Duke Of Entropy", TemperEffect.onHit((p, t, d, w) -> entropy(p, t, w.trait())),
                    TemperEffect.chance(.15f, .6f)),
            new Line("Hermit",         new TemperEffect.Every(3, true, (p, t, d, w) -> smite(p, t, 7 * w.trait())),
                    TemperEffect.weakerWhen(.15f, (p, t) -> company(p, 8))),
            new Line("Paragon",        TemperEffect.cost(.7f),
                    TemperEffect.stat(Attributes.ATTACK_SPEED, "heavy", -.08, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true, p -> true)),
            new Line("Condenser",      TemperEffect.onHit((p, t, d, w) -> Weight.put(t, 1, Math.round(40 * w.trait()))),
                    TemperEffect.stat(Attributes.FALL_DAMAGE_MULTIPLIER, "dense", .5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true, p -> true)),
            new Line("Planeswalker",   new TemperEffect.Every(4, false, (p, t, d, w) -> echo(p, t, d * .6f * w.trait())),
                    TemperEffect.weakerWhen(.2f, (p, t) -> !p.onGround())),
            new Line("Door",           new Reach(1f),
                    TemperEffect.stat(Attributes.ARMOR, "ajar", -4, AttributeModifier.Operation.ADD_VALUE, true, p -> true)),
            new Line("Wheel Of Fortune", TemperEffect.chance(.18f, 1.8f),
                    TemperEffect.chance(.1f, .3f)),
            new Line("Sublunary Eye",  TemperEffect.onHit((p, t, d, w) -> { Exposed.apply(t, Math.round(100 * w.trait()));
                        TemperEffect.effect(t, MobEffects.GLOWING, 5 * w.trait(), 0); }),
                    TemperEffect.now(100, (p, w) -> { if (p.level().isDarkOutside()) TemperEffect.effect(p, MobEffects.GLOWING, 5 * w.drawback(), 0); })),
            new Line("Death",          TemperEffect.onHit((p, t, d, w) -> TemperEffect.effect(t, MobEffects.WITHER, 4 * w.trait(), 1)),
                    TemperEffect.stat(Attributes.MAX_HEALTH, "mortal", -4, AttributeModifier.Operation.ADD_VALUE, true, p -> true)),
            new Line("Hanged Man",     TemperEffect.onHit((p, t, d, w) -> Bleeding.apply(t, p, Math.round(100 * w.trait()), 2 * w.trait())),
                    TemperEffect.onHit((p, t, d, w) -> { if (roll.test(p.getRandom(), .12f * w.drawback())) TemperEffect.bleedSelf(p, 1); })),
            new Line("Eternal Aeon",   TemperEffect.onHit((p, t, d, w) -> comfort(p, 1.5f * w.trait())),
                    TemperEffect.weakerWhen(.35f, (p, t) -> t instanceof Animal)),
            new Line("Chaos Mist",     TemperEffect.moreWhen(.3f, (p, t) -> t.getArmorValue() > 0),
                    TemperEffect.cost(1.25f)),
            new Line("Eternal Edict",  TemperEffect.onHit((p, t, d, w) -> Falter.apply(t, "spirit_forge", .25f * w.trait(), 100)),
                    TemperEffect.weakerWhen(.2f, (p, t) -> p.isSprinting())),
            new Line("Second Law",     TemperEffect.onHit((p, t, d, w) -> Enfeebled.apply(t, "spirit_forge", .25f * w.trait(), 100)),
                    TemperEffect.now(20, (p, w) -> TemperEffect.drainSpirit(p, .003f * w.drawback()))),
            new Line("Everlasting",    new Fury(.06f, 6, 60),
                    TemperEffect.now(60, (p, w) -> notice(p, 16 * w.drawback()))),
            new Line("Tail Devourer",  TemperEffect.onKill((p, t, d, w) -> { p.getFoodData().eat(Math.round(6 * w.trait()), .5f); Healing.apply(p, 4 * w.trait()); }),
                    TemperEffect.now(100, (p, w) -> { if (p.getFoodData().getFoodLevel() < 10) TemperEffect.bleedSelf(p, w.drawback()); else HungerDrain.take(p, .3f * w.drawback()); })),
            new Line("Chaos Primogenitor", TemperEffect.onHit((p, t, d, w) -> chaos(p, t, w.trait())),
                    TemperEffect.now(300, (p, w) -> TemperEffect.effect(p, p.getRandom().nextBoolean() ? MobEffects.WEAKNESS : MobEffects.MINING_FATIGUE, 5 * w.drawback(), 0))),
            new Line("Patriarch",      new Seeds(),
                    TemperEffect.weakerWhen(.15f, (p, t) -> !company(p, 16))),
            new Line("Black Emperor",  TemperEffect.moreWhen(.35f, (p, t) -> t.getMaxHealth() < p.getMaxHealth()),
                    TemperEffect.weakerWhen(.2f, (p, t) -> t.getMaxHealth() > p.getMaxHealth() * 2)));

    private static final Map<String, Line> BY_PATHWAY = TEMPERS.stream().collect(Collectors.toMap(Line::pathway, Function.identity()));

    /** The temper each player has felt since onTick, for onEnd. */
    private static final PlayerMap<Line> ACTIVE = PlayerMap.untilLogout();
    private static boolean answering;

    private Tempers() {}

    // =========================
    // What the lines above use
    // =========================

    /** A small strike of its own, on top of the hit. */
    private static void smite(ServerPlayer player, LivingEntity target, float damage) {
        SpellFx.bolt(player.level(), target.position());
        Spells.strikeStill(player, target, damage);
    }

    /** Standing or barely moving. */
    private static boolean still(ServerPlayer player) { return player.getKnownMovement().horizontalDistanceSqr() < .0004; }

    /** Gives back 'share' of a full bar of spirituality. */
    private static void refill(ServerPlayer player, float share) {
        float most = Beyonder.maxSpirituality(player);
        SoulCore.setSpirituality(player, Math.min(most, SoulCore.getSpirituality(player) + most * share));
    }

    /** True with another player or a friend of theirs within 'range' blocks. */
    private static boolean company(ServerPlayer player, double range) {
        return !player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                one -> one != player && one.isAlive() && (one instanceof Player || Spells.isFriend(player, one))).isEmpty();
    }

    /** The mobs around that hunt nobody yet come for the holder. */
    private static void notice(ServerPlayer player, float range) {
        if (player.isCreative() || player.isSpectator()) return;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(range),
                one -> one instanceof Enemy && one.getTarget() == null && !Spells.isFriend(player, one))) mob.setTarget(player);
    }

    /** Heals the holder and friendly players beside them. */
    private static void comfort(ServerPlayer player, float health) {
        for (ServerPlayer one : player.level().getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(6),
                one -> one.isAlive() && (one == player || Spells.isFriend(player, one)))) Healing.apply(one, health);
    }

    /** The blow repeated on one more enemy beside the target. */
    private static void echo(ServerPlayer player, LivingEntity target, float damage) {
        for (LivingEntity other : Spells.enemiesAround(player, player.level(), target.position(), 4)) {
            if (other == target) continue;
            Spells.strikeStill(player, other, damage);
            SpellFx.bolt(player.level(), other.position());
            return;
        }
    }

    /** One of three hurts, by chance. */
    private static void entropy(ServerPlayer player, LivingEntity target, float strength) {
        int pick = player.getRandom().nextInt(3);
        TemperEffect.effect(target, pick == 0 ? MobEffects.SLOWNESS : pick == 1 ? MobEffects.WEAKNESS : MobEffects.POISON, 4 * strength, 1);
    }

    /** Fire, frost or lightning, by chance. */
    private static void chaos(ServerPlayer player, LivingEntity target, float strength) {
        switch (player.getRandom().nextInt(3)) {
            case 0 -> target.igniteForTicks(Math.round(100 * strength));
            case 1 -> target.setTicksFrozen(target.getTicksRequiredToFreeze() + Math.round(100 * strength));
            default -> Spells.strikeStill(player, target, 5 * strength);
        }
    }

    /** Each hit on the same target in a row is 'more' harder, up to 'most' times. */
    private static final class Study implements TemperEffect {
        private record Seen(java.util.UUID target, int times) {}
        private final float more;
        private final int most;
        private final PlayerMap<Seen> seen = PlayerMap.untilLogout();

        Study(float more, int most) { this.more = more; this.most = most; }

        private int times(ServerPlayer player, LivingEntity target) {
            Seen one = seen.get(player);
            return one != null && one.target.equals(target.getUUID()) ? one.times : 0;
        }
        @Override public float damage(ServerPlayer player, LivingEntity target, Power power) {
            return 1f + more * times(player, target) * power.trait();
        }
        @Override public void hit(ServerPlayer player, LivingEntity target, float dealt, Power power) {
            seen.put(player, new Seen(target.getUUID(), Math.min(most, times(player, target) + 1)));
        }
    }

    /** Each hit is 'more' harder for every hit landed just before it (up to 'most'); it cools after 'ticks' without one. */
    private static final class Fury implements TemperEffect {
        private record Heat(int hits, long until) {}
        private final float more;
        private final int most, ticks;
        private final PlayerMap<Heat> heat = PlayerMap.untilLogout();

        Fury(float more, int most, int ticks) { this.more = more; this.most = most; this.ticks = ticks; }

        private int hits(ServerPlayer player) {
            Heat one = heat.get(player);
            return one != null && player.level().getGameTime() <= one.until ? one.hits : 0;
        }
        @Override public float damage(ServerPlayer player, LivingEntity target, Power power) { return 1f + more * hits(player) * power.trait(); }
        @Override public void hit(ServerPlayer player, LivingEntity target, float dealt, Power power) {
            heat.put(player, new Heat(Math.min(most, hits(player) + 1), player.level().getGameTime() + ticks));
        }
    }

    /** Each hit plants a seed of desire (status/Depravity), and every seed makes the hits on that target harder. */
    private static final class Seeds implements TemperEffect {
        @Override public float damage(ServerPlayer player, LivingEntity target, Power power) {
            return 1f + (Depravity.bonus(player, target) - 1f) * 2 * power.trait();
        }
        @Override public void hit(ServerPlayer player, LivingEntity target, float dealt, Power power) {
            Depravity.plant(player, target, 1, 200);
        }
    }

    /** Reaches 'blocks' further. */
    private static final class Reach implements TemperEffect {
        private final float blocks;
        Reach(float blocks) { this.blocks = blocks; }
        @Override public float reach(Power power) { return blocks * power.resonance(); }
    }

    // =========================
    // Which tempers there are
    // =========================

    public static boolean exists(String pathway) { return BY_PATHWAY.containsKey(pathway); }
    /** Every Pathway whose Characteristic tempers a weapon, in the order of the table. */
    public static List<String> pathways() { return TEMPERS.stream().map(Line::pathway).toList(); }

    /** What this stack would temper a weapon with; null when it is no Characteristic or its Pathway has no temper. */
    public static ForgedWeapon.@Nullable Temper of(ItemStack characteristic) {
        BeyonderCharacteristic is = characteristic.get(ModDataComponents.CHARACTERISTIC.get());
        return is == null || !exists(is.pathway()) ? null : new ForgedWeapon.Temper(is.pathway(), is.sequence());
    }

    private static @Nullable Line line(ForgedWeapon weapon) {
        return weapon == null || weapon.temper().isEmpty() ? null : BY_PATHWAY.get(weapon.temper().get().pathway());
    }

    // =========================
    // Strength and resonance
    // =========================

    /** How strong its trait is, before resonance. Ingot and Characteristic are of one Sequence (Craftsman.mayTemper); of an older weapon the weaker decides. 0 without a temper. */
    public static float strength(ForgedWeapon weapon) {
        if (line(weapon) == null) return 0f;
        int weaker = Math.clamp(Math.max(weapon.sequence(), weapon.temper().get().sequence()), 0, 9);
        return WEAKEST + (STRONGEST - WEAKEST) * (9 - weaker) / 9f;
    }

    /** True when the weapon's temper is of this player's own Pathway. Server and client. */
    public static boolean resonates(@Nullable Player player, ForgedWeapon weapon) {
        Line line = line(weapon);
        return line != null && player != null && line.pathway.equals(pathwayOf(player));
    }

    /** SoulCore knows a Pathway only on the server; a client knows its own player's (CSyncPathwayPacket). */
    private static String pathwayOf(Player player) {
        if (!player.level().isClientSide()) return SoulCore.getPathway(player);
        return player.isLocalPlayer() ? ClientPathwayData.getPathway() : "none";
    }

    private static TemperEffect.Power power(Player player, ForgedWeapon weapon) {
        return resonates(player, weapon) ? new TemperEffect.Power(strength(weapon) * RESONANCE_TRAIT, RESONANCE_DRAWBACK, RESONANCE_TRAIT)
                : new TemperEffect.Power(strength(weapon), 1f, 1f);
    }

    /** A spirit to the Sun: the undead, a summon, a marionette. */
    static boolean isSpirit(LivingEntity entity) {
        return entity.is(EntityTypeTags.UNDEAD) || Marionette.isSummoned(entity) || Marionette.isMarionette(entity);
    }

    // =========================
    // Hooks
    // =========================

    /** After a hit landed. 'dealt' is what it was hit for. */
    public static void onHit(ServerPlayer player, LivingEntity target, ItemStack stack, ForgedWeapon weapon, float dealt) {
        Line line = line(weapon);
        if (line == null || answering) return;
        TemperEffect.Power power = power(player, weapon);
        answering = true;
        try {
            line.trait.hit(player, target, dealt, power);
            line.drawback.hit(player, target, dealt, power);
        } finally {
            answering = false;
        }
    }

    /** True while a temper answers a hit: damage it deals now (the Tyrant's lightning) is no hit of the weapon. */
    public static boolean isAnswering() { return answering; }

    /** Every tick it is awake in the main hand. */
    public static void onTick(ServerPlayer player, ItemStack stack, ForgedWeapon weapon) {
        Line line = line(weapon);
        if (ACTIVE.get(player) != line) onEnd(player);                          // another weapon since the last tick
        if (line == null || !player.isAlive()) return;
        ACTIVE.put(player, line);
        TemperEffect.Power power = power(player, weapon);
        line.trait.tick(player, power);
        line.drawback.tick(player, power);
    }

    /** It fell asleep, was put away or its holder is gone: take back whatever onTick gave. */
    public static void onEnd(ServerPlayer player) {
        Line line = ACTIVE.remove(player);
        if (line == null) return;
        line.trait.end(player);
        line.drawback.end(player);
    }

    /** The whole hit is multiplied by this. */
    public static float damageFactor(ServerPlayer player, LivingEntity target, ForgedWeapon weapon) {
        Line line = line(weapon);
        if (line == null || answering) return 1f;
        TemperEffect.Power power = power(player, weapon);
        return line.trait.damage(player, target, power) * line.drawback.damage(player, target, power);
    }

    /** Blocks of reach on top of the weapon's own. Server and client. */
    public static float reachBonus(Player player, ForgedWeapon weapon) {
        Line line = line(weapon);
        if (line == null) return 0f;
        TemperEffect.Power power = power(player, weapon);
        return line.trait.reach(power) + line.drawback.reach(power);
    }

    /** What a hit's cost is multiplied by (resonance: .75, and what the temper itself says). */
    public static float costFactor(Player player, ForgedWeapon weapon) {
        Line line = line(weapon);
        float own = line == null ? 1f : line.trait.cost() * line.drawback.cost();
        return (resonates(player, weapon) ? RESONANCE_COST : 1f) * own;
    }

    // =========================
    // Texts
    // =========================

    /** What its temper does, a line each: temper, trait, drawback and, when it is the holder's own Pathway, resonance. Empty without a temper. */
    public static List<Component> describe(ForgedWeapon weapon, @Nullable Player holder) {
        List<Component> lines = new ArrayList<>();
        Line line = line(weapon);
        if (line == null) return lines;
        lines.add(Component.translatable("tooltip.circle_of_inevitability.temper", line.pathway, weapon.temper().get().sequence()).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(line.key("trait")).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(line.key("drawback")).withStyle(ChatFormatting.DARK_RED));
        if (resonates(holder, weapon)) lines.add(Component.translatable("tooltip.circle_of_inevitability.temper_resonance").withStyle(ChatFormatting.LIGHT_PURPLE));
        return lines;
    }
}
