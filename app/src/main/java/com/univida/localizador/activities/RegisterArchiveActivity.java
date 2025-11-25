package com.univida.localizador.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.Task;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.univida.localizador.data.FirebaseHelper;
import com.univida.localizador.databinding.ActivityRegisterArchiveBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.Archive;
import com.univida.localizador.models.Location;
import com.univida.localizador.models.User;
import com.univida.localizador.models.UserManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Date;
import java.text.SimpleDateFormat;

/**
 * RegisterArchiveActivity - Register new archives manually
 */
public class RegisterArchiveActivity extends BaseActivity {
    private ActivityRegisterArchiveBinding binding;
    private DatabaseHelper dbHelper;
    private User currentUser;
    private List<Location> locations;
    private String selectedLocationId;
    private Uri lastGeneratedPdfUri;

    // Arrays for spinners
    private String[] types = { "LEG", "SIN" };
    private String[] cities = { "OR", "LP", "CB", "SC", "PT", "TJ", "BN", "PD" };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterArchiveBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Toolbar back navigation
        setSupportActionBar(binding.toolbarRegister);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        binding.toolbarRegister.setNavigationOnClickListener(v -> onBackPressed());

        dbHelper = DatabaseHelper.getInstance(this);
        currentUser = UserManager.getInstance().getCurrentUser();

        if (currentUser == null) {
            finish();
            return;
        }

        setupSpinners();
        loadLocations();
        setupClickListeners();

