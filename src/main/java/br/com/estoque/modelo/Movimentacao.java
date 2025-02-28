package br.com.estoque.modelo;

import java.time.Instant;

/** Guarda o nome na data da operação, inclusive após editar ou excluir o produto. */
public record Movimentacao(long id, long produtoId, String produtoNome, Tipo tipo,
                           int quantidade, int saldoApos, Instant instante, String motivo) {
    public enum Tipo { ENTRADA, SAIDA }

    public Movimentacao {
        if (id <= 0 || produtoId <= 0 || quantidade <= 0 || saldoApos < 0) {
            throw new IllegalArgumentException("Dados de movimentação inválidos.");
        }
        produtoNome = Categoria.validarNome(produtoNome);
        if (tipo == null || instante == null) {
            throw new IllegalArgumentException("Informe tipo e data da movimentação.");
        }
        motivo = Categoria.validarNome(motivo);
    }
}
