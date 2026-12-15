package lk.ijse.nnmotorsmanagementsystem.model;

import java.math.BigDecimal;

public final class Product {

	private final int productId;
	private final String sku;
	private final String productName;
	private final String description;
	private final String categoryName;
	private final int categoryId;
	private final String vehicleType;
	private final BigDecimal costPrice;
	private final BigDecimal sellingPrice;
	private final int stockQty;

	public Product(int productId, String sku, String productName, String description, String categoryName,
			int categoryId, String vehicleType, BigDecimal costPrice,
			BigDecimal sellingPrice, int stockQty) {
		this.productId = productId;
		this.sku = sku;
		this.productName = productName;
		this.description = description == null ? "" : description;
		this.categoryName = categoryName;
		this.categoryId = categoryId;
		this.vehicleType = vehicleType;
		this.costPrice = costPrice;
		this.sellingPrice = sellingPrice;
		this.stockQty = stockQty;
	}

	public int getProductId() { return productId; }
	public String getSku() { return sku; }
	public String getProductName() { return productName; }
	public String getDescription() { return description; }
	public String getCategoryName() { return categoryName; }
	public int getCategoryId() { return categoryId; }
	public String getVehicleType() { return vehicleType; }
	public BigDecimal getCostPrice() { return costPrice; }
	public BigDecimal getSellingPrice() { return sellingPrice; }
	public int getStockQty() { return stockQty; }

	@Override
	public String toString() {
		return sku + " | " + productName + " (" + stockQty + " in stock)";
	}
}
