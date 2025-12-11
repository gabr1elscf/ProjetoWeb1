package br.com.estoque.persistencia;

import br.com.estoque.modelo.Categoria;
import br.com.estoque.modelo.Produto;
import br.com.estoque.modelo.Movimentacao;
import java.io.*;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/** Arquivo versionado com substituição atômica e exclusão mútua entre processos. */
public final class Repositorio implements AutoCloseable {
    private static final String VERSAO = "ESTOQUE-1";
    private static final int LIMITE = 200_000;
    private final Path arquivo;
    private final FileChannel canal;
    private final FileLock trava;

    public record Estado(List<Categoria> categorias, List<Produto> produtos,
                         List<Movimentacao> movimentos, long proximaCategoria,
                         long proximoProduto, long proximoMovimento) {
        public Estado {
            categorias = List.copyOf(categorias);
            produtos = List.copyOf(produtos);
            movimentos = List.copyOf(movimentos);
            Set<Long> categoriasIds = new HashSet<>(), produtosIds = new HashSet<>(), movimentosIds = new HashSet<>();
            long maxCategoria = 0, maxProduto = 0, maxMovimento = 0;
            for (var c : categorias) {
                if (!categoriasIds.add(c.id())) throw new IllegalArgumentException("Categoria duplicada.");
                maxCategoria = Math.max(maxCategoria, c.id());
            }
            for (var p : produtos) {
                if (!produtosIds.add(p.id()) || !categoriasIds.contains(p.categoriaId())) {
                    throw new IllegalArgumentException("Produto duplicado ou categoria inexistente.");
                }
                maxProduto = Math.max(maxProduto, p.id());
            }
            for (var m : movimentos) {
                if (!movimentosIds.add(m.id())) throw new IllegalArgumentException("Movimentação duplicada.");
                maxMovimento = Math.max(maxMovimento, m.id());
                maxProduto = Math.max(maxProduto, m.produtoId());
            }
            if (proximaCategoria <= maxCategoria || proximoProduto <= maxProduto || proximoMovimento <= maxMovimento) {
                throw new IllegalArgumentException("Sequência de códigos inválida.");
            }
        }

        public static Estado vazio() { return new Estado(List.of(), List.of(), List.of(), 1, 1, 1); }
    }

