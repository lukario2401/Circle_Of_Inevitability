package net.lukario.circleofinevitability.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * A maze under the ground, different every time: data/.../worldgen/structure/NAME.json with "type": "circle_of_inevitability:maze".
 *
 *   "entrance"       the building on the surface; its lowest layer is its floor. The stair is in its middle
 *   "shaft"          one piece of stair, stacked "shafts" times under it
 *   "hub"            the cell where the stair ends, open on all sides
 *   "stairs"         a cell two high: open to the north above, on all sides below. It joins a floor to the next
 *   "last"           what waits behind the furthest cell of the last floor: its door is in the middle of its north side,
 *                    "last_door" layers above its own floor
 *   "floors"         from the top down: "size" cells across (odd), and the files for each shape of cell. Drawn open to:
 *                    dead_end north | straight north, south | corner north, east | tee north, east, west | cross all
 *                    To add a room, add its name to a list.
 *
 * All cells are the same size, square, and as high as a turn of the stair.
 */
public final class MazeStructure extends Structure {

    /** How many of the dead ends that a perfect maze has are opened to a neighbour, so that there are ways round. */
    private static final double LOOPS = 0.22;

    public record Floor(int size, List<Identifier> deadEnds, List<Identifier> straights, List<Identifier> corners, List<Identifier> tees, List<Identifier> crosses) {
        private static final Codec<List<Identifier>> FILES = ExtraCodecs.nonEmptyList(Identifier.CODEC.listOf());
        static final Codec<Floor> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(3, 9).fieldOf("size").forGetter(Floor::size),
                FILES.fieldOf("dead_end").forGetter(Floor::deadEnds),
                FILES.fieldOf("straight").forGetter(Floor::straights),
                FILES.fieldOf("corner").forGetter(Floor::corners),
                FILES.fieldOf("tee").forGetter(Floor::tees),
                FILES.fieldOf("cross").forGetter(Floor::crosses)
        ).apply(i, Floor::new));
    }

    public static final MapCodec<MazeStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Identifier.CODEC.fieldOf("entrance").forGetter(s -> s.entrance),
            Identifier.CODEC.fieldOf("shaft").forGetter(s -> s.shaft),
            Codec.intRange(0, 8).fieldOf("shafts").forGetter(s -> s.shafts),
            Identifier.CODEC.fieldOf("hub").forGetter(s -> s.hub),
            Identifier.CODEC.fieldOf("stairs").forGetter(s -> s.stairs),
            Identifier.CODEC.fieldOf("last").forGetter(s -> s.last),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("last_door", 0).forGetter(s -> s.lastDoor),
            ExtraCodecs.nonEmptyList(Floor.CODEC.listOf()).fieldOf("floors").forGetter(s -> s.floors)
    ).apply(i, MazeStructure::new));

    private final Identifier entrance, shaft, hub, stairs, last;
    private final int shafts, lastDoor;
    private final List<Floor> floors;

    public MazeStructure(StructureSettings settings, Identifier entrance, Identifier shaft, int shafts, Identifier hub, Identifier stairs, Identifier last, int lastDoor, List<Floor> floors) {
        super(settings);
        this.entrance = entrance;
        this.shaft = shaft;
        this.shafts = shafts;
        this.hub = hub;
        this.stairs = stairs;
        this.last = last;
        this.lastDoor = lastDoor;
        this.floors = floors;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        StructureTemplateManager files = context.structureTemplateManager();
        Vec3i house = files.getOrCreate(entrance).getSize(), cell = files.getOrCreate(hub).getSize();
        BlockPos middle = context.chunkPos().getMiddleBlockPosition(0);
        int[] land = SiteStructure.heights(context, middle.getX() - house.getX() / 2, middle.getZ() - house.getZ() / 2, house.getX(), house.getZ());
        if (!SiteStructure.byCommand(context) && (land[8] - land[0] > 7 || land[0] < context.chunkGenerator().getSeaLevel() - 1)) return Optional.empty();
        int ground = Math.max(land[4], context.chunkGenerator().getSeaLevel() - 1), top = ground - (shafts + 1) * cell.getY();
        if (top - (floors.size() - 1) * cell.getY() - lastDoor < context.heightAccessor().getMinY() + 5) return Optional.empty();
        return Optional.of(new GenerationStub(new BlockPos(middle.getX(), ground, middle.getZ()), pieces -> {
            RandomSource random = context.random();
            // the building and the stair. Its files may be longer to one side: what counts is where the well is, half its width in from the west and north
            BlockPos door = new BlockPos(middle.getX() - house.getX() / 2, ground, middle.getZ() - house.getX() / 2);
            pieces.addPiece(new TemplatePiece(files, entrance, door, Rotation.NONE));
            pieces.addPiece(new GroundPiece(BoundingBox.fromCorners(door, door.offset(house.getX() - 1, house.getY() - 1, house.getZ() - 1)), true));
            int well = files.getOrCreate(shaft).getSize().getX();
            for (int i = 1; i <= shafts; i++)
                pieces.addPiece(new TemplatePiece(files, shaft, new BlockPos(middle.getX() - well / 2, ground - i * cell.getY(), middle.getZ() - well / 2), Rotation.NONE));

            BlockPos start = new BlockPos(middle.getX() - cell.getX() / 2, top, middle.getZ() - cell.getZ() / 2);
            for (int number = 0; number < floors.size(); number++) {
                Floor floor = floors.get(number);
                Maze maze = new Maze(floor.size, random);
                boolean deepest = number == floors.size() - 1;
                Direction out = deepest ? maze.openOutward() : null;
                BlockPos corner = start.offset(-(floor.size / 2) * cell.getX(), 0, -(floor.size / 2) * cell.getZ());
                BlockPos next = null;
                for (int z = 0; z < floor.size; z++) {
                    for (int x = 0; x < floor.size; x++) {
                        BlockPos at = corner.offset(x * cell.getX(), 0, z * cell.getZ());
                        if (maze.isStart(x, z)) {
                            if (number == 0) pieces.addPiece(new TemplatePiece(files, hub, at, Rotation.NONE));       // else the stairs of the floor above end here
                            continue;
                        }
                        int open = maze.open(x, z);
                        if (!deepest && maze.isFurthest(x, z)) {
                            next = at.below(cell.getY());
                            pieces.addPiece(new TemplatePiece(files, stairs, next, turn(open, 0b0001)));
                            continue;
                        }
                        Shape shape = Shape.of(open);
                        List<Identifier> choices = shape.files(floor);
                        pieces.addPiece(new TemplatePiece(files, choices.get(random.nextInt(choices.size())), at, turn(open, shape.drawn)));
                    }
                }
                if (deepest) {
                    Vec3i hall = files.getOrCreate(last).getSize();
                    BlockPos from = corner.offset(maze.furthestX() * cell.getX() + cell.getX() / 2, 0, maze.furthestZ() * cell.getZ() + cell.getZ() / 2);
                    BlockPos centre = from.relative(out, cell.getX() / 2 + 1 + hall.getX() / 2);
                    pieces.addPiece(new TemplatePiece(files, last, centre.offset(-(hall.getX() / 2), -lastDoor, -(hall.getZ() / 2)), turn(bit(out.getOpposite()), 0b0001)));
                }
                start = next;
            }
        }));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.MAZE.get();
    }

    // =========================
    // Shapes. A cell's open sides are four bits, clockwise: 1 north, 2 east, 4 south, 8 west
    // =========================

    private enum Shape {
        DEAD_END(0b0001), STRAIGHT(0b0101), CORNER(0b0011), TEE(0b1011), CROSS(0b1111);

        final int drawn;

        Shape(int drawn) {
            this.drawn = drawn;
        }

        static Shape of(int open) {
            for (Shape shape : values()) for (Rotation r : Rotation.values()) if (turned(shape.drawn, r) == open) return shape;
            throw new IllegalStateException("A cell without a way in: " + open);
        }

        List<Identifier> files(Floor floor) {
            return switch (this) {
                case DEAD_END -> floor.deadEnds;
                case STRAIGHT -> floor.straights;
                case CORNER -> floor.corners;
                case TEE -> floor.tees;
                case CROSS -> floor.crosses;
            };
        }
    }

    static int bit(Direction side) {
        return switch (side) {
            case NORTH -> 1;
            case EAST -> 2;
            case SOUTH -> 4;
            case WEST -> 8;
            default -> 0;
        };
    }

    static int turned(int sides, Rotation rotation) {
        int by = switch (rotation) {
            case NONE -> 0;
            case CLOCKWISE_90 -> 1;
            case CLOCKWISE_180 -> 2;
            case COUNTERCLOCKWISE_90 -> 3;
        };
        return (sides << by | sides >> 4 - by) & 0b1111;
    }

    private static Rotation turn(int wanted, int drawn) {
        for (Rotation r : Rotation.values()) if (turned(drawn, r) == wanted) return r;
        throw new IllegalStateException("No turn makes " + drawn + " into " + wanted);
    }

    // =========================
    // The maze itself: every cell can be reached from the middle
    // =========================

    static final class Maze {
        private final int size, middle;
        private final int[][] open, steps;
        private int furthestX, furthestZ;

        Maze(int size, RandomSource random) {
            this.size = size;
            middle = size / 2;
            open = new int[size][size];
            steps = new int[size][size];
            boolean[][] seen = new boolean[size][size];
            Deque<int[]> path = new ArrayDeque<>();
            path.push(new int[]{middle, middle});
            seen[middle][middle] = true;
            while (!path.isEmpty()) {
                int x = path.peek()[0], z = path.peek()[1];
                List<Direction> ways = new ArrayList<>();
                for (Direction d : Direction.Plane.HORIZONTAL) if (inside(x + d.getStepX(), z + d.getStepZ()) && !seen[x + d.getStepX()][z + d.getStepZ()]) ways.add(d);
                if (ways.isEmpty()) {
                    path.pop();
                    continue;
                }
                Direction d = ways.get(random.nextInt(ways.size()));
                join(x, z, d);
                seen[x + d.getStepX()][z + d.getStepZ()] = true;
                path.push(new int[]{x + d.getStepX(), z + d.getStepZ()});
            }
            for (Direction d : Direction.Plane.HORIZONTAL) join(middle, middle, d);       // the stair opens to all sides
            measure();
            int keepX = furthestX, keepZ = furthestZ;
            for (int x = 0; x < size; x++) {
                for (int z = 0; z < size; z++) {
                    if (Integer.bitCount(open[x][z]) != 1 || x == keepX && z == keepZ || random.nextDouble() >= LOOPS) continue;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int nx = x + d.getStepX(), nz = z + d.getStepZ();
                        if (inside(nx, nz) && (open[x][z] & bit(d)) == 0 && !(nx == keepX && nz == keepZ)) {
                            join(x, z, d);
                            break;
                        }
                    }
                }
            }
            measure();
            furthestX = keepX;
            furthestZ = keepZ;
        }

        private boolean inside(int x, int z) {
            return x >= 0 && z >= 0 && x < size && z < size;
        }

        private void join(int x, int z, Direction d) {
            open[x][z] |= bit(d);
            open[x + d.getStepX()][z + d.getStepZ()] |= bit(d.getOpposite());
        }

        /** Counts the steps from the middle, and finds the dead end that is furthest from it. */
        private void measure() {
            for (int[] row : steps) Arrays.fill(row, -1);
            Deque<int[]> next = new ArrayDeque<>();
            next.add(new int[]{middle, middle});
            steps[middle][middle] = 0;
            int most = -1;
            while (!next.isEmpty()) {
                int[] c = next.poll();
                if (Integer.bitCount(open[c[0]][c[1]]) == 1 && steps[c[0]][c[1]] > most) {
                    most = steps[c[0]][c[1]];
                    furthestX = c[0];
                    furthestZ = c[1];
                }
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int x = c[0] + d.getStepX(), z = c[1] + d.getStepZ();
                    if ((open[c[0]][c[1]] & bit(d)) == 0 || !inside(x, z) || steps[x][z] >= 0) continue;
                    steps[x][z] = steps[c[0]][c[1]] + 1;
                    next.add(new int[]{x, z});
                }
            }
        }

        /** Opens the furthest cell on the edge to the outside: which way. From then on it is the furthest one. */
        Direction openOutward() {
            int most = -1;
            Direction out = Direction.NORTH;
            for (int x = 0; x < size; x++) {
                for (int z = 0; z < size; z++) {
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        if (inside(x + d.getStepX(), z + d.getStepZ()) || steps[x][z] <= most) continue;
                        most = steps[x][z];
                        furthestX = x;
                        furthestZ = z;
                        out = d;
                    }
                }
            }
            open[furthestX][furthestZ] |= bit(out);
            return out;
        }

        int open(int x, int z) {
            return open[x][z];
        }

        boolean isStart(int x, int z) {
            return x == middle && z == middle;
        }

        boolean isFurthest(int x, int z) {
            return x == furthestX && z == furthestZ;
        }

        int furthestX() {
            return furthestX;
        }

        int furthestZ() {
            return furthestZ;
        }

        /** How many cells can be walked to from the middle. */
        int reachable() {
            measure();
            return (int) Arrays.stream(steps).flatMapToInt(Arrays::stream).filter(s -> s >= 0).count();
        }
    }
}
