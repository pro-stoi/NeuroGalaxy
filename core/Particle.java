package neuro.galaxy.core;

import neuro.galaxy.ai.BackpropNetwork;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.*;
import java.util.List;
import java.util.ArrayList;
import neuro.galaxy.ui.Food;

public class Particle {
    private static final Random RANDOM = new Random();
    private boolean spawnedInCenter = false;
    // ===== ФИЗИКА =====
    public double x, y;
    public double vx, vy;
    public double angle;
    private double mass;
    
    // ===== ЭНЕРГИЯ =====
    private double energy;
    
    // ===== ПРОДУКТИВНОСТЬ (НОВОЕ) =====
private double totalEnergyCollected = 0;  // Сколько энергии собрала за жизнь
private double totalFoodEaten = 0;        // Сколько еды съела
private double lifetime = 0;              // Сколько тиков прожила
    
    // ===== ГЕНЕТИКА =====
    private double maxSpeed;
    private double acceleration;
    private double energyEfficiency;
    private double aggression;
    private double visionRange;
    private double growthRate;
    private double energyCost;
    private double maxEnergy;
    
    // ===== РАЗМЕР =====
    private double bodySize;
    private double maxBodySize;
    
    // ===== ЦВЕТ (для визуализации) =====
    private double r = 200, g = 200, b = 200;
    
    // ===== ГЕНЕТИЧЕСКИЙ ЦВЕТ ХВОСТА (НОВОЕ!) =====
    private Color tailColor;           // Базовый цвет хвоста
    private Color[] segmentColors;     // Цвета для каждого сегмента
    private static final int MAX_TAIL_SEGMENTS = 20; // Максимум сегментов хвоста
    
    // ===== НЕЙРОСЕТЬ =====
    private BackpropNetwork brain;
    private int generation = 0;
    
    // ===== СОСТОЯНИЕ =====
    private boolean alive = true;
    private double massGained = 0;
    private int eatenCount = 0;
    private long birthTick;
    
    // ===== ДЛЯ ОБУЧЕНИЯ =====
    private Map<String, Double> lastSensors;
    private Map<String, Double> lastActions;
   // ===== НОВЫЕ ПОЛЯ ДЛЯ ПЕРЕИСПОЛЬЗОВАНИЯ =====
public Map<String, Double> reusableSensors = new LinkedHashMap<>();
public Map<String, Double> reusableActions = new LinkedHashMap<>();

public Point reusablePoint = new Point(0, 0);
    // ===== ДЛЯ ХВОСТА =====

    private List<Point> positionHistory = new ArrayList<>();
    private static final int MAX_HISTORY = 120;
    
    private double currentAngle = -Math.PI / 2;
    
    // ===== ДЛЯ ШЛЕЙФА =====
private final List<Point> trailHistory = new ArrayList<>();
private final List<Long> trailTimestamps = new ArrayList<>();

    // ===== КОНСТРУКТОРЫ =====
    
    public Particle() {
        this(0, 0);
    }
    
    public Particle(double x, double y) {
        
        
        this.x = x;
        this.y = y;
        this.angle = RANDOM.nextDouble() * 2 * Math.PI;
        this.birthTick = System.currentTimeMillis();
        
        // Генетика по умолчанию
        this.maxSpeed = Config.DEFAULT_MAX_SPEED;
        this.acceleration = Config.DEFAULT_ACCELERATION;
        this.energyEfficiency = Config.DEFAULT_ENERGY_EFFICIENCY;
        this.aggression = Config.DEFAULT_AGGRESSION;
        this.visionRange = Config.DEFAULT_VISION_RANGE;
        this.growthRate = Config.DEFAULT_GROWTH_RATE;
        this.energyCost = Config.DEFAULT_ENERGY_COST;
        this.maxEnergy = Config.MIN_MAX_ENERGY + RANDOM.nextDouble() * (Config.MAX_MAX_ENERGY - Config.MIN_MAX_ENERGY);
        
        // Размер при рождении
        this.bodySize = Config.MIN_BODY_SIZE + RANDOM.nextDouble() * (Config.MAX_BODY_SIZE - Config.MIN_BODY_SIZE);
        this.maxBodySize = Config.MIN_MAX_BODY_SIZE + RANDOM.nextDouble() * (Config.MAX_MAX_BODY_SIZE - Config.MIN_MAX_BODY_SIZE);
        
        // Масса и энергия
        this.mass = 5 + RANDOM.nextDouble() * 10;
        this.energy = maxEnergy * 0.8;
        
        // Создаем нейросеть
        this.brain = new BackpropNetwork();
        
        // Генерируем случайный цвет хвоста
        generateTailColors();
        
        // Обновляем цвет
        updateColor();
        
        
    }
    
