package org.example.flashcardsapp;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class FlashcardViewModel {
    private FlashcardDAO flashcardDAO;
    private ObservableList<Flashcard> flashcards;

    public FlashcardViewModel(FlashcardDAO dao) {
        this.flashcardDAO = dao;
        this.flashcards = FXCollections.observableArrayList(dao.getAllFlashcards());
    }

    public ObservableList<Flashcard> getFlashcards() {
        return flashcards;
    }
}