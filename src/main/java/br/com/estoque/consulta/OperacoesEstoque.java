package br.com.estoque.consulta;

import br.com.estoque.servico.EstoqueService;
import java.io.IOException;
import java.lang.reflect.*;
import java.math.BigDecimal;
import java.util.*;

public final class OperacoesEstoque extends BaseConsultas {
  private final Map<String, Method> operacoes = new TreeMap<>();

  public OperacoesEstoque(EstoqueService estoque) {
    super(estoque);
    for (var m : getClass().getDeclaredMethods()) {
      var a = m.getAnnotation(Consulta.class);
      if (a != null) operacoes.put(a.nome(), m);
    }
  }

  public List<Consulta> catalogo() {
    return operacoes.values().stream().map(m -> m.getAnnotation(Consulta.class)).toList();
  }

  public Consulta descricao(String nome) {
    if (!operacoes.containsKey(nome)) throw new IllegalArgumentException("Operação desconhecida.");
    return operacoes.get(nome).getAnnotation(Consulta.class);
  }

  public Tabela executar(String nome, String... args) throws IOException {
    if (descricao(nome).campos().length != args.length)
      throw new IllegalArgumentException("Argumentos incorretos.");
    try {
      return (Tabela) operacoes.get(nome).invoke(this, (Object) args);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException(e);
    } catch (InvocationTargetException e) {
      if (e.getCause() instanceof IOException causa) throw causa;
      if (e.getCause() instanceof RuntimeException causa) throw causa;
      throw new IllegalStateException(e.getCause());
    }
  }

  @Consulta(
      nome = "alterar-preco",
      descricao = "Permite alterar somente o preço de um produto",
      campos = {"Código do produto", "Novo preço"})
  public Tabela alterar_preco(String[] args) throws java.io.IOException {
    return produtos(List.of(estoque.alterarPreco(Long.parseLong(args[0]), dinheiro(args[1]))));
  }

  @Consulta(
      nome = "alterar-minimo",
      descricao = "Atualiza somente o estoque mínimo de um produto",
      campos = {"Código do produto", "Novo mínimo"})
  public Tabela alterar_minimo(String[] args) throws java.io.IOException {
    return produtos(
        List.of(estoque.alterarMinimo(Long.parseLong(args[0]), Integer.parseInt(args[1]))));
  }

  @Consulta(
      nome = "renomear-produto",
      descricao = "Renomeia um produto sem preencher novamente os demais campos",
      campos = {"Código do produto", "Novo nome"})
  public Tabela renomear_produto(String[] args) throws java.io.IOException {
    return produtos(List.of(estoque.renomearProduto(Long.parseLong(args[0]), args[1])));
  }

  @Consulta(
      nome = "trocar-categoria",
      descricao = "Reclassifica um produto em outra categoria",
      campos = {"Código do produto", "Código da nova categoria"})
  public Tabela trocar_categoria(String[] args) throws java.io.IOException {
    return produtos(
        List.of(estoque.trocarCategoria(Long.parseLong(args[0]), Long.parseLong(args[1]))));
  }

  @Consulta(
      nome = "duplicar-produto",
      descricao = "Cria um novo produto a partir de um cadastro existente",
      campos = {"Código do produto de referência", "Nome do novo produto"})
  public Tabela duplicar_produto(String[] args) throws java.io.IOException {
    return produtos(List.of(estoque.duplicarProduto(Long.parseLong(args[0]), args[1])));
  }

  @Consulta(
      nome = "reajustar-categoria",
      descricao = "Aplica um reajuste percentual aos preços de uma categoria",
      campos = {"Categoria", "Reajuste percentual, negativo para desconto"})
  public Tabela reajustar_categoria(String[] args) throws java.io.IOException {
    return Tabela.valor(
        "Produtos atualizados",
        estoque.reajustarCategoria(
            Long.parseLong(args[0]), new BigDecimal(args[1].replace(',', '.'))));
  }

  @Consulta(
      nome = "minimo-categoria",
      descricao = "Aplica o mesmo estoque mínimo aos produtos de uma categoria",
      campos = {"Categoria", "Novo mínimo"})
  public Tabela minimo_categoria(String[] args) throws java.io.IOException {
    return Tabela.valor(
        "Produtos atualizados",
        estoque.minimoCategoria(Long.parseLong(args[0]), Integer.parseInt(args[1])));
  }

  @Consulta(
      nome = "transferir-saldo",
      descricao = "Transfere unidades entre dois cadastros com uma única gravação",
      campos = {"Produto de origem", "Produto de destino", "Quantidade", "Motivo"})
  public Tabela transferir_saldo(String[] args) throws java.io.IOException {
    return movimentos(
        estoque.transferirSaldo(
            Long.parseLong(args[0]), Long.parseLong(args[1]), Integer.parseInt(args[2]), args[3]));
  }

  @Consulta(
      nome = "conferir-contagem",
      descricao = "Ajusta o saldo a partir da quantidade encontrada no inventário",
      campos = {"Produto", "Quantidade contada", "Motivo"})
  public Tabela conferir_contagem(String[] args) throws java.io.IOException {
    return movimentos(
        List.of(
            estoque.conferirContagem(Long.parseLong(args[0]), Integer.parseInt(args[1]), args[2])));
  }

