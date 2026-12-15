package br.com.estoque.consulta;

import java.lang.reflect.*;
import java.util.*;

public final class FerramentasTabela {
  private final Tabela tabela;
  private final Map<String, Method> operacoes = new TreeMap<>();

  public FerramentasTabela(Tabela tabela) {
    this.tabela = Objects.requireNonNull(tabela);
    for (var m : getClass().getDeclaredMethods()) {
      var info = m.getAnnotation(Consulta.class);
      if (info != null) operacoes.put(info.nome(), m);
    }
  }

  public List<Consulta> catalogo() {
    return operacoes.values().stream().map(m -> m.getAnnotation(Consulta.class)).toList();
  }

  public Consulta descricao(String nome) {
    if (!operacoes.containsKey(nome))
      throw new IllegalArgumentException("Ferramenta desconhecida.");
    return operacoes.get(nome).getAnnotation(Consulta.class);
  }

  public Object executar(String nome, String... args) throws java.io.IOException {
    if (descricao(nome).campos().length != args.length)
      throw new IllegalArgumentException("Argumentos incorretos.");
    try {
      return operacoes.get(nome).invoke(this, (Object) args);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException(e);
    } catch (InvocationTargetException e) {
      if (e.getCause() instanceof java.io.IOException causa) throw causa;
      if (e.getCause() instanceof RuntimeException causa) throw causa;
      throw new IllegalStateException(e.getCause());
    }
  }

  @Consulta(
      nome = "primeiras",
      descricao = "Limita o relatório às primeiras linhas",
      campos = {"Quantidade"})
  public Object primeiras(String[] args) {
    return tabela.primeiras(Integer.parseInt(args[0]));
  }

  @Consulta(
      nome = "ultimas",
      descricao = "Seleciona as últimas linhas do relatório",
      campos = {"Quantidade"})
  public Object ultimas(String[] args) {
    return tabela.ultimas(Integer.parseInt(args[0]));
  }

  @Consulta(
      nome = "pagina",
      descricao = "Divide os relatórios em páginas de tamanho definido",
      campos = {"Número da página", "Tamanho"})
  public Object pagina(String[] args) {
    return tabela.pagina(Integer.parseInt(args[0]), Integer.parseInt(args[1]));
  }

  @Consulta(
      nome = "selecionar",
      descricao = "Escolhe e reordena as colunas do relatório",
      campos = {"Colunas separadas por vírgula"})
  public Object selecionar(String[] args) {
    return tabela.selecionar(args[0].split(","));
  }

  @Consulta(
      nome = "remover-coluna",
      descricao = "Remove uma coluna da visualização",
      campos = {"Coluna"})
  public Object remover_coluna(String[] args) {
    return tabela.semColuna(args[0]);
  }

  @Consulta(
      nome = "renomear-coluna",
      descricao = "Renomeia um cabeçalho do relatório",
      campos = {"Coluna atual", "Novo nome"})
  public Object renomear_coluna(String[] args) {
    return tabela.renomear(args[0], args[1]);
  }

  @Consulta(nome = "inverter", descricao = "Inverte a ordem das linhas sem mudar as colunas")
  public Object inverter(String[] args) {
    return tabela.inverter();
  }

  @Consulta(nome = "distintas", descricao = "Remove as linhas integralmente repetidas")
  public Object distintas(String[] args) {
    return tabela.distintas();
  }

  @Consulta(
      nome = "distintas-por",
      descricao = "Mantém a primeira linha para cada valor de uma coluna",
      campos = {"Coluna"})
  public Object distintas_por(String[] args) {
    return tabela.distintasPor(args[0]);
  }

  @Consulta(
      nome = "ordenar-texto",
      descricao = "Ordena alfabeticamente por uma coluna",
      campos = {"Coluna"})
  public Object ordenar_texto(String[] args) {
    return tabela.ordenarTexto(args[0]);
  }

  @Consulta(
      nome = "ordenar-numero",
      descricao = "Ordena valores como números decimais",
      campos = {"Coluna numérica"})
  public Object ordenar_numero(String[] args) {
    return tabela.ordenarNumero(args[0]);
  }

  @Consulta(
      nome = "igual",
      descricao = "Filtra linhas pelo valor exato de uma coluna",
      campos = {"Coluna", "Valor exato"})
  public Object igual(String[] args) {
    return tabela.igual(args[0], args[1]);
  }

  @Consulta(
      nome = "contem",
      descricao = "Busca um trecho de texto em uma coluna",
      campos = {"Coluna", "Parte do texto"})
  public Object contem(String[] args) {
    return tabela.contem(args[0], args[1]);
  }

  @Consulta(
      nome = "expressao",
      descricao = "Filtra células usando uma expressão regular",
      campos = {"Coluna", "Expressão regular"})
  public Object expressao(String[] args) {
    return tabela.expressao(args[0], args[1]);
  }

  @Consulta(
      nome = "faixa",
      descricao = "Filtra uma coluna por intervalo numérico inclusivo",
      campos = {"Coluna", "Mínimo", "Máximo"})
  public Object faixa(String[] args) {
    return tabela.faixa(args[0], args[1], args[2]);
  }

  @Consulta(
      nome = "somar",
      descricao = "Calcula a soma decimal de uma coluna",
      campos = {"Coluna numérica"})
  public Object somar(String[] args) {
    return Tabela.valor("Resultado", tabela.somar(args[0]));
  }

  @Consulta(
      nome = "menor",
      descricao = "Calcula o menor valor de uma coluna",
      campos = {"Coluna numérica"})
  public Object menor(String[] args) {
    return Tabela.valor("Resultado", tabela.menor(args[0]));
  }

