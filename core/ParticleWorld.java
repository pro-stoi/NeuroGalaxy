package neuro.galaxy.core;

import neuro.galaxy.ai.ParticleSensors;
import neuro.galaxy.ai.ParticleMotors;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import neuro.galaxy.ai.BackpropNetwork;
import neuro.galaxy.ui.Food;

public class ParticleWorld {
    private final ToroidalWorld world;
    private final List<Particle> particles = new CopyOnWriteArrayList<>();
    private final List<Food> foods = new CopyOnWriteArrayList<>();
    private final Random random = new Random();
    private long tick = 0;
    private double dt = Config.DT;
    
    private int totalBorn = 0;
    private int totalEaten = 0;
    
    private final double[] reusableNorm = new double[2];
    // ===== ЭЛИТНЫЙ ПУЛ (НОВОЕ) =====
private List<EliteBrain> eliteBrains = new ArrayList<>();
private static final int ELITE_SIZE = 20;
    
    
    // ===== КОНСТРУКТОРЫ =====
    
    public ParticleWorld(double radius) {
        this.world = new ToroidalWorld(radius);
    }
    
    public ParticleWorld() {
        this(Config.WORLD_RADIUS);
    }
    
    // ===== ГЕТТЕРЫ =====
    
    public ToroidalWorld getWorld() { return world; }
    public List<Particle> getParticles() { return particles; }
    public List<Food> getFoods() { return foods; }
    public long getTick() { return tick; }
    
    public void addParticle(Particle p) {
        particles.add(p);
        totalBorn++;
    }
    
    public void addFood(Food f) {
        foods.add(f);
    }
    
    // ===== ГЛАВНЫЙ МЕТОД ОБНОВЛЕНИЯ =====
    
    public void update() {
        tick++;
        
        List<Particle> newParticles = new ArrayList<>();
        List<Particle> deadParticles = new ArrayList<>();
        List<Food> eatenFood = new ArrayList<>();
        
        // 1. Спавн еды
        spawnFood();
        
        // 2. Обновление каждой частицы
        for (Particle p : particles) {
            if (!p.isAlive()) continue;
            
            processParticle(p, newParticles, deadParticles, eatenFood);
        }
        
        // 2.5 Половое размножение
        trySexualReproduction(newParticles);
        
        // 3. Очистка и добавление новых
        cleanup(deadParticles, eatenFood, newParticles);
        
        // 4. Поддержка популяции
        maintainPopulation();
    }
    
    // ===== СПАВН ЕДЫ =====
    
  private void spawnFood() {
    if (foods.size() < Config.MAX_FOOD && tick % Config.FOOD_SPAWN_INTERVAL == 0) {
        foods.add(Food.createRandom(world.getRadius()));
    }
}
    
