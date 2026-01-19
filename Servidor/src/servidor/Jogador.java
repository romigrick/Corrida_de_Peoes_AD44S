package servidor;

public class Jogador {

    private String id;
    private String nome;
    private String cor;
    private int posicao;

    public Jogador(String id, String nome, String cor) {
        this.id = id;
        this.nome = nome;
        this.cor = cor;
        this.posicao = 0; // Posição inicial
    }

    // Getters e Setters
    public String getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCor() {
        return cor;
    }

    public int getPosicao() {
        return posicao;
    }

    public void setPosicao(int posicao) {
        this.posicao = posicao;
    }
    
    public void avancar(int casas) {
        this.posicao += casas;
    }
}
