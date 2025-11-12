package com.univida.localizador.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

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
public class ManageUsersActivity extends AppCompatActivity {
    private ActivityManageUsersBinding binding;
    private DatabaseHelper dbHelper;
    private UserAdapter adapter;
    private List<User> users;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManageUsersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = DatabaseHelper.getInstance(this);

        binding.recyclerViewUsers.setLayoutManager(new LinearLayoutManager(this));
        
        binding.buttonAddUser.setOnClickListener(v -> showAddUserDialog());
        
        loadUsers();
    }

    private void loadUsers() {
        users = dbHelper.getAllUsers();
        adapter = new UserAdapter(users, this);
        binding.recyclerViewUsers.setAdapter(adapter);
    }

    private void showAddUserDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        DialogAddUserBinding dialogBinding = DialogAddUserBinding.inflate(getLayoutInflater());
        builder.setView(dialogBinding.getRoot());
        builder.setTitle("Agregar Usuario");

        // Populate role spinner
        List<String> roles = new ArrayList<>();
        roles.add("Admin");
        roles.add("Pasante");
        ArrayAdapter<String> roleAdapter = new ArrayAdapter<>(this, 
                android.R.layout.simple_spinner_item, roles);
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        dialogBinding.spinnerRol.setAdapter(roleAdapter);

        builder.setPositiveButton("Guardar", (dialog, which) -> {
            String login = dialogBinding.editTextLogin.getText().toString().trim();
            String pass = dialogBinding.editTextPassword.getText().toString().trim();
            String nombre = dialogBinding.editTextNombre.getText().toString().trim();
            String rol = dialogBinding.spinnerRol.getSelectedItem().toString().toLowerCase();
            
            String expiracion = null;
            if ("pasante".equals(rol)) {
                // Set expiration to 6 months from now
                Calendar cal = Calendar.getInstance();
                cal.add(Calendar.MONTH, 6);
                expiracion = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());
            }

            if (TextUtils.isEmpty(login) || TextUtils.isEmpty(pass) || TextUtils.isEmpty(nombre)) {
                Toast.makeText(this, "Complete todos los campos", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean success = dbHelper.addUser(login, pass, nombre, rol, expiracion);
            if (success) {
                Toast.makeText(this, "Usuario agregado exitosamente", Toast.LENGTH_SHORT).show();
                loadUsers();
            } else {
                Toast.makeText(this, "Error al agregar usuario", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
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
                    Toast.makeText(this, "Estadía extendida exitosamente", Toast.LENGTH_SHORT).show();
                    loadUsers();
                } else {
                    Toast.makeText(this, "Error al extender estadía", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Error al procesar fecha", Toast.LENGTH_SHORT).show();
            }
        }
    }
}

