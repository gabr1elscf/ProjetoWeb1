package br.com.estoque.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record Produto(
    long id, String nome, long categoriaId, BigDecimal preco, int quantidade, int estoqueMinimo) {
  public Produto {
    if (id <= 0 || categoriaId <= 0) throw new IllegalArgumentException("Código inválido.");
    nome = Categoria.validarNome(nome);
    preco = validarPreco(preco);
    if (quantidade < 0 || estoqueMinimo < 0) {
      throw new IllegalArgumentException("Quantidade e estoque mínimo não podem ser negativos.");
    }
  }

  public boolean estoqueBaixo() {
    return quantidade <= estoqueMinimo;
  }

  public BigDecimal valorEmEstoque() {
    return preco.multiply(BigDecimal.valueOf(quantidade));
  }

  public Produto comQuantidade(int novaQuantidade) {
    return new Produto(id, nome, categoriaId, preco, novaQuantidade, estoqueMinimo);
  }

  public static BigDecimal validarPreco(BigDecimal preco) {
    if (preco == null || preco.signum() < 0) {
      throw new IllegalArgumentException("Preço inválido ou muito alto.");
    }
    preco = preco.stripTrailingZeros();
    if (preco.scale() > 2) {
      throw new IllegalArgumentException("O preço deve ter até duas casas decimais.");
    }
    if ((long) preco.precision() - preco.scale() > 14) {
      throw new IllegalArgumentException("Preço máximo permitido: 99999999999999,99.");
    }
    return preco.setScale(2, RoundingMode.UNNECESSARY);
  }
}
