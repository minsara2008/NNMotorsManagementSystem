package lk.ijse.nnmotorsmanagementsystem.model;

public final class WeekdayStockReportRow {

    private final String sku;
    private final String productName;
    private final int startingQty;
    private final int purchasedQty;
    private final int soldQty;
    private final int remainingQty;
        private final int thresholdQty;

    public WeekdayStockReportRow(String sku, String productName, int startingQty,
            int purchasedQty, int soldQty, int remainingQty, int thresholdQty) {
        this.sku = sku;
        this.productName = productName;
        this.startingQty = startingQty;
        this.purchasedQty = purchasedQty;
        this.soldQty = soldQty;
        this.remainingQty = remainingQty;
        this.thresholdQty = thresholdQty;
    }

    public String getSku() {
        return sku;
    }

    public String getProductName() {
        return productName;
    }

    public int getStartingQty() {
        return startingQty;
    }

    public int getPurchasedQty() {
        return purchasedQty;
    }

    public int getSoldQty() {
        return soldQty;
    }

    public int getRemainingQty() {
        return remainingQty;
    }

    public boolean isRestockNeeded() {
        return remainingQty <= thresholdQty;
    }
}
