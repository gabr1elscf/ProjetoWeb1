package br.com.academia;

import br.com.academia.modelo.*;
import br.com.academia.servico.Academia;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class TesteRegras {
    static void conferir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
    static void rejeitar(Runnable acao) {
        try { acao.run(); } catch (IllegalArgumentException e) { return; }
        throw new AssertionError("Deveria rejeitar a operação.");
    }
    static Academia cenario(int capacidade) {
        Academia a = new Academia();
        a.cadastrarAluno("Ana", "11999999999");
        a.cadastrarAluno("Bruno", "11988888888");
        a.cadastrarInstrutor("Carlos", "11977777777", "Musculação");
        a.cadastrarPlano("Mensal", new BigDecimal("99.90"), 1);
        a.cadastrarModalidade("Musculação");
        a.cadastrarTurma("Manhã", 1, 1, "seg/qua 08h", capacidade);
        return a;
    }
    public static void main(String[] args) {
        Academia a = cenario(1);
        rejeitar(() -> a.cadastrarAluno(" ", "11999999999"));
        rejeitar(() -> a.cadastrarAluno("Teste", "abc"));
        rejeitar(() -> a.cadastrarAluno("Teste", "--------"));
        rejeitar(() -> a.editarAluno(1, "Outro", "inválido"));
        conferir(a.aluno(1).getNome().equals("Ana"), "Edição inválida deve ser atômica");
        a.editarAluno(1, "Ana Silva", "(11) 99999-9999");
        conferir(a.aluno(1).getNome().equals("Ana Silva"), "Edição do aluno");
        rejeitar(() -> a.editarInstrutor(1, "Outro", "11999999999", " "));
        conferir(a.instrutor(1).getNome().equals("Carlos"), "Edição do instrutor deve ser atômica");
        a.editarInstrutor(1, "Carlos Silva", "11977777777", "Funcional");
        conferir(a.instrutor(1).getEspecialidade().equals("Funcional"), "Edição do instrutor");
        rejeitar(() -> a.cadastrarModalidade(" musculação "));
        rejeitar(() -> a.cadastrarPlano("X", new BigDecimal("0"), 1));
        rejeitar(() -> a.cadastrarPlano("X", new BigDecimal("0.001"), 1));
        rejeitar(() -> a.cadastrarPlano("X", new BigDecimal("1000000"), 1));
        rejeitar(() -> a.cadastrarPlano("X", BigDecimal.ONE, 0));
        rejeitar(() -> a.cadastrarPlano("X", BigDecimal.ONE, 121));
        rejeitar(() -> a.cadastrarTurma("X", 99, 1, "8h", 1));
        rejeitar(() -> a.cadastrarTurma("X", 1, 99, "8h", 1));
        rejeitar(() -> a.cadastrarTurma("X", 1, 1, "8h", 0));
        LocalDate inicio = LocalDate.of(2026, 1, 1);
        Matricula m = a.matricular(1, 1, 1, inicio);
        conferir(m.getFim().equals(LocalDate.of(2026, 1, 31)), "Fim inclusivo");
        conferir(m.ativaEm(inicio) && m.ativaEm(m.getFim()), "Limites inclusivos");
        conferir(!m.ativaEm(inicio.minusDays(1)) && !m.ativaEm(m.getFim().plusDays(1)), "Fora da vigência");
        conferir(m.getValorContratado().equals(new BigDecimal("99.90")), "Valor contratado");
        rejeitar(() -> a.matricular(1, 1, 1, inicio));
        rejeitar(() -> a.matricular(2, 1, 1, inicio.plusDays(15)));
        rejeitar(() -> a.matricular(99, 1, 1, inicio));
        rejeitar(() -> a.matricular(1, 99, 1, inicio));
        rejeitar(() -> a.matricular(1, 1, 99, inicio));
        rejeitar(() -> a.matricular(1, 1, 1, null));
        conferir(a.matriculas().size() == 1, "Falhas não registram matrícula");
        conferir(a.vagas(1, inicio) == 0 && a.vagas(1, inicio.minusDays(1)) == 1, "Vagas por data");
        conferir(a.alunosDaTurma(1, inicio).size() == 1 && a.alunosMatriculados(inicio) == 1, "Consultas");
        rejeitar(() -> a.excluirAluno(1));
        rejeitar(() -> a.excluirInstrutor(1));
        a.cancelarMatricula(1);
        conferir(a.vagas(1, inicio) == 1 && a.matricula(1).isCancelada(), "Cancelamento libera vaga");
        rejeitar(() -> a.cancelarMatricula(1));
        rejeitar(() -> a.excluirAluno(1));
        a.matricular(2, 1, 1, inicio);
        a.matricular(2, 1, 1, LocalDate.of(2026, 2, 1));
        conferir(a.matriculasDoAluno(2).size() == 2, "Renovação sem sobreposição");
        int id = a.cadastrarAluno("Livre", "11999999999").getId();
        a.excluirAluno(id);
        rejeitar(() -> a.aluno(id));
        conferir(a.cadastrarAluno("Novo", "11999999999").getId() > id, "Código não reutilizado");
        int instrutor = a.cadastrarInstrutor("Livre", "11999999999", "Spinning").getId();
        a.excluirInstrutor(instrutor);
        rejeitar(() -> a.instrutor(instrutor));
        // A vaga deve ser verificada também após o começo do período solicitado.
        Academia futura = cenario(1);
        futura.matricular(1, 1, 1, LocalDate.of(2026, 3, 15));
        rejeitar(() -> futura.matricular(2, 1, 1, LocalDate.of(2026, 3, 1)));
        // Períodos separados podem compartilhar uma vaga no mesmo intervalo maior.
        Academia periodos = cenario(2);
        periodos.matricular(1, 1, 1, LocalDate.of(2026, 1, 1));
        periodos.matricular(1, 1, 1, LocalDate.of(2026, 2, 1));
        periodos.cadastrarPlano("Bimestral", new BigDecimal("180"), 2);
        periodos.matricular(2, 2, 1, LocalDate.of(2026, 1, 1));
        conferir(periodos.alunosMatriculados(inicio) == 2, "Ocupação simultânea correta");
        periodos.cadastrarTurma("Noite", 1, 1, "20h", 3);
        periodos.matricular(1, 1, 2, inicio);
        conferir(periodos.alunosMatriculados(inicio) == 2, "Resumo conta alunos distintos");
        System.out.println("Regras de negócio: OK");
    }
}
