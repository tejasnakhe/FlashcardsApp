package org.example.flashcardsapp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;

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
        String insertSQL = "INSERT INTO Cards(CardID, Front, Back, IsReviewable) VALUES (?, ?, ?, 1)";
        PreparedStatement jdbcprepstmt = null;
        String id = "CD" + UUID.randomUUID().toString().replace("-", "");

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(insertSQL);
            jdbcprepstmt.setString(1, id);
            jdbcprepstmt.setString(2, front);
            jdbcprepstmt.setString(3, back);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }

        createDeckCardEntry(id, getDeckID(deck));
    }

    protected void createDeck(String name) throws SQLException {
        String insertSQL = "INSERT INTO Decks(DeckID, DeckName) VALUES (?, ?)";
        PreparedStatement jdbcprepstmt = null;

        try {
            String id = "DK" + UUID.randomUUID().toString().replace("-", "");

            jdbcprepstmt = jdbcconn.prepareStatement(insertSQL);
            jdbcprepstmt.setString(1, id);
            jdbcprepstmt.setString(2, name);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void createDeckCardEntry(String cardId, String deckId) throws SQLException {
        String insertSQL = "INSERT INTO DeckCards VALUES (?, ?)";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(insertSQL);
            jdbcprepstmt.setString(1, deckId);
            jdbcprepstmt.setString(2, cardId);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected String getDeckID(String deckname) throws SQLException {
        String insertSQL = "Select DeckID from Decks where DeckName = ?";
        PreparedStatement jdbcprepstmt = null;
        String deckID = "";

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(insertSQL);
            jdbcprepstmt.setString(1, deckname);

            ResultSet jdbcrs = jdbcprepstmt.executeQuery();
            while (jdbcrs.next()) {
                deckID = jdbcrs.getString("DeckID");
                commitAction();
            }
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
        return deckID;
    }

    protected List<Flashcard> getReviewableCardInfo(String deckname) throws SQLException {
        String reviewableSQL = "SELECT c.CardID, c.Front, c.Back " +
                "FROM Cards c " +
                "JOIN DeckCards dc ON c.CardID = dc.CardID " +
                "WHERE dc.DeckID = (SELECT DeckID FROM Decks WHERE DeckName = ?) " +
                "AND IsReviewable = 1;";
        PreparedStatement jdbcprepstmt = null;
        List<Flashcard> card = new ArrayList<>(List.of());

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(reviewableSQL);
            jdbcprepstmt.setString(1, deckname);

            ResultSet jdbcrs = jdbcprepstmt.executeQuery();
            while (jdbcrs.next()) {
                card.add(new Flashcard(jdbcrs.getString("CardID"), jdbcrs.getString("Front"), jdbcrs.getString("Back")));
                commitAction();
            }
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
        return card;
    }

    protected String getTotalReviewableCards(String deckname) throws SQLException {
        String reviewableSQL = "Select Count(c.CardID) as TotalReviewable from Cards c " +
                "Join DeckCards dc On c.CardID = dc.CardID " +
                "where dc.DeckID = ( " +
                "Select d.DeckID from Decks d where d.DeckName = ? ) " +
                "And c.IsReviewable = 1 ";
        PreparedStatement jdbcprepstmt = null;
        String result = "0";

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(reviewableSQL);
            jdbcprepstmt.setString(1, deckname);

            ResultSet jdbcrs = jdbcprepstmt.executeQuery();
            if (jdbcrs.next()) {
                result = jdbcrs.getString("TotalReviewable");
            }
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
        return result;
    }

    protected void setReviewableCards(String cardId)
            throws SQLException {
        String updateSQL = "Update Cards set IsReviewable = 0 where CardID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateSQL);
            jdbcprepstmt.setString(1, cardId);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (SQLException e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected List<Flashcard> getAvailableCards() {
        List<Flashcard> card = new ArrayList<>(List.of());

        try {
            Statement stmt = jdbcconn.createStatement();
            ResultSet jdbcrs = stmt.executeQuery("select * from Cards");

            while (jdbcrs.next()) {
                card.add(new Flashcard(jdbcrs.getString("CardID"), jdbcrs.getString("Front"), jdbcrs.getString("Back")));
                commitAction();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return card;
    }

    protected List<String> getDeckList() {
        List<String> card = new ArrayList<>(List.of());

        try {
            Statement stmt = jdbcconn.createStatement();
            ResultSet jdbcrs = stmt.executeQuery("select * from Decks");

            while (jdbcrs.next()) {
                card.add(jdbcrs.getString("DeckName"));
                commitAction();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return card;
    }

    protected void editCard(String front, String back, String deck, String cardid)
            throws SQLException {
        String updateSQL = "Update Cards set Front = ?, Back = ? where CardID = ?";
        String updateDeck = "Update DeckCards set DeckID = ? where CardID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateSQL);
            jdbcprepstmt.setString(1, front);
            jdbcprepstmt.setString(2, back);
            jdbcprepstmt.setString(3, cardid);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();

            jdbcprepstmt = jdbcconn.prepareStatement(updateDeck);
            jdbcprepstmt.setString(1, getDeckID(deck));
            jdbcprepstmt.setString(2, cardid);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void deleteCard(String cardid)
            throws SQLException {
        String deleteSQL = "Delete from Cards where CardID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(deleteSQL);
            jdbcprepstmt.setString(1, cardid);

            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void commitAction() throws SQLException {
        jdbcconn.commit();
    }

    protected void resetReviewStatus(Boolean toggle, String deckname) throws SQLException {
        PreparedStatement jdbcprepstmt = null;
        try {
            if (toggle == true) {
                jdbcprepstmt = jdbcconn.prepareStatement("update Cards set isReviewable = 0 where deck = ?");
                jdbcprepstmt.setString(1, deckname);
                jdbcconn.commit();
            } else {
                jdbcprepstmt = jdbcconn.prepareStatement("update Cards set isReviewable = 1 where deck = ?");
                jdbcprepstmt.setString(1, deckname);
                jdbcconn.commit();
            }
            jdbcprepstmt.executeUpdate();
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void exportToCSV(String deck) throws SQLException {
        PreparedStatement jdbcprepstmt = null;
        ResultSet rs = null;
        try {
            String query = "SELECT c.CardID, c.Front, c.Back, c.IsReviewable, c.CreationDate, c.NextReviewDate " +
                    "FROM Cards c JOIN DeckCards dc ON c.CardID = dc.CardID " +
                    "WHERE dc.DeckID = ?";

            jdbcprepstmt = jdbcconn.prepareStatement(query);
            jdbcprepstmt.setString(1, getDeckID(deck));
            rs = jdbcprepstmt.executeQuery();
            System.out.println("Export Successful!");
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        try (FileWriter writer = new FileWriter("deck_cards.csv")) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            writer.append("CardID,Front,Back,IsReviewable,CreationDate,NextReviewDate\n");

            while (rs.next()) {
                writer.append(String.valueOf(rs.getString("CardID"))).append(",")
                        .append(rs.getString("Front") + ",")
                        .append(rs.getString("Back") + ",")
                        .append(rs.getBoolean("IsReviewable") + ",")
                        .append(sdf.format(rs.getTimestamp("CreationDate")) + ",");
//                        .append(sdf.format(rs.getTimestamp("NextReviewDate")) + "\n");
            }

            System.out.println("CSV export successful");
        } catch (Exception e) {
            throw new RuntimeException("CSV export failed " + e.getMessage());
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void exportToJSON(String deck) throws SQLException {
        List<Map<String, Object>> cardList = new ArrayList<>();
        SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
        PreparedStatement jdbcprepstmt = null;
        ResultSet rs = null;
        try {
            String query = "SELECT c.CardID, c.Front, c.Back, c.IsReviewable, c.CreationDate, c.NextReviewDate " +
                    "FROM Cards c JOIN DeckCards dc ON c.CardID = dc.CardID " +
                    "WHERE dc.DeckID = ?";

            jdbcprepstmt = jdbcconn.prepareStatement(query);
            jdbcprepstmt.setString(1, getDeckID(deck));
            rs = jdbcprepstmt.executeQuery();
            System.out.println("Export Successful!");
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        try {
            while (rs.next()) {
                Map<String, Object> card = new HashMap<>();
                card.put("CardID", rs.getString("CardID"));
                card.put("Front", rs.getString("Front"));
                card.put("Back", rs.getString("Back"));
                card.put("IsReviewable", rs.getBoolean("IsReviewable"));
                card.put("CreationDate", isoFormat.format(rs.getTimestamp("CreationDate")));
//                card.put("NextReviewDate", isoFormat.format(rs.getTimestamp("NextReviewDate")));

                cardList.add(card);
            }

            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            try (FileWriter writer = new FileWriter("deck_cards.json")) {
                gson.toJson(cardList, writer);
            }

            System.out.println("JSON export successful: " + "deck_cards.json");
        } catch (IOException | SQLException e) {
            throw new RuntimeException("JSON export failed " + e.getMessage());
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }
}