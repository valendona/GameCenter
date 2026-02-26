package com.example.juegomacia.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.view.animation.AlphaAnimation;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.juegomacia.R;

public class MainActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 2500; // duración del splash en ms

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Cambiar al tema normal antes de inflar para eliminar el fondo de splash
        setTheme(R.style.Theme_JuegoMacia_NoActionBar);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ImageView logo = findViewById(R.id.splash_logo);
        TextView title = findViewById(R.id.splash_title);
        TextView subtitle = findViewById(R.id.splash_subtitle);

        // Animación de aparición gradual del logo y textos
        AlphaAnimation fadeIn = new AlphaAnimation(0f, 1f);
        fadeIn.setDuration(1200);
        fadeIn.setFillAfter(true);
        logo.startAnimation(fadeIn);
        title.startAnimation(fadeIn);
        subtitle.startAnimation(fadeIn);

        // Navegar tras el splash: si hay sesión guardada va al menú, si no al login
        new Handler().postDelayed(() -> {
            SharedPreferences prefs = getSharedPreferences("session", MODE_PRIVATE);
            String activeUser = prefs.getString("username", null);
            Intent intent;
            if (activeUser != null) {
                intent = new Intent(this, MainMenuActivity.class);
            } else {
                intent = new Intent(this, LoginActivity.class);
            }
            startActivity(intent);
            finish();
        }, SPLASH_DURATION);
    }
}