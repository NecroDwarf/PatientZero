package necrodwarf.patientzero.disease;

import net.minecraft.nbt.CompoundTag;

public record Antibody(int strength, long expiresAt) {
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("strength", strength);
        tag.putLong("expires_at", expiresAt);
        return tag;
    }

    public static Antibody fromTag(CompoundTag tag) {
        return new Antibody(tag.getInt("strength"), tag.getLong("expires_at"));
    }
}
