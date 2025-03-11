package br.com.estoque;

import static br.com.estoque.TesteBase.*;
import br.com.estoque.modelo.Movimentacao;
import br.com.estoque.persistencia.Repositorio;
import br.com.estoque.servico.EstoqueService;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.Arrays;

public final class TestePersistencia {
    public static void main(String[] args) throws Exception {
        try (var t = new TesteBase()) {
            verificar(t.estoque.produtos().isEmpty(), "Primeira execução deve estar vazia");
            rejeitar(IOException.class, () -> { try (var duplicado = new Repositorio(t.pasta.resolve("dados"))) { } });
            var c = t.estoque.salvarCategoria(null, "Alimentos");
            var p = t.estoque.salvarProduto(null, "Café", c.id(), new BigDecimal("15.25"), 3);
            t.estoque.movimentar(p.id(), Movimentacao.Tipo.ENTRADA, 10, "Compra");
            t.estoque.movimentar(p.id(), Movimentacao.Tipo.SAIDA, 10, "Venda");
            t.estoque.excluirProduto(p.id());
            t.repositorio.close();
            rejeitar(IOException.class, () -> t.estoque.salvarCategoria(null, "Não deve salvar"));
            verificar(t.estoque.categorias().size() == 1, "Falha ao salvar não publica estado em memória");
            try (var reaberto = new Repositorio(t.pasta.resolve("dados"))) {
                var s = new EstoqueService(reaberto, RELOGIO);
                verificar(s.categorias().equals(t.estoque.categorias()), "Categorias sobrevivem à reabertura");
                verificar(s.historico().equals(t.estoque.historico()), "Histórico sobrevive à reabertura");
                var novo = s.salvarProduto(null, "Arroz", c.id(), BigDecimal.ONE, 0);
                verificar(novo.id() > p.id(), "Código excluído não deve ser reutilizado");
                s.movimentar(novo.id(), Movimentacao.Tipo.ENTRADA, 7, "Estoque novo");
            }
            try (var reaberto = new Repositorio(t.pasta.resolve("dados"))) {
                var s = new EstoqueService(reaberto);
                verificar(s.produtos().get(0).quantidade() == 7, "Saldo deve persistir");
            }
            Path arquivo = t.pasta.resolve("dados/estoque.dat");
            byte[] original = Files.readAllBytes(arquivo);
            Files.write(arquivo, Arrays.copyOf(original, original.length - 3));
            byte[] truncado = Files.readAllBytes(arquivo);
            try (var reaberto = new Repositorio(t.pasta.resolve("dados"))) {
                rejeitar(IOException.class, reaberto::carregar);
            }
            verificar(Arrays.equals(truncado, Files.readAllBytes(arquivo)), "Leitura inválida não sobrescreve arquivo");
            Files.writeString(arquivo, "formato desconhecido");
            try (var reaberto = new Repositorio(t.pasta.resolve("dados"))) {
                rejeitar(IOException.class, reaberto::carregar);
            }
            Files.write(arquivo, original);
            // Força uma falha real de substituição, preservando o arquivo anterior.
            Path backup = t.pasta.resolve("dados/anterior.dat");
            Files.move(arquivo, backup);
            Files.createDirectory(arquivo);
            Files.writeString(arquivo.resolve("bloqueio"), "impede substituir diretório não vazio");
            try (var reaberto = new Repositorio(t.pasta.resolve("dados"))) {
                rejeitar(IOException.class, () -> reaberto.salvar(Repositorio.Estado.vazio()));
            }
            verificar(Arrays.equals(original, Files.readAllBytes(backup)), "Falha de gravação preserva dados anteriores");
            try (var arquivos = Files.list(t.pasta.resolve("dados"))) {
                verificar(arquivos.noneMatch(a -> a.toString().endsWith(".tmp")), "Temporários removidos após falha");
            }
        }
        System.out.println("OK: reabertura, bloqueio, códigos estáveis e falhas de armazenamento.");
    }
}
