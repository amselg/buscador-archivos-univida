package com.univida.localizador.models;

/**
 * User model representing a user in the system
 */
public class User {
    private String id;
    private String login;
    private String pass;
    private String nombre;
    private String rol; // 'super', 'admin', or 'pasante'
    private String expiracion; // Date string in format 'YYYY-MM-DD' or null
    private String email;

    public User() {
    }

    public User(String id, String login, String pass, String nombre, String rol, String expiracion, String email) {
        this.id = id;
        this.login = login;
        this.pass = pass;
        this.nombre = nombre;
        this.rol = rol;
        this.expiracion = expiracion;
        this.email = email;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getPass() {
        return pass;
    }

    public void setPass(String pass) {
        this.pass = pass;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getExpiracion() {
        return expiracion;
    }

    public void setExpiracion(String expiracion) {
        this.expiracion = expiracion;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
