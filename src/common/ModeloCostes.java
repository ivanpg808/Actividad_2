package common;

import common.Geometria.Punto;
import common.Instancia.ZonaSensible;

import java.util.ArrayList;
import java.util.List;

public final class ModeloCostes {
    public static final double RIESGO_BASE = 0.02;

    public static final double PASO = 0.05;

    public final Instancia ins;
    public final int n;
    public final int N;
    public final double[][] d, r, c;
    public final double B;
    public final int[] cargadores;
    public final double[] reserva;
    public final List<Punto>[][] caminos;
    public final GrafoVisibilidad grafo;
    public long msConstruccion;

    @SuppressWarnings("unchecked")
    public ModeloCostes(Instancia ins) {
        long t0 = System.nanoTime();
        this.ins = ins;
        this.n = ins.totalNodos();
        this.N = ins.numDestinos;
        this.B = ins.capacidadBateria;
        d = new double[n][n];
        r = new double[n][n];
        c = new double[n][n];
        caminos = new List[n][n];

        grafo = new GrafoVisibilidad(ins.nodos, ins.noFly);
        for (int i = 0; i < n; i++) {
            int[] pred = grafo.dijkstra(i);
            for (int j = 0; j < n; j++) {
                if (i == j) { caminos[i][j] = List.of(ins.nodos.get(i)); continue; }
                List<Punto> cam = grafo.camino(pred, i, j);
                caminos[i][j] = cam;
                for (int k = 0; k + 1 < cam.size(); k++) {
                    Punto a = cam.get(k), b = cam.get(k + 1);
                    double L = a.dist(b);
                    d[i][j] += L;
                    r[i][j] += riesgoSegmento(a, b);
                    c[i][j] += consumoSegmento(a, b);
                }
            }
        }

        cargadores = new int[1 + ins.numEstaciones];
        cargadores[0] = 0;
        for (int s = 0; s < ins.numEstaciones; s++) cargadores[s + 1] = N + 1 + s;

        reserva = new double[n];
        for (int j = 0; j < n; j++) {
            double m = Double.POSITIVE_INFINITY;
            for (int s : cargadores) m = Math.min(m, s == j ? 0 : c[j][s]);
            reserva[j] = m;
        }
        msConstruccion = (System.nanoTime() - t0) / 1_000_000;
    }

    private double riesgoSegmento(Punto a, Punto b) {
        double L = a.dist(b);
        int pasos = Math.max(1, (int) Math.ceil(L / PASO));
        double h = L / pasos, suma = 0;
        for (int k = 0; k < pasos; k++) {
            double t = (k + 0.5) / pasos;
            Punto p = new Punto(a.x() + t * (b.x() - a.x()), a.y() + t * (b.y() - a.y()));
            suma += densidadRiesgo(p) * h;
        }
        return suma;
    }

    public double densidadRiesgo(Punto p) {
        double rho = RIESGO_BASE;
        for (ZonaSensible z : ins.zonasSensibles) {
            double dd = p.dist(z.c());
            if (dd < z.radio()) rho += z.peso() * (1 - dd / z.radio());
        }
        return rho;
    }

    private double consumoSegmento(Punto a, Punto b) {
        double L = a.dist(b);
        if (L < 1e-12) return 0;
        double ux = (b.x() - a.x()) / L, uy = (b.y() - a.y()) / L;
        return L * (1 - (ins.vientoX * ux + ins.vientoY * uy));
    }

    public int[] destinos() {
        int[] dd = new int[N];
        for (int i = 0; i < N; i++) dd[i] = i + 1;
        return dd;
    }

    public List<Punto> polilinea(int[] ruta) {
        List<Punto> p = new ArrayList<>();
        p.add(ins.nodos.get(ruta[0]));
        for (int k = 0; k + 1 < ruta.length; k++) {
            List<Punto> cam = caminos[ruta[k]][ruta[k + 1]];
            for (int m = 1; m < cam.size(); m++) p.add(cam.get(m));
        }
        return p;
    }
}
