package experimentos;

import common.Geometria.Poligono;
import common.Geometria.Punto;
import common.Instancia;
import common.Instancia.ZonaSensible;
import common.ModeloCostes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class GraficasSvg {
    private GraficasSvg() {}

    public static final Map<String, String> COLORES = new LinkedHashMap<>();
    static {
        COLORES.put("exact_bb", "#2a6fdb");
        COLORES.put("geo_heuristic", "#e07b00");
        COLORES.put("metaheuristic", "#1a9e5a");
    }
    private static final String FUENTE = "font-family='Arial,Helvetica,sans-serif'";
    private static final int W = 720, H = 440, ML = 80, MR = 180, MT = 50, MB = 60;

    private static String f(double v) { return String.format(Locale.US, "%.2f", v); }

    private static StringBuilder cabecera(String titulo, String ejeX, String ejeY) {
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns='http://www.w3.org/2000/svg' width='").append(W).append("' height='").append(H)
          .append("' viewBox='0 0 ").append(W).append(' ').append(H).append("'>\n");
        sb.append("<rect width='100%' height='100%' fill='white'/>\n");
        sb.append("<text x='").append(W / 2).append("' y='28' text-anchor='middle' font-size='17' font-weight='bold' ").append(FUENTE).append(">").append(titulo).append("</text>\n");
        sb.append("<text x='").append(ML + (W - ML - MR) / 2).append("' y='").append(H - 15).append("' text-anchor='middle' font-size='13' ").append(FUENTE).append(">").append(ejeX).append("</text>\n");
        sb.append("<text transform='translate(20,").append(MT + (H - MT - MB) / 2).append(") rotate(-90)' text-anchor='middle' font-size='13' ").append(FUENTE).append(">").append(ejeY).append("</text>\n");
        return sb;
    }

    private static void leyenda(StringBuilder sb, List<String> nombres) {
        int y = MT + 10;
        for (String n : nombres) {
            sb.append("<rect x='").append(W - MR + 20).append("' y='").append(y - 10).append("' width='14' height='14' fill='").append(COLORES.getOrDefault(n, "#888")).append("'/>");
            sb.append("<text x='").append(W - MR + 40).append("' y='").append(y + 2).append("' font-size='13' ").append(FUENTE).append(">").append(n).append("</text>\n");
            y += 24;
        }
    }

    private static void guardar(StringBuilder sb, Path p) throws IOException {
        sb.append("</svg>\n");
        Files.writeString(p, sb.toString(), StandardCharsets.UTF_8);
    }

    public static void lineasLogY(String titulo, String ejeX, String ejeY, int[] xs,
                                  Map<String, double[]> series, Path salida) throws IOException {
        StringBuilder sb = cabecera(titulo, ejeX, ejeY);
        double mn = Double.POSITIVE_INFINITY, mx = 0;
        for (double[] ys : series.values()) for (double y : ys) { mn = Math.min(mn, Math.max(y, 1e-3)); mx = Math.max(mx, y); }
        int lmin = (int) Math.floor(Math.log10(mn)), lmax = (int) Math.ceil(Math.log10(mx));
        if (lmax == lmin) lmax++;
        int pw = W - ML - MR, ph = H - MT - MB;
        final int lmn = lmin, lmx = lmax;
        java.util.function.DoubleUnaryOperator py = y -> MT + ph - (Math.log10(Math.max(y, 1e-3)) - lmn) / (lmx - lmn) * ph;
        java.util.function.IntToDoubleFunction px = i -> ML + (xs.length == 1 ? pw / 2.0 : i * pw / (double) (xs.length - 1));
        for (int e = lmin; e <= lmax; e++) {
            double y = py.applyAsDouble(Math.pow(10, e));
            sb.append("<line x1='").append(ML).append("' x2='").append(ML + pw).append("' y1='").append(f(y)).append("' y2='").append(f(y)).append("' stroke='#ddd'/>");
            sb.append("<text x='").append(ML - 8).append("' y='").append(f(y + 4)).append("' text-anchor='end' font-size='12' ").append(FUENTE).append(">1e").append(e).append("</text>\n");
        }
        for (int i = 0; i < xs.length; i++)
            sb.append("<text x='").append(f(px.applyAsDouble(i))).append("' y='").append(MT + ph + 20).append("' text-anchor='middle' font-size='12' ").append(FUENTE).append(">").append(xs[i]).append("</text>\n");
        sb.append("<rect x='").append(ML).append("' y='").append(MT).append("' width='").append(pw).append("' height='").append(ph).append("' fill='none' stroke='#444'/>\n");
        for (Map.Entry<String, double[]> s : series.entrySet()) {
            String col = COLORES.getOrDefault(s.getKey(), "#888");
            StringBuilder pts = new StringBuilder();
            for (int i = 0; i < xs.length; i++) pts.append(f(px.applyAsDouble(i))).append(',').append(f(py.applyAsDouble(s.getValue()[i]))).append(' ');
            sb.append("<polyline points='").append(pts).append("' fill='none' stroke='").append(col).append("' stroke-width='2.5'/>\n");
            for (int i = 0; i < xs.length; i++)
                sb.append("<circle cx='").append(f(px.applyAsDouble(i))).append("' cy='").append(f(py.applyAsDouble(s.getValue()[i]))).append("' r='4.5' fill='").append(col).append("'/>\n");
        }
        leyenda(sb, List.copyOf(series.keySet()));
        guardar(sb, salida);
    }

    public static void barras(String titulo, String ejeY, int[] xs, Map<String, double[]> medias,
                              Map<String, double[]> desv, Path salida) throws IOException {
        StringBuilder sb = cabecera(titulo, "Número de destinos N", ejeY);
        double mx = 0;
        for (String k : medias.keySet()) for (int i = 0; i < xs.length; i++) mx = Math.max(mx, medias.get(k)[i] + (desv != null ? desv.get(k)[i] : 0));
        mx = mx <= 0 ? 1 : mx * 1.1;
        int pw = W - ML - MR, ph = H - MT - MB;
        for (int t = 0; t <= 5; t++) {
            double v = mx * t / 5, y = MT + ph - v / mx * ph;
            sb.append("<line x1='").append(ML).append("' x2='").append(ML + pw).append("' y1='").append(f(y)).append("' y2='").append(f(y)).append("' stroke='#ddd'/>");
            sb.append("<text x='").append(ML - 8).append("' y='").append(f(y + 4)).append("' text-anchor='end' font-size='12' ").append(FUENTE).append(">").append(String.format(Locale.US, "%.3f", v)).append("</text>\n");
        }
        double grupo = pw / (double) xs.length;
        int ns = medias.size();
        double bw = grupo * 0.7 / ns;
        int si = 0;
        for (Map.Entry<String, double[]> s : medias.entrySet()) {
            String col = COLORES.getOrDefault(s.getKey(), "#888");
            for (int i = 0; i < xs.length; i++) {
                double v = s.getValue()[i];
                double x = ML + i * grupo + grupo * 0.15 + si * bw;
                double y = MT + ph - v / mx * ph;
                sb.append("<rect x='").append(f(x)).append("' y='").append(f(y)).append("' width='").append(f(bw - 2)).append("' height='").append(f(MT + ph - y)).append("' fill='").append(col).append("'/>\n");
                if (desv != null && desv.get(s.getKey())[i] > 0) {
                    double e = desv.get(s.getKey())[i], cx = x + (bw - 2) / 2;
                    double y1 = MT + ph - (v + e) / mx * ph, y2 = MT + ph - Math.max(0, v - e) / mx * ph;
                    sb.append("<line x1='").append(f(cx)).append("' x2='").append(f(cx)).append("' y1='").append(f(y1)).append("' y2='").append(f(y2)).append("' stroke='black'/>\n");
                    sb.append("<line x1='").append(f(cx - 4)).append("' x2='").append(f(cx + 4)).append("' y1='").append(f(y1)).append("' y2='").append(f(y1)).append("' stroke='black'/>\n");
                }
            }
            si++;
        }
        for (int i = 0; i < xs.length; i++)
            sb.append("<text x='").append(f(ML + i * grupo + grupo / 2)).append("' y='").append(MT + ph + 20).append("' text-anchor='middle' font-size='12' ").append(FUENTE).append(">N = ").append(xs[i]).append("</text>\n");
        sb.append("<rect x='").append(ML).append("' y='").append(MT).append("' width='").append(pw).append("' height='").append(ph).append("' fill='none' stroke='#444'/>\n");
        leyenda(sb, List.copyOf(medias.keySet()));
        guardar(sb, salida);
    }

    public static void frontera(String titulo, Map<String, List<double[]>> frentes, Path salida) throws IOException {
        StringBuilder sb = cabecera(titulo, "Distancia total (km)", "Riesgo acumulado");
        double x0 = Double.POSITIVE_INFINITY, x1 = Double.NEGATIVE_INFINITY, y0 = x0, y1 = x1;
        for (List<double[]> l : frentes.values()) for (double[] p : l) {
            x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]);
        }
        double dx = Math.max(1e-6, x1 - x0) * 0.08, dy = Math.max(1e-6, y1 - y0) * 0.08;
        x0 -= dx; x1 += dx; y0 -= dy; y1 += dy;
        int pw = W - ML - MR, ph = H - MT - MB;
        for (int t = 0; t <= 5; t++) {
            double vx = x0 + (x1 - x0) * t / 5, vy = y0 + (y1 - y0) * t / 5;
            double X = ML + pw * t / 5.0, Y = MT + ph - ph * t / 5.0;
            sb.append("<line x1='").append(f(X)).append("' x2='").append(f(X)).append("' y1='").append(MT).append("' y2='").append(MT + ph).append("' stroke='#eee'/>");
            sb.append("<line x1='").append(ML).append("' x2='").append(ML + pw).append("' y1='").append(f(Y)).append("' y2='").append(f(Y)).append("' stroke='#eee'/>");
            sb.append("<text x='").append(f(X)).append("' y='").append(MT + ph + 18).append("' text-anchor='middle' font-size='11' ").append(FUENTE).append(">").append(String.format(Locale.US, "%.1f", vx)).append("</text>");
            sb.append("<text x='").append(ML - 6).append("' y='").append(f(Y + 4)).append("' text-anchor='end' font-size='11' ").append(FUENTE).append(">").append(String.format(Locale.US, "%.2f", vy)).append("</text>\n");
        }
        sb.append("<rect x='").append(ML).append("' y='").append(MT).append("' width='").append(pw).append("' height='").append(ph).append("' fill='none' stroke='#444'/>\n");
        String[] formas = {"circle", "square", "triangle"};
        int si = 0;
        for (Map.Entry<String, List<double[]>> e : frentes.entrySet()) {
            String col = COLORES.getOrDefault(e.getKey(), "#888");
            for (double[] p : e.getValue()) {
                double X = ML + (p[0] - x0) / (x1 - x0) * pw, Y = MT + ph - (p[1] - y0) / (y1 - y0) * ph;
                switch (formas[si % 3]) {
                    case "circle" -> sb.append("<circle cx='").append(f(X)).append("' cy='").append(f(Y)).append("' r='6' fill='none' stroke='").append(col).append("' stroke-width='2'/>");
                    case "square" -> sb.append("<rect x='").append(f(X - 4)).append("' y='").append(f(Y - 4)).append("' width='8' height='8' fill='").append(col).append("' fill-opacity='0.75'/>");
                    default -> sb.append("<path d='M").append(f(X)).append(',').append(f(Y - 5)).append(" L").append(f(X - 4.5)).append(',').append(f(Y + 3.5)).append(" L").append(f(X + 4.5)).append(',').append(f(Y + 3.5)).append(" Z' fill='").append(col).append("'/>");
                }
                sb.append("<text x='").append(f(X + 6)).append("' y='").append(f(Y - 5)).append("' font-size='9' fill='").append(col).append("' ").append(FUENTE).append(">").append((int) p[2]).append("</text>\n");
            }
            si++;
        }
        leyenda(sb, List.copyOf(frentes.keySet()));
        sb.append("<text x='").append(W - MR + 20).append("' y='").append(MT + 100).append("' font-size='11' ").append(FUENTE).append(">número junto al punto</text>");
        sb.append("<text x='").append(W - MR + 20).append("' y='").append(MT + 115).append("' font-size='11' ").append(FUENTE).append(">= recargas</text>\n");
        guardar(sb, salida);
    }

    public static void mapa(String titulo, ModeloCostes m, int[] ruta, Path salida) throws IOException {
        Instancia ins = m.ins;
        int S = 520, mg = 40;
        java.util.function.DoubleUnaryOperator X = x -> mg + x / 10.0 * (S - 2 * mg);
        java.util.function.DoubleUnaryOperator Y = y -> S - mg - y / 10.0 * (S - 2 * mg);
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns='http://www.w3.org/2000/svg' width='").append(S).append("' height='").append(S + 30).append("'>\n<rect width='100%' height='100%' fill='white'/>\n");
        sb.append("<text x='").append(S / 2).append("' y='22' text-anchor='middle' font-size='15' font-weight='bold' ").append(FUENTE).append(">").append(titulo).append("</text>\n");
        sb.append("<g transform='translate(0,20)'>\n");
        sb.append("<rect x='").append(mg).append("' y='").append(mg).append("' width='").append(S - 2 * mg).append("' height='").append(S - 2 * mg).append("' fill='#fafafa' stroke='#999'/>\n");
        for (ZonaSensible z : ins.zonasSensibles)
            sb.append("<circle cx='").append(f(X.applyAsDouble(z.c().x()))).append("' cy='").append(f(Y.applyAsDouble(z.c().y()))).append("' r='").append(f(z.radio() / 10 * (S - 2 * mg)))
              .append("' fill='#f5c542' fill-opacity='").append(f(0.12 + 0.12 * z.peso())).append("'/>\n");
        for (Poligono p : ins.noFly) {
            StringBuilder pts = new StringBuilder();
            for (Punto q : p.v) pts.append(f(X.applyAsDouble(q.x()))).append(',').append(f(Y.applyAsDouble(q.y()))).append(' ');
            sb.append("<polygon points='").append(pts).append("' fill='#d62728' fill-opacity='0.35' stroke='#a00' stroke-width='1.5'/>\n");
        }
        if (ruta != null) {
            StringBuilder pts = new StringBuilder();
            for (Punto q : m.polilinea(ruta)) pts.append(f(X.applyAsDouble(q.x()))).append(',').append(f(Y.applyAsDouble(q.y()))).append(' ');
            sb.append("<polyline points='").append(pts).append("' fill='none' stroke='#2a6fdb' stroke-width='2'/>\n");
        }
        for (int i = 0; i < ins.totalNodos(); i++) {
            Punto q = ins.nodos.get(i);
            double cx = X.applyAsDouble(q.x()), cy = Y.applyAsDouble(q.y());
            if (i == 0) sb.append("<rect x='").append(f(cx - 7)).append("' y='").append(f(cy - 7)).append("' width='14' height='14' fill='black'/>");
            else if (ins.esEstacion(i)) sb.append("<path d='M").append(f(cx)).append(',').append(f(cy - 8)).append(" L").append(f(cx - 7)).append(',').append(f(cy + 6)).append(" L").append(f(cx + 7)).append(',').append(f(cy + 6)).append(" Z' fill='#1a9e5a'/>");
            else sb.append("<circle cx='").append(f(cx)).append("' cy='").append(f(cy)).append("' r='4.5' fill='#333'/>");
            sb.append("<text x='").append(f(cx + 6)).append("' y='").append(f(cy - 6)).append("' font-size='10' ").append(FUENTE).append(">").append(ins.ids.get(i)).append("</text>\n");
        }
        sb.append("</g>\n");
        guardar(sb, salida);
    }
}
