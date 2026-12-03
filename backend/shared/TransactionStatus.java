package stockflow.shared;

public enum TransactionStatus {
    ACTIVE,
    UNDONE;

    public static TransactionStatus parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return ACTIVE;
        }
        String normalized = raw.trim().toUpperCase();
        if ("ACTIVE".equals(normalized)) {
            return ACTIVE;
        }
        if ("UNDONE".equals(normalized)) {
            return UNDONE;
        }
        throw new ApiException(400, "Trạng thái giao dịch không hợp lệ: " + raw);
    }
}
