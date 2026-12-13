package br.com.academia.ui;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Scanner;
import br.com.academia.modelo.Validacao;

public final class Entrada {
    private final Scanner scanner;
    private final PrintStream saida;
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    public Entrada(Scanner scanner, PrintStream saida) { this.scanner = scanner; this.saida = saida; }
    public String texto(String pergunta) {
        saida.print(pergunta + ": ");
        if (!scanner.hasNextLine()) throw new FimDaEntrada();
        return scanner.nextLine().strip();
    }
    public String obrigatorio(String pergunta) {
        return Validacao.texto(texto(pergunta), pergunta);
    }
    public int inteiro(String pergunta) {
        try { return Integer.parseInt(texto(pergunta)); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Informe um número inteiro válido."); }
    }
    public BigDecimal dinheiro(String pergunta) {
        String valor = texto(pergunta);
        if (!valor.matches("[0-9]{1,6}([.,][0-9]{1,2})?")) {
            throw new IllegalArgumentException("Informe um valor como 99,90, sem separador de milhar.");
        }
        return new BigDecimal(valor.replace(',', '.'));
    }
    public LocalDate data(String pergunta) {
        try { return LocalDate.parse(texto(pergunta + " (dd/mm/aaaa)"), DATA); }
        catch (DateTimeParseException e) { throw new IllegalArgumentException("Data inválida. Use dd/mm/aaaa."); }
    }
    public boolean confirmar(String pergunta) { return texto(pergunta + " (s/N)").equalsIgnoreCase("s"); }
    public static final class FimDaEntrada extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
