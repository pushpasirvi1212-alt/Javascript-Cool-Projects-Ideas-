import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class RacingGame extends JPanel implements ActionListener, KeyListener {
    private static final int WIDTH = 500;
    private static final int HEIGHT = 680;
    private static final int ROAD_LEFT = 85;
    private static final int ROAD_RIGHT = WIDTH - 85;
    private static final int ROAD_WIDTH = ROAD_RIGHT - ROAD_LEFT;
    private static final int CAR_WIDTH = 44;
    private static final int CAR_HEIGHT = 78;

    private int playerX = WIDTH / 2 - CAR_WIDTH / 2;
    private final int playerY = HEIGHT - CAR_HEIGHT - 36;
    private int roadOffset = 0;
    private double speed = 6.5;
    private int score = 0;
    private int highScore = 0;
    private int nitro = 100;
    private boolean nitroActive = false;

    private boolean leftPressed, rightPressed, upPressed, downPressed, spacePressed;
    private boolean gameOver = false;
    private boolean paused = false;

    private final List<EnemyCar> enemies = new ArrayList<>();
    private final List<Coin> coins = new ArrayList<>();
    private final Random random = new Random();
    private final Timer timer;
    private int spawnCooldown = 0;
    private int coinCooldown = 0;

    private static class EnemyCar {
        int x, y;
        double speedOffset;
        Color color;

        EnemyCar(int x, int y, double speedOffset, Color color) {
            this.x = x;
            this.y = y;
            this.speedOffset = speedOffset;
            this.color = color;
        }
    }

    private static class Coin {
        int x, y;

        Coin(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    public RacingGame() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(new Color(22, 101, 52));
        setFocusable(true);
        addKeyListener(this);
        timer = new Timer(16, this);
        timer.start();
    }

    private void restartGame() {
        playerX = WIDTH / 2 - CAR_WIDTH / 2;
        speed = 6.5;
        score = 0;
        nitro = 100;
        nitroActive = false;
        gameOver = false;
        paused = false;
        enemies.clear();
        coins.clear();
        spawnCooldown = 20;
        coinCooldown = 40;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (paused || gameOver) {
            repaint();
            return;
        }

        // Speed & Nitro control
        double baseSpeed = 6.5 + Math.min(8.5, score / 450.0);
        if (upPressed) baseSpeed += 2.5;
        if (downPressed) baseSpeed = Math.max(3.5, baseSpeed - 2.5);

        if (spacePressed && nitro > 0) {
            nitroActive = true;
            speed = baseSpeed + 5.5;
            nitro = Math.max(0, nitro - 1);
        } else {
            nitroActive = false;
            speed = baseSpeed;
            if (nitro < 100 && random.nextInt(3) == 0) {
                nitro++;
            }
        }

        // Move player horizontally
        int steerSpeed = 7;
        if (leftPressed && playerX > ROAD_LEFT + 8) {
            playerX -= steerSpeed;
        }
        if (rightPressed && playerX < ROAD_RIGHT - CAR_WIDTH - 8) {
            playerX += steerSpeed;
        }

        // Scroll road
        roadOffset = (roadOffset + (int) Math.round(speed)) % 60;
        score += (int) Math.max(1, speed / 3);
        if (score > highScore) highScore = score;

        // Spawn traffic
        spawnCooldown--;
        if (spawnCooldown <= 0) {
            int laneWidth = ROAD_WIDTH / 3;
            int lane = random.nextInt(3);
            int ex = ROAD_LEFT + lane * laneWidth + (laneWidth - CAR_WIDTH) / 2;
            Color[] colors = {
                new Color(239, 68, 68),
                new Color(245, 158, 11),
                new Color(168, 85, 247),
                new Color(236, 72, 153),
                new Color(20, 184, 166)
            };
            enemies.add(new EnemyCar(ex, -CAR_HEIGHT - 20, 1.5 + random.nextDouble() * 2.0, colors[random.nextInt(colors.length)]));
            spawnCooldown = Math.max(26, 62 - (int) (speed * 2.2));
        }

        // Spawn coins / nitro pickups
        coinCooldown--;
        if (coinCooldown <= 0) {
            int cx = ROAD_LEFT + 20 + random.nextInt(ROAD_WIDTH - 40);
            coins.add(new Coin(cx, -30));
            coinCooldown = 55 + random.nextInt(45);
        }

        Rectangle playerRect = new Rectangle(playerX + 4, playerY + 4, CAR_WIDTH - 8, CAR_HEIGHT - 8);

        // Update enemies
        Iterator<EnemyCar> enemyIt = enemies.iterator();
        while (enemyIt.hasNext()) {
            EnemyCar ec = enemyIt.next();
            ec.y += (int) Math.round(speed - ec.speedOffset);
            Rectangle enemyRect = new Rectangle(ec.x + 4, ec.y + 4, CAR_WIDTH - 8, CAR_HEIGHT - 8);
            if (playerRect.intersects(enemyRect)) {
                gameOver = true;
            }
            if (ec.y > HEIGHT + 40) {
                enemyIt.remove();
            }
        }

        // Update coins
        Iterator<Coin> coinIt = coins.iterator();
        while (coinIt.hasNext()) {
            Coin c = coinIt.next();
            c.y += (int) Math.round(speed);
            Rectangle coinRect = new Rectangle(c.x - 12, c.y - 12, 24, 24);
            if (playerRect.intersects(coinRect)) {
                score += 100;
                nitro = Math.min(100, nitro + 20);
                if (score > highScore) highScore = score;
                coinIt.remove();
            } else if (c.y > HEIGHT + 30) {
                coinIt.remove();
            }
        }

        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Grass borders & road
        g2.setColor(new Color(30, 41, 59));
        g2.fillRect(ROAD_LEFT, 0, ROAD_WIDTH, HEIGHT);

        // Red/white racing curbs
        for (int y = -60 + roadOffset; y < HEIGHT; y += 30) {
            boolean red = ((y - roadOffset) / 30) % 2 == 0;
            g2.setColor(red ? new Color(220, 38, 38) : Color.WHITE);
            g2.fillRect(ROAD_LEFT - 10, y, 10, 30);
            g2.fillRect(ROAD_RIGHT, y, 10, 30);
        }

        // Dashed lane dividers
        g2.setColor(new Color(226, 232, 240, 180));
        int lane1X = ROAD_LEFT + ROAD_WIDTH / 3;
        int lane2X = ROAD_LEFT + (2 * ROAD_WIDTH) / 3;
        for (int y = -60 + roadOffset; y < HEIGHT; y += 60) {
            g2.fillRect(lane1X - 3, y, 6, 32);
            g2.fillRect(lane2X - 3, y, 6, 32);
        }

        // Coins
        for (Coin c : coins) {
            g2.setColor(new Color(250, 204, 21));
            g2.fillOval(c.x - 11, c.y - 11, 22, 22);
            g2.setColor(new Color(161, 98, 7));
            g2.drawOval(c.x - 11, c.y - 11, 22, 22);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.drawString("$", c.x - 4, c.y + 4);
        }

        // Enemy cars
        for (EnemyCar ec : enemies) {
            drawCar(g2, ec.x, ec.y, ec.color, false);
        }

        // Player car
        drawCar(g2, playerX, playerY, new Color(56, 189, 248), true);

        // Nitro flame effect
        if (nitroActive && !gameOver) {
            g2.setColor(new Color(249, 115, 22));
            g2.fillOval(playerX + 10, playerY + CAR_HEIGHT - 2, 10, 18 + random.nextInt(10));
            g2.fillOval(playerX + CAR_WIDTH - 20, playerY + CAR_HEIGHT - 2, 10, 18 + random.nextInt(10));
        }

        // HUD Bar
        g2.setColor(new Color(15, 23, 42, 215));
        g2.fillRoundRect(14, 12, WIDTH - 28, 52, 12, 12);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        g2.drawString("SCORE: " + score, 28, 34);
        g2.drawString("BEST: " + highScore, 28, 54);

        // Nitro bar
        g2.drawString("NITRO", WIDTH - 175, 34);
        g2.setColor(new Color(51, 65, 85));
        g2.fillRoundRect(WIDTH - 175, 40, 145, 14, 8, 8);
        g2.setColor(nitroActive ? new Color(249, 115, 22) : new Color(56, 189, 248));
        g2.fillRoundRect(WIDTH - 175, 40, (int) (145 * (nitro / 100.0)), 14, 8, 8);

        // Bottom controls hint
        g2.setColor(new Color(241, 245, 249));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.drawString("Arrows / A-D: Steer  |  Space: Nitro  |  P: Pause  |  R: Restart", 95, HEIGHT - 10);

        if (paused && !gameOver) {
            drawOverlay(g2, "PAUSED", "Press P to Resume");
        } else if (gameOver) {
            drawOverlay(g2, "CRASHED!", "Score: " + score + "  |  Press R to Race Again");
        }
    }

    private void drawCar(Graphics2D g2, int x, int y, Color bodyColor, boolean isPlayer) {
        // Wheels
        g2.setColor(new Color(15, 23, 42));
        g2.fillRoundRect(x - 4, y + 10, 6, 16, 4, 4);
        g2.fillRoundRect(x + CAR_WIDTH - 2, y + 10, 6, 16, 4, 4);
        g2.fillRoundRect(x - 4, y + CAR_HEIGHT - 26, 6, 16, 4, 4);
        g2.fillRoundRect(x + CAR_WIDTH - 2, y + CAR_HEIGHT - 26, 6, 16, 4, 4);

        // Car body
        g2.setColor(bodyColor);
        g2.fillRoundRect(x, y, CAR_WIDTH, CAR_HEIGHT, 14, 14);

        // Racing stripe for player
        if (isPlayer) {
            g2.setColor(Color.WHITE);
            g2.fillRect(x + CAR_WIDTH / 2 - 3, y + 4, 6, CAR_HEIGHT - 8);
        }

        // Windshield
        g2.setColor(new Color(15, 23, 42, 210));
        int glassY = isPlayer ? y + 16 : y + CAR_HEIGHT - 32;
        g2.fillRoundRect(x + 6, glassY, CAR_WIDTH - 12, 16, 6, 6);

        // Headlights
        g2.setColor(new Color(254, 240, 138));
        int lightY = isPlayer ? y + 2 : y + CAR_HEIGHT - 6;
        g2.fillOval(x + 6, lightY, 8, 5);
        g2.fillOval(x + CAR_WIDTH - 14, lightY, 8, 5);
    }

    private void drawOverlay(Graphics2D g2, String title, String subtitle) {
        g2.setColor(new Color(15, 23, 42, 220));
        g2.fillRoundRect(WIDTH / 2 - 175, HEIGHT / 2 - 60, 350, 120, 16, 16);
        g2.setColor(new Color(56, 189, 248));
        g2.drawRoundRect(WIDTH / 2 - 175, HEIGHT / 2 - 60, 350, 120, 16, 16);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 28));
        FontMetrics fm1 = g2.getFontMetrics();
        g2.drawString(title, WIDTH / 2 - fm1.stringWidth(title) / 2, HEIGHT / 2 - 8);

        g2.setColor(new Color(148, 163, 184));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        FontMetrics fm2 = g2.getFontMetrics();
        g2.drawString(subtitle, WIDTH / 2 - fm2.stringWidth(subtitle) / 2, HEIGHT / 2 + 26);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> leftPressed = true;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> rightPressed = true;
            case KeyEvent.VK_UP, KeyEvent.VK_W -> upPressed = true;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> downPressed = true;
            case KeyEvent.VK_SPACE -> spacePressed = true;
            case KeyEvent.VK_P -> paused = !paused;
            case KeyEvent.VK_R -> restartGame();
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> leftPressed = false;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> rightPressed = false;
            case KeyEvent.VK_UP, KeyEvent.VK_W -> upPressed = false;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> downPressed = false;
            case KeyEvent.VK_SPACE -> spacePressed = false;
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Turbo Highway Racing");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            frame.add(new RacingGame());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
