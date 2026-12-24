package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.status.Blind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * What lies in the Stomach of a Tail Devourer: the eight kinds of morsel (combat/Stomach), what each does when it is spat and when it
 * is digested. A new kind is one more Stomach.kind(...) below.
 *
 *   Stomach.swallow(eater, Morsels.of(taken))                             // what combat/Maw took: a shot, energy or an ability
 *   Stomach.swallow(eater, Morsels.corruption(foul))                      // Eat Corruption (Foulness)
 *   Stomach.swallow(eater, Morsels.creature(target, healthLeft, life))    // Swallow Whole
 *   Stomach.swallow(eater, Morsels.seal("Halt", 0xFFE0C060, life))        // Devour the Seal
 *   Stomach.swallow(eater, Morsels.rule("light", "Light shines", rgb, life))
 *   Stomach.swallow(eater, Morsels.place("A forest", rgb, life))
 *
 * The last four have a Life: what is special about this one. Food, health and spirituality for digesting come from here for all kinds.
 */
final class Morsels {

    // =========================
    // Numbers
    // =========================
    /** Spat out, a shot and energy are this much stronger than they came. */
    static final float STRONGER = 1.5f;
    /** How far what has no way of its own is spat, how wide a spat blast is, and how close to the line of it someone must stand. */
    static final double SPIT_RANGE = 32, BLAST = 3, LINE = 0.6;
    private static final float SHOT_SPEED = 2.4f;
    private static final int BURNS = 4, BLINDS = 40;
    /** A swallowed place comes down for this much within so many blocks. */
    static final float PLACE_DAMAGE = 120;
    static final double PLACE_RADIUS = 8;
    /** Spat creatures: thrown so far, and what they and whoever they hit take at most (key 6 throws them). */
    static final double THROWN = 24;
    static final float THROWN_MOST = 60;

    /** Digested: food points, half hearts, and a share of all spirituality. */
    private static final float SHOT_FOOD = 1, ENERGY_FOOD = 3, ABILITY_FOOD = 3, FOUL_FOOD = 2, CREATURE_FOOD = 6, SEAL_FOOD = 6;
    private static final float FOUL_HEALS = 4, CREATURE_HEALS = 8;
    private static final float ENERGY_SPIRIT = 0.03f, ABILITY_SPIRIT = 0.05f, SEAL_SPIRIT = 0.10f;

    /** Tags: the element (Maw's words: fire, lightning, light, blast...) and, for a rule, which one. */
    static final String ELEMENT = "element", RULE_ID = "rule";

    /** What is special about one creature, seal, rule or place in there. Everything is optional. */
    interface Life {
        /** Spat at 'target' (or toward 'at' when null). False: it stays inside. strength: 1, and 1.4 while Ravenous. */
        default boolean spit(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, @Nullable LivingEntity target, Vec3 at, float strength) { return false; }
        /** Digested, besides the food that Morsels gives for it. */
        default void digested(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel) {}
        /** Every second that it is in there. */
        default void second(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel) {}
        /** Its owner died, left or was emptied: nothing may be lost. */
        default void released(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel) {}
        /** The Stomach was overfull and it goes off inside (never for a creature or a rule). */
        default void goesOff(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, float strength) { hurtInside(owner, sl, morsel.power * strength); }
    }

    private static final Life NOTHING = new Life() {};

    // =========================
    // The kinds
    // =========================

