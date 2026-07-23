package necrodwarf.patientzero.disease;

import necrodwarf.patientzero.Config;
import necrodwarf.patientzero.data.InfectionSnapshot;
import necrodwarf.patientzero.genetics.GeneModule;
import necrodwarf.patientzero.genetics.GenomeCatalog;
import necrodwarf.patientzero.genetics.GenomeDefinition;
import necrodwarf.patientzero.registry.ModAttachments;
import necrodwarf.patientzero.registry.ModSounds;
import necrodwarf.patientzero.virus.VirusStrain;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public final class DiseaseManager {
    private static final long DAY = 24000L;

    private DiseaseManager() {
    }

    public static DiseaseCarrier carrier(LivingEntity entity) {
        DiseaseCarrier carrier = entity.getData(ModAttachments.DISEASES);
        ensureImmunity(entity, carrier);
        return carrier;
    }

    public static List<VirusStrain> strains(LivingEntity entity) {
        return carrier(entity).infections().stream().map(InfectionInstance::strain).toList();
    }

    public static List<InfectionSnapshot> diagnostics(LivingEntity entity) {
        DiseaseCarrier carrier = carrier(entity);
        long now = entity.level().getGameTime();
        return carrier.infections().stream().map(infection -> new InfectionSnapshot(
                infection.strain(),
                Math.max(0L, now - infection.infectedAt()),
                effectivePhaseLength(infection.strain(), carrier, infection),
                infection.treatment()
        )).toList();
    }

    public static boolean tryInfect(LivingEntity target, VirusStrain strain, ExposureRoute route) {
        if (target.level().isClientSide || !target.isAlive()) return false;
        if (target instanceof Player && !Config.INFECT_PLAYERS.get()) return false;

        DiseaseCarrier carrier = carrier(target);
        if (carrier.infections().stream().anyMatch(infection -> infection.strain().id().equals(strain.id()))) {
            return false;
        }
        if (carrier.infections().size() >= Config.MAX_INFECTIONS.get()) return false;

        double conflictMultiplier = 1.0;
        for (InfectionInstance infection : carrier.infections()) {
            double conflict = infection.strain().conflictWith(strain);
            if (conflict >= 0.66) return false;
            if (conflict >= 0.40) conflictMultiplier *= 0.45;
        }

        long now = target.level().getGameTime();
        Antibody antibody = carrier.antibodies().get(strain.id());
        if (antibody != null && antibody.expiresAt() <= now) {
            carrier.antibodies().remove(strain.id());
            antibody = null;
        }

        String species = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        GenomeDefinition genome = GenomeCatalog.get(species);
        double targeting = strain.targetScore(species, genome);
        if (targeting <= 0.0) return false;

        double baseChance = switch (route) {
            case DIRECT -> 0.92;
            case FOOD -> 0.68;
            case LABORATORY -> 0.42;
            case AIRBORNE -> Config.BASE_TRANSMISSION_CHANCE.get() * (0.55 + strain.transmissibility() / 55.0);
        };
        double innateMultiplier = 1.0 - carrier.innateImmunity() * 0.006;
        double antibodyMultiplier = antibody == null
                ? 1.0
                : Math.max(0.08, 1.0 - Math.max(0, antibody.strength() - strain.immuneEvasion()) / 100.0);
        double chance = baseChance * targeting * innateMultiplier * antibodyMultiplier * conflictMultiplier
                * ProtectionHelper.exposureMultiplier(target, route);

        if (target.getRandom().nextDouble() >= Mth.clamp(chance, 0.005, 0.97)) return false;
        carrier.infections().add(new InfectionInstance(strain, now));
        return true;
    }

    public static void vaccinate(LivingEntity entity, VirusStrain strain) {
        DiseaseCarrier carrier = carrier(entity);
        long expiresAt = entity.level().getGameTime() + Config.VACCINE_DAYS.get() * DAY;
        carrier.antibodies().put(strain.id(), new Antibody(88, expiresAt));
    }

    public static boolean applyAntiviral(LivingEntity entity) {
        DiseaseCarrier carrier = carrier(entity);
        if (carrier.infections().isEmpty()) return false;
        long now = entity.level().getGameTime();
        carrier.infections().forEach(infection -> infection.applyTreatment(35, now));
        return true;
    }

    public static DecontaminationResult decontaminate(LivingEntity entity) {
        DiseaseCarrier carrier = carrier(entity);
        long now = entity.level().getGameTime();
        int destroyed = 0;
        int suppressed = 0;
        int resistant = 0;

        Iterator<InfectionInstance> iterator = carrier.infections().iterator();
        while (iterator.hasNext()) {
            InfectionInstance infection = iterator.next();
            VirusStrain strain = infection.strain();
            int resistance = strain.stability()
                    + (strain.has(GeneModule.ENVIRONMENTAL_SHELL) ? 35 : 0);
            int susceptibility = Mth.clamp(100 - resistance, 0, 100);
            long elapsed = Math.max(0L, now - infection.infectedAt());
            int phase = effectivePhaseLength(strain, carrier, infection);

            if (elapsed < phase && susceptibility >= 45) {
                iterator.remove();
                destroyed++;
            } else if (susceptibility >= 25) {
                infection.applyTreatment(12 + susceptibility / 5, now);
                suppressed++;
            } else {
                resistant++;
            }
        }
        return new DecontaminationResult(destroyed, suppressed, resistant);
    }

    public static boolean isDecontaminationVulnerable(VirusStrain strain) {
        int resistance = strain.stability()
                + (strain.has(GeneModule.ENVIRONMENTAL_SHELL) ? 35 : 0);
        return resistance <= 55;
    }

    public static void tick(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        int interval = Config.TRANSMISSION_INTERVAL.get();
        if (entity.tickCount % interval != Math.floorMod(entity.getId(), interval)) return;

        DiseaseCarrier carrier = carrier(entity);
        long now = level.getGameTime();
        carrier.antibodies().entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
        if (carrier.infections().isEmpty()) return;

        List<InfectionInstance> recovered = new ArrayList<>();
        for (InfectionInstance infection : List.copyOf(carrier.infections())) {
            VirusStrain strain = infection.strain();
            long elapsed = Math.max(0L, now - infection.infectedAt());
            int phase = effectivePhaseLength(strain, carrier, infection);

            if (elapsed >= phase / 2L) {
                spread(level, entity, strain);
            }
            if (elapsed >= phase) {
                int stage = Math.min(3, 1 + (int) ((elapsed - phase) / Math.max(1, phase)));
                applySymptoms(level, entity, strain, stage, infection.treatment());
            }
            if (elapsed >= phase * 4L && recoveryRoll(entity, carrier, infection)) {
                recovered.add(infection);
            }
        }

        if (!recovered.isEmpty()) {
            carrier.infections().removeAll(recovered);
            long expiry = now + Config.NATURAL_ANTIBODY_DAYS.get() * DAY;
            recovered.forEach(infection -> carrier.antibodies().put(infection.strain().id(), new Antibody(32, expiry)));
        }
    }

    public static VirusStrain dominantStrain(LivingEntity entity) {
        return carrier(entity).infections().stream()
                .map(InfectionInstance::strain)
                .max(Comparator.comparingInt(VirusStrain::lethality))
                .orElse(null);
    }

    private static void ensureImmunity(LivingEntity entity, DiseaseCarrier carrier) {
        if (carrier.innateImmunity() >= 0) return;
        String species = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        int maximum = Config.MAX_INNATE_IMMUNITY.get();
        int rolled = 5 + entity.getRandom().nextInt(Math.max(1, maximum - 4));
        rolled += GenomeCatalog.get(species).immunityBias();
        carrier.setInnateImmunity(Mth.clamp(rolled, 0, maximum));
    }

    private static int effectivePhaseLength(VirusStrain strain, DiseaseCarrier carrier, InfectionInstance infection) {
        double immunityDelay = 1.0 + carrier.innateImmunity() / 200.0;
        double treatmentDelay = 1.0 + infection.treatment() / 150.0;
        return Math.max(200, (int) (strain.incubationTicks() * immunityDelay * treatmentDelay));
    }

    private static boolean recoveryRoll(LivingEntity entity, DiseaseCarrier carrier, InfectionInstance infection) {
        double chance = 0.34
                + carrier.innateImmunity() * 0.006
                + infection.treatment() * 0.006
                - infection.strain().lethality() * 0.004;
        return entity.getRandom().nextDouble() < Mth.clamp(chance, 0.08, 0.94);
    }

    private static void spread(ServerLevel level, LivingEntity source, VirusStrain strain) {
        if (strain.transmissibility() <= 0) return;
        double radius = Config.TRANSMISSION_RADIUS.get() * (0.75 + strain.transmissibility() / 150.0);
        AABB bounds = source.getBoundingBox().inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, bounds, entity -> entity != source && entity.isAlive())) {
            tryInfect(target, strain, ExposureRoute.AIRBORNE);
        }
    }

    private static void applySymptoms(
            ServerLevel level,
            LivingEntity entity,
            VirusStrain strain,
            int stage,
            int treatment
    ) {
        int intensityPenalty = treatment >= 70 ? 1 : 0;
        int amplifier = Math.max(0, stage - 2 - intensityPenalty);
        entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, amplifier, false, false));

        if (stage >= 2) {
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, amplifier, false, false));
            if (strain.has(GeneModule.NEUROTROPISM)) {
                entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 180, 0, false, false));
            }
            if (strain.has(GeneModule.ENTERIC_TROPISM)) {
                entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 180, amplifier, false, false));
            }
        }

        if (stage >= 3 && strain.lethality() > 42 && entity.getRandom().nextFloat() < strain.lethality() / 180.0F) {
            float damage = Math.max(1.0F, strain.lethality() / 35.0F - treatment / 70.0F);
            entity.hurt(entity.damageSources().magic(), damage);
        }

        if (strain.has(GeneModule.RESPIRATORY_TROPISM) || strain.has(GeneModule.AIRBORNE_CAPSID)) {
            float coughChance = strain.has(GeneModule.RESPIRATORY_TROPISM) ? 0.62F : 0.42F;
            if (entity.getRandom().nextFloat() < coughChance) {
                level.playSound(null, entity.blockPosition(),
                        entity.getRandom().nextBoolean() ? ModSounds.COUGH.get() : ModSounds.SNEEZE.get(),
                        SoundSource.NEUTRAL, 1.0F, 0.88F + entity.getRandom().nextFloat() * 0.22F);
                level.sendParticles(
                        ParticleTypes.CLOUD,
                        entity.getX(),
                        entity.getEyeY() - 0.12,
                        entity.getZ(),
                        5,
                        0.22,
                        0.08,
                        0.22,
                        0.025
                );
            }
        }
    }

    public record DecontaminationResult(int destroyed, int suppressed, int resistant) {
        public boolean changedAnything() {
            return destroyed > 0 || suppressed > 0;
        }
    }
}
