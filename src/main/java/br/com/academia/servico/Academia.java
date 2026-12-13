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
    public void excluirAluno(int id) { aluno(id); alunos.remove(id); }
}
