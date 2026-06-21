package neuro.galaxy.ai;

import java.util.*;
import neuro.galaxy.core.Config;
import static neuro.galaxy.core.Config.*;


public class BackpropNetwork {
    
    private static final Random RANDOM = new Random();
    
    // Размеры сети
    private static final int INPUT_SIZE = NETWORK_INPUT_SIZE;
    private static final int HIDDEN_SIZE = NETWORK_HIDDEN_SIZE;
    private static final int OUTPUT_SIZE = NETWORK_OUTPUT_SIZE;
    // ===== ДЛЯ АДАПТИВНОГО ОБУЧЕНИЯ =====
    private double baseLearningRate;
    private double minLearningRate;
    private double successCount = 0;
    private double totalActions = 0;
    private double confidence = 0;
    // Веса и смещения
    private double[][] weightsInputHidden;
    private double[][] weightsHiddenOutput;
    private double[] hiddenBias;
    private double[] outputBias;
    
    // Параметры обучения
    private double learningRate = 0.02;
    private double weightDecay = 0.00001;
    private double gradientClip = 1.0;
    
    // Для сглаживания наград (EMA)
    private double rewardMean = 0;
    private double rewardStd = 1;
    private final double EMA_ALPHA = 0.01;
    
    // ===== ПЕРЕИСПОЛЬЗУЕМЫЕ МАССИВЫ (НЕ СОЗДАЮТСЯ КАЖДЫЙ ТИК) =====
    private double[] reusableInput;
    private double[] reusableHidden;
    private double[] reusableOutput;
    private double[] reusableOutputErrors;
    private double[] reusableHiddenErrors;
    private double[] reusableOutputs;  // для вероятностей
    
    // Для хранения последних значений
    private transient double[] lastInput;
    private transient double[] lastHidden;
    private transient double[] lastOutput;
    private transient Map<String, Double> lastActionsMap;
     // ===== ПЕРЕИСПОЛЬЗУЕМЫЕ ОБЪЕКТЫ =====
    private double[] reusableInputs = new double[INPUT_SIZE];
    private Map<String, Double> reusableActions = new LinkedHashMap<>();
    // ===== КОНСТРУКТОР =====
    
    public BackpropNetwork() {
        weightsInputHidden = new double[INPUT_SIZE][HIDDEN_SIZE];
        weightsHiddenOutput = new double[HIDDEN_SIZE][OUTPUT_SIZE];
        hiddenBias = new double[HIDDEN_SIZE];
        outputBias = new double[OUTPUT_SIZE];
        
        // ===== ИНИЦИАЛИЗИРУЕМ ПЕРЕИСПОЛЬЗУЕМЫЕ МАССИВЫ (1 РАЗ) =====
        reusableInput = new double[INPUT_SIZE];
        reusableHidden = new double[HIDDEN_SIZE];
        reusableOutput = new double[OUTPUT_SIZE];
        reusableOutputErrors = new double[OUTPUT_SIZE];
        reusableHiddenErrors = new double[HIDDEN_SIZE];
        reusableOutputs = new double[OUTPUT_SIZE];
        
        this.baseLearningRate = Config.NETWORK_BASE_LEARNING_RATE;
        this.minLearningRate = Config.NETWORK_MIN_LEARNING_RATE;
        this.learningRate = baseLearningRate;
        initializeWeights();
    }
    
    private void initializeWeights() {
        double inputInit = Math.sqrt(2.0 / INPUT_SIZE);
        double hiddenInit = Math.sqrt(2.0 / HIDDEN_SIZE);
        
        for (int i = 0; i < INPUT_SIZE; i++) {
            for (int j = 0; j < HIDDEN_SIZE; j++) {
                weightsInputHidden[i][j] = (RANDOM.nextDouble() - 0.5) * 2 * inputInit;
            }
        }
        for (int i = 0; i < HIDDEN_SIZE; i++) {
            for (int j = 0; j < OUTPUT_SIZE; j++) {
                weightsHiddenOutput[i][j] = (RANDOM.nextDouble() - 0.5) * 2 * hiddenInit;
            }
        }
        for (int i = 0; i < HIDDEN_SIZE; i++) {
            hiddenBias[i] = (RANDOM.nextDouble() - 0.5) * 0.1;
        }
        for (int i = 0; i < OUTPUT_SIZE; i++) {
            outputBias[i] = (RANDOM.nextDouble() - 0.5) * 0.1;
        }
    }
    
    // ===== АКТИВАЦИОННЫЕ ФУНКЦИИ =====
    