    /** thing: the Projectile itself, out of the world. */
    static final Stomach.Kind SHOT = Stomach.kind("shot", "A shot", 0xFFC8B080).spit(Morsels::spitShot).inside(Morsels::goesOffInside)
            .digest((owner, sl, morsel) -> eats(owner, SHOT_FOOD, 0, 0));
    static final Stomach.Kind ENERGY = Stomach.kind("energy", "Energy", 0xFFFF9A3C).spit(Morsels::spitEnergy).inside(Morsels::goesOffInside)
            .digest((owner, sl, morsel) -> eats(owner, ENERGY_FOOD, 0, ENERGY_SPIRIT));
    /** thing: the Casts.Cast. */
    static final Stomach.Kind ABILITY = Stomach.kind("ability", "An ability", 0xFFB48CE0).spit(Morsels::spitAbility).inside(Morsels::goesOffInside)
            .digest((owner, sl, morsel) -> eats(owner, ABILITY_FOOD, 0, ABILITY_SPIRIT));
    /** thing: the Foulness. */
    static final Stomach.Kind CORRUPTION = Stomach.kind("corruption", "Corruption", 0xFF9DB04A).spit(Morsels::spitCorruption)
            .inside((owner, sl, morsel, strength) -> { if (morsel.thing instanceof Foulness foul) foul.landOn(owner, owner, sl, strength); })
            .digest(Morsels::digestCorruption);

    /** Alive, so it neither digests by itself (Swallow Whole kills it second by second, then calls Stomach.digest) nor goes off inside. */
    static final Stomach.Kind CREATURE = alive(Stomach.kind("creature", "A living creature", 0xFFA8324A)).lasts(0).stubborn()
            .digest((owner, sl, morsel) -> { eats(owner, CREATURE_FOOD, CREATURE_HEALS, 0); life(morsel).digested(owner, sl, morsel); });
    static final Stomach.Kind SEAL = alive(Stomach.kind("seal", "A seal", 0xFFE0C060))
            .digest((owner, sl, morsel) -> { eats(owner, SEAL_FOOD, 0, SEAL_SPIRIT); life(morsel).digested(owner, sl, morsel); });
    static final Stomach.Kind RULE = alive(Stomach.kind("rule", "A rule of the world", 0xFFF2EAD8)).stubborn()
            .digest((owner, sl, morsel) -> life(morsel).digested(owner, sl, morsel));
    static final Stomach.Kind PLACE = alive(Stomach.kind("place", "A whole place", 0xFF6A8A5A)).spit(Morsels::spitPlace)
            .digest((owner, sl, morsel) -> {
                TailDevourerHunger.fill(owner);
                owner.heal(owner.getMaxHealth());
                life(morsel).digested(owner, sl, morsel);
            });

    private Morsels() {}

    private static Stomach.Kind alive(Stomach.Kind kind) {
        return kind.spit((owner, sl, morsel, target, at, strength) -> life(morsel).spit(owner, sl, morsel, target, at, strength))
                .second((owner, sl, morsel) -> life(morsel).second(owner, sl, morsel))
                .released((owner, sl, morsel) -> life(morsel).released(owner, sl, morsel))
                .inside((owner, sl, morsel, strength) -> life(morsel).goesOff(owner, sl, morsel, strength));
    }

    private static Life life(Stomach.Morsel morsel) {
        return morsel.thing instanceof Life life ? life : NOTHING;
    }

    /** The kinds are known (called once, as the mod starts). */
    static void setUp() {}

    // =========================
    // Making one
    // =========================

    /** What an open mouth took out of the air. */
    static Stomach.Morsel of(Maw.Taken taken) {
        Stomach.Kind kind = switch (taken.kind()) {
            case SHOT -> SHOT;
            case ENERGY -> ENERGY;
            case ABILITY -> ABILITY;
        };
        CompoundTag tag = new CompoundTag();
        tag.putString(ELEMENT, taken.element());
        Stomach.Morsel morsel = Stomach.morsel(kind).named(taken.name()).power(taken.power()).with(tag).rgb(Maw.rgbOf(taken.element(), kind.rgb));
        return morsel.with(kind == ABILITY ? taken.cast() : taken.shot());
    }

    static Stomach.Morsel corruption(Foulness foul) {
        return Stomach.morsel(CORRUPTION).named(foul.name()).power(foul.size() * 2).with(foul);
    }

