package com.example.juegomacia.games;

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

public class MemoryAdapter extends RecyclerView.Adapter<MemoryAdapter.CardViewHolder> {

    public interface OnCardClickListener {
        void onCardClick(int position);
    }

    private final List<MemoryCard> cards;
    private final Context context;
    private OnCardClickListener listener;
    private final int cardSizePx;

    public MemoryAdapter(Context context, List<MemoryCard> cards) {
        this(context, cards, (int)(72 * context.getResources().getDisplayMetrics().density));
    }

    public MemoryAdapter(Context context, List<MemoryCard> cards, int cardSizePx) {
        this.context = context;
        this.cards = cards;
        this.cardSizePx = cardSizePx;
    }

    public void setOnCardClickListener(OnCardClickListener l) { this.listener = l; }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_memory_card, parent, false);
        // Aplicar tamaño dinámico
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        lp.width  = cardSizePx;
        lp.height = cardSizePx;
        v.setLayoutParams(lp);
        return new CardViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        MemoryCard card = cards.get(position);
        float density = context.getResources().getDisplayMetrics().density;
        float cardDp  = cardSizePx / density;
        float symbolSp  = Math.max(10f, cardDp * 0.40f);
        float questionSp = Math.max(10f, cardDp * 0.35f);

        if (card.isFlipped() || card.isMatched()) {
            holder.tvSymbol.setText(card.getSymbol());
            holder.tvSymbol.setTextSize(symbolSp);
            holder.cardView.setCardBackgroundColor(card.isMatched() ?
                    context.getResources().getColor(android.R.color.holo_green_light, null) :
                    context.getResources().getColor(android.R.color.white, null));
        } else {
            holder.tvSymbol.setText("?");
            holder.tvSymbol.setTextSize(questionSp);
            holder.cardView.setCardBackgroundColor(context.getResources().getColor(android.R.color.holo_blue_dark, null));
        }

        if (card.isMatched()) {
            holder.cardView.setOnClickListener(null);
        } else {
            holder.cardView.setOnClickListener(v -> {
                if (listener != null) listener.onCardClick(holder.getAdapterPosition());
            });
        }
    }

    @Override
    public int getItemCount() { return cards.size(); }

    static class CardViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        TextView tvSymbol;
        CardViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.card_memory);
            tvSymbol = itemView.findViewById(R.id.tv_card_symbol);
        }
    }
}

