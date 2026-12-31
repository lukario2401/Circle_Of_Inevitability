package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.MysteriesFx.Wish;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Unbroken;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.Asked;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Make a Wish: what you have earned (Wishes) becomes a miracle for yourself. One more wish: a value in MysteriesFx.Wish (its words, its price, its icon) and one line in
 * the static block: what it says, whether it can be now, what happens, and how it twists.
 */
final class MakeAWish {

    static final int TWISTS_FROM = 3, SMALL = 1200, NO_GODS = 600, MORE = 400, SAID_WITHIN = 200;
    static final float TWISTS = 1 / 3f;
    static double unbroken = 32, small = 24, noGods = 32;
    private static final Identifier TINY = Physique.id("fool_smaller");

    /** One wish, as it is made: 'limited' is half as strong and never twists. */
    record Made(ServerPlayer you, ServerLevel sl, boolean limited) {
        int half(int ticks) { return limited ? ticks / 2 : ticks; }
        double half(double blocks) { return limited ? blocks / 2 : blocks; }
    }
    interface Does { void does(Made made); }
    /** Why it cannot be, or null. */
    interface Lacks { @Nullable String why(ServerPlayer you, ServerLevel sl); }
    record Is(String says, String twists, Lacks lacks, Does does, @Nullable Does twist) {}
    static final Map<Wish, Is> WISHES = new EnumMap<>(Wish.class);

    /** Somebody big who is small now. */
    private static final Until SMALLED = new Until();
    /** Stronger than they are, and weaker afterwards. */
    private static final Until STRONGER = new Until(), WEAKER = new Until();

    private record NoGods(ServerLevel sl, Vec3 at, double radius, long until) {}
    private static final List<NoGods> GODLESS = new ArrayList<>();

