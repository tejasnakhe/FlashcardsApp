package org.example.flashcardsapp;

import javafx.collections.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

public class FlashcardView {
    private BorderPane card;
    private Button exitButton;
    private final FlashcardViewModel viewModel;
    private List<Flashcard> reviewableCards;
    private ObservableList<Flashcard> availableCards;
    private ObservableList<String> deckList;
    private final ObservableList<Node> cardBox = FXCollections.observableArrayList();
    private Map<String, BorderPane> cardMap;
    private int currentCard = 0;
    private java.io.File selectedFile = null;

    public FlashcardView(FlashcardViewModel viewModel) {
        this.viewModel = viewModel;
    }

    public VBox initializeMainWindow(Stage primaryStage) {
        deckList = FXCollections.observableArrayList(viewModel.getDeckList());
        availableCards = FXCollections.observableArrayList(viewModel.getAvailableCards());
        cardMap = new HashMap<>();
        VBox vbox = createVBox();
        cardBox.add(vbox);

        deckList.addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                System.out.println("Listener Called");
                for (Node box : cardBox) {
                    try {
                        buildDeckCards((VBox) box);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                    System.out.println("VBox contents: " + ((VBox) box).getChildren());
                }
            }
        });

        if (!deckList.isEmpty()) {
            refreshList();
            deckList.forEach(deck -> {
                for (Node node : vbox.getChildren()) {
                    if (node instanceof BorderPane borderPane) {
                        // Extract deck name from the BorderPane's text node
                        Text textNode = (Text) borderPane.getLeft();
                        if (textNode.getText().equals(deck)) {
                            borderPane.setOnMouseClicked(event -> {
                                try {
                                    reviewWindow(primaryStage, deck);
                                } catch (SQLException e) {
                                    throw new RuntimeException(e);
                                }
                            });
                        }
                    }
                }
            });
        }

        Button createNewCard = createButton("Create New", 300, 30);
        createNewCard.setOnAction(_ -> createNewCardWindow(vbox));

        Button cardManagement = createButton("Manage Cards", 300, 30);
        cardManagementWindow(primaryStage, cardManagement);

        Button deckManagement = createButton("Manage Decks", 300, 30);
        deckManagementWindow(primaryStage, deckManagement);

        Button exitProgram = createButton("Exit", 300, 30);
        exitProgram.setOnAction(_ -> primaryStage.close());

        // For Development testing only. To be removed in Production.
        Button reset = createButton("Reset", 300, 30);
        reset.setOnAction(_ -> {
            try {
                for (String deck : deckList) {
                    card = cardMap.get(deck);
                    viewModel.resetReviewStatus(!Objects.equals(updateReviewableCards(deck), "0") && !updateReviewableCards(deck).isBlank(), deck);
                    updateReviewableCards(deck);
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });

        Region spacer = createRegion();
        vbox.getChildren().addAll(spacer, createNewCard, cardManagement, deckManagement, reset, exitProgram);

        return vbox;
    }

    private void buildDeckCards(VBox vbox) throws SQLException {
        vbox.getChildren().removeIf(node -> node instanceof BorderPane);
        for (String deck : deckList) {
            card = new BorderPane();
            card.setStyle("-fx-background-color: #eeeeee; " +
                    "-fx-padding: 15px; " +
                    "-fx-border-color: #cccccc; " +
                    "-fx-border-radius: 15px; " +
                    "-fx-background-radius: 15px;");
            card.setLeft(new Text(deck));
            card.setLeft(new Text(deck));
            card.setRight(new Text(viewModel.getTotalReviewableCards(deck)));
            vbox.getChildren().addFirst(card);
            vbox.layout();
            if (!cardMap.containsKey(deck)) {
                cardMap.put(deck, card);
            }
        }
    }

    private void createNewCardWindow(VBox mainWindow) {
        Stage primaryStage = (Stage) mainWindow.getScene().getWindow();
        GridPane grid = createGrid();

        Label cardFront = new Label("Card Front");
        TextField cardFrontText = new TextField();
        Label cardBack = new Label("Card Back");
        TextField cardBackText = new TextField();
        cardBackText.setFont(Font.font("Noto Sans CJK KR", 14));

        Label deckListLabel = new Label("Deck");
        ComboBox<String> deckListMenu = new ComboBox<>(deckList);
        deckListMenu.getItems().add("Create New...");
        deckListMenu.setOnAction(_ -> {
            if ("Create New...".equals(deckListMenu.getValue())) {
                createNewDeckWindow(primaryStage);
                deckListMenu.getItems().remove("Create New...");
                deckListMenu.getItems().add("Create New...");
            }
        });

        Button acceptButton = createButton("Accept", 75, 25);
        Button cancelButton = createButton("Cancel", 75, 25);

        grid.add(cardFront, 0, 1);
        grid.add(cardFrontText, 1, 1);
        grid.add(cardBack, 0, 3);
        grid.add(cardBackText, 1, 3);
        grid.add(deckListLabel, 0, 4);
        grid.add(deckListMenu, 1, 4);
        grid.add(acceptButton, 1, 5);
        grid.add(cancelButton, 2, 5);

        Stage window = createWindow(primaryStage, "New Card", grid);

        acceptButton.setOnAction(_ -> {
            try {
                if (!cardFrontText.getText().isEmpty() && !cardBackText.getText().isEmpty()) {
                    viewModel.createNewCard(cardFrontText.getText(), cardBackText.getText(), deckListMenu.getValue());
                    cardFrontText.clear();
                    cardBackText.clear();
                }
                buildDeckCards(mainWindow);
                updateReviewableCards(deckListMenu.getValue());
//                card.setOnMouseClicked(_ -> {
//                    try {
//                        reviewWindow(primaryStage, "Default");
//                    } catch (SQLException e) {
//                        throw new RuntimeException(e);
//                    }
//                });
                refreshList();
                window.close();
            } catch (SQLException e) {
                showErrorDialog("Duplicate Card Found !!!");
            }
        });
        cancelButton.setOnAction(_ -> window.close());
    }

    private void createNewDeckWindow(Stage primaryStage) {
        GridPane grid = createGrid();
        AtomicReference<String> newDeck = new AtomicReference<>("");

        Button acceptButton = createButton("Accept", 75, 25);
        Button cancelButton = createButton("Cancel", 75, 25);

        Label deckName = new Label("Deck Name:");
        TextField deckNameText = new TextField();
        deckNameText.setPromptText("Type new item here");

        grid.add(deckName, 0, 1);
        grid.add(deckNameText, 1, 1);
        grid.add(acceptButton, 1, 3);
        grid.add(cancelButton, 2, 3);

        Stage window = createWindow(primaryStage, "Create New Deck", grid);

        acceptButton.setOnAction(click -> {
            newDeck.set(deckNameText.getText().trim());
            if (!newDeck.get().isEmpty()) {
                try {
                    viewModel.createNewDeck(newDeck.get());
                    deckList.add(newDeck.get());
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
            window.close();
        });
        cancelButton.setOnAction(_ -> window.close());
    }

    private void cardManagementWindow(Stage primaryStage, Button manageButton) {
        VBox vbox = createVBox();
        exitButton = createButton("Exit", 125, 35);

        refreshCardWindow(vbox); // Populate UI initially

        // ListChangeListener to detect changes and update UI
        availableCards.addListener((ListChangeListener<Flashcard>) _ -> refreshCardWindow(vbox));

        ScrollPane scrollPane = new ScrollPane(vbox);
        scrollPane.setFitToWidth(true);
        scrollPane.setPannable(true);

        manageButton.setOnAction(_ -> {
            Stage window = createWindow(primaryStage, "Manage Cards", scrollPane);
            exitButton.setOnAction(_ -> window.close());
        });
    }

    private void deckManagementWindow(Stage primaryStage, Button manageButton) {
        VBox vbox = createVBox();
        Button closeButton = createButton("Close", 200, 30);

        Button createDeck = createButton("Create New Deck", 200, 30);
        createDeck.setOnAction(_ -> {
            createNewDeckWindow(primaryStage);
        });

        Button importDeck = createButton("Import Deck", 200, 30);
        importDeck.setOnAction(_ -> {
            importWindow(primaryStage);
        });

        Region spacer = createRegion();
        vbox.getChildren().addAll(spacer, createDeck, importDeck, closeButton);
        cardBox.add(vbox);
        if (!deckList.isEmpty()) {
            refreshList();
            deckList.forEach(deck -> {
                for (Node node : vbox.getChildren()) {
                    if (node instanceof BorderPane borderPane) {
                        // Extract deck name from the BorderPane's text node
                        Text textNode = (Text) borderPane.getLeft();
                        if (textNode.getText().equals(deck)) {
                            borderPane.setOnMouseClicked(event -> {
                                selectedDeckManagementWindow(primaryStage, deck);
                            });
                        }
                    }
                }
            });
        }

        manageButton.setOnAction(_ -> {
            Stage window = createWindow(primaryStage, "Manage Decks", vbox, 375, 450);
            closeButton.setOnAction(_ -> window.close());
        });
    }

    private void selectedDeckManagementWindow(Stage primaryStage, String deckname) {
        VBox vbox = createVBox();
        Button closeButton = createButton("Close", 200, 30);

        Button exportDeck = createButton("Export to File", 300, 30);
        exportDeck.setOnAction(_ -> exportWindow(primaryStage, deckname));

        Button deleteDeck = createButton("Delete Deck", 300, 30);

        Region spacer = createRegion();
        vbox.getChildren().addAll(spacer, deleteDeck, exportDeck, closeButton);

        Stage window = createWindow(primaryStage, "Manage " + deckname, vbox, 375, 450);
        deleteDeck.setOnAction(_ -> {
            try {
                viewModel.deleteDeck(deckname);
                deckList.remove(deckname);
                window.close();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
        closeButton.setOnAction(_ -> window.close());
    }

    private void exportWindow(Stage primaryStage, String deckname) {
        GridPane grid = createGrid();
        Button cancelButton = createButton("Cancel", 150, 30);

        Label formatLabel = new Label("Export Format: ");
        ComboBox<String> formatBox = new ComboBox<>();
        formatBox.getItems().addAll("CSV", "JSON");
        formatBox.setValue("CSV");

        Label filePathLabel = new Label("No location selected");
        Button chooseLocationButton = createButton("Choose Location", 150, 30);
        Button exportDeck = createButton("Export", 150, 30);

        grid.add(formatLabel, 0, 0);
        grid.add(formatBox, 1, 0);
        grid.add(filePathLabel, 0, 1);
        grid.add(chooseLocationButton, 0, 2);
        grid.add(exportDeck, 0, 5);
        grid.add(cancelButton, 1, 5);

        Stage window = createWindow(primaryStage, "Export Deck", grid);
        cancelButton.setOnAction(_ -> window.close());

        // Button to allow users to select a file location
        chooseLocationButton.setOnAction(_ -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Select Save Location");

            // Apply file extension based on selected format
            String selectedFormat = formatBox.getValue();
            String extension = selectedFormat.equals("CSV") ? ".csv" : ".json";

            if ("CSV".equals(selectedFormat)) {
                fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            } else {
                fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));
            }

            // Let user select file location
            Stage saveWindow = new Stage();
            selectedFile = fileChooser.showSaveDialog(saveWindow);

            if (selectedFile != null) {
                if (!selectedFile.getName().endsWith(extension)) {
                    selectedFile = new java.io.File(selectedFile.getAbsolutePath() + extension);
                }

                filePathLabel.setText("Selected: " + selectedFile.getAbsolutePath());
                saveWindow.close();
            }
        });

        // Export function runs only if a location has been selected
        exportDeck.setOnAction(_ -> {
            if (selectedFile != null) {
                try {
                    String selectedFormat = formatBox.getValue();
                    if ("CSV".equals(selectedFormat)) {
                        viewModel.exportToCSV(deckname, selectedFile);
                    } else {
                        viewModel.exportToJSON(deckname, selectedFile);
                    }
                    System.out.println("Export successful to: " + selectedFile.getAbsolutePath());
                    window.close();
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            } else {
                System.out.println("Please select a location first.");
            }
        });
    }

    private void importWindow(Stage primaryStage) {
        GridPane grid = createGrid();
        Button cancelButton = createButton("Cancel", 150, 30);

        Label filePathLabel = new Label("No File selected");
        Button chooseLocationButton = createButton("Choose File", 150, 30);
        Button importDeck = createButton("Import", 150, 30);

        grid.add(filePathLabel, 0, 1);
        grid.add(chooseLocationButton, 0, 2);
        grid.add(importDeck, 0, 5);
        grid.add(cancelButton, 1, 5);

        Stage window = createWindow(primaryStage, "Export Deck", grid);
        cancelButton.setOnAction(_ -> {
            selectedFile = null;
            window.close();
        });

        chooseLocationButton.setOnAction(_ -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Select File");

            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));

            // Let user select file
            Stage openWindow = new Stage();
            selectedFile = fileChooser.showOpenDialog(openWindow);

            if (selectedFile != null) {
                filePathLabel.setText("Selected File: " + selectedFile.getAbsolutePath());
                openWindow.close();
            }
        });

        // Import function runs only if a file has been selected
        importDeck.setOnAction(_ -> {
            if (selectedFile != null) {
                try {
                    String selectedFormat = selectedFile.getAbsolutePath();
                    if (selectedFormat.contains("CSV") || selectedFormat.contains("csv")) {
                        viewModel.importFromCSV(selectedFile);
                    } else {
                        viewModel.importFromJSON(selectedFile);
                    }
                    System.out.println("Imported deck successfully from: " + selectedFile.getAbsolutePath());
                    window.close();
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            } else {
                System.out.println("Please select a file to import.");
            }
        });
    }

    // Function to update the VBox when flashcards change
    private void refreshCardWindow(VBox vbox) {
        Region spacer = createRegion();
        HBox exitBox = new HBox(spacer, exitButton);

        vbox.getChildren().clear(); // Remove everything

        for (Flashcard observableCard : availableCards) {
            vbox.getChildren().add(createCardNode(observableCard)); // Add flashcards
        }

        vbox.getChildren().addAll(exitBox);
        VBox.setMargin(exitBox, new Insets(35, 0, 0, 0));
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
                viewModel.deleteCard(observableCard.getCardID());
                updateReviewableCards("Default");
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
        ObservableList<String> deckList = FXCollections.observableArrayList(viewModel.getDeckList());

        GridPane grid = createGrid();

        Label cardFront = new Label("Card Front");
        TextField cardFrontText = new TextField(flashcard.getFront());
        Label cardBack = new Label("Card Back");
        TextField cardBackText = new TextField(flashcard.getBack());

        Label deckListLabel = new Label("Deck");
        ComboBox<String> deckListMenu = new ComboBox<>(deckList);
        deckListMenu.getItems().add("Create New...");
        deckListMenu.setOnAction(_ -> {
            if ("Create New...".equals(deckListMenu.getValue())) {
                createNewDeckWindow(primaryStage);
                deckListMenu.getItems().remove("Create New...");
                deckListMenu.getItems().add("Create New...");
            }
        });

        Button acceptButton = createButton("Accept", 75, 25);
        Button cancelButton = createButton("Cancel", 75, 25);

        grid.add(cardFront, 0, 1);
        grid.add(cardFrontText, 1, 1);
        grid.add(cardBack, 0, 3);
        grid.add(cardBackText, 1, 3);
        grid.add(deckListLabel, 0, 4);
        grid.add(deckListMenu, 1, 4);
        grid.add(acceptButton, 1, 5);
        grid.add(cancelButton, 2, 5);

        Stage window = createWindow(primaryStage, "Edit Card", grid);

        acceptButton.setOnAction(_ -> {
            try {
                if (!cardFrontText.getText().isEmpty() && !cardBackText.getText().isEmpty()) {
                    viewModel.editCard(cardFrontText.getText(), cardBackText.getText(), deckListMenu.getValue(), flashcard.getCardID());
                    flashcard.setFront(cardFrontText.getText());
                    flashcard.setBack(cardBackText.getText());
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            window.close();
            refreshList(); // Update the UI after closing edit window
        });

        cancelButton.setOnAction(_ -> window.close());
    }

    // Refresh the list after edits
    private void refreshList() {
        availableCards.setAll(viewModel.getAvailableCards()); // Updates the ObservableList
        deckList.add(deckList.removeLast());
    }

    private void reviewWindow(Stage primaryStage, String deckname) throws SQLException {
        reviewableCards = viewModel.getReviewableCardInfo(deckname);
        card = cardMap.get(deckname);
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
                    viewModel.setReviewableCards(reviewableCards.get(currentCard).getCardID());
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
                    viewModel.setReviewableCards(reviewableCards.get(currentCard).getCardID());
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
                    viewModel.setReviewableCards(reviewableCards.get(currentCard).getCardID());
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
            if (updateReviewableCards(deckname).isBlank() || Objects.equals(updateReviewableCards(deckname), "0")) {
                card.setOnMouseClicked(_ -> {
                });
            }
            updateReviewableCards(deckname);
            currentCard = 0;
            window.close();
        });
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

    protected String updateReviewableCards(String deckname) {
        try {
            String result = viewModel.getTotalReviewableCards(deckname);
            card.setLeft(new Text(deckname));
            card.setRight(new Text(result));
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

    private void showErrorDialog(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Critical Error");
        alert.setHeaderText("Duplicate Entry");
        alert.setContentText(message);
        alert.showAndWait(); // Shows the error window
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

    private GridPane createGrid() {
        GridPane grid = new GridPane();
        grid.setPadding(new Insets(10, 10, 10, 10));
        grid.setHgap(8);
        grid.setVgap(10);

        return grid;
    }

    private Stage createWindow(Stage primaryStage, String windowname, Node node, int prefWidth, int prefHeight) {
        Stage window = new Stage();
        window.setTitle(windowname);
        window.initModality(Modality.APPLICATION_MODAL);
        window.initOwner(primaryStage);

        window.setScene(new Scene(new StackPane(node), prefWidth, prefHeight));
        window.sizeToScene();
        window.show();

        return window;
    }

    private Stage createWindow(Stage primaryStage, String windowname, Node node) {
        Stage window = new Stage();
        window.setTitle(windowname);
        window.initModality(Modality.APPLICATION_MODAL);
        window.initOwner(primaryStage);

        window.setScene(new Scene(new StackPane(node)));
        window.sizeToScene();
        window.show();

        return window;
    }

    private Region createRegion() {
        Region region = new Region();
        region.setPrefHeight(Region.USE_COMPUTED_SIZE);
        VBox.setVgrow(region, Priority.ALWAYS);
        HBox.setHgrow(region, Priority.ALWAYS);

        return region;
    }
}