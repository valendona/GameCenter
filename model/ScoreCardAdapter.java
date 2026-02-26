package com.example.juegomacia.model;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.juegomacia.R;

import java.util.List;
import java.util.Locale;

public class ScoreCardAdapter extends RecyclerView.Adapter<ScoreCardAdapter.ScoreViewHolder> {

    public interface OnScoreClickListener {
        void onScoreClick(Score score);
    }

    private List<Score> scores;
    private final Context context;
    private OnScoreClickListener listener;

    public ScoreCardAdapter(Context context, List<Score> scores) {
        this.context = context;
        this.scores = scores;
    }

    public void setOnScoreClickListener(OnScoreClickListener listener) {
        this.listener = listener;
    }

    public void updateData(List<Score> newScores) {
        this.scores = newScores;
        notifyDataSetChanged();
    }

    public Score getScoreAt(int position) {
        return scores.get(position);
    }

    public void removeAt(int position) {
        scores.remove(position);
        notifyItemRemoved(position);
    }

    @NonNull
    @Override
    public ScoreViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_score_card, parent, false);
        return new ScoreViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ScoreViewHolder holder, int position) {
        Score score = scores.get(position);
        holder.tvUsername.setText(score.getUsername());
        holder.tvGame.setText(score.getGameName());
        holder.tvScore.setText("Puntos: " + score.getScore());
        holder.tvDate.setText(score.getCreatedAt());
        int mins = score.getDurationSeconds() / 60;
        int secs = score.getDurationSeconds() % 60;
        holder.tvDuration.setText(String.format(Locale.getDefault(), "Tiempo: %02d:%02d", mins, secs));
        holder.cardView.setOnClickListener(v -> {
            if (listener != null) listener.onScoreClick(score);
        });
    }

    @Override
    public int getItemCount() {
        return scores.size();
    }

    static class ScoreViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        TextView tvUsername, tvGame, tvScore, tvDate, tvDuration;

        ScoreViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.card_score);
            tvUsername = itemView.findViewById(R.id.tv_score_username);
            tvGame = itemView.findViewById(R.id.tv_score_game);
            tvScore = itemView.findViewById(R.id.tv_score_value);
            tvDate = itemView.findViewById(R.id.tv_score_date);
            tvDuration = itemView.findViewById(R.id.tv_score_duration);
        }
    }
}



