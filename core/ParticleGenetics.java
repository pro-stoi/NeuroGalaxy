package neuro.galaxy.core;

import neuro.galaxy.core.Particle;
import neuro.galaxy.core.ParticleWorld;
import java.util.Random;

public class ParticleGenetics {
    private static final Random RANDOM = new Random();
    
public static Particle createRandom(double x, double y) {
    Particle p = new Particle(x, y);
    
    // Генетика со стартовыми значениями из Config
    p.setMaxSpeed(Config.DEFAULT_MAX_SPEED * (0.5 + RANDOM.nextDouble()));
    p.setAcceleration(Config.DEFAULT_ACCELERATION * (0.5 + RANDOM.nextDouble()));
    p.setEnergyEfficiency(Config.DEFAULT_ENERGY_EFFICIENCY * (0.5 + RANDOM.nextDouble()));
    p.setAggression(RANDOM.nextDouble() * 0.1);
    p.setVisionRange(Config.DEFAULT_VISION_RANGE * (0.3 + RANDOM.nextDouble() * 0.7));
    p.setGrowthRate(Config.DEFAULT_GROWTH_RATE * (0.3 + RANDOM.nextDouble() * 0.7));
    p.setEnergyCost(Config.DEFAULT_ENERGY_COST * (0.3 + RANDOM.nextDouble() * 0.7));
    p.setMaxEnergy(Config.MIN_MAX_ENERGY + RANDOM.nextDouble() * (Config.MAX_MAX_ENERGY - Config.MIN_MAX_ENERGY));
    
    // Размер
    p.setBodySize(Config.MIN_BODY_SIZE + RANDOM.nextDouble() * (Config.MAX_BODY_SIZE - Config.MIN_BODY_SIZE));
    p.setMaxBodySize(Config.MIN_MAX_BODY_SIZE + RANDOM.nextDouble() * (Config.MAX_MAX_BODY_SIZE - Config.MIN_MAX_BODY_SIZE));
    
    // Масса
    double mass = 3 + RANDOM.nextDouble() * 12;
    p.setMass(mass);
    p.setEnergy(p.getMaxEnergy() * 0.7);
    
    return p;
}
    
public static void populate(ParticleWorld world, int count) {
    double radius = world.getWorld().getRadius();
    for (int i = 0; i < count; i++) {
        double x = 0;
        double y = 0;
        Particle p = createRandom(x, y);
        p.setSpawnedInCenter(true);  // ← ДОБАВЬ ЭТУ СТРОЧКУ
        world.addParticle(p);
    }
}
}