    // ===== ОБРАБОТКА ОДНОЙ ЧАСТИЦЫ =====
    
private void processParticle(Particle p, List<Particle> newParticles, 
                              List<Particle> deadParticles, List<Food> eatenFood) {
    // ===== НОВОЕ: Увеличиваем время жизни =====
    p.addLifetime();
    
    // 1. Сбор сенсоров
    collectSensors(p);
    
    // 2. Нейросеть думает
    Map<String, Double> actions = think(p);
    
    // 3. Движение и физика
    applyMovement(p, actions);
    
    // 4. Обновление хвоста и угла
    p.update(world, particles, foods);
    
    // 5. Регенерация энергии
    regenerateEnergy(p);
    
// ===== ПРОВЕРКА СМЕРТИ =====
if (p.getEnergy() <= 0.1) {
    p.setAlive(false);
    deadParticles.add(p);
    
    // ===== КЛЕТКА ОСТАВЛЯЕТ ЕДУ (20% от массы) =====
    double foodMass = p.getMass() * Config.DEATH_FOOD_RATIO;
    if (foodMass > 0.5) {
        Food food = new Food(p.x, p.y, foodMass);
        foods.add(food);
    }
    
    updateElitePool(p);
    return;
}
    
    // 6. Поглощение еды
    eatFood(p, eatenFood);
    
    // 7. Поглощение других частиц
    eatParticle(p, deadParticles);
    
    if (!p.isAlive()) return;
    
    // 8. Награды
    addSearchRewards(p);
    
    // 9. Деление
    divideParticle(p, newParticles);
    
}
    /**
 * Награда за приближение к еде и поворот к ней
 * Связывает движение с поиском еды
 */
/**
 * Награда за приближение к еде и поворот к ней
 */
private void addSearchRewards(Particle p) {
    Map<String, Double> sensors = p.getLastSensors();
    Map<String, Double> actions = p.getLastActions();
    
    if (sensors == null || actions == null) return;
    
    double foodDistance = sensors.getOrDefault("food_distance", 1.0);
    double foodAngle = sensors.getOrDefault("food_angle", 0.0);
    double enemyDistance = sensors.getOrDefault("enemy_distance", 1.0);
    
    // Получаем действия
    double forward = actions.getOrDefault("forward", 0.0);
    double backward = actions.getOrDefault("backward", 0.0);
    double left = actions.getOrDefault("left", 0.0);
    double right = actions.getOrDefault("right", 0.0);
    
    double move = forward - backward;
    double turn = right - left;
    
    double reward = 0;
    
    // ===== НАГРАДА ЗА ПРИБЛИЖЕНИЕ К ЕДЕ =====
    if (foodDistance < 0.8) {
        // Награда за то, что близко к еде
        reward += (1.0 - foodDistance) * 10.0;
        
        // ===== НАГРАДА ЗА ПРАВИЛЬНЫЙ ПОВОРОТ =====
        // Если еда слева (foodAngle < 0) и мы поворачиваем налево (left > right)
        if (foodAngle < -0.1 && left > right) {
            reward += 20.0;  // Большая награда!
        } 
        // Если еда справа (foodAngle > 0) и мы поворачиваем направо (right > left)
        else if (foodAngle > 0.1 && right > left) {
            reward += 20.0;  // Большая награда!
        }
        
        // ===== ШТРАФ ЗА НЕПРАВИЛЬНЫЙ ПОВОРОТ =====
        if (foodAngle < -0.1 && right > left) {
            reward -= 15.0;  // Штраф!
        } else if (foodAngle > 0.1 && left > right) {
            reward -= 15.0;  // Штраф!
        }
        
        // ===== НАГРАДА ЗА ДВИЖЕНИЕ К ЕДЕ =====
        // Если мы смотрим на еду и едем вперед
        if (Math.abs(foodAngle) < 0.2 && forward > backward && forward > 0.3) {
            reward += 15.0;
        }
        // Если мы смотрим на еду но едем назад - штраф
        if (Math.abs(foodAngle) < 0.2 && backward > forward && backward > 0.3) {
            reward -= 10.0;
        }
    }
    
    // ===== ШТРАФ ЗА БЕЗДЕЙСТВИЕ =====
    if (Math.abs(move) < 0.05 && Math.abs(turn) < 0.05) {
        reward -= 2.0;
    }
    
    // ===== ШТРАФ ЗА БЛИЗОСТЬ К ВРАГУ =====
    if (enemyDistance < 0.3) {
        reward -= (0.3 - enemyDistance) * 3.0;
    }
    
    // Применяем награду
    if (Math.abs(reward) > 0.01) {
        p.getBrain().train(sensors, actions, reward);
    }
}
    // ===== СЕНСОРЫ =====
    
   private void collectSensors(Particle p) {
    Map<String, Double> sensors = ParticleSensors.collect(p, particles, foods, world, p.reusableSensors);
    p.setLastSensors(sensors);
}
    
