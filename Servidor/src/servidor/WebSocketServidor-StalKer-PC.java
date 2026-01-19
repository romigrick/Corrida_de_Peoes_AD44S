package servidor;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.java_websocket.WebSocket;
import org.java_websocket.WebSocketImpl;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

public class WebSocketServidor extends WebSocketServer {

    private EstadoJogo estadoJogo;
    private final Map<WebSocket, String> conexoes; // Apenas armazena a conexão
    private Servidor servidorPrincipal;

    public WebSocketServidor(InetSocketAddress endereco) {
        super(endereco);
        this.conexoes = Collections.synchronizedMap(new HashMap<>());
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("Nova conexão: " + conn.getRemoteSocketAddress());
        conexoes.put(conn, conn.getRemoteSocketAddress().toString());
        // Envia o estado atual do jogo para o novo espectador
        if (estadoJogo != null && estadoJogo.getStatus() != EstadoJogo.Status.AGUARDANDO_JOGADORES) {
            conn.send("CONFIGURACAO_JOGO;" + estadoJogo.getTabuleiro().getNumeroDeCasas());
            conn.send("ATUALIZACAO_JOGO;" + estadoJogo.getJogadoresComoString());
        } else {
            conn.send("INFO;Aguardando jogadores se conectarem via cliente...");
        }
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        System.out.println("Conexão web fechada: " + conn.getRemoteSocketAddress());
        conexoes.remove(conn);
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        // A interface web agora é somente para visualização.
        // Nenhuma mensagem do cliente web será processada.
        System.out.println("Mensagem recebida da interface web (ignorada): " + message);
        conn.send("INFO;A interface web é apenas para visualização. Use o cliente de console para jogar.");
    }

    // Método para o Servidor principal injetar o estado do jogo e a si mesmo
    public void setEstadoJogo(EstadoJogo estadoJogo) {
        this.estadoJogo = estadoJogo;
    }

    public void setServidorPrincipal(Servidor servidor) {
        this.servidorPrincipal = servidor;
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        ex.printStackTrace();
    }

    @Override
    public void onStart() {
        System.out.println("Servidor WebSocket iniciado com sucesso na porta " + getPort());
    }
}