package br.com.academia.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Plano implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int id;
    private final String nome;
    private final BigDecimal valor;
    private final int duracaoMeses;

    public Plano(int id, String nome, BigDecimal valor, int duracaoMeses) {
        this.id = Validacao.positivo(id, "Código");
        this.nome = Validacao.texto(nome, "Nome do plano");
        if (valor == null || valor.signum() <= 0 || valor.compareTo(new BigDecimal("999999.99")) > 0) {
            throw new IllegalArgumentException("O valor deve estar entre R$ 0,01 e R$ 999.999,99.");
        }
        try { this.valor = valor.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException e) { throw new IllegalArgumentException("Use no máximo duas casas decimais."); }
        if (duracaoMeses < 1 || duracaoMeses > 120) {
            throw new IllegalArgumentException("A duração deve ser de 1 a 120 meses.");
        }
        this.duracaoMeses = duracaoMeses;
    }

    public int getId() { return id; }
    public String getNome() { return nome; }
    public BigDecimal getValor() { return valor; }
    public int getDuracaoMeses() { return duracaoMeses; }

    @Override
    public String toString() {
        return id + " - " + nome + " | Valor total: R$ " + valor.toPlainString().replace('.', ',')
                + " | Duração: " + duracaoMeses + " mês(es)";
    }
}
