package stockflow.shared;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight, zero-dependency strict JSON parser and serializer for Java 17.
 */
public final class JsonUtils {
    private JsonUtils() {}

    public static Object parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ApiException(400, "Dữ liệu JSON không được để trống.");
        }
        Parser parser = new Parser(raw);
        Object value = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.isEnd()) {
            throw new ApiException(400, "JSON không hợp lệ tại vị trí " + parser.pos);
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String raw) {
        Object parsed = parse(raw);
        if (!(parsed instanceof Map<?, ?>)) {
            throw new ApiException(400, "Nội dung JSON phải là một object.");
        }
        return (Map<String, Object>) parsed;
    }

    public static String stringify(Object value) {
        StringBuilder sb = new StringBuilder(256);
        writeValue(sb, value);
        return sb.toString();
    }

    private static void writeValue(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String s) {
            writeString(sb, s);
        } else if (value instanceof Boolean b) {
            sb.append(b ? "true" : "false");
        } else if (value instanceof Number n) {
            if (n instanceof Double d && (d.isNaN() || d.isInfinite())) {
                sb.append("0");
            } else {
                sb.append(n);
            }
        } else if (value instanceof Map<?, ?> map) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                writeString(sb, String.valueOf(entry.getKey()));
                sb.append(':');
                writeValue(sb, entry.getValue());
            }
            sb.append('}');
        } else if (value instanceof Iterable<?> list) {
            sb.append('[');
            boolean first = true;
            for (Object item : list) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                writeValue(sb, item);
            }
            sb.append(']');
        } else if (value instanceof Object[] arr) {
            sb.append('[');
            for (int i = 0; i < arr.length; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                writeValue(sb, arr[i]);
            }
            sb.append(']');
        } else {
            writeString(sb, String.valueOf(value));
        }
    }

    private static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }

    // Strict typed extractors for request validation

    public static String requireString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (!(val instanceof String s) || s.trim().isEmpty()) {
            throw new ApiException(400, "Trường '" + key + "' phải là chuỗi không rỗng.");
        }
        return s.trim();
    }

    public static String optionalString(Map<String, Object> map, String key, String defaultValue) {
        if (!map.containsKey(key) || map.get(key) == null) {
            return defaultValue;
        }
        Object val = map.get(key);
        if (!(val instanceof String s)) {
            throw new ApiException(400, "Trường '" + key + "' phải là chuỗi.");
        }
        return s.trim();
    }

    public static int requireInt(Map<String, Object> map, String key) {
        if (!map.containsKey(key) || map.get(key) == null) {
            throw new ApiException(400, "Thiếu trường số nguyên '" + key + "'.");
        }
        return asStrictInt(map.get(key), key);
    }

    public static int optionalInt(Map<String, Object> map, String key, int defaultValue) {
        if (!map.containsKey(key) || map.get(key) == null) {
            return defaultValue;
        }
        return asStrictInt(map.get(key), key);
    }

    public static long requireLong(Map<String, Object> map, String key) {
        if (!map.containsKey(key) || map.get(key) == null) {
            throw new ApiException(400, "Thiếu trường số nguyên '" + key + "'.");
        }
        return asStrictLong(map.get(key), key);
    }

    public static long optionalLong(Map<String, Object> map, String key, long defaultValue) {
        if (!map.containsKey(key) || map.get(key) == null) {
            return defaultValue;
        }
        return asStrictLong(map.get(key), key);
    }

    public static boolean optionalBoolean(Map<String, Object> map, String key, boolean defaultValue) {
        if (!map.containsKey(key) || map.get(key) == null) {
            return defaultValue;
        }
        Object val = map.get(key);
        if (!(val instanceof Boolean b)) {
            throw new ApiException(400, "Trường '" + key + "' phải là kiểu boolean.");
        }
        return b;
    }

    private static int asStrictInt(Object val, String key) {
        long num = asStrictLong(val, key);
        if (num < Integer.MIN_VALUE || num > Integer.MAX_VALUE) {
            throw new ApiException(400, "Trường '" + key + "' vượt quá giới hạn số nguyên 32-bit.");
        }
        return (int) num;
    }

    private static long asStrictLong(Object val, String key) {
        if (val instanceof Long l) {
            return l;
        }
        if (val instanceof Integer i) {
            return i.longValue();
        }
        throw new ApiException(400, "Trường '" + key + "' phải là số nguyên hợp lệ.");
    }

    private static final class Parser {
        private final String input;
        private int pos;

        Parser(String input) {
            this.input = input;
            this.pos = 0;
        }

        boolean isEnd() {
            return pos >= input.length();
        }

        void skipWhitespace() {
            while (!isEnd()) {
                char c = input.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                    pos++;
                } else {
                    break;
                }
            }
        }

        Object parseValue() {
            skipWhitespace();
            if (isEnd()) {
                throw new ApiException(400, "JSON kết thúc bất ngờ.");
            }
            char c = input.charAt(pos);
            return switch (c) {
                case '{' -> parseObject();
                case '[' -> parseArray();
                case '"' -> parseString();
                case 't' -> parseLiteral("true", Boolean.TRUE);
                case 'f' -> parseLiteral("false", Boolean.FALSE);
                case 'n' -> parseLiteral("null", null);
                default -> {
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        yield parseNumber();
                    }
                    throw new ApiException(400, "Ký tự JSON không hợp lệ '" + c + "' tại vị trí " + pos);
                }
            };
        }

        Map<String, Object> parseObject() {
            pos++; // '{'
            skipWhitespace();
            Map<String, Object> map = new LinkedHashMap<>();
            if (!isEnd() && input.charAt(pos) == '}') {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (isEnd() || input.charAt(pos) != '"') {
                    throw new ApiException(400, "Thiếu khóa chuỗi trong JSON object tại vị trí " + pos);
                }
                String key = parseString();
                skipWhitespace();
                if (isEnd() || input.charAt(pos) != ':') {
                    throw new ApiException(400, "Thiếu dấu ':' sau khóa '" + key + "'.");
                }
                pos++;
                Object value = parseValue();
                map.put(key, value);
                skipWhitespace();
                if (isEnd()) {
                    throw new ApiException(400, "JSON object chưa được đóng.");
                }
                char next = input.charAt(pos);
                if (next == '}') {
                    pos++;
                    return map;
                }
                if (next != ',') {
                    throw new ApiException(400, "Thiếu dấu ',' hoặc '}' trong JSON object tại vị trí " + pos);
                }
                pos++;
            }
        }

        List<Object> parseArray() {
            pos++; // '['
            skipWhitespace();
            List<Object> list = new ArrayList<>();
            if (!isEnd() && input.charAt(pos) == ']') {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skipWhitespace();
                if (isEnd()) {
                    throw new ApiException(400, "JSON array chưa được đóng.");
                }
                char next = input.charAt(pos);
                if (next == ']') {
                    pos++;
                    return list;
                }
                if (next != ',') {
                    throw new ApiException(400, "Thiếu dấu ',' hoặc ']' trong JSON array tại vị trí " + pos);
                }
                pos++;
            }
        }

        String parseString() {
            pos++; // '"'
            StringBuilder sb = new StringBuilder();
            while (!isEnd()) {
                char c = input.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (isEnd()) {
                        throw new ApiException(400, "Chuỗi escape JSON chưa kết thúc.");
                    }
                    char esc = input.charAt(pos++);
                    switch (esc) {
                        case '"' -> sb.append('"');
                        case '\\' -> sb.append('\\');
                        case '/' -> sb.append('/');
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > input.length()) {
                                throw new ApiException(400, "Unicode escape không hợp lệ.");
                            }
                            String hex = input.substring(pos, pos + 4);
                            pos += 4;
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                            } catch (NumberFormatException e) {
                                throw new ApiException(400, "Unicode escape không hợp lệ: \\u" + hex);
                            }
                        }
                        default -> throw new ApiException(400, "Ký tự escape không hợp lệ: \\" + esc);
                    }
                } else if (c < 0x20) {
                    throw new ApiException(400, "Ký tự điều khiển không hợp lệ trong chuỗi JSON.");
                } else {
                    sb.append(c);
                }
            }
            throw new ApiException(400, "Chuỗi JSON chưa được đóng.");
        }

        Object parseLiteral(String expected, Object value) {
            if (input.startsWith(expected, pos)) {
                pos += expected.length();
                return value;
            }
            throw new ApiException(400, "Giá trị JSON không hợp lệ tại vị trí " + pos);
        }

        Number parseNumber() {
            int start = pos;
            if (input.charAt(pos) == '-') {
                pos++;
            }
            if (isEnd() || !Character.isDigit(input.charAt(pos))) {
                throw new ApiException(400, "Số JSON không hợp lệ tại vị trí " + start);
            }
            if (input.charAt(pos) == '0') {
                pos++;
            } else {
                while (!isEnd() && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            }
            boolean isFloat = false;
            if (!isEnd() && input.charAt(pos) == '.') {
                isFloat = true;
                pos++;
                if (isEnd() || !Character.isDigit(input.charAt(pos))) {
                    throw new ApiException(400, "Phần thập phân không hợp lệ tại vị trí " + pos);
                }
                while (!isEnd() && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            }
            if (!isEnd() && (input.charAt(pos) == 'e' || input.charAt(pos) == 'E')) {
                isFloat = true;
                pos++;
                if (!isEnd() && (input.charAt(pos) == '+' || input.charAt(pos) == '-')) {
                    pos++;
                }
                if (isEnd() || !Character.isDigit(input.charAt(pos))) {
                    throw new ApiException(400, "Số mũ không hợp lệ tại vị trí " + pos);
                }
                while (!isEnd() && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            }
            String token = input.substring(start, pos);
            try {
                if (isFloat) {
                    return Double.parseDouble(token);
                }
                return Long.parseLong(token);
            } catch (NumberFormatException e) {
                throw new ApiException(400, "Số vượt quá giới hạn: " + token);
            }
        }
    }
}
