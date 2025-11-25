package com.univida.localizador;

import android.app.Application;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.univida.localizador.workers.DailyReportWorker;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

/**
 * Application class para inicializar componentes globales
 */
public class LocatorApplication extends Application {

    private static final String DAILY_REPORT_WORK_NAME = "daily_report_work";

    @Override
    public void onCreate() {
        super.onCreate();

        // Programar envío diario de reportes
        scheduleDailyReport();
    }

    private void scheduleDailyReport() {
        // Calcular delay inicial hasta las 21:30 de hoy (o mañana si ya pasó)
        Calendar now = Calendar.getInstance();
        Calendar targetTime = Calendar.getInstance();
        targetTime.set(Calendar.HOUR_OF_DAY, 21);
        targetTime.set(Calendar.MINUTE, 30);
        targetTime.set(Calendar.SECOND, 0);

        // Si ya pasaron las 21:30 hoy, programar para mañana
        if (now.after(targetTime)) {
            targetTime.add(Calendar.DAY_OF_MONTH, 1);
        }

        long initialDelay = targetTime.getTimeInMillis() - now.getTimeInMillis();

        // Crear restricciones (no requiere red, pero es recomendable)
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        // Crear trabajo periódico (cada 24 horas)
        PeriodicWorkRequest dailyReportWork = new PeriodicWorkRequest.Builder(
                DailyReportWorker.class,
                24, TimeUnit.HOURS,
                15, TimeUnit.MINUTES) // Ventana de flexibilidad de 15 minutos
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .build();

        // Programar el trabajo (reemplazar si ya existe)
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                DAILY_REPORT_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP, // Mantener el existente si ya está programado
                dailyReportWork);
    }
}
