# Estoque Fácil

Sistema de Gerenciamento de Estoque e Produtos em **Java 17**, com interface de terminal,
persistência local e relatórios CSV. Não utiliza bibliotecas externas, Maven ou banco de dados.

## Executar no Windows

Pré-requisitos: JDK 17 ou superior, com `java`, `javac` e `jar` no PATH, e PowerShell.

Na pasta do projeto:

```powershell
./run.ps1
```

O script compila antes de iniciar. Para escolher outros diretórios:

```powershell
./run.ps1 -Dados 'C:/meu-estoque/dados' -Relatorios 'C:/meu-estoque/relatorios'
```

Se a política local bloquear scripts, permita a execução apenas para esse processo,
depois de revisar os arquivos: `powershell -ExecutionPolicy Bypass -File ./run.ps1`.

## Funcionalidades

- Cadastro, edição, listagem e exclusão de categorias; nomes duplicados são bloqueados.
- Cadastro e edição de produtos com nome, categoria, preço e estoque mínimo.
- Consulta de produtos por nome ou código e filtro por categoria; a busca ignora acentos e caixa.
- Entradas e saídas com quantidade, motivo, data e saldo após a operação.
- Rejeição de quantidades inválidas, excesso do limite inteiro e saídas acima do saldo.
- Alertas quando o saldo é **menor ou igual** ao estoque mínimo, inclusive ao abrir o sistema.
- Histórico consultável por produto e período, com datas inclusivas e horário de São Paulo.
- Resumo de categorias, produtos, unidades, valor atual em estoque e movimentações.
- Relatórios CSV de produtos e movimentações, usando os mesmos filtros das consultas.
- Gravação automática após cada alteração confirmada.
- Consultas avançadas, indicadores de reposição e análise do capital em estoque.
- Filtros, ordenação, paginação e transformação de relatórios sem alterar os cadastros.
- Gravação de visualizações em CSV, JSON, Markdown, HTML, TSV e texto alinhado.

## Primeiro uso

1. Escolha **1** e cadastre uma categoria, por exemplo `Papelaria`.
2. Escolha **5** e cadastre `Caderno`, categoria `1`, preço `12,50` e mínimo `2`.
3. Escolha **9** para registrar uma entrada de `10` unidades, com motivo `Compra inicial`.
4. Escolha **10** para registrar uma saída de `8` unidades, com motivo `Venda`.
5. Consulte o produto na opção **7**; o saldo `2` gera alerta de estoque baixo.
6. Consulte as opções **12** e **13**, ou exporte os relatórios nas opções **14** e **15**.
7. Saia com **0** e abra novamente: os dados continuam disponíveis.

Produtos começam com saldo zero. Para ajustar o saldo, registre uma entrada ou saída com
o motivo apropriado. A edição do cadastro mantém o saldo e o histórico.
Uma categoria vinculada a produtos não pode ser excluída. Um produto só pode ser excluído
quando estiver sem saldo; suas movimentações permanecem no histórico, com o nome da época.
Os códigos excluídos não são reutilizados.

Preços aceitam ponto ou vírgula decimal, sem separador de milhar, com até duas casas decimais.
O maior preço permitido é `99999999999999,99`; zeros decimais redundantes são aceitos.
Quantidades são inteiras e positivas nas movimentações; o estoque mínimo pode ser zero.
Nomes e motivos têm entre 1 e 120 caracteres. Datas usam `AAAA-MM-DD`; filtros vazios
consideram todos os registros. Ao editar, informe novamente os campos solicitados.

## Dados e relatórios

Os dados ficam em `dados/estoque.dat`, em formato binário próprio e versionado. A aplicação
usa um arquivo de bloqueio para impedir que duas instâncias abram o mesmo diretório de dados.
Cada alteração grava um arquivo temporário e substitui o anterior de forma atômica.
Se a gravação falhar, o estado em memória não é confirmado. Dados inválidos impedem a
inicialização; o arquivo não é apagado ou reinicializado automaticamente.

