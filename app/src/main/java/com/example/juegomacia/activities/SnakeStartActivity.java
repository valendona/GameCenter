package com.example.juegomacia.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.juegomacia.R;
import com.example.juegomacia.database.DatabaseHelper;
import com.example.juegomacia.model.Score;

public class SnakeStartActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_snake_start);

        String username = getSharedPreferences("session", MODE_PRIVATE)
                .getString("username", "");

        // Mostrar el récord del usuario
        TextView tvBest = findViewById(R.id.tv_snake_best);
        DatabaseHelper db = DatabaseHelper.getInstance(this);
        int best = 0;
        for (Score s : db.getBestScoresByUser(username)) {
            if ("Snake".equals(s.getGameName())) { best = s.getScore(); break; }
        }
        tvBest.setText(String.valueOf(best));

        Button btnStart = findViewById(R.id.btn_snake_start);
        btnStart.setOnClickListener(v -> {
            startActivity(new Intent(this, SnakeActivity.class));
            // No llamar finish() — al volver del juego mostramos la start screen de nuevo
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refrescar el récord al volver del juego
        String username = getSharedPreferences("session", MODE_PRIVATE)
                .getString("username", "");
        TextView tvBest = findViewById(R.id.tv_snake_best);
        DatabaseHelper db = DatabaseHelper.getInstance(this);
        int best = 0;
        for (Score s : db.getBestScoresByUser(username)) {
            if ("Snake".equals(s.getGameName())) { best = s.getScore(); break; }
        }
        tvBest.setText(String.valueOf(best));
    }
}

