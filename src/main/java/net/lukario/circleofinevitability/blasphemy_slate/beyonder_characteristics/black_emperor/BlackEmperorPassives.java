package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What a Black Emperor has without doing anything.
 * 9: Disorder suits you, Eloquence, No Comment. 8: a strong body and a thick skull. 7: an eye for wishes.
 * 6: fists like cannonballs, Corrosion, used to it (Misfires.share). 5: Commanding Presence.
 */
final class BlackEmperorPassives {

    static final double CORRODES_WITHIN = 10;
    static final int CORRODES_AFTER = 5, GREEDY_FOR = 10, KEEPS_PEACE = 1200, DOOR_OPEN = 30;
    static final float FIST = 6;
    static final int HESITATES = 20, FORGETS_YOU = 1200, WRONG_READING = 60;
    /** Who has struck a Black Emperor, and when: "<attacker>|<you>". */
    private static final Map<String, Long> STRUCK = new HashMap<>();
    /** Who has read a Black Emperor, and when they first did. */
    private static final Map<String, Long> READ = new HashMap<>();
    /** How long a sleep or a taunt was when it began, by player and kind. */
    private static final Map<UUID, int[]> HELD = new HashMap<>();

    /** How many seconds somebody has been near a Black Emperor of 6: "<them>|<you>". Over five: greedy, for as many seconds as it is above. */
    private static final Map<String, Integer> NEAR = new HashMap<>();
    /** Whom you have struck: they may strike you, whatever you weigh. "<you>|<them>", and when. */
    private static final Map<String, Long> YOU_STRUCK = new HashMap<>();

    private BlackEmperorPassives() {}

    static void init() {
        Spells.addCostScale(player -> BlackEmperorPathway.isBlackEmperor(player, BlackEmperorPathway.LAWYER) ? 1 - Math.min(.4f, .02f * Exploits.counts(player)) : 1);
        Suppression.addExemption(player -> BlackEmperorPathway.isBlackEmperor(player, BlackEmperorPathway.LAWYER) && Exploits.counts(player) >= 10);
        Fear.addDurationScale(one -> thickSkull(one) ? .5 : 1);
        Information.addMisreading(BlackEmperorPassives::noComment);
    }

    // ---------- 2 to 0: Entropy, Nobody rules me, a world of his own rules ----------

    /** Who fights with a Black Emperor, and since when: key "enemy|emperor". */
    private static final java.util.Map<String, Fight> FIGHTS = new java.util.HashMap<>();
    private static final int FIGHTS_FOR = 200;

    private static final class Fight {
        final LivingEntity them;
        long last;
        int seconds;

        Fight(LivingEntity them) { this.them = them; }
    }

    static void initHigher() {
        net.lukario.circleofinevitability.status.Parasite.addHostImmunity(BlackEmperorPassives::isUnruled);
        net.lukario.circleofinevitability.status.SoulPact.addEscape(BlackEmperorPassives::isUnruled);
        net.lukario.circleofinevitability.combat.Casts.addSecretive(one -> one instanceof LivingEntity living && isUnruled(living));
        net.lukario.circleofinevitability.combat.OwnTime.add(one -> BlackEmperorPathway.isBlackEmperor(one, BlackEmperorPathway.EMPEROR));
    }

