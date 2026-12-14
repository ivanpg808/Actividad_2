package exact_bb;

import common.AlgoritmoMultiobjetivo;
import common.ArchivoPareto;
import common.EvaluadorRuta;
import common.EvaluadorRuta.Estado;
import common.ModeloCostes;

import java.util.Locale;

public final class RamificacionPoda implements AlgoritmoMultiobjetivo {
    private final long limiteMs;
    private ModeloCostes m;
    private EvaluadorRuta ev;
    private ArchivoPareto archivo;
    private double[][][] M;
    private double[][] minEntCarg;
    private boolean[] pendiente;
    private int[] orden;
    private double escD, escR;
    private long nodos, podas, t0;
    private boolean completo;

    public RamificacionPoda(long limiteMs) { this.limiteMs = limiteMs; }

    @Override public String nombre() { return "exact_bb"; }

    @Override
    public ArchivoPareto resolver(ModeloCostes modelo, long semilla) {
        this.m = modelo;
        this.ev = new EvaluadorRuta(m);
        this.archivo = new ArchivoPareto();
        this.M = new double[][][]{m.d, m.r, m.c};
        int n = m.n, N = m.N;
        nodos = podas = 0;
        completo = true;
        t0 = System.nanoTime();

        minEntCarg = new double[3][n];
        for (int k = 0; k < 3; k++)
            for (int v = 0; v < n; v++) {
                double mn = Double.POSITIVE_INFINITY;
                for (int s : m.cargadores) if (s != v) mn = Math.min(mn, M[k][s][v]);
                minEntCarg[k][v] = mn;
            }
        escD = media(m.d); escR = media(m.r);

        double[][] pesos = {{1, 0}, {0, 1}, {0.5, 0.5}};
        for (double[] w : pesos) archivo.agregar(ev.evaluar(vecinoMasProximo(w[0], w[1])));

        pendiente = new boolean[n];
        for (int v = 1; v <= N; v++) pendiente[v] = true;
        orden = new int[N];
        try {
            dfs(0, new Estado(m.B));
        } catch (TiempoAgotado e) {
            completo = false;
        }
        return archivo;
    }

    private static final class TiempoAgotado extends RuntimeException {
        TiempoAgotado() { super(null, null, false, false); }
    }

    private void dfs(int prof, Estado e) {
        nodos++;
        if ((nodos & 1023) == 0 && (System.nanoTime() - t0) / 1_000_000 > limiteMs) throw new TiempoAgotado();

        int N = m.N;
        if (prof == N) {
            Estado f = e.copia();
            if (ev.paso(f, 0) == EvaluadorRuta.IMPOSIBLE) return;
            double[] obj = {f.dist, f.riesgo, f.recargas};
            if (!archivo.dominaDebilA(obj)) archivo.agregar(ev.evaluar(orden.clone()));
            return;
        }

        if (archivo.dominaDebilA(cotaInferior(e))) { podas++; return; }

        int[] hijos = new int[N - prof];
        double[] clave = new double[N - prof];
        int h = 0;
        for (int v = 1; v <= N; v++) if (pendiente[v]) {
            hijos[h] = v;
            clave[h] = m.d[e.actual][v] / escD + m.r[e.actual][v] / escR;
            h++;
        }
        ordenarPorClave(hijos, clave);

        Estado guardado = e.copia();
        for (int v : hijos) {
            if (ev.paso(e, v) != EvaluadorRuta.IMPOSIBLE) {
                pendiente[v] = false;
                orden[prof] = v;
                dfs(prof + 1, e);
                pendiente[v] = true;
            }
            e.copiarDe(guardado);
        }
    }

    private double[] cotaInferior(Estado e) {
        double[] resto = new double[3];
        int N = m.N;
        for (int v = 0; v <= N; v++) {
            if (v != 0 && !pendiente[v]) continue;
            for (int k = 0; k < 3; k++) {
                double mn = minEntCarg[k][v];
                if (v != e.actual) mn = Math.min(mn, M[k][e.actual][v]);
                for (int u = 1; u <= N; u++)
                    if (pendiente[u] && u != v && M[k][u][v] < mn) mn = M[k][u][v];
                resto[k] += mn;
            }
        }
        double falta = resto[2] - e.bat;
        int recargasExtra = falta > 1e-9 ? (int) Math.ceil(falta / m.B - 1e-9) : 0;
        return new double[]{e.dist + resto[0], e.riesgo + resto[1], e.recargas + recargasExtra};
    }

    private int[] vecinoMasProximo(double wd, double wr) {
        int N = m.N;
        boolean[] usado = new boolean[N + 1];
        int[] o = new int[N];
        int act = 0;
        for (int k = 0; k < N; k++) {
            int mejor = -1;
            double mv = Double.POSITIVE_INFINITY;
            for (int v = 1; v <= N; v++) if (!usado[v]) {
                double val = wd * m.d[act][v] / escD + wr * m.r[act][v] / escR;
                if (val < mv) { mv = val; mejor = v; }
            }
            usado[mejor] = true;
            o[k] = mejor;
            act = mejor;
        }
        return o;
    }

    private static void ordenarPorClave(int[] a, double[] k) {
        for (int i = 1; i < a.length; i++) {
            int va = a[i]; double vk = k[i]; int j = i - 1;
            while (j >= 0 && k[j] > vk) { a[j + 1] = a[j]; k[j + 1] = k[j]; j--; }
            a[j + 1] = va; k[j + 1] = vk;
        }
    }

    private static double media(double[][] x) {
        double s = 0; int c = 0;
        for (int i = 0; i < x.length; i++) for (int j = 0; j < x.length; j++) if (i != j) { s += x[i][j]; c++; }
        return s / c;
    }

    @Override public String estadisticas() {
        return String.format(Locale.US, "nodos=%d podas=%d completo=%s", nodos, podas, completo);
    }

    public boolean completo() { return completo; }
    public long nodos() { return nodos; }
}
