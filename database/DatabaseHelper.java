package com.example.juegomacia.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.juegomacia.model.Score;
import com.example.juegomacia.model.User;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "gamecenter.db";
    private static final int DB_VERSION = 1;

    // Users table
    public static final String TABLE_USERS = "users";
    public static final String COL_USER_ID = "id";
    public static final String COL_USERNAME = "username";
    public static final String COL_PASSWORD = "password";
    public static final String COL_DISPLAY_NAME = "display_name";
    public static final String COL_STATUS = "status";
    public static final String COL_PHOTO_PATH = "photo_path";
    public static final String COL_POINTS = "points";

    // Scores table
    public static final String TABLE_SCORES = "scores";
    public static final String COL_SCORE_ID = "id";
    public static final String COL_SCORE_USERNAME = "username";
    public static final String COL_GAME_NAME = "game_name";
    public static final String COL_SCORE = "score";
    public static final String COL_DURATION = "duration_seconds";
    public static final String COL_CREATED_AT = "created_at";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " (" +
                COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_USERNAME + " TEXT UNIQUE NOT NULL, " +
                COL_PASSWORD + " TEXT NOT NULL, " +
                COL_DISPLAY_NAME + " TEXT, " +
                COL_STATUS + " TEXT DEFAULT 'Jugador', " +
                COL_PHOTO_PATH + " TEXT, " +
                COL_POINTS + " INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE " + TABLE_SCORES + " (" +
                COL_SCORE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_SCORE_USERNAME + " TEXT NOT NULL, " +
                COL_GAME_NAME + " TEXT NOT NULL, " +
                COL_SCORE + " INTEGER NOT NULL, " +
                COL_DURATION + " INTEGER DEFAULT 0, " +
                COL_CREATED_AT + " TEXT NOT NULL)");

        // Default users
        insertDefaultUser(db, "admin", "admin123", "Administrador", "Pro Gamer");
        insertDefaultUser(db, "player1", "pass1", "Jugador Uno", "Novato");
        insertDefaultUser(db, "player2", "pass2", "Jugador Dos", "Amateur");
    }

    private void insertDefaultUser(SQLiteDatabase db, String username, String password, String displayName, String status) {
        ContentValues cv = new ContentValues();
        cv.put(COL_USERNAME, username);
        cv.put(COL_PASSWORD, password);
        cv.put(COL_DISPLAY_NAME, displayName);
        cv.put(COL_STATUS, status);
        cv.put(COL_POINTS, 0);
        db.insert(TABLE_USERS, null, cv);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SCORES);
        onCreate(db);
    }

    // ---- Users ----

    public boolean insertUser(String username, String password, String displayName, String status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_USERNAME, username);
        cv.put(COL_PASSWORD, password);
        cv.put(COL_DISPLAY_NAME, displayName);
        cv.put(COL_STATUS, status);
        cv.put(COL_POINTS, 0);
        long result = db.insert(TABLE_USERS, null, cv);
        return result != -1;
    }

    public User getUser(String username, String password) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, null,
                COL_USERNAME + "=? AND " + COL_PASSWORD + "=?",
                new String[]{username, password}, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            User user = cursorToUser(cursor);
            cursor.close();
            return user;
        }
        return null;
    }

    public User getUserByUsername(String username) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, null,
                COL_USERNAME + "=?", new String[]{username}, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            User user = cursorToUser(cursor);
            cursor.close();
            return user;
        }
        return null;
    }

    public boolean updateUserPoints(String username, int points) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_POINTS, points);
        int rows = db.update(TABLE_USERS, cv, COL_USERNAME + "=?", new String[]{username});
        return rows > 0;
    }

    public boolean updateUserPhoto(String username, String photoPath) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_PHOTO_PATH, photoPath);
        int rows = db.update(TABLE_USERS, cv, COL_USERNAME + "=?", new String[]{username});
        return rows > 0;
    }

    public boolean updateDisplayName(String username, String displayName) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_DISPLAY_NAME, displayName);
        return db.update(TABLE_USERS, cv, COL_USERNAME + "=?", new String[]{username}) > 0;
    }

    public boolean updatePassword(String username, String newPassword) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_PASSWORD, newPassword);
        return db.update(TABLE_USERS, cv, COL_USERNAME + "=?", new String[]{username}) > 0;
    }

    public boolean updateStatus(String username, String status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_STATUS, status);
        return db.update(TABLE_USERS, cv, COL_USERNAME + "=?", new String[]{username}) > 0;
    }

    public boolean checkPassword(String username, String password) {
        return getUser(username, password) != null;
    }

    /**
     * Calcula el rango del usuario según su puntuación total de récords.
     * Rangos exigentes: requieren dominar varios juegos a alto nivel.
     */
    public static String calcRank(int totalPoints) {
        if (totalPoints >= 20000) return "👑 Leyenda";
        if (totalPoints >= 10000) return "💎 Maestro";
        if (totalPoints >= 5000)  return "🥇 Experto";
        if (totalPoints >= 2000)  return "🥈 Avanzado";
        if (totalPoints >= 800)   return "🥉 Amateur";
        if (totalPoints >= 200)   return "⚔️ Novato";
        return "🌱 Principiante";
    }

    private User cursorToUser(Cursor cursor) {
        User user = new User();
        user.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)));
        user.setUsername(cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)));
        user.setPassword(cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD)));
        user.setDisplayName(cursor.getString(cursor.getColumnIndexOrThrow(COL_DISPLAY_NAME)));
        user.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COL_STATUS)));
        user.setPhotoPath(cursor.getString(cursor.getColumnIndexOrThrow(COL_PHOTO_PATH)));
        user.setPoints(cursor.getInt(cursor.getColumnIndexOrThrow(COL_POINTS)));
        return user;
    }

    // ---- Scores ----

    public long insertScore(String username, String gameName, int score, int durationSeconds, String createdAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_SCORE_USERNAME, username);
        cv.put(COL_GAME_NAME, gameName);
        cv.put(COL_SCORE, score);
        cv.put(COL_DURATION, durationSeconds);
        cv.put(COL_CREATED_AT, createdAt);
        long id = db.insert(TABLE_SCORES, null, cv);

        // Recalcular puntos = suma de récords (MAX por juego) para este usuario
        recalcUserPoints(username);
        return id;
    }

    /** Recalcula los puntos de un usuario como la suma del récord de cada juego */
    public void recalcUserPoints(String username) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery(
            "SELECT SUM(max_score) FROM (" +
            "  SELECT MAX(" + COL_SCORE + ") AS max_score" +
            "  FROM " + TABLE_SCORES +
            "  WHERE " + COL_SCORE_USERNAME + " = ?" +
            "  GROUP BY " + COL_GAME_NAME +
            ")",
            new String[]{username});
        int total = 0;
        if (c != null && c.moveToFirst()) {
            total = c.getInt(0);
            c.close();
        }
        updateUserPoints(username, total);
    }

    public List<Score> getAllScores(String orderBy) {
        SQLiteDatabase db = getReadableDatabase();
        String order;
        switch (orderBy) {
            case "score": order = COL_SCORE + " DESC"; break;
            case "name": order = COL_SCORE_USERNAME + " ASC"; break;
            case "time": order = COL_CREATED_AT + " DESC"; break;
            default: order = COL_CREATED_AT + " DESC"; break;
        }
        Cursor cursor = db.query(TABLE_SCORES, null, null, null, null, null, order);
        return cursorToScoreList(cursor);
    }

    public List<Score> searchScoresByName(String name) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_SCORES, null,
                COL_SCORE_USERNAME + " LIKE ?",
                new String[]{"%" + name + "%"}, null, null, COL_CREATED_AT + " DESC");
        return cursorToScoreList(cursor);
    }

    public List<Score> searchScoresByValue(String operator, int value) {
        SQLiteDatabase db = getReadableDatabase();
        String whereClause;
        switch (operator) {
            case ">": whereClause = COL_SCORE + " > " + value; break;
            case "<": whereClause = COL_SCORE + " < " + value; break;
            default: whereClause = COL_SCORE + " = " + value; break;
        }
        Cursor cursor = db.query(TABLE_SCORES, null, whereClause, null, null, null, COL_SCORE + " DESC");
        return cursorToScoreList(cursor);
    }

    /** Devuelve el récord (máxima puntuación) de cada juego para el usuario dado */
    public List<Score> getBestScoresByUser(String username) {
        SQLiteDatabase db = getReadableDatabase();
        // Para cada game_name, obtener la fila con el score máximo del usuario
        String sql = "SELECT s.* FROM " + TABLE_SCORES + " s " +
                "INNER JOIN (" +
                "  SELECT " + COL_GAME_NAME + ", MAX(" + COL_SCORE + ") AS max_score " +
                "  FROM " + TABLE_SCORES +
                "  WHERE " + COL_SCORE_USERNAME + " = ? " +
                "  GROUP BY " + COL_GAME_NAME +
                ") best ON s." + COL_GAME_NAME + " = best." + COL_GAME_NAME +
                "  AND s." + COL_SCORE + " = best.max_score " +
                "  AND s." + COL_SCORE_USERNAME + " = ? " +
                "ORDER BY s." + COL_GAME_NAME + " ASC";
        Cursor cursor = db.rawQuery(sql, new String[]{username, username});
        return cursorToScoreList(cursor);
    }

    public boolean deleteScore(int scoreId) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.delete(TABLE_SCORES, COL_SCORE_ID + "=?", new String[]{String.valueOf(scoreId)});
        return rows > 0;
    }

    public void deleteAllScoresByUser(String username) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_SCORES, COL_SCORE_USERNAME + "=?", new String[]{username});
    }

    public Score getScoreById(int id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_SCORES, null,
                COL_SCORE_ID + "=?", new String[]{String.valueOf(id)}, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            Score score = cursorToScore(cursor);
            cursor.close();
            return score;
        }
        return null;
    }

    private List<Score> cursorToScoreList(Cursor cursor) {
        List<Score> list = new ArrayList<>();
        if (cursor != null) {
            while (cursor.moveToNext()) {
                list.add(cursorToScore(cursor));
            }
            cursor.close();
        }
        return list;
    }

    private Score cursorToScore(Cursor cursor) {
        Score score = new Score();
        score.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COL_SCORE_ID)));
        score.setUsername(cursor.getString(cursor.getColumnIndexOrThrow(COL_SCORE_USERNAME)));
        score.setGameName(cursor.getString(cursor.getColumnIndexOrThrow(COL_GAME_NAME)));
        score.setScore(cursor.getInt(cursor.getColumnIndexOrThrow(COL_SCORE)));
        score.setDurationSeconds(cursor.getInt(cursor.getColumnIndexOrThrow(COL_DURATION)));
        score.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(COL_CREATED_AT)));
        return score;
    }
}

