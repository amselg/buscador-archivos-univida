package com.univida.localizador.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.univida.localizador.models.UserManager;

/**
 * BaseActivity - Handles auto-logout functionality
 */
public class BaseActivity extends AppCompatActivity {

    private static final long INACTIVITY_TIMEOUT = 5 * 60 * 1000; // 5 minutes
    private Handler handler;
    private Runnable logoutRunnable;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handler = new Handler(Looper.getMainLooper());
        logoutRunnable = () -> {
            logout();
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        startInactivityTimer();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopInactivityTimer();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        resetInactivityTimer();
        return super.dispatchTouchEvent(ev);
    }

    private void startInactivityTimer() {
        handler.postDelayed(logoutRunnable, INACTIVITY_TIMEOUT);
    }

    private void stopInactivityTimer() {
        handler.removeCallbacks(logoutRunnable);
    }

    private void resetInactivityTimer() {
        stopInactivityTimer();
        startInactivityTimer();
    }

    private void logout() {
        // Clear user session
        UserManager.getInstance().clearUser();

        // Redirect to LoginActivity
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
