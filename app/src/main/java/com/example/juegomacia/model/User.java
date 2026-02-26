package com.example.juegomacia.model;

/**
 * Modelo de usuario del Game Center.
 * Almacena las credenciales, el nombre visible, el estado,
 * la ruta de la foto de perfil y los puntos totales acumulados.
 */
public class User {
    private int id;
    private String username;
    private String password;
    private String displayName;
    private String photoPath;
    private int points;

    public User() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }
    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }
}
