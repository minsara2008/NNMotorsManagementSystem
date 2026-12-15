package lk.ijse.nnmotorsmanagementsystem.model;

public final class SupplierOption {

    private final int supplierId;
    private final String supplierName;
    private final String phone;

    public SupplierOption(int supplierId, String supplierName) {
        this(supplierId, supplierName, "");
    }

    public SupplierOption(int supplierId, String supplierName, String phone) {
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.phone = phone == null ? "" : phone;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public String getPhone() {
        return phone;
    }

    @Override
    public String toString() {
        return supplierName;
    }
}
