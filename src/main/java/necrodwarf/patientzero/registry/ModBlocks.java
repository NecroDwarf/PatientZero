package necrodwarf.patientzero.registry;

import necrodwarf.patientzero.PatientZeroMod;
import necrodwarf.patientzero.lab.LabMachineBlock;
import necrodwarf.patientzero.lab.MachineKind;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(PatientZeroMod.MOD_ID);

    public static final DeferredBlock<LabMachineBlock> BLOOD_EXTRACTOR = machine("blood_extractor", MachineKind.EXTRACTOR);
    public static final DeferredBlock<LabMachineBlock> GENOME_SEQUENCER = machine("genome_sequencer", MachineKind.SEQUENCER);
    public static final DeferredBlock<LabMachineBlock> VIRUS_CONSTRUCTOR = machine("virus_constructor", MachineKind.CONSTRUCTOR);
    public static final DeferredBlock<LabMachineBlock> PETRI_INCUBATOR = machine("petri_incubator", MachineKind.INCUBATOR);
    public static final DeferredBlock<LabMachineBlock> MEDICAL_ANALYZER = machine("medical_analyzer", MachineKind.ANALYZER);

    private ModBlocks() {
    }

    public static void register(IEventBus bus) {
        REGISTER.register(bus);
    }

    private static DeferredBlock<LabMachineBlock> machine(String name, MachineKind kind) {
        return REGISTER.register(name, () -> new LabMachineBlock(
                kind,
                BlockBehaviour.Properties.of()
                        .strength(3.5F, 8.0F)
                        .sound(SoundType.METAL)
                        .requiresCorrectToolForDrops()
        ));
    }
}
