package necrodwarf.patientzero.registry;

import necrodwarf.patientzero.PatientZeroMod;
import necrodwarf.patientzero.lab.LabMachineMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> REGISTER =
            DeferredRegister.create(Registries.MENU, PatientZeroMod.MOD_ID);

    public static final Supplier<MenuType<LabMachineMenu>> LAB_MACHINE = REGISTER.register(
            "lab_machine", () -> IMenuTypeExtension.create(LabMachineMenu::new)
    );

    private ModMenus() {
    }

    public static void register(IEventBus bus) {
        REGISTER.register(bus);
    }
}
