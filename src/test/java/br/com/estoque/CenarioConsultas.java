package br.com.estoque;

import br.com.estoque.consulta.Consultas;
import br.com.estoque.modelo.Movimentacao.Tipo;
import br.com.estoque.servico.EstoqueService;
import java.math.BigDecimal;
import java.time.*;

/** Cenário de aceitação com ruptura, saldo mínimo, produto gratuito e categoria vazia. */
final class CenarioConsultas implements AutoCloseable {
    private final TesteBase base;
    final EstoqueService estoque;
    final Consultas consultas;

    CenarioConsultas() throws Exception {
        base = new TesteBase();
        try {
            var antigo = new EstoqueService(base.repositorio,
                    Clock.fixed(Instant.parse("2026-01-10T15:00:00Z"), ZoneOffset.UTC));
            for (String nome : new String[]{"Papelaria", "Informática", "Vazia", "Limpeza"}) antigo.salvarCategoria(null, nome);
            String[] nomes = {"Caderno", "Caneta", "Mouse", "Teclado", "Detergente", "Sabão", "Papel"};
            int[] categorias = {1, 1, 2, 2, 4, 4, 1};
            String[] precos = {"12.50", "2.00", "50.00", "100.00", "5.00", "0.00", "10.00"};
            int[] minimos = {10, 5, 2, 0, 10, 3, 2};
            int[] entradas = {20, 0, 15, 2, 30, 3, 5};
            for (int i = 0; i < nomes.length; i++) {
                var p = antigo.salvarProduto(null, nomes[i], categorias[i], new BigDecimal(precos[i]), minimos[i]);
                if (entradas[i] > 0) antigo.movimentar(p.id(), Tipo.ENTRADA, entradas[i], "Compra inicial");
            }
            estoque = new EstoqueService(base.repositorio, TesteBase.RELOGIO);
            estoque.movimentar(1, Tipo.SAIDA, 12, "Venda no balcão");
            estoque.movimentar(3, Tipo.SAIDA, 5, "Venda no balcão");
            estoque.movimentar(4, Tipo.SAIDA, 2, "Consumo interno");
            consultas = new Consultas(estoque);
        } catch (Exception e) { base.close(); throw e; }
    }

    @Override public void close() throws Exception { base.close(); }
}
