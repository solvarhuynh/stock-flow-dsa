package stockflow.shared;

import java.util.Map;

public class json {
    private json() {}

    public static Object parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new api_error(400, "Dữ liệu JSON không được để trống.");
        }
        json_reader parser = new json_reader(raw);
        Object value = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.isEnd()) {
            throw new api_error(400, "JSON không hợp lệ tại vị trí " + parser.pos);
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String raw) {
        Object parsed = parse(raw);
        if (!(parsed instanceof Map<?, ?>)) {
            throw new api_error(400, "Nội dung JSON phải là một object.");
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

    public static String requireString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (!(val instanceof String s) || s.trim().isEmpty()) {
            throw new api_error(400, "Trường '" + key + "' phải là chuỗi không rỗng.");
        }
        return s.trim();
    }

    public static String optionalString(Map<String, Object> map, String key, String defaultValue) {
        if (!map.containsKey(key) || map.get(key) == null) {
            return defaultValue;
        }
        Object val = map.get(key);
        if (!(val instanceof String s)) {
            throw new api_error(400, "Trường '" + key + "' phải là chuỗi.");
        }
        return s.trim();
    }

    public static int requireInt(Map<String, Object> map, String key) {
        if (!map.containsKey(key) || map.get(key) == null) {
            throw new api_error(400, "Thiếu trường số nguyên '" + key + "'.");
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
            throw new api_error(400, "Thiếu trường số nguyên '" + key + "'.");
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
            throw new api_error(400, "Trường '" + key + "' phải là kiểu boolean.");
        }
        return b;
    }

    private static int asStrictInt(Object val, String key) {
        long num = asStrictLong(val, key);
        if (num < Integer.MIN_VALUE || num > Integer.MAX_VALUE) {
            throw new api_error(400, "Trường '" + key + "' vượt quá giới hạn số nguyên 32-bit.");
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
        throw new api_error(400, "Trường '" + key + "' phải là số nguyên hợp lệ.");
    }
}
