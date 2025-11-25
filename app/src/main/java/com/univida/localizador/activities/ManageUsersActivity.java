package com.univida.localizador.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.gms.tasks.OnFailureListener;
import androidx.annotation.NonNull;

import com.univida.localizador.R;
import com.univida.localizador.adapters.UserAdapter;
import com.univida.localizador.databinding.ActivityManageUsersBinding;
import com.univida.localizador.databinding.DialogAddUserBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.User;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * ManageUsersActivity - Manage users (Super user only)
 */
public class ManageUsersActivity extends BaseActivity {
    private ActivityManageUsersBinding binding;
    private DatabaseHelper dbHelper;
    private UserAdapter adapter;
    private List<User> users;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManageUsersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Toolbar back navigation
        setSupportActionBar(binding.toolbarUsers);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        binding.toolbarUsers.setNavigationOnClickListener(v -> onBackPressed());

        dbHelper = DatabaseHelper.getInstance(this);

        binding.recyclerViewUsers.setLayoutManager(new LinearLayoutManager(this));

        binding.fabAddUser.setOnClickListener(v -> toggleAddUserCard(true));
        binding.buttonCancelAdd.setOnClickListener(v -> toggleAddUserCard(false));
        binding.buttonSaveUser.setOnClickListener(v -> saveUser());

        setupRoleDropdown();
        loadUsers();
    }

    private void setupRoleDropdown() {
        List<String> roles = new ArrayList<>();
        roles.add("Admin");
        roles.add("Pasante");
        ArrayAdapter<String> roleAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, roles);
        binding.autoCompleteRol.setAdapter(roleAdapter);
        binding.autoCompleteRol.setText(roles.get(0), false);
    }

    private void loadUsers() {
        users = dbHelper.getAllUsers();
        if (users == null) {
            users = new ArrayList<>();
        }
        adapter = new UserAdapter(users, this);
        binding.recyclerViewUsers.setAdapter(adapter);
    }

    private void toggleAddUserCard(boolean show) {
        if (show) {
            if (binding.cardAddUser.getVisibility() != View.VISIBLE) {
                binding.cardAddUser.setVisibility(View.VISIBLE);
                android.view.animation.Animation animation = android.view.animation.AnimationUtils.loadAnimation(this,
                        com.univida.localizador.R.anim.fade_in_slide);
                binding.cardAddUser.startAnimation(animation);
                binding.fabAddUser.hide();
            }
        } else {
            if (binding.cardAddUser.getVisibility() == View.VISIBLE) {
                binding.cardAddUser.setVisibility(View.GONE);
                binding.fabAddUser.show();
                // Clear fields
                binding.editTextLogin.setText("");
                binding.editTextPassword.setText("");
                binding.editTextNombre.setText("");
                binding.editTextEmail.setText("");
                binding.autoCompleteRol.setText("Admin", false);
            }
        }
    }

    private void saveUser() {
        String login = binding.editTextLogin.getText().toString().trim();
        String pass = binding.editTextPassword.getText().toString().trim();
        String nombre = binding.editTextNombre.getText().toString().trim();
        String rol = binding.autoCompleteRol.getText().toString().toLowerCase();
        String email = binding.editTextEmail.getText().toString().trim();

        String expiracion = null;
        if ("pasante".equals(rol)) {
            // Set expiration to 6 months from now
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.MONTH, 6);
            expiracion = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());
        }

        if (TextUtils.isEmpty(login) || TextUtils.isEmpty(pass) || TextUtils.isEmpty(nombre)
                || TextUtils.isEmpty(email)) {
            Toast.makeText(this, "Complete todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = dbHelper.addUser(login, pass, nombre, rol, expiracion, email);
        if (userId != null) {
            // Save to Firebase
            try {
                com.univida.localizador.models.User user = new com.univida.localizador.models.User(
                        userId, login, pass, nombre, rol, expiracion, email);
                com.univida.localizador.data.FirebaseHelper.getInstance().saveUser(user)
                        .addOnFailureListener(e -> {
                            Toast.makeText(ManageUsersActivity.this, "Error Firebase: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        });
            } catch (Exception e) {
                e.printStackTrace();
            }

            Toast.makeText(this, "Usuario agregado exitosamente", Toast.LENGTH_SHORT).show();
            loadUsers();
            toggleAddUserCard(false);
        } else {
            Toast.makeText(this, "Error al agregar usuario", Toast.LENGTH_SHORT).show();
        }
    }

    public void onUserDeleted() {
        loadUsers();
    }

    public void onUserExpirationExtended(String userId) {
        // Extend expiration by 6 months
        User user = null;
        for (User u : users) {
            if (u.getId().equals(userId)) {
                user = u;
                break;
            }
        }

        if (user != null && user.getExpiracion() != null) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                Calendar cal = Calendar.getInstance();
                cal.setTime(sdf.parse(user.getExpiracion()));
                cal.add(Calendar.MONTH, 6);
                String newExpiration = sdf.format(cal.getTime());

                boolean success = dbHelper.updateUserExpiration(userId, newExpiration);
                if (success) {
                    // Actualizar el objeto user con la nueva fecha
                    user.setExpiracion(newExpiration);

                    // Sincronizar con Firebase
                    com.univida.localizador.data.FirebaseHelper.getInstance()
                            .updateUser(user)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Estadía extendida y sincronizada", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this,
                                        "Estadía extendida localmente. Error al sincronizar: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            });

                    loadUsers();
                } else {
                    Toast.makeText(this, "Error al extender estadía", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Error al procesar fecha", Toast.LENGTH_SHORT).show();
            }
        }
    }

    public void onUserSendPassword(User user) {
        if (TextUtils.isEmpty(user.getEmail())) {
            Toast.makeText(this, "El usuario no tiene email registrado", Toast.LENGTH_SHORT).show();
            return;
        }

        String subject = "Credenciales de Acceso - Buscador Archivos";
        String body = "Hola " + user.getNombre() + ",\n\n" +
                "Sus credenciales de acceso son:\n" +
                "Usuario: " + user.getLogin() + "\n" +
                "Contraseña: " + user.getPass() + "\n\n" +
                "Por favor, cambie su contraseña después de iniciar sesión.\n\n" +
                "Saludos,\nAdministración";

        com.univida.localizador.services.EmailService.sendEmail(this, user.getEmail(), subject, body);
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        getMenuInflater().inflate(R.menu.menu_manage_users, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == R.id.action_email_settings) {
            startActivity(new android.content.Intent(this, EmailSettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
