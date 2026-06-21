package neuro.galaxy.core;

/**
 * Глобальные настройки симуляции
 * Все параметры в одном месте для удобной настройки
 */
public class Config {
    
    // =====================================================
    // ===== 1. МИР =====
    // =====================================================
    
    /** Радиус мира (круг) */
    public static final double WORLD_RADIUS = 500.0;
    
    
    // =====================================================
    // ===== 2. ПОПУЛЯЦИЯ =====
    // =====================================================
    
    /** Начальное количество частиц */
    public static final int INITIAL_POPULATION = 100;
    
    /** Максимальное количество частиц в мире */
    public static final int MAX_PARTICLES = 600;
    
    /** Минимальное количество особей (при падении ниже - спавнятся новые) */
    public static final int MIN_PARTICLES = 20;
    
    /** Количество частиц, создаваемых при пополнении */
    public static final int SPAWN_PARTICLES_COUNT = 1;  // случайное чило появления от до умноженого на 2
    
    // =====================================================
    // ===== 3. ЕДА =====
    // =====================================================
    
    /** Максимальное количество еды на карте */
    public static final int MAX_FOOD = 300;
    
    /** Частота спавна еды (каждые N тиков) */
    public static final int FOOD_SPAWN_INTERVAL = 25;
    
    /** Минимальная масса еды */
    public static final double FOOD_MIN_MASS = 1.0;
    
    /** Максимальная масса еды */
    public static final double FOOD_MAX_MASS = 5.0;
    
    /** Радиус спавна еды (0-1, где 1 = вся карта) */
    public static final double FOOD_SPAWN_RADIUS_RATIO = 0.85;
    
    /** Процент массы клетки, превращающийся в еду при смерти */
    public static final double DEATH_FOOD_RATIO = 0.5;  // 20%
    
    
    // =====================================================
    // ===== 4. ФИЗИКА =====
    // =====================================================
    
    /** Шаг времени симуляции */
    public static final double DT = 0.05;
    
    /** Трение (0.98 = замедление) */
    public static final double FRICTION = 0.98;
    //мозги
    public static final int ELITE_POOL_SIZE = 5;  // Сколько лучших мозгов хранить
    public static final double ELITE_SPAWN_CHANCE = 0.8;  // Шанс спавна с элитным мозгом
    /** Скорость поворота частицы (чем больше, тем быстрее поворот) */
    public static final double TURN_SPEED = 10.0;  // ← НОВАЯ ПЕРЕМЕННАЯ
    
   
    // =====================================================
   // ===== 14. ШЛЕЙФ (СЛЕД) =====
    // =====================================================
/** Максимальная длина шлейфа в тиках (сколько тиков хранится след) */
public static final int TRAIL_MAX_LENGTH = 60;  // 60 тиков = ~1 секунда при 60 FPS

/** Минимальный размер точки шлейфа */
public static final double TRAIL_MIN_SIZE = 1.0;

/** Максимальный размер точки шлейфа (в процентах от размера частицы) */
public static final double TRAIL_MAX_SIZE_RATIO = 0.4;
    
    // =====================================================
    // ===== 5. ЭНЕРГИЯ =====
    // =====================================================
    
    /** Регенерация энергии за тик */
    public static final double ENERGY_REGEN = -0.2;
    
    /** Стоимость движения за единицу скорости */
    public static final double ENERGY_MOVE_COST = 0.7;
    
    /** Максимальная энергия = масса * множитель */
    public static final double ENERGY_MASS_MULTIPLIER = 7.0;
    
    /** Процент энергии при рождении (0-1) */
    public static final double ENERGY_BIRTH_PERCENT = 0.2;
    
    /** Минимальная максимальная энергия (ген) */
    public static final double MIN_MAX_ENERGY = 10.0;

    /** Максимальная максимальная энергия (ген) */
    public static final double MAX_MAX_ENERGY = 100.0;
    
