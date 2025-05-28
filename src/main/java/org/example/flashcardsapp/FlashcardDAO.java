package org.example.flashcardsapp;

import java.sql.*;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public class FlashcardDAO {
    private final Connection jdbcconn;

    public FlashcardDAO(Connection conn) {
        this.jdbcconn = conn;
    }

    private void closePrepStmt(PreparedStatement stmt) throws SQLException {
        if (stmt != null)
            stmt.close();
    }

    protected void createCard(String front, String back, String deck) throws SQLException {
        String insertSQL = "INSERT INTO Cards VALUES (?, ?, ?, 1, ?)";
        PreparedStatement jdbcprepstmt = null;

        try {
            String id = "CD" + UUID.randomUUID().toString().replace("-", "");

            jdbcprepstmt = jdbcconn.prepareStatement(insertSQL);
            jdbcprepstmt.setString(1, id);
            jdbcprepstmt.setString(2, front);
            jdbcprepstmt.setString(3, back);
            jdbcprepstmt.setString(4, deck);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected List<Flashcard> getReviewableCardInfo(String deckname) throws SQLException {
        String reviewableSQL = "select * from Cards where IsReviewable != 0 and deck = ?";
        PreparedStatement jdbcprepstmt = null;
        ResultSet jdbcrs;
        List<Flashcard> card = new java.util.ArrayList<>(List.of());

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(reviewableSQL);
            jdbcprepstmt.setString(1, deckname);

            jdbcrs = jdbcprepstmt.executeQuery();
            while (jdbcrs.next()) {
                card.add(new Flashcard(jdbcrs.getString("Front"), jdbcrs.getString("Back"), jdbcrs.getString("Deck")));
                commitAction();
            }
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
        return card;
    }

    protected String getTotalReviewableCards(String deckname) throws SQLException {
        String reviewableSQL = "Select SUM(IsReviewable) as TotalReviewable from Cards where deck = ?";
        PreparedStatement jdbcprepstmt = null;
        ResultSet jdbcrs;
        String result = "0";

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(reviewableSQL);
            jdbcprepstmt.setString(1, deckname);

            jdbcrs = jdbcprepstmt.executeQuery();
            if (jdbcrs.next()) {
                result = jdbcrs.getString("TotalReviewable");
            }
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
        return result;
    }

    protected void setReviewableCards(String front)
            throws SQLException {
        String updateSQL = "Update Cards set IsReviewable = 0 where Front = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateSQL);
            jdbcprepstmt.setString(1, front);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected List<Flashcard> getAvailableCards() {
        ResultSet jdbcrs;
        List<Flashcard> card = new java.util.ArrayList<>(List.of());

        try {
            Statement stmt = jdbcconn.createStatement();
            jdbcrs = stmt.executeQuery("select * from Cards");

            while (jdbcrs.next()) {
                card.add(new Flashcard(jdbcrs.getString("Front"), jdbcrs.getString("Back"), jdbcrs.getString("Deck")));
                commitAction();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return card;
    }

    protected List<String> getDeckList() {
        ResultSet jdbcrs;
        List<String> card = new java.util.ArrayList<>(List.of());

        try {
            Statement stmt = jdbcconn.createStatement();
            jdbcrs = stmt.executeQuery("select distinct Deck from Cards");

            while (jdbcrs.next()) {
                card.add(jdbcrs.getString("Deck"));
                commitAction();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return card;
    }

    protected void editCard(String oldfront, String newfront, String back, String deck)
            throws SQLException {
        String updateSQL = "Update Cards set Front = ?, Back = ?, Deck = ? where Front = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateSQL);
            jdbcprepstmt.setString(1, newfront);
            jdbcprepstmt.setString(2, back);
            jdbcprepstmt.setString(3, deck);
            jdbcprepstmt.setString(4, oldfront);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void deleteCard(String front)
            throws SQLException {
        String deleteSQL = "Delete from Cards where Front = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(deleteSQL);
            jdbcprepstmt.setString(1, front);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void commitAction() throws SQLException {
        jdbcconn.commit();
    }

    protected void rollbackAction() throws SQLException {
        jdbcconn.rollback();
    }

    protected void resetReviewStatus(Boolean toggle, String deckname) throws SQLException {
        PreparedStatement jdbcprepstmt = null;
        try {
            if (toggle == true) {
                jdbcprepstmt = jdbcconn.prepareStatement("update Cards set isReviewable = 0 where deck = ?");
                jdbcprepstmt.setString(1, deckname);
            } else {
                jdbcprepstmt = jdbcconn.prepareStatement("update Cards set isReviewable = 1 where deck = ?");
                jdbcprepstmt.setString(1, deckname);
            }
            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }
}