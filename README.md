# Relatório Técnico — Análise Estática, Teste de Caixa Branca e Refatoração

**Disciplina:** UX/UI e Testes de Software (AS406TSN1)  
**Aluno:** Victor Hugo de Almeida Barbosa  
**Cenário Analisado:** Cenário 2 — Controle de Estoque via Arquivo CSV (`EstoqueArquivo.java`)

---

## 1. Introdução, Contexto e Escopo da Análise

Este relatório apresenta a documentação técnica completa referente à aplicação de **análise estática (revisão de código)**, **modelagem estrutural por Grafo de Fluxo de Controle (CFG)**, **cálculo de complexidade ciclomática de McCabe**, **derivação de caminhos básicos independentes**, **execução de testes automatizados de caixa branca** e **refatoração defensiva** sobre a classe legada `EstoqueArquivo.java`.

O componente avaliado pertence ao módulo de persistência simples de controle de estoque em arquivos texto/CSV e expõe três métodos públicos:
1. `consultarQuantidade(String codigo)`: realiza a leitura sequencial do arquivo `estoque.csv` (estruturado no formato `codigo;quantidade`), localiza o registro correspondente ao código informado e retorna o saldo inteiro disponível (ou `0` caso não seja encontrado ou ocorra falha).
2. `registrarSaida(String codigo, int quantidade)`: verifica a disponibilidade do item invocando `consultarQuantidade(codigo)` e, caso `quantidade <= disponivel`, acrescenta um registro de movimentação no arquivo `movimentacoes.txt`, atualizando o estado interno `ultimaMovimentacao` e retornando `true`.
3. `getUltimaMovimentacao()`: método acessor (*getter*) que retorna o código do último produto movimentado com sucesso.

O objetivo da atividade é identificar defeitos estruturais, lógicos e de confiabilidade no código-base legado (`original/EstoqueArquivo.java`), cobrir integralmente seus caminhos de execução por meio de casos de teste estruturais e entregar uma versão refatorada (`revisado/EstoqueArquivo.java`) robusta, legível e livre das falhas diagnosticadas.

---

## 2. Estrutura do Repositório e Instruções de Execução

### 2.1. Organização dos Artefatos

```text
atividade-caixa-branca/
├── original/
│   └── EstoqueArquivo.java              # Código-base legado preservado sem alterações
├── revisado/
│   └── EstoqueArquivo.java              # Código refatorado com validações e fechamento de recursos
├── testes/
│   └── ExecutarTestes.java              # Suíte automatizada de testes de caixa branca e regressão
├── diagramas/
│   ├── cfg-consultarQuantidade.png      # Grafo de Fluxo de Controle do método consultarQuantidade
│   └── cfg-registrarSaida.png           # Grafo de Fluxo de Controle do método registrarSaida
├── evidencias/
│   ├── evidencia-execucao-testes.png    # Captura de tela da execução dos testes no terminal
│   └── execucao-testes.txt              # Saída completa da execução dos testes no terminal (UTF-8)
├── PLANO_DE_TESTE.xlsx                  # Planilha oficial com o checklist de revisão estática
└── README.md                            # Relatório técnico completo
```

### 2.2. Pré-requisitos e Comandos de Execução

* **Pré-requisito:** Java Development Kit (**JDK 11 ou superior**) com `javac` e `java` configurados no `PATH`.

Na raiz do projeto (`atividade-caixa-branca/`), execute no terminal (PowerShell):

```powershell
# 1. Criar diretório temporário de compilação
mkdir out

# 2. Compilar a classe revisada e a suíte de testes em UTF-8
javac -encoding UTF-8 -d out revisado/EstoqueArquivo.java testes/ExecutarTestes.java

# 3. Executar os casos de teste automatizados
java "-Dfile.encoding=UTF-8" -cp out ExecutarTestes

# 4. Remover os arquivos compilados após a verificação
Remove-Item -Recurse -Force out
```

