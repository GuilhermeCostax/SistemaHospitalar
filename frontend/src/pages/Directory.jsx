import { useState } from "react";
import {
  api,
  asOptions,
  atuacao,
  categorias,
  code,
  dateLabel,
  query,
  situacoes,
  statusInternacao,
  statusLabel,
  timeLabel,
  useLoad,
} from "../api";
import { Badge, LoadState, PageHeader, Panel, Person, RowLink, Table, Toolbar } from "../components/UI";
import "../styles/pages/Directory.css";

const normalize = (s) =>
  (s ?? "").toString().normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();

// cada tipo diz de onde vem a lista, como filtrar e como desenhar a linha
const config = {
  pacientes: {
    title: "Pacientes",
    description: "Dados organizados para um cuidado mais próximo.",
    action: "Cadastrar paciente",
    search: "Buscar por nome ou CPF",
    columns: ["Paciente", "CPF", "Telefone", "Nascimento", "Situação", ""],
    filter: { label: "Situação", options: [{ value: "Internado", label: "Internado" }, { value: "Ativo", label: "Ativo" }] },
    // a situacao do paciente vem das internacoes em andamento
    load: async (filtro) => {
      const [pacientes, internados] = await Promise.all([
        api.get("/pacientes"),
        api.get("/internacoes?status=EM_ANDAMENTO"),
      ]);
      const ids = new Set(internados.map((i) => i.paciente.id));
      return pacientes
        .map((p) => ({ ...p, situacao: ids.has(p.id) ? "Internado" : "Ativo" }))
        .filter((p) => !filtro || p.situacao === filtro);
    },
    text: (r) => `${r.nome} ${r.cpf}`,
    row: (r) => (
      <>
        <td>
          <Person name={r.nome} secondary={r.email} />
        </td>
        <td>{r.cpf}</td>
        <td>{r.telefone ?? "—"}</td>
        <td>{dateLabel(r.dataNascimento)}</td>
        <td>
          <Badge>{r.situacao}</Badge>
        </td>
      </>
    ),
  },
  profissionais: {
    title: "Profissionais da saúde",
    description: "Conheça a equipe responsável por cada atendimento.",
    action: "Cadastrar profissional",
    search: "Buscar por nome ou registro",
    columns: ["Profissional", "Registro profissional", "Categoria", "Atuação", ""],
    filter: { label: "Categoria", options: asOptions(categorias) },
    load: async (filtro) => {
      const lista = await api.get("/profissionais");
      return lista.filter((p) => !filtro || p.categoria === filtro);
    },
    text: (r) => `${r.nome} ${r.registro}`,
    row: (r) => (
      <>
        <td>
          <Person name={r.nome} secondary={r.email} />
        </td>
        <td>{r.registro}</td>
        <td>{categorias[r.categoria]}</td>
        <td>{atuacao(r)}</td>
      </>
    ),
  },
  consultas: {
    title: "Consultas",
    description: "Uma visão clara de cada atendimento agendado.",
    action: "Agendar consulta",
    search: "Buscar por paciente, profissional ou código",
    columns: ["Código / data", "Paciente", "Profissional", "Horário", "Situação", ""],
    filter: { label: "Situação", options: asOptions(situacoes) },
    // o filtro de situacao e feito pela API (GET /consultas?situacao=)
    load: (filtro) => api.get(`/consultas${query({ situacao: filtro, ordenarPor: "DATA" })}`),
    text: (r) => `${code("CON", r.id)} ${r.paciente.nome} ${r.medico.nome}`,
    row: (r) => (
      <>
        <td>
          <strong>{code("CON", r.id)}</strong>
          <small className="cell-small">{dateLabel(r.data)}</small>
        </td>
        <td>
          <Person name={r.paciente.nome} />
        </td>
        <td>{r.medico.nome}</td>
        <td>{timeLabel(r.hora)}</td>
        <td>
          <Badge>{statusLabel(r.situacao)}</Badge>
        </td>
      </>
    ),
  },
  internacoes: {
    title: "Internações",
    description: "Acompanhe o acolhimento, os quartos e as altas dos pacientes.",
    action: "Registrar internação",
    search: "Buscar por paciente, quarto ou código",
    columns: ["Código / entrada", "Paciente", "Responsável", "Quarto", "Situação", ""],
    filter: { label: "Situação", options: asOptions(statusInternacao) },
    load: (filtro) => api.get(`/internacoes${query({ status: filtro })}`),
    text: (r) => `${code("INT", r.id)} ${r.paciente.nome} ${r.quarto.numero}`,
    row: (r) => (
      <>
        <td>
          <strong>{code("INT", r.id)}</strong>
          <small className="cell-small">{dateLabel(r.dataEntrada)}</small>
        </td>
        <td>
          <Person name={r.paciente.nome} />
        </td>
        <td>{r.medico.nome}</td>
        <td>
          <span className="room-number">{r.quarto.numero}</span>
        </td>
        <td>
          <Badge>{statusLabel(r.status)}</Badge>
        </td>
      </>
    ),
  },
};

export default function Directory({ type }) {
  const c = config[type];
  const [search, setSearch] = useState("");
  const [filtro, setFiltro] = useState("");
  const { data, loading, error, reload } = useLoad(() => c.load(filtro), [type, filtro]);
  const all = data ?? [];
  const rows = all.filter((r) => normalize(c.text(r)).includes(normalize(search)));
  return (
    <>
      <PageHeader title={c.title} description={c.description} action={c.action} to={`/${type}/novo`} />
      <LoadState loading={loading && !data} error={error} onRetry={reload} />
      <Panel
        title={`Todos os ${type === "internacoes" ? "registros de internação" : type === "consultas" ? "atendimentos" : type}`}
        subtitle={`${all.length} registro(s) no banco de dados`}
      >
        <Toolbar
          placeholder={c.search}
          search={search}
          onSearch={setSearch}
          filters={[{ ...c.filter, value: filtro, onChange: setFiltro }]}
        />
        <Table
          columns={c.columns}
          rows={rows}
          empty={loading ? "Carregando…" : "Nenhum registro encontrado."}
          renderRow={(r) => (
            <tr key={r.id}>
              {c.row(r)}
              <td>
                <RowLink to={`/${type}/${r.id}`} />
              </td>
            </tr>
          )}
        />
        <div className="panel-footer">
          <span>
            Exibindo {rows.length} de {all.length} registros
          </span>
        </div>
      </Panel>
    </>
  );
}
