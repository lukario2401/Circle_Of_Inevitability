package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.ShotTurn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.DamageWard;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Flight;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 6, Demarcate: a border 24 blocks around you for a minute, and in it some old laws are read your way. Nobody can deny these laws. They
 * only did not ask how you read them. One more, once, in a static block (its tablet is the model "law_<id>", its icon "law_<id>"):
 *
 *   OldLaws.add("sleep", "Who sleeps does not sin", "Your enemies fall asleep.")
 *           .every((b, sl) -> b.enemies(sl).forEach(...));      // four times a second while it holds
 *
 * What answers a blow, a shot or a healing instead asks OldLaws.where(someone, LAW) from BlackEmperorEvents.
 */
public final class OldLaws {

    static final double RADIUS = 24, HEIGHT = 32;
    static final int LASTS = 1200, EVERY = 5, STONES = 16, DROPS = 200;
    static final float TOLL = .25f, TOLL_PLAYER = .15f, TOLL_BOSS = .03f, DROWNS = 2;
    static final String BORDER = "black_emperor_border", CHOSEN = "black_emperor_old_laws";

    @FunctionalInterface public interface Beat { void run(Border border, ServerLevel sl); }

    public static final class Law {
        final String id, text, reading;
        private Beat every = (border, sl) -> {};

        private Law(String id, String text, String reading) {
            this.id = id;
            this.text = text;
            this.reading = reading;
        }

        public Law every(Beat what) { every = what; return this; }
    }

    /** One border that is drawn now. */
    public static final class Border {
        /** For whom it is read: whoever drew it, until somebody else reads it another way (Works.Reading). */
        public ServerPlayer you;
        final ServerPlayer owner;
        public final Vec3 center;
        final double radius;
        /** Under this it is kept: the one who drew it, or the mausoleum it is carved in. */
        final UUID key;
        /** It stands without a Zone (a mausoleum). */
        final boolean carved;
        final Set<UUID> inside = new HashSet<>();
        final ServerLevel sl;
        final List<Law> laws;
        final Set<UUID> youStruck = new HashSet<>(), struckYou = new HashSet<>(), shots = new HashSet<>();
        int blows;
        boolean ending;

        private Border(ServerPlayer you, ServerLevel sl, List<Law> laws, Vec3 center, double radius, UUID key) {
            this.you = this.owner = you;
            this.center = center;
            this.radius = radius;
            this.key = key;
            this.carved = !key.equals(you.getUUID());
            this.sl = sl;
            this.laws = laws;
        }

        boolean holds(Vec3 at) { return at.subtract(center).horizontalDistanceSqr() <= radius * radius && Math.abs(at.y - center.y) <= HEIGHT; }
        public List<LivingEntity> enemies(ServerLevel sl) { return Spells.enemiesAround(you, sl, center, radius); }
        AABB box() { return new AABB(center, center).inflate(radius, HEIGHT, radius); }
    }

    private static final List<Law> ALL = new ArrayList<>();
    private static final Map<UUID, Border> BORDERS = new HashMap<>();
    /** Where somebody was a quarter of a second ago, and since when they have stood there. */
    private record Stood(Vec3 at, long since) {}
    private static final Map<UUID, Stood> STOOD = new HashMap<>();
    /** Whom somebody looked at last. */
    private static final Map<UUID, LivingEntity> AIMED = new HashMap<>();

    public static Law add(String id, String text, String reading) {
        Law law = new Law(id, text, reading);
        ALL.add(law);
        return law;
    }

