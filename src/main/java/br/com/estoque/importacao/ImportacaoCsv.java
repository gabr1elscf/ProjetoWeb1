package br.com.estoque.importacao;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;

public final class ImportacaoCsv {
  private ImportacaoCsv() {}

  public static List<CadastroProduto> produtos(Path arquivo, EstoqueService estoque)
      throws IOException {
    var linhas = LeitorCsv.lerArquivo(arquivo, List.of("nome", "categoria", "preco", "minimo"));
    var resultado = new ArrayList<CadastroProduto>();
    for (int i = 0; i < linhas.size(); i++) {
      try {
        var l = linhas.get(i);
        long categoria = Long.parseLong(l.get(1).strip());
        estoque.categoria(categoria);
        resultado.add(
            new CadastroProduto(
                l.get(0),
                categoria,
                new BigDecimal(l.get(2).strip().replace(',', '.')),
                Integer.parseInt(l.get(3).strip())));
      } catch (IllegalArgumentException e) {
        throw new IllegalArgumentException("Linha " + (i + 2) + ": " + e.getMessage(), e);
      }
    }
    return List.copyOf(resultado);
  }

  public static int precos(Path arquivo, EstoqueService estoque) throws IOException {
    var linhas = LeitorCsv.lerArquivo(arquivo, List.of("produto", "preco"));
    var precos = new LinkedHashMap<Long, BigDecimal>();
    for (var l : linhas) {
      long id = Long.parseLong(l.get(0).strip());
      var valor = Produto.validarPreco(new BigDecimal(l.get(1).strip().replace(',', '.')));
      if (precos.put(id, valor) != null)
        throw new IllegalArgumentException("Produto repetido no arquivo: " + id);
    }
    return estoque.precosLote(precos);
  }

  public static int minimos(Path arquivo, EstoqueService estoque) throws IOException {
    var dados = LeitorCsv.lerArquivo(arquivo, List.of("produto", "minimo"));
    var minimos = new LinkedHashMap<Long, Integer>();
    for (var l : dados) {
      long id = Long.parseLong(l.get(0).strip());
      if (minimos.put(id, Integer.parseInt(l.get(1).strip())) != null)
        throw new IllegalArgumentException("Produto repetido: " + id);
    }
    return estoque.minimosLote(minimos);
  }

  public static List<Movimentacao> movimentos(Path arquivo, EstoqueService estoque)
      throws IOException {
    var linhas = LeitorCsv.lerArquivo(arquivo, List.of("produto", "tipo", "quantidade", "motivo"));
    var itens = new ArrayList<ItemMovimento>();
    for (int i = 0; i < linhas.size(); i++) {
      try {
        var l = linhas.get(i);
        itens.add(
            new ItemMovimento(
                Long.parseLong(l.get(0).strip()),
                Movimentacao.Tipo.valueOf(l.get(1).strip().toUpperCase(Locale.ROOT)),
                Integer.parseInt(l.get(2).strip()),
                l.get(3)));
      } catch (IllegalArgumentException e) {
        throw new IllegalArgumentException("Linha " + (i + 2) + ": " + e.getMessage(), e);
      }
    }
    return estoque.movimentarSequencia(itens);
  }

  public static void modelo(Path destino, String tipo) throws IOException {
    var modelos =
        Map.of(
            "produtos",
            "nome;categoria;preco;minimo",
            "movimentos",
            "produto;tipo;quantidade;motivo",
            "precos",
            "produto;preco",
            "minimos",
            "produto;minimo");
    String cabecalho = modelos.get(tipo.toLowerCase(Locale.ROOT));
    if (cabecalho == null) throw new IllegalArgumentException("Modelo desconhecido.");
    Files.createDirectories(destino.toAbsolutePath().getParent());
    Files.writeString(
        destino,
        "\uFEFF" + cabecalho + "\r\n",
        java.nio.charset.StandardCharsets.UTF_8,
        StandardOpenOption.CREATE_NEW);
  }
}
