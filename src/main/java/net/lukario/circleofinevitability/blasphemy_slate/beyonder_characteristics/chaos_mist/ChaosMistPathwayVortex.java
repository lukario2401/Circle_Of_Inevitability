package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.ChaosMistPathwayVortexActionPacket;
import net.lukario.circleofinevitability.network.ChaosMistPathwayVortexPacket;
import net.lukario.circleofinevitability.ritual.Worship;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Vortex (key 6 of the Chaos Mist Pathway, Sequence 3): creatures are tied into a web and the weaver draws what flows
 * between them. Weave the Vortex opens a screen (client/chaos_mist/ChaosMistPathwayVortexScreen): the parties stand in a ring, a line
 * is dragged from one to another, and every line is one trade (Flow). The server remembers the parties it sent and
 * checks everything that comes back (weave).
 *
 * Damage and effects the web moves are never moved again, so lines in a circle do not run for ever. The Mist Sphere's
 * own Vortex (ChaosMistVortex, a shared wound among enemies) is another power and may stand beside it.
 *
 * To add a flow: a line in Flow (its icon and colour), and what it does in beat(...) or hurt(...).
 */
public final class ChaosMistPathwayVortex {

    public static final int COST = 25000;
    public static final int TICKS = 800;
    static final double RADIUS = 48;
    static final int PARTIES = 20;                              // as many as the screen has room for, you included
    static final float HEALTH = 0.02f, SPIRITUALITY = 0.02f;    // of the giver's most, a second
    static final float HEALTH_MOST = 0.04f;                     // however many lines drink from one giver
    static final float STRENGTH = 1f / 3, SPEED = 1f / 3;
    static final float MISS = 0.7f;                             // "mostly": this many of the parties' blows pass through
    public static final int MIST_PARTIES = 5;                   // with this many tied, the weaver does not die, once
    static final int MIST_TICKS = 60;
    static final int STEP_WAIT = 20;
    static final double HEARING = 256;
    static final int PRAYER_COST = 1500;

