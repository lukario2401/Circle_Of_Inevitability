package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.BlockAging;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.NaturalDeath;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.ArtifactLock;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.ConjuredWeapon;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.SpellSeal;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Key 7 of the Second Law Pathway, Senescence (Sequence 1, God of Decay).
 *
 *   Old Age            one enemy loses health, speed and strength second by second and rots. At 100 Rot it dies, and as nobody
 *                      killed it nothing that saves from a killer helps (combat/NaturalDeath). If it lives, all of it comes back
 *   The Years Fall     a year a second in a wide circle (a combat/Zone, so it can be ended as one)
 *   It Is Obsolete     a list of what is really there and in the way; the one picked does not work any more
 */
final class SecondLawAges implements SecondLawPart {

    static final int OLD_AGE_COST = 45000, YEARS_COST = 50000, OBSOLETE_COST = 35000;

    // Old Age
    static final double OLD_AGE_RANGE = 32;
    static final int OLD_AGE_SECONDS = 20;
    /** Each second, of what it had when it began. A boss loses half as much, as it does of all Rot, and does not drop dead at 100. */
    static final float OLD_AGE_LOSS = 0.03f, OLD_AGE_ROT = 4f, OLD_AGE_BOSS = 0.5f;

    // The Years Fall
    static final double YEARS_RADIUS = 48;
    static final int YEARS = 20;
    static final float YEARS_ROT = 3f;
    /** The undead lose this much of their max health each year besides; a boss a tenth of that. */
    static final float UNDEAD_CRUMBLE = 0.1f, UNDEAD_CRUMBLE_BOSS = 0.01f;
    /** A young one grows up in 20 minutes: so much of that each year (ticks). */
    static final int GROWS = 8000, GROWN_AFTER = 3;
    /** Until this year crops ripen; from then on they rot. */
    static final int RIPENS_UNTIL = 7;
    /** The world: blocks every two ticks, looked for in so many places, and how long they stay aged. */
    static final int YEARS_BLOCKS = 4, YEARS_BACK = 6000;
    private static final int YEARS_TRIES = 50, CROP_TRIES = 250, CROP_FIELD = 2;

    // It Is Obsolete
    static final double OBSOLETE_RANGE = 48;
    static final int ARTIFACT_SLEEPS = 2400, ABILITY_GONE = 1200;
    /** Of one enemy at most so many buffs are listed, the longest first. */
    private static final int MOST_BUFFS = 4, MOST_THINGS = 40;
    private static final String FIELD_ICON = SecondLawFx.WHEEL + "decline", SUMMON_ICON = SecondLawFx.WHEEL + "divide", WEAPON_ICON = SecondLawFx.WHEEL + "withering_palm",
            ARTIFACT_ICON = SecondLawFx.WHEEL + "it_is_obsolete", ABILITY_ICON = SecondLawFx.WHEEL + "cut_the_moment", BUFF_ICON = SecondLawFx.WHEEL + "the_years_fall";

    private static final String NAME = "second_law_old_age", YEARS_ZONE = "second_law_years_fall";
    private static final Identifier AGE_ID = Physique.id(NAME);
    private static final List<Holder<Attribute>> AGES = List.of(Attributes.MAX_HEALTH, Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED);
    private static final int RGB = 0xE9E0C8;

    /** One who grows old. */
    private static final class Aging {
        final LivingEntity who, by;
        /** As it was when this began: with less health it would look like one no longer. */
        final boolean boss;
        int ticks;

        Aging(LivingEntity who, LivingEntity by) {
            this.who = who;
            this.by = by;
            this.boss = isBoss(who);
        }
    }

    private static final class Fall {
        final LivingEntity caster;
        final ServerLevel sl;
        final Vec3 at;
        final double radius;
        int year;

        Fall(LivingEntity caster, ServerLevel sl, double radius) {
            this.caster = caster;
            this.sl = sl;
            this.at = caster.position();
            this.radius = radius;
        }

        boolean covers(LivingEntity one) {
            return one.level() == sl && one.distanceToSqr(at) <= radius * radius;
        }
    }

