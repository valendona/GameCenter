package com.example.juegomacia.games;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameBoardView extends View {

    public interface MoveListener { void onMove(int direction); }

    private Board2048 board;
    private MoveListener moveListener;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF  rect  = new RectF();
    private GestureDetector gestureDetector;
    private static final int PAD = 14;

    // ---- Animación de deslizamiento ----
    private List<Board2048.TileMove> slideMoves = new ArrayList<>();
    private float slideT = 1f;          // 0→1
    private ValueAnimator slideAnim;

    // ---- Animación pop (nuevo tile + fusionados) ----
    // Almacenamos las posiciones destino de los fusionados + el tile nuevo
    private int   popR1 = -1, popC1 = -1; // tile fusionado (si hay)
    private int   newR  = -1, newC  = -1; // tile nuevo aleatorio
    private float popT  = 1f;              // 0→1.15→1
    private float newT  = 1f;              // 0→1.15→1
    private ValueAnimator popAnim, newAnim;

    private static final Map<Integer, Integer> TILE_COLORS = new HashMap<>();
    static {
        TILE_COLORS.put(0,    Color.parseColor("#CDC1B4"));
        TILE_COLORS.put(2,    Color.parseColor("#EEE4DA"));
        TILE_COLORS.put(4,    Color.parseColor("#EDE0C8"));
        TILE_COLORS.put(8,    Color.parseColor("#F2B179"));
        TILE_COLORS.put(16,   Color.parseColor("#F59563"));
        TILE_COLORS.put(32,   Color.parseColor("#F67C5F"));
        TILE_COLORS.put(64,   Color.parseColor("#F65E3B"));
        TILE_COLORS.put(128,  Color.parseColor("#EDCF72"));
        TILE_COLORS.put(256,  Color.parseColor("#EDCC61"));
        TILE_COLORS.put(512,  Color.parseColor("#EDC850"));
        TILE_COLORS.put(1024, Color.parseColor("#EDC53F"));
        TILE_COLORS.put(2048, Color.parseColor("#EDC22E"));
    }

    public GameBoardView(Context context) { super(context); init(context); }
    public GameBoardView(Context context, AttributeSet attrs) { super(context, attrs); init(context); }

    private void init(Context context) {
        setClickable(true);
        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            private static final int SWIPE_THRESHOLD = 50;
            private static final int SWIPE_VEL = 50;
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vX, float vY) {
                if (e1 == null || e2 == null) return false;
                float dX = e2.getX() - e1.getX(), dY = e2.getY() - e1.getY();
                if (Math.abs(dX) > Math.abs(dY)) {
                    if (Math.abs(dX) > SWIPE_THRESHOLD && Math.abs(vX) > SWIPE_VEL) {
                        if (moveListener != null) moveListener.onMove(dX > 0 ? 3 : 2);
                        return true;
                    }
                } else {
                    if (Math.abs(dY) > SWIPE_THRESHOLD && Math.abs(vY) > SWIPE_VEL) {
                        if (moveListener != null) moveListener.onMove(dY > 0 ? 1 : 0);
                        return true;
                    }
                }
                return false;
            }
        });
    }

    public void setBoard(Board2048 board) { this.board = board; invalidate(); }
    public void setMoveListener(MoveListener l) { this.moveListener = l; }

    // snapshotBeforeMove ya no hace falta — la info viene de MoveResult
    public void snapshotBeforeMove() { /* no-op, dejado por compatibilidad */ }

    /** Animar usando el MoveResult exacto que devuelve Board2048 */
    public void animateMove(int ignoredDirection) {
        if (board == null) { invalidate(); return; }
        Board2048.MoveResult mr = board.getLastMove();
        if (mr == null) { invalidate(); return; }

        // Separar tiles que se deslizan de tiles fusionados para el pop
        slideMoves = new ArrayList<>(mr.moves);
        popR1 = -1; popC1 = -1;
        newR  = mr.newTileR; newC = mr.newTileC;

        // Buscar el primer tile fusionado para el pop
        for (Board2048.TileMove tm : mr.moves) {
            if (tm.merged) { popR1 = tm.toR; popC1 = tm.toC; break; }
        }

        // --- Fase 1: deslizamiento rápido (80ms) ---
        if (slideAnim != null) slideAnim.cancel();
        slideAnim = ValueAnimator.ofFloat(0f, 1f);
        slideAnim.setDuration(80);
        slideAnim.setInterpolator(new AccelerateInterpolator());
        slideAnim.addUpdateListener(va -> { slideT = (float) va.getAnimatedValue(); invalidate(); });
        slideAnim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator a) {
                slideT = 1f; slideMoves.clear();
                startPopAndNewAnim(popR1, popC1, newR, newC);
            }
        });
        slideT = 0f;
        slideAnim.start();
    }

    private void startPopAndNewAnim(int pr, int pc, int nr, int nc) {
        // Pop del tile fusionado (si hay)
        if (pr >= 0) {
            if (popAnim != null) popAnim.cancel();
            final int fpr = pr, fpc = pc;
            popAnim = ValueAnimator.ofFloat(0.8f, 1.2f, 1f);
            popAnim.setDuration(120);
            popAnim.setInterpolator(new OvershootInterpolator(3f));
            popAnim.addUpdateListener(va -> { popT = (float) va.getAnimatedValue(); invalidate(); });
            popAnim.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(android.animation.Animator a) {
                    popT = 1f; popR1 = -1; popC1 = -1; invalidate();
                }
            });
            popT = 0.8f; popR1 = fpr; popC1 = fpc;
            popAnim.start();
        }

        // Pop del tile nuevo (si hay)
        if (nr >= 0) {
            if (newAnim != null) newAnim.cancel();
            newR = nr; newC = nc;
            newAnim = ValueAnimator.ofFloat(0f, 1.1f, 1f);
            newAnim.setDuration(150);
            newAnim.setInterpolator(new OvershootInterpolator(2f));
            newAnim.addUpdateListener(va -> { newT = (float) va.getAnimatedValue(); invalidate(); });
            newAnim.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(android.animation.Animator a) {
                    newT = 1f; newR = -1; newC = -1; invalidate();
                }
            });
            newT = 0f;
            newAnim.start();
        } else {
            invalidate();
        }
    }

    private float cs() {
        int s = Math.min(getWidth(), getHeight());
        return (s - PAD * (Board2048.SIZE + 1)) / (float) Board2048.SIZE;
    }
    private float tx(int col, float cs) { return PAD + col * (cs + PAD); }
    private float ty(int row, float cs) { return PAD + row * (cs + PAD); }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return gestureDetector.onTouchEvent(event) || super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (board == null) return;

        int size = Math.min(getWidth(), getHeight());
        float cs = (size - PAD * (Board2048.SIZE + 1)) / (float) Board2048.SIZE;

        // Fondo
        paint.setColor(Color.parseColor("#BBADA0"));
        rect.set(0, 0, size, size);
        canvas.drawRoundRect(rect, 16, 16, paint);

        // Celdas vacías
        paint.setColor(Color.parseColor("#CDC1B4"));
        for (int r = 0; r < Board2048.SIZE; r++)
            for (int c = 0; c < Board2048.SIZE; c++) {
                rect.set(tx(c,cs), ty(r,cs), tx(c,cs)+cs, ty(r,cs)+cs);
                canvas.drawRoundRect(rect, 10, 10, paint);
            }

        if (slideT < 1f && !slideMoves.isEmpty()) {
            // === FASE DESLIZAMIENTO: dibujar tiles en posición interpolada ===
            // Para cada tile en movimiento, dibujar en posición interpolada
            // Para fusiones, el segundo tile (merged=true) va al mismo destino que el primero
            for (Board2048.TileMove tm : slideMoves) {
                float x = tx(tm.fromC, cs) + (tx(tm.toC, cs) - tx(tm.fromC, cs)) * slideT;
                float y = ty(tm.fromR, cs) + (ty(tm.toR, cs) - ty(tm.fromR, cs)) * slideT;
                // El tile fusionado (merged=true) muestra el valor original mientras se desplaza
                drawTile(canvas, tm.value, x, y, cs, 1f);
            }
        } else {
            // === ESTADO FINAL: grid normal + pops ===
            int[][] grid = board.getGrid();
            for (int r = 0; r < Board2048.SIZE; r++) {
                for (int c = 0; c < Board2048.SIZE; c++) {
                    int val = grid[r][c];
                    if (val == 0) continue;
                    float scale = 1f;
                    if (r == popR1 && c == popC1) scale = popT;
                    else if (r == newR && c == newC) scale = newT;
                    drawTile(canvas, val, tx(c,cs), ty(r,cs), cs, scale);
                }
            }
        }
    }

    private void drawTile(Canvas canvas, int val, float x, float y, float cs, float scale) {
        float cx = x + cs/2f, cy = y + cs/2f, half = cs/2f * scale;
        Integer color = TILE_COLORS.get(val);
        paint.setColor(color != null ? color : Color.parseColor("#3C3A32"));
        rect.set(cx-half, cy-half, cx+half, cy+half);
        canvas.drawRoundRect(rect, 10*scale, 10*scale, paint);
        paint.setColor(val <= 4 ? Color.parseColor("#776E65") : Color.WHITE);
        float ts = val < 100 ? cs*0.45f : (val < 1000 ? cs*0.38f : cs*0.30f);
        paint.setTextSize(ts * scale);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(String.valueOf(val), cx, cy-(paint.descent()+paint.ascent())/2f, paint);
    }
}