---

## 3. Análise Estática do Código-Base (Etapa 1)

A inspeção estática foi conduzida linha a linha sobre `original/EstoqueArquivo.java` sem execução dinâmica, avaliando padrões de documentação, nomenclatura, gerenciamento de recursos externos, tratamento de exceções, validações de entrada e lógica de negócio. O checklist formal encontra-se registrado na aba **`CAIXA BRANCA (ESTÁTICO)`** do arquivo `PLANO_DE_TESTE.xlsx`.

### 3.1. Detalhamento Técnico das Ocorrências Identificadas

| ID | Localização (Método / Linhas) | Categoria | Severidade | Descrição Técnica da Ocorrência | Risco / Impacto Operacional | Correção Aplicada |
| :-: | :--- | :--- | :---: | :--- | :--- | :--- |
| **01** | `EstoqueArquivo.java` (linhas 6–46) | Documentação | **Baixa** | Ausência de comentários Javadoc na classe e nos métodos públicos (`consultarQuantidade`, `registrarSaida`, `getUltimaMovimentacao`). | Dificulta a manutenção e deixa ambíguo o contrato de retorno em caso de erro ou item inexistente. | Inclusão de Javadoc completo com descrição, `@param` e `@return` em toda a interface pública. |
| **02** | `consultarQuantidade` (linhas 13, 16) e `registrarSaida` (linhas 32, 33) | Nomenclatura e Constantes | **Baixa** | Caminhos de arquivos (`"estoque.csv"`, `"movimentacoes.txt"`), delimitador (`";"`) e quebra de linha (`"\n"`) definidos como literais *hardcoded*. | Acoplamento elevado, duplicação de strings mágicas e dependência de quebra de linha Unix (`\n`) em ambientes Windows. | Extração para constantes `private static final` (`ARQUIVO_ESTOQUE`, `ARQUIVO_MOVIMENTACOES`, `SEPARADOR`) e uso de `System.lineSeparator()`. |
| **03** | `consultarQuantidade` (linha 13) e `registrarSaida` (linha 32) | Gerenciamento de Recursos | **Alta** | Instanciação de `BufferedReader` e `FileWriter` dentro de blocos `try` convencionais sem chamada a `.close()` ou bloco `finally`. | Vazamento de descritores de arquivo (*resource leak*) no sistema operacional e risco de perda de dados retidos no buffer de saída do `FileWriter`. | Substituição por blocos `try-with-resources`, garantindo fechamento e `flush` automáticos mesmo sob exceção. |
| **04** | `consultarQuantidade` (linhas 22–24) e `registrarSaida` (linhas 36–38) | Tratamento de Exceções | **Alta** | Blocos `catch (IOException e)` completamente vazios (*exception swallowing*). | Falhas críticas (arquivo inexistente, permissão negada, disco cheio) são silenciadas; o sistema retorna `0` como se o produto estivesse sem estoque. | Registro explícito de mensagens diagnósticas em `System.err` preservando o comportamento de retorno seguro. |
| **05** | `consultarQuantidade` (linhas 16–18) | Tratamento de Exceções / Parsing | **Alta** | Uso direto de `linha.split(";")` seguido de acesso não verificado a `colunas[1]` e conversão sem tratamento via `Integer.parseInt(colunas[1])`. | Qualquer linha em branco ou malformada no CSV dispara `ArrayIndexOutOfBoundsException` ou `NumberFormatException` não tratada, interrompendo a aplicação abruptamente. | Ignorar linhas em branco (`linha.isBlank()`), verificar `colunas.length < 2`, aplicar `.trim()` e capturar `NumberFormatException`. |
| **06** | `consultarQuantidade` (linha 17) e `registrarSaida` (linhas 29–35) | Validação de Entrada e Lógica | **Alta** | Ausência de validação para `codigo == null` ou vazio, e ausência de validação para `quantidade <= 0` na condição `if (quantidade <= disponivel)`. | Chamadas como `registrarSaida(null, 0)` ou `registrarSaida("P01", -5)` passam na condição `<= disponivel` (quando `disponivel >= 0`), gravando registros corrompidos (`"null;0"` ou saídas negativas) e retornando `true`. | Adição de cláusulas de guarda rejeitando `codigo == null`, `codigo.isBlank()` e `quantidade <= 0` antes de qualquer operação de I/O. |

