package com.univida.localizador.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.univida.localizador.R;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.Archive;
import com.univida.localizador.models.Location;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ArchiveAdapter extends RecyclerView.Adapter<ArchiveAdapter.ArchiveViewHolder> {

    private List<Archive> archives;
    private OnArchiveClickListener listener;
    private DatabaseHelper dbHelper;

    public interface OnArchiveClickListener {
        void onArchiveClick(Archive archive);
    }

    public ArchiveAdapter(List<Archive> archives, OnArchiveClickListener listener) {
        this.archives = archives;
        this.listener = listener;
    }

    public void setDatabaseHelper(DatabaseHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public void updateData(List<Archive> newArchives) {
        this.archives = newArchives;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ArchiveViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_archive_card, parent, false);
        return new ArchiveViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ArchiveViewHolder holder, int position) {
        Archive archive = archives.get(position);
        holder.bind(archive, listener, dbHelper);
    }

    @Override
    public int getItemCount() {
        return archives.size();
    }

    static class ArchiveViewHolder extends RecyclerView.ViewHolder {
        TextView textCode, textName, textLocation, textRegistrationDate, textRegisteredBy;

        public ArchiveViewHolder(@NonNull View itemView) {
            super(itemView);
            textCode = itemView.findViewById(R.id.textCode);
            textName = itemView.findViewById(R.id.textName);
            textLocation = itemView.findViewById(R.id.textLocation);
            textRegistrationDate = itemView.findViewById(R.id.textRegistrationDate);
            textRegisteredBy = itemView.findViewById(R.id.textRegisteredBy);
        }

        public void bind(final Archive archive, final OnArchiveClickListener listener, DatabaseHelper dbHelper) {
            textCode.setText(archive.getCodReferencia());
            textName.setText(archive.getNombreCompleto() != null ? archive.getNombreCompleto() : "Sin nombre");

            // Get and display location details
            if (dbHelper != null && archive.getIdUbicacionFk() != null) {
                Location location = dbHelper.getLocationById(archive.getIdUbicacionFk());
                if (location != null) {
                    String locationStr = location.getDeposito() + " - " + location.getEstante() + " - "
                            + location.getSeccion();
                    textLocation.setText(locationStr);
                } else {
                    textLocation.setText(archive.getIdUbicacionFk());
                }
            } else {
                textLocation.setText(archive.getIdUbicacionFk() != null ? archive.getIdUbicacionFk() : "Sin ubicación");
            }

            // Format and display registration date
            if (archive.getFechaRegistro() != null) {
                try {
                    SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                    SimpleDateFormat displayFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                    java.util.Date date = dbFormat.parse(archive.getFechaRegistro());
                    if (date != null) {
                        textRegistrationDate.setText(displayFormat.format(date));
                    } else {
                        textRegistrationDate.setText(archive.getFechaRegistro());
                    }
                } catch (Exception e) {
                    textRegistrationDate.setText(archive.getFechaRegistro());
                }
            } else {
                textRegistrationDate.setText("Sin fecha");
            }

            // Display registered by user
            textRegisteredBy
                    .setText(archive.getUsuarioRegistro() != null ? archive.getUsuarioRegistro() : "Desconocido");

            itemView.setOnClickListener(v -> listener.onArchiveClick(archive));
        }
    }
}
