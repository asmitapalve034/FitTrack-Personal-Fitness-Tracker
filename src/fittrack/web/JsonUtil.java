package fittrack.web;

import java.util.LinkedHashMap;
import java.util.Map;

/** Minimal Core Java JSON serializer and flat-object parser (no external libraries). */
public final class JsonUtil {
    private JsonUtil() { }

    public static String quote(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder(s.length() + 2);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    /** Parses a flat JSON object such as {"activity":"Run","minutes":30} into string key-value pairs. */
    public static Map<String, String> parseObject(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        if (json == null) return map;
        String s = json.trim();
        if (!s.startsWith("{") || !s.endsWith("}")) {
            throw new IllegalArgumentException("Expected JSON object.");
        }
        int i = 1;
        int end = s.length() - 1;
        while (i < end) {
            i = skipWs(s, i, end);
            if (i >= end) break;
            if (s.charAt(i) == ',') {
                i++;
                continue;
            }
            if (s.charAt(i) != '"') {
                throw new IllegalArgumentException("Expected key at position " + i);
            }
            int[] keyEnd = new int[1];
            String key = readString(s, i, keyEnd);
            i = skipWs(s, keyEnd[0], end);
            if (i >= end || s.charAt(i) != ':') {
                throw new IllegalArgumentException("Expected ':' after key " + key);
            }
            i = skipWs(s, i + 1, end);
            if (i >= end) {
                throw new IllegalArgumentException("Expected value for key " + key);
            }
            String value;
            if (s.charAt(i) == '"') {
                int[] valEnd = new int[1];
                value = readString(s, i, valEnd);
                i = valEnd[0];
            } else {
                int start = i;
                while (i < end && s.charAt(i) != ',') {
                    i++;
                }
                value = s.substring(start, i).trim();
                if ("null".equals(value)) value = null;
            }
            map.put(key, value);
        }
        return map;
    }

    private static int skipWs(String s, int i, int end) {
        while (i < end && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
        return i;
    }

    private static String readString(String s, int start, int[] outNext) {
        StringBuilder sb = new StringBuilder();
        int i = start + 1;
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '"') {
                outNext[0] = i;
                return sb.toString();
            }
            if (c == '\\' && i < s.length()) {
                char esc = s.charAt(i++);
                switch (esc) {
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case '/': sb.append('/'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'u':
                        if (i + 4 <= s.length()) {
                            sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                            i += 4;
                        }
                        break;
                    default: sb.append(esc);
                }
            } else {
                sb.append(c);
            }
        }
        throw new IllegalArgumentException("Unterminated JSON string.");
    }
}
