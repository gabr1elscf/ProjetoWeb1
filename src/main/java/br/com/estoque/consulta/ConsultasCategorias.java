package br.com.estoque.consulta;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public final class ConsultasCategorias extends BaseConsultas {
  public ConsultasCategorias(EstoqueService estoque) {
    super(estoque);
  }

  @Consulta(
      nome = "categorias-vazias",
      descricao = "Lista as categorias que ainda não possuem produtos")
  public Tabela qCategoriasVazias(String[] args) {
    var ids = estoque.produtos().stream().map(Produto::categoriaId).collect(Collectors.toSet());
    return categorias(estoque.categorias().stream().filter(c -> !ids.contains(c.id())).toList());
  }

  @Consulta(
      nome = "categorias-resumo",
      descricao = "Resume quantidades e valor do estoque por categoria")
  public Tabela qCategoriasResumo(String[] args) {
    return Tabela.criar(
        new String[] {"Código", "Categoria", "Produtos", "Unidades", "Valor"},
        estoque.categorias().stream()
            .map(
                c -> {
                  var ps =
                      estoque.produtos().stream().filter(p -> p.categoriaId() == c.id()).toList();
                  return List.of(
                      c.id(),
                      c.nome(),
                      ps.size(),
                      ps.stream().mapToLong(Produto::quantidade).sum(),
                      ps.stream()
                          .map(Produto::valorEmEstoque)
                          .reduce(new BigDecimal("0.00"), BigDecimal::add));
                })
            .toList());
  }

  @Consulta(
      nome = "categorias-com-alertas",
      descricao = "Identifica categorias afetadas por estoque baixo")
  public Tabela qCategoriasComAlertas(String[] args) {
    var ids =
        estoque.produtos().stream()
            .filter(Produto::estoqueBaixo)
            .map(Produto::categoriaId)
            .collect(Collectors.toSet());
    return categorias(estoque.categorias().stream().filter(c -> ids.contains(c.id())).toList());
  }

  @Consulta(
      nome = "categorias-rupturas",
      descricao = "Conta os produtos em ruptura em cada categoria")
  public Tabela qCategoriasRupturas(String[] args) {
    return Tabela.criar(
        new String[] {"Código", "Categoria", "Rupturas"},
        estoque.categorias().stream()
            .map(
                c ->
                    List.of(
                        c.id(),
                        c.nome(),
                        estoque.produtos().stream()
                            .filter(p -> p.categoriaId() == c.id() && p.quantidade() == 0)
                            .count()))
            .toList());
  }

  @Consulta(nome = "categorias-capital", descricao = "Ordena categorias pelo capital imobilizado")
  public Tabela qCategoriasCapital(String[] args) {
    var totais =
        estoque.produtos().stream()
            .collect(
                Collectors.groupingBy(
                    Produto::categoriaId,
                    Collectors.reducing(
                        new BigDecimal("0.00"), Produto::valorEmEstoque, BigDecimal::add)));
    return Tabela.criar(
        new String[] {"Código", "Categoria", "Valor"},
        estoque.categorias().stream()
            .sorted(
                Comparator.comparing((Categoria c) -> totais.getOrDefault(c.id(), BigDecimal.ZERO))
                    .reversed()
                    .thenComparingLong(Categoria::id))
            .map(
                c -> List.of(c.id(), c.nome(), totais.getOrDefault(c.id(), new BigDecimal("0.00"))))
            .toList());
  }

  @Consulta(
      nome = "categorias-participacao",
      descricao = "Calcula a participação de cada categoria no valor total")
  public Tabela qCategoriasParticipacao(String[] args) {
    var total = estoque.valorTotal();
    return Tabela.criar(
        new String[] {"Código", "Categoria", "Percentual"},
        estoque.categorias().stream()
            .map(
                c -> {
                  var valor =
                      estoque.produtos().stream()
                          .filter(p -> p.categoriaId() == c.id())
                          .map(Produto::valorEmEstoque)
                          .reduce(BigDecimal.ZERO, BigDecimal::add);
                  return List.of(
                      c.id(),
                      c.nome(),
                      total.signum() == 0
                          ? "0.00"
                          : valor
                              .multiply(new BigDecimal("100"))
                              .divide(total, 2, RoundingMode.HALF_UP)
                              .toPlainString());
                })
            .toList());
  }

  @Consulta(
      nome = "categorias-reposicao",
      descricao = "Consolida a necessidade de reposição por categoria")
  public Tabela qCategoriasReposicao(String[] args) {
    return Tabela.criar(
        new String[] {"Código", "Categoria", "Unidades faltantes", "Valor estimado"},
        estoque.categorias().stream()
            .map(
                c -> {
                  var ps =
                      estoque.produtos().stream()
                          .filter(
                              p -> p.categoriaId() == c.id() && p.quantidade() < p.estoqueMinimo())
                          .toList();
                  return List.of(
                      c.id(),
                      c.nome(),
                      ps.stream().mapToLong(p -> p.estoqueMinimo() - p.quantidade()).sum(),
                      ps.stream()
                          .map(
                              p ->
                                  p.preco()
                                      .multiply(
                                          BigDecimal.valueOf(p.estoqueMinimo() - p.quantidade())))
                          .reduce(new BigDecimal("0.00"), BigDecimal::add));
                })
            .toList());
  }

  @Consulta(
      nome = "categorias-preco-medio",
      descricao = "Apura o preço médio de cadastro por categoria")
  public Tabela qCategoriasPrecoMedio(String[] args) {
    return Tabela.criar(
        new String[] {"Código", "Categoria", "Preço médio"},
        estoque.categorias().stream()
            .map(
                c -> {
                  var ps =
                      estoque.produtos().stream().filter(p -> p.categoriaId() == c.id()).toList();
                  return List.of(
                      c.id(),
                      c.nome(),
                      ps.isEmpty()
                          ? "0.00"
                          : ps.stream()
                              .map(Produto::preco)
                              .reduce(BigDecimal.ZERO, BigDecimal::add)
                              .divide(BigDecimal.valueOf(ps.size()), 2, RoundingMode.HALF_UP)
                              .toPlainString());
                })
            .toList());
  }

  @Consulta(
      nome = "categorias-sem-saldo",
      descricao = "Localiza categorias cadastradas cujo saldo total é zero")
  public Tabela qCategoriasSemSaldo(String[] args) {
    return categorias(
        estoque.categorias().stream()
            .filter(
                c ->
                    estoque.produtos().stream()
                            .filter(p -> p.categoriaId() == c.id())
                            .mapToLong(Produto::quantidade)
                            .sum()
                        == 0)
            .toList());
  }

  @Consulta(
      nome = "categorias-detalhe",
      descricao = "Apresenta uma categoria e seus vínculos atuais",
      campos = {"Código da categoria"})
  public Tabela qCategoriasDetalhe(String[] args) {
    var c = estoque.categoria(Long.parseLong(args[0]));
    return Tabela.criar(
        new String[] {"Código", "Categoria", "Produtos vinculados"},
        List.of(
            List.of(
                c.id(),
                c.nome(),
                estoque.produtos().stream().filter(p -> p.categoriaId() == c.id()).count())));
  }
}
