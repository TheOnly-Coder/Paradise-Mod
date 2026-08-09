package com.theonlycoder.paradisemod.event;

import com.theonlycoder.paradisemod.ParadiseMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Handles the detection and ignition of Paradise portals.
 * A Paradise portal is a nether-portal-shaped frame made of yellow wool,
 * ignited by placing lava inside it.
 */
public class PortalIgnitionHandler {

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof Level level)) return;
        if (level.isClientSide) return;

        BlockPos pos = event.getPos();
        BlockState placed = event.getPlacedBlock();

        // Only trigger when placing lava
        if (!placed.is(Blocks.LAVA)) return;

        // Try to detect and create a portal in both X and Z orientations
        if (tryCreatePortal(level, pos, Direction.Axis.X)) return;
        if (tryCreatePortal(level, pos, Direction.Axis.Z)) return;
    }

    /**
     * Attempts to detect a valid portal frame and create a portal.
     * The frame must be made of yellow wool in a nether-portal shape.
     *
     * Frame layout (X-axis example, viewed from front):
     *   W W W W W     (top row)
     *   W . . . W     (interior rows)
     *   W . . . W
     *   W . . . W
     *   W W W W W     (bottom row)
     *
     * Where W = Yellow Wool, . = interior (air/lava)
     * Minimum interior: 2 wide x 3 tall
     * Maximum interior: 21 wide x 21 tall
     */
    private boolean tryCreatePortal(Level level, BlockPos lavaPos, Direction.Axis axis) {
        // For X-axis portals: the frame extends along Z, opening faces X direction
        // For Z-axis portals: the frame extends along X, opening faces Z direction

        // Find the bottom-left corner of the interior by scanning from the lava position
        // Scan down to find the bottom of the frame
        int bottomY = findBottom(level, lavaPos, axis);
        if (bottomY == Integer.MIN_VALUE) return false;

        // Scan left to find the left edge of the interior
        int leftPos = findLeft(level, new BlockPos(
                axis == Direction.Axis.X ? lavaPos.getX() : lavaPos.getX(),
                bottomY,
                axis == Direction.Axis.X ? lavaPos.getZ() : lavaPos.getZ()
        ), axis);
        if (leftPos == Integer.MIN_VALUE) return false;

        // Now measure the portal dimensions from the bottom-left corner
        BlockPos bottomLeft = axis == Direction.Axis.X
                ? new BlockPos(leftPos, bottomY, lavaPos.getZ())
                : new BlockPos(lavaPos.getX(), bottomY, leftPos);

        // Measure width (interior width)
        int width = measureWidth(level, bottomLeft, axis);
        if (width < 2 || width > 21) return false;

        // Measure height (interior height)
        int height = measureHeight(level, bottomLeft, axis, width);
        if (height < 3 || height > 21) return false;

        // Validate the entire frame
        if (!validateFrame(level, bottomLeft, axis, width, height)) return false;

        // Create the portal! Fill interior with Paradise Frame blocks
        createPortal(level, bottomLeft, axis, width, height);
        return true;
    }

    /**
     * Scans downward from the given position to find the bottom of the portal frame.
     * The bottom is the first yellow wool block found below (or at) the position.
     */
    private int findBottom(Level level, BlockPos pos, Direction.Axis axis) {
        for (int y = pos.getY(); y >= pos.getY() - 21; y--) {
            BlockPos checkPos = new BlockPos(pos.getX(), y, pos.getZ());
            // The bottom frame block should be yellow wool at y-1 relative to the interior
            if (isYellowWool(level.getBlockState(checkPos.below()))) {
                return checkPos.getY();
            }
            // If we hit a non-air, non-lava block, stop
            if (!level.getBlockState(checkPos).isAir() && !level.getBlockState(checkPos).is(Blocks.LAVA)) {
                break;
            }
        }
        return Integer.MIN_VALUE;
    }

    /**
     * Scans left (negative direction along the portal's horizontal axis) to find the left frame edge.
     */
    private int findLeft(Level level, BlockPos pos, Direction.Axis axis) {
        int coord = axis == Direction.Axis.X ? pos.getX() : pos.getZ();
        for (int i = 0; i <= 21; i++) {
            int currentCoord = coord - i;
            BlockPos checkPos = axis == Direction.Axis.X
                    ? new BlockPos(currentCoord, pos.getY(), pos.getZ())
                    : new BlockPos(pos.getX(), pos.getY(), currentCoord);

            // Check if there's a yellow wool frame block to the left
            BlockPos leftFramePos = axis == Direction.Axis.X
                    ? new BlockPos(currentCoord - 1, pos.getY(), pos.getZ())
                    : new BlockPos(pos.getX(), pos.getY(), currentCoord - 1);

            if (isYellowWool(level.getBlockState(leftFramePos))) {
                return currentCoord;
            }

            // If we hit a non-air, non-lava block, stop
            if (!level.getBlockState(checkPos).isAir() && !level.getBlockState(checkPos).is(Blocks.LAVA)) {
                break;
            }
        }
        return Integer.MIN_VALUE;
    }

    /**
     * Measures the interior width of the portal from the bottom-left position.
     */
    private int measureWidth(Level level, BlockPos bottomLeft, Direction.Axis axis) {
        int coord = axis == Direction.Axis.X ? bottomLeft.getX() : bottomLeft.getZ();
        int width = 0;

        for (int i = 0; i <= 21; i++) {
            int currentCoord = coord + i;
            BlockPos checkPos = axis == Direction.Axis.X
                    ? new BlockPos(currentCoord, bottomLeft.getY(), bottomLeft.getZ())
                    : new BlockPos(bottomLeft.getX(), bottomLeft.getY(), currentCoord);

            // Check if we've hit the right frame
            BlockPos rightFramePos = axis == Direction.Axis.X
                    ? new BlockPos(currentCoord + 1, bottomLeft.getY(), bottomLeft.getZ())
                    : new BlockPos(bottomLeft.getX(), bottomLeft.getY(), currentCoord + 1);

            if (isYellowWool(level.getBlockState(rightFramePos))) {
                width = i + 1;
                break;
            }

            // If we hit a solid block that isn't air/lava, invalid
            if (!level.getBlockState(checkPos).isAir() && !level.getBlockState(checkPos).is(Blocks.LAVA)) {
                return -1;
            }
        }

        return width;
    }

    /**
     * Measures the interior height of the portal from the bottom-left position.
     */
    private int measureHeight(Level level, BlockPos bottomLeft, Direction.Axis axis, int width) {
        int height = 0;

        for (int dy = 0; dy <= 21; dy++) {
            int y = bottomLeft.getY() + dy;

            // Check if we've hit the top frame
            BlockPos topFramePos = new BlockPos(bottomLeft.getX(), y + 1, bottomLeft.getZ());
            if (isYellowWool(level.getBlockState(topFramePos))) {
                height = dy + 1;
                break;
            }

            // Check that all interior blocks at this row are air or lava
            for (int d = 0; d < width; d++) {
                BlockPos checkPos = axis == Direction.Axis.X
                        ? new BlockPos(bottomLeft.getX() + d, y, bottomLeft.getZ())
                        : new BlockPos(bottomLeft.getX(), y, bottomLeft.getZ() + d);

                if (!level.getBlockState(checkPos).isAir() && !level.getBlockState(checkPos).is(Blocks.LAVA)) {
                    return -1;
                }
            }
        }

        return height;
    }

    /**
     * Validates the entire portal frame structure.
     */
    private boolean validateFrame(Level level, BlockPos bottomLeft, Direction.Axis axis,
                                   int width, int height) {
        // Check bottom row of frame (width + 2 blocks, including corners)
        for (int d = -1; d <= width; d++) {
            BlockPos pos = axis == Direction.Axis.X
                    ? new BlockPos(bottomLeft.getX() + d, bottomLeft.getY() - 1, bottomLeft.getZ())
                    : new BlockPos(bottomLeft.getX(), bottomLeft.getY() - 1, bottomLeft.getZ() + d);
            if (!isYellowWool(level.getBlockState(pos))) return false;
        }

        // Check top row of frame
        for (int d = -1; d <= width; d++) {
            BlockPos pos = axis == Direction.Axis.X
                    ? new BlockPos(bottomLeft.getX() + d, bottomLeft.getY() + height, bottomLeft.getZ())
                    : new BlockPos(bottomLeft.getX(), bottomLeft.getY() + height, bottomLeft.getZ() + d);
            if (!isYellowWool(level.getBlockState(pos))) return false;
        }

        // Check left and right pillars
        for (int dy = 0; dy < height; dy++) {
            BlockPos leftPos = axis == Direction.Axis.X
                    ? new BlockPos(bottomLeft.getX() - 1, bottomLeft.getY() + dy, bottomLeft.getZ())
                    : new BlockPos(bottomLeft.getX(), bottomLeft.getY() + dy, bottomLeft.getZ() - 1);
            BlockPos rightPos = axis == Direction.Axis.X
                    ? new BlockPos(bottomLeft.getX() + width, bottomLeft.getY() + dy, bottomLeft.getZ())
                    : new BlockPos(bottomLeft.getX(), bottomLeft.getY() + dy, bottomLeft.getZ() + width);

            if (!isYellowWool(level.getBlockState(leftPos))) return false;
            if (!isYellowWool(level.getBlockState(rightPos))) return false;
        }

        // All frame blocks are yellow wool - valid!
        return true;
    }

    /**
     * Fills the portal interior with Paradise Frame blocks.
     */
    private void createPortal(Level level, BlockPos bottomLeft, Direction.Axis axis,
                               int width, int height) {
        for (int dy = 0; dy < height; dy++) {
            for (int d = 0; d < width; d++) {
                BlockPos pos = axis == Direction.Axis.X
                        ? new BlockPos(bottomLeft.getX() + d, bottomLeft.getY() + dy, bottomLeft.getZ())
                        : new BlockPos(bottomLeft.getX(), bottomLeft.getY() + dy, bottomLeft.getZ() + d);

                level.setBlockAndUpdate(pos, ParadiseMod.PARADISE_FRAME.get().defaultBlockState());
            }
        }

        // Play portal creation sound
        level.playSound(null, bottomLeft, SoundEvents.PORTAL_TRIGGER,
                SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    /**
     * Checks if a block state is yellow wool.
     */
    private boolean isYellowWool(BlockState state) {
        return state.is(Blocks.YELLOW_WOOL);
    }
}
