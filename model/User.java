package com.example.juegomacia.model;

public class User {
    private int id;
    private String username;
    private String password;
    private String displayName;
    private String status;
    private String photoPath;
    private int points;

    public User() {}

    public User(String username, String password, String displayName, String status) {
        this.username = username;
        this.password = password;
        this.displayName = displayName;
        this.status = status;
        this.points = 0;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }
    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }
}

