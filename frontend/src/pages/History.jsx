import "../styles/pages/History.css";
import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { Ambulance, BedDouble, CalendarDays, ChevronRight, FileText, Scissors } from "lucide-react";
import { api, code, dateLabel, modalidades, prioridades, statusLabel, timeLabel, useLoad } from "../api";
import { Avatar, Badge, LoadState, PageHeader, Panel, Person, RowLink, Table, Toolbar } from "../components/UI";
import NotFound from "./NotFound";

export default function History() {
  const { id } = useParams();
  return id ? <Linha key={id} id={id} /> : <Selecao />;
}

function Selecao() {
  const [search, setSearch] = useState("");
  const { data, loading, error, reload } = useLoad(() => api.get("/pacientes"), []);
  const termo = search.toLowerCase();
  const rows = (data ?? []).filter((p) => `${p.nome} ${p.cpf}`.toLowerCase().includes(termo));
  return (
    <>
      <PageHeader
        title="Histórico médico"
        description="A jornada de cuidado de cada paciente, reunida em um só lugar."
      />
      <LoadState loading={loading} error={error} onRetry={reload} />
      <Panel title="Selecione um paciente" subtitle="Consulte os registros de consultas, emergências, cirurgias e internações">
        <Toolbar placeholder="Buscar paciente por nome ou CPF" search={search} onSearch={setSearch} />
        <Table
          columns={["Paciente", "CPF", "Nascimento", ""]}
          rows={rows}
          renderRow={(p) => (
            <tr key={p.id}>
              <td>
                <Person name={p.nome} secondary={p.email} />
              </td>
              <td>{p.cpf}</td>
              <td>{dateLabel(p.dataNascimento)}</td>
              <td>
                <RowLink to={`/historico/${p.id}`} label="Consultar histórico" />
              </td>
            </tr>
          )}
        />
      </Panel>
    </>
  );
}

// converte cada atendimento da API em um evento da linha do tempo
function evento(a) {
  switch (a.modalidade) {
    case "EMERGENCIA":
      return {
        icon: Ambulance,
        tone: "blue",
        title: `Emergência · prioridade ${prioridades[a.prioridade]}`,
        text: a.queixa,
        to: null,
      };
    case "PROCEDIMENTO_CIRURGICO":
      return {
        icon: Scissors,
        tone: "blue",
        title: `Procedimento cirúrgico · sala ${a.sala?.numero}`,
        text: a.descricao,
        to: null,
      };
    default:
      return {
        icon: CalendarDays,
        tone: "teal",
        title: `${modalidades[a.modalidade]} · ${code("CON", a.id)}`,
        text: a.motivo,
        to: `/consultas/${a.id}`,
      };
  }
}

function Linha({ id }) {
  // GET /pacientes/{id}/atendimentos devolve consultas, emergencias e cirurgias do paciente
  const { data, loading, error, reload } = useLoad(
    () =>
      Promise.all([
        api.get(`/pacientes/${id}`),
        api.get(`/pacientes/${id}/atendimentos?ordenarPor=DATA_DESC`),
        api.get(`/internacoes?pacienteId=${id}`),
      ]),
    [id],
  );
  if (error?.status === 404) return <NotFound />;
  if (!data)
    return (
      <>
        <PageHeader title="Histórico de atendimentos" back="/historico" />
        <LoadState loading={loading} error={error} onRetry={reload} />
      </>
    );
  const [patient, atendimentos, internacoes] = data;
  const events = [
    ...atendimentos.map((a) => ({
      ...evento(a),
      key: `${a.modalidade}-${a.id}`,
      date: a.data,
      time: timeLabel(a.hora),
      status: statusLabel(a.situacaoAtual),
      professional: a.profissional?.nome ?? "Aguardando médico",
      notes: a.observacoes,
    })),
    ...internacoes.map((i) => ({
      key: `INT-${i.id}`,
      icon: BedDouble,
      tone: "blue",
      title: `Internação · ${code("INT", i.id)}`,
      date: i.dataEntrada,
      status: statusLabel(i.status),
      professional: i.medico.nome,
      text:
        i.historicoQuartos.map((p) => `quarto ${p.quarto.numero}`).join(" → ") +
        (i.dataAlta ? ` · Alta em ${dateLabel(i.dataAlta)}` : " · Internação em andamento"),
      notes: i.observacoes,
      to: `/internacoes/${i.id}`,
    })),
  ].sort((a, b) => `${b.date} ${b.time ?? ""}`.localeCompare(`${a.date} ${a.time ?? ""}`));
  return (
    <>
      <PageHeader
        title="Histórico de atendimentos"
        description="Consultas, emergências, cirurgias e internações registradas durante o cuidado."
        back="/historico"
      />
      <div className="history-profile">
        <Avatar name={patient.nome} />
        <div>
          <h2>{patient.nome}</h2>
          <p>
            CPF: {patient.cpf} · Nascimento: {dateLabel(patient.dataNascimento)}
          </p>
        </div>
        <Link to={`/pacientes/${id}`} className="button secondary">
          Ver cadastro
          <ChevronRight size={16} />
        </Link>
      </div>
      <Panel title="Linha do tempo" subtitle={`${events.length} registros de atendimento`}>
        <div className="timeline">
          {events.length ? (
            events.map((e) => (
              <article className="timeline-event" key={e.key}>
                <span className={`timeline-icon ${e.tone}`}>
                  <e.icon size={19} />
                </span>
                <div className="event-content">
                  <div className="event-top">
                    <span>
                      {dateLabel(e.date)}
                      {e.time && ` · ${e.time}`}
                    </span>
                    <Badge>{e.status}</Badge>
                  </div>
                  <h3>{e.title}</h3>
                  <p>{e.text}</p>
                  <small>{e.professional}</small>
                  {e.notes && (
                    <div className="event-note">
                      <FileText size={15} />
                      <p>{e.notes}</p>
                    </div>
                  )}
                  {e.to && <RowLink to={e.to} label="Ver atendimento completo" />}
                </div>
              </article>
            ))
          ) : (
            <div className="empty-history">
              <FileText size={30} />
              <h3>Nenhum atendimento registrado</h3>
              <p>Este paciente ainda não possui consultas, emergências, cirurgias ou internações.</p>
            </div>
          )}
        </div>
      </Panel>
    </>
  );
}
