package com.univida.localizador.models;

/**
 * Archive model representing a registered archive
 */
public class Archive {
    private String id;
    private String codReferencia;
    private String serie;
    private String idUbicacionFk;
    private String fechaRegistro;
    private String usuarioRegistro;

    public Archive() {
    }

    public Archive(String id, String codReferencia, String serie, String idUbicacionFk, 
                   String fechaRegistro, String usuarioRegistro) {
        this.id = id;
        this.codReferencia = codReferencia;
        this.serie = serie;
        this.idUbicacionFk = idUbicacionFk;
        this.fechaRegistro = fechaRegistro;
        this.usuarioRegistro = usuarioRegistro;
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

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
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
}

