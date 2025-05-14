package org.example.flashcardsapp;

import java.sql.SQLException;
import java.util.List;

public class FlashcardViewModel {
    private FlashcardDAO dao;

    public FlashcardViewModel(FlashcardDAO dao) {
        this.dao = dao;
    }

    protected void createNewCard(String front, String back) throws SQLException {
        dao.createCard(front, back);
    }

    protected String updateReviewableCards() throws SQLException {
        return dao.setReviewableCards();
    }

    protected List<Flashcard> getCardInfo() {
        return dao.updateCardInfo();
    }

    protected void commitAction() throws SQLException {
        dao.commitAction();
    }

    protected void rollbackAction() throws SQLException {
        dao.rollbackAction();
    }
}