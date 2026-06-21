package neuro.galaxy.ui;

import neuro.galaxy.core.Particle;
import neuro.galaxy.core.ParticleWorld;
import neuro.galaxy.ui.Food;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.util.*;
import java.util.List;
import java.util.ArrayList;

public class GalaxyUI extends JFrame {
    private final ParticleWorld world;
    private final RenderPanel renderPanel;
    private final StatsPanel statsPanel;
    private double zoom = 1.0;
    private double offsetX = 0, offsetY = 0;
    private Point lastMouse;
    private javax.swing.Timer timer;
    
    public GalaxyUI(ParticleWorld world) {
        this.world = world;
        setTitle("🧬 НЕЙРО-ГАЛАКТИКА");
        setSize(1400, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(10, 10, 20));
        
        renderPanel = new RenderPanel();
        mainPanel.add(renderPanel, BorderLayout.CENTER);
        
        statsPanel = new StatsPanel(world);
        statsPanel.setPreferredSize(new Dimension(480, 0));
        statsPanel.setBackground(new Color(15, 15, 30));
        mainPanel.add(statsPanel, BorderLayout.EAST);
        
        add(mainPanel);
        
        setupMouseControls();
        setupUpdateTimer();
    }
    
    private void setupMouseControls() {
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                lastMouse = e.getPoint();
            }
            @Override
            public void mouseDragged(MouseEvent e) {
                if (lastMouse != null) {
                    double dx = (e.getX() - lastMouse.x) / zoom;
                    double dy = (e.getY() - lastMouse.y) / zoom;
                    offsetX += dx;
                    offsetY += dy;
                    lastMouse = e.getPoint();
                    renderPanel.repaint();
                }
            }
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (e.getWheelRotation() < 0) zoom *= 1.1;
                else zoom *= 0.9;
                zoom = Math.max(0.2, Math.min(3.0, zoom));
                renderPanel.repaint();
            }
        };
        renderPanel.addMouseListener(mouse);
        renderPanel.addMouseMotionListener(mouse);
        renderPanel.addMouseWheelListener(mouse);
    }
    
    private void setupUpdateTimer() {
        timer = new javax.swing.Timer(33, e -> {
            renderPanel.repaint();
            // Обновляем статистику реже - каждые 5 тиков
            if (world.getTick() % 5 == 0) {
                statsPanel.repaint();
            }
        });
        timer.start();
    }
    
    // ============================================================
    // ===== ПАНЕЛЬ ОТРИСОВКИ МИРА =====
    // ============================================================
    
    private class RenderPanel extends JPanel {
        private final Color BACKGROUND_COLOR = new Color(10, 10, 20);
        private final Color WORLD_BORDER_COLOR = new Color(60, 60, 80, 100);
        private final Color FOOD_COLOR = new Color(0, 255, 100);
        
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            drawBackground(g2);
            setupTransform(g2);
            drawWorldBorder(g2);
            drawFood(g2);
            drawParticles(g2);
        }
        
        private void drawBackground(Graphics2D g2) {
            g2.setColor(BACKGROUND_COLOR);
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
        
        private void setupTransform(Graphics2D g2) {
            int centerX = getWidth() / 2;
            int centerY = getHeight() / 2;
            g2.translate(centerX + offsetX * zoom, centerY + offsetY * zoom);
            g2.scale(zoom, zoom);
        }
        
        private void drawWorldBorder(Graphics2D g2) {
            double radius = world.getWorld().getRadius();
            g2.setColor(WORLD_BORDER_COLOR);
            g2.setStroke(new BasicStroke(2));
            g2.drawOval((int)-radius, (int)-radius, (int)(radius*2), (int)(radius*2));
        }
        
        private void drawFood(Graphics2D g2) {
            for (Food food : world.getFoods()) {
                if (!food.alive) continue;
                double r = food.getRadius();
                g2.setColor(FOOD_COLOR);
                g2.fillOval((int)(food.x - r), (int)(food.y - r), (int)(r*2), (int)(r*2));
            }
        }
        
        private void drawParticles(Graphics2D g2) {
            for (Particle p : world.getParticles()) {
                if (!p.isAlive()) continue;
                p.draw(g2);
            }
        }
    }
    
    // ============================================================
    // ===== ПАНЕЛЬ СТАТИСТИКИ (ПРОСТОЙ ГРАФИК + ТАБЛИЦА) =====
    // ============================================================
    
    private class StatsPanel extends JPanel {
        private Font headerFont = new Font("Monospaced", Font.BOLD, 13);
        private Font smallFont = new Font("Dialog", Font.PLAIN, 10);
        
        public StatsPanel(ParticleWorld world) {
            setBackground(new Color(15, 15, 30));
            setBorder(BorderFactory.createLineBorder(new Color(50, 50, 80), 1));
        }
        
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            int panelHeight = getHeight();
            
            // ===== ВЕРХНЯЯ ЧАСТЬ: ГРАФИК (40%) =====
            int graphHeight = (int)(panelHeight * 0.40);
            drawSimpleGraph(g2, graphHeight);
            
            // ===== НИЖНЯЯ ЧАСТЬ: ТАБЛИЦА (60%) =====
            int tableStartY = graphHeight + 10;
            drawSimpleTable(g2, tableStartY, panelHeight - tableStartY);
        }
        
        private void drawSimpleGraph(Graphics2D g2, int graphHeight) {
            // Заголовок
            g2.setColor(new Color(255, 215, 0));
            g2.setFont(headerFont);
            g2.drawString("📊 ЭНЕРГИЯ И МАССА", 15, 25);
            
            // Собираем живых частиц
            List<Particle> alive = new ArrayList<>();
            for (Particle p : world.getParticles()) {
                if (p.isAlive()) alive.add(p);
            }
            
            if (alive.isEmpty()) {
                g2.setColor(new Color(100, 100, 150));
                g2.setFont(smallFont);
                g2.drawString("Нет частиц", 15, 70);
                return;
            }
            
            // Находим максимумы
            double maxEnergy = 0;
            double maxMass = 0;
            for (Particle p : alive) {
                if (p.getEnergy() > maxEnergy) maxEnergy = p.getEnergy();
                if (p.getMass() > maxMass) maxMass = p.getMass();
            }
            maxEnergy = Math.max(maxEnergy, 10);
            maxMass = Math.max(maxMass, 5);
            
            // Настройки графика
            int startY = 50;
            int graphWidth = getWidth() - 40;
            int graphAreaHeight = graphHeight - 60;
            int barWidth = Math.max(3, graphWidth / alive.size() - 1);
            
            // Рисуем столбцы
            for (int i = 0; i < alive.size(); i++) {
                Particle p = alive.get(i);
                int x = 20 + i * (barWidth + 1);
                
                // ЭНЕРГИЯ (синяя)
                double energyRatio = Math.min(1.0, p.getEnergy() / maxEnergy);
                int energyHeight = (int)(energyRatio * (graphAreaHeight - 20));
                
                g2.setColor(new Color(50, 150, 255));
                g2.fillRect(x, startY + graphAreaHeight - energyHeight, barWidth, energyHeight);
                
                // МАССА (зеленая, сверху)
                double massRatio = Math.min(1.0, p.getMass() / maxMass);
                int massHeight = (int)(massRatio * (graphAreaHeight - 20));
                
                g2.setColor(new Color(50, 255, 100));
                g2.fillRect(x + 1, startY + graphAreaHeight - massHeight - energyHeight, barWidth - 2, massHeight);
            }
            
            // Подписи
            g2.setColor(new Color(150, 150, 200));
            g2.setFont(smallFont);
            
            // Легенда
            g2.setColor(new Color(50, 150, 255));
            g2.fillRect(15, startY + graphAreaHeight + 10, 12, 12);
            g2.setColor(Color.WHITE);
            g2.drawString("Энергия (max: " + (int)maxEnergy + ")", 30, startY + graphAreaHeight + 21);
            
            g2.setColor(new Color(50, 255, 100));
            g2.fillRect(160, startY + graphAreaHeight + 10, 12, 12);
            g2.setColor(Color.WHITE);
            g2.drawString("Масса (max: " + (int)maxMass + ")", 175, startY + graphAreaHeight + 21);
            
            g2.setColor(new Color(150, 150, 200));
            g2.drawString("Частиц: " + alive.size(), 320, startY + graphAreaHeight + 21);
        }
        
        private void drawSimpleTable(Graphics2D g2, int startY, int tableHeight) {
            // Заголовок
            g2.setColor(new Color(255, 215, 0));
            g2.setFont(headerFont);
            g2.drawString("📋 ТОП ПО ЭНЕРГИИ", 15, startY + 20);
            
            // Собираем и сортируем
            List<Particle> sorted = new ArrayList<>();
            for (Particle p : world.getParticles()) {
                if (p.isAlive()) sorted.add(p);
            }
            sorted.sort((a, b) -> Double.compare(b.getEnergy(), a.getEnergy()));
            
            if (sorted.isEmpty()) {
                g2.setColor(new Color(100, 100, 150));
                g2.setFont(smallFont);
                g2.drawString("Нет данных", 15, startY + 55);
                return;
            }
            
            int tableStartY = startY + 40;
            int rowHeight = 18;
            int maxRows = Math.min(sorted.size(), (tableHeight - 60) / rowHeight);
            if (maxRows < 1) maxRows = 1;
            
            // Заголовки таблицы
            g2.setFont(new Font("Monospaced", Font.BOLD, 10));
            g2.setColor(new Color(200, 200, 255));
            
            int c1 = 15, c2 = 60, c3 = 130, c4 = 200, c5 = 270, c6 = 340;
            g2.drawString("#", c1, tableStartY);
            g2.drawString("Энергия", c2, tableStartY);
            g2.drawString("Масса", c3, tableStartY);
            g2.drawString("Покол.", c4, tableStartY);
            g2.drawString("ID", c5, tableStartY);
            g2.drawString("Статус", c6, tableStartY);
            
            g2.setColor(new Color(50, 50, 80));
            g2.drawLine(15, tableStartY + 5, getWidth() - 15, tableStartY + 5);
            
            // Данные
            g2.setFont(new Font("Monospaced", Font.PLAIN, 10));
            
            for (int i = 0; i < maxRows; i++) {
                Particle p = sorted.get(i);
                int y = tableStartY + 14 + i * rowHeight;
                
                // Фон
                if (i % 2 == 0) {
                    g2.setColor(new Color(25, 25, 45, 80));
                    g2.fillRect(15, y - 10, getWidth() - 30, rowHeight);
                }
                
                // Номер
                g2.setColor(new Color(150, 150, 200));
                g2.drawString(String.valueOf(i + 1), c1, y);
                
                // Энергия (цвет от зеленого к красному)
                double ep = p.getEnergy() / 100.0;
                if (ep > 0.5) g2.setColor(new Color(50, 255, 100));
                else if (ep > 0.2) g2.setColor(new Color(255, 255, 100));
                else g2.setColor(new Color(255, 80, 80));
                g2.drawString(String.format("%.0f", p.getEnergy()), c2, y);
                
                // Масса
                g2.setColor(new Color(255, 200, 150));
                g2.drawString(String.format("%.1f", p.getMass()), c3, y);
                
                // Поколение
                g2.setColor(new Color(200, 150, 255));
                g2.drawString(String.valueOf(p.getGeneration()), c4, y);
                
                // ID
                g2.setColor(new Color(150, 150, 200));
                g2.drawString(String.valueOf(System.identityHashCode(p) % 10000), c5, y);
                
                // Статус (жив)
                g2.setColor(new Color(50, 255, 100));
                g2.drawString("●", c6, y);
            }
            
            // Если данных больше
            if (sorted.size() > maxRows) {
                g2.setColor(new Color(150, 150, 200));
                g2.setFont(smallFont);
                g2.drawString("... еще " + (sorted.size() - maxRows), 15, tableStartY + 14 + maxRows * rowHeight + 5);
            }
        }
    }
}