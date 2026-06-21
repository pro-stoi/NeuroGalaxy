package neuro.galaxy.sound;

import javax.sound.sampled.*;
import java.util.Random;

public class SoundGenerator {
    private static final Random RANDOM = new Random();
    private static final int SAMPLE_RATE = 22050;  // Частота дискретизации
    private static final int SAMPLE_SIZE = 16;     // Битность
    private static final int CHANNELS = 1;         // Моно
    
    private AudioFormat audioFormat;
    private SourceDataLine line;
    private boolean running = true;
    
    public SoundGenerator() {
        audioFormat = new AudioFormat(SAMPLE_RATE, SAMPLE_SIZE, CHANNELS, true, false);
        try {
            line = AudioSystem.getSourceDataLine(audioFormat);
            line.open(audioFormat);
            line.start();
        } catch (LineUnavailableException e) {
            System.err.println("Ошибка инициализации звука: " + e.getMessage());
        }
    }
    
    public void start() {
        running = true;
        new Thread(() -> {
            while (running) {
                generateSound();
                try {
                    Thread.sleep(100 + RANDOM.nextInt(300));  // Пауза между звуками
                } catch (InterruptedException e) {
                    break;
                }
            }
        }).start();
    }
    
    public void stop() {
        running = false;
        if (line != null) {
            line.stop();
            line.close();
        }
    }
    
    private void generateSound() {
        // Выбираем случайный тип звука
        //int type1 = RANDOM.nextInt(5);
        //switch (type1){
           // case 0: generatePing(); break;      // Пинг
           // case 1: generateBloop(); break;     // Бульк
           // case 2: generateWoo(); break;       // Ууууу
        //} 
       // int type2 = RANDOM.nextInt(5);
        // switch (type2){
        //    case 0: generatePing(); break;      // Пинг
         //   case 1: generateBloop(); break;     // Бульк
         //   case 2: generateWoo(); break;       // Ууууу
        //} 
        // int type3 = RANDOM.nextInt(5);
         //switch (type3){
         //   case 0: generatePing(); break;      // Пинг
          //  case 1: generateBloop(); break;     // Бульк
          //  case 2: generateWoo(); break;       // Ууууу
       // }  
         
    }
    
    
    
    
    // ===== КОСМИЧЕСКОЕ ЖУЖЖАНИЕ =====
    private void generateBuzz() {
        int duration = 300 + RANDOM.nextInt(400);
        int frequency = 200 + RANDOM.nextInt(300);
        byte[] buffer = new byte[duration * SAMPLE_RATE / 1000 * 2];
        
        for (int i = 0; i < buffer.length; i += 2) {
            double t = (double)i / (SAMPLE_RATE * 2);
            double sample = Math.sin(2 * Math.PI * frequency * t);
            // Добавляем шум
            sample += (RANDOM.nextDouble() - 0.5) * 0.3;
            // Добавляем вибрацию
            sample *= 0.5 + 0.3 * Math.sin(2 * Math.PI * 5 * t);
            
            short value = (short)(sample * 8000);
            buffer[i] = (byte)(value & 0xFF);
            buffer[i + 1] = (byte)((value >> 8) & 0xFF);
        }
        
        line.write(buffer, 0, buffer.length);
    }
    
    // ===== ПИНГ (как радар) =====
    private void generatePing() {
        int duration = 700 + RANDOM.nextInt(600);
        int frequency = 800 + RANDOM.nextInt(600);
        byte[] buffer = new byte[duration * SAMPLE_RATE / 1000 * 2];
        
        for (int i = 0; i < buffer.length; i += 2) {
            double t = (double)i / (SAMPLE_RATE * 2);
            // Затухающий тон
            double envelope = Math.exp(-t * 5);
            double sample = Math.sin(2 * Math.PI * frequency * t) * envelope;
            // Добавляем гармонику
            sample += 0.3 * Math.sin(2 * Math.PI * frequency * 2 * t) * envelope;
            
            short value = (short)(sample * 12000);
            buffer[i] = (byte)(value & 0xFF);
            buffer[i + 1] = (byte)((value >> 8) & 0xFF);
        }
        
        line.write(buffer, 0, buffer.length);
    }
    
    // ===== ТРЕСК (как статика) =====
    private void generateCrackle() {
        int duration = 100 + RANDOM.nextInt(200);
        byte[] buffer = new byte[duration * SAMPLE_RATE / 1000 * 2];
        
        for (int i = 0; i < buffer.length; i += 2) {
            double sample = (RANDOM.nextDouble() - 0.5) * 0.5;
            // Иногда резкие всплески
            if (RANDOM.nextDouble() < 0.05) {
                sample *= 3;
            }
            // Низкочастотный гул
            double t = (double)i / (SAMPLE_RATE * 2);
            sample += 0.3 * Math.sin(2 * Math.PI * 60 * t);
            
            short value = (short)(sample * 6000);
            buffer[i] = (byte)(value & 0xFF);
            buffer[i + 1] = (byte)((value >> 8) & 0xFF);
        }
        
        line.write(buffer, 0, buffer.length);
    }
    
    // ===== БУЛЬК (как пузыри) =====
    private void generateBloop() {
        int duration = 200 + RANDOM.nextInt(300);
        int frequency = 300 + RANDOM.nextInt(400);
        byte[] buffer = new byte[duration * SAMPLE_RATE / 1000 * 2];
        
        for (int i = 0; i < buffer.length; i += 2) {
            double t = (double)i / (SAMPLE_RATE * 2);
            // Восходящий тон
            double freq = frequency + t * 200;
            double sample = Math.sin(2 * Math.PI * freq * t);
            // Огибающая (быстрый старт, медленный затухание)
            double envelope = Math.exp(-t * 3) * (1 - Math.exp(-t * 10));
            sample *= envelope;
            // Добавляем второй тон
            sample += 0.4 * Math.sin(2 * Math.PI * (freq * 1.5) * t) * envelope;
            
            short value = (short)(sample * 10000);
            buffer[i] = (byte)(value & 0xFF);
            buffer[i + 1] = (byte)((value >> 8) & 0xFF);
        }
        
        line.write(buffer, 0, buffer.length);
    }
    
    // ===== УУУУУ (низкий гул) =====
    private void generateWoo() {
        int duration = 900 + RANDOM.nextInt(700);
        int frequency = 50 + RANDOM.nextInt(100);
        byte[] buffer = new byte[duration * SAMPLE_RATE / 1000 * 2];
        
        for (int i = 0; i < buffer.length; i += 2) {
            double t = (double)i / (SAMPLE_RATE * 2);
            // Медленно меняющаяся частота
            double freq = frequency + 20 * Math.sin(2 * Math.PI * 0.3 * t);
            double sample = Math.sin(2 * Math.PI * freq * t);
            // Добавляем обертона
            sample += 0.5 * Math.sin(2 * Math.PI * (freq * 2.7) * t);
            sample += 0.3 * Math.sin(2 * Math.PI * (freq * 4.2) * t);
            // Медленная амплитудная модуляция
            sample *= 0.7 + 0.3 * Math.sin(2 * Math.PI * 0.5 * t);
            
            short value = (short)(sample * 8000);
            buffer[i] = (byte)(value & 0xFF);
            buffer[i + 1] = (byte)((value >> 8) & 0xFF);
        }
        
        line.write(buffer, 0, buffer.length);
    }
}