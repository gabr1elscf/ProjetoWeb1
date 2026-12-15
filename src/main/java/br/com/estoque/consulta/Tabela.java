package br.com.estoque.consulta;

import java.io.PrintStream;
import java.util.*;

/** Resultado uniforme de consultas, apropriado para terminal e exportação. */
public record Tabela(List<String> colunas, List<List<String>> linhas) {
  public Tabela {
    colunas = List.copyOf(colunas);
    if (colunas.isEmpty()) throw new IllegalArgumentException("Informe as colunas.");
    linhas = linhas.stream().map(List::copyOf).toList();
    for (var linha : linhas) {
      if (linha.size() != colunas.size())
        throw new IllegalArgumentException("Linha com colunas incompatíveis.");
    }
  }

  public static Tabela criar(String[] colunas, Collection<? extends List<?>> linhas) {
    return new Tabela(
        List.of(colunas),
        linhas.stream().map(l -> l.stream().map(String::valueOf).toList()).toList());
  }

  public static Tabela valor(String coluna, Object valor) {
    return criar(new String[] {coluna}, List.of(List.of(valor)));
  }

  public void exibir(PrintStream saida) {
    saida.println(String.join(" | ", colunas));
    linhas.forEach(l -> saida.println(String.join(" | ", l)));
    saida.println(linhas.size() + " registro(s).");
  }

  public int indice(String nome) {
    int indice = colunas.indexOf(nome);
    if (indice < 0) throw new IllegalArgumentException("Coluna não encontrada: " + nome);
    return indice;
  }

  public Tabela primeiras(int quantidade) {
    if (quantidade < 0) throw new IllegalArgumentException("Quantidade negativa.");
    return new Tabela(colunas, linhas.stream().limit(quantidade).toList());
  }

  public Tabela ultimas(int quantidade) {
    if (quantidade < 0) throw new IllegalArgumentException("Quantidade negativa.");
    return new Tabela(
        colunas, linhas.subList(Math.max(0, linhas.size() - quantidade), linhas.size()));
  }

  public Tabela pagina(int numero, int tamanho) {
    if (numero < 1 || tamanho < 1)
      throw new IllegalArgumentException("Página e tamanho devem ser positivos.");
    long inicio = (long) (numero - 1) * tamanho;
    return new Tabela(colunas, linhas.stream().skip(inicio).limit(tamanho).toList());
  }

  public Tabela selecionar(String... nomes) {
    var indices = Arrays.stream(nomes).mapToInt(this::indice).toArray();
    return new Tabela(
        List.of(nomes),
        linhas.stream().map(l -> Arrays.stream(indices).mapToObj(l::get).toList()).toList());
  }

  public Tabela semColuna(String nome) {
    int n = indice(nome);
    var novas = new ArrayList<>(colunas);
    novas.remove(n);
    return new Tabela(
        novas,
        linhas.stream()
            .map(
                l -> {
                  var r = new ArrayList<>(l);
                  r.remove(n);
                  return (List<String>) r;
                })
            .toList());
  }

  public Tabela renomear(String atual, String novo) {
    if (novo == null || novo.isBlank()) throw new IllegalArgumentException("Nome de coluna vazio.");
    int n = indice(atual);
    var novas = new ArrayList<>(colunas);
    novas.set(n, novo.strip());
    return new Tabela(novas, linhas);
  }

  public Tabela inverter() {
    var novas = new ArrayList<>(linhas);
    Collections.reverse(novas);
    return new Tabela(colunas, novas);
  }

  public Tabela distintas() {
    return new Tabela(colunas, linhas.stream().distinct().toList());
  }

  public Tabela distintasPor(String coluna) {
    int n = indice(coluna);
    Set<String> vistos = new HashSet<>();
    return new Tabela(colunas, linhas.stream().filter(l -> vistos.add(l.get(n))).toList());
  }

  public Tabela ordenarTexto(String coluna) {
    int n = indice(coluna);
    return new Tabela(
        colunas,
        linhas.stream()
            .sorted(Comparator.comparing(l -> l.get(n), String.CASE_INSENSITIVE_ORDER))
            .toList());
  }

  public Tabela ordenarNumero(String coluna) {
    int n = indice(coluna);
    return new Tabela(
        colunas,
        linhas.stream()
            .sorted(Comparator.comparing(l -> new java.math.BigDecimal(l.get(n).replace(',', '.'))))
            .toList());
  }

  public Tabela igual(String coluna, String valor) {
    int n = indice(coluna);
    return new Tabela(colunas, linhas.stream().filter(l -> l.get(n).equals(valor)).toList());
  }

