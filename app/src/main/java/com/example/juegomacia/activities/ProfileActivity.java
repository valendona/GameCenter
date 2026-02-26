package com.example.juegomacia.activities;

import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.WindowCompat;

import com.example.juegomacia.R;
import com.example.juegomacia.database.DatabaseHelper;
import com.example.juegomacia.model.Score;
import com.example.juegomacia.model.User;
import com.google.android.material.textfield.TextInputEditText;

public class ProfileActivity extends AppCompatActivity {

    private String currentUsername;
    private DatabaseHelper db;
    private ImageView ivPhoto;

    // Launcher para seleccionar imagen de la galería
    private final ActivityResultLauncher<String> pickImage =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                // Persistir permiso para seguir leyendo la imagen tras reiniciar la app
                getContentResolver().takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                ivPhoto.setImageURI(uri);
                db.updateUserPhoto(currentUsername, uri.toString());
                Toast.makeText(this, "Foto actualizada", Toast.LENGTH_SHORT).show();
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        db = DatabaseHelper.getInstance(this);
        SharedPreferences prefs = getSharedPreferences("session", MODE_PRIVATE);
        currentUsername = prefs.getString("username", "");

        Toolbar toolbar = findViewById(R.id.toolbar_profile);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        ivPhoto               = findViewById(R.id.iv_profile_photo);
        Button btnChangePhoto  = findViewById(R.id.btn_change_photo);
        TextInputEditText etName     = findViewById(R.id.et_display_name);
        Button btnSaveName     = findViewById(R.id.btn_save_name);
        TextInputEditText etCurrent  = findViewById(R.id.et_current_password);
        TextInputEditText etNew      = findViewById(R.id.et_new_password);
        TextInputEditText etConfirm  = findViewById(R.id.et_confirm_password);
        Button btnChangePass    = findViewById(R.id.btn_change_password);
        TextView tvUsernameInfo = findViewById(R.id.tv_username_info);
        TextView tvRank         = findViewById(R.id.tv_rank);
        TextView tvRankPoints   = findViewById(R.id.tv_rank_points);
        TextView tvRankNext     = findViewById(R.id.tv_rank_next);

        // Rellenar con datos actuales
        User user = db.getUserByUsername(currentUsername);
        if (user != null) {
            etName.setText(user.getDisplayName());
            tvUsernameInfo.setText(user.getUsername());
            if (user.getPhotoPath() != null) {
                try {
                    ivPhoto.setImageURI(Uri.parse(user.getPhotoPath()));
                } catch (Exception e) {
                    ivPhoto.setImageResource(R.drawable.ic_launcher_foreground);
                }
            }
        }

        // Calcular y mostrar rango automático
        refreshRank(tvRank, tvRankPoints, tvRankNext);

        // Cambiar foto
        btnChangePhoto.setOnClickListener(v -> pickImage.launch("image/*"));

        // Guardar nombre
        btnSaveName.setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            if (name.isEmpty()) {
                Toast.makeText(this, "El nombre no puede estar vacío", Toast.LENGTH_SHORT).show();
                return;
            }
            if (db.updateDisplayName(currentUsername, name)) {
                Toast.makeText(this, "Nombre actualizado", Toast.LENGTH_SHORT).show();
            }
        });


        // Cambiar contraseña
        btnChangePass.setOnClickListener(v -> {
            String current = etCurrent.getText() != null ? etCurrent.getText().toString() : "";
            String newPass  = etNew.getText()     != null ? etNew.getText().toString()     : "";
            String confirm  = etConfirm.getText() != null ? etConfirm.getText().toString() : "";

            if (TextUtils.isEmpty(current) || TextUtils.isEmpty(newPass) || TextUtils.isEmpty(confirm)) {
                Toast.makeText(this, "Rellena todos los campos", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!db.checkPassword(currentUsername, current)) {
                Toast.makeText(this, "La contraseña actual es incorrecta", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!newPass.equals(confirm)) {
                Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
                return;
            }
            if (newPass.length() < 4) {
                Toast.makeText(this, "La contraseña debe tener al menos 4 caracteres", Toast.LENGTH_SHORT).show();
                return;
            }
            if (db.updatePassword(currentUsername, newPass)) {
                etCurrent.setText("");
                etNew.setText("");
                etConfirm.setText("");
                Toast.makeText(this, "Contraseña cambiada correctamente", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Recalcula y muestra el rango actual del usuario, sus puntos totales
     * y cuántos puntos le faltan para alcanzar el siguiente rango.
     */
    private void refreshRank(TextView tvRank, TextView tvRankPoints, TextView tvRankNext) {
        // Sumar los récords de cada juego para obtener la puntuación total
        int total = 0;
        for (Score s : db.getBestScoresByUser(currentUsername)) total += s.getScore();

        String rank = DatabaseHelper.calcRank(total);
        tvRank.setText(rank);
        tvRankPoints.setText(total + " puntos totales");

        // Mostrar cuántos puntos faltan para el siguiente rango
        int[] thresholds = {200, 800, 2000, 5000, 10000, 20000};
        String[] names   = {"⚔️ Novato", "🥉 Amateur", "🥈 Avanzado", "🥇 Experto", "💎 Maestro", "👑 Leyenda"};
        String next = "";
        for (int i = 0; i < thresholds.length; i++) {
            if (total < thresholds[i]) {
                next = "Faltan " + (thresholds[i] - total) + " pts para " + names[i];
                break;
            }
        }
        tvRankNext.setText(next);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
