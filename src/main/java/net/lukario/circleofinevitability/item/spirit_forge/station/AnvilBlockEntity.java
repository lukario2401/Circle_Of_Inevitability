package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.SmithHelp;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Step 2: the billet lies on the anvil under the outline of a weapon, and each left click strikes the cell the smith looks at (HammerGame).
 * An empty hand chooses the weapon before the first strike; sneaking with one takes the billet off. All of the game is in the billet, so it can
 * be carried to the fire and back. Left clicks come from the client as SAnvilStrikePacket, one for each press.
 */
public class AnvilBlockEntity extends StationBlockEntity {

    /** Where the grid lies, in the block turned to the north. */
    public static final double TOP = 14 / 16.0, LEFT = 1 / 16.0, RIGHT = 15 / 16.0, BACK = 4 / 16.0, FRONT = 12 / 16.0;

    private long struckAt = -1000, finishedAt = -1000;
    private int struckCell = -1;
    /** The drawing of this billet and what follows from it; looked up again when weapon or Sequence changes. */
    private String drawnFor = "";
    private Outline.@Nullable Detail drawn;
    private int[] wanted = {}, bar = {};

    public AnvilBlockEntity(BlockPos pos, BlockState state) { super(ForgeStations.ANVIL_ENTITY.get(), pos, state); }

    // ---- what everybody may ask

    private Outline.@Nullable Detail drawing() {
        Billet billet = work();
        String now = billet == null || level == null || billet.stage() != Billet.Stage.SMELTED ? "" : billet.type() + " " + billet.sequence();
        if (!now.equals(drawnFor)) {
            drawn = now.isEmpty() ? null : Outline.of(level, billet.type(), billet.sequence());
            wanted = drawn == null ? new int[0] : drawn.wanted();
            bar = drawn == null ? wanted : HammerGame.start(wanted, drawn.columns());
            drawnFor = now;
        }
        return drawn;
    }

    /** There is a billet here that still gets its shape, and a weapon is chosen. */
    public boolean hasOutline() { return drawing() != null; }
    public int columns() { return drawing() instanceof Outline.Detail one ? one.columns() : 0; }
    public int rows() { return drawing() instanceof Outline.Detail one ? one.rows().size() : 0; }
    /** Thickness of a cell (row * columns + column) as it is, and as it should be. */
    public int cell(int i) {
        if (!hasOutline() || i < 0 || i >= wanted.length) return 0;
        List<Integer> cells = work().cells();
        return cells.size() == wanted.length ? cells.get(i) : bar[i];
    }
    public int wanted(int i) { return hasOutline() && i >= 0 && i < wanted.length ? wanted[i] : 0; }
    public int strikesLeft() {
        return drawing() instanceof Outline.Detail one ? Math.max(0, HammerGame.allowed(Outline.par(one), work().sequence(), help()) - work().strikes()) : 0;
    }
    public int coldStrikes() { return work() instanceof Billet billet ? billet.coldStrikes() : 0; }
    public boolean started() { return work() instanceof Billet billet && billet.strikes() > 0; }
    public long struckAt() { return struckAt; }
    public int struckCell() { return struckCell; }
    /** Item id of the chosen weapon, "" while there is none. */
    public String weapon() { return work() instanceof Billet billet ? billet.type() : ""; }

    /** The cell this look falls on, or -1. */
    public int aimed(Vec3 eye, Vec3 look) { return meets(eye, look) instanceof Vec3 at ? cellAt(at.x, at.z) : -1; }

    /** Where this look meets the metal, in the block turned to the north, or null. */
    public @Nullable Vec3 meets(Vec3 eye, Vec3 look) {
        Vec3 from = toLocal(eye), way = turn(look);
        if (way.y > -1e-4 || from.y <= TOP) return null;
        double far = (TOP - from.y) / way.y, x = from.x + way.x * far, z = from.z + way.z * far;
        return x < LEFT || x >= RIGHT || z < BACK || z >= FRONT || far * way.length() > ForgeTuning.NEAR ? null : new Vec3(x, TOP, z);
    }

    /** The cell at that spot, or -1 (also for what is no number). */
    private int cellAt(double x, double z) {
        int columns = columns(), rows = rows();
        if (columns == 0 || !(x >= LEFT && x < RIGHT && z >= BACK && z < FRONT)) return -1;
        return Math.min(rows - 1, (int) ((z - BACK) / (FRONT - BACK) * rows)) * columns + Math.min(columns - 1, (int) ((x - LEFT) / (RIGHT - LEFT) * columns));
    }

