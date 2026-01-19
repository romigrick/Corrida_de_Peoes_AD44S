package servidor;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.UUID;

public class GerenciadorDeClientes implements Runnable {

    private final Socket socket;
    private final Servidor servidor;
    private final EstadoJogo estadoJogo;
    private DataInputStream in;
    private DataOutputStream out;
    
    private Jogador jogador;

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
                this.jogador = servidor.registrarJogador(registroMsg.split(":")[1]);
                if (this.jogador == null) {
                    enviarMensagem("INFO;O jogo já está cheio.");
                    return; // Encerra se o jogo estiver cheio
                }
                enviarMensagem("BEM_VINDO;" + this.jogador.getId() + ";" + this.jogador.getCor());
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

    private void processarComando(String comando) {
        if (comando.equals("ROLAR_DADO")) {
            rolarDado();
        }
        // Outros comandos podem ser adicionados aqui
    }

    private synchronized void rolarDado() {
        if (!estadoJogo.getJogadorDaVez().getId().equals(this.jogador.getId())) {
            enviarMensagem("INFO;Não é a sua vez de jogar.");
            return;
        }
        servidor.rolarDado(this.jogador);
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