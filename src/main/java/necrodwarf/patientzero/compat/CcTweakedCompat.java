package necrodwarf.patientzero.compat;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.GenericPeripheral;
import necrodwarf.patientzero.PatientZeroMod;
import necrodwarf.patientzero.lab.LabMachineBlockEntity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CcTweakedCompat {
    private CcTweakedCompat() {
    }

    public static void register() {
        ComputerCraftAPI.registerGenericSource(new LabPeripheral());
        PatientZeroMod.LOGGER.info("CC:Tweaked laboratory peripherals enabled");
    }

    public static final class LabPeripheral implements GenericPeripheral {
        @Override
        public String id() {
            return PatientZeroMod.MOD_ID + ":laboratory";
        }

        @LuaFunction
        public final String getMachineType(LabMachineBlockEntity machine) {
            return machine.kind().id();
        }

        @LuaFunction
        public final List<String> listResearch(LabMachineBlockEntity machine) {
            return machine.researchList();
        }

        @LuaFunction
        public final List<String> listAvailableGenes(LabMachineBlockEntity machine) {
            return machine.availableModules().stream().map(module -> module.id()).toList();
        }

        @LuaFunction
        public final Map<String, Object> getDesign(LabMachineBlockEntity machine) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("targets", machine.selectedTargets().stream().toList());
            result.put("genes", machine.selectedModules().stream().map(module -> module.id()).toList());
            result.put("capacity_used", machine.capacityUsed());
            result.put("organic_cost", machine.organicCost());
            return result;
        }

        @LuaFunction(mainThread = true)
        public final boolean selectTarget(LabMachineBlockEntity machine, String species, boolean selected) {
            return machine.setTargetSelected(species, selected);
        }

        @LuaFunction(mainThread = true)
        public final boolean selectGene(LabMachineBlockEntity machine, String gene, boolean selected) {
            return machine.setModuleSelected(gene, selected);
        }

        @LuaFunction(mainThread = true)
        public final boolean start(LabMachineBlockEntity machine) {
            return machine.requestStart();
        }
    }
}
