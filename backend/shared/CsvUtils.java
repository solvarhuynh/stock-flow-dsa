package stockflow.shared;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * RFC-4180 compliant UTF-8 CSV reader/writer with safe temporary-file atomic writes.
 */
public final class CsvUtils {
    private CsvUtils() {}

    public static List<List<String>> readAll(Path path) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        if (!Files.exists(path)) {
            return rows;
        }
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            StringBuilder content = new StringBuilder();
            char[] buffer = new char[8192];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                content.append(buffer, 0, read);
            }
            parseCsv(content.toString(), rows);
        }
        return rows;
    }

    private static void parseCsv(String text, List<List<String>> rows) {
        if (text.isEmpty()) {
            return;
        }
        int i = 0;
        int len = text.length();
        // Strip UTF-8 BOM if present
        if (text.charAt(0) == '\uFEFF') {
            i = 1;
        }
        List<String> currentRow = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean fieldStarted = false;

        while (i < len) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < len && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i += 2;
                    } else {
                        inQuotes = false;
                        i++;
                    }
                } else {
                    field.append(c);
                    i++;
                }
            } else {
                if (!fieldStarted && c == '"') {
                    inQuotes = true;
                    fieldStarted = true;
                    i++;
                } else if (c == ',') {
                    currentRow.add(field.toString());
                    field.setLength(0);
                    fieldStarted = false;
                    i++;
                } else if (c == '\r' || c == '\n') {
                    currentRow.add(field.toString());
                    field.setLength(0);
                    fieldStarted = false;
                    if (!isCompletelyEmptyRow(currentRow)) {
                        rows.add(currentRow);
                    }
                    currentRow = new ArrayList<>();
                    if (c == '\r' && i + 1 < len && text.charAt(i + 1) == '\n') {
                        i += 2;
                    } else {
                        i++;
                    }
                } else {
                    field.append(c);
                    fieldStarted = true;
                    i++;
                }
            }
        }
        if (fieldStarted || !currentRow.isEmpty()) {
            currentRow.add(field.toString());
            if (!isCompletelyEmptyRow(currentRow)) {
                rows.add(currentRow);
            }
        }
    }

    private static boolean isCompletelyEmptyRow(List<String> row) {
        return row.size() == 1 && row.get(0).isEmpty();
    }

    public static void writeAllAtomically(Path path, List<String> headers, List<List<String>> rows) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tempFile = path.resolveSibling(path.getFileName().toString() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
            writeRow(writer, headers);
            for (List<String> row : rows) {
                writeRow(writer, row);
            }
        }
        try {
            Files.move(tempFile, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicFallback) {
            Files.move(tempFile, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void writeRow(BufferedWriter writer, List<String> cells) throws IOException {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                writer.write(',');
            }
            writer.write(escape(cells.get(i)));
        }
        writer.write('\n');
    }

    public static String escape(String value) {
        String safe = value == null ? "" : value;
        StringBuilder sb = new StringBuilder(safe.length() + 4);
        sb.append('"');
        for (int i = 0; i < safe.length(); i++) {
            char c = safe.charAt(i);
            if (c == '"') {
                sb.append("\"\"");
            } else {
                sb.append(c);
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
