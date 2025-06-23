package org.example.flashcardsapp;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.io.File;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class FlashcardViewModel {
    private final FlashcardDAO dao;
    private final ObservableList<Flashcard> observableCards; // This is the list the TableView binds to

    public FlashcardViewModel(FlashcardDAO dao) {
        this.dao = dao;
        // Initialize the observable list. FXCollections.observableArrayList() creates a list
        // that automatically notifies its listeners (like TableView) when it changes.
        this.observableCards = FXCollections.observableArrayList();
        loadAllCards();
    }

    // This method is exposed to the View for binding
    public ObservableList<Flashcard> getObservableCards() {
        return observableCards;
    }

    // Method to load/reload all cards from the database
    public void loadAllCards() {
        List<Flashcard> availableCards = dao.getAvailableCards(); // Get all cards from your DAO
        // Use setAll() to replace the entire content of the observable list.
        // This is efficient and triggers a single update event for the TableView.
        observableCards.setAll(availableCards);
    }

    protected void createNewCard(String front, String back, String deck) throws SQLException {
        dao.createCard(front, back, deck);
    }

    protected void createNewDeck(String name) throws SQLException {
        dao.createDeck(name);
    }

    protected String getTotalReviewableCards(String deckname) throws SQLException {
        return dao.getTotalReviewableCards(deckname);
    }

    protected void setReviewableCards(String cardId, LocalDateTime nextReviewDate, int reviewInterval, int repetitions) throws SQLException {
        dao.setReviewableCards(cardId, nextReviewDate, reviewInterval, repetitions);
    }

    protected void updateReviewStatus(String cardId) throws SQLException {
        dao.updateReviewableStatus(cardId);
    }

    protected List<Flashcard> getAvailableCards() {
        return dao.getAvailableCards();
    }

    protected void editCard(String front, String back, String deck, String cardid) throws SQLException {
        dao.editCard(front, back, deck, cardid);
        for (Flashcard card : observableCards) {
            if (card.getCardID().equals(cardid)) {
                // By calling set() on the StringProperty, the TableView (listening to this property)
                // will automatically update the cell.
                card.frontProperty().set(front);
                card.backProperty().set(back);
                card.deckNameProperty().set(deck);
                break;
            }
        }
    }

    protected void deleteCard(String cardId) throws SQLException {
        dao.deleteCard(cardId);
        observableCards.removeIf(card -> card.getCardID().equals(cardId));
    }

    protected void deleteDeck(String deckname) throws SQLException {
        dao.deleteDeck(deckname);
    }

    protected List<Flashcard> getReviewableCardInfo(String deckname) throws SQLException {
        return dao.getReviewableCardInfo(deckname);
    }

    protected List<String> getDeckList() {
        return dao.getDeckList();
    }

    protected void exportToCSV(String deck, File file) throws SQLException {
        dao.exportToCSV(deck, file);
    }

    protected void importFromCSV(File file) throws SQLException {
        dao.importFromCSV(file);
    }

    protected void exportToJSON(String deck, File file) throws SQLException {
        dao.exportToJSON(deck, file);
    }

    protected void importFromJSON(File file) throws SQLException {
        dao.importFromJSON(file);
    }
}