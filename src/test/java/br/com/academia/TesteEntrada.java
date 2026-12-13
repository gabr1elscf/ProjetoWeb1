package br.com.academia;

import br.com.academia.ui.Entrada;
import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Scanner;
import static br.com.academia.TesteRegras.*;

public final class TesteEntrada {
    private static Entrada entrada(String texto) {
        return new Entrada(new Scanner(texto), new PrintStream(new ByteArrayOutputStream()));
    }
    public static void main(String[] args) {
        conferir(entrada("  Ana  ").obrigatorio("Nome").equals("Ana"), "Remove espaços");
        conferir(entrada("99,90").dinheiro("Valor").equals(new BigDecimal("99.90")), "Decimal com vírgula");
        conferir(entrada("99.90").dinheiro("Valor").equals(new BigDecimal("99.90")), "Decimal com ponto");
        rejeitar(() -> entrada("1.000,00").dinheiro("Valor"));
        rejeitar(() -> entrada("1e3").dinheiro("Valor"));
        rejeitar(() -> entrada("0,001").dinheiro("Valor"));
        rejeitar(() -> entrada("abc").inteiro("Código"));
        rejeitar(() -> entrada("99999999999999").inteiro("Código"));
        rejeitar(() -> entrada("  ").obrigatorio("Nome"));
        rejeitar(() -> entrada("31/02/2026").data("Data"));
        rejeitar(() -> entrada("29/02/2025").data("Data"));
        conferir(entrada("29/02/2024").data("Data").equals(LocalDate.of(2024, 2, 29)), "Ano bissexto");
        conferir(entrada("S").confirmar("Excluir"), "Confirmação explícita");
        conferir(!entrada("\n").confirmar("Excluir"), "Enter não confirma exclusão");
        try { entrada("").texto("Nome"); throw new AssertionError("EOF deveria encerrar"); }
        catch (Entrada.FimDaEntrada esperado) { }
        System.out.println("Entrada do terminal: OK");
    }
}
