package lk.ijse.nnmotorsmanagementsystem.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import lk.ijse.nnmotorsmanagementsystem.dao.ReportDAO;
import lk.ijse.nnmotorsmanagementsystem.model.ReportRow;
import lk.ijse.nnmotorsmanagementsystem.model.ReportType;
import lk.ijse.nnmotorsmanagementsystem.util.SceneNavigator;
import lk.ijse.nnmotorsmanagementsystem.util.ThemeManager;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseDiagnostics;

public class ReportsController {

    @FXML private ComboBox<ReportType> cmbReportType;
    @FXML private DatePicker dpFrom;
    @FXML private DatePicker dpTo;
    @FXML private Label lblSummary;
    @FXML private TableView<ReportRow> tblReports;
    @FXML private TableColumn<ReportRow, String> colDate;
    @FXML private TableColumn<ReportRow, String> colReference;
    @FXML private TableColumn<ReportRow, String> colDescription;
    @FXML private TableColumn<ReportRow, String> colQuantity;
    @FXML private TableColumn<ReportRow, String> colAmount;

    private final ReportDAO reportDAO = new ReportDAO();

    @FXML
    private void initialize() {
        cmbReportType.setItems(FXCollections.observableArrayList(ReportType.values()));
        cmbReportType.setValue(ReportType.SALES);
        LocalDate today = LocalDate.now();
        dpFrom.setValue(today.withDayOfMonth(1));
        dpTo.setValue(today);
        colDate.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getDate()));
        colReference.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getReference()));
        colDescription.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getDescription()));
        colQuantity.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Integer.toString(cell.getValue().getQuantity())));
        colAmount.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().getAmount().setScale(2).toPlainString()));
        cmbReportType.valueProperty().addListener((observable, oldValue, newValue) -> {
            boolean dateRangeRequired = newValue != ReportType.CURRENT_STOCK;
            dpFrom.setDisable(!dateRangeRequired);
            dpTo.setDisable(!dateRangeRequired);
        });
        runReport();
    }

    @FXML
    private void runReport() {
        ReportType type = cmbReportType.getValue();
        LocalDate from = dpFrom.getValue();
        LocalDate to = dpTo.getValue();
        if (type == null || (type != ReportType.CURRENT_STOCK && (from == null || to == null || from.isAfter(to)))) {
            new Alert(Alert.AlertType.WARNING, "Choose a report and a valid date range.").showAndWait();
            return;
        }
        try {
            List<ReportRow> rows = reportDAO.findReport(type, from, to);
            tblReports.getItems().setAll(rows);
            lblSummary.setText(rows.size() + " row(s)" + (type == ReportType.CURRENT_STOCK
                    ? "" : " from " + from + " to " + to));
        } catch (Exception exception) {
            DatabaseDiagnostics.logIfSQLException("loading business report", exception);
            lblSummary.setText("Could not load report data. Check the database connection.");
        }
    }

    @FXML
    private void exportReport(ActionEvent event) {
        if (tblReports.getItems().isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "There are no report rows to export.").showAndWait();
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export " + cmbReportType.getValue());
        chooser.setInitialFileName("nn-motors-" + cmbReportType.getValue().name().toLowerCase() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        java.io.File file = chooser.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (file == null) {
            return;
        }
        StringBuilder csv = new StringBuilder("Date,Reference,Details,Quantity,Amount (LKR)\n");
        for (ReportRow row : tblReports.getItems()) {
            csv.append(csv(row.getDate())).append(',').append(csv(row.getReference())).append(',')
                    .append(csv(row.getDescription())).append(',').append(row.getQuantity()).append(',')
                    .append(row.getAmount().setScale(2).toPlainString()).append('\n');
        }
        try {
            Files.writeString(file.toPath(), csv.toString(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            new Alert(Alert.AlertType.ERROR, "Could not write the report file.").showAndWait();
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

    private String csv(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
