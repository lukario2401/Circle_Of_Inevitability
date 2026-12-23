package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.Fragment;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Countdown;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.MagnifiedFates;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Connection;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.lukario.circleofinevitability.fate.FortuneBars;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Key 5, River of Fate (Fate Appropriator 5): Fate Observation, Fate Appropriation, Fate Exchange, Magnified Fate,
 * Fate Ritual. Every thinking creature trails a River of Fate; you read it, take pieces of it (Fate Fragments), trade
 * them, and lean on its next few seconds (MagnifiedFates) or its next few minutes (Fate Ritual).
 *
 * Fate Fragments are held in your body: 3 from Sequence 5, 6 from Sequence 2, 9 at Sequence 0, shown by the hotbar.
 * A new kind of fragment is one value in AngelOfRedemptionFx.Fragment (its model and icon) and a case in each of
 * offer / take / give / weight below.
 */
final class AngelOfRedemptionFate {

    private AngelOfRedemptionFate() {}

    // Fate Fragments
    static final int HELD_FATE_APPROPRIATOR = 3, HELD_SINNER = 6, HELD_AEON = 9;
    static final String FRAGMENTS = "eternal_aeon_fragments";
    static final String FRAGMENT_COUNTER = "eternal_aeon_fragments";
    static final double FORTUNE_TAKEN = 40;                  // the most Luck (or Hex) one fragment carries
    static final double FORTUNE_BAR_TAKEN = 5;               // the most Fortune levels (0..100) a Fortune fragment carries too
    static final float VIGOR_SHARE = 0.2f;                   // 20% of max health...
    static final int VIGOR_TICKS = 2400;                     // ...for 2 minutes
    static final int FLIGHT_TICKS = 600;                     // the source cannot fly for 30 s; a player given it flies 30 s
    static final int DEATH_BODY_AGE = 600;                   // a body that died in the last 30 s
    static final int DEATH_DELAY = 100;                      // a given death comes 5 s later
    static final float DEATH_KILLS_UP_TO = 60f;              // non-bosses with this much max health or less die
    static final float DEATH_PLAYER = 0.4f, DEATH_BOSS = 0.15f;
    static final int YOUTH_TICKS = 2400;                     // a player given youth is small for 2 minutes
    static final Set<EntityType<?>> FLIERS = Set.of(EntityTypes.BAT, EntityTypes.PHANTOM, EntityTypes.GHAST, EntityTypes.VEX,
            EntityTypes.ALLAY, EntityTypes.PARROT, EntityTypes.BEE, EntityTypes.BLAZE, EntityTypes.HAPPY_GHAST);

    // Fate Observation
    static final int OBSERVE_SEQUENCE = AngelOfRedemption.FATE_APPROPRIATOR;
    static final int OBSERVE_COST = 2000;
    static final double OBSERVE_RANGE = 32;
    static final int OBSERVE_TICKS = 200;
    static final int OBSERVE_MADNESS = 2;                    // reading two or more Sequences above you
    static final int OBSERVED_FRESH = 1200;                  // Circle Inhabitant: instant takes for a minute after a reading
    static final String OBSERVED = "eternal_aeon_observed", OBSERVED_AT = "eternal_aeon_observed_at";

    // Fate Appropriation
    static final int TAKE_SEQUENCE = AngelOfRedemption.FATE_APPROPRIATOR;
    static final int TAKE_COST = 2500;
    static final double TAKE_RANGE = 15;
    static final int TAKE_MAX_SECONDS = 30;
    static final int ANGEL_SECONDS = 20;                     // Sequence 2 to 0 Beyonders
    static final String TAKING = "eternal_aeon_taking_from";

    // Fate Exchange
    static final int EXCHANGE_SEQUENCE = AngelOfRedemption.FATE_APPROPRIATOR;
    static final int EXCHANGE_COST = 3000;
    static final int EXCHANGE_SECONDS = 6;                   // different kinds

    // Magnified Fate
    static final int MAGNIFY_SEQUENCE = AngelOfRedemption.FATE_APPROPRIATOR;
    static final int MAGNIFY_COST = 1500;
    static final double MAGNIFY_RANGE = 24;
    static final int MAGNIFY_WINDOW = 200;                   // it happens at a random moment in the next 10 s

    // Fate Ritual
    static final int RITUAL_SEQUENCE = AngelOfRedemption.FATE_APPROPRIATOR;
    static final int RITUAL_COST = 4000;
    static final int RITUAL_SECONDS = 5;
    static final int RITUAL_TICKS = 12000;                   // 10 minutes
    static final int RITUAL_CONNECTION = 36000;              // touched in the last 30 minutes
    static final double RITUAL_LUCK = 40;
    static final float RITUAL_FORTUNE_DAMAGE = 1.05f;
    static final double PERIL_RANGE = 24;
    static final String RITUAL = "eternal_aeon_fate_ritual", RITUAL_UNTIL = "eternal_aeon_fate_ritual_until";

    /** The five directions a Fate Ritual can bend a fate. */
    enum Direction {
        MISFORTUNE("Misfortune", "Luck -40, and one more Misfortune every minute."),
        FORTUNE("Fortune", "Luck +40, and its blows land 5% harder. For an ally."),
        WEARINESS("Weariness", "Mining Fatigue, and its hunger drains twice as fast."),
        PERIL("Peril", "Hostile creatures within 24 blocks of it pick it first."),
        SOLITUDE("Solitude", "Its tamed animals stop following it, and villagers will not trade with it.");

        final String title, words;

        Direction(String title, String words) {
            this.title = title;
            this.words = words;
        }
    }

    // River Sense (passive)
    static final double RIVER_SENSE_RANGE = 16;
    static final int RIVER_SENSE_MAX = 4;

    private static final Identifier VIGOR_LOST = Physique.id("eternal_aeon_vigor_lost");
    private static final Identifier VIGOR_GIVEN = Physique.id("eternal_aeon_vigor_given");
    private static final Identifier YOUTH_GIVEN = Physique.id("eternal_aeon_youth_given");
    static final String VIGOR_LOST_UNTIL = "eternal_aeon_vigor_lost_until", VIGOR_GIVEN_UNTIL = "eternal_aeon_vigor_given_until";
    static final String YOUTH_UNTIL = "eternal_aeon_youth_until", GROUNDED_UNTIL = "eternal_aeon_grounded_until";
    static final String DEATH_COMING = "eternal_aeon_death_coming";

    // =========================
    // Fate Fragments
    // =========================

    /** One fragment held: its kind, how much it carries (luck, health, Misfortune levels) and a note (a death's cause). */
    record Held(Fragment kind, double amount, String note) {
        String save() {
            return kind.name() + "\t" + amount + "\t" + note.replace('\t', ' ').replace('\n', ' ');
        }