    /**
     * Генерирует случайные цвета для хвоста
     */
    private void generateTailColors() {
        // Базовый цвет хвоста (случайный оттенок)
        float hue = RANDOM.nextFloat();
        float saturation = 0.7f + RANDOM.nextFloat() * 0.3f;
        float brightness = 0.6f + RANDOM.nextFloat() * 0.4f;
        tailColor = Color.getHSBColor(hue, saturation, brightness);
        
        // Генерируем цвета для каждого сегмента с мутациями
        segmentColors = new Color[MAX_TAIL_SEGMENTS];
        float currentHue = hue;
        
        for (int i = 0; i < MAX_TAIL_SEGMENTS; i++) {
            // Каждый сегмент имеет свой оттенок с небольшой мутацией
            float hueShift = (RANDOM.nextFloat() - 0.5f) * 0.05f; // ±5% мутация
            currentHue = (currentHue + hueShift) % 1.0f;
            if (currentHue < 0) currentHue += 1.0f;
            
            // Яркость и насыщенность тоже слегка мутируют
            float segSat = Math.max(0.3f, Math.min(1.0f, saturation + (RANDOM.nextFloat() - 0.5f) * 0.2f));
            float segBright = Math.max(0.3f, Math.min(1.0f, brightness + (RANDOM.nextFloat() - 0.5f) * 0.2f));
            
            segmentColors[i] = Color.getHSBColor(currentHue, segSat, segBright);
        }
    }
    
    /**
     * Наследует цвета хвоста от родителя с мутациями
     */
    private void inheritTailColors(Particle parent) {
        // Наследуем базовый цвет с мутацией
        float[] hsb = Color.RGBtoHSB(
            parent.tailColor.getRed(),
            parent.tailColor.getGreen(),
            parent.tailColor.getBlue(),
            null
        );
        
        // Мутация базового цвета (±10%)
        float hue = (hsb[0] + (RANDOM.nextFloat() - 0.5f) * 0.1f) % 1.0f;
        if (hue < 0) hue += 1.0f;
        float saturation = Math.max(0.3f, Math.min(1.0f, hsb[1] + (RANDOM.nextFloat() - 0.5f) * 0.15f));
        float brightness = Math.max(0.3f, Math.min(1.0f, hsb[2] + (RANDOM.nextFloat() - 0.5f) * 0.15f));
        
        tailColor = Color.getHSBColor(hue, saturation, brightness);
        
        // Наследуем цвета сегментов с мутациями
        segmentColors = new Color[MAX_TAIL_SEGMENTS];
        float currentHue = hue;
        
        for (int i = 0; i < MAX_TAIL_SEGMENTS; i++) {
            // Берем цвет родительского сегмента или генерируем новый
            Color parentSegmentColor = (i < parent.segmentColors.length) ? 
                parent.segmentColors[i] : parent.tailColor;
            
            float[] parentHsb = Color.RGBtoHSB(
                parentSegmentColor.getRed(),
                parentSegmentColor.getGreen(),
                parentSegmentColor.getBlue(),
                null
            );
            
            // Мутация каждого сегмента
            float segHue = (parentHsb[0] + (RANDOM.nextFloat() - 0.5f) * 0.08f) % 1.0f;
            if (segHue < 0) segHue += 1.0f;
            float segSat = Math.max(0.3f, Math.min(1.0f, parentHsb[1] + (RANDOM.nextFloat() - 0.5f) * 0.15f));
            float segBright = Math.max(0.3f, Math.min(1.0f, parentHsb[2] + (RANDOM.nextFloat() - 0.5f) * 0.15f));
            
            segmentColors[i] = Color.getHSBColor(segHue, segSat, segBright);
        }
    }
    
    // ===== ГЕТТЕРЫ/СЕТТЕРЫ =====
    
    public double getTotalEnergyCollected() { return totalEnergyCollected; }
public double getTotalFoodEaten() { return totalFoodEaten; }
public double getLifetime() { return lifetime; }
    