    static final Law DOWN = add("down", "What goes up must come down", "At once, for them. No enemy flies in here, and falls count double. You were not going up, you are simply above.").every(OldLaws::down);
    static final Law FIRST = add("first", "Whoever strikes first has the advantage", "You were first when you drew the line. Your first blow on each enemy does double, and their first one on you does nothing.");
    static final Law AIM = add("aim", "Arrows fly where they are aimed", "And you do the aiming. Every shot in here turns to whoever you look at.");
    static final Law SHIELD = add("shield", "A shield protects whoever stands behind it", "Whichever side that is. Every shield and ward of your enemies covers you as well.");
    static final Law STRONG = add("strong", "The strong protect the weak", "The strongest enemy takes half of whatever would hurt you.");
    static final Law ELEMENTS = add("elements", "Fire burns, and water drowns", "Them. Fire heals you, you breathe water, and for them rain is deep enough to drown in.").every(OldLaws::elements);
    static final Law FINDERS = add("finders", "Finders keepers", "What lies on the ground flies to you. Every fifth blow of yours makes somebody drop their weapon, and they get it back after 10 seconds.").every(OldLaws::finders);
    static final Law REST = add("rest", "Rest heals", "Whoever stands still. You heal 2% a second, and they cannot heal while they move.").every(OldLaws::rest);
    static final Law FREE = add("toll", "Everyone is free to go", "The toll is a quarter of their health (players 15%, bosses 3%).");

    private OldLaws() {}

    static void init() {}

    // ---------- the ability ----------

    /** How many at once. */
    static int most(LivingEntity you) {
        return switch (Lent.sequenceOf(you)) {
            case 0 -> ALL.size();
            case 1 -> 6;
            case 2 -> 4;
            case 3 -> 3;
            default -> 2;
        };
    }

    private static List<Law> chosen(Player you) {
        List<String> ids = Arrays.asList(you.getPersistentData().getStringOr(CHOSEN, "").split(","));
        return ALL.stream().filter(law -> ids.contains(law.id)).limit(most(you)).toList();
    }

    /** Picked in the wheel: which laws. Confirming draws the border. */
    static void open(ServerPlayer you) {
        List<Law> last = chosen(you);
        AbilityList list = AbilityList.create("black_emperor_old_laws").title("Old laws: choose " + most(you)).confirmLabel("Draw the line").maxPicks(most(you))
                .hint("Later the key draws it again with the same laws");
        for (Law law : ALL) list.row(BlackEmperorPathway.icon("law_" + law.id), law.text, "").description(law.reading).marked(last.contains(law));
        list.onPick((player, picks) -> {
            choose(player, picks.stream().map(ALL::get).toList());
            BlackEmperorPathway.EARL_KEY.fire(player);
        }).open(you);
    }

    static void choose(Player you, List<Law> laws) {
        you.getPersistentData().putString(CHOSEN, String.join(",", laws.stream().map(law -> law.id).toList()));
    }

    static AbilityWheel.Result demarcate(ServerPlayer you, ServerLevel sl) {
        List<Law> laws = chosen(you);
        if (laws.isEmpty()) {
            open(you);
            return AbilityWheel.Result.FREE;
        }
        end(you);
        Border border = new Border(you, sl, laws, you.position(), RADIUS, you.getUUID());
        BORDERS.put(you.getUUID(), border);
        Zone zone = Zone.at(border.center, RADIUS).height(HEIGHT).depth(HEIGHT).lasts(Lent.lasts(you, LASTS)).every(EVERY)
                .onLeave(one -> { if (!border.ending && border.laws.contains(FREE) && one.isAlive() && one.level() == sl && !border.holds(one.position())) toll(border, one); })
                .onPulse(left -> pulse(border, left))
                .onEnd(() -> {
                    border.ending = true;
                    BORDERS.remove(you.getUUID(), border);
                    HudTimer.hide(you, BORDER);
                });
        zone.reading().onTurned(reader -> border.you = reader instanceof ServerPlayer other ? other : you);
        zone.open(you, sl, BORDER);
        HudTimer.show(you, BORDER, "Border", Lent.lasts(you, LASTS), BlackEmperorPathway.GOLD & 0xFFFFFF);
        Spells.sound(sl, border.center, SoundEvents.LODESTONE_PLACE, 1.4f, .6f);
        you.sendOverlayMessage(Component.literal(String.join(". ", laws.stream().map(law -> law.text).toList()) + "."));
        return AbilityWheel.Result.DONE;
    }

    private static void end(LivingEntity you) {
        Border border = BORDERS.get(you.getUUID());
        if (border == null) return;
        border.ending = true;
        Zone.close(you, BORDER);
        BORDERS.remove(you.getUUID(), border);
    }

