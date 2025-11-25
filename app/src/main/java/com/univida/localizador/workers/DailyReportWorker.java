package com.univida.localizador.workers;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.HistoryEntry;
import com.univida.localizador.services.EmailService;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Worker que genera y envía el reporte diario de movimientos
 * Se ejecuta automáticamente a las 21:30 hrs todos los días
 */
public class DailyReportWorker extends Worker {

    private static final String PREFS_NAME = "EmailSettings";
    private static final String KEY_REPORT_EMAIL = "report_email";

    public DailyReportWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            // Obtener email destinatario de SharedPreferences
            SharedPreferences prefs = getApplicationContext()
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String reportEmail = prefs.getString(KEY_REPORT_EMAIL, null);

            if (TextUtils.isEmpty(reportEmail)) {
                // No hay email configurado, no enviar reporte
                return Result.success();
            }

            // Generar reporte del día actual
            String report = generateDailyReport();

            if (report == null || report.isEmpty()) {
                // No hay movimientos hoy, no enviar reporte
                return Result.success();
            }

            // Enviar reporte por email
            String subject = "Reporte Diario de Movimientos - " + getCurrentDate();
            EmailService.sendEmail(getApplicationContext(), reportEmail, subject, report);

            return Result.success();

        } catch (Exception e) {
            e.printStackTrace();
            // Reintentar en caso de error
            return Result.retry();
        }
    }

    private String generateDailyReport() {
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(getApplicationContext());

        // Obtener fecha de inicio y fin del día actual
        Calendar startOfDay = Calendar.getInstance();
        startOfDay.set(Calendar.HOUR_OF_DAY, 0);
        startOfDay.set(Calendar.MINUTE, 0);
        startOfDay.set(Calendar.SECOND, 0);

        Calendar endOfDay = Calendar.getInstance();
        endOfDay.set(Calendar.HOUR_OF_DAY, 23);
        endOfDay.set(Calendar.MINUTE, 59);
        endOfDay.set(Calendar.SECOND, 59);

        SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        String startDateTime = dbFormat.format(startOfDay.getTime());
        String endDateTime = dbFormat.format(endOfDay.getTime());

        // Obtener movimientos del día
        List<HistoryEntry> movements = dbHelper.getHistoryWithFilters(null, startDateTime, endDateTime);

        if (movements == null || movements.isEmpty()) {
            return null; // No hay movimientos
        }

        // Generar reporte en formato texto
        StringBuilder report = new StringBuilder();
        report.append("═══════════════════════════════════════════════════\n");
        report.append("       REPORTE DIARIO DE MOVIMIENTOS DE ARCHIVOS\n");
        report.append("═══════════════════════════════════════════════════\n\n");
        report.append("Fecha: ").append(getCurrentDate()).append("\n");
        report.append("Total de movimientos: ").append(movements.size()).append("\n\n");
        report.append("───────────────────────────────────────────────────\n");
        report.append("DETALLE DE MOVIMIENTOS\n");
        report.append("───────────────────────────────────────────────────\n\n");

        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

        for (HistoryEntry entry : movements) {
            try {
                // Parsear fecha para obtener solo la hora
                SimpleDateFormat parseFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                String time = timeFormat.format(parseFormat.parse(entry.getFechaEvento()));

                report.append("• ").append(time).append(" hrs\n");
                report.append("  Archivo: ").append(entry.getCodArchivo()).append("\n");
                report.append("  Tipo: ").append(entry.getTipoEvento()).append("\n");

                if (entry.getIdUbicacionAnterior() != null) {
                    report.append("  De: ").append(entry.getIdUbicacionAnterior()).append("\n");
                }

                if (entry.getIdUbicacionNueva() != null) {
                    report.append("  A: ").append(entry.getIdUbicacionNueva()).append("\n");
                }

                report.append("  Usuario: ").append(entry.getUsuario()).append("\n");

                if (!TextUtils.isEmpty(entry.getDescripcion())) {
                    report.append("  Nota: ").append(entry.getDescripcion()).append("\n");
                }

                report.append("\n");

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        report.append("───────────────────────────────────────────────────\n");
        report.append("Fin del reporte\n");
        report.append("═══════════════════════════════════════════════════\n\n");
        report.append("Este es un reporte automático generado por el sistema.\n");
        report.append("Buscador de Archivos Univida\n");

        return report.toString();
    }

    private String getCurrentDate() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        return dateFormat.format(Calendar.getInstance().getTime());
    }
}