Faça backup de `estoque.dat` com o sistema fechado. Para restaurar, feche o sistema e substitua
o arquivo pelo backup. O arquivo `estoque.lock` pode permanecer após sair; o bloqueio é do
sistema operacional e é liberado ao fechar o processo. O armazenamento suporta até 200 mil
registros por coleção e arquivo de até 64 MiB. É destinado a uso local e pequeno volume;
não possui autenticação, rede ou uso simultâneo entre usuários. Requer sistema de arquivos
com suporte à substituição atômica, como o NTFS local.

Os relatórios são criados em `relatorios/`, com nomes únicos para não sobrescrever exportações
anteriores. CSV usa UTF-8 com BOM, separador `;`, campos entre aspas e vírgula decimal.
Textos que começam com caracteres de fórmula recebem um apóstrofo de proteção para planilhas.
O valor do estoque corresponde ao preço atual de cadastro, não a uma apuração contábil de custo.

## Testes

```powershell
./test.ps1
```

A suíte não exige dependências. Usa diretórios temporários e verifica cadastros, saldo, alertas,
histórico, filtros, exclusões, reabertura, bloqueio entre instâncias, arquivos incompletos,
falhas de gravação, CSV e um fluxo completo pelo terminal. As falhas encerram o script com erro.

## Pacote executável

```powershell
./package.ps1
java '-Dfile.encoding=UTF-8' -jar build/estoque.jar
```

O empacotamento executa os testes antes de criar o JAR. O JAR também aceita os diretórios
de dados e relatórios como argumentos posicionais e funciona em outros sistemas com Java 17+.
Use `java -jar build/estoque.jar --help` para consultar a sintaxe.

## Organização

```text
src/main/java/br/com/estoque/
  Main.java           Inicialização e fechamento dos recursos
  modelo/             Registros imutáveis e validações dos campos
  persistencia/       Leitura, bloqueio e gravação atômica
  servico/            Regras de cadastro, estoque e consultas
  relatorio/          Exportação CSV
  ui/                 Menu e interação pelo terminal
src/test/java/        Testes automatizados sem dependências
build.ps1             Compilação
run.ps1               Execução
test.ps1              Suíte de testes
package.ps1           Testes e geração do JAR
```

Repositório: <https://github.com/gabr1elscf/ProjetoWeb1>

## Consultas avançadas e ferramentas de relatório

Na opção **16**, o sistema lista os nomes das consultas disponíveis. Digite um nome,
como `produtos-reposicao`, `categorias-resumo`, `movimentos-por-dia` ou `taxa-ruptura`,
e preencha os parâmetros solicitados. Os resultados incluem análise de rupturas,
necessidade de reposição, preços, saldos, movimentações e participação no capital.
As consultas consideram a base local inteira, salvo quando possuem parâmetros de filtro.

Depois de consultar, digite `ajuda` para listar as ferramentas. Por exemplo:

- `pagina`: informe número da página e tamanho.
- `ordenar-numero`: informe o nome exato de uma coluna numérica.
- `selecionar`: informe os nomes das colunas separados por vírgula.
- `somar-por`: escolha a coluna de grupo e a coluna numérica a totalizar.
- `salvar`: informe `csv`, `json`, `md`, `html`, `tsv` ou `txt`, e o caminho de um arquivo novo.

As ferramentas podem ser aplicadas em sequência e afetam somente a visualização atual.
Células numéricas devem conter números, com ponto ou vírgula decimal. Colunas de texto
podem ser filtradas com `igual`, `contem` e `expressao`. CSV inclui proteção contra fórmulas.
JSON preserva os valores como texto; formatos HTML e Markdown escapam os caracteres de marcação.
Digite uma linha vazia para voltar ao menu principal.

## Operações de estoque

A opção **17** lista os comandos operacionais. Informe o nome do comando, preencha os
campos e digite `SIM` para confirmar. Digitar outra resposta cancela a operação.

