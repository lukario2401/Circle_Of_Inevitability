package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniquenesses;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.LawBindsItsMakerDrawback;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.status.Flight;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The laws of the Brass Book, The Justiciar's second form (after the Trunsoest Brass Book of the novel: a book of brass
 * pages whose rules, once written and announced, bind everything round it, and whose breakers are whipped by an
 * invisible enforcer and at last hanged).
 *
 * While the book is open (in the Brass Book form, carried), its bearer writes laws (Write a Law) over the ground round
 * them: Justiciar.LAW_RADIUS blocks by Law level, at most Justiciar.LAWS_AT_ONCE at a time. A law is announced to every
 * player in reach and binds from Justiciar.LAW_TAKES_EFFECT ticks later. A law kept secret is no law: while the bearer
 * cannot be seen (invisible), nothing is enforced.
 *
 * Who is bound: every player who is not the bearer's own, and every guilty thing (JusticiarCourt.guilty: monsters, the
 * Charged, whatever hunts the bearer). The innocent (animals, villagers, neutral mobs left alone) are not. The bearer
 * is bound too while The Law Binds Its Maker bites.
 *
 * Each breach of one law by one offender climbs the ladder (Justiciar.LASH and below): a lash, a flogging, a hanging,
 * then the death sentence. One breach counts at most every Justiciar.BREACH_GAP ticks, and a law forgets an offender
 * who left it alone for Justiciar.BREACH_MEMORY ticks. Every breaker stands Charged before the bearer.
 *
 * Kept in memory only, like the court: a restart closes every book.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class JusticiarLaws {

    /** What the book can forbid. PRECIOUS is never written: it is in force whenever the book is open. */
    public enum Law {
        APPROACH("None May Approach the Book", "come within " + (int) Justiciar.APPROACH_DISTANCE + " blocks of its bearer",
                HandOfOrderFx.Rule.STAND_INS),
        FLIGHT("None May Take to the Air", "stay off the ground (flying, gliding, levitating) for 2 s", HandOfOrderFx.Rule.PASSAGE),
        MISSILES("No Missile May Be Loosed", "shoot or throw anything", HandOfOrderFx.Rule.PROJECTILES),
        PASSAGE("None May Step Through Space", "teleport (pearls, chorus fruit, endermen, abilities)", HandOfOrderFx.Rule.CONCEALMENT),
        BLOODSHED("No Blood Shall Be Spilled", "hurt any living thing", HandOfOrderFx.Rule.RESURRECTION),
        PRECIOUS("No Harm Shall Come to the Book", "hurt the book's bearer", HandOfOrderFx.Rule.SEALED);

        public final String title, breaks;
        public final HandOfOrderFx.Rule rule;

        Law(String title, String breaks, HandOfOrderFx.Rule rule) {
            this.title = title;
            this.breaks = breaks;
            this.rule = rule;
        }

        public boolean writable() { return this != PRECIOUS; }

        public static List<Law> writables() {
            List<Law> list = new ArrayList<>();
            for (Law law : values()) if (law.writable()) list.add(law);
            return list;
        }
    }

    /** One law written in the book: when it was written and when it binds. */
    public record Written(Law law, long writtenAt, long bindsAt) {}

    /** One bearer's open book. */
    static final class Book {
        ServerPlayer bearer;
        ServerLevel level;
        double radius;
        int cap;
        long seen;
        boolean precious;
        final List<Written> laws = new ArrayList<>();
        final List<Law> announced = new ArrayList<>();
        /** offender -> per law: breaches so far, and the game time of the last one. */
        final Map<UUID, int[]> breaches = new HashMap<>();
        final Map<UUID, long[]> lastBreach = new HashMap<>();
        /** entity -> seconds it has stayed off the ground. */
        final Map<UUID, Integer> airborne = new HashMap<>();
    }

    private static final Map<UUID, Book> BOOKS = new HashMap<>();

    private JusticiarLaws() {}

    // ---------- reading

    /** The open book of this bearer, or null (closed, put away, or not ticked for over 2 s). */
    static Book book(Player bearer) {
        Book book = BOOKS.get(bearer.getUUID());
        if (book == null) return null;
        if (book.level == null || book.level.getGameTime() - book.seen > 40 || book.bearer != bearer) return null;
        return book;
    }

    /** True while this bearer's book is open. */
    public static boolean open(Player bearer) {
        return book(bearer) != null;
    }

    /** Every law written in the book (binding or not yet), oldest first. */
    public static List<Law> written(Player bearer) {
        Book book = book(bearer);
        if (book == null) return List.of();
        return book.laws.stream().map(Written::law).toList();
    }

    /**
     * The laws that bind now: written, announced long enough ago, and the bearer can be seen. PRECIOUS is among them
     * whenever the book's The Most Precious Item boon works.
     */
    public static List<Law> inForce(Player bearer) {
        Book book = book(bearer);
        if (book == null || bearer.isInvisible()) return List.of();
        List<Law> laws = new ArrayList<>();
        long now = book.level.getGameTime();
        for (Written written : book.laws) if (written.bindsAt() <= now) laws.add(written.law());
        if (book.precious) laws.add(Law.PRECIOUS);
        return laws;
    }

    public static boolean inForce(Player bearer, Law law) {
        return inForce(bearer).contains(law);
    }

    /** How many laws this book holds at once now. */
    public static int cap(Player bearer) {
        Book book = book(bearer);
        return book == null ? 0 : book.cap;
    }

    /** True if 'who' has broken a law of this book and is still remembered for it. */
    public static boolean lawbreaker(Player bearer, LivingEntity who) {
        Book book = book(bearer);
        if (book == null) return false;
        int[] counts = book.breaches.get(who.getUUID());
        long[] last = book.lastBreach.get(who.getUUID());
        if (counts == null || last == null) return false;
        long now = book.level.getGameTime();
        for (int i = 0; i < counts.length; i++) if (counts[i] > 0 && now - last[i] <= Justiciar.BREACH_MEMORY) return true;
        return false;
    }

    /** The laws bind 'who': not the bearer, not their own, not the innocent; any other player, any guilty thing. */
    public static boolean binds(ServerPlayer bearer, LivingEntity who) {
        if (who == bearer || !who.isAlive() || who instanceof ArmorStand || Spells.isFriend(bearer, who)) return false;
        if (who instanceof Player player) return !player.isCreative() && !player.isSpectator();
        return JusticiarCourt.guilty(bearer, who);
    }

    // ---------- the open book (Justiciar.LAWS boon, once a second)

    /** Once a second while the book is open: its reach, the laws coming into force, the laws that are watched, the HUD. */
    public static void second(Wielder w) {
        ServerPlayer bearer = w.player();
        Book book = BOOKS.computeIfAbsent(bearer.getUUID(), id -> new Book());
        boolean opening = book.bearer != bearer || book.level != w.level() || w.level().getGameTime() - book.seen > 40;
        if (opening) {
            book.laws.clear();
            book.announced.clear();
            book.breaches.clear();
            book.lastBreach.clear();
            book.airborne.clear();
        }
        book.bearer = bearer;
        book.level = w.level();
        book.seen = w.level().getGameTime();
        book.radius = w.at(Justiciar.LAW_RADIUS);
        book.cap = w.at(Justiciar.LAWS_AT_ONCE);
        book.precious = Uniquenesses.boons(bearer).stream()
                .anyMatch(entry -> entry.getValue() instanceof net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.MostPreciousItemBoon);
        while (book.laws.size() > book.cap) strike(bearer, book.laws.getFirst().law(), false);
        long now = book.level.getGameTime();
        for (Written written : book.laws) {
            if (written.bindsAt() > now || book.announced.contains(written.law())) continue;
            book.announced.add(written.law());
            HandOfOrderFx.clause(book.level, bearer.position(), Math.min(book.radius, 16), written.law().ordinal() + 1);
            proclaim(book, Component.literal("It is now law: " + written.law().title + ".").withStyle(ChatFormatting.GOLD));
        }
        watch(book);
        boolean seen = !bearer.isInvisible();
        HudCounter.show(bearer, "justiciar_laws", "justiciar/law", seen ? "Laws" : "Laws (unseen)", book.laws.size(), book.cap,
                seen ? 0xF0D68C : 0x808080);
        if (seen && !book.laws.isEmpty() && bearer.tickCount % 40 < 20)
            HandOfOrderFx.decreeTick(book.level, bearer.position(), Math.min(book.radius, 12), book.laws.getLast().law().rule);
    }

    /** The book closes (the sword drawn, put away, the bearer gone): its laws lapse. 'why' is told to them, or null. */
    public static void close(ServerPlayer bearer, Component why) {
        Book book = BOOKS.remove(bearer.getUUID());
        HudCounter.hide(bearer, "justiciar_laws");
        if (book == null || book.laws.isEmpty() || why == null) return;
        bearer.sendSystemMessage(why.copy().withStyle(ChatFormatting.GRAY));
    }

    /** The passive laws, once a second: none may approach, none may stay in the air. */
    private static void watch(Book book) {
        List<Law> laws = inForce(book.bearer);
        boolean approach = laws.contains(Law.APPROACH), flight = laws.contains(Law.FLIGHT);
        if (!approach && !flight) {
            book.airborne.clear();
            return;
        }
        ServerPlayer bearer = book.bearer;
        double r = book.radius;
        for (LivingEntity one : book.level.getEntitiesOfClass(LivingEntity.class, bearer.getBoundingBox().inflate(r),
                e -> e.isAlive() && e.distanceToSqr(bearer) <= r * r)) {
            boolean self = one == bearer;
            if (!self && !binds(bearer, one)) continue;
            if (self && !bindsMaker(bearer)) continue;
            if (approach && !self && one.distanceToSqr(bearer) <= Justiciar.APPROACH_DISTANCE * Justiciar.APPROACH_DISTANCE)
                breach(book, one, Law.APPROACH);
            if (flight) {
                int seconds = aloft(one) ? book.airborne.getOrDefault(one.getUUID(), 0) + 1 : 0;
                if (seconds == 0) book.airborne.remove(one.getUUID());
                else book.airborne.put(one.getUUID(), seconds);
                if (seconds >= Justiciar.FLIGHT_SECONDS) breach(book, one, Law.FLIGHT);
            }
        }
    }

    /** Off the ground by its own means: flying, gliding, levitating, or hanging in the air (not falling, not swimming). */
    private static boolean aloft(LivingEntity one) {
        if (one.onGround() || one.isInWater() || one.isPassenger() || one.onClimbable()) return false;
        if (one.isFallFlying() || one.hasEffect(MobEffects.LEVITATION) || Flight.has(one)) return true;
        if (one instanceof Player player) return player.getAbilities().flying;
        return one.getDeltaMovement().y > -.3;           // a falling thing is not flying; a phantom or a ghast is
    }

    // ---------- writing and striking out

    /**
     * Writes 'law' in the bearer's open book. A full book strikes out its oldest law first. It is announced to every
     * player in reach and binds Justiciar.LAW_TAKES_EFFECT ticks later. False if the book is closed or the law is
     * already written.
     */
    public static boolean write(ServerPlayer bearer, Law law, boolean byItself) {
        Book book = book(bearer);
        if (book == null || !law.writable()) return false;
        for (Written written : book.laws) if (written.law() == law) return false;
        while (book.laws.size() >= Math.max(1, book.cap)) strike(bearer, book.laws.getFirst().law(), false);
        long now = book.level.getGameTime();
        book.laws.add(new Written(law, now, now + Justiciar.LAW_TAKES_EFFECT));
        int ticks = Justiciar.LAW_TAKES_EFFECT + 20;
        String tag = "justiciar_law_" + law.name().toLowerCase(java.util.Locale.ROOT);
        HandOfOrderFx.decree(book.level, bearer, bearer.position(), Math.min(book.radius, 16), ticks, law.rule, tag);
        Vec3 at = bearer.position();
        Later.run(book.level, ticks, () -> HandOfOrderFx.decreeEnd(book.level, at, Math.min(book.radius, 16), tag));
        HandOfOrderFx.speak(book.level, bearer, HandOfOrderFx.Word.ORDER);
        proclaim(book, Component.literal((byItself ? "The Brass Book writes a law of its own: " : "A new law is written: ")
                + law.title + ". Whoever would " + law.breaks + " will be punished. It binds in "
                + Justiciar.LAW_TAKES_EFFECT / 20 + " s.").withStyle(ChatFormatting.GOLD));
        return true;
    }

    /**
     * Strikes 'law' out of the bearer's book. 'byHand': the bearer chose to; a law struck out by hand soon after it was
     * written is a loophole, and No Loopholes punishes it.
     */
    public static boolean strike(ServerPlayer bearer, Law law, boolean byHand) {
        Book book = book(bearer);
        if (book == null) return false;
        Written found = null;
        for (Written written : book.laws) if (written.law() == law) found = written;
        if (found == null) return false;
        book.laws.remove(found);
        book.announced.remove(law);
        proclaim(book, Component.literal("Struck from the Brass Book: " + law.title + ".").withStyle(ChatFormatting.GRAY));
        if (byHand) loophole(bearer, book, found);
        return true;
    }

    /** Every law is struck out at once (All the Following Rules Are Ineffective). Not a loophole. Returns how many. */
    public static int repealAll(ServerPlayer bearer) {
        Book book = book(bearer);
        if (book == null || book.laws.isEmpty()) return 0;
        int count = book.laws.size();
        book.laws.clear();
        book.announced.clear();
        proclaim(book, Component.literal("All the following rules are ineffective. The Brass Book's pages are blank again.")
                .withStyle(ChatFormatting.GRAY));
        return count;
    }

    /** Tells every player in the book's reach (the bearer included). */
    private static void proclaim(Book book, Component text) {
        Component line = Component.literal("[The Brass Book] ").withStyle(ChatFormatting.DARK_AQUA).append(text);
        double r = book.radius;
        for (ServerPlayer player : book.level.players())
            if (player == book.bearer || player.distanceToSqr(book.bearer) <= r * r) player.sendSystemMessage(line);
    }

    // ---------- the bearer bound by their own book (the book's downsides)

    /** The Law Binds Its Maker bites this bearer now. */
    static boolean bindsMaker(ServerPlayer bearer) {
        return bites(bearer, LawBindsItsMakerDrawback.class) != null;
    }

    /** The wielder of the Justiciar on whom a downside of this class bites now, or null. */
    private static Wielder bites(ServerPlayer bearer, Class<? extends UniquenessDrawback> kind) {
        for (Wielder w : Uniquenesses.suffering(bearer)) {
            if (w.uniqueness() != Justiciar.UNIQUENESS) continue;
            for (UniquenessDrawback drawback : w.uniqueness().drawbacks())
                if (kind.isInstance(drawback) && UniquenessItem.bites(drawback, w)) return w;
        }
        return null;
    }

    /** No Loopholes: a law struck out by hand within Justiciar.LOOPHOLE_TICKS of being written counts as broken by the bearer. */
    private static void loophole(ServerPlayer bearer, Book book, Written struck) {
        if (book.level.getGameTime() - struck.writtenAt() > Justiciar.LOOPHOLE_TICKS) return;
        Wielder w = bites(bearer, net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.NoLoopholesDrawback.class);
        if (w == null) return;
        w.reveal(net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.NoLoopholesDrawback.class.getSimpleName());
        bearer.sendOverlayMessage(Component.literal("The Brass Book hates a loophole. You broke your own law by striking it out.")
                .withStyle(ChatFormatting.RED));
        breach(book, bearer, struck.law(), true);
    }

    // ---------- breaches and the ladder

    /** 'who' broke 'law' of this book (if it binds them and the law is in force). */
    private static void breach(Book book, LivingEntity who, Law law) {
        breach(book, who, law, false);
    }

    private static void breach(Book book, LivingEntity who, Law law, boolean forced) {
        ServerPlayer bearer = book.bearer;
        if (!forced) {
            if (!inForce(bearer, law)) return;
            if (who == bearer ? !bindsMaker(bearer) : !binds(bearer, who)) return;
        }
        long now = book.level.getGameTime();
        int[] counts = book.breaches.computeIfAbsent(who.getUUID(), id -> new int[Law.values().length]);
        long[] last = book.lastBreach.computeIfAbsent(who.getUUID(), id -> new long[Law.values().length]);
        int i = law.ordinal();
        if (counts[i] > 0 && now - last[i] < Justiciar.BREACH_GAP) return;
        if (counts[i] > 0 && now - last[i] > Justiciar.BREACH_MEMORY) counts[i] = 0;
        counts[i]++;
        last[i] = now;
        if (book.breaches.size() > 256) forget(book, now);
        if (who != bearer) JusticiarCourt.charge(book.level, bearer, who, Justiciar.BREACH_CHARGE);
        punish(book.level, bearer, who, counts[i], law);
        if (counts[i] >= 4 && (who == bearer || Spells.isBoss(who) || who instanceof Player)) counts[i] = 0;   // the ladder starts over
    }

    private static void forget(Book book, long now) {
        book.lastBreach.entrySet().removeIf(entry -> {
            for (long at : entry.getValue()) if (now - at <= Justiciar.BREACH_MEMORY) return false;
            book.breaches.remove(entry.getKey());
            return true;
        });
    }

    /**
     * The invisible enforcer: breach 1 a lash, 2 a flogging, 3 a hanging, 4 and on the death sentence (a boss, a player
     * or the bearer is struck hard instead, and its ladder starts over).
     */
    public static void punish(ServerLevel sl, ServerPlayer bearer, LivingEntity who, int breach, Law law) {
        boolean self = who == bearer;
        HandOfOrderFx.judged(sl, who, Math.min(4, breach));
        if (who instanceof ServerPlayer player)
            player.sendOverlayMessage(Component.literal((self ? "Your own law: " : "The law of the Brass Book: ") + law.title + ". "
                    + switch (Math.min(4, breach)) {
                        case 1 -> "The lash.";
                        case 2 -> "The flogging.";
                        case 3 -> "Death by hanging.";
                        default -> "The death sentence.";
                    }).withStyle(ChatFormatting.RED));
        switch (Math.min(4, breach)) {
            case 1 -> lash(sl, who, Justiciar.LASH);
            case 2 -> {
                for (int i = 0; i < Justiciar.FLOGGING_LASHES; i++) Later.run(sl, i * 6, () -> lash(sl, who, Justiciar.LASH));
            }
            case 3 -> hang(sl, who, Justiciar.HANGING_TICKS, Justiciar.HANGING_DAMAGE, false);
            default -> deathSentence(sl, bearer, who, self);
        }
    }

    /** One lash of the invisible whip: damage nothing softens, and a moment's Slowness. */
    public static void lash(ServerLevel sl, LivingEntity who, float damage) {
        if (!who.isAlive()) return;
        Spells.sound(sl, who.position(), ModSounds.ORDER_WHIP.get(), 1f, .9f + who.getRandom().nextFloat() * .2f);
        HandOfOrderFx.violation(sl, who, 1);
        who.invulnerableTime = 0;
        who.hurtServer(sl, Justiciar.UNIQUENESS.damage(sl), damage);
        who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
    }

    /**
     * Hoisted by an invisible rope and held: lifted a block off the ground (not a player), held still for 'ticks' (shorter
     * on a boss or a player), strangled for 'damagePerHalfSecond' every half second. 'execute': at the end, a non-boss,
     * non-player under Justiciar.HANGING_EXECUTES_UNDER of its health dies.
     */
    public static void hang(ServerLevel sl, LivingEntity who, int ticks, float damagePerHalfSecond, boolean execute) {
        if (!who.isAlive()) return;
        int held = Spells.holdLength(who, ticks);
        String tag = "justiciar_hanging_" + who.getId();
        boolean lifted = false;
        if (!(who instanceof Player)) {
            Vec3 up = who.position().add(0, 1.2, 0);
            if (Spells.fits(who, sl, up)) {
                lifted = !who.isNoGravity();
                who.teleportTo(up.x, up.y, up.z);
                who.setDeltaMovement(Vec3.ZERO);
                who.hurtMarked = true;
                if (lifted) who.setNoGravity(true);
            }
        }
        HandOfOrderFx.halted(sl, who, held, tag);
        HandOfOrderFx.speak(sl, who, HandOfOrderFx.Word.DEATH, .5f, false);
        Root.apply(who, held, RootRestriction.EVERYTHING);
        for (int t = 10; t <= held; t += 10) {
            Later.run(sl, t, () -> {
                if (!who.isAlive()) return;
                Spells.sound(sl, who.position(), ModSounds.ORDER_WHIP.get(), .5f, .6f);
                who.invulnerableTime = 0;
                who.hurtServer(sl, Justiciar.UNIQUENESS.damage(sl), damagePerHalfSecond);
            });
        }
        boolean wasLifted = lifted;
        Later.run(sl, held, () -> {
            if (wasLifted) who.setNoGravity(false);
            if (!execute || !who.isAlive() || Spells.isBoss(who) || who instanceof Player) return;
            if (who.getHealth() / who.getMaxHealth() < Justiciar.HANGING_EXECUTES_UNDER) {
                who.invulnerableTime = 0;
                who.hurtServer(sl, Justiciar.UNIQUENESS.damage(sl), who.getHealth() + who.getAbsorptionAmount() + 1000f);
            }
        });
    }

    /** The last rung: the fist of the law. A plain thing dies; a boss or a player takes a heavy blow; the bearer too. */
    private static void deathSentence(ServerLevel sl, ServerPlayer bearer, LivingEntity who, boolean self) {
        boolean slain = !self && !Spells.isBoss(who) && !(who instanceof Player);
        HandOfOrderFx.executionStrike(sl, bearer, who, slain);
        float damage = self ? Justiciar.DEATH_SENTENCE_ON_YOU : slain ? who.getHealth() + who.getAbsorptionAmount() + 1000f
                : Justiciar.DEATH_SENTENCE_ON_THE_GREAT;
        Later.run(sl, 4, () -> {
            if (!who.isAlive()) return;
            who.invulnerableTime = 0;
            who.hurtServer(sl, Justiciar.UNIQUENESS.damage(sl), damage);
        });
    }

    // ---------- the events that break a law

    /** The open books of this level whose reach takes in 'at'. */
    private static List<Book> booksAround(ServerLevel sl, Vec3 at) {
        if (BOOKS.isEmpty()) return List.of();
        List<Book> found = new ArrayList<>();
        for (Book book : BOOKS.values()) {
            if (book.level != sl || book.bearer == null || !book.bearer.isAlive() || sl.getGameTime() - book.seen > 40) continue;
            if (book.bearer.position().distanceToSqr(at) <= book.radius * book.radius) found.add(book);
        }
        return found;
    }

    /** No Missile May Be Loosed: whoever looses a projectile in reach. */
    @SubscribeEvent
    public static void onJusticiarLawShot(EntityJoinLevelEvent event) {
        if (BOOKS.isEmpty() || !(event.getEntity() instanceof Projectile shot) || !(event.getLevel() instanceof ServerLevel sl)) return;
        if (!(shot.getOwner() instanceof LivingEntity shooter)) return;
        for (Book book : booksAround(sl, shooter.position())) breach(book, shooter, Law.MISSILES);
    }

    /** None May Step Through Space: whoever teleports from or into reach (commands are not stopped or punished). */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onJusticiarLawTeleport(EntityTeleportEvent event) {
        if (BOOKS.isEmpty() || event instanceof EntityTeleportEvent.TeleportCommand || event instanceof EntityTeleportEvent.SpreadPlayersCommand) return;
        if (!(event.getEntity() instanceof LivingEntity one) || !(one.level() instanceof ServerLevel sl)) return;
        List<Book> books = new ArrayList<>(booksAround(sl, one.position()));
        for (Book book : booksAround(sl, event.getTarget())) if (!books.contains(book)) books.add(book);
        for (Book book : books) breach(book, one, Law.PASSAGE);
    }

    /** No Blood Shall Be Spilled, and No Harm Shall Come to the Book: whoever hurts anything (or the bearer) in reach. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onJusticiarLawBlood(LivingDamageEvent event) {
        if (BOOKS.isEmpty() || event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (attacker == event.getEntity() || !(attacker.level() instanceof ServerLevel sl)) return;
        for (Book book : booksAround(sl, attacker.position())) {
            if (event.getEntity() == book.bearer) breach(book, attacker, Law.PRECIOUS);
            breach(book, attacker, Law.BLOODSHED);
        }
    }

    @SubscribeEvent
    public static void onJusticiarLawLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BOOKS.remove(event.getEntity().getUUID());
    }
}
