package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.ArtifactLock;
import net.lukario.circleofinevitability.status.Betrayal;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Substitute;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Key 7, Strike It Out (Sequence 1): there is a line between two things that belong together, and you cross it out for 30 seconds (players and
 * bosses 10). One more, once, in a static block (its icon and its model are "bond_<id>"):
 *
 *   Bonds.add("shadow", "A body and its shadow", "It cannot hide in the dark.")
 *           .when((you, them, sl) -> true)                          // is there such a line on whoever is looked at: only then it is in the list
 *           .cut(c -> ...).second(c -> ...).whole(c -> ...);        // at once, every second, and when it is over
 *
 * Whatever answers a blow, a target or a healing asks Bonds.isCut(someone, LINE).
 */
public final class Bonds {

    static final int LASTS = 600, SHORT = 200;
    static final double REACH = 48, AMONG = 24;
    static final double SHIRT = .1;

    @FunctionalInterface public interface There { boolean isThere(LivingEntity you, LivingEntity them, ServerLevel sl); }

    /** A line between two things. */
    public static final class Line {
        final String id, name, text;
        private There when = (you, them, sl) -> true;
        private Consumer<Cut> cut = c -> {}, second = c -> {}, whole = c -> {};

        private Line(String id, String name, String text) {
            this.id = id;
            this.name = name;
            this.text = text;
        }

        public Line when(There rule) { when = rule; return this; }
        public Line cut(Consumer<Cut> what) { cut = what; return this; }
        public Line second(Consumer<Cut> what) { second = what; return this; }
        public Line whole(Consumer<Cut> what) { whole = what; return this; }
    }

    /** One that is crossed out now. */
    public static final class Cut {
        public final Line line;
        public final LivingEntity you, them;
        public final ServerLevel sl;
        final long until;
        /** The others it is about: the friends it had, or whom it cannot choose. */
        final Set<UUID> others = new HashSet<>();

        private Cut(Line line, LivingEntity you, LivingEntity them, ServerLevel sl, int ticks) {
            this.line = line;
            this.you = you;
            this.them = them;
            this.sl = sl;
            this.until = sl.getGameTime() + ticks;
        }

        int left() { return (int) Math.max(1, until - sl.getGameTime()); }
    }

    private static final List<Line> ALL = new ArrayList<>();

    static List<Line> all() { return List.copyOf(ALL); }
    private static final Map<UUID, List<Cut>> CUT = new HashMap<>();

    public static Line add(String id, String name, String text) {
        Line line = new Line(id, name, text);
        ALL.add(line);
        return line;
    }

    static final Line SERVANTS = add("servants", "A master and their servants", "They no longer obey, and wander off or turn around.")
            .when((you, them, sl) -> !servants(them, sl).isEmpty()).cut(Bonds::turnAround).second(Bonds::turnAround);
    static final Line SPELL = add("spell", "A caster and their spell", "Whatever they have cast and still lasts is over.")
            .when((you, them, sl) -> !Works.all(sl, owner -> owner == them).isEmpty() || !Construct.ofOwner(them, null).isEmpty() || them.getActiveEffects().stream().anyMatch(effect -> effect.getEffect().value().isBeneficial()) || Marionette.of(them).stream().anyMatch(Marionette::isSummoned))
            .cut(c -> {
                Works.closeOf(c.them);
                Construct.endAll(c.them, null);
                for (Mob one : Marionette.of(c.them)) if (Marionette.isSummoned(one)) Marionette.collapse(one);
                Dispel.boons(c.them);
                Dispel.statuses(c.them);
            });
    static final Line ARTIFACT = add("artifact", "An owner and their sealed artifact", "It does not answer. It still asks its price.")
            .when((you, them, sl) -> carriesArtifact(them)).cut(c -> ArtifactLock.apply(c.them, c.left()));
    static final Line ARMOUR = add("armour", "A body and its armour", "It protects like a shirt.").when((you, them, sl) -> them.getArmorValue() > 0);
    static final Line FRIENDS = add("friends", "Friends", "They can hurt each other, and help from one no longer reaches the other.")
            .when((you, them, sl) -> !friends(them, sl).isEmpty())
            .cut(c -> {
                List<LivingEntity> were = friends(c.them, c.sl);
                were.forEach(one -> c.others.add(one.getUUID()));
                List<LivingEntity> creatures = new ArrayList<>(were.stream().filter(one -> one instanceof Mob).toList());
                if (c.them instanceof Mob) creatures.add(c.them);
                if (creatures.size() > 1) Taunt.brawl(creatures, c.left(), c.sl.getRandom());
            });
    static final Line HUNTER = add("hunter", "A hunter and their prey", "They cannot choose you, or the friend nearest to you, as a target.")
            .cut(c -> {
                c.others.add(c.you.getUUID());
                LivingEntity friend = Spells.nearest(Spells.alliesAround(c.you, c.sl, c.you.position(), 16), c.you.position());
                if (friend != null) c.others.add(friend.getUUID());
                if (c.them instanceof Mob mob && mob.getTarget() != null && c.others.contains(mob.getTarget().getUUID())) LoseTrack.forget(mob, mob.getTarget());
            });
    static final Line HEALING = add("healing", "A wound and its healing", "Nothing heals them.").cut(c -> NoHeal.apply(c.them, c.left()));
    static final Line LIFE = add("life", "A life and its spare", "No totem, substitute, egg, loop or second life catches a killing blow.")
            .cut(Bonds::noSpare).second(Bonds::noSpare);

