package br.com.academia;

import br.com.academia.servico.Academia;
import br.com.academia.ui.Entrada;
import br.com.academia.ui.Menu;
import java.util.Scanner;

public final class Main {
    private Main() { }
    public static void main(String[] args) {
        try {
            new Menu(new Academia(), new Entrada(new Scanner(System.in), System.out), System.out).executar();
        } catch (Entrada.FimDaEntrada e) { System.out.println("\nEntrada encerrada."); }
    }
}
