package necrodwarf.patientzero.registry;

import necrodwarf.patientzero.PatientZeroMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTER =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PatientZeroMod.MOD_ID);

    public static final Supplier<CreativeModeTab> MAIN = REGISTER.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.patientzero.main"))
            .icon(() -> ModItems.EMPTY_SYRINGE.get().getDefaultInstance())
            .displayItems((parameters, output) -> ModItems.REGISTER.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus bus) {
        REGISTER.register(bus);
    }
}
