package org.example.flashcardsapp;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.*;

public class FlashcardApplication extends Application {
    private static Connection jdbcconn;

    @Override
    public void start(Stage primaryStage) throws SQLException {
        primaryStage.setTitle("Flashcard");

        GridPane grid = new GridPane();
        grid.setPadding(new Insets(10, 10, 10, 10));
        grid.setHgap(8);
        grid.setVgap(10);

        Label cardFront = new Label("Card Front");
        grid.setConstraints(cardFront, 0, 1);
        TextField cardFrontText = new TextField();
        grid.setConstraints(cardFrontText, 1, 1);

        Label cardBack = new Label("Card Back");
        grid.setConstraints(cardBack, 0, 3);
        TextField cardBackText = new TextField();
        grid.setConstraints(cardBackText, 1, 3);

        Button createNewCard = createButton("Create New Card", 300, 30);
        createNewCard.setOnAction(_ -> {
                    try {
                        createCard(jdbcconn, cardFrontText.getText(), cardBackText.getText());
                        jdbcconn.commit();
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                }
        );
        grid.setConstraints(createNewCard, 0, 8);

        Button displayAllCards = createButton("Display All Cards", 300, 30);
        displayAllCards.setOnAction(_ -> displayCard(jdbcconn));
        grid.setConstraints(displayAllCards, 0, 9);

        Button updateCard = createButton("Update Card", 300, 30);
        updateCard.setOnAction(_ -> {
            try {
                updateCard(jdbcconn, cardBackText.getText(), cardFrontText.getText());
                jdbcconn.commit();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
        grid.setConstraints(updateCard, 0, 10);

        Button deleteCard = createButton("Delete Card", 300, 30);
        deleteCard.setOnAction(_ -> {
            try {
                deleteCard(jdbcconn, cardFrontText.getText());
                jdbcconn.commit();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
        grid.setConstraints(deleteCard, 0, 11);

        grid.getChildren().addAll(cardFront, cardFrontText, cardBack, cardBackText);

        VBox vbox = new VBox(15, createNewCard, displayAllCards, updateCard, deleteCard);
        vbox.setPadding(new Insets(10, 10, 10, 10));
        vbox.setStyle("-fx-alignment: center;");
        primaryStage.setScene(new Scene(vbox));
        primaryStage.sizeToScene();
        primaryStage.show();

        setConnection();
    }

    private Button createButton(String displayText, double width, double height) {
        Button button = new Button(displayText);
        button.setPrefSize(width, height);

        return button;
    }

    private void closePrepStmt(PreparedStatement stmt) throws SQLException {
        if (stmt != null)
            stmt.close();
    }

    private void setConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            System.out.println("Connecting to database...");
            jdbcconn = DriverManager.getConnection("jdbc:mysql://localhost:3306/FlashCards", "root", "root");
            System.out.println("Connection established");
            jdbcconn.setAutoCommit(false);
        } catch (SQLException | ClassNotFoundException ex) {
            System.out.println("Exception caught in Query");
        }
    }

    private void createCard(Connection jdbcconn, String front, String back)
            throws SQLException {
        String insertSQL = "Insert into Card values (?,?)";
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

    private void displayCard(Connection jdbcconn) {
        try {
            Statement stmt = jdbcconn.createStatement();
            ResultSet jdbcrs = stmt.executeQuery("select * from Card");

            while (jdbcrs.next()) {
                System.out.println("Front: " + jdbcrs.getString("Front") + "\n" +
                        "Back: " + jdbcrs.getString("Back") + "\n");
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private void updateCard(Connection jdbcconn, String back, String front)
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

    private void deleteCard(Connection jdbcconn, String front)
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

    public static void main(String[] args) {
        launch();

        if (jdbcconn != null) {
            try {
                jdbcconn.close();
                System.out.println("\nDatabase connection closed");
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }
}