    /** power: the health it has left. Its Life throws it, kills it slowly, and lets it out. */
    static Stomach.Morsel creature(LivingEntity one, float healthLeft, Life life) {
        return Stomach.morsel(CREATURE).named(one.getName().getString()).power(healthLeft).with(life);
    }

    /** Its Life sets it up again where its eater looks. */
    static Stomach.Morsel seal(String name, int rgb, Life life) {
        return Stomach.morsel(SEAL).named(name).rgb(rgb).power(10).with(life);
    }

    /** id: as in PLAN.md (light fire gravity healing edges armour shots passage, or a concept). Its Life serves it back, once. */
    static Stomach.Morsel rule(String id, String name, int rgb, Life life) {
        CompoundTag tag = new CompoundTag();
        tag.putString(RULE_ID, id);
        return Stomach.morsel(RULE).named(name).rgb(rgb).with(tag).with(life);
    }

    /** Comes down for PLACE_DAMAGE within PLACE_RADIUS; its Life.spit runs then too (its look). */
    static Stomach.Morsel place(String name, int rgb, Life life) {
        return Stomach.morsel(PLACE).named(name).rgb(rgb).power(PLACE_DAMAGE).with(life);
    }

    // =========================
    // Spat out
    // =========================

    /** Its small picture: lightning has one of its own. */
    static String icon(Stomach.Morsel morsel) {
        boolean lightning = morsel.kind == ENERGY && morsel.tag.getStringOr(ELEMENT, "").equals("lightning");
        return TailDevourerFx.SMALL + "morsel_" + (lightning ? "lightning" : morsel.kind.id);
    }

    /** The same shot, half again as strong. */
    private static boolean spitShot(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, LivingEntity target, Vec3 at, float strength) {
        Vec3 from = owner.getEyePosition(), aim = target == null ? at : Graft.aimAt(target);
        Projectile shot = morsel.thing instanceof Projectile inside ? Graft.copy(sl, inside) : null;
        if (shot == null) return spitEnergy(owner, sl, morsel, target, at, strength);
        Vec3 way = aim.subtract(from);
        if (way.lengthSqr() < 1.0E-4) way = owner.getLookAngle();
        Vec3 out = from.add(way.normalize().scale(owner.getBbWidth() / 2 + 0.6));
        shot.setOwner(owner);
        // setOwner lets a player pick it up again: an arrow stays what it was, and the real trident fell when it was swallowed
        if (shot instanceof AbstractArrow arrow && morsel.thing instanceof AbstractArrow was) arrow.pickup = arrow instanceof ThrownTrident ? AbstractArrow.Pickup.DISALLOWED : was.pickup;
        shot.setPos(out.x, out.y - shot.getBbHeight() / 2, out.z);
        shot.shoot(way.x, way.y + (shot.isNoGravity() ? 0 : way.horizontalDistance() * 0.03), way.z, SHOT_SPEED, 0);
        shot.hurtMarked = true;
        // whatever a caster fires inside Echo.weaker carries that strength to its target
        return Echo.weaker(owner, STRONGER * strength, () -> sl.addFreshEntity(shot));
    }

    /** The same element, half again as strong. */
    private static boolean spitEnergy(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, LivingEntity target, Vec3 at, float strength) {
        Vec3 from = owner.getEyePosition();
        String element = morsel.tag.getStringOr(ELEMENT, "");
        if (target == null) target = Spells.firstEnemyOnLine(owner, sl, from, at, LINE);
        float damage = morsel.power * STRONGER * strength;
        if (element.equals("blast")) {
            for (LivingEntity one : Spells.enemiesAround(owner, sl, target == null ? at : target.getBoundingBox().getCenter(), BLAST)) {
                Spells.strike(owner, one, damage);
                Spells.push(one, owner.position(), 0.9, 0.35);
            }
        } else if (target != null) {
            Spells.strike(owner, target, damage);
            touch(target, element);
        }
        return true;
    }

