package com.theonlycoder.paradisemod.block;

import com.theonlycoder.paradisemod.ParadiseMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Paradise Frame block - portal block for the Paradise dimension.
 * No collision, light level 11, teleports entities to/from Paradise.
 */
public class ParadiseFrameBlock extends Block {

    private static final int COOLDOWN_TICKS = 80;

    public ParadiseFrameBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide) return;
        if (entity.isPassenger() || entity.isVehicle()) return;

        // Check cooldown using persistent data
        var pdata = entity.getPersistentData();
        long lastTeleport = pdata.getLong("paradise_portal_cooldown");
        long gameTime = level.getGameTime();
        if (gameTime - lastTeleport < COOLDOWN_TICKS) return;
        pdata.putLong("paradise_portal_cooldown", gameTime);

        // Determine source and target
        ResourceKey<Level> targetDim = level.dimension() == ParadiseMod.PARADISE_LEVEL_KEY
                ? Level.OVERWORLD : ParadiseMod.PARADISE_LEVEL_KEY;

        ServerLevel targetLevel = ServerLifecycleHooks.getCurrentServer().getLevel(targetDim);
        if (targetLevel == null) return;

        // Find spawn position in target
        BlockPos targetPos = findSafeSpawn(targetLevel, entity);
        Vec3 targetVec = Vec3.atCenterOf(targetPos);

        // Teleport using DimensionTransition
        DimensionTransition transition = new DimensionTransition(
                targetLevel, targetVec, Vec3.ZERO, 0, 0,
                DimensionTransition.DO_NOTHING
        );
        entity.changeDimension(transition);

        level.playSound(null, pos, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 0.5f, 1.0f);
        targetLevel.playSound(null, targetPos, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 0.5f, 1.0f);
    }

    private BlockPos findSafeSpawn(ServerLevel targetLevel, Entity entity) {
        BlockPos entityPos = BlockPos.containing(entity.position());

        // Search for existing portal near equivalent coordinates
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                for (int dy = -8; dy <= 64; dy++) {
                    BlockPos check = new BlockPos(
                            entityPos.getX() + dx, entityPos.getY() + dy, entityPos.getZ() + dz);
                    if (targetLevel.getBlockState(check).is(ParadiseMod.PARADISE_FRAME.get())) {
                        return check;
                    }
                }
            }
        }

        // For Paradise: spawn above parastone layer (y=13)
        if (targetLevel.dimension() == ParadiseMod.PARADISE_LEVEL_KEY) {
            int spawnY = 13;
            BlockPos center = new BlockPos(entityPos.getX(), spawnY, entityPos.getZ());
            // Ensure solid ground
            if (targetLevel.getBlockState(center.below()).isAir()) {
                targetLevel.setBlockAndUpdate(center.below(), ParadiseMod.PARA_STONE.get().defaultBlockState());
            }
            return center;
        }

        // For Overworld: find surface
        int y = targetLevel.getHeightmapPos(
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                new BlockPos(entityPos.getX(), 0, entityPos.getZ())
        ).getY();
        return new BlockPos(entityPos.getX(), y + 1, entityPos.getZ());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + random.nextDouble();
            double z = pos.getZ() + random.nextDouble();
            level.addParticle(net.minecraft.core.particles.ParticleTypes.CLOUD, x, y, z, 0, 0, 0);
        }
    }
}