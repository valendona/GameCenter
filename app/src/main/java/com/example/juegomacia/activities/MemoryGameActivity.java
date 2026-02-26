package com.example.juegomacia.activities;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.juegomacia.R;
import com.example.juegomacia.database.DatabaseHelper;
import com.example.juegomacia.games.MemoryAdapter;
import com.example.juegomacia.games.MemoryCard;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MemoryGameActivity extends AppCompatActivity {

    // Pool de símbolos: suficientes para la dificultad máxima (8×8 = 32 pares)
    private static final String[] ALL_SYMBOLS = {
        "🍎","🍌","🍇","🍓","🍒","🍋","🍊","🍑",
        "🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼",
        "🎸","🎹","🎺","🎻","🥁","🎷","🪗","🎤",
        "🚀","🛸","🌍","🌙","⭐","🔥","💎","🏆"
    };

    // Configuración por dificultad: columnas, pares totales y multiplicador de puntos
    private static final int[] COLS_BY_DIFF   = {4, 6, 8};
    private static final int[] PAIRS_BY_DIFF  = {8, 18, 32};
    private static final int[] SCORE_MULT     = {1, 2, 4};   // ×1, ×2, ×4
    private static final String[] DIFF_NAMES  = {"🟢 Fácil", "🟡 Medio", "🔴 Difícil"};

    private int currentDiff = 0; // 0=fácil, 1=medio, 2=difícil

    private List<MemoryCard> cards;
    private MemoryAdapter adapter;
    private RecyclerView rv;
    private int firstFlipped = -1;
    private int matchesFound = 0;
    private int totalPairs = 0;
    private int attempts = 0;
    private boolean canFlip = true;
    private int elapsedSeconds = 0;
    private boolean timerRunning = false;
    private boolean timerScheduled = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView tvTimer, tvAttempts, tvDifficulty;
    private DatabaseHelper db;
    private String currentUsername;

    // Runnable del temporizador: tick cada segundo, igual que en Game2048Activity
    private final Runnable timerRunnable = new Runnable() {
        @Override public void run() {
            timerScheduled = false;
            if (timerRunning) {
                elapsedSeconds++;
                int m = elapsedSeconds / 60, s = elapsedSeconds % 60;
                tvTimer.setText(String.format(Locale.getDefault(), "⏱ %02d:%02d", m, s));
                timerScheduled = true;
                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_memory_game);

        db = DatabaseHelper.getInstance(this);
        currentUsername = getSharedPreferences("session", MODE_PRIVATE).getString("username", "");

        tvTimer      = findViewById(R.id.tv_memory_timer);
        tvAttempts   = findViewById(R.id.tv_memory_attempts);
        tvDifficulty = findViewById(R.id.tv_memory_difficulty);
        Button btnRestart = findViewById(R.id.btn_memory_restart);
        Button btnEasy    = findViewById(R.id.btn_easy);
        Button btnMedium  = findViewById(R.id.btn_medium);
        Button btnHard    = findViewById(R.id.btn_hard);
        rv = findViewById(R.id.rv_memory);

        btnRestart.setOnClickListener(v -> startNewGame());
        btnEasy.setOnClickListener(v   -> { currentDiff = 0; startNewGame(); });
        btnMedium.setOnClickListener(v -> { currentDiff = 1; startNewGame(); });
        btnHard.setOnClickListener(v   -> { currentDiff = 2; startNewGame(); });

        startNewGame();
    }

    private void startNewGame() {
        timerRunning = false;
        handler.removeCallbacks(timerRunnable);
        timerScheduled = false;

        int cols  = COLS_BY_DIFF[currentDiff];
        int pairs = PAIRS_BY_DIFF[currentDiff];
        totalPairs = pairs;

        matchesFound = 0; attempts = 0; firstFlipped = -1; canFlip = true; elapsedSeconds = 0;
        tvTimer.setText("⏱ 00:00");
        tvAttempts.setText("Intentos: 0");
        tvDifficulty.setText(DIFF_NAMES[currentDiff] + " · ×" + SCORE_MULT[currentDiff] + " puntos");

        // Configurar columnas y tamaño de celda dinámico
        rv.setLayoutManager(new GridLayoutManager(this, cols));

        // Calcular el tamaño de carta en píxeles para que quepan todas en pantalla
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        int screenPx  = dm.widthPixels;
        int totalPad  = (int)(16 * dm.density);  // padding lateral del RecyclerView
        int gapPx     = (int)(4  * dm.density);  // espacio entre cartas
        int available = screenPx - totalPad - gapPx * cols;
        int cardPx    = available / cols;
        // Limitar tamaño máximo por dificultad para que quepan verticalmente
        int maxDp = cols <= 4 ? 80 : (cols <= 6 ? 60 : 44);
        int maxPx = (int)(maxDp * dm.density);
        cardPx = Math.min(cardPx, maxPx);

        // Crear cartas
        cards = new ArrayList<>();
        List<String> pool = new ArrayList<>();
        for (int i = 0; i < pairs; i++) {
            pool.add(ALL_SYMBOLS[i % ALL_SYMBOLS.length]);
            pool.add(ALL_SYMBOLS[i % ALL_SYMBOLS.length]);
        }
        Collections.shuffle(pool);
        for (int i = 0; i < pool.size(); i++) cards.add(new MemoryCard(i, pool.get(i)));

        adapter = new MemoryAdapter(this, cards, cardPx);
        rv.setAdapter(adapter);
        adapter.setOnCardClickListener(this::onCardClicked);

        timerRunning = true; timerScheduled = true;
        handler.postDelayed(timerRunnable, 1000);
    }

    private void onCardClicked(int position) {
        if (!canFlip) return;
        if (position < 0 || position >= cards.size()) return;
        MemoryCard card = cards.get(position);
        if (card.isFlipped() || card.isMatched()) return;

        card.setFlipped(true);
        adapter.notifyItemChanged(position);

        if (firstFlipped == -1) {
            // Primera carta del par: guardar posición y esperar la segunda
            firstFlipped = position;
        } else {
            // Segunda carta: comparar con la primera tras un breve delay
            int first = firstFlipped;
            int second = position;
            firstFlipped = -1;
            attempts++;
            tvAttempts.setText("Intentos: " + attempts);
            canFlip = false; // bloquear mientras se comprueba el par
            handler.postDelayed(() -> { checkMatch(first, second); canFlip = true; }, 900);
        }
    }

    private void checkMatch(int pos1, int pos2) {
        if (pos1 < 0 || pos1 >= cards.size() || pos2 < 0 || pos2 >= cards.size()) return;
        MemoryCard c1 = cards.get(pos1);
        MemoryCard c2 = cards.get(pos2);
        if (c1.getSymbol().equals(c2.getSymbol())) {
            // Par encontrado: marcar como emparejadas
            c1.setMatched(true); c2.setMatched(true);
            matchesFound++;
            adapter.notifyItemChanged(pos1);
            adapter.notifyItemChanged(pos2);
            if (matchesFound == totalPairs) {
                // Todos los pares encontrados: detener timer y mostrar resultado
                timerRunning = false;
                handler.removeCallbacks(timerRunnable);
                showWinDialog();
            }
        } else {
            // No coinciden: voltear de nuevo boca abajo
            c1.setFlipped(false); c2.setFlipped(false);
            adapter.notifyItemChanged(pos1);
            adapter.notifyItemChanged(pos2);
        }
    }

    private void showWinDialog() {
        if (isFinishing() || isDestroyed()) return;
        // Fórmula: (pares × 100 − intentos×5 − tiempo/2) × multiplicador de dificultad
        int baseScore = totalPairs * 100;
        int penalty = attempts * 5 + elapsedSeconds / 2;
        int score = Math.max(0, (baseScore - penalty) * SCORE_MULT[currentDiff]);

        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        db.insertScore(currentUsername, "Memoria", score, elapsedSeconds, date);

        int m = elapsedSeconds / 60, s = elapsedSeconds % 60;
        new AlertDialog.Builder(this, R.style.DarkAlertDialog)
            .setTitle("¡Ganaste!")
            .setMessage(String.format(Locale.getDefault(),
                "%s\nPares: %d\nIntentos: %d\nTiempo: %02d:%02d\n\nPuntuación: %d",
                DIFF_NAMES[currentDiff], totalPairs, attempts, m, s, score))
            .setPositiveButton("Volver al menú", (d, w) -> finish())
            .setNegativeButton("Jugar de nuevo", (d, w) -> startNewGame())
            .setCancelable(false)
            .show();
    }

    @Override protected void onPause() {
        super.onPause();
        timerRunning = false;
        handler.removeCallbacks(timerRunnable);
        timerScheduled = false;
    }

    @Override protected void onResume() {
        super.onResume();
        if (matchesFound < totalPairs && !timerScheduled) {
            timerRunning = true; timerScheduled = true;
            handler.postDelayed(timerRunnable, 1000);
        }
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        timerRunning = false;
        handler.removeCallbacks(timerRunnable);
    }
}

