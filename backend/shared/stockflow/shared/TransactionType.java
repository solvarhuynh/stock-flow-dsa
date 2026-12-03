package stockflow.shared;

public enum TransactionType {
    IN,
    OUT;

    public static TransactionType parse(String raw) {
        if (raw == null) {
            throw new ApiException(400, "Loại giao dịch không được để trống.");
        }
        String normalized = raw.trim().toUpperCase();
        if ("IN".equals(normalized)) {
            return IN;
        }
        if ("OUT".equals(normalized)) {
            return OUT;
        }
        throw new ApiException(400, "Loại giao dịch không hợp lệ (chỉ chấp nhận IN hoặc OUT): " + raw);
    }
}
