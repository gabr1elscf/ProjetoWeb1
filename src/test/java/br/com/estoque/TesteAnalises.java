package br.com.estoque;

import static br.com.estoque.TesteBase.*;

import java.util.*;

public final class TesteAnalises {
  static List<String> ids(br.com.estoque.consulta.Tabela tabela) {
    return tabela.linhas().stream().map(l -> l.get(0)).toList();
  }

  public static void main(String[] args) throws Exception {
    try (var c = new CenarioConsultas()) {
      var q = c.consultas;
      var s = c.estoque;
      verificar(
          ids(q.executar("produtos-sem-estoque")).equals(List.of("2", "4")),
          "Rupturas incluem produto nunca recebido e produto esgotado");
      verificar(
          ids(q.executar("produtos-com-saldo")).equals(List.of("1", "3", "5", "6", "7")),
          "Saldo positivo exclui as duas rupturas");
      verificar(
          ids(q.executar("produtos-abaixo-minimo")).equals(List.of("1", "2")),
          "Abaixo do mínimo exclui igualdade e mínimo zero");
      verificar(
          ids(q.executar("produtos-no-minimo")).equals(List.of("4", "6")),
          "Igualdade inclui mínimo zero e saldo positivo");
      verificar(
          ids(q.executar("produtos-sem-preco")).equals(List.of("6")),
          "Produto gratuito deve aparecer mesmo com saldo");
      verificar(
          ids(q.executar("produtos-sem-minimo")).equals(List.of("4")),
          "Detecta cadastro sem estoque de segurança");
      verificar(
          ids(q.executar("produtos-faixa-preco", "5,00", "12.50")).equals(List.of("1", "5", "7")),
          "Faixa inclui limites e aceita vírgula");
      rejeitar(
          IllegalArgumentException.class, () -> q.executar("produtos-faixa-preco", "20", "10"));
      verificar(
          ids(q.executar("produtos-faixa-saldo", "0", "3")).equals(List.of("2", "4", "6")),
          "Intervalo contempla os dois extremos");
      rejeitar(IllegalArgumentException.class, () -> q.executar("produtos-faixa-saldo", "-1", "2"));
      verificar(
          ids(q.executar("produtos-categoria", "1")).equals(List.of("1", "2", "7")),
          "Produtos permanecem agrupados após movimentar");
      verificar(
          q.executar("produtos-categoria", "3").linhas().isEmpty(),
          "Categoria vazia é consulta válida");
      rejeitar(IllegalArgumentException.class, () -> q.executar("produtos-categoria", "999"));
      verificar(
          ids(q.executar("produtos-sem-movimentacao")).equals(List.of("2")),
          "Produto esgotado tem histórico e não deve aparecer");
      verificar(
          ids(q.executar("produtos-sem-saidas")).equals(List.of("2", "5", "6", "7")),
          "Ausência de saída inclui produto sem histórico");
      verificar(
          ids(q.executar("produtos-acima-valor", "100")).equals(List.of("3", "5")),
          "Capital usa preço multiplicado por saldo e limite exclusivo");
      verificar(
          ids(q.executar("produtos-excesso", "2")).equals(List.of("3", "5", "7")),
          "Excesso ignora política indefinida e compara com múltiplo");
      rejeitar(IllegalArgumentException.class, () -> q.executar("produtos-excesso", "0"));
      verificar(
          ids(q.executar("produtos-ordenados", "saldo"))
              .equals(List.of("2", "4", "6", "7", "1", "3", "5")),
          "Empates de saldo são resolvidos pelo código");
      rejeitar(IllegalArgumentException.class, () -> q.executar("produtos-ordenados", "invalido"));
      verificar(
          ids(q.executar("produtos-maior-capital", "3")).equals(List.of("3", "5", "1")),
          "Ranking considera valor total e não preço unitário");
      verificar(
          ids(q.executar("produtos-maior-deficit", "10")).equals(List.of("2", "1")),
          "Ranking separa déficit de alerta por igualdade");
      verificar(
          q.executar("produtos-reposicao")
              .linhas()
              .equals(
                  List.of(
                      List.of("1", "Caderno", "2", "25.00"), List.of("2", "Caneta", "5", "10.00"))),
          "Plano calcula déficit e valor monetário exato");
      verificar(
          q.executar("produtos-percentual-minimo").linhas().get(0).get(2).equals("80.00"),
          "Cobertura usa percentual com precisão decimal");
      verificar(
          q.executar("produtos-percentual-minimo").linhas().get(3).get(2).equals("SEM MÍNIMO"),
          "Sem política não divide por zero");
      verificar(
          q.executar("produtos-nomes-repetidos").linhas().isEmpty(),
          "Nomes distintos não geram falsos duplicados");
      verificar(
          q.executar("produtos-detalhe", "1")
              .linhas()
              .get(0)
              .equals(List.of("1", "Caderno", "Papelaria", "12.50", "8", "10", "100.00")),
          "Detalhe usa saldo e categoria atuais");
      rejeitar(IllegalArgumentException.class, () -> q.executar("produtos-detalhe", "999"));
      verificar(
          ids(q.executar("produtos-preco-igual", "0")).equals(List.of("6")),
          "Comparação monetária aceita escalas diferentes");
      verificar(
          ids(q.executar("categorias-vazias")).equals(List.of("3")),
          "Categoria vazia é diferente de categoria com saldo zerado");
      verificar(
          q.executar("categorias-resumo")
              .linhas()
              .get(0)
              .equals(List.of("1", "Papelaria", "3", "13", "150.00")),
          "Resumo soma produtos e valores sem perder centavos");
      verificar(
          q.executar("categorias-resumo").linhas().get(2).get(4).equals("0.00"),
          "Categoria vazia deve ter total monetário zero");
      verificar(
          ids(q.executar("categorias-com-alertas")).equals(List.of("1", "2", "4")),
          "Categorias afetadas incluem igualdade com o mínimo");
      verificar(
          q.executar("categorias-rupturas").linhas().get(0).get(2).equals("1"),
          "Uma ruptura na papelaria");
      verificar(
          q.executar("categorias-rupturas").linhas().get(2).get(2).equals("0"),
          "Categoria sem produtos não conta como ruptura");
      verificar(
          ids(q.executar("categorias-capital")).equals(List.of("2", "1", "4", "3")),
          "Ranking resolve empate monetário pelo código");
      verificar(
          q.executar("categorias-participacao").linhas().get(1).get(2).equals("62.50"),
          "Participação usa o total de todas as categorias");
      verificar(
          q.executar("categorias-reposicao")
              .linhas()
              .get(0)
              .equals(List.of("1", "Papelaria", "7", "35.00")),
          "Reposição agrega dois produtos e seus valores");
      verificar(
          q.executar("categorias-preco-medio").linhas().get(0).get(2).equals("8.17"),
          "Média considera cadastro sem saldo e arredonda centavos");
      verificar(
          ids(q.executar("categorias-sem-saldo")).equals(List.of("3")),
          "Ausência de saldo considera todos os produtos da categoria");
      verificar(
          q.executar("categorias-detalhe", "1").linhas().get(0).get(2).equals("3"),
          "Detalhe contabiliza produtos mesmo sem saldo");
      verificar(
          q.executar("movimentos-entradas").linhas().size() == 6,
          "Histórico de entradas exclui as três saídas");
      verificar(
          ids(q.executar("movimentos-saidas")).equals(List.of("7", "8", "9")),
          "Saídas preservam a ordem cronológica de registro");
      verificar(
          ids(q.executar("movimentos-produto", "1")).equals(List.of("1", "7")),
          "Histórico reúne entrada e saída do mesmo produto");
      verificar(
          ids(q.executar("movimentos-periodo", "2026-01-17", "2026-01-17"))
              .equals(List.of("7", "8", "9")),
          "Filtro de um dia não mistura entradas da semana anterior");
      verificar(
          ids(q.executar("movimentos-motivo", "CONSUMO")).equals(List.of("9")),
          "Busca de motivo ignora caixa");
      verificar(
          ids(q.executar("movimentos-ultimos", "2")).equals(List.of("9", "8")),
          "Últimos registros são exibidos do mais novo para o mais antigo");
      verificar(
          ids(q.executar("movimentos-maiores", "2")).equals(List.of("4", "1")),
          "Maiores operações usam quantidade e não saldo resultante");
      verificar(
          ids(q.executar("movimentos-zeraram")).equals(List.of("9")),
          "A ruptura identifica a operação que consumiu o saldo final");
      verificar(
          ids(q.executar("movimentos-quantidade", "20")).equals(List.of("1", "4")),
          "Quantidade mínima é inclusiva");
      verificar(
          q.executar("movimentos-resumo").linhas().get(0).equals(List.of("75", "19", "56")),
          "Resumo concilia entradas menos saídas com o saldo atual");
      verificar(
          q.executar("movimentos-por-dia")
              .linhas()
              .equals(
                  List.of(
                      List.of("2026-01-10", "6", "75", "0"),
                      List.of("2026-01-17", "3", "0", "19"))),
          "Agrupamento diário separa datas e tipos");
      verificar(
          q.executar("movimentos-por-mes").linhas().get(0).equals(List.of("2026-01", "9", "94")),
          "Volume bruto mensal soma entradas e saídas");
      verificar(
          q.executar("movimentos-por-motivo")
              .linhas()
              .get(0)
              .equals(List.of("Compra inicial", "6", "75")),
          "Motivos repetidos são agrupados sem perder quantidades");
      verificar(
          ids(q.executar("movimentos-nome-historico", "teclado")).equals(List.of("3", "9")),
          "Busca usa o nome registrado na operação");
      verificar(
          q.executar("movimentos-detalhe", "9").linhas().get(0).get(7).equals("Consumo interno"),
          "Detalhe preserva motivo e saldo da operação");
      rejeitar(IllegalArgumentException.class, () -> q.executar("movimentos-detalhe", "999"));
      verificar(
          q.executar("preco-medio").linhas().get(0).get(0).equals("25.64"),
          "Apura a média dos preços unitários com saldos heterogêneos");
      verificar(
          q.executar("preco-amplitude").linhas().get(0).get(0).equals("100.00"),
          "Calcula a diferença entre o maior e o menor preço com saldos heterogêneos");
      verificar(
          q.executar("preco-ponderado").linhas().get(0).get(0).equals("14.29"),
          "Calcula o preço médio ponderado pelas unidades em estoque com saldos heterogêneos");
      verificar(
          q.executar("reposicao-unidades").linhas().get(0).get(0).equals("7"),
          "Totaliza as unidades faltantes até o estoque mínimo com saldos heterogêneos");
      verificar(
          q.executar("reposicao-valor").linhas().get(0).get(0).equals("35.00"),
          "Estima o valor total para recompor o estoque mínimo com saldos heterogêneos");
      verificar(
          q.executar("estoque-valor-minimo").linhas().get(0).get(0).equals("305.00"),
          "Estima o capital correspondente ao mínimo de todos os produtos com saldos heterogêneos");
      verificar(
          q.executar("estoque-unidades-excedentes").linhas().get(0).get(0).equals("31"),
          "Soma as unidades que excedem os mínimos definidos com saldos heterogêneos");
      verificar(
          q.executar("estoque-capital-excedente").linhas().get(0).get(0).equals("530.00"),
          "Estima o valor do saldo acima dos mínimos definidos com saldos heterogêneos");
      verificar(
          q.executar("estoque-unidades-sem-preco").linhas().get(0).get(0).equals("3"),
          "Conta unidades disponíveis cujo preço não foi definido com saldos heterogêneos");
      verificar(
          q.executar("saldo-amplitude").linhas().get(0).get(0).equals("30"),
          "Mede a diferença entre os maiores e menores saldos com saldos heterogêneos");
      verificar(
          q.executar("taxa-ruptura").linhas().get(0).get(0).equals("28.57"),
          "Calcula o percentual de produtos em ruptura sem arredondar antes da divisão");
      verificar(
          q.executar("taxa-alertas").linhas().get(0).get(0).equals("57.14"),
          "Mede a proporção de produtos em estoque baixo sem arredondar antes da divisão");
      verificar(
          q.executar("taxa-sem-minimo").linhas().get(0).get(0).equals("14.29"),
          "Mede a proporção de cadastros sem estoque mínimo sem arredondar antes da divisão");
      verificar(
          q.executar("taxa-sem-preco").linhas().get(0).get(0).equals("14.29"),
          "Mede a proporção de produtos com preço zerado sem arredondar antes da divisão");
      verificar(
          q.executar("taxa-atendimento-minimo").linhas().get(0).get(0).equals("71.43"),
          "Calcula a proporção de produtos cujo mínimo está atendido sem arredondar antes da"
              + " divisão");
      verificar(
          q.executar("preco-mediano").linhas().get(0).get(0).equals("10.00"),
          "Mediana não é distorcida pelo produto mais caro");
      verificar(
          q.executar("capital-concentracao", "2").linhas().get(0).get(0).equals("81.25"),
          "Dois produtos concentram a maior parte do capital");
      verificar(
          q.executar("saldo-mediano").linhas().get(0).get(0).equals("5.00"),
          "Mediana de saldo considera produtos em ruptura");
      verificar(
          q.executar("reposicao-orcamento", "35.00").linhas().get(0).get(3).equals("SUFICIENTE"),
          "Orçamento exatamente igual cobre a reposição");
      verificar(
          q.executar("reposicao-orcamento", "34.99").linhas().get(0).get(3).equals("INSUFICIENTE"),
          "Um centavo pode tornar o orçamento insuficiente");
      verificar(
          q.executar("politicas-valor-seguranca").linhas().get(0).get(4).equals("-25.00"),
          "Déficit monetário conserva o sinal negativo");
    }
    System.out.println("OK: cenários de análise do estoque.");
  }
}
