package com.example.juegomacia.activities;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.view.WindowCompat;

import com.example.juegomacia.R;

public class GamesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_games);

        Toolbar toolbar = findViewById(R.id.toolbar_games);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        CardView card2048 = findViewById(R.id.card_2048);
        CardView cardMemory = findViewById(R.id.card_memory);
        CardView cardSnake = findViewById(R.id.card_snake);

        card2048.setOnClickListener(v ->
                startActivity(new Intent(this, Game2048Activity.class)));

        cardMemory.setOnClickListener(v ->
                startActivity(new Intent(this, MemoryGameActivity.class)));

        cardSnake.setOnClickListener(v ->
                startActivity(new Intent(this, SnakeStartActivity.class)));
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

