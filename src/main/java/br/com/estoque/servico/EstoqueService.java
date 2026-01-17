package br.com.estoque.servico;

import br.com.estoque.modelo.*;
import br.com.estoque.persistencia.Repositorio;
import br.com.estoque.persistencia.Repositorio.Estado;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.*;
import java.util.*;

/** Só publica o novo estado em memória após salvar com sucesso. */
public final class EstoqueService {
  private final Repositorio repositorio;
  private final Clock relogio;
  private Estado estado;

  public EstoqueService(Repositorio repositorio) throws IOException {
    this(repositorio, Clock.systemUTC());
  }

  public EstoqueService(Repositorio repositorio, Clock relogio) throws IOException {
    this.repositorio = Objects.requireNonNull(repositorio);
    this.relogio = Objects.requireNonNull(relogio);
    estado = repositorio.carregar();
    var erros = br.com.estoque.auditoria.AuditoriaEstoque.verificar(estado);
    if (!erros.isEmpty())
      throw new IOException("Dados inconsistentes: " + String.join("; ", erros));
  }

  public List<Categoria> categorias() {
    return estado.categorias();
  }

  public List<Produto> produtos() {
    return estado.produtos();
  }

  public List<Movimentacao> historico() {
    return estado.movimentos();
  }

  private void confirmar(Estado novo) throws IOException {
    repositorio.salvar(novo);
    estado = novo;
  }

