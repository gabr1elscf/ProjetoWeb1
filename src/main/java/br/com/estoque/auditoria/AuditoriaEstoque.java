package br.com.estoque.auditoria;

import br.com.estoque.modelo.Movimentacao;
import br.com.estoque.persistencia.Repositorio.Estado;
import java.text.Normalizer;
import java.util.*;

public final class AuditoriaEstoque {
  private AuditoriaEstoque() {}

  public static List<String> verificar(Estado estado) {
    var erros = new ArrayList<String>();
    var saldos = new HashMap<Long, Long>();
    long anterior = 0;
    for (var m : estado.movimentos()) {
      if (m.id() <= anterior) erros.add("Movimentações fora da ordem dos códigos.");
      anterior = m.id();
      long saldo =
          saldos.getOrDefault(m.produtoId(), 0L)
              + (m.tipo() == Movimentacao.Tipo.ENTRADA
                  ? (long) m.quantidade()
                  : -(long) m.quantidade());
      if (saldo < 0 || saldo > Integer.MAX_VALUE || saldo != m.saldoApos())
        erros.add("Saldo inconsistente na movimentação #" + m.id());
      saldos.put(m.produtoId(), saldo);
    }
    var ids = new HashSet<Long>();
    for (var p : estado.produtos()) {
      ids.add(p.id());
      if (saldos.getOrDefault(p.id(), 0L) != p.quantidade())
        erros.add("Saldo atual diverge do histórico no produto #" + p.id());
    }
    saldos.forEach(
        (id, saldo) -> {
          if (!ids.contains(id) && saldo != 0)
            erros.add("Produto excluído com saldo histórico não zerado: #" + id);
        });
    var nomes = new HashSet<String>();
    for (var c : estado.categorias()) {
      String nome =
          Normalizer.normalize(c.nome(), Normalizer.Form.NFD)
              .replaceAll("\\p{M}", "")
              .toLowerCase(Locale.ROOT);
      if (!nomes.add(nome)) erros.add("Categoria com nome duplicado: " + c.nome());
    }
    return List.copyOf(erros);
  }

  public static void exigirValido(Estado estado) {
    var erros = verificar(estado);
    if (!erros.isEmpty()) throw new IllegalArgumentException(String.join("; ", erros));
  }
}
