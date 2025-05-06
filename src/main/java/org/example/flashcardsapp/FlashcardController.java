package org.example.flashcardsapp;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class FlashcardController {
    @FXML
    private Label welcomeText;

    @FXML
    protected void onHelloButtonClick() {
        welcomeText.setText("Welcome to JavaFX Application!");
    }
}