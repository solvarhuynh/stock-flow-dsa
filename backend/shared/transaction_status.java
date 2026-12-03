package stockflow.shared;

public enum transaction_status {
    ACTIVE,
    UNDONE;

    public static transaction_status parse(String raw) {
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
        throw new api_error(400, "Trạng thái giao dịch không hợp lệ: " + raw);
    }
}
