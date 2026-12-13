# Academia no terminal

Sistema de gerenciamento de academia em Java 17, feito para praticar programação orientada a objetos. Funciona exclusivamente no terminal, sem bibliotecas externas, banco de dados ou interface gráfica. Substitui a aplicação de estoque que existia neste repositório.

## Executar

Instale um **JDK 17 ou superior**, com `java`, `javac` e `jar` no PATH. Na raiz do projeto, pelo PowerShell:

```powershell
./run.ps1
```

O script compila os fontes e inicia o menu. Também é possível escolher outro arquivo de dados:

```powershell
./run.ps1 -Arquivo dados/outra-academia.dat
```

Para gerar e executar um JAR:

```powershell
./package.ps1
java -Dfile.encoding=UTF-8 -jar build/academia.jar
```

O empacotamento executa os testes antes de criar `build/academia.jar`. O arquivo de dados opcional pode ser passado como único argumento:

```powershell
java -Dfile.encoding=UTF-8 -jar build/academia.jar dados/outra-academia.dat
```

Se a política do PowerShell bloquear os scripts, compile manualmente, sem alterar configurações do sistema:

```powershell
New-Item -ItemType Directory -Force build/classes | Out-Null
$fontes = @(Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object FullName)
javac -encoding UTF-8 --release 17 -d build/classes @fontes
java -Dfile.encoding=UTF-8 -cp build/classes br.com.academia.Main
```

## Usar o sistema

Digite o número da opção e pressione Enter. Use `0` para voltar de um submenu e `0` no menu principal para salvar e sair.

| Menu | Operações |
| --- | --- |
| 1 — Alunos | Cadastrar, listar, consultar por código, editar e excluir |
| 2 — Instrutores | Cadastrar, listar, consultar por código, editar e excluir |
| 3 — Planos | Cadastrar nome, valor total e duração; listar e consultar |
| 4 — Modalidades | Cadastrar e listar musculação, funcional, spinning ou outras atividades |
| 5 — Turmas | Cadastrar modalidade, instrutor, dias/horário e capacidade; consultar vagas |
| 6 — Matrículas | Registrar, listar, consultar e cancelar |
| 7 — Consultas gerais | Resumo, histórico do aluno, alunos de uma turma e vagas por data |

Comece cadastrando um aluno e um instrutor. Cadastre um plano (por exemplo, Mensal, `99,90`, `1` mês) e uma modalidade. Depois crie uma turma vinculada à modalidade e ao instrutor e registre a matrícula usando os códigos exibidos nas listagens.

Para editar alunos ou instrutores, informe novamente todos os campos. Para excluir ou cancelar, confirme com `s`; qualquer outra resposta mantém o registro.

## Regras

- Nomes e especialidade são obrigatórios. Telefones precisam ter pelo menos oito dígitos e aceitam espaços, parênteses, ponto, hífen e sinal de mais.
- Valores aceitam vírgula ou ponto decimal, até duas casas e nenhum separador de milhar. O valor do plano é o **total do período**, entre R$ 0,01 e R$ 999.999,99. A duração vai de 1 a 120 meses.
- Datas usam `dd/mm/aaaa`. O início da matrícula pode estar no passado ou futuro, entre os anos 1900 e 9990. O término é calculado somando a duração em meses e subtraindo um dia; início e fim contam na ocupação.
- Cada matrícula vincula um aluno a um plano e a uma turma. O aluno pode frequentar várias turmas, com uma matrícula para cada uma.
- O sistema impede matrículas sobrepostas do mesmo aluno na mesma turma e verifica a capacidade em toda a vigência, incluindo períodos futuros. Uma renovação pode começar no dia seguinte ao término anterior.
- Cancelar libera a vaga e mantém o histórico. Matrículas encerradas deixam de ocupar vagas automaticamente pela data.
- Alunos com histórico de matrícula e instrutores responsáveis por turmas não podem ser excluídos. Registros sem vínculos podem ser excluídos normalmente.
- Códigos são gerados automaticamente e não são reutilizados. Modalidades com o mesmo nome, ignorando maiúsculas e minúsculas, são rejeitadas.

O horário da turma é um texto livre. O sistema não faz cobrança, agenda de conflitos ou controle de presença.

## Dados locais

Na primeira execução, os cadastros começam vazios. As alterações são mantidas em memória e salvas em `dados/academia.dat` ao sair pela opção `0` do menu principal ou quando a entrada termina. Ao reabrir, os registros e os próximos códigos são recuperados.

Fechar o processo à força ou usar Ctrl+C pode descartar alterações da sessão. Use uma instância por arquivo de dados. Para fazer uma cópia, encerre o programa e copie o arquivo. Caminhos relativos são resolvidos a partir da pasta em que o Java foi iniciado; o script `run.ps1` usa a raiz do projeto.

O arquivo usa serialização Java e deve ser criado pela própria aplicação. Uma falha de leitura impede o início sem sobrescrever os dados. O salvamento usa um arquivo temporário e depois substitui o destino. Arquivos de dados e saídas de compilação não entram no Git.

## Organização e POO

```text
src/main/java/br/com/academia/
  Main.java                    início, carregamento e salvamento
  modelo/                      Pessoa, Aluno, Instrutor, Plano, Modalidade, Turma, Matricula
  servico/Academia.java         cadastros, vínculos, consultas e regras de vagas
  ui/                          leitura validada e menus
  persistencia/                 arquivo local
src/test/java/br/com/academia/  testes executáveis sem dependências externas
```

Os atributos são privados e acessados por métodos. `Aluno` e `Instrutor` herdam de `Pessoa`; `Turma` e `Matricula` usam composição para relacionar os objetos. O serviço concentra regras que dependem de vários registros, e as classes do terminal cuidam da interação. Dinheiro usa `BigDecimal` e datas usam `LocalDate`.

## Verificar

```powershell
./test.ps1
```

Os testes verificam cadastros, edição sem alterações parciais, exclusões vinculadas, valores, datas, cancelamento, vagas por período, recuperação de dados, corrupção de arquivo e um fluxo completo de menus com reinício. Usam arquivos temporários, sem alterar os cadastros da academia.

A relação dos 35 commits deste desenvolvimento está em [COMMITS.md](COMMITS.md).
