package br.com.estoque;

import static br.com.estoque.TesteBase.*;

import br.com.estoque.ui.Console;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Scanner;

public final class TesteConsole {
  private static String executar(TesteBase t, String roteiro) {
    var bytes = new ByteArrayOutputStream();
    try (var saida = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        var entrada = new Scanner(roteiro)) {
      new Console(t.estoque, entrada, saida, t.pasta.resolve("relatorios")).executar();
    }
    return bytes.toString(StandardCharsets.UTF_8);
  }

  public static void main(String[] args) throws Exception {
    try (var t = new TesteBase()) {
      String roteiro =
          String.join(
              "\n",
              "99",
              "5",
              "Produto sem categoria",
              "abc", // Entrada numérica inválida
              "1",
              "Papelaria",
              "3",
              "5",
              "Caderno",
              "1",
              "12,50",
              "2",
              "9",
              "1",
              "10",
              "Compra inicial",
              "10",
              "1",
              "11",
              "Saída inválida",
              "10",
              "1",
              "8",
              "Venda",
              "7",
              "caderno",
              "1",
              "11",
              "13",
              "12",
              "",
              "2026-02-30",
              "", // Data inválida
              "12",
              "1",
              "2026-01-17",
              "2026-01-17",
              "14",
              "",
              "",
              "15",
              "",
              "",
              "",
              "8",
              "1",
              "NAO",
              "0",
              "");
      String resultado = executar(t, roteiro);
      verificar(resultado.contains("Opção inválida"), "Menu trata opção desconhecida");
      verificar(resultado.contains("número válido"), "Menu trata número inválido");
      verificar(resultado.contains("data válida"), "Menu trata data inválida");
      verificar(resultado.contains("Saldo insuficiente"), "Menu informa falta de saldo");
      verificar(resultado.contains("ESTOQUE BAIXO"), "Consulta mostra alerta");
      verificar(resultado.contains("Valor atual: R$ 25,00"), "Resumo apresenta valor exato");
      verificar(t.estoque.produtos().size() == 1, "Cancelar exclusão preserva produto");
      verificar(t.estoque.produto(1).quantidade() == 2, "Fluxo do terminal atualiza saldo");
      verificar(
          t.estoque.historico().size() == 2, "Fluxo do terminal registra apenas operações válidas");
      try (var arquivos = Files.list(t.pasta.resolve("relatorios"))) {
        verificar(
            arquivos.filter(p -> p.toString().endsWith(".csv")).count() == 2,
            "Terminal exporta os dois relatórios");
      }
      String eof = executar(t, "5\nCadastro interrompido\n");
      verificar(eof.contains("Entrada encerrada"), "Fim da entrada encerra sem loop");
      verificar(
          t.estoque.produtos().size() == 1, "Cadastro interrompido não salva produto parcial");
    }
    System.out.println("OK: fluxo completo pelo terminal, erros, exportações e fim da entrada.");
  }
}
