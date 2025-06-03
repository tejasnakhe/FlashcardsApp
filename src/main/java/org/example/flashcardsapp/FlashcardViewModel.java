package org.example.flashcardsapp;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.sql.SQLException;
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

    protected void setReviewableCards(String front) throws SQLException {
        dao.setReviewableCards(front);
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

    protected List<Flashcard> getReviewableCardInfo(String deckname) throws SQLException {
        return dao.getReviewableCardInfo(deckname);
    }

    protected List<String> getDeckList() {
        return dao.getDeckList();
    }

    protected void commitAction() throws SQLException {
        dao.commitAction();
    }

    protected void rollbackAction() throws SQLException {
        dao.rollbackAction();
    }

    protected void resetReviewStatus(Boolean toggle, String deckname) throws SQLException {
        dao.resetReviewStatus(toggle, deckname);
    }
}