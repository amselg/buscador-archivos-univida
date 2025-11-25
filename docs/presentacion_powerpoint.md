# Presentación: Sistema de Localización de Archivos Univida

---

## Diapositiva 1: Título
**Título Principal:** Sistema de Localización de Archivos
**Subtítulo:** Arquitectura y Estructura del Código
**Autor:** [Tu Nombre]
**Fecha:** Noviembre 2025

**Notas del Orador:**
- Buenos días/tardes.
- Hoy presentaré la estructura técnica del sistema de localización de archivos desarrollado para Univida.
- El objetivo es mostrar cómo la arquitectura de software soporta los requerimientos de negocio.

---

## Diapositiva 2: Agenda
**Contenido:**
1. Visión General del Proyecto
2. Arquitectura del Sistema
3. Estructura de Paquetes
4. Capa de Presentación (UI)
5. Capa de Datos y Persistencia
6. Funcionalidades Clave
7. Tecnologías Utilizadas
8. Conclusiones

**Notas del Orador:**
- Cubriremos desde el alto nivel hasta detalles de implementación.
- Analizaremos las decisiones de diseño tomadas.

---

## Diapositiva 3: Visión General del Sistema
**Puntos Clave:**
- **Problema:** Dificultad para localizar archivos físicos y rastrear sus movimientos.
- **Solución:** Aplicación Android con escaneo QR y auditoría completa.
- **Usuarios:** Administradores (gestión total) y Operadores (registro/movimiento).
- **Impacto:** Optimización de tiempos y seguridad en la información.

**Notas del Orador:**
- El sistema resuelve la problemática de "archivos perdidos".
- Permite trazabilidad completa: quién, cuándo y dónde.

---

## Diapositiva 4: Arquitectura de Software
**Visual:** [Insertar Diagrama de Arquitectura de Capas]
**Contenido:**
- **Arquitectura en Capas (Layered Architecture)**
- **Presentación:** Activities y Layouts XML.
- **Lógica de Negocio:** Managers y Helpers.
- **Datos:** SQLite y Modelos.
- **Transversal:** Servicios y Utilidades (PDF, Email).

**Notas del Orador:**
- Se eligió una arquitectura en capas para separar responsabilidades.
- Facilita el mantenimiento y las pruebas.
- La comunicación fluye de arriba hacia abajo.

---

## Diapositiva 5: Estructura de Paquetes
**Visual:** Captura del árbol de directorios
**Contenido:**
- `activities/`: Pantallas (Login, Search, Audit).
- `adapters/`: Conexión datos-vista (RecyclerViews).
- `models/`: POJOs (User, Archive, Location).
- `db/`: Gestión de Base de Datos (Singleton).
- `workers/`: Tareas en segundo plano.
- `utils/`: Generadores PDF, formateadores.

**Notas del Orador:**
- Organización lógica del código.
- Fácil de navegar para cualquier desarrollador.
- Separación clara por funcionalidad técnica.

---

## Diapositiva 6: Capa de Presentación (UI)
**Visual:** [Insertar Diagrama de Flujo de Navegación]
**Puntos Clave:**
- **Patrón MVC:** Activities actúan como Controladores.
- **Diseño Modular:** Cada funcionalidad tiene su propia Activity.
- **BaseActivity:** Herencia para funciones comunes (menús, toolbars).
- **Interfaz:** Material Design intuitivo.

**Notas del Orador:**
- El flujo es centralizado en el Menú Principal.
- Uso de herencia para reducir código duplicado.

---

## Diapositiva 7: Capa de Datos (Persistencia)
**Visual:** [Insertar Diagrama ER de Base de Datos]
**Contenido:**
- **Motor:** SQLite (Nativo Android).
- **Acceso:** Clase `DatabaseHelper` (Singleton).
- **Tablas Principales:**
  - `USUARIOS`: Control de acceso.
  - `ARCHIVOS`: Inventario actual.
  - `HISTORIAL`: Auditoría de movimientos.
  - `UBICACIONES`: Mapa físico.

**Notas del Orador:**
- Base de datos relacional local para funcionamiento offline.
- El patrón Singleton asegura una única conexión eficiente.

---

## Diapositiva 8: Funcionalidades Técnicas Destacadas (1/2)
**Título:** Escaneo QR y Búsqueda
**Contenido:**
- **ML Kit (Google):** Procesamiento rápido de códigos de barras.
- **Flujo:** Escaneo -> Decodificación -> Consulta BD -> Acción.
- **Búsqueda Avanzada:** Consultas SQL con `JOIN` para traer datos relacionados (Ubicación + Usuario + Archivo).

**Notas del Orador:**
- Integración con librería de IA de Google para el escaneo.
- Las consultas SQL son complejas para mostrar información completa al usuario.

---

## Diapositiva 9: Funcionalidades Técnicas Destacadas (2/2)
**Título:** Reportes y Automatización
**Contenido:**
- **Generación PDF:** Librería `iTextPDF`.
  - Creación dinámica de tablas de historial.
- **Automatización:** `WorkManager`.
  - Tarea periódica (diaria 21:30).
  - Envío de emails automáticos con resumen del día.

**Notas del Orador:**
- El sistema trabaja incluso cuando el usuario no lo usa (reportes background).
- Generación de documentos profesionales directamente en el móvil.

---

## Diapositiva 10: Patrones de Diseño
**Contenido:**
1. **Singleton:** `DatabaseHelper` (Instancia única).
2. **Adapter/ViewHolder:** Optimización de listas en `RecyclerView`.
3. **Observer (Implícito):** Respuesta a eventos de UI.
4. **MVC:** Estructura general de la aplicación.

**Notas del Orador:**
- Uso de patrones estándar de la industria.
- Garantizan rendimiento y mantenibilidad.

---

## Diapositiva 11: Tecnologías y Herramientas
**Contenido:**
- **Lenguaje:** Java 8+
- **IDE:** Android Studio
- **Librerías:**
  - `androidx.appcompat`
  - `com.google.mlkit:barcode-scanning`
  - `androidx.work:work-runtime`
  - `com.itextpdf:itextg`
  - `javax.mail:android-mail`

**Notas del Orador:**
- Stack tecnológico robusto y probado.
- Compatibilidad con amplia gama de dispositivos.

---

## Diapositiva 12: Conclusión
**Puntos Finales:**
- Sistema robusto y escalable.
- Arquitectura limpia que permite futuras mejoras.
- Solución completa: desde el registro físico hasta la auditoría digital.
- **Preguntas y Respuestas.**

**Notas del Orador:**
- Gracias por su atención.
- Estoy abierto a preguntas sobre la implementación.
