package servidor;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class GerenciadorDeClientes implements Runnable {

    private final Socket socket;
    private final Servidor servidor;
    private final EstadoJogo estadoJogo;
    private DataInputStream in;
    private DataOutputStream out;
    
    private Jogador jogador;
    private static final String[] CORES = {"VERMELHO", "AZUL", "VERDE", "AMARELO"};

    public GerenciadorDeClientes(Socket socket, Servidor servidor, EstadoJogo estadoJogo) {
        this.socket = socket;
        this.servidor = servidor;
        this.estadoJogo = estadoJogo;
    }

    @Override
    public void run() {
        try {
            in = new DataInputStream(socket.getInputStream());
            out = new DataOutputStream(socket.getOutputStream());

            // A primeira mensagem DEVE ser o registro
            String registroMsg = in.readUTF();
            if (registroMsg.startsWith("REGISTRAR:")) {
                registrarJogador(registroMsg.split(":")[1]);
            } else {
                // Se não se registrar, desconecta
                return; 
            }

            // Loop principal para processar comandos do jogo
            while (estadoJogo.getStatus() != EstadoJogo.Status.FINALIZADO) {
                String comando = in.readUTF();
                processarComando(comando);
            }

        } catch (IOException e) {
            // Silencioso, a desconexão será tratada no finally
        } finally {
            servidor.removerCliente(this);
            try {
                socket.close();
            } catch (IOException e) {
                // Ignorar
            }
        }
    }

    private void registrarJogador(String nome) {
        String id = UUID.randomUUID().toString();
        String cor = CORES[servidor.getClientes().size() - 1];
        this.jogador = new Jogador(id, nome, cor);
        estadoJogo.adicionarJogador(this.jogador);
        
        enviarMensagem("BEM_VINDO;" + id + ";" + cor);
        System.out.println("Jogador " + nome + " (" + cor + ") registrado.");
        
        // Informa a todos sobre o novo jogador
        servidor.transmitirParaTodos("ATUALIZACAO_JOGO;" + estadoJogo.getJogadoresComoString());
    }

    private void processarComando(String comando) {
        if (comando.equals("ROLAR_DADO")) {
            rolarDado();
        }
        // Outros comandos podem ser adicionados aqui
    }

    private synchronized void rolarDado() {
        if (estadoJogo.getStatus() != EstadoJogo.Status.EM_ANDAMENTO) {
            enviarMensagem("INFO;O jogo ainda não começou.");
            return;
        }
        if (!estadoJogo.getJogadorDaVez().getId().equals(this.jogador.getId())) {
            enviarMensagem("INFO;Não é a sua vez de jogar.");
            return;
        }

        int valorDado = ThreadLocalRandom.current().nextInt(1, 7);
        jogador.avancar(valorDado);
        servidor.transmitirParaTodos("INFO;" + jogador.getNome() + " rolou um " + valorDado + " e foi para a casa " + jogador.getPosicao());

        // Verifica casa especial
        int efeito = estadoJogo.getTabuleiro().getEfeitoCasaEspecial(jogador.getPosicao());
        if (efeito != 0) {
            jogador.avancar(efeito);
            String tipoEfeito = efeito > 0 ? "avançou" : "voltou";
            servidor.transmitirParaTodos("INFO;" + jogador.getNome() + " caiu em uma casa especial e " + tipoEfeito + " para a casa " + jogador.getPosicao());
        }

        // Verifica se ganhou
        if (jogador.getPosicao() >= estadoJogo.getTabuleiro().getNumeroDeCasas()) {
            estadoJogo.setStatus(EstadoJogo.Status.FINALIZADO);
            servidor.transmitirParaTodos("FIM_DE_JOGO;" + jogador.getNome() + " venceu o jogo!");
        } else {
            // Passa a vez
            estadoJogo.proximoJogador();
            servidor.transmitirParaTodos("ATUALIZACAO_JOGO;" + estadoJogo.getJogadoresComoString());
            servidor.notificarProximoJogador();
        }
    }

    public void enviarMensagem(String mensagem) {
        try {
            out.writeUTF(mensagem);
        } catch (IOException e) {
            System.err.println("Erro ao enviar mensagem para " + (jogador != null ? jogador.getNome() : "cliente desconectado") + ": " + e.getMessage());
        }
    }
    
    public Jogador getJogador() {
        return jogador;
    }
}