    /** Nobody rules me: nothing possesses, commands or copies them, and no contract holds them. */
    static boolean isUnruled(LivingEntity you) { return BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.PRINCE); }

    /** The two have hurt each other within the last ten seconds. */
    static void fights(LivingEntity a, LivingEntity b) {
        fight(a, b);
        fight(b, a);
    }

    private static void fight(LivingEntity you, LivingEntity them) {
        if (!BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.DUKE)) return;
        FIGHTS.computeIfAbsent(them.getUUID() + "|" + you.getUUID(), key -> new Fight(them)).last = you.level().getGameTime();
    }

    /** They fight you: one of you has struck the other lately, or it is after you. */
    static boolean isInFight(LivingEntity you, LivingEntity them) {
        Fight fight = FIGHTS.get(them.getUUID() + "|" + you.getUUID());
        return fight != null && you.level().getGameTime() - fight.last < FIGHTS_FOR || them instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == you || you instanceof net.minecraft.world.entity.Mob mine && mine.getTarget() == them;
    }

    /** Every second: whoever fights you falls apart a little. */
    static void entropy(LivingEntity you, ServerLevel sl) {
        int sequence = BlackEmperorPathway.sequenceOf(you);
        if (sequence > BlackEmperorPathway.DUKE) return;
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), 48)) {
            if (!isInFight(you, one)) continue;
            Fight fight = FIGHTS.computeIfAbsent(one.getUUID() + "|" + you.getUUID(), key -> new Fight(one));
            fight.seconds++;
            if (fight.seconds % 2 == 0) EntropyMeter.add(you, one, 1);
            if (one.isAlive() && fight.seconds % (4 + sequence) == 0) DisorderMeter.add(you, one, 1);
        }
        if (sequence == 0 && you instanceof ServerPlayer player)
            for (LivingEntity one : Spells.livingAround(you, sl, you.position(), 64)) if (one != you && one != net.lukario.circleofinevitability.combat.LateImage.picture(you)
                    && !(one.isInvisible() && net.lukario.circleofinevitability.status.Construct.isBuilt(one))) net.lukario.circleofinevitability.combat.EntitySight.show(player, one, 25);
    }

    private static boolean thickSkull(LivingEntity one) {
        return BlackEmperorPathway.isBlackEmperor(one, BlackEmperorPathway.BARBARIAN);
    }

    /** What your own Disorder takes off a blow on you. */
    static float taken(LivingEntity you) { return 1 - Math.min(.4f, .02f * Exploits.counts(you)); }

    /** Commanding Presence: everybody does 5% less to you for each point of weight. */
    static float awes(LivingEntity you, LivingEntity attacker) {
        return BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.MENTOR) ? 1 - .05f * Standing.weight(you, attacker) : 1;
    }

    /** ...and at 3 points they never strike first. */
    static boolean dares(LivingEntity who, LivingEntity you) {
        if (you instanceof net.minecraft.world.entity.Mob) return true;                // else nobody could begin with one
        if (!BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.MENTOR) || Standing.weight(you, who) < 3) return true;
        Long struck = YOU_STRUCK.get(you.getUUID() + "|" + who.getUUID());
        return struck != null && you.level().getGameTime() - struck < KEEPS_PEACE;
    }

    /** A Black Emperor has struck somebody, or fights with them still. */
    static void struck(LivingEntity you, LivingEntity them) {
        if (BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.MENTOR)) YOU_STRUCK.put(you.getUUID() + "|" + them.getUUID(), you.level().getGameTime());
    }

    /** Fists like cannonballs: a bare hand, from Sequence 6. */
    static boolean isCannonball(LivingEntity you) {
        return you.getMainHandItem().isEmpty() && BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.BARON);
    }

    /** Corrosion: has been near them for too long. */
    static boolean isGreedy(LivingEntity who, LivingEntity you) { return NEAR.getOrDefault(who.getUUID() + "|" + you.getUUID(), 0) >= CORRODES_AFTER; }

    private static void corrodes(ServerPlayer you, ServerLevel sl) {
        java.util.List<LivingEntity> near = Spells.enemiesAround(you, sl, you.position(), CORRODES_WITHIN);
        String mine = "|" + you.getUUID();
        java.util.Set<String> here = new java.util.HashSet<>();
        for (LivingEntity one : near) {
            String key = one.getUUID() + mine;
            here.add(key);
            int seconds = NEAR.merge(key, 1, (a, b) -> Math.min(a + b, CORRODES_AFTER + GREEDY_FOR));
            if (seconds >= CORRODES_AFTER && one instanceof net.minecraft.world.entity.Mob mob) fightsOverThings(mob, near, you, sl);
            if (seconds >= CORRODES_AFTER && one.tickCount % 60 < 20) BlackEmperorFx.on(sl, BlackEmperorFx.run("greed", 30), one, .2, you);
        }
        NEAR.entrySet().removeIf(entry -> entry.getKey().endsWith(mine) && !here.contains(entry.getKey()) && entry.setValue(entry.getValue() - 1) <= 1);
    }

    /** Whatever lies on the ground: a greedy creature goes for it, and for whoever else wants it. */
    private static void fightsOverThings(net.minecraft.world.entity.Mob mob, java.util.List<LivingEntity> near, ServerPlayer you, ServerLevel sl) {
        if (Taunt.isTaunted(mob)) return;
        var thing = Spells.nearest(sl.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mob.getBoundingBox().inflate(8)), mob.position());
        if (thing == null) return;
        LivingEntity rival = Spells.nearest(near.stream().filter(one -> one != mob && one instanceof net.minecraft.world.entity.Mob && isGreedy(one, you)
                && one.distanceToSqr(thing) < 64).toList(), thing.position());
        if (rival != null) Taunt.apply(mob, rival, 60);
        else mob.getNavigation().moveTo(thing, 1.1);
    }

    /** Doors open by themselves before a Mentor, and shut again behind them. */
    static void doorsOpen(ServerPlayer you, ServerLevel sl) {
        if (you.isShiftKeyDown() || you.isSpectator() || you.getKnownMovement().horizontalDistanceSqr() < .002) return;
        Vec3 way = you.getKnownMovement().multiply(1, 0, 1).normalize();
        for (double far = .6; far <= 1.6; far += .5) {
            BlockPos pos = BlockPos.containing(you.position().add(way.scale(far)).add(0, .2, 0));
            BlockState state = sl.getBlockState(pos);
            if (!state.is(BlockTags.DOORS) || state.getValue(BlockStateProperties.OPEN) || !sl.mayInteract(you, pos)) continue;
            sl.setBlock(pos, state.setValue(BlockStateProperties.OPEN, true), 3);
            Spells.sound(sl, Vec3.atCenterOf(pos), SoundEvents.WOODEN_DOOR_OPEN, .6f, .8f);
            net.lukario.circleofinevitability.combat.Later.run(sl, DOOR_OPEN, () -> {
                BlockState now = sl.getBlockState(pos);
                if (now.is(BlockTags.DOORS) && now.getValue(BlockStateProperties.OPEN)) sl.setBlock(pos, now.setValue(BlockStateProperties.OPEN, false), 3);
            });
        }
    }

    /** What yours and theirs add to a blow of yours. */
    static float dealt(LivingEntity you, LivingEntity them) { return 1 + Math.min(.4f, .01f * (Exploits.counts(you) + DisorderMeter.of(them))); }

    /** Eloquence: whoever strikes at you for the first time hesitates for a second. True: that blow does not come. */
    static boolean hesitates(LivingEntity attacker, LivingEntity you, ServerLevel sl) {
        if (you instanceof net.minecraft.world.entity.Mob) return false;               // it says so out loud instead (BlackEmperorMobs)
        Long last = STRUCK.put(attacker.getUUID() + "|" + you.getUUID(), sl.getGameTime());
        if (last != null && sl.getGameTime() - last < FORGETS_YOU) return false;
        Root.applyOwned(attacker, "black_emperor_eloquence", HESITATES, EnumSet.of(RootRestriction.ATTACK));
        return true;
    }

    /** No Comment: the first time anybody reads you, by whatever power, there is nothing to read. */
    private static boolean noComment(net.minecraft.world.entity.Entity reader, net.minecraft.world.entity.Entity target) {
        if (!(target instanceof LivingEntity you) || reader == null || !BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.LAWYER)
                || reader instanceof LivingEntity one && Spells.isFriend(you, one)) return false;
        long now = you.level().getGameTime();
        Long first = READ.get(reader.getUUID() + "|" + you.getUUID());
        if (first == null || now - first > 20 * 300) READ.put(reader.getUUID() + "|" + you.getUUID(), first = now);
        return now - first < WRONG_READING;
    }

    static void second(ServerPlayer you, ServerLevel sl) {
        boolean one = BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.LAWYER), strong = BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.BARBARIAN);
        Physique.keep(you, Attributes.MAX_HEALTH, Physique.id("black_emperor_body"), 4, AttributeModifier.Operation.ADD_VALUE, strong);
        Physique.keep(you, Attributes.ATTACK_DAMAGE, Physique.id("black_emperor_blows"), .15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, strong);
        Physique.keep(you, Attributes.KNOCKBACK_RESISTANCE, Physique.id("black_emperor_footing"), .5, AttributeModifier.Operation.ADD_VALUE, strong);
        boolean baron = BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.BARON), mentor = BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.MENTOR);
        Physique.keep(you, Attributes.MAX_HEALTH, Physique.id("black_emperor_baron"), 4, AttributeModifier.Operation.ADD_VALUE, baron);
        Physique.keep(you, Attributes.STEP_HEIGHT, Physique.id("black_emperor_stairs"), .5, AttributeModifier.Operation.ADD_VALUE, mentor);
        if (baron) corrodes(you, sl);
        int mine = DisorderMeter.of(you), entropy = EntropyMeter.of(you);
        if (one && mine > 0) HudCounter.show(you, "black_emperor_disorder", "ability_menus/black_emperor/disorder", "Disorder", mine, DisorderMeter.MAX, mine >= 15 ? 0xD8503C : 0xD8B45A);
        else HudCounter.hide(you, "black_emperor_disorder");
        if (!one) return;
        int rotting = 0;
        for (DisorderMeter.State state : DisorderMeter.STATES.values())
            if (state.entropy >= 50 && state.who.level() == sl && state.who.isAlive() && state.who.distanceToSqr(you) <= 48 * 48 && Spells.isEnemy(you, state.who)) rotting++;
        double more = Math.min(.8, .04 * Exploits.counts(you)) + .1 * rotting;
        if (more > 0) Spells.giveSpirituality(you, (float) (Spells.spiritualityRegenOf(you) * 20 * more));
        if (BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.BRIBER)) wish(you, sl);
    }

    /** An eye for wishes: look at somebody with a gift in your other hand, or while sneaking, and you see what they would like. */
    private static void wish(ServerPlayer you, ServerLevel sl) {
        if (you.getOffhandItem().isEmpty() && !you.isShiftKeyDown()) return;
        LivingEntity one = Spells.aimLiving(you, sl, 24, false, other -> Spells.canBeChosen(you, other));
        Wishes.Wish wish = one == null || Information.blocked(you, one) ? null : Wishes.of(one);
        if (wish == null) return;
        if (!Bribes.has(one, you, null) && Loopholes.count(one) == 0) BlackEmperorFx.onFor(you, BlackEmperorFx.still("wish", 0, 24), one, .1);
        you.sendOverlayMessage(Component.literal(one.getName().getString() + " would like: " + wish.text()));
    }

    /** Thick skull: sleep and taunts are over at half time. */
    static void tick(ServerPlayer you) {
        if (!thickSkull(you)) return;
        int sleep = Slumber.isAsleep(you) ? Slumber.ticksLeft(you) : 0, taunt = Taunt.isTaunted(you) ? Taunt.ticksLeft(you) : 0;
        if (sleep == 0 && taunt == 0) {
            HELD.remove(you.getUUID());
            return;
        }
        int[] whole = HELD.computeIfAbsent(you.getUUID(), id -> new int[2]);
        whole[0] = sleep == 0 ? 0 : Math.max(whole[0], sleep);
        whole[1] = taunt == 0 ? 0 : Math.max(whole[1], taunt);
        if (sleep > 0 && sleep <= whole[0] / 2) Slumber.wake(you);
        if (taunt > 0 && taunt <= whole[1] / 2) Taunt.remove(you);
    }

    static void sweep(long now) {
        FIGHTS.values().removeIf(fight -> now - fight.last > FIGHTS_FOR && !(fight.them instanceof net.minecraft.world.entity.Mob mob && mob.isAlive() && mob.getTarget() != null) || fight.them.isRemoved());
        STRUCK.values().removeIf(at -> now - at > FORGETS_YOU);
        YOU_STRUCK.values().removeIf(at -> now - at > KEEPS_PEACE);
        READ.values().removeIf(at -> now - at > 20 * 300);
    }

    static void stops() {
        FIGHTS.clear();
        STRUCK.clear();
        YOU_STRUCK.clear();
        NEAR.clear();
        READ.clear();
        HELD.clear();
    }
}
