package lk.ijse.nnmotorsmanagementsystem.model;

public enum ReportType {
    SALES("Sales report"),
    CURRENT_STOCK("Current stock report"),
    PAYMENTS("Payment report"),
    MONTHLY_SALES("Monthly sales report");

    private final String label;

    ReportType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
