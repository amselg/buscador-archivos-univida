package com.univida.localizador.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.univida.localizador.databinding.ActivityLoginBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.User;
import com.univida.localizador.models.UserManager;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * LoginActivity - Handles user authentication
 */
public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = DatabaseHelper.getInstance(this);

        binding.buttonLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });

        binding.textViewForgotPassword.setOnClickListener(v -> {
            Toast.makeText(LoginActivity.this,
                    "Por favor contacte al administrador para restablecer su contraseña.",
                    Toast.LENGTH_LONG).show();
        });
    }

    private void attemptLogin() {
        String login = binding.editTextUsername.getText().toString().trim();
        String pass = binding.editTextPassword.getText().toString().trim();

        if (TextUtils.isEmpty(login) || TextUtils.isEmpty(pass)) {
            Toast.makeText(this, "Por favor complete todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        User user = dbHelper.checkUser(login, pass);
        if (user == null) {
            Toast.makeText(this, "Usuario o contraseña incorrectos", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check expiration for 'pasante' role
        if ("pasante".equals(user.getRol()) && user.getExpiracion() != null) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                Date expirationDate = sdf.parse(user.getExpiracion());
                Date currentDate = new Date();

                if (expirationDate.before(currentDate)) {
                    Toast.makeText(this, "Su cuenta ha expirado. Contacte al administrador.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
            } catch (ParseException e) {
                // If date parsing fails, allow login
            }
        }

        // Save user globally
        UserManager.getInstance().setCurrentUser(user);

        // Navigate to MenuActivity
        Intent intent = new Intent(LoginActivity.this, MenuActivity.class);
        startActivity(intent);
        finish();
    }
}
