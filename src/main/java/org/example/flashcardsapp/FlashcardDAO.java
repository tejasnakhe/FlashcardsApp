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
    private enum ImportAction {
        INSERT_NEW,           // Card does not exist in DB
        UNDELETE_AND_UPDATE,  // Card exists and is soft-deleted
        UPDATE_ACTIVE,        // Card exists and is active (content might be updated)
        SKIP_ACTIVE_SAME_CONTENT // Card exists and is active with same content (optional)
    }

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
        String createCardsTable = """
                CREATE TABLE IF NOT EXISTS Cards (
                        CardID TEXT PRIMARY KEY,
                        Front TEXT NOT NULL,
                        Back TEXT NOT NULL,
                        IsReviewable INTEGER DEFAULT NULL,
                        CreationDate TEXT DEFAULT CURRENT_TIMESTAMP,
                        LastUpdateDate TEXT DEFAULT CURRENT_TIMESTAMP,
                        UpdatedBy TEXT DEFAULT 'User',
                        DeletionDate TEXT DEFAULT NULL,
                        DeletedBy TEXT DEFAULT NULL
                )""";
        String createDecksTable = """
                CREATE TABLE IF NOT EXISTS Decks (
                        DeckID TEXT PRIMARY KEY,
                        DeckName TEXT NOT NULL,
                        Description TEXT,
                        CreationDate TEXT DEFAULT CURRENT_TIMESTAMP,
                        LastUpdateDate TEXT DEFAULT CURRENT_TIMESTAMP,
                        UpdatedBy TEXT DEFAULT 'User',
                        DeletionDate TEXT DEFAULT NULL,
                        DeletedBy TEXT DEFAULT NULL
                )""";
        String createCardDeckTable = """
                CREATE TABLE IF NOT EXISTS DeckCards (
                        DeckID TEXT NOT NULL,
                        CardID TEXT NOT NULL,
                        PRIMARY KEY (DeckID, CardID),
                    FOREIGN KEY (DeckID) REFERENCES Decks(DeckID) ON DELETE CASCADE,
                    FOREIGN KEY (CardID) REFERENCES Cards(CardID) ON DELETE CASCADE
                )""";
        String createCardDetailsTable = """
                CREATE TABLE IF NOT EXISTS CardDetails (
                        CardID TEXT PRIMARY KEY,
                        Repetitions INTEGER DEFAULT 0,
                        ReviewInterval INTEGER DEFAULT 1,
                        LastReviewDate TEXT DEFAULT CURRENT_TIMESTAMP,
                        NextReviewDate TEXT DEFAULT CURRENT_TIMESTAMP,
                        LastUpdateDate TEXT DEFAULT CURRENT_TIMESTAMP,
                        UpdatedBy TEXT DEFAULT 'User',
                        DeletionDate TEXT DEFAULT NULL,
                        DeletedBy TEXT DEFAULT NULL,
                        FOREIGN KEY (CardID) REFERENCES Cards(CardID) ON DELETE CASCADE
                )""";

        try (Statement stmt = jdbcconn.createStatement()) {
            stmt.executeUpdate(createCardsTable);
            stmt.executeUpdate(createDecksTable);
            stmt.executeUpdate(createCardDeckTable);
            stmt.executeUpdate(createCardDetailsTable);
        } catch (SQLException e) {
            throw new RuntimeException(e);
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
        String createCardsSQL = "INSERT OR IGNORE INTO Cards(CardID, Front, Back, IsReviewable) VALUES (?, ?, ?, 1)";
        String createCardDetailsSQL = "INSERT OR IGNORE INTO CardDetails(CardID) VALUES (?)";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(createCardsSQL);
            jdbcprepstmt.setString(1, cardId);
            jdbcprepstmt.setString(2, front);
            jdbcprepstmt.setString(3, back);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();

            jdbcprepstmt = jdbcconn.prepareStatement(createCardDetailsSQL);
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

    protected void createDeck(String deckName, String deckDescription) throws SQLException {
        String createDecksSQL = "INSERT OR IGNORE INTO Decks(DeckID, DeckName, Description) VALUES (?, ?, ?)";
        PreparedStatement jdbcprepstmt = null;

        try {
            String id = "DK" + UUID.randomUUID().toString().replace("-", "");

            jdbcprepstmt = jdbcconn.prepareStatement(createDecksSQL);
            jdbcprepstmt.setString(1, id);
            jdbcprepstmt.setString(2, deckName);
            jdbcprepstmt.setString(3, deckDescription);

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
        String createDeckCardsSQL = "INSERT OR IGNORE INTO DeckCards VALUES (?, ?)";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(createDeckCardsSQL);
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

    protected String getDeckID(String deckName) throws SQLException {
        String readDecksSQL = "Select DeckID from Decks where DeckName = ?";
        PreparedStatement jdbcprepstmt = null;
        String deckID = "";

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(readDecksSQL);
            jdbcprepstmt.setString(1, deckName);

            ResultSet jdbcrs = jdbcprepstmt.executeQuery();
            while (jdbcrs.next()) {
                deckID = jdbcrs.getString("DeckID");
            }
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
        return deckID;
    }

    protected List<Flashcard> getReviewableCardInfo(String deckName) throws SQLException {
        String readCardsCardDetailsSQL = "SELECT c.CardID, c.Front, c.Back, cd.ReviewInterval, cd.Repetitions " +
                "FROM Cards c " +
                "JOIN CardDetails cd ON c.CardID = cd.CardID " +
                "JOIN DeckCards dc ON c.CardID = dc.CardID " +
                "WHERE c.DeletionDate IS NULL AND dc.DeckID = (SELECT DeckID FROM Decks WHERE DeckName = ?) " +
                "AND IsReviewable = 1;";
        PreparedStatement jdbcprepstmt = null;
        List<Flashcard> card = new ArrayList<>(List.of());

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(readCardsCardDetailsSQL);
            jdbcprepstmt.setString(1, deckName);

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
        String readCardsSQL = "Select Count(c.CardID) as TotalReviewable from Cards c " +
                "Join DeckCards dc On c.CardID = dc.CardID " +
                "where c.DeletionDate is null AND dc.DeckID = ( " +
                "Select d.DeckID from Decks d where d.DeckName = ? )";
        PreparedStatement jdbcprepstmt = null;
        String result = "0";

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(readCardsSQL);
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

    protected String getTotalReviewableCards(String deckName) throws SQLException {
        String readCardsSQL = "Select Count(c.CardID) as TotalReviewable from Cards c " +
                "Join DeckCards dc On c.CardID = dc.CardID " +
                "where c.DeletionDate is null AND dc.DeckID = ( " +
                "Select d.DeckID from Decks d where d.DeckName = ? ) " +
                "And c.IsReviewable = 1 ";
        PreparedStatement jdbcprepstmt = null;
        String result = "0";

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(readCardsSQL);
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

    protected List<Flashcard> getCardsByDeck(String deckName) throws SQLException {
        List<Flashcard> card = new ArrayList<>(List.of());
        String readCardsDecksSQL;

        if (Objects.equals(deckName, "All") || Objects.equals(deckName, "all")) {
            readCardsDecksSQL = "SELECT c.CardID, c.Front, c.Back, d.DeckName " +
                    "FROM Cards c " +
                    "JOIN DeckCards dc ON c.CardID = dc.CardID " +
                    "JOIN Decks d ON dc.DeckID = d.DeckID " +
                    "WHERE c.DeletionDate is null";
        } else {
            readCardsDecksSQL = "SELECT c.CardID, c.Front, c.Back, d.DeckName " +
                    "FROM Cards c " +
                    "JOIN DeckCards dc ON c.CardID = dc.CardID " +
                    "JOIN Decks d ON dc.DeckID = d.DeckID " +
                    "WHERE c.DeletionDate is null AND d.DeckID = " + "'" + getDeckID(deckName) + "'";
        }

        try {
            Statement stmt = jdbcconn.createStatement();
            ResultSet jdbcrs = stmt.executeQuery(readCardsDecksSQL);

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
            ResultSet jdbcrs = stmt.executeQuery("select * from Decks where DeletionDate is null");

            while (jdbcrs.next()) {
                card.add(jdbcrs.getString("DeckName"));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return card;
    }

    protected void setReviewableCards(String cardId, LocalDateTime nextReviewDate, int reviewInterval, int repetitions) throws SQLException {
        String updateCardDetailsSQL = "Update CardDetails set NextReviewDate = ?, ReviewInterval = ?, Repetitions = ?, LastUpdateDate = ? where CardID = ?";
        String updateCardsSQL = "Update Cards set LastUpdateDate = ? where CardID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            Timestamp updateTime = Timestamp.valueOf(LocalDateTime.now());

            jdbcprepstmt = jdbcconn.prepareStatement(updateCardDetailsSQL);
            jdbcprepstmt.setString(1, nextReviewDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            jdbcprepstmt.setInt(2, reviewInterval);
            jdbcprepstmt.setInt(3, repetitions);
            jdbcprepstmt.setTimestamp(4, updateTime);
            jdbcprepstmt.setString(5, cardId);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();

            jdbcprepstmt = jdbcconn.prepareStatement(updateCardsSQL);
            jdbcprepstmt.setTimestamp(1, updateTime);
            jdbcprepstmt.setString(2, cardId);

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
            String getCardDetailsSQL = "Select NextReviewDate from CardDetails where CardID = ?";
            checkStmt = jdbcconn.prepareStatement(getCardDetailsSQL);
            checkStmt.setString(1, cardId);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                LocalDateTime storedNextReviewDate = LocalDateTime.parse(rs.getString("NextReviewDate"), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                boolean isReviewable = LocalDateTime.now().isAfter(storedNextReviewDate);

                // Step 3: Update IsReviewable if necessary
                String updateCardsSQL = "UPDATE Cards SET IsReviewable = ? WHERE CardID = ?";
                updateReviewableStmt = jdbcconn.prepareStatement(updateCardsSQL);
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

    protected void editCard(String front, String back, String deck, String cardId)
            throws SQLException {
        String updateCardsSQL = "Update Cards set Front = ?, Back = ?, LastUpdateDate = ? where CardID = ?";
        String updateCardDetailsSQL = "Update CardDetails set LastUpdateDate = ? where CardID = ?";
        String updateDecksSQL = "Update DeckCards set DeckID = ? where CardID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            Timestamp updateTime = Timestamp.valueOf(LocalDateTime.now());

            jdbcprepstmt = jdbcconn.prepareStatement(updateCardsSQL);
            jdbcprepstmt.setString(1, front);
            jdbcprepstmt.setString(2, back);
            jdbcprepstmt.setTimestamp(3, updateTime);
            jdbcprepstmt.setString(4, cardId);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();

            jdbcprepstmt = jdbcconn.prepareStatement(updateCardDetailsSQL);
            jdbcprepstmt.setTimestamp(1, updateTime);
            jdbcprepstmt.setString(2, cardId);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();

            jdbcprepstmt = jdbcconn.prepareStatement(updateDecksSQL);
            jdbcprepstmt.setString(1, getDeckID(deck));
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

    protected void editDeck(String oldName, String newName, String newDescription)
            throws SQLException {
        String updateDecksSQL = "Update Decks set DeckName = ?, Description = ?, LastUpdateDate = ? where DeckID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(updateDecksSQL);
            jdbcprepstmt.setString(1, newName);
            jdbcprepstmt.setString(2, newDescription);
            jdbcprepstmt.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
            jdbcprepstmt.setString(4, getDeckID(oldName));

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void deleteCard(String cardId)
            throws SQLException {
        String deleteCardsSQL = "Update Cards set DeletionDate = ?, DeletedBy = ? where CardID = ?";
        String deleteCardDetailsSQL = "Update CardDetails set DeletionDate = ?, DeletedBy = ? where CardID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(deleteCardsSQL);
            jdbcprepstmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            jdbcprepstmt.setString(2, "User");
            jdbcprepstmt.setString(3, cardId);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();

            jdbcprepstmt = jdbcconn.prepareStatement(deleteCardDetailsSQL);
            jdbcprepstmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            jdbcprepstmt.setString(2, "User");
            jdbcprepstmt.setString(3, cardId);

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void deleteDeck(String deckName)
            throws SQLException {
        String deleteDecksSQL = "Update Decks set DeletionDate = ?, DeletedBy = ? where DeckID = ?";
        PreparedStatement jdbcprepstmt = null;

        try {
            jdbcprepstmt = jdbcconn.prepareStatement(deleteDecksSQL);
            jdbcprepstmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            jdbcprepstmt.setString(2, "User");
            jdbcprepstmt.setString(3, getDeckID(deckName));

            jdbcprepstmt.executeUpdate();
            jdbcconn.commit();
        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException(e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void exportToCSV(String deckName, File file) throws SQLException {
        PreparedStatement jdbcprepstmt = null;
        ResultSet rs;
        try {
            String readCardsDecksSQL = "SELECT c.CardID, c.Front, c.Back, d.DeckID, d.DeckName " +
                    "FROM Cards c " +
                    "JOIN DeckCards dc ON c.CardID = dc.CardID " +
                    "JOIN Decks d ON dc.DeckID = d.DeckID " +
                    "WHERE c.DeletionDate is null AND d.DeckName = ?";

            jdbcprepstmt = jdbcconn.prepareStatement(readCardsDecksSQL);
            jdbcprepstmt.setString(1, deckName);
            rs = jdbcprepstmt.executeQuery();

            if (file != null) {
                FileWriter writer = new FileWriter(file, true);
                writer.append("CardID,Front,Back,DeckID,DeckName\n");

                while (rs.next()) {
                    writer.append(String.valueOf(rs.getString("CardID"))).append(",")
                            .append(rs.getString("Front")).append(",")
                            .append(rs.getString("Back")).append(",")
                            .append(rs.getString("DeckID")).append(",")
                            .append(rs.getString("DeckName")).append("\n");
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

    protected void exportToJSON(String deckName, File file) throws SQLException {
        List<Map<String, Object>> cardList = new ArrayList<>();
        PreparedStatement jdbcprepstmt = null;
        ResultSet rs;
        try {
            String readCardsDecksSQL = "SELECT c.CardID, c.Front, c.Back, d.DeckID, d.DeckName " +
                    "FROM Cards c " +
                    "JOIN DeckCards dc ON c.CardID = dc.CardID " +
                    "JOIN Decks d ON dc.DeckID = d.DeckID " +
                    "WHERE c.DeletionDate is null AND d.DeckName = ?";

            jdbcprepstmt = jdbcconn.prepareStatement(readCardsDecksSQL);
            jdbcprepstmt.setString(1, deckName);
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

    protected ImportAction getImportCardAction(String cardId, String front, String back) throws SQLException {
        PreparedStatement jdbcprepstmt = null;
        ResultSet rs = null;

        try {
            String readCardsSQL = "SELECT CardID, Front, Back, DeletionDate FROM Cards WHERE CardID = ?";
            jdbcprepstmt = jdbcconn.prepareStatement(readCardsSQL);
            jdbcprepstmt.setString(1, cardId);
            rs = jdbcprepstmt.executeQuery();

            if (rs.next()) {
                String deletionDate = rs.getString("DeletionDate");
                String existingFront = rs.getString("Front");
                String existingBack = rs.getString("Back");

                if (deletionDate != null && !deletionDate.trim().isEmpty()) {
                    return ImportAction.UNDELETE_AND_UPDATE;
                } else {
                    // Card is active. Decide if it needs an update.
                    if (front.equals(existingFront) && back.equals(existingBack)) {
                        return ImportAction.SKIP_ACTIVE_SAME_CONTENT; // Content is the same
                    } else {
                        return ImportAction.UPDATE_ACTIVE; // Content differs, needs update
                    }
                }
            } else {
                return ImportAction.INSERT_NEW; // Card does not exist
            }
        } finally {
            if (rs != null) {
                try {
                    rs.close();
                } catch (SQLException e) { /* Log or ignore */ }
            }
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected ImportAction getImportDeckAction(String deckName) throws SQLException { // Use ImportAction
        PreparedStatement jdbcprepstmt = null;
        ResultSet rs = null;

        try {
            String readDeckSQL = "SELECT DeletionDate FROM Decks WHERE DeckName = ?";
            jdbcprepstmt = jdbcconn.prepareStatement(readDeckSQL);
            jdbcprepstmt.setString(1, deckName);
            rs = jdbcprepstmt.executeQuery();

            if (rs.next()) {
                String deletionDate = rs.getString("DeletionDate");

                if (deletionDate != null && !deletionDate.trim().isEmpty()) {
                    return ImportAction.UNDELETE_AND_UPDATE;
                } else {
                    return ImportAction.SKIP_ACTIVE_SAME_CONTENT;
                }
            } else {
                return ImportAction.INSERT_NEW;
            }
        } finally {
            if (rs != null) {
                try {
                    rs.close();
                } catch (SQLException e) { /* Log or ignore */ }
            }
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected void createCardForImport(String cardId, String front, String back, String deckName) throws SQLException {
        PreparedStatement jdbcprepstmt = null;

        try {
            ImportAction action = getImportCardAction(cardId, front, back);

            switch (action) {
                case INSERT_NEW:
                    System.out.println("Card '" + cardId + "' does not exist. Inserting new card for import.");
                    createCard(cardId, front, back, deckName);
                    break;

                case UNDELETE_AND_UPDATE:
                    System.out.println("Card '" + cardId + "' found as soft-deleted. Undeleting and updating for import.");
                    String updateCardsSQL = "UPDATE Cards SET Front = ?, Back = ?, DeletionDate = NULL, DeletedBy = NULL, IsReviewable = 1 WHERE CardID = ?";
                    jdbcprepstmt = jdbcconn.prepareStatement(updateCardsSQL);
                    jdbcprepstmt.setString(1, front);
                    jdbcprepstmt.setString(2, back);
                    jdbcprepstmt.setString(3, cardId);
                    jdbcprepstmt.executeUpdate();
                    jdbcconn.commit();

                    String updateCardDetailsSQL = "UPDATE CardDetails SET Repetitions = 0, ReviewInterval = 1, DeletionDate = NULL, DeletedBy = NULL WHERE CardID = ?";
                    jdbcprepstmt = jdbcconn.prepareStatement(updateCardDetailsSQL);
                    jdbcprepstmt.setString(1, cardId);
                    jdbcprepstmt.executeUpdate();
                    jdbcconn.commit();

                    break;

                case UPDATE_ACTIVE:
                    System.out.println("Card '" + cardId + "' found active with different content. Updating for import.");
                    String updateActiveCardsSQL = "UPDATE Cards SET Front = ?, Back = ? WHERE CardID = ?";
                    jdbcprepstmt = jdbcconn.prepareStatement(updateActiveCardsSQL);
                    jdbcprepstmt.setString(1, front);
                    jdbcprepstmt.setString(2, back);
                    jdbcprepstmt.setString(3, cardId);
                    jdbcprepstmt.executeUpdate();
                    jdbcconn.commit();

                    String updateActiveDeckCardsSQL = "UPDATE DeckCards SET DeckID = ? WHERE CardID = ?";
                    jdbcprepstmt = jdbcconn.prepareStatement(updateActiveDeckCardsSQL);
                    jdbcprepstmt.setString(1, getDeckID(deckName));
                    jdbcprepstmt.setString(2, cardId);
                    jdbcprepstmt.executeUpdate();
                    jdbcconn.commit();

                    break;

                case SKIP_ACTIVE_SAME_CONTENT:
                    System.out.println("Card '" + cardId + "' found active with same content. Skipping import update.");
                    break;
            }

        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException("Error during import of card " + cardId + ": " + e.getMessage(), e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    // Inside your class
    protected void createDeckForImport(String deckName) throws SQLException {
        PreparedStatement jdbcprepstmt = null;

        try {
            ImportAction action = getImportDeckAction(deckName);

            switch (action) {
                case INSERT_NEW:
                    createDeck(deckName, null);
                    break;

                case UNDELETE_AND_UPDATE:
                    System.out.println("Deck '" + deckName + "' found as soft-deleted. Undeleting and reactivating.");
                    String updateUndeleteSQL = "UPDATE Decks SET DeletionDate = NULL, DeletedBy = NULL WHERE DeckName = ?";

                    jdbcprepstmt = jdbcconn.prepareStatement(updateUndeleteSQL);
                    jdbcprepstmt.setString(1, deckName);
                    jdbcprepstmt.executeUpdate();
                    jdbcconn.commit();
                    break;

                case SKIP_ACTIVE_SAME_CONTENT:
                    System.out.println("Deck '" + deckName + "' found active. Skipping import action as no new description is provided.");
                    break;
            }

        } catch (Exception e) {
            jdbcconn.rollback();
            throw new RuntimeException("Error during import of deck " + deckName + ": " + e.getMessage(), e);
        } finally {
            closePrepStmt(jdbcprepstmt);
        }
    }

    protected String importFromCSV(File file) {
        String deckName = null;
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
                    createDeckForImport(data[4]);
                    deckName = data[4];

                    createCardForImport(data[0], data[1], data[2], data[4]);
                    System.out.println("CardID: " + data[0] + ", Front: " + data[1] + ", Back: " + data[2] + ", DeckID: " + data[3] + ", DeckName: " + data[4]);
                }
            }
        } catch (IOException | SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
        return deckName;
    }

    protected String importFromJSON(File file) {
        String deckName = null;
        GsonBuilder gsonBuilder = new GsonBuilder();
        gsonBuilder.registerTypeAdapter(StringProperty.class, new StringPropertyAdapter());
        gsonBuilder.excludeFieldsWithoutExposeAnnotation();

        Gson gson = gsonBuilder.create();

        try (FileReader reader = new FileReader(file)) {
            Type listType = new TypeToken<List<Flashcard>>() {
            }.getType();
            List<Flashcard> flashcards = gson.fromJson(reader, listType);

            for (Flashcard flashcard : flashcards) {
                createDeckForImport(flashcard.getDeckName());
                deckName = flashcard.getDeckName();

                createCardForImport(flashcard.getCardID(), flashcard.getFront(), flashcard.getBack(), flashcard.getDeckName());
                System.out.println("Front: " + flashcard.getFront() + ", Back: " + flashcard.getBack() + ", DeckName: " + flashcard.getDeckName());
            }
        } catch (IOException | SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
        return deckName;
    }
}