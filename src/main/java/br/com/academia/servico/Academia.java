package br.com.academia.servico;

import br.com.academia.modelo.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public final class Academia implements Serializable {
    private static final long serialVersionUID = 1L;
    private final Map<Integer, Aluno> alunos = new LinkedHashMap<>();
    private int proximoAluno = 1;

    private static <T> T buscar(Map<Integer, T> registros, int id, String tipo) {
        T registro = registros.get(id);
        if (registro == null) throw new IllegalArgumentException(tipo + " não encontrado(a).");
        return registro;
    }

    public Aluno cadastrarAluno(String nome, String telefone) {
        Aluno aluno = new Aluno(proximoAluno, nome, telefone);
        alunos.put(proximoAluno++, aluno);
        return aluno;
    }
    public Aluno aluno(int id) { return buscar(alunos, id, "Aluno"); }
    public List<Aluno> alunos() { return List.copyOf(alunos.values()); }
    public void editarAluno(int id, String nome, String telefone) { aluno(id).editar(nome, telefone); }
    public void excluirAluno(int id) {
        aluno(id);
        if (matriculas.values().stream().anyMatch(m -> m.getAluno().getId() == id)) {
            throw new IllegalArgumentException("Aluno possui histórico de matrículas e não pode ser excluído.");
        }
        alunos.remove(id);
    }


    private final Map<Integer, Instrutor> instrutores = new LinkedHashMap<>();
    private int proximoInstrutor = 1;

    public Instrutor cadastrarInstrutor(String nome, String telefone, String especialidade) {
        Instrutor instrutor = new Instrutor(proximoInstrutor, nome, telefone, especialidade);
        instrutores.put(proximoInstrutor++, instrutor);
        return instrutor;
    }
    public Instrutor instrutor(int id) { return buscar(instrutores, id, "Instrutor"); }
    public List<Instrutor> instrutores() { return List.copyOf(instrutores.values()); }
    public void editarInstrutor(int id, String nome, String telefone, String especialidade) {
        instrutor(id).editar(nome, telefone, especialidade);
    }
    public void excluirInstrutor(int id) {
        instrutor(id);
        if (turmas.values().stream().anyMatch(t -> t.getInstrutor().getId() == id)) {
            throw new IllegalArgumentException("Instrutor é responsável por uma turma e não pode ser excluído.");
        }
        instrutores.remove(id);
    }



    private final Map<Integer, Plano> planos = new LinkedHashMap<>();
    private int proximoPlano = 1;

    public Plano cadastrarPlano(String nome, BigDecimal valor, int meses) {
        Plano plano = new Plano(proximoPlano, nome, valor, meses);
        planos.put(proximoPlano++, plano);
        return plano;
    }
    public Plano plano(int id) { return buscar(planos, id, "Plano"); }
    public List<Plano> planos() { return List.copyOf(planos.values()); }



    private final Map<Integer, Modalidade> modalidades = new LinkedHashMap<>();
    private int proximaModalidade = 1;

    public Modalidade cadastrarModalidade(String nome) {
        String normalizado = Validacao.texto(nome, "Nome da modalidade");
        if (modalidades.values().stream().anyMatch(m -> m.getNome().equalsIgnoreCase(normalizado))) {
            throw new IllegalArgumentException("Essa modalidade já foi cadastrada.");
        }
        Modalidade modalidade = new Modalidade(proximaModalidade, normalizado);
        modalidades.put(proximaModalidade++, modalidade);
        return modalidade;
    }
    public Modalidade modalidade(int id) { return buscar(modalidades, id, "Modalidade"); }
    public List<Modalidade> modalidades() { return List.copyOf(modalidades.values()); }



    private final Map<Integer, Turma> turmas = new LinkedHashMap<>();
    private int proximaTurma = 1;

    public Turma cadastrarTurma(String nome, int modalidadeId, int instrutorId, String horario, int capacidade) {
        Turma turma = new Turma(proximaTurma, nome, modalidade(modalidadeId), instrutor(instrutorId), horario, capacidade);
        turmas.put(proximaTurma++, turma);
        return turma;
    }
    public Turma turma(int id) { return buscar(turmas, id, "Turma"); }
    public List<Turma> turmas() { return List.copyOf(turmas.values()); }



    private final Map<Integer, Matricula> matriculas = new LinkedHashMap<>();
    private int proximaMatricula = 1;

    public Matricula matricular(int alunoId, int planoId, int turmaId, LocalDate inicio) {
        if (inicio == null || inicio.getYear() < 1900 || inicio.getYear() > 9990) {
            throw new IllegalArgumentException("Informe uma data entre os anos 1900 e 9990.");
        }
        Matricula nova = new Matricula(proximaMatricula, aluno(alunoId), plano(planoId), turma(turmaId), inicio);
        List<Matricula> existentes = matriculas.values().stream()
                .filter(m -> !m.isCancelada() && m.getTurma().getId() == turmaId).toList();
        for (Matricula m : existentes) {
            if (m.getAluno().getId() == alunoId && sobrepoe(m, nova)) {
                throw new IllegalArgumentException("O aluno já possui matrícula nessa turma nesse período.");
            }
        }
        // A ocupação só aumenta no início de uma matrícula. Conferir essas datas
        // garante capacidade inclusive em reservas futuras com vigências diferentes.
        Set<LocalDate> datas = new HashSet<>();
        datas.add(inicio);
        existentes.stream().map(Matricula::getInicio)
                .filter(d -> !d.isBefore(inicio) && !d.isAfter(nova.getFim())).forEach(datas::add);
        for (LocalDate data : datas) {
            long ocupacao = existentes.stream().filter(m -> m.ativaEm(data)).count();
            if (ocupacao >= nova.getTurma().getCapacidade()) {
                throw new IllegalArgumentException("Turma sem vagas no período solicitado.");
            }
        }
        matriculas.put(proximaMatricula++, nova);
        return nova;
    }

    private boolean sobrepoe(Matricula a, Matricula b) {
        return !a.getFim().isBefore(b.getInicio()) && !b.getFim().isBefore(a.getInicio());
    }
    public Matricula matricula(int id) { return buscar(matriculas, id, "Matrícula"); }
    public List<Matricula> matriculas() { return List.copyOf(matriculas.values()); }
    public void cancelarMatricula(int id) {
        Matricula m = matricula(id);
        if (m.isCancelada()) throw new IllegalArgumentException("A matrícula já está cancelada.");
        m.cancelar();
    }



    public int vagas(int turmaId, LocalDate data) {
        Turma turma = turma(turmaId);
        long ocupadas = matriculas.values().stream()
                .filter(m -> m.getTurma().getId() == turmaId && m.ativaEm(data)).count();
        return turma.getCapacidade() - (int) ocupadas;
    }
    public List<Matricula> matriculasDoAluno(int alunoId) {
        aluno(alunoId);
        return matriculas.values().stream().filter(m -> m.getAluno().getId() == alunoId).toList();
    }
    public List<Aluno> alunosDaTurma(int turmaId, LocalDate data) {
        turma(turmaId);
        return matriculas.values().stream()
                .filter(m -> m.getTurma().getId() == turmaId && m.ativaEm(data))
                .map(Matricula::getAluno).distinct().toList();
    }
    public long alunosMatriculados(LocalDate data) {
        return matriculas.values().stream().filter(m -> m.ativaEm(data))
                .map(m -> m.getAluno().getId()).distinct().count();
    }

}
