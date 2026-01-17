package br.com.estoque;

import static br.com.estoque.TesteBase.*;

import br.com.estoque.importacao.*;
import br.com.estoque.modelo.*;
import br.com.estoque.servico.*;
import java.io.IOException;
import java.math.*;
import java.nio.file.*;
import java.util.*;

public final class TesteImportacoes {
  public static void main(String[] args) throws Exception {
    int executados = 0;
    for (var m : TesteImportacoes.class.getDeclaredMethods())
      if (m.getName().startsWith("caso") && (args.length == 0 || args[0].equals(m.getName()))) {
        try {
          m.invoke(null);
          executados++;
        } catch (java.lang.reflect.InvocationTargetException e) {
          throw new AssertionError(m.getName(), e.getCause());
        }
      }
    if (args.length > 0 && executados == 0) throw new AssertionError("Cenário não encontrado");
    System.out.println("OK: importações CSV.");
  }

  private static void casoAspasCsv() throws Exception {
    var dados = LeitorCsv.ler("\uFEFFnome;motivo\r\n\"Caderno; grande\";\"disse \"\"ok\"\"\"\r\n");
    verificar(
        dados.get(1).equals(List.of("Caderno; grande", "disse \"ok\"")),
        "Parser preserva separador e aspas nos campos");
    rejeitar(IllegalArgumentException.class, () -> LeitorCsv.ler("\"não encerrou"));
    rejeitar(IllegalArgumentException.class, () -> LeitorCsv.ler("\"ok\"erro"));
  }

  private static void casoCabecalhoCsv() throws Exception {
    verificar(
        LeitorCsv.validarCabecalho(LeitorCsv.ler("NOME; preco\nX;1"), List.of("nome", "preco"))
                .size()
            == 1,
        "Cabeçalho aceita caixa e espaços");
    rejeitar(
        IllegalArgumentException.class,
        () -> LeitorCsv.validarCabecalho(LeitorCsv.ler("nome;preco\nX"), List.of("nome", "preco")));
  }

  private static void casoArquivoCsv() throws Exception {
    try (var t = new TesteBase()) {
      Path csv = t.pasta.resolve("entrada.csv");
      Files.writeString(csv, "nome;preco\nCafé;2,50");
      verificar(
          LeitorCsv.lerArquivo(csv, List.of("nome", "preco")).get(0).get(0).equals("Café"),
          "Arquivo UTF-8 preserva acentos");
      rejeitar(
          IOException.class,
          () -> LeitorCsv.lerArquivo(t.pasta.resolve("ausente.csv"), List.of("nome")));
    }
  }

  private static void casoCadastroProduto() throws Exception {
    var cadastro = new CadastroProduto(" Café ", 1, new BigDecimal("1"), 0);
    verificar(
        cadastro.nome().equals("Café") && cadastro.preco().equals(new BigDecimal("1.00")),
        "Cadastro de importação usa as regras do produto");
    rejeitar(
        IllegalArgumentException.class,
        () -> new CadastroProduto("X", 1, new BigDecimal("1.001"), 0));
  }

  private static void casoPreviaProdutos() throws Exception {
    try (var t = new TesteBase()) {
      t.estoque.salvarCategoria(null, "Geral");
      Path csv = t.pasta.resolve("produtos.csv");
      Files.writeString(csv, "nome;categoria;preco;minimo\nCafé;1;2,50;3");
      var dados = ImportacaoCsv.produtos(csv, t.estoque);
      verificar(dados.size() == 1 && t.estoque.produtos().isEmpty(), "Prévia valida sem cadastrar");
      Files.writeString(csv, "nome;categoria;preco;minimo\nCafé;99;2,50;3");
      rejeitar(IllegalArgumentException.class, () -> ImportacaoCsv.produtos(csv, t.estoque));
    }
  }

