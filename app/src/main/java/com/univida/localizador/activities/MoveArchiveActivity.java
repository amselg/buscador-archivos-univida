package com.univida.localizador.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;

import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;
import com.univida.localizador.databinding.ActivityMoveArchiveBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.Location;
import com.univida.localizador.models.User;
import com.univida.localizador.models.UserManager;
import com.univida.localizador.utils.NotificationUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * MoveArchiveActivity - Move archives: Scan Archive -> Select New Location ->
 * Confirm
 */
public class MoveArchiveActivity extends BaseActivity {
    private ActivityMoveArchiveBinding binding;
    private DatabaseHelper dbHelper;
    private User currentUser;
    private List<Location> locations;
    private String scannedArchiveCode = null;

    private Location selectedNewLocation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMoveArchiveBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Toolbar back navigation
        setSupportActionBar(binding.toolbarMove);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        binding.toolbarMove.setNavigationOnClickListener(v -> onBackPressed());

        dbHelper = DatabaseHelper.getInstance(this);
        currentUser = UserManager.getInstance().getCurrentUser();

        // Validate user is logged in
        if (currentUser == null) {
            Toast.makeText(this, "Error: Usuario no identificado. Por favor inicie sesión nuevamente.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        loadLocations();

        binding.buttonStartScan.setOnClickListener(v -> startScanning());
        binding.buttonConfirmMove.setOnClickListener(v -> confirmMove());

        // Animation
        android.view.animation.Animation animation = android.view.animation.AnimationUtils.loadAnimation(this,
                com.univida.localizador.R.anim.fade_in_slide);
        binding.cardScan.startAnimation(animation);
    }

    private void loadLocations() {
        locations = dbHelper.getAllLocations();
        List<String> locationNames = new ArrayList<>();
        for (Location location : locations) {
            locationNames.add(location.toString());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, locationNames);
        binding.autoCompleteNewLocation.setAdapter(adapter);

        binding.autoCompleteNewLocation.setOnItemClickListener((parent, view, position, id) -> {
            selectedNewLocation = locations.get(position);
        });
    }

    private void startScanning() {
        scannedArchiveCode = null;
        binding.cardLocationSelection.setVisibility(View.GONE);
        binding.textViewStatus.setText("Iniciando escáner...");
        binding.textViewArchiveCode.setText("Archivo: -");

        GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build();

        GmsBarcodeScanner scanner = GmsBarcodeScanning.getClient(this, options);

        scanner.startScan()
                .addOnSuccessListener(barcode -> {
                    String rawValue = barcode.getRawValue();
                    if (rawValue != null) {
                        processArchiveScan(rawValue);
                    } else {
                        Toast.makeText(this, "No se pudo leer el código", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnCanceledListener(() -> {
                    Toast.makeText(this, "Escaneo cancelado", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al escanear: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void processArchiveScan(String scannedData) {
        // Parse scanned data to extract code if it's in the format "Archivo:CODE..."
        String archiveCode = scannedData;
        if (scannedData.startsWith("Archivo:")) {
            String[] lines = scannedData.split("\n");
            for (String line : lines) {
                if (line.startsWith("Archivo:")) {
                    archiveCode = line.substring("Archivo:".length()).trim();
                    break;
                }
            }
        }

        // Check if the scanned code exists in registered archives
        com.univida.localizador.models.Archive archive = dbHelper.searchArchiveByCode(archiveCode);
        if (archive == null) {
            Toast.makeText(this, "Archivo no encontrado: " + archiveCode,
                    Toast.LENGTH_SHORT).show();
            binding.textViewStatus.setText("Error: Archivo no encontrado (" + archiveCode + ")");
            return;
        }

        scannedArchiveCode = archiveCode;
        binding.textViewStatus.setText("Archivo identificado. Seleccione la nueva ubicación.");
        binding.textViewArchiveCode.setText("Archivo: " + archiveCode);
        binding.cardLocationSelection.setVisibility(View.VISIBLE);

        // Animate selection card
        android.view.animation.Animation animation = android.view.animation.AnimationUtils.loadAnimation(this,
                com.univida.localizador.R.anim.fade_in_slide);
        binding.cardLocationSelection.startAnimation(animation);
    }

    private void confirmMove() {
        if (scannedArchiveCode == null) {
            Toast.makeText(this, "Primero debe escanear un archivo", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedNewLocation == null) {
            Toast.makeText(this, "Seleccione una ubicación válida", Toast.LENGTH_SHORT).show();
            return;
        }

        Location newLocation = selectedNewLocation;

        if (currentUser == null) {
            Toast.makeText(this, "Error: Usuario no identificado", Toast.LENGTH_SHORT).show();
            return;
        }

        // Get current archive state BEFORE move to know the old location
        com.univida.localizador.models.Archive archiveBeforeMove = dbHelper.searchArchiveByCode(scannedArchiveCode);
        String oldLocationId = (archiveBeforeMove != null) ? archiveBeforeMove.getIdUbicacionFk() : null;

        // Determine movement type
        String eventType = "Movimiento"; // Default
        int selectedId = binding.radioGroupMovementType.getCheckedRadioButtonId();
        if (selectedId == com.univida.localizador.R.id.radioLoan) {
            eventType = "Préstamo";
        } else if (selectedId == com.univida.localizador.R.id.radioReturn) {
            eventType = "Devolución";
        }

        boolean success = dbHelper.moveArchive(
                scannedArchiveCode,
                newLocation.getId(),
                currentUser.getNombre());

        if (success) {
            // Sync with Firebase
            try {
                if (archiveBeforeMove != null) {
                    com.univida.localizador.data.FirebaseHelper.getInstance()
                            .updateArchiveLocation(archiveBeforeMove.getId(), newLocation.getId());

                    // Create History Entry for Firebase
                    String historyId = "H-" + System.currentTimeMillis();
                    String currentDate = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                            java.util.Locale.getDefault()).format(new java.util.Date());
                    com.univida.localizador.models.HistoryEntry history = new com.univida.localizador.models.HistoryEntry(
                            historyId,
                            scannedArchiveCode,
                            eventType, // Use selected event type
                            currentDate,
                            currentUser.getNombre(),
                            oldLocationId,
                            newLocation.getId(),
                            eventType + " a " + newLocation.toString());
                    com.univida.localizador.data.FirebaseHelper.getInstance().saveHistory(history);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            // Also update local history with correct event type (moveArchive uses
            // "Movimiento" by default)
            // We need to insert a specific history entry for Loan/Return if needed, or
            // update the last one
            // Since moveArchive already inserts a history entry, let's update it or insert
            // a new one with correct type
            // Actually, moveArchive in DatabaseHelper hardcodes "Movimiento". We should
            // update DatabaseHelper to accept eventType
            // For now, let's manually insert the correct history entry to override or
            // supplement

            // Better approach: Update DatabaseHelper.moveArchive to accept eventType.
            // Since I cannot change DatabaseHelper signature easily without breaking other
            // things,
            // I will update the last history entry for this archive to reflect the correct
            // event type.
            dbHelper.updateLastHistoryEventType(scannedArchiveCode, eventType);

            NotificationUtils.showArchiveMovementNotification(
                    this,
                    scannedArchiveCode,
                    newLocation.getId(),
                    currentUser.getNombre());

            Toast.makeText(this, "Archivo movido exitosamente a " + newLocation.toString(),
                    Toast.LENGTH_LONG).show();

            // Reset UI
            binding.textViewStatus.setText("Movimiento completado exitosamente");
            binding.cardLocationSelection.setVisibility(View.GONE);
            scannedArchiveCode = null;
            binding.textViewArchiveCode.setText("Archivo: -");
        } else {
            Toast.makeText(this, "Error al mover el archivo", Toast.LENGTH_SHORT).show();
            binding.textViewStatus.setText("Error al mover el archivo");
        }
    }
}
