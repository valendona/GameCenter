package com.example.juegomacia.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.juegomacia.R;
import com.example.juegomacia.database.DatabaseHelper;
import com.example.juegomacia.model.Score;
import com.example.juegomacia.model.User;

public class MainMenuActivity extends AppCompatActivity {

    private String currentUsername;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_menu);

        db = DatabaseHelper.getInstance(this);
        // Recuperar el usuario de la sesión activa
        SharedPreferences prefs = getSharedPreferences("session", MODE_PRIVATE);
        currentUsername = prefs.getString("username", "");

        ImageView ivPhoto  = findViewById(R.id.iv_profile_photo);
        TextView tvName    = findViewById(R.id.tv_display_name);
        TextView tvStatus  = findViewById(R.id.tv_status);
        TextView tvPoints  = findViewById(R.id.tv_points);
        Button btnGames    = findViewById(R.id.btn_games);
        Button btnScores   = findViewById(R.id.btn_scores);
        Button btnProfile  = findViewById(R.id.btn_profile);
        Button btnSettings = findViewById(R.id.btn_settings);
        Button btnLogout   = findViewById(R.id.btn_logout);

        User user = db.getUserByUsername(currentUsername);
        if (user != null) {
            tvName.setText(user.getDisplayName());
            int total = calcRecordTotal();
            tvStatus.setText(DatabaseHelper.calcRank(total));
            tvPoints.setText("Puntos: " + total);
            if (user.getPhotoPath() != null) {
                try {
                    ivPhoto.setImageURI(Uri.parse(user.getPhotoPath()));
                } catch (Exception e) {
                    ivPhoto.setImageResource(R.drawable.ic_launcher_foreground);
                }
            }
        }

        btnGames.setOnClickListener(v    -> startActivity(new Intent(this, GamesActivity.class)));
        btnScores.setOnClickListener(v   -> startActivity(new Intent(this, ScoresActivity.class)));
        btnProfile.setOnClickListener(v  -> startActivity(new Intent(this, ProfileActivity.class)));
        btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        btnLogout.setOnClickListener(v   -> logout());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refrescar nombre, rango y foto al volver desde Perfil u otras pantallas
        User user = db.getUserByUsername(currentUsername);
        if (user != null) {
            TextView tvName   = findViewById(R.id.tv_display_name);
            TextView tvStatus = findViewById(R.id.tv_status);
            TextView tvPoints = findViewById(R.id.tv_points);
            ImageView ivPhoto = findViewById(R.id.iv_profile_photo);

            int total = calcRecordTotal();
            tvName.setText(user.getDisplayName());
            tvStatus.setText(DatabaseHelper.calcRank(total));
            tvPoints.setText("Puntos: " + total);

            if (user.getPhotoPath() != null) {
                try {
                    ivPhoto.setImageURI(Uri.parse(user.getPhotoPath()));
                } catch (Exception e) {
                    ivPhoto.setImageResource(R.drawable.ic_launcher_foreground);
                }
            }
        }
    }

    /** Suma los récords de cada juego para obtener los puntos totales del usuario. */
    private int calcRecordTotal() {
        int total = 0;
        for (Score s : db.getBestScoresByUser(currentUsername)) total += s.getScore();
        return total;
    }

    /** Borra la sesión y vuelve a la pantalla de login. */
    private void logout() {
        getSharedPreferences("session", MODE_PRIVATE).edit().clear().apply();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
