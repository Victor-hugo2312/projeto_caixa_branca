import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ExecutarTestes {

    public static void main(String[] args) throws IOException {
        Path estoquePath = Path.of("estoque.csv");
        Path movPath = Path.of("movimentacoes.txt");

        try {
            // CT-01: falha de leitura (arquivo inexistente)
            Files.deleteIfExists(estoquePath);
            EstoqueArquivo estoqueSemArquivo = new EstoqueArquivo();
            assertResultado("CT-01 (IOException leitura)", estoqueSemArquivo.consultarQuantidade("P01") == 0);

            // CT-02: arquivo vazio (0 iterações)
            Files.writeString(estoquePath, "");
            EstoqueArquivo estoqueVazio = new EstoqueArquivo();
            assertResultado("CT-02 (CSV vazio)", estoqueVazio.consultarQuantidade("P01") == 0);

            // CT-03 e CT-04: 1 iteração e múltiplas iterações
            Files.writeString(estoquePath, "P01;15\nP02;25\n");
            EstoqueArquivo estoque = new EstoqueArquivo();
            assertResultado("CT-03 (1a linha)", estoque.consultarQuantidade("P01") == 15);
            assertResultado("CT-04 (2a linha)", estoque.consultarQuantidade("P02") == 25);

            // CT-05: saldo insuficiente
            assertResultado("CT-05 (saldo insuficiente)", !estoque.registrarSaida("P01", 50));

            // CT-06: saída válida
            Files.deleteIfExists(movPath);
            assertResultado("CT-06 (saída válida)", estoque.registrarSaida("P01", 5));
            assertResultado("CT-06 (última movimentação)", "P01".equals(estoque.getUltimaMovimentacao()));

            // CT-07: força IOException na escrita criando diretório com o nome do arquivo
            Files.deleteIfExists(movPath);
            File bloqueioMov = movPath.toFile();
            boolean criouPasta = bloqueioMov.mkdirs();
            if (criouPasta) {
                assertResultado("CT-07 (IOException escrita)", !estoque.registrarSaida("P02", 5));
                assertResultado("CT-07 (estado preservado)", "P01".equals(estoque.getUltimaMovimentacao()));
                bloqueioMov.delete();
            }

            // CT-08: entrada nula ou vazia (valida correção da versão revisada)
            assertResultado("CT-08a (consulta código null)", estoque.consultarQuantidade(null) == 0);
            assertResultado("CT-08b (consulta código vazio)", estoque.consultarQuantidade("   ") == 0);
            assertResultado("CT-08c (saída código null)", !estoque.registrarSaida(null, 5));

            // CT-09: quantidade zero ou negativa (valida correção da versão revisada)
            assertResultado("CT-09a (saída quantidade 0)", !estoque.registrarSaida("P01", 0));
            assertResultado("CT-09b (saída quantidade negativa)", !estoque.registrarSaida("P01", -3));

            // CT-10: linha malformada no CSV sem separador (valida correção da versão
            // revisada)
            Files.writeString(estoquePath, "LINHA_INVALIDA\nP01;15\n");
            assertResultado("CT-10 (CSV linha malformada)", estoque.consultarQuantidade("P01") == 15);

            // CT-11: quantidade não numérica no CSV (valida correção da versão revisada)
            Files.writeString(estoquePath, "P01;ABC\n");
            assertResultado("CT-11 (CSV quantidade não numérica)", estoque.consultarQuantidade("P01") == 0);

            System.out.println("Execução concluída.");
        } finally {
            Files.deleteIfExists(estoquePath);
            Files.deleteIfExists(movPath);
        }
    }

    private static void assertResultado(String nomeTeste, boolean passou) {
        System.out.println((passou ? "[PASSOU] " : "[FALHOU] ") + nomeTeste);
    }
}