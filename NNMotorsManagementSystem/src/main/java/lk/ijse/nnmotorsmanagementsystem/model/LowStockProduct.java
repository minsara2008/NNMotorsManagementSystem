package lk.ijse.nnmotorsmanagementsystem.model;

public final class LowStockProduct {

    private final String sku;
    private final String productName;
    private final int stockQty;
    private final int thresholdQty;

    public LowStockProduct(String sku, String productName, int stockQty, int thresholdQty) {
        this.sku = sku;
        this.productName = productName;
        this.stockQty = stockQty;
        this.thresholdQty = thresholdQty;
    }

    public String getSku() {
        return sku;
    }

    public String getProductName() {
        return productName;
    }

    public int getStockQty() {
        return stockQty;
    }

    public int getThresholdQty() {
        return thresholdQty;
    }
}
