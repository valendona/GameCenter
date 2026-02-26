package com.example.juegomacia.games;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Stack;

/**
 * Lógica del juego 2048 (modelo puro, sin UI).
 * Gestiona el tablero 4×4, la puntuación, el historial de deshacer y
 * el registro de movimientos (TileMove / MoveResult) que usa GameBoardView
 * para animar cada deslizamiento.
 */
public class Board2048 {

    public static final int SIZE = 4;

    /** Describe el movimiento de un tile: origen → destino y si hubo fusión. */
    public static class TileMove {
        public final int fromR, fromC, toR, toC, value;
        public final boolean merged; // true si este tile se fusionó en el destino
        TileMove(int fromR, int fromC, int toR, int toC, int value, boolean merged) {
            this.fromR=fromR; this.fromC=fromC;
            this.toR=toR;     this.toC=toC;
            this.value=value; this.merged=merged;
        }
    }

    /** Resultado de un movimiento: lista de desplazamientos + posición del tile nuevo. */
    public static class MoveResult {
        public final List<TileMove> moves = new ArrayList<>();
        public int newTileR = -1, newTileC = -1; // posición del tile aleatorio añadido
    }

    // Pilas para implementar el deshacer: guardan una copia del grid y la puntuación
    private final Stack<int[][]> undoGrid  = new Stack<>();
    private final Stack<Integer>  undoScore = new Stack<>();
    private final Random random = new Random();
    private MoveResult lastMoveResult;

    private int[][] grid;
    private int score;
    private boolean gameOver;
    private boolean won;

    public Board2048() {
        grid = new int[SIZE][SIZE];
        score = 0;
        addRandomTile(null);
        addRandomTile(null);
    }

    public int[][] getGrid()         { return grid; }
    public int getScore()            { return score; }
    public boolean isGameOver()      { return gameOver; }
    public boolean isWon()           { return won; }
    public MoveResult getLastMove()  { return lastMoveResult; }

    // ------------------------------------------------------------------
    // Añadir tile aleatorio; si result!=null registra dónde apareció
    // ------------------------------------------------------------------
    private void addRandomTile(MoveResult result) {
        List<int[]> empty = new ArrayList<>();
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                if (grid[r][c] == 0) empty.add(new int[]{r, c});
        if (empty.isEmpty()) return;
        int[] pos = empty.get(random.nextInt(empty.size()));
        grid[pos[0]][pos[1]] = random.nextInt(10) < 9 ? 2 : 4;
        if (result != null) { result.newTileR = pos[0]; result.newTileC = pos[1]; }
    }

    private int[][] copyGrid() {
        int[][] copy = new int[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++) System.arraycopy(grid[r], 0, copy[r], 0, SIZE);
        return copy;
    }

    /**
     * Ejecuta un movimiento en la dirección indicada (0=arriba, 1=abajo, 2=izq, 3=der).
     * Guarda el estado actual en la pila de deshacer antes de mover.
     * @return true si al menos un tile se desplazó o fusionó.
     */
    public boolean move(int direction) {
        undoGrid.push(copyGrid());
        undoScore.push(score);

        MoveResult result = new MoveResult();
        boolean moved = false;
        switch (direction) {
            case 0: moved = moveUp(result);    break;
            case 1: moved = moveDown(result);  break;
            case 2: moved = moveLeft(result);  break;
            case 3: moved = moveRight(result); break;
        }
        if (moved) {
            addRandomTile(result);
            checkGameState();
            lastMoveResult = result;
        } else {
            undoGrid.pop(); undoScore.pop();
            lastMoveResult = null;
        }
        return moved;
    }

    /**
     * Deshace el último movimiento restaurando el grid y la puntuación previos.
     * @return false si no hay movimientos que deshacer.
     */
    public boolean undo() {
        if (undoGrid.isEmpty()) return false;
        grid = undoGrid.pop();
        score = undoScore.pop();
        gameOver = false; won = false;
        lastMoveResult = null;
        return true;
    }

    // ------------------------------------------------------------------
    // Movimientos con registro de desplazamientos
    // ------------------------------------------------------------------
    private boolean moveLeft(MoveResult result) {
        boolean moved = false;
        for (int r = 0; r < SIZE; r++) {
            int[] orig = grid[r].clone();
            processRow(grid[r], result, r, false, false);
            if (!equals(orig, grid[r])) moved = true;
        }
        return moved;
    }

    private boolean moveRight(MoveResult result) {
        boolean moved = false;
        for (int r = 0; r < SIZE; r++) {
            int[] orig = grid[r].clone();
            int[] rev = reverse(grid[r]);
            processRow(rev, result, r, false, true);
            grid[r] = reverse(rev);
            if (!equals(orig, grid[r])) moved = true;
        }
        return moved;
    }

    private boolean moveUp(MoveResult result) {
        boolean moved = false;
        for (int c = 0; c < SIZE; c++) {
            int[] col = new int[SIZE];
            for (int r = 0; r < SIZE; r++) col[r] = grid[r][c];
            int[] orig = col.clone();
            processRow(col, result, c, true, false);
            for (int r = 0; r < SIZE; r++) grid[r][c] = col[r];
            if (!equals(orig, col)) moved = true;
        }
        return moved;
    }

