package org.example.flashcardsapp;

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

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

public class FlashcardView {
    private BorderPane card;
    private FlashcardViewModel viewModel;

    public FlashcardView(FlashcardViewModel viewModel) {
        this.viewModel = viewModel;
    }

    public VBox initializeMainWindow(Stage primaryStage) {
        Button acceptButton = createButton("Accept", 75, 25);
        Button cancelButton = createButton("Cancel", 75, 25);

        GridPane grid = new GridPane();
        grid.setPadding(new Insets(10, 10, 10, 10));
        grid.setHgap(8);
        grid.setVgap(10);

        Label cardFront = new Label("Card Front");
        TextField cardFrontText = new TextField();
        Label cardBack = new Label("Card Back");
        TextField cardBackText = new TextField();

        grid.add(cardFront, 0, 1);
        grid.add(cardFrontText, 1, 1);
        grid.add(cardBack, 0, 3);
        grid.add(cardBackText, 1, 3);
        grid.add(acceptButton, 1, 4);
        grid.add(cancelButton, 2, 4);

        Button createNewCard = createButton("Create New Card", 300, 30);
        createNewCard.setOnAction(_ -> {
            Stage window = createWindow(primaryStage, "New Card", grid, 350, 140);
            acceptButton.setOnAction(_ -> {
                try {
                    if (!cardFrontText.getText().isEmpty() && !cardBackText.getText().isEmpty()) {
                        viewModel.createNewCard(cardFrontText.getText(), cardBackText.getText());
                        cardFrontText.clear();
                        cardBackText.clear();
                    }
                    updateReviewableCards();
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
                window.close();
            });
            cancelButton.setOnAction(_ -> {
//                try {
//                    jdbcconn.rollback();
//                } catch (SQLException e) {
//                    throw new RuntimeException(e);
//                }
                window.close();
            });
        });

        card = new BorderPane();
        card.setStyle("-fx-background-color: lightgray; -fx-padding: 10px; -fx-border-radius: 5px; -fx-border-color: black;");
        updateReviewableCards();
        card.setOnMouseClicked(event -> reviewWindow(primaryStage));

        Region spacer = createRegion();
        VBox vbox = createVBox();
        vbox.getChildren().addAll(card, spacer, createNewCard);

        return vbox;
    }

    private void reviewWindow(Stage primaryStage) {
        Label Question = new Label("Sample Question");
        Label Answer = new Label("Sample Answer");
        Answer.setVisible(false);
        ResultSet jdbcrs;

        Button nextButton = createButton("Next", 75, 25);
        Button exitButton = createButton("Exit", 75, 25);

//        try {
//            Statement stmt = jdbcconn.createStatement();
//            jdbcrs = stmt.executeQuery("select * from Card");
//
//            if (jdbcrs.next()) {
//                Question.setText(jdbcrs.getString("Front"));
//                Answer.setText(jdbcrs.getString("Back"));
//
//                dao.updateCard(jdbcconn, jdbcrs.getString("Front"));
//                jdbcconn.commit();
//            }
//        } catch (SQLException e) {
//            throw new RuntimeException(e);
//        }
//
//        Button showAnswer = createButton("Show Answer", 300, 30);
//        showAnswer.setOnAction(_ -> Answer.setVisible(true));
//
//        Region spacer = createRegion();
//        HBox hbox = new HBox(50, nextButton, exitButton);
//
//        VBox vbox = createVBox();
//        vbox.getChildren().addAll(Question, Answer, spacer, showAnswer, hbox);
//
//        Stage window = createWindow(primaryStage, "New Card", vbox, 250, 300);
//        nextButton.setOnAction(_ -> {
//            try {
//                Answer.setVisible(false);
//                if (jdbcrs.next()) {
//                    Question.setText(jdbcrs.getString("Front"));
//                    Answer.setText(jdbcrs.getString("Back"));
//                    dao.updateCard(jdbcconn, jdbcrs.getString("Front"));
//                    jdbcconn.commit();
//                } else {
//                    Question.setText("No cards to Review !");
//                }
//            } catch (SQLException e) {
//                throw new RuntimeException(e);
//            }
//        });
//
//        exitButton.setOnAction(_ -> {
//                    try {
//                        setReviewableCards(jdbcconn);
//                    } catch (SQLException e) {
//                        throw new RuntimeException(e);
//                    }
//                    window.close();
//                }
//        );
    }

    protected void updateReviewableCards() {
        try {
            String result = viewModel.updateReviewableCards();

            if (Objects.equals(result, "0") || result == null) {
                card.setLeft(new Text("Cards to Review : "));
                card.setRight(new Text(result));
            } else {
                card.setLeft(new Text("Cards to Review : "));
                card.setRight(new Text(result));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Button createButton(String displayText, double width, double height) {
        Button button = new Button(displayText);
        button.setPrefSize(width, height);

        return button;
    }

    public VBox createVBox() {
        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(25, 25, 25, 25));
        vbox.setAlignment(Pos.BOTTOM_CENTER);

        return vbox;
    }

    public Stage createWindow(Stage primaryStage, String windowname, Node node, int prefWidth, int prefHeight) {
        Stage window = new Stage();
        window.setTitle(windowname);
        window.initModality(Modality.APPLICATION_MODAL);
        window.initOwner(primaryStage);

        window.setScene(new Scene(new StackPane(node), prefWidth, prefHeight));
        window.sizeToScene();
        window.show();

        return window;
    }

    public Region createRegion() {
        Region region = new Region();
        region.setPrefHeight(Region.USE_COMPUTED_SIZE);
        VBox.setVgrow(region, javafx.scene.layout.Priority.ALWAYS);

        return region;
    }
}
