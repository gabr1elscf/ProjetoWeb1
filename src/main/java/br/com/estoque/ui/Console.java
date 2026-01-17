package br.com.estoque.ui;

import br.com.estoque.modelo.*;
import br.com.estoque.relatorio.Relatorios;
import br.com.estoque.servico.EstoqueService;
import br.com.estoque.consulta.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;

public final class Console {
    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    private final EstoqueService estoque;
    private final Scanner entrada;
    private final PrintStream saida;
    private final Path relatorios;

    public Console(EstoqueService estoque, Scanner entrada, PrintStream saida, Path relatorios) {
        this.estoque = estoque;
        this.entrada = entrada;
        this.saida = saida;
        this.relatorios = relatorios;
    }

    private static final class FimDaEntrada extends RuntimeException { }

    private String ler(String pergunta) {
        saida.print(pergunta + ": ");
        saida.flush();
        if (!entrada.hasNextLine()) throw new FimDaEntrada();
        return entrada.nextLine().strip();
    }

    private long codigo(String pergunta) { return Long.parseLong(ler(pergunta)); }
    private int inteiro(String pergunta) { return Integer.parseInt(ler(pergunta)); }
    private boolean confirmar() { return ler("Confirmar exclusão? Digite SIM").equalsIgnoreCase("SIM"); }

    public void executar() {
        saida.println("Estoque Fácil — Gerenciamento de Estoque e Produtos");
        saida.println("Alerta: " + estoque.consultar("", null, true).size() + " produto(s) com estoque baixo.");
        try {
            while (true) {
                saida.println("""

                        1 Cadastrar categoria   2 Editar categoria   3 Listar categorias   4 Excluir categoria
                        5 Cadastrar produto     6 Editar produto     7 Consultar produtos  8 Excluir produto
                        9 Entrada de mercadoria 10 Saída de mercadoria
                        11 Alertas de estoque   12 Histórico         13 Resumo do estoque
                        14 Relatório de produtos (CSV)   15 Relatório de movimentações (CSV)
                        16 Consultas avançadas   17 Operações de estoque
                        0 Sair""");
                String opcao = ler("Opção");
                try {
                    switch (opcao) {
                        case "0" -> { saida.println("Sistema encerrado. Dados salvos."); return; }
                        case "1" -> { estoque.salvarCategoria(null, ler("Nome da categoria")); sucesso(); }
                        case "2" -> { estoque.salvarCategoria(codigo("Código da categoria"), ler("Novo nome")); sucesso(); }
                        case "3" -> listarCategorias();
                        case "4" -> { long id = codigo("Código da categoria"); estoque.categoria(id); if (confirmar()) { estoque.excluirCategoria(id); sucesso(); } }
                        case "5" -> salvarProduto(false);
                        case "6" -> salvarProduto(true);
                        case "7" -> exibirProdutos(filtrarProdutos());
                        case "8" -> {
                            long id = codigo("Código do produto");
                            saida.println(estoque.produto(id).nome());
                            if (confirmar()) { estoque.excluirProduto(id); sucesso(); }
                        }
                        case "9" -> movimentar(Movimentacao.Tipo.ENTRADA);
                        case "10" -> movimentar(Movimentacao.Tipo.SAIDA);
                        case "11" -> exibirProdutos(estoque.consultar("", null, true));
                        case "12" -> exibirMovimentos(filtrarMovimentos());
                        case "13" -> resumo();
                        case "14" -> {
                            var lista = filtrarProdutos();
                            Path destino = destino("produtos");
                            Relatorios.produtos(destino, estoque, lista);
                            saida.println("Relatório salvo em " + destino.toAbsolutePath());
                        }
                        case "15" -> {
                            var lista = filtrarMovimentos();
                            Path destino = destino("movimentacoes");
                            Relatorios.movimentos(destino, lista, ZONA);
                            saida.println("Relatório salvo em " + destino.toAbsolutePath());
                        }
                        case "16" -> consultaAvancada();
                        case "17" -> operacaoAvancada();
                        default -> saida.println("Opção inválida. Escolha um número do menu.");
                    }
                } catch (NumberFormatException e) {
                    saida.println("Operação cancelada: informe um número válido, sem separador de milhar.");
                } catch (DateTimeParseException e) {
                    saida.println("Operação cancelada: use uma data válida no formato AAAA-MM-DD.");
                } catch (IllegalArgumentException e) {
                    saida.println("Operação cancelada: " + e.getMessage());
                } catch (IOException e) {
                    saida.println("Falha ao acessar o arquivo: " + e.getMessage() + ". A operação não foi confirmada.");
                }
            }
        } catch (FimDaEntrada e) { saida.println("\nEntrada encerrada. Dados confirmados já estão salvos."); }
    }

    private void sucesso() { saida.println("Operação realizada e salva."); }

    private void consultaAvancada() throws IOException {
        var consultas = new Consultas(estoque);
        consultas.catalogo().forEach(c -> saida.println(c.nome() + " | " + c.descricao()));
        String nome = ler("Nome da consulta (vazio para voltar)");
        if (nome.isEmpty()) return;
        var consulta = consultas.descricao(nome);
        String[] argumentos = new String[consulta.campos().length];
        for (int i = 0; i < argumentos.length; i++) argumentos[i] = ler(consulta.campos()[i]);
        Tabela resultado = consultas.executar(nome, argumentos);
        while (true) {
            resultado.exibir(saida);
            String ferramenta = ler("Ferramenta de relatório (ajuda para listar, vazio para voltar)");
            if (ferramenta.isEmpty()) return;
            var ferramentas = new FerramentasTabela(resultado);
            if (ferramenta.equalsIgnoreCase("ajuda")) {
                ferramentas.catalogo().forEach(f -> saida.println(f.nome() + " | " + f.descricao()));
                continue;
            }
            var info = ferramentas.descricao(ferramenta);
            String[] params = new String[info.campos().length];
            for (int i = 0; i < params.length; i++) params[i] = ler(info.campos()[i]);
            Object retorno = ferramentas.executar(ferramenta,params);
            if (retorno instanceof Tabela nova) resultado = nova;
            else saida.println(retorno);
        }
    }

