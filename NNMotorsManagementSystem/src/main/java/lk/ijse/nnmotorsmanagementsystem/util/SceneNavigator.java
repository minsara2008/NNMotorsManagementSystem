package lk.ijse.nnmotorsmanagementsystem.util;

import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class SceneNavigator {

	private SceneNavigator() {
	}

	public static void show(ActionEvent event, String resourcePath) throws IOException {
		FXMLLoader loader = new FXMLLoader(SceneNavigator.class.getResource(resourcePath));
		Parent root = loader.load();
		Node source = (Node) event.getSource();
		Stage stage = (Stage) source.getScene().getWindow();
		setScene(stage, root);
	}

	public static void setScene(Stage stage, Parent root) {
		boolean maximized = stage.isMaximized();
		Scene currentScene = stage.getScene();
		double width = currentScene == null ? -1 : currentScene.getWidth();
		double height = currentScene == null ? -1 : currentScene.getHeight();
		Scene scene = width > 0 && height > 0
				? new Scene(root, width, height)
				: new Scene(root);
		ThemeManager.apply(scene);
		stage.setScene(scene);
		if (maximized) {
			stage.setMaximized(true);
		}
	}
}
