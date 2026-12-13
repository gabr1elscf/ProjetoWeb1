package br.com.academia.persistencia;

import br.com.academia.servico.Academia;
import java.io.*;
import java.nio.file.*;

/** Arquivo local da aplicação. Não importe arquivos recebidos de terceiros. */
public final class ArquivoAcademia {
    private final Path caminho;

    public ArquivoAcademia(Path caminho) { this.caminho = caminho.toAbsolutePath(); }

    public Academia carregar() throws IOException {
        if (!Files.exists(caminho)) return new Academia();
        try (ObjectInputStream entrada = new ObjectInputStream(Files.newInputStream(caminho))) {
            entrada.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=30;maxrefs=200000;maxbytes=20000000;br.com.academia.**;java.base/*;!*"));
            Object objeto = entrada.readObject();
            if (!(objeto instanceof Academia academia)) throw new IOException("Arquivo de dados inválido.");
            return academia;
        } catch (ClassNotFoundException | RuntimeException e) {
            throw new IOException("Não foi possível interpretar o arquivo de dados.", e);
        }
    }

    public void salvar(Academia academia) throws IOException {
        Files.createDirectories(caminho.getParent());
        Path temporario = Files.createTempFile(caminho.getParent(), "academia-", ".tmp");
        try {
            try (ObjectOutputStream saida = new ObjectOutputStream(Files.newOutputStream(temporario))) {
                saida.writeObject(academia);
            }
            try { Files.move(temporario, caminho, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporario, caminho, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporario); }
    }
}
