import "../styles/pages/RecordDetail.css";
import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { BedDouble, CalendarDays, CheckCircle2, FileText, PlayCircle, Stethoscope, Users } from "lucide-react";
import {
  api,
  atuacao,
  categorias,
  code,
  dateLabel,
  especialidades,
  modalidades,
  statusLabel,
  timeLabel,
  tiposQuarto,
  useLoad,
} from "../api";
import { Avatar, Badge, DetailGrid, LoadState, Notice, PageHeader, Panel, RowLink } from "../components/UI";
import NotFound from "./NotFound";

const removiveis = ["pacientes", "profissionais", "quartos"];

// dados extras de cada tela de detalhe
const relacionados = {
  quartos: (id) => api.get(`/internacoes?status=EM_ANDAMENTO&quartoId=${id}`),
  profissionais: (id) => api.get(`/atendimentos?profissionalId=${id}&ordenarPor=DATA_DESC`),
};

export default function RecordDetail({ type }) {
  const { id } = useParams();
  const navigate = useNavigate();
  const { data, loading, error, reload } = useLoad(
    () => Promise.all([api.get(`/${type}/${id}`), relacionados[type]?.(id) ?? Promise.resolve(null)]),
    [type, id],
  );
  const [erro, setErro] = useState(null);
  const [busy, setBusy] = useState(false);

  if (error?.status === 404) return <NotFound />;
  if (!data)
    return (
      <>
        <PageHeader title="Carregando…" back={`/${type}`} />
        <LoadState loading={loading} error={error} onRetry={reload} />
      </>
    );
  const [r, extra] = data;

  async function executar(acao) {
    setErro(null);
    setBusy(true);
    try {
      await acao();
      reload();
    } catch (err) {
      setErro(err.message);
    } finally {
      setBusy(false);
    }
  }

  const mudarSituacao = (situacao) => executar(() => api.put(`/consultas/${id}/situacao`, { situacao }));

  async function excluir() {
    if (!window.confirm("Excluir este registro do banco de dados?")) return;
    setErro(null);
    setBusy(true);
    try {
      await api.remove(`/${type}/${id}`);
      navigate(`/${type}`);
    } catch (err) {
      setErro(err.message);
      setBusy(false);
    }
  }

  const isPerson = ["pacientes", "profissionais"].includes(type);
  const title = isPerson
    ? r.nome
    : type === "quartos"
      ? `Quarto ${r.numero}`
      : type === "consultas"
        ? `Consulta ${code("CON", r.id)}`
        : `Internação ${code("INT", r.id)}`;
  const status =
    type === "consultas"
      ? statusLabel(r.situacao)
      : type === "internacoes"
        ? statusLabel(r.status)
        : type === "quartos"
          ? r.disponivel
            ? "Disponível"
            : "Lotado"
          : null;
  const items = detalhes(type, r);
  const ativa = type === "consultas" && ["AGENDADA", "CONFIRMADA", "EM_ATENDIMENTO"].includes(r.situacao);

  return (
    <>
      <PageHeader
        title={title}
        description={
          isPerson
            ? "Informações completas do cadastro e dos atendimentos."
            : "Informações e acompanhamento do registro hospitalar."
        }
        back={`/${type}`}
      />
      <Notice tone="error">{erro}</Notice>
      <div className="detail-layout">
        <div>
          <Panel title="Informações do registro">
            <div className="record-hero">
              {isPerson ? (
                <Avatar name={r.nome} />
              ) : (
                <span className="record-icon">
                  {type === "consultas" ? <CalendarDays size={28} /> : <BedDouble size={28} />}
                </span>
              )}
              <div>
                <h2>{title}</h2>
                <p>
                  {isPerson
                    ? r.email ?? "Sem e-mail cadastrado"
                    : type === "quartos"
                      ? `${r.andar ?? ""} · ${tiposQuarto[r.tipo]}`
                      : "Registro de atendimento"}
                </p>
              </div>
              {status && <Badge>{status}</Badge>}
            </div>
            <DetailGrid items={items} />
          </Panel>
          {r.observacoes && (
            <Panel title="Observações médicas">
              <p className="notes-text">{r.observacoes}</p>
            </Panel>
          )}
          {type === "internacoes" && (
            <Panel title="Histórico de quartos" subtitle="Datas de entrada e saída em cada quarto utilizado">
              {r.historicoQuartos.map((p, i) => (
                <div className="related-row" key={i}>
                  <span>
                    <strong>Quarto {p.quarto.numero}</strong> · entrada em {dateLabel(p.dataEntrada)}
                    {p.dataSaida ? `, saída em ${dateLabel(p.dataSaida)}` : ""}
                  </span>
                  <Badge>{p.atual ? "Atual" : "Encerrada"}</Badge>
                </div>
              ))}
            </Panel>
          )}
          {type === "quartos" && (
            <Panel title="Pacientes neste quarto" subtitle="Internações em andamento">
              {extra.length ? (
                extra.map((a) => (
                  <div className="related-row" key={a.id}>
                    <span>{a.paciente.nome}</span>
                    <RowLink to={`/internacoes/${a.id}`} label={code("INT", a.id)} />
                  </div>
                ))
              ) : (
                <p className="notes-text">Nenhum paciente internado neste quarto.</p>
              )}
            </Panel>
          )}
          {type === "profissionais" && (
            <Panel title="Atendimentos do profissional" subtitle={`${extra.length} registro(s)`}>
              {extra.length ? (
                extra.map((a) => (
                  <div className="related-row" key={`${a.modalidade}-${a.id}`}>
                    <span>
                      {dateLabel(a.data)} · {timeLabel(a.hora)} · {modalidades[a.modalidade]} · {a.paciente.nome}
                    </span>
                    <Badge>{statusLabel(a.situacaoAtual)}</Badge>
                  </div>
                ))
              ) : (
                <p className="notes-text">Nenhum atendimento registrado.</p>
              )}
            </Panel>
          )}
        </div>
        <div>
          <Panel title="Ações do registro">
            <div className="action-list">
              {type !== "consultas" && !(type === "internacoes" && r.status !== "EM_ANDAMENTO") && (
                <Link to={`/${type}/${id}/editar`}>
                  <FileText size={18} />
                  Editar informações
                </Link>
              )}
              {type === "pacientes" && (
                <>
                  <Link to={`/historico/${id}`}>
                    <FileText size={18} />
                    Histórico médico
                  </Link>
                  <Link to="/consultas/novo">
                    <CalendarDays size={18} />
                    Agendar consulta
                  </Link>
                  <Link to="/internacoes/novo">
                    <BedDouble size={18} />
                    Registrar internação
                  </Link>
                </>
              )}
              {type === "profissionais" && (
                <Link to="/disponibilidade">
                  <Stethoscope size={18} />
                  Ver disponibilidade
                </Link>
              )}
              {type === "consultas" && r.situacao === "AGENDADA" && (
                <button className="neutral" disabled={busy} onClick={() => mudarSituacao("CONFIRMADA")}>
                  <CheckCircle2 size={18} />
                  Confirmar consulta
                </button>
              )}
              {type === "consultas" && r.situacao === "CONFIRMADA" && (
                <button className="neutral" disabled={busy} onClick={() => mudarSituacao("EM_ATENDIMENTO")}>
                  <PlayCircle size={18} />
                  Iniciar atendimento
                </button>
              )}
              {type === "consultas" && r.situacao === "EM_ATENDIMENTO" && (
                <Link to={`/consultas/${id}/finalizar`}>
                  <FileText size={18} />
                  Finalizar atendimento
                </Link>
              )}
              {type === "consultas" && ["EM_ATENDIMENTO", "CONCLUIDA"].includes(r.situacao) && (
                <Link to={`/consultas/${id}/editar`}>
                  <FileText size={18} />
                  Registrar observações
                </Link>
              )}
              {type === "consultas" && ["AGENDADA", "CONFIRMADA"].includes(r.situacao) && (
                <>
                  <Link to={`/consultas/${id}/remarcar`}>
                    <CalendarDays size={18} />
                    Remarcar consulta
                  </Link>
                  <button className="neutral" disabled={busy} onClick={() => mudarSituacao("NAO_COMPARECEU")}>
                    <Users size={18} />
                    Paciente não compareceu
                  </button>
                </>
              )}
              {ativa && (
                <Link className="danger-link" to={`/consultas/${id}/cancelar`}>
                  Cancelar consulta
                </Link>
              )}
              {type === "internacoes" && r.status === "EM_ANDAMENTO" && (
                <>
                  <Link to={`/internacoes/${id}/trocar-quarto`}>
                    <BedDouble size={18} />
                    Trocar quarto
                  </Link>
                  <Link to={`/internacoes/${id}/alta`}>
                    <Users size={18} />
                    Registrar alta
                  </Link>
                </>
              )}
              {removiveis.includes(type) && (
                <button disabled={busy} onClick={excluir}>
                  Excluir registro
                </button>
              )}
            </div>
          </Panel>
          <div className="info-card">
            <span className="icon-box teal">
              <FileText size={20} />
            </span>
            <h3>Informação que acompanha.</h3>
            <p>O histórico reúne consultas, internações e observações em um só lugar.</p>
          </div>
        </div>
      </div>
    </>
  );
}