    public Repositorio(Path diretorio) throws IOException {
        Files.createDirectories(diretorio);
        arquivo = diretorio.toAbsolutePath().resolve("estoque.dat");
        canal = FileChannel.open(diretorio.resolve("estoque.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        FileLock tentativa;
        try { tentativa = canal.tryLock(); }
        catch (OverlappingFileLockException e) { tentativa = null; }
        catch (IOException e) { canal.close(); throw e; }
        if (tentativa == null) {
            canal.close();
            throw new IOException("O diretório de dados já está aberto em outra instância.");
        }
        trava = tentativa;
    }

    public Estado carregar() throws IOException {
        verificarAberto();
        if (!Files.exists(arquivo)) return Estado.vazio();
        if (Files.size(arquivo) > 64L * 1024 * 1024) throw new IOException("Arquivo excede o limite de 64 MiB.");
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(arquivo)))) {
            return lerEstado(in);
        } catch (RuntimeException | EOFException e) {
            throw new IOException("Arquivo de dados inválido ou incompleto; restaure um backup.", e);
        }
    }

    private static int lerContagem(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > LIMITE) throw new IOException("Quantidade de registros inválida.");
        return n;
    }

    public void salvar(Estado estado) throws IOException {
        verificarAberto();
        if (estado.categorias().size() > LIMITE || estado.produtos().size() > LIMITE || estado.movimentos().size() > LIMITE) {
            throw new IOException("Limite de registros atingido.");
        }
        Path temporario = Files.createTempFile(arquivo.getParent(), "estoque-", ".tmp");
        try {
            try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temporario)))) {
                escreverEstado(out,estado);
            }
            if (Files.size(temporario) > 64L * 1024 * 1024) throw new IOException("Limite de armazenamento atingido.");
            try (var gravacao = FileChannel.open(temporario, StandardOpenOption.WRITE)) { gravacao.force(true); }
            Files.move(temporario, arquivo, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temporario); }
    }

    private void verificarAberto() throws IOException {
        if (!trava.isValid()) throw new IOException("O repositório já foi fechado.");
    }

    @Override public void close() throws IOException {
        try { if (trava.isValid()) trava.release(); } finally { canal.close(); }
    }

    private static void escreverEstado(DataOutputStream out,Estado estado) throws IOException {
                out.writeUTF(VERSAO);
                out.writeLong(estado.proximaCategoria());
                out.writeLong(estado.proximoProduto());
                out.writeLong(estado.proximoMovimento());
                out.writeInt(estado.categorias().size());
                for (var c : estado.categorias()) { out.writeLong(c.id()); out.writeUTF(c.nome()); }
                out.writeInt(estado.produtos().size());
                for (var p : estado.produtos()) {
                    out.writeLong(p.id()); out.writeUTF(p.nome()); out.writeLong(p.categoriaId());
                    out.writeUTF(p.preco().toPlainString()); out.writeInt(p.quantidade()); out.writeInt(p.estoqueMinimo());
                }
                out.writeInt(estado.movimentos().size());
                for (var m : estado.movimentos()) {
                    out.writeLong(m.id()); out.writeLong(m.produtoId()); out.writeUTF(m.produtoNome());
                    out.writeUTF(m.tipo().name()); out.writeInt(m.quantidade()); out.writeInt(m.saldoApos());
                    out.writeUTF(m.instante().toString()); out.writeUTF(m.motivo());
                }
    }

    private static Estado lerEstado(DataInputStream in) throws IOException {
            if (!VERSAO.equals(in.readUTF())) throw new IOException("Formato de dados não reconhecido.");
            long categoriaId = in.readLong(), produtoId = in.readLong(), movimentoId = in.readLong();
            List<Categoria> categorias = new ArrayList<>();
            for (int n = lerContagem(in); n > 0; n--) categorias.add(new Categoria(in.readLong(), in.readUTF()));
            List<Produto> produtos = new ArrayList<>();
            for (int n = lerContagem(in); n > 0; n--) {
                produtos.add(new Produto(in.readLong(), in.readUTF(), in.readLong(),
                        new BigDecimal(in.readUTF()), in.readInt(), in.readInt()));
            }
            List<Movimentacao> movimentos = new ArrayList<>();
            for (int n = lerContagem(in); n > 0; n--) {
                movimentos.add(new Movimentacao(in.readLong(), in.readLong(), in.readUTF(),
                        Movimentacao.Tipo.valueOf(in.readUTF()), in.readInt(), in.readInt(),
                        Instant.parse(in.readUTF()), in.readUTF()));
            }
            if (in.read() != -1) throw new IOException("Conteúdo inesperado no final dos dados.");
            return new Estado(categorias, produtos, movimentos, categoriaId, produtoId, movimentoId);
    }

    public static byte[] serializar(Estado estado) throws IOException {
        if(estado.categorias().size()>LIMITE || estado.produtos().size()>LIMITE || estado.movimentos().size()>LIMITE)throw new IOException("Limite de registros atingido.");
        var bytes=new ByteArrayOutputStream();try(var out=new DataOutputStream(bytes)){escreverEstado(out,estado);}
        if(bytes.size()>64L*1024*1024)throw new IOException("Estado excede o limite de armazenamento.");return bytes.toByteArray();
    }


    public static Estado desserializar(byte[] bytes) throws IOException {
        if(bytes==null || bytes.length>64L*1024*1024)throw new IOException("Tamanho de snapshot inválido.");
        try(var in=new DataInputStream(new ByteArrayInputStream(bytes))){return lerEstado(in);}
        catch(RuntimeException | EOFException e){throw new IOException("Snapshot inválido ou incompleto.",e);}
    }

}
