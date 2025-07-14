package org.example.flashcardsapp;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDateTime;

public class Flashcard {
    @Expose
    @SerializedName("CardID") private final StringProperty cardID;
    @Expose
    @SerializedName("Front") private StringProperty front;
    @Expose
    @SerializedName("Back") private StringProperty back;
    @Expose
    @SerializedName("DeckName") private StringProperty deckName;
    int reviewInterval;
    double stability;
    double difficulty;
    int repetitions;

    LocalDateTime nextReviewDate;

    public Flashcard(String cardID, String front, String back, int reviewInterval, int repetitions) {
        this.cardID = new SimpleStringProperty(cardID);
        this.front = new SimpleStringProperty(front);
        this.back = new SimpleStringProperty(back);
        this.reviewInterval = reviewInterval;
        this.stability = 2.5;
        this.difficulty = 1.0;
        this.repetitions = repetitions;
        this.nextReviewDate = LocalDateTime.now();
    }

    public Flashcard(String cardID, String front, String back, String deckName) {
        this.cardID = new SimpleStringProperty(cardID);
        this.front = new SimpleStringProperty(front);
        this.back = new SimpleStringProperty(back);
        this.deckName = new SimpleStringProperty(deckName);
        this.reviewInterval = 1;
        this.stability = 2.5;
        this.difficulty = 1.0;
        this.repetitions = 0;
        this.nextReviewDate = LocalDateTime.now();
    }

    public String getCardID() {
        return cardID.get();
    }

    public String getFront() {
        return front.get();
    }

    public StringProperty frontProperty() { return front; }

    public void setFront(String front) {
        this.front.set(front);
    }

    public String getBack() {
        return back.get();
    }

    public StringProperty backProperty() { return back; }

    public void setBack(String back) {
        this.back.set(back);
    }

    public String getDeckName() {
        return deckName.get();
    }

    public StringProperty deckNameProperty() { return deckName; }

    public int getReviewInterval() {
        return reviewInterval;
    }

    public int getRepetitions() {
        return repetitions;
    }

    public LocalDateTime getNextReviewDate() {
        return nextReviewDate;
    }

//    public void updateFlashcard(int recallQuality) {
//        double newStability = this.stability * (1 + 0.1 * (recallQuality - 3));
//        double newDifficulty = this.difficulty * (1 - 0.1 * (recallQuality - 3));
//
//        newStability = Math.max(1.0, newStability);
//        newDifficulty = Math.max(1.3, newDifficulty);
//
//        int newInterval = (int) (this.reviewInterval * newStability * 10 / this.difficulty);
//        System.out.println(newInterval + " Minutes added");
//
//        this.stability = newStability;
//        this.difficulty = newDifficulty;
//        this.reviewInterval = newInterval;
//        this.nextReviewDate = LocalDateTime.now().plusMinutes(newInterval);
//    }

    public void updateFlashcard(int recallQuality) {
        // Adjust Stability (Ease Factor)
        if (recallQuality >= 3) {
            this.stability = this.stability + (0.1 - (5 - recallQuality) * (0.08 + (5 - recallQuality) * 0.02));
        } else {
            // More granular stability decrease based on how badly it was forgotten
            if (recallQuality == 0) { // Repeat - big stability drop
                this.stability = this.stability - 0.30; // More aggressive
            } else if (recallQuality == 1) { // Hard - moderate stability drop
                this.stability = this.stability - 0.15; // Less aggressive than repeat
            }
            // Add a check for recallQuality 2 if you were using it
        }
        this.stability = Math.max(1.3, this.stability);

        // Adjust Repetition Count and Calculate New Interval
        int newInterval; // In minutes

        if (recallQuality < 3) { // i.e., 0 or 1 based on our mapping
            this.repetitions = 0; // Always reset repetitions for incorrect
            if (recallQuality == 0) { // Repeat
                newInterval = 1; // Show almost immediately
                System.out.println("Card marked as completely forgotten. Resetting repetitions to 0. Interval: 1 min.");
            } else { // recallQuality == 1 (Hard)
                newInterval = 5; // Show soon, but not immediately
                System.out.println("Card marked as hard. Resetting repetitions to 0. Interval: 5 mins.");
            }
        } else { // recallQuality >= 3 (Okay, Easy)
            this.repetitions++;

            if (this.repetitions == 1) {
                // Here's where you can start differentiating initial correct answers based on 'ease'
                if (recallQuality == 4) { // Easy on first pass
                    newInterval = 2 * 24 * 60; // Maybe 2 days instead of 1
                    System.out.println("First successful recall, easy. Interval set to 2 days.");
                } else { // recallQuality == 3 (Okay) on first pass
                    newInterval = 24 * 60; // 1 day
                    System.out.println("First successful recall, okay. Interval set to 1 day.");
                }
            } else if (this.repetitions == 2) {
                // Similarly, differentiate second pass
                if (recallQuality == 4) { // Easy on second pass
                    newInterval = (int) Math.round(10 * 24 * 60 * this.stability); // Use stability earlier, or a larger fixed interval
                    System.out.println("Second successful recall, easy. Interval set to " + (newInterval / (24.0*60)) + " days (using stability).");
                } else { // recallQuality == 3 (Okay) on second pass
                    newInterval = 6 * 24 * 60; // 6 days
                    System.out.println("Second successful recall, okay. Interval set to 6 days.");
                }
            } else { // this.repetitions > 2
                // This part is already fine, as 'stability' correctly reflects the nuance
                newInterval = (int) Math.round(this.reviewInterval * this.stability);
                System.out.println("Further successful recall. Interval increased exponentially.");
            }
        }

        // Update Flashcard Properties
        this.reviewInterval = newInterval;
        this.nextReviewDate = LocalDateTime.now().plusMinutes(newInterval);

        // Print current state for debugging
        System.out.println("------------------------------------");
        System.out.println("Recall Quality received: " + recallQuality + " (0=Repeat, 1=Hard, 3=Okay, 4=Easy)");
        System.out.println("New Stability (Ease Factor): " + String.format("%.2f", this.stability));
        System.out.println("Current Repetitions: " + this.repetitions);
        System.out.println("New Interval: " + newInterval + " minutes (" + String.format("%.2f", newInterval / (24.0 * 60)) + " days)");
        System.out.println("Next Review Date: " + this.nextReviewDate + " IST");
        System.out.println("------------------------------------");
    }
}