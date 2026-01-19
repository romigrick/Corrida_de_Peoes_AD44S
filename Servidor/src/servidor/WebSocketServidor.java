package servidor;

import java.net.InetSocketAddress;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

public class WebSocketServidor extends WebSocketServer {

    private static final int PORTA = 8080;
    private static final String[] CORES = {"VERMELHO", "AZUL", "VERDE", "AMARELO"};
    
    private final EstadoJogo estadoJogo;
    private final Map<WebSocket, Jogador> conexoes;

    public WebSocketServidor(InetSocketAddress endereco) {
        super(endereco);
        this.estadoJogo = new EstadoJogo();
        this.conexoes = Collections.synchronizedMap(new HashMap<>());
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("Nova conexão: " + conn.getRemoteSocketAddress());
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        Jogador jogador = conexoes.get(conn);
        if (jogador != null) {
            System.out.println("Jogador " + jogador.getNome() + " desconectado.");
            conexoes.remove(conn);
            estadoJogo.removerJogador(jogador);
            broadcast("INFO;Jogador " + jogador.getNome() + " saiu.");
            broadcast("ATUALIZACAO_JOGO;" + estadoJogo.getJogadoresComoString());
        }
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        System.out.println("Mensagem de " + conn.getRemoteSocketAddress() + ": " + message);
        String[] partes = message.split(":", 2);
        String comando = partes[0];

        switch(comando) {
            case "REGISTRAR":
                registrarJogador(conn, partes[1]);
                break;
            case "ROLAR_DADO":
                rolarDado(conn);
                break;
            case "REINICIAR_JOGO":
                reiniciarJogo();
                break;
        }
    }

    private void reiniciarJogo() {
        estadoJogo.reiniciar();
        broadcast("ATUALIZACAO_JOGO;" + estadoJogo.getJogadoresComoString());
        notificarProximoJogador();
    }

    private void registrarJogador(WebSocket conn, String nome) {
        String id = UUID.randomUUID().toString();
        String cor = CORES[conexoes.size()];
        Jogador jogador = new Jogador(id, nome, cor);
        
        estadoJogo.adicionarJogador(jogador);
        conexoes.put(conn, jogador);

        conn.send("BEM_VINDO;" + id + ";" + cor);
        System.out.println("Jogador " + nome + " (" + cor + ") registrado.");
        
        broadcast("ATUALIZACAO_JOGO;" + estadoJogo.getJogadoresComoString());

        if (estadoJogo.getJogadores().size() >= 2 && estadoJogo.getStatus() == EstadoJogo.Status.AGUARDANDO_JOGADORES) {
            iniciarJogo();
        }
    }

    private void iniciarJogo() {
        estadoJogo.setStatus(EstadoJogo.Status.EM_ANDAMENTO);
        broadcast("JOGO_INICIOU;" + estadoJogo.getJogadoresComoString());
        notificarProximoJogador();
    }

    private synchronized void rolarDado(WebSocket conn) {
        Jogador jogador = conexoes.get(conn);
        if (jogador == null || estadoJogo.getStatus() != EstadoJogo.Status.EM_ANDAMENTO) return;
        if (!estadoJogo.getJogadorDaVez().getId().equals(jogador.getId())) {
            conn.send("INFO;Não é a sua vez.");
            return;
        }

        int valorDado = ThreadLocalRandom.current().nextInt(1, 7);
        jogador.avancar(valorDado);
        broadcast("INFO;" + jogador.getNome() + " rolou " + valorDado + " e foi para a casa " + jogador.getPosicao());

        int efeito = estadoJogo.getTabuleiro().getEfeitoCasaEspecial(jogador.getPosicao());
        if (efeito != 0) {
            jogador.avancar(efeito);
            broadcast("INFO;" + jogador.getNome() + " caiu numa casa especial! Nova posição: " + jogador.getPosicao());
        }

        if (jogador.getPosicao() >= estadoJogo.getTabuleiro().getNumeroDeCasas()) {
            estadoJogo.setStatus(EstadoJogo.Status.FINALIZADO);
            broadcast("FIM_DE_JOGO;" + jogador.getNome());
        } else {
            estadoJogo.proximoJogador();
            broadcast("ATUALIZACAO_JOGO;" + estadoJogo.getJogadoresComoString());
            notificarProximoJogador();
        }
    }

    private void notificarProximoJogador() {
        Jogador proximo = estadoJogo.getJogadorDaVez();
        if (proximo == null) return;

        broadcast("INFO;É a vez de " + proximo.getNome());
        for (Map.Entry<WebSocket, Jogador> entry : conexoes.entrySet()) {
            if (entry.getValue().getId().equals(proximo.getId())) {
                entry.getKey().send("SUA_VEZ");
                break;
            }
        }
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        ex.printStackTrace();
    }

    @Override
    public void onStart() {
        System.out.println("Servidor WebSocket iniciado com sucesso na porta " + getPort());
    }

    public static void main(String[] args) {
        String host = "0.0.0.0";
        int porta = PORTA;
        WebSocketServidor servidor = new WebSocketServidor(new InetSocketAddress(host, porta));
        servidor.start();
    }
}