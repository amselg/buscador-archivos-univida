package com.univida.localizador.activities;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;
import com.univida.localizador.R;
import com.univida.localizador.adapters.HistoryAdapter;
import com.univida.localizador.databinding.ActivityHistoryAuditBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.HistoryEntry;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * HistoryAuditActivity - View and filter audit history (Super user only)
 */
public class HistoryAuditActivity extends BaseActivity {
    private ActivityHistoryAuditBinding binding;
    private DatabaseHelper dbHelper;
    private HistoryAdapter adapter;

    private final SimpleDateFormat storageFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
    private final SimpleDateFormat displayFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    private String selectedStartDateTime;
    private String selectedEndDateTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHistoryAuditBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = DatabaseHelper.getInstance(this);

        setupToolbar();
        setupRecyclerView();
        setupFilterInputs();
        setupButtons();

        // Apply initial filter if provided
        String filterCode = getIntent().getStringExtra("filter_code");
        if (!TextUtils.isEmpty(filterCode)) {
            binding.editTextCodeFilter.setText(filterCode);
            toggleFiltersCard(true); // Show filters if pre-filled
            applyFilters();
        } else {
            loadHistory(null, null, null);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Force reload history when returning to this activity to ensure we have ALL
        // data
        // This will show all movements from all users (super user sees everything)
        loadHistory(null, null, null);
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupRecyclerView() {
        binding.recyclerViewHistory.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HistoryAdapter(dbHelper.getAllHistory());
        adapter.setPdfGenerateListener(this::generateArchiveHistoryPdf);
        binding.recyclerViewHistory.setAdapter(adapter);
        updateEmptyView(adapter.getItemCount() == 0);
    }

    private void setupFilterInputs() {
        binding.editTextStartDateTime.setOnClickListener(v -> showDateTimePicker(true));
        binding.editTextEndDateTime.setOnClickListener(v -> showDateTimePicker(false));
    }

    private void setupButtons() {
        binding.fabFilters.setOnClickListener(v -> toggleFiltersCard(true));
        binding.buttonCloseFilters.setOnClickListener(v -> toggleFiltersCard(false));

        binding.buttonApplyFilters.setOnClickListener(v -> {
            applyFilters();
            toggleFiltersCard(false); // Auto-hide after applying
        });

        binding.buttonClearFilters.setOnClickListener(v -> {
            binding.editTextCodeFilter.setText("");
            binding.editTextStartDateTime.setText("");
            binding.editTextEndDateTime.setText("");
            selectedStartDateTime = null;
            selectedEndDateTime = null;
            loadHistory(null, null, null);
        });

        binding.buttonScanQR.setOnClickListener(v -> startScanning());
    }

    private void startScanning() {
        GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build();

        GmsBarcodeScanner scanner = GmsBarcodeScanning.getClient(this, options);

        scanner.startScan()
                .addOnSuccessListener(barcode -> {
                    String rawValue = barcode.getRawValue();
                    if (rawValue != null) {
                        binding.editTextCodeFilter.setText(rawValue);
                        applyFilters();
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

    private void toggleFiltersCard(boolean show) {
        if (show) {
            if (binding.cardFilters.getVisibility() != android.view.View.VISIBLE) {
                binding.cardFilters.setVisibility(android.view.View.VISIBLE);
                android.view.animation.Animation animation = android.view.animation.AnimationUtils.loadAnimation(this,
                        com.univida.localizador.R.anim.fade_in_slide);
                binding.cardFilters.startAnimation(animation);
                binding.fabFilters.hide();
            }
        } else {
            if (binding.cardFilters.getVisibility() == android.view.View.VISIBLE) {
                binding.cardFilters.setVisibility(android.view.View.GONE);
                binding.fabFilters.show();
            }
        }
    }

    private void showDateTimePicker(boolean isStart) {
        final Calendar calendar = Calendar.getInstance();

        DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

            TimePickerDialog timePickerDialog = new TimePickerDialog(this, (timeView, hourOfDay, minute) -> {
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                calendar.set(Calendar.MINUTE, minute);
                calendar.set(Calendar.SECOND, 0);

                String storageValue = storageFormat.format(calendar.getTime());
                String displayValue = displayFormat.format(calendar.getTime());

                if (isStart) {
                    selectedStartDateTime = storageValue;
                    binding.editTextStartDateTime.setText(displayValue);
                } else {
                    selectedEndDateTime = storageValue;
                    binding.editTextEndDateTime.setText(displayValue);
                }
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true);

            timePickerDialog.show();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));

        datePickerDialog.show();
    }

    private void applyFilters() {
        String codeFilter = binding.editTextCodeFilter.getText() != null
                ? binding.editTextCodeFilter.getText().toString().trim()
                : null;

        String start = selectedStartDateTime;
        String end = selectedEndDateTime;

        if (!TextUtils.isEmpty(start) && !TextUtils.isEmpty(end)) {
            try {
                if (storageFormat.parse(start).after(storageFormat.parse(end))) {
                    Toast.makeText(this, getString(R.string.mensaje_rango_invalido), Toast.LENGTH_SHORT).show();
                    return;
                }
            } catch (ParseException e) {
                // Ignore parse error and continue
            }
        }

        if (TextUtils.isEmpty(codeFilter)) {
            codeFilter = null;
        }

        loadHistory(codeFilter, start, end);
        Toast.makeText(this, getString(R.string.mensaje_filtro_actualizado), Toast.LENGTH_SHORT).show();
    }

    private void loadHistory(String codeFilter, String startDateTime, String endDateTime) {
        List<HistoryEntry> historyEntries = dbHelper.getHistoryWithFilters(codeFilter, startDateTime, endDateTime);

        // Debug log to see how many entries we're loading
        android.util.Log.d("HistoryAudit", "Loading history: " + historyEntries.size() + " entries found");
        for (HistoryEntry entry : historyEntries) {
            android.util.Log.d("HistoryAudit",
                    "Entry: " + entry.getCodArchivo() + " by " + entry.getUsuario() + " - " + entry.getTipoEvento());
        }

        adapter.updateData(historyEntries);
        updateEmptyView(historyEntries.isEmpty());
    }

    private void updateEmptyView(boolean isEmpty) {
        binding.textViewEmpty.setVisibility(isEmpty ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    private void generateArchiveHistoryPdf(String archiveCode) {
        List<HistoryEntry> archiveHistory = dbHelper.getHistoryByArchiveCode(archiveCode);

        if (archiveHistory.isEmpty()) {
            Toast.makeText(this, "No hay historial para este archivo", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                android.graphics.pdf.PdfDocument document = new android.graphics.pdf.PdfDocument();
                android.graphics.pdf.PdfDocument.PageInfo pageInfo = new android.graphics.pdf.PdfDocument.PageInfo.Builder(
                        595, 842, 1).create();
                android.graphics.pdf.PdfDocument.Page page = document.startPage(pageInfo);
                android.graphics.Canvas canvas = page.getCanvas();
                android.graphics.Paint paint = new android.graphics.Paint();
                android.graphics.Paint titlePaint = new android.graphics.Paint();

                // Header
                titlePaint.setColor(android.graphics.Color.rgb(30, 136, 229));
                canvas.drawRect(0, 0, 595, 80, titlePaint);

                titlePaint.setColor(android.graphics.Color.WHITE);
                titlePaint.setTextSize(22);
                titlePaint.setTextAlign(android.graphics.Paint.Align.CENTER);
                titlePaint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT,
                        android.graphics.Typeface.BOLD));
                canvas.drawText("HISTORIAL DE MOVIMIENTOS", 297, 50, titlePaint);

                // Metadata
                paint.setColor(android.graphics.Color.BLACK);
                paint.setTextSize(12);
                int y = 110;

                canvas.drawText("Archivo: " + archiveCode, 40, y, paint);
                y += 20;
                canvas.drawText(
                        "Fecha: " + new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault())
                                .format(new java.util.Date()),
                        40, y, paint);
                y += 20;
                canvas.drawText("Total de movimientos: " + archiveHistory.size(), 40, y, paint);
                y += 30;

                // Table Header
                paint.setColor(android.graphics.Color.DKGRAY);
                paint.setStyle(android.graphics.Paint.Style.FILL);
                canvas.drawRect(40, y, 555, y + 25, paint);

                paint.setColor(android.graphics.Color.WHITE);
                paint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT,
                        android.graphics.Typeface.BOLD));
                paint.setTextSize(10);
                canvas.drawText("FECHA", 45, y + 16, paint);
                canvas.drawText("EVENTO", 130, y + 16, paint);
                canvas.drawText("USUARIO", 220, y + 16, paint);
                canvas.drawText("UBICACIÓN", 350, y + 16, paint);

                y += 25;
                paint.setColor(android.graphics.Color.BLACK);
                paint.setTypeface(android.graphics.Typeface.DEFAULT);
                paint.setTextSize(9);

                // Rows
                int pageNumber = 1;
                for (HistoryEntry entry : archiveHistory) {
                    if (y > 800) {
                        document.finishPage(page);
                        pageNumber++;
                        pageInfo = new android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, pageNumber).create();
                        page = document.startPage(pageInfo);
                        canvas = page.getCanvas();
                        y = 50;
                    }

                    // Format date
                    String fecha = entry.getFechaEvento();
                    try {
                        java.text.SimpleDateFormat dbFormat = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                                java.util.Locale.getDefault());
                        java.text.SimpleDateFormat displayFormat = new java.text.SimpleDateFormat("dd/MM/yy HH:mm",
                                java.util.Locale.getDefault());
                        java.util.Date date = dbFormat.parse(fecha);
                        if (date != null) {
                            fecha = displayFormat.format(date);
                        }
                    } catch (Exception e) {
                        // Use as is
                    }

                    canvas.drawText(fecha != null ? fecha : "", 45, y + 14, paint);
                    canvas.drawText(entry.getTipoEvento() != null ? entry.getTipoEvento() : "", 130, y + 14, paint);

                    String user = entry.getNombreUsuario() != null ? entry.getNombreUsuario() : entry.getUsuario();
                    if (user != null && user.length() > 20)
                        user = user.substring(0, 17) + "...";
                    canvas.drawText(user != null ? user : "", 220, y + 14, paint);

                    String location = "";
                    if (entry.getNombreUbicacionAnterior() != null && entry.getNombreUbicacionNueva() != null) {
                        location = entry.getNombreUbicacionAnterior().substring(0,
                                Math.min(10, entry.getNombreUbicacionAnterior().length())) +
                                " → " + entry.getNombreUbicacionNueva().substring(0,
                                        Math.min(10, entry.getNombreUbicacionNueva().length()));
                    } else if (entry.getNombreUbicacionNueva() != null) {
                        location = entry.getNombreUbicacionNueva().substring(0,
                                Math.min(25, entry.getNombreUbicacionNueva().length()));
                    }
                    canvas.drawText(location, 350, y + 14, paint);

                    android.graphics.Paint linePaint = new android.graphics.Paint();
                    linePaint.setColor(android.graphics.Color.LTGRAY);
                    canvas.drawLine(40, y + 20, 555, y + 20, linePaint);

                    y += 25;
                }
                document.finishPage(page);

                // Save PDF
                java.io.File pdfDir = new java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS),
                        "Historial");
                if (!pdfDir.exists()) {
                    pdfDir.mkdirs();
                }

                java.io.File pdfFile = new java.io.File(pdfDir, "Historial_" + archiveCode.replace("/", "_") + ".pdf");
                java.io.FileOutputStream fos = new java.io.FileOutputStream(pdfFile);
                document.writeTo(fos);
                document.close();
                fos.close();

                // Open PDF
                runOnUiThread(() -> {
                    Toast.makeText(this, "PDF generado exitosamente", Toast.LENGTH_SHORT).show();
                    android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(this,
                            getApplicationContext().getPackageName() + ".provider",
                            pdfFile);
                    android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
                    intent.setDataAndType(uri, "application/pdf");
                    intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(android.content.Intent.createChooser(intent, "Abrir PDF"));
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Error al generar PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }
}
