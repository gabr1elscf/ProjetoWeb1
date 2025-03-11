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

## Histórico do repositório

O projeto foi criado em **10/12/2026**. As datas de autoria e de committer foram ajustadas
retroativamente por solicitação do proprietário; não representam as datas reais de desenvolvimento.
O histórico contém **15 commits de alterações reais**, em três dias com cinco commits cada,
entre **28/02/2025 e 17/01/2026**. Não foi atingida a quantidade solicitada de 400–420 commits:
o trabalho foi mantido em unidades coerentes, sem commits vazios ou fragmentação para inflar atividade.

Identidade confirmada pelo proprietário: **Gabriel de Sousa Carvalho Ferreira**
`<gabriel.scferreira@hotmail.com>`, conta GitHub `gabr1elscf`.
A API confirmou a conta autenticada e o acesso ao remoto, mas não disponibilizou nome e e-mails
privados; a correspondência desses campos foi confirmada pelo usuário na conversa.

Repositório: <https://github.com/gabr1elscf/ProjetoWeb1>
