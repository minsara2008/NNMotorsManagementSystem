package lk.ijse.nnmotorsmanagementsystem;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import lk.ijse.nnmotorsmanagementsystem.util.ThemeManager;


import java.net.URL;

public class NNMotorsManagementSystem extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        URL fxmlUrl = getClass().getResource("/Login.fxml");
        if (fxmlUrl == null) {
            throw new IllegalStateException("Cannot find /Login.fxml on the classpath");
        }

        Parent root = FXMLLoader.load(fxmlUrl);
        stage.setTitle("NN Motors Management System");
        Scene scene = new Scene(root);
        ThemeManager.apply(scene);
        stage.setScene(scene);
        stage.setResizable(true);
        stage.show();
        stage.setMaximized(true); // full-size by default; the user can still restore or resize
    }

    public static void main(String[] args) {
        launch(args);
    }
}