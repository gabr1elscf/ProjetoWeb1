package br.com.estoque.consulta;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public final class ConsultasMovimentos extends BaseConsultas {
  public ConsultasMovimentos(EstoqueService estoque) {
    super(estoque);
  }

  @Consulta(
      nome = "movimentos-entradas",
      descricao = "Consulta o histórico de entradas de mercadorias")
  public Tabela qMovimentosEntradas(String[] args) {
    return movimentos(
        estoque.historico().stream().filter(m -> m.tipo() == Movimentacao.Tipo.ENTRADA).toList());
  }

  @Consulta(nome = "movimentos-saidas", descricao = "Consulta o histórico de saídas de mercadorias")
  public Tabela qMovimentosSaidas(String[] args) {
    return movimentos(
        estoque.historico().stream().filter(m -> m.tipo() == Movimentacao.Tipo.SAIDA).toList());
  }

  @Consulta(
      nome = "movimentos-produto",
      descricao = "Consulta as movimentações de um produto atual ou excluído",
      campos = {"Código do produto"})
  public Tabela qMovimentosProduto(String[] args) {
    long id = Long.parseLong(args[0]);
    if (id <= 0) throw new IllegalArgumentException("Código inválido.");
    return movimentos(estoque.historico().stream().filter(m -> m.produtoId() == id).toList());
  }

  @Consulta(
      nome = "movimentos-periodo",
      descricao = "Consulta as movimentações em um período inclusivo",
      campos = {"Data inicial AAAA-MM-DD", "Data final AAAA-MM-DD"})
  public Tabela qMovimentosPeriodo(String[] args) {
    return movimentos(
        estoque.consultarMovimentos(
            null, LocalDate.parse(args[0]), LocalDate.parse(args[1]), ZONA));
  }

  @Consulta(
      nome = "movimentos-motivo",
      descricao = "Busca movimentações pelo texto do motivo",
      campos = {"Parte do motivo"})
  public Tabela qMovimentosMotivo(String[] args) {
    String termo = args[0].strip().toLowerCase(Locale.ROOT);
    return movimentos(
        estoque.historico().stream()
            .filter(m -> m.motivo().toLowerCase(Locale.ROOT).contains(termo))
            .toList());
  }

  @Consulta(
      nome = "movimentos-ultimos",
      descricao = "Exibe as movimentações registradas mais recentemente",
      campos = {"Quantidade de resultados"})
  public Tabela qMovimentosUltimos(String[] args) {
    int n = limite(args[0]);
    return movimentos(
        estoque.historico().stream()
            .sorted(Comparator.comparingLong(Movimentacao::id).reversed())
            .limit(n)
            .toList());
  }

  @Consulta(
      nome = "movimentos-maiores",
      descricao = "Destaca as movimentações com maior quantidade",
      campos = {"Quantidade de resultados"})
  public Tabela qMovimentosMaiores(String[] args) {
    int n = limite(args[0]);
    return movimentos(
        estoque.historico().stream()
            .sorted(
                Comparator.comparingInt(Movimentacao::quantidade)
                    .reversed()
                    .thenComparingLong(Movimentacao::id))
            .limit(n)
            .toList());
  }

  @Consulta(
      nome = "movimentos-zeraram",
      descricao = "Identifica saídas que zeraram o estoque do produto")
  public Tabela qMovimentosZeraram(String[] args) {
    return movimentos(
        estoque.historico().stream()
            .filter(m -> m.tipo() == Movimentacao.Tipo.SAIDA && m.saldoApos() == 0)
            .toList());
  }

  @Consulta(
      nome = "movimentos-quantidade",
      descricao = "Filtra movimentações por quantidade mínima",
      campos = {"Quantidade mínima positiva"})
  public Tabela qMovimentosQuantidade(String[] args) {
    int n = limite(args[0]);
    return movimentos(estoque.historico().stream().filter(m -> m.quantidade() >= n).toList());
  }

  @Consulta(
      nome = "movimentos-resumo",
      descricao = "Resume entradas, saídas e saldo líquido de unidades")
  public Tabela qMovimentosResumo(String[] args) {
    long entradas =
        estoque.historico().stream()
            .filter(m -> m.tipo() == Movimentacao.Tipo.ENTRADA)
            .mapToLong(Movimentacao::quantidade)
            .sum();
    long saidas =
        estoque.historico().stream()
            .filter(m -> m.tipo() == Movimentacao.Tipo.SAIDA)
            .mapToLong(Movimentacao::quantidade)
            .sum();
    return Tabela.criar(
        new String[] {"Entradas", "Saídas", "Líquido"},
        List.of(List.of(entradas, saidas, entradas - saidas)));
  }

  @Consulta(
      nome = "movimentos-por-dia",
      descricao = "Agrupa entradas e saídas pela data local da operação")
  public Tabela qMovimentosPorDia(String[] args) {
    var grupos =
        estoque.historico().stream()
            .collect(
                Collectors.groupingBy(
                    m -> m.instante().atZone(ZONA).toLocalDate(),
                    TreeMap::new,
                    Collectors.toList()));
    return Tabela.criar(
        new String[] {"Data", "Operações", "Entradas", "Saídas"},
        grupos.entrySet().stream()
            .map(
                e ->
                    List.of(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream()
                            .filter(m -> m.tipo() == Movimentacao.Tipo.ENTRADA)
                            .mapToLong(Movimentacao::quantidade)
                            .sum(),
                        e.getValue().stream()
                            .filter(m -> m.tipo() == Movimentacao.Tipo.SAIDA)
                            .mapToLong(Movimentacao::quantidade)
                            .sum()))
            .toList());
  }

  @Consulta(nome = "movimentos-por-mes", descricao = "Consolida o volume de movimentações por mês")
  public Tabela qMovimentosPorMes(String[] args) {
    var grupos =
        estoque.historico().stream()
            .collect(
                Collectors.groupingBy(
                    m -> YearMonth.from(m.instante().atZone(ZONA)),
                    TreeMap::new,
                    Collectors.toList()));
    return Tabela.criar(
        new String[] {"Mês", "Operações", "Unidades movimentadas"},
        grupos.entrySet().stream()
            .map(
                e ->
                    List.of(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream().mapToLong(Movimentacao::quantidade).sum()))
            .toList());
  }

  @Consulta(
      nome = "movimentos-por-motivo",
      descricao = "Resume a frequência e o volume por motivo informado")
  public Tabela qMovimentosPorMotivo(String[] args) {
    var grupos =
        estoque.historico().stream()
            .collect(
                Collectors.groupingBy(Movimentacao::motivo, TreeMap::new, Collectors.toList()));
    return Tabela.criar(
        new String[] {"Motivo", "Operações", "Unidades"},
        grupos.entrySet().stream()
            .map(
                e ->
                    List.of(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream().mapToLong(Movimentacao::quantidade).sum()))
            .toList());
  }

  @Consulta(
      nome = "movimentos-nome-historico",
      descricao = "Pesquisa o nome do produto preservado na movimentação",
      campos = {"Parte do nome na operação"})
  public Tabela qMovimentosNomeHistorico(String[] args) {
    String termo = args[0].strip().toLowerCase(Locale.ROOT);
    return movimentos(
        estoque.historico().stream()
            .filter(m -> m.produtoNome().toLowerCase(Locale.ROOT).contains(termo))
            .toList());
  }

  @Consulta(
      nome = "movimentos-detalhe",
      descricao = "Mostra todos os dados de uma movimentação pelo código",
      campos = {"Código da movimentação"})
  public Tabela qMovimentosDetalhe(String[] args) {
    long id = Long.parseLong(args[0]);
    var m =
        estoque.historico().stream()
            .filter(x -> x.id() == id)
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Movimentação não encontrada."));
    return movimentos(List.of(m));
  }
}
