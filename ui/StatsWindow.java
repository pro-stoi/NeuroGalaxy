package neuro.galaxy.ui;

import neuro.galaxy.core.Particle;
import neuro.galaxy.core.ParticleWorld;
import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.ArrayList;
import javax.swing.Timer; 


public class StatsWindow extends JFrame {
    private final ParticleWorld world;
    private final StatsPanel statsPanel;
    private Timer updateTimer;
    
    public StatsWindow(ParticleWorld world) {
        this.world = world;
        setTitle("📊 СТАТИСТИКА ЧАСТИЦ");
        setSize(400, 600);
        setLocation(1020, 100);  // Справа от основного окна
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setAlwaysOnTop(true);
        
        statsPanel = new StatsPanel(world);
        add(statsPanel);
        
        // Обновление каждые 500ms
        updateTimer = new Timer(500, e -> statsPanel.repaint());
        updateTimer.start();
    }
    
    private class StatsPanel extends JPanel {
        private List<ParticleData> particleHistory = new ArrayList<>();
        
        public StatsPanel(ParticleWorld world) {
            setBackground(new Color(15, 15, 30));
            setBorder(BorderFactory.createLineBorder(new Color(50, 50, 80), 1));
        }
        
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            // Обновляем данные
            updateParticleData();
            
            // Рисуем
            drawGraphs(g2);
            drawStats(g2);
        }
        
        private void updateParticleData() {
            // Добавляем живых частиц
            for (Particle p : world.getParticles()) {
                if (!p.isAlive()) continue;
                
                boolean found = false;
                for (ParticleData pd : particleHistory) {
                    if (pd.id == System.identityHashCode(p)) {
                        pd.update(p);
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    particleHistory.add(new ParticleData(p));
                }
            }
            
            // Сортируем по энергии
            particleHistory.sort((a, b) -> Double.compare(b.energy, a.energy));
            
            // Ограничиваем количество
           if (particleHistory.size() > 50) {
    particleHistory = new ArrayList<>(particleHistory.subList(0, 50));
}
        }
        
        private void drawGraphs(Graphics2D g2) {
            if (particleHistory.isEmpty()) {
                g2.setColor(new Color(100, 100, 150));
                g2.setFont(new Font("Dialog", Font.PLAIN, 14));
                g2.drawString("Нет активных частиц", 20, 50);
                return;
            }
            
            // Находим максимумы
            double maxEnergy = 0;
            double maxLifetime = 0;
            for (ParticleData pd : particleHistory) {
                if (pd.energy > maxEnergy) maxEnergy = pd.energy;
                if (pd.lifetime > maxLifetime) maxLifetime = pd.lifetime;
            }
            maxEnergy = Math.max(maxEnergy, 10);
            maxLifetime = Math.max(maxLifetime, 10);
            
            int height = getHeight() - 150;
            int width = getWidth() - 40;
            int startY = 80;
            int barWidth = Math.max(4, (width / particleHistory.size()) - 2);
            
            for (int i = 0; i < particleHistory.size(); i++) {
                ParticleData pd = particleHistory.get(i);
                int x = 20 + i * (barWidth + 2);
                
                // Энергия (синяя)
                double energyRatio = pd.energy / maxEnergy;
                int energyHeight = (int)(energyRatio * (height - 30));
                
                g2.setColor(new Color(50, 100, 255, 200));
                g2.fillRect(x, startY + height - energyHeight - 15, barWidth, energyHeight);
                
                // Время жизни (зеленая)
                double lifetimeRatio = pd.lifetime / maxLifetime;
                int lifetimeHeight = (int)(lifetimeRatio * (height - 30));
                
                g2.setColor(new Color(50, 255, 100, 200));
                g2.fillRect(x, startY + height - lifetimeHeight - 15 - energyHeight, barWidth, lifetimeHeight);
                
                // Контур
                g2.setColor(new Color(100, 100, 150, 100));
                g2.drawRect(x, startY + height - energyHeight - lifetimeHeight - 15, barWidth, energyHeight + lifetimeHeight);
            }
            
            // Подписи
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Dialog", Font.PLAIN, 10));
            g2.drawString("⚡ Энергия (макс: " + String.format("%.0f", maxEnergy) + ")", 20, 25);
            g2.drawString("⏱️ Время жизни (макс: " + String.format("%.0f", maxLifetime) + ")", 20, 45);
            g2.drawString("Частиц: " + particleHistory.size(), 20, 65);
        }
        
        private void drawStats(Graphics2D g2) {
            int y = getHeight() - 60;
            
            g2.setColor(new Color(50, 50, 80));
            g2.fillRect(10, y, getWidth() - 20, 50);
            
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Monospaced", Font.PLAIN, 10));
            
            if (!particleHistory.isEmpty()) {
                ParticleData best = particleHistory.get(0);
                g2.drawString("🏆 Лучшая энергия: " + String.format("%.1f", best.energy), 20, y + 20);
                g2.drawString("⏱️ Живет: " + String.format("%.0f", best.lifetime) + " тиков", 20, y + 40);
            }
        }
        
        private class ParticleData {
            int id;
            double energy;
            double lifetime;
            double mass;
            int generation;
            
            ParticleData(Particle p) {
                this.id = System.identityHashCode(p);
                this.energy = p.getEnergy();
                this.lifetime = p.getLifetime();
                this.mass = p.getMass();
                this.generation = p.getGeneration();
            }
            
            void update(Particle p) {
                this.energy = p.getEnergy();
                this.lifetime = p.getLifetime();
                this.mass = p.getMass();
            }
        }
    }
}