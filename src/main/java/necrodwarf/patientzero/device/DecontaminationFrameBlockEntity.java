package necrodwarf.patientzero.device;

import necrodwarf.patientzero.data.StackData;
import necrodwarf.patientzero.disease.DiseaseManager;
import necrodwarf.patientzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DecontaminationFrameBlockEntity extends BlockEntity {
    private static final long PROCESS_COOLDOWN = 100L;
    private final Map<UUID, Long> processedAt = new HashMap<>();

    public DecontaminationFrameBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DECONTAMINATION_FRAME.get(), pos, state);
    }

    public static void tick(
            Level level,
            BlockPos pos,
            BlockState state,
            DecontaminationFrameBlockEntity frame
    ) {
        if (!(level instanceof ServerLevel serverLevel) || level.getGameTime() % 10L != Math.floorMod(pos.asLong(), 10L)) {
            return;
        }

        long now = level.getGameTime();
        frame.processedAt.entrySet().removeIf(entry -> now - entry.getValue() > PROCESS_COOLDOWN * 3L);
        AABB field = new AABB(pos).inflate(0.12, 0.0, 0.12).expandTowards(0.0, 1.45, 0.0);

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, field, LivingEntity::isAlive)) {
            long lastProcessed = frame.processedAt.getOrDefault(entity.getUUID(), Long.MIN_VALUE / 2L);
            if (now - lastProcessed < PROCESS_COOLDOWN) continue;
            frame.processedAt.put(entity.getUUID(), now);
            frame.processEntity(serverLevel, entity);
        }

        for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, field)) {
            ItemStack stack = itemEntity.getItem();
            StackData.readContamination(stack)
                    .filter(DiseaseManager::isDecontaminationVulnerable)
                    .ifPresent(strain -> {
                        StackData.clearContamination(stack);
                        itemEntity.setItem(stack);
                        frame.emitSuccess(serverLevel, itemEntity.getX(), itemEntity.getY(), itemEntity.getZ());
                    });
        }
    }

    private void processEntity(ServerLevel level, LivingEntity entity) {
        DiseaseManager.DecontaminationResult result = DiseaseManager.decontaminate(entity);
        if (result.changedAnything()) {
            emitSuccess(level, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ());
        } else if (result.resistant() > 0) {
            level.sendParticles(ParticleTypes.SMOKE, entity.getX(), entity.getY() + 0.8, entity.getZ(),
                    5, 0.25, 0.45, 0.25, 0.01);
        } else {
            level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 0.8, entity.getZ(),
                    3, 0.2, 0.35, 0.2, 0.01);
        }

        if (entity instanceof Player player) {
            String key = result.destroyed() > 0
                    ? "message.patientzero.decontamination.destroyed"
                    : result.suppressed() > 0
                    ? "message.patientzero.decontamination.suppressed"
                    : result.resistant() > 0
                    ? "message.patientzero.decontamination.resistant"
                    : "message.patientzero.decontamination.clear";
            player.displayClientMessage(Component.translatable(
                    key, result.destroyed(), result.suppressed(), result.resistant()
            ), true);
        }
    }

    private void emitSuccess(ServerLevel level, double x, double y, double z) {
        level.sendParticles(ParticleTypes.WAX_ON, x, y, z, 12, 0.35, 0.55, 0.35, 0.03);
        level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.65F, 1.35F);
    }
}
