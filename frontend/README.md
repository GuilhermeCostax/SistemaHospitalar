# HSoft — Frontend

Interface em React do Sistema Hospitalar. Na Sprint 1 as telas usavam dados fictícios. Desde a Sprint 3 todas as telas leem e gravam pela API REST do backend (Spring Boot + banco H2), e as regras de negócio são validadas pelo servidor.

## Executar

Requisitos: Node.js 20.19+ ou 22.12+ com npm, e o backend rodando em `http://localhost:8080` (veja o README principal).

```bash
cd backend && mvn spring-boot:run     # em um terminal
cd frontend && npm install && npm run dev   # em outro
```

Abra o endereço mostrado pelo Vite, normalmente `http://localhost:5173`. Em desenvolvimento, o Vite repassa as chamadas de `/api/...` para `http://localhost:8080` (proxy em `vite.config.js`), sem problemas de CORS. Se o backend estiver parado, as telas mostram "Não foi possível conectar ao servidor" com a opção de tentar novamente.

```bash
npm run build
npm run preview
```

O build é gerado em `dist/`. A navegação usa `HashRouter`. Para publicar com a API em outro endereço, defina `VITE_API_URL` (por exemplo `VITE_API_URL=https://servidor/api npm run build`).

## Organização

```text
frontend/
├── public/                 # Recursos estáticos
├── src/
│   ├── api.js              # Cliente HTTP, carregamento (useLoad), rótulos dos enums e formatação de datas
│   ├── components/         # Elementos reutilizáveis de interface (campos controlados, mensagens de erro)
│   ├── layouts/            # Estrutura principal da aplicação
│   ├── pages/              # Componentes JSX das telas
│   ├── styles/             # Todos os estilos da aplicação
│   │   ├── components/     # CSS dos componentes compartilhados
│   │   ├── layouts/        # CSS da estrutura principal
│   │   ├── pages/          # CSS específico de cada página
│   │   └── global.css      # Fontes, reset, variáveis e acessibilidade
│   ├── App.jsx             # Rotas
│   └── main.jsx            # Entrada da aplicação
├── index.html
├── package.json
└── vite.config.js          # Proxy /api -> backend
```

## Telas

| Área | Telas e operações |
| --- | --- |
| Visão geral | Indicadores do banco: pacientes, consultas de hoje, internações ativas, ocupação dos leitos, atendimentos por modalidade e por profissional |
| Pacientes | Listagem com busca e filtro por situação (internado/ativo), cadastro, edição, detalhes e exclusão |
| Profissionais | Listagem com filtro por categoria, cadastro (clínico geral, especialista ou cirurgião), edição, detalhes com os atendimentos e exclusão |
| Consultas | Listagem com filtro por situação, agendamento (rotina ou especializada), confirmação, início, finalização com observações, remarcação, cancelamento e "não compareceu" |
| Internações | Listagem com filtro por status, registro (somente quartos com vaga), edição da previsão de alta, troca de quarto, alta e histórico de quartos |
| Quartos | Cartões com ocupação, filtros por tipo e vagas, cadastro, edição, detalhes e exclusão |
| Disponibilidade | Agenda de cada profissional no dia escolhido (consultas e cirurgias) e vagas por quarto |
| Histórico médico | Linha do tempo do paciente: consultas, emergências, cirurgias e internações |
| Registro inexistente | Tela de retorno para URLs ou IDs inválidos (404 da API) |

## Erros e regras de negócio

As regras (conflito de agenda, profissional incompatível, quarto sem vagas, transições de situação, datas) são aplicadas pelo backend. Quando uma operação é recusada, o formulário continua preenchido e mostra a mensagem do campo `erro` devolvida pela API. Os formulários também ajudam o usuário: listam só profissionais compatíveis com o tipo de consulta e só quartos com vaga.

As fontes são carregadas do Google Fonts; sem internet, a interface usa as fontes de fallback.

## Organização do CSS

Todos os arquivos CSS ficam em `src/styles/`. Cada página importa seu próprio arquivo de `styles/pages/`, incluindo as suas regras responsivas. Os estilos do menu, cabeçalho e estrutura principal ficam em `styles/layouts/AppLayout.css`. Os componentes compartilhados possuem estilos em `styles/components/` (painéis, tabelas, pessoas, filtros e formulários). `styles/global.css` contém apenas a base geral da aplicação: fontes, variáveis, reset, tipografia básica, foco e redução de movimento. As listagens de pacientes, profissionais, consultas e internações reutilizam a página `Directory` e seu CSS.