  @Consulta(
      nome = "zerar-produto",
      descricao = "Registra uma saída correspondente ao saldo completo do produto",
      campos = {"Produto", "Motivo da baixa"})
  public Tabela zerar_produto(String[] args) throws java.io.IOException {
    return movimentos(List.of(estoque.zerarProduto(Long.parseLong(args[0]), args[1])));
  }

  @Consulta(
      nome = "estornar",
      descricao = "Compensa uma movimentação e impede estornar o mesmo registro duas vezes",
      campos = {"Código da movimentação", "Motivo do estorno"})
  public Tabela estornar(String[] args) throws java.io.IOException {
    return movimentos(List.of(estoque.estornarMovimentacao(Long.parseLong(args[0]), args[1])));
  }

  @Consulta(
      nome = "unir-categorias",
      descricao = "Une categorias reclassificando os produtos e removendo a categoria de origem",
      campos = {"Categoria de origem", "Categoria de destino"})
  public Tabela unir_categorias(String[] args) throws java.io.IOException {
    return Tabela.valor(
        "Produtos reclassificados",
        estoque.unirCategorias(Long.parseLong(args[0]), Long.parseLong(args[1])));
  }

  @Consulta(
      nome = "entrada-lote",
      descricao = "Registra entradas de vários produtos de forma atômica",
      campos = {"Itens produto:quantidade separados por ponto e vírgula", "Motivo"})
  public Tabela entrada_lote(String[] args) throws java.io.IOException {
    return movimentos(
        estoque.movimentarLote(
            loteInteiros(args[0]), br.com.estoque.modelo.Movimentacao.Tipo.ENTRADA, args[1]));
  }

  private static Map<Long, Integer> loteInteiros(String texto) {
    var itens = new LinkedHashMap<Long, Integer>();
    for (String item : texto.split(";", -1)) {
      String[] campos = item.split(":", -1);
      if (campos.length != 2)
        throw new IllegalArgumentException("Use produto:quantidade;produto:quantidade.");
      long id = Long.parseLong(campos[0].strip());
      if (itens.put(id, Integer.parseInt(campos[1].strip())) != null)
        throw new IllegalArgumentException("Produto repetido no lote.");
    }
    return itens;
  }

  @Consulta(
      nome = "saida-lote",
      descricao = "Registra saídas em lote somente quando todos os saldos são suficientes",
      campos = {"Itens produto:quantidade separados por ponto e vírgula", "Motivo"})
  public Tabela saida_lote(String[] args) throws java.io.IOException {
    return movimentos(estoque.saidaLote(loteInteiros(args[0]), args[1]));
  }

  @Consulta(
      nome = "precos-lote",
      descricao = "Atualiza uma lista de preços com validação de todos os itens antes de gravar",
      campos = {"Itens produto:preço separados por ponto e vírgula"})
  public Tabela precos_lote(String[] args) throws java.io.IOException {
    var precos = new LinkedHashMap<Long, BigDecimal>();
    for (String item : args[0].split(";", -1)) {
      String[] campos = item.split(":", -1);
      if (campos.length != 2)
        throw new IllegalArgumentException("Use produto:preço;produto:preço.");
      long id = Long.parseLong(campos[0].strip());
      if (precos.put(id, dinheiro(campos[1])) != null)
        throw new IllegalArgumentException("Produto repetido no lote.");
    }
    return Tabela.valor("Preços atualizados", estoque.precosLote(precos));
  }

  @Consulta(
      nome = "previa-produtos-csv",
      descricao = "Mostra uma prévia dos produtos de um arquivo CSV",
      campos = {"Caminho do arquivo CSV"})
  public Tabela previa_produtos_csv(String[] args) throws java.io.IOException {
    var dados =
        br.com.estoque.importacao.ImportacaoCsv.produtos(java.nio.file.Path.of(args[0]), estoque);
    return Tabela.criar(
        new String[] {"Nome", "Categoria", "Preço", "Mínimo"},
        dados.stream()
            .map(p -> List.of(p.nome(), p.categoriaId(), p.preco(), p.minimo()))
            .toList());
  }

  @Consulta(
      nome = "importar-produtos-csv",
      descricao = "Importa os produtos de um CSV após validar todas as linhas",
      campos = {"Caminho do arquivo CSV"})
  public Tabela importar_produtos_csv(String[] args) throws java.io.IOException {
    return produtos(
        estoque.cadastrarLote(
            br.com.estoque.importacao.ImportacaoCsv.produtos(
                java.nio.file.Path.of(args[0]), estoque)));
  }

  @Consulta(
      nome = "importar-precos-csv",
      descricao = "Atualiza os preços a partir de um arquivo CSV",
      campos = {"Caminho do arquivo CSV"})
  public Tabela importar_precos_csv(String[] args) throws java.io.IOException {
    return Tabela.valor(
        "Preços atualizados",
        br.com.estoque.importacao.ImportacaoCsv.precos(java.nio.file.Path.of(args[0]), estoque));
  }

