package lk.ijse.nnmotorsmanagementsystem.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.stage.FileChooser;
import lk.ijse.nnmotorsmanagementsystem.dao.ProductDAO;
import lk.ijse.nnmotorsmanagementsystem.model.SaleResult;
import lk.ijse.nnmotorsmanagementsystem.model.SellableProduct;
import lk.ijse.nnmotorsmanagementsystem.service.SaleService;
import lk.ijse.nnmotorsmanagementsystem.util.SceneNavigator;
import lk.ijse.nnmotorsmanagementsystem.util.ThemeManager;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseDiagnostics;

public class SalesController {

    @FXML
    private ComboBox<SellableProduct> cmbProduct;
    @FXML
    private ComboBox<String> cmbPayment;
    @FXML
    private Spinner<Integer> spnQuantity;
    @FXML
    private Label lblTotal;
    @FXML
    private Label lblSaleStatus;
    @FXML
    private Button btnExportReceipt;

    private final ProductDAO productDAO = new ProductDAO();
    private final SaleService saleService = new SaleService();
    private SaleResult lastSale;
    private int lastQuantity;
    private String lastPaymentMethod;

    @FXML
    private void initialize() {
        spnQuantity.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100000, 1));
        cmbPayment.setItems(FXCollections.observableArrayList("CASH", "CARD"));
        cmbProduct.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> updateTotal());
        spnQuantity.valueProperty().addListener((observable, oldValue, newValue) -> updateTotal());
        cmbPayment.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> updateTotal());
        loadProducts();
    }

    @FXML
    private void updateTotal() {
        SellableProduct product = cmbProduct.getValue();
        Integer quantity = spnQuantity.getValue();
        if (product == null || quantity == null) {
            lblTotal.setText("Total: LKR 0.00");
            return;
        }
        BigDecimal total = product.getSellingPrice().multiply(BigDecimal.valueOf(quantity));
        lblTotal.setText("Total: LKR " + total.setScale(2).toPlainString());
    }

    @FXML
    private void completeSale() {
        SellableProduct product = cmbProduct.getValue();
        String paymentMethod = cmbPayment.getValue();
        Integer quantity = spnQuantity.getValue();
        if (product == null || paymentMethod == null || quantity == null) {
            new Alert(Alert.AlertType.WARNING, "Select a spare part, quantity, and payment method.").showAndWait();
            return;
        }
        try {
            lastSale = saleService.recordSale(product.getProductId(), quantity, paymentMethod);
            lastQuantity = quantity;
            lastPaymentMethod = paymentMethod;
            btnExportReceipt.setDisable(false);
            lblSaleStatus.setText("Receipt " + lastSale.getReceiptNo() + " recorded.");
            new Alert(Alert.AlertType.INFORMATION,
                    "Sale recorded. Receipt " + lastSale.getReceiptNo() + "\nTotal: LKR "
                    + lastSale.getTotal().setScale(2).toPlainString()).showAndWait();
            if (lastSale.isLowStock()) {
                new Alert(Alert.AlertType.WARNING,
                        "LOW STOCK: " + lastSale.getProductName() + ": Only "
                        + lastSale.getRemainingQty() + " left - Restock needed.").showAndWait();
            }
            loadProducts();
            spnQuantity.getValueFactory().setValue(1);
        } catch (Exception exception) {
            DatabaseDiagnostics.logIfSQLException("recording sale", exception);
            new Alert(Alert.AlertType.ERROR, "Sale was not recorded: " + exception.getMessage()).showAndWait();
        }
    }

    @FXML
    private void exportReceipt(ActionEvent event) {
        if (lastSale == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export receipt for printing");
        chooser.setInitialFileName("receipt-" + lastSale.getReceiptNo() + ".txt");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text files", "*.txt"));
        java.io.File file = chooser.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (file == null) {
            return;
        }
        String receipt = "N.N MOTORS - SALES RECEIPT\n"
                + "Receipt: " + lastSale.getReceiptNo() + "\n"
                + "Date: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + "\n"
                + "Item: " + lastSale.getProductName() + "\n"
                + "Quantity: " + lastQuantity + "\n"
                + "Payment: " + lastPaymentMethod + "\n"
                + "Total: LKR " + lastSale.getTotal().setScale(2).toPlainString() + "\n"
                + "Thank you.\n";
        try {
            Files.writeString(file.toPath(), receipt, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            new Alert(Alert.AlertType.ERROR, "Could not export the receipt.").showAndWait();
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
        Scene scene = ((Node) event.getSource()).getScene();
        ThemeManager.toggle(scene);
    }

    private void loadProducts() {
        try {
            List<SellableProduct> products = productDAO.findSellableProducts();
            cmbProduct.setItems(FXCollections.observableArrayList(products));
            updateTotal();
        } catch (Exception exception) {
            DatabaseDiagnostics.logIfSQLException("loading saleable products", exception);
            lblSaleStatus.setText("Could not load products. Check the database connection.");
        }
    }
}
