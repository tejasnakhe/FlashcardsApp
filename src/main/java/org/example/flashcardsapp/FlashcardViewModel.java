package org.example.flashcardsapp;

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

    protected String getTotalReviewableCards(String deckname) throws SQLException {
        return dao.getTotalReviewableCards(deckname);
    }

    protected void setReviewableCards(String front) throws SQLException {
        dao.setReviewableCards(front);
    }

    protected List<Flashcard> getAvailableCards() {
        return dao.getAvailableCards();
    }

    protected void editCard(String oldfront, String newfront, String back, String deck) throws SQLException {
        dao.editCard(oldfront, newfront, back, deck);
    }

    protected void deleteCard(String front) throws SQLException {
        dao.deleteCard(front);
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