  @Consulta(
      nome = "importar-minimos-csv",
      descricao = "Importa os estoques mínimos de um CSV",
      campos = {"Caminho do arquivo CSV"})
  public Tabela importar_minimos_csv(String[] args) throws java.io.IOException {
    return Tabela.valor(
        "Mínimos atualizados",
        br.com.estoque.importacao.ImportacaoCsv.minimos(java.nio.file.Path.of(args[0]), estoque));
  }

  @Consulta(
      nome = "importar-movimentos-csv",
      descricao = "Importa entradas e saídas de um arquivo CSV em uma transação",
      campos = {"Caminho do arquivo CSV"})
  public Tabela importar_movimentos_csv(String[] args) throws java.io.IOException {
    return movimentos(
        br.com.estoque.importacao.ImportacaoCsv.movimentos(
            java.nio.file.Path.of(args[0]), estoque));
  }

  @Consulta(
      nome = "modelo-csv",
      descricao = "Salva um modelo de arquivo CSV para preenchimento",
      campos = {"Tipo: produtos, movimentos, precos ou minimos", "Caminho de destino"})
  public Tabela modelo_csv(String[] args) throws java.io.IOException {
    br.com.estoque.importacao.ImportacaoCsv.modelo(java.nio.file.Path.of(args[1]), args[0]);
    return Tabela.valor("Modelo salvo", args[1]);
  }

  @Consulta(
      nome = "auditar-estoque",
      descricao = "Executa uma conciliação dos saldos e do histórico",
      campos = {})
  public Tabela auditar_estoque(String[] args) throws java.io.IOException {
    var erros = br.com.estoque.auditoria.AuditoriaEstoque.verificar(estoque.exportarEstado());
    return Tabela.criar(
        new String[] {"Diagnóstico"},
        erros.isEmpty()
            ? List.of(List.of("Estoque íntegro"))
            : erros.stream().map(List::of).toList());
  }

  @Consulta(
      nome = "criar-backup",
      descricao = "Salva uma cópia ZIP do estoque com verificação SHA-256",
      campos = {"Caminho de destino ZIP"})
  public Tabela criar_backup(String[] args) throws java.io.IOException {
    br.com.estoque.manutencao.Backups.criar(java.nio.file.Path.of(args[0]), estoque);
    return Tabela.valor("Backup salvo", args[0]);
  }

  @Consulta(
      nome = "verificar-backup",
      descricao = "Valida o checksum e a consistência de uma cópia ZIP",
      campos = {"Caminho do backup"})
  public Tabela verificar_backup(String[] args) throws java.io.IOException {
    var s = br.com.estoque.manutencao.Backups.validar(java.nio.file.Path.of(args[0]));
    return Tabela.criar(
        new String[] {"Situação", "Categorias", "Produtos", "Movimentos"},
        List.of(
            List.of("Íntegro", s.categorias().size(), s.produtos().size(), s.movimentos().size())));
  }

  @Consulta(
      nome = "restaurar-backup",
      descricao = "Substitui o estoque atual pelos dados de um backup validado",
      campos = {"Caminho do backup ZIP"})
  public Tabela restaurar_backup(String[] args) throws java.io.IOException {
    br.com.estoque.manutencao.Backups.restaurar(java.nio.file.Path.of(args[0]), estoque);
    return Tabela.valor("Restauração", "Concluída");
  }

  @Consulta(
      nome = "listar-backups",
      descricao = "Lista os arquivos ZIP de uma pasta de cópias",
      campos = {"Diretório de backups"})
  public Tabela listar_backups(String[] args) throws java.io.IOException {
    return Tabela.criar(
        new String[] {"Arquivo"},
        br.com.estoque.manutencao.Backups.listar(java.nio.file.Path.of(args[0])).stream()
            .map(p -> List.of(p.toAbsolutePath()))
            .toList());
  }

  @Consulta(
      nome = "impressao-backup",
      descricao = "Mostra o SHA-256 de um arquivo para comparar cópias",
      campos = {"Caminho do arquivo"})
  public Tabela impressao_backup(String[] args) throws java.io.IOException {
    return Tabela.valor(
        "SHA-256", br.com.estoque.manutencao.Backups.impressao(java.nio.file.Path.of(args[0])));
  }

  @Consulta(
      nome = "relatorio-categorias",
      descricao = "Exporta as categorias para um arquivo CSV",
      campos = {"Caminho do relatório CSV"})
  public Tabela relatorio_categorias(String[] args) throws java.io.IOException {
    br.com.estoque.relatorio.Relatorios.categorias(
        java.nio.file.Path.of(args[0]), estoque.categorias());
    return Tabela.valor("Relatório salvo", args[0]);
  }

  @Consulta(
      nome = "exportar-relatorios",
      descricao = "Gera os relatórios completos em um novo diretório",
      campos = {"Caminho de uma pasta nova"})
  public Tabela exportar_relatorios(String[] args) throws java.io.IOException {
    br.com.estoque.manutencao.Backups.exportarRelatorios(java.nio.file.Path.of(args[0]), estoque);
    return Tabela.valor("Relatórios salvos", args[0]);
  }
}
