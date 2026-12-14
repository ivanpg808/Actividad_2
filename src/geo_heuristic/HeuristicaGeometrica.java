package geo_heuristic;

import common.AlgoritmoMultiobjetivo;
import common.ArchivoPareto;
import common.EvaluadorRuta;
import common.Geometria;
import common.Geometria.Punto;
import common.ModeloCostes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HeuristicaGeometrica implements AlgoritmoMultiobjetivo {
    private ModeloCostes m;
    private int rutasGeneradas, crucesEliminados;

    @Override public String nombre() { return "geo_heuristic"; }

    @Override
    public ArchivoPareto resolver(ModeloCostes modelo, long semilla) {
        this.m = modelo;
        EvaluadorRuta ev = new EvaluadorRuta(m);
        ArchivoPareto archivo = new ArchivoPareto();
        rutasGeneradas = crucesEliminados = 0;
        double eD = media(m.d), eR = media(m.r), eC = media(m.c);

        for (double[] w : rejillaSimplex(4)) {
            double[][] W = new double[m.n][m.n];
            for (int i = 0; i < m.n; i++) for (int j = 0; j < m.n; j++)
                W[i][j] = w[0] * m.d[i][j] / eD + w[1] * m.r[i][j] / eR + w[2] * m.c[i][j] / eC;

            List<int[]> candidatos = new ArrayList<>();
            candidatos.add(insercionEnvolvente(W));
            candidatos.addAll(barridoAngular());
            candidatos.add(vecinoMasProximo(W));

            for (int[] orden : candidatos) {
                archivo.agregar(ev.evaluar(orden));
                int[] mejorada = mejorar(orden, W);
                archivo.agregar(ev.evaluar(mejorada));
                rutasGeneradas += 2;
            }
        }
        return archivo;
    }

    static List<double[]> rejillaSimplex(int k) {
        List<double[]> l = new ArrayList<>();
        for (int a = 0; a <= k; a++) for (int b = 0; a + b <= k; b++)
            l.add(new double[]{a / (double) k, b / (double) k, (k - a - b) / (double) k});
        return l;
    }

    private int[] insercionEnvolvente(double[][] W) {
        int N = m.N;
        List<Punto> pts = new ArrayList<>();
        for (int i = 0; i <= N; i++) pts.add(m.ins.nodos.get(i));
        List<Integer> ciclo = new ArrayList<>(Geometria.envolventeConvexa(pts));
        boolean[] dentro = new boolean[N + 1];
        for (int v : ciclo) dentro[v] = true;

        int restantes = N + 1 - ciclo.size();
        while (restantes-- > 0) {
            int mejorV = -1, mejorPos = -1;
            double mejorInc = Double.POSITIVE_INFINITY;
            for (int v = 0; v <= N; v++) if (!dentro[v]) {
                for (int p = 0; p < ciclo.size(); p++) {
                    int a = ciclo.get(p), b = ciclo.get((p + 1) % ciclo.size());
                    double inc = W[a][v] + W[v][b] - W[a][b];
                    if (inc < mejorInc) { mejorInc = inc; mejorV = v; mejorPos = p + 1; }
                }
            }
            ciclo.add(mejorPos, mejorV);
            dentro[mejorV] = true;
        }

        int h = ciclo.indexOf(0);
        int[] orden = new int[N];
        for (int k = 1; k <= N; k++) orden[k - 1] = ciclo.get((h + k) % ciclo.size());
        return orden;
    }

    private List<int[]> barridoAngular() {
        int N = m.N;
        Punto hub = m.ins.nodos.get(0);
        Integer[] porAngulo = new Integer[N];
        for (int i = 0; i < N; i++) porAngulo[i] = i + 1;
        java.util.Arrays.sort(porAngulo, (a, b) -> Double.compare(
                Geometria.angulo(hub, m.ins.nodos.get(a)), Geometria.angulo(hub, m.ins.nodos.get(b))));
        List<int[]> l = new ArrayList<>();
        for (int ini = 0; ini < N; ini++) {
            int[] horario = new int[N], antihorario = new int[N];
            for (int k = 0; k < N; k++) {
                antihorario[k] = porAngulo[(ini + k) % N];
                horario[k] = porAngulo[((ini - k) % N + N) % N];
            }
            l.add(antihorario);
            l.add(horario);
        }
        return l;
    }

    private int[] vecinoMasProximo(double[][] W) {
        int N = m.N;
        boolean[] usado = new boolean[N + 1];
        int[] o = new int[N];
        int act = 0;
        for (int k = 0; k < N; k++) {
            int mejor = -1;
            for (int v = 1; v <= N; v++) if (!usado[v] && (mejor < 0 || W[act][v] < W[act][mejor])) mejor = v;
            usado[mejor] = true;
            o[k] = act = mejor;
        }
        return o;
    }

    private int[] mejorar(int[] orden, double[][] W) {
        int N = m.N;
        int[] t = new int[N + 2];
        System.arraycopy(orden, 0, t, 1, N);
        dosOpt(t, W, true);
        dosOpt(t, W, false);
        int[] r = new int[N];
        System.arraycopy(t, 1, r, 0, N);
        return r;
    }

    private void dosOpt(int[] t, double[][] W, boolean soloCruces) {
        int L = t.length;
        double[] PF = new double[L], PB = new double[L];
        boolean mejora = true;
        int iter = 0;
        while (mejora && iter++ < 1000) {
            mejora = false;
            for (int p = 1; p < L; p++) {
                PF[p] = PF[p - 1] + W[t[p - 1]][t[p]];
                PB[p] = PB[p - 1] + W[t[p]][t[p - 1]];
            }
            buscar:
            for (int i = 0; i < L - 3; i++) {
                for (int j = i + 2; j < L - 1; j++) {
                    if (soloCruces && !seCruzan(t[i], t[i + 1], t[j], t[j + 1])) continue;
                    double antes = W[t[i]][t[i + 1]] + (PF[j] - PF[i + 1]) + W[t[j]][t[j + 1]];
                    double despues = W[t[i]][t[j]] + (PB[j] - PB[i + 1]) + W[t[i + 1]][t[j + 1]];
                    if (despues < antes - 1e-9) {
                        invertir(t, i + 1, j);
                        if (soloCruces) crucesEliminados++;
                        mejora = true;
                        break buscar;
                    }
                }
            }
        }
    }

    private boolean seCruzan(int a, int b, int c, int d) {
        if (a == c || a == d || b == c || b == d) return false;
        List<Punto> P = m.ins.nodos;
        return Geometria.segmentosSeCruzanPropiamente(P.get(a), P.get(b), P.get(c), P.get(d));
    }

    private static void invertir(int[] t, int i, int j) {
        while (i < j) { int x = t[i]; t[i] = t[j]; t[j] = x; i++; j--; }
    }

    private static double media(double[][] x) {
        double s = 0; int c = 0;
        for (int i = 0; i < x.length; i++) for (int j = 0; j < x.length; j++) if (i != j) { s += x[i][j]; c++; }
        return s / c;
    }

    @Override public String estadisticas() {
        return String.format(Locale.US, "rutas=%d crucesEliminados=%d", rutasGeneradas, crucesEliminados);
    }
}
