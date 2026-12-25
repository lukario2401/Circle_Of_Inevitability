package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.DamageWeb;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 5 of the Second Law Pathway, second half: the bodies that are not the only one. Divide and its Avatars (how they are made
 * and fight: SecondLawAvatars), Reservoir, Burst, and every way not to die: Embodiment (5), an Avatar (4), a Reservoir (5),
 * Virus Incarnation (0), in that order.
 */
final class SecondLawBodies implements SecondLawPart {

    // Divide
    static final int DIVIDE_COST = 4500, DIVIDE_COLONIES = 10;
    /** How many bodies, by Sequence 0 to 5. */
    static final int[] AVATARS = {6, 4, 3, 2, 1, 1};
    static final int GROW_TICKS = 30;
    static final double TRADE_RANGE = 64;
    /** The copy of Sequence 5: its share of the caster's health, how long it lasts, and what the caster misses until it is back. */
    static final float COPY_HEALTH = 0.4f, COPY_MISSES = 0.2f;
    static final int COPY_TICKS = 1200;
    /** An idle Avatar further from its owner than this steps up beside them. */
    static final double AVATAR_STRAYS = 40;

    // Reservoir
    static final int RESERVOIR_COST = 5000, RESERVOIR_COLONIES = 5;
    static final double RESERVOIR_RANGE = 24;
    static final float RESERVOIR_HEALTH = 0.5f;
    /** What stepping out takes from a boss or a player; anything else dies of it. */
    static final float GREAT_LOSES = 0.2f;

    // Burst
    static final int BURST_COST = 9000, BURST_COLONIES = 15;
    static final double BURST_DEATH_RADIUS = 8, BURST_SURE_RADIUS = 24, BURST_RANGE = 24;
    static final int BURST_SURE_TARGETS = 12, BURST_GATHER_TICKS = 8;
    static final float BURST_SURE_DAMAGE = 30f;

    // Not dying
    static final int EMBODIMENT_COLONIES = 15, EMBODIMENT_EVERY = 400;
    static final int VIRUS_COLONIES = 20;
    static final float VIRUS_HEALTH = 0.5f;

    private static final Identifier DIVIDED_ID = Physique.id("second_law_divided");
    private static final String COPY_TIMER = "second_law_copy", EMBODIMENT_TIMER = "second_law_embodiment";
    private static final int RGB = 0xB7C23A;

    /** One body besides the first: still growing while 'body' is null. */
    private static final class Other {
        final UUID owner;
        final int colonies;
        final long until;                                       // the copy of Sequence 5; else Long.MAX_VALUE
        SecondLawAvatars.@Nullable Body body;

        Other(UUID owner, int colonies, long until) {
            this.owner = owner;
            this.colonies = colonies;
            this.until = until;
        }
    }

    /** A part of someone, hidden in this creature. */
    private static final class Hidden {
        final UUID host;
        final String name;
        LivingEntity seen;

        Hidden(LivingEntity host) {
            this.host = host.getUUID();
            this.name = host.getDisplayName().getString();
            this.seen = host;
        }
    }

    private static final List<Other> OTHERS = new ArrayList<>();
    private static final Map<UUID, Hidden> RESERVOIRS = new HashMap<>();
    /** Until when a part of them is missing (Sequence 5), and when their body last closed round a killing blow (game time). */
    private static final Map<UUID, Long> MISSING = new HashMap<>(), EMBODIED = new HashMap<>();
    private static boolean sharing;                             // true while WE pass pain on

    @Override public void setUp() {
        // an Avatar knows its owner's friends from its enemies
        Spells.addSeparationCheck((one, other) -> one instanceof SecondLawAvatars.Body body && body.mind() instanceof ServerPlayer mind && Spells.isFriend(mind, other));
        Cases.addListener(new Cases.Listener() {
            @Override public void ended(Case c, Cases.End why) {
                if (why == Cases.End.CURED || why == Cases.End.BURNED) washedOut(c.victim, c.owner);
            }
        });
        Cleansing.addListener(one -> List.copyOf(RESERVOIRS.keySet()).forEach(owner -> washedOut(one, owner)));
    }