---

## 4. Modelagem Estrutural: Grafos de Fluxo de Controle (Etapa 2)

Os Grafos de Fluxo de Controle (CFGs) foram elaborados fielmente sobre o **código-base original** (`original/EstoqueArquivo.java`) para guiar a cobertura de comandos, ramos e caminhos básicos.

### 4.1. Convenções de Modelagem Adotadas

1. **Granularidade dos Nós:** comandos sequenciais contíguos sem desvios internos foram agrupados em um único nó de processamento; estruturas de decisão (`while`, `if`) e blocos de captura de exceção (`catch`) foram representados como nós independentes.
2. **Modelagem de Exceções (`IOException`):** desvios excepcionais relevantes foram modelados explicitamente como nós de tratamento (`Nó 7` em `consultarQuantidade` e `Nó 5` em `registrarSaida`). No método `consultarQuantidade`, a aresta excepcional `2 -> 7` consolida as falhas de I/O associadas à abertura e leitura do fluxo `BufferedReader`, mantendo o grafo planar e evitando arestas cruzadas redundantes.
3. **Fluxos de Saída (`break` e `return`):** o desvio incondicional `break` dentro do `if` verdadeiro foi explicitamente conectado ao nó de retorno (`6 -> 8`), e os retornos múltiplos de `registrarSaida` (`return true` e `return false`) convergem para um nó terminal único (`Nó 7: Fim`), garantindo que o grafo possua exatamente um ponto de entrada e um ponto de saída.

---

### 4.2. Grafo de Fluxo de Controle — `consultarQuantidade(String codigo)`

![CFG consultarQuantidade](diagramas/cfg-consultarQuantidade.png)

#### Mapeamento Completo de Nós e Arestas (`consultarQuantidade`)

| Nó | Tipo | Instrução / Estrutura Correspondente no Código Original | Arestas de Saída |
| :-: | :--- | :--- | :--- |
| **1** | Sequencial (Início) | `int quantidade = 0;` | `1 -> 2` |
| **2** | Processamento / I/O | `BufferedReader leitor = new BufferedReader(new FileReader("estoque.csv")); String linha;` | `2 -> 3` (`ok`), `2 -> 7` (`IOException`) |
| **3** | Decisão (`while`) | `while ((linha = leitor.readLine()) != null)` | `3 -> 4` (`linha != null`), `3 -> 8` (`linha == null`) |
| **4** | Sequencial | `String[] colunas = linha.split(";");` | `4 -> 5` |
| **5** | Decisão (`if`) | `if (colunas[0].equals(codigo))` | `5 -> 6` (`true`), `5 -> 3` (`false`) |
| **6** | Sequencial + Desvio | `quantidade = Integer.parseInt(colunas[1]); break;` | `6 -> 8` (`break`) |
| **7** | Tratamento (`catch`) | `catch (IOException e) { // Erro de leitura ignorado. }` | `7 -> 8` |
| **8** | Saída (Fim) | `return quantidade;` | — |

---

### 4.3. Grafo de Fluxo de Controle — `registrarSaida(String codigo, int quantidade)`

![CFG registrarSaida](diagramas/cfg-registrarSaida.png)

#### Mapeamento Completo de Nós e Arestas (`registrarSaida`)