    private boolean moveDown(MoveResult result) {
        boolean moved = false;
        for (int c = 0; c < SIZE; c++) {
            int[] col = new int[SIZE];
            for (int r = 0; r < SIZE; r++) col[r] = grid[r][c];
            int[] orig = col.clone();
            int[] rev = reverse(col);
            processRow(rev, result, c, true, true);
            int[] back = reverse(rev);
            for (int r = 0; r < SIZE; r++) grid[r][c] = back[r];
            if (!equals(orig, back)) moved = true;
        }
        return moved;
    }

    /**
     * Procesa una fila/columna orientada siempre "hacia la izquierda":
     * comprime los valores no nulos, fusiona los iguales adyacentes y registra
     * cada movimiento en MoveResult para que GameBoardView lo anime.
     *
     * @param line      array de 4 valores (se modifica in-place)
     * @param result    objeto donde se registran los movimientos
     * @param fixedIdx  índice fijo de la fila o columna en el grid original
     * @param isCol     true si se está procesando una columna (intercambia r y c)
     * @param reversed  true si la línea fue invertida antes de pasarla (moveRight/Down)
     */
    private void processRow(int[] line, MoveResult result, int fixedIdx,
                             boolean isCol, boolean reversed) {
        // Posiciones originales de cada valor (antes de comprimir)
        int[] srcPos = new int[SIZE]; // posición real en la línea original
        int[] vals   = new int[SIZE];
        int cnt = 0;
        for (int i = 0; i < SIZE; i++) {
            if (line[i] != 0) { vals[cnt] = line[i]; srcPos[cnt] = i; cnt++; }
        }

        // Resultado destino
        int[] result_line = new int[SIZE];
        int[] dstPos      = new int[SIZE]; // posición destino comprimida
        int[] dstVal      = new int[SIZE];
        boolean[] merged  = new boolean[SIZE];
        int dstCnt = 0;

        int i = 0;
        while (i < cnt) {
            if (i + 1 < cnt && vals[i] == vals[i + 1]) {
                // Fusión
                int mergedVal = vals[i] * 2;
                score += mergedVal;
                if (mergedVal == 2048) won = true;
                dstVal[dstCnt]  = mergedVal;
                dstPos[dstCnt]  = dstCnt;
                merged[dstCnt]  = true;
                // Ambos tiles van al mismo destino
                addTileMove(result, srcPos[i],   fixedIdx, dstCnt, isCol, reversed, vals[i],   false);
                addTileMove(result, srcPos[i+1], fixedIdx, dstCnt, isCol, reversed, vals[i+1], true);
                dstCnt++; i += 2;
            } else {
                dstVal[dstCnt] = vals[i];
                dstPos[dstCnt] = dstCnt;
                merged[dstCnt] = false;
                addTileMove(result, srcPos[i], fixedIdx, dstCnt, isCol, reversed, vals[i], false);
                dstCnt++; i++;
            }
        }
        for (int j = 0; j < SIZE; j++) result_line[j] = j < dstCnt ? dstVal[j] : 0;
        System.arraycopy(result_line, 0, line, 0, SIZE);
    }

    /** Añade un TileMove al resultado traduciendo índices de línea a coordenadas reales del grid. */
    private void addTileMove(MoveResult result, int srcIdx, int fixedIdx,
                              int dstIdx, boolean isCol, boolean reversed, int val, boolean merged) {
        int N = SIZE - 1;
        int realSrc = reversed ? N - srcIdx : srcIdx;
        int realDst = reversed ? N - dstIdx : dstIdx;
        int fromR, fromC, toR, toC;
        if (isCol) { fromR = realSrc; fromC = fixedIdx; toR = realDst; toC = fixedIdx; }
        else       { fromR = fixedIdx; fromC = realSrc; toR = fixedIdx; toC = realDst; }
        result.moves.add(new TileMove(fromR, fromC, toR, toC, val, merged));
    }

    /** Comprueba si el juego ha terminado: no hay celdas vacías ni fusiones posibles. */
    private void checkGameState() {
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                if (grid[r][c] == 0) return;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (c + 1 < SIZE && grid[r][c] == grid[r][c+1]) return;
                if (r + 1 < SIZE && grid[r][c] == grid[r+1][c]) return;
            }
        }
        gameOver = true;
    }

    private int[] compress(int[] arr) {
        int[] result = new int[SIZE];
        int pos = 0;
        for (int v : arr) if (v != 0) result[pos++] = v;
        return result;
    }

    private int[] merge(int[] arr) {
        for (int i = 0; i < SIZE - 1; i++) {
            if (arr[i] != 0 && arr[i] == arr[i + 1]) {
                arr[i] *= 2; score += arr[i];
                if (arr[i] == 2048) won = true;
                arr[i + 1] = 0; i++;
            }
        }
        return arr;
    }

    private int[] reverse(int[] arr) {
        int[] rev = new int[arr.length];
        for (int i = 0; i < arr.length; i++) rev[i] = arr[arr.length - 1 - i];
        return rev;
    }

    private boolean equals(int[] a, int[] b) {
        for (int i = 0; i < SIZE; i++) if (a[i] != b[i]) return false;
        return true;
    }
}

