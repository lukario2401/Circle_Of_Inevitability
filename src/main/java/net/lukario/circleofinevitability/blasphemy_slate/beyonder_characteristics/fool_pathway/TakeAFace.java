package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.FalseName;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.LentForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Take a Face: whoever you have looked at for three seconds is in your list for good, and you can look like them (combat/Guise). Your face is a Lie.
 *
 *   TakeAFace.faces(player)            // the list, the last one learnt first
 *   TakeAFace.pick(player, title, everything, (you, look) -> ...)      // lets somebody pick one of them: for everything that gives, wears or shows a face
 *
 * What a creature can do is one line in GIFTS: gift("id", from which Sequence, which kinds, what it gives).
 */
final class TakeAFace {

    static final String FACES = "fool_faces";
    static final int KEEPS = 128, LOOKS = FacesFx.LEARNT + 5, FORM_PRICE = 3, FORM_TICKS = 600, STRUCK = 600, STEP = 5;
    static final double REACH = 16;
    private static final List<String> NAMES = List.of("Ada", "Klaas", "Merle", "Otis", "Pim", "Rosa", "Theo", "Ulla", "Vera", "Wilm", "Edda", "Hugo", "Ines", "Jost", "Lene", "Nils");

    interface Chosen { void picks(ServerPlayer you, Guise.Look look); }

    // ---------- what a creature can do ----------

    /** Every half second while you wear it. */
    interface Does { void does(ServerPlayer you, ServerLevel sl); }
    record Gift(String id, int from, String says, Predicate<EntityType<?>> of, Does does) {}
    static final List<Gift> GIFTS = new ArrayList<>();

    private static final Set<EntityType<?>> NOSES = Set.of(EntityTypes.WOLF, EntityTypes.FOX, EntityTypes.PIG, EntityTypes.HOGLIN, EntityTypes.POLAR_BEAR, EntityTypes.SNIFFER, EntityTypes.CAT, EntityTypes.OCELOT);
    private static final Set<EntityType<?>> SOFT = Set.of(EntityTypes.CAT, EntityTypes.OCELOT, EntityTypes.CHICKEN, EntityTypes.PARROT, EntityTypes.GOAT, EntityTypes.FOX, EntityTypes.IRON_GOLEM, EntityTypes.SNOW_GOLEM, EntityTypes.MAGMA_CUBE);
    private static final Set<EntityType<?>> RUNS = Set.of(EntityTypes.HORSE, EntityTypes.DONKEY, EntityTypes.MULE, EntityTypes.SKELETON_HORSE, EntityTypes.ZOMBIE_HORSE, EntityTypes.CAMEL, EntityTypes.OCELOT, EntityTypes.WOLF);
    private static final Set<EntityType<?>> LEAPS = Set.of(EntityTypes.GOAT, EntityTypes.RABBIT, EntityTypes.FROG, EntityTypes.HORSE, EntityTypes.SLIME, EntityTypes.MAGMA_CUBE);
    private static final Set<EntityType<?>> FLIES = Set.of(EntityTypes.PHANTOM, EntityTypes.PARROT, EntityTypes.BAT, EntityTypes.BEE, EntityTypes.ALLAY, EntityTypes.VEX, EntityTypes.BLAZE, EntityTypes.GHAST, EntityTypes.HAPPY_GHAST);
    private static final Set<EntityType<?>> STRONG = Set.of(EntityTypes.IRON_GOLEM, EntityTypes.RAVAGER, EntityTypes.HOGLIN, EntityTypes.ZOGLIN, EntityTypes.POLAR_BEAR, EntityTypes.WARDEN, EntityTypes.PANDA);