| Nó | Tipo | Instrução / Estrutura Correspondente no Código Original | Arestas de Saída |
| :-: | :--- | :--- | :--- |
| **1** | Sequencial (Início) | `int disponivel = consultarQuantidade(codigo);` | `1 -> 2` |
| **2** | Decisão (`if`) | `if (quantidade <= disponivel)` | `2 -> 3` (`true`), `2 -> 6` (`false`) |
| **3** | Processamento / I/O | `FileWriter escrita = new FileWriter("movimentacoes.txt", true); escrita.write(...); ultimaMovimentacao = codigo;` | `3 -> 4` (`ok`), `3 -> 5` (`IOException`) |
| **4** | Retorno | `return true;` | `4 -> 7` |
| **5** | Tratamento (`catch`) | `catch (IOException e) { // Falha ignorada. }` | `5 -> 6` |
| **6** | Retorno | `return false;` | `6 -> 7` |
| **7** | Terminal (Fim) | Encerramento unificado do método | — |

---

## 5. Cálculo da Complexidade Ciclomática `V(G)`

A complexidade ciclomática `V(G)` define o limite superior do número de caminhos linearmente independentes que compõem o conjunto básico de testes de um módulo. Para validar rigorosamente os resultados, o cálculo foi realizado pelos **três métodos equivalentes** da teoria de grafos aplicada a testes estruturais:

1. **Fórmula da Teoria dos Grafos:** `V(G) = E - N + 2P` (onde `E` = número de arestas, `N` = número de nós e `P = 1` componente conectado).
2. **Contagem de Regiões Planares:** `V(G) = R` (número de áreas fechadas delimitadas pelas arestas somado à região externa infinita).
3. **Contagem de Nós Predicados (Decisões):** `V(G) = D + 1` (onde `D` = número de nós com grau de saída ≥ 2).

### 5.1. Demonstração Passo a Passo

* **Método 1 — `consultarQuantidade(String codigo)`:**
  * Contagem de elementos: `N = 8` nós (`1` a `8`), `E = 10` arestas (`1->2`, `2->3`, `2->7`, `3->4`, `3->8`, `4->5`, `5->3`, `5->6`, `6->8`, `7->8`), `P = 1`.
  * **Método 1 (Fórmula):** `V(G) = 10 - 8 + 2(1) = 2 + 2` = **4**.
  * **Método 2 (Regiões):** `R₁` (ciclo `3-4-5-3`), `R₂` (desvio `3-4-5-6-8-3`), `R₃` (desvio excepcional `2-3-8-7-2`) e `R₄` (região externa) → **4 regiões**.
  * **Método 3 (Nós de Decisão):** `D = 3` nós predicados (`Nó 2`, `Nó 3`, `Nó 5`) → `V(G) = 3 + 1` = **4**.

* **Método 2 — `registrarSaida(String codigo, int quantidade)`:**
  * Contagem de elementos: `N = 7` nós (`1` a `7`), `E = 8` arestas (`1->2`, `2->3`, `2->6`, `3->4`, `3->5`, `5->6`, `4->7`, `6->7`), `P = 1`.
  * **Método 1 (Fórmula):** `V(G) = 8 - 7 + 2(1) = 1 + 2` = **3**.
  * **Método 2 (Regiões):** `R₁` (desvio `2-3-5-6-2`), `R₂` (desvio `3-4-7-6-5-3`) e `R₃` (região externa) → **3 regiões**.
  * **Método 3 (Nós de Decisão):** `D = 2` nós predicados (`Nó 2`, `Nó 3`) → `V(G) = 2 + 1` = **3**.

| Método Analisado | Nós (`N`) | Arestas (`E`) | Componentes (`P`) | `V(G) = E - N + 2P` | Regiões (`R`) | Decisões (`D + 1`) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `consultarQuantidade` | 8 | 10 | 1 | **4** | 4 | 4 |
| `registrarSaida` | 7 | 8 | 1 | **3** | 3 | 3 |

---

## 6. Derivação dos Caminhos Básicos Independentes