- `alterar-preco`, `alterar-minimo`, `renomear-produto` e `trocar-categoria` atualizam um campo do cadastro.
- `duplicar-produto` reaproveita o cadastro, com novo código e saldo zero.
- `reajustar-categoria` aplica um percentual ao preço; percentuais negativos concedem desconto.
- `minimo-categoria` define a política de mínimo dos produtos de uma categoria.
- `transferir-saldo` reclassifica unidades entre dois cadastros; ambas as movimentações são gravadas juntas.
- `conferir-contagem` ajusta a quantidade registrada à contagem física, movimentando somente a diferença.
- `zerar-produto` registra a baixa completa, com motivo obrigatório.
- `estornar` cria a movimentação inversa e preserva a original. O estorno exige saldo suficiente quando produzir uma saída.
- `unir-categorias` reclassifica os produtos e remove a categoria de origem.
- `entrada-lote` e `saida-lote` aceitam `1:5;2:3`, no formato produto:quantidade, mais um motivo comum.
- `precos-lote` aceita `1:12,50;2:3,99`, no formato produto:preço.

Os lotes são confirmados integralmente. Um produto ausente, preço inválido ou saldo
insuficiente cancela o lote inteiro. Reajustes usam arredondamento para centavos.

## Importação CSV

Na opção **17**, use `modelo-csv` para gerar um arquivo de cabeçalho e preenchê-lo.
Arquivos devem usar UTF-8, separador `;` e ter até **2 MiB**. Campos com separadores ou
aspas devem estar entre aspas duplas; uma aspa interna é representada por duas aspas.
Linhas vazias são ignoradas. Os cabeçalhos aceitam maiúsculas e espaços nas extremidades.

| Tipo de modelo | Cabeçalho | Comando de importação |
| --- | --- | --- |
| `produtos` | `nome;categoria;preco;minimo` | `importar-produtos-csv` |
| `movimentos` | `produto;tipo;quantidade;motivo` | `importar-movimentos-csv` |
| `precos` | `produto;preco` | `importar-precos-csv` |
| `minimos` | `produto;minimo` | `importar-minimos-csv` |

Exemplo de produtos, usando códigos de categorias já cadastradas:

```csv
nome;categoria;preco;minimo
Caderno;1;12,50;2
Caneta;1;2,00;5
```

`previa-produtos-csv` valida e exibe os cadastros sem salvar. A importação cria produtos
com novos códigos e saldo zero. Para movimentações, os produtos já devem existir; use
`ENTRADA` ou `SAIDA` no campo `tipo`. As linhas são processadas na ordem do arquivo,
permitindo uma entrada seguida de saída do mesmo produto. Todo o arquivo é validado antes
da confirmação. Produtos repetidos são rejeitados nos arquivos de preços e mínimos.
Os formatos de exportação de relatório e de importação têm finalidades e cabeçalhos diferentes.

## Auditoria, cópias e recuperação

Os comandos a seguir estão na opção **17**:

| Comando | Uso |
| --- | --- |
| `auditar-estoque` | Concilia cada saldo com o histórico e verifica a ordem das movimentações. |
| `criar-backup` | Salva os dados completos e seu SHA-256 em um ZIP novo. |
| `verificar-backup` | Verifica conteúdo, tamanho, checksum e consistência, sem modificar a base. |
| `listar-backups` | Lista os arquivos ZIP de um diretório; use a verificação para validar cada cópia. |
| `impressao-backup` | Mostra o SHA-256 de um arquivo para comparar cópias transferidas. |
| `restaurar-backup` | Substitui a base atual pelos dados de uma cópia validada. |
| `relatorio-categorias` | Exporta o cadastro de categorias para CSV. |
| `exportar-relatorios` | Gera categorias, produtos e movimentações em uma pasta nova. |

Antes de restaurar uma cópia anterior, crie um backup da base atual. A restauração requer
confirmação `SIM` e substitui também os contadores de códigos. Os ZIPs não são extraídos
no diretório de trabalho: somente os dois arquivos esperados são aceitos, com tamanho limitado.
Backups não são criptografados; armazene-os em um local apropriado aos seus dados.
Relatórios CSV são arquivos para consulta; a restauração completa utiliza o backup ZIP.

Os módulos `consulta/`, `importacao/`, `auditoria/` e `manutencao/` complementam a organização
original de modelos, persistência, serviços e terminal. A suíte de testes é descoberta
automaticamente e cobre também os novos comandos, importações, transformações e recuperação.
