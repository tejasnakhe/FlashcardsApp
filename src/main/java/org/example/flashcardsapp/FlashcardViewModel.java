package org.example.flashcardsapp;

import java.io.File;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class FlashcardViewModel {
    private final FlashcardDAO dao;

    public FlashcardViewModel(FlashcardDAO dao) {
        this.dao = dao;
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

    protected void setReviewableCards(String cardId, LocalDateTime nextReviewDate) throws SQLException {
        dao.setReviewableCards(cardId, nextReviewDate);
    }

    protected void updateReviewStatus(String cardId) throws SQLException {
        dao.updateReviewableStatus(cardId);
    }

    protected List<Flashcard> getAvailableCards() {
        return dao.getAvailableCards();
    }

    protected void editCard(String front, String back, String deck, String cardid) throws SQLException {
        dao.editCard(front, back, deck, cardid);
    }

    protected void deleteCard(String cardid) throws SQLException {
        dao.deleteCard(cardid);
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

    protected void resetReviewStatus(Boolean toggle, String deckname) throws SQLException {
        dao.resetReviewStatus(toggle, deckname);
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