    /** What an element does besides its damage. */
    private static void touch(LivingEntity target, String element) {
        if (element.equals("fire")) target.igniteForSeconds(BURNS);
        if (element.equals("light")) Blind.apply(target, BLINDS);
    }

    /** They cast it themselves, for free, at whoever they look at. A mob casts its own version of it. */
    private static boolean spitAbility(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, LivingEntity target, Vec3 at, float strength) {
        if (!(morsel.thing instanceof Casts.Cast cast)) return spitEnergy(owner, sl, morsel, target, at, strength);
        if (owner instanceof ServerPlayer player)
            return Beyonder.castAs(player, Math.min(TailDevourer.sequenceOf(player), cast.sequence()), () -> Echo.weaker(player, strength, () -> Casts.recast(player, cast)));
        MobAbility known = owner instanceof Mob ? MobAbilities.forCast(cast) : null;
        if (known != null && target != null && Echo.weaker(owner, strength, () -> known.cast().run((Mob) owner, target, sl))) return true;
        return spitEnergy(owner, sl, morsel, target, at, strength);
    }

    private static boolean spitCorruption(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, LivingEntity target, Vec3 at, float strength) {
        if (target == null) target = Spells.firstEnemyOnLine(owner, sl, owner.getEyePosition(), at, LINE);
        if (target == null || !(morsel.thing instanceof Foulness foul)) return false;
        foul.landOn(target, owner, sl, strength);
        return true;
    }

    private static boolean spitPlace(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, LivingEntity target, Vec3 at, float strength) {
        Vec3 ground = Spells.groundNear(owner, sl, target == null ? at : target.position(), 8);
        Vec3 where = ground == null ? at : ground;
        life(morsel).spit(owner, sl, morsel, target, where, strength);
        for (LivingEntity one : Spells.enemiesAround(owner, sl, where, PLACE_RADIUS))
            Spells.strike(owner, one, morsel.power * strength * TailDevourer.growth(owner, TailDevourer.JUICES));
        return true;
    }

    // =========================
    // Inside
    // =========================

    private static void goesOffInside(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, float strength) {
        hurtInside(owner, sl, morsel.power * strength);
        if (owner.isAlive()) touch(owner, morsel.tag.getStringOr(ELEMENT, ""));
    }

    /** Hurt from within: no armour, no blow. */
    static void hurtInside(LivingEntity owner, ServerLevel sl, float damage) {
        if (damage <= 0) return;
        owner.invulnerableTime = 0;
        owner.hurtServer(sl, sl.damageSources().magic(), damage);
    }

    private static void eats(LivingEntity owner, float food, float heals, float spirit) {
        TailDevourerHunger.feed(owner, food);
        if (heals > 0) owner.heal(heals);
        if (spirit > 0) Spells.giveSpirituality(owner, Spells.maxSpiritualityOf(owner) * spirit);
    }

    /** Rot is the one foul thing that no stomach takes before Sequence 1: it stays with its eater. */
    private static void digestCorruption(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel) {
        eats(owner, FOUL_FOOD, FOUL_HEALS, 0);
        if (morsel.thing instanceof Foulness foul && TailDevourer.sequenceOf(owner) > TailDevourer.JUICES) foul.leaveRot(owner);
    }

    /** Everything a player may spit, for a screen: newest first. */
    static List<Stomach.Morsel> menu(LivingEntity owner) {
        return Stomach.of(owner).reversed();
    }

    /** "Fire, 12 damage", for the same screen. */
    static String describe(Stomach.Morsel morsel) {
        String element = morsel.tag.getStringOr(ELEMENT, "");
        String kind = morsel.kind.name + (element.isEmpty() ? "" : ", " + element);
        int left = morsel.ticksLeft();
        return kind + (left < 0 ? "" : " \u00b7 digests in " + (left + 19) / 20 + "s");
    }
}
