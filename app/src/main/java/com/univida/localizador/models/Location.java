package com.univida.localizador.models;

/**
 * Location model representing a storage location
 */
public class Location {
    private String id;
    private String deposito;
    private String estante;
    private String seccion;

    public Location() {
    }

    public Location(String id, String deposito, String estante, String seccion) {
        this.id = id;
        this.deposito = deposito;
        this.estante = estante;
        this.seccion = seccion;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDeposito() {
        return deposito;
    }

    public void setDeposito(String deposito) {
        this.deposito = deposito;
    }

    public String getEstante() {
        return estante;
    }

    public void setEstante(String estante) {
        this.estante = estante;
    }

    public String getSeccion() {
        return seccion;
    }

    public void setSeccion(String seccion) {
        this.seccion = seccion;
    }

    @Override
    public String toString() {
        return deposito + " - " + estante + " - " + seccion;
    }
}