    public double getMass() { return mass; }
    public void setMass(double mass) { 
        this.mass = Math.max(1, mass);
    }
    
    public double getEnergy() { return energy; }
    public void setEnergy(double energy) { 
        this.energy = Math.max(0, Math.min(maxEnergy, energy)); 
    }
    
    public void setMaxEnergy(double maxEnergy) { 
        this.maxEnergy = Math.max(Config.MIN_MAX_ENERGY, Math.min(Config.MAX_MAX_ENERGY, maxEnergy)); 
    }
    
    public double getMaxEnergy() { return maxEnergy; }
    public double getRadius() { return Math.pow(mass, 0.33) * 2; }
    
    public boolean isAlive() { return alive; }
    public void setAlive(boolean alive) { this.alive = alive; }
    
    public int getGeneration() { return generation; }
    public void setGeneration(int generation) { this.generation = generation; }
    
    public BackpropNetwork getBrain() { return brain; }
    public void setBrain(BackpropNetwork brain) { this.brain = brain; }
    
    public Map<String, Double> getLastSensors() { return lastSensors; }
    public void setLastSensors(Map<String, Double> sensors) { this.lastSensors = sensors; }
    
    public Map<String, Double> getLastActions() { return lastActions; }
    public void setLastActions(Map<String, Double> actions) { this.lastActions = actions; }
    
    public double getMassGained() { return massGained; }
    public int getEatenCount() { return eatenCount; }
    
    public double getBodySize() { return bodySize; }
    public void setBodySize(double bodySize) { 
        this.bodySize = Math.max(Config.MIN_BODY_SIZE, Math.min(maxBodySize, bodySize)); 
    }
    
    public double getMaxBodySize() { return maxBodySize; }
    public void setMaxBodySize(double maxBodySize) { 
        this.maxBodySize = Math.max(Config.MIN_MAX_BODY_SIZE, Math.min(Config.MAX_MAX_BODY_SIZE, maxBodySize)); 
    }
    
    // ===== ГЕНЕТИКА (геттеры/сеттеры) =====
    
    public double getMaxSpeed() { return maxSpeed; }
    public void setMaxSpeed(double maxSpeed) { this.maxSpeed = Math.max(0.5, Math.min(10, maxSpeed)); }
    
    public double getAcceleration() { return acceleration; }
    public void setAcceleration(double acceleration) { this.acceleration = Math.max(0.1, Math.min(5, acceleration)); }
    
    public double getEnergyEfficiency() { return energyEfficiency; }
    public void setEnergyEfficiency(double efficiency) { this.energyEfficiency = Math.max(0.1, Math.min(3, efficiency)); }
    
    public double getAggression() { return aggression; }
    public void setAggression(double aggression) { this.aggression = Math.max(0, Math.min(1, aggression));}
    
    public double getVisionRange() { return visionRange; }
    public void setVisionRange(double range) { this.visionRange = Math.max(10, Math.min(500, range)); }
    
    public double getGrowthRate() { return growthRate; }
    public void setGrowthRate(double rate) { this.growthRate = Math.max(0.01, Math.min(1, rate)); }
    
    public double getEnergyCost() { return energyCost; }
    public void setEnergyCost(double cost) { this.energyCost = Math.max(0.001, Math.min(0.5, cost)); }
    
    // ===== МЕТОДЫ =====
    
    public void updateColor() {
        boolean isMature = isSexuallyMature();
        
        // Обычный цвет от доминирующего гена
        double maxGene = maxSpeed;
        String dominant = "speed";
        
        if (acceleration > maxGene) { maxGene = acceleration; dominant = "accel"; }
        if (aggression > maxGene) { maxGene = aggression; dominant = "aggr"; }
        if (visionRange / 300 > maxGene) { maxGene = visionRange / 300; dominant = "vision"; }
        if (energyEfficiency > maxGene) { maxGene = energyEfficiency; dominant = "efficiency"; }
        
        switch (dominant) {
            case "speed": r = 255; g = 80; b = 80; break;
            case "accel": r = 255; g = 165; b = 0; break;
            case "aggr": r = 180; g = 80; b = 255; break;
            case "vision": r = 80; g = 255; b = 80; break;
            case "efficiency": r = 80; g = 200; b = 255; break;
            default: r = 200; g = 200; b = 200;
        }
    }
    