    // =====================================================
    // ===== 6. РАЗМЕР И РОСТ =====
    // =====================================================
    
    /** Минимальный размер при рождении */
    public static final double MIN_BODY_SIZE = 5.0;
    
    /** Максимальный размер при рождении */
    public static final double MAX_BODY_SIZE = 8.0;
    
    /** Минимальный максимальный размер (генетический предел) */
    public static final double MIN_MAX_BODY_SIZE = 15.0;
    
    /** Максимальный максимальный размер (генетический предел) */
    public static final double MAX_MAX_BODY_SIZE = 50.0;
    
    /** Множитель роста от еды */
    public static final double GROWTH_FOOD_MULTIPLIER = 0.4;
    
    /** Множитель роста от поглощения частицы */
    public static final double GROWTH_EAT_MULTIPLIER = 0.09;
    
    /** Уменьшение родителя после деления */
    public static final double PARENT_SIZE_LOSS = 0.7;
    
    
    // =====================================================
    // ===== 7. ПОГЛОЩЕНИЕ =====
    // =====================================================
    
    /** Минимальное соотношение масс для поглощения (кто больше) */
    public static final double EAT_MASS_RATIO = 1.3;
    
    /** Минимальная агрессия для поглощения */
    public static final double EAT_MIN_AGGRESSION = 0.2;
    
    /** Сколько массы получает победитель при поглощении */
    public static final double EAT_MASS_GAIN_RATIO = 0.5;
    
    /** Сколько энергии получает победитель при поглощении */
    public static final double EAT_ENERGY_GAIN_RATIO = 0.3;
    
    
    // =====================================================
    // ===== 8. РАЗМНОЖЕНИЕ (ДЕЛЕНИЕ) =====
    // =====================================================
    
    /** Масса, при которой частица может делиться */
    public static final double DIVISION_MASS_THRESHOLD = 15.0;
    
    /** Минимальное количество съеденных частиц для деления */
    public static final int DIVISION_MIN_EATEN = 2;
    
    /** Минимальная энергия для деления (в процентах от максимума) */
    public static final double DIVISION_MIN_ENERGY_RATIO = 0.3;
    
    /** Процент от максимального размера для деления */
    public static final double DIVISION_SIZE_THRESHOLD = 0.3;
    
    /** Доля массы, которую получает потомок при делении */
    public static final double CHILD_MASS_RATIO = 0.35;
    
    /** Доля массы, которую теряет родитель при делении */
    public static final double PARENT_MASS_LOSS_RATIO = 0.65;
    
    
    // =====================================================
    // ===== 9. ПОЛОВОЕ РАЗМНОЖЕНИЕ =====
    // =====================================================
    
    /** Процент от максимального размера для полового размножения */
    public static final double SEXUAL_SIZE_THRESHOLD = 0.3;
    
    /** Процент энергии для полового размножения (от суммы максимумов) */
    public static final double SEXUAL_ENERGY_THRESHOLD = 0.3;
    
    /** Коэффициент родства (разница поколений) */
    public static final int MAX_RELATED_GENERATIONS = 2;
    
    /** Порог схожести ДНК для определения родства */
    public static final double DNA_SIMILARITY_THRESHOLD = 0.8;
    
    
    // =====================================================
    // ===== 10. ГЕНЕТИКА (мутации и наследование) =====
    // =====================================================
    
    /** Скорость мутации генов при делении (0-1) */
    public static final double MUTATION_RATE = 0.15;
    
    /** Скорость мутации нейросети (0-1) */
    public static final double NEURAL_MUTATION_RATE = 0.1;
    
    /** Максимальное значение скорости */
    public static final double MAX_SPEED_LIMIT = 10.0;
    
    /** Минимальное значение скорости */
    public static final double MIN_SPEED_LIMIT = 0.5;
    
    /** Максимальное значение ускорения */
    public static final double MAX_ACCELERATION_LIMIT = 5.0;
    
