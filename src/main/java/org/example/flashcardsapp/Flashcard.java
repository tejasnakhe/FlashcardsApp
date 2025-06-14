package org.example.flashcardsapp;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.time.LocalDate;

public class Flashcard {
    private final String cardID;
    @Expose
    @SerializedName("Front") private String front;
    @Expose
    @SerializedName("Back") private String back;
    @Expose
    @SerializedName("DeckName") private String deckName;
    int lastReviewInterval;
    double stability;
    double difficulty;

    LocalDate nextReviewDate;

    public Flashcard(String cardID, String front, String back) {
        this.cardID = cardID;
        this.front = front;
        this.back = back;
        this.lastReviewInterval = 1;
        this.stability = 2.5;
        this.difficulty = 2.5;
        this.nextReviewDate = LocalDate.now();
    }

    public Flashcard(String cardID, String front, String back, String deckName) {
        this.cardID = cardID;
        this.front = front;
        this.back = back;
        this.deckName = deckName;
        this.lastReviewInterval = 1;
        this.stability = 2.5;
        this.difficulty = 2.5;
        this.nextReviewDate = LocalDate.now();
    }

    public String getCardID() {
        return cardID;
    }

    public String getFront() {
        return front;
    }

    public void setFront(String front) {
        this.front = front;
    }

    public String getBack() {
        return back;
    }

    public void setBack(String back) {
        this.back = back;
    }

    public String getDeckName() {
        return deckName;
    }

    public void setDeckName(String deckName) {
        this.deckName = deckName;
    }

    public static void updateFlashcard(Flashcard card, int recallQuality) {
        double newStability = card.stability * (1 + 0.1 * (recallQuality - 3));
        double newDifficulty = card.difficulty * (1 - 0.1 * (recallQuality - 3));

        newStability = Math.max(1.0, newStability);
        newDifficulty = Math.max(1.3, newDifficulty);

        int newInterval = (int) (card.lastReviewInterval * newStability);

        card.stability = newStability;
        card.difficulty = newDifficulty;
        card.lastReviewInterval = newInterval;
        card.nextReviewDate = LocalDate.now().plusDays(newInterval);
    }
}
