package common;

import common.Geometria.Poligono;
import common.Geometria.Punto;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Instancia {
    public record ZonaSensible(Punto c, double radio, double peso) {}

    public String nombre;
    public final List<Punto> nodos = new ArrayList<>();
    public final List<String> ids = new ArrayList<>();
    public int numDestinos;
    public int numEstaciones;
    public final List<Poligono> noFly = new ArrayList<>();
    public final List<ZonaSensible> zonasSensibles = new ArrayList<>();
    public double capacidadBateria;
    public double vientoX, vientoY;

    public int totalNodos() { return nodos.size(); }
    public boolean esEstacion(int i) { return i > numDestinos; }

    @SuppressWarnings("unchecked")
    public static Instancia cargar(Path fichero) throws IOException {
        Map<String, Object> m = (Map<String, Object>) Json.parse(Files.readString(fichero, StandardCharsets.UTF_8));
        Instancia ins = new Instancia();
        ins.nombre = (String) m.getOrDefault("name", fichero.getFileName().toString());

        ins.agregarNodo((Map<String, Object>) m.get("hub"), "H");
        List<Object> del = (List<Object>) m.get("deliveries");
        for (Object o : del) ins.agregarNodo((Map<String, Object>) o, "D" + ins.nodos.size());
        ins.numDestinos = del.size();
        List<Object> est = (List<Object>) m.getOrDefault("stations", List.of());
        for (Object o : est) ins.agregarNodo((Map<String, Object>) o, "S" + (ins.nodos.size() - ins.numDestinos));
        ins.numEstaciones = est.size();

        for (Object pol : (List<Object>) m.getOrDefault("noFly", List.of())) {
            List<Punto> v = new ArrayList<>();
            for (Object xy : (List<Object>) pol) {
                List<Object> c = (List<Object>) xy;
                v.add(new Punto(((Number) c.get(0)).doubleValue(), ((Number) c.get(1)).doubleValue()));
            }
            ins.noFly.add(new Poligono(v));
        }
        for (Object z : (List<Object>) m.getOrDefault("sensitiveZones", List.of())) {
            Map<String, Object> zm = (Map<String, Object>) z;
            ins.zonasSensibles.add(new ZonaSensible(new Punto(num(zm, "x"), num(zm, "y")), num(zm, "radius"), num(zm, "weight")));
        }
        ins.capacidadBateria = num((Map<String, Object>) m.get("battery"), "capacity");
        Map<String, Object> w = (Map<String, Object>) m.getOrDefault("wind", Map.of("vx", 0.0, "vy", 0.0));
        ins.vientoX = num(w, "vx");
        ins.vientoY = num(w, "vy");
        ins.validar();
        return ins;
    }

    private void agregarNodo(Map<String, Object> o, String idPorDefecto) {
        nodos.add(new Punto(num(o, "x"), num(o, "y")));
        ids.add((String) o.getOrDefault("id", idPorDefecto));
    }

    private static double num(Map<String, Object> m, String k) {
        Object v = m.get(k);
        if (v == null) throw new IllegalArgumentException("Falta el campo '" + k + "' en la instancia");
        return ((Number) v).doubleValue();
    }

    public void validar() {
        for (int i = 0; i < nodos.size(); i++)
            for (Poligono p : noFly)
                if (Geometria.puntoEnPoligono(nodos.get(i), p))
                    throw new IllegalArgumentException("El nodo " + ids.get(i) + " está dentro de una zona no-fly");
        if (Math.hypot(vientoX, vientoY) >= 0.9)
            throw new IllegalArgumentException("Viento demasiado fuerte (|w| debe ser < 0.9)");
    }

    public String aJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"name\": ").append(Json.quote(nombre)).append(",\n");
        sb.append("  \"hub\": ").append(nodoJson(0)).append(",\n");
        sb.append("  \"deliveries\": [\n");
        for (int i = 1; i <= numDestinos; i++) sb.append("    ").append(nodoJson(i)).append(i < numDestinos ? ",\n" : "\n");
        sb.append("  ],\n  \"stations\": [\n");
        for (int i = numDestinos + 1; i < nodos.size(); i++) sb.append("    ").append(nodoJson(i)).append(i < nodos.size() - 1 ? ",\n" : "\n");
        sb.append("  ],\n  \"noFly\": [\n");
        for (int k = 0; k < noFly.size(); k++) {
            sb.append("    [");
            List<Punto> v = noFly.get(k).v;
            for (int j = 0; j < v.size(); j++) sb.append(String.format(Locale.US, "[%.3f, %.3f]", v.get(j).x(), v.get(j).y())).append(j < v.size() - 1 ? ", " : "");
            sb.append("]").append(k < noFly.size() - 1 ? ",\n" : "\n");
        }
        sb.append("  ],\n  \"sensitiveZones\": [\n");
        for (int k = 0; k < zonasSensibles.size(); k++) {
            ZonaSensible z = zonasSensibles.get(k);
            sb.append(String.format(Locale.US, "    {\"x\": %.3f, \"y\": %.3f, \"radius\": %.3f, \"weight\": %.2f}", z.c().x(), z.c().y(), z.radio(), z.peso()))
              .append(k < zonasSensibles.size() - 1 ? ",\n" : "\n");
        }
        sb.append("  ],\n");
        sb.append(String.format(Locale.US, "  \"battery\": {\"capacity\": %.2f},\n", capacidadBateria));
        sb.append(String.format(Locale.US, "  \"wind\": {\"vx\": %.3f, \"vy\": %.3f}\n}\n", vientoX, vientoY));
        return sb.toString();
    }

    private String nodoJson(int i) {
        return String.format(Locale.US, "{\"id\": %s, \"x\": %.3f, \"y\": %.3f}", Json.quote(ids.get(i)), nodos.get(i).x(), nodos.get(i).y());
    }
}