  public Tabela contem(String coluna, String trecho) {
    int n = indice(coluna);
    String busca = trecho.toLowerCase(Locale.ROOT);
    return new Tabela(
        colunas,
        linhas.stream().filter(l -> l.get(n).toLowerCase(Locale.ROOT).contains(busca)).toList());
  }

  public Tabela expressao(String coluna, String regex) {
    int n = indice(coluna);
    var padrao = java.util.regex.Pattern.compile(regex);
    return new Tabela(
        colunas, linhas.stream().filter(l -> padrao.matcher(l.get(n)).find()).toList());
  }

  public Tabela faixa(String coluna, String minimo, String maximo) {
    int n = indice(coluna);
    var min = new java.math.BigDecimal(minimo.replace(',', '.'));
    var max = new java.math.BigDecimal(maximo.replace(',', '.'));
    if (min.compareTo(max) > 0) throw new IllegalArgumentException("Faixa invertida.");
    return new Tabela(
        colunas,
        linhas.stream()
            .filter(
                l -> {
                  var v = new java.math.BigDecimal(l.get(n).replace(',', '.'));
                  return v.compareTo(min) >= 0 && v.compareTo(max) <= 0;
                })
            .toList());
  }

  public java.math.BigDecimal somar(String coluna) {
    int n = indice(coluna);
    return linhas.stream()
        .map(l -> new java.math.BigDecimal(l.get(n).replace(',', '.')))
        .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
  }

  public java.math.BigDecimal menor(String coluna) {
    int n = indice(coluna);
    return linhas.stream()
        .map(l -> new java.math.BigDecimal(l.get(n).replace(',', '.')))
        .min(java.math.BigDecimal::compareTo)
        .orElse(java.math.BigDecimal.ZERO);
  }

  public java.math.BigDecimal maior(String coluna) {
    int n = indice(coluna);
    return linhas.stream()
        .map(l -> new java.math.BigDecimal(l.get(n).replace(',', '.')))
        .max(java.math.BigDecimal::compareTo)
        .orElse(java.math.BigDecimal.ZERO);
  }

  public java.math.BigDecimal media(String coluna) {
    return linhas.isEmpty()
        ? new java.math.BigDecimal("0.00")
        : somar(coluna)
            .divide(java.math.BigDecimal.valueOf(linhas.size()), 2, java.math.RoundingMode.HALF_UP);
  }

  public Tabela contarPor(String coluna) {
    int n = indice(coluna);
    var grupos = new LinkedHashMap<String, Long>();
    linhas.forEach(l -> grupos.merge(l.get(n), 1L, Long::sum));
    return Tabela.criar(
        new String[] {coluna, "Ocorrências"},
        grupos.entrySet().stream().map(e -> List.of(e.getKey(), e.getValue())).toList());
  }

  public Tabela somarPor(String grupo, String valor) {
    int g = indice(grupo), v = indice(valor);
    var grupos = new LinkedHashMap<String, java.math.BigDecimal>();
    linhas.forEach(
        l ->
            grupos.merge(
                l.get(g),
                new java.math.BigDecimal(l.get(v).replace(',', '.')),
                java.math.BigDecimal::add));
    return Tabela.criar(
        new String[] {grupo, "Total de " + valor},
        grupos.entrySet().stream().map(e -> List.of(e.getKey(), e.getValue())).toList());
  }

  public Tabela transpor() {
    var cabecalho = new ArrayList<String>();
    cabecalho.add("Campo");
    for (int i = 0; i < linhas.size(); i++) cabecalho.add("Registro " + (i + 1));
    var resultado = new ArrayList<List<String>>();
    for (int c = 0; c < colunas.size(); c++) {
      var linha = new ArrayList<String>();
      linha.add(colunas.get(c));
      for (var original : linhas) linha.add(original.get(c));
      resultado.add(linha);
    }
    return new Tabela(cabecalho, resultado);
  }

  public String csv() {
    var todas = new ArrayList<List<String>>();
    todas.add(colunas);
    todas.addAll(linhas);
    return "\uFEFF"
        + todas.stream()
            .map(
                l ->
                    l.stream()
                        .map(
                            s -> {
                              String inicio = s.stripLeading();
                              String seguro =
                                  !inicio.isEmpty() && "=+-@".indexOf(inicio.charAt(0)) >= 0
                                      ? "'" + s
                                      : s;
                              return "\"" + seguro.replace("\"", "\"\"") + "\"";
                            })
                        .collect(java.util.stream.Collectors.joining(";")))
            .collect(java.util.stream.Collectors.joining("\r\n"))
        + "\r\n";
  }