    /** A law that is carved into something and holds as long as it stands. Asked again and again: once is enough while its reader stays the same. */
    static void carve(UUID key, ServerPlayer you, ServerLevel sl, Vec3 center, double radius, Law law) {
        Border there = BORDERS.get(key);
        if (there == null || there.owner != you || there.ending) BORDERS.put(key, new Border(you, sl, List.of(law), center, radius, key));
    }

    static void wipe(UUID key) { BORDERS.remove(key); }

    private static void carved(Border border) {
        if (border.sl.players().isEmpty()) return;
        for (Law law : border.laws) law.every.run(border, border.sl);
        if (!border.laws.contains(FREE)) return;
        for (UUID id : List.copyOf(border.inside)) if (border.sl.getEntity(id) instanceof LivingEntity one && one.isAlive() && !border.holds(one.position())) {
            border.inside.remove(id);
            if (Spells.isEnemy(border.you, one)) toll(border, one);
        }
        border.inside.removeIf(id -> border.sl.getEntity(id) == null);
        for (LivingEntity one : border.enemies(border.sl)) border.inside.add(one.getUUID());
    }

    static List<Law> laws() { return List.copyOf(ALL); }

    static @Nullable Law law(String id) { return ALL.stream().filter(law -> law.id.equals(id)).findFirst().orElse(null); }

    // ---------- asking ----------

    /** The border of this law's reader, or null: you stand in it yourself. */
    static @Nullable Border yours(LivingEntity you, Law law) {
        if (!BORDERS.isEmpty()) for (Border border : BORDERS.values())
            if (border.you == you && !border.ending && border.laws.contains(law) && you.level() == border.sl && border.holds(you.position())) return border;
        return null;
    }

    /** The border this enemy of its maker stands in, if this law is read there. */
    static @Nullable Border over(LivingEntity one, Law law) {
        if (!BORDERS.isEmpty()) for (Border border : BORDERS.values())
            if (!border.ending && border.laws.contains(law) && one.level() == border.sl && one != border.you && border.holds(one.position()) && Spells.isEnemy(border.you, one)) return border;
        return null;
    }

    // ---------- time ----------

    private static void pulse(Border border, int left) {
        ServerLevel sl = border.sl;
        for (Law law : border.laws) law.every.run(border, sl);
        int age = LASTS - left;
        if (age % 100 != EVERY) return;
        int shown = Math.min(105, left);
        for (int k = 0; k < STONES; k++) {
            float yaw = 360f * k / STONES;
            Vec3 stone = Spells.groundNear(border.you, sl, Spells.spotAround(border.center, yaw, RADIUS), 6);
            Vec3 between = Spells.groundNear(border.you, sl, Spells.spotAround(border.center, yaw + 180f / STONES, RADIUS), 6);
            if (stone != null) BlackEmperorFx.at(sl, BlackEmperorModels.of("border_stone").glow().lifetime(shown).fade(age < 10 ? 6 : 0, 4), stone, yaw + 180);
            if (between != null) BlackEmperorFx.at(sl, BlackEmperorFx.run("border_line", shown).scale((float) (2 * RADIUS * Math.sin(Math.PI / STONES)), 1, 1), between, yaw + 180f / STONES);
        }
        for (int k = 0; k < border.laws.size(); k++) {
            float yaw = border.you.getYRot() + (k - (border.laws.size() - 1) / 2f) * 360f / Math.max(5, border.laws.size());
            Vec3 at = Spells.groundNear(border.you, sl, Spells.spotAround(border.center, yaw, 5), 4);
            String model = "law_" + border.laws.get(k).id;
            if (at != null && BlackEmperorModels.entry(model) != null) BlackEmperorFx.at(sl, BlackEmperorModels.of(model).glow().lifetime(shown).fade(age < 10 ? 6 : 0, 4), at, yaw + 180);
        }
    }

