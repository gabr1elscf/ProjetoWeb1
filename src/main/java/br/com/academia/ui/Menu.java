package br.com.academia.ui;

import br.com.academia.servico.Academia;
import br.com.academia.modelo.*;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class Menu {
    private final Academia academia;
    private final Entrada entrada;
    private final PrintStream saida;
    private final Map<Integer, Runnable> acoes = new LinkedHashMap<>();
    private final Map<Integer, String> titulos = new LinkedHashMap<>();

    public Menu(Academia academia, Entrada entrada, PrintStream saida) {
        this.academia = academia;
        this.entrada = entrada;
        this.saida = saida;
        registrar(1, "Alunos", this::menuAlunos);
        registrar(2, "Instrutores", this::menuInstrutores);
        registrar(3, "Planos", this::menuPlanos);
        registrar(4, "Modalidades", this::menuModalidades);
        registrar(5, "Turmas", this::menuTurmas);
        registrar(6, "Matrículas", this::menuMatriculas);
        registrar(7, "Consultas gerais", this::menuConsultas);
        // MENUS
    }

    private void registrar(int numero, String titulo, Runnable acao) {
        titulos.put(numero, titulo);
        acoes.put(numero, acao);
    }

    public void executar() {
        while (true) {
            saida.println("\n=== ACADEMIA ===");
            titulos.forEach((n, titulo) -> saida.println(n + " - " + titulo));
            saida.println("0 - Salvar e sair");
            try {
                int opcao = entrada.inteiro("Opção");
                if (opcao == 0) return;
                Runnable acao = acoes.get(opcao);
                if (acao == null) saida.println("Opção inválida.");
                else acao.run();
            } catch (IllegalArgumentException e) { saida.println("Atenção: " + e.getMessage()); }
        }
    }

    private void submenu(String titulo, String[] rotulos, Runnable... operacoes) {
        while (true) {
            saida.println("\n--- " + titulo + " ---");
            for (int i = 0; i < rotulos.length; i++) saida.println((i + 1) + " - " + rotulos[i]);
            saida.println("0 - Voltar");
            try {
                int opcao = entrada.inteiro("Opção");
                if (opcao == 0) return;
                if (opcao < 1 || opcao > operacoes.length) saida.println("Opção inválida.");
                else operacoes[opcao - 1].run();
            } catch (IllegalArgumentException e) { saida.println("Atenção: " + e.getMessage()); }
        }
    }

    private void listar(Collection<?> registros) {
        if (registros.isEmpty()) saida.println("Nenhum registro encontrado.");
        else registros.forEach(saida::println);
    }


    private void menuAlunos() {
        submenu("Alunos", new String[]{"Cadastrar", "Listar", "Consultar por código", "Editar", "Excluir"},
            () -> { Aluno a = academia.cadastrarAluno(entrada.obrigatorio("Nome"), entrada.obrigatorio("Telefone"));
                    saida.println("Aluno cadastrado: " + a); },
            () -> listar(academia.alunos()),
            () -> saida.println(academia.aluno(entrada.inteiro("Código do aluno"))),
            () -> { int id = entrada.inteiro("Código do aluno");
                    saida.println(academia.aluno(id));
                    academia.editarAluno(id, entrada.obrigatorio("Novo nome"), entrada.obrigatorio("Novo telefone"));
                    saida.println("Aluno atualizado."); },
            () -> { int id = entrada.inteiro("Código do aluno");
                    saida.println(academia.aluno(id));
                    if (entrada.confirmar("Excluir este aluno?")) { academia.excluirAluno(id); saida.println("Aluno excluído."); } });
    }



    private void menuInstrutores() {
        submenu("Instrutores", new String[]{"Cadastrar", "Listar", "Consultar por código", "Editar", "Excluir"},
            () -> { Instrutor i = academia.cadastrarInstrutor(entrada.obrigatorio("Nome"), entrada.obrigatorio("Telefone"),
                    entrada.obrigatorio("Especialidade")); saida.println("Instrutor cadastrado: " + i); },
            () -> listar(academia.instrutores()),
            () -> saida.println(academia.instrutor(entrada.inteiro("Código do instrutor"))),
            () -> { int id = entrada.inteiro("Código do instrutor"); saida.println(academia.instrutor(id));
                    academia.editarInstrutor(id, entrada.obrigatorio("Novo nome"), entrada.obrigatorio("Novo telefone"),
                        entrada.obrigatorio("Nova especialidade")); saida.println("Instrutor atualizado."); },
            () -> { int id = entrada.inteiro("Código do instrutor"); saida.println(academia.instrutor(id));
                    if (entrada.confirmar("Excluir este instrutor?")) { academia.excluirInstrutor(id); saida.println("Instrutor excluído."); } });
    }



    private void menuPlanos() {
        submenu("Planos", new String[]{"Cadastrar", "Listar", "Consultar por código"},
            () -> saida.println("Plano cadastrado: " + academia.cadastrarPlano(entrada.obrigatorio("Nome do plano"),
                    entrada.dinheiro("Valor total do plano em reais"), entrada.inteiro("Duração em meses (1 a 120)"))),
            () -> listar(academia.planos()),
            () -> saida.println(academia.plano(entrada.inteiro("Código do plano"))));
    }



    private void menuModalidades() {
        submenu("Modalidades", new String[]{"Cadastrar", "Listar"},
            () -> saida.println("Modalidade cadastrada: " + academia.cadastrarModalidade(
                    entrada.obrigatorio("Nome (ex.: Musculação, Funcional, Spinning)"))),
            () -> listar(academia.modalidades()));
    }



    private void menuTurmas() {
        submenu("Turmas", new String[]{"Cadastrar", "Listar com vagas hoje", "Consultar por código"},
            () -> {
                if (academia.modalidades().isEmpty() || academia.instrutores().isEmpty()) {
                    saida.println("Cadastre ao menos uma modalidade e um instrutor antes da turma."); return;
                }
                String nome = entrada.obrigatorio("Nome da turma");
                listar(academia.modalidades()); int modalidade = entrada.inteiro("Código da modalidade");
                listar(academia.instrutores()); int instrutor = entrada.inteiro("Código do instrutor");
                Turma turma = academia.cadastrarTurma(nome, modalidade, instrutor,
                        entrada.obrigatorio("Dias e horário (ex.: seg/qua 18h)"), entrada.inteiro("Capacidade"));
                saida.println("Turma cadastrada: " + turma);
            },
            () -> {
                if (academia.turmas().isEmpty()) saida.println("Nenhuma turma cadastrada.");
                for (Turma t : academia.turmas()) saida.println(t + " | Vagas hoje: " + academia.vagas(t.getId(), LocalDate.now()));
            },
            () -> saida.println(academia.turma(entrada.inteiro("Código da turma"))));
    }



    private void menuMatriculas() {
        submenu("Matrículas", new String[]{"Registrar", "Listar", "Consultar por código", "Cancelar"},
            () -> {
                if (academia.alunos().isEmpty() || academia.planos().isEmpty() || academia.turmas().isEmpty()) {
                    saida.println("Cadastre aluno, plano e turma antes da matrícula."); return;
                }
                listar(academia.alunos()); int aluno = entrada.inteiro("Código do aluno");
                listar(academia.planos()); int plano = entrada.inteiro("Código do plano");
                listar(academia.turmas()); int turma = entrada.inteiro("Código da turma");
                Matricula m = academia.matricular(aluno, plano, turma, entrada.data("Data de início"));
                saida.println("Matrícula registrada."); imprimirMatricula(m);
            },
            () -> imprimirMatriculas(academia.matriculas()),
            () -> imprimirMatricula(academia.matricula(entrada.inteiro("Código da matrícula"))),
            () -> { int id = entrada.inteiro("Código da matrícula"); imprimirMatricula(academia.matricula(id));
                if (entrada.confirmar("Cancelar esta matrícula e liberar a vaga?")) {
                    academia.cancelarMatricula(id); saida.println("Matrícula cancelada.");
                }
            });
    }

    private void imprimirMatriculas(List<Matricula> matriculas) {
        if (matriculas.isEmpty()) saida.println("Nenhuma matrícula encontrada.");
        else matriculas.forEach(this::imprimirMatricula);
    }

    private void imprimirMatricula(Matricula m) {
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/uuuu");
        saida.println(m.getId() + " - Aluno: " + m.getAluno().getNome() + " | Plano: " + m.getPlano().getNome()
                + " | Turma: " + m.getTurma().getNome() + " | " + m.getInicio().format(formato) + " a "
                + m.getFim().format(formato) + " | Valor total: R$ " + m.getValorContratado().toPlainString().replace('.', ',')
                + " | " + m.situacao(LocalDate.now()));
    }



    private void menuConsultas() {
        submenu("Consultas", new String[]{"Resumo da academia", "Matrículas de um aluno", "Alunos de uma turma por data", "Vagas por data"},
            () -> {
                saida.println("Alunos cadastrados: " + academia.alunos().size());
                saida.println("Instrutores: " + academia.instrutores().size());
                saida.println("Planos: " + academia.planos().size());
                saida.println("Modalidades: " + academia.modalidades().size());
                saida.println("Turmas: " + academia.turmas().size());
                saida.println("Matrículas no histórico: " + academia.matriculas().size());
                saida.println("Alunos com matrícula ativa hoje: " + academia.alunosMatriculados(LocalDate.now()));
            },
            () -> { listar(academia.alunos()); imprimirMatriculas(academia.matriculasDoAluno(entrada.inteiro("Código do aluno"))); },
            () -> { listar(academia.turmas()); int id = entrada.inteiro("Código da turma");
                listar(academia.alunosDaTurma(id, entrada.data("Data da consulta"))); },
            () -> { listar(academia.turmas()); int id = entrada.inteiro("Código da turma");
                saida.println("Vagas disponíveis: " + academia.vagas(id, entrada.data("Data da consulta"))); });
    }

}
