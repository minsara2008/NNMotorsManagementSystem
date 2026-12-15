package lk.ijse.nnmotorsmanagementsystem.model;

import java.math.BigDecimal;

public final class ReportRow {

    private final String date;
    private final String reference;
    private final String description;
    private final int quantity;
    private final BigDecimal amount;

    public ReportRow(String date, String reference, String description, int quantity, BigDecimal amount) {
        this.date = date;
        this.reference = reference;
        this.description = description;
        this.quantity = quantity;
        this.amount = amount;
    }

    public String getDate() { return date; }
    public String getReference() { return reference; }
    public String getDescription() { return description; }
    public int getQuantity() { return quantity; }
    public BigDecimal getAmount() { return amount; }
}
