package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Step 4: a quenched blade, then a hilt, and the runes above it light up; the smith repeats the row (RuneGame) and each right rune pours
 * spirituality in. Runes float above the block, where a click meets no block: the client sends SRunePacket for those.
 */
public class AltarBlockEntity extends StationBlockEntity {

    public static final int RUNES = ForgeTuning.RUNES;
    /** Half the size of a rune: across, up and deep. */
    private static final double WIDE = .11, HIGH = .15, DEEP = .08;

    private ItemStack hilt = ItemStack.EMPTY, finished = ItemStack.EMPTY;
    private final RuneGame game = new RuneGame();
    private long litAt;
    /** The client's copy of the game's longest row; the row itself never reaches it. */
    private int longest;

    public AltarBlockEntity(BlockPos pos, BlockState state) { super(ForgeStations.ALTAR_ENTITY.get(), pos, state); }

    // ---- what everybody may ask

    public ItemStack hilt() { return hilt; }
    public ItemStack finished() { return finished; }
    public boolean awakening() { return game.running; }
    /** The row is being played; the smith listens. */
    public boolean showing() { return game.running && game.showing; }
    /** The rune that is lit, or -1, and since when. */
    public int litRune() { return game.lit; }
    public long litAt() { return litAt; }
    public int runesDone() { return game.done; }
    public int rowLength() { return game.length; }
    /** The longest row of this awakening, 0 while there is none. */
    public int longestRow() { return game.running && game.longest() == 0 ? longest : game.longest(); }
    public int wrong() { return work() instanceof Billet billet ? billet.wrongRunes() : 0; }

    /** The rune that is right now, -1 while the smith may not press. Server only; for tests only. */
    public int answer() { return game.answer(); }

    /** The middle of a rune, in the block turned to the north. */
    public static Vec3 runeAt(int i) { return new Vec3(.5 + (i - (RUNES - 1) / 2.0) * .22, 1.35, .5); }

    /** The rune this look falls on, or -1. */
    public int aimed(Vec3 eye, Vec3 look) {
        int best = -1;
        double nearest = ForgeTuning.NEAR;
        for (int i = 0; i < RUNES; i++) {
            double far = meets(toLocal(eye), turn(look), runeAt(i), 0);
            if (far >= 0 && far < nearest) { nearest = far; best = i; }
        }
        return best;
    }

