package com.example.juegomacia.activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.WindowCompat;

import com.example.juegomacia.R;
import com.example.juegomacia.database.DatabaseHelper;

public class SettingsActivity extends AppCompatActivity {

    private static final String PREFS = "settings"; // nombre del fichero de preferencias

    private SharedPreferences prefs;
    private String currentUsername;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbar_settings);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        currentUsername = getSharedPreferences("session", MODE_PRIVATE)
                .getString("username", "");

        // --- Controles ---
        SwitchCompat switchSound     = findViewById(R.id.switch_sound);
        SwitchCompat switchMusic     = findViewById(R.id.switch_music);
        SwitchCompat switchVibration = findViewById(R.id.switch_vibration);
        SwitchCompat switchTimer     = findViewById(R.id.switch_show_timer);
        RadioGroup   rgSpeed         = findViewById(R.id.rg_snake_speed);
        LinearLayout btnClearScores  = findViewById(R.id.btn_clear_scores);
        LinearLayout btnAbout        = findViewById(R.id.btn_about);
        TextView     tvVersion       = findViewById(R.id.tv_app_version);

        // Versión de la app
        try {
            String vName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            tvVersion.setText(vName);
        } catch (Exception e) {
            tvVersion.setText("1.0");
        }

        // Cargar los valores guardados previamente (o los valores por defecto)
        switchSound.setChecked(prefs.getBoolean("sound", true));
        switchMusic.setChecked(prefs.getBoolean("music", false));
        switchVibration.setChecked(prefs.getBoolean("vibration", true));
        switchTimer.setChecked(prefs.getBoolean("show_timer", true));

        // 0 = lento, 1 = normal, 2 = rápido
        int speed = prefs.getInt("snake_speed", 1);
        if (speed == 0) rgSpeed.check(R.id.rb_speed_slow);
        else if (speed == 2) rgSpeed.check(R.id.rb_speed_fast);
        else rgSpeed.check(R.id.rb_speed_normal);

        // Cada switch persiste su valor inmediatamente al cambiar
        switchSound.setOnCheckedChangeListener((b, checked) ->
                prefs.edit().putBoolean("sound", checked).apply());

        switchMusic.setOnCheckedChangeListener((b, checked) ->
                prefs.edit().putBoolean("music", checked).apply());

        switchVibration.setOnCheckedChangeListener((b, checked) ->
                prefs.edit().putBoolean("vibration", checked).apply());

        switchTimer.setOnCheckedChangeListener((b, checked) ->
                prefs.edit().putBoolean("show_timer", checked).apply());

        rgSpeed.setOnCheckedChangeListener((group, checkedId) -> {
            int s = 1;
            if (checkedId == R.id.rb_speed_slow)  s = 0;
            else if (checkedId == R.id.rb_speed_fast) s = 2;
            prefs.edit().putInt("snake_speed", s).apply();
            Toast.makeText(this, "Velocidad guardada", Toast.LENGTH_SHORT).show();
        });

        // Borrar puntuaciones
        btnClearScores.setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Borrar puntuaciones")
                .setMessage("¿Seguro que quieres borrar TODAS tus puntuaciones? Esta acción no se puede deshacer.")
                .setPositiveButton("Borrar todo", (d, w) -> {
                    DatabaseHelper db = DatabaseHelper.getInstance(this);
                    db.deleteAllScoresByUser(currentUsername);
                    db.recalcUserPoints(currentUsername); // actualiza la suma de récords
                    Toast.makeText(this, "Puntuaciones borradas", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show()
        );

        // Acerca de
        btnAbout.setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Game Center")
                .setMessage("Game Center v1.0\n\nDesarrollado como proyecto académico.\n\nJuegos disponibles:\n• 2048\n• Memoria\n• Snake\n\n© 2026")
                .setPositiveButton("OK", null)
                .show()
        );
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