    private static void down(Border border, ServerLevel sl) {
        for (LivingEntity one : border.enemies(sl)) {
            if (one.onGround() || one.isInWater() || one.isPassenger() || Spells.isBoss(one) && one.isNoGravity() && one.tickCount % 20 >= EVERY) continue;
            boolean flies = one.isFallFlying() || one.isNoGravity() || one instanceof Player player && (player.getAbilities().flying || Flight.has(player)) || one.getDeltaMovement().y > -.05 && sl.noCollision(one, one.getBoundingBox().move(0, -2.5, 0));
            if (!flies) continue;
            if (one instanceof ServerPlayer player) {
                Flight.end(player);
                if (player.isFallFlying()) player.stopFallFlying();
            }
            one.setDeltaMovement(one.getDeltaMovement().x * .4, -1.2, one.getDeltaMovement().z * .4);
            one.hurtMarked = true;
        }
    }

    private static void elements(Border border, ServerLevel sl) {
        ServerPlayer you = border.you;
        if (you.level() == sl && border.holds(you.position())) you.setAirSupply(you.getMaxAirSupply());
        if (sl.getGameTime() % 20 >= EVERY) return;
        for (LivingEntity one : border.enemies(sl)) if (one.isInWaterOrRain()) {
            one.setAirSupply(Math.min(one.getAirSupply(), 0));
            one.invulnerableTime = 0;
            one.hurtServer(sl, sl.damageSources().drown(), DROWNS);
        }
    }

