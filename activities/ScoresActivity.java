package com.example.juegomacia.activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.WindowCompat;

import com.example.juegomacia.R;
import com.example.juegomacia.database.DatabaseHelper;
import com.example.juegomacia.model.Score;

import java.util.List;
import java.util.Locale;

public class ScoresActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scores);

        Toolbar toolbar = findViewById(R.id.toolbar_scores);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        SharedPreferences prefs = getSharedPreferences("session", MODE_PRIVATE);
        String username = prefs.getString("username", "");

        TextView tvUser = findViewById(R.id.tv_scores_user);
        tvUser.setText("Récords de: " + username);

        // Obtener el mejor resultado de cada juego desde la base de datos
        List<Score> records = db.getBestScoresByUser(username);

        Score record2048   = null;
        Score recordMemory = null;
        Score recordSnake  = null;
        for (Score s : records) {
            switch (s.getGameName()) {
                case "2048":    record2048   = s; break;
                case "Memoria": recordMemory = s; break;
                case "Snake":   recordSnake  = s; break;
            }
        }

        fillRecord(
            record2048,
            findViewById(R.id.tv_record_2048_score),
            findViewById(R.id.tv_record_2048_date),
            findViewById(R.id.tv_record_2048_time)
        );
        fillRecord(
            recordMemory,
            findViewById(R.id.tv_record_memory_score),
            findViewById(R.id.tv_record_memory_date),
            findViewById(R.id.tv_record_memory_time)
        );
        fillRecord(
            recordSnake,
            findViewById(R.id.tv_record_snake_score),
            findViewById(R.id.tv_record_snake_date),
            findViewById(R.id.tv_record_snake_time)
        );

        // Total = suma de los récords de cada juego
        int total = 0;
        for (Score s : records) total += s.getScore();
        TextView tvTotal = findViewById(R.id.tv_total_points);
        tvTotal.setText(String.valueOf(total));
    }

    /**
     * Rellena las vistas de un juego con sus datos de récord.
     * Si no hay partidas guardadas muestra "—" y "Sin partidas".
     */
    private void fillRecord(Score score, TextView tvScore, TextView tvDate, TextView tvTime) {
        if (score == null) {
            tvScore.setText("—");
            tvDate.setText("Sin partidas");
            tvTime.setText("");
        } else {
            tvScore.setText(String.valueOf(score.getScore()));
            tvDate.setText(score.getCreatedAt());
            int m = score.getDurationSeconds() / 60;
            int s = score.getDurationSeconds() % 60;
            tvTime.setText(String.format(Locale.getDefault(), "⏱ %02d:%02d", m, s));
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
