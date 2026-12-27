package cz.dejvax.roadsigns;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class RoadSignBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty ANGLE = IntegerProperty.create("angle", 0, 3);
    public static final EnumProperty<MountStyle> MOUNT = EnumProperty.create("mount", MountStyle.class);
    private static final java.util.Map<String, VoxelShape[][]> SHAPE_CACHE = new java.util.HashMap<>();
    private final VoxelShape[][] shapes;
    public RoadSignBlock(Properties properties, double width, double height) {
        super(properties);
        // Retaining facing and zero-valued defaults preserves every 0.1.0 block state.
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(ANGLE, 0).setValue(MOUNT, MountStyle.NONE));
        shapes = SHAPE_CACHE.computeIfAbsent(width + "x" + height, key -> buildShapes(width, height));
    }

    private static VoxelShape[][] buildShapes(double width, double height) {
        var shapes = new VoxelShape[16][MountStyle.values().length];
        for (int step = 0; step < 16; step++) {
            double radians = Math.toRadians(step * 22.5);
            VoxelShape shape = Shapes.empty();
            for (int slice = 0; slice < 24; slice++) {
                double x = -width / 2 + width * (slice + 0.5) / 24;
                double half = width / 48;
                double minX = 16, minZ = 16, maxX = 0, maxZ = 0;
                for (double dx : new double[]{x-half, x+half}) {
                    for (double z : new double[]{-3.0, -2.5}) {
                        double rx = 8 + dx * Math.cos(radians) - z * Math.sin(radians);
                        double rz = 8 + dx * Math.sin(radians) + z * Math.cos(radians);
                        minX = Math.min(minX, rx); maxX = Math.max(maxX, rx);
                        minZ = Math.min(minZ, rz); maxZ = Math.max(maxZ, rz);
                    }
                }
                shape = Shapes.or(shape, Block.box(minX, 8-height/2, minZ, maxX, 8+height/2, maxZ));
            }
            for (MountStyle mount : MountStyle.values()) {
                VoxelShape post = mount == MountStyle.NONE ? Block.box(7, 0, 7, 9, 8, 9) : SignPostBlock.shape(mount);
                shapes[step][mount.ordinal()] = Shapes.or(shape, post).optimize();
            }
        }
        return shapes;
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ANGLE, MOUNT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = withStep(defaultBlockState(), Math.round(context.getRotation() / 22.5f));
        var existing = context.getLevel().getBlockState(context.getClickedPos());
        if (existing.getBlock() instanceof SignPostBlock post) {
            return state.setValue(MOUNT, post.style);
        }
        var below = context.getLevel().getBlockState(context.getClickedPos().below());
        if (below.getBlock() instanceof SignPostBlock post) return state.setValue(MOUNT, post.style);
        if (below.getBlock() instanceof RoadSignBlock) return state.setValue(MOUNT, below.getValue(MOUNT));
        return state;
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        int step = step(state);
        return withStep(state, switch (mirror) {
            case LEFT_RIGHT -> 8 - step;
            case FRONT_BACK -> -step;
            default -> step;
        });
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[step(state)][state.getValue(MOUNT).ordinal()];
    }

    public static int step(BlockState state) {
        int base = switch (state.getValue(FACING)) {
            case EAST -> 4; case SOUTH -> 8; case WEST -> 12; default -> 0;
        };
        return base + state.getValue(ANGLE);
    }
    public static BlockState withStep(BlockState state, int step) {
        step = Math.floorMod(step, 16);
        Direction facing = switch (step / 4) {
            case 1 -> Direction.EAST; case 2 -> Direction.SOUTH; case 3 -> Direction.WEST; default -> Direction.NORTH;
        };
        return state.setValue(FACING, facing).setValue(ANGLE, step % 4);
    }
}
