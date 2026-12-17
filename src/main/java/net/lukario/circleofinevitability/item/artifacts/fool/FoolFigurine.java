package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Charges;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.SequenceGate;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Paper Figurine Substitute (Fool, Sequence 7, passive). A killing blow lands on a paper figurine instead: the doll
 * stands where the wearer stood and tears, the wearer comes back a few blocks away (away from whoever struck), at the
 * health they had before the blow. Each figurine burns one paper from the inventory (none in creative, none at all while FoolState.NEEDS_PAPER is false). At most
 * MAX_CHARGES in a row; after that it has to recover: one figurine comes back RECHARGE ticks after the last one burned.
 *
 * Never catches what no save catches (DeathSaves: /kill, the void, a strike made to pierce wards, the Fool's own price)
 * and is refused where a Decree forbids stand-ins (that counts as a Violation). With no paper, or no figurine left, it
 * lets the death through to the next save (Marionette Interchange, then Miracle, then Resurrection).
 *
 * Part 1 registers BOON on the Fool's Uniqueness before FoolInterchange.BOON (the order of boons is the order of saves).
 */
public final class FoolFigurine implements UniquenessBoon {
    /** Sequence it opens at (wiki: Magician). */
    public static final int SEQUENCE = 7;
    /** Figurines in a row before it has to recover. */
    public static final int MAX_CHARGES = 3;
    /** Ticks for one figurine to come back after the last one burned (45 s). */
    public static final int RECHARGE = 20 * 45;
    /** How far (blocks) the wearer comes back from where the figurine took the blow. */
    public static final double ESCAPE = 5.0;
    /** How far (blocks) to look for a safe place near that spot when it is not safe. */
    public static final int ESCAPE_SEARCH = 4;
    /** Ticks no attack lands on the wearer after the figurine took the blow (the rest of a volley). */
    public static final int GRACE = 20;
    /** The least air (share of the maximum) they come back with, when they were drowning. */
    public static final float AIR_SHARE = 1 / 3f;
    /** The figurines' key prefix in the Uniqueness's per-player state. */
    public static final String KEY = "fool_figurine";

    public static final FoolFigurine BOON = new FoolFigurine();

    private FoolFigurine() {}

    /** The wearer's figurines (left(), take(), refill()...). */
    public static Charges charges(Wielder w) {
        return Charges.of(w, KEY, MAX_CHARGES, RECHARGE);
    }

    /** True when a figurine would take a killing blow now: one is left and there is paper to burn. */
    public static boolean ready(Wielder w) {
        return charges(w).left() > 0 && hasPaper(w.player());
    }

    @Override
    public int minLevel() {
        return SequenceGate.level(this, SEQUENCE);
    }

    @Override
    public Component describe() {
        return Component.literal("Paper Figurine Substitute: a killing blow lands on a paper figurine ("
                + (FoolState.NEEDS_PAPER ? "one paper each, " : "") + MAX_CHARGES + " in a row) and you reappear a few blocks away").withStyle(ChatFormatting.GRAY);
    }

    @Override
    public void second(Wielder w) {
        Charges figurines = charges(w);
        if (figurines.catchUp() > 0)
            w.player().sendOverlayMessage(Component.literal("Paper figurines ready: " + figurines.left() + "/" + MAX_CHARGES)
                    .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean savesFromDeath(Wielder w, DamageSource source) {
        ServerPlayer player = w.player();
        ServerLevel sl = w.level();
        DeathSaves.Check save = DeathSaves.check(player, source).price(w.uniqueness()).rules(Decree.Rule.STAND_INS);
        if (!save.ok()) return false;
        Charges figurines = charges(w);
        if (figurines.left() <= 0 || !hasPaper(player)) return false;
        if (!save.claim()) return false;                                    // a Decree against stand-ins: counted

        figurines.take();
        burnPaper(player);
        Vec3 was = player.position();
        float facing = player.getYRot();

        DeathSaves.undoBlow(player);
        player.clearFire();
        player.resetFallDistance();
        player.setAirSupply(Math.max(player.getAirSupply(), (int) (player.getMaxAirSupply() * AIR_SHARE)));
        DeathSaves.grace(player, GRACE);
        StandBack.lose(sl, player, StandBack.FORGET_RADIUS);

        Vec3 to = escapeSpot(player, sl, was, source);
        if (to != null && StandBack.place(player, to)) FoolFigurineFx.arrive(sl, to);
        FoolFigurineFx.figurine(sl, was, facing);

        int left = figurines.left();
        player.sendOverlayMessage(Component.literal(left > 0
                ? "A paper figurine took the blow (" + left + " left)"
                : "A paper figurine took the blow (none left: they come back one by one)").withStyle(ChatFormatting.GRAY));
        return true;
    }

    /**
     * Where the wearer comes back: about ESCAPE blocks from 'was', away from whoever struck (or behind them when no one
     * did), somewhere safe to stand. Null when there is nowhere: they stay where they are (the figurine still took it).
     */
    static @Nullable Vec3 escapeSpot(ServerPlayer player, ServerLevel sl, Vec3 was, DamageSource source) {
        Entity danger = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        Vec3 away = danger != null && danger != player ? was.subtract(danger.position()) : Spells.flatLook(player).scale(-1);
        Vec3 spot = Spells.freeSpotNear(player, sl, was, away, ESCAPE);
        if (spot != null && SafeSpots.landingSafe(sl, spot)) return spot;
        Vec3 wanted = was.add(new Vec3(away.x, 0, away.z).normalize().scale(ESCAPE));
        spot = SafeSpots.landing(player, sl, wanted, ESCAPE_SEARCH, true);
        return spot != null && SafeSpots.landingSafe(sl, spot) ? spot : null;
    }

    /** True when the player has paper to burn (always in creative). */
    static boolean hasPaper(ServerPlayer player) {
        if (!FoolState.NEEDS_PAPER || player.getAbilities().instabuild) return true;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (inventory.getItem(i).is(Items.PAPER)) return true;
        return false;
    }

    /** Burns one paper from the inventory (none in creative). False when there was none. */
    static boolean burnPaper(ServerPlayer player) {
        if (!FoolState.NEEDS_PAPER || player.getAbilities().instabuild) return true;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.is(Items.PAPER)) continue;
            stack.shrink(1);
            inventory.setChanged();
            return true;
        }
        return false;
    }
}
