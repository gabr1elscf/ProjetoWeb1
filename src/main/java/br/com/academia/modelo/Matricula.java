package br.com.academia.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public final class Matricula implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int id;
    private final Aluno aluno;
    private final Plano plano;
    private final Turma turma;
    private final LocalDate inicio;
    private final LocalDate fim;
    private final BigDecimal valorContratado;
    private boolean cancelada;

    public Matricula(int id, Aluno aluno, Plano plano, Turma turma, LocalDate inicio) {
        this.id = Validacao.positivo(id, "Código");
        this.aluno = Objects.requireNonNull(aluno);
        this.plano = Objects.requireNonNull(plano);
        this.turma = Objects.requireNonNull(turma);
        this.inicio = Objects.requireNonNull(inicio);
        this.fim = inicio.plusMonths(plano.getDuracaoMeses()).minusDays(1);
        this.valorContratado = plano.getValor();
    }

    public int getId() { return id; }
    public Aluno getAluno() { return aluno; }
    public Plano getPlano() { return plano; }
    public Turma getTurma() { return turma; }
    public LocalDate getInicio() { return inicio; }
    public LocalDate getFim() { return fim; }
    public BigDecimal getValorContratado() { return valorContratado; }
    public boolean isCancelada() { return cancelada; }
    public void cancelar() { cancelada = true; }
    public boolean ativaEm(LocalDate data) {
        return !cancelada && !data.isBefore(inicio) && !data.isAfter(fim);
    }
    public String situacao(LocalDate data) {
        if (cancelada) return "Cancelada";
        if (data.isBefore(inicio)) return "Agendada";
        return ativaEm(data) ? "Ativa" : "Encerrada";
    }
}
