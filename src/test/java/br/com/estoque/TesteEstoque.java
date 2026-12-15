package br.com.estoque;

import static br.com.estoque.TesteBase.*;

import br.com.estoque.modelo.*;
import java.math.BigDecimal;
import java.time.*;

public final class TesteEstoque {
  public static void main(String[] args) throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, " Eletrônicos ");
      verificar(c.nome().equals("Eletrônicos"), "Nome deve ser aparado");
      rejeitar(IllegalArgumentException.class, () -> s.salvarCategoria(null, "eletronicos"));
      rejeitar(IllegalArgumentException.class, () -> s.salvarCategoria(null, "  "));
      rejeitar(IllegalArgumentException.class, () -> s.salvarCategoria(null, "nome\ninválido"));
      var c2 = s.salvarCategoria(null, "Acessórios");
      s.salvarCategoria(c2.id(), "Periféricos");
      verificar(s.categoria(c2.id()).nome().equals("Periféricos"), "Editar categoria");
      var p = s.salvarProduto(null, "Câmera", c.id(), new BigDecimal("19.90"), 2);
      verificar(p.quantidade() == 0 && p.estoqueBaixo(), "Produto começa zerado e em alerta");
      rejeitar(IllegalArgumentException.class, () -> s.excluirCategoria(c.id()));
      rejeitar(
          IllegalArgumentException.class, () -> s.salvarProduto(null, "X", 999, BigDecimal.ONE, 0));
      rejeitar(
          IllegalArgumentException.class,
          () -> s.salvarProduto(null, "X", c.id(), new BigDecimal("1.001"), 0));
      rejeitar(
          IllegalArgumentException.class,
          () -> s.salvarProduto(null, "X", c.id(), new BigDecimal("-1"), 0));
      rejeitar(
          IllegalArgumentException.class,
          () -> s.salvarProduto(null, "X", c.id(), BigDecimal.ONE, -1));
      s.movimentar(p.id(), Movimentacao.Tipo.ENTRADA, 5, "Compra inicial");
      verificar(s.produto(p.id()).quantidade() == 5, "Entrada deve atualizar o saldo");
      verificar(s.valorTotal().compareTo(new BigDecimal("99.50")) == 0, "Valor monetário exato");
      rejeitar(
          IllegalArgumentException.class,
          () -> s.movimentar(p.id(), Movimentacao.Tipo.SAIDA, 6, "Venda"));
      rejeitar(
          IllegalArgumentException.class,
          () -> s.movimentar(p.id(), Movimentacao.Tipo.ENTRADA, 0, "Compra"));
      rejeitar(
          IllegalArgumentException.class,
          () -> s.movimentar(p.id(), Movimentacao.Tipo.ENTRADA, -1, "Compra"));
      rejeitar(IllegalArgumentException.class, () -> s.movimentar(p.id(), null, 1, "Compra"));
      rejeitar(
          IllegalArgumentException.class,
          () -> s.movimentar(p.id(), Movimentacao.Tipo.ENTRADA, 1, " "));
      rejeitar(
          IllegalArgumentException.class,
          () -> s.movimentar(p.id(), Movimentacao.Tipo.ENTRADA, Integer.MAX_VALUE, "Excesso"));
      verificar(
          s.historico().size() == 1 && s.produto(p.id()).quantidade() == 5,
          "Falhas não alteram estado");
      verificar(s.consultar("camera", c.id(), false).size() == 1, "Busca ignora acentos e caixa");
      verificar(s.consultar("", null, true).isEmpty(), "Acima do mínimo não gera alerta");
      var movimento = s.movimentar(p.id(), Movimentacao.Tipo.SAIDA, 3, "Venda");
      verificar(
          movimento.saldoApos() == 2 && s.produto(p.id()).estoqueBaixo(),
          "Alerta inclui limite exato");
      verificar(movimento.instante().equals(RELOGIO.instant()), "Histórico registra o instante");
      s.salvarProduto(p.id(), "Câmera digital", c2.id(), new BigDecimal("20.00"), 1);
      verificar(s.produto(p.id()).quantidade() == 2, "Edição preserva saldo");
      verificar(
          s.historico().get(0).produtoNome().equals("Câmera"),
          "Histórico preserva nome da operação");
      rejeitar(IllegalArgumentException.class, () -> s.excluirProduto(p.id()));
      var zona = ZoneId.of("America/Sao_Paulo");
      verificar(
          s.consultarMovimentos(p.id(), LocalDate.of(2026, 1, 17), LocalDate.of(2026, 1, 17), zona)
                  .size()
              == 2,
          "Filtro por data é inclusivo");
      verificar(
          s.consultarMovimentos(null, LocalDate.of(2026, 1, 18), null, zona).isEmpty(),
          "Filtro exclui outros dias");
      rejeitar(
          IllegalArgumentException.class,
          () ->
              s.consultarMovimentos(
                  null, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), zona));
      s.movimentar(p.id(), Movimentacao.Tipo.SAIDA, 2, "Baixa final");
      s.excluirProduto(p.id());
      verificar(s.produtos().isEmpty() && s.historico().size() == 3, "Excluir preserva histórico");
      s.excluirCategoria(c.id());
      s.excluirCategoria(c2.id());
      verificar(s.categorias().isEmpty(), "Excluir categoria sem vínculo");
      rejeitar(UnsupportedOperationException.class, () -> s.historico().clear());
    }
    verificar(
        Produto.validarPreco(new BigDecimal("99999999999999.99"))
            .equals(new BigDecimal("99999999999999.99")),
        "Preço máximo inclui o último centavo permitido");
    verificar(
        Produto.validarPreco(new BigDecimal("1.000000000000000000000"))
            .equals(new BigDecimal("1.00")),
        "Zeros redundantes não alteram o preço");
    rejeitar(IllegalArgumentException.class, () -> Produto.validarPreco(new BigDecimal("1E+14")));
    rejeitar(
        IllegalArgumentException.class,
        () -> Produto.validarPreco(new BigDecimal("1E+1000000000")));
    rejeitar(
        IllegalArgumentException.class,
        () -> Produto.validarPreco(new BigDecimal("1E-1000000000")));
    System.out.println("OK: cadastros, consultas, validações, saldos e histórico.");
  }
}
