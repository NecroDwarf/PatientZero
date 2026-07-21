package necrodwarf.patientzero.disease;

import necrodwarf.patientzero.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class ProtectionHelper {
    private ProtectionHelper() {
    }

    public static double exposureMultiplier(LivingEntity entity, ExposureRoute route) {
        if (route != ExposureRoute.AIRBORNE && route != ExposureRoute.LABORATORY) {
            return 1.0;
        }

        double protection = 0.0;
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        protection += head.is(ModItems.LAB_MASK.get())
                ? 0.48 * condition(head)
                : hazmatPiece(head, ModItems.HAZMAT_HOOD.get(), 0.28);
        protection += hazmatPiece(entity.getItemBySlot(EquipmentSlot.CHEST), ModItems.HAZMAT_JACKET.get(), 0.32);
        protection += hazmatPiece(entity.getItemBySlot(EquipmentSlot.LEGS), ModItems.HAZMAT_LEGGINGS.get(), 0.20);
        protection += hazmatPiece(entity.getItemBySlot(EquipmentSlot.FEET), ModItems.HAZMAT_BOOTS.get(), 0.12);
        return Math.max(0.08, 1.0 - protection);
    }

    private static double hazmatPiece(ItemStack stack, net.minecraft.world.item.Item expected, double value) {
        return stack.is(expected) ? value * condition(stack) : 0.0;
    }

    private static double condition(ItemStack stack) {
        if (!stack.isDamageableItem()) return 1.0;
        return Math.max(0.2, 1.0 - stack.getDamageValue() / (double) stack.getMaxDamage());
    }
}
