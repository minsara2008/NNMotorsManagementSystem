package lk.ijse.nnmotorsmanagementsystem.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.List;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import lk.ijse.nnmotorsmanagementsystem.dao.ProductDAO;
import lk.ijse.nnmotorsmanagementsystem.dao.DashboardDAO;
import lk.ijse.nnmotorsmanagementsystem.model.DashboardSnapshot;
import lk.ijse.nnmotorsmanagementsystem.model.LowStockProduct;
import lk.ijse.nnmotorsmanagementsystem.util.SceneNavigator;
import lk.ijse.nnmotorsmanagementsystem.util.SessionContext;
import lk.ijse.nnmotorsmanagementsystem.util.ThemeManager;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseDiagnostics;

public class DashboardController {

	@FXML
	private Label lblLowStockSummary;
	@FXML
	private Label lblLowStockBadge;
	@FXML
	private Label lblProductCount;
	@FXML
	private Label lblSalesToday;
	@FXML
	private Label lblRevenueToday;
	@FXML
	private TableView<LowStockProduct> tblLowStock;
	@FXML
	private TableColumn<LowStockProduct, String> colSku;
	@FXML
	private TableColumn<LowStockProduct, String> colProduct;
	@FXML
	private TableColumn<LowStockProduct, String> colQuantity;

	private final ProductDAO productDAO = new ProductDAO();
	private final DashboardDAO dashboardDAO = new DashboardDAO();

	@FXML
	private void initialize() {
		colSku.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getSku()));
		colProduct.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getProductName()));
		colQuantity.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
				cell.getValue().getStockQty() + " left (threshold " + cell.getValue().getThresholdQty() + ")"));
		refreshLowStock();
		refreshStats();
	}

	private void refreshStats() {
		try {
			DashboardSnapshot snapshot = dashboardDAO.loadSnapshot();
			lblProductCount.setText(Integer.toString(snapshot.getActiveProducts()));
			lblSalesToday.setText(Integer.toString(snapshot.getSalesToday()));
			lblRevenueToday.setText(snapshot.getRevenueToday().setScale(2).toPlainString());
		} catch (SQLException exception) {
			DatabaseDiagnostics.logIfSQLException("loading dashboard totals", exception);
			lblProductCount.setText("-");
			lblSalesToday.setText("-");
			lblRevenueToday.setText("-");
		}
	}

	@FXML
	private void refreshLowStock() {
		try {
			List<LowStockProduct> products = productDAO.findLowStockProducts();
			tblLowStock.getItems().setAll(products);
			lblLowStockBadge.setText(Integer.toString(products.size()));
			if (products.isEmpty()) {
				lblLowStockSummary.setText("No parts are at or below the restock threshold.");
			} else {
				LowStockProduct first = products.get(0);
				String summary = first.getProductName() + ": Only " + first.getStockQty() + " left - Restock needed";
				if (products.size() > 1) {
					summary += " (" + (products.size() - 1) + " more items)";
				}
				lblLowStockSummary.setText(summary);
			}
		} catch (SQLException exception) {
			DatabaseDiagnostics.logIfSQLException("loading low-stock items", exception);
			tblLowStock.getItems().clear();
			lblLowStockBadge.setText("!");
			lblLowStockSummary.setText("Unable to load stock alerts. Check the database connection.");
		}
	}

	@FXML
	private void exportRestockReport(ActionEvent event) {
		FileChooser chooser = new FileChooser();
		chooser.setTitle("Export low-stock restock report");
		chooser.setInitialFileName("low-stock-restock.csv");
		chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
		Node source = (Node) event.getSource();
		Window window = source.getScene().getWindow();
		java.io.File file = chooser.showSaveDialog(window);
		if (file == null) {
			return;
		}

		try {
			StringBuilder report = new StringBuilder("SKU,Product,Remaining quantity,Restock threshold\n");
			for (LowStockProduct product : tblLowStock.getItems()) {
				report.append(csv(product.getSku())).append(',')
						.append(csv(product.getProductName())).append(',')
						.append(product.getStockQty()).append(',')
						.append(product.getThresholdQty()).append('\n');
			}
			Files.writeString(file.toPath(), report.toString(), StandardCharsets.UTF_8);
		} catch (IOException exception) {
			new Alert(Alert.AlertType.ERROR, "Could not write the restock report.").showAndWait();
		}
	}

	@FXML
	private void toggleTheme(ActionEvent event) {
		Node source = (Node) event.getSource();
		Scene scene = source.getScene();
		ThemeManager.toggle(scene);
	}

	@FXML
	private void openUsageReport(ActionEvent event) {
		try {
			SceneNavigator.show(event, "/StockUsageReport.fxml");
		} catch (IOException exception) {
			new Alert(Alert.AlertType.ERROR, "Could not open the stock usage report.").showAndWait();
		}
	}

	@FXML
	private void openSales(ActionEvent event) {
		try {
			SceneNavigator.show(event, "/Sales.fxml");
		} catch (IOException exception) {
			new Alert(Alert.AlertType.ERROR, "Could not open point of sale.").showAndWait();
		}
	}

	@FXML
	private void openProducts(ActionEvent event) {
		try {
			SceneNavigator.show(event, "/ProductUpdate.fxml");
		} catch (IOException exception) {
			new Alert(Alert.AlertType.ERROR, "Could not open spare parts.").showAndWait();
		}
	}

	@FXML
	private void openPurchases(ActionEvent event) {
		try {
			SceneNavigator.show(event, "/Purchases.fxml");
		} catch (IOException exception) {
			new Alert(Alert.AlertType.ERROR, "Could not open stock receiving.").showAndWait();
		}
	}

	@FXML
	private void openReports(ActionEvent event) {
		try {
			SceneNavigator.show(event, "/Reports.fxml");
		} catch (IOException exception) {
			new Alert(Alert.AlertType.ERROR, "Could not open reports.").showAndWait();
		}
	}

	@FXML
	private void openMasterData(ActionEvent event) {
		try {
			SceneNavigator.show(event, "/MasterData.fxml");
		} catch (IOException exception) {
			new Alert(Alert.AlertType.ERROR, "Could not open master data.").showAndWait();
		}
	}

	@FXML
	private void logout(ActionEvent event) {
		SessionContext.clear();
		try {
			SceneNavigator.show(event, "/Login.fxml");
		} catch (IOException exception) {
			new Alert(Alert.AlertType.ERROR, "Could not return to login.").showAndWait();
		}
	}

	private String csv(String value) {
		return "\"" + value.replace("\"", "\"\"") + "\"";
	}
}
