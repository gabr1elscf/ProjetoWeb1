package br.com.estoque.modelo;

import java.math.BigDecimal;

public record CadastroProduto(String nome, long categoriaId, BigDecimal preco, int minimo) {
  public CadastroProduto {
    nome = Categoria.validarNome(nome);
    preco = Produto.validarPreco(preco);
    if (categoriaId <= 0 || minimo < 0)
      throw new IllegalArgumentException("Categoria ou mínimo inválido no cadastro.");
  }
}