Com base nos valores de `V(G)`, foram derivados os conjuntos mínimos de caminhos independentes necessários para atingir **100% de cobertura de comandos e de ramos/arestas**:

### 6.1. Conjunto Básico de `consultarQuantidade` (`V(G) = 4`)

1. **Caminho 1 (`1 -> 2 -> 7 -> 8`) — Falha de I/O na Leitura:**
   * *Condição:* falha ao abrir ou ler `estoque.csv` (`IOException` capturada no `Nó 7`).
   * *Arestas cobertas:* `(1,2)`, `(2,7)`, `(7,8)`.
2. **Caminho 2 (`1 -> 2 -> 3 -> 8`) — Laço com Zero Iterações (EOF Imediato):**
   * *Condição:* arquivo `estoque.csv` existe, mas está vazio (`readLine() == null` na primeira verificação do `Nó 3`).
   * *Arestas cobertas:* `(2,3)`, `(3,8)`.
3. **Caminho 3 (`1 -> 2 -> 3 -> 4 -> 5 -> 6 -> 8`) — Uma Iteração com Correspondência e `break`:**
   * *Condição:* arquivo contém registro na 1ª linha (`linha != null`) e `colunas[0].equals(codigo)` avalia como `true`, executando `parseInt` e `break`.
   * *Arestas cobertas:* `(3,4)`, `(4,5)`, `(5,6)`, `(6,8)`.
4. **Caminho 4 (`1 -> 2 -> 3 -> 4 -> 5 -> 3 -> 4 -> 5 -> 6 -> 8`) — Múltiplas Iterações (`if` falso seguido de nova leitura):**
   * *Condição:* na 1ª iteração `colunas[0].equals(codigo)` avalia como `false`, exercitando a aresta de retorno do laço `(5,3)` até localizar o item na 2ª linha ou atingir o fim do arquivo.
   * *Arestas cobertas:* `(5,3)` (completa 100% das 10 arestas do CFG).

### 6.2. Conjunto Básico de `registrarSaida` (`V(G) = 3`)

1. **Caminho 1 (`1 -> 2 -> 6 -> 7`) — Saldo Insuficiente (`if` falso):**
   * *Condição:* `quantidade <= disponivel` avalia como `false` no `Nó 2`, desviando diretamente para `return false` (`Nó 6`).
   * *Arestas cobertas:* `(1,2)`, `(2,6)`, `(6,7)`.
2. **Caminho 2 (`1 -> 2 -> 3 -> 4 -> 7`) — Saída Autorizada e Gravada com Sucesso (`if` verdadeiro, sem erro de I/O):**
   * *Condição:* `quantidade <= disponivel` avalia como `true` no `Nó 2` e `FileWriter` conclui a escrita sem lançar exceção, retornando `true` (`Nó 4`).
   * *Arestas cobertas:* `(2,3)`, `(3,4)`, `(4,7)`.
3. **Caminho 3 (`1 -> 2 -> 3 -> 5 -> 6 -> 7`) — Saída Autorizada com Falha de Gravação (`IOException`):**
   * *Condição:* `quantidade <= disponivel` avalia como `true`, porém ocorre `IOException` ao abrir/gravar em `movimentacoes.txt`, desviando para o `Nó 5` (`catch`) e retornando `false` (`Nó 6`).
   * *Arestas cobertas:* `(3,5)`, `(5,6)` (completa 100% das 8 arestas do CFG).

---

## 7. Matriz de Casos de Teste, Execução e Estratégias de Simulação

Além dos **7 casos de teste estruturais (`CT-01` a `CT-07`)** derivados diretamente dos caminhos básicos do código original, foram adicionados **4 casos de teste de regressão/robustez (`CT-08` a `CT-11`)** para comprovar empiricamente que as vulnerabilidades identificadas na Etapa 1 foram corrigidas na versão revisada.

### 7.1. Matriz Completa de Casos de Teste

