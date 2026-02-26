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

/**
 * Helper de SQLite que gestiona las dos tablas de la app: "users" y "scores".
 * Sigue el patrón Singleton para que toda la app comparta la misma instancia.
 *
 * Tabla "users":  credenciales, nombre visible, foto y puntos totales.
 * Tabla "scores": historial de partidas (juego, puntos, duración, fecha).
 *
 * Los puntos totales de un usuario se calculan como la suma del récord de cada juego
 * y se recalculan automáticamente cada vez que se inserta una nueva puntuación.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME    = "gamecenter.db";
    private static final int    DB_VERSION = 2;

    public static final String TABLE_USERS         = "users";
    public static final String COL_USER_ID         = "id";
    public static final String COL_USERNAME        = "username";
    public static final String COL_PASSWORD        = "password";
    public static final String COL_DISPLAY_NAME    = "display_name";
    public static final String COL_PHOTO_PATH      = "photo_path";
    public static final String COL_POINTS          = "points";

    public static final String TABLE_SCORES        = "scores";
    public static final String COL_SCORE_ID        = "id";
    public static final String COL_SCORE_USERNAME  = "username";
    public static final String COL_GAME_NAME       = "game_name";
    public static final String COL_SCORE           = "score";
    public static final String COL_DURATION        = "duration_seconds";
    public static final String COL_CREATED_AT      = "created_at";

    private static DatabaseHelper instance;

    /** Devuelve la instancia única; la crea si aún no existe. */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) instance = new DatabaseHelper(context.getApplicationContext());
        return instance;
    }

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Crear tabla de usuarios con campo UNIQUE en username
        db.execSQL("CREATE TABLE " + TABLE_USERS + " (" +
                COL_USER_ID       + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_USERNAME      + " TEXT UNIQUE NOT NULL, " +
                COL_PASSWORD      + " TEXT NOT NULL, " +
                COL_DISPLAY_NAME  + " TEXT, " +
                COL_PHOTO_PATH    + " TEXT, " +
                COL_POINTS        + " INTEGER DEFAULT 0)");

        // Crear tabla de puntuaciones
        db.execSQL("CREATE TABLE " + TABLE_SCORES + " (" +
                COL_SCORE_ID       + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_SCORE_USERNAME + " TEXT NOT NULL, " +
                COL_GAME_NAME      + " TEXT NOT NULL, " +
                COL_SCORE          + " INTEGER NOT NULL, " +
                COL_DURATION       + " INTEGER DEFAULT 0, " +
                COL_CREATED_AT     + " TEXT NOT NULL)");

        // Insertar usuario de ejemplo para pruebas
        insertDefaultUser(db, "admin",   "admin123", "Administrador");

    }

    private void insertDefaultUser(SQLiteDatabase db, String username, String password,
                                   String displayName) {
        ContentValues cv = new ContentValues();
        cv.put(COL_USERNAME,     username);
        cv.put(COL_PASSWORD,     password);
        cv.put(COL_DISPLAY_NAME, displayName);
        cv.put(COL_POINTS,       0);
        db.insert(TABLE_USERS, null, cv);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SCORES);
        onCreate(db);
    }

    public boolean insertUser(String username, String password, String displayName) {
        ContentValues cv = new ContentValues();
        cv.put(COL_USERNAME,     username);
        cv.put(COL_PASSWORD,     password);
        cv.put(COL_DISPLAY_NAME, displayName);
        cv.put(COL_POINTS,       0);
        return getWritableDatabase().insert(TABLE_USERS, null, cv) != -1;
    }

    public User getUser(String username, String password) {
        Cursor cursor = getReadableDatabase().query(TABLE_USERS, null,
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
        Cursor cursor = getReadableDatabase().query(TABLE_USERS, null,
                COL_USERNAME + "=?", new String[]{username}, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            User user = cursorToUser(cursor);
            cursor.close();
            return user;
        }
        return null;
    }

    public boolean updateUserPoints(String username, int points) {
        ContentValues cv = new ContentValues();
        cv.put(COL_POINTS, points);
        return getWritableDatabase().update(TABLE_USERS, cv, COL_USERNAME + "=?",
                new String[]{username}) > 0;
    }

    public boolean updateUserPhoto(String username, String photoPath) {
        ContentValues cv = new ContentValues();
        cv.put(COL_PHOTO_PATH, photoPath);
        return getWritableDatabase().update(TABLE_USERS, cv, COL_USERNAME + "=?",
                new String[]{username}) > 0;
    }

    public boolean updateDisplayName(String username, String displayName) {
        ContentValues cv = new ContentValues();
        cv.put(COL_DISPLAY_NAME, displayName);
        return getWritableDatabase().update(TABLE_USERS, cv, COL_USERNAME + "=?",
                new String[]{username}) > 0;
    }

    public boolean updatePassword(String username, String newPassword) {
        ContentValues cv = new ContentValues();
        cv.put(COL_PASSWORD, newPassword);
        return getWritableDatabase().update(TABLE_USERS, cv, COL_USERNAME + "=?",
                new String[]{username}) > 0;
    }

    public boolean checkPassword(String username, String password) {
        return getUser(username, password) != null;
    }

    /**
     * Devuelve el rango correspondiente a una puntuación total.
     * Los umbrales son: 200, 800, 2000, 5000, 10000, 20000.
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

    /**
     * Inserta una puntuación y recalcula los puntos totales del usuario.
     * @return el id de la fila insertada, o -1 si falló.
     */
    public long insertScore(String username, String gameName, int score,
                            int durationSeconds, String createdAt) {
        ContentValues cv = new ContentValues();
        cv.put(COL_SCORE_USERNAME, username);
        cv.put(COL_GAME_NAME,      gameName);
        cv.put(COL_SCORE,          score);
        cv.put(COL_DURATION,       durationSeconds);
        cv.put(COL_CREATED_AT,     createdAt);
        long id = getWritableDatabase().insert(TABLE_SCORES, null, cv);
        recalcUserPoints(username);
        return id;
    }

    /**
     * Recalcula y actualiza los puntos totales del usuario en la tabla "users".
     * Los puntos = suma del MAX de puntuación de cada juego distinto.
     */
    public void recalcUserPoints(String username) {
        Cursor c = getWritableDatabase().rawQuery(
            "SELECT SUM(max_score) FROM (" +
            "  SELECT MAX(" + COL_SCORE + ") AS max_score" +
            "  FROM " + TABLE_SCORES +
            "  WHERE " + COL_SCORE_USERNAME + " = ?" +
            "  GROUP BY " + COL_GAME_NAME + ")",
            new String[]{username});
        int total = 0;
        if (c != null && c.moveToFirst()) { total = c.getInt(0); c.close(); }
        updateUserPoints(username, total);
    }

    public List<Score> getAllScores(String orderBy) {
        String order;
        switch (orderBy) {
            case "score": order = COL_SCORE + " DESC"; break;
            case "name":  order = COL_SCORE_USERNAME + " ASC"; break;
            default:      order = COL_CREATED_AT + " DESC"; break;
        }
        return cursorToScoreList(getReadableDatabase().query(
                TABLE_SCORES, null, null, null, null, null, order));
    }

    public List<Score> searchScoresByName(String name) {
        return cursorToScoreList(getReadableDatabase().query(TABLE_SCORES, null,
                COL_SCORE_USERNAME + " LIKE ?",
                new String[]{"%" + name + "%"}, null, null, COL_CREATED_AT + " DESC"));
    }

    public List<Score> searchScoresByValue(String operator, int value) {
        String where;
        switch (operator) {
            case ">": where = COL_SCORE + " > " + value; break;
            case "<": where = COL_SCORE + " < " + value; break;
            default:  where = COL_SCORE + " = " + value; break;
        }
        return cursorToScoreList(getReadableDatabase().query(
                TABLE_SCORES, null, where, null, null, null, COL_SCORE + " DESC"));
    }

    /**
     * Devuelve el mejor resultado (MAX score) de cada juego para un usuario.
     * Usado en ScoresActivity y MainMenuActivity para mostrar récords y puntos totales.
     */
    public List<Score> getBestScoresByUser(String username) {
        String sql = "SELECT s.* FROM " + TABLE_SCORES + " s " +
                "INNER JOIN (" +
                "  SELECT " + COL_GAME_NAME + ", MAX(" + COL_SCORE + ") AS max_score " +
                "  FROM " + TABLE_SCORES + " WHERE " + COL_SCORE_USERNAME + " = ? " +
                "  GROUP BY " + COL_GAME_NAME +
                ") best ON s." + COL_GAME_NAME + " = best." + COL_GAME_NAME +
                "  AND s." + COL_SCORE + " = best.max_score " +
                "  AND s." + COL_SCORE_USERNAME + " = ? " +
                "ORDER BY s." + COL_GAME_NAME + " ASC";
        return cursorToScoreList(getReadableDatabase().rawQuery(sql, new String[]{username, username}));
    }

    public boolean deleteScore(int scoreId) {
        return getWritableDatabase().delete(TABLE_SCORES, COL_SCORE_ID + "=?",
                new String[]{String.valueOf(scoreId)}) > 0;
    }

    public void deleteAllScoresByUser(String username) {
        getWritableDatabase().delete(TABLE_SCORES, COL_SCORE_USERNAME + "=?",
                new String[]{username});
    }

    public Score getScoreById(int id) {
        Cursor cursor = getReadableDatabase().query(TABLE_SCORES, null,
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
            while (cursor.moveToNext()) list.add(cursorToScore(cursor));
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

    private User cursorToUser(Cursor cursor) {
        User user = new User();
        user.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)));
        user.setUsername(cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)));
        user.setPassword(cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD)));
        user.setDisplayName(cursor.getString(cursor.getColumnIndexOrThrow(COL_DISPLAY_NAME)));
        user.setPhotoPath(cursor.getString(cursor.getColumnIndexOrThrow(COL_PHOTO_PATH)));
        user.setPoints(cursor.getInt(cursor.getColumnIndexOrThrow(COL_POINTS)));
        return user;
    }
}