    private Bonds() {}

    static void init() {
        Spells.addSidelessCheck(one -> isWithoutFriends(one));
        Support.addBlocker((giver, taker) -> giver != taker && !CUT.isEmpty() && isWithoutFriends(giver) && isWithoutFriends(taker));
        Spells.addUnchoosableCheck((chooser, target) -> chooser != null && cannotChoose(chooser, target));
        DeathSaves.addForfeit(one -> isCut(one, LIFE));
    }

    // ---------- the ability ----------

    /** What can be crossed out on whoever you look at. Picking a line does it, and that is what costs. */
    static AbilityWheel.Result strikeItOut(ServerPlayer you, ServerLevel sl) {
        LivingEntity them = Spells.aimEnemy(you, sl, REACH);
        if (them == null) return BlackEmperorPathway.refuse(you, "Look at whoever it is about.");
        List<Line> there = ALL.stream().filter(line -> line.when.isThere(you, them, sl)).toList();
        AbilityList list = AbilityList.create("black_emperor_bonds").title("Strike it out: " + them.getName().getString()).hint("Which line?");
        for (Line line : there) {
            boolean wary = OnGuard.against(them, "bond_" + line.id);
            list.row(BlackEmperorPathway.icon("bond_" + line.id), line.name, isCut(them, line) ? "crossed out" : wary ? "on guard" : "").locked(wary).description(line.text);
        }
        list.onPick((player, picks) -> {
            if (!them.isAlive() || them.level() != player.level() || !Spells.isEnemy(player, them)) {
                Spells.tell(player, Component.literal("They are gone."));
                return;
            }
            if (Lent.pays(player, STRIKE_COST)) {
                crosses(there.get(picks.getFirst()), player, them, sl);
                DisorderMeter.add(null, player, 1);
            }
        }).open(you);
        return AbilityWheel.Result.FREE;
    }

    static final int STRIKE_COST = 45000;