  public String tsv() {
    var todas = new ArrayList<List<String>>();
    todas.add(colunas);
    todas.addAll(linhas);
    return todas.stream()
            .map(
                l ->
                    l.stream()
                        .map(s -> s.replace('\t', ' ').replace('\r', ' ').replace('\n', ' '))
                        .collect(java.util.stream.Collectors.joining("\t")))
            .collect(java.util.stream.Collectors.joining("\n"))
        + "\n";
  }

  public String json() {
    java.util.function.Function<String, String> citar =
        s -> {
          var b = new StringBuilder("\"");
          for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
              case '\\' -> b.append("\\\\");
              case '"' -> b.append("\\\"");
              case '\n' -> b.append("\\n");
              case '\r' -> b.append("\\r");
              case '\t' -> b.append("\\t");
              default -> {
                if (c < 32) b.append(String.format("\\u%04x", (int) c));
                else b.append(c);
              }
            }
          }
          return b.append('"').toString();
        };
    return linhas.stream()
        .map(
            l -> {
              var pares = new ArrayList<String>();
              for (int i = 0; i < colunas.size(); i++)
                pares.add(citar.apply(colunas.get(i)) + ":" + citar.apply(l.get(i)));
              return "{" + String.join(",", pares) + "}";
            })
        .collect(java.util.stream.Collectors.joining(",", "[", "]"));
  }

  public String markdown() {
    java.util.function.Function<List<String>, String> linha =
        l ->
            "| "
                + l.stream()
                    .map(
                        s ->
                            s.replace("&", "&amp;")
                                .replace("<", "&lt;")
                                .replace(">", "&gt;")
                                .replace("|", "\\|")
                                .replace("\r", "")
                                .replace("\n", "<br>"))
                    .collect(java.util.stream.Collectors.joining(" | "))
                + " |\n";
    var texto = new StringBuilder(linha.apply(colunas));
    texto.append(linha.apply(Collections.nCopies(colunas.size(), "---")));
    linhas.forEach(l -> texto.append(linha.apply(l)));
    return texto.toString();
  }

  public String html() {
    java.util.function.Function<String, String> escapar =
        s ->
            s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    var b = new StringBuilder("<table><thead><tr>");
    colunas.forEach(c -> b.append("<th>").append(escapar.apply(c)).append("</th>"));
    b.append("</tr></thead><tbody>");
    for (var l : linhas) {
      b.append("<tr>");
      l.forEach(v -> b.append("<td>").append(escapar.apply(v)).append("</td>"));
      b.append("</tr>");
    }
    return b.append("</tbody></table>").toString();
  }

  public Tabela aparar(String coluna) {
    int n = indice(coluna);
    return new Tabela(
        colunas,
        linhas.stream()
            .map(
                l -> {
                  var nova = new ArrayList<>(l);
                  nova.set(n, l.get(n).strip());
                  return (List<String>) nova;
                })
            .toList());
  }

  public Tabela maiusculas(String coluna) {
    int n = indice(coluna);
    return new Tabela(
        colunas,
        linhas.stream()
            .map(
                l -> {
                  var nova = new ArrayList<>(l);
                  nova.set(n, l.get(n).toUpperCase(Locale.ROOT));
                  return (List<String>) nova;
                })
            .toList());
  }

  public Tabela minusculas(String coluna) {
    int n = indice(coluna);
    return new Tabela(
        colunas,
        linhas.stream()
            .map(
                l -> {
                  var nova = new ArrayList<>(l);
                  nova.set(n, l.get(n).toLowerCase(Locale.ROOT));
                  return (List<String>) nova;
                })
            .toList());
  }

  public Tabela substituir(String coluna, String antigo, String novo) {
    if (antigo.isEmpty()) throw new IllegalArgumentException("Informe o trecho a substituir.");
    int n = indice(coluna);
    return new Tabela(
        colunas,
        linhas.stream()
            .map(
                l -> {
                  var r = new ArrayList<>(l);
                  r.set(n, l.get(n).replace(antigo, novo));
                  return (List<String>) r;
                })
            .toList());
  }

  public Tabela preenchidas(String coluna) {
    int n = indice(coluna);
    return new Tabela(colunas, linhas.stream().filter(l -> !l.get(n).isBlank()).toList());
  }

  public Tabela truncar(String coluna, int tamanho) {
    if (tamanho < 1) throw new IllegalArgumentException("Tamanho deve ser positivo.");
    int n = indice(coluna);
    return new Tabela(
        colunas,
        linhas.stream()
            .map(
                l -> {
                  var r = new ArrayList<>(l);
                  String v = l.get(n);
                  r.set(n, v.length() > tamanho ? v.substring(0, tamanho) : v);
                  return (List<String>) r;
                })
            .toList());
  }

  public Tabela constante(String nome, String valor) {
    if (nome.isBlank() || colunas.contains(nome))
      throw new IllegalArgumentException("Nome de coluna inválido ou repetido.");
    var novas = new ArrayList<>(colunas);
    novas.add(nome);
    return new Tabela(
        novas,
        linhas.stream()
            .map(
                l -> {
                  var r = new ArrayList<>(l);
                  r.add(valor);
                  return (List<String>) r;
                })
            .toList());
  }

  public Tabela acrescentar(List<String> linha) {
    var novas = new ArrayList<>(linhas);
    novas.add(List.copyOf(linha));
    return new Tabela(colunas, novas);
  }

  public Tabela decimais(String coluna, int casas) {
    if (casas < 0 || casas > 8)
      throw new IllegalArgumentException("Informe de zero a oito casas decimais.");
    int n = indice(coluna);
    return new Tabela(
        colunas,
        linhas.stream()
            .map(
                l -> {
                  var r = new ArrayList<>(l);
                  r.set(
                      n,
                      new java.math.BigDecimal(l.get(n).replace(',', '.'))
                          .setScale(casas, java.math.RoundingMode.HALF_UP)
                          .toPlainString());
                  return (List<String>) r;
                })
            .toList());
  }

  public Tabela percentual(String coluna) {
    int n = indice(coluna);
    var total = somar(coluna);
    var nomes = new ArrayList<>(colunas);
    nomes.set(n, coluna + " (%)");
    return new Tabela(
        nomes,
        linhas.stream()
            .map(
                l -> {
                  var r = new ArrayList<>(l);
                  var v = new java.math.BigDecimal(l.get(n).replace(',', '.'));
                  r.set(
                      n,
                      total.signum() == 0
                          ? "0.00"
                          : v.multiply(new java.math.BigDecimal("100"))
                              .divide(total, 2, java.math.RoundingMode.HALF_UP)
                              .toPlainString());
                  return (List<String>) r;
                })
            .toList());
  }

  public Tabela acumulado(String coluna) {
    int n = indice(coluna);
    var resultado = new ArrayList<List<String>>();
    var soma = java.math.BigDecimal.ZERO;
    for (var l : linhas) {
      soma = soma.add(new java.math.BigDecimal(l.get(n).replace(',', '.')));
      var r = new ArrayList<>(l);
      r.set(n, soma.toPlainString());
      resultado.add(r);
    }
    return new Tabela(colunas, resultado);
  }

  public Tabela combinar(String primeira, String segunda, String separador) {
    int a = indice(primeira), b = indice(segunda);
    return new Tabela(
        colunas,
        linhas.stream()
            .map(
                l -> {
                  var r = new ArrayList<>(l);
                  r.set(a, l.get(a) + separador + l.get(b));
                  return (List<String>) r;
                })
            .toList());
  }

  public String alinhado() {
    int[] larguras = new int[colunas.size()];
    for (int i = 0; i < larguras.length; i++) {
      larguras[i] = colunas.get(i).length();
      for (var l : linhas) larguras[i] = Math.max(larguras[i], l.get(i).length());
    }
    var todas = new ArrayList<List<String>>();
    todas.add(colunas);
    todas.addAll(linhas);
    var texto = new StringBuilder();
    for (var l : todas) {
      for (int i = 0; i < l.size(); i++) {
        if (i > 0) texto.append(" | ");
        texto.append(l.get(i)).append(" ".repeat(larguras[i] - l.get(i).length()));
      }
      texto.append(System.lineSeparator());
    }
    return texto.toString();
  }

  public void salvar(java.nio.file.Path destino, String formato) throws java.io.IOException {
    String conteudo =
        switch (formato.toLowerCase(Locale.ROOT)) {
          case "csv" -> csv();
          case "json" -> json();
          case "md", "markdown" -> markdown();
          case "html" -> html();
          case "tsv" -> tsv();
          case "txt" -> alinhado();
          default -> throw new IllegalArgumentException("Formato de relatório desconhecido.");
        };
    java.nio.file.Files.createDirectories(destino.toAbsolutePath().getParent());
    java.nio.file.Files.writeString(
        destino,
        conteudo,
        java.nio.charset.StandardCharsets.UTF_8,
        java.nio.file.StandardOpenOption.CREATE_NEW);
  }
}
