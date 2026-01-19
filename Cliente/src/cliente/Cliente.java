package cliente;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.Scanner;

public class Cliente {

    private static final String HOST = "192.168.10.100";
    private static final int PORTA = 12345;
    private volatile boolean jogoAtivo = true;

    public void executar() throws IOException {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Digite seu nome para entrar no jogo: ");
        String nomeJogador = scanner.nextLine();

        Socket socket;
        try {
            socket = new Socket(HOST, PORTA);
            System.out.println("Conectado ao servidor. Aguardando início do jogo...");
        } catch (IOException e) {
            System.err.println("Não foi possível conectar ao servidor em " + HOST + ":" + PORTA + ". Verifique se o servidor está no ar e o IP está correto.");
            return; // Encerra a execução se não conseguir conectar
        }

        DataInputStream in = new DataInputStream(socket.getInputStream());
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());

        // Envia a mensagem de registro
        out.writeUTF("REGISTRAR:" + nomeJogador);

        // Thread para ouvir mensagens do servidor
        Thread ouvinte = new Thread(() -> {
            try {
                while (jogoAtivo) {
                    String mensagemDoServidor = in.readUTF();
                    processarMensagemServidor(mensagemDoServidor);
                }
            } catch (IOException e) {
                if (jogoAtivo) {
                    System.out.println("Erro de comunicação ou servidor desconectado.");
                }
            } finally {
                jogoAtivo = false;
            }
        });
        ouvinte.start();

        // Loop principal para enviar comandos para o servidor
        System.out.println("Digite 'rolar' para jogar na sua vez, ou 'sair' para fechar.");
        while (jogoAtivo) {
            String linha = scanner.nextLine();
            if ("rolar".equalsIgnoreCase(linha)) {
                out.writeUTF("ROLAR_DADO");
            } else if ("sair".equalsIgnoreCase(linha)) {
                jogoAtivo = false;
            }
        }

        // Fecha a conexão
        System.out.println("Fechando conexão...");
        scanner.close();
        socket.close();
        ouvinte.interrupt();
    }

    private void processarMensagemServidor(String mensagem) {
        String[] partes = mensagem.split(";", 2);
        String comando = partes[0];

        switch (comando) {
            case "BEM_VINDO":
                System.out.println("Você foi registrado no jogo com a cor " + partes[1].split(";")[1]);
                break;
            case "JOGO_INICIOU":
                System.out.println("\nO JOGO COMEÇOU!");
                // Intencionalmente deixado para ser tratado por ATUALIZACAO_JOGO
                break;
            case "ATUALIZACAO_JOGO":
                System.out.println("\n--- Estado Atual do Tabuleiro ---");
                String[] jogadores = partes[1].split(";");
                for (String jogadorInfo : jogadores) {
                    String[] info = jogadorInfo.split(":");
                    System.out.printf("Jogador: %s (%s) - Casa: %s\n", info[0], info[1], info[2]);
                }
                System.out.println("---------------------------------\n");
                break;
            case "SUA_VEZ":
                System.out.println(">>> É a sua vez! Digite 'rolar' para jogar. <<<");
                break;
            case "FIM_DE_JOGO":
                System.out.println("\n!!!!!!!! FIM DE JOGO !!!!!!!");
                System.out.println(partes[1]);
                System.out.println("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!\n");
                jogoAtivo = false;
                break;
            case "INFO":
                System.out.println("[INFO] " + partes[1]);
                break;
            default:
                System.out.println("Servidor: " + mensagem);
                break;
        }
    }
}