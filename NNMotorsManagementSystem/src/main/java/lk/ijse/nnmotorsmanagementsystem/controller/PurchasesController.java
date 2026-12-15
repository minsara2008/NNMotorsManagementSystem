package lk.ijse.nnmotorsmanagementsystem.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import lk.ijse.nnmotorsmanagementsystem.dao.ProductDAO;
import lk.ijse.nnmotorsmanagementsystem.dao.SupplierDAO;
import lk.ijse.nnmotorsmanagementsystem.model.Product;
import lk.ijse.nnmotorsmanagementsystem.model.SupplierOption;
import lk.ijse.nnmotorsmanagementsystem.service.PurchaseService;
import lk.ijse.nnmotorsmanagementsystem.util.SceneNavigator;
import lk.ijse.nnmotorsmanagementsystem.util.ThemeManager;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseDiagnostics;

public class PurchasesController {

    @FXML private ComboBox<SupplierOption> cmbSupplier;
    @FXML private ComboBox<Product> cmbProduct;
    @FXML private TextField txtQuantity;
    @FXML private TextField txtUnitCost;
    @FXML private TextField txtInvoice;
    @FXML private TextField txtNotes;
    @FXML private TextField txtNewSupplier;
    @FXML private TextField txtNewSupplierPhone;
    @FXML private Label lblStatus;

    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final PurchaseService purchaseService = new PurchaseService();

    @FXML
    private void initialize() {
        loadChoices();
    }

    @FXML
    private void receiveStock() {
        SupplierOption supplier = cmbSupplier.getValue();
        Product product = cmbProduct.getValue();
        if (supplier == null || product == null) {
            showError("Select a supplier and spare part.");
            return;
        }
        try {
            int quantity = Integer.parseInt(txtQuantity.getText().trim());
            BigDecimal unitCost = new BigDecimal(txtUnitCost.getText().trim());
            int updatedQty = purchaseService.receiveStock(supplier.getSupplierId(), product.getProductId(),
                    quantity, unitCost, txtInvoice.getText(), txtNotes.getText());
            lblStatus.setText("Stock received. " + product.getProductName() + " now has " + updatedQty + " unit(s).");
            txtQuantity.clear();
            txtUnitCost.clear();
            txtInvoice.clear();
            txtNotes.clear();
            loadProducts();
        } catch (NumberFormatException exception) {
            showError("Enter a whole-number quantity and a valid unit cost.");
        } catch (SQLException exception) {
            DatabaseDiagnostics.logIfSQLException("receiving stock", exception);
            showError(exception.getMessage());
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    @FXML
    private void addSupplier() {
        String supplierName = txtNewSupplier.getText().trim();
        if (supplierName.isEmpty()) {
            showError("Enter a supplier name.");
            return;
        }
        try {
            supplierDAO.createSupplier(supplierName, txtNewSupplierPhone.getText());
            txtNewSupplier.clear();
            txtNewSupplierPhone.clear();
            loadSuppliers();
            cmbSupplier.getItems().stream()
                    .filter(supplier -> supplier.getSupplierName().equals(supplierName))
                    .findFirst().ifPresent(cmbSupplier::setValue);
            lblStatus.setText("Supplier added.");
        } catch (SQLException exception) {
            DatabaseDiagnostics.logIfSQLException("adding supplier", exception);
            showError("Could not add supplier. The name may already exist.");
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
        Scene scene = ((Node) event.getSource()).getScene();
        ThemeManager.toggle(scene);
    }

    private void loadChoices() {
        loadSuppliers();
        loadProducts();
    }

    private void loadSuppliers() {
        try {
            cmbSupplier.setItems(FXCollections.observableArrayList(supplierDAO.findActiveSuppliers()));
        } catch (SQLException exception) {
            DatabaseDiagnostics.logIfSQLException("loading suppliers", exception);
            lblStatus.setText("Could not load suppliers. Check the database connection.");
        }
    }

    private void loadProducts() {
        try {
            cmbProduct.setItems(FXCollections.observableArrayList(productDAO.searchProducts("", 0, "ALL")));
        } catch (SQLException exception) {
            DatabaseDiagnostics.logIfSQLException("loading products for stock receiving", exception);
            lblStatus.setText("Could not load products. Check the database connection.");
        }
    }

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
