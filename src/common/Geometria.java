package common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Geometria {
    public static final double EPS = 1e-9;

    private Geometria() {}

    public record Punto(double x, double y) {
        public double dist(Punto o) { return Math.hypot(x - o.x, y - o.y); }
    }

    public static final class Poligono {
        public final List<Punto> v;
        public Poligono(List<Punto> v) { this.v = List.copyOf(v); }

        public Punto centro() {
            double sx = 0, sy = 0;
            for (Punto p : v) { sx += p.x(); sy += p.y(); }
            return new Punto(sx / v.size(), sy / v.size());
        }

        public Poligono inflado(double delta) {
            Punto c = centro();
            List<Punto> r = new ArrayList<>();
            for (Punto p : v) r.add(new Punto(c.x() + (p.x() - c.x()) * (1 + delta),
                                              c.y() + (p.y() - c.y()) * (1 + delta)));
            return new Poligono(r);
        }
    }

    public static double orient(Punto a, Punto b, Punto c) {
        return (b.x() - a.x()) * (c.y() - a.y()) - (b.y() - a.y()) * (c.x() - a.x());
    }

    private static int signo(double v) { return v > EPS ? 1 : (v < -EPS ? -1 : 0); }

    private static boolean enSegmento(Punto a, Punto b, Punto c) {
        return Math.min(a.x(), b.x()) - EPS <= c.x() && c.x() <= Math.max(a.x(), b.x()) + EPS
            && Math.min(a.y(), b.y()) - EPS <= c.y() && c.y() <= Math.max(a.y(), b.y()) + EPS;
    }

    public static boolean segmentosSeCortan(Punto p1, Punto p2, Punto p3, Punto p4) {
        int d1 = signo(orient(p3, p4, p1));
        int d2 = signo(orient(p3, p4, p2));
        int d3 = signo(orient(p1, p2, p3));
        int d4 = signo(orient(p1, p2, p4));
        if (d1 * d2 < 0 && d3 * d4 < 0) return true;
        if (d1 == 0 && enSegmento(p3, p4, p1)) return true;
        if (d2 == 0 && enSegmento(p3, p4, p2)) return true;
        if (d3 == 0 && enSegmento(p1, p2, p3)) return true;
        if (d4 == 0 && enSegmento(p1, p2, p4)) return true;
        return false;
    }

    public static boolean segmentosSeCruzanPropiamente(Punto p1, Punto p2, Punto p3, Punto p4) {
        int d1 = signo(orient(p3, p4, p1));
        int d2 = signo(orient(p3, p4, p2));
        int d3 = signo(orient(p1, p2, p3));
        int d4 = signo(orient(p1, p2, p4));
        return d1 * d2 < 0 && d3 * d4 < 0;
    }

    public static boolean puntoEnPoligono(Punto p, Poligono pol) {
        boolean dentro = false;
        List<Punto> v = pol.v;
        for (int i = 0, j = v.size() - 1; i < v.size(); j = i++) {
            Punto a = v.get(i), b = v.get(j);
            boolean cruza = (a.y() > p.y()) != (b.y() > p.y());
            if (cruza) {
                double xCorte = a.x() + (p.y() - a.y()) * (b.x() - a.x()) / (b.y() - a.y());
                if (p.x() < xCorte) dentro = !dentro;
            }
        }
        return dentro;
    }

    public static boolean segmentoInvadePoligono(Punto a, Punto b, Poligono pol) {
        List<Punto> v = pol.v;
        for (int i = 0; i < v.size(); i++) {
            Punto c = v.get(i), d = v.get((i + 1) % v.size());
            if (segmentosSeCortan(a, b, c, d)) return true;
        }
        Punto medio = new Punto((a.x() + b.x()) / 2, (a.y() + b.y()) / 2);
        return puntoEnPoligono(medio, pol);
    }

    public static boolean visible(Punto a, Punto b, List<Poligono> zonas) {
        for (Poligono z : zonas) if (segmentoInvadePoligono(a, b, z)) return false;
        return true;
    }

    public static List<Integer> envolventeConvexa(List<Punto> pts) {
        int n = pts.size();
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < n; i++) idx.add(i);
        idx.sort((i, j) -> {
            int c = Double.compare(pts.get(i).x(), pts.get(j).x());
            return c != 0 ? c : Double.compare(pts.get(i).y(), pts.get(j).y());
        });
        if (n < 3) return idx;
        int[] h = new int[2 * n];
        int k = 0;
        for (int i = 0; i < n; i++) {
            while (k >= 2 && orient(pts.get(h[k - 2]), pts.get(h[k - 1]), pts.get(idx.get(i))) <= 0) k--;
            h[k++] = idx.get(i);
        }
        for (int i = n - 2, t = k + 1; i >= 0; i--) {
            while (k >= t && orient(pts.get(h[k - 2]), pts.get(h[k - 1]), pts.get(idx.get(i))) <= 0) k--;
            h[k++] = idx.get(i);
        }
        List<Integer> r = new ArrayList<>();
        for (int i = 0; i < k - 1; i++) r.add(h[i]);
        return r;
    }

    public static double angulo(Punto c, Punto p) {
        double a = Math.atan2(p.y() - c.y(), p.x() - c.x());
        return a < 0 ? a + 2 * Math.PI : a;
    }

    public static <T> List<T> invertida(List<T> l) { List<T> r = new ArrayList<>(l); Collections.reverse(r); return r; }
}
