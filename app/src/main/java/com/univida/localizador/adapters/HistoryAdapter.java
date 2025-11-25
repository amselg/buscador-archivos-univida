package com.univida.localizador.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.univida.localizador.databinding.ItemHistoryBinding;
import com.univida.localizador.models.HistoryEntry;

import java.util.List;

/**
 * HistoryAdapter for RecyclerView in HistoryAuditActivity
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {
    private List<HistoryEntry> historyEntries;
    private OnPdfGenerateListener pdfListener;

    public interface OnPdfGenerateListener {
        void onGeneratePdf(String archiveCode);
    }

    public HistoryAdapter(List<HistoryEntry> historyEntries) {
        this.historyEntries = historyEntries;
    }

    public void setPdfGenerateListener(OnPdfGenerateListener listener) {
        this.pdfListener = listener;
    }

    public void updateData(List<HistoryEntry> newEntries) {
        this.historyEntries = newEntries;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHistoryBinding binding = ItemHistoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new HistoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        HistoryEntry entry = historyEntries.get(position);
        holder.bind(entry);
    }

    @Override
    public int getItemCount() {
        return historyEntries != null ? historyEntries.size() : 0;
    }

    class HistoryViewHolder extends RecyclerView.ViewHolder {
        private ItemHistoryBinding binding;

        HistoryViewHolder(ItemHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(HistoryEntry entry) {
            // Set event type
            binding.textViewEventType.setText(entry.getTipoEvento());

            // Set archive code
            binding.textViewArchiveCode.setText("Código: " + entry.getCodArchivo());

            // Format and set date
            String fechaEvento = entry.getFechaEvento();
            try {
                java.text.SimpleDateFormat dbFormat = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                        java.util.Locale.getDefault());
                java.text.SimpleDateFormat displayFormat = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm",
                        java.util.Locale.getDefault());
                java.util.Date date = dbFormat.parse(fechaEvento);
                if (date != null) {
                    fechaEvento = displayFormat.format(date);
                }
            } catch (Exception e) {
                // Fallback to substring if parsing fails
                if (fechaEvento != null && fechaEvento.length() > 16) {
                    fechaEvento = fechaEvento.substring(0, 16);
                }
            }
            binding.textViewDate.setText(fechaEvento != null ? fechaEvento : "");

            // Set user (prefer name over login)
            String userDisplay = entry.getNombreUsuario() != null ? entry.getNombreUsuario() : entry.getUsuario();
            binding.textViewUser.setText(userDisplay);

            // Set description
            if (entry.getDescripcion() != null && !entry.getDescripcion().isEmpty()) {
                binding.textViewDescription.setText(entry.getDescripcion());
                binding.textViewDescription.setVisibility(View.VISIBLE);
            } else {
                binding.textViewDescription.setVisibility(View.GONE);
            }

            // Set location change
            String oldLoc = entry.getNombreUbicacionAnterior() != null ? entry.getNombreUbicacionAnterior()
                    : entry.getIdUbicacionAnterior();
            String newLoc = entry.getNombreUbicacionNueva() != null ? entry.getNombreUbicacionNueva()
                    : entry.getIdUbicacionNueva();

            if (oldLoc != null && newLoc != null) {
                binding.textViewLocationChange.setText(oldLoc + " → " + newLoc);
                binding.textViewLocationChange.setVisibility(View.VISIBLE);
            } else if (newLoc != null) {
                binding.textViewLocationChange.setText(newLoc);
                binding.textViewLocationChange.setVisibility(View.VISIBLE);
            } else {
                binding.textViewLocationChange.setVisibility(View.GONE);
            }

            // PDF button click listener
            binding.buttonGeneratePdf.setOnClickListener(v -> {
                if (pdfListener != null) {
                    pdfListener.onGeneratePdf(entry.getCodArchivo());
                }
            });
        }
    }
}
