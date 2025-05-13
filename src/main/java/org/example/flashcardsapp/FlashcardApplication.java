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

public class FlashcardApplication extends Application {
    private static Connection jdbcconn;
    private FlashcardDAO dao;
    private FlashcardViewModel viewModel;
    private FlashcardView view;

    @Override
    public void start(Stage primaryStage) throws SQLException {
        jdbcconn = DBConnection.getConnection();
        dao = new FlashcardDAO(jdbcconn);
        viewModel = new FlashcardViewModel(dao);
        view = new FlashcardView(viewModel);

        primaryStage.setTitle("Flashcard");
        primaryStage.setScene(new Scene(view.initializeMainWindow(primaryStage), 400, 300));
        primaryStage.sizeToScene();
        primaryStage.show();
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