  private static void casoCadastrosLote() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Geral");
      var valido = new CadastroProduto("A", 1, BigDecimal.ONE, 0);
      var invalido = new CadastroProduto("B", 99, BigDecimal.ONE, 0);
      rejeitar(IllegalArgumentException.class, () -> s.cadastrarLote(List.of(valido, invalido)));
      verificar(s.produtos().isEmpty(), "Categoria inválida cancela o lote inteiro");
      var novos = s.cadastrarLote(List.of(valido, valido));
      verificar(
          novos.get(0).id() != novos.get(1).id() && novos.get(0).quantidade() == 0,
          "Cada cadastro recebe código exclusivo e saldo zero");
    }
  }

  private static void casoPrecosCsv() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Geral");
      s.salvarProduto(null, "A", 1, BigDecimal.ONE, 0);
      Path csv = t.pasta.resolve("precos.csv");
      Files.writeString(csv, "produto;preco\n1;2,50\n99;5");
      rejeitar(IllegalArgumentException.class, () -> ImportacaoCsv.precos(csv, s));
      verificar(
          s.produto(1).preco().equals(new BigDecimal("1.00")),
          "Preço de produto ausente cancela todas as alterações");
      Files.writeString(csv, "produto;preco\n1;2,50");
      ImportacaoCsv.precos(csv, s);
      verificar(
          s.produto(1).preco().equals(new BigDecimal("2.50")),
          "Preço importado aceita vírgula decimal");
    }
  }

  private static void casoMinimosCsv() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Geral");
      s.salvarProduto(null, "A", 1, BigDecimal.ONE, 0);
      Path csv = t.pasta.resolve("minimos.csv");
      Files.writeString(csv, "produto;minimo\n1;4\n99;3");
      rejeitar(IllegalArgumentException.class, () -> ImportacaoCsv.minimos(csv, s));
      verificar(
          s.produto(1).estoqueMinimo() == 0, "Mínimo inexistente no lote cancela todo o arquivo");
      Files.writeString(csv, "produto;minimo\n1;4");
      ImportacaoCsv.minimos(csv, s);
      verificar(s.produto(1).estoqueMinimo() == 4, "Mínimo importado atualiza o alerta");
    }
  }

  private static void casoItemMovimento() throws Exception {
    var item = new ItemMovimento(1, Movimentacao.Tipo.ENTRADA, 2, " Compra ");
    verificar(item.motivo().equals("Compra"), "Item normaliza o motivo antes de entrar no lote");
    rejeitar(IllegalArgumentException.class, () -> new ItemMovimento(1, null, 2, "Compra"));
    rejeitar(
        IllegalArgumentException.class,
        () -> new ItemMovimento(1, Movimentacao.Tipo.SAIDA, 0, "Venda"));
  }

  private static void casoSequenciaAtomica() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Geral");
      s.salvarProduto(null, "A", 1, BigDecimal.ONE, 0);
      var entrada = new ItemMovimento(1, Movimentacao.Tipo.ENTRADA, 4, "Compra");
      var saida = new ItemMovimento(1, Movimentacao.Tipo.SAIDA, 5, "Venda");
      rejeitar(
          IllegalArgumentException.class, () -> s.movimentarSequencia(List.of(entrada, saida)));
      verificar(
          s.produto(1).quantidade() == 0 && s.historico().isEmpty(),
          "Sequência inválida não deixa a entrada aplicada");
      s.movimentarSequencia(
          List.of(entrada, new ItemMovimento(1, Movimentacao.Tipo.SAIDA, 3, "Venda")));
      verificar(
          s.produto(1).quantidade() == 1, "Saída usa o saldo da entrada anterior no mesmo lote");
    }
  }

  private static void casoMovimentosCsv() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Geral");
      s.salvarProduto(null, "A", 1, BigDecimal.ONE, 0);
      Path csv = t.pasta.resolve("movimentos.csv");
      Files.writeString(csv, "produto;tipo;quantidade;motivo\n1;entrada;5;Compra\n1;saida;3;Venda");
      ImportacaoCsv.movimentos(csv, s);
      verificar(
          s.produto(1).quantidade() == 2 && s.historico().size() == 2,
          "Importação aceita tipos em minúsculas e mantém a sequência");
    }
  }

  private static void casoModelosCsv() throws Exception {
    try (var t = new TesteBase()) {
      Path modelo = t.pasta.resolve("modelos/produtos.csv");
      ImportacaoCsv.modelo(modelo, "produtos");
      verificar(
          LeitorCsv.lerArquivo(modelo, List.of("nome", "categoria", "preco", "minimo")).isEmpty(),
          "Modelo contém apenas cabeçalho válido");
      rejeitar(FileAlreadyExistsException.class, () -> ImportacaoCsv.modelo(modelo, "produtos"));
    }
  }
}
