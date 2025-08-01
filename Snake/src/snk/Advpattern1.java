package snk;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Random;
import java.io.*;
import java.nio.file.*;
import javax.sound.sampled.*;
import java.awt.geom.*;
import java.awt.RadialGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.AlphaComposite;
import java.awt.LinearGradientPaint;
import java.util.Iterator;
import java.awt.Rectangle;

public class Advpattern1 extends JPanel implements ActionListener, KeyListener, MouseListener, MouseMotionListener {
    
	private static final int SCREEN_WIDTH = 600;
    private static final int SCREEN_HEIGHT = 600;
    private static final int UNIT_SIZE = 25;
    private static final int GAME_UNITS = (SCREEN_WIDTH * SCREEN_HEIGHT) / UNIT_SIZE;
    private static final int INITIAL_DELAY = 150; // Slower initial speed
    private static final int MIN_DELAY = 50; // Maximum speed cap
    private static final int SPEED_INCREMENT = 2; // How much to increase speed
    private static final int SPEED_UP_INTERVAL = 2; // Increase speed every N foods eaten
    private static final int DELAY = 75;
    private static final int MAX_LEVEL = 10;
    private static final String SAVE_FILE = "snake_progress.txt";
    private static final int POINTS_TO_NEXT_LEVEL = 5; // Points needed to unlock next level
    private static final int[][] LEVEL_SETTINGS = {
        // level, initialDelay, minDelay, speedIncrement, speedUpInterval
        {1, 200, 150, 1, 3},    // Easiest
        {2, 180, 140, 1, 3},
        {3, 160, 130, 2, 3},
        {4, 150, 120, 2, 2},
        {5, 140, 110, 2, 2},
        {6, 130, 100, 3, 2},
        {7, 120, 90, 3, 2},
        {8, 110, 80, 3, 1},
        {9, 100, 70, 4, 1},
        {10, 90, 60, 4, 1}      // Hardest
    };

    private static final Color[][] LEVEL_COLORS = {
        // {background, snake head, snake body, food, obstacles}
        {Color.BLACK, Color.RED, new Color(180, 0, 0), Color.GREEN, Color.GRAY},      // Level 1
        {new Color(0, 0, 50), Color.CYAN, new Color(0, 180, 180), Color.YELLOW, Color.BLUE},  // Level 2
        {new Color(50, 0, 0), Color.ORANGE, new Color(180, 90, 0), Color.WHITE, Color.RED},   // Level 3
        {new Color(0, 50, 0), Color.MAGENTA, new Color(180, 0, 180), Color.PINK, Color.GREEN},// Level 4
        {new Color(50, 50, 0), Color.WHITE, new Color(180, 180, 180), Color.RED, Color.YELLOW}, // Level 5
        {new Color(0, 50, 50), Color.YELLOW, new Color(180, 180, 0), Color.BLUE, Color.CYAN},  // Level 6
        {new Color(50, 0, 50), Color.GREEN, new Color(0, 180, 0), Color.ORANGE, Color.MAGENTA}, // Level 7
        {new Color(70, 0, 0), Color.BLUE, new Color(0, 0, 180), Color.MAGENTA, Color.WHITE},   // Level 8
        {new Color(0, 70, 70), Color.PINK, new Color(180, 90, 90), Color.CYAN, Color.ORANGE},  // Level 9
        {new Color(70, 0, 70), Color.RED, new Color(180, 0, 0), Color.WHITE, Color.WHITE}      // Level 10
    };

    private static final String SOUND_EAT = "sounds/eat.wav";
    private static final String SOUND_COLLISION = "sounds/collision.wav";
    private static final String SOUND_LEVEL_UP = "sounds/levelup.wav";
    private static final float SNAKE_CURVE = 0.5f; // Controls how curvy the snake moves
    private static final float GLOW_INTENSITY = 0.6f;
    private static final int PARTICLE_COUNT = 20;
    private static final int SHADOW_OFFSET = 3;
    private static final Color GLOW_COLOR = new Color(255, 255, 255, 100);

    private final ArrayList<Point> snakeBody = new ArrayList<>();
    private Point food;
    private char direction = 'R';
    private boolean running = false;
    private Timer timer;
    private final Random random;
    private int currentDelay;
    private int currentLevel = 1;
    private int highestUnlockedLevel = 1;
    private boolean inLevelSelect = true;
    private ArrayList<Point> obstacles = new ArrayList<>();
    private static final int[] LEVEL_TARGETS = {5, 7, 10, 12, 15, 18, 20, 25, 30, 40}; // Points needed per level
    private int targetScore;
    private long levelStartTime;
    private boolean levelComplete = false;
    private ArrayList<Point2D.Float> smoothSnakeBody = new ArrayList<>();
    private BasicStroke snakeStroke;
    private Clip eatSound, collisionSound, levelUpSound;
    private ArrayList<Particle> particles = new ArrayList<>();

    private static final int MENU_MAIN = 0;
    private static final int MENU_PLAY = 1;
    private static final int MENU_SHOP = 2;
    private static final int MENU_SKINS = 3;
    private static final int MENU_POWERUPS = 4;
    private static final int MENU_ACHIEVEMENTS = 5;
    private static final int MENU_DAILY = 6;

    private int currentMenu = MENU_MAIN;

    private ArrayList<Rectangle> menuButtons = new ArrayList<>();
    private Rectangle backButton;
    private boolean isDragging = false;
    private Point lastMousePosition;
    private int hoveredOption = -1;

    private static final String[] menuOptions = {
        "Play Game",
        "Shop",
        "Skins",
        "Power-ups",
        "Achievements",
        "Daily Rewards"
    };

    private int selectedOption = 0;

    private ArrayList<PowerUp> powerUps = new ArrayList<>();
    private ArrayList<SnakeSkin> availableSkins = new ArrayList<>();
    private ArrayList<LevelPack> levelPacks = new ArrayList<>();
    private int playerCoins = 0;

    private class Particle {
        float x, y;
        float speedX, speedY;
        float alpha;
        Color color;
        float size;
        
