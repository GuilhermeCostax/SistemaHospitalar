# SistemaHospitalar

Sistema de Informação Hospitalar — trabalho de Programação Modular, PUC Minas, 2026.

O projeto tem duas partes:

| Pasta | Conteúdo | Sprint |
| --- | --- | --- |
| [`frontend/`](frontend/README.md) | Interface em React; desde a Sprint 3 consome a API REST | Sprints 1 e 3 |
| [`backend/`](backend/) | API REST em Spring Boot com as classes de domínio, as regras de negócio e o banco de dados (JPA + H2) | Sprints 2 e 3 |

## Sprint 1 — Frontend em React

Na Sprint 1 o frontend era só a interface visual, com dados fictícios. Na Sprint 3 ele passou a ler e gravar tudo pela API (veja [Banco de dados e integração](#sprint-3--banco-de-dados-e-integração-com-o-frontend)).

```bash
cd frontend
npm install
npm run dev
```

Consulte a [documentação do frontend](frontend/README.md) para ver a estrutura, as telas, os limites do protótipo e os comandos de build.

## Sprint 2 — API e modelo de domínio

### Executar

Requisitos: Java 17 ou superior e Maven.

```bash
cd backend
mvn spring-boot:run
```

A API sobe em `http://localhost:8080`. Os dados são gravados no banco H2 em `backend/data/` e continuam lá depois de reiniciar a aplicação.

Para rodar os testes:

```bash
cd backend
mvn test
```

### Organização do backend

```text
backend/src/main/java/br/com/hospital/
├── model/        # Classes de domínio e regras de negócio
├── enums/        # Situações, status, prioridades e tipos
├── service/      # Casos de uso: busca, validação entre entidades e persistência
├── controller/   # Endpoints REST
├── dto/          # Corpos das requisições
├── repository/   # Repositórios Spring Data JPA (interface Repositorio<T>)
├── pesquisa/     # Filtragem, ordenação e agrupamento genéricos (interfaces funcionais)
└── exception/    # Erros de negócio e tratamento das respostas
```

As regras ficam nas próprias classes de domínio (`Consulta`, `Quarto`, `Internacao`, `ProcedimentoCirurgico`…). Os services buscam os objetos, chamam essas regras e verificam o que depende de mais de uma entidade, como conflitos de horário.

### Modelo de domínio

**Categorias de profissionais.** `Profissional` é abstrata e guarda os dados comuns (nome, registro, telefone e e-mail). Cada categoria é uma subclasse:

- `ClinicoGeral` — realiza consultas de rotina e pode encaminhar o paciente para um especialista;
- `MedicoEspecialista` — possui uma `Especialidade` e só atende consultas dessa área;
- `Cirurgiao` — possui área de atuação cirúrgica e a lista dos procedimentos que realizou ou vai realizar.

**Modalidades de atendimento.** `Atendimento` é abstrata, guarda paciente, data, horário e observações, e obriga cada modalidade a implementar `validarCondicoes()`:

| Modalidade | Regras validadas |
| --- | --- |
| `ConsultaRotina` | médico precisa ser clínico geral; motivo obrigatório; não pode ser no passado |
| `ConsultaEspecializada` | médico precisa ser especialista da mesma especialidade da consulta |
| `AtendimentoEmergencia` | prioridade (`BAIXA`, `MODERADA`, `ALTA`, `CRITICA`) e queixa obrigatórias; status aguardando avaliação → em atendimento → concluído |
| `ProcedimentoCirurgico` | exige cirurgião, descrição e tipo; registra data e hora previstas e efetivas; não pode ser concluído sem ter sido iniciado |

**Situação das consultas.** `SituacaoConsulta` é um enum, então não existe texto livre. Cada situação conhece as transições permitidas:

```text
AGENDADA ──► CONFIRMADA ──► EM_ATENDIMENTO ──► CONCLUIDA
    │             │                │
    └─────────────┴────────────────┴──► CANCELADA
    └─────────────┴──► NAO_COMPARECEU
```

`CONCLUIDA`, `CANCELADA` e `NAO_COMPARECEU` são situações finais. Uma consulta cancelada só volta a acontecer por meio de um novo agendamento (`/remarcar`), que cria outra consulta ligada à original.

**Quartos e internações.** `TipoQuarto` define a capacidade máxima e o valor da diária de cada tipo (`ENFERMARIA` até 4 leitos, `APARTAMENTO` e `UTI` com 1). O quarto não aceita mais pacientes do que a capacidade, e a capacidade nunca fica menor que a ocupação atual. A internação ocupa o quarto, pode trocar de quarto e libera o leito na alta. Um paciente não pode ter duas internações em andamento.

**Histórico de internações (Sprint 3).** Cada internação guarda em `historicoQuartos` uma `PassagemQuarto` para cada quarto utilizado, com o quarto, a data de entrada e a data de saída. A troca de quarto encerra a passagem atual e abre uma nova. A alta encerra a última passagem e devolve a vaga ao quarto. As datas são conferidas antes de alterar a ocupação, então uma troca ou alta recusada não deixa o quarto pela metade. Um quarto que aparece no histórico não pode ser removido.

**Consulta, filtragem e indicadores com interfaces funcionais (Sprint 3).** Todas as listagens e os indicadores usam uma única operação genérica, `Pesquisa<T>`. Ela não sabe filtrar, ordenar nem agrupar por conta própria: recebe esses comportamentos de fora, por meio de interfaces funcionais.

| Comportamento | Interface funcional | Exemplos |
| --- | --- | --- |
| Filtrar | `Criterio<T>` (própria, combinável com `e()` e `negado()`) | `CriteriosAtendimento.doPaciente(id)`, `doProfissional(id)`, `comSituacao(s)`, `noPeriodo(de, ate)`, `Quarto::temVaga` |
| Ordenar | `Comparator<T>` | `OrdemAtendimento.DATA`, `OrdemEmergencia.PRIORIDADE`, cada uma com o seu comparador |
| Agrupar / somar | `Function<T, K>` / `ToIntFunction<T>` | `Atendimento::getModalidade`, `Atendimento::profissionalResponsavel`, `Quarto::getCapacidade` |

Os filtros recebidos pela API (`FiltroAtendimento`) viram um único `Criterio` composto. Filtros não informados não restringem nada. Por isso não existe um método para cada combinação, como "consultas do médico X na situação Y". Os indicadores reaproveitam a mesma operação: por exemplo, "atendimentos por modalidade" e "atendimentos por profissional" são a mesma contagem com chaves de agrupamento diferentes.

**Disponibilidade e agendamentos (Sprint 3).** Consultas e procedimentos cirúrgicos ficam numa agenda única (`AgendaService`). Cada atendimento ocupa um período: a consulta dura 30 minutos (`Consulta.DURACAO`) e o procedimento dura o `duracaoMinutos` informado no agendamento. Um novo agendamento é recusado (`422`) quando o período dele se sobrepõe ao de um atendimento ainda ativo e:

| Regra | Exemplo recusado |
| --- | --- |
| o profissional é o mesmo | médico com consulta às 09:00 e outra às 09:15 |
| o paciente é o mesmo | paciente em cirurgia das 08:00 às 10:00 e consulta às 09:30 |
| a sala cirúrgica é a mesma | sala S1 reservada das 08:00 às 10:00 e outro procedimento nela às 09:00 |

Um período que começa exatamente quando o outro termina não conta como conflito. Consultas canceladas, concluídas ou com falta e procedimentos cancelados ou concluídos liberam o horário. Cada regra é uma implementação da interface funcional `RegraConflito`, escrita como lambda. Para criar uma regra nova, basta acrescentá-la à lista da agenda. A compatibilidade entre a especialidade solicitada e a área do médico continua sendo verificada em `ConsultaEspecializada.validarCondicoes()`.

### Endpoints

As respostas de erro seguem o formato `{"timestamp", "status", "tipo", "erro"}`. Os códigos são `400` para dados inválidos ou parâmetro ausente, `404` para registro inexistente, `422` para violação de regra de negócio e `500` para erro inesperado, que não expõe detalhes internos. O campo `tipo` traz o nome da exceção.

**Exceções personalizadas (Sprint 3).** Todas herdam de `RegraNegocioException` e respondem `422`:

| Exceção | Quando é lançada |
| --- | --- |
| `AtendimentoIndisponivelException` | profissional ou paciente já tem atendimento no período, ou sala cirúrgica já reservada |
| `ProfissionalIncompativelException` | consulta especializada com médico de outra especialidade (ou sem especialidade), consulta de rotina sem clínico geral, procedimento cirúrgico com profissional que não é cirurgião |
| `QuartoSemVagasException` | internação ou troca para um quarto lotado |
| `InternacaoSimultaneaException` | paciente que já tem uma internação em andamento |

Exemplo de resposta:

```json
{
  "timestamp": "2026-12-07T10:15:00",
  "status": 422,
  "tipo": "QuartoSemVagasException",
  "erro": "O quarto 301 está lotado."
}
```

**Testes.** Rode com `mvn test`. Os testes de domínio e de service não sobem o Spring. Todos verificam tanto o caso de sucesso quanto o caso bloqueado.

| Requisito | Testes |
| --- | --- |
| Compatibilidade profissional × modalidade | `ConsultaTest`, `ProfissionalServiceTest` |
| Disponibilidade do profissional e atendimentos simultâneos | `AgendaServiceTest`, `ProfissionalServiceTest` |
| Vagas, capacidade máxima, alta e internações simultâneas | `InternacaoServiceTest`, `QuartoEInternacaoTest` |
| Exceções personalizadas lançadas e convertidas em resposta | todos os anteriores e `ApiIntegrationTest` |
| Filtragem, ordenação e indicadores | `PesquisaTest`, `ApiIntegrationTest` |

**`/pacientes`**

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/pacientes` | Lista os pacientes |
| GET | `/pacientes/{id}` | Busca um paciente |
| GET | `/pacientes/{id}/atendimentos` | Consultas, emergências e cirurgias do paciente (aceita os filtros de `/atendimentos`) |
| POST | `/pacientes` | Cadastra (CPF único) |
| PUT | `/pacientes/{id}` | Atualiza os dados (o CPF não muda) |
| DELETE | `/pacientes/{id}` | Remove, somente se não houver histórico de atendimentos |

**`/profissionais`**

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/profissionais?especialidade=` | Lista, opcionalmente por área de atuação |
| GET | `/profissionais/disponiveis?especialidade=&categoria=&data=&hora=` | Profissionais livres no dia e horário |
| GET | `/profissionais/{id}` | Busca um profissional |
| GET | `/profissionais/{id}/procedimentos` | Procedimentos de um cirurgião |
| POST | `/profissionais` | Cadastra conforme a `categoria` |
| PUT | `/profissionais/{id}` | Atualiza (a categoria não muda) |
| DELETE | `/profissionais/{id}` | Remove, se não houver atendimentos ativos |

**`/consultas`**

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/consultas?situacao=&medicoId=&pacienteId=&de=&ate=&ordenarPor=` | Lista com filtros opcionais combináveis |
| GET | `/consultas/{id}` | Busca uma consulta |
| POST | `/consultas` | Agenda uma consulta `ROTINA` ou `ESPECIALIZADA` |
| PUT | `/consultas/{id}/situacao` | Muda a situação, respeitando as transições |
| PUT | `/consultas/{id}/observacoes` | Registra observações durante ou após o atendimento |
| POST | `/consultas/{id}/remarcar` | Cria um novo agendamento a partir da consulta |
| POST | `/consultas/{id}/encaminhamento` | Clínico geral encaminha para um especialista |

**`/internacoes`**

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/internacoes?status=&pacienteId=&quartoId=` | Histórico, da mais recente para a mais antiga; `quartoId` inclui internações que já saíram do quarto |
| GET | `/internacoes/{id}` | Busca uma internação |
| POST | `/internacoes` | Interna o paciente e ocupa o quarto |
| PUT | `/internacoes/{id}` | Altera previsão de alta e observações |
| PUT | `/internacoes/{id}/trocar-quarto` | Muda o paciente de quarto (`{"quartoId", "data"}`; sem data, usa hoje) |
| PUT | `/internacoes/{id}/alta` | Registra a alta e libera o quarto |

**`/quartos`**

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/quartos?disponiveis=true&tipo=` | Lista, opcionalmente só os que têm vaga e/ou de um tipo |
| GET | `/quartos/disponiveis?tipo=` | Quartos com vaga para uma nova internação |
| GET | `/quartos/{id}` | Busca um quarto |
| POST | `/quartos` | Cadastra (número único, capacidade conforme o tipo) |
| PUT | `/quartos/{id}` | Atualiza (capacidade nunca menor que a ocupação) |
| DELETE | `/quartos/{id}` | Remove, se não houver pacientes internados nem histórico de internações |

**`/emergencias` e `/cirurgias`**

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/emergencias?status=&prioridade=&ordenarPor=` | Fila; `PRIORIDADE` (padrão: mais grave primeiro, empate por chegada) ou `CHEGADA` |
| POST | `/emergencias` | Registra um atendimento de emergência |
| PUT | `/emergencias/{id}/iniciar` | Inicia com o médico responsável |
| PUT | `/emergencias/{id}/concluir` | Conclui o atendimento |
| GET | `/cirurgias?status=&cirurgiaoId=&pacienteId=&salaId=&de=&ate=&ordenarPor=` | Lista os procedimentos |
| POST | `/cirurgias` | Agenda um procedimento (`salaId` e `duracaoMinutos` obrigatórios) |
| PUT | `/cirurgias/{id}/iniciar` | Inicia e registra data e hora efetivas |
| PUT | `/cirurgias/{id}/concluir` | Conclui (somente se iniciado) |
| PUT | `/cirurgias/{id}/cancelar` | Cancela (somente se agendado) |
| PUT | `/cirurgias/{id}/pos-operatorio` | Registra observações pós-operatórias |

**`/salas-cirurgicas`**

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/salas-cirurgicas` | Lista as salas |
| GET | `/salas-cirurgicas/disponiveis?data=&hora=&duracaoMinutos=` | Salas livres durante todo o período |
| GET | `/salas-cirurgicas/{id}` | Busca uma sala |
| POST | `/salas-cirurgicas` | Cadastra (número único) |
| PUT | `/salas-cirurgicas/{id}` | Atualiza número e descrição |
| DELETE | `/salas-cirurgicas/{id}` | Remove, se não houver procedimentos agendados ou em andamento |

**`/atendimentos` e `/indicadores`**

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/atendimentos?pacienteId=&profissionalId=&situacao=&modalidade=&de=&ate=&ordenarPor=` | Atendimentos de todas as modalidades; filtros opcionais e combináveis |
| GET | `/indicadores?de=&ate=` | Painel com todos os indicadores abaixo |
| GET | `/indicadores/consultas-realizadas?de=&ate=` | Quantidade de consultas concluídas no período |
| GET | `/indicadores/atendimentos-por-modalidade` | Quantidade por modalidade (aceita os filtros de `/atendimentos`) |
| GET | `/indicadores/quartos` | Quartos disponíveis, lotados, ocupados e vazios; leitos totais, ocupados e livres |
| GET | `/indicadores/atendimentos-por-profissional` | Quantidade por profissional, do maior para o menor (aceita os filtros de `/atendimentos`) |

`situacao` aceita o nome da situação de qualquer modalidade, sem diferenciar maiúsculas e minúsculas. Por exemplo: `AGENDADA` (consulta), `AGENDADO` (cirurgia), `EM_ATENDIMENTO` (consulta ou emergência). `modalidade` aceita `CONSULTA_ROTINA`, `CONSULTA_ESPECIALIZADA`, `EMERGENCIA` ou `PROCEDIMENTO_CIRURGICO`. `ordenarPor` aceita `DATA` (padrão), `DATA_DESC`, `PACIENTE` ou `MODALIDADE`. `de` e `ate` são inclusivos.

### Exemplos de requisição

Cadastrar um especialista:

```http
POST /profissionais
Content-Type: application/json

{
  "nome": "Dra. Helena Martins",
  "registro": "CRM-MG 000001",
  "telefone": "(31) 90000-0011",
  "email": "helena@example.com",
  "categoria": "ESPECIALISTA",
  "especialidade": "CARDIOLOGIA"
}
```

Agendar uma consulta especializada:

```http
POST /consultas
Content-Type: application/json

{
  "tipo": "ESPECIALIZADA",
  "pacienteId": 1,
  "medicoId": 1,
  "data": "2026-12-10",
  "hora": "09:00",
  "motivo": "Avaliação cardiológica",
  "especialidade": "CARDIOLOGIA"
}
```

Remarcar uma consulta:

```http
POST /consultas/1/remarcar
Content-Type: application/json

{ "data": "2026-12-15", "hora": "10:30" }
```

## Sprint 3 — Banco de dados e integração com o frontend

### Executar o sistema completo

Em dois terminais:

```bash
# 1. API (porta 8080)
cd backend
mvn spring-boot:run

# 2. Interface (porta 5173)
cd frontend
npm install
npm run dev
```

Abra `http://localhost:5173`. Em desenvolvimento o Vite repassa as chamadas de `/api/...` para `http://localhost:8080` (proxy em `frontend/vite.config.js`). Para apontar para outro endereço, defina `VITE_API_URL`.

### Banco de dados

- **Tecnologia:** Spring Data JPA com Hibernate e banco H2 gravado em arquivo (`backend/data/hospital.mv.db`, ignorado pelo git). As tabelas são criadas e atualizadas a partir das entidades (`spring.jpa.hibernate.ddl-auto=update`).
- **Console:** `http://localhost:8080/h2-console`, com JDBC URL `jdbc:h2:file:./data/hospital`, usuário `sa` e senha vazia.
- **Dados de exemplo:** na primeira execução, com o banco vazio, `CargaInicial` grava pacientes, profissionais, quartos, salas cirúrgicas, consultas, internações (uma delas com alta), uma cirurgia e uma emergência. A carga passa pelos services, então segue as mesmas regras da API. Para desligar, use `hospital.carga-inicial=false`. Para recomeçar do zero, apague a pasta `backend/data/` com a API parada.
- **Troca de banco:** para usar PostgreSQL, por exemplo, troque a dependência do driver no `pom.xml` e a `spring.datasource.url` em `application.properties`. O código não muda.

**Mapeamento:**

| Classe | Tabela / estratégia |
| --- | --- |
| `Entidade`, `Pessoa`, `Atendimento` | `@MappedSuperclass` (campos herdados por cada tabela) |
| `Paciente`, `Quarto`, `SalaCirurgica` | tabelas próprias; CPF e números são únicos |
| `Profissional` → `ClinicoGeral`, `MedicoEspecialista`, `Cirurgiao` | uma tabela (`SINGLE_TABLE`), coluna `categoria` |
| `Consulta` → `ConsultaRotina`, `ConsultaEspecializada` | uma tabela (`SINGLE_TABLE`), coluna `tipo_consulta` |
| `AtendimentoEmergencia`, `ProcedimentoCirurgico` | tabelas `emergencia` e `procedimento_cirurgico` |
| `Internacao` + `PassagemQuarto` | tabela `internacao`; o histórico de quartos fica em `internacao_passagem` (`@ElementCollection`) |

**Inversão de dependência.** Os services dependem da interface `Repositorio<T>` (`listar`, `salvar`, `buscarPorId`, `remover`), não do JPA. Os repositórios da aplicação estendem `RepositorioJpa<T>`, que liga essa interface ao Spring Data. Os testes unitários dos services usam `RepositorioMemoria<T>` (em `src/test`) e rodam sem Spring e sem banco. Os services são `@Transactional`: uma operação que falha numa regra de negócio é desfeita por completo.

**Remoção com histórico.** Pacientes, profissionais, quartos e salas que aparecem em algum atendimento não podem ser removidos (`422`), para não apagar o histórico.

Os testes usam um H2 em memória, criado do zero para cada contexto. `PersistenciaTest` grava pelos services, limpa o contexto do JPA e confere o que voltou do banco: a herança, os relacionamentos, o histórico de quartos e a ocupação.

### Integração do frontend

Todas as telas leem e gravam pela API. Os dados fictícios (`src/data/mockData.js`) foram removidos.

| Tela | Chamadas |
| --- | --- |
| Visão geral | `GET /pacientes`, `/profissionais`, `/consultas?de=&ate=` (hoje), `/internacoes?status=EM_ANDAMENTO`, `/quartos`, `/indicadores?de=&ate=` (mês), `/emergencias?status=AGUARDANDO_AVALIACAO` |
| Listagens | `GET /pacientes`, `/profissionais`, `/consultas?situacao=`, `/internacoes?status=`; a busca por texto filtra na tela |
| Cadastro e edição | `POST`/`PUT` em `/pacientes`, `/profissionais`, `/quartos`; `POST /consultas`, `POST /internacoes`; `PUT /internacoes/{id}`; `PUT /consultas/{id}/observacoes` |
| Detalhes | `GET /{tipo}/{id}`; `DELETE` para pacientes, profissionais e quartos; confirmar, iniciar e "não compareceu" via `PUT /consultas/{id}/situacao`; histórico de quartos da internação; atendimentos do profissional (`GET /atendimentos?profissionalId=`) |
| Ações clínicas | remarcar (`POST /consultas/{id}/remarcar`), cancelar e finalizar (`PUT /consultas/{id}/situacao`), alta (`PUT /internacoes/{id}/alta`), troca de quarto (`PUT /internacoes/{id}/trocar-quarto`) |
| Quartos | `GET /quartos?tipo=&disponiveis=` e `/indicadores/quartos` |
| Disponibilidade | `GET /atendimentos?de=&ate=` do dia escolhido (consultas e cirurgias que ocupam a agenda) e `/quartos` |
| Histórico médico | `GET /pacientes/{id}/atendimentos` (consultas, emergências e cirurgias) e `/internacoes?pacienteId=` |

O cliente HTTP fica em `frontend/src/api.js`. Quando a API recusa uma operação, a tela mostra a mensagem do campo `erro`. Por exemplo: "O profissional Dr. Rafael Mendes já possui um atendimento…" (`AtendimentoIndisponivelException`) ou "O quarto 301 está lotado." (`QuartoSemVagasException`). Os formulários de agendamento e internação só oferecem profissionais compatíveis e quartos com vaga, mas a validação definitiva é sempre do backend.

Para a tela de histórico, os atendimentos passaram a expor no JSON `situacaoAtual` e `profissional`, que são comuns às três modalidades.

## Diagrama UML

### Sprint 2

<a href="docs/diagramas/diagrama-classes-sprint2.png"><img src="docs/diagramas/diagrama-classes-sprint2.png" alt="Diagrama de classes da Sprint 2" width="100%"></a>

Clique na imagem para abrir em tamanho original. Arquivo editável: [`docs/diagramas/diagrama-classes-sprint2.drawio`](docs/diagramas/diagrama-classes-sprint2.drawio)

### Sprint 1

<img width="1032" height="1122" alt="image" src="https://github.com/user-attachments/assets/656f3441-470c-4031-ac16-2581c76328fc" />

## Cartões CRC

[Cartões CRC-1.pdf](https://github.com/user-attachments/files/33115812/Cartoes.CRC-1.pdf)
