package br.com.estoque.relatorio;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class Relatorios {
  private Relatorios() {}

  private static String celula(Object valor) {
    String texto = String.valueOf(valor);
    String inicio = texto.stripLeading();
    if (!inicio.isEmpty() && "=+-@".indexOf(inicio.charAt(0)) >= 0) texto = "'" + texto;
    return "\"" + texto.replace("\"", "\"\"") + "\"";
  }

  private static void linha(StringBuilder csv, Object... valores) {
    for (int i = 0; i < valores.length; i++) {
      if (i > 0) csv.append(';');
      csv.append(celula(valores[i]));
    }
    csv.append("\r\n");
  }

  private static void gravar(Path destino, StringBuilder csv) throws IOException {
    Path absoluto = destino.toAbsolutePath();
    Files.createDirectories(absoluto.getParent());
    Files.writeString(absoluto, csv, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
  }

  public static void produtos(Path destino, EstoqueService estoque, List<Produto> produtos)
      throws IOException {
    var csv = new StringBuilder("\uFEFF");
    linha(
        csv,
        "Código",
        "Produto",
        "Categoria",
        "Preço (R$)",
        "Quantidade",
        "Mínimo",
        "Situação",
        "Valor em estoque (R$)");
    for (var p : produtos) {
      linha(
          csv,
          p.id(),
          p.nome(),
          estoque.categoria(p.categoriaId()).nome(),
          p.preco().toPlainString().replace('.', ','),
          p.quantidade(),
          p.estoqueMinimo(),
          p.estoqueBaixo() ? "BAIXO" : "NORMAL",
          p.valorEmEstoque().toPlainString().replace('.', ','));
    }
    gravar(destino, csv);
  }

  public static void movimentos(Path destino, List<Movimentacao> movimentos, ZoneId zona)
      throws IOException {
    var csv = new StringBuilder("\uFEFF");
    linha(
        csv,
        "Código",
        "Código do produto",
        "Produto na operação",
        "Tipo",
        "Quantidade",
        "Saldo após",
        "Data",
        "Motivo");
    for (var m : movimentos) {
      linha(
          csv,
          m.id(),
          m.produtoId(),
          m.produtoNome(),
          m.tipo(),
          m.quantidade(),
          m.saldoApos(),
          DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(m.instante().atZone(zona)),
          m.motivo());
    }
    gravar(destino, csv);
  }

  public static void categorias(Path destino, List<Categoria> categorias) throws IOException {
    var csv = new StringBuilder("\uFEFF");
    linha(csv, "Código", "Categoria");
    for (var c : categorias) linha(csv, c.id(), c.nome());
    gravar(destino, csv);
  }
}
