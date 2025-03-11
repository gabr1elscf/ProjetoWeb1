package br.com.estoque;

import br.com.estoque.persistencia.Repositorio;
import br.com.estoque.servico.EstoqueService;
import br.com.estoque.ui.Console;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Scanner;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        if (args.length > 2 || (args.length > 0 && args[0].equals("--help"))) {
            System.out.println("Uso: java -jar build/estoque.jar [diretorio-dados] [diretorio-relatorios]");
            return;
        }
        Path dados = Path.of(args.length > 0 ? args[0] : "dados");
        Path relatorios = Path.of(args.length > 1 ? args[1] : "relatorios");
        try (var repositorio = new Repositorio(dados);
             var entrada = new Scanner(System.in, StandardCharsets.UTF_8)) {
            var estoque = new EstoqueService(repositorio);
            new Console(estoque, entrada, System.out, relatorios).executar();
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Não foi possível abrir o sistema: " + e.getMessage());
            System.exit(1);
        }
    }
}
