package org.example.flashcardsapp;

import javafx.collections.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.sql.SQLException;
import java.util.*;

public class FlashcardView {
    private enum windowMode {
        CREATE,
        EDIT
    }

    private enum buildDeckMode {
        MAIN,
        MANAGE_DECK
    }

    private final FlashcardViewModel viewModel;
    private List<Flashcard> reviewableCards;
    private final ObservableMap<Node, buildDeckMode> cardBox = FXCollections.observableHashMap();
    private final Map<String, BorderPane> cardMap = new HashMap<>();
    private int currentCard = 0;
    private File selectedFile = null;

    public FlashcardView(FlashcardViewModel viewModel) {
        this.viewModel = viewModel;
    }

    public VBox initializeMainWindow(Stage primaryStage) {
        VBox menuBox = new VBox();

        VBox vbox = createVBox();
        VBox.setVgrow(vbox, Priority.ALWAYS);
        vbox.setAlignment(Pos.TOP_CENTER);
        vbox.setFillWidth(false);

        MenuItem create = new MenuItem("Create...");
        create.setAccelerator(new KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN));
        create.setOnAction(_ -> createNewObjectWindow(primaryStage, vbox));

        MenuItem exit = new MenuItem("Exit");
        exit.setAccelerator(new KeyCodeCombination(KeyCode.X, KeyCombination.SHORTCUT_DOWN));
        exit.setOnAction(_ -> primaryStage.close());

        Menu file = new Menu("File");
        file.getItems().addAll(create, new SeparatorMenuItem(), exit);
        MenuBar mainMenu = new MenuBar(file);

        cardBox.put(vbox, buildDeckMode.MAIN);

        viewModel.getDeckList().addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                for (Node box : cardBox.keySet()) {
                    try {
                        buildDeckCards((VBox) box, cardBox.get(box));
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        });

        if (!viewModel.getDeckList().isEmpty()) refreshList();

        Button createNew = createButton("Create New", "Create a new Card/Deck", 150, 30);
        createNew.setOnAction(_ -> createNewObjectWindow(primaryStage, vbox));

        Button deckManagement = createButton("Manage Decks", "Manage available Decks", 150, 30);
        deckManagement.setOnAction(_ -> deckManagementWindow(primaryStage));

        Button cardBrowser = createButton("Card Browser", "View/Manage available Cards", 150, 30);
        cardBrowser.setOnAction(_ -> cardBrowserWindow(primaryStage));

        HBox hbox = createHBox(10);
        hbox.setPadding(new Insets(25));
        hbox.getChildren().addAll(createNew, deckManagement, cardBrowser);

        Region spacer = createRegion();
        menuBox.getChildren().addAll(mainMenu, vbox, spacer, hbox);