    /** A left click now is not meant to break the block. */
    public boolean holdsOff(boolean sneaking) {
        return !piece.isEmpty() && (!sneaking || started() && hasOutline()) || time() - finishedAt < ForgeTuning.NO_BREAK;
    }

    // ---- hands

    @Override public boolean takes(ItemStack stack) { return Billet.of(stack) != null; }

    @Override
    protected void clicked(ServerPlayer player, ItemStack held) {
        if (handsRest()) return;
        if (Billet.of(held) instanceof Billet billet) {
            if (!piece.isEmpty()) hint(player, "anvil_full");
            else if (billet.stage() != Billet.Stage.SMELTED) hint(player, billet.stage() == Billet.Stage.HAMMERED ? "has_shape" : "quenched_no_heat");
            else lays(player, held);
            return;
        }
        Billet billet = work();
        if (billet == null) hint(player, "needs_billet");
        else if (player.isShiftKeyDown() || billet.stage() != Billet.Stage.SMELTED) givePiece(player);
        else if (billet.strikes() > 0) hint(player, "take_off");
        else nextWeapon(player, billet);
    }

    private void lays(ServerPlayer player, ItemStack held) {
        piece = take(held, 1);
        helpedBy(player);                                                              // the strikes go by it
        Billet billet = work().coolingBy(ForgeHooks.halfLife(player, sequence(), ForgeTuning.HALF_LIFE_ANVIL), time());
        setBillet(billet);
        sound(SoundEvents.ANVIL_LAND, .6f, 1.2f);
        if (billet.strikes() > 0) hintHelped(player, "strike", strikesLeft());
        else {
            if (!choices(player, billet).contains(billet.type())) nextWeapon(player, billet);
            if (!weapon().isEmpty()) hintHelped(player, "weapon_laid", weaponName(), strikesLeft());
        }
    }

    /** What they know how to forge and somebody has drawn. */
    private List<String> choices(ServerPlayer player, Billet billet) {
        List<String> all = new ArrayList<>(ForgeHooks.known(player));
        all.removeIf(weapon -> Outline.of(player.level(), weapon, billet.sequence()) == null);
        return all;
    }

    private void nextWeapon(ServerPlayer player, Billet billet) {
        List<String> all = choices(player, billet);
        if (all.isEmpty()) {
            if (!billet.type().isEmpty()) setBillet(billet.become(""));
            hint(player, "no_blueprint");
            return;
        }
        setBillet(billet.become(all.get((all.indexOf(billet.type()) + 1) % all.size())));
        sound(SoundEvents.BOOK_PAGE_TURN, .8f, 1);
        tellsWeapon(player);
    }

    private void tellsWeapon(ServerPlayer player) { hint(player, "weapon", weaponName(), strikesLeft()); }
    private Component weaponName() { return Component.translatable("item.circle_of_inevitability." + weapon()); }

    // ---- striking

    /**
     * The client's word for one press of the button (SAnvilStrikePacket): where it meets the metal. Believed when the smith looks that way, or nearly
     * (their last turn may still be on its way); otherwise it is where the server sees them look.
     */
    public void pressed(ServerPlayer player, float x, float z) {
        if (!isNear(player) || !holdsOff(player.isShiftKeyDown())) return;
        int cell = cellAt(x, z);
        Vec3 way = toWorld(new Vec3(x, TOP, z)).subtract(player.getEyePosition());
        if (cell >= 0 && way.y < 0 && way.normalize().dot(player.getLookAngle()) >= ForgeTuning.AIM_NEAR) leftClicked(player, cell);
        else leftClicked(player);
    }

    /** A strike where this player looks. */
    public void leftClicked(ServerPlayer player) { leftClicked(player, aimed(player.getEyePosition(), player.getLookAngle())); }