    static {
        wish(Wish.THERE, "You are at the place you have chosen, with everybody who holds your hand.", "", (you, sl) -> place(you) == null ? "Choose a place first" : null, MakeAWish::isThere, null);
        wish(Wish.WELL, "Full health, and everything bad that sticks to you is gone.", "", null, made -> {
            LivingEntity you = made.you;
            Healing.apply(you, made.limited ? you.getMaxHealth() / 2 : you.getMaxHealth());
            Spells.cleanse(you);
            for (var bad : Spells.harmfulEffects(you)) you.removeEffect(bad.getEffect());
            net.lukario.circleofinevitability.root.Root.remove(you);
            Bleeding.remove(you);
            Misfortune.clear(you);
            you.clearFire();
            MysteriesFx.well(Eyes.all(made.sl), you);
        }, null);
        wish(Wish.UNSAID, "The last ability, curse or prophecy of the enemy you look at never happened, if it was in the last 10 seconds.", "", (you, sl) -> {
            LivingEntity enemy = Spells.aimEnemy(you, sl, 48);
            return enemy == null ? "Look at an enemy" : said(enemy, sl) < 0 ? "It has said nothing in the last 10 seconds" : null;
        }, MakeAWish::unsaid, null);
        wish(Wish.UNBROKEN, "Everything within 32 blocks that others broke, blew up or burned down in the last Minecraft day stands again.", "", null, made -> {
            int[] looks = {0};
            int stands = Unbroken.mend(made.sl, made.you.position(), made.half(unbroken), 24000, by -> by == null || !by.equals(made.you.getUUID()) && !Friends.entries(made.you).stream().anyMatch(friend -> friend.id().equals(by)),
                    (pos, was) -> { if (looks[0]++ < 60) MysteriesFx.mended(Eyes.all(made.sl), pos); });
            MysteriesFx.mendedSound(Eyes.all(made.sl), made.you.position());
            made.you.sendOverlayMessage(Component.literal(stands == 0 ? "Nothing here was ever broken" : stands + " blocks were never broken"));
        }, null);
        wish(Wish.NOT_ALONE, "Every friend who says yes is here.", "A stranger comes along.", (you, sl) -> friends(you).isEmpty() ? "None of your friends is in this world" : null, made -> {
            int[] left = {made.limited ? (friends(made.you).size() + 1) / 2 : Integer.MAX_VALUE};
            for (ServerPlayer friend : friends(made.you)) Asked.of("fool_not_alone", 600).option(FoolPathway.icon("wish_not_alone"), "Yes", "You are there at once", one -> {
                if (left[0]-- > 0 && made.you.isAlive()) comes(made.you, one);
            }).option(FoolPathway.icon("go_unseen"), "No", "You stay where you are", one -> {}).ask(friend, made.you.getDisplayName().copy().append(" wishes that they were not alone. Do you come?"));
        }, made -> {
            Mob stranger = EntityTypes.VINDICATOR.create(made.sl, EntitySpawnReason.EVENT);
            Vec3 at = Teleport.standNear(made.you, made.sl, made.you.position().subtract(Spells.flatLook(made.you).scale(4)), 4);
            if (stranger == null || at == null) return;
            stranger.snapTo(at.x, at.y, at.z, made.you.getYRot(), 0);
            stranger.setCustomName(Component.literal("A stranger"));
            stranger.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_AXE));
            made.sl.addFreshEntity(stranger);
            MysteriesFx.friendComes(Eyes.all(made.sl), stranger);
            stranger.setTarget(made.you);
        });
        wish(Wish.SMALLER, "For a minute everything big within 24 blocks is a quarter as big, and so are its blows.", "Now there are two of it.", (you, sl) -> big(you, sl).isEmpty() ? "Nothing here is big" : null, made -> {
            for (LivingEntity one : big(made.you, made.sl)) shrinks(one, made.half(SMALL));
        }, made -> {
            LivingEntity one = Spells.nearest(big(made.you, made.sl), made.you.position());
            if (!(one instanceof Mob mob) || Spells.isBoss(mob) || !(mob.getType().create(made.sl, EntitySpawnReason.EVENT) instanceof Mob other)) return;
            other.snapTo(mob.getX() + 1, mob.getY(), mob.getZ(), mob.getYRot(), 0);
            made.sl.addFreshEntity(other);
            other.setHealth(Math.min(other.getMaxHealth(), mob.getHealth()));
            shrinks(other, SMALL);
            other.setTarget(mob.getTarget());
        });
        wish(Wish.NO_GODS, "For 30 seconds nothing above Sequence 5 works within 32 blocks, and that goes for you too.", "It lasts twice as long.", null, made -> noGods(made.sl, made.you.position(), made.half(noGods), made.half(NO_GODS)),
                made -> noGods(made.sl, made.you.position(), noGods, NO_GODS * 2));
        wish(Wish.MORE, "For 20 seconds you have the strength of the next Sequence.", "Afterwards you are weaker than you were.", null, made -> {
            int ticks = made.half(MORE);
            STRONGER.set(made.you, ticks);
            MysteriesFx.more(Eyes.all(made.sl), made.you, ticks, FoolPathway.tag("more", made.you));
        }, made -> Later.run(made.sl, MORE, () -> WEAKER.set(made.you, MORE)));
        wish(Wish.CITY, "Streets, houses, lamps, a well and a clock tower rise around you. They stay.", "The city belongs to somebody.", (you, sl) -> City.why(you, sl, you.position()),
                made -> City.rises(made.you, made.sl, made.you.position(), made.limited), made -> City.belongs(made.you, made.sl, made.you.position()));
        AbilityWheel.addRefusal((player, entry) -> entry.sequence() < 5 && godless(player) ? "There are no gods here. Nothing above Sequence 5 works" : null);
        MobCasting.addFizzle((mob, ability, target, sl) -> ability.sequence() < 5 && godless(mob));
        Silence.addStop((player, key) -> godless(player) && PathwayAbilities.of(SoulCore.getPathway(player)).stream().anyMatch(one -> one.key() == key && one.sequence() < 5));
    }

    private MakeAWish() {}

    static void init() {}

    private static void wish(Wish wish, String says, String twists, @Nullable Lacks lacks, Does does, @Nullable Does twist) { WISHES.put(wish, new Is(says, twists, lacks == null ? (you, sl) -> null : lacks, does, twist)); }

    // ---------- choosing ----------

    /** What it costs you: 1 less from Sequence 1 on, but at least 1. */
    static int price(LivingEntity you, Wish wish) { return Math.max(1, wish.price - (FoolPathway.sequenceOf(you) <= 1 ? 1 : 0)); }

    static void choose(ServerPlayer player) {
        Wish chosen = chosen(player, "make_a_wish"), also = chosen(player, "make_a_wish_also");
        boolean limited = Kept.of(player).getBooleanOr("fool_wish_limited", false);
        int sequence = FoolPathway.sequenceOf(player);
        AbilityList list = AbilityList.create("fool_wishes").title("I wish that ...").hint("You hold " + Wishes.of(player) + " of " + Wishes.holds(sequence) + " Wishes" + (sequence == 0 ? ". A right click adds a second one" : ""));
        list.row(FoolPathway.icon("wish_limit"), limited ? "Only a little: yes" : "Only a little: no", "a limit").description("\"Only here\", \"for ten seconds\": with a limit a wish is half as strong and never twists. Wishes worth 3 or more twist one time in three.").marked(limited);
        for (Wish one : Wish.values()) {
            Is is = WISHES.get(one);
            int price = price(player, one);
            list.row(FoolPathway.icon("wish_" + one.id), one.words, price == 1 ? "1 Wish" : price + " Wishes").description(is.says + (is.twists.isEmpty() ? "" : " When it twists: " + is.twists)).marked(one == chosen || sequence == 0 && one == also);
        }
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            if (picks.getFirst() == 0) {
                Kept.of(you).putBoolean("fool_wish_limited", !Kept.of(you).getBooleanOr("fool_wish_limited", false));
                choose(you);
                return;
            }
            Wish wish = Wish.values()[picks.getFirst() - 1];
            Kept.choose(you, "make_a_wish", wish.id);
            if (wish == also) Kept.choose(you, "make_a_wish_also", "");
            if (wish == Wish.THERE) places(you);
        }).onAltPick((you, pick) -> {
            if (pick > 0 && FoolPathway.sequenceOf(you) == 0) {
                Wish wish = Wish.values()[pick - 1];
                Kept.choose(you, "make_a_wish_also", wish == also || wish == chosen ? "" : wish.id);
            }
            choose(you);
        }).open(player);
    }

    private static @Nullable Wish chosen(ServerPlayer you, String kept) {
        String id = Kept.chosen(you, kept, kept.equals("make_a_wish") ? Wish.WELL.id : "");
        for (Wish one : Wish.values()) if (one.id.equals(id)) return one;
        return null;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        List<Wish> wishes = new ArrayList<>();
        if (chosen(player, "make_a_wish") instanceof Wish one) wishes.add(one);
        if (FoolPathway.sequenceOf(player) == 0 && chosen(player, "make_a_wish_also") instanceof Wish also && !wishes.contains(also)) wishes.add(also);
        if (wishes.isEmpty()) return FoolPathway.refuse(player, "You wish for nothing");
        int price = 0;
        for (Wish one : wishes) {
            String why = WISHES.get(one).lacks.why(player, sl);
            if (why != null) return FoolPathway.refuse(player, why);
            price += price(player, one);
        }
        if (!Wishes.pays(player, price)) return FoolPathway.refuse(player, "That costs " + price + (price == 1 ? " Wish" : " Wishes") + ", and you have earned " + Wishes.of(player));
        boolean limited = Kept.of(player).getBooleanOr("fool_wish_limited", false);
        for (Wish one : wishes) makes(player, sl, one, limited, !limited && one.price >= TWISTS_FROM && player.getRandom().nextFloat() < TWISTS);
        return AbilityWheel.Result.DONE;
    }

    static void makes(ServerPlayer you, ServerLevel sl, Wish wish, boolean limited, boolean twisted) {
        MysteriesFx.wishes(Eyes.all(sl), you);
        you.sendOverlayMessage(Component.literal("I wish that " + (wish.words.startsWith("I ") ? wish.words : wish.words.substring(0, 1).toLowerCase(java.util.Locale.ROOT) + wish.words.substring(1))));
        Made made = new Made(you, sl, limited);
        Is is = WISHES.get(wish);
        // what one looks at counts when it is said, not when it comes true
        LivingEntity aimed = wish == Wish.UNSAID ? Spells.aimEnemy(you, sl, 48) : null;
        if (aimed != null) {
            Later.run(sl, MysteriesFx.SAID, () -> { if (you.isAlive() && you.level() == sl && aimed.isAlive()) unsaid(made, aimed); });
            return;
        }
        Later.run(sl, MysteriesFx.SAID, () -> {
            if (!you.isAlive() || you.level() != sl) return;
            is.does.does(made);
            if (!twisted) return;
            MysteriesFx.twists(Eyes.all(sl), you.position().add(0, 2.4, 0));
            if (FoolPathway.sequenceOf(you) == 0) againstThem(you, sl);
            else if (is.twist != null) {
                is.twist.does(made);
                Spells.tell(you, Component.literal("It came out a little differently. " + is.twists));
            }
        });
    }

    /** At Sequence 0 a wish that twists twists against your enemies. */
    private static void againstThem(LivingEntity you, ServerLevel sl) {
        for (LivingEntity one : FoolPathway.foes(you, sl, you.position(), 32)) {
            FiveEyes.shut(you, one, 2);
            WEAKER.set(one, MORE);
        }
        Spells.tell(you, Component.literal("It twisted, and your enemies have the worst of it."));
    }

    // ---------- I were there ----------

    private static List<TwoPlaces.Mark> known(ServerPlayer you) {
        List<TwoPlaces.Mark> all = new ArrayList<>(TwoPlaces.marks(you));
        var server = you.level().getServer();
        if (you.getRespawnConfig() != null && server.getLevel(you.getRespawnConfig().respawnData().dimension()) instanceof ServerLevel sl) all.add(new TwoPlaces.Mark("your bed", sl, Vec3.atBottomCenterOf(you.getRespawnConfig().respawnData().pos()).add(0, .6, 0)));
        if (you.getLastDeathLocation().isPresent() && server.getLevel(you.getLastDeathLocation().get().dimension()) instanceof ServerLevel sl) all.add(new TwoPlaces.Mark("where you died", sl, Vec3.atBottomCenterOf(you.getLastDeathLocation().get().pos())));
        var spawn = server.getRespawnData();
        if (server.getLevel(spawn.dimension()) instanceof ServerLevel sl) all.add(new TwoPlaces.Mark("where the world begins", sl, Vec3.atBottomCenterOf(spawn.pos())));
        return all;
    }

    private static void places(ServerPlayer player) {
        List<TwoPlaces.Mark> all = known(player);
        String chosen = Kept.chosen(player, "wish_there", "");
        AbilityList list = AbilityList.create("fool_wish_places").title("I wish that I were ...").hint("Two Places keeps the same list").row(FoolPathway.icon("wish_there"), "Remember this place", "where you stand now");
        for (TwoPlaces.Mark one : all) list.row(FoolPathway.icon("wish_there"), one.name(), (int) one.at().x + ", " + (int) one.at().y + ", " + (int) one.at().z + (one.sl() == player.level() ? "" : ", another world")).marked(one.name().equals(chosen));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            if (picks.getFirst() == 0) {
                TwoPlaces.remembers(you);
                Kept.choose(you, "wish_there", TwoPlaces.marks(you).getFirst().name());
            } else if (picks.getFirst() <= all.size()) Kept.choose(you, "wish_there", all.get(picks.getFirst() - 1).name());
        }).open(player);
    }

    private static TwoPlaces.@Nullable Mark place(ServerPlayer you) {
        String chosen = Kept.chosen(you, "wish_there", "");
        for (TwoPlaces.Mark one : known(you)) if (one.name().equals(chosen)) return one;
        return null;
    }

    private static void isThere(Made made) {
        TwoPlaces.Mark mark = place(made.you);
        if (mark == null) return;
        List<LivingEntity> all = new ArrayList<>(List.of(made.you));
        if (!made.limited) for (LivingEntity one : made.sl.getEntitiesOfClass(LivingEntity.class, made.you.getBoundingBox().inflate(3), one -> one != made.you && one.isAlive() && (Spells.isFriend(made.you, one) || Puppets.isOf(one, made.you)))) all.add(one);
        SafeSpots.load(mark.sl(), mark.at());
        for (LivingEntity one : all) {
            Vec3 at = Teleport.standNear(one, mark.sl(), mark.at(), 4);
            if (Teleport.of(one).ignoringTeleportRoots().fallGuard(60).goTo(mark.sl(), at == null ? mark.at() : at)) MysteriesFx.isThere(Eyes.all(mark.sl()), one);
        }
    }

    // ---------- It had not been said ----------

    /** How many ticks ago it cast something, or -1. */
    static int said(LivingEntity enemy, ServerLevel sl) {
        Casts.Cast last = Casts.last(enemy);
        long age = last == null ? Long.MAX_VALUE : sl.getGameTime() - last.time();
        return age >= 0 && age <= SAID_WITHIN ? (int) age : -1;
    }

    private static void unsaid(Made made) { if (Spells.aimEnemy(made.you, made.sl, 48) instanceof LivingEntity enemy) unsaid(made, enemy); }

    private static void unsaid(Made made, LivingEntity enemy) {
        int age = Math.max(0, said(enemy, made.sl));
        MysteriesFx.unsaid(Eyes.all(made.sl), enemy, made.you);
        Works.closeOf(enemy);
        net.lukario.circleofinevitability.combat.Zone.closeNear(made.sl, made.you.position(), 48, owner -> owner == enemy);
        enemy.stopUsingItem();
        List<LivingEntity> all = new ArrayList<>(List.of(made.you));
        if (!made.limited) all.addAll(Spells.alliesAround(made.you, made.sl, made.you.position(), 24));
        for (LivingEntity one : all) {
            Rewind.Moment then = Rewind.moment(one, Math.min(10, age / 20 + 1));
            float health = one.getHealth();
            if (then != null) {
                Rewind.put(one, then);
                one.setHealth(Math.max(health, one.getHealth()));                                         // what has healed them meanwhile stays
            } else Spells.cleanse(one);
        }
    }

    // ---------- We were not alone ----------

    private static List<ServerPlayer> friends(ServerPlayer you) {
        return you.level().getServer().getPlayerList().getPlayers().stream().filter(one -> one != you && one.isAlive() && (Friends.contains(you, one) || Spells.isFriend(you, one))).toList();
    }

    private static void comes(ServerPlayer you, ServerPlayer friend) {
        ServerLevel sl = you.level();
        Vec3 at = Teleport.standNear(friend, sl, you.position().add(Spells.flatLook(you).scale(2)), 5);
        Later.run(sl, MysteriesFx.FRIENDS_THERE, () -> { if (friend.isAlive() && Teleport.of(friend).ignoringTeleportRoots().fallGuard(40).goTo(sl, at == null ? you.position() : at)) MysteriesFx.friendComes(Eyes.all(sl), friend); });
    }

    // ---------- This place were smaller ----------

    static List<LivingEntity> big(LivingEntity you, ServerLevel sl) {
        return sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(small), one -> one != you && one.isAlive() && !Spells.isFriend(you, one) && !Puppets.isOf(one, you) && !SMALLED.is(one) && one.distanceTo(you) <= small && (one.getBbHeight() > 2.2f || one.getBbWidth() > 1.2f));
    }

    static void shrinks(LivingEntity one, int ticks) {
        MysteriesFx.smaller(Eyes.all((ServerLevel) one.level()), one);
        SMALLED.set(one, ticks + MysteriesFx.SMALLER);
        ServerLevel sl = (ServerLevel) one.level();
        Later.run(sl, MysteriesFx.SMALLER, () -> { if (one.isAlive()) Physique.keep(one, Attributes.SCALE, TINY, -.75, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true); });
        Later.run(sl, ticks + MysteriesFx.SMALLER, () -> Physique.remove(one, Attributes.SCALE, TINY));
    }

    // ---------- There were no gods here ----------

    static void noGods(ServerLevel sl, Vec3 at, double radius, int ticks) {
        GODLESS.add(new NoGods(sl, at, radius, sl.getGameTime() + ticks));
        MysteriesFx.noGodsHere(Eyes.all(sl), at, radius, ticks, "fool_no_gods");
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius), one -> one.isAlive() && one.position().distanceTo(at) <= radius)) {
            if (FoolPathway.pathwayOf(one).isEmpty() || !net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder.hasSequence(one, 4)) continue;
            MysteriesFx.noGods(Eyes.all(sl), one, ticks, "fool_no_gods");
            if (GiantForm.isGiant(one)) GiantForm.end(one);
            if (one instanceof ServerPlayer player) net.lukario.circleofinevitability.status.Form.end(player);
        }
    }

    static boolean godless(LivingEntity one) {
        if (GODLESS.isEmpty()) return false;
        for (NoGods place : GODLESS) if (place.sl == one.level() && place.until > place.sl.getGameTime() && one.position().distanceTo(place.at) <= place.radius) return true;
        return false;
    }

    // ---------- I were more than I am ----------

    /** What their Sequence counts as meanwhile (FoolPathway.sequenceOf asks). */
    static int counts(LivingEntity one, int sequence) { return STRONGER.is(one) ? Math.max(0, sequence - 1) : WEAKER.is(one) ? Math.min(9, sequence + 1) : sequence; }

    /** Blows of somebody small are small, and a god who is more than a god strikes a quarter harder. Whoever is less than they were strikes a fifth less. */
    static float strikes(LivingEntity one) {
        float times = SMALLED.is(one) ? .25f : 1;
        if (STRONGER.is(one) && FoolPathway.isFool(one, 0)) times *= 1.25f;
        if (WEAKER.is(one)) times *= .8f;
        return times;
    }

    static boolean isSmall(LivingEntity one) { return SMALLED.is(one); }

    static void stronger(LivingEntity one, int ticks) { STRONGER.set(one, ticks); }

    // ---------- the end ----------

    static void tick(long time) { if (time % 20 == 0) GODLESS.removeIf(place -> place.until <= place.sl.getGameTime()); }

    static void forget(LivingEntity who) {
        STRONGER.end(who.getUUID());
        WEAKER.end(who.getUUID());
        if (SMALLED.end(who.getUUID())) Physique.remove(who, Attributes.SCALE, TINY);
    }

    static void stops() {
        GODLESS.clear();
        SMALLED.clear();
        STRONGER.clear();
        WEAKER.clear();
    }
}
