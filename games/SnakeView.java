package com.example.juegomacia.games;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

public class SnakeView extends View {

    public interface GameCallback {
        void onScoreChanged(int score);
        void onGameOver(int score);
    }

    public static final int UP    = 0;
    public static final int DOWN  = 1;
    public static final int LEFT  = 2;
    public static final int RIGHT = 3;

    private static final int COLS       = 16;
    private static final int ROWS       = 24;
    private static final int TICK_START = 350;  // ms inicial (lento)
    private static final int TICK_MIN   = 110;  // ms mínimo (rápido)
    private static final int SPEED_STEP = 3;    // manzanas por cada aceleración
    private static final int SPEED_DEC  = 18;   // ms que se resta por escalón

    // Colores pastel
    private static final int COLOR_BG          = Color.parseColor("#1E1E2E");
    private static final int COLOR_BOARD        = Color.parseColor("#252535");
    private static final int COLOR_GRID         = Color.parseColor("#2E2E42");
    private static final int COLOR_BORDER       = Color.parseColor("#A78BCA");
    private static final int COLOR_HEAD_TOP     = Color.parseColor("#A8E6A3");
    private static final int COLOR_HEAD_BOT     = Color.parseColor("#6DC96A");
    private static final int COLOR_BODY_TOP     = Color.parseColor("#B8E8B5");
    private static final int COLOR_BODY_BOT     = Color.parseColor("#7DC97A");
    private static final int COLOR_FOOD         = Color.parseColor("#F4A9A8");
    private static final int COLOR_FOOD_SHINE   = Color.parseColor("#F9D0CF");

    private final Paint paintBg     = new Paint();
    private final Paint paintBoard  = new Paint();
    private final Paint paintGrid   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintHead   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBody   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintFood   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintEye    = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Cola de puntos de la serpiente: head=primero
    private final Deque<int[]> snake = new ArrayDeque<>();
    private int[] food = new int[2];
    private int direction    = RIGHT;
    private int nextDirection = RIGHT;
    private int score        = 0;
    private boolean running  = false;
    private boolean gameOver = false;

    private float cellSize, offsetX, offsetY;
    private float deathFlashAlpha = 0f;
    private int   currentTickMs   = TICK_START;  // velocidad actual
    private final Random random = new Random();
    private final GestureDetector gestureDetector;
    private GameCallback callback;

    // RectF reutilizable para evitar allocations en onDraw
    private final RectF rectF = new RectF();

    private final Runnable gameLoop = new Runnable() {
        @Override public void run() {
            if (!running) return;
            tick();
            postDelayed(this, currentTickMs);
        }
    };

    public SnakeView(Context context) {
        super(context);
        gestureDetector = buildGestureDetector(context);
        initPaints();
    }

