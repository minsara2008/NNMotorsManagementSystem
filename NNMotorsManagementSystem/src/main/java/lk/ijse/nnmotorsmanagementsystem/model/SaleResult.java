package lk.ijse.nnmotorsmanagementsystem.model;

import java.math.BigDecimal;

public final class SaleResult {

    private final String receiptNo;
    private final String productName;
    private final int remainingQty;
    private final int thresholdQty;
    private final BigDecimal total;

    public SaleResult(String receiptNo, String productName, int remainingQty,
            int thresholdQty, BigDecimal total) {
        this.receiptNo = receiptNo;
        this.productName = productName;
        this.remainingQty = remainingQty;
        this.thresholdQty = thresholdQty;
        this.total = total;
    }

    public String getReceiptNo() {
        return receiptNo;
    }

    public String getProductName() {
        return productName;
    }

    public int getRemainingQty() {
        return remainingQty;
    }

    public int getThresholdQty() {
        return thresholdQty;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public boolean isLowStock() {
        return remainingQty <= thresholdQty;
    }
}
