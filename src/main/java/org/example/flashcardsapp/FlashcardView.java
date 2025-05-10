package org.example.flashcardsapp;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class FlashcardView {

    public static Button createButton(String displayText, double width, double height) {
        Button button = new Button(displayText);
        button.setPrefSize(width, height);

        return button;
    }

    public static VBox createVBox() {
        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(25, 25, 25, 25));
        vbox.setAlignment(Pos.BOTTOM_CENTER);

        return vbox;
    }

    public static Stage createWindow(Stage primaryStage, String windowname, Node node, int prefWidth, int prefHeight) {
        Stage window = new Stage();
        window.setTitle(windowname);
        window.initModality(Modality.APPLICATION_MODAL);
        window.initOwner(primaryStage);

        window.setScene(new Scene(new StackPane(node), prefWidth, prefHeight));
        window.sizeToScene();
        window.show();

        return window;
    }

    public static Region createRegion() {
        Region region = new Region();
        region.setPrefHeight(Region.USE_COMPUTED_SIZE);
        VBox.setVgrow(region, javafx.scene.layout.Priority.ALWAYS);

        return region;
    }
}
