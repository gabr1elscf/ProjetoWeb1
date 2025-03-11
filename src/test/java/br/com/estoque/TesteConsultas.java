package br.com.estoque;

import br.com.estoque.consulta.*;
import br.com.estoque.modelo.Movimentacao;
import java.math.BigDecimal;
import static br.com.estoque.TesteBase.*;

public final class TesteConsultas {
    public static void main(String[] args) throws Exception {
        try (var t = new TesteBase()) {
            var c = t.estoque.salvarCategoria(null, "Papelaria");
            var p1 = t.estoque.salvarProduto(null, "Caderno", c.id(), new BigDecimal("12.50"), 2);
            var p2 = t.estoque.salvarProduto(null, "Caneta", c.id(), new BigDecimal("2.00"), 5);
            t.estoque.movimentar(p1.id(), Movimentacao.Tipo.ENTRADA, 3, "Compra");
            var consultas = new Consultas(t.estoque);
            var semEstoque = consultas.executar("produtos-sem-estoque");
            verificar(semEstoque.linhas().size() == 1 && semEstoque.linhas().get(0).get(0).equals(Long.toString(p2.id())),
                    "Consulta separa rupturas dos produtos com saldo");
            rejeitar(IllegalArgumentException.class, () -> consultas.executar("desconhecida"));
            rejeitar(IllegalArgumentException.class, () -> consultas.executar("produtos-sem-estoque", "argumento extra"));
            rejeitar(UnsupportedOperationException.class, () -> semEstoque.linhas().clear());
            rejeitar(IllegalArgumentException.class, () -> Tabela.criar(new String[]{"A"}, java.util.List.of(java.util.List.of("A", "B"))));
        }
        System.out.println("OK: catálogo de consultas e identificação de rupturas.");
    }
}
