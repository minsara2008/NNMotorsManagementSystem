package lk.ijse.nnmotorsmanagementsystem.model;

import java.math.BigDecimal;

public final class SellableProduct {

    private final int productId;
    private final String sku;
    private final String productName;
    private final BigDecimal sellingPrice;
    private final int stockQty;

    public SellableProduct(int productId, String sku, String productName, BigDecimal sellingPrice, int stockQty) {
        this.productId = productId;
        this.sku = sku;
        this.productName = productName;
        this.sellingPrice = sellingPrice;
        this.stockQty = stockQty;
    }

    public int getProductId() {
        return productId;
    }

    public String getSku() {
        return sku;
    }

    public String getProductName() {
        return productName;
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice;
    }

    public int getStockQty() {
        return stockQty;
    }

    @Override
    public String toString() {
        return sku + " | " + productName + " | LKR " + sellingPrice + " (" + stockQty + " in stock)";
    }
}
