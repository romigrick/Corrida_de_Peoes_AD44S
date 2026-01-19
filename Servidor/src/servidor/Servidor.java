package servidor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Servidor {

    private static final int PORTA = 12345;
    private static final int MIN_JOGADORES = 2;
    private static final int MAX_JOGADORES = 4;
    // Lista sincronizada para segurança em ambiente com threads
    private List<GerenciadorDeClientes> clientes = Collections.synchronizedList(new ArrayList<>());
    private EstadoJogo estadoJogo;

    public void iniciar() {
        estadoJogo = new EstadoJogo();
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

                // Inicia o jogo se o número mínimo de jogadores for atingido
                if (clientes.size() >= MIN_JOGADORES && estadoJogo.getStatus() == EstadoJogo.Status.AGUARDANDO_JOGADORES) {
                    iniciarJogo();
                }
            }
            System.out.println("Número máximo de jogadores atingido. Novas conexões não serão aceitas.");
            
        } catch (IOException e) {
            System.err.println("Erro no servidor: " + e.getMessage());
        }
    }

    private void iniciarJogo() {
        estadoJogo.setStatus(EstadoJogo.Status.EM_ANDAMENTO);
        System.out.println("O jogo vai começar!");
        // Notifica todos os jogadores que o jogo começou
        transmitirParaTodos("JOGO_INICIOU;" + estadoJogo.getJogadoresComoString());
        // Notifica o primeiro jogador que é a sua vez
        notificarProximoJogador();
    }
    
    public void transmitirParaTodos(String mensagem) {
        synchronized (clientes) {
            for (GerenciadorDeClientes cliente : clientes) {
                cliente.enviarMensagem(mensagem);
            }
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