| ID | Método Alvo | Caminho / Cenário Testado | Dados de Entrada | Pré-condição do Ambiente | Resultado Esperado | Resultado Observado | Status | Evidência |
| :-: | :--- | :--- | :--- | :--- | :--- | :--- | :-: | :--- |
| **CT-01** | `consultarQuantidade` | Caminho 1 (`1->2->7->8`): `IOException` na leitura | `codigo = "P01"` | Arquivo `estoque.csv` inexistente no diretório | Retornar `0` sem propagar exceção não tratada | Retornou `0` e registrou diagnóstico em `System.err` | **PASSOU** | `evidencias/execucao-testes.txt` |
| **CT-02** | `consultarQuantidade` | Caminho 2 (`1->2->3->8`): `while` com 0 iterações | `codigo = "P01"` | Arquivo `estoque.csv` existente, porém vazio (`0 bytes`) | Retornar `0` | Retornou `0` | **PASSOU** | `evidencias/execucao-testes.txt` |
| **CT-03** | `consultarQuantidade` | Caminho 3 (`1->2->3->4->5->6->8`): 1 iteração com `if` verdadeiro e `break` | `codigo = "P01"` | `estoque.csv` contendo `"P01;15\nP02;25\n"` | Retornar `15` e interromper o laço na 1ª linha | Retornou `15` | **PASSOU** | `evidencias/execucao-testes.txt` |
| **CT-04** | `consultarQuantidade` | Caminho 4 (`1->2->3->4->5->3->4->5->6->8`): múltiplas iterações | `codigo = "P02"` | `estoque.csv` contendo `"P01;15\nP02;25\n"` | Ignorar 1ª linha (`if` falso) e retornar `25` na 2ª linha | Retornou `25` | **PASSOU** | `evidencias/execucao-testes.txt` |
| **CT-05** | `registrarSaida` | Caminho 1 (`1->2->6->7`): `if` falso (`quantidade > disponivel`) | `codigo = "P01"`, `quantidade = 50` | `estoque.csv` com `"P01;15"` | Retornar `false` e não gravar movimentação | Retornou `false` | **PASSOU** | `evidencias/execucao-testes.txt` |
| **CT-06** | `registrarSaida` | Caminho 2 (`1->2->3->4->7`): `if` verdadeiro e gravação sem erro | `codigo = "P01"`, `quantidade = 5` | `estoque.csv` com `"P01;15"` e `movimentacoes.txt` gravável | Retornar `true`, gravar `"P01;5"` e atualizar `ultimaMovimentacao` para `"P01"` | Retornou `true` e `getUltimaMovimentacao()` retornou `"P01"` | **PASSOU** | `evidencias/execucao-testes.txt` |
| **CT-07** | `registrarSaida` | Caminho 3 (`1->2->3->5->6->7`): `if` verdadeiro com `IOException` na escrita | `codigo = "P02"`, `quantidade = 5` | `estoque.csv` com `"P02;25"` e diretório homônimo `movimentacoes.txt` bloqueando escrita | Retornar `false`, tratar `IOException` e manter `ultimaMovimentacao` anterior (`"P01"`) | Retornou `false`, logou erro em `System.err` e preservou `"P01"` | **PASSOU** | `evidencias/execucao-testes.txt` |
| **CT-08** | `consultarQuantidade` / `registrarSaida` | Regressão: parâmetro `codigo` nulo (`null`) ou em branco (`"   "`) | `codigo = null` e `codigo = "   "` | Qualquer estado de arquivo | Retornar `0` na consulta e `false` na saída, sem gravar `"null;..."` | Retornou `0` e `false` nas 3 verificações (`CT-08a`, `CT-08b`, `CT-08c`) | **PASSOU** | `evidencias/execucao-testes.txt` |
| **CT-09** | `registrarSaida` | Regressão: `quantidade` zero (`0`) ou negativa (`-3`) | `codigo = "P01"`, `quantidade = 0` e `-3` | `estoque.csv` com `"P01;15"` | Rejeitar valores não positivos e retornar `false` | Retornou `false` em ambos os casos (`CT-09a`, `CT-09b`) | **PASSOU** | `evidencias/execucao-testes.txt` |
| **CT-10** | `consultarQuantidade` | Regressão: linha malformada no CSV sem delimitador `;` | `codigo = "P01"` | `estoque.csv` com `"LINHA_INVALIDA\nP01;15\n"` | Ignorar linha malformada sem lançar `ArrayIndexOutOfBoundsException` e retornar `15` | Ignorou linha inválida com aviso e retornou `15` | **PASSOU** | `evidencias/execucao-testes.txt` |
| **CT-11** | `consultarQuantidade` | Regressão: campo de quantidade não numérico no CSV | `codigo = "P01"` | `estoque.csv` com `"P01;ABC\n"` | Capturar `NumberFormatException` sem quebrar a execução e retornar `0` | Capturou exceção, logou aviso e retornou `0` | **PASSOU** | `evidencias/execucao-testes.txt` |