        static Held load(String line) {
            String[] parts = line.split("\t", 3);
            try {
                return new Held(Fragment.valueOf(parts[0]), Double.parseDouble(parts[1]), parts.length > 2 ? parts[2] : "");
            } catch (RuntimeException broken) {
                return null;
            }
        }

        String describe() {
            return switch (kind) {
                case FORTUNE -> "Fortune (Luck +" + Math.round(amount) + (note.isEmpty() ? "" : ", Fortune +" + note) + ")";
                case MISFORTUNE -> "Misfortune (Hex +" + Math.round(amount) + (note.isEmpty() ? "" : ", " + note + " Misfortune") + ")";
                case YOUTH -> "Youth";
                case FLIGHT -> "Flight";
                case VIGOR -> "Vigor (" + Math.round(amount) + " health)";
                case DEATH -> "Death (" + note + ")";
            };
        }
    }

    static List<Held> held(Player player) {
        List<Held> all = new ArrayList<>();
        for (String line : player.getPersistentData().getStringOr(FRAGMENTS, "").split("\n")) {
            if (line.isBlank()) continue;
            Held one = Held.load(line);
            if (one != null) all.add(one);
        }
        return all;
    }

    static void setHeld(ServerPlayer player, List<Held> all) {
        StringBuilder out = new StringBuilder();
        for (Held one : all) out.append(one.save()).append('\n');
        player.getPersistentData().putString(FRAGMENTS, out.toString());
        showHeld(player);
    }

    static int capacity(Player player) {
        return Beyonder.hasSequence(player, AngelOfRedemption.ETERNAL_AEON) ? HELD_AEON
                : Beyonder.hasSequence(player, AngelOfRedemption.SINNER) ? HELD_SINNER : HELD_FATE_APPROPRIATOR;
    }

    static void keep(ServerPlayer player, Held one) {
        List<Held> all = new ArrayList<>(held(player));
        all.add(one);
        setHeld(player, all);
    }

    /** The fragments this creature has to give. */
    static List<Held> offers(LivingEntity target) {
        List<Held> out = new ArrayList<>();
        // Luck and Hex are separate bars now: a creature can offer both a Fortune and a Misfortune fragment.
        double luck = net.lukario.circleofinevitability.fate.LuckUse.luck(target), hex = net.lukario.circleofinevitability.fate.LuckUse.hex(target);
        long fortune = Math.round(Math.min(FORTUNE_BAR_TAKEN, net.lukario.circleofinevitability.fate.LuckUse.fortune(target)));
        if (luck > 0 || fortune > 0) out.add(new Held(Fragment.FORTUNE, Math.min(FORTUNE_TAKEN, luck), fortune > 0 ? String.valueOf(fortune) : ""));
        if (hex > 0 || Misfortune.level(target) > 0)
            out.add(new Held(Fragment.MISFORTUNE, Math.min(FORTUNE_TAKEN, hex),
                    Misfortune.level(target) > 0 ? String.valueOf(Misfortune.level(target)) : ""));
        if (target.isBaby()) out.add(new Held(Fragment.YOUTH, 0, ""));
        if (flies(target)) out.add(new Held(Fragment.FLIGHT, 0, ""));
        out.add(new Held(Fragment.VIGOR, Math.round(target.getMaxHealth() * VIGOR_SHARE), ""));
        return out;
    }

    /** A fragment's note as a number (0 when empty or broken: older saves). */
    private static double number(String note) {
        try { return note.isEmpty() ? 0 : Double.parseDouble(note); }
        catch (NumberFormatException broken) { return 0; }
    }

    static boolean flies(LivingEntity entity) {
        if (entity instanceof Player player) return Flight.has(player) || player.getAbilities().flying && !player.isCreative();
        return FLIERS.contains(entity.getType());
    }

    /** Seconds it takes to pull a fragment of this kind out (before a stronger target's doubling). */
    static int weight(Fragment kind) {
        return switch (kind) {
            case FORTUNE, MISFORTUNE -> 2;
            case YOUTH, FLIGHT -> 4;
            case VIGOR -> 6;
            case DEATH -> 0;
        };
    }

    /** The fragment comes out of its source: the source loses what it carries. */
    static void take(LivingEntity source, Held one) {
        switch (one.kind()) {
            case FORTUNE -> {
                net.lukario.circleofinevitability.fate.LuckUse.spend(source, one.amount());
                if (!one.note().isEmpty()) net.lukario.circleofinevitability.fate.FortuneBars.spend(source, net.lukario.circleofinevitability.fate.FortuneBars.Bar.FORTUNE, number(one.note()));
            }
            case MISFORTUNE -> {
                net.lukario.circleofinevitability.fate.LuckUse.cleanse(source, one.amount());
                net.lukario.circleofinevitability.fate.LuckUse.clearMisfortune(source);       // the curse and its bar go with the fragment
            }
            case YOUTH -> grow(source);
            case FLIGHT -> ground(source, FLIGHT_TICKS);
            case VIGOR -> timedModifier(source, Attributes.MAX_HEALTH, VIGOR_LOST, -one.amount(), VIGOR_LOST_UNTIL, VIGOR_TICKS);
            case DEATH -> { }
        }
    }

