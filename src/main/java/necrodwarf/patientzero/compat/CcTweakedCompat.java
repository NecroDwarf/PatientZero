package necrodwarf.patientzero.compat;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.GenericPeripheral;
import necrodwarf.patientzero.PatientZeroMod;
import necrodwarf.patientzero.data.InfectionSnapshot;
import necrodwarf.patientzero.device.StatusScannerBlockEntity;
import necrodwarf.patientzero.disease.Antibody;
import necrodwarf.patientzero.disease.DiseaseCarrier;
import necrodwarf.patientzero.disease.DiseaseManager;
import necrodwarf.patientzero.genetics.GeneModule;
import necrodwarf.patientzero.lab.LabMachineBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CcTweakedCompat {
    private CcTweakedCompat() {
    }

    public static void register() {
        ComputerCraftAPI.registerGenericSource(new LabPeripheral());
        ComputerCraftAPI.registerGenericSource(new StatusScannerPeripheral());
        PatientZeroMod.LOGGER.info("CC:Tweaked laboratory and status scanner peripherals enabled");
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

    public static final class StatusScannerPeripheral implements GenericPeripheral {
        @Override
        public String id() {
            return PatientZeroMod.MOD_ID + ":status_scanner";
        }

        @LuaFunction(mainThread = true)
        public final boolean hasSubject(StatusScannerBlockEntity scanner) {
            return scanner.subject().isPresent();
        }

        @LuaFunction(mainThread = true)
        public final Map<String, Object> getSubject(StatusScannerBlockEntity scanner) {
            return scanner.subject().map(CcTweakedCompat::subjectData).orElseGet(() -> {
                Map<String, Object> empty = new LinkedHashMap<>();
                empty.put("present", false);
                return empty;
            });
        }

        @LuaFunction(mainThread = true)
        public final List<Map<String, Object>> getInfections(StatusScannerBlockEntity scanner) {
            return scanner.subject()
                    .map(entity -> DiseaseManager.diagnostics(entity).stream()
                            .map(CcTweakedCompat::infectionData)
                            .toList())
                    .orElseGet(List::of);
        }

        @LuaFunction(mainThread = true)
        public final List<Map<String, Object>> getAntibodies(StatusScannerBlockEntity scanner) {
            return scanner.subject()
                    .map(CcTweakedCompat::antibodyData)
                    .orElseGet(List::of);
        }
    }

    private static Map<String, Object> subjectData(LivingEntity entity) {
        DiseaseCarrier carrier = DiseaseManager.carrier(entity);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("present", true);
        result.put("uuid", entity.getUUID().toString());
        result.put("name", entity.getDisplayName().getString());
        result.put("entity_type", BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
        result.put("alive", entity.isAlive());
        result.put("health", entity.getHealth());
        result.put("max_health", entity.getMaxHealth());
        result.put("absorption", entity.getAbsorptionAmount());
        result.put("armor", entity.getArmorValue());
        result.put("air_supply", entity.getAirSupply());
        result.put("max_air_supply", entity.getMaxAirSupply());
        result.put("fire_ticks", entity.getRemainingFireTicks());
        result.put("frozen_ticks", entity.getTicksFrozen());
        result.put("age_ticks", entity.tickCount);
        result.put("innate_immunity", carrier.innateImmunity());
        result.put("position", positionData(entity));
        result.put("motion", Map.of(
                "x", entity.getDeltaMovement().x,
                "y", entity.getDeltaMovement().y,
                "z", entity.getDeltaMovement().z
        ));
        result.put("dimension", entity.level().dimension().location().toString());
        result.put("on_ground", entity.onGround());
        result.put("effects", entity.getActiveEffects().stream().map(CcTweakedCompat::effectData).toList());
        result.put("equipment", equipmentData(entity));
        result.put("infections", DiseaseManager.diagnostics(entity).stream()
                .map(CcTweakedCompat::infectionData)
                .toList());
        result.put("antibodies", antibodyData(entity));
        if (entity instanceof AgeableMob ageable) {
            result.put("baby", ageable.isBaby());
        }
        if (entity instanceof Player player) {
            result.put("food_level", player.getFoodData().getFoodLevel());
            result.put("saturation", player.getFoodData().getSaturationLevel());
        }
        return result;
    }

    private static Map<String, Object> positionData(LivingEntity entity) {
        Map<String, Object> position = new LinkedHashMap<>();
        position.put("x", entity.getX());
        position.put("y", entity.getY());
        position.put("z", entity.getZ());
        position.put("block_x", entity.blockPosition().getX());
        position.put("block_y", entity.blockPosition().getY());
        position.put("block_z", entity.blockPosition().getZ());
        return position;
    }

    private static Map<String, Object> equipmentData(LivingEntity entity) {
        Map<String, Object> equipment = new LinkedHashMap<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                equipment.put(slot.getName(), Map.of(
                        "item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
                        "count", stack.getCount(),
                        "damage", stack.getDamageValue(),
                        "max_damage", stack.getMaxDamage()
                ));
            }
        }
        return equipment;
    }

    private static Map<String, Object> effectData(MobEffectInstance effect) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", effect.getEffect().unwrapKey()
                .map(key -> key.location().toString())
                .orElse("unknown"));
        result.put("amplifier", effect.getAmplifier());
        result.put("duration_ticks", effect.getDuration());
        result.put("ambient", effect.isAmbient());
        result.put("visible", effect.isVisible());
        return result;
    }

    private static Map<String, Object> infectionData(InfectionSnapshot snapshot) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", snapshot.strain().id());
        result.put("name", snapshot.strain().name());
        result.put("stage", switch (snapshot.stage()) {
            case 0 -> "incubation";
            case 1 -> "early";
            case 2 -> "developed";
            default -> "severe";
        });
        result.put("stage_index", snapshot.stage());
        result.put("progress_percent", snapshot.progressPercent());
        result.put("elapsed_ticks", snapshot.elapsedTicks());
        result.put("phase_ticks", snapshot.phaseTicks());
        result.put("contagious", snapshot.contagious());
        result.put("ticks_until_contagious", Math.max(0L, snapshot.phaseTicks() / 2L - snapshot.elapsedTicks()));
        result.put("ticks_until_symptoms", snapshot.ticksUntilSymptoms());
        result.put("estimated_ticks_until_recovery_roll",
                Math.max(0L, snapshot.phaseTicks() * 4L - snapshot.elapsedTicks()));
        result.put("treatment", snapshot.treatment());
        result.put("lethality", snapshot.strain().lethality());
        result.put("transmissibility", snapshot.strain().transmissibility());
        result.put("stability", snapshot.strain().stability());
        result.put("heat_resistance", snapshot.strain().heatResistance());
        result.put("immune_evasion", snapshot.strain().immuneEvasion());
        result.put("base_incubation_ticks", snapshot.strain().incubationTicks());
        result.put("decontamination_vulnerable", DiseaseManager.isDecontaminationVulnerable(snapshot.strain()));
        result.put("targets", snapshot.strain().targetSpecies());
        result.put("target_markers", snapshot.strain().targetMarkers());
        result.put("genes", snapshot.strain().modules().stream().map(GeneModule::id).toList());
        result.put("symptoms", symptoms(snapshot));
        return result;
    }

    private static List<String> symptoms(InfectionSnapshot snapshot) {
        List<String> symptoms = new ArrayList<>();
        symptoms.add("weakness");
        if (snapshot.stage() >= 2) symptoms.add("slowness");
        if (snapshot.strain().has(GeneModule.NEUROTROPISM)) symptoms.add("nausea");
        if (snapshot.strain().has(GeneModule.ENTERIC_TROPISM)) symptoms.add("hunger");
        if (snapshot.strain().has(GeneModule.RESPIRATORY_TROPISM)
                || snapshot.strain().has(GeneModule.AIRBORNE_CAPSID)) {
            symptoms.add("coughing");
            symptoms.add("sneezing");
        }
        if (snapshot.strain().lethality() > 42) symptoms.add("health_damage");
        return symptoms;
    }

    private static List<Map<String, Object>> antibodyData(LivingEntity entity) {
        long now = entity.level().getGameTime();
        return DiseaseManager.carrier(entity).antibodies().entrySet().stream().map(entry -> {
            Antibody antibody = entry.getValue();
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("strain_id", entry.getKey());
            result.put("strength", antibody.strength());
            result.put("expires_at", antibody.expiresAt());
            result.put("ticks_remaining", Math.max(0L, antibody.expiresAt() - now));
            return result;
        }).toList();
    }
}
