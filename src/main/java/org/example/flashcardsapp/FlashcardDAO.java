package org.example.flashcardsapp;

import java.sql.*;
import java.util.Date;
import java.util.List;

public class FlashcardDAO {
    private final Connection jdbcconn;

    public FlashcardDAO(Connection conn) {
        this.jdbcconn = conn;
    }

    private void closePrepStmt(PreparedStatement stmt) throws SQLException {
        if (stmt != null)
            stmt.close();
    }

    protected void createCard(String front, String back)
            throws SQLException {
        String insertSQL = "Insert into Card values (?,?,1,?,?)";
        PreparedStatement jdbcprepstmt = null;
        Timestamp timestamp = new Timestamp(new Date().getTime());

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(insertSQL);

            jdbcprepstmt.setString(1, front);
            jdbcprepstmt.setString(2, back);
            jdbcprepstmt.setTimestamp(3, timestamp);
            jdbcprepstmt.setTimestamp(4, timestamp);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected List<Flashcard> updateCardInfo() {
        ResultSet jdbcrs;
        List<Flashcard> card = new java.util.ArrayList<>(List.of());

        try {
            Statement stmt = jdbcconn.createStatement();
            jdbcrs = stmt.executeQuery("select * from Card where IsReviewable != 0");

            while (jdbcrs.next()) {
                card.add(new Flashcard(jdbcrs.getString("Front"), jdbcrs.getString("Back")));
                commitAction();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return card;
    }

    protected void commitAction() throws SQLException {
        jdbcconn.commit();
    }

    protected void rollbackAction() throws SQLException {
        jdbcconn.rollback();
    }

    protected String getReviewableCards() throws SQLException {
        Statement stmt = jdbcconn.createStatement();
        ResultSet jdbcrs = stmt.executeQuery("Select SUM(IsReviewable) as TotalReviewable from Card");
        String result = "0";

        if (jdbcrs.next()) {
            result = jdbcrs.getString("TotalReviewable");
        }
        return result;
    }

    protected void setReviewableCards(String front)
            throws SQLException {
        String updateSQL = "Update Card set IsReviewable = 0 where Front = ?";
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
            jdbcrs = stmt.executeQuery("select * from Card");

            while (jdbcrs.next()) {
                card.add(new Flashcard(jdbcrs.getString("Front"), jdbcrs.getString("Back")));
                commitAction();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return card;
    }

    protected void displayCard(Connection jdbcconn) {
        try {
            Statement stmt = jdbcconn.createStatement();
            ResultSet jdbcrs = stmt.executeQuery("select * from Card");

            while (jdbcrs.next()) {
                if (jdbcrs.getString("Front").isEmpty() || jdbcrs.getString("Back").isEmpty()) {
                    System.out.println("No cards to Display");
                } else {
                    System.out.println("Front: " + jdbcrs.getString("Front") + "\n" +
                            "Back: " + jdbcrs.getString("Back") + "\n");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    protected void editCard(String oldfront, String newfront, String back)
            throws SQLException {
        String updateSQL = "Update Card set Front = ?, Back = ? where Front = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateSQL);
            jdbcprepstmt.setString(1, newfront);
            jdbcprepstmt.setString(2, back);
            jdbcprepstmt.setString(3, oldfront);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void deleteCard(String front)
            throws SQLException {
        String deleteSQL = "Delete from Card where Front = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(deleteSQL);
            jdbcprepstmt.setString(1, front);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }
}