    /** The fragment goes into a creature: it gets what it carries. */
    static void give(ServerPlayer caster, LivingEntity target, Held one, ServerLevel sl) {
        switch (one.kind()) {
            case FORTUNE -> {
                net.lukario.circleofinevitability.fate.LuckUse.bless(target, one.amount());
                if (!one.note().isEmpty()) net.lukario.circleofinevitability.fate.LuckUse.addFortune(target, number(one.note()));
            }
            case MISFORTUNE -> {
                net.lukario.circleofinevitability.fate.LuckUse.curse(target, one.amount());
                int levels = (int) number(one.note());     // its levels fill the Misfortune bar again (Misfortune.add)
                if (levels > 0) Misfortune.add(target, caster, levels, Misfortune.MAX_LEVEL, 6000);
            }
            case YOUTH -> {
                if (target instanceof Player) timedModifier(target, Attributes.SCALE, YOUTH_GIVEN, -0.5, YOUTH_UNTIL, YOUTH_TICKS);
                else makeYoung(target);
            }
            case FLIGHT -> {
                target.getPersistentData().remove(GROUNDED_UNTIL);
                if (target instanceof Player player) Flight.grant(player, FLIGHT_TICKS);
                else target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 120, 0));
            }
            case VIGOR -> {
                timedModifier(target, Attributes.MAX_HEALTH, VIGOR_GIVEN, one.amount(), VIGOR_GIVEN_UNTIL, VIGOR_TICKS);
                target.heal((float) one.amount());
            }
            case DEATH -> deathComes(caster, target, one, sl);
        }
        AngelOfRedemptionFx.fragment(sl, one.kind(), AngelOfRedemption.chest(target).add(0, 0.6, 0), 24);
    }

    private static void grow(LivingEntity entity) {
        if (entity instanceof AgeableMob ageable) ageable.setAge(0);
        else if (entity instanceof Zombie zombie) zombie.setBaby(false);
    }

    private static void makeYoung(LivingEntity entity) {
        if (entity instanceof AgeableMob ageable) ageable.setAge(-24000);
        else if (entity instanceof Zombie zombie) zombie.setBaby(true);
        else timedModifier(entity, Attributes.SCALE, YOUTH_GIVEN, -0.5, YOUTH_UNTIL, YOUTH_TICKS);
    }

    /** Cannot fly for a while: a flying mob is pulled down, a flying player falls. */
    static void ground(LivingEntity entity, int ticks) {
        entity.getPersistentData().putLong(GROUNDED_UNTIL, entity.level().getGameTime() + ticks);
        if (entity instanceof Player player) {
            Flight.end(player);
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().flying = false;
                player.getAbilities().mayfly = false;
                player.onUpdateAbilities();
            }
        }
    }

    static boolean grounded(LivingEntity entity) {
        return entity.getPersistentData().getLongOr(GROUNDED_UNTIL, 0L) > entity.level().getGameTime();
    }

    /** A modifier that comes off by itself after 'ticks' (checked every second by the creature's own tick). */
    private static void timedModifier(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                      Identifier id, double amount, String untilKey, int ticks) {
        var instance = entity.getAttribute(attribute);
        double had = instance != null && instance.getModifier(id) != null ? instance.getModifier(id).amount() : 0;
        boolean scale = attribute == Attributes.SCALE;
        Physique.keep(entity, attribute, id, scale ? Math.max(-0.75, had + amount) : had + amount,
                scale ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE : AttributeModifier.Operation.ADD_VALUE, true);
        entity.getPersistentData().putLong(untilKey, entity.level().getGameTime() + ticks);
    }

    /** A given death: five seconds later it comes for the creature. */
    private static void deathComes(ServerPlayer caster, LivingEntity target, Held one, ServerLevel sl) {
        target.getPersistentData().putString(DEATH_COMING, one.note());
        String tag = AngelOfRedemptionFx.tagFor("death_coming");
        AngelOfRedemptionFx.wear(sl, target, AngelOfRedemptionFx.DESTINED_FATE.color(AngelOfRedemptionFx.TULIP_CRIMSON).scale(0.6f).fade(4, 6),
                new Vec3(0, target.getBbHeight() + 0.5, 0), DEATH_DELAY, tag);
        if (target instanceof ServerPlayer victim) Spells.tell(victim, Component.literal("Something is coming for you: " + one.note() + "."));
        AngelOfRedemptionFx.sound(sl, target.position(), "death_coming", 1f, 1f);
        Later.run(sl, DEATH_DELAY, () -> {
            boolean broken = target.getPersistentData().getStringOr(DEATH_COMING, "").isEmpty();      // A New Possibility
            target.getPersistentData().remove(DEATH_COMING);
            if (broken || !target.isAlive()) return;
            deathLook(sl, target);
            if (target instanceof Player) Spells.strikeTrue(caster, target, target.getMaxHealth() * DEATH_PLAYER);
            else if (Spells.isBoss(target)) Spells.strikeTrue(caster, target, target.getMaxHealth() * DEATH_BOSS);
            else if (target.getMaxHealth() <= DEATH_KILLS_UP_TO) Spells.strikeTrue(caster, target, target.getHealth() + target.getMaxHealth());
            else Spells.strikeTrue(caster, target, target.getMaxHealth() * DEATH_PLAYER);
        });
    }

    // =========================
    // Fate Observation
    // =========================

    static AbilityWheel.Result fateObservation(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimLiving(player, sl, OBSERVE_RANGE, false, e -> e != player);
        if (target == null) {
            Spells.tell(player, Component.literal("Look at a creature to read its River of Fate."));
            return AbilityWheel.Result.REFUSED;
        }
        player.getPersistentData().putString(OBSERVED, target.getStringUUID());
        player.getPersistentData().putLong(OBSERVED_AT, sl.getGameTime());
        ParticleShapes.modelOnFor(player, AngelOfRedemptionFx.RIVER_OF_FATE.lifetime(OBSERVE_TICKS).fade(6, 10), target, new Vec3(0, 0.05, 0), target.getYRot(), 0f, 0f);
        observeLook(player, target);
        int theirs = Beyonders.sequenceOf(target);
        boolean greater = theirs >= 0 && theirs <= AngelOfRedemption.sequenceOf(player) - 2 || Spells.isBoss(target);
        for (Component line : reading(player, sl, target, greater)) player.sendSystemMessage(line);
        if (greater && !Beyonder.hasSequence(player, AngelOfRedemption.CIRCLE_INHABITANT)) {
            Madness.add(target, player, OBSERVE_MADNESS);
            Spells.tell(player, Component.literal("The river of something greater than you hurts to look at."));
        }
        return AbilityWheel.Result.DONE;
    }

    /** True if this player read 'target''s River of Fate in the last minute. */
    static boolean observedLately(Player player, LivingEntity target) {
        return target.getStringUUID().equals(player.getPersistentData().getStringOr(OBSERVED, ""))
                && player.level().getGameTime() - player.getPersistentData().getLongOr(OBSERVED_AT, 0L) <= OBSERVED_FRESH;
    }

    /** The three columns of a reading: Past, Present, Future. What a stronger Beyonder did is blurred. */
    static List<Component> reading(ServerPlayer player, ServerLevel sl, LivingEntity target, boolean blurred) {
        List<Component> out = new ArrayList<>();
        out.add(Component.literal("The River of Fate of " + target.getName().getString()).withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD));
        out.add(Component.literal("Past").withStyle(ChatFormatting.GOLD));
        var hurtBy = target.getLastHurtByMob();
        out.add(line(blurred, "Last hurt by: " + (hurtBy == null ? "nothing lately" : hurtBy.getName().getString())));
        var cast = Casts.last(target);
        out.add(line(blurred, "Last cast: " + (cast == null ? "nothing" : cast.name())));
        int kills = 0;
        for (Fallen.Body body : Fallen.near(sl, target.position(), 64, Fallen.KEEP_TICKS))
            if (target.getUUID().equals(body.killer())) kills++;
        out.add(line(blurred, "Killed lately: " + kills));
        out.add(Component.literal("Present").withStyle(ChatFormatting.WHITE));
        out.add(line(false, String.format(Locale.ROOT, "Health %.0f/%.0f, luck %+.0f, Misfortune %d, Madness %d",
                target.getHealth(), target.getMaxHealth(), Luck.balance(target), Misfortune.level(target), Madness.get(target))));
        out.add(line(false, net.lukario.circleofinevitability.fate.LuckUse.describe(target)));
        out.add(line(false, Beyonders.describe(target)));
        for (var effect : target.getActiveEffects()) out.add(line(false, effect.getEffect().value().getDisplayName().getString()));
        out.add(Component.literal("Future").withStyle(ChatFormatting.RED));
        List<String> dooms = new ArrayList<>();
        if (!target.getPersistentData().getStringOr(DEATH_COMING, "").isEmpty()) dooms.add("a death is coming for it");
        if (DeathWard.isArmed(target)) dooms.add("a death ward is armed");
        if (Substitute.isArmed(target)) dooms.add("a stand-in is armed");
        if (Misfortune.level(target) > 0) dooms.add("misfortune will find it");
        String ritual = target.getPersistentData().getStringOr(RITUAL, "");
        if (!ritual.isEmpty() && target.getPersistentData().getLongOr(RITUAL_UNTIL, 0L) > sl.getGameTime())
            dooms.add("its fate is bent toward " + ritual.toLowerCase(Locale.ROOT));
        double luck = Luck.balance(target);
        dooms.add(luck > 10 ? "its luck runs well" : luck < -10 ? "its luck runs badly" : "its luck runs even");
        for (String doom : dooms) out.add(line(blurred && dooms.size() > 1 && doom.startsWith("a "), doom));
        return out;
    }

    private static Component line(boolean blurred, String text) {
        if (!blurred) return Component.literal("  " + text).withStyle(ChatFormatting.GRAY);
        return Component.literal("  " + text).withStyle(style -> style.withObfuscated(true).withColor(ChatFormatting.DARK_GRAY));
    }

    // =========================
    // Fate Appropriation
    // =========================

    static AbilityWheel.Result fateAppropriation(ServerPlayer player, ServerLevel sl) {
        if (Countdown.isRunning(player)) {
            Spells.tell(player, Component.literal("You are already reaching into a river."));
            return AbilityWheel.Result.REFUSED;
        }
        boolean full = held(player).size() >= capacity(player);
        LivingEntity target = Spells.aimLiving(player, sl, TAKE_RANGE, false, e -> e != player);
        if (full && (target == null || steals(target).isEmpty())) {
            Spells.tell(player, Component.literal("Your body holds no more Fate Fragments. Give one away first."));
            return AbilityWheel.Result.REFUSED;
        }
        if (target == null) {
            Fallen.Body body = bodyAimed(player, sl);
            if (body == null) {
                Spells.tell(player, Component.literal("Look at a creature, or at a body that died in the last 30 seconds."));
                return AbilityWheel.Result.REFUSED;
            }
            if (!Fallen.take(body)) return AbilityWheel.Result.REFUSED;                 // its fate is locked: nothing raises it
            String cause = body.cause() == null || body.cause().isBlank() ? "a death" : body.cause();
            keep(player, new Held(Fragment.DEATH, body.maxHealth(), cause));
            AngelOfRedemptionFx.fragment(sl, Fragment.DEATH, body.where().add(0, 0.8, 0), 30);
            takeLook(sl, player, body.where().add(0, 0.8, 0), Fragment.DEATH);
            Spells.tell(player, Component.literal("You take the way it died: " + cause + "."));
            return AbilityWheel.Result.DONE;
        }
        List<Held> offers = full ? List.of() : offers(target);
        List<FortuneBars.Bar> steals = steals(target);
        AbilityList list = AbilityList.create("eternal_aeon_appropriation").title("Take from " + target.getName().getString()).glyphs(true);
        for (Held one : offers) list.row(one.kind().icon(), one.describe(), seconds(player, target, one.kind()) + " s");
        // luka 2026-12-19: steal its Luck or its Hex straight into your own bar (no Fate Fragment, no slot used)
        for (FortuneBars.Bar bar : steals) {
            Fragment look = bar == FortuneBars.Bar.LUCK ? Fragment.FORTUNE : Fragment.MISFORTUNE;
            list.row(look.icon(), "Steal its " + barName(bar) + " (" + Math.round(FortuneBars.get(target, bar)) + ") into your own",
                    seconds(player, target, look) + " s");
        }
        list.onPick((picker, picks) -> {
            int pick = picks.getFirst();
            if (pick < offers.size()) channel(picker, sl, target, offers.get(pick));
            else if (pick - offers.size() < steals.size()) steal(picker, sl, target, steals.get(pick - offers.size()));
        });
        list.open(player);
        return AbilityWheel.Result.DONE;
    }

    private static Fallen.Body bodyAimed(ServerPlayer player, ServerLevel sl) {
        Vec3 eye = player.getEyePosition();
        for (int step = 1; step <= TAKE_RANGE; step++) {
            List<Fallen.Body> near = Fallen.near(sl, eye.add(player.getLookAngle().scale(step)), 2.5, DEATH_BODY_AGE);
            if (!near.isEmpty()) return near.getFirst();
        }
        return null;
    }

    /** How long it takes this player to pull a fragment of this kind out of this target. */
    static int seconds(ServerPlayer player, LivingEntity target, Fragment kind) {
        if (Beyonder.hasSequence(player, AngelOfRedemption.CIRCLE_INHABITANT) && observedLately(player, target)) return 0;
        int base = weight(kind);
        int theirs = Beyonders.sequenceOf(target);
        int above = theirs >= 0 ? Math.max(0, AngelOfRedemption.sequenceOf(player) - theirs) : 0;
        if (Spells.isBoss(target)) above++;
        int seconds = Math.min(TAKE_MAX_SECONDS, base << Math.min(4, above));
        if (theirs >= 0 && theirs <= AngelOfRedemption.SINNER) seconds = Math.max(seconds, ANGEL_SECONDS);
        return seconds;
    }

    /** The bars Fate Appropriation can steal from 'target' right now: Luck and Hex, when it has any. */
    static List<FortuneBars.Bar> steals(LivingEntity target) {
        List<FortuneBars.Bar> out = new ArrayList<>();
        if (FortuneBars.get(target, FortuneBars.Bar.LUCK) > 0) out.add(FortuneBars.Bar.LUCK);
        if (FortuneBars.get(target, FortuneBars.Bar.HEX) > 0) out.add(FortuneBars.Bar.HEX);
        return out;
    }

    private static String barName(FortuneBars.Bar bar) {
        return bar == FortuneBars.Bar.LUCK ? "Luck" : "Hex";
    }

    /** Fate Appropriation's steal: hold the channel as for a fragment, then move all its Luck (or Hex) into yours. */
    static void steal(ServerPlayer player, ServerLevel sl, LivingEntity target, FortuneBars.Bar bar) {
        Fragment look = bar == FortuneBars.Bar.LUCK ? Fragment.FORTUNE : Fragment.MISFORTUNE;
        channel(player, sl, target, look, () -> finishSteal(player, sl, target, bar));
    }

    /** Moves all of 'target''s 'bar' into the player's (their Luck resistance still cuts it; never overfills). */
    static double finishSteal(ServerPlayer player, ServerLevel sl, LivingEntity target, FortuneBars.Bar bar) {
        double have = FortuneBars.get(target, bar);
        double taken = FortuneBars.transfer(target, player, bar, have);
        if (taken <= 0) {
            Spells.tell(player, Component.literal(have <= 0 ? "It has no " + barName(bar) + " left."
                    : "Your " + barName(bar) + " is already full."));
            return 0;
        }
        Fragment look = bar == FortuneBars.Bar.LUCK ? Fragment.FORTUNE : Fragment.MISFORTUNE;
        AngelOfRedemptionFx.fragment(sl, look, AngelOfRedemption.chest(target).add(0, 0.6, 0), 30);
        takeLook(sl, player, AngelOfRedemption.chest(target).add(0, 0.6, 0), look);
        Spells.tell(player, Component.literal("You steal " + Math.round(taken) + " " + barName(bar) + " from "
                + target.getName().getString() + "."));
        AngelOfRedemption.counted(player, sl);
        return taken;
    }

    /** Hold the channel: the target within reach, and you must not attack it. */
    static void channel(ServerPlayer player, ServerLevel sl, LivingEntity target, Held one) {
        channel(player, sl, target, one.kind(), () -> finishTake(player, sl, target, one));
    }

    /** The channel itself: 'kind' sets how long it takes and how it looks, 'finish' runs once it is held through. */
    static void channel(ServerPlayer player, ServerLevel sl, LivingEntity target, Fragment kind, Runnable finish) {
        int seconds = seconds(player, target, kind);
        if (seconds <= 0) {
            finish.run();
            return;
        }
        if (Countdown.isRunning(player)) return;
        player.getPersistentData().putString(TAKING, target.getStringUUID());
        String tag = AngelOfRedemptionFx.tagFor("take");
        AngelOfRedemptionFx.river(sl, target, seconds * 20 + 10, tag);
        Countdown.seconds(seconds).colors(0xDCE2F4, 0xC2324B)
                .onSecond(left -> AngelOfRedemptionFx.sound(sl, target.position(), "fate_pull", 0.8f, Math.max(0.7f, 1.25f - left * 0.06f)))
                .onTick(left -> { if (left % 4 == 0) pullLook(sl, player, target, kind); })
                .keepWhile(() -> player.isAlive() && target.isAlive() && target.distanceTo(player) <= TAKE_RANGE
                        && player.getPersistentData().contains(TAKING))
                .onFinish(() -> {
                    player.getPersistentData().remove(TAKING);
                    finish.run();
                })
                .onCancel(() -> {
                    player.getPersistentData().remove(TAKING);
                    ParticleShapes.clearModels(sl, target, tag);
                    Spells.tell(player, Component.literal("The river slipped through your fingers."));
                })
                .start(player);
    }

    static void finishTake(ServerPlayer player, ServerLevel sl, LivingEntity target, Held offered) {
        if (held(player).size() >= capacity(player)) return;
        Held one = fresh(target, offered.kind());
        if (one == null) {
            Spells.tell(player, Component.literal("That fate is no longer there."));
            return;
        }
        take(target, one);
        keep(player, one);
        AngelOfRedemptionFx.fragment(sl, one.kind(), AngelOfRedemption.chest(target).add(0, 0.6, 0), 30);
        takeLook(sl, player, AngelOfRedemption.chest(target).add(0, 0.6, 0), one.kind());
        Spells.tell(player, Component.literal("You take " + one.describe() + " from " + target.getName().getString() + "."));
        AngelOfRedemption.counted(player, sl);
    }

    /** What this creature has of this kind right now (its luck may have changed since the list opened). */
    private static Held fresh(LivingEntity target, Fragment kind) {
        for (Held one : offers(target)) if (one.kind() == kind) return one;
        return null;
    }

    // =========================
    // Fate Exchange
    // =========================

    static AbilityWheel.Result fateExchange(ServerPlayer player, ServerLevel sl) {
        List<Held> mine = held(player);
        if (mine.isEmpty()) {
            Spells.tell(player, Component.literal("You hold no Fate Fragment to give."));
            return AbilityWheel.Result.REFUSED;
        }
        if (Countdown.isRunning(player)) {
            Spells.tell(player, Component.literal("You are already in the middle of something."));
            return AbilityWheel.Result.REFUSED;
        }
        LivingEntity aimed = Spells.aimLiving(player, sl, TAKE_RANGE, false, e -> e != player);
        LivingEntity target = aimed == null ? player : aimed;
        AbilityList list = AbilityList.create("eternal_aeon_exchange_give")
                .title("Give " + (target == player ? "yourself" : target.getName().getString()) + " which fate?").glyphs(true);
        for (Held one : mine) list.row(one.kind().icon(), one.describe(), "");
        list.onPick((picker, picks) -> {
            Held given = held(picker).size() > picks.getFirst() ? held(picker).get(picks.getFirst()) : null;
            if (given == null) return;
            if (given.kind() == Fragment.DEATH && target == picker) {
                Spells.tell(picker, Component.literal("You will not give yourself a death."));
                return;
            }
            if (target == picker) {
                exchange(picker, sl, target, picks.getFirst(), null);
                return;
            }
            List<Held> theirs = offers(target);
            AbilityList back = AbilityList.create("eternal_aeon_exchange_take").title("Take which fate back?").glyphs(true);
            back.row(AngelOfRedemptionFx.icon("fate_exchange"), "Nothing", "Only give");
            for (Held one : theirs) back.row(one.kind().icon(), one.describe(), "");
            back.onPick((p2, picks2) -> {
                int i = picks2.getFirst();
                Held wanted = i == 0 ? null : theirs.get(i - 1);
                boolean instant = wanted == null || wanted.kind() == given.kind() || Beyonder.hasSequence(p2, AngelOfRedemption.CIRCLE_INHABITANT);
                if (instant) exchange(p2, sl, target, picks.getFirst(), wanted);
                else Countdown.seconds(EXCHANGE_SECONDS).colors(0xDCE2F4, 0xC2324B)
                        .keepWhile(() -> p2.isAlive() && target.isAlive() && target.distanceTo(p2) <= TAKE_RANGE)
                        .onFinish(() -> exchange(p2, sl, target, picks.getFirst(), wanted))
                        .onCancel(() -> Spells.tell(p2, Component.literal("The exchange was broken.")))
                        .start(p2);
            });
            back.open(picker);
        });
        list.open(player);
        return AbilityWheel.Result.DONE;
    }

    /** Gives fragment 'index' to the target and, if wanted, takes one of its fates back. */
    static boolean exchange(ServerPlayer player, ServerLevel sl, LivingEntity target, int index, Held wanted) {
        List<Held> mine = new ArrayList<>(held(player));
        if (index < 0 || index >= mine.size() || !target.isAlive()) return false;
        Held given = mine.remove(index);
        Held back = wanted == null ? null : fresh(target, wanted.kind());
        if (back != null) take(target, back);
        setHeld(player, mine);
        give(player, target, given, sl);
        if (back != null) keep(player, back);
        exchangeLook(sl, player, target, given.kind(), back == null ? null : back.kind());
        Spells.tell(player, Component.literal("You give " + given.describe() + (back == null ? "" : " and take back " + back.describe()) + "."));
        AngelOfRedemption.counted(player, sl);
        return true;
    }

    // =========================
    // Magnified Fate
    // =========================

    static AbilityWheel.Result magnifiedFate(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimLiving(player, sl, MAGNIFY_RANGE, false, e -> e != player);
        if (target == null) {
            Spells.tell(player, Component.literal("Look at a creature whose fate you will lean on."));
            return AbilityWheel.Result.REFUSED;
        }
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.FATE_SYMBOL, target.getEyePosition().add(0, 0.7, 0), player.getYRot(),
                AngelOfRedemptionFx.TULIP_CRIMSON, 0.6f, 30);
        magnifyLook(sl, target);
        int when = player.getRandom().nextInt(MAGNIFY_WINDOW);
        Later.run(sl, when, () -> {
            if (!target.isAlive()) return;
            String what = MagnifiedFates.befall(player, target, sl);
            Spells.tell(player, Component.literal(target.getName().getString() + ": " + what.toLowerCase(Locale.ROOT) + "."));
        });
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Fate Ritual
    // =========================

    static AbilityWheel.Result fateRitual(ServerPlayer player, ServerLevel sl) {
        if (Countdown.isRunning(player)) {
            Spells.tell(player, Component.literal("You are already in the middle of a rite."));
            return AbilityWheel.Result.REFUSED;
        }
        if (!hasTulip(player)) {
            Spells.tell(player, Component.literal("A Fate Ritual needs a tulip."));
            return AbilityWheel.Result.REFUSED;
        }
        List<LivingEntity> connected = new ArrayList<>(Connection.all(player, RITUAL_CONNECTION));
        LivingEntity aimed = Spells.aimLiving(player, sl, TAKE_RANGE, false, e -> e != player);
        if (aimed != null && !connected.contains(aimed)) connected.addFirst(aimed);
        connected.removeIf(e -> e.level() != player.level());
        if (connected.isEmpty()) {
            Spells.tell(player, Component.literal("You have no mystical connection to anyone: touch them first."));
            return AbilityWheel.Result.REFUSED;
        }
        AbilityList list = AbilityList.create("eternal_aeon_fate_ritual").title("Whose fate?").glyphs(true);
        for (LivingEntity one : connected) list.row(AngelOfRedemptionFx.icon("fate_ritual"), one.getName().getString(), Math.round(one.distanceTo(player)) + " blocks");
        list.onPick((picker, picks) -> {
            LivingEntity target = connected.get(picks.getFirst());
            AbilityList ways = AbilityList.create("eternal_aeon_fate_direction").title("Bend it toward...").glyphs(true);
            for (Direction direction : Direction.values()) ways.row(AngelOfRedemptionFx.icon("fate_ritual"), direction.title, direction.words);
            ways.onPick((p2, picks2) -> rite(p2, sl, target, Direction.values()[picks2.getFirst()]));
            ways.open(picker);
        });
        list.open(player);
        return AbilityWheel.Result.DONE;
    }

    static boolean hasTulip(Player player) {
        if (player.isCreative()) return true;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (tulip(inventory.getItem(i))) return true;
        return false;
    }

    private static boolean tulip(ItemStack stack) {
        return stack.is(Items.RED_TULIP) || stack.is(Items.ORANGE_TULIP) || stack.is(Items.WHITE_TULIP) || stack.is(Items.PINK_TULIP);
    }

    private static void rite(ServerPlayer player, ServerLevel sl, LivingEntity target, Direction direction) {
        if (Countdown.isRunning(player)) return;
        String tag = AngelOfRedemptionFx.tagFor("fate_ritual");
        Vec3 spot = player.position();
        int seconds = AngelOfRedemption.riteSeconds(player, RITUAL_SECONDS);
        AngelOfRedemptionFx.floor(sl, AngelOfRedemptionFx.DANCE_RING, spot, 1.6, AngelOfRedemptionFx.TULIP_CRIMSON, seconds * 20 + 10, 2f, tag);
        Countdown.seconds(seconds).colors(0xC2324B, 0xDCE2F4)
                .onSecond(left -> AngelOfRedemptionRituals.riteLook(sl, player, seconds - left))
                .keepWhile(() -> player.isAlive() && target.isAlive())
                .onFinish(() -> {
                    if (!hasTulip(player)) return;
                    if (!player.isCreative()) {
                        var inventory = player.getInventory();
                        for (int i = 0; i < inventory.getContainerSize(); i++)
                            if (tulip(inventory.getItem(i))) { inventory.getItem(i).shrink(1); break; }
                    }
                    bend(player, target, direction, AngelOfRedemption.ritualTicks(player, RITUAL_TICKS));
                })
                .onCancel(() -> {
                    ParticleShapes.clearModels(sl, spot, tag);
                    Spells.tell(player, Component.literal("The rite was broken."));
                })
                .start(player);
    }

    /** The fate is bent: for 'ticks' it leans the chosen way. One Fate Ritual on a creature at a time (a new one replaces it). */
    static void bend(ServerPlayer caster, LivingEntity target, Direction direction, int ticks) {
        var data = target.getPersistentData();
        data.putString(RITUAL, direction.name());
        data.putLong(RITUAL_UNTIL, target.level().getGameTime() + ticks);
        switch (direction) {
            case MISFORTUNE -> net.lukario.circleofinevitability.fate.LuckUse.curse(target, RITUAL_LUCK);
            case FORTUNE -> net.lukario.circleofinevitability.fate.LuckUse.bless(target, RITUAL_LUCK);
            case WEARINESS -> {
                target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, ticks, 0));
                target.addEffect(new MobEffectInstance(MobEffects.HUNGER, ticks, 0));
            }
            default -> { }
        }
        if (target.level() instanceof ServerLevel tl) {
            AngelOfRedemptionFx.sigilOnChest(tl, target, 60, AngelOfRedemptionFx.tagFor("bent"));
            AngelOfRedemptionFx.flash(tl, AngelOfRedemptionFx.FATE_SYMBOL, target.getEyePosition().add(0, 0.7, 0), target.getYRot(), AngelOfRedemptionFx.TULIP_CRIMSON, 0.6f, 40);
            bentLook(tl, target, direction);
        }
        Spells.tell(caster, Component.literal(target.getName().getString() + "'s fate bends toward " + direction.title.toLowerCase(Locale.ROOT) + "."));
        if (caster.level() instanceof ServerLevel sl) AngelOfRedemption.counted(caster, sl);
    }

    static Direction bent(LivingEntity entity) {
        var data = entity.getPersistentData();
        String name = data.getStringOr(RITUAL, "");
        if (name.isEmpty()) return null;
        if (data.getLongOr(RITUAL_UNTIL, 0L) <= entity.level().getGameTime()) {
            data.remove(RITUAL);
            data.remove(RITUAL_UNTIL);
            return null;
        }
        try {
            return Direction.valueOf(name);
        } catch (IllegalArgumentException broken) {
            return null;
        }
    }

    // =========================
    // Looks and sounds (particles in AngelOfRedemptionFx, sounds in sounds/eternal_aeon/)
    // =========================

    /** Only the observer sees it: threads and drops of the creature's River of Fate flowing round its feet. */
    static void observeLook(ServerPlayer player, LivingEntity target) {
        var random = player.getRandom();
        Vec3 feet = target.position().add(0, 0.15, 0);
        double r = Math.max(0.8, target.getBbWidth() + 0.4);
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            ParticleShapes.spawnFor(player, i % 2 == 0 ? AngelOfRedemptionFx.THREAD : AngelOfRedemptionFx.DROP.gravity(0f),
                    feet.add(out.scale(r)).add(0, random.nextDouble() * 0.3, 0), new Vec3(-out.z, 0.01, out.x).scale(0.08));
        }
        AngelOfRedemptionFx.soundFor(player, "fate_observation", 0.9f, 1f);
    }

    /** Each moment of the channel: the fragment's color flows out of the target into you. */
    static void pullLook(ServerLevel sl, ServerPlayer player, LivingEntity target, Fragment kind) {
        AngelOfRedemptionFx.fateStream(sl, AngelOfRedemption.chest(target), AngelOfRedemption.chest(player), kind.color(), 1.5);
    }

    /** A Fate Fragment comes free at 'at': shards in its color burst and fly into the taker. */
    static void takeLook(ServerLevel sl, ServerPlayer player, Vec3 at, Fragment kind) {
        AngelOfRedemptionFx.shards(sl, at, kind.color(), 14, 0.25);
        AngelOfRedemptionFx.fateStream(sl, at, AngelOfRedemption.chest(player), kind.color(), 4);
        if (kind == Fragment.DEATH) AngelOfRedemptionFx.spiritSwirl(sl, at, 5, 1, false);
        AngelOfRedemptionFx.sound(sl, at, "fate_fragment", 1f, 1f);
    }

    /** Two fates trade places: one stream to the target in the given fragment's color, one back in the other's. */
    static void exchangeLook(ServerLevel sl, ServerPlayer player, LivingEntity target, Fragment given, Fragment back) {
        if (target != player) {
            AngelOfRedemptionFx.fateStream(sl, AngelOfRedemption.chest(player), AngelOfRedemption.chest(target), given.color(), 4);
            if (back != null) AngelOfRedemptionFx.fateStream(sl, AngelOfRedemption.chest(target), AngelOfRedemption.chest(player), back.color(), 4);
        }
        AngelOfRedemptionFx.shards(sl, AngelOfRedemption.chest(target), given.color(), 10, 0.2);
        AngelOfRedemptionFx.sound(sl, target.position(), "fate_exchange", 1f, 1f);
    }

    /** The given Death lands: thorns, ash and the end mark over it, and a deeper toll. */
    static void deathLook(ServerLevel sl, LivingEntity target) {
        Vec3 chest = AngelOfRedemption.chest(target);
        ParticleShapes.spawn(sl, AngelOfRedemptionFx.MARK, target.getEyePosition().add(0, 0.8, 0));
        AngelOfRedemptionFx.thornBurst(sl, chest, 16, 0.35);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.ASH, chest, 14, 0.5, 0.03);
        AngelOfRedemptionFx.sound(sl, target.position(), "death_coming", 1.2f, 0.75f);
    }

    /** Misfortune leaned on: red cracks and ash gathering over the creature. Mobs use it too. */
    static void magnifyLook(ServerLevel sl, LivingEntity target) {
        Vec3 head = target.getEyePosition().add(0, 0.4, 0);
        AngelOfRedemptionFx.cracks(sl, AngelOfRedemption.chest(target), AngelOfRedemptionFx.MISFORTUNE_RED, 6, 0.45);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.ASH, head, 10, 0.4, 0.01);
        AngelOfRedemptionFx.sound(sl, target.position(), "magnified_fate", 1f, 1f);
    }

    /** A fate bent by the Fate Ritual, the look leaning the way it was bent. */
    static void bentLook(ServerLevel sl, LivingEntity target, Direction direction) {
        Vec3 chest = AngelOfRedemption.chest(target);
        switch (direction) {
            case FORTUNE -> ParticleShapes.burst(sl, AngelOfRedemptionFx.CLOVER, chest, 10, 0.04, 0.12);
            case MISFORTUNE -> AngelOfRedemptionFx.cracks(sl, chest, AngelOfRedemptionFx.MISFORTUNE_RED, 6, 0.4);
            case WEARINESS -> AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.ASH, chest, 14, 0.5, 0.02);
            case PERIL -> AngelOfRedemptionFx.thornBurst(sl, chest, 10, 0.3);
            case SOLITUDE -> AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.MOTE, chest, 12, 0.6, 0.04);
        }
        AngelOfRedemptionFx.fateStream(sl, chest.add(0, -0.8, 0), chest.add(0, 0.9, 0), AngelOfRedemptionFx.TULIP_CRIMSON, 6);
        AngelOfRedemptionFx.sound(sl, target.position(), "fate_bent", 1f, 1f);
    }

    // =========================
    // Ticks
    // =========================

    /** Once a second for an Eternal Aeon Beyonder: River Sense from Sequence 5. */
    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (!Beyonder.hasSequence(player, AngelOfRedemption.FATE_APPROPRIATOR) || player.tickCount % 60 != 0) return;
        List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RIVER_SENSE_RANGE),
                e -> e != player && e.isAlive() && worthTaking(e));
        near.sort(java.util.Comparator.comparingDouble(player::distanceToSqr));
        for (LivingEntity one : near.subList(0, Math.min(RIVER_SENSE_MAX, near.size())))
            ParticleShapes.modelOnFor(player, AngelOfRedemptionFx.RIVER_OF_FATE.lifetime(60).fade(10, 20), one,
                    new Vec3(0, 0.05, 0), one.getYRot(), 0f, 0f);
    }

    /** Carries a fragment worth taking: luck either way, Misfortune, youth or flight. */
    static boolean worthTaking(LivingEntity entity) {
        return net.lukario.circleofinevitability.fate.LuckUse.luck(entity) >= 10 || net.lukario.circleofinevitability.fate.LuckUse.hex(entity) >= 10 || net.lukario.circleofinevitability.fate.LuckUse.fortune(entity) >= 1
                || Misfortune.level(entity) > 0 || entity.isBaby() || flies(entity);
    }

    /** Every second for every living thing with something of this class on it. */
    static void livingSecond(LivingEntity entity, ServerLevel sl) {
        var data = entity.getPersistentData();
        long now = sl.getGameTime();
        if (data.contains(VIGOR_LOST_UNTIL) && data.getLongOr(VIGOR_LOST_UNTIL, 0L) <= now) {
            Physique.remove(entity, Attributes.MAX_HEALTH, VIGOR_LOST);
            data.remove(VIGOR_LOST_UNTIL);
        }
        if (data.contains(VIGOR_GIVEN_UNTIL) && data.getLongOr(VIGOR_GIVEN_UNTIL, 0L) <= now) {
            Physique.remove(entity, Attributes.MAX_HEALTH, VIGOR_GIVEN);
            data.remove(VIGOR_GIVEN_UNTIL);
        }
        if (data.contains(YOUTH_UNTIL) && data.getLongOr(YOUTH_UNTIL, 0L) <= now) {
            Physique.remove(entity, Attributes.SCALE, YOUTH_GIVEN);
            data.remove(YOUTH_UNTIL);
        }
        Direction direction = bent(entity);
        if (direction == null) return;
        long left = data.getLongOr(RITUAL_UNTIL, 0L) - now;
        switch (direction) {
            case MISFORTUNE -> {
                if (left % 1200 < 20) Misfortune.add(entity, (Player) null, 1, Misfortune.MAX_LEVEL, 1200);
            }
            case PERIL -> {
                for (Mob mob : sl.getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(PERIL_RANGE),
                        m -> m != entity && m.isAlive() && m instanceof Enemy && m.getTarget() != entity))
                    mob.setTarget(entity);
            }
            case SOLITUDE -> {
                for (TamableAnimal pet : sl.getEntitiesOfClass(TamableAnimal.class, entity.getBoundingBox().inflate(PERIL_RANGE),
                        p -> p.isTame() && p.isOwnedBy(entity)))
                    pet.setOrderedToSit(true);
            }
            default -> { }
        }
    }

    /** After a relog or a death: a half-done take is dropped; the fragments held are kept and shown again. */
    static void clearState(Player player) {
        player.getPersistentData().remove(TAKING);
        showHeld(player);
    }

    /** Puts the Fate Fragments counter on screen as the held fragments are (or takes it off when there are none). */
    static void showHeld(Player player) {
        List<Held> all = held(player);
        if (all.isEmpty()) HudCounter.hide(player, FRAGMENT_COUNTER);
        else HudCounter.show(player, FRAGMENT_COUNTER, all.getLast().kind().icon(), "Fate Fragments", all.size(), capacity(player), 0xDCE2F4);
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class FateEvents {

        /** Fate Fragments are kept through death (they have no timer either: they stay until given away). */
        @SubscribeEvent
        public static void onFateClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
            String held = event.getOriginal().getPersistentData().getStringOr(FRAGMENTS, "");
            if (!held.isEmpty()) event.getEntity().getPersistentData().putString(FRAGMENTS, held);
        }

        @SubscribeEvent
        public static void onFateLivingTick(LivingEvent.LivingTickEvent event) {
            LivingEntity entity = event.getEntity();
            if (!(entity.level() instanceof ServerLevel sl)) return;
            if (grounded(entity) && !(entity instanceof Player)) {
                Vec3 motion = entity.getDeltaMovement();
                if (!entity.onGround()) entity.setDeltaMovement(motion.x * 0.8, Math.min(motion.y, -0.35), motion.z * 0.8);
            }
            if (entity.tickCount % 20 == 0) livingSecond(entity, sl);
        }

        /** A fated miss; and you may not strike what you are taking a fate from. */
        @SubscribeEvent
        public static boolean onFateAttack(LivingAttackEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            if (event.getSource().getEntity() instanceof LivingEntity attacker) {
                if (event.getSource().getDirectEntity() == attacker && MagnifiedFates.missesNow(attacker)) return true;
                if (attacker instanceof ServerPlayer player
                        && event.getEntity().getStringUUID().equals(player.getPersistentData().getStringOr(TAKING, ""))) {
                    player.getPersistentData().remove(TAKING);
                    Spells.tell(player, Component.literal("You struck it: the river slips away."));
                }
            }
            return false;
        }

        @SubscribeEvent
        public static void onFateHurt(LivingHurtEvent event) {
            if (event.getSource().getEntity() instanceof LivingEntity attacker && bent(attacker) == Direction.FORTUNE)
                event.setAmount(event.getAmount() * RITUAL_FORTUNE_DAMAGE);
        }

        /** Solitude: villagers will not trade with it. */
        @SubscribeEvent
        public static boolean onFateInteract(PlayerInteractEvent.EntityInteractSpecific event) {
            if (event.getEntity().level().isClientSide() || !(event.getTarget() instanceof AbstractVillager)) return false;
            if (bent(event.getEntity()) != Direction.SOLITUDE) return false;
            if (event.getEntity() instanceof ServerPlayer player) Spells.tell(player, Component.literal("The villager turns away from you."));
            return true;
        }
    }

    /** For tests and other code: the UUID that the player is taking from, if any. */
    static UUID takingFrom(Player player) {
        String id = player.getPersistentData().getStringOr(TAKING, "");
        return id.isEmpty() ? null : UUID.fromString(id);
    }
}
