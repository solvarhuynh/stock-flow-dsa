package stockflow.shared;

public enum transaction_type {
    IN,
    OUT;

    public static transaction_type parse(String raw) {
        if (raw == null) {
            throw new api_error(400, "Loại giao dịch không được để trống.");
        }
        String normalized = raw.trim().toUpperCase();
        if ("IN".equals(normalized)) {
            return IN;
        }
        if ("OUT".equals(normalized)) {
            return OUT;
        }
        throw new api_error(400, "Loại giao dịch không hợp lệ (chỉ chấp nhận IN hoặc OUT): " + raw);
    }
}