    static {
        gift("nose", 4, "You smell every creature within 16 blocks, through walls.", NOSES::contains, (you, sl) -> { if (you.tickCount % 20 == 0) for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(16), one -> one != you && one.isAlive() && !Guise.isFace(one))) EntitySight.show(you, one, 25); });
        gift("paws", 4, "You fall like a cat.", SOFT::contains, (you, sl) -> you.fallDistance = 0);
        gift("legs", 4, "You run like a horse.", RUNS::contains, (you, sl) -> has(you, MobEffects.SPEED, 1));
        gift("leap", 4, "You jump twice as high.", LEAPS::contains, (you, sl) -> has(you, MobEffects.JUMP_BOOST, 1));
        gift("night", 4, "You see in the dark.", type -> type == EntityTypes.CAT || type == EntityTypes.OCELOT || type == EntityTypes.BAT || type == EntityTypes.PHANTOM || type == EntityTypes.ENDERMAN, (you, sl) -> you.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, false, false)));
        gift("gills", 3, "You breathe water and swim like a fish.", type -> type.getCategory() == MobCategory.WATER_CREATURE || type.getCategory() == MobCategory.WATER_AMBIENT || type.getCategory() == MobCategory.UNDERGROUND_WATER_CREATURE || type == EntityTypes.AXOLOTL || type == EntityTypes.DROWNED || type == EntityTypes.TURTLE || type == EntityTypes.GUARDIAN || type == EntityTypes.ELDER_GUARDIAN || type == EntityTypes.FROG, (you, sl) -> {
            has(you, MobEffects.WATER_BREATHING, 0);
            if (you.isInWater()) has(you, MobEffects.DOLPHINS_GRACE, 0);
        });
        gift("wings", 3, "You fly.", FLIES::contains, (you, sl) -> Flight.grant(you, 25));
        gift("ember", 3, "No fire burns you.", EntityType::fireImmune, (you, sl) -> has(you, MobEffects.FIRE_RESISTANCE, 0));
        gift("feet", 3, "You climb walls.", type -> type == EntityTypes.SPIDER || type == EntityTypes.CAVE_SPIDER, (you, sl) -> {});
        gift("arms", 3, "You take a fifth less damage and strike harder.", STRONG::contains, (you, sl) -> {
            has(you, MobEffects.RESISTANCE, 0);
            has(you, MobEffects.STRENGTH, 0);
        });
    }

    private static void gift(String id, int from, String says, Predicate<EntityType<?>> of, Does does) { GIFTS.add(new Gift(id, from, says, of, does)); }

    private static void has(LivingEntity you, Holder<MobEffect> effect, int level) { Spells.keepEffect(you, effect, level, 25); }

    static boolean gifted(LivingEntity you, String id) {
        EntityType<?> type = WEARS.contains(you.getUUID()) && Guise.of(you) instanceof Guise.Look look ? look.type() : null;
        if (type == null) return false;
        for (Gift gift : GIFTS) if (gift.id.equals(id) && gift.of.test(type) && FoolPathway.sequenceOf(you) <= gift.from) return true;
        return false;
    }

    // ---------- the list ----------

    /** Whom somebody looks at, and since when. */
    private static final class Look {
        UUID at;
        int since;
        boolean shown;
    }

    private static final Map<UUID, Look> LOOKING = new HashMap<>();
    /** Whose face is their own false one, taken with this ability. */
    private static final Set<UUID> WEARS = new HashSet<>();
    private static final Map<UUID, Lies.Lie> LIES = new HashMap<>();

    static {
        // somebody who looks like a friend of theirs is spared by what they do, as long as they have not been struck
        Spells.addAllyCheck(TakeAFace::looksLikeAFriend);
    }

    private TakeAFace() {}

    static void init() {}

    private static boolean asking;

    private static boolean looksLikeAFriend(LivingEntity caster, LivingEntity other) {
        if (FoolPathway.isFool(caster, 6) || FoolMatchups.knowsYou(caster)) return false;                                                 // whoever is of this Pathway knows everybody
        if (asking || !Config.foolFacesFoolPlayers || other == caster || WEARS.isEmpty() || !WEARS.contains(other.getUUID()) || Provoked.within(caster, other, STRUCK) || caster.level().getServer() == null) return false;
        if (!(Guise.of(other) instanceof Guise.Look look) || !(look.person() instanceof UUID person) || !(caster.level().getServer().getPlayerList().getPlayer(person) instanceof ServerPlayer friend) || friend == caster || friend == other) return false;
        asking = true;                                                                                   // the friend may look like somebody else as well
        try {
            return Spells.isFriend(caster, friend);
        } finally {
            asking = false;
        }
    }

    private static ListTag kept(Player you) { return Kept.of(you).getListOrEmpty(FACES); }

    static List<Guise.Look> faces(Player you) {
        List<Guise.Look> all = new ArrayList<>();
        ListTag kept = kept(you);
        for (int i = kept.size() - 1; i >= 0; i--) if (Guise.Look.load(kept.getCompoundOrEmpty(i)) instanceof Guise.Look look) all.add(look);
        return all;
    }

    static boolean knows(Player you, String key) {
        ListTag kept = kept(you);
        for (int i = 0; i < kept.size(); i++) if (kept.getCompoundOrEmpty(i).getStringOr("key", "").equals(key)) return true;
        return false;
    }

    /** For good. Somebody known already is brought up to date. */
    static void learns(Player you, Guise.Look look) {
        ListTag kept = kept(you).copy();
        for (int i = kept.size() - 1; i >= 0; i--) if (kept.getCompoundOrEmpty(i).getStringOr("key", "").equals(look.key())) kept.remove(i);
        while (kept.size() >= KEEPS) kept.remove(0);
        kept.add(look.save());
        Kept.of(you).put(FACES, kept);
    }

    static void forgets(Player you, String key) {
        ListTag kept = kept(you).copy();
        for (int i = kept.size() - 1; i >= 0; i--) if (kept.getCompoundOrEmpty(i).getStringOr("key", "").equals(key)) kept.remove(i);
        Kept.of(you).put(FACES, kept);
    }

    /** Three seconds of looking at somebody new. */
    static void looks(ServerPlayer you, ServerLevel sl) {
        if (you.tickCount % STEP != 0 || FoolPathway.sequenceOf(you) > 6) return;
        LivingEntity one = Spells.aimLiving(you, sl, REACH, false, who -> who != you && !Guise.isFace(who));
        Look look = LOOKING.computeIfAbsent(you.getUUID(), id -> new Look());
        if (one == null || !one.getUUID().equals(look.at)) {
            if (look.shown && look.at != null && sl.getEntity(look.at) instanceof LivingEntity before) Eyes.only(you).clear(before, FoolPathway.tag("learns", you));
            look.at = one == null ? null : one.getUUID();
            look.since = 0;
            look.shown = false;
            return;
        }
        look.since += STEP;
        if (look.since == STEP) {
            Guise.Look sees = Guise.Look.of(one);
            if (sees == null || knows(you, sees.key())) look.since = LOOKS + STEP;                       // you know this one
            else {
                look.shown = true;
                FacesFx.learns(Eyes.only(you), one, you, FoolPathway.tag("learns", you));
            }
        } else if (look.since == LOOKS && Guise.Look.of(one) instanceof Guise.Look sees) {
            look.shown = false;
            learns(you, sees);
            you.sendOverlayMessage(Component.literal("You will never forget this face: " + sees.name()));
        }
    }

    // ---------- choosing ----------

    /** What somebody of this Sequence can look like. */
    static boolean can(LivingEntity you, Guise.Look look) { return why(you, look) == null; }

    /** Why not, or null. */
    static @Nullable String why(LivingEntity you, Guise.Look look) {
        int sequence = FoolPathway.sequenceOf(you);
        if (look.kind() == Guise.Kind.THING) return sequence <= 1 ? null : "From Sequence 1 on: something that never lived";
        if (look.person() != null) return Config.foolFacesFoolPlayers ? null : "On this server nobody can look like another player";
        EntityType<?> type = look.type();
        if (type == null || sequence <= 3) return null;
        float high = type.getHeight(), wide = type.getWidth();
        if (high >= 1.3f && high <= 2.3f && wide <= .8f) return null;
        return sequence <= 4 && high >= .5f && high <= 3 && wide <= 1.7f ? null : sequence > 4 && high >= .5f && high <= 3 && wide <= 1.7f ? "From Sequence 4 on: any beast about your size" : "From Sequence 3 on: any creature at all";
    }

    static void choose(ServerPlayer player) {
        pick(player, "Whose face?", false, (you, look) -> {
            Kept.of(you).put("fool_face", look.save());
            off(you, true);
            FoolPathway.fire(you, "take_a_face");
        });
    }

    /** 'everything': whatever their Sequence allows for themselves does not count (a face for a puppet has no such limits). */
    static void pick(ServerPlayer player, String title, boolean everything, Chosen then) {
        List<Guise.Look> all = faces(player);
        int sequence = FoolPathway.sequenceOf(player);
        AbilityList list = AbilityList.create("fool_faces").title(title).hint("Look at somebody for three seconds to remember them. A right click forgets");
        list.row(FoolPathway.icon("take_a_face"), "Somebody who doesn't exist", "").description("A person you have just made up. Whoever hunts you has lost you.");
        if (sequence <= 1) list.row(FoolPathway.icon("take_a_face"), "What you are looking at", "").description("A thing that never lived: a statue, a door, a stone.");
        int first = sequence <= 1 ? 2 : 1;
        // a wish: the Mythical Form of somebody else's Pathway
        List<String> forms = everything || sequence > 2 ? List.of() : LentForm.pathways();
        for (Guise.Look look : all) {
            String no = everything ? null : why(player, look);
            list.row(FoolPathway.icon("take_a_face"), look.name(), look.kind() == Guise.Kind.PERSON ? "player" : look.kind() == Guise.Kind.THING ? "thing" : "").description(no == null ? says(sequence, look) : no).locked(no != null);
        }
        for (String pathway : forms) list.row(FoolPathway.icon("mythical_form"), "The Mythical Form of " + pathway, FORM_PRICE + " Wishes").description("For 30 seconds. You hold " + Wishes.of(player) + (Wishes.of(player) == 1 ? " Wish." : " Wishes."));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            int n = picks.getFirst();
            if (n == 0) then.picks(you, Guise.Look.nobody(NAMES.get(you.getRandom().nextInt(NAMES.size()))));
            else if (n < first) {
                Guise.Look thing = thing(you);
                if (thing == null) FoolPathway.refuse(you, "Look at a block");
                else then.picks(you, thing);
            } else if (n - first < all.size()) then.picks(you, all.get(n - first));
            else if (n - first - all.size() < forms.size()) form(you, forms.get(n - first - all.size()));
        }).onAltPick((you, n) -> {
            if (n < first || n - first >= all.size()) return;
            forgets(you, all.get(n - first).key());
            pick(you, title, everything, then);
        }).open(player);
    }

    /** From Sequence 2 on, for 3 Wishes: the Mythical Form of another Pathway, for 30 seconds (status/LentForm). */
    static boolean form(ServerPlayer you, String pathway) {
        if (FoolPathway.sequenceOf(you) > 2) return false;
        if (LentForm.is(you) || GiantForm.isGiant(you) || Form.current(you) != null) {
            FoolPathway.refuse(you, "You have changed your form already");
            return false;
        }
        if (!you.isCreative() && Wishes.of(you) < FORM_PRICE) {
            FoolPathway.refuse(you, "That costs " + FORM_PRICE + " Wishes, and you have earned " + Wishes.of(you));
            return false;
        }
        off(you, true);
        NoFace.ends(you);
        Bookmark.grows(you, false);
        if (!LentForm.lend(you, pathway, FORM_TICKS)) {
            FoolPathway.refuse(you, "You cannot take that form now");
            return false;
        }
        Wishes.pays(you, FORM_PRICE);
        FacesFx.changes(Eyes.all((ServerLevel) you.level()), you);
        return true;
    }

    private static Guise.@Nullable Look thing(ServerPlayer you) {
        if (!(you.pick(8, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return null;
        BlockState state = you.level().getBlockState(hit.getBlockPos());
        Guise.Look look = Guise.Look.of(state);
        learns(you, look);
        return look;
    }

    private static String says(int sequence, Guise.Look look) {
        if (look.kind() == Guise.Kind.THING) return "As long as you don't move, nobody looks twice.";
        if (look.person() != null) return "Their name is above your head. Their friends see a friend until you strike.";
        EntityType<?> type = look.type();
        StringBuilder says = new StringBuilder(type == null ? "Nobody knows them." : benefit(type));
        if (type != null) for (Gift gift : GIFTS) if (gift.of.test(type) && sequence <= gift.from) says.append(' ').append(gift.says);
        return says.toString();
    }

    private static String benefit(EntityType<?> type) {
        if (raider(type)) return "The doors of a mansion are open to you, and a raid walks around you. Monsters walk past.";
        if (piglin(type)) return "Nobody asks you for gold.";
        if (villager(type)) return "Golems protect you, and the neighbours ask you for a neighbour's price.";
        return type.getCategory() == MobCategory.MONSTER ? "Monsters walk past you." : "Nobody looks twice at a beast.";
    }

    static boolean raider(EntityType<?> type) { return type.builtInRegistryHolder().is(net.minecraft.tags.EntityTypeTags.RAIDERS); }
    static boolean piglin(EntityType<?> type) { return type == EntityTypes.PIGLIN || type == EntityTypes.PIGLIN_BRUTE; }
    static boolean villager(EntityType<?> type) { return type == EntityTypes.VILLAGER || type == EntityTypes.WANDERING_TRADER; }

    // ---------- putting it on ----------

    static boolean wears(LivingEntity you) { return WEARS.contains(you.getUUID()) && Guise.of(you) != null; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (wears(player)) {
            off(player, false);
            return AbilityWheel.Result.FREE;
        }
        Guise.Look look = Guise.Look.load(Kept.of(player).getCompoundOrEmpty("fool_face"));
        if (look == null) look = Guise.Look.nobody(NAMES.get(player.getRandom().nextInt(NAMES.size())));
        String no = why(player, look);
        if (no != null) return FoolPathway.refuse(player, no);
        puts(player, sl, look);
        return AbilityWheel.Result.DONE;
    }

    static void puts(LivingEntity you, ServerLevel sl, Guise.Look look) {
        Bookmark.grows(you, false);
        NoFace.ends(you);
        FacesFx.changes(Eyes.all(sl), you);
        Later.run(sl, FacesFx.FACE_CHANGED, () -> {
            if (!you.isAlive() || you.level() != sl || !Guise.wear(you, look)) return;
            WEARS.add(you.getUUID());
            if (LIES.remove(you.getUUID()) instanceof Lies.Lie old) old.end();
            LIES.put(you.getUUID(), Lies.of(you, you, "face").free().lasts(Integer.MAX_VALUE).every(Lies::harmless).onEnd(lie -> { if (LIES.remove(you.getUUID(), lie)) off(you, false); }).put());
            if (look.kind() != Guise.Kind.THING && you instanceof ServerPlayer player) FalseName.show(player, look.name(), Integer.MAX_VALUE);
            // whoever hunts you has lost you
            if (look.isNobody() || look.kind() == Guise.Kind.THING || FoolPathway.sequenceOf(you) == 0) for (Mob mob : LoseTrack.chasing(you, 48)) {
                LoseTrack.forget(mob, you);
                Forgotten.apply(mob, you, 200);
            }
        });
    }

    /** Your own face again. */
    static void off(LivingEntity you, boolean quietly) {
        if (!WEARS.remove(you.getUUID())) return;
        if (LIES.remove(you.getUUID()) instanceof Lies.Lie lie) lie.end();
        Guise.takeOff(you);
        if (you instanceof ServerPlayer player) FalseName.clear(player);
        if (!quietly && you.level() instanceof ServerLevel sl) FacesFx.faceFalls(Eyes.all(sl), you);
    }

    // ---------- what it is good for ----------

    static void tick(ServerPlayer you, ServerLevel sl) {
        looks(you, sl);
        if (!WEARS.contains(you.getUUID())) return;
        Guise.Look look = Guise.of(you);
        if (look == null) {                                                                              // struck out of your face
            off(you, false);
            return;
        }
        EntityType<?> type = look.type();
        if (type != null && gifted(you, "feet") && you.horizontalCollision && !you.onGround()) {
            you.setDeltaMovement(you.getDeltaMovement().x, .2, you.getDeltaMovement().z);
            you.hurtMarked = true;
            you.fallDistance = 0;
        }
        if (you.tickCount % 10 != 0) return;
        int sequence = FoolPathway.sequenceOf(you);
        if (type == null) return;
        for (Gift gift : GIFTS) if (sequence <= gift.from && gift.of.test(type)) gift.does.does(you, sl);
        if (villager(type)) has(you, MobEffects.HERO_OF_THE_VILLAGE, 0);
        if (piglin(type)) for (Mob mob : sl.getEntitiesOfClass(Mob.class, you.getBoundingBox().inflate(24), one -> piglin(one.getType()) || one.getType() == EntityTypes.HOGLIN)) if (!Provoked.within(mob, you, STRUCK)) LoseTrack.ignore(mob, you, 30, 0);
        if (villager(type) && sequence <= 5 && you.getLastHurtByMob() instanceof Mob by && by.isAlive() && you.tickCount - you.getLastHurtByMobTimestamp() < 100)
            for (Mob golem : sl.getEntitiesOfClass(Mob.class, you.getBoundingBox().inflate(24), one -> one.getType() == EntityTypes.IRON_GOLEM && one != by && one.getTarget() == null)) golem.setTarget(by);
    }

    /** This creature lets you pass, for the face you wear. */
    static boolean passes(LivingEntity you, LivingEntity mob) {
        if (WEARS.isEmpty() || !WEARS.contains(you.getUUID()) || Spells.isBoss(mob) || Provoked.within(mob, you, STRUCK) || mob.getType() == EntityTypes.WARDEN || FoolMatchups.knowsYou(mob)) return false;
        Guise.Look look = Guise.of(you);
        if (look == null) return false;
        int sequence = FoolPathway.sequenceOf(you);
        if (sequence > 5 && (mob.is(FiveEyes.INSTINCT) || mob.is(FiveEyes.MACHINES) || mob instanceof TamableAnimal)) return false;             // they notice how you move
        if (look.kind() == Guise.Kind.THING) return true;
        if (look.person() instanceof UUID person) return mob instanceof TamableAnimal pet && pet.getOwnerReference() != null && pet.getOwnerReference().getUUID().equals(person);
        EntityType<?> type = look.type();
        if (type == null) return false;
        if (raider(mob.getType())) return raider(type) || type == mob.getType();
        if (piglin(mob.getType())) return piglin(type);
        if (mob.getType() == EntityTypes.IRON_GOLEM || mob.getType() == EntityTypes.SNOW_GOLEM) return type.getCategory() != MobCategory.MONSTER;
        return type == mob.getType() || type.getCategory() == MobCategory.MONSTER && mob.getType().getCategory() == MobCategory.MONSTER;
    }

    /** Sequence 0: what belongs to the one you look like is yours: a pet sits down and gets up for you, a bed is your bed. */
    static boolean isYours(ServerPlayer you, Entity target) {
        if (FoolPathway.sequenceOf(you) > 0 || !wears(you) || !(target instanceof TamableAnimal pet) || Guise.of(you).person() == null || pet.getOwnerReference() == null || !pet.getOwnerReference().getUUID().equals(Guise.of(you).person())) return false;
        pet.setOrderedToSit(!pet.isOrderedToSit());
        pet.setTarget(null);
        return true;
    }

    /** You sleep in the bed of the one you look like: you wake up where they would. */
    static boolean sleeps(ServerPlayer you, BlockPos bed) {
        if (FoolPathway.sequenceOf(you) > 0 || !wears(you) || !(Guise.of(you).person() instanceof UUID person) || !(you.level().getServer().getPlayerList().getPlayer(person) instanceof ServerPlayer other)) return false;
        var theirs = other.getRespawnConfig();
        if (theirs == null || !theirs.respawnData().pos().closerThan(bed, 2)) return false;
        you.setRespawnPosition(theirs, true);
        return true;
    }

    static void forget(LivingEntity who) {
        off(who, true);
        LOOKING.remove(who.getUUID());
    }

    static void stops() {
        LOOKING.clear();
        WEARS.clear();
        LIES.clear();
    }

    /** A creature of this Pathway wears one. */
    static void mobWears(Mob mob, ServerLevel sl, Guise.Look look) { puts(mob, sl, look); }
}