        public Particle(float x, float y, Color color) {
            this.x = x;
            this.y = y;
            this.color = color;
            this.speedX = (random.nextFloat() - 0.5f) * 4;
            this.speedY = (random.nextFloat() - 0.5f) * 4;
            this.alpha = 1.0f;
            this.size = random.nextFloat() * 5 + 2;
        }
        
        public void update() {
            x += speedX;
            y += speedY;
            alpha -= 0.02f;
            size *= 0.98f;
        }
    }

    private class PowerUp {
        String name;
        int price;
        int duration;
        boolean isActive;
        long activationTime;
        
        public PowerUp(String name, int price, int duration) {
            this.name = name;
            this.price = price;
            this.duration = duration;
            this.isActive = false;
        }
        
        public boolean isExpired() {
            return System.currentTimeMillis() - activationTime > duration * 1000;
        }
    }

    private class SnakeSkin {
        String name;
        Color headColor;
        Color bodyColor;
        boolean isPremium;
        int price;
        boolean isUnlocked;
        
        public SnakeSkin(String name, Color head, Color body, boolean premium, int price) {
            this.name = name;
            this.headColor = head;
            this.bodyColor = body;
            this.isPremium = premium;
            this.price = price;
            this.isUnlocked = !premium;
        }
    }

    private class LevelPack {
        String name;
        int price;
        boolean isUnlocked;
        
        public LevelPack(String name, int price) {
            this.name = name;
            this.price = price;
            this.isUnlocked = false;
        }
    }

    public Advpattern1() {
        random = new Random();
        this.setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        this.setBackground(Color.BLACK);
        this.setFocusable(true);
        this.addKeyListener(this);
        this.addMouseListener(this);
        this.addMouseMotionListener(this);
        loadProgress();
        timer = new Timer(INITIAL_DELAY, this);
        
        // Initialize snake stroke with rounded ends
        snakeStroke = new BasicStroke(UNIT_SIZE - 2, 
            BasicStroke.CAP_ROUND, 
            BasicStroke.JOIN_ROUND);
        
        // Load sound effects
        loadSounds();
        backButton = new Rectangle(20, SCREEN_HEIGHT - 50, 100, 30);
        lastMousePosition = new Point(0, 0);
        initializeMenuButtons();
    }

    private void initializeMenuButtons() {
        // Create clickable areas for menu options
        for (int i = 0; i < 6; i++) { // 6 menu options
            menuButtons.add(new Rectangle(
                SCREEN_WIDTH/2 - 150,
                220 + i * 50,
                300,
                40
            ));
        }
    }

    private void loadProgress() {
        try {
            if (Files.exists(Paths.get(SAVE_FILE))) {
                String saved = new String(Files.readAllBytes(Paths.get(SAVE_FILE)));
                highestUnlockedLevel = Integer.parseInt(saved.trim());
                currentLevel = Math.min(highestUnlockedLevel, MAX_LEVEL);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveProgress() {
        try {
            Files.write(Paths.get(SAVE_FILE), 
                String.valueOf(highestUnlockedLevel).getBytes());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void drawLevelSelect(Graphics g) {
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 40));
        g.drawString("Select Level", SCREEN_WIDTH/2 - 100, 50);

        for (int i = 1; i <= MAX_LEVEL; i++) {
            if (i <= highestUnlockedLevel) {
                g.setColor(Color.GREEN);
            } else {
                g.setColor(Color.GRAY);
            }
            g.setFont(new Font("Arial", Font.BOLD, 30));
            g.drawString("Level " + i, SCREEN_WIDTH/2 - 50, 100 + (i * 40));
            if (i == currentLevel) {
                g.drawString(">", SCREEN_WIDTH/2 - 80, 100 + (i * 40));
            }
        }
        
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 20));
        g.drawString("Use UP/DOWN to select, ENTER to start", 
            SCREEN_WIDTH/2 - 180, SCREEN_HEIGHT - 50);
    }

    public void startGame() {
        snakeBody.clear();
        obstacles.clear();
        particles.clear();
        smoothSnakeBody.clear();
        snakeBody.add(new Point(SCREEN_WIDTH / 2, SCREEN_HEIGHT / 2));
        running = true;
        levelComplete = false;
        direction = 'R';
        targetScore = LEVEL_TARGETS[currentLevel-1];
        
        // Set difficulty based on level
        currentDelay = LEVEL_SETTINGS[currentLevel-1][1];
        timer.setDelay(currentDelay);
        
        // Generate obstacles based on level
        generateObstacles();
        spawnFood();
        levelStartTime = System.currentTimeMillis();
        
        // Set background color for the level
        this.setBackground(LEVEL_COLORS[currentLevel-1][0]);
        
        timer.start();
    }

    private void generateObstacles() {
        int numObstacles = (currentLevel - 1) * 2; // Increases with level
        for (int i = 0; i < numObstacles; i++) {
            Point obstacle;
            do {
                obstacle = new Point(
                    random.nextInt((SCREEN_WIDTH / UNIT_SIZE)) * UNIT_SIZE,
                    random.nextInt((SCREEN_HEIGHT / UNIT_SIZE)) * UNIT_SIZE
                );
            } while (isColliding(obstacle));
            obstacles.add(obstacle);
        }
    }

    private boolean isColliding(Point p) {
        if (snakeBody.contains(p)) return true;
        if (food != null && p.equals(food)) return true;
        return obstacles.contains(p);
    }

    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        draw(g);
    }

    public void draw(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, 
                             RenderingHints.VALUE_ANTIALIAS_ON);

