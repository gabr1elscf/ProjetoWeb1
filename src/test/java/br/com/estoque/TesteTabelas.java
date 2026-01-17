package br.com.estoque;

import static br.com.estoque.TesteBase.*;

import br.com.estoque.consulta.*;
import java.math.*;
import java.util.*;

public final class TesteTabelas {
  private static Tabela exemplo() {
    return Tabela.criar(
        new String[] {"Código", "Cor", "Valor"},
        List.of(
            List.of("B", " azul ", "10"), List.of("A", "vermelho", "2.50"),
            List.of("B", " azul ", "10"), List.of("C", "", "-3")));
  }

  public static void main(String[] args) throws Exception {
    verificar(exemplo().linhas().size() == 4, "Duplicatas permanecem no resultado original");
    rejeitar(IllegalArgumentException.class, () -> exemplo().indice("Ausente"));
    {
      var t = exemplo();
      verificar(t.primeiras(0).linhas().isEmpty(), "Limite zero preserva cabeçalho");
      verificar(t.primeiras(2).linhas().size() == 2, "Limita sem alterar origem");
    }
    {
      var t = exemplo();
      verificar(t.ultimas(2).linhas().get(1).get(0).equals("C"), "Mantém ordem nas últimas linhas");
    }
    {
      var t = exemplo();
      verificar(t.pagina(2, 3).linhas().size() == 1, "Última página pode ser parcial");
      verificar(t.pagina(9, 3).linhas().isEmpty(), "Página fora do total é vazia");
      rejeitar(IllegalArgumentException.class, () -> t.pagina(0, 3));
    }
    {
      var t = exemplo();
      verificar(
          t.selecionar("Valor", "Código").linhas().get(0).equals(List.of("10", "B")),
          "Projeção respeita ordem solicitada");
    }
    {
      var t = exemplo();
      verificar(
          t.semColuna("Cor").linhas().get(1).equals(List.of("A", "2.50")),
          "Remoção mantém associação entre código e valor");
    }
    {
      var t = exemplo();
      verificar(
          t.renomear("Valor", "Preço").colunas().get(2).equals("Preço"),
          "Renomeia sem mudar dados");
      rejeitar(IllegalArgumentException.class, () -> t.renomear("Valor", " "));
    }
    {
      var t = exemplo();
      verificar(t.inverter().linhas().get(0).get(0).equals("C"), "Inversão mantém o cabeçalho");
      verificar(t.linhas().get(0).get(0).equals("B"), "Origem permanece imutável");
    }
    {
      var t = exemplo();
      verificar(t.distintas().linhas().size() == 3, "Duplicata completa é removida");
      verificar(t.linhas().size() == 4, "Consulta original não muda");
    }
    {
      var t = exemplo();
      verificar(
          t.distintasPor("Código").linhas().size() == 3,
          "Mantém primeira ocorrência de cada código");
    }
    {
      var t = exemplo();
      verificar(
          t.ordenarTexto("Código").linhas().get(0).get(0).equals("A"),
          "Ordenação textual preserva linhas completas");
    }
    {
      var t = exemplo();
      verificar(
          t.ordenarNumero("Valor").linhas().get(0).get(0).equals("C"),
          "Ordenação considera números negativos e decimais");
    }
    {
      var t = exemplo();
      verificar(
          t.igual("Código", "B").linhas().size() == 2, "Filtro preserva ambas as ocorrências");
      verificar(t.igual("Código", "Z").linhas().isEmpty(), "Ausência produz tabela vazia");
    }
    {
      var t = exemplo();
      verificar(
          t.contem("Cor", "AZUL").linhas().size() == 2,
          "Busca ignora diferença entre maiúsculas e minúsculas");
    }
    {
      var t = exemplo();
      verificar(
          t.expressao("Código", "^[AC]$").linhas().size() == 2,
          "Expressão pode selecionar múltiplos códigos");
      rejeitar(IllegalArgumentException.class, () -> t.expressao("Código", "["));
    }
    {
      var t = exemplo();
      verificar(
          t.faixa("Valor", "2,50", "10").linhas().size() == 3,
          "Faixa aceita vírgula e inclui os limites");
    }
    {
      var t = exemplo();
      verificar(
          t.somar("Valor").compareTo(new BigDecimal("19.50")) == 0,
          "Agregação preserva valores negativos e decimais");
      verificar(t.primeiras(0).somar("Valor").signum() == 0, "Agregação vazia retorna zero");
    }
    {
      var t = exemplo();
      verificar(
          t.menor("Valor").compareTo(new BigDecimal("-3")) == 0,
          "Agregação preserva valores negativos e decimais");
      verificar(t.primeiras(0).menor("Valor").signum() == 0, "Agregação vazia retorna zero");
    }
    {
      var t = exemplo();
      verificar(
          t.maior("Valor").compareTo(new BigDecimal("10")) == 0,
          "Agregação preserva valores negativos e decimais");
      verificar(t.primeiras(0).maior("Valor").signum() == 0, "Agregação vazia retorna zero");
    }
    {
      var t = exemplo();
      verificar(
          t.media("Valor").equals(new BigDecimal("4.88")),
          "Média arredonda somente o resultado final");
    }
    {
      var t = exemplo();
      verificar(
          t.contarPor("Código").linhas().get(0).equals(List.of("B", "2")),
          "Grupos preservam a ordem da primeira ocorrência");
    }
    {
      var t = exemplo();
      verificar(
          t.somarPor("Código", "Valor").linhas().get(0).equals(List.of("B", "20")),
          "Soma agrupa linhas repetidas e conserva sinais");
    }
    {
      var t = exemplo();
      verificar(
          t.transpor().linhas().get(2).equals(List.of("Valor", "10", "2.50", "10", "-3")),
          "Transposição preserva cabeçalhos como primeira célula");
    }
    {
      var t = exemplo();
      verificar(t.csv().startsWith("\uFEFF\"Código\";"), "CSV inclui BOM e cabeçalho");
      verificar(t.csv().contains("\"'-3\""), "CSV protege valores iniciados por sinal");
    }
    {
      var t = exemplo();
      verificar(t.tsv().startsWith("Código\tCor\tValor\n"), "TSV usa tabulação entre colunas");
    }
    {
      var t = exemplo();
      verificar(
          t.json().startsWith("[{\"Código\":\"B\""), "JSON associa nomes de coluna aos valores");
      verificar(t.primeiras(0).json().equals("[]"), "JSON vazio é uma lista válida");
    }
    {
      var t = exemplo();
      verificar(
          t.markdown().contains("| --- | --- | --- |"),
          "Markdown tem linha separadora de cabeçalho");
    }
    {
      var t = exemplo();
      verificar(t.html().contains("<th>Código</th>"), "HTML diferencia cabeçalho e dados");
      verificar(
          Tabela.criar(new String[] {"<"}, List.of(List.of("<script>")))
              .html()
              .contains("&lt;script&gt;"),
          "HTML escapa conteúdo do usuário");
    }
    {
      var t = exemplo();
      verificar(
          t.aparar("Cor").linhas().get(0).get(1).equals("azul"),
          "Transformação textual preserva as outras colunas");
    }
    {
      var t = exemplo();
      verificar(
          t.maiusculas("Cor").linhas().get(0).get(1).equals(" AZUL "),
          "Transformação textual preserva as outras colunas");
    }
    {
      var t = exemplo();
      verificar(
          t.minusculas("Cor").linhas().get(0).get(1).equals(" azul "),
          "Transformação textual preserva as outras colunas");
    }
    {
      var t = exemplo();
      verificar(
          t.substituir("Cor", "azul", "verde").linhas().get(0).get(1).equals(" verde "),
          "Substituição é literal e mantém espaços");
    }
    {
      var t = exemplo();
      verificar(
          t.preenchidas("Cor").linhas().size() == 3,
          "Filtra linha com célula vazia sem remover duplicatas");
    }
    {
      var t = exemplo();
      verificar(
          t.truncar("Cor", 3).linhas().get(1).get(1).equals("ver"),
          "Truncamento limita a coluna escolhida");
    }
    {
      var t = exemplo();
      verificar(
          t.constante("Origem", "Local").linhas().get(0).get(3).equals("Local"),
          "Coluna constante aparece em todas as linhas");
      rejeitar(IllegalArgumentException.class, () -> t.constante("Cor", "X"));
    }
    {
      var t = exemplo();
      verificar(
          t.acrescentar(List.of("D", "verde", "1")).linhas().size() == 5,
          "Linha é acrescentada ao final");
      rejeitar(IllegalArgumentException.class, () -> t.acrescentar(List.of("D")));
    }
    {
      var t = exemplo();
      verificar(
          t.decimais("Valor", 0).linhas().get(1).get(2).equals("3"),
          "Arredondamento decimal usa HALF_UP");
    }
    {
      var t = exemplo();
      verificar(
          t.percentual("Valor").linhas().get(0).get(2).equals("51.28"),
          "Percentual considera a soma decimal completa");
    }
    {
      var t = exemplo();
      verificar(
          t.acumulado("Valor").linhas().get(3).get(2).equals("19.50"),
          "Acumulado inclui valores negativos na ordem atual");
    }
    {
      var t = exemplo();
      verificar(
          t.combinar("Código", "Cor", ":").linhas().get(1).get(0).equals("A:vermelho"),
          "Combinação mantém a segunda coluna disponível");
    }
    {
      var t = exemplo();
      verificar(
          t.alinhado().contains("Código | Cor"), "Largura considera o cabeçalho além dos dados");
    }
    try (var b = new TesteBase()) {
      var tabela = exemplo();
      var arquivo = b.pasta.resolve("relatorio.json");
      tabela.salvar(arquivo, "json");
      verificar(
          java.nio.file.Files.readString(arquivo).equals(tabela.json()),
          "Arquivo contém a visualização atual");
      rejeitar(java.nio.file.FileAlreadyExistsException.class, () -> tabela.salvar(arquivo, "csv"));
      rejeitar(
          IllegalArgumentException.class,
          () -> tabela.salvar(b.pasta.resolve("invalido"), "desconhecido"));
    }
    System.out.println("OK: transformações de relatórios.");
  }
}
