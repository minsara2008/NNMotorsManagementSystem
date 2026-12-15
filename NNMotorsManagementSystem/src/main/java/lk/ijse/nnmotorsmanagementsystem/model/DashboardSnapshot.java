package lk.ijse.nnmotorsmanagementsystem.model;

import java.math.BigDecimal;

public final class DashboardSnapshot {

    private final int activeProducts;
    private final int salesToday;
    private final BigDecimal revenueToday;

    public DashboardSnapshot(int activeProducts, int salesToday, BigDecimal revenueToday) {
        this.activeProducts = activeProducts;
        this.salesToday = salesToday;
        this.revenueToday = revenueToday;
    }

    public int getActiveProducts() { return activeProducts; }
    public int getSalesToday() { return salesToday; }
    public BigDecimal getRevenueToday() { return revenueToday; }
}
