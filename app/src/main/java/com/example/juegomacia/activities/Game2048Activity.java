package com.example.juegomacia.activities;

import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.juegomacia.R;
import com.example.juegomacia.database.DatabaseHelper;
import com.example.juegomacia.games.Board2048;
import com.example.juegomacia.games.GameBoardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Game2048Activity extends AppCompatActivity {

    private Board2048 board;
    private GameBoardView boardView;
    private TextView tvScore, tvTimer;
    private int elapsedSeconds = 0;
    private boolean timerRunning   = false;
    private boolean timerScheduled = false;
    private final Handler timerHandler = new Handler();
    private DatabaseHelper db;
    private String currentUsername;
    private boolean gameSaved = false;

    // Runnable que incrementa el contador cada segundo y actualiza el TextView del timer
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            timerScheduled = false;
            if (timerRunning) {
                elapsedSeconds++;
                int mins = elapsedSeconds / 60, secs = elapsedSeconds % 60;
                tvTimer.setText(String.format(Locale.getDefault(), "⏱ %02d:%02d", mins, secs));
                timerScheduled = true;
                timerHandler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game2048);

        db = DatabaseHelper.getInstance(this);
        currentUsername = getSharedPreferences("session", MODE_PRIVATE).getString("username", "");

        boardView = findViewById(R.id.game_board_view);
        tvScore = findViewById(R.id.tv_2048_score);
        tvTimer = findViewById(R.id.tv_2048_timer);
        Button btnUndo = findViewById(R.id.btn_undo);
        Button btnNew = findViewById(R.id.btn_new_game);

        startNewGame();

        boardView.setMoveListener(direction -> {
            if (board.isGameOver()) return;
            boardView.snapshotBeforeMove();
            boolean moved = board.move(direction);
            if (moved) {
                boardView.animateMove(direction);
                tvScore.setText("Puntos: " + board.getScore());
                if (board.isWon() && !gameSaved) {
                    showWinDialog();
                } else if (board.isGameOver()) {
                    showGameOverDialog();
                }
            }
        });

        btnUndo.setOnClickListener(v -> {
            boardView.snapshotBeforeMove();
            if (board.undo()) {
                boardView.animateMove(-1);
                tvScore.setText("Puntos: " + board.getScore());
            } else {
                Toast.makeText(this, "No hay movimiento que deshacer", Toast.LENGTH_SHORT).show();
            }
        });

        btnNew.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Nuevo juego")
                .setMessage("¿Iniciar un nuevo juego? Se perderá el progreso actual.")
                .setPositiveButton("Sí", (d, w) -> startNewGame())
                .setNegativeButton("No", null)
                .show());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                timerRunning = false;
                new AlertDialog.Builder(Game2048Activity.this)
                    .setTitle("Salir del juego")
                    .setMessage("¿Guardar la puntuación antes de salir?")
                    .setPositiveButton("Guardar y salir", (d, w) -> saveAndExit())
                    .setNegativeButton("Salir sin guardar", (d, w) -> finish())
                    .setNeutralButton("Continuar", (d, w) -> timerRunning = true)
                    .show();
            }
        });
    }

    private void startNewGame() {
        board = new Board2048();
        boardView.setBoard(board);
        tvScore.setText("Puntos: 0");
        elapsedSeconds = 0;
        tvTimer.setText("⏱ 00:00");
        gameSaved = false; // resetear flag para permitir guardar la nueva partida
        timerRunning = false;
        timerHandler.removeCallbacks(timerRunnable);
        timerScheduled = false;
        timerRunning = true;
        timerScheduled = true;
        timerHandler.postDelayed(timerRunnable, 1000);
    }

    /** Pausa el timer y muestra diálogo al alcanzar la ficha 2048. */
    private void showWinDialog() {
        timerRunning = false;
        new AlertDialog.Builder(this)
            .setTitle("¡2048!")
            .setMessage("¡Alcanzaste 2048! Puntuación: " + board.getScore())
            .setPositiveButton("Guardar y salir", (d, w) -> saveAndExit())
            .setNegativeButton("Continuar", (d, w) -> timerRunning = true)
            .show();
    }

    /** Pausa el timer y muestra diálogo cuando no quedan movimientos posibles. */
    private void showGameOverDialog() {
        timerRunning = false;
        new AlertDialog.Builder(this)
            .setTitle("Game Over")
            .setMessage("No hay más movimientos posibles.\nPuntuación final: " + board.getScore())
            .setPositiveButton("Guardar y salir", (d, w) -> saveAndExit())
            .setNegativeButton("Nuevo juego", (d, w) -> startNewGame())
            .show();
    }

    /**
     * Guarda la puntuación en la base de datos y cierra la actividad.
     * El flag gameSaved evita guardar dos veces si el usuario llama a este método
     * desde varios diálogos.
     */
    private void saveAndExit() {
        if (gameSaved) { finish(); return; }
        gameSaved = true;
        timerRunning = false;
        int finalScore = board.getScore(); // puntuación real, sin bonus ocultos
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        db.insertScore(currentUsername, "2048", finalScore, elapsedSeconds, date);
        Toast.makeText(this, "Puntuación guardada: " + finalScore, Toast.LENGTH_LONG).show();
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        timerRunning = false;
        timerHandler.removeCallbacks(timerRunnable);
        timerScheduled = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (board != null && !board.isGameOver() && !board.isWon() && !timerScheduled) {
            timerRunning = true;
            timerScheduled = true;
            timerHandler.postDelayed(timerRunnable, 1000);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        timerHandler.removeCallbacks(timerRunnable);
    }
}
