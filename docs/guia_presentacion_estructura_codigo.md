# Guía de Presentación: Estructura del Código
## Sistema de Localización de Archivos - Univida

---

## 📋 Índice

1. [Visión General del Sistema](#visión-general-del-sistema)
2. [Arquitectura de la Aplicación](#arquitectura-de-la-aplicación)
3. [Estructura de Paquetes](#estructura-de-paquetes)
4. [Capa de Presentación (Activities)](#capa-de-presentación-activities)
5. [Capa de Datos (Models & Database)](#capa-de-datos-models--database)
6. [Capa de Adaptadores (Adapters)](#capa-de-adaptadores-adapters)
7. [Componentes Auxiliares](#componentes-auxiliares)
8. [Flujo de Datos](#flujo-de-datos)
9. [Patrones de Diseño Implementados](#patrones-de-diseño-implementados)
10. [Tecnologías Utilizadas](#tecnologías-utilizadas)

---

## 1. Visión General del Sistema

### Propósito
Sistema Android para la **gestión y localización de archivos físicos** mediante códigos QR, desarrollado para Univida. Permite registrar, buscar, mover y auditar archivos en diferentes ubicaciones físicas.

### Funcionalidades Principales
- 🔐 **Autenticación de usuarios** con roles (Administrador/Usuario)
- 📄 **Registro de archivos** mediante escaneo QR
- 🔍 **Búsqueda avanzada** de archivos
- 📦 **Movimiento de archivos** entre ubicaciones
- 📊 **Auditoría e historial** de movimientos
- 👥 **Gestión de usuarios** y ubicaciones
- 📧 **Reportes automáticos** por email

---

## 2. Arquitectura de la Aplicación

La aplicación sigue una **arquitectura en capas** (Layered Architecture) con separación clara de responsabilidades:

```mermaid
graph TB
    subgraph "Capa de Presentación"
        A[Activities]
        B[XML Layouts]
    end
    
    subgraph "Capa de Adaptadores"
        C[RecyclerView Adapters]
    end
    
    subgraph "Capa de Lógica de Negocio"
        D[DatabaseHelper]
        E[Utils & Services]
    end
    
    subgraph "Capa de Datos"
        F[SQLite Database]
        G[Models/Entities]
    end
    
    subgraph "Componentes Externos"
        H[ML Kit - Barcode Scanner]
        I[WorkManager - Tareas Programadas]
        J[iTextPDF - Generación PDF]
    end
    
    A --> C
    A --> D
    C --> G
    D --> F
    D --> G
    A --> H
    E --> I
    E --> J
    
    style A fill:#4CAF50
    style D fill:#2196F3
    style F fill:#FF9800
    style G fill:#9C27B0
```

### Principios Arquitectónicos

1. **Separación de Responsabilidades**: Cada capa tiene una función específica
2. **Singleton Pattern**: DatabaseHelper es único en toda la aplicación
3. **MVC Simplificado**: Activities (Controller), Layouts (View), Models (Model)
4. **Acceso Centralizado a Datos**: Todo pasa por DatabaseHelper

---

## 3. Estructura de Paquetes

```
com.univida.localizador/
├── 📱 LocatorApplication.java          # Clase Application principal
├── 📂 activities/                      # Pantallas de la aplicación
│   ├── BaseActivity.java              # Actividad base con funcionalidad común
│   ├── LoginActivity.java             # Pantalla de inicio de sesión
│   ├── MenuActivity.java              # Menú principal
│   ├── SearchActivity.java            # Búsqueda de archivos
│   ├── RegisterArchiveActivity.java   # Registro de nuevos archivos
│   ├── MoveArchiveActivity.java       # Movimiento de archivos
│   ├── HistoryAuditActivity.java      # Auditoría e historial
│   ├── ManageUsersActivity.java       # Gestión de usuarios
│   ├── ManageLocationsActivity.java   # Gestión de ubicaciones
│   └── EmailSettingsActivity.java     # Configuración de email
├── 📂 adapters/                        # Adaptadores para RecyclerView
│   ├── ArchiveAdapter.java            # Lista de archivos
│   ├── UserAdapter.java               # Lista de usuarios
│   ├── LocationAdapter.java           # Lista de ubicaciones
│   └── HistoryAdapter.java            # Lista de historial
├── 📂 models/                          # Modelos de datos (POJOs)
│   ├── Archive.java                   # Modelo de Archivo
│   ├── ArchiveMaster.java             # Modelo de Archivo Maestro
│   ├── User.java                      # Modelo de Usuario
│   ├── UserManager.java               # Modelo de Gestor de Usuario
│   ├── Location.java                  # Modelo de Ubicación
│   └── HistoryEntry.java              # Modelo de Entrada de Historial
├── 📂 db/                              # Base de datos
│   └── DatabaseHelper.java            # Singleton para operaciones SQLite
├── 📂 services/                        # Servicios
│   └── EmailService.java              # Servicio de envío de emails
├── 📂 workers/                         # Tareas en segundo plano
│   └── DailyReportWorker.java         # Worker para reportes diarios
└── 📂 utils/                           # Utilidades
    └── PdfGenerator.java              # Generador de PDFs
```

---

## 4. Capa de Presentación (Activities)

### Diagrama de Flujo de Navegación

![Flujo de Navegación](C:/Users/HP/.gemini/antigravity/brain/5f4a7b51-3675-450a-8b84-5b0874920184/navigation_flow_1764063281205.png)

```mermaid
graph LR
    A[LoginActivity] -->|Login exitoso| B[MenuActivity]
    B -->|Buscar| C[SearchActivity]
    B -->|Registrar| D[RegisterArchiveActivity]
    B -->|Mover| E[MoveArchiveActivity]
    B -->|Auditoría| F[HistoryAuditActivity]
    B -->|Usuarios Admin| G[ManageUsersActivity]
    B -->|Ubicaciones Admin| H[ManageLocationsActivity]
    G -->|Configurar Email| I[EmailSettingsActivity]
    
    style A fill:#f44336
    style B fill:#4CAF50
    style G fill:#FF9800
    style H fill:#FF9800
```

### Activities Principales

#### 1. **LoginActivity** 🔐
- **Propósito**: Autenticación de usuarios
- **Funcionalidades**:
  - Validación de credenciales
  - Verificación de expiración de cuenta
  - Almacenamiento de sesión con SharedPreferences
  - Diferenciación de roles (Admin/Usuario)

```java
// Ejemplo de validación
User user = db.checkUser(login, password);
if (user != null) {
    // Guardar sesión
    SharedPreferences.Editor editor = prefs.edit();
    editor.putString("user_id", user.getId());
    editor.putString("user_role", user.getRol());
    editor.apply();
}
```

#### 2. **MenuActivity** 🏠
- **Propósito**: Pantalla principal con opciones
- **Funcionalidades**:
  - Menú adaptativo según rol de usuario
  - Navegación a diferentes módulos
  - Cierre de sesión

#### 3. **SearchActivity** 🔍
- **Propósito**: Búsqueda de archivos
- **Funcionalidades**:
  - Búsqueda por código de referencia
  - Escaneo QR para búsqueda rápida
  - Visualización de resultados con ubicación completa
  - Mostrar información del usuario que registró

#### 4. **RegisterArchiveActivity** 📝
- **Propósito**: Registro de nuevos archivos
- **Funcionalidades**:
  - Escaneo QR del archivo maestro
  - Escaneo QR de ubicación
  - Captura de nombre completo del archivo
  - Registro en base de datos con historial inicial

#### 5. **MoveArchiveActivity** 📦
- **Propósito**: Mover archivos entre ubicaciones
- **Funcionalidades**:
  - Escaneo QR del archivo a mover
  - Escaneo QR de nueva ubicación
  - Actualización de ubicación
  - Registro en historial de movimientos

#### 6. **HistoryAuditActivity** 📊
- **Propósito**: Auditoría e historial de movimientos
- **Funcionalidades**:
  - Filtrado por código de archivo
  - Filtrado por rango de fechas
  - Visualización de historial completo
  - **Generación de reportes PDF** con historial específico

#### 7. **ManageUsersActivity** 👥 (Solo Admin)
- **Propósito**: Gestión de usuarios del sistema
- **Funcionalidades**:
  - Listar todos los usuarios
  - Agregar nuevos usuarios
  - Eliminar usuarios
  - Actualizar fecha de expiración
  - Acceso a configuración de email

#### 8. **ManageLocationsActivity** 📍 (Solo Admin)
- **Propósito**: Gestión de ubicaciones físicas
- **Funcionalidades**:
  - Listar ubicaciones
  - Agregar nuevas ubicaciones
  - Editar ubicaciones existentes
  - Eliminar ubicaciones (si no están en uso)
  - **Generar códigos QR** para ubicaciones

---

## 5. Capa de Datos (Models & Database)

### Diagrama de Base de Datos

![Esquema de Base de Datos](C:/Users/HP/.gemini/antigravity/brain/5f4a7b51-3675-450a-8b84-5b0874920184/database_schema_1764063263094.png)

```mermaid
erDiagram
    USUARIOS ||--o{ ARCHIVOS : registra
    USUARIOS ||--o{ HISTORIAL : realiza
    UBICACIONES ||--o{ ARCHIVOS : contiene
    UBICACIONES ||--o{ HISTORIAL : destino
    ARCHIVOS ||--o{ HISTORIAL : tiene
    ARCHIVOS_MAESTROS ||--o{ ARCHIVOS : referencia
    
    USUARIOS {
        string id PK
        string login
        string pass
        string nombre
        string rol
        string expiracion
        string email
    }
    
    ARCHIVOS_MAESTROS {
        string cod_referencia PK
        string nombre_completo
    }
    
    ARCHIVOS {
        string cod_referencia PK
        string id_ubicacion FK
        string usuario_registro FK
        string fecha_registro
    }
    
    UBICACIONES {
        string id PK
        string deposito
        string estante
        string seccion
    }
    
    HISTORIAL {
        int id PK
        string cod_archivo FK
        string id_ubicacion FK
        string usuario FK
        string fecha_hora
        string tipo_evento
    }
```

### Models (POJOs)

#### 1. **User.java**
```java
public class User {
    private String id;           // ID único (US-001, US-002...)
    private String login;        // Nombre de usuario
    private String pass;         // Contraseña
    private String nombre;       // Nombre completo
    private String rol;          // "Administrador" o "Usuario"
    private String expiracion;   // Fecha de expiración (yyyy-MM-dd)
    private String email;        // Email para reportes
}
```

#### 2. **Archive.java**
```java
public class Archive {
    private String codReferencia;    // Código del archivo (AR-001...)
    private String idUbicacion;      // ID de ubicación (UB-001...)
    private String usuarioRegistro;  // ID del usuario que registró
    private String fechaRegistro;    // Fecha de registro
    private String nombreCompleto;   // Nombre descriptivo del archivo
}
```

#### 3. **Location.java**
```java
public class Location {
    private String id;          // ID único (UB-001, UB-002...)
    private String deposito;    // Nombre del depósito
    private String estante;     // Número de estante
    private String seccion;     // Sección dentro del estante
}
```

#### 4. **HistoryEntry.java**
```java
public class HistoryEntry {
    private int id;                 // ID autoincremental
    private String codArchivo;      // Código del archivo
    private String idUbicacion;     // Ubicación destino
    private String usuario;         // Usuario que realizó la acción
    private String fechaHora;       // Timestamp
    private String tipoEvento;      // "REGISTRO" o "MOVIMIENTO"
    private String depositoNombre;  // Datos desnormalizados para consultas
    private String estante;
    private String seccion;
    private String usuarioNombre;
}
```

### DatabaseHelper.java (Singleton)

**Patrón Singleton**: Garantiza una única instancia de conexión a la base de datos.

```java
public class DatabaseHelper extends SQLiteOpenHelper {
    private static DatabaseHelper instance;
    
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }
}
```

#### Métodos Principales

| Método | Descripción |
|--------|-------------|
| `checkUser(login, pass)` | Autenticación de usuario |
| `searchArchives(query)` | Búsqueda de archivos |
| `registerNewArchive(...)` | Registro de nuevo archivo |
| `moveArchive(...)` | Movimiento de archivo |
| `getHistoryWithFilters(...)` | Consulta de historial con filtros |
| `getAllUsers()` | Listar usuarios |
| `getAllLocations()` | Listar ubicaciones |
| `addUser(...)` | Agregar usuario |
| `addLocation(...)` | Agregar ubicación |

#### Tablas de la Base de Datos

1. **USUARIOS**: Gestión de usuarios del sistema
2. **ARCHIVOS_MAESTROS**: Catálogo de archivos disponibles
3. **ARCHIVOS**: Archivos registrados con su ubicación actual
4. **UBICACIONES**: Ubicaciones físicas disponibles
5. **HISTORIAL**: Registro de todos los movimientos y eventos

---

## 6. Capa de Adaptadores (Adapters)

Los adaptadores conectan los datos con las vistas RecyclerView siguiendo el patrón **ViewHolder**.

### Estructura de un Adapter

```mermaid
graph LR
    A[RecyclerView] --> B[Adapter]
    B --> C[ViewHolder]
    C --> D[Item Layout XML]
    B --> E[List of Models]
    
    style B fill:#4CAF50
    style C fill:#2196F3
```

### Adapters Implementados

#### 1. **ArchiveAdapter**
- **Propósito**: Mostrar lista de archivos en búsqueda
- **Layout**: `item_archive_card.xml`
- **Datos mostrados**:
  - Código de referencia
  - Nombre completo
  - Ubicación (Depósito/Estante/Sección)
  - Usuario que registró
  - Fecha de registro

#### 2. **UserAdapter**
- **Propósito**: Mostrar lista de usuarios en gestión
- **Layout**: `item_user.xml`
- **Funcionalidades**:
  - Mostrar información del usuario
  - Botón para eliminar usuario
  - Botón para actualizar expiración

#### 3. **LocationAdapter**
- **Propósito**: Mostrar lista de ubicaciones
- **Layout**: Item layout personalizado
- **Funcionalidades**:
  - Mostrar detalles de ubicación
  - Botón para editar
  - Botón para eliminar
  - Botón para generar QR

#### 4. **HistoryAdapter**
- **Propósito**: Mostrar historial de movimientos
- **Layout**: `item_history.xml`
- **Datos mostrados**:
  - Tipo de evento (REGISTRO/MOVIMIENTO)
  - Fecha y hora
  - Usuario
  - Ubicación destino

---

## 7. Componentes Auxiliares

### LocatorApplication.java

**Clase Application** que se ejecuta al iniciar la app.

```java
public class LocatorApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        scheduleDailyReport(); // Programa reportes diarios
    }
}
```

**Funcionalidad**: Programa un **WorkManager** para enviar reportes diarios por email a las 21:30.

### DailyReportWorker.java

**Worker** que se ejecuta diariamente para:
1. Consultar movimientos del día
2. Generar reporte en formato texto
3. Enviar por email a usuarios con email configurado

### EmailService.java

Servicio para envío de emails usando **JavaMail API**.

```java
public class EmailService {
    public static void sendEmail(String to, String subject, String body) {
        // Configuración SMTP
        // Envío asíncrono en hilo separado
    }
}
```

### PdfGenerator.java

Utilidad para generar PDFs usando **iTextPDF**.

```java
public class PdfGenerator {
    public static File generateHistoryPdf(Context context, 
                                         String archiveCode,
                                         List<HistoryEntry> history) {
        // Genera PDF con tabla de historial
        // Retorna archivo para compartir
    }
}
```

---

## 8. Flujo de Datos

### Ejemplo: Registro de un Archivo

```mermaid
sequenceDiagram
    participant U as Usuario
    participant A as RegisterArchiveActivity
    participant S as ML Kit Scanner
    participant D as DatabaseHelper
    participant DB as SQLite Database
    
    U->>A: Presiona "Escanear Archivo"
    A->>S: Inicia escáner QR
    S-->>A: Retorna código QR (AR-001)
    A->>D: getArchiveMasterByQr("AR-001")
    D->>DB: SELECT * FROM ARCHIVOS_MAESTROS
    DB-->>D: Retorna datos del archivo
    D-->>A: Retorna ArchiveMaster
    
    U->>A: Presiona "Escanear Ubicación"
    A->>S: Inicia escáner QR
    S-->>A: Retorna código QR (UB-001)
    A->>D: getLocationById("UB-001")
    D->>DB: SELECT * FROM UBICACIONES
    DB-->>D: Retorna datos de ubicación
    D-->>A: Retorna Location
    
    U->>A: Ingresa nombre y confirma
    A->>D: registerNewArchive(...)
    D->>DB: INSERT INTO ARCHIVOS
    D->>DB: INSERT INTO HISTORIAL
    DB-->>D: Confirmación
    D-->>A: Éxito
    A-->>U: Muestra mensaje de éxito
```

### Ejemplo: Búsqueda de Archivo

```mermaid
sequenceDiagram
    participant U as Usuario
    participant A as SearchActivity
    participant D as DatabaseHelper
    participant DB as SQLite Database
    participant R as RecyclerView
    
    U->>A: Ingresa término de búsqueda
    A->>D: searchArchives("AR-001")
    D->>DB: SELECT con JOIN múltiple
    Note over D,DB: JOIN ARCHIVOS + UBICACIONES + USUARIOS
    DB-->>D: Retorna resultados
    D-->>A: List<Archive>
    A->>R: Actualiza adapter con resultados
    R-->>U: Muestra lista de archivos
```

---

## 9. Patrones de Diseño Implementados

### 1. **Singleton Pattern**
- **Dónde**: `DatabaseHelper`
- **Por qué**: Garantizar una única conexión a la base de datos

### 2. **ViewHolder Pattern**
- **Dónde**: Todos los Adapters
- **Por qué**: Optimizar rendimiento de RecyclerView

### 3. **MVC (Model-View-Controller)**
- **Model**: Classes en `models/` + `DatabaseHelper`
- **View**: XML layouts en `res/layout/`
- **Controller**: Activities en `activities/`

### 4. **Repository Pattern (Simplificado)**
- **Dónde**: `DatabaseHelper` actúa como repositorio
- **Por qué**: Centralizar acceso a datos

### 5. **Observer Pattern (Implícito)**
- **Dónde**: RecyclerView Adapters
- **Por qué**: Notificar cambios en datos a la UI

---

## 10. Tecnologías Utilizadas

### Frameworks y Librerías

| Tecnología | Propósito | Versión |
|------------|-----------|---------|
| **Android SDK** | Plataforma base | API 21+ |
| **SQLite** | Base de datos local | Nativa |
| **ML Kit Barcode Scanning** | Escaneo de códigos QR | Google |
| **WorkManager** | Tareas programadas en segundo plano | AndroidX |
| **RecyclerView** | Listas eficientes | AndroidX |
| **iTextPDF** | Generación de PDFs | 5.5.13 |
| **JavaMail API** | Envío de emails | 1.6.2 |
| **Material Design Components** | UI moderna | AndroidX |

### Permisos Requeridos

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.INTERNET" />
```

---

## 📊 Diagrama de Arquitectura Completo

```mermaid
graph TB
    subgraph "Presentación Layer"
        LA[LoginActivity]
        MA[MenuActivity]
        SA[SearchActivity]
        RA[RegisterArchiveActivity]
        MV[MoveArchiveActivity]
        HA[HistoryAuditActivity]
        MU[ManageUsersActivity]
        ML[ManageLocationsActivity]
    end
    
    subgraph "Adapter Layer"
        AA[ArchiveAdapter]
        UA[UserAdapter]
        LCA[LocationAdapter]
        HIA[HistoryAdapter]
    end
    
    subgraph "Business Logic"
        DH[DatabaseHelper Singleton]
        ES[EmailService]
        PG[PdfGenerator]
    end
    
    subgraph "Data Layer"
        DB[(SQLite Database)]
        U[User Model]
        AR[Archive Model]
        L[Location Model]
        H[HistoryEntry Model]
    end
    
    subgraph "Background Tasks"
        DR[DailyReportWorker]
        WM[WorkManager]
    end
    
    subgraph "External Services"
        ML_KIT[ML Kit Scanner]
        SMTP[SMTP Server]
    end
    
    LA --> DH
    MA --> DH
    SA --> DH
    SA --> AA
    RA --> DH
    RA --> ML_KIT
    MV --> DH
    MV --> ML_KIT
    HA --> DH
    HA --> HIA
    HA --> PG
    MU --> DH
    MU --> UA
    MU --> ES
    ML --> DH
    ML --> LCA
    
    AA --> AR
    UA --> U
    LCA --> L
    HIA --> H
    
    DH --> DB
    DH --> U
    DH --> AR
    DH --> L
    DH --> H
    
    DR --> DH
    DR --> ES
    WM --> DR
    
    ES --> SMTP
    
    style DH fill:#2196F3
    style DB fill:#FF9800
    style ML_KIT fill:#4CAF50
    style WM fill:#9C27B0
```

---

## 💡 Puntos Clave para la Presentación

### Fortalezas del Diseño

1. ✅ **Arquitectura Clara**: Separación en capas bien definidas
2. ✅ **Singleton para BD**: Evita múltiples conexiones
3. ✅ **Código Reutilizable**: BaseActivity para funcionalidad común
4. ✅ **Seguridad**: Validación de roles y permisos
5. ✅ **Auditoría Completa**: Historial de todas las operaciones
6. ✅ **Automatización**: Reportes diarios automáticos
7. ✅ **UX Moderna**: Material Design y escaneo QR

### Aspectos Técnicos Destacables

1. **Gestión de Sesión**: SharedPreferences para mantener usuario logueado
2. **Transacciones de BD**: Uso de transacciones para operaciones complejas
3. **Manejo de Hilos**: AsyncTask/Threads para operaciones pesadas
4. **Generación de IDs**: Sistema automático de IDs secuenciales (US-001, AR-001, UB-001)
5. **Validaciones**: Verificación de datos antes de operaciones críticas

### Flujo de Usuario Típico

```
Login → Menú Principal → [Seleccionar Opción]
                          ↓
                    ┌─────┴─────┬─────────┬──────────┐
                    ↓           ↓         ↓          ↓
                 Buscar    Registrar   Mover    Auditoría
                    ↓           ↓         ↓          ↓
              Escanear QR  Escanear QR  Escanear  Filtrar
                    ↓           ↓         ↓          ↓
              Ver Detalles  Confirmar  Confirmar  Ver PDF
```

---

## 📝 Conclusión

Este sistema implementa una **arquitectura robusta y escalable** para la gestión de archivos físicos, utilizando:

- **Patrones de diseño** reconocidos (Singleton, MVC, ViewHolder)
- **Tecnologías modernas** (ML Kit, WorkManager, Material Design)
- **Buenas prácticas** (separación de capas, código reutilizable)
- **Funcionalidades avanzadas** (generación PDF, reportes automáticos, auditoría)

La estructura del código facilita el **mantenimiento**, **escalabilidad** y **comprensión** del sistema.

---

## 📚 Recursos Adicionales

- [Documentación de Android](https://developer.android.com/)
- [ML Kit Barcode Scanning](https://developers.google.com/ml-kit/vision/barcode-scanning)
- [WorkManager Guide](https://developer.android.com/topic/libraries/architecture/workmanager)
- [SQLite en Android](https://developer.android.com/training/data-storage/sqlite)