    // ===== НЕЙРОСЕТЬ =====
    
private Map<String, Double> think(Particle p) {
    // ===== СТАРАЯ ВЕРСИЯ С НЕЙРОСЕТЬЮ =====
    Map<String, Double> actions = p.getBrain().think(p.getLastSensors());
    p.setLastActions(actions);
    return actions;
}
    
    // ===== ДВИЖЕНИЕ И ФИЗИКА =====
    
    private void applyMovement(Particle p, Map<String, Double> actions) {
        double radius = world.getRadius();
        
        // Движение
        ParticleMotors.apply(p, actions, dt);
        
        // Обновление позиции
        p.x += p.vx * dt;
        p.y += p.vy * dt;
        p.vx *= Config.FRICTION;
        p.vy *= Config.FRICTION;
        
        // Тор
      world.normalizePosition(p.x, p.y, reusableNorm);
p.x = reusableNorm[0];
p.y = reusableNorm[1];
        
        // Страховка
        if (!world.isInsideCircle(p.x, p.y)) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double dist = random.nextDouble() * radius * 0.3;
            p.x = dist * Math.cos(angle);
            p.y = dist * Math.sin(angle);
            p.vx = 0;
            p.vy = 0;
        }
    }
    
    // ===== ЭНЕРГИЯ =====
    
    private void regenerateEnergy(Particle p) {
        p.setEnergy(p.getEnergy() + Config.ENERGY_REGEN * dt);
    }
    
    // ===== ПОГЛОЩЕНИЕ ЕДЫ (С РОСТОМ) =====
    
 private void eatFood(Particle p, List<Food> eatenFood) {
    for (Food food : foods) {
        if (!food.alive) continue;
        
        double dist = world.toroidalDistance(p.x, p.y, food.x, food.y);
        if (dist < p.getRadius() + food.getRadius()) {
            double energyGain = food.mass * 0.5;
            p.setMass(p.getMass() + food.mass * 0.3);
            p.setEnergy(p.getEnergy() + energyGain);
            
            // ===== НОВОЕ: Запоминаем собранную энергию =====
            p.addCollectedEnergy(energyGain);
            
            double growthAmount = food.mass * 0.1;
            p.setBodySize(Math.min(p.getMaxBodySize(), p.getBodySize() + growthAmount));
            
            food.alive = false;
            eatenFood.add(food);
            
            double reward = food.mass * Config.REWARD_FOOD_PER_MASS;
            p.getBrain().train(p.getLastSensors(), p.getLastActions(), reward);
            break;
        }
    }
}
    
    // ===== ПОГЛОЩЕНИЕ ДРУГИХ ЧАСТИЦ (С РОСТОМ И ЗАЩИТОЙ) =====
    
    private void eatParticle(Particle p, List<Particle> deadParticles) {
        for (Particle other : particles) {
            if (other == p || !other.isAlive()) continue;
            
            // ===== НЕ ЕСТЬ РОДСТВЕННИКОВ =====
            if (isRelated(p, other)) {
                continue;
            }
            
            double dist = world.toroidalDistance(p.x, p.y, other.x, other.y);
            double minDist = p.getRadius() + other.getRadius();
            
            if (dist < minDist && dist > 0) {
                double massRatio = p.getMass() / other.getMass();
                
                // p съедает other
                if (massRatio > Config.EAT_MASS_RATIO && p.getAggression() > Config.EAT_MIN_AGGRESSION) {
                    double massGain = other.getMass() * Config.EAT_MASS_GAIN_RATIO;
                    p.eat(other);
                    
                    // ===== РОСТ ТЕЛА ОТ ПОГЛОЩЕНИЯ =====
                    double growthAmount = massGain * 0.05;
                    p.setBodySize(Math.min(p.getMaxBodySize(), p.getBodySize() + growthAmount));
                    
                    double reward = massGain * Config.REWARD_EAT_PER_MASS + Config.REWARD_EAT_BONUS;
                    p.getBrain().train(p.getLastSensors(), p.getLastActions(), reward);
                    deadParticles.add(other);
                    totalEaten++;
                } 
                // other съедает p
                else if (massRatio < 1.0 / Config.EAT_MASS_RATIO && other.getAggression() > Config.EAT_MIN_AGGRESSION) {
                    other.eat(p);
                    deadParticles.add(p);
                    totalEaten++;
                    break;
                }
            }
        }
    }
    
    // ===== ДЕЛЕНИЕ (НОВЫЕ УСЛОВИЯ) =====
    
    private void divideParticle(Particle p, List<Particle> newParticles) {
        // ===== НОВЫЕ УСЛОВИЯ ДЛЯ ДЕЛЕНИЯ =====
        boolean enoughSize = p.getBodySize() > p.getMaxBodySize() * Config.DIVISION_SIZE_THRESHOLD;
        boolean enoughMass = p.getMass() > Config.DIVISION_MASS_THRESHOLD;
        boolean enoughEnergy = p.getEnergy() > p.getMaxEnergy() * Config.DIVISION_MIN_ENERGY_RATIO;
        
        if (enoughSize && enoughMass && enoughEnergy) {
            Particle child = p.divide();
            if (child != null) {
                newParticles.add(child);
                p.getBrain().train(p.getLastSensors(), p.getLastActions(), Config.REWARD_DIVISION);
            }
        }
    }
    
    // ===== ПОЛОВОЕ РАЗМНОЖЕНИЕ =====
    
    private void trySexualReproduction(List<Particle> newParticles) {
        List<Particle> readyParticles = new ArrayList<>();
        
        for (Particle p : particles) {
            if (p.isAlive() && p.getBodySize() > p.getMaxBodySize() * Config.SEXUAL_SIZE_THRESHOLD) {
                readyParticles.add(p);
            }
        }
        
        for (int i = 0; i < readyParticles.size(); i++) {
            for (int j = i + 1; j < readyParticles.size(); j++) {
                Particle p1 = readyParticles.get(i);
                Particle p2 = readyParticles.get(j);
                
                if (canMate(p1, p2) && !isRelated(p1, p2)) {
                    createChildFromParents(p1, p2, newParticles);
                }
            }
        }
    }
    
    private boolean canMate(Particle p1, Particle p2) {
        double totalEnergy = p1.getEnergy() + p2.getEnergy();
        double neededEnergy = (p1.getMaxEnergy() + p2.getMaxEnergy()) * Config.SEXUAL_ENERGY_THRESHOLD;
        
        boolean enoughEnergy = totalEnergy > neededEnergy;
        boolean notRelatives = Math.abs(p1.getGeneration() - p2.getGeneration()) > Config.MAX_RELATED_GENERATIONS;
        
        return enoughEnergy && notRelatives;
    }
    
    private void createChildFromParents(Particle p1, Particle p2, List<Particle> newParticles) {
        Particle child = new Particle();
        child.x = (p1.x + p2.x) / 2 + (random.nextDouble() - 0.5) * 20;
        child.y = (p1.y + p2.y) / 2 + (random.nextDouble() - 0.5) * 20;
        
        // Усреднение генетики
        child.setMaxSpeed((p1.getMaxSpeed() + p2.getMaxSpeed()) / 2);
        child.setAcceleration((p1.getAcceleration() + p2.getAcceleration()) / 2);
        child.setEnergyEfficiency((p1.getEnergyEfficiency() + p2.getEnergyEfficiency()) / 2);
        child.setAggression((p1.getAggression() + p2.getAggression()) / 2);
        child.setVisionRange((p1.getVisionRange() + p2.getVisionRange()) / 2);
        child.setGrowthRate((p1.getGrowthRate() + p2.getGrowthRate()) / 2);
        child.setEnergyCost((p1.getEnergyCost() + p2.getEnergyCost()) / 2);
        
        // Размер (рождается маленьким)
        child.setBodySize(Config.MIN_BODY_SIZE + random.nextDouble() * (Config.MAX_BODY_SIZE - Config.MIN_BODY_SIZE));
        child.setMaxBodySize((p1.getMaxBodySize() + p2.getMaxBodySize()) / 2);
        
        double childMass = 3 + random.nextDouble() * 8;
        child.setMass(childMass);
        child.setEnergy(child.getMaxEnergy() * 0.6);
        
        // Нейросеть (скрещивание)
        child.setBrain(crossoverNetworks(p1.getBrain(), p2.getBrain()));
        child.getBrain().mutate(Config.NEURAL_MUTATION_RATE);
        child.setGeneration(Math.max(p1.getGeneration(), p2.getGeneration()) + 1);
        
        child.updateColor();
        newParticles.add(child);
        
        // Родители тратят энергию
        double cost = (p1.getMaxEnergy() + p2.getMaxEnergy()) * Config.SEXUAL_ENERGY_THRESHOLD * 0.3;
        p1.setEnergy(p1.getEnergy() - cost * 0.5);
        p2.setEnergy(p2.getEnergy() - cost * 0.5);
    }
    
    private BackpropNetwork crossoverNetworks(BackpropNetwork b1, BackpropNetwork b2) {
        BackpropNetwork child = (BackpropNetwork) b1.copy();
        child.mutate(Config.NEURAL_MUTATION_RATE * 0.5);
        return child;
    }
    
    // ===== ЗАЩИТА ОТ ПОЕДАНИЯ ПОТОМКОВ =====
    
    private boolean isRelated(Particle p1, Particle p2) {
        if (Math.abs(p1.getGeneration() - p2.getGeneration()) <= Config.MAX_RELATED_GENERATIONS) {
            return true;
        }
        
        double dnaSimilarity = calculateDNASimilarity(p1, p2);
        return dnaSimilarity > Config.DNA_SIMILARITY_THRESHOLD;
    }
    
    private double calculateDNASimilarity(Particle p1, Particle p2) {
        double diff = 0;
        diff += Math.abs(p1.getMaxSpeed() - p2.getMaxSpeed()) / 10.0;
        diff += Math.abs(p1.getAcceleration() - p2.getAcceleration()) / 5.0;
        diff += Math.abs(p1.getAggression() - p2.getAggression());
        diff += Math.abs(p1.getVisionRange() - p2.getVisionRange()) / 300.0;
        diff += Math.abs(p1.getEnergyEfficiency() - p2.getEnergyEfficiency()) / 3.0;
        return 1.0 - Math.min(1.0, diff / 5.0);
    }
    
    // ===== ОЧИСТКА =====
    
   private void cleanup(List<Particle> deadParticles, List<Food> eatenFood, List<Particle> newParticles) {
    int beforeSize = particles.size();
    int deadSize = deadParticles.size();
      // ===== ДОБАВЬ ЭТУ СТРОЧКУ =====
   
    particles.removeAll(deadParticles);
    foods.removeAll(eatenFood);
    particles.addAll(newParticles);
    
    int afterSize = particles.size();
    
    // ===== МОНИТОРИНГ =====
   
    
    deadParticles.clear();
    eatenFood.clear();
}
    
    // ===== ПОДДЕРЖАНИЕ ПОПУЛЯЦИИ =====
    
