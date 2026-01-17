package br.com.estoque.consulta;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.math.*;
import java.time.*;
import java.util.*;

public final class ConsultasIndicadores extends BaseConsultas {
  public ConsultasIndicadores(EstoqueService estoque) {
    super(estoque);
  }

  @Consulta(nome = "preco-medio", descricao = "Apura a média dos preços unitários")
  public Tabela qPrecoMedio(String[] args) {
    return Tabela.valor(
        "Resultado",
        estoque.produtos().isEmpty()
            ? new BigDecimal("0.00")
            : estoque.produtos().stream()
                .map(Produto::preco)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(estoque.produtos().size()), 2, RoundingMode.HALF_UP));
  }

  @Consulta(
      nome = "preco-amplitude",
      descricao = "Calcula a diferença entre o maior e o menor preço")
  public Tabela qPrecoAmplitude(String[] args) {
    return Tabela.valor(
        "Resultado",
        estoque.produtos().stream()
            .map(Produto::preco)
            .max(BigDecimal::compareTo)
            .orElse(new BigDecimal("0.00"))
            .subtract(
                estoque.produtos().stream()
                    .map(Produto::preco)
                    .min(BigDecimal::compareTo)
                    .orElse(new BigDecimal("0.00"))));
  }

  @Consulta(
      nome = "preco-ponderado",
      descricao = "Calcula o preço médio ponderado pelas unidades em estoque")
  public Tabela qPrecoPonderado(String[] args) {
    return Tabela.valor(
        "Resultado",
        estoque.produtos().stream().mapToLong(Produto::quantidade).sum() == 0
            ? new BigDecimal("0.00")
            : estoque
                .valorTotal()
                .divide(
                    BigDecimal.valueOf(
                        estoque.produtos().stream().mapToLong(Produto::quantidade).sum()),
                    2,
                    RoundingMode.HALF_UP));
  }

  @Consulta(
      nome = "reposicao-unidades",
      descricao = "Totaliza as unidades faltantes até o estoque mínimo")
  public Tabela qReposicaoUnidades(String[] args) {
    return Tabela.valor(
        "Resultado",
        estoque.produtos().stream()
            .mapToLong(p -> Math.max(0, p.estoqueMinimo() - p.quantidade()))
            .sum());
  }

  @Consulta(
      nome = "reposicao-valor",
      descricao = "Estima o valor total para recompor o estoque mínimo")
  public Tabela qReposicaoValor(String[] args) {
    return Tabela.valor(
        "Resultado",
        estoque.produtos().stream()
            .map(
                p ->
                    p.preco()
                        .multiply(
                            BigDecimal.valueOf(Math.max(0, p.estoqueMinimo() - p.quantidade()))))
            .reduce(new BigDecimal("0.00"), BigDecimal::add));
  }

  @Consulta(
      nome = "estoque-valor-minimo",
      descricao = "Estima o capital correspondente ao mínimo de todos os produtos")
  public Tabela qEstoqueValorMinimo(String[] args) {
    return Tabela.valor(
        "Resultado",
        estoque.produtos().stream()
            .map(p -> p.preco().multiply(BigDecimal.valueOf(p.estoqueMinimo())))
            .reduce(new BigDecimal("0.00"), BigDecimal::add));
  }

  @Consulta(
      nome = "estoque-unidades-excedentes",
      descricao = "Soma as unidades que excedem os mínimos definidos")
  public Tabela qEstoqueUnidadesExcedentes(String[] args) {
    return Tabela.valor(
        "Resultado",
        estoque.produtos().stream()
            .filter(p -> p.estoqueMinimo() > 0)
            .mapToLong(p -> Math.max(0, p.quantidade() - p.estoqueMinimo()))
            .sum());
  }

  @Consulta(
      nome = "estoque-capital-excedente",
      descricao = "Estima o valor do saldo acima dos mínimos definidos")
  public Tabela qEstoqueCapitalExcedente(String[] args) {
    return Tabela.valor(
        "Resultado",
        estoque.produtos().stream()
            .filter(p -> p.estoqueMinimo() > 0)
            .map(
                p ->
                    p.preco()
                        .multiply(
                            BigDecimal.valueOf(Math.max(0, p.quantidade() - p.estoqueMinimo()))))
            .reduce(new BigDecimal("0.00"), BigDecimal::add));
  }

  @Consulta(
      nome = "estoque-unidades-sem-preco",
      descricao = "Conta unidades disponíveis cujo preço não foi definido")
  public Tabela qEstoqueUnidadesSemPreco(String[] args) {
    return Tabela.valor(
        "Resultado",
        estoque.produtos().stream()
            .filter(p -> p.preco().signum() == 0)
            .mapToLong(Produto::quantidade)
            .sum());
  }

  @Consulta(
      nome = "saldo-amplitude",
      descricao = "Mede a diferença entre os maiores e menores saldos")
  public Tabela qSaldoAmplitude(String[] args) {
    return Tabela.valor(
        "Resultado",
        estoque.produtos().stream().mapToInt(Produto::quantidade).max().orElse(0)
            - estoque.produtos().stream().mapToInt(Produto::quantidade).min().orElse(0));
  }

  @Consulta(nome = "taxa-ruptura", descricao = "Calcula o percentual de produtos em ruptura")
  public Tabela qTaxaRuptura(String[] args) {
    return Tabela.valor(
        "Percentual",
        estoque.produtos().isEmpty()
            ? new BigDecimal("0.00")
            : BigDecimal.valueOf(
                    estoque.produtos().stream().filter(p -> p.quantidade() == 0).count())
                .multiply(new BigDecimal("100"))
                .divide(BigDecimal.valueOf(estoque.produtos().size()), 2, RoundingMode.HALF_UP));
  }

  @Consulta(nome = "taxa-alertas", descricao = "Mede a proporção de produtos em estoque baixo")
  public Tabela qTaxaAlertas(String[] args) {
    return Tabela.valor(
        "Percentual",
        estoque.produtos().isEmpty()
            ? new BigDecimal("0.00")
            : BigDecimal.valueOf(estoque.produtos().stream().filter(p -> p.estoqueBaixo()).count())
                .multiply(new BigDecimal("100"))
                .divide(BigDecimal.valueOf(estoque.produtos().size()), 2, RoundingMode.HALF_UP));
  }

  @Consulta(
      nome = "taxa-sem-minimo",
      descricao = "Mede a proporção de cadastros sem estoque mínimo")
  public Tabela qTaxaSemMinimo(String[] args) {
    return Tabela.valor(
        "Percentual",
        estoque.produtos().isEmpty()
            ? new BigDecimal("0.00")
            : BigDecimal.valueOf(
                    estoque.produtos().stream().filter(p -> p.estoqueMinimo() == 0).count())
                .multiply(new BigDecimal("100"))
                .divide(BigDecimal.valueOf(estoque.produtos().size()), 2, RoundingMode.HALF_UP));
  }

  @Consulta(nome = "taxa-sem-preco", descricao = "Mede a proporção de produtos com preço zerado")
  public Tabela qTaxaSemPreco(String[] args) {
    return Tabela.valor(
        "Percentual",
        estoque.produtos().isEmpty()
            ? new BigDecimal("0.00")
            : BigDecimal.valueOf(
                    estoque.produtos().stream().filter(p -> p.preco().signum() == 0).count())
                .multiply(new BigDecimal("100"))
                .divide(BigDecimal.valueOf(estoque.produtos().size()), 2, RoundingMode.HALF_UP));
  }

  @Consulta(
      nome = "taxa-atendimento-minimo",
      descricao = "Calcula a proporção de produtos cujo mínimo está atendido")
  public Tabela qTaxaAtendimentoMinimo(String[] args) {
    return Tabela.valor(
        "Percentual",
        estoque.produtos().isEmpty()
            ? new BigDecimal("0.00")
            : BigDecimal.valueOf(
                    estoque.produtos().stream()
                        .filter(p -> p.quantidade() >= p.estoqueMinimo())
                        .count())
                .multiply(new BigDecimal("100"))
                .divide(BigDecimal.valueOf(estoque.produtos().size()), 2, RoundingMode.HALF_UP));
  }

  @Consulta(nome = "preco-mediano", descricao = "Calcula a mediana dos preços cadastrados")
  public Tabela qPrecoMediano(String[] args) {
    var valores = estoque.produtos().stream().map(Produto::preco).sorted().toList();
    int n = valores.size();
    var mediana =
        n == 0
            ? new BigDecimal("0.00")
            : n % 2 == 1
                ? valores.get(n / 2)
                : valores
                    .get(n / 2 - 1)
                    .add(valores.get(n / 2))
                    .divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
    return Tabela.valor("Mediana", mediana);
  }

  @Consulta(
      nome = "capital-concentracao",
      descricao = "Calcula a concentração do capital nos maiores produtos",
      campos = {"Quantidade de produtos"})
  public Tabela qCapitalConcentracao(String[] args) {
    int n = limite(args[0]);
    var valor =
        estoque.produtos().stream()
            .map(Produto::valorEmEstoque)
            .sorted(Comparator.reverseOrder())
            .limit(n)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    return Tabela.valor(
        "Percentual",
        estoque.valorTotal().signum() == 0
            ? new BigDecimal("0.00")
            : valor
                .multiply(new BigDecimal("100"))
                .divide(estoque.valorTotal(), 2, RoundingMode.HALF_UP));
  }

  @Consulta(nome = "saldo-mediano", descricao = "Apura a mediana das quantidades disponíveis")
  public Tabela qSaldoMediano(String[] args) {
    var valores = estoque.produtos().stream().map(Produto::quantidade).sorted().toList();
    int n = valores.size();
    return Tabela.valor(
        "Mediana",
        n == 0
            ? new BigDecimal("0.00")
            : n % 2 == 1
                ? BigDecimal.valueOf(valores.get(n / 2)).setScale(2)
                : BigDecimal.valueOf((long) valores.get(n / 2 - 1) + valores.get(n / 2))
                    .divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP));
  }

  @Consulta(
      nome = "reposicao-orcamento",
      descricao = "Mostra se um orçamento cobre a recomposição do mínimo",
      campos = {"Orçamento disponível"})
  public Tabela qReposicaoOrcamento(String[] args) {
    var orcamento = dinheiro(args[0]);
    var custo =
        estoque.produtos().stream()
            .map(
                p ->
                    p.preco()
                        .multiply(
                            BigDecimal.valueOf(Math.max(0, p.estoqueMinimo() - p.quantidade()))))
            .reduce(new BigDecimal("0.00"), BigDecimal::add);
    return Tabela.criar(
        new String[] {"Orçamento", "Necessário", "Diferença", "Situação"},
        List.of(
            List.of(
                orcamento,
                custo,
                orcamento.subtract(custo),
                orcamento.compareTo(custo) >= 0 ? "SUFICIENTE" : "INSUFICIENTE")));
  }

  @Consulta(
      nome = "politicas-valor-seguranca",
      descricao = "Compara o valor atual com o capital de segurança por produto")
  public Tabela qPoliticasValorSeguranca(String[] args) {
    return Tabela.criar(
        new String[] {"Código", "Produto", "Valor atual", "Valor mínimo", "Diferença"},
        estoque.produtos().stream()
            .map(
                p -> {
                  var minimo = p.preco().multiply(BigDecimal.valueOf(p.estoqueMinimo()));
                  return List.of(
                      p.id(),
                      p.nome(),
                      p.valorEmEstoque(),
                      minimo,
                      p.valorEmEstoque().subtract(minimo));
                })
            .toList());
  }
}
