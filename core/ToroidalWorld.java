package neuro.galaxy.core;

/**
 * Торовидный мир (круг с системой тора)
 * Частицы, выходящие за границу круга, появляются с противоположной стороны
 */
public class ToroidalWorld {
    private final double radius;
    private final double radiusSq;
    
    // ===== ПЕРЕИСПОЛЬЗУЕМЫЕ МАССИВЫ =====
    private final double[] tempNorm1 = new double[2];
    private final double[] tempNorm2 = new double[2];
    
    public ToroidalWorld(double radius) {
        this.radius = radius;
        this.radiusSq = radius * radius;
    }
    
    public double getRadius() { return radius; }
    
    public boolean isInsideCircle(double x, double y) {
        return x * x + y * y <= radiusSq;
    }
    
    public void normalizePosition(double x, double y, double[] result) {
        if (isInsideCircle(x, y)) {
            result[0] = x;
            result[1] = y;
            return;
        }
        
        double angle = Math.atan2(y, x);
        double dist = Math.sqrt(x * x + y * y);
        double newAngle = angle + Math.PI;
        double newDist = radius - (dist - radius);
        
        if (newDist < 0) newDist = 0;
        if (newDist > radius) newDist = radius;
        
        result[0] = newDist * Math.cos(newAngle);
        result[1] = newDist * Math.sin(newAngle);
    }
    
    public double toroidalDistance(double x1, double y1, double x2, double y2) {
        normalizePosition(x1, y1, tempNorm1);
        normalizePosition(x2, y2, tempNorm2);
        
        double dx = tempNorm1[0] - tempNorm2[0];
        double dy = tempNorm1[1] - tempNorm2[1];
        
        double minDist = Double.MAX_VALUE;
        
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                double tx = tempNorm1[0] + i * 2 * radius;
                double ty = tempNorm1[1] + j * 2 * radius;
                
                if (tx * tx + ty * ty <= radiusSq) {
                    double ddx = tx - tempNorm2[0];
                    double ddy = ty - tempNorm2[1];
                    double d = Math.sqrt(ddx * ddx + ddy * ddy);
                    if (d < minDist) minDist = d;
                }
            }
        }
        
        return minDist == Double.MAX_VALUE ? 
            Math.hypot(tempNorm1[0] - tempNorm2[0], tempNorm1[1] - tempNorm2[1]) : minDist;
    }
    
    public double toroidalDelta(double delta) {
        while (delta > radius) delta -= 2 * radius;
        while (delta < -radius) delta += 2 * radius;
        return delta;
    }
}