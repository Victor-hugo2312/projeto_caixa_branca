import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Objects;

/**
 * Gerencia consultas de saldo em arquivo CSV e registros de saída de estoque.
 */
public class EstoqueArquivo {

    private static final String ARQUIVO_ESTOQUE = "estoque.csv";
    private static final String ARQUIVO_MOVIMENTACOES = "movimentacoes.txt";
    private static final String SEPARADOR = ";";

    private String ultimaMovimentacao;

    /**
     * Consulta a quantidade disponível de um item no arquivo de estoque.
     *
     * @param codigo código do produto a ser consultado
     * @return quantidade disponível encontrada ou {@code 0} em caso de não
     *         localização ou falha
     */
    public int consultarQuantidade(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return 0;
        }

        int quantidade = 0;

        try (BufferedReader leitor = new BufferedReader(new FileReader(ARQUIVO_ESTOQUE))) {
            String linha;
            while ((linha = leitor.readLine()) != null) {
                if (linha.isBlank()) {
                    continue;
                }

                String[] colunas = linha.split(SEPARADOR);
                if (colunas.length < 2) {
                    System.err.println("Linha inválida ignorada em " + ARQUIVO_ESTOQUE + ": " + linha);
                    continue;
                }

                if (Objects.equals(codigo.trim(), colunas[0].trim())) {
                    try {
                        quantidade = Integer.parseInt(colunas[1].trim());
                    } catch (NumberFormatException e) {
                        System.err.println("Quantidade inválida para o código " + codigo + ": " + e.getMessage());
                        quantidade = 0;
                    }
                    break;
                }
            }
        } catch (IOException e) {
            System.err.println("Erro ao ler " + ARQUIVO_ESTOQUE + ": " + e.getMessage());
        }

        return quantidade;
    }

    /**
     * Registra a saída de uma quantidade de um item caso haja saldo suficiente.
     *
     * @param codigo     código do produto
     * @param quantidade quantidade a ser retirada (deve ser maior que zero)
     * @return {@code true} se a saída foi gravada com sucesso, {@code false} caso
     *         contrário
     */
    public boolean registrarSaida(String codigo, int quantidade) {
        if (codigo == null || codigo.isBlank() || quantidade <= 0) {
            return false;
        }

        int disponivel = consultarQuantidade(codigo);
        if (quantidade <= disponivel) {
            try (FileWriter escrita = new FileWriter(ARQUIVO_MOVIMENTACOES, true)) {
                escrita.write(codigo + SEPARADOR + quantidade + System.lineSeparator());
                ultimaMovimentacao = codigo;
                return true;
            } catch (IOException e) {
                System.err.println("Erro ao gravar saída em " + ARQUIVO_MOVIMENTACOES + ": " + e.getMessage());
            }
        }

        return false;
    }

    /**
     * Retorna o código do último item movimentado com sucesso.
     *
     * @return código da última movimentação ou {@code null} se nenhuma ocorreu
     */
    public String getUltimaMovimentacao() {
        return ultimaMovimentacao;
    }
}