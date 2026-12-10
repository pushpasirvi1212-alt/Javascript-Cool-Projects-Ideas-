import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Random;

public class PongGame extends JPanel implements ActionListener, KeyListener {
    private static final int WIDTH = 800;
    private static final int HEIGHT = 500;
    private static final int PADDLE_WIDTH = 14;
    private static final int PADDLE_HEIGHT = 85;
    private static final int BALL_SIZE = 16;
    private static final int WIN_SCORE = 7;

    private int player1Y = HEIGHT / 2 - PADDLE_HEIGHT / 2;
    private int player2Y = HEIGHT / 2 - PADDLE_HEIGHT / 2;
    private int ballX = WIDTH / 2 - BALL_SIZE / 2;
    private int ballY = HEIGHT / 2 - BALL_SIZE / 2;
    private double ballVelX = 5.0;
    private double ballVelY = 3.5;

    private int score1 = 0;
    private int score2 = 0;

    private boolean wPressed, sPressed, upPressed, downPressed;
    private boolean twoPlayer = false;
    private boolean paused = false;
    private boolean gameOver = false;
    private String winnerText = "";

    private final Timer timer;
    private final Random random = new Random();

    public PongGame() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(new Color(15, 23, 42));
        setFocusable(true);
        addKeyListener(this);
        resetBall(true);
        timer = new Timer(16, this);
        timer.start();
    }

    private void resetBall(boolean toRight) {
        ballX = WIDTH / 2 - BALL_SIZE / 2;
        ballY = HEIGHT / 2 - BALL_SIZE / 2;
        double speed = 5.2;
        double angle = (random.nextDouble() * 0.8) - 0.4; // -0.4 to +0.4 rad
        ballVelX = (toRight ? 1 : -1) * speed * Math.cos(angle);
        ballVelY = speed * Math.sin(angle);
    }

    private void restartGame() {
        score1 = 0;
        score2 = 0;
        player1Y = HEIGHT / 2 - PADDLE_HEIGHT / 2;
        player2Y = HEIGHT / 2 - PADDLE_HEIGHT / 2;
        gameOver = false;
        paused = false;
        winnerText = "";
        resetBall(random.nextBoolean());
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (paused || gameOver) {
            repaint();
            return;
        }

        int paddleSpeed = 7;
        if (wPressed && player1Y > 0) player1Y -= paddleSpeed;
        if (sPressed && player1Y < HEIGHT - PADDLE_HEIGHT) player1Y += paddleSpeed;

        if (twoPlayer) {
            if (upPressed && player2Y > 0) player2Y -= paddleSpeed;
            if (downPressed && player2Y < HEIGHT - PADDLE_HEIGHT) player2Y += paddleSpeed;
        } else {
            int paddleCenter = player2Y + PADDLE_HEIGHT / 2;
            int ballCenter = ballY + BALL_SIZE / 2;
            int aiSpeed = 5;
            if (ballVelX > 0) {
                if (paddleCenter < ballCenter - 10 && player2Y < HEIGHT - PADDLE_HEIGHT) {
                    player2Y += aiSpeed;
                } else if (paddleCenter > ballCenter + 10 && player2Y > 0) {
                    player2Y -= aiSpeed;
                }
            }
        }

        ballX += (int) Math.round(ballVelX);
        ballY += (int) Math.round(ballVelY);

        if (ballY <= 0) {
            ballY = 0;
            ballVelY = -ballVelY;
        } else if (ballY >= HEIGHT - BALL_SIZE) {
            ballY = HEIGHT - BALL_SIZE;
            ballVelY = -ballVelY;
        }

        Rectangle ballRect = new Rectangle(ballX, ballY, BALL_SIZE, BALL_SIZE);
        Rectangle p1Rect = new Rectangle(24, player1Y, PADDLE_WIDTH, PADDLE_HEIGHT);
        Rectangle p2Rect = new Rectangle(WIDTH - 24 - PADDLE_WIDTH, player2Y, PADDLE_WIDTH, PADDLE_HEIGHT);

        if (ballRect.intersects(p1Rect) && ballVelX < 0) {
            ballX = 24 + PADDLE_WIDTH;
            double rel = ((ballY + BALL_SIZE / 2.0) - (player1Y + PADDLE_HEIGHT / 2.0)) / (PADDLE_HEIGHT / 2.0);
            double speed = Math.min(11.5, Math.hypot(ballVelX, ballVelY) * 1.05);
            double angle = rel * (Math.PI / 3.2);
            ballVelX = speed * Math.cos(angle);
            ballVelY = speed * Math.sin(angle);
        } else if (ballRect.intersects(p2Rect) && ballVelX > 0) {
            ballX = WIDTH - 24 - PADDLE_WIDTH - BALL_SIZE;
            double rel = ((ballY + BALL_SIZE / 2.0) - (player2Y + PADDLE_HEIGHT / 2.0)) / (PADDLE_HEIGHT / 2.0);
            double speed = Math.min(11.5, Math.hypot(ballVelX, ballVelY) * 1.05);
            double angle = rel * (Math.PI / 3.2);
            ballVelX = -speed * Math.cos(angle);
            ballVelY = speed * Math.sin(angle);
        }

        if (ballX < -BALL_SIZE) {
            score2++;
            checkWin();
            if (!gameOver) resetBall(true);
        } else if (ballX > WIDTH) {
            score1++;
            checkWin();
            if (!gameOver) resetBall(false);
        }

        repaint();
    }

    private void checkWin() {
        if (score1 >= WIN_SCORE) {
            gameOver = true;
            winnerText = "Player 1 Wins!";
        } else if (score2 >= WIN_SCORE) {
            gameOver = true;
            winnerText = twoPlayer ? "Player 2 Wins!" : "CPU Wins!";
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Center dashed net
        g2.setColor(new Color(51, 65, 85));
        for (int y = 10; y < HEIGHT; y += 26) {
            g2.fillRect(WIDTH / 2 - 2, y, 4, 14);
        }

        // Scores
        g2.setColor(new Color(226, 232, 240));
        g2.setFont(new Font("SansSerif", Font.BOLD, 44));
        g2.drawString(String.valueOf(score1), WIDTH / 2 - 75, 58);
        g2.drawString(String.valueOf(score2), WIDTH / 2 + 48, 58);

        // Mode & controls hint
        g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2.setColor(new Color(148, 163, 184));
        String modeStr = twoPlayer ? "Mode: 2 Players (Press M for 1P CPU)" : "Mode: 1P vs CPU (Press M for 2P)";
        g2.drawString(modeStr + "  |  W/S & Up/Down  |  P: Pause  |  R: Restart", 18, HEIGHT - 14);

        // Paddles
        g2.setColor(new Color(56, 189, 248));
        g2.fillRoundRect(24, player1Y, PADDLE_WIDTH, PADDLE_HEIGHT, 8, 8);

        g2.setColor(new Color(244, 114, 182));
        g2.fillRoundRect(WIDTH - 24 - PADDLE_WIDTH, player2Y, PADDLE_WIDTH, PADDLE_HEIGHT, 8, 8);

        // Ball
        g2.setColor(new Color(250, 204, 21));
        g2.fillOval(ballX, ballY, BALL_SIZE, BALL_SIZE);

        // Overlays
        if (paused && !gameOver) {
            drawCenterBanner(g2, "PAUSED", "Press P to Resume");
        } else if (gameOver) {
            drawCenterBanner(g2, winnerText, "Press R to Play Again");
        }
    }

    private void drawCenterBanner(Graphics2D g2, String title, String subtitle) {
        g2.setColor(new Color(15, 23, 42, 210));
        g2.fillRoundRect(WIDTH / 2 - 180, HEIGHT / 2 - 65, 360, 130, 16, 16);
        g2.setColor(new Color(56, 189, 248));
        g2.drawRoundRect(WIDTH / 2 - 180, HEIGHT / 2 - 65, 360, 130, 16, 16);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 30));
        FontMetrics fm1 = g2.getFontMetrics();
        g2.drawString(title, WIDTH / 2 - fm1.stringWidth(title) / 2, HEIGHT / 2 - 10);

        g2.setColor(new Color(148, 163, 184));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
        FontMetrics fm2 = g2.getFontMetrics();
        g2.drawString(subtitle, WIDTH / 2 - fm2.stringWidth(subtitle) / 2, HEIGHT / 2 + 28);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W -> wPressed = true;
            case KeyEvent.VK_S -> sPressed = true;
            case KeyEvent.VK_UP -> upPressed = true;
            case KeyEvent.VK_DOWN -> downPressed = true;
            case KeyEvent.VK_P -> paused = !paused;
            case KeyEvent.VK_R -> restartGame();
            case KeyEvent.VK_M -> {
                twoPlayer = !twoPlayer;
                restartGame();
            }
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W -> wPressed = false;
            case KeyEvent.VK_S -> sPressed = false;
            case KeyEvent.VK_UP -> upPressed = false;
            case KeyEvent.VK_DOWN -> downPressed = false;
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Pong Game");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            frame.add(new PongGame());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
