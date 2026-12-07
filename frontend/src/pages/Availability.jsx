import { useState } from "react";
import { Link } from "react-router-dom";
import { BedDouble } from "lucide-react";
import { api, atuacao, dateLabel, modalidades, query, tiposQuarto, today, useLoad } from "../api";
import { Badge, LoadState, PageHeader, Panel, Person, RowLink } from "../components/UI";
import "../styles/pages/Availability.css";

const SLOTS = ["08:00", "08:30", "09:00", "09:30", "10:00", "10:30", "11:00", "11:30", "14:00", "14:30", "15:00", "15:30"];
const SLOT_MIN = 30;
// situacoes que ja nao reservam horario na agenda
const LIBERADOS = ["CANCELADA", "NAO_COMPARECEU", "CANCELADO"];

const minutos = (hora) => {
  const [h, m] = hora.split(":").map(Number);
  return h * 60 + m;
};
const duracao = (a) => (a.modalidade === "PROCEDIMENTO_CIRURGICO" ? a.duracaoMinutos : 30);

export default function Availability() {
  const [dia, setDia] = useState(today());
  // atendimentos do dia de todas as modalidades: GET /atendimentos?de=&ate=
  const { data, loading, error, reload } = useLoad(
    () =>
      Promise.all([
        api.get("/profissionais"),
        api.get(`/atendimentos${query({ de: dia, ate: dia })}`),
        api.get("/quartos"),
      ]),
    [dia],
  );
  const [profissionais, atendimentos, quartos] = data ?? [[], [], []];
  const agenda = atendimentos.filter(
    (a) => a.modalidade !== "EMERGENCIA" && a.profissional && !LIBERADOS.includes(a.situacaoAtual),
  );
  // o horario esta ocupado se algum atendimento do profissional se sobrepoe ao intervalo do slot
  const ocupante = (p, slot) => {
    const ini = minutos(slot);
    return agenda.find((a) => {
      if (a.profissional.id !== p.id) return false;
      const inicio = minutos(a.hora);
      return inicio < ini + SLOT_MIN && ini < inicio + duracao(a);
    });
  };
  const leitosLivres = quartos.reduce((n, q) => n + q.vagasDisponiveis, 0);
  return (
    <>
      <PageHeader title="Disponibilidade" description="Visualize horários de atendimento e vagas para internação." />
      <LoadState loading={loading && !data} error={error} onRetry={reload} />
      <div className="availability-grid">
        <Panel title="Agenda dos profissionais" subtitle={`${dateLabel(dia)} · consultas e cirurgias agendadas`}>
          <div className="availability-date">
            <label htmlFor="agenda-date">Data de referência</label>
            <input id="agenda-date" type="date" value={dia} onChange={(e) => e.target.value && setDia(e.target.value)} />
          </div>
          {profissionais.map((p) => (
            <div className="availability-professional" key={p.id}>
              <div className="availability-person">
                <Person name={p.nome} secondary={atuacao(p)} />
                <RowLink to={`/profissionais/${p.id}`} label="Perfil" />
              </div>
              <div className="slots">
                {SLOTS.map((t) => {
                  const a = ocupante(p, t);
                  return (
                    <span
                      className={a ? "taken" : "free"}
                      key={t}
                      title={a ? `${modalidades[a.modalidade]} · ${a.paciente.nome}` : "Horário livre"}
                    >
                      {t}
                      <small>{a ? "Agendado" : "Livre"}</small>
                    </span>
                  );
                })}
              </div>
            </div>
          ))}
          <div className="availability-foot">
            <span className="status-dot" />
            Horários livres
            <span className="status-dot muted" />
            Horários agendados
          </div>
        </Panel>
        <Panel title="Vagas por quarto" subtitle={`${leitosLivres} leito(s) disponível(is) para acolhimento`}>
          <div className="vacancy-list">
            {quartos.map((r) => (
              <Link to={`/quartos/${r.id}`} key={r.id}>
                <span className="icon-box teal">
                  <BedDouble size={18} />
                </span>
                <div>
                  <strong>Quarto {r.numero}</strong>
                  <small>
                    {r.andar} · {tiposQuarto[r.tipo]} · Capacidade: {r.capacidade}
                  </small>
                </div>
                <Badge>{r.disponivel ? `${r.vagasDisponiveis} livre(s)` : "Lotado"}</Badge>
              </Link>
            ))}
          </div>
          <div className="panel-footer">Quartos lotados não aceitam novas internações.</div>
        </Panel>
      </div>
    </>
  );
}
