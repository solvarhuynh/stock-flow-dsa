package stockflow.shared;

public enum stock_status {
    IN_STOCK("in_stock"),
    LOW_STOCK("low_stock"),
    OUT_OF_STOCK("out_of_stock");
    private final String code;

    stock_status(String code) {
        this.code = code;
    }

    public String getCode() { return code; }

    public static stock_status fromStock(int stock, int reorderLevel) {
        if (stock <= 0) {
            return OUT_OF_STOCK;
        }
        if (stock <= reorderLevel) {
            return LOW_STOCK;
        }
        return IN_STOCK;
    }
}