private void maintainPopulation() {
    if (particles.size() < Config.MIN_PARTICLES) {
        int toSpawn = Config.SPAWN_PARTICLES_COUNT + random.nextInt(Config.SPAWN_PARTICLES_COUNT);
        double radius = world.getRadius();
        
        for (int i = 0; i < toSpawn; i++) {
            // ===== СПАВН В ЦЕНТРЕ КАРТЫ =====
            double x = 0;
            double y = 0;
            
            Particle p = createEliteParticle(x, y);
            particles.add(p);
            totalBorn++;
        }
        
        System.out.println("🔄 Пополнение: +" + toSpawn + " в центре карты (элитных: " + eliteBrains.size() + ")");
    }
    
    if (particles.size() > Config.MAX_PARTICLES) {
        particles.sort((a, b) -> Double.compare(a.getMass(), b.getMass()));
        while (particles.size() > Config.MAX_PARTICLES) {
            Particle p = particles.remove(0);
            p.setAlive(false);
        }
    }
}
    
    // ===== СТАТИСТИКА =====
    
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("particles", particles.size());
        stats.put("foods", foods.size());
        stats.put("tick", tick);
        stats.put("totalBorn", totalBorn);
        stats.put("totalEaten", totalEaten);
        
         // ===== НОВОЕ: Статистика элиты =====
    stats.put("eliteSize", eliteBrains.size());
    if (!eliteBrains.isEmpty()) {
        stats.put("bestFitness", eliteBrains.get(0).fitness);
        stats.put("bestGeneration", eliteBrains.get(0).generation);
    }
    
        if (!particles.isEmpty()) {
            double avgMass = particles.stream().mapToDouble(Particle::getMass).average().orElse(0);
            double avgAggression = particles.stream().mapToDouble(Particle::getAggression).average().orElse(0);
            int maxGen = particles.stream().mapToInt(Particle::getGeneration).max().orElse(0);
            double avgSize = particles.stream().mapToDouble(Particle::getBodySize).average().orElse(0);
            
            stats.put("avgMass", avgMass);
            stats.put("avgAggression", avgAggression);
            stats.put("maxGeneration", maxGen);
            stats.put("avgSize", avgSize);
        }
        
        return stats;
    }
    // Внутренний класс для хранения элитных мозгов