    public void eat(Particle victim) {
        double massGain = victim.mass * Config.EAT_MASS_GAIN_RATIO;
        this.mass += massGain;
        this.energy += victim.energy * Config.EAT_ENERGY_GAIN_RATIO;
        this.maxEnergy = mass * 10;
        this.massGained += massGain;
        this.eatenCount++;
        victim.alive = false;
    }
    
    public void loseMass(double amount) {
        this.mass = Math.max(1, this.mass - amount);
        this.maxEnergy = mass * 10;
        if (this.energy > this.maxEnergy) {
            this.energy = this.maxEnergy;
        }
    }
    
    public Particle divide() {
        Particle child = new Particle();
        child.x = this.x + (RANDOM.nextDouble() - 0.5) * 30;
        child.y = this.y + (RANDOM.nextDouble() - 0.5) * 30;
        
        // Наследуем генетику с мутациями
        child.maxSpeed = mutate(this.maxSpeed, Config.MUTATION_RATE);
        child.acceleration = mutate(this.acceleration, Config.MUTATION_RATE);
        child.energyEfficiency = mutate(this.energyEfficiency, Config.MUTATION_RATE);
        child.aggression = mutate(this.aggression, Config.MUTATION_RATE);
        child.visionRange = mutate(this.visionRange, Config.MUTATION_RATE);
        child.growthRate = mutate(this.growthRate, Config.MUTATION_RATE);
        child.energyCost = mutate(this.energyCost, Config.MUTATION_RATE);
        child.maxEnergy = mutate(this.maxEnergy, Config.MUTATION_RATE);
        child.maxEnergy = Math.max(Config.MIN_MAX_ENERGY, Math.min(Config.MAX_MAX_ENERGY, child.maxEnergy));
        
        // Наследуем размер
        child.bodySize = Config.MIN_BODY_SIZE + RANDOM.nextDouble() * (Config.MAX_BODY_SIZE - Config.MIN_BODY_SIZE);
        child.maxBodySize = mutate(this.maxBodySize, Config.MUTATION_RATE);
        child.maxBodySize = Math.max(Config.MIN_MAX_BODY_SIZE, Math.min(Config.MAX_MAX_BODY_SIZE, child.maxBodySize));
        
        // Наследуем массу
        double childMass = this.mass * Config.CHILD_MASS_RATIO;
        child.mass = childMass;
        child.energy = child.maxEnergy * 0.7;
        
        // ===== НАСЛЕДУЕМ ЦВЕТ ХВОСТА С МУТАЦИЯМИ =====
        child.inheritTailColors(this);
        
        // Копируем нейросеть с мутацией
        child.brain = (BackpropNetwork) this.brain.copy();
        child.brain.mutate(Config.NEURAL_MUTATION_RATE);
        child.generation = this.generation + 1;
        child.birthTick = System.currentTimeMillis();
        
        // Обновляем цвет потомка
        child.updateColor();
        
        // Родитель теряет массу и размер
        this.mass *= Config.PARENT_MASS_LOSS_RATIO;
        this.energy = Math.min(this.energy, this.maxEnergy);
        this.bodySize *= Config.PARENT_SIZE_LOSS;
        this.bodySize = Math.max(Config.MIN_BODY_SIZE, this.bodySize);
        
        return child;
    }
    
    private double mutate(double value, double rate) {
        double mutation = 1 + (RANDOM.nextDouble() - 0.5) * rate * 2;
        return Math.max(0.01, value * mutation);
    }
    
public void update(ToroidalWorld world, List<Particle> all, List<Food> foods) {
    reusablePoint.setLocation((int)x, (int)y);
    positionHistory.add(0, reusablePoint);
    if (positionHistory.size() > MAX_HISTORY) {
        positionHistory.remove(positionHistory.size() - 1);
    }
    
    // ===== ШЛЕЙФ =====
    // Добавляем точку
    trailHistory.add(0, new Point((int)x, (int)y));
    trailTimestamps.add(0, System.currentTimeMillis());
    
    // Удаляем старые точки по времени
    long currentTime = System.currentTimeMillis();
    while (!trailTimestamps.isEmpty() && 
           currentTime - trailTimestamps.get(trailTimestamps.size() - 1) > Config.TRAIL_MAX_LENGTH * 16) {
        trailTimestamps.remove(trailTimestamps.size() - 1);
        trailHistory.remove(trailHistory.size() - 1);
    }
    
    // Ограничиваем размер шлейфа (удаляем с конца)
    while (trailHistory.size() > Config.TRAIL_MAX_LENGTH) {
        trailHistory.remove(trailHistory.size() - 1);
        trailTimestamps.remove(trailTimestamps.size() - 1);
    }
    
    // ===== ВАЖНО: синхронизируем размеры =====
    while (trailHistory.size() > trailTimestamps.size()) {
        trailHistory.remove(trailHistory.size() - 1);
    }
    while (trailTimestamps.size() > trailHistory.size()) {
        trailTimestamps.remove(trailTimestamps.size() - 1);
    }
    
    if (Math.abs(vx) > 0.1 || Math.abs(vy) > 0.1) {
        double targetAngle = Math.atan2(vy, vx);
        currentAngle += (targetAngle - currentAngle) * 0.15;
    }
    
    updateColor();
}
    