### 7.2. Discussão sobre Condições Externas e Estratégias de Simulação (Etapa 2.6)

Caminhos estruturais vinculados a exceções de entrada/saída (`CT-01` e `CT-07`) não dependem exclusivamente dos valores passados nos parâmetros dos métodos, mas sim de **condições externas do ambiente de execução** (sistema de arquivos, permissões do sistema operacional, bloqueio de leitura/escrita ou indisponibilidade de disco).

Para tornar a suíte `ExecutarTestes.java` **determinística, portátil e reproduzível** sem exigir privilégios de administrador ou alterações manuais no sistema operacional durante a execução:
* No **`CT-01`**, o ambiente de teste assegura explicitamente a inexistência do arquivo (`Files.deleteIfExists(estoquePath)`) antes de invocar `consultarQuantidade("P01")`.
* No **`CT-07`**, cria-se temporariamente um **diretório** com o exato nome `movimentacoes.txt` (`mkdirs()`). Como o sistema operacional impede a abertura de um diretório como fluxo de gravação de arquivo (`FileWriter`), a JVM lança deterministicamente `IOException` ("Acesso negado" / "Is a directory"), exercitando o ramo excepcional `3 -> 5 -> 6 -> 7` e removendo o diretório logo após a asserção.

Em arquiteturas corporativas maiores, essa dependência física do sistema de arquivos pode ser eliminada aplicando o princípio de Inversão de Dependência (extraindo uma interface `ArmazenamentoEstoque`) para injetar **Test Doubles** (*Stubs* ou *Mocks* via frameworks como Mockito), simulando falhas de `IOException` diretamente em memória.

### 7.3. Evidências Visuais de Execução

Além do log completo registrado em [`evidencias/execucao-testes.txt`](evidencias/execucao-testes.txt), a captura abaixo comprova a compilação e a execução bem-sucedida dos 14 casos de teste automatizados no terminal:

![Evidência da execução dos testes no terminal](evidencias/evidencia-execucao-testes.png)

---

## 8. Refatoração e Comparação Técnica Antes vs. Depois (Etapa 3)

A classe `revisado/EstoqueArquivo.java` foi reestruturada mantendo **100% de compatibilidade de assinatura** com os métodos públicos originais (`consultarQuantidade`, `registrarSaida` e `getUltimaMovimentacao`), eliminando todas as vulnerabilidades detectadas na inspeção estática.

### 8.1. Quadro Comparativo

