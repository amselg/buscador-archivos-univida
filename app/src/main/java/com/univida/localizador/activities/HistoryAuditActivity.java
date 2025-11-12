package com.univida.localizador.activities;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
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
public class HistoryAuditActivity extends AppCompatActivity {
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
            applyFilters();
        } else {
            loadHistory(null, null, null);
        }
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        binding.recyclerViewHistory.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HistoryAdapter(dbHelper.getAllHistory());
        binding.recyclerViewHistory.setAdapter(adapter);
        updateEmptyView(adapter.getItemCount() == 0);
    }

    private void setupFilterInputs() {
        binding.editTextStartDateTime.setOnClickListener(v -> showDateTimePicker(true));
        binding.editTextEndDateTime.setOnClickListener(v -> showDateTimePicker(false));
    }

    private void setupButtons() {
        binding.buttonApplyFilters.setOnClickListener(v -> applyFilters());

        binding.buttonClearFilters.setOnClickListener(v -> {
            binding.editTextCodeFilter.setText("");
            binding.editTextStartDateTime.setText("");
            binding.editTextEndDateTime.setText("");
            selectedStartDateTime = null;
            selectedEndDateTime = null;
            loadHistory(null, null, null);
        });

        binding.buttonScanQR.setOnClickListener(v -> {
            IntentIntegrator integrator = new IntentIntegrator(this);
            integrator.setPrompt("Escanee el código QR para filtrar");
            integrator.setOrientationLocked(false);
            integrator.initiateScan();
        });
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

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null && result.getContents() != null) {
            String qrData = result.getContents();
            binding.editTextCodeFilter.setText(qrData);
            applyFilters();
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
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
        adapter.updateData(historyEntries);
        updateEmptyView(historyEntries.isEmpty());
    }

    private void updateEmptyView(boolean isEmpty) {
        binding.textViewEmpty.setVisibility(isEmpty ? android.view.View.VISIBLE : android.view.View.GONE);
    }
}

