package servidor;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class Servidor {

    private static final int PORTA = 12345;
    private static final int PORTA_WEB_SOCKET = 8080;
    private static final int MIN_JOGADORES = 2;
    private static final int MAX_JOGADORES = 4;
    private static final String[] CORES = {"VERMELHO", "AZUL", "VERDE", "AMARELO"};
    // Lista sincronizada para segurança em ambiente com threads
    private List<GerenciadorDeClientes> clientes = Collections.synchronizedList(new ArrayList<>());
    private EstadoJogo estadoJogo;
    private WebSocketServidor webSocketServidor;

    public void iniciar() {
        estadoJogo = new EstadoJogo();
        
        iniciarServidorWebSocket();
        // Inicia o servidor WebSocket para a interface web
        webSocketServidor.setServidorPrincipal(this);

        System.out.println("Servidor de Jogo iniciado na porta " + PORTA);

        try (ServerSocket serverSocket = new ServerSocket(PORTA)) {
            // Loop para aceitar jogadores até o máximo
            while (clientes.size() < MAX_JOGADORES) {
                System.out.println("Aguardando conexão de um novo jogador...");
                Socket socketCliente = serverSocket.accept();
                
                GerenciadorDeClientes gerenciadorCliente = new GerenciadorDeClientes(socketCliente, this, estadoJogo);
                clientes.add(gerenciadorCliente);
                new Thread(gerenciadorCliente).start();
                System.out.println("Jogador conectado: " + socketCliente.getInetAddress().getHostAddress() + ". Total de jogadores: " + clientes.size());

            }
            System.out.println("Número máximo de jogadores atingido. Novas conexões não serão aceitas.");
            
        } catch (IOException e) {
            System.err.println("Erro no servidor: " + e.getMessage());
        }
    }

    private void iniciarServidorWebSocket() {
        webSocketServidor = new WebSocketServidor(new InetSocketAddress("0.0.0.0", PORTA_WEB_SOCKET));
        // Fornece o estado de jogo compartilhado para o servidor web
        webSocketServidor.setServidorPrincipal(this);
        webSocketServidor.setEstadoJogo(estadoJogo); 
        webSocketServidor.start();
        System.out.println("Servidor WebSocket iniciado na porta " + PORTA_WEB_SOCKET + " para visualização.");
    }

    private void iniciarJogo() {
        estadoJogo.setStatus(EstadoJogo.Status.EM_ANDAMENTO);
        System.out.println("O jogo vai começar!");
        // Envia a configuração do tabuleiro para a interface web
        transmitirParaTodos("CONFIGURACAO_JOGO;" + estadoJogo.getTabuleiro().getNumeroDeCasas());
        // Notifica todos os jogadores que o jogo começou
        transmitirParaTodos("JOGO_INICIOU;" + estadoJogo.getJogadoresComoString());
        // Notifica o primeiro jogador que é a sua vez
        notificarProximoJogador();
    }

    public synchronized void rolarDado(Jogador jogador) {
        if (estadoJogo.getStatus() != EstadoJogo.Status.EM_ANDAMENTO) {
            // Opcional: enviar mensagem de erro se o jogo não começou
            return;
        }
        if (jogador == null || !estadoJogo.getJogadorDaVez().getId().equals(jogador.getId())) {
            // Opcional: enviar mensagem de erro se não for a vez do jogador
            return;
        }

        int valorDado = ThreadLocalRandom.current().nextInt(1, 7);
        jogador.avancar(valorDado);
        transmitirParaTodos("INFO;" + jogador.getNome() + " rolou um " + valorDado + " e foi para a casa " + jogador.getPosicao());

        // Verifica casa especial
        int efeito = estadoJogo.getTabuleiro().getEfeitoCasaEspecial(jogador.getPosicao());
        if (efeito != 0) {
            jogador.avancar(efeito);
            String tipoEfeito = efeito > 0 ? "avançou" : "voltou";
            transmitirParaTodos("INFO;" + jogador.getNome() + " caiu em uma casa especial e " + tipoEfeito + " para a casa " + jogador.getPosicao());
        }

        // Verifica se ganhou
        if (jogador.getPosicao() >= estadoJogo.getTabuleiro().getNumeroDeCasas()) {
            estadoJogo.setStatus(EstadoJogo.Status.FINALIZADO);
            transmitirParaTodos("FIM_DE_JOGO;" + jogador.getNome() + " venceu o jogo!");
        } else {
            // Passa a vez
            estadoJogo.proximoJogador();
            transmitirParaTodos("ATUALIZACAO_JOGO;" + estadoJogo.getJogadoresComoString());
            notificarProximoJogador();
        }
    }

    public synchronized Jogador registrarJogador(String nome) {
        if (estadoJogo.getJogadores().size() >= MAX_JOGADORES) {
            return null; // Jogo cheio
        }

        String id = UUID.randomUUID().toString();
        // A atribuição da cor agora é segura
        String cor = CORES[estadoJogo.getJogadores().size()];
        Jogador novoJogador = new Jogador(id, nome, cor);
        estadoJogo.adicionarJogador(novoJogador);

        System.out.println("Jogador " + nome + " (" + cor + ") registrado.");

        // Informa a todos sobre o novo jogador
        transmitirParaTodos("ATUALIZACAO_JOGO;" + estadoJogo.getJogadoresComoString());

        // Inicia o jogo se o número mínimo de jogadores for atingido
        if (estadoJogo.getJogadores().size() >= MIN_JOGADORES && estadoJogo.getStatus() == EstadoJogo.Status.AGUARDANDO_JOGADORES) {
            iniciarJogo();
        }
        return novoJogador;
    }

    
    public void transmitirParaTodos(String mensagem) {
        synchronized (clientes) {
            for (GerenciadorDeClientes cliente : clientes) {
                cliente.enviarMensagem(mensagem);
            }
        }
        // Transmite também para os clientes da interface web
        if (webSocketServidor != null) {
            webSocketServidor.broadcast(mensagem);
        }
    }

    public void notificarProximoJogador() {
        Jogador proximoJogador = estadoJogo.getJogadorDaVez();
        if (proximoJogador != null) {
            GerenciadorDeClientes gerenciador = encontrarGerenciador(proximoJogador);
            if (gerenciador != null) {
                gerenciador.enviarMensagem("SUA_VEZ");
                transmitirParaTodos("INFO;É a vez de " + proximoJogador.getNome());
            }
        }
    }
    
    private GerenciadorDeClientes encontrarGerenciador(Jogador jogador) {
        synchronized (clientes) {
            for (GerenciadorDeClientes cliente : clientes) {
                if (cliente.getJogador() != null && cliente.getJogador().getId().equals(jogador.getId())) {
                    return cliente;
                }
            }
        }
        return null;
    }

    public List<GerenciadorDeClientes> getClientes() {
        return clientes;
    }

    public void removerCliente(GerenciadorDeClientes gerenciador) {
        clientes.remove(gerenciador);
        if (gerenciador.getJogador() != null) {
            estadoJogo.removerJogador(gerenciador.getJogador());
            System.out.println("Jogador " + gerenciador.getJogador().getNome() + " desconectado.");
            transmitirParaTodos("INFO;Jogador " + gerenciador.getJogador().getNome() + " saiu do jogo.");
            transmitirParaTodos("ATUALIZACAO_JOGO;" + estadoJogo.getJogadoresComoString());
        }
    }

    public static void main(String[] args) {
        Servidor servidor = new Servidor();
        servidor.iniciar();
    }
}