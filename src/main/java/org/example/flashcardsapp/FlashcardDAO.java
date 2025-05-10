package org.example.flashcardsapp;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FlashcardDAO {
    private Connection conn;

    public FlashcardDAO(Connection conn) {
        this.conn = DBConnection.getConnection();
    }

    public List<Flashcard> getAllFlashcards() {
        List<Flashcard> flashcards = new ArrayList<>();
        String query = "SELECT * FROM flashcards";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                flashcards.add(new Flashcard(rs.getString("question"), rs.getString("answer")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return flashcards;
    }
}