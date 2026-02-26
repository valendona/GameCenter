package com.example.juegomacia.model;

public class Score {
    private int id;
    private String username;
    private String gameName;
    private int score;
    private int durationSeconds;
    private String createdAt;

    public Score() {}

    public Score(String username, String gameName, int score, int durationSeconds, String createdAt) {
        this.username = username;
        this.gameName = gameName;
        this.score = score;
        this.durationSeconds = durationSeconds;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getGameName() { return gameName; }
    public void setGameName(String gameName) { this.gameName = gameName; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(int durationSeconds) { this.durationSeconds = durationSeconds; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}

