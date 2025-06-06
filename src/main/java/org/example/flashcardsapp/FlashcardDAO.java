package org.example.flashcardsapp;

import java.sql.*;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public class FlashcardDAO {
    private final Connection jdbcconn;

    public FlashcardDAO(Connection conn) {
        this.jdbcconn = conn;
        initializeDatabase();
    }

    private void closePrepStmt(PreparedStatement stmt) throws SQLException {
        if (stmt != null)
            stmt.close();
    }

    private void initializeDatabase() {
        String createCardsTable = "CREATE TABLE IF NOT EXISTS Cards (\n" +
                "        CardID TEXT PRIMARY KEY,\n" +
                "        Front TEXT NOT NULL,\n" +
                "        Back TEXT NOT NULL,\n" +
                "        IsReviewable INTEGER DEFAULT NULL,\n" +
                "        CreationDate TEXT DEFAULT CURRENT_TIMESTAMP,\n" +
                "        NextReviewDate TEXT DEFAULT NULL\n" +
                ")";
        String createDecksTable = "CREATE TABLE IF NOT EXISTS Decks (\n" +
                "            DeckID TEXT PRIMARY KEY,\n" +
                "            DeckName TEXT NOT NULL,\n" +
                "            Description TEXT,\n" +
                "            CreationDate TEXT DEFAULT CURRENT_TIMESTAMP\n" +
                "    )";
        String createCardDeckTable = "CREATE TABLE IF NOT EXISTS DeckCards (\n" +
                "            DeckID TEXT NOT NULL,\n" +
                "            CardID TEXT NOT NULL,\n" +
                "            PRIMARY KEY (DeckID, CardID),\n" +
                "    FOREIGN KEY (DeckID) REFERENCES Decks(DeckID) ON DELETE CASCADE,\n" +
                "    FOREIGN KEY (CardID) REFERENCES Cards(CardID) ON DELETE CASCADE\n" +
                ")";

        try (Statement stmt = jdbcconn.createStatement()) {
            stmt.executeUpdate(createCardsTable);
            stmt.executeUpdate(createDecksTable);
            stmt.executeUpdate(createCardDeckTable);
        } catch (SQLException e) {
            e.printStackTrace();
        }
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
        String reviewableSQL = "select * from Cards where IsReviewable != 0 and deck = ?";
        PreparedStatement jdbcprepstmt = null;
        List<Flashcard> card = new java.util.ArrayList<>(List.of());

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

    protected void setReviewableCards(String front)
            throws SQLException {
        String updateSQL = "Update Cards set IsReviewable = 0 where Front = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateSQL);
            jdbcprepstmt.setString(1, front);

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
        List<Flashcard> card = new java.util.ArrayList<>(List.of());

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
        List<String> card = new java.util.ArrayList<>(List.of());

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
        String updateSQL = "Update Cards set Front = ?, Back = ?, Deck = ? where CardID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateSQL);
            jdbcprepstmt.setString(1, front);
            jdbcprepstmt.setString(2, back);
            jdbcprepstmt.setString(3, deck);
            jdbcprepstmt.setString(4, cardid);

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
}