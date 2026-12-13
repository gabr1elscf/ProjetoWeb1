package br.com.academia.modelo;

public final class Instrutor extends Pessoa {
    private static final long serialVersionUID = 1L;
    private String especialidade;

    public Instrutor(int id, String nome, String telefone, String especialidade) {
        super(id, nome, telefone);
        this.especialidade = Validacao.texto(especialidade, "Especialidade");
    }

    public void editar(String nome, String telefone, String especialidade) {
        String novaEspecialidade = Validacao.texto(especialidade, "Especialidade");
        editarPessoa(nome, telefone);
        this.especialidade = novaEspecialidade;
    }

    public String getEspecialidade() { return especialidade; }

    @Override
    public String toString() { return super.toString() + " | Especialidade: " + especialidade; }
}
