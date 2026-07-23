package necrodwarf.patientzero.device;

import necrodwarf.patientzero.disease.DiseaseManager;
import necrodwarf.patientzero.registry.ModBlockEntities;
import necrodwarf.patientzero.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;

public final class StatusScannerBlockEntity extends BlockEntity {
    private UUID lastSubject;

    public StatusScannerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STATUS_SCANNER.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, StatusScannerBlockEntity scanner) {
        if (!(level instanceof ServerLevel serverLevel) || level.getGameTime() % 10L != Math.floorMod(pos.asLong(), 10L)) {
            return;
        }

        Optional<LivingEntity> subject = scanner.subject();
        UUID currentSubject = subject.map(LivingEntity::getUUID).orElse(null);
        if (currentSubject != null && !currentSubject.equals(scanner.lastSubject)) {
            serverLevel.playSound(null, pos, ModSounds.MACHINE_COMPLETE.get(), SoundSource.BLOCKS, 0.45F, 1.45F);
        }
        scanner.lastSubject = currentSubject;

        subject.ifPresent(entity -> serverLevel.sendParticles(
                ParticleTypes.ELECTRIC_SPARK,
                entity.getX(),
                entity.getY() + 0.12,
                entity.getZ(),
                4,
                Math.max(0.2, entity.getBbWidth() * 0.45),
                0.04,
                Math.max(0.2, entity.getBbWidth() * 0.45),
                0.01
        ));
    }

    public Optional<LivingEntity> subject() {
        if (level == null) return Optional.empty();
        AABB scanArea = new AABB(
                worldPosition.getX() - 0.08,
                worldPosition.getY() + 0.75,
                worldPosition.getZ() - 0.08,
                worldPosition.getX() + 1.08,
                worldPosition.getY() + 3.75,
                worldPosition.getZ() + 1.08
        );
        double centerX = worldPosition.getX() + 0.5;
        double centerZ = worldPosition.getZ() + 0.5;
        return level.getEntitiesOfClass(LivingEntity.class, scanArea, LivingEntity::isAlive).stream()
                .min(Comparator.comparingDouble(entity -> {
                    double dx = entity.getX() - centerX;
                    double dz = entity.getZ() - centerZ;
                    return dx * dx + dz * dz;
                }));
    }

    public int infectionCount() {
        return subject().map(entity -> DiseaseManager.diagnostics(entity).size()).orElse(0);
    }
}