function detalhes(type, r) {
  switch (type) {
    case "pacientes":
      return [
        ["Nome", r.nome],
        ["CPF", r.cpf],
        ["Data de nascimento", dateLabel(r.dataNascimento)],
        ["Telefone", r.telefone],
        ["E-mail", r.email],
        ["Endereço", r.endereco],
      ];
    case "profissionais":
      return [
        ["Nome", r.nome],
        ["Registro profissional", r.registro],
        ["Categoria", categorias[r.categoria]],
        [r.categoria === "CIRURGIAO" ? "Área cirúrgica" : "Especialidade", atuacao(r)],
        ["Telefone", r.telefone],
        ["E-mail", r.email],
      ];
    case "consultas":
      return [
        ["Código do atendimento", code("CON", r.id)],
        ["Tipo", modalidades[r.modalidade]],
        ["Paciente", <Link to={`/pacientes/${r.paciente.id}`}>{r.paciente.nome}</Link>],
        ["Profissional responsável", <Link to={`/profissionais/${r.medico.id}`}>{r.medico.nome}</Link>],
        ...(r.especialidade ? [["Especialidade", especialidades[r.especialidade]]] : []),
        ["Data", dateLabel(r.data)],
        ["Horário", timeLabel(r.hora)],
        ["Motivo da consulta", r.motivo],
        ...(r.consultaOrigemId
          ? [["Remarcada de", <Link to={`/consultas/${r.consultaOrigemId}`}>{code("CON", r.consultaOrigemId)}</Link>]]
          : []),
        ...(r.remarcadaParaId
          ? [["Remarcada para", <Link to={`/consultas/${r.remarcadaParaId}`}>{code("CON", r.remarcadaParaId)}</Link>]]
          : []),
      ];
    case "internacoes":
      return [
        ["Código do atendimento", code("INT", r.id)],
        ["Paciente", <Link to={`/pacientes/${r.paciente.id}`}>{r.paciente.nome}</Link>],
        ["Profissional responsável", <Link to={`/profissionais/${r.medico.id}`}>{r.medico.nome}</Link>],
        ["Quarto atual", <Link to={`/quartos/${r.quarto.id}`}>{r.quarto.numero}</Link>],
        ["Data de entrada", dateLabel(r.dataEntrada)],
        ["Data prevista de alta", dateLabel(r.previsaoAlta)],
        ["Data efetiva de alta", dateLabel(r.dataAlta)],
      ];
    default:
      return [
        ["Número de identificação", r.numero],
        ["Andar", r.andar],
        ["Tipo", tiposQuarto[r.tipo]],
        ["Capacidade máxima", `${r.capacidade} paciente(s)`],
        ["Ocupação atual", `${r.ocupacao} paciente(s)`],
        ["Vagas disponíveis", r.vagasDisponiveis],
        ["Diária", r.valorDiaria?.toLocaleString("pt-BR", { style: "currency", currency: "BRL" })],
      ];
  }
}
