package br.com.estoque.modelo;

public record ItemMovimento(long produtoId, Movimentacao.Tipo tipo, int quantidade, String motivo) {
  public ItemMovimento {
    if (produtoId <= 0 || tipo == null || quantidade <= 0)
      throw new IllegalArgumentException("Item de movimentação inválido.");
    motivo = Categoria.validarNome(motivo);
  }
}
