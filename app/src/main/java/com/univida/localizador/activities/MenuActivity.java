package com.univida.localizador.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import com.univida.localizador.databinding.ActivityMenuBinding;
import com.univida.localizador.models.User;
import com.univida.localizador.models.UserManager;

/**
 * MenuActivity - Main menu with role-based button visibility
 */
public class MenuActivity extends BaseActivity {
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

        // Start Real-time Sync
        com.univida.localizador.data.FirebaseHelper.getInstance().startSync(this);

        setupButtonVisibility();
        setupClickListeners();
    }

    private void setupButtonVisibility() {
        String rol = currentUser.getRol();

        // Only 'super' can see administration section
        if ("super".equals(rol)) {
            binding.adminSection.setVisibility(View.VISIBLE);
        } else {
            binding.adminSection.setVisibility(View.GONE);
        }

        // Apply animation
        android.view.animation.Animation animation = android.view.animation.AnimationUtils.loadAnimation(this,
                com.univida.localizador.R.anim.fade_in_slide);
        binding.mainGrid.startAnimation(animation);
    }

    private void setupClickListeners() {
        binding.cardSearch.setOnClickListener(v -> {
            startActivity(new Intent(this, SearchActivity.class));
        });

        binding.cardRegister.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterArchiveActivity.class));
        });

        binding.cardMove.setOnClickListener(v -> {
            startActivity(new Intent(this, MoveArchiveActivity.class));
        });

        binding.cardLocations.setOnClickListener(v -> {
            startActivity(new Intent(this, ManageLocationsActivity.class));
        });

        binding.cardUsers.setOnClickListener(v -> {
            startActivity(new Intent(this, ManageUsersActivity.class));
        });

        binding.cardHistory.setOnClickListener(v -> {
            startActivity(new Intent(this, HistoryAuditActivity.class));
        });

        binding.buttonLogout.setOnClickListener(v -> {
            UserManager.getInstance().clearUser();
            finish();
        });
    }
}
