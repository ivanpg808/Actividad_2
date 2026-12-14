package common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class Metricas {
    public static final double REF = 1.1;

    private Metricas() {}

    public static double[][] idealNadir(List<double[]> todos) {
        int k = todos.get(0).length;
        double[] ideal = new double[k], nadir = new double[k];
        Arrays.fill(ideal, Double.POSITIVE_INFINITY);
        Arrays.fill(nadir, Double.NEGATIVE_INFINITY);
        for (double[] f : todos) for (int i = 0; i < k; i++) {
            ideal[i] = Math.min(ideal[i], f[i]);
            nadir[i] = Math.max(nadir[i], f[i]);
        }
        return new double[][]{ideal, nadir};
    }

    public static List<double[]> normalizar(List<double[]> fs, double[] ideal, double[] nadir) {
        List<double[]> r = new ArrayList<>();
        for (double[] f : fs) {
            double[] g = new double[f.length];
            for (int i = 0; i < f.length; i++) {
                double rango = nadir[i] - ideal[i];
                g[i] = rango < 1e-12 ? 0 : (f[i] - ideal[i]) / rango;
            }
            r.add(g);
        }
        return r;
    }

    public static double hv2(List<double[]> pts, double r1, double r2) {
        List<double[]> p = new ArrayList<>();
        for (double[] x : pts) if (x[0] < r1 && x[1] < r2) p.add(x);
        p.sort(Comparator.comparingDouble(x -> x[0]));
        double hv = 0, mejorF2 = r2;
        for (double[] x : p) {
            if (x[1] < mejorF2) {
                hv += (r1 - x[0]) * (mejorF2 - x[1]);
                mejorF2 = x[1];
            }
        }
        return hv;
    }

    public static double hv3(List<double[]> pts) {
        List<double[]> p = new ArrayList<>(pts);
        p.removeIf(x -> x[0] >= REF || x[1] >= REF || x[2] >= REF);
        if (p.isEmpty()) return 0;
        p.sort(Comparator.comparingDouble(x -> x[2]));
        double hv = 0;
        List<double[]> activos = new ArrayList<>();
        for (int i = 0; i < p.size(); i++) {
            activos.add(p.get(i));
            double z = p.get(i)[2];
            double zSig = (i + 1 < p.size()) ? p.get(i + 1)[2] : REF;
            if (zSig - z > 1e-15) hv += hv2(activos, REF, REF) * (zSig - z);
        }
        return hv;
    }

    public static double diversidad(List<double[]> pts) {
        int n = pts.size();
        if (n < 2) return 0;
        double s = 0;
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
            double q = 0;
            for (int k = 0; k < pts.get(i).length; k++) q += Math.pow(pts.get(i)[k] - pts.get(j)[k], 2);
            s += Math.sqrt(q);
        }
        return s / (n * (n - 1) / 2.0);
    }
}
