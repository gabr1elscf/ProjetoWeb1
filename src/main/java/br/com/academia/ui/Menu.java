package br.com.academia.ui;

import br.com.academia.servico.Academia;
import br.com.academia.modelo.*;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class Menu {
    private final Academia academia;
    private final Entrada entrada;
    private final PrintStream saida;
    private final Map<Integer, Runnable> acoes = new LinkedHashMap<>();
    private final Map<Integer, String> titulos = new LinkedHashMap<>();

    public Menu(Academia academia, Entrada entrada, PrintStream saida) {
        this.academia = academia;
        this.entrada = entrada;
        this.saida = saida;
        // MENUS
    }

    private void registrar(int numero, String titulo, Runnable acao) {
        titulos.put(numero, titulo);
        acoes.put(numero, acao);
    }

    public void executar() {
        while (true) {
            saida.println("\n=== ACADEMIA ===");
            titulos.forEach((n, titulo) -> saida.println(n + " - " + titulo));
            saida.println("0 - Salvar e sair");
            try {
                int opcao = entrada.inteiro("Opção");
                if (opcao == 0) return;
                Runnable acao = acoes.get(opcao);
                if (acao == null) saida.println("Opção inválida.");
                else acao.run();
            } catch (IllegalArgumentException e) { saida.println("Atenção: " + e.getMessage()); }
        }
    }

    private void submenu(String titulo, String[] rotulos, Runnable... operacoes) {
        while (true) {
            saida.println("\n--- " + titulo + " ---");
            for (int i = 0; i < rotulos.length; i++) saida.println((i + 1) + " - " + rotulos[i]);
            saida.println("0 - Voltar");
            try {
                int opcao = entrada.inteiro("Opção");
                if (opcao == 0) return;
                if (opcao < 1 || opcao > operacoes.length) saida.println("Opção inválida.");
                else operacoes[opcao - 1].run();
            } catch (IllegalArgumentException e) { saida.println("Atenção: " + e.getMessage()); }
        }
    }

    private void listar(Collection<?> registros) {
        if (registros.isEmpty()) saida.println("Nenhum registro encontrado.");
        else registros.forEach(saida::println);
    }
}