    // ===== ОТРИСОВКА =====
public void draw(Graphics2D g2) {
    double size = getBodySize();
    if (size < 8) size = 8;
    if (size > 50) size = 50;
    
    
  
// =============================================
// ===== ШЛЕЙФ (СЛЕД) =====
// =============================================

int trailCount = Math.min(trailHistory.size(), trailTimestamps.size());

for (int i = 0; i < trailCount; i++) {
    // ===== БЕЗОПАСНЫЙ ДОСТУП =====
    if (i >= trailHistory.size() || i >= trailTimestamps.size()) break;
    
    Point p = trailHistory.get(i);
    if (p == null) continue;
    
    long age = System.currentTimeMillis() - trailTimestamps.get(i);
    float alpha = 1.0f - (float)age / (Config.TRAIL_MAX_LENGTH * 16);
    if (alpha < 0.05f) continue;
    
    double trailPointSize = size * Config.TRAIL_MAX_SIZE_RATIO * (0.3 + 0.7 * (1.0 - (float)i / trailCount));
    if (trailPointSize < Config.TRAIL_MIN_SIZE) trailPointSize = Config.TRAIL_MIN_SIZE;
    
    Color trailColor = new Color(
        (int)r,
        (int)g,
        (int)b,
        (int)(alpha * 150)
    );
    g2.setColor(trailColor);
    g2.fillOval(
        (int)(p.x - trailPointSize/2),
        (int)(p.y - trailPointSize/2),
        (int)trailPointSize,
        (int)trailPointSize
    );
}
    // =============================================
    // ===== ХВОСТ =====
    // =============================================
    
    int tailLength = Math.min(positionHistory.size(), 15);
    for (int t = 1; t < tailLength; t++) {
        int index = t * 2;
        if (index >= positionHistory.size()) break;
        
        Point p = positionHistory.get(index);
        if (p == null) break;
        
        double tx = p.x;
        double ty = p.y;
        
        double ts = size * (1.0 - (double)t / tailLength * 0.7);
        if (ts < 2) ts = 2;
        
        float alpha = 1.0f - (float)t / tailLength * 0.5f;
        Color tailSegColor = new Color(
            (int)r,
            (int)g,
            (int)b,
            (int)(alpha * 180)
        );
        g2.setColor(tailSegColor);
        g2.fillOval((int)(tx - ts/2), (int)(ty - ts/2), (int)ts, (int)ts);
    }
    
    // =============================================
    // ===== ЛАПКИ =====
    // =============================================
    
    float speedScale = (float) (maxSpeed / 6.0);
    float radiusScale = (float) (visionRange / 200.0);
    
    // ===== ЦВЕТ ЛАПОК =====
    Color legColor;
    if (spawnedInCenter) {
        // Рожденные в центре (спавн) — белые лапки
        legColor = new Color(200, 200, 200, 200);
    } else {
        // Рожденные от родителя (деление) — цвет от поколения
        int gen = getGeneration();
        float hue = (gen * 0.07f + 0.5f) % 1.0f;
        float saturation = 0.7f;
        float brightness = 0.8f;
        Color tempColor = Color.getHSBColor(hue, saturation, brightness);
        legColor = new Color(tempColor.getRed(), tempColor.getGreen(), tempColor.getBlue(), 200);
    }
    g2.setColor(legColor);
    
    int legSize = (int) (4 + (6 * radiusScale));
    legSize = Math.min(legSize, 12);
    
    double offsetX = Math.cos(currentAngle) * size * 0.3;
    double offsetY = Math.sin(currentAngle) * size * 0.3;
    
    double leftX = -Math.sin(currentAngle) * size * 0.3;
    double leftY = Math.cos(currentAngle) * size * 0.3;
    
    double rightX = Math.sin(currentAngle) * size * 0.3;
    double rightY = -Math.cos(currentAngle) * size * 0.3;
    
    g2.fillOval(
        (int)(x + offsetX + leftX - legSize/2),
        (int)(y + offsetY + leftY - legSize/2),
        legSize, legSize
    );
    g2.fillOval(
        (int)(x + offsetX + rightX - legSize/2),
        (int)(y + offsetY + rightY - legSize/2),
        legSize, legSize
    );
    
    // =============================================
    // ===== ТЕЛО =====
    // =============================================
    
    Color bodyColor;
    if (spawnedInCenter) {
        // Рожденные в центре (спавн) — белое тело
        bodyColor = new Color(220, 220, 220, 255);
    } else {
        // Рожденные от родителя (деление) — цвет от генов
        bodyColor = new Color((int)r, (int)g, (int)b, 255);
    }
    g2.setColor(bodyColor);
    g2.fillOval((int)(x - size/2), (int)(y - size/2), (int)size, (int)size);
    
    // =============================================
    // ===== РОГ =====
    // =============================================
    
    if (aggression > 0.99) {
        int hornLen = (int) (3 + (aggression - 0.99) * 200);
        hornLen = Math.min(hornLen, 15);
        g2.setColor(Color.WHITE);
        int[] xp = {
            (int)(x - size/8 + Math.cos(currentAngle) * size * 0.2),
            (int)(x + size/8 + Math.cos(currentAngle) * size * 0.2),
            (int)(x + Math.cos(currentAngle) * (size/2 + hornLen))
        };
        int[] yp = {
            (int)(y - size/8 + Math.sin(currentAngle) * size * 0.2),
            (int)(y + size/8 + Math.sin(currentAngle) * size * 0.2),
            (int)(y + Math.sin(currentAngle) * (size/2 + hornLen))
        };
        g2.fillPolygon(xp, yp, 3);
    }
    
    // =============================================
    // ===== ОТОБРАЖЕНИЕ ЭНЕРГИИ =====
    // =============================================
    
    String energyText = String.format("%.0f/%.0f", energy, mass);
    g2.setColor(Color.WHITE);
    g2.setFont(new Font("Monospaced", Font.BOLD, 4));
    FontMetrics fm = g2.getFontMetrics();
    int textWidth = fm.stringWidth(energyText);
    int textX = (int)(x - textWidth / 2);
    int textY = (int)(y - size/2 - 4);
    g2.drawString(energyText, textX, textY);
}
    
