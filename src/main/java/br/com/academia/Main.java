package br.com.academia;

import br.com.academia.persistencia.ArquivoAcademia;
import br.com.academia.servico.Academia;
import br.com.academia.ui.Entrada;
import br.com.academia.ui.Menu;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        int codigo = executar(args);
        if (codigo != 0) System.exit(codigo);
    }

    public static int executar(String[] args) {
        if (args.length > 1) {
            System.err.println("Uso: java -jar build/academia.jar [arquivo-de-dados]"); return 1;
        }
        ArquivoAcademia arquivo = new ArquivoAcademia(Path.of(args.length == 0 ? "dados/academia.dat" : args[0]));
        Academia academia;
        try { academia = arquivo.carregar(); }
        catch (IOException e) {
            System.err.println("Falha ao carregar os dados: " + e.getMessage());
            System.err.println("O arquivo foi preservado. Verifique-o antes de tentar novamente."); return 1;
        }
        System.out.println("Bem-vindo! As alterações serão salvas ao sair pela opção 0 ou ao encerrar a entrada.");
        try {
            new Menu(academia, new Entrada(new Scanner(System.in), System.out), System.out).executar();
        } catch (Entrada.FimDaEntrada e) { System.out.println("\nEntrada encerrada."); }
        try { arquivo.salvar(academia); System.out.println("Dados salvos. Até logo!"); }
        catch (IOException e) {
            System.err.println("Não foi possível salvar os dados: " + e.getMessage()); return 1;
        }
        return 0;
    }
}
