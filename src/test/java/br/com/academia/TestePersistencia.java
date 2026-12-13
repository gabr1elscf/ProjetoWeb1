package br.com.academia;

import br.com.academia.persistencia.ArquivoAcademia;
import br.com.academia.servico.Academia;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import static br.com.academia.TesteRegras.*;

public final class TestePersistencia {
    public static void main(String[] args) throws Exception {
        Path pasta = Files.createTempDirectory("academia-teste-");
        Path caminho = pasta.resolve("academia.dat");
        try {
            ArquivoAcademia arquivo = new ArquivoAcademia(caminho);
            conferir(arquivo.carregar().alunos().isEmpty(), "Primeira execução vazia");
            Academia a = cenario(2);
            a.matricular(1, 1, 1, LocalDate.of(2026, 1, 1));
            arquivo.salvar(a);
            Academia b = arquivo.carregar();
            conferir(b.matriculas().size() == 1 && b.turmas().size() == 1, "Recupera vínculos");
            b.editarAluno(1, "Ana Atualizada", "11999999999");
            conferir(b.matricula(1).getAluno().getNome().equals("Ana Atualizada"), "Preserva referências");
            conferir(b.cadastrarAluno("Novo", "11999999999").getId() == 3, "Preserva sequência");
            b.cancelarMatricula(1);
            arquivo.salvar(b);
            conferir(arquivo.carregar().matricula(1).isCancelada(), "Preserva cancelamento");
            Files.writeString(caminho, "arquivo inválido");
            try { arquivo.carregar(); throw new AssertionError("Deveria rejeitar arquivo corrompido"); }
            catch (IOException esperado) { }
            conferir(Files.readString(caminho).equals("arquivo inválido"), "Não sobrescreve corrupção");
            try (var arquivos = Files.list(pasta)) { conferir(arquivos.count() == 1, "Remove temporários"); }
        } finally { Files.deleteIfExists(caminho); Files.deleteIfExists(pasta); }
        System.out.println("Persistência local: OK");
    }
}
