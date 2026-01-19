package servidor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class EstadoJogo {

    public enum Status {
        AGUARDANDO_JOGADORES,
        EM_ANDAMENTO,
        FINALIZADO
    }

    private final Tabuleiro tabuleiro;
    private final List<Jogador> jogadores;
    private int jogadorDaVezIndex;
    private Status status;

    public EstadoJogo() {
        this.tabuleiro = new Tabuleiro();
        this.jogadores = Collections.synchronizedList(new ArrayList<>());
        this.jogadorDaVezIndex = 0;
        this.status = Status.AGUARDANDO_JOGADORES;
    }

    public synchronized void adicionarJogador(Jogador jogador) {
        if (status == Status.AGUARDANDO_JOGADORES) {
            jogadores.add(jogador);
        }
    }
    
    public synchronized void removerJogador(Jogador jogador) {
        jogadores.remove(jogador);
    }

    public synchronized List<Jogador> getJogadores() {
        return new ArrayList<>(jogadores);
    }

    public synchronized Jogador getJogadorPorNome(String nome) {
        for (Jogador jogador : jogadores) {
            if (jogador.getNome().equals(nome)) {
                return jogador;
            }
        }
        return null;
    }

    public Tabuleiro getTabuleiro() {
        return tabuleiro;
    }

    public synchronized Jogador getJogadorDaVez() {
        if (jogadores.isEmpty() || jogadorDaVezIndex >= jogadores.size()) {
            return null;
        }
        return jogadores.get(jogadorDaVezIndex);
    }

    public synchronized void proximoJogador() {
        if (!jogadores.isEmpty()) {
            jogadorDaVezIndex = (jogadorDaVezIndex + 1) % jogadores.size();
        }
    }

    public synchronized Status getStatus() {
        return status;
    }

    public synchronized void setStatus(Status status) {
        this.status = status;
    }
    
    public synchronized String getJogadoresComoString() {
        return jogadores.stream()
                .map(j -> j.getNome() + ":" + j.getCor() + ":" + j.getPosicao())
                .collect(Collectors.joining(";"));
    }

    /**
     * Reinicia o estado do jogo para uma nova partida.
     */
    public synchronized void reiniciar() {
        for (Jogador jogador : jogadores) {
            jogador.setPosicao(0);
        }
        this.jogadorDaVezIndex = 0;
        this.status = Status.EM_ANDAMENTO;
        System.out.println("O jogo foi reiniciado.");
    }
}
