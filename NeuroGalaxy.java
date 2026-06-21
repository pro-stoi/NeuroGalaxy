package neuro.galaxy;

import neuro.galaxy.core.ParticleWorld;
import neuro.galaxy.core.ParticleGenetics;
import neuro.galaxy.core.Config;
import neuro.galaxy.sound.SoundGenerator;
import javax.swing.*;
import java.util.Map;
import neuro.galaxy.core.Particle;
import neuro.galaxy.ui.Food;
import neuro.galaxy.ui.GalaxyUI;
import neuro.galaxy.ui.StatsWindow;

public class NeuroGalaxy {
    public static void main(String[] args) {
        ParticleWorld world = new ParticleWorld();
        ParticleGenetics.populate(world, Config.INITIAL_POPULATION);
        
        // ===== ЗАПУСКАЕМ КОСМИЧЕСКИЙ ЗВУК =====
        SoundGenerator sound = new SoundGenerator();
        sound.start();
        
        // Запускаем UI
        SwingUtilities.invokeLater(() -> {
            GalaxyUI ui = new GalaxyUI(world);
            ui.setVisible(true);
        });
        
        // Запускаем симуляцию с мониторингом
        new Thread(() -> {
            while (true) {
                long startTime = System.nanoTime();
                world.update();
                long updateTime = (System.nanoTime() - startTime) / 1_000_000;
                
                if (world.getTick() % 500 == 0) {
                    Runtime runtime = Runtime.getRuntime();
                    long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
                    
                    // ===== СЧИТАЕМ ВСЕ ОБЪЕКТЫ =====
                    int totalParticles = world.getParticles().size();
                    int aliveParticles = 0;
                    for (Particle p : world.getParticles()) {
                        if (p.isAlive()) aliveParticles++;
                    }
                    
                    int totalFood = world.getFoods().size();
                    int aliveFood = 0;
                    for (Food f : world.getFoods()) {
                        if (f.alive) aliveFood++;
                    }
                    
                    // ===== СЧИТАЕМ ЭЛИТНЫЙ ПУЛ =====
                    int eliteSize = world.getEliteSize();
                    
                    // ===== СЧИТАЕМ ХВОСТЫ ЧАСТИЦ =====
                    int totalHistoryPoints = 0;
                    for (Particle p : world.getParticles()) {
                        totalHistoryPoints += p.getHistorySize();
                    }
                    
                    System.out.printf("Tick: %d | Part: %d/%d | Food: %d/%d | Elite: %d | History: %d | Memory: %d MB | Update: %d ms%n",
                        world.getTick(),
                        aliveParticles,
                        totalParticles,
                        aliveFood,
                        totalFood,
                        eliteSize,
                        totalHistoryPoints,
                        usedMemory,
                        updateTime
                    );
                }
                
                try {
                    Thread.sleep(16);
                } catch (InterruptedException e) {
                    sound.stop();
                    break;
                }
            }
        }).start();
    }
}