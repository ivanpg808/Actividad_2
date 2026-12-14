package common;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Json {
    private final String s;
    private int pos = 0;

    private Json(String s) { this.s = s; }

    public static Object parse(String text) {
        Json p = new Json(text);
        Object v = p.value();
        p.ws();
        if (p.pos != p.s.length()) throw p.error("Texto sobrante al final");
        return v;
    }

    private Object value() {
        ws();
        if (pos >= s.length()) throw error("Fin inesperado");
        char c = s.charAt(pos);
        switch (c) {
            case '{': return object();
            case '[': return array();
            case '"': return string();
            case 't': expect("true");  return Boolean.TRUE;
            case 'f': expect("false"); return Boolean.FALSE;
            case 'n': expect("null");  return null;
            default:  return number();
        }
    }

    private Map<String, Object> object() {
        Map<String, Object> m = new LinkedHashMap<>();
        pos++;
        ws();
        if (peek() == '}') { pos++; return m; }
        while (true) {
            ws();
            String k = string();
            ws();
            if (s.charAt(pos++) != ':') throw error("Se esperaba ':'");
            m.put(k, value());
            ws();
            char c = s.charAt(pos++);
            if (c == '}') return m;
            if (c != ',') throw error("Se esperaba ',' o '}'");
        }
    }

    private List<Object> array() {
        List<Object> l = new ArrayList<>();
        pos++;
        ws();
        if (peek() == ']') { pos++; return l; }
        while (true) {
            l.add(value());
            ws();
            char c = s.charAt(pos++);
            if (c == ']') return l;
            if (c != ',') throw error("Se esperaba ',' o ']'");
        }
    }

    private String string() {
        if (s.charAt(pos) != '"') throw error("Se esperaba '\"'");
        pos++;
        StringBuilder sb = new StringBuilder();
        while (true) {
            char c = s.charAt(pos++);
            if (c == '"') return sb.toString();
            if (c == '\\') {
                char e = s.charAt(pos++);
                switch (e) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case 'r': sb.append('\r'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'u': sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16)); pos += 4; break;
                    default: sb.append(e);
                }
            } else sb.append(c);
        }
    }

    private Double number() {
        int start = pos;
        while (pos < s.length() && "+-0123456789.eE".indexOf(s.charAt(pos)) >= 0) pos++;
        if (start == pos) throw error("Valor no reconocido");
        return Double.parseDouble(s.substring(start, pos));
    }

    private void ws() { while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++; }
    private char peek() { return pos < s.length() ? s.charAt(pos) : '\0'; }
    private void expect(String w) {
        if (!s.startsWith(w, pos)) throw error("Se esperaba " + w);
        pos += w.length();
    }
    private RuntimeException error(String msg) {
        return new IllegalArgumentException("JSON inválido (posición " + pos + "): " + msg);
    }

    public static String quote(String v) {
        return "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
