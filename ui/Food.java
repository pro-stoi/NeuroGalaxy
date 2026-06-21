/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package neuro.galaxy.ui;


import java.util.Random;
import neuro.galaxy.core.Config;

public class Food {
    private static final Random RANDOM = new Random();
    
    public double x, y;
    public double mass;
    public boolean alive = true;
    public long spawnTime;
    
    public Food(double x, double y, double mass) {
        this.x = x;
        this.y = y;
        this.mass = mass;
        this.spawnTime = System.currentTimeMillis();
    }
    
    public double getRadius() {
        return Math.pow(mass, 0.33) * 1.5;
    }
    
    public static Food createRandom(double radius) {
        double angle = RANDOM.nextDouble() * 2 * Math.PI;
        double r = Math.sqrt(RANDOM.nextDouble()) * radius * Config.FOOD_SPAWN_RADIUS_RATIO;
        double x = r * Math.cos(angle);
        double y = r * Math.sin(angle);
        double mass = Config.FOOD_MIN_MASS + RANDOM.nextDouble() * (Config.FOOD_MAX_MASS - Config.FOOD_MIN_MASS);
        return new Food(x, y, mass);
    }
}