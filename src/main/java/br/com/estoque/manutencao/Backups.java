package br.com.estoque.manutencao;

import br.com.estoque.auditoria.AuditoriaEstoque;
import br.com.estoque.persistencia.Repositorio;
import br.com.estoque.servico.EstoqueService;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;

public final class Backups {
  private Backups() {}

  private static String sha(byte[] dados) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  public static void criar(Path destino, EstoqueService estoque) throws IOException {
    byte[] dados = Repositorio.serializar(estoque.exportarEstado());
    var bytes = new ByteArrayOutputStream();
    try (var zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
      zip.putNextEntry(new ZipEntry("estoque.dat"));
      zip.write(dados);
      zip.closeEntry();
      zip.putNextEntry(new ZipEntry("sha256.txt"));
      zip.write(sha(dados).getBytes(StandardCharsets.US_ASCII));
      zip.closeEntry();
    }
    Files.createDirectories(destino.toAbsolutePath().getParent());
    Files.write(destino, bytes.toByteArray(), StandardOpenOption.CREATE_NEW);
  }

  public static Repositorio.Estado validar(Path arquivo) throws IOException {
    if (Files.size(arquivo) > 65L * 1024 * 1024)
      throw new IOException("Backup excede o limite de tamanho.");
    byte[] dados = null;
    String esperado = null;
    var nomes = new HashSet<String>();
    try (var zip = new ZipInputStream(Files.newInputStream(arquivo), StandardCharsets.UTF_8)) {
      ZipEntry entry;
      while ((entry = zip.getNextEntry()) != null) {
        if (entry.isDirectory()
            || !Set.of("estoque.dat", "sha256.txt").contains(entry.getName())
            || !nomes.add(entry.getName())) throw new IOException("Conteúdo inesperado no backup.");
        int limite = entry.getName().equals("estoque.dat") ? 64 * 1024 * 1024 : 128;
        byte[] conteudo = zip.readNBytes(limite + 1);
        if (conteudo.length > limite) throw new IOException("Entrada do backup excede o limite.");
        if (entry.getName().equals("estoque.dat")) dados = conteudo;
        else esperado = new String(conteudo, StandardCharsets.US_ASCII).strip();
        zip.closeEntry();
      }
    }
    if (dados == null
        || esperado == null
        || !esperado.matches("[0-9a-f]{64}")
        || !sha(dados).equals(esperado))
      throw new IOException("Backup incompleto ou checksum divergente.");
    var estado = Repositorio.desserializar(dados);
    try {
      AuditoriaEstoque.exigirValido(estado);
    } catch (IllegalArgumentException e) {
      throw new IOException("Backup com estoque inconsistente.", e);
    }
    return estado;
  }

  public static void restaurar(Path arquivo, EstoqueService estoque) throws IOException {
    estoque.restaurarEstado(validar(arquivo));
  }

  public static List<Path> listar(Path diretorio) throws IOException {
    try (var arquivos = Files.list(diretorio)) {
      return arquivos
          .filter(Files::isRegularFile)
          .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip"))
          .sorted()
          .toList();
    }
  }

  public static String impressao(Path arquivo) throws IOException {
    try {
      var digest = MessageDigest.getInstance("SHA-256");
      try (var in = Files.newInputStream(arquivo)) {
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) != -1) digest.update(buffer, 0, n);
      }
      return HexFormat.of().formatHex(digest.digest());
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  public static void exportarRelatorios(Path pasta, EstoqueService estoque) throws IOException {
    Files.createDirectories(pasta.toAbsolutePath().getParent());
    Files.createDirectory(pasta);
    br.com.estoque.relatorio.Relatorios.categorias(
        pasta.resolve("categorias.csv"), estoque.categorias());
    br.com.estoque.relatorio.Relatorios.produtos(
        pasta.resolve("produtos.csv"), estoque, estoque.produtos());
    br.com.estoque.relatorio.Relatorios.movimentos(
        pasta.resolve("movimentacoes.csv"),
        estoque.historico(),
        java.time.ZoneId.of("America/Sao_Paulo"));
  }
}