    private void listarCategorias() {
        if (estoque.categorias().isEmpty()) saida.println("Nenhuma categoria cadastrada.");
        estoque.categorias().forEach(c -> saida.println(c.id() + " | " + c.nome()));
    }

    private void salvarProduto(boolean editar) throws IOException {
        Long id = editar ? codigo("Código do produto") : null;
        if (id != null) saida.println("Editando: " + estoque.produto(id).nome() + " (o saldo é alterado apenas por movimentações)");
        String nome = ler("Nome do produto");
        listarCategorias();
        long categoria = codigo("Código da categoria");
        BigDecimal preco = new BigDecimal(ler("Preço em reais, ex.: 19,90").replace(',', '.'));
        int minimo = inteiro("Estoque mínimo");
        var produto = estoque.salvarProduto(id, nome, categoria, preco, minimo);
        saida.println("Produto salvo com código " + produto.id() + " e saldo " + produto.quantidade() + ".");
    }

    private void movimentar(Movimentacao.Tipo tipo) throws IOException {
        long id = codigo("Código do produto");
        var produto = estoque.produto(id);
        saida.println(produto.nome() + " | Saldo atual: " + produto.quantidade());
        int quantidade = inteiro("Quantidade");
        String motivo = ler("Motivo da movimentação");
        var movimento = estoque.movimentar(id, tipo, quantidade, motivo);
        saida.println("Movimentação " + movimento.id() + " salva. Novo saldo: " + movimento.saldoApos());
        if (estoque.produto(id).estoqueBaixo()) saida.println("ALERTA: produto com estoque baixo.");
    }

    private List<Produto> filtrarProdutos() {
        String termo = ler("Nome ou código (vazio para todos)");
        String categoria = ler("Código da categoria (vazio para todas)");
        return estoque.consultar(termo, categoria.isEmpty() ? null : Long.parseLong(categoria), false);
    }

    private List<Movimentacao> filtrarMovimentos() {
        String produto = ler("Código do produto (vazio para todos; aceita produtos excluídos)");
        String inicio = ler("Data inicial AAAA-MM-DD (opcional)");
        String fim = ler("Data final AAAA-MM-DD (opcional)");
        return estoque.consultarMovimentos(produto.isEmpty() ? null : Long.parseLong(produto),
                inicio.isEmpty() ? null : LocalDate.parse(inicio), fim.isEmpty() ? null : LocalDate.parse(fim), ZONA);
    }

    private void exibirProdutos(List<Produto> produtos) {
        if (produtos.isEmpty()) saida.println("Nenhum produto encontrado.");
        for (var p : produtos) {
            saida.printf(Locale.forLanguageTag("pt-BR"), "%d | %s | %s | R$ %.2f | saldo %d | mínimo %d%s%n",
                    p.id(), p.nome(), estoque.categoria(p.categoriaId()).nome(), p.preco(),
                    p.quantidade(), p.estoqueMinimo(), p.estoqueBaixo() ? " | ESTOQUE BAIXO" : "");
        }
    }

    private void exibirMovimentos(List<Movimentacao> movimentos) {
        if (movimentos.isEmpty()) saida.println("Nenhuma movimentação encontrada.");
        for (var m : movimentos) {
            saida.printf("%d | produto %d (%s) | %s | quantidade %d | saldo %d | %s | %s%n",
                    m.id(), m.produtoId(), m.produtoNome(), m.tipo(), m.quantidade(), m.saldoApos(),
                    m.instante().atZone(ZONA), m.motivo());
        }
    }

    private void resumo() {
        long unidades = estoque.produtos().stream().mapToLong(Produto::quantidade).sum();
        saida.printf(Locale.forLanguageTag("pt-BR"),
                "Categorias: %d | Produtos: %d | Unidades: %d | Valor atual: R$ %.2f | Estoque baixo: %d | Movimentações: %d%n",
                estoque.categorias().size(), estoque.produtos().size(), unidades, estoque.valorTotal(),
                estoque.consultar("", null, true).size(), estoque.historico().size());
    }

    private Path destino(String tipo) {
        return relatorios.resolve(tipo + "-" + UUID.randomUUID() + ".csv");
    }

    private void operacaoAvancada() throws IOException {
        var operacoes=new OperacoesEstoque(estoque);
        operacoes.catalogo().forEach(o -> saida.println(o.nome()+" | "+o.descricao()));
        String nome=ler("Operação (vazio para voltar)");
        if(nome.isEmpty())return;
        var info=operacoes.descricao(nome);
        String[] argumentos=new String[info.campos().length];
        for(int i=0;i<argumentos.length;i++)argumentos[i]=ler(info.campos()[i]);
        if(!ler("Confirmar operação? Digite SIM").equalsIgnoreCase("SIM")){saida.println("Operação cancelada.");return;}
        operacoes.executar(nome,argumentos).exibir(saida);
        sucesso();
    }
}