        // Animation
        android.view.animation.Animation animation = android.view.animation.AnimationUtils.loadAnimation(this,
                com.univida.localizador.R.anim.fade_in_slide);
        binding.cardRegisterForm.startAnimation(animation);
    }

    private void setupSpinners() {
        // Setup Type Dropdown
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, types);
        binding.autoCompleteType.setAdapter(typeAdapter);
        binding.autoCompleteType.setText(types[0], false); // Default selection

        // Setup City Dropdown
        ArrayAdapter<String> cityAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, cities);
        binding.autoCompleteCity.setAdapter(cityAdapter);
        binding.autoCompleteCity.setText(cities[0], false); // Default selection
    }

    private void loadLocations() {
        locations = dbHelper.getAllLocations();
        List<String> locationNames = new ArrayList<>();
        for (Location loc : locations) {
            locationNames.add(loc.getDeposito() + " - " + loc.getEstante() + " - " + loc.getSeccion());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, locationNames);
        binding.autoCompleteLocation.setAdapter(adapter);

        binding.autoCompleteLocation.setOnItemClickListener((parent, view, position, id) -> {
            selectedLocationId = locations.get(position).getId();
        });
    }

    private void setupClickListeners() {
        binding.buttonSave.setOnClickListener(v -> saveArchive());
        binding.buttonViewQrPdf.setOnClickListener(v -> viewGeneratedPdf());
    }

    private void saveArchive() {
        String nombreCompleto = binding.editTextArchiveName.getText().toString().trim();
        String type = binding.autoCompleteType.getText().toString();
        String number = binding.editTextNumber.getText().toString().trim();
        String city = binding.autoCompleteCity.getText().toString();

        // Validar nombre completo
        if (nombreCompleto.isEmpty()) {
            binding.editTextArchiveName.setError("Por favor ingrese el nombre del archivo");
            binding.editTextArchiveName.requestFocus();
            return;
        }

        if (nombreCompleto.length() < 3) {
            binding.editTextArchiveName.setError("El nombre debe tener al menos 3 caracteres");
            binding.editTextArchiveName.requestFocus();
            return;
        }

        // Validar que solo contenga caracteres permitidos (letras, números, espacios y
        // caracteres básicos)
        if (!nombreCompleto.matches("^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ .,\\-]+$")) {
            binding.editTextArchiveName.setError("Solo se permiten letras, números y caracteres básicos (. , -)");
            binding.editTextArchiveName.requestFocus();
            return;
        }

        // Validar número
        if (number.isEmpty()) {
            binding.editTextNumber.setError("Por favor ingrese el número");
            binding.editTextNumber.requestFocus();
            return;
        }

        // Validar que el número sea válido y mayor a 0
        try {
            int num = Integer.parseInt(number);
            if (num <= 0) {
                binding.editTextNumber.setError("El número debe ser mayor a 0");
                binding.editTextNumber.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            binding.editTextNumber.setError("Ingrese un número válido");
            binding.editTextNumber.requestFocus();
            return;
        }

        // Validar ubicación
        if (selectedLocationId == null) {
            Toast.makeText(this, "Por favor seleccione una ubicación", Toast.LENGTH_SHORT).show();
            return;
        }

        // Generate reference code: TYPE-NUMBER-CITY (e.g., LEG-1234-OR)
        String codReferencia = type + "-" + number + "-" + city;

        String archiveId = dbHelper.registerNewArchive(
                codReferencia,
                selectedLocationId,
                currentUser.getLogin(),
                nombreCompleto);

        if (archiveId != null) {
            // Save to Firebase
            try {
                Archive archive = new Archive(
                        archiveId,
                        codReferencia,
                        selectedLocationId,
                        new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()),
                        currentUser.getLogin(),
                        nombreCompleto);

                FirebaseHelper.getInstance().saveArchive(archive)
                        .addOnFailureListener(e -> {
                            Toast.makeText(RegisterArchiveActivity.this, "Error Firebase: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        });
            } catch (Exception e) {
                e.printStackTrace();
            }

            Toast.makeText(this, "Archivo registrado exitosamente", Toast.LENGTH_SHORT).show();
            generateQrPdfAsync(codReferencia, nombreCompleto);
            resetForm();
        } else {
            Toast.makeText(this, "Error al registrar archivo", Toast.LENGTH_SHORT).show();
        }
    }

    private void generateQrPdfAsync(final String codRef, final String nombreCompleto) {
        new Thread(() -> {
            try {
                File pdfFile = generateQrPdf(codRef, nombreCompleto);
                lastGeneratedPdfUri = FileProvider.getUriForFile(this,
                        getApplicationContext().getPackageName() + ".provider",
                        pdfFile);

                runOnUiThread(() -> {
                    binding.buttonViewQrPdf.setVisibility(View.VISIBLE);
                    binding.textViewQrStatus.setVisibility(View.VISIBLE);
                    binding.textViewQrStatus.setText("QR generado: " + pdfFile.getName());
                    Toast.makeText(this, "PDF con QR generado", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Error al generar PDF: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    private File generateQrPdf(String codRef, String nombreCompleto) throws IOException, WriterException {
        // Generate QR Code
        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix bitMatrix = writer.encode(codRef, BarcodeFormat.QR_CODE, 512, 512);
        Bitmap qrBitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.RGB_565);
        for (int x = 0; x < 512; x++) {
            for (int y = 0; y < 512; y++) {
                qrBitmap.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
            }
        }

        // Create PDF
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);

        Canvas canvas = page.getCanvas();
        Paint paint = new Paint();

        // Draw title
        paint.setTextSize(24);
        paint.setColor(Color.BLACK);
        paint.setFakeBoldText(true);
        canvas.drawText("Código QR - Archivo", 50, 50, paint);

        // Draw details
        paint.setTextSize(18);
        paint.setFakeBoldText(false);
        canvas.drawText("Nombre: " + nombreCompleto, 50, 90, paint);
        canvas.drawText("Código: " + codRef, 50, 120, paint);
        // Serie removed

        // Draw QR code
        canvas.drawBitmap(qrBitmap, 50, 180, paint);

        document.finishPage(page);

        // Save PDF
        File pdfDir = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "QR_Codes");
        if (!pdfDir.exists()) {
            pdfDir.mkdirs();
        }

        File pdfFile = new File(pdfDir, "QR_" + codRef.replace("/", "_") + ".pdf");
        FileOutputStream fos = new FileOutputStream(pdfFile);
        document.writeTo(fos);
        document.close();
        fos.close();

        return pdfFile;
    }

    private void viewGeneratedPdf() {
        if (lastGeneratedPdfUri != null) {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(lastGeneratedPdfUri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Abrir PDF"));
        }
    }

    private void resetForm() {
        binding.editTextArchiveName.setText("");
        binding.autoCompleteType.setText(types[0], false);
        binding.editTextNumber.setText("");
        binding.autoCompleteCity.setText(cities[0], false);
        binding.autoCompleteLocation.setText("");
        selectedLocationId = null;
        binding.buttonViewQrPdf.setVisibility(View.GONE);
        binding.textViewQrStatus.setVisibility(View.GONE);
        lastGeneratedPdfUri = null;
    }
}