    private static final Map<UUID, Aging> AGING = new HashMap<>();
    private static final Map<UUID, Fall> FALLS = new HashMap<>();

    // =========================
    // Old Age
    // =========================

    static AbilityWheel.Result oldAge(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, OLD_AGE_RANGE);
        if (target == null) return SecondLaw.refuse(player, "Look at an enemy within " + (int) OLD_AGE_RANGE + " blocks.");
        if (isAging(target)) return SecondLaw.refuse(player, "It is growing old already.");
        if (!oldAge(player, target, sl)) return SecondLaw.refuse(player, "Your years cannot touch that one.");
        return AbilityWheel.Result.DONE;
    }

    /** It grows old from now on (mobs use it too). False if it does already, or if nothing of this caster's decays it. */
    static boolean oldAge(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (isAging(target) || !target.isAlive() || Rot.scaled(target, caster, OLD_AGE_ROT) <= 0) return false;
        AGING.put(target.getUUID(), new Aging(target, caster));
        SecondLawFxHighest.oldAge(sl, caster, target, OLD_AGE_SECONDS * 20);
        if (target instanceof Player player) {
            HudTimer.show(player, NAME, "Old Age", OLD_AGE_SECONDS * 20, RGB);
            Spells.tell(player, Component.literal("You are growing old."));
        }
        return true;
    }

    static boolean isAging(LivingEntity entity) {
        return AGING.containsKey(entity.getUUID());
    }

    /** The Old Age that this one laid on it is over: its years are back. Nothing if it is another's, or none. */
    static void endOldAge(LivingEntity target, LivingEntity by) {
        Aging aging = AGING.get(target.getUUID());
        if (aging != null && aging.by == by) youngAgain(aging.who);
    }

    private static void tick(Aging aging) {
        LivingEntity who = aging.who;
        // out of the world, or whoever did it is dead or gone: it gets its years back
        if (who.isRemoved() || !who.isAlive() || aging.by.isRemoved() || !aging.by.isAlive()) youngAgain(who);
        else if (++aging.ticks % 20 == 0) older(aging);
    }

    /** One more second of it. */
    static void older(LivingEntity who) {
        Aging aging = AGING.get(who.getUUID());
        if (aging == null) return;
        aging.ticks = (aging.ticks / 20 + 1) * 20;
        older(aging);
    }

    private static void older(Aging aging) {
        LivingEntity who = aging.who;
        if (!(who.level() instanceof ServerLevel sl)) return;
        int seconds = aging.ticks / 20;
        float lost = OLD_AGE_LOSS * seconds * (aging.boss ? OLD_AGE_BOSS : 1f);
        for (Holder<Attribute> attribute : AGES) Physique.keep(who, attribute, AGE_ID, -lost, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
        Enfeebled.apply(who, NAME, lost, 40);
        Rot.add(who, aging.by, OLD_AGE_ROT);
        if (!who.isAlive()) turnsToDust(who, sl);                       // an ordinary creature that was at 100
        else if (Rot.of(who) >= Rot.FULL && !aging.boss) diesOfOldAge(who, aging.by, sl);
        else if (seconds >= OLD_AGE_SECONDS) youngAgain(who);
    }

    /** A boss, as Rot treats one. Players are none, however much health they have. */
    private static boolean isBoss(LivingEntity one) {
        return Spells.isBoss(one) && !(one instanceof Player);
    }

    /** Nobody killed it. Only a power that starts a life over brings it back, and that life starts young and clean. */
    private static void diesOfOldAge(LivingEntity who, LivingEntity by, ServerLevel sl) {
        youngAgain(who);
        switch (NaturalDeath.die(who, by, !SecondLawEnd.isForbidden(who))) {
            case DEAD -> turnsToDust(who, sl);
            case REBORN -> Rot.clear(who);
            case SPARED -> {}
        }
    }

    /** What it lost to old age is back. */
    private static void youngAgain(LivingEntity who) {
        if (AGING.remove(who.getUUID()) == null) return;
        for (Holder<Attribute> attribute : AGES) Physique.remove(who, attribute, AGE_ID);
        Enfeebled.remove(who, NAME);
        if (who instanceof Player player) HudTimer.hide(player, NAME);
        if (who.isAlive() && !who.isRemoved() && who.level() instanceof ServerLevel sl) SecondLawFxHighest.oldAge(sl, who, who, 0);
    }

    // =========================
    // Dust
    // =========================

    /** Nothing is left that anyone could raise. */
    private static void turnsToDust(LivingEntity dead, ServerLevel sl) {
        SecondLawFxHighest.turnsToDust(sl, dead);
        noBody(dead, sl);
        Later.run(sl, 1, () -> noBody(dead, sl));                       // its death may only be written down after this
    }

    private static void noBody(LivingEntity dead, ServerLevel sl) {
        for (Fallen.Body body : Fallen.near(sl, dead.position(), 4, 40)) if (body.id().equals(dead.getUUID())) Fallen.take(body);
    }

    // =========================
    // The Years Fall
    // =========================

    static AbilityWheel.Result theYearsFall(ServerPlayer player, ServerLevel sl) {
        if (Zone.isOpen(player, YEARS_ZONE)) return SecondLaw.refuse(player, "The years are falling already.");
        yearsFall(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** A year a second round the spot where the caster stands (mobs use it too). */
    static void yearsFall(LivingEntity caster, ServerLevel sl) {
        yearsFall(caster, sl, YEARS_RADIUS);
    }

    static void yearsFall(LivingEntity caster, ServerLevel sl, double radius) {
        Zone.close(caster, YEARS_ZONE);
        Fall fall = new Fall(caster, sl, radius);
        FALLS.put(caster.getUUID(), fall);
        SecondLawFxHighest.yearsFall(sl, caster, fall.at, radius, YEARS * 20);
        // one tick longer than the last year, which passes as the last second ends
        Zone.at(fall.at, radius).lasts(YEARS * 20 + 1).every(20).affects(one -> false)
                .onPulse(left -> { if (left <= YEARS * 20) yearPasses(fall); }).onEnd(() -> {
                    FALLS.remove(caster.getUUID(), fall);
                    SecondLawFxHighest.fieldEnds(sl, caster, "years");
                }).open(caster, sl, YEARS_ZONE);
    }

    private static void yearPasses(Fall fall) {
        ServerLevel sl = fall.sl;
        fall.year++;
        SecondLawFxHighest.yearPasses(sl, fall.at, fall.radius, fall.year);
        for (LivingEntity one : Spells.enemiesAround(fall.caster, sl, fall.at, fall.radius)) {
            if (Zone.escapes(fall.caster, one)) continue;
            Rot.add(one, fall.caster, YEARS_ROT);
            if (one.isAlive() && BodyKind.of(one) == BodyKind.UNDEAD && !(one instanceof Player))
                Spells.strikeThrough(fall.caster, one, one.getMaxHealth() * (isBoss(one) ? UNDEAD_CRUMBLE_BOSS : UNDEAD_CRUMBLE));
        }
        for (Mob young : sl.getEntitiesOfClass(Mob.class, new AABB(fall.at, fall.at).inflate(fall.radius), one -> one.isBaby() && one.isAlive() && fall.covers(one))) growsUp(young, fall.year);
        crops(fall);
    }

    /** Calves become cows, and a small zombie a zombie. One that somebody keeps young for good stays so. */
    static void growsUp(Mob young, int year) {
        if (young instanceof AgeableMob ageable) {
            if (!ageable.isAgeLocked()) ageable.setAge(Math.min(0, ageable.getAge() + GROWS));
        } else if (year >= GROWN_AFTER) young.setBaby(false);
    }

    /** Fields are found by chance; where one crop stands the ones round it have had the same years. */
    private static void crops(Fall fall) {
        ServerLevel sl = fall.sl;
        if (!BlockAging.mayAge(fall.caster, sl)) return;
        RandomSource random = sl.getRandom();
        Set<BlockPos> seen = new HashSet<>();
        for (int i = 0; i < CROP_TRIES; i++) {
            double turn = random.nextDouble() * Math.PI * 2, away = fall.radius * Math.sqrt(random.nextDouble());
            BlockPos column = BlockPos.containing(fall.at.x + Math.cos(turn) * away, fall.at.y, fall.at.z + Math.sin(turn) * away);
            if (!sl.isLoaded(column)) continue;
            BlockPos top = column.atY(sl.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1);
            if (Math.abs(top.getY() - fall.at.y) > fall.radius) continue;
            if (!(sl.getBlockState(top).getBlock() instanceof CropBlock)) top = BlockPos.containing(column.getX(), fall.at.y + random.nextInt(5) - 2, column.getZ());
            if (!(sl.getBlockState(top).getBlock() instanceof CropBlock)) continue;
            for (BlockPos pos : BlockPos.betweenClosed(top.offset(-CROP_FIELD, -1, -CROP_FIELD), top.offset(CROP_FIELD, 1, CROP_FIELD)))
                if (seen.add(pos.immutable())) cropAges(fall.caster, sl, pos.immutable(), fall.year);
        }
    }

    /** Wheat ripens, and some years later it rots. */
    static void cropAges(LivingEntity caster, ServerLevel sl, BlockPos pos, int year) {
        if (!sl.isLoaded(pos)) return;
        BlockState state = sl.getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock crop) || caster instanceof Player player && !sl.mayInteract(player, pos)) return;
        if (year >= RIPENS_UNTIL) {
            if (BlockAging.age(caster, sl, pos, YEARS_BACK)) SecondLawFxHighest.declineAges(sl, pos);
        } else if (!crop.isMaxAge(state) && !BlockAging.isAged(sl, pos)) sl.setBlock(pos, crop.getStateForAge(crop.getMaxAge()), Block.UPDATE_CLIENTS);
    }

    // =========================
    // It Is Obsolete
    // =========================

    /** One thing that can stop working. 'ends' does it, and says false if it is gone by now. */
    record Thing(String icon, String name, String detail, Vec3 at, float size, BooleanSupplier ends) {}

    static AbilityWheel.Result itIsObsolete(ServerPlayer player, ServerLevel sl) {
        List<Thing> things = thingsAround(player, sl);
        if (things.isEmpty()) return SecondLaw.refuse(player, "Nothing here has outlived its use.");
        AbilityList list = AbilityList.create("second_law_obsolete").title("What is too old to work?");
        for (Thing thing : things) list.row(thing.icon, thing.name, thing.detail);
        list.onPick((p, picks) -> { if (!picks.isEmpty()) obsolete(p, sl, things.get(picks.getFirst())); }).open(player);
        return AbilityWheel.Result.FREE;                                // paid when it is chosen
    }

    /** From the list: false, and nothing is paid, if it is gone by now. */
    static boolean obsolete(ServerPlayer player, ServerLevel sl, Thing thing) {
        if (!player.isAlive() || player.level() != sl || !SecondLaw.isSecondLaw(player, SecondLaw.GOD_OF_DECAY)) return false;
        if (SoulCore.getSpirituality(player) >= Spells.costFor(player, OBSOLETE_COST) && !thing.ends.getAsBoolean()) {
            SecondLaw.refuse(player, "It is gone already.");
            return false;
        }
        if (!Spells.paySpirituality(player, OBSOLETE_COST)) return false;
        SecondLawFxHighest.obsolete(sl, player, thing.at, thing.size);
        Spells.tell(player, Component.literal(thing.name + ": too old to work any more."));
        return true;
    }

    /** Whatever the enemies in sight hold up, carry, called or can do: fields first, then one enemy after the other, the nearest first. */
    static List<Thing> thingsAround(LivingEntity caster, ServerLevel sl) {
        List<Thing> things = new ArrayList<>();
        List<LivingEntity> inSight = Spells.enemiesInSight(caster, sl, OBSOLETE_RANGE, 180);
        fields(caster, sl, inSight, things);
        for (LivingEntity one : inSight) {
            if (SecondLawDecline.isPower(one)) things.add(summon(caster, one));
            if (one instanceof ServerPlayer player) artifacts(player, things);
            ability(one, things);
            conjured(one, things);
            wards(one, things);
        }
        return things.size() > MOST_THINGS ? new ArrayList<>(things.subList(0, MOST_THINGS)) : things;
    }

    private static String of(LivingEntity one) {
        return one.getDisplayName().getString();
    }

    private static String away(LivingEntity caster, Vec3 at) {
        return Math.round(Math.sqrt(caster.distanceToSqr(at))) + " blocks away";
    }

    private static void fields(LivingEntity caster, ServerLevel sl, List<LivingEntity> inSight, List<Thing> things) {
        Vec3 at = caster.position();
        Predicate<LivingEntity> enemy = owner -> owner != caster && Spells.isEnemy(caster, owner);
        for (Zone zone : Zone.near(sl, at, OBSOLETE_RANGE, enemy))
            things.add(new Thing(FIELD_ICON, "The field of " + of(zone.owner()), away(caster, zone.center()), zone.center(), 3, zone::close));
        Set<String> known = new HashSet<>();
        Vec3 eye = caster.getEyePosition(), end = eye.add(caster.getLookAngle().scale(OBSOLETE_RANGE));
        List<Dome.Raised> domes = new ArrayList<>(Dome.crossedBy(sl, eye, end));
        List<Wall.Raised> walls = new ArrayList<>(Wall.crossedBy(sl, eye, end));
        domes.addAll(Dome.raisedAt(sl, at));
        for (LivingEntity one : inSight) {
            domes.addAll(Dome.raisedAt(sl, one.position()));
            walls.addAll(Wall.crossedBy(sl, eye, one.getEyePosition()));
        }
        for (Dome.Raised dome : domes) {
            if (!enemy.test(dome.owner()) || !known.add("dome " + dome.owner().getUUID() + dome.name())) continue;
            things.add(new Thing(FIELD_ICON, "The dome of " + of(dome.owner()), away(caster, dome.center()), dome.center(), 3, () -> {
                if (!Dome.isRaised(dome.owner(), dome.name())) return false;
                Dome.close(dome.owner(), dome.name());
                return true;
            }));
        }
        for (Wall.Raised wall : walls) {
            if (!enemy.test(wall.owner()) || !known.add("wall " + wall.owner().getUUID() + wall.name())) continue;
            things.add(new Thing(FIELD_ICON, "The wall of " + of(wall.owner()), "", caster.getEyePosition().add(caster.getLookAngle().scale(4)), 2, () -> {
                if (!Wall.isRaised(wall.owner(), wall.name())) return false;
                Wall.close(wall.owner(), wall.name());
                return true;
            }));
        }
        for (Player owner : Enclosure.ownersAround(sl, at, null))
            if (enemy.test(owner)) things.add(new Thing(FIELD_ICON, "The domain of " + of(owner), "It holds you.", at.add(0, 1, 0), 3,
                    () -> Enclosure.closeNear(sl, caster.position(), OBSOLETE_RANGE * 2, whose -> whose == owner) > 0));
    }

    private static Thing summon(LivingEntity caster, LivingEntity one) {
        LivingEntity master = SecondLawHand.ownerOf(one);
        return new Thing(SUMMON_ICON, of(one), master == null ? "Called up by a power" : "Called up by " + of(master), one.getBoundingBox().getCenter(), one.getBbHeight(), () -> {
            if (!one.isAlive() || one.isRemoved()) return false;
            if (Construct.isConstruct(one)) Construct.end(one);
            else if (Marionette.isSummoned(one)) Dispel.unmake(one);
            else Spells.execute(caster, one);                           // someone's companion: it dies as it always does, and is not deleted
            return true;
        });
    }

    private static void artifacts(ServerPlayer one, List<Thing> things) {
        var carried = SealedArtifacts.carriedByFamily(one);
        if (carried.isEmpty() || ArtifactLock.has(one)) return;
        String names = String.join(", ", carried.values().stream().map(stack -> stack.getHoverName().getString()).toList());
        things.add(new Thing(ARTIFACT_ICON, "The sealed artifacts of " + of(one), names, one.getBoundingBox().getCenter(), 1, () -> {
            if (one.isRemoved() || !one.isAlive()) return false;
            ArtifactLock.apply(one, ARTIFACT_SLEEPS);
            Spells.tell(one, Component.literal("What you carry has fallen asleep."));
            return true;
        }));
    }

    private static void ability(LivingEntity one, List<Thing> things) {
        Casts.Cast last = Casts.last(one);
        if (last == null || !SpellSeal.canSeal(last) || SpellSeal.ticksLeft(one, last) > 0) return;
        things.add(new Thing(last.entry() == null ? ABILITY_ICON : last.entry().icon(), last.name(), "What " + of(one) + " used last", one.getBoundingBox().getCenter(), 1, () -> {
            if (one.isRemoved() || !one.isAlive() || !SpellSeal.seal(one, last, ABILITY_GONE)) return false;
            Spells.tell(one, Component.literal(last.name() + " is too old to work any more."));
            return true;
        }));
    }

    /** Conjured things that run out by themselves have run out. Asking costs them a tick, for nobody lists them. */
    private static void conjured(LivingEntity one, List<Thing> things) {
        Vec3 at = one.getBoundingBox().getCenter();
        if (ConjuredWeapon.wear(one, 1e-4f)) things.add(new Thing(WEAPON_ICON, "The conjured weapon of " + of(one), "", at, 1, () -> ConjuredWeapon.wear(one, 1f)));
        if (ConjuredArmor.wear(one, 1e-4f)) things.add(new Thing(WEAPON_ICON, "The conjured armour of " + of(one), "", at, 1, () -> ConjuredArmor.wear(one, 1f)));
    }

    private static void wards(LivingEntity one, List<Thing> things) {
        Vec3 at = one.getBoundingBox().getCenter();
        if (DeathWard.isArmed(one) && !DeathWard.isSealed(one)) things.add(new Thing(BUFF_ICON, "What would save " + of(one), "A ward against death", at, 1, () -> {
            if (!DeathWard.isArmed(one)) return false;
            DeathWard.disarm(one);
            return true;
        }));
        if (Substitute.isArmed(one)) things.add(new Thing(BUFF_ICON, "The stand-in of " + of(one), "It would take the next blow", at, 1, () -> {
            if (!Substitute.isArmed(one)) return false;
            Substitute.disarm(one);
            return true;
        }));
        one.getActiveEffects().stream().filter(effect -> effect.getEffect().value().isBeneficial())
                .sorted((a, b) -> Integer.compare(length(b), length(a))).limit(MOST_BUFFS)
                .forEach(effect -> things.add(new Thing(BUFF_ICON, effect.getEffect().value().getDisplayName().getString() + (effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : ""),
                        "On " + of(one), at, 1, () -> one.removeEffect(effect.getEffect()))));
    }

    private static int length(MobEffectInstance effect) {
        return effect.isInfiniteDuration() ? Integer.MAX_VALUE : effect.getDuration();
    }

    // =========================
    // Moments
    // =========================

    @Override public void serverTick(long time) {
        for (Aging aging : List.copyOf(AGING.values())) if (AGING.get(aging.who.getUUID()) == aging) tick(aging);
        if (time % 2 == 0) for (Fall fall : List.copyOf(FALLS.values()))
            BlockAging.sprinkle(fall.caster, fall.sl, fall.at, fall.radius, YEARS_BLOCKS, YEARS_TRIES, YEARS_BACK,
                    state -> fall.year < RIPENS_UNTIL && state.getBlock() instanceof CropBlock,       // they ripen first
                    pos -> SecondLawFxHighest.declineAges(fall.sl, pos));
    }

    /** Whoever dies old, or while the years fall, is dust. */
    @Override public void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel sl)) return;
        youngAgain(dead);
        for (Fall fall : FALLS.values()) if (fall.covers(dead)) {
            turnsToDust(dead, sl);
            return;
        }
    }

    @Override public void clearState(Player player) {
        youngAgain(player);
        Zone.close(player, YEARS_ZONE);
    }

    @Override public void leaves(ServerPlayer player) {
        youngAgain(player);
        Zone.close(player, YEARS_ZONE);
        for (Aging aging : List.copyOf(AGING.values())) if (aging.by == player) youngAgain(aging.who);
    }

    @Override public void stops() {
        for (Aging aging : List.copyOf(AGING.values())) youngAgain(aging.who);
        AGING.clear();
        FALLS.clear();
    }
}
