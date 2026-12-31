package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.SpiritsFx.Spirit;

/** What goes into the teeth and comes out of them again: Seal a Spirit, Tap a Tooth, Break a Tooth. */
final class TapTooth {

    static final double SEALS = 24, CALLS = 48, BURSTS = 24, WIDE = 8;
    static final int DRAWS = 16, HORROR = 60;

    private TapTooth() {}

    // ---------- choosing ----------

    /** The spirit you tapped last; whichever you have when it is gone. */
    static @Nullable Spirit chosen(Player player) {
        String id = Kept.chosen(player, "spirit", "");
        Spirit first = null;
        for (Spirit spirit : Spirit.values()) if (Teeth.has(player, spirit)) {
            if (spirit.id.equals(id)) return spirit;
            if (first == null) first = spirit;
        }
        return first;
    }

    static void choose(ServerPlayer player) { lists(player, "tap_a_tooth", "Your teeth"); }

    static void chooseBreak(ServerPlayer player) { lists(player, "break_a_tooth", "Which one shall burst?"); }

    private static void lists(ServerPlayer player, String ability, String title) {
        List<Spirit> all = new ArrayList<>(Teeth.all(player).keySet());
        int room = Teeth.room(player);
        Teeth.shows(player);
        SpiritsFx.showsTeeth(player, 60, DarknessPathway.tag("teeth", player));
        AbilityList list = AbilityList.create("darkness_teeth").title(title).hint(all.isEmpty() ? "Empty. Seal a spirit first." : Teeth.total(player) + (room >= Teeth.NO_LIMIT ? " spirits" : " of " + room + " teeth are full"));
        boolean taps = ability.equals("tap_a_tooth");
        for (Spirit spirit : all) {
            Spirits.One one = Spirits.ALL.get(spirit);
            int many = Teeth.count(player, spirit);
            list.row(DarknessPathway.icon(spirit.id), spirit.title + (many > 1 ? " x" + many : ""), taps ? Spirits.out(player, spirit) != null ? "out, " + price(player, one) : "" + price(player, one) : "").marked(spirit == chosen(player)).description(taps ? one.does : "Its mark: " + one.marks);
        }
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0 || picks.getFirst() >= all.size()) return;
            Kept.choose(you, "spirit", all.get(picks.getFirst()).id);
            DarknessPathway.fire(you, ability);
        }).open(player);
    }

    // ---------- Tap a Tooth ----------

    /** Half when it is already out. */
    static int price(ServerPlayer player, Spirits.One one) {
        double price = Math.max(one.cost, Spells.maxSpiritualityOf(player) / 50) * DarknessPathway.cheaper(player);
        return (int) Math.round(Spirits.out(player, one.look) == null ? price : price / 2);
    }

    static int price(ServerPlayer player, int cost) {
        Spirit spirit = chosen(player);
        return spirit == null ? (int) (cost * DarknessPathway.cheaper(player)) : price(player, Spirits.ALL.get(spirit));
    }

    /** What a second tap ends does not cost anything: coming up out of the ground, or out of the mirror. */
    static boolean comesBack(ServerPlayer player) {
        Spirit spirit = chosen(player);
        return (spirit == Spirit.MUD_SPIRIT || spirit == Spirit.INTANGIBLE_SPIRIT) && Spirits.out(player, spirit) != null;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Spirit spirit = chosen(player);
        if (spirit == null) return DarknessPathway.refuse(player, "Your teeth are empty. At night spirits wander: weaken one, and seal it.");
        int sequence = DarknessPathway.sequenceOf(player);
        if (sequence > spirit.from) return DarknessPathway.refuse(player, "It does not listen to you yet.");
        Spirits.Out out = Spirits.out(player, spirit);
        if (out != null && comesBack(player)) {
            Spirits.goesBack(out);
            return AbilityWheel.Result.FREE;
        }
        if (out != null && sequence > 3 && Teeth.count(player, spirit) <= Spirits.out(player).stream().filter(one -> one.one.look == spirit).count()) return DarknessPathway.refuse(player, "The " + spirit.title + " is still out.");
        if (out == null && Spirits.out(player).size() >= Spirits.most(sequence)) return DarknessPathway.refuse(player, Spirits.most(sequence) + " spirits out at once are all you can hold.");
        if (out != null) Spirits.goesBack(out);
        if (!Spirits.comes(player, sl, spirit)) return DarknessPathway.refuse(player, "There is nothing here for the " + spirit.title + " to do.");
        return AbilityWheel.Result.DONE;
    }

    // ---------- Seal a Spirit ----------

    /** Spirits, and from Sequence 1 on the undead. */
    static boolean isSpirit(LivingEntity you, LivingEntity one) {
        BodyKind kind = BodyKind.of(one);
        return kind == BodyKind.SPIRIT || kind == BodyKind.UNDEAD && DarknessPathway.sequenceOf(you) <= 1;
    }

    /** Weak enough: below a quarter of its health, a half from Sequence 3 on; or asleep. */
    static boolean yields(LivingEntity you, LivingEntity one) {
        return Sleepers.isAsleep(one) || WildSpirits.isSoul(one) || one.getHealth() < one.getMaxHealth() * (DarknessPathway.sequenceOf(you) <= 3 ? .5f : .25f);
    }

    static AbilityWheel.Result seal(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        double reach = DarknessPathway.grownReach(player, 5, SEALS);
        LivingEntity target = Spells.aimLiving(player, sl, sequence == 0 ? CALLS : reach, false, one -> !(one instanceof Player) && isSpirit(player, one) && net.lukario.circleofinevitability.status.SeenBySome.sees(player, one) && !Spells.isFriend(player, one));
        if (target != null) return seals(player, sl, target, sequence);
        if (sequence <= 2 && Spells.aimLiving(player, sl, reach, false, one -> Spells.isEnemy(player, one)) instanceof LivingEntity master) {
            // whoever has servants loses one
            Mob servant = master.level() instanceof ServerLevel ? Marionette.of(master).stream().filter(one -> one.isAlive() && !DarknessPathway.great(one)).findFirst().orElse(null) : null;
            if (servant != null) {
                if (!Teeth.add(player, WildSpirits.kindOf(servant))) return DarknessPathway.refuse(player, "No tooth is empty.");
                takes(player, sl, servant);
                return AbilityWheel.Result.DONE;
            }
        }
        if (sequence <= 2 && Spells.aimAlly(player, sl, reach) instanceof LivingEntity friend && friend != player) {
            if (net.lukario.circleofinevitability.status.Unbound.breakControl(friend) > 0) return AbilityWheel.Result.DONE;
        }
        return DarknessPathway.refuse(player, sequence <= 1 ? "Look at a spirit or at something undead." : "Look at a spirit. At night they wander, each in its own places.");
    }

    private static AbilityWheel.Result seals(ServerPlayer player, ServerLevel sl, LivingEntity target, int sequence) {
        if (target instanceof Mob one && DarknessMatchups.belongsToDeath(player, one)) return DarknessPathway.refuse(player, "It belongs to Death. Only a Knight of Misfortune takes it away.");
        Spirit spirit = WildSpirits.kindOf(target);
        boolean comes = sequence == 0 && net.lukario.circleofinevitability.combat.SequenceGap.of(target, player) <= 0 && !DarknessPathway.great(target);      // it comes when you call it
        if (!comes && !yields(player, target)) return DarknessPathway.refuse(player, "It is still too strong: below " + (sequence <= 3 ? "half" : "a quarter") + " of its health, or asleep.");
        if (Teeth.total(player) >= Teeth.room(player)) return DarknessPathway.refuse(player, "No tooth is empty.");
        if (spirit.from < sequence || DarknessPathway.great(target) && net.lukario.circleofinevitability.combat.SequenceGap.of(target, player) > 0) {
            SpiritsFx.drawsIn(Eyes.all(sl), player, target.getBoundingBox().getCenter());
            net.lukario.circleofinevitability.combat.Later.run(sl, 8, () -> {
                SpiritsFx.spiritFades(Eyes.all(sl), target.position().add(0, 1, 0));
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("It stands above you, and breaks out again."));
            });
            return AbilityWheel.Result.DONE;
        }
        Teeth.add(player, spirit);
        takes(player, sl, target);
        return AbilityWheel.Result.DONE;
    }

    /** It is drawn out into a spiral that runs into your mouth. */
    static void takes(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        Vec3 at = target.getBoundingBox().getCenter();
        Eyes eyes = Eyes.all(sl);
        for (int i = 0; i < DRAWS; i += 4) net.lukario.circleofinevitability.combat.Later.run(sl, i, () -> SpiritsFx.drawsIn(eyes, player, at));
        net.lukario.circleofinevitability.combat.Later.run(sl, DRAWS, () -> SpiritsFx.sealed(eyes, player, at));
        if (WildSpirits.isWild(target)) WildSpirits.goes((Mob) target);
        else target.discard();
        player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(WildSpirits.kindOf(target).title + " sits in your tooth."));
    }

    // ---------- Break a Tooth ----------

    /** One, two at Sequence 1, four at 0: the one you chose first, then whatever else you carry. */
    static AbilityWheel.Result breaks(ServerPlayer player, ServerLevel sl) {
        Spirit first = chosen(player);
        if (first == null) return DarknessPathway.refuse(player, "Your teeth are empty.");
        int sequence = DarknessPathway.sequenceOf(player), many = sequence == 0 ? 4 : sequence == 1 ? 2 : 1;
        List<Spirit> burst = new ArrayList<>(List.of(first));
        List<Spirit> rest = new ArrayList<>();
        Teeth.all(player).forEach((spirit, count) -> { for (int i = spirit == first ? 1 : 0; i < count; i++) rest.add(spirit); });
        while (burst.size() < many && !rest.isEmpty()) burst.add(rest.removeFirst());
        for (Spirit spirit : burst) if (sequence <= 2) Teeth.lend(player, spirit); else Teeth.take(player, spirit);
        LivingEntity aimed = Spells.aimEnemy(player, sl, BURSTS);
        Vec3 at = aimed != null ? aimed.position() : Spells.aimGround(player, sl, BURSTS);
        for (int i = 0; i < burst.size(); i++) {
            Spirit spirit = burst.get(i);
            net.lukario.circleofinevitability.combat.Later.run(sl, i * 5, () -> bursts(player, sl, at, spirit, sequence));
        }
        return AbilityWheel.Result.DONE;
    }

    static void bursts(LivingEntity you, ServerLevel sl, Vec3 at, Spirit spirit, int sequence) {
        SpiritsFx.breaksTooth(Eyes.all(sl), you, at, WIDE);
        net.lukario.circleofinevitability.combat.Later.run(sl, SpiritsFx.TOOTH_BURSTS, () -> {
            if (!you.isAlive() || you.level() != sl) return;
            for (LivingEntity one : Spells.enemiesAround(you, sl, at, WIDE)) {
                Spirits.One mark = Spirits.ALL.get(spirit);
                DarknessPathway.strike(you, one, DarknessGrowth.TOOTH.floatAt(sequence) * Spirits.harder(you, one), mark.pierces ? DarknessPathway.How.TRUE : DarknessPathway.How.PLAIN);
                if (!one.isAlive()) continue;
                mark.mark.on(you, one, sl);
                if (sequence <= 3) Moods.horror(you, one, HORROR);
            }
        });
    }
}
