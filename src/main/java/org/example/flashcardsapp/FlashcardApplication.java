package org.example.flashcardsapp;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.*;
import java.util.Objects;
import java.util.function.Consumer;

public class FlashcardApplication extends Application {
    private static Connection jdbcconn;
    private Button acceptButton, cancelButton;
    private BorderPane card;

    @Override
    public void start(Stage primaryStage) throws SQLException {
        setConnection();

        primaryStage.setTitle("Flashcard");

        acceptButton = createButton("Accept", 75, 25);
        GridPane.setConstraints(acceptButton, 1, 4);

        cancelButton = createButton("Cancel", 75, 25);
        GridPane.setConstraints(cancelButton, 2, 4);

        GridPane grid = new GridPane();
        grid.setPadding(new Insets(10, 10, 10, 10));
        grid.setHgap(8);
        grid.setVgap(10);

        Label cardFront = new Label("Card Front");
        GridPane.setConstraints(cardFront, 0, 1);
        TextField cardFrontText = new TextField();
        GridPane.setConstraints(cardFrontText, 1, 1);

        Label cardBack = new Label("Card Back");
        GridPane.setConstraints(cardBack, 0, 3);
        TextField cardBackText = new TextField();
        GridPane.setConstraints(cardBackText, 1, 3);

        grid.getChildren().addAll(cardFront, cardFrontText, cardBack, cardBackText, acceptButton, cancelButton);

        Button createNewCard = createButton("Create New Card", 300, 30);

        Button displayAllCards = createButton("Display All Cards", 300, 30);
        displayAllCards.setOnAction(_ -> displayCard(jdbcconn));

        Button updateCard = createButton("Update Card", 300, 30);
        updateCard.setOnAction(_ ->
        {
            try {
                updateCard(jdbcconn, cardBackText.getText(), cardFrontText.getText());
                jdbcconn.commit();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });

        Button deleteCard = createButton("Delete Card", 300, 30);
        deleteCard.setOnAction(_ ->
        {
            try {
                deleteCard(jdbcconn, cardFrontText.getText());
                jdbcconn.commit();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });

        createNewCard.setOnAction(_ -> {
            createWindow(primaryStage, "New Card", grid, _ -> {
                        try {
                            if(!cardFrontText.getText().isEmpty() && !cardBackText.getText().isEmpty()) {
                                createCard(jdbcconn, cardFrontText.getText(), cardBackText.getText());
                                jdbcconn.commit();
                                cardFrontText.clear();
                                cardBackText.clear();
                            }
                            setReviewableCards(jdbcconn);
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
                    },
                    _ -> {
                        try {
                            jdbcconn.rollback();
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
                    }
            );
        });

        card = new BorderPane();
        card.setStyle("-fx-background-color: lightgray; -fx-padding: 10px; -fx-border-radius: 5px; -fx-border-color: black;");
        setReviewableCards(jdbcconn);
        card.setOnMouseClicked(event -> reviewWindow(primaryStage));

        Region spacer = createRegion();
        VBox vbox = createVBox();
        vbox.getChildren().addAll(card, spacer, createNewCard);

        primaryStage.setScene(new Scene(vbox, 400, 300));
        primaryStage.sizeToScene();
        primaryStage.show();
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

    private void displayCard(Connection jdbcconn) {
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

    private void updateCard(Connection jdbcconn, String front)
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

    private void setReviewableCards(Connection jdbcconn) throws SQLException {
        Statement stmt = jdbcconn.createStatement();
        ResultSet jdbcrs = stmt.executeQuery("Select SUM(IsReviewable) as TotalReviewable from Card");
        String result = "0";

        if (jdbcrs.next()) {
            result = jdbcrs.getString("TotalReviewable");
        }

        if (Objects.equals(result, "0") || result == null) {
            card.setLeft(new Text("Cards to Review : "));
            card.setRight(new Text(result));
        } else {
            card.setLeft(new Text("Cards to Review : "));
            card.setRight(new Text(result));
        }
    }

    private void reviewWindow(Stage primaryStage) {
        Label Question = new Label("Sample Question");
        Label Answer = new Label("Sample Answer");
        Answer.setVisible(false);
        ResultSet jdbcrs;

        try {
            Statement stmt = jdbcconn.createStatement();
            jdbcrs = stmt.executeQuery("select * from Card");

            if (jdbcrs.next()) {
                Question.setText(jdbcrs.getString("Front"));
                Answer.setText(jdbcrs.getString("Back"));

                updateCard(jdbcconn, jdbcrs.getString("Front"));
                jdbcconn.commit();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        Button showAnswer = createButton("Show Answer", 300, 30);
        showAnswer.setOnAction(_ -> Answer.setVisible(true));

        Region spacer = createRegion();
        acceptButton.setText("Next");
        cancelButton.setText("Exit");
        HBox hbox = new HBox(50, acceptButton, cancelButton);

        VBox vbox = createVBox();
        vbox.getChildren().addAll(Question, Answer, spacer, showAnswer, hbox);

        createWindow(primaryStage, "New Card", vbox, 250, 300, _ -> {
                    try {
                        Answer.setVisible(false);
                        if (jdbcrs.next()) {
                            Question.setText(jdbcrs.getString("Front"));
                            Answer.setText(jdbcrs.getString("Back"));
                            updateCard(jdbcconn, jdbcrs.getString("Front"));
                            jdbcconn.commit();
                        } else {
                            Question.setText("No cards to Review !");
                        }
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                },
                _ -> {
                    try {
                        setReviewableCards(jdbcconn);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                }
        );
    }

    private Button createButton(String displayText, double width, double height) {
        Button button = new Button(displayText);
        button.setPrefSize(width, height);

        return button;
    }

    private VBox createVBox() {
        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(25, 25, 25, 25));
        vbox.setAlignment(Pos.BOTTOM_CENTER);

        return vbox;
    }

    private void createWindow(Stage primaryStage, String windowname, Node node, Consumer<Void> acceptaction, Consumer<Void> cancelaction) {
        Stage window = new Stage();
        window.setTitle(windowname);
        window.initModality(Modality.APPLICATION_MODAL);
        window.initOwner(primaryStage);

        if (acceptButton != null) {
            acceptButton.setOnAction(_ -> {
                acceptaction.accept(null);
                window.close();
            });
        }

        if (cancelButton != null) {
            cancelButton.setOnAction(_ -> {
                cancelaction.accept(null);
                window.close();
            });
        }

        window.setScene(new Scene(new StackPane(node)));
        window.sizeToScene();
        window.show();
    }

    private void createWindow(Stage primaryStage, String windowname, Node node, int prefWidth, int prefHeight, Consumer<Void> acceptaction, Consumer<Void> cancelaction) {
        Stage window = new Stage();
        window.setTitle(windowname);
        window.initModality(Modality.APPLICATION_MODAL);
        window.initOwner(primaryStage);

        if (acceptButton != null) {
            acceptButton.setOnAction(_ -> {
                acceptaction.accept(null);
//                window.close();
            });
        }

        if (cancelButton != null) {
            cancelButton.setOnAction(_ -> {
                cancelaction.accept(null);
                window.close();
            });
        }

        window.setScene(new Scene(new StackPane(node), prefWidth, prefHeight));
        window.sizeToScene();
        window.show();
    }

    private Region createRegion() {
        Region region = new Region();
        region.setPrefHeight(Region.USE_COMPUTED_SIZE);
        VBox.setVgrow(region, javafx.scene.layout.Priority.ALWAYS);

        return region;
    }

    private void closePrepStmt(PreparedStatement stmt) throws SQLException {
        if (stmt != null)
            stmt.close();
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