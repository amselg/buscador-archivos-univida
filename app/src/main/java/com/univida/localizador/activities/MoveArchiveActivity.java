package com.univida.localizador.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.univida.localizador.databinding.ActivityMoveArchiveBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.User;
import com.univida.localizador.models.UserManager;
import com.univida.localizador.utils.NotificationUtils;

/**
 * MoveArchiveActivity - Move archives using state machine for QR scanning
 * State 0: Scan archive
 * State 1: Scan new location
 */
public class MoveArchiveActivity extends AppCompatActivity {
    private ActivityMoveArchiveBinding binding;
    private DatabaseHelper dbHelper;
    private User currentUser;
    
    // State machine: 0 = waiting for archive scan, 1 = waiting for location scan
    private int scanState = 0;
    private String scannedArchiveCode = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMoveArchiveBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = DatabaseHelper.getInstance(this);
        currentUser = UserManager.getInstance().getCurrentUser();

        binding.buttonStartScan.setOnClickListener(v -> {
            startScanning();
        });
    }

    private void startScanning() {
        scanState = 0;
        scannedArchiveCode = null;
        binding.textViewStatus.setText("Escaneando ARCHIVO...");
        
        // Launch QR scanner for archive
        IntentIntegrator integrator = new IntentIntegrator(this);
        integrator.setPrompt("Escanee el código del ARCHIVO");
        integrator.setOrientationLocked(false);
        integrator.initiateScan();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null && result.getContents() != null) {
            String scannedData = result.getContents();
            
            if (scanState == 0) {
                // State 0: Archive scanned
                processArchiveScan(scannedData);
            } else if (scanState == 1) {
                // State 1: Location scanned
                processLocationScan(scannedData);
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void processArchiveScan(String scannedData) {
        // Check if the scanned code exists in registered archives
        com.univida.localizador.models.Archive archive = dbHelper.searchArchiveByCode(scannedData);
        if (archive == null) {
            Toast.makeText(this, "Archivo no encontrado. Intente nuevamente.", 
                         Toast.LENGTH_SHORT).show();
            binding.textViewStatus.setText("Error: Archivo no encontrado");
            scanState = 0;
            return;
        }

        scannedArchiveCode = scannedData;
        scanState = 1;
        binding.textViewStatus.setText("Archivo: " + scannedData + "\nEscaneando NUEVA UBICACIÓN...");
        
        // Launch QR scanner for location
        IntentIntegrator integrator = new IntentIntegrator(this);
        integrator.setPrompt("Escanee el código de la NUEVA UBICACIÓN");
        integrator.setOrientationLocked(false);
        integrator.initiateScan();
    }

    private void processLocationScan(String scannedLocationId) {
        if (scannedArchiveCode == null) {
            Toast.makeText(this, "Error: No se detectó el archivo", Toast.LENGTH_SHORT).show();
            resetState();
            return;
        }

        // Verify location exists
        com.univida.localizador.models.Location location = dbHelper.getLocationById(scannedLocationId);
        if (location == null) {
            Toast.makeText(this, "Ubicación no encontrada. Intente nuevamente.", 
                         Toast.LENGTH_SHORT).show();
            binding.textViewStatus.setText("Error: Ubicación no encontrada");
            scanState = 1; // Stay in state 1 to retry location scan
            return;
        }

        // Perform the move
        if (currentUser == null) {
            Toast.makeText(this, "Error: Usuario no identificado", Toast.LENGTH_SHORT).show();
            resetState();
            return;
        }

        boolean success = dbHelper.moveArchive(
                scannedArchiveCode,
                scannedLocationId,
                currentUser.getNombre()
        );

        if (success) {
            NotificationUtils.showArchiveMovementNotification(
                    this,
                    scannedArchiveCode,
                    scannedLocationId,
                    currentUser.getNombre()
            );
            Toast.makeText(this, "Archivo movido exitosamente a " + location.toString(), 
                         Toast.LENGTH_LONG).show();
            binding.textViewStatus.setText("Movimiento completado:\n" +
                    "Archivo: " + scannedArchiveCode + "\n" +
                    "Nueva ubicación: " + location.toString());
        } else {
            Toast.makeText(this, "Error al mover el archivo", Toast.LENGTH_SHORT).show();
            binding.textViewStatus.setText("Error al mover el archivo");
        }

        // Reset state after a delay
        resetState();
    }

    private void resetState() {
        scanState = 0;
        scannedArchiveCode = null;
        // Optionally clear status after a few seconds
    }
}