    // =========================
    // Asking
    // =========================

    /** The other bodies of this caster that stand somewhere, oldest first. */
    static List<LivingEntity> avatars(LivingEntity caster) {
        List<LivingEntity> found = new ArrayList<>();
        for (Other other : of(caster)) if (other.body != null && other.body.isAlive()) found.add(other.body);
        return found;
    }

    static boolean isAvatarOf(@Nullable LivingEntity entity, LivingEntity caster) {
        return entity instanceof SecondLawAvatars.Body body && body.owner.equals(caster.getUUID());
    }

    static boolean isAvatar(@Nullable Entity entity) {
        return entity instanceof SecondLawAvatars.Body;
    }

    /** Whose mind moves this body: an Avatar's owner, or itself. Strain and Colonies belong to the mind. */
    static LivingEntity mindOf(LivingEntity body) {
        ServerPlayer mind = body instanceof SecondLawAvatars.Body avatar ? avatar.mind() : null;
        return mind == null ? body : mind;
    }

    /** The Colonies that make up this caster's other bodies. */
    static int locked(LivingEntity caster) {
        int locked = 0;
        for (Other other : OTHERS) if (other.owner.equals(caster.getUUID())) locked += other.colonies;
        return locked;
    }

    /** Whether any body of the one behind this body holds a Decline open: two fields would rot everything twice as fast. */
    static boolean anyDeclines(LivingEntity body) {
        return everyBody(mindOf(body)).stream().anyMatch(SecondLawDecline::isOpen);
    }

    private static List<Other> of(LivingEntity caster) {
        return OTHERS.stream().filter(other -> other.owner.equals(caster.getUUID())).toList();
    }

