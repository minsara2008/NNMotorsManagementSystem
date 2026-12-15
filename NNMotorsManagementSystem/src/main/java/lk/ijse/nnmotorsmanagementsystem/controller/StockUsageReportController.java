package lk.ijse.nnmotorsmanagementsystem.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import lk.ijse.nnmotorsmanagementsystem.dao.StockReportDAO;
import lk.ijse.nnmotorsmanagementsystem.model.WeekdayStockReportRow;
import lk.ijse.nnmotorsmanagementsystem.util.SceneNavigator;
import lk.ijse.nnmotorsmanagementsystem.util.ThemeManager;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseDiagnostics;

public class StockUsageReportController {

    @FXML
    private DatePicker dpMonday;
    @FXML
    private Label lblPeriod;
    @FXML
    private Label lblFastMovers;
    @FXML
    private TableView<WeekdayStockReportRow> tblUsage;
    @FXML
    private TableColumn<WeekdayStockReportRow, String> colSku;
    @FXML
    private TableColumn<WeekdayStockReportRow, String> colProduct;
    @FXML
    private TableColumn<WeekdayStockReportRow, String> colStarting;
    @FXML
    private TableColumn<WeekdayStockReportRow, String> colPurchased;
    @FXML
    private TableColumn<WeekdayStockReportRow, String> colSold;
    @FXML
    private TableColumn<WeekdayStockReportRow, String> colRemaining;
    @FXML
    private TableColumn<WeekdayStockReportRow, String> colRestock;

    private final StockReportDAO reportDAO = new StockReportDAO();

    @FXML
    private void initialize() {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        dpMonday.setValue(monday);
        colSku.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getSku()));
        colProduct.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getProductName()));
        colStarting.setCellValueFactory(cell -> number(cell.getValue().getStartingQty()));
        colPurchased.setCellValueFactory(cell -> number(cell.getValue().getPurchasedQty()));
        colSold.setCellValueFactory(cell -> number(cell.getValue().getSoldQty()));
        colRemaining.setCellValueFactory(cell -> number(cell.getValue().getRemainingQty()));
        colRestock.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().isRestockNeeded() ? "Restock needed" : "Sufficient"));
        loadReport();
    }

    @FXML
    private void loadReport() {
        LocalDate monday = dpMonday.getValue();
        if (monday == null || monday.getDayOfWeek() != DayOfWeek.MONDAY) {
            new Alert(Alert.AlertType.WARNING, "Choose a Monday. The report covers that Monday through Friday.").showAndWait();
            return;
        }
        try {
            List<WeekdayStockReportRow> rows = reportDAO.findMondayToFriday(monday);
            tblUsage.getItems().setAll(rows);
            lblPeriod.setText(monday + " to " + monday.plusDays(4) + " (Monday-Friday)");
            if (rows.isEmpty()) {
                lblFastMovers.setText("No stock movement was recorded for this period.");
            } else {
                WeekdayStockReportRow fastest = rows.get(0);
                lblFastMovers.setText("Fastest moving: " + fastest.getProductName()
                        + " (" + fastest.getSoldQty() + " sold)");
            }
        } catch (Exception exception) {
            DatabaseDiagnostics.logIfSQLException("loading five-day stock usage report", exception);
            new Alert(Alert.AlertType.ERROR, "Could not load the stock usage report. Check the database connection.").showAndWait();
        }
    }

    @FXML
    private void exportReport(ActionEvent event) {
        if (dpMonday.getValue() == null || dpMonday.getValue().getDayOfWeek() != DayOfWeek.MONDAY) {
            new Alert(Alert.AlertType.WARNING, "Choose a Monday before exporting the report.").showAndWait();
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Monday-Friday stock report");
        chooser.setInitialFileName("stock-usage-" + dpMonday.getValue() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        java.io.File file = chooser.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (file == null) {
            return;
        }

        StringBuilder csv = new StringBuilder("Period,SKU,Product,Starting stock,Purchased,Units sold,Friday remaining,Restock status\n");
        for (WeekdayStockReportRow row : tblUsage.getItems()) {
            csv.append(csv(dpMonday.getValue() + " to " + dpMonday.getValue().plusDays(4))).append(',')
                    .append(csv(row.getSku())).append(',').append(csv(row.getProductName())).append(',')
                    .append(row.getStartingQty()).append(',').append(row.getPurchasedQty()).append(',')
                    .append(row.getSoldQty()).append(',').append(row.getRemainingQty()).append(',')
                    .append(csv(row.isRestockNeeded() ? "Restock needed" : "Sufficient")).append('\n');
        }
        try {
            Files.writeString(file.toPath(), csv.toString(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            new Alert(Alert.AlertType.ERROR, "Could not write the stock usage report.").showAndWait();
        }
    }

    @FXML
    private void toggleTheme(ActionEvent event) {
        Scene scene = ((Node) event.getSource()).getScene();
        ThemeManager.toggle(scene);
    }

    @FXML
    private void showDashboard(ActionEvent event) {
        try {
            SceneNavigator.show(event, "/Dashboard.fxml");
        } catch (IOException exception) {
            new Alert(Alert.AlertType.ERROR, "Could not open the dashboard.").showAndWait();
        }
    }

    private ReadOnlyStringWrapper number(int value) {
        return new ReadOnlyStringWrapper(Integer.toString(value));
    }

    private String csv(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
