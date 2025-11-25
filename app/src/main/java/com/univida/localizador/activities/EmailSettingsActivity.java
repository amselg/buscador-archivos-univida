package com.univida.localizador.activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.univida.localizador.databinding.ActivityEmailSettingsBinding;
import com.univida.localizador.services.EmailService;

public class EmailSettingsActivity extends BaseActivity {

    private ActivityEmailSettingsBinding binding;
    private static final String PREFS_NAME = "EmailSettings";
    private static final String KEY_EMAIL = "sender_email";
    private static final String KEY_PASSWORD = "sender_password";
    private static final String KEY_REPORT_EMAIL = "report_email";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEmailSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        loadSettings();

        binding.buttonSave.setOnClickListener(v -> saveSettings());
        binding.buttonTest.setOnClickListener(v -> testSettings());
    }

    private void loadSettings() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String email = prefs.getString(KEY_EMAIL, "");
        String password = prefs.getString(KEY_PASSWORD, "");
        String reportEmail = prefs.getString(KEY_REPORT_EMAIL, "");

        binding.editTextEmail.setText(email);
        binding.editTextPassword.setText(password);
        binding.editTextReportEmail.setText(reportEmail);
    }

    private void saveSettings() {
        String email = binding.editTextEmail.getText().toString().trim();
        String password = binding.editTextPassword.getText().toString().trim();
        String reportEmail = binding.editTextReportEmail.getText().toString().trim();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Por favor complete email y contraseña", Toast.LENGTH_SHORT).show();
            return;
        }

        SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
        editor.putString(KEY_EMAIL, email);
        editor.putString(KEY_PASSWORD, password);
        editor.putString(KEY_REPORT_EMAIL, reportEmail);
        editor.apply();

        Toast.makeText(this, "Configuración guardada", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void testSettings() {
        String email = binding.editTextEmail.getText().toString().trim();
        String password = binding.editTextPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Guarde la configuración primero", Toast.LENGTH_SHORT).show();
            return;
        }

        // Send test email
        EmailService.sendEmail(this, email, "Prueba de Configuración",
                "Si recibe este correo, la configuración es correcta.");
    }
}
