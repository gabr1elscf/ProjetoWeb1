package br.com.estoque;

import br.com.estoque.persistencia.Repositorio;
import br.com.estoque.servico.EstoqueService;
import java.nio.file.*;
import java.time.*;
import java.util.Comparator;

final class TesteBase implements AutoCloseable {
    static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-01-17T15:00:00Z"), ZoneOffset.UTC);
    final Path pasta = Files.createTempDirectory("estoque-teste-");
    final Repositorio repositorio = new Repositorio(pasta.resolve("dados"));
    final EstoqueService estoque = new EstoqueService(repositorio, RELOGIO);

    TesteBase() throws Exception { }

    static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }

    @FunctionalInterface interface Acao { void executar() throws Exception; }

    static void rejeitar(Class<? extends Exception> tipo, Acao acao) throws Exception {
        try { acao.executar(); }
        catch (Exception e) {
            if (tipo.isInstance(e)) return;
            throw new AssertionError("Esperava " + tipo.getSimpleName() + ", recebeu " + e, e);
        }
        throw new AssertionError("Era esperada uma falha " + tipo.getSimpleName());
    }

    @Override public void close() throws Exception {
        repositorio.close();
        try (var caminhos = Files.walk(pasta)) {
            for (Path p : caminhos.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }
}
