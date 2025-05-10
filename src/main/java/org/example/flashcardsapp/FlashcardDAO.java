package org.example.flashcardsapp;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FlashcardDAO {
    private Connection jdbcconn;

    public FlashcardDAO(Connection conn) {
        this.jdbcconn = DBConnection.getConnection();
    }

    public List<Flashcard> getAllFlashcards() {
        List<Flashcard> flashcards = new ArrayList<>();
        String query = "SELECT * FROM flashcards";
        try (Statement stmt = jdbcconn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                flashcards.add(new Flashcard(rs.getString("question"), rs.getString("answer")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return flashcards;
    }

    private void closePrepStmt(PreparedStatement stmt) throws SQLException {
        if (stmt != null)
            stmt.close();
    }

    protected void createCard(Connection jdbcconn, String front, String back)
            throws SQLException {
        String insertSQL = "Insert into Card values (?,?,1)";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(insertSQL);

            jdbcprepstmt.setString(1, front);
            jdbcprepstmt.setString(2, back);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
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

    protected void updateCard(Connection jdbcconn, String back, String front)
            throws SQLException {
        String updateSQL = "Update Card set Back = ? where Front = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateSQL);
            jdbcprepstmt.setString(1, back);
            jdbcprepstmt.setString(2, front);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void updateCard(Connection jdbcconn, String front)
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

    protected void deleteCard(Connection jdbcconn, String front)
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