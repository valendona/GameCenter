package com.example.juegomacia.activities;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.juegomacia.R;
import com.example.juegomacia.database.DatabaseHelper;
import com.example.juegomacia.model.Score;
import com.example.juegomacia.model.User;

import java.util.Locale;

public class ScoreDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_score_detail);

        Toolbar toolbar = findViewById(R.id.toolbar_detail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        int scoreId = getIntent().getIntExtra("score_id", -1);
        if (scoreId == -1) { finish(); return; }

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        Score score = db.getScoreById(scoreId);
        User user = score != null ? db.getUserByUsername(score.getUsername()) : null;

        if (score != null) {
            ((TextView) findViewById(R.id.tv_detail_username)).setText(score.getUsername());
            ((TextView) findViewById(R.id.tv_detail_game)).setText(score.getGameName());
            ((TextView) findViewById(R.id.tv_detail_score)).setText(String.valueOf(score.getScore()));
            ((TextView) findViewById(R.id.tv_detail_date)).setText(score.getCreatedAt());
            int mins = score.getDurationSeconds() / 60;
            int secs = score.getDurationSeconds() % 60;
            ((TextView) findViewById(R.id.tv_detail_duration)).setText(String.format(Locale.getDefault(), "%02d:%02d", mins, secs));
        }
        if (user != null) {
            ((TextView) findViewById(R.id.tv_detail_display_name)).setText(user.getDisplayName());
            ((TextView) findViewById(R.id.tv_detail_status)).setText(user.getStatus());
            ((TextView) findViewById(R.id.tv_detail_total_points)).setText("Puntos totales: " + user.getPoints());
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}



