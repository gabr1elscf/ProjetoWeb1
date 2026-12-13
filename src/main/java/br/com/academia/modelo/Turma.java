package br.com.academia.modelo;

import java.io.Serializable;
import java.util.Objects;

public final class Turma implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int id;
    private final String nome;
    private final Modalidade modalidade;
    private final Instrutor instrutor;
    private final String horario;
    private final int capacidade;

    public Turma(int id, String nome, Modalidade modalidade, Instrutor instrutor,
                 String horario, int capacidade) {
        this.id = Validacao.positivo(id, "Código");
        this.nome = Validacao.texto(nome, "Nome da turma");
        this.modalidade = Objects.requireNonNull(modalidade, "Modalidade obrigatória.");
        this.instrutor = Objects.requireNonNull(instrutor, "Instrutor obrigatório.");
        this.horario = Validacao.texto(horario, "Horário");
        this.capacidade = Validacao.positivo(capacidade, "Capacidade");
    }

    public int getId() { return id; }
    public String getNome() { return nome; }
    public Modalidade getModalidade() { return modalidade; }
    public Instrutor getInstrutor() { return instrutor; }
    public String getHorario() { return horario; }
    public int getCapacidade() { return capacidade; }
    @Override
    public String toString() {
        return id + " - " + nome + " | " + modalidade.getNome() + " | Instrutor: "
                + instrutor.getNome() + " | " + horario + " | Capacidade: " + capacidade;
    }
}
