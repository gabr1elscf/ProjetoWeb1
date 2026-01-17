package br.com.estoque;

import static br.com.estoque.TesteBase.*;

import br.com.estoque.modelo.*;
import br.com.estoque.persistencia.Repositorio;
import br.com.estoque.servico.EstoqueService;
import java.io.*;
import java.math.*;
import java.nio.file.*;
import java.util.*;

public final class TesteManutencao {
  public static void main(String[] args) throws Exception {
    int n = 0;
    for (var m : TesteManutencao.class.getDeclaredMethods())
      if (m.getName().startsWith("caso") && (args.length == 0 || args[0].equals(m.getName()))) {
        try {
          m.invoke(null);
          n++;
        } catch (java.lang.reflect.InvocationTargetException e) {
          throw new AssertionError(m.getName(), e.getCause());
        }
      }
    if (args.length > 0 && n == 0) throw new AssertionError("Cenário não encontrado");
    System.out.println("OK: integridade e manutenção.");
  }

  private static void casoSerializacao() throws Exception {
    var bytes = Repositorio.serializar(Repositorio.Estado.vazio());
    verificar(bytes.length > 0, "Estado vazio possui cabeçalho e sequências de códigos");
  }

  private static void casoSnapshotBinario() throws Exception {
    var original = Repositorio.Estado.vazio();
    var bytes = Repositorio.serializar(original);
    verificar(Repositorio.desserializar(bytes).equals(original), "Snapshot preserva os contadores");
    rejeitar(
        IOException.class, () -> Repositorio.desserializar(Arrays.copyOf(bytes, bytes.length - 1)));
  }

  private static void casoSnapshotImutavel() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Geral");
      var copia = s.exportarEstado();
      s.salvarCategoria(null, "Outra");
      verificar(
          copia.categorias().size() == 1 && s.categorias().size() == 2,
          "Snapshot não acompanha alterações posteriores");
      rejeitar(UnsupportedOperationException.class, () -> copia.categorias().clear());
    }
  }

  private static void casoConciliacao() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "A", 1, BigDecimal.ONE, 0);
      verificar(
          br.com.estoque.auditoria.AuditoriaEstoque.verificar(s.exportarEstado()).isEmpty(),
          "Saldo inicial zero concilia");
      var estado = s.exportarEstado();
      var adulterado =
          new Repositorio.Estado(
              estado.categorias(),
              List.of(p.comQuantidade(3)),
              estado.movimentos(),
              estado.proximaCategoria(),
              estado.proximoProduto(),
              estado.proximoMovimento());
      verificar(
          !br.com.estoque.auditoria.AuditoriaEstoque.verificar(adulterado).isEmpty(),
          "Quantidade sem movimentação é detectada");
    }
  }

  private static void casoAberturaInconsistente() throws Exception {
    try (var t = new TesteBase()) {
      var c = new Categoria(1, "Geral");
      var p = new Produto(1, "A", 1, BigDecimal.ONE, 5, 0);
      t.repositorio.salvar(new Repositorio.Estado(List.of(c), List.of(p), List.of(), 2, 2, 1));
      rejeitar(IOException.class, () -> new EstoqueService(t.repositorio));
    }
  }

  private static void casoRestauracaoAtomica() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Antes");
      var snapshot = s.exportarEstado();
      s.salvarCategoria(null, "Depois");
      s.restaurarEstado(snapshot);
      verificar(
          s.categorias().size() == 1 && new EstoqueService(t.repositorio).categorias().size() == 1,
          "Restauração substitui a base em memória e no arquivo");
    }
  }

  private static void casoCriacaoBackup() throws Exception {
    try (var t = new TesteBase()) {
      Path zip = t.pasta.resolve("copia.zip");
      br.com.estoque.manutencao.Backups.criar(zip, t.estoque);
      verificar(Files.size(zip) > 0, "Backup é criado mesmo para base vazia");
      rejeitar(
          FileAlreadyExistsException.class,
          () -> br.com.estoque.manutencao.Backups.criar(zip, t.estoque));
    }
  }

  private static void casoValidacaoBackup() throws Exception {
    try (var t = new TesteBase()) {
      Path zip = t.pasta.resolve("copia.zip");
      br.com.estoque.manutencao.Backups.criar(zip, t.estoque);
      verificar(
          br.com.estoque.manutencao.Backups.validar(zip).equals(t.estoque.exportarEstado()),
          "Backup válido preserva todo o estado");
      Path ruim = t.pasta.resolve("ruim.zip");
      try (var out = new java.util.zip.ZipOutputStream(Files.newOutputStream(ruim))) {
        out.putNextEntry(new java.util.zip.ZipEntry("../fora"));
        out.write(1);
      }
      rejeitar(IOException.class, () -> br.com.estoque.manutencao.Backups.validar(ruim));
    }
  }

  private static void casoRestauracaoBackup() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Antes");
      Path zip = t.pasta.resolve("copia.zip");
      br.com.estoque.manutencao.Backups.criar(zip, s);
      s.salvarCategoria(null, "Depois");
      br.com.estoque.manutencao.Backups.restaurar(zip, s);
      verificar(
          s.categorias().size() == 1 && new EstoqueService(t.repositorio).categorias().size() == 1,
          "Restauração confirma o conteúdo da cópia em disco");
    }
  }

  private static void casoListaBackups() throws Exception {
    try (var t = new TesteBase()) {
      br.com.estoque.manutencao.Backups.criar(t.pasta.resolve("b.zip"), t.estoque);
      br.com.estoque.manutencao.Backups.criar(t.pasta.resolve("a.zip"), t.estoque);
      Files.writeString(t.pasta.resolve("nota.txt"), "Nota");
      Files.createDirectory(t.pasta.resolve("pasta.zip"));
      var lista = br.com.estoque.manutencao.Backups.listar(t.pasta);
      verificar(
          lista.size() == 2 && lista.get(0).getFileName().toString().equals("a.zip"),
          "Listagem ordena arquivos e ignora diretórios e outras extensões");
    }
  }

  private static void casoImpressaoArquivo() throws Exception {
    try (var t = new TesteBase()) {
      Path arquivo = t.pasta.resolve("hash.txt");
      Files.writeString(arquivo, "abc");
      verificar(
          br.com.estoque.manutencao.Backups.impressao(arquivo)
              .equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"),
          "Impressão corresponde ao vetor conhecido de SHA-256");
    }
  }

  private static void casoCsvCategorias() throws Exception {
    try (var t = new TesteBase()) {
      t.estoque.salvarCategoria(null, "Geral; especiais");
      Path csv = t.pasta.resolve("categorias.csv");
      br.com.estoque.relatorio.Relatorios.categorias(csv, t.estoque.categorias());
      String texto = Files.readString(csv);
      verificar(
          texto.contains("\"Geral; especiais\""),
          "Nome com separador é escapado no CSV de categorias");
    }
  }

  private static void casoExportacaoCompleta() throws Exception {
    try (var t = new TesteBase()) {
      Path pasta = t.pasta.resolve("relatorios");
      br.com.estoque.manutencao.Backups.exportarRelatorios(pasta, t.estoque);
      try (var arquivos = Files.list(pasta)) {
        verificar(arquivos.count() == 3, "Exportação contém categorias produtos e movimentos");
      }
      rejeitar(
          FileAlreadyExistsException.class,
          () -> br.com.estoque.manutencao.Backups.exportarRelatorios(pasta, t.estoque));
    }
  }
}