    private static @Nullable ServerPlayer online(UUID id) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.getPlayerList().getPlayer(id);
    }

    private static void tell(LivingEntity who, String what) {
        Spells.tell(who, Component.literal(what));
    }

    // =========================
    // Divide
    // =========================

    static AbilityWheel.Result divide(ServerPlayer player, ServerLevel sl) {
        LivingEntity aimed = aimedAvatar(player, sl);
        if (aimed != null) return tradePlaces(player, aimed, sl) ? AbilityWheel.Result.DONE
                : SecondLaw.refuse(player, "One of you cannot stand where the other does.");
        int sequence = SecondLaw.sequenceOf(player), most = most(sequence);
        if (of(player).size() >= most) return SecondLaw.refuse(player, most == 1 ? "You are in two already." : "You cannot be in more than " + (most + 1) + " bodies.");
        if (MISSING.containsKey(player.getUUID())) return SecondLaw.refuse(player, "You have not grown back what you tore off last.");
        if (!Colonies.has(player, DIVIDE_COLONIES)) return SecondLaw.refuse(player, Colonies.tooFew(DIVIDE_COLONIES));
        return tearOff(player, sl) ? AbilityWheel.Result.DONE : SecondLaw.refuse(player, "There is no room for another you.");
    }

    static int most(int sequence) {
        return sequence < AVATARS.length ? AVATARS[sequence] : 0;
    }

    /** A limb falls beside them and grows into another them. False if there is no room for it. */
    static boolean tearOff(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.freeSpotNear(player, sl, player.position(), Spells.flatLook(player).add(Spells.rightOf(player)), 2);
        if (at == null) return false;
        Vec3 feet = Spells.groundAt(player, sl, at);
        if (at.y - feet.y > 3 || !Spells.fits(player, sl, feet)) feet = at;
        boolean copy = SecondLaw.sequenceOf(player) >= SecondLaw.CHILD_OF_DECAY;
        int paid = player.getAbilities().instabuild ? 0 : DIVIDE_COLONIES;
        Colonies.spend(player, DIVIDE_COLONIES);
        long until = copy ? sl.getGameTime() + GROW_TICKS + COPY_TICKS : Long.MAX_VALUE;
        Other other = new Other(player.getUUID(), paid, until);
        OTHERS.add(other);
        float health = (copy ? COPY_HEALTH : 1f) * player.getMaxHealth();
        if (copy) {
            MISSING.put(player.getUUID(), until);
            missing(player, true);
        }
        SecondLawFxHigher.divide(sl, player, feet, GROW_TICKS);
        Vec3 spot = feet;
        Later.run(sl, GROW_TICKS, () -> {
            if (!OTHERS.contains(other)) return;
            if (Spells.casterStillHere(player, sl)) other.body = SecondLawAvatars.stand(player, sl, spot, health, !copy);
            if (other.body == null) {
                comesBack(other);
                return;
            }
            SecondLawFxHigher.avatarStands(sl, other.body);
            if (copy) HudTimer.show(player, COPY_TIMER, "Copy", COPY_TICKS, RGB);
        });
        return true;
    }

    /** The body of theirs that they look at, whatever friend stands in the way. */
    private static @Nullable LivingEntity aimedAvatar(ServerPlayer player, ServerLevel sl) {
        Vec3 eye = player.getEyePosition(), to = Spells.aimPoint(player, sl, TRADE_RANGE);
        return avatars(player).stream().filter(one -> one.level() == sl)
                .filter(one -> one.getBoundingBox().inflate(0.4).contains(eye) || one.getBoundingBox().inflate(0.4).clip(eye, to).isPresent())
                .min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    /** False if either cannot stand where the other does, or is held. */
    static boolean tradePlaces(ServerPlayer player, LivingEntity avatar, ServerLevel sl) {
        Vec3 mine = player.position(), its = avatar.position();
        float yaw = player.getYRot();
        if (!Teleport.canGo(player) || !Teleport.canGo(avatar) || !Spells.fits(player, sl, its) || !Spells.fits(avatar, sl, mine)) return false;
        player.stopRiding();
        if (!Teleport.of(player).fallGuard(40).go(sl, its)) return false;
        Teleport.of(avatar).fallGuard(40).go(sl, mine);
        avatar.setYRot(yaw);
        SecondLawFxHigher.tradePlaces(sl, mine, its);
        return true;
    }

    // how one of them ends

    /** Called by a body that was killed: what it was made of is lost. */
    static void fell(SecondLawAvatars.Body body) {
        Other other = of(body);
        if (other != null) fallsApart(other);
        else body.discard();
    }

    private static @Nullable Other of(SecondLawAvatars.Body body) {
        for (Other other : OTHERS) if (other.body == body) return other;
        return null;
    }

    private static void fallsApart(Other other) {
        ServerPlayer owner = online(other.owner);
        if (other.body != null && other.body.level() instanceof ServerLevel sl) SecondLawFxHigher.avatarReturns(sl, other.body.position(), null);
        end(other);
        if (owner == null) return;
        HudTimer.hide(owner, COPY_TIMER);
        tell(owner, "One of your bodies is dead.");
    }

    /** It comes home: its Colonies are the caster's again, and so is the part of them that was missing. */
    private static void comesBack(Other other) {
        ServerPlayer owner = online(other.owner);
        SecondLawAvatars.Body body = other.body;
        float left = body == null ? 1f : body.getHealth() / body.getMaxHealth();
        if (body != null && body.level() instanceof ServerLevel sl) SecondLawFxHigher.avatarReturns(sl, body.position(), owner);
        end(other);
        if (owner == null) return;
        if (other.colonies > 0) Colonies.add(owner, other.colonies);
        if (other.until == Long.MAX_VALUE) return;
        HudTimer.hide(owner, COPY_TIMER);
        if (MISSING.remove(owner.getUUID()) == null) return;
        missing(owner, false);
        if (owner.isAlive()) owner.heal(owner.getMaxHealth() * COPY_MISSES * left);
    }

    private static void end(Other other) {
        OTHERS.remove(other);
        if (other.body == null) return;
        Curses.forget(other.body);
        SecondLawDecline.close(other.body);
        Likeness.takeOff(other.body);
        other.body.discard();
    }

    private static void missing(Player player, boolean on) {
        Physique.keep(player, Attributes.MAX_HEALTH, DIVIDED_ID, -COPY_MISSES, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on);
    }

    static void allComeBack(LivingEntity caster) {
        List.copyOf(of(caster)).forEach(SecondLawBodies::comesBack);
    }

    /** What Ragnarok asks for at its end: every Avatar and every Reservoir of this caster dies. */
    static void endAll(LivingEntity caster) {
        List.copyOf(of(caster)).forEach(SecondLawBodies::fallsApart);
        RESERVOIRS.remove(caster.getUUID());
    }

    // =========================
    // One mind, several bodies: what reaches all of them
    // =========================

    /** The caster and every body of theirs that stands. */
    private static List<LivingEntity> everyBody(LivingEntity mind) {
        List<LivingEntity> all = avatars(mind);
        all.addFirst(mind);
        return all;
    }

    /** A blow reaches one body only. But while a body shares its pain with others, that pain finds every body there is. */
    @Override public void damaged(LivingDamageEvent event) {
        if (sharing || OTHERS.isEmpty() || event.getAmount() <= 0) return;
        LivingEntity victim = event.getEntity(), mind = mindOf(victim);
        List<LivingEntity> bodies = everyBody(mind);
        if (bodies.size() < 2) return;
        List<LivingEntity> linked = DamageLink.sharedWith(victim);
        DamageWeb.Web web = DamageWeb.of(victim);
        if (web == null && linked.stream().allMatch(bodies::contains)) return;
        // never more than this body had to lose: a blow that kills one does not carry its whole weight on
        float pain = Math.min(event.getAmount(), victim.getHealth() + victim.getAbsorptionAmount());
        sharing = true;
        try {
            for (LivingEntity body : bodies) {
                if (body == victim || linked.contains(body) || web != null && DamageWeb.of(body) == web || !body.isAlive()) continue;
                body.invulnerableTime = 0;
                body.hurt(event.getSource().getEntity() instanceof LivingEntity by ? body.damageSources().indirectMagic(by, by) : body.damageSources().magic(), pain);
            }
        } finally {
            sharing = false;
        }
    }

    /** Curses find every body: when one of them is cursed (or cursed worse), so are the others. A cure helps only the one cured. */
    private static final class Curses {
        private interface Curse {
            float on(LivingEntity one);
            void pass(LivingEntity from, LivingEntity to);
        }

        private static final List<Curse> ALL = List.of(
                new Curse() {
                    @Override public float on(LivingEntity one) { return Misfortune.level(one); }
                    @Override public void pass(LivingEntity from, LivingEntity to) {
                        int level = Misfortune.level(from);
                        UUID by = Misfortune.sourceId(from);
                        Misfortune.add(to, by == null ? (Player) null : online(by), level - Misfortune.level(to), level, Math.max(1, Misfortune.ticksLeft(from)), Misfortune.isCatastrophe(from));
                    }
                },
                new Curse() {
                    @Override public float on(LivingEntity one) { return Vulnerable.extra(one); }
                    @Override public void pass(LivingEntity from, LivingEntity to) {
                        float open = Vulnerable.extra(from);
                        Vulnerable.add(to, open - Vulnerable.extra(to), open, Math.max(1, Vulnerable.ticksLeft(from)));
                    }
                },
                new Curse() {
                    @Override public float on(LivingEntity one) { return Corrosion.perSecond(one); }
                    @Override public void pass(LivingEntity from, LivingEntity to) { Corrosion.apply(to, (LivingEntity) null, Corrosion.perSecond(from), 0); }
                },
                new Curse() {
                    @Override public float on(LivingEntity one) { return Decay.depth(one); }
                    @Override public void pass(LivingEntity from, LivingEntity to) { Decay.apply(to, Math.max(1, Decay.ticksLeft(from)), Decay.depth(from)); }
                });

        /** What each body was cursed with a moment ago. */
        private static final Map<UUID, float[]> KNOWN = new HashMap<>();

        static void spread(List<LivingEntity> bodies) {
            if (bodies.size() < 2) {
                bodies.forEach(Curses::forget);
                return;
            }
            for (int i = 0; i < ALL.size(); i++) {
                Curse curse = ALL.get(i);
                for (LivingEntity body : bodies) {
                    float now = curse.on(body);
                    float[] known = KNOWN.get(body.getUUID());
                    if (known == null || now <= known[i] + 0.001f) continue;
                    for (LivingEntity other : bodies) if (other != body && curse.on(other) < now) curse.pass(body, other);
                }
            }
            for (LivingEntity body : bodies) {
                float[] now = new float[ALL.size()];
                for (int i = 0; i < now.length; i++) now[i] = ALL.get(i).on(body);
                KNOWN.put(body.getUUID(), now);
            }
        }

        static void forget(LivingEntity body) {
            KNOWN.remove(body.getUUID());
        }
    }

    static void spreadCurses(LivingEntity mind) {
        Curses.spread(everyBody(mind));
    }

    // =========================
    // Reservoir
    // =========================

    static AbilityWheel.Result reservoir(ServerPlayer player, ServerLevel sl) {
        LivingEntity host = Spells.aimEnemy(player, sl, RESERVOIR_RANGE);
        if (host == null || Cases.of(host, player) == null) return SecondLaw.refuse(player, "Look at a creature that is ill with your Strain.");
        Hidden before = RESERVOIRS.get(player.getUUID());
        if (before != null && before.host.equals(host.getUUID())) return SecondLaw.refuse(player, "A part of you is hidden in it already.");
        if (!Colonies.has(player, RESERVOIR_COLONIES)) return SecondLaw.refuse(player, Colonies.tooFew(RESERVOIR_COLONIES));
        Colonies.spend(player, RESERVOIR_COLONIES);
        hide(player, host, sl);
        tell(player, "A part of you is hidden in " + host.getDisplayName().getString() + (before == null ? "." : ", and no longer in " + before.name + "."));
        return AbilityWheel.Result.DONE;
    }

    /** A new one takes the place of the last. */
    static void hide(LivingEntity caster, LivingEntity host, ServerLevel sl) {
        RESERVOIRS.put(caster.getUUID(), new Hidden(host));
        SecondLawFxHigher.reservoir(sl, caster, host);
    }

    /** The creature a part of this caster is hidden in, if it is anywhere to be found now. */
    static @Nullable LivingEntity reservoirOf(LivingEntity caster) {
        Hidden hidden = RESERVOIRS.get(caster.getUUID());
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (hidden == null || server == null) return null;
        if (!hidden.seen.isRemoved()) return hidden.seen.isAlive() ? hidden.seen : null;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(hidden.host) instanceof LivingEntity found && found.isAlive()) return hidden.seen = found;
        }
        return null;
    }

    /** Cured, cleansed or burned clean: the part hidden in it is gone. */
    private static void washedOut(LivingEntity host, UUID owner) {
        Hidden hidden = RESERVOIRS.get(owner);
        if (hidden == null || !hidden.host.equals(host.getUUID())) return;
        RESERVOIRS.remove(owner);
        ServerPlayer player = online(owner);
        if (player != null) tell(player, "The part of you in " + hidden.name + " is gone.");
    }

    // =========================
    // Burst
    // =========================

    private static final AbilityMenu BURST_MENU = AbilityMenu.create("second_law_burst").title("What is the light?").iconSize(40).ring(62)
            .option(SecondLawFx.WHEEL + "burst_certain", "Certain Death", 0, 0, (p, level) -> burst(p, level, true))
            .description(p -> "It strikes everything within " + Math.round(BURST_DEATH_RADIUS) + " blocks, friends included.")
            .option(SecondLawFx.WHEEL + "burst_sure", "Sure Hit", 0, 0, (p, level) -> burst(p, level, false))
            .description(p -> "It finds up to " + BURST_SURE_TARGETS + " enemies within " + Math.round(BURST_SURE_RADIUS) + " blocks and no one else.");

    static AbilityWheel.Result burst(ServerPlayer player, ServerLevel sl) {
        String no = cannotBurst(player);
        if (no != null) return SecondLaw.refuse(player, no);
        BURST_MENU.open(player);
        return AbilityWheel.Result.FREE;                        // paid when the light is chosen
    }

    private static @Nullable String cannotBurst(ServerPlayer player) {
        if (!Colonies.has(player, BURST_COLONIES)) return Colonies.tooFew(BURST_COLONIES);
        return Teleport.canGo(player) ? null : "Something holds you together here.";
    }

    /** Chosen: false, and nothing is paid, if it cannot be done any more. */
    static boolean burst(ServerPlayer player, ServerLevel sl, boolean certainDeath) {
        if (!SecondLaw.isSecondLaw(player, SecondLaw.DOOMED_ONE) || !player.isAlive()) return false;
        String no = cannotBurst(player);
        if (no != null) {
            SecondLaw.refuse(player, no);
            return false;
        }
        if (!Spells.paySpirituality(player, BURST_COST)) return false;
        Colonies.spend(player, BURST_COLONIES);
        LivingEntity avatar = aimedAvatar(player, sl);
        Vec3 to = avatar == null ? Spells.blinkSpot(player, sl, BURST_RANGE) : Teleport.standNear(player, sl, avatar.position().add(Spells.flatLook(avatar)), 2);
        comeApart(player, sl, to == null ? player.position() : to, certainDeath);
        return true;
    }

    /** It comes apart as lances of light, and gathers again at 'to'. Certain to kill or certain to hit, never both. */
    static void comeApart(LivingEntity caster, ServerLevel sl, Vec3 to, boolean certainDeath) {
        Vec3 from = caster.getBoundingBox().getCenter();
        SecondLawFxHigher.burst(sl, caster, certainDeath, certainDeath ? BURST_DEATH_RADIUS : BURST_SURE_RADIUS);
        HiddenBody.hide(caster, BURST_GATHER_TICKS + 2);
        DeathSaves.grace(caster, BURST_GATHER_TICKS + 2);
        caster.stopRiding();
        List<LivingEntity> struck = certainDeath ? Spells.livingAround(caster, sl, from, BURST_DEATH_RADIUS) : Spells.enemiesAround(caster, sl, from, BURST_SURE_RADIUS);
        struck.removeIf(one -> Likeness.bodyOf(one) != null);
        struck.sort(Comparator.comparingDouble(caster::distanceToSqr));
        for (LivingEntity one : certainDeath ? struck : struck.subList(0, Math.min(BURST_SURE_TARGETS, struck.size()))) {
            SecondLawFxHigher.burstLance(sl, from, one, certainDeath);
            if (certainDeath) SecondLawDoom.touchedByDeath(caster, one);
            else SecondLawDoom.struckForSure(caster, one, BURST_SURE_DAMAGE * SecondLaw.growth(caster, SecondLaw.DOOMED_ONE));
        }
        Later.run(sl, BURST_GATHER_TICKS, () -> {
            if (!Spells.casterStillHere(caster, sl)) return;
            Teleport.of(caster).fallGuard(40).go(sl, to);
            SecondLawFxHigher.burstGathers(sl, caster, caster.position(), certainDeath);
        });
    }

    // =========================
    // Not dying
    // =========================

    /** One killing blow, one answer: the body closes, another body, a hidden part, any carrier at all. */
    @Override public boolean dying(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !SecondLaw.isSecondLaw(player, SecondLaw.CHILD_OF_DECAY)) return false;
        return cheatsDeath(player, event.getSource());
    }

    static boolean cheatsDeath(ServerPlayer player, DamageSource source) {
        if (SecondLawEnd.isForbidden(player) || !(player.level() instanceof ServerLevel sl)) return false;
        return embodied(player, sl, source) || wakesInAvatar(player, sl, source) || growsOutOfReservoir(player, source) || isEverywhere(player, sl, source);
    }

    /** Embodiment (5): the blow finds only pathogens. */
    private static boolean embodied(ServerPlayer player, ServerLevel sl, DamageSource source) {
        Long last = EMBODIED.get(player.getUUID());
        long now = sl.getGameTime();
        if (last != null && now >= last && now - last < EMBODIMENT_EVERY || !Colonies.has(player, EMBODIMENT_COLONIES)) return false;
        if (!DeathSaves.check(player, source).claim()) return false;
        Colonies.spend(player, EMBODIMENT_COLONIES);
        EMBODIED.put(player.getUUID(), now);
        DeathSaves.undoBlow(player);
        player.clearFire();
        DeathSaves.grace(player, DeathSaves.GRACE);
        HudTimer.show(player, EMBODIMENT_TIMER, "Embodiment", EMBODIMENT_EVERY, RGB);
        SecondLawFxHigher.embodiment(sl, player);
        return true;
    }

    /** From Sequence 4: this body is dead, and they open their eyes in the nearest other one, with the health it has. */
    private static boolean wakesInAvatar(ServerPlayer player, ServerLevel sl, DamageSource source) {
        if (!SecondLaw.isSecondLaw(player, SecondLaw.DOOMED_ONE)) return false;
        Other nearest = of(player).stream().filter(other -> other.body != null && other.body.isAlive() && other.body.full && other.body.level() == sl)
                .min(Comparator.comparingDouble(other -> other.body.distanceToSqr(player))).orElse(null);
        if (nearest == null || !DeathSaves.check(player, source).rules(Decree.Rule.STAND_INS).claim()) return false;
        SecondLawAvatars.Body body = nearest.body;
        Vec3 died = player.position(), to = body.position();
        float share = body.getHealth() / body.getMaxHealth(), yaw = body.getYRot();
        end(nearest);                                           // it is theirs now, and what it was made of with it
        StandBack.up(player, share, StandBack.GRACE);
        SecondLawFxHigher.avatarReturns(sl, died, null);
        player.setYRot(yaw);
        arrive(player, sl, to);
        SecondLawFxHigher.avatarStands(sl, player);
        tell(player, "That body is dead. You wake up in another.");
        return true;
    }

    /** From Sequence 5: they grow out of whoever carries a part of them. */
    private static boolean growsOutOfReservoir(ServerPlayer player, DamageSource source) {
        LivingEntity host = reservoirOf(player);
        if (host == null || !DeathSaves.check(player, source).rules(Decree.Rule.RESURRECTION).claim()) return false;
        RESERVOIRS.remove(player.getUUID());
        String name = host.getDisplayName().getString();
        StandBack.up(player, RESERVOIR_HEALTH, StandBack.GRACE);
        stepOutOf(player, host);
        tell(player, "You grow out of " + name + ".");
        return true;
    }

    /** Virus Incarnation (0): whoever carries the Strain will do. */
    private static boolean isEverywhere(ServerPlayer player, ServerLevel sl, DamageSource source) {
        if (!SecondLaw.isSecondLaw(player, SecondLaw.SECOND_LAW) || !Colonies.has(player, VIRUS_COLONIES)) return false;
        LivingEntity carrier = Cases.all(player).stream().map(c -> c.victim).filter(one -> one.isAlive() && !one.isRemoved())
                .min(Comparator.comparingDouble(one -> one.level() == sl ? one.distanceToSqr(player) : Double.MAX_VALUE)).orElse(null);
        if (carrier == null || !DeathSaves.check(player, source).rules(Decree.Rule.RESURRECTION).claim()) return false;
        String name = carrier.getDisplayName().getString();
        Colonies.spendAll(player);
        StandBack.up(player, VIRUS_HEALTH, StandBack.GRACE);
        stepOutOf(player, carrier);
        tell(player, "You stand up out of " + name + ".");
        return true;
    }

    /** The caster stands up out of this carrier, in its place, in any dimension; the carrier dies (a boss or player loses 20%). */
    static boolean stepOutOf(ServerPlayer caster, LivingEntity carrier) {
        if (!carrier.isAlive() || !(carrier.level() instanceof ServerLevel there)) return false;
        Vec3 spot = Teleport.standNear(caster, there, carrier.position(), 3);
        if (!arrive(caster, there, spot == null ? carrier.position() : spot)) return false;
        SecondLawFxHigher.growsOutOf(there, caster, carrier.position());
        perishes(caster, carrier);
        return true;
    }

    /**
     * The same for one who need not be of this Pathway (SecondLaw.standUpOutOf): with their feet at 'at', or where they are
     * when it is null. Its looks are the caller's.
     */
    static boolean standUpOutOf(ServerPlayer one, LivingEntity carrier, @Nullable Vec3 at) {
        if (!carrier.isAlive() || !(carrier.level() instanceof ServerLevel there) || at != null && !arrive(one, there, at)) return false;
        if (!Spells.isBoss(carrier)) perishes(one, carrier);
        else {                                                  // never what ends a boss
            float loses = Math.min(carrier.getMaxHealth() * GREAT_LOSES, carrier.getHealth() + carrier.getAbsorptionAmount() - 1);
            if (loses > 0) Spells.strikeTrue(one, carrier, loses);
        }
        return true;
    }

    private static void perishes(ServerPlayer caster, LivingEntity carrier) {
        if (Spells.isGreat(carrier)) Spells.strikeTrue(caster, carrier, carrier.getMaxHealth() * GREAT_LOSES);
        else {
            Fallen.claim(carrier);                              // spent on them: nothing gets up out of it (The Last Hourglass's husks)
            Spells.execute(caster, carrier);
        }
    }

    /** No hold keeps a mind in a body it has left. */
    private static boolean arrive(ServerPlayer player, ServerLevel there, Vec3 at) {
        player.stopRiding();
        if (!Teleport.of(player).ignoringTeleportRoots().fallGuard(StandBack.GRACE).goTo(there, at)) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        return true;
    }

    // =========================
    // Events
    // =========================

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        for (LivingEntity avatar : avatars(player)) if (avatar.level() == sl) SecondLawFxHigher.avatarMark(player, avatar);
        LivingEntity host = reservoirOf(player);
        if (host != null && host.level() == sl) SecondLawFxHigher.reservoirMark(player, host);
        spreadCurses(player);
        Long missing = MISSING.get(player.getUUID());
        if (missing != null && missing <= sl.getGameTime() && of(player).isEmpty()) MISSING.remove(player.getUUID());     // the copy died: it has grown back by now
        missing(player, MISSING.containsKey(player.getUUID()));
        List<Other> mine = of(player);
        for (int i = 0; i < mine.size() - most(SecondLaw.sequenceOf(player)); i++) comesBack(mine.get(i));
    }

    @Override public void serverTick(long time) {
        if (time % 10 != 0 || OTHERS.isEmpty()) return;
        for (Other other : List.copyOf(OTHERS)) {
            if (!OTHERS.contains(other)) continue;
            ServerPlayer owner = online(other.owner);
            if (owner == null || !owner.isAlive() || !SecondLaw.isSecondLaw(owner, SecondLaw.CHILD_OF_DECAY)) {
                comesBack(other);
                continue;
            }
            SecondLawAvatars.Body body = other.body;
            if (body == null) continue;
            if (body.isRemoved() || body.level() != owner.level()) {
                comesBack(other);
                tell(owner, "A body of yours was left behind. Its Colonies are back with you.");
            } else if (other.until <= body.level().getGameTime()) comesBack(other);
            else if (body.getTarget() == null && body.distanceTo(owner) > AVATAR_STRAYS) catchUp(body, owner);
        }
    }

    private static void catchUp(LivingEntity body, ServerPlayer owner) {
        if (!owner.onGround()) return;
        Vec3 beside = Spells.freeSpotNear(owner, owner.level(), owner.position(), Spells.flatLook(owner).scale(-1), 2);
        if (beside != null) Teleport.of(body).fallGuard(40).go(owner.level(), beside);
    }

    /** Whoever carried a part of someone is dead, and that part with it. */
    @Override public void died(LivingDeathEvent event) {
        if (RESERVOIRS.isEmpty()) return;
        for (UUID owner : List.copyOf(RESERVOIRS.keySet())) washedOut(event.getEntity(), owner);
    }

    /** Joined, respawned or left the Pathway: one body again. */
    @Override public void clearState(Player player) {
        allComeBack(player);
        RESERVOIRS.remove(player.getUUID());
        MISSING.remove(player.getUUID());
        EMBODIED.remove(player.getUUID());
        missing(player, false);
        Curses.forget(player);
        HudTimer.hide(player, COPY_TIMER);
        HudTimer.hide(player, EMBODIMENT_TIMER);
    }

    /** Leaves the game: the Avatars come home first, so nothing they were made of is lost. */
    @Override public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override public void stops() {
        OTHERS.clear();
        RESERVOIRS.clear();
        MISSING.clear();
        EMBODIED.clear();
        Curses.KNOWN.clear();
    }
}