    /** Минимальное значение ускорения */
    public static final double MIN_ACCELERATION_LIMIT = 0.1;
    
    /** Максимальное значение эффективности энергии */
    public static final double MAX_ENERGY_EFFICIENCY_LIMIT = 3.0;
    
    /** Минимальное значение эффективности энергии */
    public static final double MIN_ENERGY_EFFICIENCY_LIMIT = 0.5;
    
    /** Максимальная агрессия */
    public static final double MAX_AGGRESSION_LIMIT = 1.0;
    
    /** Минимальная агрессия */
    public static final double MIN_AGGRESSION_LIMIT = 0.0;
    
    /** Максимальная дальность зрения */
    public static final double MAX_VISION_RANGE_LIMIT = 500.0;
    
    /** Минимальная дальность зрения */
    public static final double MIN_VISION_RANGE_LIMIT = 10.0;
    
    /** Максимальная стоимость энергии */
    public static final double MAX_ENERGY_COST_LIMIT = 0.5;
    
    /** Минимальная стоимость энергии */
    public static final double MIN_ENERGY_COST_LIMIT = 0.001;
    
    /** Максимальная скорость роста */
    public static final double MAX_GROWTH_RATE_LIMIT = 1.0;
    
    /** Минимальная скорость роста */
    public static final double MIN_GROWTH_RATE_LIMIT = 0.01;
    
    
    // =====================================================
    // ===== 11. НАГРАДЫ (для обучения нейросети) =====
    // =====================================================
    
    /** Награда за съеденную еду (за единицу массы) */
    public static final double REWARD_FOOD_PER_MASS = 3.0;
    
    /** Награда за поглощение частицы (за единицу массы) */
    public static final double REWARD_EAT_PER_MASS = 5.0;
    
    /** Бонус за поглощение частицы */
    public static final double REWARD_EAT_BONUS = 2.0;
    
    /** Награда за деление */
    public static final double REWARD_DIVISION = 15.0;
    
    /** Награда за половое размножение */
    public static final double REWARD_SEXUAL = 10.0;
    
    
    // =====================================================
    // ===== 12. НЕЙРОСЕТЬ =====
    // =====================================================
    
    /** Количество входных нейронов */
    public static final int NETWORK_INPUT_SIZE = 8;
    
    /** Количество нейронов в скрытом слое */
    public static final int NETWORK_HIDDEN_SIZE = 21;
    
    /** Количество выходных нейронов */
    public static final int NETWORK_OUTPUT_SIZE = 4;
    
    /** Скорость обучения нейросети */
    public static final double NETWORK_LEARNING_RATE = 0.5;
    
    /** Базовая скорость обучения */
    public static final double NETWORK_BASE_LEARNING_RATE = 0.02;

    /** Минимальная скорость обучения (чтобы не остановилась) */
    public static final double NETWORK_MIN_LEARNING_RATE = 0.002;

    /** Период обновления уверенности (сколько действий учитывается) */
    public static final int CONFIDENCE_WINDOW = 100;
    
    // =====================================================
    // ===== 13. СТАРТОВЫЕ ЗНАЧЕНИЯ ГЕНОВ =====
    // =====================================================
    
    /** Начальная скорость */
    public static final double DEFAULT_MAX_SPEED = 8.0;
    
    /** Начальное ускорение */
    public static final double DEFAULT_ACCELERATION = 1.0;
    
    /** Начальная эффективность энергии */
    public static final double DEFAULT_ENERGY_EFFICIENCY = 1.0;
    
    /** Начальная агрессия */
    public static final double DEFAULT_AGGRESSION = 0.0;
    
    /** Начальная дальность зрения */
    public static final double DEFAULT_VISION_RANGE = 150.0;
    
    /** Начальная скорость роста */
    public static final double DEFAULT_GROWTH_RATE = 0.3;
    
    /** Начальная стоимость энергии */
    public static final double DEFAULT_ENERGY_COST = 0.05;
}