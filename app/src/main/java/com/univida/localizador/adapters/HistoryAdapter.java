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

    public HistoryAdapter(List<HistoryEntry> historyEntries) {
        this.historyEntries = historyEntries;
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
            
            // Format and set date (show only date and time, not seconds)
            String fechaEvento = entry.getFechaEvento();
            if (fechaEvento != null && fechaEvento.length() > 16) {
                fechaEvento = fechaEvento.substring(0, 16); // Remove seconds
            }
            binding.textViewDate.setText(fechaEvento != null ? fechaEvento : "");
            
            // Set user
            binding.textViewUser.setText(entry.getUsuario());
            
            // Set description
            if (entry.getDescripcion() != null && !entry.getDescripcion().isEmpty()) {
                binding.textViewDescription.setText(entry.getDescripcion());
                binding.textViewDescription.setVisibility(View.VISIBLE);
            } else {
                binding.textViewDescription.setVisibility(View.GONE);
            }

            // Set location change
            if (entry.getIdUbicacionAnterior() != null && entry.getIdUbicacionNueva() != null) {
                binding.textViewLocationChange.setText(
                        entry.getIdUbicacionAnterior() + 
                        " → " + entry.getIdUbicacionNueva());
                binding.textViewLocationChange.setVisibility(View.VISIBLE);
            } else if (entry.getIdUbicacionNueva() != null) {
                binding.textViewLocationChange.setText(entry.getIdUbicacionNueva());
                binding.textViewLocationChange.setVisibility(View.VISIBLE);
            } else {
                binding.textViewLocationChange.setVisibility(View.GONE);
            }
        }
    }
}