    /** How far along the ray a rune is met, -1: it is not. 'wider' makes it bigger on all sides. */
    private static double meets(Vec3 from, Vec3 way, Vec3 rune, double wider) {
        double in = 0, out = ForgeTuning.NEAR;
        double[] start = {from.x - rune.x, from.y - rune.y, from.z - rune.z}, step = {way.x, way.y, way.z}, half = {WIDE + wider, HIGH + wider, DEEP + wider};
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(step[axis]) < 1e-7) {
                if (Math.abs(start[axis]) > half[axis]) return -1;
                continue;
            }
            double one = (-half[axis] - start[axis]) / step[axis], other = (half[axis] - start[axis]) / step[axis];
            in = Math.max(in, Math.min(one, other));
            out = Math.min(out, Math.max(one, other));
        }
        return in <= out ? in : -1;
    }

    // ---- hands

    @Override public boolean takes(ItemStack stack) { return game.running || !finished.isEmpty() || Billet.of(stack) != null || ForgeHooks.hilt(stack) != null; }

    @Override
    protected void clicked(ServerPlayer player, ItemStack held) {
        if (game.running) {
            if (player.isShiftKeyDown() && held.isEmpty()) {
                stop();
                hint(player, "awaken_stopped");
            } else presses(player, aimed(player.getEyePosition(), player.getLookAngle()));
            return;
        }
        if (handsRest()) return;
        if (!finished.isEmpty()) {
            if (give(player, finished)) finished = ItemStack.EMPTY;
            changed();
        } else if (Billet.of(held) instanceof Billet billet) {
            if (!piece.isEmpty()) hint(player, "altar_full");
            else if (billet.stage() != Billet.Stage.QUENCHED) hint(player, "not_quenched");
            else {
                piece = take(held, 1);
                sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .7f);
                hint(player, "needs_hilt");
                changed();
            }
        } else if (ForgeHooks.hilt(held) != null) {
            if (piece.isEmpty()) hint(player, "needs_quenched");
            else if (!hilt.isEmpty()) hint(player, "altar_full");
            else {
                hilt = take(held, 1);
                changed();
                begins(player);
            }
        } else if (held.isEmpty()) {
            if (player.isShiftKeyDown()) {
                if (!hilt.isEmpty()) { if (give(player, hilt)) hilt = ItemStack.EMPTY; }
                else if (!piece.isEmpty()) givePiece(player);
                changed();
            } else if (piece.isEmpty()) hint(player, "needs_quenched");
            else if (hilt.isEmpty()) hint(player, "needs_hilt");
            else begins(player);
        }
    }

    private void begins(ServerPlayer player) {
        Billet billet = work();
        if (billet == null) return;
        if (!ForgeHooks.isBeyonder(player)) hint(player, "no_beyonder");
        else if (!ForgeHooks.mayAwaken(player, worldPosition, billet.sequence())) hint(player, "needs_table");
        else {
            game.start(billet.sequence(), ForgeHooks.sequenceOf(player), player.getRandom()::nextInt);
            sound(SoundEvents.BEACON_ACTIVATE, .7f, 1.3f);
            hintHelped(player, game.longest() < RuneGame.lastLength(billet.sequence(), billet.sequence()) ? "awaken_begins.few" : "awaken_begins");
            changed();
        }
    }

    // ---- the runes

    /** The client clicked a rune. It says which; the smith must really look at it, or nearly (their last turn may still be on its way). */
    public void clickedRune(ServerPlayer player, int rune) {
        if (!(level instanceof ServerLevel) || isRemoved() || !game.running || rune < 0 || rune >= RUNES || !player.getUUID().equals(smith())) return;
        helpedBy(player);
        Vec3 from = toLocal(player.getEyePosition()), way = turn(player.getLookAngle());
        presses(player, meets(from, way, runeAt(rune), .12) >= 0 ? rune : aimed(player.getEyePosition(), player.getLookAngle()));
    }

    private void presses(ServerPlayer player, int rune) {
        Billet billet = work();
        if (!(level instanceof ServerLevel sl) || billet == null || rune < 0 || !game.listens()) return;
        if (game.costs(rune) && !ForgeHooks.pays(player, ForgeHooks.runeCost(player, billet.sequence(), RuneGame.runesInAll(game.longest())))) {
            hint(player, "low_spirituality");
            sound(SoundEvents.FIRE_EXTINGUISH, .5f, 1.5f);
            return;
        }
        RuneGame.Event event = game.press(rune);
        if (event == RuneGame.Event.NONE) return;
        if (event == RuneGame.Event.WRONG) {
            wrong(sl, player, billet.wrongRune());
            return;
        }
        rings(sl, rune);
        if (event == RuneGame.Event.DONE) finish(sl, player, billet);
        else {
            if (event == RuneGame.Event.ROUND) hint(player, "round_done", game.length);
            changed();
        }
    }

    private void rings(ServerLevel sl, int rune) {
        litAt = time();
        sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f, ForgeTuning.TONES[rune % ForgeTuning.TONES.length]);
        Vec3 at = toWorld(runeAt(rune));
        sl.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 6, .08, .1, .08, .1);
    }

    private void wrong(ServerLevel sl, ServerPlayer player, Billet next) {
        int most = RuneGame.mostWrong(help());
        setBillet(next);                                                                       // it stays on the blade, if there is still one afterwards
        if (next.wrongRunes() >= most) {
            goesWrong(sl, player, "ruined.backlash");
            particles(sl, ParticleTypes.EXPLOSION, 2, .3);
            float hurts = Math.min(ForgeTuning.BACKLASH, player.getHealth() - 2);              // never the last heart
            if (hurts > 0) player.hurtServer(sl, sl.damageSources().magic(), hurts);
            Vec3 away = player.position().subtract(Vec3.atCenterOf(worldPosition)).multiply(1, 0, 1);
            player.setDeltaMovement((away.lengthSqr() < .01 ? new Vec3(0, 0, 1) : away.normalize()).scale(.9).add(0, .4, 0));
            player.hurtMarked = true;
            return;
        }
        sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, .4f, 1.6f);
        hint(player, "wrong_rune", most - next.wrongRunes());
    }

    private void finish(ServerLevel sl, ServerPlayer player, Billet billet) {
        float score = RuneGame.score(billet.wrongRunes(), help());
        ItemStack weapon = ForgeHooks.finish(player, billet, score, hilt);
        game.stop();
        if (weapon.isEmpty()) {                                                                // a weapon this version does not know: nothing is lost
            changed();
            return;
        }
        piece = ItemStack.EMPTY;
        hilt = ItemStack.EMPTY;
        finished = weapon;
        sound(SoundEvents.PLAYER_LEVELUP, 1, .8f);
        sound(SoundEvents.BEACON_ACTIVATE, 1, 1.6f);
        particles(sl, ParticleTypes.END_ROD, 40, .4);
        hint(player, "awaken_done", Component.translatable("quality.circle_of_inevitability.spirit_forge." + ForgeHooks.qualityOf(weapon)));
        changed();
    }

    @Override
    protected void tick(ServerLevel sl, @Nullable ServerPlayer near) {
        Billet billet = work();
        if (!game.running || billet == null) return;
        int lit = game.lit;
        boolean showing = game.showing;
        if (game.tick(billet.sequence(), help()) == RuneGame.Event.LIT) rings(sl, game.lit);
        if (lit == game.lit && showing == game.showing && litAt != time()) return;
        if (near != null && showing && !game.showing) {
            if (game.length == 1) hint(near, "repeat.one");
            else hint(near, "repeat", game.length);
        }
        changed();
    }

    private void stop() {
        game.stop();
        changed();
    }

    /** The wrong runes stay on the blade; the row begins anew. */
    @Override protected void giveUp(ServerLevel sl) { stop(); }
    /** The same: blade and hilt lie there, and each further wrong rune strikes back again. */
    @Override protected void fails(ServerLevel sl) { stop(); }
    @Override protected boolean isPlaying() { return game.running; }
    @Override protected boolean atWork() { return game.running; }
    @Override protected boolean isEmpty() { return piece.isEmpty() && hilt.isEmpty() && finished.isEmpty(); }

    @Override
    protected List<ItemStack> takeOthers() {
        List<ItemStack> all = List.of(hilt, finished);
        hilt = ItemStack.EMPTY;
        finished = ItemStack.EMPTY;
        game.stop();
        return all;
    }

    // ---- saved. The row itself is not: after a pause it is another one, and nobody's client learns it

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!hilt.isEmpty()) out.store("Hilt", ItemStack.CODEC, hilt);
        if (!finished.isEmpty()) out.store("Finished", ItemStack.CODEC, finished);
        out.putBoolean("Awakening", game.running);
        out.putBoolean("Showing", game.showing);
        out.putInt("Lit", game.lit);
        out.putLong("LitAt", litAt);
        out.putInt("Done", game.done);
        out.putInt("Length", game.length);
        out.putInt("Longest", longestRow());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        hilt = in.read("Hilt", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        finished = in.read("Finished", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        game.running = in.getBooleanOr("Awakening", false);
        game.showing = in.getBooleanOr("Showing", false);
        game.lit = in.getIntOr("Lit", -1);
        litAt = in.getLongOr("LitAt", 0);
        game.done = in.getIntOr("Done", 0);
        game.length = in.getIntOr("Length", 0);
        longest = in.getIntOr("Longest", 0);
    }
}
