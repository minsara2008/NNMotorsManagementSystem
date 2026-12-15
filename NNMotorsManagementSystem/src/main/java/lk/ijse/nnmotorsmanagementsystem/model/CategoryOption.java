package lk.ijse.nnmotorsmanagementsystem.model;

public final class CategoryOption {

    private final int categoryId;
    private final String categoryName;
    private final String description;

    public CategoryOption(int categoryId, String categoryName) {
        this(categoryId, categoryName, "");
    }

    public CategoryOption(int categoryId, String categoryName, String description) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.description = description == null ? "" : description;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return categoryName;
    }
}
