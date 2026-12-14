package metaheuristic;

import common.AlgoritmoMultiobjetivo;
import common.ArchivoPareto;
import common.EvaluadorRuta;
import common.ModeloCostes;
import common.Solucion;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class RecocidoSimulado implements AlgoritmoMultiobjetivo {
    private final int iterPorDestino;
    private long evaluaciones, aceptadas;

    public RecocidoSimulado(int iterPorDestino) { this.iterPorDestino = iterPorDestino; }

    @Override public String nombre() { return "metaheuristic"; }

    @Override
    public ArchivoPareto resolver(ModeloCostes m, long semilla) {
        Random rnd = new Random(semilla);
        EvaluadorRuta ev = new EvaluadorRuta(m);
        ArchivoPareto archivo = new ArchivoPareto(100);
        evaluaciones = aceptadas = 0;
        int N = m.N;
        int iters = iterPorDestino * N;

        int[] x = permutacionAleatoria(N, rnd);
        Solucion sx = ev.evaluar(x);
        double[] esc = {sx.distancia, sx.riesgo, Math.max(1, sx.recargas)};
        archivo.agregar(sx);

        List<double[]> pesos = pesosSimplex(3);
        java.util.Collections.shuffle(pesos, rnd);

        for (double[] w : pesos) {
            Solucion mejorIni = sx;
            for (Solucion s : archivo.soluciones()) if (g(s, w, esc) < g(mejorIni, w, esc)) mejorIni = s;
            x = mejorIni.orden.clone();
            double gx = g(mejorIni, w, esc);

            double sumaDelta = 0; int cnt = 0;
            for (int k = 0; k < 50; k++) {
                double gy = g(ev.evaluar(vecino(x, rnd)), w, esc);
                if (gy > gx) { sumaDelta += gy - gx; cnt++; }
            }
            double T0 = cnt > 0 ? (sumaDelta / cnt) / Math.log(2) : 1e-3;
            double Tf = T0 * 1e-3;
            double alfa = Math.pow(Tf / T0, 1.0 / iters);
            double T = T0;

            for (int it = 0; it < iters; it++) {
                int[] y = vecino(x, rnd);
                Solucion sy = ev.evaluar(y);
                evaluaciones++;
                if (!sy.factible) continue;
                archivo.agregar(sy);
                double gy = g(sy, w, esc);
                double delta = gy - gx;
                if (delta <= 0 || rnd.nextDouble() < Math.exp(-delta / T)) {
                    x = y;
                    gx = gy;
                    aceptadas++;
                }
                T *= alfa;
            }
        }
        return archivo;
    }

    private static double g(Solucion s, double[] w, double[] esc) {
        double[] f = s.objetivos();
        double mx = 0, sum = 0;
        for (int k = 0; k < 3; k++) {
            double v = w[k] * f[k] / esc[k];
            mx = Math.max(mx, v);
            sum += v;
        }
        return mx + 0.05 * sum;
    }

    private static int[] vecino(int[] x, Random rnd) {
        int n = x.length;
        int[] y = x.clone();
        if (n < 2) return y;
        int i = rnd.nextInt(n), j = rnd.nextInt(n);
        while (j == i) j = rnd.nextInt(n);
        switch (rnd.nextInt(3)) {
            case 0: {
                int a = Math.min(i, j), b = Math.max(i, j);
                while (a < b) { int t = y[a]; y[a] = y[b]; y[b] = t; a++; b--; }
                break;
            }
            case 1: {
                int t = y[i]; y[i] = y[j]; y[j] = t;
                break;
            }
            default: {
                int v = y[i];
                if (i < j) System.arraycopy(y, i + 1, y, i, j - i);
                else System.arraycopy(y, j, y, j + 1, i - j);
                y[j] = v;
            }
        }
        return y;
    }

    private static int[] permutacionAleatoria(int N, Random rnd) {
        int[] p = new int[N];
        for (int i = 0; i < N; i++) p[i] = i + 1;
        for (int i = N - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = p[i]; p[i] = p[j]; p[j] = t;
        }
        return p;
    }

    private static List<double[]> pesosSimplex(int k) {
        List<double[]> l = new ArrayList<>();
        for (int a = 0; a <= k; a++) for (int b = 0; a + b <= k; b++)
            l.add(new double[]{a / (double) k, b / (double) k, (k - a - b) / (double) k});
        return l;
    }

    @Override public String estadisticas() {
        return String.format(Locale.US, "evaluaciones=%d aceptadas=%d", evaluaciones, aceptadas);
    }
}