| Dimensão de Qualidade | Versão Original (`original/EstoqueArquivo.java`) | Versão Revisada (`revisado/EstoqueArquivo.java`) | Ganho Técnico Obtido |
| :--- | :--- | :--- | :--- |
| **Fechamento de Recursos** | `BufferedReader` e `FileWriter` nunca são fechados. | `try-with-resources` em todas as operações de I/O. | Elimina vazamento de descritores de arquivo e garante *flush* imediato dos dados gravados. |
| **Tratamento de Exceções** | Blocos `catch (IOException)` vazios; ausência de tratamento para `NumberFormatException` e `ArrayIndexOutOfBoundsException`. | Log diagnóstico em `System.err`, validação prévia de `colunas.length < 2` e bloco `try/catch` dedicado para `NumberFormatException`. | Evita falhas silenciosas e impede interrupção abrupta por linhas corrompidas no CSV. |
| **Programação Defensiva** | Aceita `codigo == null`, strings vazias e `quantidade <= 0`. | Validação antecipada (`codigo == null \|\| codigo.isBlank()` e `quantidade <= 0`) e sanitização com `.trim()`. | Impede gravação de movimentações inválidas (`"null;0"`, quantidades negativas) e falhas por espaços extras. |
| **Manutenibilidade e Padrões** | Sem Javadoc; literais mágicos (`"estoque.csv"`, `"movimentacoes.txt"`, `";"`, `"\n"`). | Javadoc completo; constantes `private static final` e `System.lineSeparator()`. | Melhora a legibilidade, facilita auditoria e garante portabilidade entre sistemas operacionais. |
| **Complexidade Ciclomática `V(G)`** | `consultarQuantidade`: **V(G) = 4**<br>`registrarSaida`: **V(G) = 3** | `consultarQuantidade`: **V(G) = 8** (9 considerando condições atômicas)<br>`registrarSaida`: **V(G) = 4** (6 considerando condições atômicas) | O aumento controlado de `V(G)` decorre exclusivamente da inclusão das cláusulas de guarda defensivas e validações de integridade do CSV, elevando substancialmente a confiabilidade do código. |

---

## 9. Limitações Conhecidas e Trabalhos Futuros

1. **Não atualização do saldo no CSV após saída:** mantendo rigorosamente o escopo funcional do código-base original, `registrarSaida` apenas valida o saldo e registra o log em `movimentacoes.txt`, sem subtrair a quantidade diretamente no arquivo `estoque.csv`. Em uma evolução funcional, recomenda-se implementar a atualização atômica do estoque.
2. **Configuração de caminhos via construtor:** os nomes dos arquivos estão centralizados em constantes internas (`ARQUIVO_ESTOQUE` e `ARQUIVO_MOVIMENTACOES`). Para permitir execução concorrente de testes em diretórios isolados, pode-se adicionar uma sobrecarga de construtor recebendo os caminhos via `Path`.
3. **Controle de concorrência:** não há mecanismo de bloqueio de arquivo (*file locking* via `FileChannel.lock()`) para cenários com múltiplas threads ou processos gravando simultaneamente.

---

## 10. Conclusão e Referências

A aplicação integrada da revisão estática e dos testes estruturais de caixa branca demonstrou que métricas simples de complexidade ciclomática (`V(G) = 4` e `V(G) = 3`) não garantem ausência de defeitos críticos quando há omissão de validações de entrada, vazamento de recursos externos e silenciamento de exceções. Por meio da modelagem por Grafos de Fluxo de Controle, foi possível derivar um conjunto completo de casos de teste com 100% de cobertura de ramos e validar a eficácia da refatoração defensiva aplicada.

### Referências Bibliográficas
* MCCABE, Thomas J. *A Complexity Measure*. IEEE Transactions on Software Engineering, v. SE-2, n. 4, p. 308–320, 1976.
* PRESSMAN, Roger S.; MAXIM, Bruce R. *Engenharia de Software: Uma Abordagem Profissional*. 8. ed. Porto Alegre: AMGH, 2016.
* SOMMERVILLE, Ian. *Engenharia de Software*. 10. ed. São Paulo: Pearson Prentice Hall, 2019.
* Material didático da disciplina *UX/UI e Testes de Software (AS406TSN1)* — Centro Universitário Facens.