    private static final int THREAD_BEAT = 5;
    private static final String TIMER = "truth_vortex", STEP = "truth_vortex_step";
    private static final Identifier SPEED_ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "truth_vortex_speed");

    /** What a line carries, from its first party to its second. */
    public enum Flow {
        WOUNDS("Wounds", 0xFFC03030, "The damage the first takes, the second takes instead"),
        HEALTH("Health", 0xFFE06070, "2% of its health a second, healed on the second. One giver loses 4% a second at most"),
        STRENGTH("Strength", 0xFFE0B04A, "A third of its damage, added to the second"),
        SPEED("Speed", 0xFF9FC8D8, "A third of its speed, added to the second"),
        SPIRITUALITY("Spirituality", 0xFFA080D0, "2% of its spirituality a second"),
        AFFLICTIONS("Afflictions", 0xFF80A060, "Every bad effect it gets moves to the second");

        public final String title, words;
        public final int color;

        Flow(String title, int color, String words) {
            this.title = title;
            this.color = color;
            this.words = words;
        }

        public String icon() {
            return "flow_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    record Line(UUID from, UUID to, Flow flow) {}

    static final class Vortex {
        final Set<UUID> parties = new HashSet<>();
        final List<Line> lines;
        final long until;
        boolean spared;
        final Set<UUID> changed = new HashSet<>();              // whose speed was touched

        Vortex(List<Line> lines, long until) {
            this.lines = lines;
            this.until = until;
            for (Line line : lines) {
                parties.add(line.from);
                parties.add(line.to);
            }
        }
    }

    private static final PlayerMap<Vortex> OPEN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT);
    /** The parties shown on each weaver's screen, in the order they were sent. */
    private static final PlayerMap<List<UUID>> SHOWN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final PlayerMap<List<Line>> LAST = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT);
    private static boolean passing;

    static {
        Worship.onPrayer(ChaosMistPathwayVortex::prayed);
    }

    private ChaosMistPathwayVortex() {}

    static boolean isOpen(Player player) {
        return OPEN.has(player);
    }

    /** Their body changed (the Mythical Form): the web is shown round the new one. */
    static void redraw(ServerPlayer player) {
        Vortex vortex = OPEN.get(player);
        if (vortex != null && player.level() instanceof ServerLevel sl) ChaosMistPathwayFxHigher.core(sl, player, (int) Math.max(1, vortex.until - sl.getGameTime()));
    }

    static int lines(LivingEntity who) {
        return Beyonder.hasSequence(who, ChaosMistPathway.CHAOS_MIST) ? 9 : Beyonder.hasSequence(who, ChaosMistPathway.BLASPHEMER) ? 6 : 3;
    }

    // =========================
    // Weaving
    // =========================

    static AbilityWheel.Result weave(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> parties = parties(player, sl);
        if (parties.size() < 2) return ChaosMistPathway.refuse(player, "There is no one here to tie.");
        List<UUID> shown = parties.stream().map(LivingEntity::getUUID).toList();
        SHOWN.put(player, shown);
        Set<UUID> partners = new HashSet<>(ChaosMistPathwayOverseer.partners(player));
        List<ChaosMistPathwayVortexPacket.Party> sent = new ArrayList<>();
        for (LivingEntity one : parties) {
            int side = one == player ? ChaosMistPathwayVortexPacket.YOU : partners.contains(one.getUUID()) ? ChaosMistPathwayVortexPacket.PARTNER
                    : Spells.isFriend(player, one) ? ChaosMistPathwayVortexPacket.FRIEND : ChaosMistPathwayVortexPacket.OTHER;
            sent.add(new ChaosMistPathwayVortexPacket.Party(ChaosMistPathwayTable.name(one), BuiltInRegistries.ENTITY_TYPE.getKey(one.getType()).toString(), side,
                    one.getHealth() / one.getMaxHealth(), Math.round(one.getMaxHealth())));
        }
        List<ChaosMistPathwayVortexActionPacket.Line> last = new ArrayList<>();
        if (LAST.has(player)) for (Line line : LAST.get(player)) {
            int from = shown.indexOf(line.from), to = shown.indexOf(line.to);
            if (from >= 0 && to >= 0) last.add(new ChaosMistPathwayVortexActionPacket.Line(from, to, line.flow.ordinal()));
        }
        PacketHandler.sendToPlayer(new ChaosMistPathwayVortexPacket(sent, lines(player), last), player);
        return AbilityWheel.Result.FREE;
    }

    /** You first, then those you have a deal with, then the nearest. */
    static List<LivingEntity> parties(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> all = new ArrayList<>();
        all.add(player);
        for (UUID id : ChaosMistPathwayOverseer.partners(player)) {
            LivingEntity one = find(player, id);
            if (one != null && !all.contains(one)) all.add(one);
        }
        List<LivingEntity> near = new ArrayList<>(sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RADIUS),
                e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)
                        && e.distanceToSqr(player) <= RADIUS * RADIUS));
        near.sort(Comparator.<LivingEntity>comparingInt(e -> e instanceof Player ? 0 : 1).thenComparingDouble(e -> e.distanceToSqr(player)));
        for (LivingEntity one : near) if (!all.contains(one)) all.add(one);
        return all.subList(0, Math.min(PARTIES, all.size()));
    }

    /** A party of this weaver's, wherever they can reach it: this world, or from Truth (1) any. */
    private static @Nullable LivingEntity find(ServerPlayer weaver, UUID id) {
        if (!(weaver.level() instanceof ServerLevel here)) return null;
        if (here.getEntity(id) instanceof LivingEntity one) return one.isAlive() ? one : null;
        if (!Beyonder.hasSequence(weaver, ChaosMistPathway.TRUTH)) return null;
        for (ServerLevel level : here.getServer().getAllLevels())
            if (level.getEntity(id) instanceof LivingEntity one && one.isAlive()) return one;
        return null;
    }

    /** From the screen: the lines drawn, by the numbers of the parties that were sent. */
    public static void drawn(ServerPlayer player, List<ChaosMistPathwayVortexActionPacket.Line> drawn) {
        List<UUID> shown = SHOWN.remove(player);
        if (shown == null || !ChaosMistPathway.isChaosMistPathway(player, ChaosMistPathway.VORTEX_WEAVER) || !player.isAlive()) return;
        if (Root.has(player, RootRestriction.ABILITIES)) {
            ChaosMistPathway.refuse(player, "You are held. The web does not form.");
            return;
        }
        List<UUID> partners = ChaosMistPathwayOverseer.partners(player);
        boolean lost = false;
        List<Line> lines = new ArrayList<>();
        for (ChaosMistPathwayVortexActionPacket.Line one : drawn) {
            if (one.from() < 0 || one.from() >= shown.size() || one.to() < 0 || one.to() >= shown.size() || one.from() == one.to()
                    || one.flow() < 0 || one.flow() >= Flow.values().length || lines.size() >= lines(player)) continue;
            Line line = new Line(shown.get(one.from()), shown.get(one.to()), Flow.values()[one.flow()]);
            if (!inReach(player, line.from, partners) || !inReach(player, line.to, partners)) lost = true;
            else if (!lines.contains(line)) lines.add(line);
        }
        if (lost) ChaosMistPathway.refuse(player, lines.isEmpty() ? "They are gone. There is nothing to tie." : "Someone is out of reach by now: their lines were left out.");
        weave(player, lines);
    }

    /** Still there: they may have walked off, or died, while the screen was open. */
    private static boolean inReach(ServerPlayer player, UUID id, List<UUID> partners) {
        LivingEntity one = find(player, id);
        return one != null && (one == player || partners.contains(id) || one.level() == player.level() && one.distanceTo(player) <= RADIUS * 1.5);
    }

    /** Ties them. Pays. False when it was not woven. */
    static boolean weave(ServerPlayer player, List<Line> lines) {
        if (lines.isEmpty() || !(player.level() instanceof ServerLevel sl) || !Spells.paySpirituality(player, COST)) return false;
        end(player, false);
        Vortex vortex = new Vortex(List.copyOf(lines), sl.getGameTime() + TICKS);
        OPEN.put(player, vortex);
        LAST.put(player, vortex.lines);
        HudTimer.show(player, TIMER, "Vortex", TICKS, ChaosMistPathwayFx.PALE);
        List<LivingEntity> parties = members(player, vortex);
        ChaosMistPathwayFxHigher.vortex(sl, player, parties, TICKS);
        speeds(player, vortex);
        for (LivingEntity one : parties)
            if (one != player && one instanceof ServerPlayer other) Spells.tell(other, Component.literal("You are tied into " + ChaosMistPathwayTable.name(player) + "'s Vortex."));
        return true;
    }

    private static List<LivingEntity> members(ServerPlayer player, Vortex vortex) {
        List<LivingEntity> out = new ArrayList<>();
        for (UUID id : vortex.parties) {
            LivingEntity one = find(player, id);
            if (one != null) out.add(one);
        }
        return out;
    }

    static AbilityWheel.Result close(ServerPlayer player, ServerLevel sl) {
        if (!isOpen(player)) return ChaosMistPathway.refuse(player, "You hold no Vortex.");
        end(player, true);
        return AbilityWheel.Result.FREE;
    }

    static void end(Player player, boolean shown) {
        Vortex vortex = OPEN.remove(player);
        if (vortex == null || !(player instanceof ServerPlayer weaver) || !(player.level() instanceof ServerLevel sl)) return;
        HudTimer.hide(player, TIMER);
        for (ServerLevel level : sl.getServer().getAllLevels()) {
            for (UUID id : vortex.changed) {
                if (level.getEntity(id) instanceof LivingEntity one) unspeed(one, weaver);
            }
            for (UUID id : vortex.parties) if (level.getEntity(id) instanceof LivingEntity one) ChaosMistPathwayFxHigher.untied(level, one);
        }
        ChaosMistPathwayFxHigher.untied(sl, player);
        if (shown) ChaosMistPathwayFxHigher.vortexEnds(sl, player);
    }

    // =========================
    // What flows
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        Vortex vortex = OPEN.get(player);
        if (vortex == null) return;
        if (sl.getGameTime() >= vortex.until || !player.isAlive()) {
            end(player, true);
            return;
        }
        if (player.tickCount % THREAD_BEAT == 0) threads(player, sl, vortex);
        if (player.tickCount % 20 == 0) beat(player, vortex);
    }

    private static void threads(ServerPlayer player, ServerLevel sl, Vortex vortex) {
        for (int i = 0; i < vortex.lines.size(); i++) {
            Line line = vortex.lines.get(i);
            LivingEntity from = find(player, line.from), to = find(player, line.to);
            if (from != null && to != null && from.level() == sl && to.level() == sl)
                ChaosMistPathwayFxHigher.thread(sl, from, to, line.flow.color, TIMER + player.getStringUUID() + i, THREAD_BEAT);
        }
    }

    /** One second of every line that flows by itself. */
    static void beat(ServerPlayer player, Vortex vortex) {
        for (Line line : vortex.lines) {
            LivingEntity from = find(player, line.from), to = find(player, line.to);
            if (from == null || to == null) {
                if (from != null) unspeed(from, player);
                if (to != null) unspeed(to, player);
                continue;
            }
            switch (line.flow) {
                case HEALTH -> {
                    long drinkers = vortex.lines.stream().filter(one -> one.flow == Flow.HEALTH && one.from.equals(line.from)).count();
                    float amount = Math.min(from.getMaxHealth() * Math.min(HEALTH, HEALTH_MOST / drinkers), from.getHealth() - 1);
                    if (amount <= 0) {                          // the last drop is a blow, so that it can kill
                        if (Spells.isEnemy(player, from)) Spells.strikeTrue(player, from, 2);
                    } else {
                        from.setHealth(from.getHealth() - amount);
                        Healing.apply(player, to, amount);
                    }
                }
                case SPIRITUALITY -> {
                    float amount = Math.min(Spells.maxSpiritualityOf(from) * SPIRITUALITY, Spells.spiritualityOf(from));
                    if (amount > 0) {
                        if (from instanceof Player giver) SoulCore.setSpiritualityQuietly(giver, SoulCore.getSpirituality(giver) - amount);
                        else MobSpirituality.add(from, -amount);
                        Spells.giveSpirituality(to, amount);
                    }
                }
                case AFFLICTIONS -> afflict(from, to);
                default -> { }
            }
        }
        speeds(player, vortex);
    }

    static void afflict(LivingEntity from, LivingEntity to) {
        for (MobEffectInstance effect : List.copyOf(Spells.harmfulEffects(from))) {
            from.removeEffect(effect.getEffect());
            to.addEffect(new MobEffectInstance(effect));
        }
        if (from.isOnFire()) {
            to.setRemainingFireTicks(Math.max(to.getRemainingFireTicks(), from.getRemainingFireTicks()));
            from.clearFire();
        }
    }

    private static Identifier speedId(Player weaver) {
        return SPEED_ID.withSuffix("_" + weaver.getStringUUID());
    }

    private static void unspeed(LivingEntity one, Player weaver) {
        var speed = one.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(speedId(weaver));
    }

    /** Speed lines, all of them together on each party. What the first loses, the second has on top of its own. */
    private static void speeds(ServerPlayer player, Vortex vortex) {
        for (UUID id : vortex.parties) {
            LivingEntity one = find(player, id);
            if (one == null) continue;
            double change = 0;
            for (Line line : vortex.lines) {
                if (line.flow != Flow.SPEED || find(player, line.from) == null || find(player, line.to) == null) continue;
                if (line.from.equals(id)) change -= SPEED;
                if (line.to.equals(id)) change += SPEED;
            }
            var speed = one.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed == null) continue;
            if (Math.abs(change) < 1.0E-4) speed.removeModifier(speedId(player));
            else {
                vortex.changed.add(id);
                speed.addOrUpdateTransientModifier(new AttributeModifier(speedId(player), Math.max(-0.9, change), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    /** Every Vortex, whoever weaves it. */
    private interface Each {
        void run(ServerPlayer weaver, Vortex vortex);
    }

    private static void each(ServerLevel sl, Each each) {
        if (OPEN.isEmpty()) return;
        for (ServerPlayer weaver : List.copyOf(sl.getServer().getPlayerList().getPlayers())) {
            Vortex vortex = OPEN.get(weaver);
            if (vortex != null) each.run(weaver, vortex);
        }
        for (UUID id : List.copyOf(OPEN.keySet()))              // a weaver the player list does not know (game tests)
            if (sl.getServer().getPlayerList().getPlayer(id) == null && sl.getEntity(id) instanceof ServerPlayer weaver) each.run(weaver, OPEN.get(weaver));
    }

    static void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (passing || OPEN.isEmpty() || !(victim.level() instanceof ServerLevel sl)) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            each(sl, (weaver, vortex) -> {
                float change = 0;
                for (Line line : vortex.lines) {
                    if (line.flow != Flow.STRENGTH || find(weaver, line.from) == null || find(weaver, line.to) == null) continue;
                    if (line.from.equals(attacker.getUUID())) change -= STRENGTH;
                    if (line.to.equals(attacker.getUUID())) change += STRENGTH;
                }
                if (change != 0) event.setAmount(event.getAmount() * Math.max(0.1f, 1 + change));
            });
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        each(sl, (weaver, vortex) -> {
            List<LivingEntity> takers = new ArrayList<>();
            for (Line line : vortex.lines) {
                if (line.flow != Flow.WOUNDS || !line.from.equals(victim.getUUID())) continue;
                LivingEntity to = find(weaver, line.to);
                if (to != null && to != victim) takers.add(to);
            }
            if (takers.isEmpty() || event.getAmount() <= 0) return;
            float share = event.getAmount() / takers.size();
            event.setAmount(0);
            for (LivingEntity to : takers) pass(weaver, victim, to, share);
        });
    }

    /** One wound, on someone else. It is the weaver's doing. */
    private static void pass(ServerPlayer weaver, LivingEntity from, LivingEntity to, float amount) {
        if (!(to.level() instanceof ServerLevel sl)) return;
        passing = true;
        try {
            to.invulnerableTime = 0;
            to.hurtServer(sl, to == weaver ? sl.damageSources().magic() : sl.damageSources().indirectMagic(weaver, weaver), amount);
        } finally {
            passing = false;
        }
        if (from.level() == sl) ChaosMistPathwayFxHigher.woundMoves(sl, from, to);
    }

    // =========================
    // The weaver is mist inside it
    // =========================

    /** The blows of the parties mostly pass through. */
    static boolean attacked(LivingAttackEvent event) {
        if (passing || !(event.getEntity() instanceof ServerPlayer player) || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == player) return false;
        Vortex vortex = OPEN.get(player);
        if (vortex == null || !vortex.parties.contains(attacker.getUUID()) || !Leaning.comes(player.getRandom(), MISS, player, attacker)) return false;
        ChaosMistPathwayFxHigher.passedThrough((ServerLevel) player.level(), player);
        return true;
    }

    /** Jumping while looking at a party puts the weaver beside it: a tick later, for the game undoes a teleport in the middle of a jump. */
    static void jumped(ServerPlayer player) {
        if (OPEN.has(player) && player.level() instanceof ServerLevel sl) Later.run(sl, 1, () -> step(player));
    }

    static void step(ServerPlayer player) {
        Vortex vortex = OPEN.get(player);
        if (vortex == null || !player.isAlive() || !(player.level() instanceof ServerLevel sl) || Timers.active(player, STEP) || Root.has(player, RootRestriction.TELEPORT)) return;
        LivingEntity best = null;
        double straight = Math.cos(Math.toRadians(7));
        for (LivingEntity one : members(player, vortex)) {
            if (one == player || one.level() != sl || one.distanceTo(player) > RADIUS * 2 || one.distanceTo(player) < 3) continue;
            double how = ChaosMistPathwayFx.chest(one).subtract(player.getEyePosition()).normalize().dot(player.getLookAngle());
            if (how > straight) {
                straight = how;
                best = one;
            }
        }
        if (best == null) return;
        Vec3 feet = Spells.freeSpotNear(player, sl, best.position(), best.position().subtract(player.position()), 1.2 + best.getBbWidth());     // behind it
        if (feet == null) return;
        Vec3 left = player.position();
        if (!net.lukario.circleofinevitability.combat.Teleport.of(player).go(sl, feet)) return;
        Timers.start(player, STEP, STEP_WAIT);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, best.getEyePosition());
        ChaosMistPathwayFxHigher.stepped(sl, left, feet);
    }

    /** How many parties are left; the weaver counts, though they are at 0 health right now. */
    private static int alive(ServerPlayer player, Vortex vortex) {
        return (int) members(player, vortex).stream().filter(one -> one != player).count() + (vortex.parties.contains(player.getUUID()) ? 1 : 0);
    }

    /** With enough parties the weaver's death is not certain, once. */
    static boolean died(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return false;
        Vortex vortex = OPEN.get(player);
        if (vortex == null) return false;
        if (!vortex.spared && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && alive(player, vortex) >= MIST_PARTIES) {
            vortex.spared = true;
            player.setHealth(2);
            Invulnerable.grant(player, MIST_TICKS);
            ChaosMistPathwayFxHigher.becomesMist(sl, player);
            Spells.tell(player, Component.literal("You are mist, and mist does not die. Not a second time."));
            return true;
        }
        end(player, true);
        return false;
    }

    // =========================
    // Passive: Prayers in the Fog
    // =========================

    /** Someone prayed at a Ritual Table: every weaver near hears it, if it was meant for the Uncertain Mist. One of them can answer. */
    static void prayed(ServerPlayer worshipper, String deity) {
        if (!deity.contains("uncertain_mist") || !(worshipper.level() instanceof ServerLevel sl)) return;
        boolean[] answered = {false};
        for (ServerPlayer weaver : sl.players()) {
            if (weaver == worshipper || !ChaosMistPathway.isChaosMistPathway(weaver, ChaosMistPathway.VORTEX_WEAVER) || weaver.distanceToSqr(worshipper) > HEARING * HEARING) continue;
            boolean asked = SidePrompt.ask(weaver, "A prayer in the fog", List.of(ChaosMistPathwayTable.name(worshipper) + " prays to the Uncertain Mist, "
                    + Math.round(weaver.distanceTo(worshipper)) + " blocks from you.", "Answer? You give " + PRAYER_COST
                    + " spirituality. They get a minute of Strength, Speed and Regeneration, and you get 5 levels of theirs."), null, 200, answer -> {
                if (!answer.yes()) return;
                if (answered[0]) ChaosMistPathway.refuse(weaver, "Someone else has answered it.");
                else answered[0] = answerPrayer(weaver, worshipper);
            });
            if (asked) ChaosMistPathwayFxHigher.hears(weaver);
        }
    }

    static boolean answerPrayer(ServerPlayer weaver, ServerPlayer worshipper) {
        if (!worshipper.isAlive() || worshipper.isRemoved()) {
            ChaosMistPathway.refuse(weaver, "The prayer has ended.");
            return false;
        }
        if (!Spells.paySpirituality(weaver, PRAYER_COST)) return false;
        int levels = Math.min(5, worshipper.experienceLevel);
        worshipper.giveExperienceLevels(-levels);
        weaver.giveExperienceLevels(levels);
        for (var effect : List.of(MobEffects.STRENGTH, MobEffects.SPEED, MobEffects.REGENERATION)) worshipper.addEffect(new MobEffectInstance(effect, 1200, 0), weaver);
        Spells.tell(worshipper, Component.literal("The fog answers you."));
        if (worshipper.level() instanceof ServerLevel sl) ChaosMistPathwayFxHigher.answered(sl, worshipper);
        return true;
    }

    static void clearState(Player player) {
        end(player, false);
        SHOWN.remove(player);
    }
}