  private static String normalizar(String texto) {
    return Normalizer.normalize(texto.strip(), Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .toLowerCase(Locale.ROOT);
  }

  public Categoria categoria(long id) {
    return categorias().stream()
        .filter(c -> c.id() == id)
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Categoria não encontrada."));
  }

  public Produto produto(long id) {
    return produtos().stream()
        .filter(p -> p.id() == id)
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Produto não encontrado."));
  }

  public Categoria salvarCategoria(Long id, String nome) throws IOException {
    nome = Categoria.validarNome(nome);
    if (id != null) categoria(id);
    String chave = normalizar(nome);
    if (categorias().stream()
        .anyMatch(c -> !Objects.equals(c.id(), id) && normalizar(c.nome()).equals(chave))) {
      throw new IllegalArgumentException("Já existe uma categoria com esse nome.");
    }
    var nova = new Categoria(id == null ? estado.proximaCategoria() : id, nome);
    var lista = new ArrayList<>(categorias());
    lista.removeIf(c -> c.id() == nova.id());
    lista.add(nova);
    lista.sort(Comparator.comparingLong(Categoria::id));
    confirmar(
        new Estado(
            lista,
            produtos(),
            historico(),
            id == null ? Math.incrementExact(estado.proximaCategoria()) : estado.proximaCategoria(),
            estado.proximoProduto(),
            estado.proximoMovimento()));
    return nova;
  }

  public void excluirCategoria(long id) throws IOException {
    categoria(id);
    if (produtos().stream().anyMatch(p -> p.categoriaId() == id)) {
      throw new IllegalArgumentException("A categoria possui produtos vinculados.");
    }
    confirmar(
        new Estado(
            categorias().stream().filter(c -> c.id() != id).toList(),
            produtos(),
            historico(),
            estado.proximaCategoria(),
            estado.proximoProduto(),
            estado.proximoMovimento()));
  }

  public Produto salvarProduto(Long id, String nome, long categoriaId, BigDecimal preco, int minimo)
      throws IOException {
    categoria(categoriaId);
    int saldo = id == null ? 0 : produto(id).quantidade();
    var novo =
        new Produto(
            id == null ? estado.proximoProduto() : id, nome, categoriaId, preco, saldo, minimo);
    var lista = new ArrayList<>(produtos());
    lista.removeIf(p -> p.id() == novo.id());
    lista.add(novo);
    lista.sort(Comparator.comparingLong(Produto::id));
    confirmar(
        new Estado(
            categorias(),
            lista,
            historico(),
            estado.proximaCategoria(),
            id == null ? Math.incrementExact(estado.proximoProduto()) : estado.proximoProduto(),
            estado.proximoMovimento()));
    return novo;
  }

  public void excluirProduto(long id) throws IOException {
    if (produto(id).quantidade() != 0) {
      throw new IllegalArgumentException("Registre a saída do saldo antes de excluir o produto.");
    }
    confirmar(
        new Estado(
            categorias(),
            produtos().stream().filter(p -> p.id() != id).toList(),
            historico(),
            estado.proximaCategoria(),
            estado.proximoProduto(),
            estado.proximoMovimento()));
  }

  public Movimentacao movimentar(long id, Movimentacao.Tipo tipo, int quantidade, String motivo)
      throws IOException {
    var produto = produto(id);
    if (tipo == null || quantidade <= 0)
      throw new IllegalArgumentException("Informe tipo e quantidade positiva.");
    if (tipo == Movimentacao.Tipo.SAIDA && quantidade > produto.quantidade()) {
      throw new IllegalArgumentException("Saldo insuficiente para essa saída.");
    }
    int saldo;
    try {
      saldo =
          tipo == Movimentacao.Tipo.ENTRADA
              ? Math.addExact(produto.quantidade(), quantidade)
              : produto.quantidade() - quantidade;
    } catch (ArithmeticException e) {
      throw new IllegalArgumentException("Quantidade excede o limite suportado.");
    }
    var movimento =
        new Movimentacao(
            estado.proximoMovimento(),
            id,
            produto.nome(),
            tipo,
            quantidade,
            saldo,
            relogio.instant(),
            motivo);
    var movimentos = new ArrayList<>(historico());
    movimentos.add(movimento);
    var produtos = produtos().stream().map(p -> p.id() == id ? p.comQuantidade(saldo) : p).toList();
    confirmar(
        new Estado(
            categorias(),
            produtos,
            movimentos,
            estado.proximaCategoria(),
            estado.proximoProduto(),
            Math.incrementExact(estado.proximoMovimento())));
    return movimento;
  }

  public List<Produto> consultar(String termo, Long categoriaId, boolean apenasBaixos) {
    String chave = normalizar(Objects.requireNonNull(termo));
    if (categoriaId != null) categoria(categoriaId);
    return produtos().stream()
        .filter(p -> normalizar(p.nome()).contains(chave) || Long.toString(p.id()).equals(chave))
        .filter(p -> categoriaId == null || p.categoriaId() == categoriaId)
        .filter(p -> !apenasBaixos || p.estoqueBaixo())
        .toList();
  }

  public List<Movimentacao> consultarMovimentos(
      Long produtoId, LocalDate inicio, LocalDate fim, ZoneId zona) {
    if (inicio != null && fim != null && inicio.isAfter(fim)) {
      throw new IllegalArgumentException("A data inicial deve ser anterior ou igual à final.");
    }
    return historico().stream()
        .filter(m -> produtoId == null || m.produtoId() == produtoId)
        .filter(m -> inicio == null || !m.instante().atZone(zona).toLocalDate().isBefore(inicio))
        .filter(m -> fim == null || !m.instante().atZone(zona).toLocalDate().isAfter(fim))
        .toList();
  }

  public BigDecimal valorTotal() {
    return produtos().stream()
        .map(Produto::valorEmEstoque)
        .reduce(new BigDecimal("0.00"), BigDecimal::add);
  }

  public Produto alterarPreco(long id, BigDecimal preco) throws IOException {
    var p = produto(id);
    return salvarProduto(id, p.nome(), p.categoriaId(), preco, p.estoqueMinimo());
  }

  public Produto alterarMinimo(long id, int minimo) throws IOException {
    var p = produto(id);
    return salvarProduto(id, p.nome(), p.categoriaId(), p.preco(), minimo);
  }

  public Produto renomearProduto(long id, String nome) throws IOException {
    var p = produto(id);
    return salvarProduto(id, nome, p.categoriaId(), p.preco(), p.estoqueMinimo());
  }

  public Produto trocarCategoria(long id, long categoriaId) throws IOException {
    var p = produto(id);
    return salvarProduto(id, p.nome(), categoriaId, p.preco(), p.estoqueMinimo());
  }

  public Produto duplicarProduto(long id, String nome) throws IOException {
    var p = produto(id);
    return salvarProduto(null, nome, p.categoriaId(), p.preco(), p.estoqueMinimo());
  }

  public int reajustarCategoria(long categoriaId, BigDecimal percentual) throws IOException {
    categoria(categoriaId);
    if (percentual == null || percentual.compareTo(new BigDecimal("-100")) < 0)
      throw new IllegalArgumentException(
          "Reajuste não pode reduzir o preço além de cem por cento.");
    var fator = BigDecimal.ONE.add(percentual.divide(new BigDecimal("100")));
    var novos =
        produtos().stream()
            .map(
                p ->
                    p.categoriaId() != categoriaId
                        ? p
                        : new Produto(
                            p.id(),
                            p.nome(),
                            p.categoriaId(),
                            p.preco().multiply(fator).setScale(2, java.math.RoundingMode.HALF_UP),
                            p.quantidade(),
                            p.estoqueMinimo()))
            .toList();
    confirmar(
        new Estado(
            categorias(),
            novos,
            historico(),
            estado.proximaCategoria(),
            estado.proximoProduto(),
            estado.proximoMovimento()));
    return (int) novos.stream().filter(p -> p.categoriaId() == categoriaId).count();
  }

  public int minimoCategoria(long categoriaId, int minimo) throws IOException {
    categoria(categoriaId);
    if (minimo < 0) throw new IllegalArgumentException("O mínimo não pode ser negativo.");
    var novos =
        produtos().stream()
            .map(
                p ->
                    p.categoriaId() != categoriaId
                        ? p
                        : new Produto(
                            p.id(), p.nome(), p.categoriaId(), p.preco(), p.quantidade(), minimo))
            .toList();
    confirmar(
        new Estado(
            categorias(),
            novos,
            historico(),
            estado.proximaCategoria(),
            estado.proximoProduto(),
            estado.proximoMovimento()));
    return (int) novos.stream().filter(p -> p.categoriaId() == categoriaId).count();
  }

  public List<Movimentacao> transferirSaldo(
      long origem, long destino, int quantidade, String motivo) throws IOException {
    if (origem == destino || quantidade <= 0)
      throw new IllegalArgumentException("Informe produtos diferentes e quantidade positiva.");
    Categoria.validarNome(motivo);
    var de = produto(origem);
    var para = produto(destino);
    if (de.quantidade() < quantidade)
      throw new IllegalArgumentException("Saldo insuficiente na origem.");
    int saldo;
    try {
      saldo = Math.addExact(para.quantidade(), quantidade);
    } catch (ArithmeticException e) {
      throw new IllegalArgumentException("Saldo de destino excede o limite.");
    }
    long proximo = Math.addExact(estado.proximoMovimento(), 2);
    var saida =
        new Movimentacao(
            estado.proximoMovimento(),
            origem,
            de.nome(),
            Movimentacao.Tipo.SAIDA,
            quantidade,
            de.quantidade() - quantidade,
            relogio.instant(),
            "Transferência para #" + destino + ": " + motivo);
    var entrada =
        new Movimentacao(
            proximo - 1,
            destino,
            para.nome(),
            Movimentacao.Tipo.ENTRADA,
            quantidade,
            saldo,
            relogio.instant(),
            "Transferência de #" + origem + ": " + motivo);
    var novos =
        produtos().stream()
            .map(
                p ->
                    p.id() == origem
                        ? p.comQuantidade(de.quantidade() - quantidade)
                        : p.id() == destino ? p.comQuantidade(saldo) : p)
            .toList();
    var ms = new ArrayList<>(historico());
    ms.add(saida);
    ms.add(entrada);
    confirmar(
        new Estado(
            categorias(), novos, ms, estado.proximaCategoria(), estado.proximoProduto(), proximo));
    return List.of(saida, entrada);
  }

  public Movimentacao conferirContagem(long id, int contado, String motivo) throws IOException {
    Categoria.validarNome(motivo);
    if (contado < 0) throw new IllegalArgumentException("Contagem não pode ser negativa.");
    int diferenca = contado - produto(id).quantidade();
    if (diferenca == 0)
      throw new IllegalArgumentException("Contagem confere com o saldo; nenhum ajuste necessário.");
    return movimentar(
        id,
        diferenca > 0 ? Movimentacao.Tipo.ENTRADA : Movimentacao.Tipo.SAIDA,
        Math.abs(diferenca),
        "Contagem: " + motivo);
  }

  public Movimentacao zerarProduto(long id, String motivo) throws IOException {
    int quantidade = produto(id).quantidade();
    if (quantidade == 0) throw new IllegalArgumentException("Produto já está sem saldo.");
    return movimentar(id, Movimentacao.Tipo.SAIDA, quantidade, motivo);
  }

  public Movimentacao estornarMovimentacao(long id, String motivo) throws IOException {
    var original =
        historico().stream()
            .filter(m -> m.id() == id)
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Movimentação não encontrada."));
    String prefixo = "Estorno #" + id + ": ";
    if (historico().stream().anyMatch(m -> m.motivo().startsWith(prefixo)))
      throw new IllegalArgumentException("Movimentação já estornada.");
    Categoria.validarNome(motivo);
    return movimentar(
        original.produtoId(),
        original.tipo() == Movimentacao.Tipo.ENTRADA
            ? Movimentacao.Tipo.SAIDA
            : Movimentacao.Tipo.ENTRADA,
        original.quantidade(),
        prefixo + motivo);
  }

  public int unirCategorias(long origem, long destino) throws IOException {
    if (origem == destino)
      throw new IllegalArgumentException("As categorias devem ser diferentes.");
    categoria(origem);
    categoria(destino);
    int quantidade = (int) produtos().stream().filter(p -> p.categoriaId() == origem).count();
    var novos =
        produtos().stream()
            .map(
                p ->
                    p.categoriaId() == origem
                        ? new Produto(
                            p.id(), p.nome(), destino, p.preco(), p.quantidade(), p.estoqueMinimo())
                        : p)
            .toList();
    confirmar(
        new Estado(
            categorias().stream().filter(c -> c.id() != origem).toList(),
            novos,
            historico(),
            estado.proximaCategoria(),
            estado.proximoProduto(),
            estado.proximoMovimento()));
    return quantidade;
  }

  public List<Movimentacao> movimentarLote(
      Map<Long, Integer> itens, Movimentacao.Tipo tipo, String motivo) throws IOException {
    if (itens == null || itens.isEmpty() || tipo == null)
      throw new IllegalArgumentException("Informe os itens e o tipo de movimentação.");
    Categoria.validarNome(motivo);
    var novos = new ArrayList<>(produtos());
    var ms = new ArrayList<>(historico());
    var gerados = new ArrayList<Movimentacao>();
    long proximo = estado.proximoMovimento();
    for (var item : itens.entrySet()) {
      if (item.getKey() == null || item.getValue() == null || item.getValue() <= 0)
        throw new IllegalArgumentException("Item inválido no lote.");
      var p = produto(item.getKey());
      int quantidade = item.getValue();
      if (tipo == Movimentacao.Tipo.SAIDA && quantidade > p.quantidade())
        throw new IllegalArgumentException("Saldo insuficiente no produto #" + p.id());
      int saldo;
      try {
        saldo =
            tipo == Movimentacao.Tipo.ENTRADA
                ? Math.addExact(p.quantidade(), quantidade)
                : p.quantidade() - quantidade;
      } catch (ArithmeticException e) {
        throw new IllegalArgumentException("Saldo excede o limite no produto #" + p.id());
      }
      var m =
          new Movimentacao(
              proximo, p.id(), p.nome(), tipo, quantidade, saldo, relogio.instant(), motivo);
      proximo = Math.incrementExact(proximo);
      ms.add(m);
      gerados.add(m);
      for (int i = 0; i < novos.size(); i++)
        if (novos.get(i).id() == p.id()) novos.set(i, p.comQuantidade(saldo));
    }
    confirmar(
        new Estado(
            categorias(), novos, ms, estado.proximaCategoria(), estado.proximoProduto(), proximo));
    return List.copyOf(gerados);
  }

  public List<Movimentacao> saidaLote(Map<Long, Integer> itens, String motivo) throws IOException {
    return movimentarLote(itens, Movimentacao.Tipo.SAIDA, motivo);
  }

  public int precosLote(Map<Long, BigDecimal> precos) throws IOException {
    if (precos == null || precos.isEmpty())
      throw new IllegalArgumentException("Informe os preços.");
    for (var id : precos.keySet()) {
      if (id == null) throw new IllegalArgumentException("Código nulo.");
      produto(id);
    }
    var novos =
        produtos().stream()
            .map(
                p ->
                    !precos.containsKey(p.id())
                        ? p
                        : new Produto(
                            p.id(),
                            p.nome(),
                            p.categoriaId(),
                            precos.get(p.id()),
                            p.quantidade(),
                            p.estoqueMinimo()))
            .toList();
    confirmar(
        new Estado(
            categorias(),
            novos,
            historico(),
            estado.proximaCategoria(),
            estado.proximoProduto(),
            estado.proximoMovimento()));
    return precos.size();
  }

  public List<Produto> cadastrarLote(List<CadastroProduto> cadastros) throws IOException {
    if (cadastros == null || cadastros.isEmpty())
      throw new IllegalArgumentException("Informe ao menos um cadastro.");
    var novos = new ArrayList<>(produtos());
    var criados = new ArrayList<Produto>();
    long proximo = estado.proximoProduto();
    for (var cadastro : cadastros) {
      if (cadastro == null) throw new IllegalArgumentException("Cadastro nulo.");
      categoria(cadastro.categoriaId());
      var p =
          new Produto(
              proximo,
              cadastro.nome(),
              cadastro.categoriaId(),
              cadastro.preco(),
              0,
              cadastro.minimo());
      proximo = Math.incrementExact(proximo);
      novos.add(p);
      criados.add(p);
    }
    confirmar(
        new Estado(
            categorias(),
            novos,
            historico(),
            estado.proximaCategoria(),
            proximo,
            estado.proximoMovimento()));
    return List.copyOf(criados);
  }

  public int minimosLote(Map<Long, Integer> minimos) throws IOException {
    if (minimos == null || minimos.isEmpty())
      throw new IllegalArgumentException("Informe os mínimos.");
    for (var item : minimos.entrySet()) {
      if (item.getKey() == null || item.getValue() == null || item.getValue() < 0)
        throw new IllegalArgumentException("Mínimo inválido no lote.");
      produto(item.getKey());
    }
    var novos =
        produtos().stream()
            .map(
                p ->
                    !minimos.containsKey(p.id())
                        ? p
                        : new Produto(
                            p.id(),
                            p.nome(),
                            p.categoriaId(),
                            p.preco(),
                            p.quantidade(),
                            minimos.get(p.id())))
            .toList();
    confirmar(
        new Estado(
            categorias(),
            novos,
            historico(),
            estado.proximaCategoria(),
            estado.proximoProduto(),
            estado.proximoMovimento()));
    return minimos.size();
  }

  public List<Movimentacao> movimentarSequencia(List<ItemMovimento> itens) throws IOException {
    if (itens == null || itens.isEmpty())
      throw new IllegalArgumentException("Informe as movimentações.");
    var novos = new ArrayList<>(produtos());
    var ms = new ArrayList<>(historico());
    var gerados = new ArrayList<Movimentacao>();
    long proximo = estado.proximoMovimento();
    for (var item : itens) {
      if (item == null) throw new IllegalArgumentException("Movimentação nula.");
      int indice = -1;
      for (int i = 0; i < novos.size(); i++) if (novos.get(i).id() == item.produtoId()) indice = i;
      if (indice < 0)
        throw new IllegalArgumentException("Produto não encontrado: " + item.produtoId());
      var p = novos.get(indice);
      if (item.tipo() == Movimentacao.Tipo.SAIDA && item.quantidade() > p.quantidade())
        throw new IllegalArgumentException("Saldo insuficiente no produto #" + p.id());
      int saldo;
      try {
        saldo =
            item.tipo() == Movimentacao.Tipo.ENTRADA
                ? Math.addExact(p.quantidade(), item.quantidade())
                : p.quantidade() - item.quantidade();
      } catch (ArithmeticException e) {
        throw new IllegalArgumentException("Saldo excede o limite no produto #" + p.id());
      }
      var m =
          new Movimentacao(
              proximo,
              p.id(),
              p.nome(),
              item.tipo(),
              item.quantidade(),
              saldo,
              relogio.instant(),
              item.motivo());
      proximo = Math.incrementExact(proximo);
      novos.set(indice, p.comQuantidade(saldo));
      ms.add(m);
      gerados.add(m);
    }
    confirmar(
        new Estado(
            categorias(), novos, ms, estado.proximaCategoria(), estado.proximoProduto(), proximo));
    return List.copyOf(gerados);
  }

  public Estado exportarEstado() {
    return estado;
  }

  public void restaurarEstado(Estado snapshot) throws IOException {
    Objects.requireNonNull(snapshot);
    br.com.estoque.auditoria.AuditoriaEstoque.exigirValido(snapshot);
    confirmar(snapshot);
  }
}
