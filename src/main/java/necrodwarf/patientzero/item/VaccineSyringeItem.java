package necrodwarf.patientzero.item;

import necrodwarf.patientzero.data.StackData;
import necrodwarf.patientzero.disease.DiseaseManager;
import necrodwarf.patientzero.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class VaccineSyringeItem extends DataTooltipItem {
    public VaccineSyringeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            StackData.readStrain(stack).ifPresent(strain -> {
                DiseaseManager.vaccinate(player, strain);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level.playSound(null, player.blockPosition(), ModSounds.INJECTION.get(), SoundSource.PLAYERS, 0.8F, 1.2F);
            });
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
