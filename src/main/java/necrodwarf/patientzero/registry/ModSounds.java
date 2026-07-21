package necrodwarf.patientzero.registry;

import necrodwarf.patientzero.PatientZeroMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> REGISTER =
            DeferredRegister.create(Registries.SOUND_EVENT, PatientZeroMod.MOD_ID);

    public static final Supplier<SoundEvent> COUGH = sound("cough");
    public static final Supplier<SoundEvent> SNEEZE = sound("sneeze");
    public static final Supplier<SoundEvent> MACHINE_COMPLETE = sound("machine_complete");
    public static final Supplier<SoundEvent> INJECTION = sound("injection");

    private ModSounds() {
    }

    public static void register(IEventBus bus) {
        REGISTER.register(bus);
    }

    private static Supplier<SoundEvent> sound(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(PatientZeroMod.MOD_ID, name);
        return REGISTER.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }
}
