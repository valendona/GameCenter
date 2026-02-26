package com.example.juegomacia.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.juegomacia.R;
import com.example.juegomacia.database.DatabaseHelper;
import com.example.juegomacia.model.User;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsername, etPassword;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        db = DatabaseHelper.getInstance(this);

        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        Button btnLogin = findViewById(R.id.btn_login);
        TextView tvRegister = findViewById(R.id.tv_register);

        btnLogin.setOnClickListener(v -> attemptLogin());
        tvRegister.setOnClickListener(v -> showRegisterDialog());
    }

    private void attemptLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Por favor, completa todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        User user = db.getUser(username, password);
        if (user != null) {
            // Guardar el usuario en sesión para que otras pantallas lo recuperen
            SharedPreferences.Editor editor = getSharedPreferences("session", MODE_PRIVATE).edit();
            editor.putString("username", user.getUsername());
            editor.putString("display_name", user.getDisplayName());
            editor.apply();

            startActivity(new Intent(this, MainMenuActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Usuario o contraseña incorrectos", Toast.LENGTH_SHORT).show();
        }
    }

    private void showRegisterDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.DarkAlertDialog);
        builder.setTitle("Registrar nuevo usuario");

        android.view.View view = getLayoutInflater().inflate(R.layout.dialog_register, null);
        builder.setView(view);

        EditText etNewUser = view.findViewById(R.id.et_new_username);
        EditText etNewPass = view.findViewById(R.id.et_new_password);
        EditText etConfirm = view.findViewById(R.id.et_confirm_password);
        EditText etNewName = view.findViewById(R.id.et_new_display_name);

        builder.setPositiveButton("Registrar", null);
        builder.setNegativeButton("Cancelar", null);

        // Validar y registrar solo cuando se pulsa el botón positivo
        AlertDialog d = builder.create();
        d.setOnShowListener(dlg -> {
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String u = etNewUser.getText().toString().trim();
                String p = etNewPass.getText().toString().trim();
                String c = etConfirm.getText().toString().trim();
                String n = etNewName.getText().toString().trim();

                if (TextUtils.isEmpty(u) || TextUtils.isEmpty(p) || TextUtils.isEmpty(c) || TextUtils.isEmpty(n)) {
                    Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show();
                    return;
                }
                // La contraseña mínima es 4 caracteres
                if (p.length() < 4) {
                    Toast.makeText(this, "La contraseña debe tener al menos 4 caracteres", Toast.LENGTH_SHORT).show();
                    return;
                }
                // Las dos contraseñas deben coincidir
                if (!p.equals(c)) {
                    Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
                    return;
                }
                boolean success = db.insertUser(u, p, n);
                if (success) {
                    Toast.makeText(this, "Usuario registrado. Ya puedes iniciar sesión!", Toast.LENGTH_SHORT).show();
                    d.dismiss();
                } else {
                    Toast.makeText(this, "El nombre de usuario ya existe", Toast.LENGTH_SHORT).show();
                }
            });
        });
        d.show();
    }
}