    private double sigmoid(double x) {
        if (x > 30) x = 30;
        if (x < -30) x = -30;
        return 1.0 / (1.0 + Math.exp(-x));
    }
    
    private double sigmoidDerivative(double x) {
        return x * (1 - x);
    }
    
    // ===== ПРЯМОЙ ПРОХОД (БЕЗ СОЗДАНИЯ НОВЫХ МАССИВОВ) =====
    
    private double[] forward(double[] inputs) {
        
        
        // Копируем входные данные в переиспользуемый массив
        System.arraycopy(inputs, 0, reusableInput, 0, INPUT_SIZE);
        lastInput = reusableInput;
        
        // Скрытый слой
        for (int j = 0; j < HIDDEN_SIZE; j++) {
            double sum = hiddenBias[j];
            for (int i = 0; i < INPUT_SIZE; i++) {
                sum += reusableInput[i] * weightsInputHidden[i][j];
            }
            reusableHidden[j] = sigmoid(sum);
        }
        lastHidden = reusableHidden;
        
        // Выходной слой
        for (int j = 0; j < OUTPUT_SIZE; j++) {
            double sum = outputBias[j];
            for (int i = 0; i < HIDDEN_SIZE; i++) {
                sum += reusableHidden[i] * weightsHiddenOutput[i][j];
            }
            reusableOutput[j] = sigmoid(sum);
        }
        lastOutput = reusableOutput;
        
        // Нормализация (предотвращает насыщение)
        for (int i = 0; i < lastOutput.length; i++) {
            if (lastOutput[i] > 0.95) {
                lastOutput[i] = 0.95;
            } else if (lastOutput[i] < 0.05) {
                lastOutput[i] = 0.05;
            }
        }
        
        return lastOutput;
    }
    
    // ===== ПРЕОБРАЗОВАНИЯ =====
    
    private Map<String, Double> outputsToActions(double[] outputs) {
        Map<String, Double> actions = new LinkedHashMap<>();
        actions.put("forward", outputs[0]);
        actions.put("backward", outputs[1]);
        actions.put("left", outputs[2]);
        actions.put("right", outputs[3]);
        return actions;
    }
    
    // ===== ОБРАТНОЕ РАСПРОСТРАНЕНИЕ (БЕЗ СОЗДАНИЯ НОВЫХ МАССИВОВ) =====
    
