package com.example.juegomacia.games;

/**
 * Modelo de una carta del juego de Memoria.
 * Cada carta tiene un id único, un símbolo (emoji) y dos flags de estado:
 * - flipped: la carta está boca arriba (visible para el jugador)
 * - matched: la carta ya ha sido emparejada correctamente
 */
public class MemoryCard {
    private int id;
    private String symbol;
    private boolean flipped; // true = boca arriba
    private boolean matched; // true = ya emparejada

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