    @Override
    public String toString() {
        return String.format("Particle[mass=%.1f, size=%.1f, energy=%.1f, gen=%d, aggr=%.2f, eaten=%d]",
            mass, bodySize, energy, generation, aggression, eatenCount);
    }
    
    public boolean isSexuallyMature() {
        return bodySize > maxBodySize * Config.SEXUAL_SIZE_THRESHOLD;
    }
    // Добавляем собранную энергию
public void addCollectedEnergy(double energy) {
    this.totalEnergyCollected += energy;
    this.totalFoodEaten += 1;
}

// Увеличиваем время жизни (вызывается каждый тик)
public void addLifetime() {
    this.lifetime += 1;
}

// Вычисляем продуктивность
public double getFitness() {
    if (lifetime < 1) return 0;
    
    // ===== ОТБОР ПО ЭФФЕКТИВНОСТИ СБОРА ЕДЫ =====
    // Сколько еды съела за тик жизни
    double foodEfficiency = totalFoodEaten / lifetime;
    
    // Бонус за общее количество съеденной еды
    double foodBonus = totalFoodEaten * 1.5;
    
    // Штраф за долгую жизнь (чтобы не жили вечно)
    double lifetimePenalty = lifetime * 0.001;
    
    return foodEfficiency * 10 + foodBonus - lifetimePenalty;
}
public int getHistorySize() {
    return positionHistory.size();
}
public void setSpawnedInCenter(boolean val) {
    this.spawnedInCenter = val;
}

public boolean isSpawnedInCenter() {
    return spawnedInCenter;
}
}