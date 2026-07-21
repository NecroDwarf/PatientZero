package necrodwarf.patientzero.registry;

import necrodwarf.patientzero.PatientZeroMod;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> REGISTER =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, PatientZeroMod.MOD_ID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> RESPIRATOR = REGISTER.register(
            "respirator", () -> material("respirator", 1, 1, 1, 1, 12)
    );
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> HAZMAT = REGISTER.register(
            "hazmat", () -> material("hazmat", 1, 3, 2, 1, 9)
    );

    private ModArmorMaterials() {
    }

    public static void register(IEventBus bus) {
        REGISTER.register(bus);
    }

    private static ArmorMaterial material(
            String texture,
            int helmet,
            int chestplate,
            int leggings,
            int boots,
            int enchantment
    ) {
        EnumMap<ArmorItem.Type, Integer> defense = Util.make(new EnumMap<>(ArmorItem.Type.class), values -> {
            values.put(ArmorItem.Type.BOOTS, boots);
            values.put(ArmorItem.Type.LEGGINGS, leggings);
            values.put(ArmorItem.Type.CHESTPLATE, chestplate);
            values.put(ArmorItem.Type.HELMET, helmet);
            values.put(ArmorItem.Type.BODY, chestplate);
        });
        ResourceLocation layer = ResourceLocation.fromNamespaceAndPath(PatientZeroMod.MOD_ID, texture);
        return new ArmorMaterial(
                defense,
                enchantment,
                SoundEvents.ARMOR_EQUIP_LEATHER,
                () -> Ingredient.of(Items.LEATHER),
                List.of(new ArmorMaterial.Layer(layer)),
                0.0F,
                0.0F
        );
    }
}
