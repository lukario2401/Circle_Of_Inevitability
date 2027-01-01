package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Step 1: metal, a spirit ingot and fuel go in; an empty hand pumps the bellows; SmeltGame does the rest. A billet that has grown cold is
 * heated again the same way. Sneaking with an empty hand takes things back.
 */
public class CrucibleBlockEntity extends StationBlockEntity {

    private ItemStack metal = ItemStack.EMPTY, ingot = ItemStack.EMPTY;
    private int fuel;
    private boolean lit;
    private long pumpedAt = -1000;
    /** The billet in it was just made here: an empty hand takes it, however hot. */
    private boolean made;
    private final SmeltGame game = new SmeltGame();

    public CrucibleBlockEntity(BlockPos pos, BlockState state) { super(ForgeStations.CRUCIBLE_ENTITY.get(), pos, state); }

    // ---- what everybody may ask

    /** All three 0 to 100. */
    public float temperature() { return game.temperature; }
    public float bandCentre() { return game.bandCentre(Math.max(0, sequence()), help()); }
    public float bandHalf() { return SmeltGame.bandHalf(Math.max(0, sequence()), help()); }
    /** Both 0 to 1. */
    public float progress() { return game.progress(Math.max(0, sequence()), help()); }
    public float burn() { return game.burn; }
    public int fuelTicks() { return fuel; }
    public boolean burning() { return lit && fuel > 0; }
    public long pumpedAt() { return pumpedAt; }
    public boolean hasMetal() { return !metal.isEmpty(); }
    public boolean hasIngot() { return !ingot.isEmpty(); }
    public boolean smelting() { return game.running; }
    /** "iron", "diamond", "netherite", or "" while there is none. */
    public String metalId() { return metal.isEmpty() ? "" : ForgeHooks.metal(metal); }
    @Override public int sequence() { return ingot.isEmpty() ? super.sequence() : ForgeHooks.ingotSequence(ingot); }
    @Override public float heat() { return piece.isEmpty() ? game.temperature / 100 : super.heat(); }

    // ---- hands

    @Override
    public boolean takes(ItemStack stack) {
        return Billet.of(stack) != null || ForgeHooks.fuel(stack) > 0 || ForgeHooks.ingotSequence(stack) >= 0 || !ForgeHooks.metal(stack).isEmpty();
    }

    @Override
    protected void clicked(ServerPlayer player, ItemStack held) {
        if (held.isEmpty()) {
            if (player.isShiftKeyDown()) takesBack(player);
            else pumps(player);
            return;
        }
        if (handsRest()) return;
        if (ForgeHooks.fuel(held) > 0) addsFuel(player, held);
        else if (Billet.of(held) instanceof Billet billet) addsBillet(player, held, billet);
        else if (ForgeHooks.ingotSequence(held) >= 0) addsIngot(player, held);
        else addsMetal(player, held, ForgeHooks.metal(held));
    }

    private void addsFuel(ServerPlayer player, ItemStack held) {
        int more = ForgeHooks.fuel(held);
        if (fuel + more > ForgeTuning.FUEL_MOST) {
            hint(player, "fuel_full");
            return;
        }
        if (take(held, 1).isEmpty()) return;
        fuel += more;
        sound(SoundEvents.FLINTANDSTEEL_USE, .6f, .7f);
        hint(player, "fuel", fuel / 20);
        changed();
    }

    private void addsBillet(ServerPlayer player, ItemStack held, Billet billet) {
        if (!piece.isEmpty() || hasMetal() || hasIngot()) hint(player, "crucible_full");
        else if (billet.stage() == Billet.Stage.QUENCHED) hint(player, "quenched_no_heat");
        else {
            piece = take(held, 1);
            made = false;
            sound(SoundEvents.ANVIL_LAND, .4f, 1.3f);
            hint(player, "reheat");
            changed();
        }
    }

