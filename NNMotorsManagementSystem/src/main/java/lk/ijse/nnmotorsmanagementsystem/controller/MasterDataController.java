package lk.ijse.nnmotorsmanagementsystem.controller;

import java.io.IOException;
import java.sql.SQLException;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import lk.ijse.nnmotorsmanagementsystem.dao.CategoryDAO;
import lk.ijse.nnmotorsmanagementsystem.dao.SupplierDAO;
import lk.ijse.nnmotorsmanagementsystem.model.CategoryOption;
import lk.ijse.nnmotorsmanagementsystem.model.SupplierOption;
import lk.ijse.nnmotorsmanagementsystem.util.SceneNavigator;
import lk.ijse.nnmotorsmanagementsystem.util.ThemeManager;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseDiagnostics;

public class MasterDataController {

    @FXML private TextField txtCategoryName;
    @FXML private TextField txtCategoryDescription;
    @FXML private TableView<CategoryOption> tblCategories;
    @FXML private TableColumn<CategoryOption, String> colCategoryName;
    @FXML private TextField txtSupplierName;
    @FXML private TextField txtSupplierPhone;
    @FXML private TableView<SupplierOption> tblSuppliers;
    @FXML private TableColumn<SupplierOption, String> colSupplierName;
    @FXML private Label lblStatus;

    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final SupplierDAO supplierDAO = new SupplierDAO();

    @FXML
    private void initialize() {
        colCategoryName.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getCategoryName()));
        colSupplierName.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getSupplierName()));
        tblCategories.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            if (selected != null) {
                txtCategoryName.setText(selected.getCategoryName());
                txtCategoryDescription.setText(selected.getDescription());
            }
        });
        tblSuppliers.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            if (selected != null) {
                txtSupplierName.setText(selected.getSupplierName());
                txtSupplierPhone.setText(selected.getPhone());
            }
        });
        refresh();
    }

    @FXML
    private void saveCategory() {
        CategoryOption selected = tblCategories.getSelectionModel().getSelectedItem();
        String name = txtCategoryName.getText().trim();
        if (name.isEmpty()) {
            showError("Enter a category name.");
            return;
        }
        try {
            if (selected == null) {
                categoryDAO.createCategory(name, txtCategoryDescription.getText());
                lblStatus.setText("Category added.");
            } else {
                categoryDAO.renameCategory(selected.getCategoryId(), name, txtCategoryDescription.getText());
                lblStatus.setText("Category updated.");
            }
            clearCategoryForm();
            refresh();
        } catch (SQLException exception) {
            DatabaseDiagnostics.logIfSQLException("saving category", exception);
            showError("Could not save category. The name may already exist.");
        }
    }

    @FXML
    private void deactivateCategory() {
        CategoryOption selected = tblCategories.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a category first.");
            return;
        }
        try {
            categoryDAO.deactivateCategory(selected.getCategoryId());
            clearCategoryForm();
            refresh();
            lblStatus.setText("Category deactivated.");
        } catch (SQLException exception) {
            DatabaseDiagnostics.logIfSQLException("deactivating category", exception);
            showError("This category is still used by a spare part and cannot be deactivated.");
        }
    }

    @FXML
    private void saveSupplier() {
        SupplierOption selected = tblSuppliers.getSelectionModel().getSelectedItem();
        String name = txtSupplierName.getText().trim();
        if (name.isEmpty()) {
            showError("Enter a supplier name.");
            return;
        }
        try {
            if (selected == null) {
                supplierDAO.createSupplier(name, txtSupplierPhone.getText());
                lblStatus.setText("Supplier added.");
            } else {
                supplierDAO.updateSupplier(selected.getSupplierId(), name, txtSupplierPhone.getText());
                lblStatus.setText("Supplier updated.");
            }
            clearSupplierForm();
            refresh();
        } catch (SQLException exception) {
            DatabaseDiagnostics.logIfSQLException("saving supplier", exception);
            showError("Could not save supplier. The name may already exist.");
        }
    }

    @FXML
    private void deactivateSupplier() {
        SupplierOption selected = tblSuppliers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a supplier first.");
            return;
        }
        try {
            supplierDAO.deactivateSupplier(selected.getSupplierId());
            clearSupplierForm();
            refresh();
            lblStatus.setText("Supplier deactivated.");
        } catch (SQLException exception) {
            DatabaseDiagnostics.logIfSQLException("deactivating supplier", exception);
            if (exception.getMessage() != null
                    && exception.getMessage().contains("purchase history")) {
                showError("This supplier has purchase history and cannot be deactivated.");
            } else {
                showError("Could not deactivate supplier. Check the database log for details.");
            }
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

    private void refresh() {
        try {
            tblCategories.getItems().setAll(categoryDAO.findAll());
            tblSuppliers.getItems().setAll(supplierDAO.findActiveSuppliers());
        } catch (SQLException exception) {
            DatabaseDiagnostics.logIfSQLException("loading categories and suppliers", exception);
            lblStatus.setText("Could not load master data. Check the database connection.");
        }
    }

    private void clearCategoryForm() {
        tblCategories.getSelectionModel().clearSelection();
        txtCategoryName.clear();
        txtCategoryDescription.clear();
    }

    private void clearSupplierForm() {
        tblSuppliers.getSelectionModel().clearSelection();
        txtSupplierName.clear();
        txtSupplierPhone.clear();
    }

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
