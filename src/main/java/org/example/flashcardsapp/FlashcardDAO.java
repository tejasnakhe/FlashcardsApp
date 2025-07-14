package org.example.flashcardsapp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import javafx.beans.property.StringProperty;

import java.lang.reflect.Type;

import java.io.*;
import java.sql.*;
import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class FlashcardDAO {
    private final Connection jdbcconn;

    public FlashcardDAO(Connection conn) {
        this.jdbcconn = conn;
        initializeDatabase();
        try {
            createDefaultDeck();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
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
                "        CreationDate TEXT DEFAULT CURRENT_TIMESTAMP\n" +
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
        String createCardDetailsTable = "CREATE TABLE IF NOT EXISTS CardDetails (\n" +
                "        CardID TEXT PRIMARY KEY,\n" +
                "        Repetitions INTEGER DEFAULT 0,\n" +
                "        LastReviewDate TEXT DEFAULT CURRENT_TIMESTAMP,\n" +
                "        NextReviewDate TEXT DEFAULT CURRENT_TIMESTAMP,\n" +
                "        ReviewInterval INTEGER DEFAULT 1,\n" +
                "        FOREIGN KEY (CardID) REFERENCES Cards(CardID) ON DELETE CASCADE\n" +
                ")";

        try (Statement stmt = jdbcconn.createStatement()) {
            stmt.executeUpdate(createCardsTable);
            stmt.executeUpdate(createDecksTable);
            stmt.executeUpdate(createCardDeckTable);
            stmt.executeUpdate(createCardDetailsTable);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    protected void createDefaultDeck() throws SQLException {
        if(!getDeckID("Default").isEmpty()) return;
        String insertSQL = "INSERT INTO Decks(DeckID, DeckName) VALUES (?, 'Default')";
        PreparedStatement jdbcprepstmt = null;

        try {
            String id = "DK" + UUID.randomUUID().toString().replace("-", "");

            jdbcprepstmt = jdbcconn.prepareStatement(insertSQL);
            jdbcprepstmt.setString(1, id);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (Exception e) {
            try {
                jdbcconn.rollback();
            } catch (SQLException ex) {
                throw new RuntimeException(ex);
            }
        } finally {
            try {
                closePrepStmt(jdbcprepstmt);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }

    protected void createCard(String cardId, String front, String back, String deckName) throws SQLException {
        String insertSQL = "INSERT OR IGNORE INTO Cards(CardID, Front, Back, IsReviewable) VALUES (?, ?, ?, 1)";
        String insertdetailsSQL = "INSERT OR IGNORE INTO CardDetails(CardID) VALUES (?)";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(insertSQL);
            jdbcprepstmt.setString(1, cardId);
            jdbcprepstmt.setString(2, front);
            jdbcprepstmt.setString(3, back);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();

            jdbcprepstmt = jdbcconn.prepareStatement(insertdetailsSQL);
            jdbcprepstmt.setString(1, cardId);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }

        createDeckCardEntry(cardId, getDeckID(deckName));
    }

    protected void createDeck(String name) throws SQLException {
        String insertSQL = "INSERT OR IGNORE INTO Decks(DeckID, DeckName) VALUES (?, ?)";
        PreparedStatement jdbcprepstmt = null;

        try {
            String id = "DK" + UUID.randomUUID().toString().replace("-", "");

            jdbcprepstmt = jdbcconn.prepareStatement(insertSQL);
            jdbcprepstmt.setString(1, id);
            jdbcprepstmt.setString(2, name);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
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
            jdbcconn.commit();
        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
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
            }
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
        return deckID;
    }

    protected List<Flashcard> getReviewableCardInfo(String deckname) throws SQLException {
        String reviewableSQL = "SELECT c.CardID, c.Front, c.Back, cd.ReviewInterval, cd.Repetitions " +
                "FROM Cards c " +
                "JOIN CardDetails cd ON c.CardID = cd.CardID " +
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
                card.add(new Flashcard(
                        jdbcrs.getString("CardID"),
                        jdbcrs.getString("Front"),
                        jdbcrs.getString("Back"),
                        jdbcrs.getInt("ReviewInterval"),
                        jdbcrs.getInt("Repetitions")
                ));
            }
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
        return card;
    }

    protected String getTotalCardsByDeck(String deckName) throws SQLException {
        String reviewableSQL = "Select Count(c.CardID) as TotalReviewable from Cards c " +
                "Join DeckCards dc On c.CardID = dc.CardID " +
                "where dc.DeckID = ( " +
                "Select d.DeckID from Decks d where d.DeckName = ? )";
        PreparedStatement jdbcprepstmt = null;
        String result = "0";

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(reviewableSQL);
            jdbcprepstmt.setString(1, deckName);

            ResultSet jdbcrs = jdbcprepstmt.executeQuery();
            if (jdbcrs.next()) {
                result = jdbcrs.getString("TotalReviewable");
            }
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
        return result;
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

    protected List<Flashcard> getCardsByDeck(String deckName) throws SQLException {
        List<Flashcard> card = new ArrayList<>(List.of());
        String getCards = "";

        if (Objects.equals(deckName, "All") || Objects.equals(deckName, "all")) {
            getCards = "SELECT c.CardID, c.Front, c.Back, d.DeckName " +
                    "FROM Cards c " +
                    "JOIN DeckCards dc ON c.CardID = dc.CardID " +
                    "JOIN Decks d ON dc.DeckID = d.DeckID ";
        } else {
            getCards = "SELECT c.CardID, c.Front, c.Back, d.DeckName " +
                    "FROM Cards c " +
                    "JOIN DeckCards dc ON c.CardID = dc.CardID " +
                    "JOIN Decks d ON dc.DeckID = d.DeckID " +
                    "WHERE d.DeckID = " + "'" + getDeckID(deckName) + "'";
        }

        try {
            Statement stmt = jdbcconn.createStatement();
            ResultSet jdbcrs = stmt.executeQuery(getCards);

            while (jdbcrs.next()) {
                card.add(new Flashcard(jdbcrs.getString("CardID"), jdbcrs.getString("Front"), jdbcrs.getString("Back"), jdbcrs.getString("DeckName")));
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
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return card;
    }

    protected void setReviewableCards(String cardId, LocalDateTime nextReviewDate, int reviewInterval, int repetitions) throws SQLException {
        String updateSQL = "Update CardDetails set NextReviewDate = ?, ReviewInterval = ?, Repetitions = ? where CardID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateSQL);
            jdbcprepstmt.setString(1, nextReviewDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            jdbcprepstmt.setInt(2, reviewInterval);
            jdbcprepstmt.setInt(3, repetitions);
            jdbcprepstmt.setString(4, cardId);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (SQLException e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    public void updateReviewableStatus(String cardId) throws SQLException {
        PreparedStatement checkStmt = null;
        PreparedStatement updateReviewableStmt = null;

        try {
            // Step 2: Check if NextReviewDate has passed
            String checkSQL = "SELECT NextReviewDate FROM CardDetails WHERE CardID = ?";
            checkStmt = jdbcconn.prepareStatement(checkSQL);
            checkStmt.setString(1, cardId);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                LocalDateTime storedNextReviewDate = LocalDateTime.parse(rs.getString("NextReviewDate"), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                boolean isReviewable = LocalDateTime.now().isAfter(storedNextReviewDate);

                // Step 3: Update IsReviewable if necessary
                String updateReviewableSQL = "UPDATE Cards SET IsReviewable = ? WHERE CardID = ?";
                updateReviewableStmt = jdbcconn.prepareStatement(updateReviewableSQL);
                updateReviewableStmt.setBoolean(1, isReviewable);
                updateReviewableStmt.setString(2, cardId);
                updateReviewableStmt.executeUpdate();
            }

            jdbcconn.commit();
        } catch (SQLException e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(checkStmt);
            closePrepStmt(updateReviewableStmt);
        }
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

    protected void renameDeck(String oldName, String newName)
            throws SQLException {
        String updateSQL = "Update Decks set DeckName = ? where DeckID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateSQL);
            jdbcprepstmt.setString(1, newName);
            jdbcprepstmt.setString(2, getDeckID(oldName));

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
            jdbcconn.commit();
        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void deleteDeck(String deckname)
            throws SQLException {
        String deleteSQL = "Delete from Decks where DeckID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(deleteSQL);
            jdbcprepstmt.setString(1, getDeckID(deckname));

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void exportToCSV(String deck, File file) throws SQLException {
        PreparedStatement jdbcprepstmt = null;
        ResultSet rs;
        try {
            String exportCSV = "SELECT c.CardID, c.Front, c.Back, d.DeckID, d.DeckName " +
                    "FROM Cards c " +
                    "JOIN DeckCards dc ON c.CardID = dc.CardID " +
                    "JOIN Decks d ON dc.DeckID = d.DeckID " +
                    "WHERE d.DeckName = ?";

            jdbcprepstmt = jdbcconn.prepareStatement(exportCSV);
            jdbcprepstmt.setString(1, deck);
            rs = jdbcprepstmt.executeQuery();

            if (file != null) {
                FileWriter writer = new FileWriter(file, true);
                writer.append("CardID,Front,Back,DeckID,DeckName\n");

                while (rs.next()) {
                    writer.append(String.valueOf(rs.getString("CardID"))).append(",")
                            .append(rs.getString("Front")).append(",")
                            .append(rs.getString("Back")).append(",")
                            .append(rs.getString("DeckID")).append(",")
                            .append(rs.getString("DeckName")).append(",\n");
                }
                writer.flush();
                writer.close();
            }
        } catch (Exception e) {
            throw new RuntimeException("CSV export failed " + e.getMessage());
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void exportToJSON(String deck, File file) throws SQLException {
        List<Map<String, Object>> cardList = new ArrayList<>();
        PreparedStatement jdbcprepstmt = null;
        ResultSet rs;
        try {
            String exportJSON = "SELECT c.CardID, c.Front, c.Back, d.DeckID, d.DeckName " +
                    "FROM Cards c " +
                    "JOIN DeckCards dc ON c.CardID = dc.CardID " +
                    "JOIN Decks d ON dc.DeckID = d.DeckID " +
                    "WHERE d.DeckName = ?";

            jdbcprepstmt = jdbcconn.prepareStatement(exportJSON);
            jdbcprepstmt.setString(1, deck);
            rs = jdbcprepstmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> card = new LinkedHashMap<>();
                card.put("CardID", rs.getString("CardID"));
                card.put("Front", rs.getString("Front"));
                card.put("Back", rs.getString("Back"));
                card.put("DeckName", rs.getString("DeckName"));
                cardList.add(card);
            }

            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            if (file != null) {
                try (FileWriter writer = new FileWriter(file)) {
                    gson.toJson(cardList, writer);
                }
            }
        } catch (IOException | SQLException e) {
            throw new RuntimeException("JSON export failed " + e.getMessage());
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void importFromCSV(File file) {
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            boolean isHeader = true;

            while ((line = reader.readLine()) != null) {
                if (isHeader) {
                    isHeader = false;
                    continue;
                }

                String[] data = line.split(",");
                if (data.length == 5) {
                    if (getDeckID(data[4]).isEmpty()) {
                        createDeck(data[4]);
                    }
                    createCard(data[0], data[1], data[2], data[4]);
                    System.out.println("CardID: " + data[0] + ", Front: " + data[1] + ", Back: " + data[2] + ", DeckID: " + data[3] + ", DeckName: " + data[4]);
                }
            }
        } catch (IOException | SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    protected void importFromJSON(File file) {
        GsonBuilder gsonBuilder = new GsonBuilder();
        gsonBuilder.registerTypeAdapter(StringProperty.class, new StringPropertyAdapter());
        gsonBuilder.excludeFieldsWithoutExposeAnnotation();

        Gson gson = gsonBuilder.create();

        try (FileReader reader = new FileReader(file)) {
            Type listType = new TypeToken<List<Flashcard>>() {
            }.getType();
            List<Flashcard> flashcards = gson.fromJson(reader, listType);

            for (Flashcard flashcard : flashcards) {
                if (getDeckID(flashcard.getDeckName()).isEmpty()) {
                    createDeck(flashcard.getDeckName());
                }
                createCard(flashcard.getCardID(), flashcard.getFront(), flashcard.getBack(), flashcard.getDeckName());
                System.out.println("Front: " + flashcard.getFront() + ", Back: " + flashcard.getBack() + ", DeckName: " + flashcard.getDeckName());
            }
        } catch (IOException | SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
    }
}