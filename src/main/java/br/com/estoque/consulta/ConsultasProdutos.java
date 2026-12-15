package br.com.estoque.consulta;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public final class ConsultasProdutos extends BaseConsultas {
  public ConsultasProdutos(EstoqueService estoque) {
    super(estoque);
  }

  @Consulta(nome = "produtos-com-saldo", descricao = "Consulta os produtos com unidades em estoque")
  public Tabela qProdutosComSaldo(String[] args) {
    return produtos(estoque.produtos().stream().filter(p -> p.quantidade() > 0).toList());
  }

  @Consulta(
      nome = "produtos-abaixo-minimo",
      descricao = "Separa os produtos abaixo do estoque mínimo")
  public Tabela qProdutosAbaixoMinimo(String[] args) {
    return produtos(
        estoque.produtos().stream().filter(p -> p.quantidade() < p.estoqueMinimo()).toList());
  }

  @Consulta(
      nome = "produtos-no-minimo",
      descricao = "Localiza produtos exatamente no limite mínimo")
  public Tabela qProdutosNoMinimo(String[] args) {
    return produtos(
        estoque.produtos().stream().filter(p -> p.quantidade() == p.estoqueMinimo()).toList());
  }

  @Consulta(
      nome = "produtos-sem-preco",
      descricao = "Identifica produtos cadastrados com preço zero")
  public Tabela qProdutosSemPreco(String[] args) {
    return produtos(estoque.produtos().stream().filter(p -> p.preco().signum() == 0).toList());
  }

  @Consulta(
      nome = "produtos-sem-minimo",
      descricao = "Lista produtos sem política de estoque mínimo")
  public Tabela qProdutosSemMinimo(String[] args) {
    return produtos(estoque.produtos().stream().filter(p -> p.estoqueMinimo() == 0).toList());
  }

  @Consulta(
      nome = "produtos-faixa-preco",
      descricao = "Filtra os produtos por faixa inclusiva de preço",
      campos = {"Preço mínimo", "Preço máximo"})
  public Tabela qProdutosFaixaPreco(String[] args) {
    var min = dinheiro(args[0]);
    var max = dinheiro(args[1]);
    if (min.compareTo(max) > 0) throw new IllegalArgumentException("Faixa de preço invertida.");
    return produtos(
        estoque.produtos().stream()
            .filter(p -> p.preco().compareTo(min) >= 0 && p.preco().compareTo(max) <= 0)
            .toList());
  }

  @Consulta(
      nome = "produtos-faixa-saldo",
      descricao = "Consulta produtos por intervalo inclusivo de quantidade",
      campos = {"Quantidade mínima", "Quantidade máxima"})
  public Tabela qProdutosFaixaSaldo(String[] args) {
    int min = Integer.parseInt(args[0]), max = Integer.parseInt(args[1]);
    if (min < 0 || max < min) throw new IllegalArgumentException("Faixa de quantidade inválida.");
    return produtos(
        estoque.produtos().stream()
            .filter(p -> p.quantidade() >= min && p.quantidade() <= max)
            .toList());
  }

  @Consulta(
      nome = "produtos-categoria",
      descricao = "Consulta todos os produtos de uma categoria",
      campos = {"Código da categoria"})
  public Tabela qProdutosCategoria(String[] args) {
    long id = Long.parseLong(args[0]);
    estoque.categoria(id);
    return produtos(estoque.produtos().stream().filter(p -> p.categoriaId() == id).toList());
  }

  @Consulta(
      nome = "produtos-sem-movimentacao",
      descricao = "Encontra produtos sem qualquer movimentação")
  public Tabela qProdutosSemMovimentacao(String[] args) {
    var ids = estoque.historico().stream().map(Movimentacao::produtoId).collect(Collectors.toSet());
    return produtos(estoque.produtos().stream().filter(p -> !ids.contains(p.id())).toList());
  }

  @Consulta(
      nome = "produtos-sem-saidas",
      descricao = "Identifica produtos que ainda não tiveram saídas")
  public Tabela qProdutosSemSaidas(String[] args) {
    var ids =
        estoque.historico().stream()
            .filter(m -> m.tipo() == Movimentacao.Tipo.SAIDA)
            .map(Movimentacao::produtoId)
            .collect(Collectors.toSet());
    return produtos(estoque.produtos().stream().filter(p -> !ids.contains(p.id())).toList());
  }

  @Consulta(
      nome = "produtos-acima-valor",
      descricao = "Seleciona produtos com capital imobilizado acima do valor informado",
      campos = {"Valor mínimo exclusivo"})
  public Tabela qProdutosAcimaValor(String[] args) {
    var valor = dinheiro(args[0]);
    return produtos(
        estoque.produtos().stream().filter(p -> p.valorEmEstoque().compareTo(valor) > 0).toList());
  }

  @Consulta(
      nome = "produtos-excesso",
      descricao = "Detecta produtos acima de um múltiplo do estoque mínimo",
      campos = {"Multiplicador inteiro positivo"})
  public Tabela qProdutosExcesso(String[] args) {
    int fator = limite(args[0]);
    return produtos(
        estoque.produtos().stream()
            .filter(p -> p.estoqueMinimo() > 0 && p.quantidade() > (long) p.estoqueMinimo() * fator)
            .toList());
  }

  @Consulta(
      nome = "produtos-ordenados",
      descricao = "Ordena a consulta por nome, preço, saldo ou valor",
      campos = {"Critério: nome, preco, saldo ou valor"})
  public Tabela qProdutosOrdenados(String[] args) {
    Comparator<Produto> ordem =
        switch (args[0].toLowerCase(Locale.ROOT)) {
          case "nome" -> Comparator.comparing(Produto::nome, String.CASE_INSENSITIVE_ORDER);
          case "preco" -> Comparator.comparing(Produto::preco);
          case "saldo" -> Comparator.comparingInt(Produto::quantidade);
          case "valor" -> Comparator.comparing(Produto::valorEmEstoque);
          default -> throw new IllegalArgumentException("Critério de ordenação desconhecido.");
        };
    return produtos(
        estoque.produtos().stream().sorted(ordem.thenComparingLong(Produto::id)).toList());
  }

  @Consulta(
      nome = "produtos-maior-capital",
      descricao = "Apresenta os produtos com maior valor total em estoque",
      campos = {"Quantidade de resultados"})
  public Tabela qProdutosMaiorCapital(String[] args) {
    int n = limite(args[0]);
    return produtos(
        estoque.produtos().stream()
            .sorted(
                Comparator.comparing(Produto::valorEmEstoque)
                    .reversed()
                    .thenComparingLong(Produto::id))
            .limit(n)
            .toList());
  }

  @Consulta(
      nome = "produtos-maior-deficit",
      descricao = "Prioriza produtos pela quantidade faltante até o mínimo",
      campos = {"Quantidade de resultados"})
  public Tabela qProdutosMaiorDeficit(String[] args) {
    int n = limite(args[0]);
    return produtos(
        estoque.produtos().stream()
            .filter(p -> p.quantidade() < p.estoqueMinimo())
            .sorted(
                Comparator.comparingInt((Produto p) -> p.estoqueMinimo() - p.quantidade())
                    .reversed()
                    .thenComparingLong(Produto::id))
            .limit(n)
            .toList());
  }

  @Consulta(
      nome = "produtos-reposicao",
      descricao = "Calcula a quantidade e o valor para recompor o mínimo")
  public Tabela qProdutosReposicao(String[] args) {
    return Tabela.criar(
        new String[] {"Código", "Produto", "Faltante", "Custo pelo preço atual"},
        estoque.produtos().stream()
            .filter(p -> p.quantidade() < p.estoqueMinimo())
            .map(
                p ->
                    List.of(
                        p.id(),
                        p.nome(),
                        p.estoqueMinimo() - p.quantidade(),
                        p.preco().multiply(BigDecimal.valueOf(p.estoqueMinimo() - p.quantidade()))))
            .toList());
  }

  @Consulta(
      nome = "produtos-percentual-minimo",
      descricao = "Exibe o saldo como percentual do estoque mínimo")
  public Tabela qProdutosPercentualMinimo(String[] args) {
    return Tabela.criar(
        new String[] {"Código", "Produto", "Percentual do mínimo"},
        estoque.produtos().stream()
            .map(
                p ->
                    List.of(
                        p.id(),
                        p.nome(),
                        p.estoqueMinimo() == 0
                            ? "SEM MÍNIMO"
                            : BigDecimal.valueOf(p.quantidade())
                                .multiply(new BigDecimal("100"))
                                .divide(
                                    BigDecimal.valueOf(p.estoqueMinimo()), 2, RoundingMode.HALF_UP)
                                .toPlainString()))
            .toList());
  }

  @Consulta(
      nome = "produtos-nomes-repetidos",
      descricao = "Localiza produtos com nomes repetidos no cadastro")
  public Tabela qProdutosNomesRepetidos(String[] args) {
    var nomes =
        estoque.produtos().stream()
            .collect(
                Collectors.groupingBy(
                    p -> p.nome().toLowerCase(Locale.ROOT), Collectors.counting()));
    return produtos(
        estoque.produtos().stream()
            .filter(p -> nomes.get(p.nome().toLowerCase(Locale.ROOT)) > 1)
            .toList());
  }

  @Consulta(
      nome = "produtos-detalhe",
      descricao = "Mostra o cadastro completo de um produto pelo código",
      campos = {"Código do produto"})
  public Tabela qProdutosDetalhe(String[] args) {
    return produtos(List.of(estoque.produto(Long.parseLong(args[0]))));
  }

  @Consulta(
      nome = "produtos-preco-igual",
      descricao = "Localiza produtos com um preço unitário exato",
      campos = {"Preço unitário"})
  public Tabela qProdutosPrecoIgual(String[] args) {
    var preco = dinheiro(args[0]);
    return produtos(
        estoque.produtos().stream().filter(p -> p.preco().compareTo(preco) == 0).toList());
  }
}
