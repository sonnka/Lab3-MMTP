package ua.nure.mmtpr.lab3.web;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Json {

    private static final Pattern INTEGER = Pattern.compile("-?\\d+");

    private Json() {
    }

    static final class Obj {
        private final StringBuilder sb = new StringBuilder("{");

        Obj put(String key, String value) {
            return raw(key, value == null ? "null" : str(value));
        }

        Obj put(String key, long value) {
            return raw(key, String.valueOf(value));
        }

        Obj put(String key, boolean value) {
            return raw(key, String.valueOf(value));
        }

        Obj put(String key, int[] value) {
            return raw(key, array(value));
        }

        Obj put(String key, int[][] value) {
            return raw(key, matrix(value));
        }

        Obj raw(String key, String json) {
            if (sb.length() > 1) {
                sb.append(',');
            }
            sb.append(str(key)).append(':').append(json);
            return this;
        }

        @Override
        public String toString() {
            return sb + "}";
        }
    }

    static String array(int[] values) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            sb.append(i > 0 ? "," : "").append(values[i]);
        }
        return sb.append(']').toString();
    }

    static String matrix(int[][] m) {
        List<String> rows = new ArrayList<>();
        for (int[] row : m) {
            rows.add(array(row));
        }
        return list(rows);
    }

    static String list(List<String> items) {
        return "[" + String.join(",", items) + "]";
    }

    static String str(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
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
        return sb.append('"').toString();
    }

    static List<Integer> integers(String body) {
        List<Integer> result = new ArrayList<>();
        Matcher m = INTEGER.matcher(body);
        while (m.find()) {
            try {
                result.add(Integer.parseInt(m.group()));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Занадто велике число: " + m.group());
            }
        }
        return result;
    }
}
