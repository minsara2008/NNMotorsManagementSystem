package lk.ijse.nnmotorsmanagementsystem.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import lk.ijse.nnmotorsmanagementsystem.dao.ProductDAO;
import lk.ijse.nnmotorsmanagementsystem.model.CategoryOption;
import lk.ijse.nnmotorsmanagementsystem.model.Product;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseDiagnostics;
import lk.ijse.nnmotorsmanagementsystem.util.SceneNavigator;
import lk.ijse.nnmotorsmanagementsystem.util.ThemeManager;

public class ProductFormController {

	@FXML private TextField txtSku;
	@FXML private TextField txtProductName;
	@FXML private ComboBox<CategoryOption> cmbCategory;
	@FXML private ComboBox<String> cmbVehicleType;
	@FXML private TextField txtCostPrice;
	@FXML private TextField txtSellingPrice;
	@FXML private TextField txtOpeningQuantity;
	@FXML private TextArea txtDescription;

	private final ProductDAO productDAO = new ProductDAO();
	private Product productToEdit;

	@FXML
	private void initialize() {
		cmbVehicleType.setItems(FXCollections.observableArrayList("MOTORCYCLE", "THREE_WHEELER", "UNIVERSAL"));
		txtOpeningQuantity.setText("0");
		try {
			cmbCategory.setItems(FXCollections.observableArrayList(productDAO.findCategories()));
		} catch (SQLException exception) {
			DatabaseDiagnostics.logIfSQLException("loading product categories", exception);
			showError("Could not load product categories. Check the database connection.");
		}
	}

	public void setProduct(Product product) {
		productToEdit = product;
		txtSku.setText(product.getSku());
		txtProductName.setText(product.getProductName());
		txtDescription.setText(product.getDescription());
		txtCostPrice.setText(product.getCostPrice().toPlainString());
		txtSellingPrice.setText(product.getSellingPrice().toPlainString());
		txtOpeningQuantity.setText(Integer.toString(product.getStockQty()));
		cmbVehicleType.setValue(product.getVehicleType());
		cmbCategory.getItems().stream()
				.filter(category -> category.getCategoryId() == product.getCategoryId())
				.findFirst().ifPresent(cmbCategory::setValue);
	}

	@FXML
	private void saveProduct(ActionEvent event) {
		String sku = txtSku.getText().trim();
		String name = txtProductName.getText().trim();
		CategoryOption category = cmbCategory.getValue();
		String vehicleType = cmbVehicleType.getValue();
		try {
			if (sku.isEmpty() || name.isEmpty() || category == null || vehicleType == null) {
				throw new IllegalArgumentException("Complete SKU, part name, category, and vehicle type.");
			}
			BigDecimal cost = new BigDecimal(txtCostPrice.getText().trim());
			BigDecimal selling = new BigDecimal(txtSellingPrice.getText().trim());
			int openingQty = Integer.parseInt(txtOpeningQuantity.getText().trim());
			if (cost.signum() < 0 || selling.signum() < 0 || openingQty < 0) {
				throw new IllegalArgumentException("Prices and opening quantity cannot be negative.");
			}
			String description = txtDescription.getText().trim();
			if (productToEdit == null) {
				productDAO.createProduct(sku, name, category.getCategoryId(), vehicleType,
						description.isEmpty() ? null : description, cost, selling, openingQty);
			} else {
				productDAO.updateProduct(productToEdit.getProductId(), sku, name, category.getCategoryId(),
						vehicleType, description.isEmpty() ? null : description, cost, selling);
			}
			SceneNavigator.show(event, "/ProductUpdate.fxml");
		} catch (NumberFormatException exception) {
			showError("Enter valid numeric values for prices and opening quantity.");
		} catch (SQLException exception) {
			DatabaseDiagnostics.logIfSQLException("saving spare part", exception);
			showError(exception.getMessage());
		} catch (IllegalArgumentException exception) {
			showError(exception.getMessage());
		} catch (IOException exception) {
			showError("The product was saved, but the product list could not be opened.");
		}
	}

	@FXML
	private void cancel(ActionEvent event) {
		try {
			SceneNavigator.show(event, "/ProductUpdate.fxml");
		} catch (IOException exception) {
			showError("Could not return to the product list.");
		}
	}

	@FXML
	private void showDashboard(ActionEvent event) {
		try {
			SceneNavigator.show(event, "/Dashboard.fxml");
		} catch (IOException exception) {
			showError("Could not open the dashboard.");
		}
	}

	@FXML
	private void toggleTheme(ActionEvent event) {
		ThemeManager.toggle(((Node) event.getSource()).getScene());
	}

	private void showError(String message) {
		new Alert(Alert.AlertType.ERROR, message).showAndWait();
	}
}
