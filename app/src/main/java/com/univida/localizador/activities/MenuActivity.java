package com.univida.localizador.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.univida.localizador.databinding.ActivityMenuBinding;
import com.univida.localizador.models.User;
import com.univida.localizador.models.UserManager;

/**
 * MenuActivity - Main menu with role-based button visibility
 */
public class MenuActivity extends AppCompatActivity {
    private ActivityMenuBinding binding;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMenuBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        currentUser = UserManager.getInstance().getCurrentUser();
        if (currentUser == null) {
            // If no user, go back to login
            finish();
            return;
        }

        setupButtonVisibility();
        setupClickListeners();
    }

    private void setupButtonVisibility() {
        String rol = currentUser.getRol();

        // Only 'super' can see administration section
        if ("super".equals(rol)) {
            binding.cardAdmin.setVisibility(View.VISIBLE);
        } else {
            binding.cardAdmin.setVisibility(View.GONE);
        }
    }

    private void setupClickListeners() {
        binding.buttonSearch.setOnClickListener(v -> {
            startActivity(new Intent(this, SearchActivity.class));
        });

        binding.buttonRegisterArchive.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterArchiveActivity.class));
        });

        binding.buttonMoveArchive.setOnClickListener(v -> {
            startActivity(new Intent(this, MoveArchiveActivity.class));
        });

        binding.buttonManageLocations.setOnClickListener(v -> {
            startActivity(new Intent(this, ManageLocationsActivity.class));
        });

        binding.buttonManageUsers.setOnClickListener(v -> {
            startActivity(new Intent(this, ManageUsersActivity.class));
        });

        binding.buttonHistoryAudit.setOnClickListener(v -> {
            startActivity(new Intent(this, HistoryAuditActivity.class));
        });

        binding.buttonLogout.setOnClickListener(v -> {
            UserManager.getInstance().clearUser();
            finish();
        });
    }
}

