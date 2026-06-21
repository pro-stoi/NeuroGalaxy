package neuro.galaxy.ai;

import neuro.galaxy.core.Particle;
import neuro.galaxy.core.ToroidalWorld;
import neuro.galaxy.ui.Food;
import java.util.*;

public class ParticleSensors {
    
    private static final double MAX_SENSOR_VALUE = 1.0;
    private static final double MASS_SCALE = 50.0;
    private static final double FOOD_MASS_SCALE = 10.0;
    
   public static Map<String, Double> collect(Particle p, List<Particle> all, List<Food> foods, ToroidalWorld world, Map<String, Double> sensors) {
    sensors.clear(); 
        
        double visionRange = p.getVisionRange();
        
        
        
        // ===== БЛИЖАЙШАЯ ЧАСТИЦА =====
        Particle nearest = null;
        double minDist = Double.MAX_VALUE;
        double nearestMass = 0;
        
        for (Particle other : all) {
            if (other == p || !other.isAlive()) continue;
            double dist = world.toroidalDistance(p.x, p.y, other.x, other.y);
            if (dist < minDist && dist < visionRange) {
                minDist = dist;
                nearest = other;
                nearestMass = other.getMass();
            }
        }
        
        // ===== БЛИЖАЙШАЯ ЕДА =====
        Food nearestFood = null;
        double minFoodDist = Double.MAX_VALUE;
        double foodMass = 0;
        
        for (Food f : foods) {
            if (!f.alive) continue;
            double dist = world.toroidalDistance(p.x, p.y, f.x, f.y);
            if (dist < minFoodDist && dist < visionRange) {
                minFoodDist = dist;
                nearestFood = f;
                foodMass = f.mass;
            }
        }
        
        // ===== СЕНСОР 1: ВРАГ =====
        if (nearest != null && minDist < visionRange) {
            double normalizedDist = Math.min(1.0, minDist / visionRange);
            sensors.put("enemy_distance", normalizedDist);
            sensors.put("enemy_angle", calculateAngle(p, nearest.x, nearest.y, world));
            sensors.put("enemy_mass", Math.min(1.0, nearestMass / MASS_SCALE));
        } else {
            sensors.put("enemy_distance", 1.0);
            sensors.put("enemy_angle", 0.0);
            sensors.put("enemy_mass", 0.0);
        }
        
        // ===== СЕНСОР 2: ЕДА =====
        if (nearestFood != null && minFoodDist < visionRange) {
            double normalizedDist = Math.min(1.0, minFoodDist / visionRange);
            sensors.put("food_distance", normalizedDist);
            sensors.put("food_angle", calculateAngle(p, nearestFood.x, nearestFood.y, world));
            sensors.put("food_mass", Math.min(1.0, foodMass / FOOD_MASS_SCALE));
        } else {
            sensors.put("food_distance", 1.0);
            sensors.put("food_angle", 0.0);
            sensors.put("food_mass", 0.0);
        }
        
        // ===== СЕНСОР 3: СОСТОЯНИЕ =====
        sensors.put("my_mass", Math.min(1.0, p.getMass() / MASS_SCALE));
        sensors.put("energy", Math.min(1.0, p.getEnergy() / p.getMaxEnergy()));
        
        // ===== ДОПОЛНИТЕЛЬНЫЕ СЕНСОРЫ =====
        // Скорость
        double speed = Math.hypot(p.vx, p.vy);
        sensors.put("speed", Math.min(1.0, speed / p.getMaxSpeed()));
        
        // Количество врагов рядом
        int enemiesNear = 0;
        for (Particle other : all) {
            if (other == p || !other.isAlive()) continue;
            double dist = world.toroidalDistance(p.x, p.y, other.x, other.y);
            if (dist < visionRange * 0.3) {
                enemiesNear++;
            }
        }
        sensors.put("enemies_near", Math.min(1.0, enemiesNear / 5.0));
        
        // Еда рядом
        int foodNear = 0;
        for (Food f : foods) {
            if (!f.alive) continue;
            double dist = world.toroidalDistance(p.x, p.y, f.x, f.y);
            if (dist < visionRange * 0.2) {
                foodNear++;
            }
        }
        sensors.put("food_near", Math.min(1.0, foodNear / 3.0));
        
        return sensors;
    }
    
 // В методе collect(), при вычислении угла:
private static double calculateAngle(Particle p, double targetX, double targetY, ToroidalWorld world) {
    double dx = world.toroidalDelta(targetX - p.x);
    double dy = world.toroidalDelta(targetY - p.y);
    double angleToTarget = Math.atan2(dy, dx);
    double angleDiff = angleToTarget - p.angle;
    
    // Нормализуем в диапазон [-PI, PI]
    while (angleDiff > Math.PI) angleDiff -= 2 * Math.PI;
    while (angleDiff < -Math.PI) angleDiff += 2 * Math.PI;
    
    // Возвращаем в диапазоне [-1, 1]
    return angleDiff / Math.PI;  // -1 = слева, 0 = прямо, 1 = справа
}
}