private static class EliteBrain {
    BackpropNetwork brain;
    double fitness;
    int generation;
    double lifetime;
    double energyCollected;
    double foodEaten;
    
    EliteBrain(BackpropNetwork brain, double fitness, int generation, 
               double lifetime, double energyCollected, double foodEaten) {
        this.brain = brain;
        this.fitness = fitness;
        this.generation = generation;
        this.lifetime = lifetime;
        this.energyCollected = energyCollected;
        this.foodEaten = foodEaten;
    }
}
// Обновление элитного пула
private void updateElitePool(Particle p) {
    
    if (!p.isAlive() && p.getLifetime() > 10) {
        double fitness = p.getFitness();
        
        EliteBrain elite = new EliteBrain(
            p.getBrain().copy(),
            fitness,
            p.getGeneration(),
            p.getLifetime(),
            p.getTotalEnergyCollected(),
            p.getTotalFoodEaten()
        );
        
        eliteBrains.add(elite);
        eliteBrains.sort((a, b) -> Double.compare(b.fitness, a.fitness));
        
        // ===== ИСПРАВЛЕНИЕ ЗДЕСЬ =====
     if (eliteBrains.size() > ELITE_SIZE) {
    eliteBrains = new ArrayList<>(eliteBrains.subList(0, ELITE_SIZE));
}
        
       
    }
}
// Создание частицы с элитным мозгом
// Создание частицы с элитным мозгом
private Particle createEliteParticle(double x, double y) {
    Particle p = new Particle(x, y);
    p.setSpawnedInCenter(true);  // ← ФЛАГ: рождена в центре (спавн)
    
    if (!eliteBrains.isEmpty()) {
        EliteBrain elite = eliteBrains.get(0);
        p.setBrain(elite.brain.copy());
        p.setGeneration(elite.generation + 1);
        p.getBrain().mutate(Config.NEURAL_MUTATION_RATE * 0.5);
    }
    
    return p;
}

public int getEliteSize() {
    return eliteBrains.size();
}

public int getTotalParticlesCreated() {
    return totalBorn;
}

public int getTotalParticlesDestroyed() {
    return totalEaten;
}
}