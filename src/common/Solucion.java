package common;

import java.util.Arrays;

public final class Solucion {
    public final int[] orden;
    public final int[] ruta;
    public final double distancia, riesgo, energia;
    public final int recargas;
    public final boolean factible;

    public Solucion(int[] orden, int[] ruta, double distancia, double riesgo, double energia, int recargas, boolean factible) {
        this.orden = orden;
        this.ruta = ruta;
        this.distancia = distancia;
        this.riesgo = riesgo;
        this.energia = energia;
        this.recargas = recargas;
        this.factible = factible;
    }

    public double[] objetivos() { return new double[]{distancia, riesgo, recargas}; }

    public static boolean domina(double[] a, double[] b) {
        boolean mejorEnAlguno = false;
        for (int k = 0; k < a.length; k++) {
            if (a[k] > b[k] + 1e-9) return false;
            if (a[k] < b[k] - 1e-9) mejorEnAlguno = true;
        }
        return mejorEnAlguno;
    }

    public static boolean dominaDebil(double[] a, double[] b) {
        for (int k = 0; k < a.length; k++) if (a[k] > b[k] + 1e-9) return false;
        return true;
    }

    @Override public String toString() {
        return String.format(java.util.Locale.US, "dist=%.3f riesgo=%.3f recargas=%d ruta=%s",
                distancia, riesgo, recargas, Arrays.toString(ruta));
    }
}
