package common;

public interface AlgoritmoMultiobjetivo {
    String nombre();
    ArchivoPareto resolver(ModeloCostes m, long semilla);

    String estadisticas();
}
