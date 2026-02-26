package com.example.juegomacia.games;

public class MemoryCard {
    private int id;
    private String symbol;
    private boolean flipped;
    private boolean matched;

    public MemoryCard(int id, String symbol) {
        this.id = id;
        this.symbol = symbol;
        this.flipped = false;
        this.matched = false;
    }

    public int getId() { return id; }
    public String getSymbol() { return symbol; }
    public boolean isFlipped() { return flipped; }
    public void setFlipped(boolean flipped) { this.flipped = flipped; }
    public boolean isMatched() { return matched; }
    public void setMatched(boolean matched) { this.matched = matched; }
}

