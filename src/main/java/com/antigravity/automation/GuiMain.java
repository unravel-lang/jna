package com.antigravity.automation;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GuiMain extends Application {

    private static final Logger logger = LogManager.getLogger(GuiMain.class);
    private GuiController controller;

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/main.fxml"));
        Parent root = loader.load();
        controller = loader.getController();
        controller.setStage(primaryStage);

        Scene scene = new Scene(root, 800, 600);
        primaryStage.setTitle("Java Desktop Automation - Window Capture");
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(e -> controller.stopCapture());
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
