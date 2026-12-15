package br.com.estoque.consulta;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.math.*;
import java.time.*;
import java.util.*;

/** Conversão dos dados de domínio para resultados tabulares das consultas. */
public abstract class BaseConsultas {
  protected static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
  protected final EstoqueService estoque;

  protected BaseConsultas(EstoqueService estoque) {
    this.estoque = Objects.requireNonNull(estoque);
  }

  protected Tabela produtos(Collection<Produto> produtos) {
    return Tabela.criar(
        new String[] {"Código", "Produto", "Categoria", "Preço", "Saldo", "Mínimo", "Valor"},
        produtos.stream()
            .map(
                p ->
                    List.of(
                        p.id(),
                        p.nome(),
                        estoque.categoria(p.categoriaId()).nome(),
                        p.preco(),
                        p.quantidade(),
                        p.estoqueMinimo(),
                        p.valorEmEstoque()))
            .toList());
  }

  protected Tabela movimentos(Collection<Movimentacao> movimentos) {
    return Tabela.criar(
        new String[] {
          "Código", "Produto", "Nome", "Tipo", "Quantidade", "Saldo após", "Data", "Motivo"
        },
        movimentos.stream()
            .map(
                m ->
                    List.of(
                        m.id(),
                        m.produtoId(),
                        m.produtoNome(),
                        m.tipo(),
                        m.quantidade(),
                        m.saldoApos(),
                        m.instante().atZone(ZONA),
                        m.motivo()))
            .toList());
  }

  protected Tabela categorias(Collection<Categoria> categorias) {
    return Tabela.criar(
        new String[] {"Código", "Categoria"},
        categorias.stream().map(c -> List.of(c.id(), c.nome())).toList());
  }

  protected static int limite(String texto) {
    int valor = Integer.parseInt(texto);
    if (valor < 1 || valor > 10000)
      throw new IllegalArgumentException("Informe um limite entre 1 e 10000.");
    return valor;
  }

  protected static BigDecimal dinheiro(String texto) {
    BigDecimal valor = new BigDecimal(texto.replace(',', '.'));
    if (valor.signum() < 0) throw new IllegalArgumentException("O valor não pode ser negativo.");
    return valor;
  }
}
