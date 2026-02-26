package com.example.juegomacia.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.juegomacia.R;
import com.example.juegomacia.database.DatabaseHelper;
import com.example.juegomacia.games.SnakeView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SnakeActivity extends AppCompatActivity {

    private SnakeView snakeView;
    private TextView tvScore;
    private DatabaseHelper db;
    private String currentUsername;
    private int currentScore = 0;
    private boolean gameSaved = false;
    private long startTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_snake);

        db = DatabaseHelper.getInstance(this);
        currentUsername = getSharedPreferences("session", MODE_PRIVATE)
                .getString("username", "");

        snakeView = findViewById(R.id.snake_view);
        tvScore   = findViewById(R.id.tv_snake_score);
        Button btnNew = findViewById(R.id.btn_snake_new);

        snakeView.setGameCallback(new SnakeView.GameCallback() {
            @Override public void onScoreChanged(int score) {
                currentScore = score;
                tvScore.setText("SCORE: " + score);
            }
            @Override public void onGameOver(int score) {
                currentScore = score;
                tvScore.setText("SCORE: " + score);
                showGameOverDialog(score);
            }
        });

        btnNew.setOnClickListener(v -> new AlertDialog.Builder(SnakeActivity.this, R.style.DarkAlertDialog)
                .setTitle("Nuevo juego")
                .setMessage("¿Iniciar un nuevo juego?")
                .setPositiveButton("Sí", (d, w) -> startNewGame())
                .setNegativeButton("No", null)
                .show());

        startNewGame();
    }

    private void startNewGame() {
        gameSaved = false;
        currentScore = 0;
        tvScore.setText("SCORE: 0");
        startTime = System.currentTimeMillis();
        snakeView.startGame();
    }

    private void showGameOverDialog(int score) {
        if (isFinishing() || isDestroyed()) return;
        new AlertDialog.Builder(this)
                .setTitle("Game Over")
                .setMessage("Puntuación: " + score + "\n¿Quieres guardar tu puntuación?")
                .setPositiveButton("Guardar y salir", (d, w) -> saveAndExit())
                .setNegativeButton("Jugar de nuevo", (d, w) -> startNewGame())
                .setNeutralButton("Salir", (d, w) -> finish())
                .setCancelable(false)
                .show();
    }

    private void saveAndExit() {
        if (gameSaved) { finish(); return; }
        gameSaved = true;
        int durationSeconds = (int) ((System.currentTimeMillis() - startTime) / 1000);
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        db.insertScore(currentUsername, "Snake", currentScore, durationSeconds, date);
        finish();
    }

    @Override
    protected void onPause()  { super.onPause();  snakeView.pauseGame(); }

    @Override
    protected void onResume() { super.onResume(); snakeView.resumeGame(); }

    @Override
    protected void onDestroy() { super.onDestroy(); snakeView.pauseGame(); }
}

