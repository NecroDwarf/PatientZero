package necrodwarf.patientzero.disease;

import necrodwarf.patientzero.virus.VirusStrain;
import net.minecraft.nbt.CompoundTag;

public final class InfectionInstance {
    private final VirusStrain strain;
    private long infectedAt;
    private int treatment;

    public InfectionInstance(VirusStrain strain, long infectedAt) {
        this(strain, infectedAt, 0);
    }

    public InfectionInstance(VirusStrain strain, long infectedAt, int treatment) {
        this.strain = strain;
        this.infectedAt = infectedAt;
        this.treatment = treatment;
    }

    public VirusStrain strain() {
        return strain;
    }

    public long infectedAt() {
        return infectedAt;
    }

    public int treatment() {
        return treatment;
    }

    public void applyTreatment(int amount, long currentTime) {
        treatment = Math.min(100, treatment + amount);
        infectedAt = Math.min(currentTime, infectedAt + amount * 8L);
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("strain", strain.toTag());
        tag.putLong("infected_at", infectedAt);
        tag.putInt("treatment", treatment);
        return tag;
    }

    public static InfectionInstance fromTag(CompoundTag tag) {
        return new InfectionInstance(
                VirusStrain.fromTag(tag.getCompound("strain")),
                tag.getLong("infected_at"),
                tag.getInt("treatment")
        );
    }
}
