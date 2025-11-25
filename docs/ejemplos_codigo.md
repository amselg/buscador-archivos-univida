# Ejemplos de Código - Sistema de Localización de Archivos

Este documento complementa la guía de presentación con ejemplos de código específicos del proyecto.

---

## 📌 Tabla de Contenidos

1. [Patrón Singleton - DatabaseHelper](#patrón-singleton---databasehelper)
2. [Autenticación de Usuario](#autenticación-de-usuario)
3. [Registro de Archivo](#registro-de-archivo)
4. [Búsqueda de Archivos](#búsqueda-de-archivos)
5. [Adapter Pattern - RecyclerView](#adapter-pattern---recyclerview)
6. [Escaneo QR con ML Kit](#escaneo-qr-con-ml-kit)
7. [Generación de PDF](#generación-de-pdf)
8. [WorkManager - Reportes Automáticos](#workmanager---reportes-automáticos)

---

## 1. Patrón Singleton - DatabaseHelper

### Implementación del Singleton

```java
public class DatabaseHelper extends SQLiteOpenHelper {
    private static DatabaseHelper instance;
    private static final String DATABASE_NAME = "localizador_univida.db";
    private static final int DATABASE_VERSION = 1;
    
    // Constructor privado para evitar instanciación directa
    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }
    
    /**
     * Método estático sincronizado para obtener la única instancia
     * @param context Contexto de la aplicación
     * @return Instancia única de DatabaseHelper
     */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }
}
```

### Uso en Activities

```java
// En cualquier Activity
DatabaseHelper db = DatabaseHelper.getInstance(this);
List<Archive> archives = db.searchArchives("AR-001");
```

**Ventajas:**
- ✅ Una sola conexión a la base de datos
- ✅ Evita problemas de concurrencia
- ✅ Ahorro de recursos

---

## 2. Autenticación de Usuario

### LoginActivity - Validación de Credenciales

```java
public class LoginActivity extends AppCompatActivity {
    private EditText etLogin, etPassword;
    private Button btnLogin;
    private DatabaseHelper db;
    private SharedPreferences prefs;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        
        // Inicializar componentes
        db = DatabaseHelper.getInstance(this);
        prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        
        // Verificar si ya hay sesión activa
        if (isUserLoggedIn()) {
            navigateToMenu();
            return;
        }
        
        initializeViews();
        setupLoginButton();
    }
    
    private void setupLoginButton() {
        btnLogin.setOnClickListener(v -> {
            String login = etLogin.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            
            if (validateInput(login, password)) {
                authenticateUser(login, password);
            }
        });
    }
    
    private void authenticateUser(String login, String password) {
        User user = db.checkUser(login, password);
        
        if (user != null) {
            // Verificar expiración
            if (isAccountExpired(user.getExpiracion())) {
                showError("Su cuenta ha expirado. Contacte al administrador.");
                return;
            }
            
            // Guardar sesión
            saveUserSession(user);
            
            // Navegar al menú
            navigateToMenu();
        } else {
            showError("Usuario o contraseña incorrectos");
        }
    }
    
    private void saveUserSession(User user) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("user_id", user.getId());
        editor.putString("user_login", user.getLogin());
        editor.putString("user_name", user.getNombre());
        editor.putString("user_role", user.getRol());
        editor.putBoolean("is_logged_in", true);
        editor.apply();
    }
    
    private boolean isAccountExpired(String expirationDate) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date expDate = sdf.parse(expirationDate);
            Date today = new Date();
            return today.after(expDate);
        } catch (ParseException e) {
            return false;
        }
    }
}
```

### DatabaseHelper - Método checkUser

```java
public User checkUser(String login, String pass) {
    SQLiteDatabase db = this.getReadableDatabase();
    User user = null;
    
    String query = "SELECT * FROM " + TABLE_USUARIOS + 
                   " WHERE " + COL_LOGIN + " = ? AND " + COL_PASS + " = ?";
    
    Cursor cursor = db.rawQuery(query, new String[]{login, pass});
    
    if (cursor.moveToFirst()) {
        user = new User(
            cursor.getString(cursor.getColumnIndex(COL_ID)),
            cursor.getString(cursor.getColumnIndex(COL_LOGIN)),
            cursor.getString(cursor.getColumnIndex(COL_PASS)),
            cursor.getString(cursor.getColumnIndex(COL_NOMBRE)),
            cursor.getString(cursor.getColumnIndex(COL_ROL)),
            cursor.getString(cursor.getColumnIndex(COL_EXPIRACION)),
            cursor.getString(cursor.getColumnIndex(COL_EMAIL))
        );
    }
    
    cursor.close();
    return user;
}
```

---

## 3. Registro de Archivo

### RegisterArchiveActivity - Flujo Completo

```java
public class RegisterArchiveActivity extends BaseActivity {
    private static final int REQUEST_SCAN_ARCHIVE = 100;
    private static final int REQUEST_SCAN_LOCATION = 101;
    
    private ArchiveMaster selectedArchiveMaster;
    private Location selectedLocation;
    private EditText etNombreCompleto;
    
    private void scanArchiveMaster() {
        // Iniciar escáner de ML Kit
        ScanOptions options = new ScanOptions.Builder()
            .setPrompt("Escanee el código QR del archivo")
            .build();
        
        barcodeLauncher.launch(options);
    }
    
    private void onArchiveScanned(String qrData) {
        // Buscar en base de datos
        selectedArchiveMaster = db.getArchiveMasterByQr(qrData);
        
        if (selectedArchiveMaster != null) {
            tvArchiveCode.setText(selectedArchiveMaster.getCodReferencia());
            etNombreCompleto.setText(selectedArchiveMaster.getNombreCompleto());
            btnScanLocation.setEnabled(true);
        } else {
            showError("Archivo no encontrado en el sistema");
        }
    }
    
    private void onLocationScanned(String qrData) {
        selectedLocation = db.getLocationById(qrData);
        
        if (selectedLocation != null) {
            String locationText = String.format("%s / %s / %s",
                selectedLocation.getDeposito(),
                selectedLocation.getEstante(),
                selectedLocation.getSeccion());
            tvLocation.setText(locationText);
            btnRegister.setEnabled(true);
        } else {
            showError("Ubicación no encontrada");
        }
    }
    
    private void registerArchive() {
        String codReferencia = selectedArchiveMaster.getCodReferencia();
        String idUbicacion = selectedLocation.getId();
        String usuarioRegistro = getCurrentUserId();
        String nombreCompleto = etNombreCompleto.getText().toString().trim();
        
        boolean success = db.registerNewArchive(
            codReferencia,
            idUbicacion,
            usuarioRegistro,
            nombreCompleto
        );
        
        if (success) {
            showSuccess("Archivo registrado exitosamente");
            clearForm();
        } else {
            showError("Error al registrar el archivo");
        }
    }
}
```

### DatabaseHelper - registerNewArchive

```java
public boolean registerNewArchive(String codReferencia, String idUbicacion,
                                  String usuarioRegistro, String nombreCompleto) {
    SQLiteDatabase db = this.getWritableDatabase();
    db.beginTransaction();
    
    try {
        // 1. Insertar en tabla ARCHIVOS
        ContentValues archiveValues = new ContentValues();
        archiveValues.put(COL_COD_REFERENCIA, codReferencia);
        archiveValues.put(COL_ID_UBICACION, idUbicacion);
        archiveValues.put(COL_USUARIO_REGISTRO, usuarioRegistro);
        archiveValues.put(COL_FECHA_REGISTRO, getCurrentDateTime());
        
        long archiveResult = db.insert(TABLE_ARCHIVOS, null, archiveValues);
        
        if (archiveResult == -1) {
            return false;
        }
        
        // 2. Insertar en tabla HISTORIAL
        ContentValues historyValues = new ContentValues();
        historyValues.put(COL_COD_ARCHIVO, codReferencia);
        historyValues.put(COL_ID_UBICACION, idUbicacion);
        historyValues.put(COL_USUARIO, usuarioRegistro);
        historyValues.put(COL_FECHA_HORA, getCurrentDateTime());
        historyValues.put(COL_TIPO_EVENTO, "REGISTRO");
        
        long historyResult = db.insert(TABLE_HISTORIAL, null, historyValues);
        
        if (historyResult == -1) {
            return false;
        }
        
        // 3. Marcar transacción como exitosa
        db.setTransactionSuccessful();
        return true;
        
    } catch (Exception e) {
        Log.e("DatabaseHelper", "Error registering archive", e);
        return false;
    } finally {
        db.endTransaction();
    }
}

private String getCurrentDateTime() {
    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
    return sdf.format(new Date());
}
```

---

## 4. Búsqueda de Archivos

### SearchActivity - Implementación

```java
public class SearchActivity extends BaseActivity {
    private RecyclerView recyclerView;
    private ArchiveAdapter adapter;
    private EditText etSearch;
    private DatabaseHelper db;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);
        
        db = DatabaseHelper.getInstance(this);
        setupRecyclerView();
        setupSearchButton();
    }
    
    private void setupRecyclerView() {
        recyclerView = findViewById(R.id.recyclerViewResults);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ArchiveAdapter(new ArrayList<>());
        recyclerView.setAdapter(adapter);
    }
    
    private void performSearch(String query) {
        if (query.isEmpty()) {
            showError("Ingrese un término de búsqueda");
            return;
        }
        
        List<Archive> results = db.searchArchives(query);
        
        if (results.isEmpty()) {
            showInfo("No se encontraron resultados");
            adapter.updateData(new ArrayList<>());
        } else {
            adapter.updateData(results);
            showInfo(results.size() + " resultado(s) encontrado(s)");
        }
    }
}
```

### DatabaseHelper - searchArchives con JOIN

```java
public List<Archive> searchArchives(String query) {
    List<Archive> archives = new ArrayList<>();
    SQLiteDatabase db = this.getReadableDatabase();
    
    // Query con JOIN para obtener información completa
    String sql = "SELECT " +
        "a." + COL_COD_REFERENCIA + ", " +
        "a." + COL_ID_UBICACION + ", " +
        "a." + COL_USUARIO_REGISTRO + ", " +
        "a." + COL_FECHA_REGISTRO + ", " +
        "am." + COL_NOMBRE_COMPLETO + ", " +
        "u." + COL_DEPOSITO + ", " +
        "u." + COL_ESTANTE + ", " +
        "u." + COL_SECCION + ", " +
        "us." + COL_NOMBRE + " as usuario_nombre " +
        "FROM " + TABLE_ARCHIVOS + " a " +
        "INNER JOIN " + TABLE_ARCHIVOS_MAESTROS + " am " +
        "ON a." + COL_COD_REFERENCIA + " = am." + COL_COD_REFERENCIA + " " +
        "INNER JOIN " + TABLE_UBICACIONES + " u " +
        "ON a." + COL_ID_UBICACION + " = u." + COL_ID + " " +
        "INNER JOIN " + TABLE_USUARIOS + " us " +
        "ON a." + COL_USUARIO_REGISTRO + " = us." + COL_ID + " " +
        "WHERE a." + COL_COD_REFERENCIA + " LIKE ? " +
        "OR am." + COL_NOMBRE_COMPLETO + " LIKE ?";
    
    String searchPattern = "%" + query + "%";
    Cursor cursor = db.rawQuery(sql, new String[]{searchPattern, searchPattern});
    
    while (cursor.moveToNext()) {
        Archive archive = new Archive();
        archive.setCodReferencia(cursor.getString(0));
        archive.setIdUbicacion(cursor.getString(1));
        archive.setUsuarioRegistro(cursor.getString(2));
        archive.setFechaRegistro(cursor.getString(3));
        archive.setNombreCompleto(cursor.getString(4));
        
        // Información adicional para mostrar
        String ubicacion = String.format("%s / %s / %s",
            cursor.getString(5), cursor.getString(6), cursor.getString(7));
        archive.setUbicacionCompleta(ubicacion);
        archive.setUsuarioNombre(cursor.getString(8));
        
        archives.add(archive);
    }
    
    cursor.close();
    return archives;
}
```

---

## 5. Adapter Pattern - RecyclerView

### ArchiveAdapter - Implementación Completa

```java
public class ArchiveAdapter extends RecyclerView.Adapter<ArchiveAdapter.ViewHolder> {
    private List<Archive> archives;
    
    public ArchiveAdapter(List<Archive> archives) {
        this.archives = archives;
    }
    
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_archive_card, parent, false);
        return new ViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Archive archive = archives.get(position);
        holder.bind(archive);
    }
    
    @Override
    public int getItemCount() {
        return archives.size();
    }
    
    public void updateData(List<Archive> newArchives) {
        this.archives = newArchives;
        notifyDataSetChanged();
    }
    
    /**
     * ViewHolder pattern para optimizar rendimiento
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        private TextView tvCode;
        private TextView tvName;
        private TextView tvLocation;
        private TextView tvUser;
        private TextView tvDate;
        
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCode = itemView.findViewById(R.id.tvArchiveCode);
            tvName = itemView.findViewById(R.id.tvArchiveName);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvUser = itemView.findViewById(R.id.tvUser);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
        
        public void bind(Archive archive) {
            tvCode.setText(archive.getCodReferencia());
            tvName.setText(archive.getNombreCompleto());
            tvLocation.setText("📍 " + archive.getUbicacionCompleta());
            tvUser.setText("👤 Registrado por: " + archive.getUsuarioNombre());
            tvDate.setText("📅 " + formatDate(archive.getFechaRegistro()));
        }
        
        private String formatDate(String dateTime) {
            try {
                SimpleDateFormat inputFormat = new SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                SimpleDateFormat outputFormat = new SimpleDateFormat(
                    "dd/MM/yyyy HH:mm", Locale.getDefault());
                Date date = inputFormat.parse(dateTime);
                return outputFormat.format(date);
            } catch (ParseException e) {
                return dateTime;
            }
        }
    }
}
```

---

## 6. Escaneo QR con ML Kit

### Configuración del Scanner

```java
public class RegisterArchiveActivity extends BaseActivity {
    private ActivityResultLauncher<ScanOptions> barcodeLauncher;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Registrar el launcher para el escáner
        barcodeLauncher = registerForActivityResult(
            new ScanContract(),
            result -> {
                if (result.getContents() != null) {
                    handleScannedCode(result.getContents());
                }
            }
        );
    }
    
    private void startScanner(int requestCode) {
        ScanOptions options = new ScanOptions.Builder()
            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            .setPrompt("Escanee el código QR")
            .setBeepEnabled(true)
            .setOrientationLocked(false)
            .build();
        
        currentScanRequest = requestCode;
        barcodeLauncher.launch(options);
    }
    
    private void handleScannedCode(String qrData) {
        switch (currentScanRequest) {
            case REQUEST_SCAN_ARCHIVE:
                onArchiveScanned(qrData);
                break;
            case REQUEST_SCAN_LOCATION:
                onLocationScanned(qrData);
                break;
        }
    }
}
```

### AndroidManifest.xml - Configuración ML Kit

```xml
<!-- Auto-download del modelo de escaneo -->
<meta-data
    android:name="com.google.mlkit.vision.DEPENDENCIES"
    android:value="barcode_ui" />
```

---

## 7. Generación de PDF

### PdfGenerator - Crear Reporte de Historial

```java
public class PdfGenerator {
    
    public static File generateHistoryPdf(Context context, 
                                         String archiveCode,
                                         List<HistoryEntry> history) {
        try {
            // Crear archivo en directorio de caché
            File pdfFile = new File(context.getCacheDir(), 
                "historial_" + archiveCode + ".pdf");
            
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, new FileOutputStream(pdfFile));
            
            document.open();
            
            // Título
            Font titleFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD);
            Paragraph title = new Paragraph(
                "Historial de Movimientos\n" + archiveCode, titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);
            
            // Fecha de generación
            Font dateFont = new Font(Font.FontFamily.HELVETICA, 10, Font.ITALIC);
            Paragraph date = new Paragraph(
                "Generado: " + getCurrentDateTime(), dateFont);
            date.setAlignment(Element.ALIGN_RIGHT);
            date.setSpacingAfter(20);
            document.add(date);
            
            // Tabla de historial
            PdfPTable table = new PdfPTable(5); // 5 columnas
            table.setWidthPercentage(100);
            table.setSpacingBefore(10);
            
            // Encabezados
            addTableHeader(table);
            
            // Datos
            for (HistoryEntry entry : history) {
                addTableRow(table, entry);
            }
            
            document.add(table);
            document.close();
            
            return pdfFile;
            
        } catch (Exception e) {
            Log.e("PdfGenerator", "Error generating PDF", e);
            return null;
        }
    }
    
    private static void addTableHeader(PdfPTable table) {
        Font headerFont = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD);
        
        String[] headers = {"Fecha/Hora", "Tipo", "Ubicación", "Usuario", "Detalles"};
        
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
            cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(5);
            table.addCell(cell);
        }
    }
    
    private static void addTableRow(PdfPTable table, HistoryEntry entry) {
        Font cellFont = new Font(Font.FontFamily.HELVETICA, 10);
        
        table.addCell(new Phrase(formatDateTime(entry.getFechaHora()), cellFont));
        table.addCell(new Phrase(entry.getTipoEvento(), cellFont));
        
        String ubicacion = String.format("%s/%s/%s",
            entry.getDepositoNombre(),
            entry.getEstante(),
            entry.getSeccion());
        table.addCell(new Phrase(ubicacion, cellFont));
        
        table.addCell(new Phrase(entry.getUsuarioNombre(), cellFont));
        table.addCell(new Phrase(entry.getIdUbicacion(), cellFont));
    }
}
```

### Uso en HistoryAuditActivity

```java
private void generatePdfReport() {
    if (filteredHistory.isEmpty()) {
        showError("No hay datos para generar el reporte");
        return;
    }
    
    // Generar PDF en hilo separado
    new Thread(() -> {
        File pdfFile = PdfGenerator.generateHistoryPdf(
            this,
            currentArchiveCode,
            filteredHistory
        );
        
        runOnUiThread(() -> {
            if (pdfFile != null) {
                sharePdf(pdfFile);
            } else {
                showError("Error al generar el PDF");
            }
        });
    }).start();
}

private void sharePdf(File pdfFile) {
    Uri pdfUri = FileProvider.getUriForFile(
        this,
        getPackageName() + ".provider",
        pdfFile
    );
    
    Intent shareIntent = new Intent(Intent.ACTION_SEND);
    shareIntent.setType("application/pdf");
    shareIntent.putExtra(Intent.EXTRA_STREAM, pdfUri);
    shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    
    startActivity(Intent.createChooser(shareIntent, "Compartir PDF"));
}
```

---

## 8. WorkManager - Reportes Automáticos

### LocatorApplication - Programación de Tarea

```java
public class LocatorApplication extends Application {
    private static final String DAILY_REPORT_WORK_NAME = "daily_report_work";
    
    @Override
    public void onCreate() {
        super.onCreate();
        scheduleDailyReport();
    }
    
    private void scheduleDailyReport() {
        // Calcular delay hasta las 21:30
        Calendar now = Calendar.getInstance();
        Calendar targetTime = Calendar.getInstance();
        targetTime.set(Calendar.HOUR_OF_DAY, 21);
        targetTime.set(Calendar.MINUTE, 30);
        targetTime.set(Calendar.SECOND, 0);
        
        if (now.after(targetTime)) {
            targetTime.add(Calendar.DAY_OF_MONTH, 1);
        }
        
        long initialDelay = targetTime.getTimeInMillis() - now.getTimeInMillis();
        
        // Restricciones
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build();
        
        // Trabajo periódico
        PeriodicWorkRequest dailyReportWork = new PeriodicWorkRequest.Builder(
            DailyReportWorker.class,
            24, TimeUnit.HOURS,
            15, TimeUnit.MINUTES)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .build();
        
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            DAILY_REPORT_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            dailyReportWork
        );
    }
}
```

### DailyReportWorker - Ejecución de Tarea

```java
public class DailyReportWorker extends Worker {
    
    public DailyReportWorker(@NonNull Context context, 
                            @NonNull WorkerParameters params) {
        super(context, params);
    }
    
    @NonNull
    @Override
    public Result doWork() {
        try {
            DatabaseHelper db = DatabaseHelper.getInstance(getApplicationContext());
            
            // Obtener movimientos del día
            String today = getTodayDate();
            List<HistoryEntry> todayMovements = db.getHistoryForDate(today);
            
            if (todayMovements.isEmpty()) {
                return Result.success();
            }
            
            // Generar reporte
            String report = generateReport(todayMovements);
            
            // Enviar a usuarios con email
            List<User> users = db.getAllUsers();
            for (User user : users) {
                if (user.getEmail() != null && !user.getEmail().isEmpty()) {
                    EmailService.sendEmail(
                        user.getEmail(),
                        "Reporte Diario - Movimientos de Archivos",
                        report
                    );
                }
            }
            
            return Result.success();
            
        } catch (Exception e) {
            Log.e("DailyReportWorker", "Error sending daily report", e);
            return Result.retry();
        }
    }
    
    private String generateReport(List<HistoryEntry> movements) {
        StringBuilder report = new StringBuilder();
        report.append("REPORTE DIARIO DE MOVIMIENTOS\n");
        report.append("=============================\n\n");
        report.append("Fecha: ").append(getTodayDate()).append("\n");
        report.append("Total de movimientos: ").append(movements.size()).append("\n\n");
        
        for (HistoryEntry entry : movements) {
            report.append("- ").append(entry.getCodArchivo())
                  .append(" | ").append(entry.getTipoEvento())
                  .append(" | ").append(entry.getFechaHora())
                  .append(" | ").append(entry.getUsuarioNombre())
                  .append("\n");
        }
        
        return report.toString();
    }
    
    private String getTodayDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return sdf.format(new Date());
    }
}
```

---

## 🎯 Conclusión

Estos ejemplos demuestran:

1. **Patrón Singleton**: Gestión eficiente de recursos con DatabaseHelper
2. **Transacciones**: Operaciones atómicas en la base de datos
3. **ViewHolder Pattern**: Optimización de RecyclerView
4. **Programación Asíncrona**: Uso de Threads y WorkManager
5. **Integración de Librerías**: ML Kit, iTextPDF, JavaMail
6. **Manejo de Sesiones**: SharedPreferences para persistencia
7. **Arquitectura en Capas**: Separación clara de responsabilidades

Cada componente sigue las mejores prácticas de desarrollo Android y patrones de diseño reconocidos.