    /** STRIKE_REST apart at least, however fast they click. Server only. */
    private void leftClicked(ServerPlayer player, int cell) {
        if (!(level instanceof ServerLevel sl) || isRemoved() || !mayWork(player)) return;
        Billet billet = work();
        if (billet == null || time() - struckAt < ForgeTuning.STRIKE_REST || time() - finishedAt < ForgeTuning.NO_BREAK) return;
        helpedBy(player);
        if (billet.stage() != Billet.Stage.SMELTED) {
            hint(player, "take_off_done");
            return;
        }
        // another smith may know other weapons, or the one it was meant for is gone
        if (billet.strikes() == 0 && !choices(player, billet).contains(billet.type())) nextWeapon(player, billet);
        else if (!hasOutline()) hint(player, "no_blueprint");
        else if (!ForgeHooks.known(player).contains(billet.type())) hint(player, "unknown_weapon");          // somebody else began it
        else if (player.isShiftKeyDown()) finish(player, billet);
        else strike(sl, player, billet, cell);
        claim(player);
    }

    private void strike(ServerLevel sl, ServerPlayer player, Billet billet, int cell) {
        if (cell < 0) {
            hint(player, "aim");
            return;
        }
        struckAt = time();
        struckCell = cell;
        Glow glow = billet.glow(time());
        if (glow == Glow.DARK) {
            strikeCold(sl, player, billet.struckCold());
            return;
        }
        int[] cells = new int[wanted.length];
        for (int i = 0; i < cells.length; i++) cells[i] = cell(i);
        HammerGame.strike(cells, wanted, columns(), cell, HammerGame.moves(glow), HammerGame.runs(glow));
        List<Integer> now = new ArrayList<>(cells.length);
        for (int one : cells) now.add(one);
        Billet next = billet.struck(List.copyOf(now));
        setBillet(next);
        sound(SoundEvents.ANVIL_LAND, .7f, 1.3f + sl.getRandom().nextFloat() * .3f);
        Vec3 at = toWorld(new Vec3(LEFT + (RIGHT - LEFT) * (cell % columns() + .5) / columns(), TOP + .08, BACK + (FRONT - BACK) * (cell / columns() + .5) / rows()));
        sl.sendParticles(glow == Glow.RED ? ParticleTypes.CRIT : ParticleTypes.LAVA, at.x, at.y, at.z, glow == Glow.RED ? 4 : 2, .04, .02, .04, .1);
        if (HammerGame.error(cells, wanted) == 0 || strikesLeft() <= 0) finish(player, next);
        else hint(player, glow == Glow.RED ? "strike_red" : "strike", strikesLeft());
    }

    private void strikeCold(ServerLevel sl, ServerPlayer player, Billet next) {
        int most = ForgeTuning.COLD_STRIKES + SmithHelp.extraMistakes(help());
        boolean kept = ForgeHooks.protects(player, next.sequence());
        if (next.coldStrikes() >= most && !kept) {
            finishedAt = time();                                                       // the button may still be down: it must not break the anvil
            goesWrong(sl, player, "ruined.cold");
            return;
        }
        setBillet(next);
        sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1, .5f);
        if (kept) hint(player, "strike_cold_kept", Math.round(ForgeTuning.COLD_COSTS * 100));
        else hint(player, "strike_cold", most - next.coldStrikes());
    }

    /** It matches, no strikes are left, or the smith says it is good enough. */
    private void finish(ServerPlayer player, Billet billet) {
        int[] cells = new int[wanted.length];
        for (int i = 0; i < cells.length; i++) cells[i] = cell(i);
        float score = ForgeTuning.clamp(HammerGame.score(cells, wanted, columns()) - HammerGame.coldCosts(billet.coldStrikes()));
        finishedAt = time();
        setBillet(billet.hammered(score));
        sound(SoundEvents.SMITHING_TABLE_USE, 1, 1);
        hint(player, "hammer_done", Math.round(score * 100));
    }

    // ---- the rest

    @Override protected void tick(ServerLevel sl, @Nullable ServerPlayer near) {}
    @Override protected void giveUp(ServerLevel sl) {}
    /** Nothing to do: a cold strike too many costs score, and the billet is whole. */
    @Override protected void fails(ServerLevel sl) {}
    @Override protected boolean isPlaying() { return false; }
    /** Nothing runs here by itself: every strike is in the billet at once, and it goes wherever the billet goes. */
    @Override protected boolean atWork() { return false; }
    @Override protected boolean isEmpty() { return piece.isEmpty(); }
    @Override protected List<ItemStack> takeOthers() { return List.of(); }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("StruckAt", struckAt);
        out.putLong("FinishedAt", finishedAt);
        out.putInt("StruckCell", struckCell);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        struckAt = in.getLongOr("StruckAt", -1000);
        finishedAt = in.getLongOr("FinishedAt", -1000);
        struckCell = in.getIntOr("StruckCell", -1);
    }
}
