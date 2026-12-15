package com.example.plainweb;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Just enough JSON, written by hand. A real project uses a library (Jackson, lesson 38).
 * Writing: quote strings, join arrays.
 * Reading: one flat object whose values are strings or whole numbers, e.g.
 * {"title":"Dune","author":"Frank Herbert","year":1965}
 */
final class Json {

    private Json() {
    }

    /** A Java string as a JSON string literal: quotes around it, special characters escaped. */
    static String quote(String s) {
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
                        sb.append(String.format("\\u%04x", (int) c));   // other control characters
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    /** Already-built JSON values joined into an array: [a,b,c] */
    static String array(List<String> jsonValues) {
        return "[" + String.join(",", jsonValues) + "]";
    }

    /** {"error":"..."} */
    static String error(String message) {
        return "{\"error\":" + quote(message) + "}";
    }

    /**
     * Parses a flat JSON object. Values become String or Long.
     * Throws IllegalArgumentException with a short reason if the text is not that.
     */
    static Map<String, Object> parseObject(String text) {
        return new Parser(text).object();
    }

    /** A tiny hand-written parser: one position in the text, moving left to right. */
    private static final class Parser {
        private final String s;
        private int pos = 0;

        Parser(String s) {
            this.s = s;
        }

        Map<String, Object> object() {
            Map<String, Object> result = new LinkedHashMap<>();
            expect('{');
            skipSpaces();
            if (peek() == '}') {
                pos++;
            } else {
                while (true) {
                    skipSpaces();
                    String key = string();
                    skipSpaces();
                    expect(':');
                    skipSpaces();
                    result.put(key, value());
                    skipSpaces();
                    char c = peek();
                    if (c != ',' && c != '}') throw fail("expected ',' or '}'");
                    pos++;
                    if (c == '}') break;
                }
            }
            skipSpaces();
            if (pos != s.length()) throw fail("unexpected text after the object");
            return result;
        }

        private Object value() {
            char c = peek();
            if (c == '"') return string();
            if (c == '-' || Character.isDigit(c)) return number();
            throw fail("expected a string or a number");
        }

        private String string() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = next();
                if (c == '"') return sb.toString();
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                char e = next();
                switch (e) {
                    case '"', '\\', '/' -> sb.append(e);
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'u' -> {
                        if (pos + 4 > s.length()) throw fail("bad \\u escape");
                        sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                        pos += 4;
                    }
                    default -> throw fail("bad escape \\" + e);
                }
            }
        }

        private Long number() {
            int start = pos;
            if (peek() == '-') pos++;
            while (pos < s.length() && Character.isDigit(s.charAt(pos))) pos++;
            try {
                return Long.parseLong(s.substring(start, pos));
            } catch (NumberFormatException e) {
                throw fail("bad number");
            }
        }

        private void skipSpaces() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        private char peek() {
            if (pos >= s.length()) throw fail("unexpected end of input");
            return s.charAt(pos);
        }

        private char next() {
            char c = peek();
            pos++;
            return c;
        }

        private void expect(char c) {
            if (next() != c) {
                pos--;
                throw fail("expected '" + c + "'");
            }
        }

        private IllegalArgumentException fail(String reason) {
            return new IllegalArgumentException("invalid JSON at position " + pos + ": " + reason);
        }
    }
}