  @Consulta(
      nome = "maior",
      descricao = "Calcula o maior valor de uma coluna",
      campos = {"Coluna numérica"})
  public Object maior(String[] args) {
    return Tabela.valor("Resultado", tabela.maior(args[0]));
  }

  @Consulta(
      nome = "media",
      descricao = "Calcula a média dos valores de uma coluna",
      campos = {"Coluna numérica"})
  public Object media(String[] args) {
    return Tabela.valor("Média", tabela.media(args[0]));
  }

  @Consulta(
      nome = "contar-por",
      descricao = "Conta as ocorrências de cada valor de uma coluna",
      campos = {"Coluna"})
  public Object contar_por(String[] args) {
    return tabela.contarPor(args[0]);
  }

  @Consulta(
      nome = "somar-por",
      descricao = "Totaliza uma coluna numérica por grupo",
      campos = {"Coluna de grupo", "Coluna numérica"})
  public Object somar_por(String[] args) {
    return tabela.somarPor(args[0], args[1]);
  }

  @Consulta(nome = "transpor", descricao = "Alterna linhas e colunas para facilitar a comparação")
  public Object transpor(String[] args) {
    return tabela.transpor();
  }

  @Consulta(
      nome = "csv",
      descricao = "Converte a visualização para CSV com proteção contra fórmulas")
  public Object csv(String[] args) {
    return tabela.csv();
  }

  @Consulta(nome = "tsv", descricao = "Converte o resultado para texto separado por tabulações")
  public Object tsv(String[] args) {
    return tabela.tsv();
  }

  @Consulta(nome = "json", descricao = "Exporta as linhas como objetos JSON")
  public Object json(String[] args) {
    return tabela.json();
  }

  @Consulta(nome = "markdown", descricao = "Formata o relatório como uma tabela Markdown")
  public Object markdown(String[] args) {
    return tabela.markdown();
  }

  @Consulta(nome = "html", descricao = "Formata a visualização como HTML com caracteres escapados")
  public Object html(String[] args) {
    return tabela.html();
  }

  @Consulta(
      nome = "aparar",
      descricao = "Aplica a remoção de espaços nas células de uma coluna",
      campos = {"Coluna"})
  public Object aparar(String[] args) {
    return tabela.aparar(args[0]);
  }

  @Consulta(
      nome = "maiusculas",
      descricao = "Aplica a conversão para maiúsculas de uma coluna",
      campos = {"Coluna"})
  public Object maiusculas(String[] args) {
    return tabela.maiusculas(args[0]);
  }

  @Consulta(
      nome = "minusculas",
      descricao = "Aplica a conversão para minúsculas de uma coluna",
      campos = {"Coluna"})
  public Object minusculas(String[] args) {
    return tabela.minusculas(args[0]);
  }

  @Consulta(
      nome = "substituir",
      descricao = "Substitui um trecho literal nas células de uma coluna",
      campos = {"Coluna", "Texto atual", "Novo texto"})
  public Object substituir(String[] args) {
    return tabela.substituir(args[0], args[1], args[2]);
  }

  @Consulta(
      nome = "preenchidas",
      descricao = "Mantém somente linhas com uma coluna preenchida",
      campos = {"Coluna"})
  public Object preenchidas(String[] args) {
    return tabela.preenchidas(args[0]);
  }

  @Consulta(
      nome = "truncar",
      descricao = "Limita o tamanho do texto exibido em uma coluna",
      campos = {"Coluna", "Quantidade de caracteres"})
  public Object truncar(String[] args) {
    return tabela.truncar(args[0], Integer.parseInt(args[1]));
  }

  @Consulta(
      nome = "constante",
      descricao = "Acrescenta uma coluna com um valor constante",
      campos = {"Nome da coluna", "Valor"})
  public Object constante(String[] args) {
    return tabela.constante(args[0], args[1]);
  }

  @Consulta(
      nome = "acrescentar",
      descricao = "Inclui uma linha manual na visualização do relatório",
      campos = {"Valores separados por ponto e vírgula"})
  public Object acrescentar(String[] args) {
    return tabela.acrescentar(List.of(args[0].split(";", -1)));
  }

  @Consulta(
      nome = "decimais",
      descricao = "Padroniza as casas decimais de uma coluna numérica",
      campos = {"Coluna", "Casas decimais"})
  public Object decimais(String[] args) {
    return tabela.decimais(args[0], Integer.parseInt(args[1]));
  }

  @Consulta(
      nome = "percentual",
      descricao = "Converte uma coluna numérica para participação no total",
      campos = {"Coluna numérica"})
  public Object percentual(String[] args) {
    return tabela.percentual(args[0]);
  }

  @Consulta(
      nome = "acumulado",
      descricao = "Calcula o acumulado linha a linha de uma coluna",
      campos = {"Coluna numérica"})
  public Object acumulado(String[] args) {
    return tabela.acumulado(args[0]);
  }

  @Consulta(
      nome = "combinar",
      descricao = "Combina o conteúdo de duas colunas com um separador",
      campos = {"Primeira coluna", "Segunda coluna", "Separador"})
  public Object combinar(String[] args) {
    return tabela.combinar(args[0], args[1], args[2]);
  }

  @Consulta(
      nome = "alinhado",
      descricao = "Alinha as colunas usando a largura dos dados e cabeçalhos")
  public Object alinhado(String[] args) {
    return tabela.alinhado();
  }

  @Consulta(
      nome = "salvar",
      descricao = "Salva a visualização atual em um novo arquivo",
      campos = {"Formato: csv, json, md, html, tsv ou txt", "Caminho do relatório"})
  public Object salvar(String[] args) throws java.io.IOException {
    tabela.salvar(java.nio.file.Path.of(args[1]), args[0]);
    return "Relatório salvo em " + java.nio.file.Path.of(args[1]).toAbsolutePath();
  }
}
