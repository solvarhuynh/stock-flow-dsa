package stockflow.shared;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Đọc cú pháp JSON; báo lỗi vị trí và kiểm tra số/chuỗi.
final class json_reader {
    private final String input;
    int pos;

    json_reader(String input) {
        this.input = input;
        this.pos = 0;
    }

    boolean isEnd() { return pos >= input.length(); }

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
        if (isEnd()) throw new api_error(400, "JSON kết thúc bất ngờ.");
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
                throw new api_error(400, "Ký tự JSON không hợp lệ '" + c + "' tại vị trí " + pos);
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
                throw new api_error(400, "Thiếu khóa chuỗi trong JSON object tại vị trí " + pos);
            }
            String key = parseString();
            skipWhitespace();
            if (isEnd() || input.charAt(pos) != ':') throw new api_error(400, "Thiếu dấu ':' sau khóa '" + key + "'.");
            pos++;
            Object value = parseValue();
            map.put(key, value);
            skipWhitespace();
            if (isEnd()) throw new api_error(400, "JSON object chưa được đóng.");
            char next = input.charAt(pos);
            if (next == '}') {
                pos++;
                return map;
            }
            if (next != ',') throw new api_error(400, "Thiếu dấu ',' hoặc '}' trong JSON object tại vị trí " + pos);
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
            if (isEnd()) throw new api_error(400, "JSON array chưa được đóng.");
            char next = input.charAt(pos);
            if (next == ']') {
                pos++;
                return list;
            }
            if (next != ',') throw new api_error(400, "Thiếu dấu ',' hoặc ']' trong JSON array tại vị trí " + pos);
            pos++;
        }
    }

    String parseString() {
        pos++; // '"'
        StringBuilder sb = new StringBuilder();
        while (!isEnd()) {
            char c = input.charAt(pos++);
            if (c == '"') return sb.toString();
            if (c == '\\') {
                if (isEnd()) throw new api_error(400, "Chuỗi escape JSON chưa kết thúc.");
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
                        if (pos + 4 > input.length()) throw new api_error(400, "Unicode escape không hợp lệ.");
                        String hex = input.substring(pos, pos + 4);
                        pos += 4;
                        try {
                            sb.append((char) Integer.parseInt(hex, 16));
                        } catch (NumberFormatException e) {
                            throw new api_error(400, "Unicode escape không hợp lệ: \\u" + hex);
                        }
                    }
                    default -> throw new api_error(400, "Ký tự escape không hợp lệ: \\" + esc);
                }
            } else if (c < 0x20) {
                throw new api_error(400, "Ký tự điều khiển không hợp lệ trong chuỗi JSON.");
            } else {
                sb.append(c);
            }
        }
        throw new api_error(400, "Chuỗi JSON chưa được đóng.");
    }

    Object parseLiteral(String expected, Object value) {
        if (input.startsWith(expected, pos)) {
            pos += expected.length();
            return value;
        }
        throw new api_error(400, "Giá trị JSON không hợp lệ tại vị trí " + pos);
    }

    Number parseNumber() {
        int start = pos;
        if (input.charAt(pos) == '-') {
            pos++;
        }
        if (isEnd() || !Character.isDigit(input.charAt(pos))) {
            throw new api_error(400, "Số JSON không hợp lệ tại vị trí " + start);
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
                throw new api_error(400, "Phần thập phân không hợp lệ tại vị trí " + pos);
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
                throw new api_error(400, "Số mũ không hợp lệ tại vị trí " + pos);
            }
            while (!isEnd() && Character.isDigit(input.charAt(pos))) {
                pos++;
            }
        }
        String token = input.substring(start, pos);
        try {
            if (isFloat) return Double.parseDouble(token);
            return Long.parseLong(token);
        } catch (NumberFormatException e) {
            throw new api_error(400, "Số vượt quá giới hạn: " + token);
        }
    }
}