    private void backpropagatePolicyGradient(double reward, Map<String, Double> lastActions) {
        if (lastOutput == null) return;
        
        // ===== 1. НОРМАЛИЗАЦИЯ НАГРАДЫ =====
        double normalizedReward = Math.tanh(reward / 10.0);
        
        rewardMean = rewardMean * (1 - EMA_ALPHA) + normalizedReward * EMA_ALPHA;
        rewardStd = rewardStd * (1 - EMA_ALPHA) + Math.abs(normalizedReward - rewardMean) * EMA_ALPHA;
        if (rewardStd < 0.01) rewardStd = 0.01;
        
        double zScoreReward = (normalizedReward - rewardMean) / rewardStd;
        zScoreReward = Math.max(-2.0, Math.min(2.0, zScoreReward));
        
        // ===== 2. ВЫЧИСЛЯЕМ ВЕРОЯТНОСТИ (переиспользуем массив) =====
        double[] outputs = reusableOutputs;
        double sum = 0;
        for (int i = 0; i < OUTPUT_SIZE; i++) {
            outputs[i] = lastOutput[i];
            sum += outputs[i];
        }
        for (int i = 0; i < OUTPUT_SIZE; i++) {
            outputs[i] /= sum;
        }
        
        // ===== 3. ОПРЕДЕЛЯЕМ ВЫБРАННОЕ ДЕЙСТВИЕ =====
        String[] actionNames = {"forward", "backward", "left", "right"};
        int chosenIndex = 0;
        double maxProb = -1;
        for (int i = 0; i < actionNames.length; i++) {
            double prob = lastActions.getOrDefault(actionNames[i], 0.0);
            if (prob > maxProb) {
                maxProb = prob;
                chosenIndex = i;
            }
        }
        
        // ===== 4. ВЫЧИСЛЯЕМ ГРАДИЕНТЫ (переиспользуем массив) =====
        double[] outputErrors = reusableOutputErrors;
        double entropyBonus = 0.01;
        
        for (int i = 0; i < OUTPUT_SIZE; i++) {
            double prob = outputs[i];
            
            double pgGradient;
            if (i == chosenIndex) {
                pgGradient = zScoreReward * (1 - prob);
            } else {
                pgGradient = -zScoreReward * prob;
            }
            
            double entropyGradient = entropyBonus * (1 - prob);
            outputErrors[i] = pgGradient + entropyGradient;
            outputErrors[i] *= sigmoidDerivative(lastOutput[i]);
            outputErrors[i] *= 0.05;
            
            if (Double.isNaN(outputErrors[i]) || Double.isInfinite(outputErrors[i])) {
                outputErrors[i] = 0;
            }
        }
        
        // ===== 5. ОБНОВЛЕНИЕ ВЕСОВ ВЫХОДНОГО СЛОЯ =====
        for (int i = 0; i < HIDDEN_SIZE; i++) {
            for (int j = 0; j < OUTPUT_SIZE; j++) {
                double gradient = outputErrors[j] * lastHidden[i];
                gradient = Math.max(-gradientClip, Math.min(gradientClip, gradient));
                
                double delta = learningRate * gradient;
                weightsHiddenOutput[i][j] = weightsHiddenOutput[i][j] * (1 - weightDecay) + delta;
                weightsHiddenOutput[i][j] = Math.max(-2, Math.min(2, weightsHiddenOutput[i][j]));
                if (Double.isNaN(weightsHiddenOutput[i][j])) weightsHiddenOutput[i][j] = 0;
            }
        }
        
        // Обновление смещений выходного слоя
        for (int j = 0; j < OUTPUT_SIZE; j++) {
            double delta = learningRate * outputErrors[j];
            delta = Math.max(-gradientClip, Math.min(gradientClip, delta));
            outputBias[j] = outputBias[j] * (1 - weightDecay) + delta;
            outputBias[j] = Math.max(-2, Math.min(2, outputBias[j]));
            if (Double.isNaN(outputBias[j])) outputBias[j] = 0;
        }
        
        // ===== 6. ВЫЧИСЛЯЕМ ОШИБКИ СКРЫТОГО СЛОЯ (переиспользуем массив) =====
        double[] hiddenErrors = reusableHiddenErrors;
        for (int i = 0; i < HIDDEN_SIZE; i++) {
            double error = 0;
            for (int j = 0; j < OUTPUT_SIZE; j++) {
                error += outputErrors[j] * weightsHiddenOutput[i][j];
            }
            hiddenErrors[i] = error * sigmoidDerivative(lastHidden[i]);
            if (Double.isNaN(hiddenErrors[i])) hiddenErrors[i] = 0;
        }
        
        // ===== 7. ОБНОВЛЕНИЕ ВЕСОВ ВХОДНОГО СЛОЯ =====
        for (int i = 0; i < INPUT_SIZE; i++) {
            for (int j = 0; j < HIDDEN_SIZE; j++) {
                double gradient = hiddenErrors[j] * lastInput[i];
                gradient = Math.max(-gradientClip, Math.min(gradientClip, gradient));
                
                double delta = learningRate * gradient;
                weightsInputHidden[i][j] = weightsInputHidden[i][j] * (1 - weightDecay) + delta;
                weightsInputHidden[i][j] = Math.max(-2, Math.min(2, weightsInputHidden[i][j]));
                if (Double.isNaN(weightsInputHidden[i][j])) weightsInputHidden[i][j] = 0;
            }
        }
        
        // Обновление смещений скрытого слоя
        for (int j = 0; j < HIDDEN_SIZE; j++) {
            double delta = learningRate * hiddenErrors[j];
            delta = Math.max(-gradientClip, Math.min(gradientClip, delta));
            hiddenBias[j] = hiddenBias[j] * (1 - weightDecay) + delta;
            hiddenBias[j] = Math.max(-2, Math.min(2, hiddenBias[j]));
            if (Double.isNaN(hiddenBias[j])) hiddenBias[j] = 0;
        }
        
        // ===== 8. РЕГУЛЯРИЗАЦИЯ ВЕСОВ =====
        applyWeightRegularization();
    }
    
    private void applyWeightRegularization() {
        for (int i = 0; i < INPUT_SIZE; i++) {
            for (int j = 0; j < HIDDEN_SIZE; j++) {
                weightsInputHidden[i][j] *= (1 - weightDecay * 0.1);
            }
        }
        for (int i = 0; i < HIDDEN_SIZE; i++) {
            for (int j = 0; j < OUTPUT_SIZE; j++) {
                weightsHiddenOutput[i][j] *= (1 - weightDecay * 0.1);
            }
        }
    }
    
    // ===== ОСНОВНЫЕ МЕТОДЫ =====
    
