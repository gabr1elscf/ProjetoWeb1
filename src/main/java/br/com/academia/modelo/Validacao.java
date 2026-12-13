package br.com.academia.modelo;

public final class Validacao {
    private Validacao() { }

    public static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " é obrigatório.");
        }
        return valor.strip();
    }

    public static int positivo(int valor, String campo) {
        if (valor <= 0) throw new IllegalArgumentException(campo + " deve ser maior que zero.");
        return valor;
    }
}