        switch (currentMenu) {
            case MENU_MAIN:
                drawMainMenu(g2d);
                break;
            case MENU_PLAY:
                if (inLevelSelect) {
                    drawLevelSelect(g2d);
                } else {
                    drawGame(g2d);
                }
                break;
            case MENU_SHOP:
                drawShop(g2d);
                break;
            case MENU_SKINS:
                drawSkinsMenu(g2d);
                break;
            case MENU_POWERUPS:
                drawPowerUpsMenu(g2d);
                break;
            case MENU_ACHIEVEMENTS:
                drawAchievements(g2d);
                break;
            case MENU_DAILY:
                drawDailyRewards(g2d);
                break;
        }
    }

    private void drawHUD(Graphics g) {
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 20));
        
        // Draw score and target
        g.drawString("Score: " + (snakeBody.size() - 1) + "/" + targetScore, 10, 30);
        g.drawString("Level: " + currentLevel, 10, 60);
        
        // Draw time
        long currentTime = System.currentTimeMillis() - levelStartTime;
        String timeStr = String.format("Time: %02d:%02d", 
            (currentTime/1000)/60, 
            (currentTime/1000)%60);
        g.drawString(timeStr, 10, 90);
    }

    public void spawnFood() {
        Point newFood;
        do {
            newFood = new Point(
                random.nextInt((SCREEN_WIDTH / UNIT_SIZE)) * UNIT_SIZE,
                random.nextInt((SCREEN_HEIGHT / UNIT_SIZE)) * UNIT_SIZE
            );
        } while (isColliding(newFood));
        food = newFood;
    }

    public void move() {
        if (!running || snakeBody.isEmpty()) return;
        
        Point head = new Point(snakeBody.get(0));
        switch (direction) {
            case 'U':
                head.y -= UNIT_SIZE;
                break;
            case 'D':
                head.y += UNIT_SIZE;
                break;
            case 'L':
                head.x -= UNIT_SIZE;
                break;
            case 'R':
                head.x += UNIT_SIZE;
                break;
        }
        snakeBody.add(0, head);

        if (head.x == food.x && head.y == food.y) {
            playSound(eatSound);
            createEatingEffect(food);  // Add particle effect when eating
            spawnFood();
            if ((snakeBody.size() - 1) % SPEED_UP_INTERVAL == 0) {
                increaseSpeed();
            }
            
            // Check for level completion
            if (snakeBody.size() - 1 >= targetScore) {
                if (currentLevel == highestUnlockedLevel && currentLevel < MAX_LEVEL) {
                    highestUnlockedLevel++;
                    saveProgress();
                }
                running = false;
                levelComplete = true;
                playSound(levelUpSound);
                timer.stop();
            }
        } else {
            snakeBody.remove(snakeBody.size() - 1);
        }
        
        updateSmoothSnakeBody();
    }

    private void increaseSpeed() {
        if (currentDelay > MIN_DELAY) {
            currentDelay -= SPEED_INCREMENT;
            timer.setDelay(currentDelay);
        }
    }

    public void checkCollision() {
        Point head = snakeBody.get(0);
        
        // Check if head collides with obstacles
        for (Point obstacle : obstacles) {
            if (head.equals(obstacle)) {
                running = false;
                return;
            }
        }
        
        // Check if head collides with body
        for (int i = 1; i < snakeBody.size(); i++) {
            if (head.equals(snakeBody.get(i))) {
                running = false;
                break;
            }
        }

        // Check if head touches borders
        if (head.x < 0 || head.x >= SCREEN_WIDTH || 
            head.y < 0 || head.y >= SCREEN_HEIGHT) {
            running = false;
        }

        if (!running) {
            playSound(collisionSound);
            timer.stop();
        }
    }

    public void gameOver(Graphics g) {
        g.setColor(Color.RED);
        g.setFont(new Font("Arial", Font.BOLD, 50));
        FontMetrics metrics = getFontMetrics(g.getFont());
        String gameOver = "Game Over";
        g.drawString(gameOver, 
                    (SCREEN_WIDTH - metrics.stringWidth(gameOver)) / 2, 
                    SCREEN_HEIGHT / 2);
        
        g.setFont(new Font("Arial", Font.BOLD, 20));
        String restart = "Press SPACE to restart";
        metrics = getFontMetrics(g.getFont());
        g.drawString(restart, 
                    (SCREEN_WIDTH - metrics.stringWidth(restart)) / 2, 
                    SCREEN_HEIGHT / 2 + 50);
    }

    private void showLevelComplete(Graphics g) {
        g.setColor(Color.GREEN);
        g.setFont(new Font("Arial", Font.BOLD, 50));
        FontMetrics metrics = getFontMetrics(g.getFont());
        String levelComplete = "Congratulations!";
        g.drawString(levelComplete, 
            (SCREEN_WIDTH - metrics.stringWidth(levelComplete)) / 2, 
            SCREEN_HEIGHT / 2 - 50);
        
        String levelCompleteMsg = "Level " + currentLevel + " Complete!";
        g.drawString(levelCompleteMsg,
            (SCREEN_WIDTH - metrics.stringWidth(levelCompleteMsg)) / 2,
            SCREEN_HEIGHT / 2);
        
        g.setFont(new Font("Arial", Font.BOLD, 20));
        String nextLevel = currentLevel < MAX_LEVEL ? 
            "Press ENTER for next level" : 
            "You've completed all levels! Press ESC for level select";
        metrics = getFontMetrics(g.getFont());
        g.drawString(nextLevel,
            (SCREEN_WIDTH - metrics.stringWidth(nextLevel)) / 2,
            SCREEN_HEIGHT / 2 + 50);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (running) {
            move();
            checkCollision();
        }
        repaint();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        switch (currentMenu) {
            case MENU_MAIN:
                handleMainMenuInput(e);
                break;
            case MENU_PLAY:
                handleGameInput(e);
                break;
            case MENU_SHOP:
                handleShopInput(e);
                break;
            case MENU_SKINS:
                handleSkinsInput(e);
                break;
            case MENU_POWERUPS:
                handlePowerUpsInput(e);
                break;
            case MENU_ACHIEVEMENTS:
                handleAchievementsInput(e);
                break;
            case MENU_DAILY:
                handleDailyRewardsInput(e);
                break;
        }
    }

    private void handleMainMenuInput(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP:
                selectedOption = (selectedOption - 1 + menuOptions.length) % menuOptions.length;
                break;
            case KeyEvent.VK_DOWN:
                selectedOption = (selectedOption + 1) % menuOptions.length;
                break;
            case KeyEvent.VK_ENTER:
                currentMenu = selectedOption + 1; // Menu constants match option index + 1
                selectedOption = 0;
                break;
        }
        repaint();
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    @Override
    public void keyReleased(KeyEvent e) {}

    private void loadSounds() {
        try {
            // Get the current working directory
            String currentDir = System.getProperty("user.dir");
            
            // Create sounds directory if it doesn't exist
            File soundsDir = new File(currentDir + "/sounds");
            if (!soundsDir.exists()) {
                soundsDir.mkdir();
            }

            // Try to load sounds, but continue if files are missing
            try {
                File eatFile = new File(soundsDir, "eat.wav");
                if (eatFile.exists()) {
                    AudioInputStream eatStream = AudioSystem.getAudioInputStream(eatFile);
                    eatSound = AudioSystem.getClip();
                    eatSound.open(eatStream);
                }
            } catch (Exception e) {
                System.out.println("Could not load eat sound");
            }

            try {
                File collisionFile = new File(soundsDir, "collision.wav");
                if (collisionFile.exists()) {
                    AudioInputStream collisionStream = AudioSystem.getAudioInputStream(collisionFile);
                    collisionSound = AudioSystem.getClip();
                    collisionSound.open(collisionStream);
                }
            } catch (Exception e) {
                System.out.println("Could not load collision sound");
            }

            try {
                File levelUpFile = new File(soundsDir, "levelup.wav");
                if (levelUpFile.exists()) {
                    AudioInputStream levelUpStream = AudioSystem.getAudioInputStream(levelUpFile);
                    levelUpSound = AudioSystem.getClip();
                    levelUpSound.open(levelUpStream);
                }
            } catch (Exception e) {
                System.out.println("Could not load level up sound");
            }

        } catch (Exception e) {
            System.out.println("Error initializing sounds directory");
        }
    }

    private void playSound(Clip clip) {
        try {
            if (clip != null && clip.isOpen()) {
                clip.setFramePosition(0);
                clip.start();
            }
        } catch (Exception e) {
            // Ignore sound playing errors
        }
    }

    private void drawEnhancedSnake(Graphics2D g2d) {
        // Enable antialiasing
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // Draw shadow
        g2d.setColor(new Color(0, 0, 0, 50));
        for (Point2D.Float p : smoothSnakeBody) {
            g2d.fillOval((int)p.x - UNIT_SIZE/2 + SHADOW_OFFSET, 
                         (int)p.y - UNIT_SIZE/2 + SHADOW_OFFSET, 
                         UNIT_SIZE, UNIT_SIZE);
        }
        
        // Draw snake body with gradient
        for (int i = 0; i < smoothSnakeBody.size(); i++) {
            Point2D.Float p = smoothSnakeBody.get(i);
            float ratio = (float)i / smoothSnakeBody.size();
            
            // Create radial gradient for 3D effect
            Point2D center = new Point2D.Float(p.x - UNIT_SIZE/4, p.y - UNIT_SIZE/4);
            float[] dist = {0.0f, 0.8f};
            Color baseColor = LEVEL_COLORS[currentLevel-1][2];
            Color[] colors = {
                brightenColor(baseColor, 1.2f),
                darkenColor(baseColor, 0.8f)
            };
            RadialGradientPaint gradient = new RadialGradientPaint(
                center, UNIT_SIZE, dist, colors);
                
            g2d.setPaint(gradient);
            g2d.fillOval((int)p.x - UNIT_SIZE/2, (int)p.y - UNIT_SIZE/2, 
                         UNIT_SIZE, UNIT_SIZE);
        }
        
        // Draw snake head with special effects
        Point2D.Float head = smoothSnakeBody.get(0);
        drawSnakeHead(g2d, head);
        
        // Draw glow effect
        Composite originalComposite = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, GLOW_INTENSITY));
        g2d.setColor(GLOW_COLOR);
        g2d.fillOval((int)head.x - UNIT_SIZE, (int)head.y - UNIT_SIZE, 
                     UNIT_SIZE * 2, UNIT_SIZE * 2);
        g2d.setComposite(originalComposite);
    }

    private void drawSnakeHead(Graphics2D g2d, Point2D.Float head) {
        // Draw base head
        RadialGradientPaint headGradient = new RadialGradientPaint(
            new Point2D.Float(head.x - UNIT_SIZE/4, head.y - UNIT_SIZE/4),
            UNIT_SIZE,
            new float[]{0.0f, 0.8f},
            new Color[]{
                brightenColor(LEVEL_COLORS[currentLevel-1][1], 1.3f),
                LEVEL_COLORS[currentLevel-1][1]
            }
        );
        g2d.setPaint(headGradient);
        g2d.fillOval((int)head.x - UNIT_SIZE/2, (int)head.y - UNIT_SIZE/2, 
                     UNIT_SIZE, UNIT_SIZE);
        
        // Draw eyes
        drawSnakeEyes(g2d, head);
    }

    private void drawSnakeEyes(Graphics2D g2d, Point2D.Float head) {
        int eyeSize = UNIT_SIZE/4;
        Color eyeColor = Color.WHITE;
        Color pupilColor = Color.BLACK;
        
        // Calculate eye positions based on direction
        int eyeOffsetX = 0, eyeOffsetY = 0;
        switch(direction) {
            case 'R': eyeOffsetX = UNIT_SIZE/4; eyeOffsetY = -UNIT_SIZE/4; break;
            case 'L': eyeOffsetX = -UNIT_SIZE/4; eyeOffsetY = -UNIT_SIZE/4; break;
            case 'U': eyeOffsetX = -UNIT_SIZE/4; eyeOffsetY = -UNIT_SIZE/4; break;
            case 'D': eyeOffsetX = -UNIT_SIZE/4; eyeOffsetY = UNIT_SIZE/4; break;
        }
        
        // Draw eyes with gradient
        for (int i = -1; i <= 1; i += 2) {
            // Eye white
            g2d.setColor(eyeColor);
            g2d.fillOval((int)head.x + eyeOffsetX * i, (int)head.y + eyeOffsetY, 
                         eyeSize, eyeSize);
            
            // Pupil
            g2d.setColor(pupilColor);
            g2d.fillOval((int)head.x + eyeOffsetX * i + eyeSize/4, 
                         (int)head.y + eyeOffsetY + eyeSize/4, 
                         eyeSize/2, eyeSize/2);
        }
    }

    // Add helper methods for color manipulation
    private Color brightenColor(Color color, float factor) {
        return new Color(
            Math.min((int)(color.getRed() * factor), 255),
            Math.min((int)(color.getGreen() * factor), 255),
            Math.min((int)(color.getBlue() * factor), 255)
        );
    }

    private Color darkenColor(Color color, float factor) {
        return new Color(
            (int)(color.getRed() * factor),
            (int)(color.getGreen() * factor),
            (int)(color.getBlue() * factor)
        );
    }

    private void updateSmoothSnakeBody() {
        // Convert discrete points to smooth curve
        smoothSnakeBody.clear();
        
        for (int i = 0; i < snakeBody.size(); i++) {
            Point current = snakeBody.get(i);
            float x = current.x + UNIT_SIZE/2;
            float y = current.y + UNIT_SIZE/2;
            
            if (i > 0 && i < snakeBody.size() - 1) {
                Point prev = snakeBody.get(i-1);
                Point next = snakeBody.get(i+1);
                
                // Calculate control points for smooth curve
                float cx = (prev.x + next.x) / 2.0f * SNAKE_CURVE + 
                          current.x * (1 - SNAKE_CURVE);
                float cy = (prev.y + next.y) / 2.0f * SNAKE_CURVE + 
                          current.y * (1 - SNAKE_CURVE);
                
                smoothSnakeBody.add(new Point2D.Float(cx + UNIT_SIZE/2, cy + UNIT_SIZE/2));
            } else {
                smoothSnakeBody.add(new Point2D.Float(x, y));
            }
        }
    }

    private void createEatingEffect(Point location) {
        Color particleColor = LEVEL_COLORS[currentLevel-1][3];
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            particles.add(new Particle(location.x + UNIT_SIZE/2, 
                                     location.y + UNIT_SIZE/2, 
                                     particleColor));
        }
    }

    private void updateAndDrawParticles(Graphics2D g2d) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.update();
            
            if (p.alpha <= 0) {
                it.remove();
                continue;
            }
            
            g2d.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, p.alpha));
            g2d.setColor(p.color);
            g2d.fillOval((int)p.x, (int)p.y, (int)p.size, (int)p.size);
        }
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
    }

    private void drawEnhancedFood(Graphics2D g2d) {
        // Draw shadow
        g2d.setColor(new Color(0, 0, 0, 50));
        g2d.fillOval(food.x + SHADOW_OFFSET, food.y + SHADOW_OFFSET, 
                     UNIT_SIZE, UNIT_SIZE);
        
        // Draw food with gradient
        Point2D center = new Point2D.Float(food.x + UNIT_SIZE/2, food.y + UNIT_SIZE/2);
        float radius = UNIT_SIZE/2;
        float[] dist = {0.0f, 0.7f, 1.0f};
        Color foodColor = LEVEL_COLORS[currentLevel-1][3];
        Color[] colors = {
            brightenColor(foodColor, 1.3f),
            foodColor,
            darkenColor(foodColor, 0.7f)
        };
        
        RadialGradientPaint gradient = new RadialGradientPaint(
            center, radius, dist, colors);
        g2d.setPaint(gradient);
        g2d.fillOval(food.x, food.y, UNIT_SIZE, UNIT_SIZE);
        
        // Add shine effect
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
        g2d.setColor(Color.WHITE);
        g2d.fillOval(food.x + UNIT_SIZE/4, food.y + UNIT_SIZE/4, 
                     UNIT_SIZE/4, UNIT_SIZE/4);
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
    }

    private void drawBackgroundEffect(Graphics2D g2d) {
        // Add subtle gradient background
        GradientPaint bgGradient = new GradientPaint(
            0, 0, LEVEL_COLORS[currentLevel-1][0],
            SCREEN_WIDTH, SCREEN_HEIGHT, 
            darkenColor(LEVEL_COLORS[currentLevel-1][0], 0.7f)
        );
        g2d.setPaint(bgGradient);
        g2d.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);
    }

    private void drawEnhancedObstacles(Graphics2D g2d) {
        for (Point obstacle : obstacles) {
            // Draw shadow
            g2d.setColor(new Color(0, 0, 0, 50));
            g2d.fillRect(obstacle.x + SHADOW_OFFSET, 
                        obstacle.y + SHADOW_OFFSET, 
                        UNIT_SIZE, UNIT_SIZE);
            
            // Draw obstacle with gradient
            GradientPaint obstacleGradient = new GradientPaint(
                obstacle.x, obstacle.y,
                brightenColor(LEVEL_COLORS[currentLevel-1][4], 1.2f),
                obstacle.x + UNIT_SIZE, obstacle.y + UNIT_SIZE,
                darkenColor(LEVEL_COLORS[currentLevel-1][4], 0.8f)
            );
            g2d.setPaint(obstacleGradient);
            g2d.fillRect(obstacle.x, obstacle.y, UNIT_SIZE, UNIT_SIZE);
        }
    }

    private void drawEnhancedHUD(Graphics2D g2d) {
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, 
                             RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        // Draw score with shadow
        g2d.setFont(new Font("Arial", Font.BOLD, 20));
        String scoreText = "Score: " + (snakeBody.size() - 1) + "/" + targetScore;
        g2d.setColor(new Color(0, 0, 0, 128));
        g2d.drawString(scoreText, 11, 31);
        g2d.setColor(Color.WHITE);
        g2d.drawString(scoreText, 10, 30);
        
        // Draw level
        String levelText = "Level: " + currentLevel;
        g2d.setColor(new Color(0, 0, 0, 128));
        g2d.drawString(levelText, 11, 61);
        g2d.setColor(Color.WHITE);
        g2d.drawString(levelText, 10, 60);
        
        // Draw time
        long currentTime = System.currentTimeMillis() - levelStartTime;
        String timeText = String.format("Time: %02d:%02d", 
            (currentTime/1000)/60, 
            (currentTime/1000)%60);
        g2d.setColor(new Color(0, 0, 0, 128));
        g2d.drawString(timeText, 11, 91);
        g2d.setColor(Color.WHITE);
        g2d.drawString(timeText, 10, 90);
    }

    private void showEnhancedLevelComplete(Graphics2D g2d) {
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, 
                             RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        String levelComplete = "Congratulations!";
        g2d.setFont(new Font("Arial", Font.BOLD, 50));
        FontMetrics metrics = getFontMetrics(g2d.getFont());
        
        // Draw text shadow
        g2d.setColor(new Color(0, 0, 0, 128));
        g2d.drawString(levelComplete, 
            (SCREEN_WIDTH - metrics.stringWidth(levelComplete)) / 2 + 2, 
            SCREEN_HEIGHT / 2 - 48);
        
        // Draw main text
        g2d.setColor(Color.GREEN);
        g2d.drawString(levelComplete, 
            (SCREEN_WIDTH - metrics.stringWidth(levelComplete)) / 2, 
            SCREEN_HEIGHT / 2 - 50);
        
        // Draw next level instruction
        String nextLevel = currentLevel < MAX_LEVEL ? 
            "Press ENTER for next level" : 
            "You've completed all levels! Press ESC for level select";
        g2d.setFont(new Font("Arial", Font.BOLD, 20));
        metrics = getFontMetrics(g2d.getFont());
        
        g2d.setColor(new Color(0, 0, 0, 128));
        g2d.drawString(nextLevel,
            (SCREEN_WIDTH - metrics.stringWidth(nextLevel)) / 2 + 1,
            SCREEN_HEIGHT / 2 + 51);
        
        g2d.setColor(Color.WHITE);
        g2d.drawString(nextLevel,
            (SCREEN_WIDTH - metrics.stringWidth(nextLevel)) / 2,
            SCREEN_HEIGHT / 2 + 50);
    }

    private void showEnhancedGameOver(Graphics2D g2d) {
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, 
                             RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        String gameOver = "Game Over";
        g2d.setFont(new Font("Arial", Font.BOLD, 50));
        FontMetrics metrics = getFontMetrics(g2d.getFont());
        
        // Draw text shadow
        g2d.setColor(new Color(0, 0, 0, 128));
        g2d.drawString(gameOver, 
            (SCREEN_WIDTH - metrics.stringWidth(gameOver)) / 2 + 2, 
            SCREEN_HEIGHT / 2 + 2);
        
        // Draw main text
        g2d.setColor(Color.RED);
        g2d.drawString(gameOver, 
            (SCREEN_WIDTH - metrics.stringWidth(gameOver)) / 2, 
            SCREEN_HEIGHT / 2);
        
        // Draw restart instruction
        String restart = "Press SPACE to restart";
        g2d.setFont(new Font("Arial", Font.BOLD, 20));
        metrics = getFontMetrics(g2d.getFont());
        
        g2d.setColor(new Color(0, 0, 0, 128));
        g2d.drawString(restart, 
            (SCREEN_WIDTH - metrics.stringWidth(restart)) / 2 + 1, 
            SCREEN_HEIGHT / 2 + 51);
        
        g2d.setColor(Color.WHITE);
        g2d.drawString(restart, 
            (SCREEN_WIDTH - metrics.stringWidth(restart)) / 2, 
            SCREEN_HEIGHT / 2 + 50);
    }

    private void drawMainMenu(Graphics2D g2d) {
        // Background
        GradientPaint bgGradient = new GradientPaint(
            0, 0, new Color(0, 0, 50),
            SCREEN_WIDTH, SCREEN_HEIGHT, new Color(0, 0, 100)
        );
        g2d.setPaint(bgGradient);
        g2d.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

        // Title
        g2d.setFont(new Font("Arial", Font.BOLD, 60));
        g2d.setColor(new Color(0, 0, 0, 128));
        g2d.drawString("SNAKE GAME", SCREEN_WIDTH/2 - 190, 120);
        g2d.setColor(Color.WHITE);
        g2d.drawString("SNAKE GAME", SCREEN_WIDTH/2 - 192, 118);

        // Menu options
        String[] options = {
            "Play Game",
            "Shop",
            "Skins",
            "Power-ups",
            "Achievements",
            "Daily Rewards"
        };
        
        g2d.setFont(new Font("Arial", Font.BOLD, 30));
        for (int i = 0; i < options.length; i++) {
            if (i == hoveredOption) {
                // Draw hover effect
                g2d.setColor(new Color(255, 255, 0, 50));
                g2d.fill(menuButtons.get(i));
                g2d.setColor(Color.YELLOW);
            } else {
                g2d.setColor(Color.WHITE);
            }
            g2d.drawString(options[i], SCREEN_WIDTH/2 - 80, 250 + i * 50);
        }

        // Show coins
        g2d.setFont(new Font("Arial", Font.BOLD, 24));
        g2d.setColor(Color.YELLOW);
        g2d.drawString("Coins: " + playerCoins, 20, 40);
    }

    private void drawShop(Graphics2D g2d) {
        // Background
        g2d.setColor(new Color(0, 0, 40));
        g2d.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

        // Title
        g2d.setFont(new Font("Arial", Font.BOLD, 40));
        g2d.setColor(Color.WHITE);
        g2d.drawString("SHOP", SCREEN_WIDTH/2 - 60, 60);

        // Available items
        g2d.setFont(new Font("Arial", Font.PLAIN, 24));
        int y = 150;
        for (int i = 0; i < levelPacks.size(); i++) {
            LevelPack pack = levelPacks.get(i);
            if (i == selectedOption) {
                g2d.setColor(Color.YELLOW);
                g2d.drawString("> ", 180, y);
            }
            g2d.setColor(pack.isUnlocked ? Color.GREEN : Color.WHITE);
            g2d.drawString(pack.name + " - " + pack.price + " coins", 200, y);
            y += 40;
        }

        // Instructions
        g2d.setColor(Color.GRAY);
        g2d.setFont(new Font("Arial", Font.PLAIN, 20));
        g2d.drawString("Press ENTER to purchase", SCREEN_WIDTH/2 - 100, SCREEN_HEIGHT - 60);
        g2d.drawString("Press ESC to return", SCREEN_WIDTH/2 - 80, SCREEN_HEIGHT - 30);
    }

    private void drawSkinsMenu(Graphics2D g2d) {
        g2d.setColor(new Color(0, 0, 40));
        g2d.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

        g2d.setFont(new Font("Arial", Font.BOLD, 40));
        g2d.setColor(Color.WHITE);
        g2d.drawString("SKINS", SCREEN_WIDTH/2 - 70, 60);

        int y = 150;
        for (int i = 0; i < availableSkins.size(); i++) {
            SnakeSkin skin = availableSkins.get(i);
            
            // Preview box
            g2d.setColor(skin.bodyColor);
            g2d.fillRect(150, y - 20, 30, 30);
            g2d.setColor(skin.headColor);
            g2d.fillRect(180, y - 20, 30, 30);

            // Name and price
            if (i == selectedOption) {
                g2d.setColor(Color.YELLOW);
                g2d.drawString("> ", 220, y);
            }
            g2d.setColor(skin.isUnlocked ? Color.GREEN : Color.WHITE);
            String price = skin.isPremium ? " - " + skin.price + " coins" : " (Free)";
            g2d.drawString(skin.name + price, 240, y);
            
            y += 50;
        }
    }

    private void drawPowerUpsMenu(Graphics2D g2d) {
        g2d.setColor(new Color(0, 0, 40));
        g2d.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

        g2d.setFont(new Font("Arial", Font.BOLD, 40));
        g2d.setColor(Color.WHITE);
        g2d.drawString("POWER-UPS", SCREEN_WIDTH/2 - 100, 60);

        int y = 150;
        for (PowerUp powerUp : powerUps) {
            if (powerUp.isActive && !powerUp.isExpired()) {
                g2d.setColor(Color.GREEN);
                int timeLeft = (int)((powerUp.duration * 1000 - 
                    (System.currentTimeMillis() - powerUp.activationTime)) / 1000);
                g2d.drawString(powerUp.name + " (" + timeLeft + "s)", 200, y);
            } else {
                g2d.setColor(Color.WHITE);
                g2d.drawString(powerUp.name + " - " + powerUp.price + " coins", 200, y);
            }
            y += 40;
        }
    }

    public static void main(String[] args) {
    	
        JFrame frame = new JFrame("Snake Game");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.add(new Advpattern1());
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        ImageIcon image=new ImageIcon("logo432.jpg");
        frame.setIconImage(image.getImage());
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        Point click = e.getPoint();
        
        switch (currentMenu) {
            case MENU_MAIN:
                for (int i = 0; i < menuButtons.size(); i++) {
                    if (menuButtons.get(i).contains(click)) {
                        selectedOption = i;
                        currentMenu = i + 1;
                        repaint();
                        return;
                    }
                }
                break;
                
            case MENU_PLAY:
                if (backButton.contains(click)) {
                    currentMenu = MENU_MAIN;
                    repaint();
                }
                // Add level selection click handling
                if (inLevelSelect) {
                    handleLevelSelectClick(click);
                }
                break;
                
            // Add cases for other menus...
        }
    }

    private void handleLevelSelectClick(Point click) {
        for (int i = 1; i <= MAX_LEVEL; i++) {
            Rectangle levelButton = new Rectangle(
                SCREEN_WIDTH/2 - 100,
                80 + (i * 40),
                200,
                35
            );
            if (levelButton.contains(click) && i <= highestUnlockedLevel) {
                currentLevel = i;
                inLevelSelect = false;
                startGame();
                repaint();
            }
        }
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        Point mousePos = e.getPoint();
        
        switch (currentMenu) {
            case MENU_MAIN:
                hoveredOption = -1;
                for (int i = 0; i < menuButtons.size(); i++) {
                    if (menuButtons.get(i).contains(mousePos)) {
                        hoveredOption = i;
                        selectedOption = i;
                        repaint();
                        break;
                    }
                }
                break;
                
            // Add cases for other menus...
        }
    }

    // Add snake control via mouse/touchpad when in game
    @Override
    public void mouseDragged(MouseEvent e) {
        if (currentMenu == MENU_PLAY && !inLevelSelect && running) {
            Point currentMouse = e.getPoint();
            if (lastMousePosition != null) {
                int dx = currentMouse.x - lastMousePosition.x;
                int dy = currentMouse.y - lastMousePosition.y;
                
                // Determine direction based on drag
                if (Math.abs(dx) > Math.abs(dy)) {
                    // Horizontal movement
                    if (dx > 0 && direction != 'L') direction = 'R';
                    else if (dx < 0 && direction != 'R') direction = 'L';
                } else {
                    // Vertical movement
                    if (dy > 0 && direction != 'U') direction = 'D';
                    else if (dy < 0 && direction != 'D') direction = 'U';
                }
            }
            lastMousePosition = currentMouse;
        }
    }

    // Required empty implementations for MouseListener
    @Override
    public void mousePressed(MouseEvent e) {}

    @Override
    public void mouseReleased(MouseEvent e) {
        isDragging = false;
        lastMousePosition = null;
    }

    @Override
    public void mouseEntered(MouseEvent e) {}

    @Override
    public void mouseExited(MouseEvent e) {}

    private void drawGame(Graphics2D g2d) {
        if (running || levelComplete) {
            // Draw background
            drawBackgroundEffect(g2d);
            
            // Draw obstacles
            drawEnhancedObstacles(g2d);
            
            // Draw food
            if (food != null) {
                drawEnhancedFood(g2d);
            }
            
            // Draw snake
            if (!snakeBody.isEmpty()) {
                updateSmoothSnakeBody();
                drawEnhancedSnake(g2d);
            }
            
            // Update and draw particles
            updateAndDrawParticles(g2d);
            
            // Draw HUD
            drawEnhancedHUD(g2d);
            
            if (levelComplete) {
                showEnhancedLevelComplete(g2d);
            }
        } else {
            showEnhancedGameOver(g2d);
        }
    }

    private void handleGameInput(KeyEvent e) {
        if (inLevelSelect) {
            switch (e.getKeyCode()) {
                case KeyEvent.VK_UP:
                    if (currentLevel > 1) currentLevel--;
                    break;
                case KeyEvent.VK_DOWN:
                    if (currentLevel < highestUnlockedLevel) currentLevel++;
                    break;
                case KeyEvent.VK_ENTER:
                    if (currentLevel <= highestUnlockedLevel) {
                        inLevelSelect = false;
                        startGame();
                    }
                    break;
                case KeyEvent.VK_ESCAPE:
                    currentMenu = MENU_MAIN;
                    break;
            }
        } else {
            switch (e.getKeyCode()) {
                case KeyEvent.VK_LEFT:
                    if (direction != 'R') direction = 'L';
                    break;
                case KeyEvent.VK_RIGHT:
                    if (direction != 'L') direction = 'R';
                    break;
                case KeyEvent.VK_UP:
                    if (direction != 'D') direction = 'U';
                    break;
                case KeyEvent.VK_DOWN:
                    if (direction != 'U') direction = 'D';
                    break;
                case KeyEvent.VK_SPACE:
                    if (!running) {
                        startGame();
                    }
                    break;
                case KeyEvent.VK_ESCAPE:
                    currentMenu = MENU_MAIN;
                    timer.stop();
                    break;
            }
        }
        repaint();
    }

    private void handleShopInput(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_ESCAPE:
                currentMenu = MENU_MAIN;
                break;
        }
        repaint();
    }

    private void handleSkinsInput(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_ESCAPE:
                currentMenu = MENU_MAIN;
                break;
        }
        repaint();
    }

    private void handlePowerUpsInput(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_ESCAPE:
                currentMenu = MENU_MAIN;
                break;
        }
        repaint();
    }

    private void handleAchievementsInput(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_ESCAPE:
                currentMenu = MENU_MAIN;
                break;
        }
        repaint();
    }

    private void handleDailyRewardsInput(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_ESCAPE:
                currentMenu = MENU_MAIN;
                break;
        }
        repaint();
    }

    private void drawAchievements(Graphics2D g2d) {
        // Background
        g2d.setColor(new Color(0, 0, 40));
        g2d.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

        // Title
        g2d.setFont(new Font("Arial", Font.BOLD, 40));
        g2d.setColor(Color.WHITE);
        g2d.drawString("ACHIEVEMENTS", SCREEN_WIDTH/2 - 140, 60);

        // Draw achievements list
        g2d.setFont(new Font("Arial", Font.PLAIN, 24));
        int y = 150;
        
        // Example achievements
        String[] achievements = {
            "Speed Demon - Complete level 5 under 2 minutes",
            "Perfect Run - Complete a level without hitting walls",
            "Collector - Collect 100 food items total",
            "Master Snake - Complete all levels",
            "Quick Reflexes - Reach maximum speed"
        };
        
        for (int i = 0; i < achievements.length; i++) {
            // Achievement box
            g2d.setColor(new Color(0, 0, 60));
            g2d.fillRect(100, y - 30, SCREEN_WIDTH - 200, 40);
            
            // Achievement text
            g2d.setColor(Color.WHITE);
            g2d.drawString(achievements[i], 120, y);
            
            y += 60;
        }

        // Draw back button
        drawBackButton(g2d);
    }

    private void drawDailyRewards(Graphics2D g2d) {
        // Background
        g2d.setColor(new Color(0, 0, 40));
        g2d.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

        // Title
        g2d.setFont(new Font("Arial", Font.BOLD, 40));
        g2d.setColor(Color.WHITE);
        g2d.drawString("DAILY REWARDS", SCREEN_WIDTH/2 - 140, 60);

        // Draw daily rewards
        g2d.setFont(new Font("Arial", Font.PLAIN, 24));
        int y = 150;
        
        String[] rewards = {
            "Day 1: 50 Coins",
            "Day 2: 100 Coins",
            "Day 3: New Skin",
            "Day 4: 200 Coins",
            "Day 5: Power-up Bundle",
            "Day 6: 300 Coins",
            "Day 7: Premium Skin"
        };

        int boxWidth = 300;
        int boxHeight = 60;
        int startX = (SCREEN_WIDTH - boxWidth) / 2;

        for (int i = 0; i < rewards.length; i++) {
            // Reward box
            g2d.setColor(new Color(0, 0, 60));
            g2d.fillRect(startX, y - 40, boxWidth, boxHeight);
            
            // Box border
            g2d.setColor(Color.YELLOW);
            g2d.drawRect(startX, y - 40, boxWidth, boxHeight);
            
            // Reward text
            g2d.setColor(Color.WHITE);
            g2d.drawString(rewards[i], startX + 20, y);
            
            y += 80;
        }

        // Instructions
        g2d.setFont(new Font("Arial", Font.BOLD, 20));
        g2d.setColor(Color.GRAY);
        g2d.drawString("Come back daily to claim your rewards!", 
            SCREEN_WIDTH/2 - 150, SCREEN_HEIGHT - 60);

        // Draw back button
        drawBackButton(g2d);
    }

    private void drawBackButton(Graphics2D g2d) {
        g2d.setColor(new Color(40, 40, 40));
        g2d.fill(backButton);
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 20));
        g2d.drawString("Back", backButton.x + 25, backButton.y + 22);
    }
}