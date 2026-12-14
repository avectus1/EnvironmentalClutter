package com.avectus.environmentalclutter.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A log with a 12x12 tunnel through it along its axis. Bark outside, stripped wood inside.
 * Small mobs (and crawling players) can pass through it.
 */
public class HollowLogBlock extends RotatedPillarBlock {
    public static final MapCodec<HollowLogBlock> CODEC = simpleCodec(p -> new HollowLogBlock(p, true, null));

    private static final VoxelShape SHAPE_Y = Shapes.or(
            Block.box(0, 0, 0, 16, 16, 2), Block.box(0, 0, 14, 16, 16, 16),
            Block.box(0, 0, 2, 2, 16, 14), Block.box(14, 0, 2, 16, 16, 14));
    private static final VoxelShape SHAPE_Z = Shapes.or(
            Block.box(0, 0, 0, 16, 2, 16), Block.box(0, 14, 0, 16, 16, 16),
            Block.box(0, 2, 0, 2, 14, 16), Block.box(14, 2, 0, 16, 14, 16));
    private static final VoxelShape SHAPE_X = Shapes.or(
            Block.box(0, 0, 0, 16, 2, 16), Block.box(0, 14, 0, 16, 16, 16),
            Block.box(0, 2, 0, 16, 14, 2), Block.box(0, 2, 14, 16, 14, 16));

    /** Moss lining on the inner floor (visible when the log lies on its side). */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty MOSSY =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("mossy");

    /** What covers the outside of a lying log: nothing, moss, or snow (top fully covered, ragged edge on the sides). */
    public enum Cover implements net.minecraft.util.StringRepresentable {
        NONE("none"), MOSS("moss"), SNOW("snow");
        private final String name;
        Cover(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Cover> COVER =
            net.minecraft.world.level.block.state.properties.EnumProperty.create("cover", Cover.class);
    /** Another hollow log continues the tunnel at this end, so that end gets no cover edge. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty CONNECTED_POS =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("connected_pos");
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty CONNECTED_NEG =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("connected_neg");

    private final boolean flammable;
    /** The log this hollow log is made from (e.g. minecraft:cherry_log); its sounds are reused. */
    private final net.minecraft.resources.ResourceLocation baseLog;
    private net.minecraft.world.level.block.Block baseBlock;

    public HollowLogBlock(Properties properties, boolean flammable, net.minecraft.resources.ResourceLocation baseLog) {
        super(properties);
        this.flammable = flammable;
        this.baseLog = baseLog;
        registerDefaultState(defaultBlockState().setValue(MOSSY, false).setValue(COVER, Cover.NONE)
                .setValue(CONNECTED_POS, false).setValue(CONNECTED_NEG, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MOSSY, COVER, CONNECTED_POS, CONNECTED_NEG);
    }

    /** Right-click a lying log with moss carpet to cover it with moss. */
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state,
            net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (stack.is(net.minecraft.world.item.Items.MOSS_CARPET) && state.getValue(AXIS) != Direction.Axis.Y
                && state.getValue(COVER) != Cover.MOSS) {
            level.setBlock(pos, state.setValue(COVER, Cover.MOSS), 3);
            level.playSound(player, pos, net.minecraft.sounds.SoundEvents.MOSS_CARPET_PLACE,
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, player);
            return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    // ---- connections + snow --------------------------------------------------------------------
    /** World direction of the model's "+y" end once the log lies down (blockstate x:90 / x:90,y:90). */
    public static Direction posEnd(Direction.Axis axis) {
        return axis == Direction.Axis.X ? Direction.EAST : Direction.NORTH;
    }

    private static boolean continues(BlockState self, BlockState other) {
        return other.getBlock() instanceof HollowLogBlock && other.getValue(AXIS) == self.getValue(AXIS);
    }

    /** Recomputes which ends connect to another hollow log and whether a snow layer sits on top. */
    public BlockState withSurroundings(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        Direction.Axis axis = state.getValue(AXIS);
        if (axis == Direction.Axis.Y) return state;
        Direction pe = posEnd(axis);
        state = state.setValue(CONNECTED_POS, continues(state, level.getBlockState(pos.relative(pe))))
                     .setValue(CONNECTED_NEG, continues(state, level.getBlockState(pos.relative(pe.getOpposite()))));
        BlockState above = level.getBlockState(pos.above());
        boolean snowAbove = above.is(net.minecraft.world.level.block.Blocks.SNOW);
        if (snowAbove) state = state.setValue(COVER, Cover.SNOW);
        else if (above.is(net.minecraft.world.level.block.Blocks.MOSS_CARPET)) state = state.setValue(COVER, Cover.MOSS);  // player-placed carpet
        else if (state.getValue(COVER) == Cover.SNOW) state = state.setValue(COVER, Cover.NONE);
        return state;
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        BlockState st = super.getStateForPlacement(ctx);
        return st == null ? null : withSurroundings(st, ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor,
                                     net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        BlockState st = super.updateShape(state, dir, neighbor, level, pos, neighborPos);
        if (dir == Direction.UP || dir.getAxis() == state.getValue(AXIS)) st = withSurroundings(st, level, pos);
        return st;
    }

    /** Same sounds as the original log (break, place, step), looked up once everything is registered. */
    @Override
    public net.minecraft.world.level.block.SoundType getSoundType(BlockState state, net.minecraft.world.level.LevelReader level,
                                                                  BlockPos pos, @javax.annotation.Nullable net.minecraft.world.entity.Entity entity) {
        if (baseBlock == null && baseLog != null) {
            baseBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(baseLog)
                    .orElse(net.minecraft.world.level.block.Blocks.AIR);
        }
        if (baseBlock != null && baseBlock != net.minecraft.world.level.block.Blocks.AIR) {
            return baseBlock.defaultBlockState().getSoundType(level, pos, entity);
        }
        return super.getSoundType(state, level, pos, entity);
    }

    @Override
    public MapCodec<? extends RotatedPillarBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(AXIS)) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return flammable ? 5 : 0;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return flammable ? 5 : 0;
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return flammable;
    }
}
