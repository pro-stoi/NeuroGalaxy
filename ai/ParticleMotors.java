package neuro.galaxy.ai;

import neuro.galaxy.core.Particle;
import java.util.Map;
import neuro.galaxy.core.Config;

public class ParticleMotors {
    
public static void apply(Particle p, Map<String, Double> actions, double dt) {
    // Получаем значения
    double forward = actions.getOrDefault("forward", 0.0);
    double backward = actions.getOrDefault("backward", 0.0);
    double left = actions.getOrDefault("left", 0.0);
    double right = actions.getOrDefault("right", 0.0);
    
     
    // ===== ВЫЧИСЛЯЕМ ДВИЖЕНИЕ =====
    // Если forward > backward - едем вперед, иначе назад
    double move = forward - backward;
    // Если right > left - поворачиваем направо, иначе налево
    double turn = right - left;
    
    // Ограничиваем значения
    move = Math.max(-1, Math.min(1, move));
    turn = Math.max(-1, Math.min(1, turn));
    
    // ===== ПОВОРОТ =====
    // Поворачиваем только если разница значительная
    if (Math.abs(turn) > 0.01) {
        // Скорость поворота зависит от величины turn
        double turnSpeed = turn * Config.TURN_SPEED * dt;  //  - скорость поворота
        p.angle += turnSpeed;
        
        // Нормализуем угол
        while (p.angle > Math.PI) p.angle -= 2 * Math.PI;
        while (p.angle < -Math.PI) p.angle += 2 * Math.PI;
    }
    
    // ===== ДВИЖЕНИЕ ВПЕРЕД/НАЗАД =====
    if (Math.abs(move) > 0.01) {
        // Движемся в направлении угла
        double speed = move * p.getMaxSpeed() * 0.5;
        p.vx += Math.cos(p.angle) * speed * dt * 2;
        p.vy += Math.sin(p.angle) * speed * dt * 2;
    } else {
        // Торможение
        p.vx *= 0.95;
        p.vy *= 0.95;
    }
    
    // ===== ЭНЕРГИЯ =====
    double moveCost = Math.abs(move) * Config.ENERGY_MOVE_COST * p.getEnergyCost() * dt * 0.5;
    p.setEnergy(p.getEnergy() - moveCost);
}
}