    public SnakeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        gestureDetector = buildGestureDetector(context);
        initPaints();
    }

    private void initPaints() {
        paintBg.setColor(COLOR_BG);

        paintBoard.setColor(COLOR_BOARD);

        paintGrid.setColor(COLOR_GRID);
        paintGrid.setStyle(Paint.Style.STROKE);
        paintGrid.setStrokeWidth(0.8f);

        paintBorder.setColor(COLOR_BORDER);
        paintBorder.setStyle(Paint.Style.STROKE);
        paintBorder.setStrokeWidth(3f);

        paintFood.setColor(COLOR_FOOD);
        paintFood.setAntiAlias(true);

        paintEye.setColor(Color.BLACK);
        paintEye.setAntiAlias(true);
    }

    private GestureDetector buildGestureDetector(Context context) {
        return new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            private static final int SWIPE_MIN = 50;

            @Override public boolean onDown(MotionEvent e) { return true; }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vX, float vY) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > Math.abs(dy)) {
                    if (Math.abs(dx) > SWIPE_MIN) { setDirection(dx > 0 ? RIGHT : LEFT); return true; }
                } else {
                    if (Math.abs(dy) > SWIPE_MIN) { setDirection(dy > 0 ? DOWN : UP); return true; }
                }
                return false;
            }
        });
    }

    public void setGameCallback(GameCallback cb) { this.callback = cb; }

    public void startGame() {
        snake.clear();
        direction = RIGHT; nextDirection = RIGHT;
        score = 0; gameOver = false; currentTickMs = TICK_START;
        int midR = ROWS / 2, midC = COLS / 2;
        snake.addFirst(new int[]{midR, midC});
        snake.addLast(new int[]{midR, midC - 1});
        snake.addLast(new int[]{midR, midC - 2});
        spawnFood();
        running = true;
        removeCallbacks(gameLoop);
        postDelayed(gameLoop, currentTickMs);  // primer tick con el delay correcto
        invalidate();
    }

    public void pauseGame()  { running = false; removeCallbacks(gameLoop); }
    public void resumeGame() {
        if (!gameOver) {
            running = true;
            removeCallbacks(gameLoop);
            postDelayed(gameLoop, currentTickMs);  // reanudar también con delay
        }
    }

    private void setDirection(int dir) {
        if (dir == UP    && direction == DOWN)  return;
        if (dir == DOWN  && direction == UP)    return;
        if (dir == LEFT  && direction == RIGHT) return;
        if (dir == RIGHT && direction == LEFT)  return;
        nextDirection = dir;
    }

    public void moveUp()    { setDirection(UP); }
    public void moveDown()  { setDirection(DOWN); }
    public void moveLeft()  { setDirection(LEFT); }
    public void moveRight() { setDirection(RIGHT); }

    private void tick() {
        if (gameOver || snake.isEmpty()) return;
        direction = nextDirection;
        int[] head = snake.peekFirst();
        if (head == null) return;
        int newR = head[0], newC = head[1];
        switch (direction) {
            case UP:    newR--; break;
            case DOWN:  newR++; break;
            case LEFT:  newC--; break;
            case RIGHT: newC++; break;
        }
        if (newR < 0 || newR >= ROWS || newC < 0 || newC >= COLS) { endGame(); return; }
        for (int[] seg : snake) {
            if (seg[0] == newR && seg[1] == newC) { endGame(); return; }
        }
        snake.addFirst(new int[]{newR, newC});
        if (newR == food[0] && newC == food[1]) {
            score += 10;
            // Acelerar cada SPEED_STEP manzanas
            int apples = score / 10;
            if (apples % SPEED_STEP == 0) {
                currentTickMs = Math.max(TICK_MIN, currentTickMs - SPEED_DEC);
            }
            if (callback != null) callback.onScoreChanged(score);
            spawnFood();
        } else {
            snake.removeLast();
        }
        invalidate();
    }

    private void endGame() {
        running = false; gameOver = true;
        removeCallbacks(gameLoop);
        // Animación: flash rojo que se desvanece
        ValueAnimator flash = ValueAnimator.ofFloat(0.55f, 0f);
        flash.setDuration(600);
        flash.setInterpolator(new DecelerateInterpolator());
        flash.addUpdateListener(va -> {
            deathFlashAlpha = (float) va.getAnimatedValue();
            invalidate();
        });
        flash.start();
        invalidate();
        if (callback != null) callback.onGameOver(score);
    }

    private void spawnFood() {
        boolean valid; int r, c;
        do {
            r = random.nextInt(ROWS); c = random.nextInt(COLS); valid = true;
            for (int[] seg : snake) if (seg[0] == r && seg[1] == c) { valid = false; break; }
        } while (!valid);
        food = new int[]{r, c};
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        // Celda cuadrada: el tablero es COLS×ROWS, usar el tamaño mínimo que cabe
        cellSize = Math.min((float) w / COLS, (float) h / ROWS);
        offsetX = (w - cellSize * COLS) / 2f;
        offsetY = (h - cellSize * ROWS) / 2f;
        // Reasignar gradientes ahora que tenemos cellSize
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (cellSize == 0) return;

        float boardW = cellSize * COLS;
        float boardH = cellSize * ROWS;

        // Fondo total
        canvas.drawRect(0, 0, getWidth(), getHeight(), paintBg);

        // Tablero
        rectF.set(offsetX, offsetY, offsetX + boardW, offsetY + boardH);
        canvas.drawRect(rectF, paintBoard);

        // Grid
        for (int i = 0; i <= COLS; i++) {
            float x = offsetX + i * cellSize;
            canvas.drawLine(x, offsetY, x, offsetY + boardH, paintGrid);
        }
        for (int j = 0; j <= ROWS; j++) {
            float y = offsetY + j * cellSize;
            canvas.drawLine(offsetX, y, offsetX + boardW, y, paintGrid);
        }

        // Borde neón del tablero
        rectF.set(offsetX, offsetY, offsetX + boardW, offsetY + boardH);
        canvas.drawRect(rectF, paintBorder);

        // Comida — forma de diamante (rombo)
        drawFood(canvas);

        // Serpiente
        boolean isHead = true;
        int[] prevSeg = null;
        for (int[] seg : snake) {
            drawSegment(canvas, seg, isHead, prevSeg);
            prevSeg = seg;
            isHead = false;
        }

        // Flash rojo de muerte
        if (deathFlashAlpha > 0f) {
            Paint flashPaint = new Paint();
            flashPaint.setColor(Color.RED);
            flashPaint.setAlpha((int)(deathFlashAlpha * 255));
            canvas.drawRect(0, 0, getWidth(), getHeight(), flashPaint);
        }
    }

    private void drawFood(Canvas canvas) {
        float cx = offsetX + food[1] * cellSize + cellSize / 2f;
        float cy = offsetY + food[0] * cellSize + cellSize / 2f;
        float r  = cellSize * 0.38f;

        // Rombo rojo
        Path diamond = new Path();
        diamond.moveTo(cx, cy - r);
        diamond.lineTo(cx + r, cy);
        diamond.lineTo(cx, cy + r);
        diamond.lineTo(cx - r, cy);
        diamond.close();

        paintFood.setColor(COLOR_FOOD);
        paintFood.setStyle(Paint.Style.FILL);
        canvas.drawPath(diamond, paintFood);

        // Brillo
        paintFood.setColor(COLOR_FOOD_SHINE);
        float sr = r * 0.3f;
        canvas.drawCircle(cx - r * 0.2f, cy - r * 0.3f, sr, paintFood);
    }

    private void drawSegment(Canvas canvas, int[] seg, boolean isHead, int[] prev) {
        float l = offsetX + seg[1] * cellSize + 2;
        float t = offsetY + seg[0] * cellSize + 2;
        float r = l + cellSize - 4;
        float b = t + cellSize - 4;
        float radius = cellSize * 0.3f;

        // Gradiente vertical por segmento
        int topColor = isHead ? COLOR_HEAD_TOP : COLOR_BODY_TOP;
        int botColor = isHead ? COLOR_HEAD_BOT : COLOR_BODY_BOT;
        paintHead.setShader(new LinearGradient(l, t, l, b, topColor, botColor, Shader.TileMode.CLAMP));
        paintHead.setStyle(Paint.Style.FILL);

        rectF.set(l, t, r, b);
        canvas.drawRoundRect(rectF, radius, radius, paintHead);

        // Borde neón en la cabeza
        if (isHead) {
            paintBorder.setColor(COLOR_HEAD_TOP);
            paintBorder.setStrokeWidth(1.5f);
            paintBorder.setStyle(Paint.Style.STROKE);
            canvas.drawRoundRect(rectF, radius, radius, paintBorder);
            // Restaurar borde tablero
            paintBorder.setColor(COLOR_BORDER);
            paintBorder.setStrokeWidth(3f);

            // Ojos
            drawEyes(canvas, seg, l, t, r, b);
        }
    }

    private void drawEyes(Canvas canvas, int[] seg, float l, float t, float r, float b) {
        float eyeR = cellSize * 0.1f;
        float ex1, ey1, ex2, ey2;
        float inner = cellSize * 0.25f;
        switch (direction) {
            case RIGHT:
                ex1 = r - inner; ey1 = t + (b - t) * 0.3f;
                ex2 = r - inner; ey2 = t + (b - t) * 0.7f;
                break;
            case LEFT:
                ex1 = l + inner; ey1 = t + (b - t) * 0.3f;
                ex2 = l + inner; ey2 = t + (b - t) * 0.7f;
                break;
            case UP:
                ex1 = l + (r - l) * 0.3f; ey1 = t + inner;
                ex2 = l + (r - l) * 0.7f; ey2 = t + inner;
                break;
            default: // DOWN
                ex1 = l + (r - l) * 0.3f; ey1 = b - inner;
                ex2 = l + (r - l) * 0.7f; ey2 = b - inner;
                break;
        }
        paintEye.setColor(Color.WHITE);
        canvas.drawCircle(ex1, ey1, eyeR, paintEye);
        canvas.drawCircle(ex2, ey2, eyeR, paintEye);
        paintEye.setColor(Color.BLACK);
        canvas.drawCircle(ex1, ey1, eyeR * 0.5f, paintEye);
        canvas.drawCircle(ex2, ey2, eyeR * 0.5f, paintEye);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return gestureDetector.onTouchEvent(event) || super.onTouchEvent(event);
    }
}
