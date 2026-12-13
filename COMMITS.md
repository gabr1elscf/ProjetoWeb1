# Commits do sistema de academia

Foram adicionados exatamente 35 commits após a revisão inicial `79b4f43f6e6024777e0fa44490fe06e7e2d0f8f2`.
O histórico anterior foi preservado. Cada commit contém uma alteração real.

Autor e responsável pelos commits: **Gabriel de Sousa Carvalho Ferreira**
(`<gabriel.scferreira@hotmail.com>`), identidade associada pelo GitHub à conta `gabr1elscf`.

## Relação em ordem de desenvolvimento

1. `e82db81` — Prepara a estrutura do projeto para o sistema de academia
2. `597d132` — Adiciona validações para textos e números obrigatórios
3. `eb04de2` — Cria a classe base de pessoas com identificação e contato
4. `b4cb5c7` — Implementa o modelo de aluno com edição dos dados
5. `8ef55ea` — Adiciona instrutores e suas especialidades
6. `c553da8` — Cria planos com valor total e duração em meses
7. `2389626` — Adiciona modalidades de atividades físicas
8. `b86af28` — Modela turmas com instrutor horário e capacidade
9. `699b9a3` — Cria matrículas com vigência valor contratado e cancelamento
10. `a3cee29` — Implementa cadastro consulta edição e exclusão de alunos
11. `9ed72e1` — Implementa o gerenciamento dos instrutores
12. `1378bba` — Adiciona cadastro e consulta de planos no serviço
13. `6187c24` — Permite cadastrar modalidades sem nomes repetidos
14. `f287b4d` — Adiciona cadastro de turmas com vínculos válidos
15. `8d40616` — Registra matrículas e controla vagas durante toda a vigência
16. `19ab8a7` — Adiciona consultas de alunos matriculados e vagas por data
17. `899a072` — Protege o histórico ao excluir alunos e instrutores vinculados
18. `0bbd256` — Adiciona leitura de dados e tratamento de entradas inválidas
19. `842060c` — Organiza a navegação principal e os submenus do terminal
20. `72df734` — Cria os menus de cadastro consulta edição e exclusão de alunos
21. `6249c9a` — Adiciona as operações de instrutores ao terminal
22. `7f498dc` — Disponibiliza cadastro e consulta de planos pelo menu
23. `18b8652` — Inclui o menu de modalidades da academia
24. `5486574` — Cria o menu de turmas com responsáveis e vagas disponíveis
25. `9943f3b` — Adiciona registro consulta e cancelamento de matrículas no terminal
26. `024df8b` — Organiza consultas de matrículas ocupação e informações gerais
27. `e0c1700` — Salva e recupera os dados em arquivo local sem banco de dados
28. `60eeedb` — Atualiza os scripts para compilar e executar a academia
29. `b50adae` — Testa cadastros vínculos vigências e controle de vagas
30. `fb2590f` — Testa valores datas e encerramento da entrada do terminal
31. `d25e930` — Verifica recuperação dos dados e preservação de arquivos inválidos
32. `455cfa9` — Testa o fluxo completo dos menus e o reinício da aplicação
33. `0a57bfe` — Gera o pacote executável da academia após validar os testes
34. `068ad9c` — Documenta a execução os menus e as regras da academia
35. Registra a relação dos 35 commits do desenvolvimento — commit que adiciona este arquivo.

O hash do item 35 pode ser consultado com `git log -1 --format="%h %s" -- COMMITS.md`.

## Conferir pelo Git

```powershell
git rev-list --count 79b4f43f6e6024777e0fa44490fe06e7e2d0f8f2..HEAD
git log --reverse --format="%h %an <%ae> | %s" 79b4f43f6e6024777e0fa44490fe06e7e2d0f8f2..HEAD
```

O primeiro comando deve retornar `35` nesta entrega. A conferência de autoria inclui autor e committer dos 35 commits.