        return menuBox;
    }

    private void createNewObjectWindow(Stage primaryStage, VBox mainBox) {
        VBox vBox = createVBox();

        Button createCard = createButton("Create Card", "Create a New Card", 300, 30);
        createCard.setOnAction(_ -> createNewCardWindow(mainBox));

        Button createDeck = createButton("Create Deck", "Create a New Deck", 300, 30);
        createDeck.setOnAction(_ -> deckWindow(primaryStage, windowMode.CREATE, null));

        Button closeWindow = createButton("Close", "Close Window", 300, 30);

        vBox.getChildren().addAll(createCard, createDeck, closeWindow);

        Stage window = createWindow(primaryStage, "Create New", vBox);
        closeWindow.setOnAction(_ -> window.close());
    }

    private void buildDeckCards(VBox vbox, buildDeckMode mode) throws SQLException {
        Text totalCardsText = null;

        vbox.getChildren().removeIf(node -> node instanceof BorderPane);
        for (String deck : viewModel.getDeckList()) {
            BorderPane card = new BorderPane();
            card.setStyle("-fx-background-color: #eeeeee; " +
                    "-fx-padding: 5px 20px 5px 20px; " +
                    "-fx-border-color: #cccccc; " +
                    "-fx-border-radius: 35px; " +
                    "-fx-background-radius: 35px;");

            // Set the desired fixed height
            double desiredHeight = 35;
            double desiredWidth = 300;

            // Set preferred, min, and max height to ensure it's exactly 35px tall
            card.setPrefHeight(desiredHeight);
            card.setMinHeight(desiredHeight);
            card.setMaxHeight(desiredHeight);

            card.setPrefWidth(desiredWidth);
            card.setMinWidth(desiredWidth);
            card.setMaxWidth(desiredWidth);

            // --- Left Content (Text) ---
            Text deckText = new Text(deck);
            // It's good practice to explicitly set font size for Text nodes
            // even if using system font, to ensure it fits the small height.
            deckText.setFont(Font.font("Ubuntu Sans", 13)); // Explicitly use "System" font family, 12pt size

            // Wrap the Text in a StackPane to vertically center it
            StackPane leftWrapper = new StackPane(deckText);
            leftWrapper.setAlignment(Pos.CENTER_LEFT); // Center vertically, align left horizontally
            // Ensure wrapper takes full height of the BorderPane slot
            leftWrapper.setMaxHeight(Double.MAX_VALUE);
            card.setLeft(leftWrapper);

            // Update Reviewable Cards
            for (Flashcard availableCard : viewModel.getAvailableCards()) {
                viewModel.updateReviewStatus(availableCard.getCardID());
            }

            switch (mode) {
                case MAIN:
                    totalCardsText = new Text(String.valueOf(viewModel.getTotalReviewableCards(deck)));
                    card.setOnMouseClicked(_ -> {
                        try {
                            reviewWindow((Stage) vbox.getScene().getWindow(), deck);
                        } catch (SQLException e) {
                            throw new RuntimeException("Review Exception Thrown " + e.getMessage());
                        }
                    });
                    break;
                case MANAGE_DECK:
                    totalCardsText = new Text(String.valueOf(viewModel.getTotalCardsByDeck(deck)));
                    card.setOnMouseClicked(_ -> selectedDeckManagementWindow((Stage) vbox.getScene().getWindow(), deck));
                    break;

                default:
                    break;
            }

            // --- Right Content (Text) ---
            assert totalCardsText != null;
            totalCardsText.setFont(Font.font("Ubuntu Sans", 13)); // Explicitly use "System" font family, 12pt size

            // Wrap the Text in a StackPane to vertically center it
            StackPane rightWrapper = new StackPane(totalCardsText);
            rightWrapper.setAlignment(Pos.CENTER_RIGHT); // Center vertically, align right horizontally
            // Ensure wrapper takes full height of the BorderPane slot
            rightWrapper.setMaxHeight(Double.MAX_VALUE);
            card.setRight(rightWrapper);

            vbox.getChildren().addFirst(card);
            vbox.layout();
            if (!cardMap.containsKey(deck)) {
                cardMap.put(deck, card);
            }
        }
    }

    private void reviewWindow(Stage primaryStage, String deckname) throws SQLException {
        reviewableCards = viewModel.getReviewableCardInfo(deckname);
        BorderPane card = cardMap.get(deckname);
        List<Button> buttonList = new ArrayList<>();

        Label Question = new Label("");
        Question.setWrapText(true);
        Label Answer = new Label("");
        Answer.setWrapText(true);
        Answer.setVisible(false);
        updateReviewLabel(reviewableCards, Question, Answer);

        Button repeatButton = createButton("Repeat", 75, 25);
        Button easyButton = createButton("Easy", 75, 25);
        Button okayButton = createButton("Fair", 75, 25);
        Button hardButton = createButton("Hard", 75, 25);
        buttonList.add(repeatButton);
        buttonList.add(easyButton);
        buttonList.add(okayButton);
        buttonList.add(hardButton);

        hideButtons(buttonList);

        Button exitButton = createButton("End Session", 150, 25);
        Button showAnswer = createButton("Show Answer", 300, 30);
        showAnswer.setDisable(reviewableCards.isEmpty());
        showAnswer.setOnAction(_ ->
        {
            Answer.setVisible(true);
            showAnswer.setDisable(true);
            unhideButtons(buttonList);
        });

        Region spacer = createRegion();
        HBox hbox = new HBox(10, easyButton, okayButton, hardButton, repeatButton);

        VBox vbox = createVBox();
        vbox.getChildren().addAll(Question, Answer, spacer, showAnswer, hbox, exitButton);

        Stage window = createWindow(primaryStage, "Card Review", vbox, 350, 300);

        easyButton.setOnAction(_ -> reviewableCardAction(4, showAnswer, buttonList, Question, Answer));

        okayButton.setOnAction(_ -> reviewableCardAction(3, showAnswer, buttonList, Question, Answer));

        hardButton.setOnAction(_ -> reviewableCardAction(1, showAnswer, buttonList, Question, Answer));

        repeatButton.setOnAction(_ -> reviewableCardAction(0, showAnswer, buttonList, Question, Answer));

        exitButton.setOnAction(_ -> {
            boolean confirmEnd = true;
            if (!reviewableCards.isEmpty()) {
                confirmEnd = showAlertDialog(AlertType.CONFIRMATION, "Confirm Session End",
                        "Are you sure you want to end the study session ?. " +
                                "There are Cards left to be reviewed in the current Deck.");
            }

            if (confirmEnd) {
                if (reviewableCards.isEmpty()) {
                    card.setOnMouseClicked(_ -> {
                    });
                }
                refreshList();
                currentCard = 0;
                window.close();
            }
        });
    }

    private void reviewableCardAction(int recallQuality, Button showAnswer, List<Button> buttonList, Label Question, Label Answer) {
        try {
            reviewableCards.get(currentCard).updateFlashcard(recallQuality);

            if (currentCard < reviewableCards.size()) {
                viewModel.setReviewableCards(
                        reviewableCards.get(currentCard).getCardID(),
                        reviewableCards.get(currentCard).getNextReviewDate(),
                        reviewableCards.get(currentCard).getReviewInterval(),
                        reviewableCards.get(currentCard).getRepetitions()
                );
            }
            currentCard++;
            showAnswer.setDisable(currentCard >= reviewableCards.size());
            hideButtons(buttonList);
            updateReviewLabel(reviewableCards, Question, Answer);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private void createNewCardWindow(VBox mainWindow) {
        Stage primaryStage = (Stage) mainWindow.getScene().getWindow();
        VBox vBox = createVBox();
        HBox cfBox = createHBox(10);
        HBox cbBox = createHBox(10);
        HBox dlBox = createHBox(35);
        HBox bBox = createHBox(75);

        Label cardFront = new Label("Card Front");
        TextField cardFrontText = new TextField();
        cardFrontText.setPromptText("Enter Card Front");
        cfBox.getChildren().addAll(cardFront, cardFrontText);

        Label cardBack = new Label("Card Back");
        TextArea cardBackText = new TextArea();
        cardBackText.setPromptText("Enter Card Back");
        cardBackText.setWrapText(true);
        cardBackText.setPrefRowCount(3);
        cardBackText.setPrefColumnCount(11);
        cbBox.getChildren().addAll(cardBack, cardBackText);

        Label deckListLabel = new Label("Deck");
        ComboBox<String> deckListMenu = new ComboBox<>(viewModel.getDeckList());
        deckListMenu.setValue(viewModel.getDeckList().getLast());
        Region dlSpacer = new Region();
        dlSpacer.setMinWidth(40);
        dlBox.getChildren().addAll(deckListLabel, dlSpacer, deckListMenu);

        Button acceptButton = createButton("Accept", 75, 25);
        Button cancelButton = createButton("Cancel", 75, 25);
        bBox.getChildren().addAll(acceptButton, cancelButton);

        Region spacer = new Region();
        spacer.setMinHeight(10);
        vBox.getChildren().addAll(cfBox, cbBox, dlBox, spacer, bBox);
        Stage window = createWindow(primaryStage, "Create New Card", vBox);

        acceptButton.setOnAction(_ -> {
            try {
                if (cardFrontText.getText().isEmpty() || cardBackText.getText().isEmpty()) {
                    showAlertDialog(AlertType.WARNING, "Invalid Card", "Card Front or Card Back cannot be empty");
                    return;
                }

                viewModel.createNewCard(cardFrontText.getText(), cardBackText.getText(), deckListMenu.getValue());
//                buildDeckCards(mainWindow, "Main");
                updateReviewableCards(deckListMenu.getValue());
                refreshList();
                window.close();
            } catch (SQLException e) {
                System.err.println("Duplicate card found: " + e.getMessage());
            }
        });
        cancelButton.setOnAction(_ -> window.close());
    }

    private void cardBrowserWindow(Stage primaryStage) {
        VBox vbox = createVBox();

        ComboBox<String> filterDecks = new ComboBox<>();
        filterDecks.getItems().add("All");
        filterDecks.setValue("All");
        for (String deck : viewModel.getDeckList()) {
            filterDecks.getItems().add(deck);
        }

        TextField searchField = new TextField();
        searchField.prefWidth(500);
        searchField.setPromptText("Type here and press Enter to search.");

        CheckBox caseSensitiveCheck = new CheckBox("Case-Sensitive");
        caseSensitiveCheck.setTooltip(new Tooltip("Choose whether search should be case-sensitive"));

        HBox.setHgrow(searchField, Priority.ALWAYS);
        HBox fBox = createHBox(10);
        fBox.getChildren().addAll(filterDecks, searchField, caseSensitiveCheck);

        TableView<Flashcard> tableView = new TableView<>();
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tableView.setPlaceholder(new Text("No Cards. Add Cards to display content."));
        tableView.setTooltip(new Tooltip("Double-click on a Card to see Card Options"));

        // Front Column
        TableColumn<Flashcard, String> frontColumn = new TableColumn<>("Front");
        frontColumn.setCellValueFactory(new PropertyValueFactory<>("front")); // Binds to Flashcard.frontProperty() or getFront()

        // Back Column
        TableColumn<Flashcard, String> backColumn = new TableColumn<>("Back");
        backColumn.setCellValueFactory(new PropertyValueFactory<>("back")); // Binds to Flashcard.backProperty() or getBack()

        // DeckName Column
        TableColumn<Flashcard, String> deckColumn = new TableColumn<>("Deck");
        deckColumn.setCellValueFactory(new PropertyValueFactory<>("deckName"));

        // Add only the display columns to the TableView
        tableView.getColumns().add(frontColumn);
        tableView.getColumns().add(backColumn);
        tableView.getColumns().add(deckColumn);

        // Bind the TableView's items to the ViewModel's observable list
        tableView.setItems(viewModel.getAvailableCards());

        // Double-click on a row to open the edit window
        tableView.setRowFactory(_ -> {
            TableRow<Flashcard> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2 && (!row.isEmpty())) {
                    Flashcard clickedCard = row.getItem();
                    if (clickedCard != null) {
                        cardManagementWindow(primaryStage, clickedCard);
                    }
                }
            });
            return row;
        });

        filterDecks.setOnAction(_ -> {
            try {
                if (Objects.equals(filterDecks.getValue(), "All")) {
                    viewModel.loadAllCards();
                    tableView.setItems(viewModel.getAvailableCards());
                } else {
                    tableView.setItems(viewModel.getCardsByDeck(filterDecks.getValue()));
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });

        searchField.setOnKeyPressed(keyEvent -> {
            if (keyEvent.getCode() == KeyCode.ENTER) {
                List<Flashcard> flashcards = viewModel.getAvailableCards();
                ObservableList<Flashcard> filteredList = FXCollections.observableArrayList();
                for (Flashcard flashcard : flashcards) {
                    if(caseSensitiveCheck.isSelected()) {
                        if (flashcard.getFront().contains(searchField.getText())) {
                            filteredList.add(flashcard);
                        }
                    } else {
                        String front = flashcard.getFront().toLowerCase();
                        if (front.contains(searchField.getText().toLowerCase())) {
                            filteredList.add(flashcard);
                        }
                    }
                }

                tableView.setItems(filteredList);
            }
        });

        Button clearFilterButton = createButton("Clear All Filters", "Clears all applied filters to the Card Browser",150, 35);
        Button closeButton = createButton("Close", "Close Window", 125, 35);

        HBox cBox = createHBox(30);
        cBox.getChildren().addAll(clearFilterButton, closeButton);

        clearFilterButton.setOnAction(_ -> {
            searchField.setText(null);
            filterDecks.setValue("All");
            tableView.setItems(viewModel.getAvailableCards());
        });

        vbox.getChildren().addAll(fBox, tableView, cBox);

        Stage window = createWindow(primaryStage, "Card Browser", vbox, 750, 500);
        closeButton.setOnAction(_ -> window.close());
    }

    private void cardManagementWindow(Stage primaryStage, Flashcard clickedCard) {
        VBox vBox = createVBox();

        Button editCard = createButton("Edit Card", "Edit selected Card Properties", 300, 30);
        editCard.setOnAction(_ -> editWindow(primaryStage, clickedCard));

        Button deleteCard = createButton("Delete Card", "Delete selected Card", 300, 30);

        Button closeWindow = createButton("Close", "Close Window", 300, 30);

        vBox.getChildren().addAll(editCard, deleteCard, closeWindow);

        Stage window = createWindow(primaryStage, "Manage Card", vBox);
        deleteCard.setOnAction(_ -> {
            boolean confirmDelete = showAlertDialog(AlertType.CONFIRMATION, "Confirm Deletion",
                    "Are you sure you want to delete the " +
                            "\nCard '" + clickedCard.getFront() + " : " + clickedCard.getBack() + "' ?." +
                            "\nThis action is irreversible.");
            if (confirmDelete) {
                try {
                    viewModel.deleteCard(clickedCard.getCardID());
                    refreshList();
                    window.close();
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
        });
        closeWindow.setOnAction(_ -> window.close());
    }

    private void editWindow(Stage primaryStage, Flashcard flashcardToEdit) {
        VBox vBox = new VBox(25);
        vBox.setPadding(new Insets(15, 15, 15, 15));
        GridPane grid = new GridPane();
        grid.setVgap(10);
        grid.setHgap(10);

        Label cardFront = new Label("Card Front");
        TextField cardFrontText = new TextField(flashcardToEdit.getFront());
        Label cardBack = new Label("Card Back");

        TextArea cardBackText = new TextArea(flashcardToEdit.getBack());
        cardBackText.setWrapText(true);
        cardBackText.setPrefRowCount(4);
        cardBackText.setPrefColumnCount(1);

        Label deckListLabel = new Label("Deck");
        ComboBox<String> deckListMenu = new ComboBox<>(viewModel.getDeckList()); // Use the deckList from the View
        deckListMenu.setValue(flashcardToEdit.getDeckName()); // Set current deck

        Button acceptButton = createButton("Accept", 75, 25);
        Button cancelButton = createButton("Cancel", 75, 25);
        HBox hBox = new HBox(40, acceptButton, cancelButton);
        hBox.setAlignment(Pos.BOTTOM_CENTER);

        grid.add(cardFront, 0, 1);
        grid.add(cardFrontText, 1, 1);
        grid.add(cardBack, 0, 3);
        grid.add(cardBackText, 1, 3);
        grid.add(deckListLabel, 0, 4);
        grid.add(deckListMenu, 1, 4);

        vBox.getChildren().addAll(grid, hBox);
        Stage window = createWindow(primaryStage, "Edit Card", vBox);

        acceptButton.setOnAction(_ -> {
            try {
                if (!cardFrontText.getText().isEmpty() && !cardBackText.getText().isEmpty()) {
                    // Call the ViewModel to update the card in the database and ObservableList
                    viewModel.editCard(
                            cardFrontText.getText(),
                            cardBackText.getText(),
                            deckListMenu.getValue(),
                            flashcardToEdit.getCardID()
                    );
                    refreshList();
                    // No need to manually call flashcard.setFront/setBack here in the View
                    // because viewModel.updateCard already does that, which triggers TableView update.
                }
            } catch (SQLException e) {
                System.err.println("Error updating card: " + e.getMessage());
            }
            window.close();
        });

        cancelButton.setOnAction(_ -> window.close());
    }

    private void deckManagementWindow(Stage primaryStage) {
        VBox vbox = createVBox();
        vbox.setFillWidth(false);
        Button closeButton = createButton("Close", "Close Window", 200, 30);

        Button createDeck = createButton("Create New Deck", "Create a New Deck", 200, 30);
        createDeck.setOnAction(_ -> deckWindow(primaryStage, windowMode.CREATE, null));

        Button importDeck = createButton("Import Deck", "Import deck from a CSV/JSON File", 200, 30);
        importDeck.setOnAction(_ -> importWindow(primaryStage));

        Region spacer = createRegion();
        vbox.getChildren().addAll(spacer, createDeck, importDeck, closeButton);
        cardBox.put(vbox, buildDeckMode.MANAGE_DECK);
        if (!viewModel.getDeckList().isEmpty()) refreshList();

        Stage window = createWindow(primaryStage, "Manage Decks", vbox, 375, 450);
        closeButton.setOnAction(_ -> window.close());
    }

    private void deckWindow(Stage primaryStage, windowMode mode, String originalDeckName) {
        VBox vBox = createVBox();
        HBox nBox = createHBox(10);
        HBox dBox = createHBox(10);
        HBox bBox = createHBox(75);

        Label deckNameLabel = new Label("Deck Name");
        TextField deckNameText = new TextField();
        deckNameText.setPromptText("Enter Deck Name");
        nBox.getChildren().addAll(deckNameLabel, deckNameText);

        Label deckDescription = new Label("Description");
        TextArea deckDescriptionText = new TextArea();
        deckDescriptionText.setWrapText(true);
        deckDescriptionText.setPrefRowCount(3);
        deckDescriptionText.setPrefColumnCount(11);
        deckDescriptionText.setPromptText("Enter Description (Optional)");
        dBox.getChildren().addAll(deckDescription, deckDescriptionText);

        Button acceptButton = createButton("Accept", 75, 25);
        Button cancelButton = createButton("Cancel", 75, 25);
        bBox.getChildren().addAll(acceptButton, cancelButton);

        Region spacer = new Region();
        spacer.setMinHeight(10);
        vBox.getChildren().addAll(nBox, dBox, spacer, bBox);

        String windowTitle;
        if (mode == windowMode.EDIT) {
            windowTitle = "Edit Deck";
            deckNameText.setText(originalDeckName);
        } else {
            windowTitle = "Create Deck";
        }

        Stage window = createWindow(primaryStage, windowTitle, vBox);

        switch (mode) {
            case CREATE:
                acceptButton.setOnAction(_ -> {
                    String newDeckName = deckNameText.getText().trim();
                    String newDeckDescription = deckDescriptionText.getText();

                    // Check for Empty Deck Name
                    if (newDeckName.isEmpty()) {
                        showAlertDialog(AlertType.WARNING, "Empty Deck Name",
                                "Deck name cannot be empty. Please enter a name.");
                        return;
                    }

                    // Check for Duplicate Deck Name
                    boolean isValidDeck = true;
                    for (String deck : viewModel.getDeckList()) {
                        if (deckNameText.getText().trim().equalsIgnoreCase(deck)) {
                            isValidDeck = false;
                            break;
                        }
                    }

                    // Create new Deck if Deck Name is valid
                    if (isValidDeck) {
                        try {
                            viewModel.createNewDeck(newDeckName, newDeckDescription);
                            window.close();
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
                    } else {
                        showAlertDialog(AlertType.ERROR, "Invalid Deck", "A deck with the name '" +
                                newDeckName + "' already exists. Please choose a different name.");
                    }
                });
                break;

            case EDIT:
                deckNameText.setText(originalDeckName);
                acceptButton.setOnAction(_ -> {
                    if (!deckNameText.getText().isEmpty()) {
                        try {
                            viewModel.editDeck(originalDeckName, deckNameText.getText(), deckDescriptionText.getText());
                            int Index = -1;
                            for (int i = 0; i < viewModel.getDeckList().size(); i++) {
                                if (viewModel.getDeckList().get(i).equals(originalDeckName)) {
                                    Index = i;
                                    break;
                                }
                            }
                            if (Index != -1) {
                                viewModel.getDeckList().set(Index, deckNameText.getText());
                            }
                            window.close();
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
                    }
                });
                break;
        }
        cancelButton.setOnAction(_ -> window.close());
    }

    private void selectedDeckManagementWindow(Stage primaryStage, String deckName) {
        VBox vbox = createVBox();
        Button closeButton = createButton("Close", "Close Window", 200, 30);

        Button editDeck = createButton("Edit Deck", "Edit selected Deck", 200, 30);
        Button deleteDeck = createButton("Delete Deck", "Delete selected Deck", 200, 30);

        if (deckName.equals("Default")) {
            editDeck.setDisable(true);
            deleteDeck.setDisable(true);
        }

        Button exportDeck = createButton("Export to File", "Export selected Deck as a CSV/JSON File", 200, 30);
        exportDeck.setOnAction(_ -> exportWindow(primaryStage, deckName));

        Region spacer = createRegion();
        vbox.getChildren().addAll(spacer, editDeck, deleteDeck, exportDeck, closeButton);

        Stage window = createWindow(primaryStage, "Manage " + deckName, vbox, 300, 200);

        editDeck.setOnAction(_ -> deckWindow(primaryStage, windowMode.EDIT, deckName));

        deleteDeck.setOnAction(_ -> {
            boolean confirmDelete = showAlertDialog(AlertType.CONFIRMATION, "Confirm Deletion",
                    "Are you sure you want to delete the " +
                            "\nDeck '" + deckName + "' ?. " +
                            "\nThis action is irreversible.");
            if (confirmDelete) {
                try {
                    // Transfer all cards from the deck being deleted to the 'Default' deck
                    for (Flashcard card : viewModel.getAvailableCards()) {
                        if (card.getDeckName().equals(deckName)) {
                            viewModel.editCard(card.getFront(),
                                    card.getBack(),
                                    "Default",
                                    card.getCardID());
                        }
                    }

                    // Delete deck
                    viewModel.deleteDeck(deckName);
                    window.close();
                } catch (SQLException e) {
                    System.err.println("Error deleting deck: " + e.getMessage());
                }
            }
        });
        closeButton.setOnAction(_ -> window.close());
    }

    private void exportWindow(Stage primaryStage, String deckName) {
        VBox vBox = createVBox();
        HBox fBox = createHBox(15);
        HBox bBox = createHBox(20);

        Label filePathLabel = new Label("No location selected for Export");
        filePathLabel.setFont(new Font(14));

        Label formatLabel = new Label("Export Format :");
        ComboBox<String> formatBox = new ComboBox<>();
        formatBox.getItems().addAll("CSV", "JSON");
        formatBox.setValue("CSV");
        Button chooseLocationButton = createButton("Choose Location", 150, 30);
        fBox.getChildren().addAll(formatLabel, formatBox);

        Button exportDeck = createButton("Export", 150, 30);
        Button cancelButton = createButton("Cancel", 150, 30);

        Region bspacer = new Region();
        bspacer.setMinHeight(10);

        bBox.getChildren().addAll(exportDeck, cancelButton);
        vBox.getChildren().addAll(filePathLabel, chooseLocationButton, fBox, bspacer, bBox);

        Stage window = createWindow(primaryStage, "Export Deck", vBox);
        cancelButton.setOnAction(_ -> window.close());

        // Button to allow users to select a file location
        chooseLocationButton.setOnAction(_ -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Select Save Location");
            fileChooser.setInitialFileName(deckName);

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
                    selectedFile = new File(selectedFile.getAbsolutePath() + extension);
                }

                filePathLabel.setText(selectedFile.getAbsolutePath());
                filePathLabel.setTooltip(new Tooltip(selectedFile.getAbsolutePath()));
                saveWindow.close();
            }
        });

        // Export function runs only if a location has been selected
        exportDeck.setOnAction(_ -> {
            if (selectedFile != null) {
                try {
                    String selectedFormat = formatBox.getValue();
                    if ("CSV".equals(selectedFormat)) {
                        viewModel.exportToCSV(deckName, selectedFile);
                    } else {
                        viewModel.exportToJSON(deckName, selectedFile);
                    }
                    System.out.println("Export successful to: " + selectedFile.getAbsolutePath());
                    window.close();
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            } else {
                showAlertDialog(AlertType.WARNING, "No Location Selected", "Select a location first.");
            }
        });
    }

    private void importWindow(Stage primaryStage) {
        VBox vBox = createVBox();
        HBox hBox = createHBox(20);

        Label filePathLabel = new Label("No File selected for Import");
        filePathLabel.setFont(new Font(14));

        Button chooseLocationButton = createButton("Choose File", 150, 30);
        Button importDeck = createButton("Import", 150, 30);
        Button cancelButton = createButton("Cancel", 150, 30);

        Region spacer = new Region();
        spacer.setMinHeight(20);
        hBox.getChildren().addAll(importDeck, cancelButton);
        vBox.getChildren().addAll(filePathLabel, chooseLocationButton, spacer, hBox);

        Stage window = createWindow(primaryStage, "Import Deck", vBox);
        cancelButton.setOnAction(_ -> {
            selectedFile = null;
            window.close();
        });

        chooseLocationButton.setOnAction(_ -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Select File");

            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Supported File Types", "*.csv", "*.json"));
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));

            // Let user select file
            Stage openWindow = new Stage();
            selectedFile = fileChooser.showOpenDialog(openWindow);

            if (selectedFile != null) {
                filePathLabel.setText(selectedFile.getAbsolutePath());
                filePathLabel.setTooltip(new Tooltip(selectedFile.getAbsolutePath()));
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
                showAlertDialog(AlertType.WARNING, "No File Selected", "Select a file to Import.");
            }
        });
    }

    // Refresh the list after edits
    private void refreshList() {
        viewModel.getDeckList().add(viewModel.getDeckList().removeLast());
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

    protected void updateReviewableCards(String deckname) {
        BorderPane card = new BorderPane();
        try {
            String result = viewModel.getTotalReviewableCards(deckname);
            card.setLeft(new Text(deckname));
            card.setRight(new Text(result));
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

    private Boolean showAlertDialog(AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        // Get the DialogPane of the alert
        DialogPane dialogPane = alert.getDialogPane();

        // Look up the Label node that displays the content text & apply the desired inline CSS style to it.
        Label contentLabel = (Label) dialogPane.lookup(".content.label");
        if (contentLabel != null) {
            contentLabel.setStyle("-fx-font-size: 14px;"); // Adjust font size and weight as needed
            // You can add more styles, e.g., "-fx-font-family: 'Arial'; -fx-text-fill: #333;"
        }

        // Show the dialog and wait for user response
        Optional<ButtonType> result = alert.showAndWait();

        // Check which button was pressed and return true if OK, false otherwise
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    private Button createButton(String displayText, double width, double height) {
        Button button = new Button(displayText);
        button.setPrefSize(width, height);
        button.setStyle("-fx-background-color: #eeeeee; " +
                "-fx-border-color: #B3B3B3; " +
                "-fx-border-radius: 11px; " +
                "-fx-background-radius: 11px;");

        return button;
    }

    private Button createButton(String displayText, String tooltip, double width, double height) {
        Button button = new Button(displayText);
        button.setTooltip(new Tooltip(tooltip));
        button.setPrefSize(width, height);
        button.setStyle("-fx-background-color: #eeeeee; " +
                "-fx-border-color: #B3B3B3; " +
                "-fx-border-radius: 11px; " +
                "-fx-background-radius: 11px;");

        return button;
    }

    private VBox createVBox() {
        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(25, 25, 25, 25));
        vbox.setAlignment(Pos.CENTER);

        return vbox;
    }

    private HBox createHBox(int prefWidth) {
        HBox hBox = new HBox(prefWidth);
        hBox.setAlignment(Pos.CENTER);

        return hBox;
    }

    private Stage createWindow(Stage primaryStage, String windowname, Node node, int prefWidth, int prefHeight) {
        Stage window = new Stage();
        window.setTitle(windowname);
        window.initModality(Modality.APPLICATION_MODAL);
        window.initOwner(primaryStage);

        Scene scene = new Scene(new StackPane(node), prefWidth, prefHeight);
//        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());

        window.setScene(scene);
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