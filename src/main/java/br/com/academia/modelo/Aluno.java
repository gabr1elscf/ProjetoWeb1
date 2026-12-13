package br.com.academia.modelo;

public final class Aluno extends Pessoa {
    private static final long serialVersionUID = 1L;

    public Aluno(int id, String nome, String telefone) { super(id, nome, telefone); }
    public void editar(String nome, String telefone) { editarPessoa(nome, telefone); }
}
