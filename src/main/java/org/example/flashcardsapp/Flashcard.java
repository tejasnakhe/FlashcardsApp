package org.example.flashcardsapp;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.time.LocalDateTime;

public class Flashcard {
    private final String cardID;
    @Expose
    @SerializedName("Front") private String front;
    @Expose
    @SerializedName("Back") private String back;
    @Expose
    @SerializedName("DeckName") private String deckName;
    int reviewInterval;
    double stability;
    double difficulty;

    LocalDateTime nextReviewDate;

    public Flashcard(String cardID, String front, String back) {
        this.cardID = cardID;
        this.front = front;
        this.back = back;
        this.reviewInterval = 1;
        this.stability = 2.5;
        this.difficulty = 2.5;
        this.nextReviewDate = LocalDateTime.now();
    }

    public Flashcard(String cardID, String front, String back, String deckName) {
        this.cardID = cardID;
        this.front = front;
        this.back = back;
        this.deckName = deckName;
        this.reviewInterval = 1;
        this.stability = 2.5;
        this.difficulty = 2.5;
        this.nextReviewDate = LocalDateTime.now();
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

    public int getLastReviewInterval() {
        return reviewInterval;
    }

    public LocalDateTime getNextReviewDate() {
        return nextReviewDate;
    }

    public void updateFlashcard(int recallQuality) {
        double newStability = this.stability * (1 + 0.1 * (recallQuality - 3));
        double newDifficulty = this.difficulty * (1 - 0.1 * (recallQuality - 3));

        newStability = Math.max(1.0, newStability);
        newDifficulty = Math.max(1.3, newDifficulty);

        int newInterval = (int) (this.reviewInterval * newStability * 5);

        this.stability = newStability;
        this.difficulty = newDifficulty;
        this.reviewInterval = newInterval;
        this.nextReviewDate = LocalDateTime.now().plusMinutes(newInterval);
    }
}