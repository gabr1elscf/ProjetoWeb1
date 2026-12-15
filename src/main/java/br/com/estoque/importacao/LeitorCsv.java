package br.com.estoque.importacao;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class LeitorCsv {
  private LeitorCsv() {}

  public static List<List<String>> ler(String texto) {
    Objects.requireNonNull(texto);
    if (texto.startsWith("\uFEFF")) texto = texto.substring(1);
    var linhas = new ArrayList<List<String>>();
    var linha = new ArrayList<String>();
    var campo = new StringBuilder();
    boolean aspas = false, fechado = false;
    for (int i = 0; i < texto.length(); i++) {
      char c = texto.charAt(i);
      if (aspas) {
        if (c == '"') {
          if (i + 1 < texto.length() && texto.charAt(i + 1) == '"') {
            campo.append('"');
            i++;
          } else {
            aspas = false;
            fechado = true;
          }
        } else campo.append(c);
        continue;
      }
      if (c == ';') {
        linha.add(campo.toString());
        campo.setLength(0);
        fechado = false;
      } else if (c == '\r' || c == '\n') {
        if (c == '\r' && i + 1 < texto.length() && texto.charAt(i + 1) == '\n') i++;
        linha.add(campo.toString());
        if (linha.stream().anyMatch(v -> !v.isBlank())) linhas.add(List.copyOf(linha));
        linha.clear();
        campo.setLength(0);
        fechado = false;
      } else if (c == '"') {
        if (campo.length() != 0 || fechado)
          throw new IllegalArgumentException("Aspas em posição inválida no CSV.");
        aspas = true;
      } else {
        if (fechado)
          throw new IllegalArgumentException("Conteúdo após fechamento de aspas no CSV.");
        campo.append(c);
      }
    }
    if (aspas) throw new IllegalArgumentException("Campo com aspas não encerradas no CSV.");
    if (campo.length() > 0 || !linha.isEmpty() || fechado) {
      linha.add(campo.toString());
      if (linha.stream().anyMatch(v -> !v.isBlank())) linhas.add(List.copyOf(linha));
    }
    return List.copyOf(linhas);
  }

  public static List<List<String>> validarCabecalho(
      List<List<String>> linhas, List<String> esperado) {
    if (linhas.isEmpty()) throw new IllegalArgumentException("Arquivo CSV vazio.");
    var atual =
        linhas.get(0).stream().map(String::strip).map(s -> s.toLowerCase(Locale.ROOT)).toList();
    if (!atual.equals(esperado))
      throw new IllegalArgumentException("Cabeçalho esperado: " + String.join(";", esperado));
    for (int i = 1; i < linhas.size(); i++)
      if (linhas.get(i).size() != esperado.size())
        throw new IllegalArgumentException("Quantidade de campos inválida na linha " + (i + 1));
    return List.copyOf(linhas.subList(1, linhas.size()));
  }

  public static List<List<String>> lerArquivo(Path arquivo, List<String> cabecalho)
      throws IOException {
    if (Files.size(arquivo) > 2L * 1024 * 1024) throw new IOException("O CSV deve ter até 2 MiB.");
    return validarCabecalho(ler(Files.readString(arquivo, StandardCharsets.UTF_8)), cabecalho);
  }
}
