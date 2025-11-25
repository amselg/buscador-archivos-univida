package com.univida.localizador.models;

/**
 * HistoryEntry model representing an audit history entry
 */
public class HistoryEntry {
    private String id;
    private String codArchivo;
    private String tipoEvento; // "Creación" or "Movimiento"
    private String fechaEvento;
    private String usuario;
    private String idUbicacionAnterior;
    private String idUbicacionNueva;
    private String nombreUsuario;
    private String nombreUbicacionAnterior;
    private String nombreUbicacionNueva;
    private String descripcion;

    public HistoryEntry() {
    }

    public HistoryEntry(String id, String codArchivo, String tipoEvento, String fechaEvento,
            String usuario, String idUbicacionAnterior, String idUbicacionNueva,
            String descripcion) {
        this.id = id;
        this.codArchivo = codArchivo;
        this.tipoEvento = tipoEvento;
        this.fechaEvento = fechaEvento;
        this.usuario = usuario;
        this.idUbicacionAnterior = idUbicacionAnterior;
        this.idUbicacionNueva = idUbicacionNueva;
        this.descripcion = descripcion;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCodArchivo() {
        return codArchivo;
    }

    public void setCodArchivo(String codArchivo) {
        this.codArchivo = codArchivo;
    }

    public String getTipoEvento() {
        return tipoEvento;
    }

    public void setTipoEvento(String tipoEvento) {
        this.tipoEvento = tipoEvento;
    }

    public String getFechaEvento() {
        return fechaEvento;
    }

    public void setFechaEvento(String fechaEvento) {
        this.fechaEvento = fechaEvento;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getIdUbicacionAnterior() {
        return idUbicacionAnterior;
    }

    public void setIdUbicacionAnterior(String idUbicacionAnterior) {
        this.idUbicacionAnterior = idUbicacionAnterior;
    }

    public String getIdUbicacionNueva() {
        return idUbicacionNueva;
    }

    public void setIdUbicacionNueva(String idUbicacionNueva) {
        this.idUbicacionNueva = idUbicacionNueva;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getNombreUbicacionAnterior() {
        return nombreUbicacionAnterior;
    }

    public void setNombreUbicacionAnterior(String nombreUbicacionAnterior) {
        this.nombreUbicacionAnterior = nombreUbicacionAnterior;
    }

    public String getNombreUbicacionNueva() {
        return nombreUbicacionNueva;
    }

    public void setNombreUbicacionNueva(String nombreUbicacionNueva) {
        this.nombreUbicacionNueva = nombreUbicacionNueva;
    }
}
