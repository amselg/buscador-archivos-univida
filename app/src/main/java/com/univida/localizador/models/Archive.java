package com.univida.localizador.models;

/**
 * Archive model representing a registered archive
 */
public class Archive {
    private String id;
    private String codReferencia;
    private String idUbicacionFk;
    private String fechaRegistro;
    private String usuarioRegistro;

    private String nombreCompleto;

    public Archive() {
    }

    public Archive(String id, String codReferencia, String idUbicacionFk,
            String fechaRegistro, String usuarioRegistro, String nombreCompleto) {
        this.id = id;
        this.codReferencia = codReferencia;
        this.idUbicacionFk = idUbicacionFk;
        this.fechaRegistro = fechaRegistro;
        this.usuarioRegistro = usuarioRegistro;
        this.nombreCompleto = nombreCompleto;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCodReferencia() {
        return codReferencia;
    }

    public void setCodReferencia(String codReferencia) {
        this.codReferencia = codReferencia;
    }

    public String getIdUbicacionFk() {
        return idUbicacionFk;
    }

    public void setIdUbicacionFk(String idUbicacionFk) {
        this.idUbicacionFk = idUbicacionFk;
    }

    public String getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(String fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public String getUsuarioRegistro() {
        return usuarioRegistro;
    }

    public void setUsuarioRegistro(String usuarioRegistro) {
        this.usuarioRegistro = usuarioRegistro;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }
}
