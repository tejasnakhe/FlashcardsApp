package org.example.flashcardsapp;

import java.sql.ResultSet;
import java.sql.SQLException;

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

    protected ResultSet getCardInfo() {
        return dao.updateCardInfo();
    }
}