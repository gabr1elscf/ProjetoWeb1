package br.com.estoque;

import static br.com.estoque.TesteBase.*;

import br.com.estoque.modelo.Movimentacao.Tipo;
import br.com.estoque.servico.EstoqueService;
import java.math.BigDecimal;
import java.util.*;

public final class TesteOperacoes {
  public static void main(String[] args) throws Exception {
    for (var metodo : TesteOperacoes.class.getDeclaredMethods()) {
      if (metodo.getName().startsWith("caso")
          && (args.length == 0 || args[0].equals(metodo.getName()))) {
        try {
          metodo.invoke(null);
        } catch (java.lang.reflect.InvocationTargetException e) {
          throw new AssertionError(metodo.getName(), e.getCause());
        }
      }
    }
    System.out.println("OK: operações de estoque.");
  }

  private static void casoAlterarPreco() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      s.alterarPreco(p.id(), new BigDecimal("9.99"));
      verificar(s.produto(p.id()).quantidade() == 10, "Preço não altera saldo");
      verificar(
          new EstoqueService(t.repositorio).produto(p.id()).preco().equals(new BigDecimal("9.99")),
          "Novo preço persiste");
      rejeitar(
          IllegalArgumentException.class, () -> s.alterarPreco(p.id(), new BigDecimal("1.001")));
    }
  }

  private static void casoAlterarMinimo() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      s.alterarMinimo(p.id(), 10);
      verificar(s.produto(p.id()).estoqueBaixo(), "Novo mínimo pode ativar alerta sem movimentar");
      verificar(s.historico().size() == 1, "Política não é movimentação");
      rejeitar(IllegalArgumentException.class, () -> s.alterarMinimo(p.id(), -1));
    }
  }

  private static void casoRenomearProduto() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      s.renomearProduto(p.id(), " Novo nome ");
      verificar(s.produto(p.id()).nome().equals("Novo nome"), "Novo nome é normalizado");
      verificar(
          s.historico().get(0).produtoNome().equals("Produto"),
          "Renomeação preserva nome histórico");
    }
  }

  private static void casoTrocarCategoria() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      var outra = s.salvarCategoria(null, "Outra");
      s.trocarCategoria(p.id(), outra.id());
      s.excluirCategoria(c.id());
      verificar(
          s.produto(p.id()).categoriaId() == outra.id() && s.produto(p.id()).quantidade() == 10,
          "Troca conserva saldo e libera categoria anterior");
    }
  }

  private static void casoDuplicarProduto() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      var copia = s.duplicarProduto(p.id(), "Cópia");
      verificar(
          copia.id() != p.id() && copia.quantidade() == 0,
          "Cópia recebe novo código e não duplica estoque");
      verificar(
          copia.preco().equals(p.preco()) && s.historico().size() == 1,
          "Cópia reaproveita cadastro sem inventar movimentos");
    }
  }

  private static void casoReajustarCategoria() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      var outro = s.salvarProduto(null, "Outro", c.id(), new BigDecimal("1.01"), 0);
      verificar(
          s.reajustarCategoria(c.id(), new BigDecimal("5")) == 2,
          "Reajuste alcança todos os produtos da categoria");
      verificar(
          s.produto(outro.id()).preco().equals(new BigDecimal("1.06")),
          "Preço é arredondado para centavos");
      rejeitar(
          IllegalArgumentException.class,
          () -> s.reajustarCategoria(c.id(), new BigDecimal("-101")));
    }
  }

  private static void casoMinimoCategoria() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      s.minimoCategoria(c.id(), 12);
      verificar(
          s.produto(p.id()).estoqueBaixo() && s.produto(p.id()).quantidade() == 10,
          "Política atualiza alerta sem criar mercadoria");
      rejeitar(IllegalArgumentException.class, () -> s.minimoCategoria(c.id(), -1));
    }
  }

  private static void casoTransferirSaldo() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      var destino = s.salvarProduto(null, "Destino", c.id(), BigDecimal.ONE, 0);
      s.transferirSaldo(p.id(), destino.id(), 4, "Reclassificação");
      verificar(
          s.produto(p.id()).quantidade() == 6 && s.produto(destino.id()).quantidade() == 4,
          "Transferência conserva unidades");
      verificar(s.historico().size() == 3, "Transferência registra as duas pontas");
      rejeitar(
          IllegalArgumentException.class, () -> s.transferirSaldo(p.id(), p.id(), 1, "Inválida"));
    }
  }

  private static void casoConferirContagem() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      s.conferirContagem(p.id(), 7, "Inventário");
      verificar(
          s.produto(p.id()).quantidade() == 7 && s.historico().get(1).quantidade() == 3,
          "Contagem registra apenas a diferença");
      rejeitar(
          IllegalArgumentException.class, () -> s.conferirContagem(p.id(), 7, "Sem diferença"));
    }
  }

  private static void casoZerarProduto() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      s.zerarProduto(p.id(), "Perda identificada");
      verificar(s.produto(p.id()).quantidade() == 0, "Baixa consome todo o saldo");
      rejeitar(IllegalArgumentException.class, () -> s.zerarProduto(p.id(), "Segunda baixa"));
      verificar(s.historico().size() == 2, "Não cria baixa vazia");
    }
  }

  private static void casoEstornar() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      s.estornarMovimentacao(1, "Entrada duplicada");
      verificar(
          s.produto(p.id()).quantidade() == 0 && s.historico().size() == 2,
          "Estorno compensa sem apagar o original");
      rejeitar(IllegalArgumentException.class, () -> s.estornarMovimentacao(1, "Repetido"));
    }
  }

  private static void casoUnirCategorias() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      var destino = s.salvarCategoria(null, "Consolidada");
      verificar(s.unirCategorias(c.id(), destino.id()) == 1, "União contabiliza produtos migrados");
      verificar(
          s.produto(p.id()).categoriaId() == destino.id() && s.produto(p.id()).quantidade() == 10,
          "União preserva cadastro e saldo");
      rejeitar(IllegalArgumentException.class, () -> s.categoria(c.id()));
    }
  }

  private static void casoEntradaLote() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      var outro = s.salvarProduto(null, "Outro", c.id(), BigDecimal.ONE, 0);
      var lote = new LinkedHashMap<Long, Integer>();
      lote.put(p.id(), 2);
      lote.put(999L, 3);
      rejeitar(
          IllegalArgumentException.class, () -> s.movimentarLote(lote, Tipo.ENTRADA, "Compra"));
      verificar(s.produto(p.id()).quantidade() == 10, "Falha no último item não salva o primeiro");
      s.movimentarLote(Map.of(p.id(), 2, outro.id(), 3), Tipo.ENTRADA, "Compra");
      verificar(
          s.produto(p.id()).quantidade() == 12 && s.produto(outro.id()).quantidade() == 3,
          "Entrada em lote confirma todos os itens");
    }
  }

  private static void casoSaidaLote() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      var outro = s.salvarProduto(null, "Outro", c.id(), BigDecimal.ONE, 0);
      s.movimentar(outro.id(), Tipo.ENTRADA, 2, "Compra");
      rejeitar(
          IllegalArgumentException.class,
          () -> s.saidaLote(Map.of(p.id(), 3, outro.id(), 3), "Venda"));
      verificar(
          s.produto(p.id()).quantidade() == 10,
          "Saldo insuficiente em um item cancela todo o lote");
      s.saidaLote(Map.of(p.id(), 3, outro.id(), 2), "Venda");
      verificar(
          s.produto(p.id()).quantidade() == 7 && s.produto(outro.id()).quantidade() == 0,
          "Saída em lote valida cada saldo");
    }
  }

  private static void casoPrecosLote() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      var c = s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "Produto", c.id(), new BigDecimal("10.00"), 2);
      s.movimentar(p.id(), Tipo.ENTRADA, 10, "Compra");
      var outro = s.salvarProduto(null, "Outro", c.id(), BigDecimal.ONE, 0);
      rejeitar(
          IllegalArgumentException.class,
          () ->
              s.precosLote(Map.of(p.id(), new BigDecimal("11"), outro.id(), new BigDecimal("-1"))));
      verificar(
          s.produto(p.id()).preco().equals(new BigDecimal("10.00")),
          "Preço inválido cancela lote inteiro");
      s.precosLote(Map.of(p.id(), new BigDecimal("12"), outro.id(), new BigDecimal("2")));
      verificar(
          s.produto(p.id()).preco().equals(new BigDecimal("12.00")),
          "Preços do lote persistem com duas casas");
    }
  }

  private static void casoTransferenciaSemMotivo() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Geral");
      var a = s.salvarProduto(null, "A", 1, BigDecimal.ONE, 0);
      var b = s.salvarProduto(null, "B", 1, BigDecimal.ONE, 0);
      s.movimentar(a.id(), Tipo.ENTRADA, 3, "Compra");
      rejeitar(IllegalArgumentException.class, () -> s.transferirSaldo(a.id(), b.id(), 1, " "));
      verificar(
          s.produto(a.id()).quantidade() == 3 && s.produto(b.id()).quantidade() == 0,
          "Motivo vazio não deixa uma transferência parcial");
    }
  }

  private static void casoContagemSemMotivo() throws Exception {
    try (var t = new TesteBase()) {
      var s = t.estoque;
      s.salvarCategoria(null, "Geral");
      var p = s.salvarProduto(null, "A", 1, BigDecimal.ONE, 0);
      rejeitar(IllegalArgumentException.class, () -> s.conferirContagem(p.id(), 5, " "));
      verificar(
          s.produto(p.id()).quantidade() == 0 && s.historico().isEmpty(),
          "Contagem inválida não cria movimentação");
    }
  }
}
