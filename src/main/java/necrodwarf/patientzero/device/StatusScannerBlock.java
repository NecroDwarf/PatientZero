package necrodwarf.patientzero.device;

import necrodwarf.patientzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class StatusScannerBlock extends Block implements EntityBlock {
    public StatusScannerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StatusScannerBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level,
            BlockState state,
            BlockEntityType<T> type
    ) {
        if (type != ModBlockEntities.STATUS_SCANNER.get()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<StatusScannerBlockEntity>) StatusScannerBlockEntity::tick;
    }

    @Override
    public InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit
    ) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StatusScannerBlockEntity scanner) {
            scanner.subject().ifPresentOrElse(
                    subject -> player.displayClientMessage(Component.translatable(
                            "message.patientzero.scanner.subject",
                            subject.getDisplayName(),
                            scanner.infectionCount()
                    ), true),
                    () -> player.displayClientMessage(
                            Component.translatable("message.patientzero.scanner.empty"), true
                    )
            );
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