    private static void finders(Border border, ServerLevel sl) {
        if (border.you.level() != sl || !border.holds(border.you.position())) return;
        for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, border.box(), one -> border.holds(one.position()) && !one.hasPickUpDelay())) {
            Vec3 way = border.you.position().add(0, .6, 0).subtract(item.position());
            item.setDeltaMovement(way.normalize().scale(Math.min(.9, .2 + way.length() * .1)).add(0, .06, 0));
            item.hurtMarked = true;
        }
    }

    private static void rest(Border border, ServerLevel sl) {
        for (LivingEntity one : border.enemies(sl)) stands(one);
        if (border.you.level() == sl && stands(border.you) && border.holds(border.you.position())) border.you.heal(border.you.getMaxHealth() * .02f * EVERY / 20);
    }

    /** Has stood still for half a second. */
    private static boolean stands(LivingEntity one) {
        Stood stood = STOOD.get(one.getUUID());
        long now = one.level().getGameTime();
        if (stood == null || stood.at.distanceToSqr(one.position()) > .01) {
            STOOD.put(one.getUUID(), new Stood(one.position(), now));
            return false;
        }
        return now - stood.since >= 10;
    }

    private static void toll(Border border, LivingEntity one) {
        float share = one instanceof Player ? TOLL_PLAYER : Spells.isBoss(one) ? TOLL_BOSS : TOLL;
        BlackEmperorFx.on(border.sl, BlackEmperorFx.run("exploit_over", 20), one, .3, border.you);
        Spells.sound(border.sl, one.position(), SoundEvents.CHAIN_BREAK, 1f, .7f);
        Spells.strikeTrue(border.you, one, one.getHealth() * share);
    }

    /** Every tick: shots turn where you look. */
    static void tick() {
        if (BORDERS.isEmpty()) return;
        for (Border border : List.copyOf(BORDERS.values())) {
            if (border.ending || (border.carved ? border.owner.isRemoved() : !Zone.isOpen(border.owner, BORDER))) {
                BORDERS.remove(border.key, border);
                continue;
            }
            if (border.carved && border.sl.getGameTime() % EVERY == 0) carved(border);
            if (border.laws.contains(AIM)) aims(border);
        }
    }

    private static void aims(Border border) {
        if (border.you.level() != border.sl) return;
        LivingEntity now = Spells.aimEnemy(border.you, border.sl, RADIUS * 2);
        if (now != null) AIMED.put(border.you.getUUID(), now);
        LivingEntity at = AIMED.get(border.you.getUUID());
        if (at == null || !at.isAlive() || at.level() != border.sl) return;
        for (Projectile shot : border.sl.getEntitiesOfClass(Projectile.class, border.box(), one -> !(one instanceof FishingHook) && border.holds(one.position()))) {
            Vec3 moves = shot.getDeltaMovement();
            if (moves.lengthSqr() < .02) continue;
            if (border.shots.add(shot.getUUID()) && shot.getOwner() == at) {                 // it flies back to the one who sent it
                ShotTurn.send(shot, at, ShotTurn.toward(at, border.you));
                shot.setPos(shot.position().add(shot.getDeltaMovement().normalize().scale(2)));
            }
            shot.setOwner(border.you);
            Vec3 way = at.getBoundingBox().getCenter().subtract(shot.position()).normalize();
            shot.setDeltaMovement(way.scale(Math.max(.8, moves.length())));
            shot.hurtMarked = true;
        }
    }

    // ---------- a blow, a fall, a healing ----------

    /** Something is about to hurt you. True: it does not. */
    static boolean spares(LivingEntity you, DamageSource source, float amount, ServerLevel sl) {
        if (BORDERS.isEmpty()) return false;
        if (source.is(DamageTypeTags.IS_FIRE) && yours(you, ELEMENTS) != null) {
            you.heal(Math.max(1, amount));
            return true;
        }
        if (source.is(DamageTypeTags.IS_DROWNING) && yours(you, ELEMENTS) != null) return true;
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == you) return false;
        Border border = yours(you, FIRST);
        if (border != null && Spells.isEnemy(you, attacker) && border.struckYou.add(attacker.getUUID())) {
            Spells.sound(sl, you.position(), SoundEvents.SHIELD_BLOCK.value(), .8f, 1.6f);
            return true;
        }
        border = yours(you, SHIELD);
        if (border != null) for (LivingEntity one : border.enemies(sl)) if (one.isBlocking() || DamageWard.blocks(one, source, amount) || Deeds.isDoing(one, Deeds.BLOCKS)) {
            Spells.sound(sl, one.position(), SoundEvents.SHIELD_BLOCK.value(), 1f, .8f);
            return true;
        }
        return false;
    }

    /** How much of what hurts you is left: the strongest enemy takes the rest. */
    static float shared(LivingEntity you, DamageSource source, float amount, ServerLevel sl) {
        Border border = PassedOn.now() ? null : yours(you, STRONG);
        if (border == null || amount <= 0) return amount;
        LivingEntity strongest = null;
        for (LivingEntity one : border.enemies(sl)) if (strongest == null || rank(one) > rank(strongest)) strongest = one;
        if (strongest == null) return amount;
        LivingEntity takes = strongest;
        Later.run(sl, 1, () -> PassedOn.run(() -> {
            if (takes.isAlive()) Spells.strike(you, takes, amount / 2);
        }));
        return amount / 2;
    }

    private static double rank(LivingEntity one) { return (12 - SequenceGap.sequenceOf(one)) * 10000 + one.getMaxHealth(); }

    /** Your blow on one of them: how much it counts. */
    static float strikes(LivingEntity you, LivingEntity them) {
        Border border = yours(you, FIRST);
        return border != null && border.holds(them.position()) && border.youStruck.add(them.getUUID()) ? 2 : 1;
    }

    static void struck(LivingEntity you, LivingEntity them) {
        Border border = yours(you, FINDERS);
        if (border != null && ++border.blows % 5 == 0 && !them.getMainHandItem().isEmpty()) {
            if (them instanceof Player) Disarm.apply(them, DROPS);
            else {                                                                   // a creature does not pick it up by itself: it gets it back
                var weapon = them.getMainHandItem().copyAndClear();
                Later.run(border.sl, DROPS, () -> { if (them.isAlive() && them.getMainHandItem().isEmpty()) them.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, weapon); });
            }
        }
    }

    /** They cannot heal while they move. */
    static boolean cannotHeal(LivingEntity one) { return over(one, REST) != null && !stands(one); }

    static void sweep(long now) {
        STOOD.values().removeIf(stood -> now - stood.since > 6000);
        if (BORDERS.isEmpty()) {
            STOOD.clear();
            AIMED.clear();
        }
    }

    static void forget(LivingEntity who) {
        end(who);
        STOOD.remove(who.getUUID());
        AIMED.remove(who.getUUID());
    }

    static void stops() {
        BORDERS.clear();
        STOOD.clear();
        AIMED.clear();
    }
}
