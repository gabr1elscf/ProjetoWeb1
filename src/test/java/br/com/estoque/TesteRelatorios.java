package br.com.estoque;

import static br.com.estoque.TesteBase.*;
import br.com.estoque.modelo.Movimentacao;
import br.com.estoque.relatorio.Relatorios;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.ZoneId;

public final class TesteRelatorios {
    public static void main(String[] args) throws Exception {
        try (var t = new TesteBase()) {
            var c = t.estoque.salvarCategoria(null, "Geral; especiais");
            var p = t.estoque.salvarProduto(null, "=SOMA(1;2)", c.id(), new BigDecimal("12.34"), 0);
            t.estoque.movimentar(p.id(), Movimentacao.Tipo.ENTRADA, 3, "Compra de \"teste\"; conferida");
            Path produtos = t.pasta.resolve("relatorios/produtos.csv");
            Relatorios.produtos(produtos, t.estoque, t.estoque.produtos());
            String csv = Files.readString(produtos, StandardCharsets.UTF_8);
            verificar(csv.startsWith("\uFEFF"), "CSV tem BOM para leitores de planilha no Windows");
            verificar(csv.contains("\"'=SOMA(1;2)\""), "Texto que parece fórmula é neutralizado");
            verificar(csv.contains("\"Geral; especiais\""), "Separador é protegido por aspas");
            verificar(csv.contains("\"12,34\"") && csv.contains("\"37,02\""), "Valores decimais corretos");
            verificar(csv.contains("\"NORMAL\""), "Situação do estoque consta no relatório");
            verificar(csv.lines().count() == 2, "Cabeçalho e um produto");
            rejeitar(FileAlreadyExistsException.class, () -> Relatorios.produtos(produtos, t.estoque, t.estoque.produtos()));
            verificar(csv.equals(Files.readString(produtos)), "Arquivo existente não é alterado");
            Path movimentos = t.pasta.resolve("relatorios/movimentos.csv");
            Relatorios.movimentos(movimentos, t.estoque.historico(), ZoneId.of("America/Sao_Paulo"));
            String historico = Files.readString(movimentos);
            verificar(historico.contains("Compra de \"\"teste\"\"; conferida"), "Aspas são duplicadas no CSV");
            verificar(historico.contains("2026-01-17T12:00:00-03:00"), "Relatório usa horário de São Paulo");
            Path vazio = t.pasta.resolve("relatorios/vazio.csv");
            Relatorios.produtos(vazio, t.estoque, t.estoque.consultar("inexistente", null, false));
            verificar(Files.readString(vazio).lines().count() == 1, "Consulta vazia exporta apenas cabeçalho");
        }
        System.out.println("OK: filtros, valores, escape CSV e preservação de relatórios existentes.");
    }
}