  public Map<String, Double> think(Map<String, Double> sensors) {
    reusableInputs[0] = sensors.getOrDefault("enemy_distance", 0.0);
    reusableInputs[1] = sensors.getOrDefault("enemy_angle", 0.0);
    reusableInputs[2] = sensors.getOrDefault("enemy_mass", 0.0);
    reusableInputs[3] = sensors.getOrDefault("food_distance", 0.0);
    reusableInputs[4] = sensors.getOrDefault("food_angle", 0.0);
    reusableInputs[5] = sensors.getOrDefault("food_mass", 0.0);
    reusableInputs[6] = sensors.getOrDefault("my_mass", 0.0);
    reusableInputs[7] = sensors.getOrDefault("energy", 0.0);
    
    for (int i = 0; i < INPUT_SIZE; i++) {
        if (Double.isNaN(reusableInputs[i])) reusableInputs[i] = 0;
    }
    
    double[] outputs = forward(reusableInputs);
    
    reusableActions.clear();
    reusableActions.put("forward", outputs[0]);
    reusableActions.put("backward", outputs[1]);
    reusableActions.put("left", outputs[2]);
    reusableActions.put("right", outputs[3]);
    
    lastActionsMap = reusableActions;
    return lastActionsMap;
}
    
    public void train(Map<String, Double> lastSensors, Map<String, Double> lastActions, double reward) {
        if (lastSensors == null || lastActions == null) return;
         // ===== ОБНОВЛЯЕМ УВЕРЕННОСТЬ =====
        updateConfidence(reward);
        double[] inputs = new double[INPUT_SIZE];
        inputs[0] = lastSensors.getOrDefault("enemy_distance", 0.0);
        inputs[1] = lastSensors.getOrDefault("enemy_angle", 0.0);
        inputs[2] = lastSensors.getOrDefault("enemy_mass", 0.0);
        inputs[3] = lastSensors.getOrDefault("food_distance", 0.0);
        inputs[4] = lastSensors.getOrDefault("food_angle", 0.0);
        inputs[5] = lastSensors.getOrDefault("food_mass", 0.0);
        inputs[6] = lastSensors.getOrDefault("my_mass", 0.0);
        inputs[7] = lastSensors.getOrDefault("energy", 0.0);
        
        for (int i = 0; i < INPUT_SIZE; i++) {
            if (Double.isNaN(inputs[i])) inputs[i] = 0;
        }
        
        forward(inputs);
        backpropagatePolicyGradient(reward, lastActions);
    }
    
    // ===== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ =====
    
    public BackpropNetwork copy() {
        BackpropNetwork copy = new BackpropNetwork();
        for (int i = 0; i < INPUT_SIZE; i++) {
            System.arraycopy(weightsInputHidden[i], 0, copy.weightsInputHidden[i], 0, HIDDEN_SIZE);
        }
        for (int i = 0; i < HIDDEN_SIZE; i++) {
            System.arraycopy(weightsHiddenOutput[i], 0, copy.weightsHiddenOutput[i], 0, OUTPUT_SIZE);
        }
        System.arraycopy(hiddenBias, 0, copy.hiddenBias, 0, HIDDEN_SIZE);
        System.arraycopy(outputBias, 0, copy.outputBias, 0, OUTPUT_SIZE);
        return copy;
    }
    
    public void mutate(double rate) {
        for (int i = 0; i < INPUT_SIZE; i++) {
            for (int j = 0; j < HIDDEN_SIZE; j++) {
                if (RANDOM.nextDouble() < rate) {
                    weightsInputHidden[i][j] += (RANDOM.nextDouble() - 0.5) * 0.2;
                    weightsInputHidden[i][j] = Math.max(-2, Math.min(2, weightsInputHidden[i][j]));
                }
            }
        }
        for (int i = 0; i < HIDDEN_SIZE; i++) {
            for (int j = 0; j < OUTPUT_SIZE; j++) {
                if (RANDOM.nextDouble() < rate) {
                    weightsHiddenOutput[i][j] += (RANDOM.nextDouble() - 0.5) * 0.2;
                    weightsHiddenOutput[i][j] = Math.max(-2, Math.min(2, weightsHiddenOutput[i][j]));
                }
            }
        }
    }
    private void updateConfidence(double reward) {
    totalActions++;
    if (reward > 0.5) successCount++;
    
    if (totalActions > Config.CONFIDENCE_WINDOW) {
        confidence = successCount / totalActions;
        confidence = Math.max(0.1, Math.min(0.9, confidence));
        learningRate = baseLearningRate * (1.0 - confidence * 0.8);
        learningRate = Math.max(minLearningRate, learningRate);
        successCount = 0;
        totalActions = 0;
    }
}
}