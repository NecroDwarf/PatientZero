package necrodwarf.patientzero.mixin;

import necrodwarf.patientzero.data.StackData;
import necrodwarf.patientzero.virus.VirusStrain;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ThreadLocalRandom;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {
    private static final ThreadLocal<VirusStrain> PATIENTZERO_INPUT_STRAIN = new ThreadLocal<>();

    @Inject(method = "burn", at = @At("HEAD"))
    private static void patientzero$captureContamination(
            RegistryAccess registries,
            RecipeHolder<?> recipe,
            NonNullList<ItemStack> inventory,
            int maxStackSize,
            AbstractFurnaceBlockEntity furnace,
            CallbackInfoReturnable<Boolean> callback
    ) {
        PATIENTZERO_INPUT_STRAIN.set(StackData.readContamination(inventory.get(0)).orElse(null));
    }

    @Inject(method = "burn", at = @At("RETURN"))
    private static void patientzero$preserveHeatResistantContamination(
            RegistryAccess registries,
            RecipeHolder<?> recipe,
            NonNullList<ItemStack> inventory,
            int maxStackSize,
            AbstractFurnaceBlockEntity furnace,
            CallbackInfoReturnable<Boolean> callback
    ) {
        VirusStrain strain = PATIENTZERO_INPUT_STRAIN.get();
        PATIENTZERO_INPUT_STRAIN.remove();
        if (strain == null || !callback.getReturnValue() || inventory.size() < 3) return;

        double survivalChance = Math.max(0.0, Math.min(0.9, (strain.heatResistance() - 35) / 70.0));
        if (ThreadLocalRandom.current().nextDouble() < survivalChance) {
            StackData.writeContamination(inventory.get(2), strain);
        }
    }
}
