package com.univida.localizador.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.univida.localizador.databinding.ActivitySearchBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.Archive;
import com.univida.localizador.models.Location;
import com.univida.localizador.models.User;
import com.univida.localizador.models.UserManager;

/**
 * SearchActivity - Search for archives by code reference
 */
public class SearchActivity extends BaseActivity {
    private ActivitySearchBinding binding;
    private DatabaseHelper dbHelper;
    private User currentUser;
    private com.univida.localizador.adapters.ArchiveAdapter adapter;
    private java.util.List<Archive> currentResults;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySearchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Setup Toolbar
        setSupportActionBar(binding.getRoot().findViewById(com.univida.localizador.R.id.action_bar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);
        currentUser = UserManager.getInstance().getCurrentUser();

        // Setup RecyclerView
        binding.recyclerViewResults.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
        adapter = new com.univida.localizador.adapters.ArchiveAdapter(new java.util.ArrayList<>(), archive -> {
            // Optional: Handle click on item if needed, e.g. show details dialog
            Toast.makeText(this, "Seleccionado: " + archive.getCodReferencia(), Toast.LENGTH_SHORT).show();
        });
        adapter.setDatabaseHelper(dbHelper);
        binding.recyclerViewResults.setAdapter(adapter);

        binding.buttonSearch.setOnClickListener(v -> performSearch());

        binding.buttonGeneratePdf.setOnClickListener(v -> {
            if (currentResults != null && !currentResults.isEmpty()) {
                createPdfFile();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    private void performSearch() {
        String query = binding.editTextSearchCode.getText().toString().trim();

        if (TextUtils.isEmpty(query)) {
            Toast.makeText(this, "Ingrese un código de archivo para buscar", Toast.LENGTH_SHORT).show();
            return;
        }

        currentResults = dbHelper.searchArchives(query);

        if (currentResults.isEmpty()) {
            binding.recyclerViewResults.setVisibility(View.GONE);
            binding.buttonGeneratePdf.setVisibility(View.GONE);
            Toast.makeText(this, "No se encontraron archivos con ese código", Toast.LENGTH_SHORT).show();
        } else {
            binding.recyclerViewResults.setVisibility(View.VISIBLE);
            binding.buttonGeneratePdf.setVisibility(View.VISIBLE);
            adapter.updateData(currentResults);

            // Hide keyboard
            android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(
                    android.content.Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(binding.editTextSearchCode.getWindowToken(), 0);
        }
    }

    // 1. Start SAF Intent to create file
    private void createPdfFile() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/pdf");
        String fileName = "Reporte_Busqueda_" + System.currentTimeMillis() + ".pdf";
        intent.putExtra(Intent.EXTRA_TITLE, fileName);
        startActivityForResult(intent, 1002);
    }

    // 2. Handle result and write to URI
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @androidx.annotation.Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1002 && resultCode == RESULT_OK) {
            if (data != null && data.getData() != null) {
                // Ensure we have data to write
                if (currentResults == null || currentResults.isEmpty()) {
                    String query = binding.editTextSearchCode.getText().toString().trim();
                    if (!TextUtils.isEmpty(query)) {
                        currentResults = dbHelper.searchArchives(query);
                    }
                }

                if (currentResults != null && !currentResults.isEmpty()) {
                    writePdfToUri(data.getData());
                } else {
                    Toast.makeText(this, "Error: No hay datos para generar el reporte. Intente buscar nuevamente.",
                            Toast.LENGTH_LONG).show();
                }
            }
        }
    }

    private void writePdfToUri(android.net.Uri uri) {
        android.graphics.pdf.PdfDocument document = new android.graphics.pdf.PdfDocument();
        android.graphics.pdf.PdfDocument.PageInfo pageInfo = new android.graphics.pdf.PdfDocument.PageInfo.Builder(595,
                842, 1).create();

        android.graphics.pdf.PdfDocument.Page page = document.startPage(pageInfo);
        android.graphics.Canvas canvas = page.getCanvas();
        android.graphics.Paint paint = new android.graphics.Paint();
        android.graphics.Paint titlePaint = new android.graphics.Paint();

        try {
            // Header
            titlePaint.setColor(android.graphics.Color.rgb(30, 136, 229));
            canvas.drawRect(0, 0, 595, 80, titlePaint);

            titlePaint.setColor(android.graphics.Color.WHITE);
            titlePaint.setTextSize(24);
            titlePaint.setTextAlign(android.graphics.Paint.Align.CENTER);
            titlePaint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT,
                    android.graphics.Typeface.BOLD));
            canvas.drawText("REPORTE DE BÚSQUEDA DE ARCHIVOS", 297, 50, titlePaint);

            // Metadata
            paint.setColor(android.graphics.Color.BLACK);
            paint.setTextSize(12);
            int y = 110;

            String query = binding.editTextSearchCode.getText().toString().trim();
            canvas.drawText("Criterio de Búsqueda: " + query, 40, y, paint);
            y += 20;
            canvas.drawText(
                    "Fecha: " + new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new java.util.Date()), 40,
                    y, paint);
            y += 20;
            if (currentUser != null) {
                canvas.drawText("Generado por: " + currentUser.getNombre(), 40, y, paint);
            }
            y += 20;
            canvas.drawText("Total encontrados: " + currentResults.size(), 40, y, paint);
            y += 30;

            // Table Header
            paint.setColor(android.graphics.Color.DKGRAY);
            paint.setStyle(android.graphics.Paint.Style.FILL);
            canvas.drawRect(40, y, 555, y + 25, paint);

            paint.setColor(android.graphics.Color.WHITE);
            paint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT,
                    android.graphics.Typeface.BOLD));
            canvas.drawText("CÓDIGO", 50, y + 18, paint);
            canvas.drawText("NOMBRE", 200, y + 18, paint);
            canvas.drawText("UBICACIÓN", 450, y + 18, paint);

            y += 25;
            paint.setColor(android.graphics.Color.BLACK);
            paint.setTypeface(android.graphics.Typeface.DEFAULT);

            // Rows
            int pageNumber = 1;
            for (Archive archive : currentResults) {
                if (y > 800) {
                    document.finishPage(page);
                    pageNumber++;
                    pageInfo = new android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, pageNumber).create();
                    page = document.startPage(pageInfo);
                    canvas = page.getCanvas();
                    y = 50;
                }

                String cod = archive.getCodReferencia() != null ? archive.getCodReferencia() : "";
                canvas.drawText(cod, 50, y + 18, paint);

                String name = archive.getNombreCompleto() != null ? archive.getNombreCompleto() : "";
                if (name.length() > 40)
                    name = name.substring(0, 37) + "...";
                canvas.drawText(name, 200, y + 18, paint);

                String ubicacion = archive.getIdUbicacionFk() != null ? archive.getIdUbicacionFk() : "";
                canvas.drawText(ubicacion, 450, y + 18, paint);

                android.graphics.Paint linePaint = new android.graphics.Paint();
                linePaint.setColor(android.graphics.Color.LTGRAY);
                canvas.drawLine(40, y + 25, 555, y + 25, linePaint);

                y += 30;
            }
            document.finishPage(page);

            // Write to URI using ParcelFileDescriptor
            android.os.ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(uri, "w");
            if (pfd != null) {
                java.io.FileOutputStream fileOutputStream = new java.io.FileOutputStream(pfd.getFileDescriptor());
                document.writeTo(fileOutputStream);
                fileOutputStream.close();
                pfd.close();
                Toast.makeText(this, "Reporte guardado exitosamente", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Error: No se pudo abrir el archivo para escritura", Toast.LENGTH_LONG).show();
            }

        } catch (java.io.IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Error IO: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            e.printStackTrace();
            // Show class name of exception to debug NPE vs others
            Toast.makeText(this, "Error (" + e.getClass().getSimpleName() + "): " + e.getMessage(), Toast.LENGTH_LONG)
                    .show();
        } finally {
            try {
                document.close();
            } catch (Exception ex) {
                // Ignore close errors
            }
        }
    }
}
