package servidor;

import java.util.HashMap;
import java.util.Map;

public class Tabuleiro {

    private final int numeroDeCasas;
    private final Map<Integer, Integer> casasEspeciais;

    public Tabuleiro() {
        this.numeroDeCasas = 35;
        this.casasEspeciais = new HashMap<>();
        
        // Efeitos de avançar/voltar
        casasEspeciais.put(5, 5);
        casasEspeciais.put(12, 3);
        casasEspeciais.put(19, -5);
        casasEspeciais.put(26, 6);
        casasEspeciais.put(33, -3);
    }

    public int getNumeroDeCasas() {
        return numeroDeCasas;
    }

    public int getEfeitoCasaEspecial(int casa) {
        return casasEspeciais.getOrDefault(casa, 0);
    }
}
