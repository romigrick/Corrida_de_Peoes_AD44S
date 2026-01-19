package cliente;

public class CorridaDePeoesCliente {

    public static void main(String[] args) {
        try {
            Cliente cliente = new Cliente();
            cliente.executar();
        } catch (Exception e) {
            System.err.println("Erro no cliente: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