    static void crosses(Line line, LivingEntity you, LivingEntity them, ServerLevel sl) {
        int ticks = them instanceof Player || Spells.isBoss(them) ? SHORT : Lent.lasts(you, LASTS);
        OnGuard.fooled(them, "bond_" + line.id, ticks);
        List<Cut> its = CUT.computeIfAbsent(them.getUUID(), id -> new ArrayList<>());
        its.removeIf(old -> old.line == line);
        Cut cut = new Cut(line, you, them, sl, ticks);
        its.add(cut);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("bond_" + line.id, 34), them, .5, you);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("strike_out", 16), them, -them.getBbHeight() * .5 - .8, you);
        BlackEmperorSounds.play(sl, them.position(), BlackEmperorSounds.PAGE, 1.2f, .5f);
        Spells.sound(sl, them.position(), SoundEvents.CHAIN_BREAK, 1f, .6f);
        line.cut.accept(cut);
        if (them instanceof ServerPlayer they) they.sendOverlayMessage(Component.literal("Crossed out: " + line.name + "."));
    }

    // ---------- asking ----------

    static boolean isCut(@Nullable LivingEntity one, Line line) { return find(one, line) != null; }

    private static @Nullable Cut find(@Nullable LivingEntity one, Line line) {
        if (one != null && !CUT.isEmpty()) for (Cut cut : CUT.getOrDefault(one.getUUID(), List.of())) if (cut.line == line && cut.left() > 1) return cut;
        return null;
    }

    private static boolean isWithoutFriends(LivingEntity one) {
        if (CUT.isEmpty()) return false;
        if (isCut(one, FRIENDS)) return true;
        for (List<Cut> its : CUT.values()) for (Cut cut : its) if (cut.line == FRIENDS && cut.others.contains(one.getUUID())) return true;
        return false;
    }

    static boolean cannotChoose(LivingEntity chooser, LivingEntity target) {
        Cut cut = find(chooser, HUNTER);
        return cut != null && cut.others.contains(target.getUUID());
    }

    // ---------- time ----------

    static void tick() {
        if (CUT.isEmpty()) return;
        for (List<Cut> its : List.copyOf(CUT.values())) for (Cut cut : List.copyOf(its)) {
            long now = cut.sl.getGameTime();
            if (now < cut.until && cut.them.isAlive() && !cut.them.isRemoved() && cut.them.level() == cut.sl) {
                if ((cut.until - now) % 20 == 0) cut.line.second.accept(cut);
                continue;
            }
            its.remove(cut);
            if (its.isEmpty()) CUT.remove(cut.them.getUUID(), its);
            cut.line.whole.accept(cut);
        }
    }

    // ---------- one by one ----------

    /** Everything that serves this one: marionettes, pets, what it summoned or built. */
    private static List<Mob> servants(LivingEntity master, ServerLevel sl) {
        return sl.getEntitiesOfClass(Mob.class, master.getBoundingBox().inflate(48), one -> one != master && one.isAlive() && (Organisations.masterOf(one) == master || Marionette.isMarionetteOf(one, master)));
    }

    private static void turnAround(Cut c) {
        for (Mob one : servants(c.them, c.sl)) {
            if (Marionette.isMarionette(one)) Marionette.turnOn(one, 30);
            else if (one.getId() % 2 == 0) Betrayal.turnOnOwner(one, 30);
            else {                                                                            // it wanders off
                one.setTarget(null);
                if (!one.getNavigation().isInProgress()) {
                    var away = one.position().subtract(c.them.position()).normalize().scale(12).add(one.position());
                    one.getNavigation().moveTo(away.x, away.y, away.z, 1);
                }
            }
        }
    }

    private static List<LivingEntity> friends(LivingEntity one, ServerLevel sl) {
        List<LivingEntity> found = new ArrayList<>(Spells.livingAround(one, sl, one.position(), AMONG));
        Organisations.Organisation group = Organisations.of(one);
        found.removeIf(other -> !Spells.isFriend(one, other) && (group == null || !Organisations.isIn(other, group)) && !(one instanceof Mob && other.getType() == one.getType()));
        return found;
    }

    private static boolean carriesArtifact(LivingEntity one) {
        if (one instanceof Player player) {
            for (int k = 0; k < player.getInventory().getContainerSize(); k++) if (player.getInventory().getItem(k).getItem() instanceof SealedArtifactItem) return true;
            return false;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = one.getItemBySlot(slot);
            if (stack.getItem() instanceof SealedArtifactItem) return true;
        }
        return false;
    }

    private static void noSpare(Cut c) {
        if (!DeathWard.isSealed(c.them)) DeathWard.disarm(c.them);
        Substitute.disarm(c.them);
    }

    static void forget(LivingEntity who) {
        CUT.remove(who.getUUID());
    }

    static void stops() { CUT.clear(); }
}
