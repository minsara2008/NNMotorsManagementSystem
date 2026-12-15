/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package lk.ijse.nnmotorsmanagementsystem.controller;

/**
 *
 * @author pasin
 */
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import lk.ijse.nnmotorsmanagementsystem.dao.ProductDAO;
import lk.ijse.nnmotorsmanagementsystem.model.CategoryOption;
import lk.ijse.nnmotorsmanagementsystem.model.Product;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseDiagnostics;
import lk.ijse.nnmotorsmanagementsystem.util.SceneNavigator;
import lk.ijse.nnmotorsmanagementsystem.util.ThemeManager;

public class ProductUpdateController {

	@FXML private TextField txtSearch;
	@FXML private ComboBox<CategoryOption> cmbCategoryFilter;
	@FXML private ComboBox<String> cmbVehicleFilter;
	@FXML private TableView<Product> tblProducts;
	@FXML private TableColumn<Product, String> colSku;
	@FXML private TableColumn<Product, String> colName;
	@FXML private TableColumn<Product, String> colCategory;
	@FXML private TableColumn<Product, String> colVehicleType;
	@FXML private TableColumn<Product, String> colStock;
	@FXML private TableColumn<Product, String> colPrice;
	@FXML private Label lblStatus;

	private final ProductDAO productDAO = new ProductDAO();

	@FXML
	private void initialize() {
		colSku.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getSku()));
		colName.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getProductName()));
		colCategory.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getCategoryName()));
		colVehicleType.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getVehicleType()));
		colStock.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Integer.toString(cell.getValue().getStockQty())));
		colPrice.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
				cell.getValue().getSellingPrice().setScale(2).toPlainString()));
		cmbVehicleFilter.setItems(FXCollections.observableArrayList("ALL", "MOTORCYCLE", "THREE_WHEELER", "UNIVERSAL"));
		cmbVehicleFilter.setValue("ALL");
		try {
			cmbCategoryFilter.setItems(FXCollections.observableArrayList(productDAO.findCategories()));
			searchProducts();
		} catch (SQLException exception) {
			DatabaseDiagnostics.logIfSQLException("loading spare parts", exception);
			lblStatus.setText("Could not load catalog data. Check the database connection.");
		}
	}

	@FXML
	private void searchProducts() {
		try {
			CategoryOption category = cmbCategoryFilter.getValue();
			int categoryId = category == null ? 0 : category.getCategoryId();
			String vehicle = cmbVehicleFilter.getValue() == null ? "ALL" : cmbVehicleFilter.getValue();
			List<Product> products = productDAO.searchProducts(txtSearch.getText(), categoryId, vehicle);
			tblProducts.getItems().setAll(products);
			lblStatus.setText(products.size() + " spare part(s)");
		} catch (SQLException exception) {
			DatabaseDiagnostics.logIfSQLException("searching spare parts", exception);
			lblStatus.setText("Could not search products. Check the database connection.");
		}
	}

	@FXML
	private void addProduct(ActionEvent event) {
		openForm(event, null);
	}

	@FXML
	private void editSelected(ActionEvent event) {
		Product selected = tblProducts.getSelectionModel().getSelectedItem();
		if (selected == null) {
			new Alert(Alert.AlertType.WARNING, "Select a spare part to edit.").showAndWait();
			return;
		}
		openForm(event, selected);
	}

	@FXML
	private void deactivateSelected() {
		Product selected = tblProducts.getSelectionModel().getSelectedItem();
		if (selected == null) {
			new Alert(Alert.AlertType.WARNING, "Select a spare part to deactivate.").showAndWait();
			return;
		}
		Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
				"Deactivate " + selected.getProductName() + "? Historical sales will be retained.",
				ButtonType.CANCEL, ButtonType.OK);
		confirmation.setHeaderText("Deactivate spare part");
		if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
			return;
		}
		try {
			productDAO.deactivateProduct(selected.getProductId());
			searchProducts();
		} catch (SQLException exception) {
			DatabaseDiagnostics.logIfSQLException("deactivating spare part", exception);
			new Alert(Alert.AlertType.ERROR, "Could not deactivate the spare part.").showAndWait();
		}
	}

	@FXML
	private void showDashboard(ActionEvent event) {
		try {
			SceneNavigator.show(event, "/Dashboard.fxml");
		} catch (IOException exception) {
			new Alert(Alert.AlertType.ERROR, "Could not open the dashboard.").showAndWait();
		}
	}

	@FXML
	private void toggleTheme(ActionEvent event) {
		ThemeManager.toggle(((Node) event.getSource()).getScene());
	}

	private void openForm(ActionEvent event, Product product) {
		try {
			FXMLLoader loader = new FXMLLoader(getClass().getResource("/ProductForm.fxml"));
			Parent root = loader.load();
			if (product != null) {
				loader.<ProductFormController>getController().setProduct(product);
			}
			Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
			SceneNavigator.setScene(stage, root);
		} catch (IOException exception) {
			new Alert(Alert.AlertType.ERROR, "Could not open the product form.").showAndWait();
		}
	}
}
