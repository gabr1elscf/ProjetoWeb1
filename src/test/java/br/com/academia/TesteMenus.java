package br.com.academia;

import br.com.academia.persistencia.ArquivoAcademia;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import static br.com.academia.TesteRegras.*;

public final class TesteMenus {
    private static String executar(Path arquivo, String roteiro) throws Exception {
        InputStream originalEntrada = System.in;
        PrintStream originalSaida = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream saida = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setIn(new ByteArrayInputStream(roteiro.getBytes(StandardCharsets.UTF_8)));
            System.setOut(saida);
            conferir(Main.executar(new String[]{arquivo.toString()}) == 0, "Execução deve terminar com sucesso");
            return bytes.toString(StandardCharsets.UTF_8);
        } finally { System.setIn(originalEntrada); System.setOut(originalSaida); }
    }
    public static void main(String[] args) throws Exception {
        Path pasta = Files.createTempDirectory("academia-menu-");
        Path arquivo = pasta.resolve("dados.dat");
        try {
            String roteiro = String.join("\n",
                "abc", "99", "1", "1", "Ana", "11999999999", "4", "1", "Ana Silva", "11999999999", "0",
                "2", "1", "Carlos", "11988888888", "Musculação", "4", "1", "Carlos Silva", "11988888888", "Funcional", "0",
                "3", "1", "Mensal", "99,90", "1", "0",
                "4", "1", "Musculação", "0",
                "5", "1", "Manhã", "1", "1", "seg/qua 08h", "1", "2", "0",
                "6", "1", "1", "1", "1", "01/01/2026", "2", "3", "1", "0",
                "7", "1", "2", "1", "3", "1", "15/01/2026", "4", "1", "15/01/2026", "0", "0", "");
            String saida = executar(arquivo, roteiro);
            conferir(saida.contains("Matrícula registrada.") && saida.contains("Vagas disponíveis: 0"), "Fluxo completo");
            conferir(saida.contains("Atenção:") && saida.contains("Opção inválida."), "Menu se recupera de erros");
            conferir(saida.contains("Dados salvos."), "Salva ao sair");
            var a = new ArquivoAcademia(arquivo).carregar();
            conferir(a.aluno(1).getNome().equals("Ana Silva") && a.matriculas().size() == 1, "Dados do fluxo");
            String reinicio = executar(arquivo, "6\n2\n4\n1\ns\n0\n1\n5\n1\ns\n0\n0\n");
            conferir(reinicio.contains("Matrícula cancelada.") && reinicio.contains("histórico"), "Cancela e protege exclusão");
            conferir(new ArquivoAcademia(arquivo).carregar().matricula(1).isCancelada(), "Salva cancelamento");
            executar(arquivo, "1\n1\nAluno incompleto\n");
            conferir(new ArquivoAcademia(arquivo).carregar().alunos().size() == 1, "EOF não grava cadastro parcial");
        } finally { Files.deleteIfExists(arquivo); Files.deleteIfExists(pasta); }
        System.out.println("Menus e reinício da aplicação: OK");
    }
}
