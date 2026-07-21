package necrodwarf.patientzero.item;

import necrodwarf.patientzero.data.StackData;
import necrodwarf.patientzero.disease.DiseaseManager;
import necrodwarf.patientzero.disease.ExposureRoute;
import necrodwarf.patientzero.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class VirusDoseItem extends DataTooltipItem {
    public VirusDoseItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        return StackData.readStrain(stack).map(strain -> {
            DiseaseManager.tryInfect(target, strain, ExposureRoute.DIRECT);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            player.level().playSound(null, target.blockPosition(), ModSounds.INJECTION.get(), SoundSource.PLAYERS, 0.8F, 0.85F);
            return InteractionResult.CONSUME;
        }).orElse(InteractionResult.FAIL);
    }
}
