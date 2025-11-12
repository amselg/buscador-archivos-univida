package com.univida.localizador.activities;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.univida.localizador.R;
import com.univida.localizador.databinding.ActivityRegisterArchiveBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.ArchiveMaster;
import com.univida.localizador.models.Location;
import com.univida.localizador.models.User;
import com.univida.localizador.models.UserManager;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * RegisterArchiveActivity - Register new archives by scanning QR code
 */
public class RegisterArchiveActivity extends AppCompatActivity {
    private ActivityRegisterArchiveBinding binding;
    private DatabaseHelper dbHelper;
    private User currentUser;
    private List<Location> locations;
    private Location selectedLocation;
    private File generatedPdfFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterArchiveBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = DatabaseHelper.getInstance(this);
        currentUser = UserManager.getInstance().getCurrentUser();

        setupToolbar();
        loadLocations();
        setupListeners();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbarRegister);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        binding.toolbarRegister.setNavigationOnClickListener(v -> finish());
    }

    private void setupListeners() {
        binding.buttonScanQR.setOnClickListener(v -> {
            IntentIntegrator integrator = new IntentIntegrator(RegisterArchiveActivity.this);
            integrator.setPrompt("Escanee el código QR del archivo");
            integrator.setOrientationLocked(false);
            integrator.initiateScan();
        });

        binding.buttonSave.setOnClickListener(v -> saveArchive());

        binding.buttonViewQrPdf.setOnClickListener(v -> openGeneratedPdf());

        binding.autoCompleteLocation.setOnClickListener(v -> binding.autoCompleteLocation.showDropDown());
    }

    private void loadLocations() {
        locations = dbHelper.getAllLocations();
        List<String> locationNames = new ArrayList<>();
        for (Location location : locations) {
            locationNames.add(location.toString());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, locationNames);
        binding.autoCompleteLocation.setAdapter(adapter);
        binding.autoCompleteLocation.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < locations.size()) {
                selectedLocation = locations.get(position);
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null && result.getContents() != null) {
            String qrData = result.getContents();
            processQRCode(qrData);
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void processQRCode(String qrData) {
        ArchiveMaster archiveMaster = dbHelper.getArchiveMasterByQr(qrData);
        if (archiveMaster == null) {
            Toast.makeText(this, "Código QR no encontrado en la base de datos maestra",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        binding.editTextCodeReference.setText(archiveMaster.getCodReferencia());
        binding.editTextSerie.setText(archiveMaster.getSerie());
        binding.editTextCodeReference.setEnabled(false);
        binding.editTextSerie.setEnabled(false);
    }

    private void saveArchive() {
        String codReferencia = binding.editTextCodeReference.getText() != null
                ? binding.editTextCodeReference.getText().toString().trim() : "";
        String serie = binding.editTextSerie.getText() != null
                ? binding.editTextSerie.getText().toString().trim() : "";

        if (TextUtils.isEmpty(codReferencia) || TextUtils.isEmpty(serie) || selectedLocation == null) {
            Toast.makeText(this, getString(R.string.error_campo_vacio), Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentUser == null) {
            Toast.makeText(this, "Error: Usuario no identificado", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean success = dbHelper.registerNewArchive(
                codReferencia,
                serie,
                selectedLocation.getId(),
                currentUser.getNombre()
        );

        if (success) {
            Toast.makeText(this, getString(R.string.archivo_registrado_exito), Toast.LENGTH_SHORT).show();
            generateQrPdfAsync(codReferencia, serie, currentUser.getNombre(), selectedLocation);
            resetForm();
        } else {
            Toast.makeText(this, "Error al registrar el archivo", Toast.LENGTH_SHORT).show();
        }
    }

    private void resetForm() {
        binding.editTextCodeReference.setText("");
        binding.editTextSerie.setText("");
        binding.editTextCodeReference.setEnabled(true);
        binding.editTextSerie.setEnabled(true);
        binding.autoCompleteLocation.setText("", false);
        selectedLocation = null;
        binding.buttonViewQrPdf.setVisibility(android.view.View.GONE);
        binding.textViewQrStatus.setVisibility(android.view.View.GONE);
        generatedPdfFile = null;
    }

    private void generateQrPdfAsync(String codReferencia, String serie, String usuario, Location location) {
        binding.textViewQrStatus.setVisibility(android.view.View.VISIBLE);
        binding.textViewQrStatus.setText(getString(R.string.qr_pdf_generando));

        new Thread(() -> {
            try {
                BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
                String qrContent = "Archivo:" + codReferencia + "\n" +
                        "Serie:" + serie + "\n" +
                        "Ubicación:" + location.toString() + "\n" +
                        "Registrado por:" + usuario;

                Bitmap qrBitmap = barcodeEncoder.encodeBitmap(qrContent, BarcodeFormat.QR_CODE, 600, 600);

                PdfDocument document = new PdfDocument();
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
                PdfDocument.Page page = document.startPage(pageInfo);

                Canvas canvas = page.getCanvas();
                Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                titlePaint.setTextSize(24f);
                titlePaint.setFakeBoldText(true);

                Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                textPaint.setTextSize(16f);

                canvas.drawText("Ficha del Archivo", 40, 60, titlePaint);
                canvas.drawText("Código: " + codReferencia, 40, 120, textPaint);
                canvas.drawText("Serie: " + serie, 40, 160, textPaint);
                canvas.drawText("Ubicación actual: " + location.toString(), 40, 200, textPaint);
                canvas.drawText("Responsable: " + usuario, 40, 240, textPaint);

                Rect qrRect = new Rect(180, 280, 415, 515);
                canvas.drawBitmap(qrBitmap, null, qrRect, null);

                document.finishPage(page);

                File directory = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "qr_archivos");
                if (!directory.exists()) {
                    directory.mkdirs();
                }

                File pdfFile = new File(directory, codReferencia + "_" + System.currentTimeMillis() + ".pdf");
                try (FileOutputStream outputStream = new FileOutputStream(pdfFile)) {
                    document.writeTo(outputStream);
                }
                document.close();

                generatedPdfFile = pdfFile;

                runOnUiThread(() -> {
                    binding.buttonViewQrPdf.setVisibility(android.view.View.VISIBLE);
                    binding.textViewQrStatus.setVisibility(android.view.View.VISIBLE);
                    binding.textViewQrStatus.setText(getString(R.string.qr_pdf_generado) + ": " + pdfFile.getName());
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    binding.buttonViewQrPdf.setVisibility(android.view.View.GONE);
                    binding.textViewQrStatus.setVisibility(android.view.View.VISIBLE);
                    binding.textViewQrStatus.setText(R.string.qr_pdf_error);
                });
            }
        }).start();
    }

    private void openGeneratedPdf() {
        if (generatedPdfFile == null || !generatedPdfFile.exists()) {
            Toast.makeText(this, getString(R.string.qr_pdf_no_disponible), Toast.LENGTH_SHORT).show();
            return;
        }

        Uri pdfUri = FileProvider.getUriForFile(this,
                getPackageName() + ".provider",
                generatedPdfFile);



        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(pdfUri, "application/pdf");
        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NO_HISTORY);

        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No se encontró una aplicación para abrir PDFs", Toast.LENGTH_SHORT).show();
        }
    }
}