    private void addsIngot(ServerPlayer player, ItemStack held) {
        int sequence = ForgeHooks.ingotSequence(held);
        String wants = ForgeHooks.metalOf(sequence);
        if (!piece.isEmpty() || hasIngot()) hint(player, "crucible_full");
        else if (hasMetal() && !metalId().equals(wants)) hint(player, "other_metal." + wants, sequence);
        else {
            ingot = take(held, 1);
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .8f);
            if (!hasMetal()) hint(player, "needs_metal." + wants, ForgeHooks.metalCount(wants));
            else hint(player, fuel > 0 ? "pump" : "needs_fuel");
            changed();
        }
    }

    private void addsMetal(ServerPlayer player, ItemStack held, String which) {
        int count = ForgeHooks.metalCount(which);
        if (which.isEmpty()) return;
        if (!piece.isEmpty() || hasMetal()) hint(player, "crucible_full");
        else if (hasIngot() && !which.equals(ForgeHooks.metalOf(sequence()))) hint(player, "other_metal." + ForgeHooks.metalOf(sequence()), sequence());
        else if (held.getCount() < count) hint(player, "needs_metal." + which, count);
        else {
            metal = take(held, count);
            sound(SoundEvents.ANVIL_LAND, .4f, 1.5f);
            hint(player, !hasIngot() ? "needs_ingot" : fuel > 0 ? "pump" : "needs_fuel");
            changed();
        }
    }

    private void takesBack(ServerPlayer player) {
        if (game.running) hint(player, "no_way_back");
        else if (!piece.isEmpty()) givePiece(player);
        else if (hasIngot()) { if (give(player, ingot)) ingot = ItemStack.EMPTY; }
        else if (hasMetal()) { if (give(player, metal)) metal = ItemStack.EMPTY; }
        else hint(player, "needs_ingot");
        changed();
    }

    private void pumps(ServerPlayer player) {
        if (handsRest() || time() - pumpedAt < ForgeTuning.PUMP_REST) return;
        if (!piece.isEmpty() && (made || fuel <= 0 || heat() >= ForgeTuning.HOT_ENOUGH)) {
            if (!made && fuel <= 0 && heat() < ForgeTuning.ORANGE) hint(player, "needs_fuel");
            givePiece(player);
            return;
        }
        if (piece.isEmpty() && !hasIngot()) hint(player, "needs_ingot");
        else if (piece.isEmpty() && !hasMetal()) hint(player, "needs_metal." + ForgeHooks.metalOf(sequence()), ForgeHooks.metalCount(ForgeHooks.metalOf(sequence())));
        else if (fuel <= 0) hint(player, "needs_fuel");
        else {
            if (!lit) sound(SoundEvents.FIRECHARGE_USE, .7f, .8f);
            lit = true;
            if (piece.isEmpty() && !game.running) {
                game.start(player.getRandom().nextFloat() * 6.28f, ForgeHooks.spoiled(ingot));
                hintHelped(player, "smelt_begins");
            }
            game.pump();
            pumpedAt = time();
            sound(SoundEvents.PHANTOM_FLAP, .8f, .6f);
            changed();
        }
    }

    // ---- the fire

    @Override
    protected void tick(ServerLevel sl, @Nullable ServerPlayer near) {
        if (!lit && !game.running && game.temperature <= ForgeTuning.COLD + .5f) return;
        if (lit && piece.isEmpty() && !game.running && time() - pumpedAt > ForgeTuning.EMBERS) lit = false;
        if (lit && --fuel <= 0) {
            fuel = 0;
            lit = false;
            sound(SoundEvents.FIRE_EXTINGUISH, .5f, .8f);
            if (near != null) hint(near, "needs_fuel");
        }
        int sequence = sequence();
        switch (game.tick(Math.max(0, sequence), lit, near != null, help())) {
            case DONE -> {
                float score = game.score();
                game.stop();
                metal = ItemStack.EMPTY;
                ingot = ItemStack.EMPTY;
                piece = Billet.smelted(sequence, score, time()).stack();
                made = true;
                sound(SoundEvents.PLAYER_LEVELUP, .6f, 1.2f);
                particles(sl, ParticleTypes.FLAME, 20, .25);
                hint(near, "smelt_done", Math.round(score * 100));
                changed();
            }
            case SPARED -> {
                sound(SoundEvents.LAVA_EXTINGUISH, 1, .8f);
                hint(near, "spared");
                changed();
            }
            case BURNED -> goesWrong(sl, near, "ruined.burned");
            case NONE -> { if (time() % ForgeTuning.SMELT_SYNC == 0 && (lit || near != null || game.temperature > ForgeTuning.COLD + .5f)) glows(); }
        }
        if (game.running && game.burn > .3f && time() % 10 == 0) particles(sl, ParticleTypes.LARGE_SMOKE, 4, .2);
    }

    /** The billet in the fire gets as hot as the fire, and everybody sees how hot that is. */
    private void glows() {
        Billet billet = work();
        if (billet != null) {
            float heat = heat(), fire = ForgeTuning.clamp(game.temperature / ForgeTuning.REHEAT_AT);
            if (fire > heat) {
                float follows = 1 - (float) Math.pow(1 - ForgeTuning.REHEAT_FOLLOWS, ForgeTuning.SMELT_SYNC);
                billet.heated(Math.min(1, heat + (fire - heat) * follows + .002f), time(), billet.halfLife()).on(piece);
            }
        }
        changed();
    }

    /** Nothing to do when the smith leaves: the fire burns down, and the score stands still until somebody goes on. */
    @Override protected void giveUp(ServerLevel sl) {}
    /** The smelt begins anew with the next pump, and with all faults of this one and some more: nobody gains by letting it burn. */
    @Override
    protected void fails(ServerLevel sl) {
        ForgeHooks.spoil(ingot, game.outside + Math.round(ForgeTuning.FAIL_FAULTS * SmeltGame.needed(Math.max(0, sequence()), 0)));
        game.stop();
        game.burn = game.air = 0;
        game.temperature = ForgeTuning.SPARED_TEMPERATURE;
        pumpedAt = time() + ForgeTuning.FAIL_PAUSE;
    }
    @Override protected boolean isPlaying() { return false; }
    @Override protected boolean atWork() { return game.running; }
    @Override protected boolean isEmpty() { return piece.isEmpty() && metal.isEmpty() && ingot.isEmpty(); }

    /** Out of a running smelt the ingot takes the time outside the band with it: the next smelt begins with that. */
    @Override
    protected List<ItemStack> takeOthers() {
        if (game.running) ForgeHooks.spoil(ingot, game.outside);
        List<ItemStack> all = List.of(metal, ingot);
        metal = ItemStack.EMPTY;
        ingot = ItemStack.EMPTY;
        game.stop();
        game.burn = 0;
        return all;
    }

    // ---- saved

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!metal.isEmpty()) out.store("Metal", ItemStack.CODEC, metal);
        if (!ingot.isEmpty()) out.store("Ingot", ItemStack.CODEC, ingot);
        out.putInt("Fuel", fuel);
        out.putBoolean("Lit", lit);
        out.putBoolean("Made", made);
        out.putLong("PumpedAt", pumpedAt);
        out.putFloat("Temperature", game.temperature);
        out.putFloat("Air", game.air);
        out.putBoolean("Smelting", game.running);
        out.putInt("Age", game.age);
        out.putFloat("Phase", game.phase);
        out.putInt("Inside", game.inside);
        out.putInt("Outside", game.outside);
        out.putFloat("Burn", game.burn);
        out.putInt("Spared", game.spared);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        metal = in.read("Metal", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        ingot = in.read("Ingot", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        fuel = in.getIntOr("Fuel", 0);
        lit = in.getBooleanOr("Lit", false);
        made = in.getBooleanOr("Made", false);
        pumpedAt = in.getLongOr("PumpedAt", -1000);
        game.temperature = in.getFloatOr("Temperature", ForgeTuning.COLD);
        game.air = in.getFloatOr("Air", 0);
        game.running = in.getBooleanOr("Smelting", false) && !metal.isEmpty() && !ingot.isEmpty();
        game.age = in.getIntOr("Age", 0);
        game.phase = in.getFloatOr("Phase", 0);
        game.inside = in.getIntOr("Inside", 0);
        game.outside = in.getIntOr("Outside", 0);
        game.burn = in.getFloatOr("Burn", 0);
        game.spared = in.getIntOr("Spared", 0);
    }
}
