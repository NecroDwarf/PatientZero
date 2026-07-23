package necrodwarf.patientzero.item;

import necrodwarf.patientzero.data.BloodSample;
import necrodwarf.patientzero.data.StackData;
import necrodwarf.patientzero.disease.DiseaseManager;
import necrodwarf.patientzero.genetics.GenomeCatalog;
import necrodwarf.patientzero.registry.ModItems;
import necrodwarf.patientzero.registry.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class BloodSyringeItem extends DataTooltipItem {
    public BloodSyringeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    public static InteractionResult drawBlood(ItemStack emptySyringe, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        String species = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        ItemStack filled = new ItemStack(ModItems.BLOOD_SYRINGE.get());
        StackData.writeBloodSample(filled, new BloodSample(
                species,
                target.getUUID().toString(),
                GenomeCatalog.get(species).bloodType(),
                DiseaseManager.carrier(target).innateImmunity(),
                DiseaseManager.diagnostics(target)
        ));

        emptySyringe.shrink(1);
        if (emptySyringe.isEmpty()) {
            player.setItemInHand(hand, filled);
        } else if (!player.getInventory().add(filled)) {
            player.drop(filled, false);
        }
        player.getCooldowns().addCooldown(ModItems.EMPTY_SYRINGE.get(), 10);
        player.level().playSound(null, target.blockPosition(), ModSounds.INJECTION.get(), SoundSource.PLAYERS, 0.7F, 1.05F);
        player.displayClientMessage(Component.translatable(target == player
                ? "message.patientzero.self_blood_drawn"
                : "message.patientzero.blood_drawn"), true);
        player.swing(hand, true);
        return InteractionResult.CONSUME;
    }
}
