package necrodwarf.patientzero.disease;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DiseaseCarrier implements INBTSerializable<CompoundTag> {
    private int innateImmunity = -1;
    private final List<InfectionInstance> infections = new ArrayList<>();
    private final Map<String, Antibody> antibodies = new HashMap<>();

    public int innateImmunity() {
        return innateImmunity;
    }

    public void setInnateImmunity(int innateImmunity) {
        this.innateImmunity = innateImmunity;
    }

    public List<InfectionInstance> infections() {
        return infections;
    }

    public Map<String, Antibody> antibodies() {
        return antibodies;
    }

    public DiseaseCarrier copyForRespawn() {
        DiseaseCarrier copy = new DiseaseCarrier();
        copy.innateImmunity = innateImmunity;
        copy.antibodies.putAll(antibodies);
        return copy;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("innate_immunity", innateImmunity);

        ListTag infectionTags = new ListTag();
        infections.forEach(infection -> infectionTags.add(infection.toTag()));
        tag.put("infections", infectionTags);

        CompoundTag antibodyTags = new CompoundTag();
        antibodies.forEach((strainId, antibody) -> antibodyTags.put(strainId, antibody.toTag()));
        tag.put("antibodies", antibodyTags);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        innateImmunity = tag.contains("innate_immunity") ? tag.getInt("innate_immunity") : -1;
        infections.clear();
        ListTag infectionTags = tag.getList("infections", Tag.TAG_COMPOUND);
        infectionTags.stream()
                .filter(CompoundTag.class::isInstance)
                .map(CompoundTag.class::cast)
                .map(InfectionInstance::fromTag)
                .forEach(infections::add);

        antibodies.clear();
        CompoundTag antibodyTags = tag.getCompound("antibodies");
        antibodyTags.getAllKeys().forEach(key -> antibodies.put(key, Antibody.fromTag(antibodyTags.getCompound(key))));
    }
}
