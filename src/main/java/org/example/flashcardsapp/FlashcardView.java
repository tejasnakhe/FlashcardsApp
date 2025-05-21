package org.example.flashcardsapp;

import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class FlashcardView {
    private BorderPane card;
    private final FlashcardViewModel viewModel;
    private List<Flashcard> reviewableCards;
    private ObservableList<Flashcard> availableCards;
    private int currentCard = 0;

    public FlashcardView(FlashcardViewModel viewModel) {
        this.viewModel = viewModel;
    }

    public VBox initializeMainWindow(Stage primaryStage) {
        Button createNewCard = createButton("Create New Card", 300, 30);
        createNewCardWindow(primaryStage, createNewCard);

        Button cardManagement = createButton("Manage Cards", 300, 30);
        cardManagementWindow(primaryStage, cardManagement);

        Button exitProgram = createButton("Exit", 300, 30);
        exitProgram.setOnAction(_ -> primaryStage.close());

        card = new BorderPane();
        card.setStyle("-fx-background-color: #eeeeee; " +
                "-fx-padding: 15px; " +
                "-fx-border-color: #cccccc; " +
                "-fx-border-radius: 10px; " +
                "-fx-background-radius: 10px;");
//        card.setStyle("-fx-background-color: lightgray; -fx-padding: 10px; -fx-border-radius: 5px; -fx-border-color: black;");
        if (!updateReviewableCards().isBlank() && !Objects.equals(updateReviewableCards(), "0")) {
            card.setOnMouseClicked(_ -> reviewWindow(primaryStage));
        }

        Region spacer = createRegion();
        VBox vbox = createVBox();
        vbox.getChildren().addAll(card, spacer, createNewCard, cardManagement, exitProgram);

        return vbox;
    }

    private void createNewCardWindow(Stage primaryStage, Button createNewButton) {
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

        createNewButton.setOnAction(_ -> {
            Stage window = createWindow(primaryStage, "New Card", grid, 350, 140);
            acceptButton.setOnAction(_ -> {
                try {
                    if (!cardFrontText.getText().isEmpty() && !cardBackText.getText().isEmpty()) {
                        viewModel.createNewCard(cardFrontText.getText(), cardBackText.getText());
                        cardFrontText.clear();
                        cardBackText.clear();
                        viewModel.commitAction();
                    }
                    updateReviewableCards();
                    refreshList();
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
                window.close();
            });
            cancelButton.setOnAction(_ -> {
                try {
                    viewModel.rollbackAction();
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
                window.close();
            });
        });
    }

    private void cardManagementWindow(Stage primaryStage, Button manageButton) {
        availableCards = FXCollections.observableArrayList(viewModel.getAvailableCards());

        VBox vbox = createVBox();
        Button exitButton = createButton("Exit", 125, 35);
        Region spacer = createRegion();
        HBox exitBox = new HBox(spacer, exitButton);

        updateVBox(vbox); // Populate UI initially

        // ListChangeListener to detect changes and update UI
        availableCards.addListener((ListChangeListener<Flashcard>) _ -> updateVBox(vbox));

        vbox.getChildren().addAll(exitBox);
        VBox.setMargin(exitBox, new Insets(35, 0, 0, 0));

        ScrollPane scrollPane = new ScrollPane(vbox);
        scrollPane.setFitToWidth(true);
        scrollPane.setPannable(true);

        manageButton.setOnAction(_ -> {
            Stage window = createWindow(primaryStage, "Manage Cards", scrollPane);
            exitButton.setOnAction(_ -> window.close());
        });
    }

    // Function to update the VBox when flashcards change
    private void updateVBox(VBox vbox) {
        Node exitBox = vbox.getChildren().stream()
                .filter(node -> node instanceof HBox)
                .findFirst()
                .orElse(null); // Keep reference to exitBox

        vbox.getChildren().clear(); // Remove everything

        for (Flashcard observableCard : availableCards) {
            vbox.getChildren().add(createCardNode(observableCard)); // Add flashcards
        }

        if (exitBox != null) {
            vbox.getChildren().add(exitBox); // Re-add exitBox
        }
    }

    // Function to create UI nodes for each flashcard
    private Node createCardNode(Flashcard observableCard) {
        HBox editcard = new HBox(10);
        editcard.setPrefWidth(500);

        Label Title = new Label(observableCard.getFront());
        Region spacer = createRegion();

        Button editButton = createButton("Edit", 50, 25);
        editButton.setOnAction(_ -> editWindow(editcard, observableCard));

        Button removeButton = createButton("Remove", 75, 25);
        removeButton.setOnAction(_ -> {
            try {
                viewModel.deleteCard(observableCard.getFront());
                updateReviewableCards();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            refreshList();
        });

        editcard.getChildren().addAll(Title, spacer, editButton, removeButton);
        editcard.setStyle("-fx-background-color: #eeeeee; " +
                "-fx-padding: 15px; " +
                "-fx-border-color: #cccccc; " +
                "-fx-border-radius: 15px; " +
                "-fx-background-radius: 15px;");
        return editcard;
    }

    // Edit window where changes are made
    private void editWindow(HBox editcard, Flashcard flashcard) {
        Stage primaryStage = (Stage) editcard.getScene().getWindow();

        GridPane grid = new GridPane();
        grid.setPadding(new Insets(10, 10, 10, 10));
        grid.setHgap(8);
        grid.setVgap(10);

        Label cardFront = new Label("Card Front");
        TextField cardFrontText = new TextField(flashcard.getFront());
        Label cardBack = new Label("Card Back");
        TextField cardBackText = new TextField(flashcard.getBack());

        Button acceptButton = createButton("Accept", 75, 25);
        Button cancelButton = createButton("Cancel", 75, 25);

        grid.add(cardFront, 0, 1);
        grid.add(cardFrontText, 1, 1);
        grid.add(cardBack, 0, 3);
        grid.add(cardBackText, 1, 3);
        grid.add(acceptButton, 1, 4);
        grid.add(cancelButton, 2, 4);

        Stage window = createWindow(primaryStage, "Edit Card", grid, 350, 140);

        acceptButton.setOnAction(_ -> {
            try {
                if (!cardFrontText.getText().isEmpty() && !cardBackText.getText().isEmpty()) {
                    viewModel.editCard(flashcard.getFront(), cardFrontText.getText(), cardBackText.getText());
                    flashcard.setFront(cardFrontText.getText());
                    flashcard.setBack(cardBackText.getText());
                    viewModel.commitAction();
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            window.close();
            refreshList(); // Update the UI after closing edit window
        });

        cancelButton.setOnAction(_ -> {
            try {
                viewModel.rollbackAction();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            window.close();
        });
    }

    // Refresh the list after edits
    private void refreshList() {
        availableCards.setAll(viewModel.getAvailableCards()); // Updates the ObservableList
    }

//    private void cardManagementWindow(Stage primaryStage, Button manageButton) {
//        reviewableCards = viewModel.getAvailableCards();
//
//        VBox vbox = createVBox();
//        Button exitButton = createButton("Exit", 125, 35);
//        Region spacer = createRegion();
//        HBox exitBox = new HBox(spacer, exitButton);
//
//        for (Flashcard reviewableCard : reviewableCards) {
//            BorderPane editcard = new BorderPane();
//            HBox buttonBox = new HBox();
//            Button editButton = createButton("Edit", 50, 25);
//            editButton.setOnAction(_ -> editWindow(primaryStage, reviewableCard));
//            Button removeButton = createButton("Remove", 75, 25);
//            buttonBox.setSpacing(10);
//            buttonBox.getChildren().addAll(editButton, removeButton);
//            editcard.setRight(buttonBox);
//            editcard.setLeft(new Text(reviewableCard.getFront()));
//            editcard.setStyle("-fx-background-color: #eeeeee; " +
//                    "-fx-padding: 15px; " +
//                    "-fx-border-color: #cccccc; " +
//                    "-fx-border-radius: 15px; " +
//                    "-fx-background-radius: 15px;");
//
//            vbox.getChildren().add(editcard);
//        }
//
//        vbox.getChildren().addAll(exitBox);
//        VBox.setMargin(exitBox, new Insets(35, 0, 0, 0));
//
//        ScrollPane scrollPane = new ScrollPane(vbox);
//        scrollPane.setFitToWidth(true); // Makes sure the labels stretch to fit width
//        scrollPane.setPannable(true);   // Allows touch-based scrolling (optional)
//
//        manageButton.setOnAction(_ -> {
//            Stage window = createWindow(primaryStage, "Manage Cards", scrollPane, 425, 490);
//            exitButton.setOnAction(_ -> window.close());
//        });
//    }
//
//    private void editWindow(Stage primaryStage, Flashcard editcard) {
//        GridPane grid = new GridPane();
//        grid.setPadding(new Insets(10, 10, 10, 10));
//        grid.setHgap(8);
//        grid.setVgap(10);
//
//        Label cardFront = new Label("Card Front");
//        TextField cardFrontText = new TextField(editcard.getFront());
//        Label cardBack = new Label("Card Back");
//        TextField cardBackText = new TextField(editcard.getBack());
//
//        Button acceptButton = createButton("Accept", 75, 25);
//        Button cancelButton = createButton("Cancel", 75, 25);
//
//        grid.add(cardFront, 0, 1);
//        grid.add(cardFrontText, 1, 1);
//        grid.add(cardBack, 0, 3);
//        grid.add(cardBackText, 1, 3);
//        grid.add(acceptButton, 1, 4);
//        grid.add(cancelButton, 2, 4);
//
//        Stage window = createWindow(primaryStage, "Edit Card", grid, 350, 140);
//
//        acceptButton.setOnAction(_ -> {
//                try {
//                    if (!cardFrontText.getText().isEmpty() && !cardBackText.getText().isEmpty()) {
//                        viewModel.editCard(editcard.getFront(), cardFrontText.getText(), cardBackText.getText());
//                        editcard.setFront(cardFrontText.getText());
//                        editcard.setBack(cardBackText.getText());
//                        cardFrontText.clear();
//                        cardBackText.clear();
//                        viewModel.commitAction();
//                    }
//                    updateReviewableCards();
//                } catch (SQLException e) {
//                    throw new RuntimeException(e);
//                }
//            window.close();
//        });
//        cancelButton.setOnAction(_ -> {
//            try {
//                viewModel.rollbackAction();
//            } catch (SQLException e) {
//                throw new RuntimeException(e);
//            }
//            window.close();
//        });
//    }

    private void reviewWindow(Stage primaryStage) {
        reviewableCards = viewModel.getReviewableCardInfo();
        List<Button> buttonList = new ArrayList<>();

        Label Question = new Label("");
        Label Answer = new Label("");
        Answer.setVisible(false);
        updateReviewLabel(reviewableCards, Question, Answer);

        Button repeatButton = createButton("Repeat", 75, 25);
        Button easyButton = createButton("Easy", 75, 25);
        Button okayButton = createButton("Okay", 75, 25);
        Button hardButton = createButton("Hard", 75, 25);
        buttonList.add(repeatButton);
        buttonList.add(easyButton);
        buttonList.add(okayButton);
        buttonList.add(hardButton);

        hideButtons(buttonList);

        Button exitButton = createButton("Exit", 75, 25);
        Button showAnswer = createButton("Show Answer", 300, 30);
        showAnswer.setOnAction(_ ->
        {
            Answer.setVisible(true);
            showAnswer.setDisable(true);
            unhideButtons(buttonList);
        });

        Region spacer = createRegion();
        HBox hbox = new HBox(10, repeatButton, easyButton, okayButton, hardButton);

        VBox vbox = createVBox();
        vbox.getChildren().addAll(Question, Answer, spacer, showAnswer, hbox, exitButton);

        Stage window = createWindow(primaryStage, "Card Review", vbox, 350, 300);

        repeatButton.setOnAction(_ -> {
            showAnswer.setDisable(currentCard >= reviewableCards.size());
            Answer.setVisible(false);
            hideButtons(buttonList);
        });

        easyButton.setOnAction(_ -> {
            try {
                if (currentCard < reviewableCards.size()) {
                    viewModel.setReviewableCards(reviewableCards.get(currentCard).getFront());
                    viewModel.commitAction();
                }
                currentCard++;
                showAnswer.setDisable(currentCard >= reviewableCards.size());
                hideButtons(buttonList);
                updateReviewLabel(reviewableCards, Question, Answer);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });

        okayButton.setOnAction(_ -> {
            try {
                if (currentCard < reviewableCards.size()) {
                    viewModel.setReviewableCards(reviewableCards.get(currentCard).getFront());
                    viewModel.commitAction();
                }
                currentCard++;
                showAnswer.setDisable(currentCard >= reviewableCards.size());
                hideButtons(buttonList);
                updateReviewLabel(reviewableCards, Question, Answer);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });

        hardButton.setOnAction(_ -> {
            try {
                if (currentCard < reviewableCards.size()) {
                    viewModel.setReviewableCards(reviewableCards.get(currentCard).getFront());
                    viewModel.commitAction();
                }
                currentCard++;
                showAnswer.setDisable(currentCard >= reviewableCards.size());
                hideButtons(buttonList);
                updateReviewLabel(reviewableCards, Question, Answer);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });

        exitButton.setOnAction(_ -> {
                    if (updateReviewableCards().isBlank() || Objects.equals(updateReviewableCards(), "0")) {
                        card.setOnMouseClicked(_ -> {
                        });
                    }
                    updateReviewableCards();
                    currentCard = 0;
                    window.close();
                }
        );
    }

    protected void updateReviewLabel(List<Flashcard> reviewableCards, Label front, Label back) {
        back.setVisible(false);
        if (!reviewableCards.isEmpty() && currentCard < reviewableCards.size() &&
                !reviewableCards.get(currentCard).getFront().isBlank() && !reviewableCards.get(currentCard).getBack().isBlank()) {
            front.setText(reviewableCards.get(currentCard).getFront());
            back.setText(reviewableCards.get(currentCard).getBack());
        } else {
            front.setText("No cards to Review !");
        }
    }

    protected String updateReviewableCards() {
        try {
            String result = viewModel.getTotalReviewableCards();

            if (Objects.equals(result, "0") || result == null) {
                card.setLeft(null);
                card.setRight(null);
                card.setCenter(new Text("No Cards to Review"));
            } else {
                card.setLeft(new Text("All"));
                card.setRight(new Text(result));
                card.setCenter(null);
            }
            return result;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    protected void hideButtons(List<Button> buttons) {
        for (Button button : buttons) {
            button.setVisible(false);
        }
    }

    protected void unhideButtons(List<Button> buttons) {
        for (Button button : buttons) {
            button.setVisible(true);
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

    public Stage createWindow(Stage primaryStage, String windowname, Node node) {
        Stage window = new Stage();
        window.setTitle(windowname);
        window.initModality(Modality.APPLICATION_MODAL);
        window.initOwner(primaryStage);

        window.setScene(new Scene(new StackPane(node)));
        window.sizeToScene();
        window.show();

        return window;
    }

    public Region createRegion() {
        Region region = new Region();
        region.setPrefHeight(Region.USE_COMPUTED_SIZE);
        VBox.setVgrow(region, Priority.ALWAYS);
        HBox.setHgrow(region, Priority.ALWAYS);

        return region;
    }
}