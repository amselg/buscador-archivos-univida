package com.univida.localizador.models;

/**
 * ArchiveMaster model representing an archive in the master table (QR codes)
 */
public class ArchiveMaster {
    private String id;
    private String qrData; // QR code data
    private String codReferencia;
    private String serie;

    public ArchiveMaster() {
    }

    public ArchiveMaster(String id, String qrData, String codReferencia, String serie) {
        this.id = id;
        this.qrData = qrData;
        this.codReferencia = codReferencia;
        this.serie = serie;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getQrData() {
        return qrData;
    }

    public void setQrData(String qrData) {
        this.qrData = qrData;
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
}

