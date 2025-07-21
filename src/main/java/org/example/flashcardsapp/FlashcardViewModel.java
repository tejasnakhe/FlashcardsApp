package org.example.flashcardsapp;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.io.File;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class FlashcardViewModel {
    private final FlashcardDAO dao;
    private final ObservableList<Flashcard> availableCards; // This is the list the TableView binds to
    private final ObservableList<String> deckList;

    public FlashcardViewModel(FlashcardDAO dao) {
        this.dao = dao;
        // Initialize the observable list. FXCollections.observableArrayList() creates a list
        // that automatically notifies its listeners (like TableView) when it changes.
        this.availableCards = FXCollections.observableArrayList();
        this.deckList = FXCollections.observableArrayList();
        try {
            loadAllCards();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        loadAllDecks();
    }

    // This method is exposed to the View for binding
    public ObservableList<Flashcard> getAvailableCards() {
        return availableCards;
    }

    public ObservableList<Flashcard> getCardsByDeck(String deckName) throws SQLException {
        List<Flashcard> deckCards = dao.getCardsByDeck(deckName); // Get cards from a specific deck

        this.availableCards.setAll(deckCards);
        return availableCards;
    }

    public ObservableList<String> getDeckList() {
        return deckList;
    }

    public void loadAllCards() throws SQLException {
        List<Flashcard> availableCards = dao.getCardsByDeck("All"); // Get all cards from your DAO
        // Use setAll() to replace the entire content of the observable list.
        // This is efficient and triggers a single update event for the TableView.
        this.availableCards.setAll(availableCards);
    }

    public void loadAllDecks() {
        List<String> availableDecks = dao.getDeckList();
        this.deckList.setAll(availableDecks);
    }

    protected void createNewCard(String front, String back, String deck) throws SQLException {
        String id = "CD" + UUID.randomUUID().toString().replace("-", "");
        dao.createCard(id, front, back, deck);
        availableCards.add(new Flashcard(id, front, back, deck));
    }

    protected void createNewDeck(String deckName, String deckDescription) throws SQLException {
        dao.createDeck(deckName, deckDescription);
        deckList.add(deckName);
    }

    protected String getTotalCardsByDeck(String deckName) throws SQLException {
        return dao.getTotalCardsByDeck(deckName);
    }

    protected String getTotalReviewableCards(String deckName) throws SQLException {
        return dao.getTotalReviewableCards(deckName);
    }

    protected void setReviewableCards(String cardId, LocalDateTime nextReviewDate, int reviewInterval, int repetitions) throws SQLException {
        dao.setReviewableCards(cardId, nextReviewDate, reviewInterval, repetitions);
    }

    protected void updateReviewStatus(String cardId) throws SQLException {
        dao.updateReviewableStatus(cardId);
    }

    protected void editCard(String front, String back, String deck, String cardId) throws SQLException {
        dao.editCard(front, back, deck, cardId);
        for (Flashcard card : availableCards) {
            if (card.getCardID().equals(cardId)) {
                // By calling set() on the StringProperty, the TableView (listening to this property)
                // will automatically update the cell.
                card.frontProperty().set(front);
                card.backProperty().set(back);
                card.deckNameProperty().set(deck);
                break;
            }
        }
    }

    protected void editDeck(String oldName, String newName, String newDescription) throws SQLException {
        dao.editDeck(oldName, newName, newDescription);
        for (Flashcard card : availableCards) {
            if (card.getDeckName().equals(oldName)) {
                card.deckNameProperty().set(newName);
            }
        }
    }

    protected void deleteCard(String cardId) throws SQLException {
        dao.deleteCard(cardId);
        availableCards.removeIf(card -> card.getCardID().equals(cardId));
    }

    protected void deleteDeck(String deckName) throws SQLException {
        dao.deleteDeck(deckName);
        deckList.remove(deckName);
    }

    protected List<Flashcard> getReviewableCardInfo(String deckName) throws SQLException {
        return dao.getReviewableCardInfo(deckName);
    }

    protected void exportToCSV(String deckName, File file) throws SQLException {
        dao.exportToCSV(deckName, file);
    }

    protected void importFromCSV(File file) throws SQLException {
        String deckName = dao.importFromCSV(file);
        if (!(deckName == null) && !(deckList.contains(deckName))) deckList.addFirst(deckName);
        loadAllCards();
    }

    protected void exportToJSON(String deckName, File file) throws SQLException {
        dao.exportToJSON(deckName, file);
    }

    protected void importFromJSON(File file) throws SQLException {
        String deckName = dao.importFromJSON(file);
        if (!(deckName == null) && !(deckList.contains(deckName))) deckList.addFirst(deckName);
        loadAllCards();
    }
}