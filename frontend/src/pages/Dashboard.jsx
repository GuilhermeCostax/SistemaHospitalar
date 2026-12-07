import "../styles/pages/Dashboard.css";
import { Link } from "react-router-dom";
import {
  ArrowRight,
  BedDouble,
  CalendarDays,
  Check,
  ClipboardList,
  Clock3,
  Plus,
  Stethoscope,
  Users,
} from "lucide-react";
import { api, categorias, modalidades, query, statusLabel, timeLabel, today, useLoad } from "../api";
import { Badge, LoadState, Metric, PageHeader, Panel, Person, RowLink, Table } from "../components/UI";

const pad = (n) => String(n ?? 0).padStart(2, "0");
const inicioDoMes = () => `${today().slice(0, 8)}01`;
const dataPorExtenso = () =>
  new Date().toLocaleDateString("pt-BR", { weekday: "long", day: "2-digit", month: "long", year: "numeric" });

export default function Dashboard() {
  const hoje = today();
  const { data, loading, error, reload } = useLoad(
    () =>
      Promise.all([
        api.get("/pacientes"),
        api.get("/profissionais"),
        api.get(`/consultas${query({ de: hoje, ate: hoje, ordenarPor: "DATA" })}`),
        api.get("/internacoes?status=EM_ANDAMENTO"),
        api.get("/quartos"),
        // indicadores gerenciais do mes corrente
        api.get(`/indicadores${query({ de: inicioDoMes(), ate: hoje })}`),
        api.get("/emergencias?status=AGUARDANDO_AVALIACAO&ordenarPor=PRIORIDADE"),
      ]),
    [hoje],
  );
  const [pacientes, profissionais, consultasHoje, ativas, quartos, painel, fila] = data ?? [[], [], [], [], [], null, []];
  const ind = painel?.quartos;
  const capacity = ind?.leitosTotais ?? 0;
  const occupied = ind?.leitosOcupados ?? 0;
  const percent = capacity ? Math.round((occupied / capacity) * 100) : 0;
  const emAtendimento = consultasHoje.filter((c) => c.situacao === "EM_ATENDIMENTO").length;
  return (
    <>
      <PageHeader
        eyebrow="SEU HOSPITAL, EM UM SÓ LUGAR"
        title="Visão geral"
        description="Bem-vindo, Guilherme. Acompanhe a rotina de cuidado do hospital."
        action="Agendar consulta"
        to="/consultas/novo"
      />
      <div className="date-line">
        <CalendarDays size={15} />
        {dataPorExtenso()}
        <span>•</span>Dados do banco do sistema
      </div>
      <LoadState loading={loading && !data} error={error} onRetry={reload} />
      <section className="welcome-banner">
        <div>
          <span className="banner-tag">
            <span />
            PAINEL DO HOSPITAL
          </span>
          <h2>
            Cuidar começa com
            <br />
            uma boa organização.
          </h2>
          <p>
            Pacientes, equipe e atendimentos conectados
            <br className="desktop-break" /> para uma rotina mais tranquila.
          </p>
          <Link to="/disponibilidade">
            Consultar disponibilidade <ArrowRight size={16} />
          </Link>
        </div>
        <div className="banner-art" aria-hidden="true">
          <div className="art-orbit orbit-one" />
          <div className="art-orbit orbit-two" />
          <div className="art-cross">
            <Plus size={100} strokeWidth={3} />
          </div>
          <span className="art-chip chip-heart">
            <Stethoscope size={22} />
          </span>
          <span className="art-chip chip-check">
            <Check size={20} /> Cuidado em primeiro lugar
          </span>
          <span className="art-dot dot-one" />
          <span className="art-dot dot-two" />
        </div>
      </section>
      <div className="metrics">
        <Metric
          label="Pacientes cadastrados"
          value={pad(pacientes.length)}
          caption="Pessoas no centro do cuidado"
          icon={Users}
        />
        <Metric
          label="Consultas hoje"
          value={pad(consultasHoje.length)}
          caption={`${emAtendimento} atendimento(s) em andamento`}
          icon={CalendarDays}
          tone="blue"
        />
        <Metric
          label="Internações ativas"
          value={pad(ativas.length)}
          caption="Acompanhamento contínuo"
          icon={BedDouble}
          tone="orange"
        />
        <Metric
          label="Profissionais"
          value={pad(profissionais.length)}
          caption={`${fila.length} emergência(s) aguardando avaliação`}
          icon={Stethoscope}
          tone="purple"
        />
      </div>
      <div className="dashboard-grid">
        <Panel title="Agenda do dia" subtitle={dataPorExtenso()} to="/consultas" link="Ver agenda">
          <Table
            columns={["Horário", "Paciente / profissional", "Situação", ""]}
            rows={consultasHoje}
            empty="Nenhuma consulta para hoje."
            renderRow={(c) => (
              <tr key={c.id}>
                <td>
                  <span className="time">
                    <Clock3 size={14} />
                    {timeLabel(c.hora)}
                  </span>
                </td>
                <td>
                  <Person name={c.paciente.nome} secondary={c.medico.nome} />
                </td>
                <td>
                  <Badge>{statusLabel(c.situacao)}</Badge>
                </td>
                <td>
                  <RowLink to={`/consultas/${c.id}`} label="Ver" />
                </td>
              </tr>
            )}
          />
          <div className="panel-footer">
            <span>{consultasHoje.length} consulta(s) prevista(s) para hoje</span>
            <Link to="/consultas/novo">
              <Plus size={14} />
              Nova consulta
            </Link>
          </div>
        </Panel>
        <Panel title="Ocupação de quartos" subtitle="Disponibilidade dos leitos" to="/quartos" link="Ver quartos">
          <div className="occupancy">
            <div className="occupancy-value">
              <strong>
                {percent}
                <small>%</small>
              </strong>
              <span>de ocupação</span>
            </div>
            <div className="occupancy-track">
              <span style={{ width: `${percent}%` }} />
            </div>
            <div className="occupancy-legend">
              <span>
                <i />
                Ocupados <strong>{occupied}</strong>
              </span>
              <span>
                <i />
                Disponíveis <strong>{capacity - occupied}</strong>
              </span>
            </div>
            <div className="room-summary">
              {quartos.slice(0, 3).map((r) => (
                <div key={r.id}>
                  <span className="room-mini-icon">
                    <BedDouble size={16} />
                  </span>
                  <div>
                    <strong>Quarto {r.numero}</strong>
                    <small>
                      {r.andar} · {r.ocupacao}/{r.capacidade} leitos
                    </small>
                  </div>
                  <Badge>{r.disponivel ? "Disponível" : "Lotado"}</Badge>
                </div>
              ))}
            </div>
          </div>
        </Panel>
      </div>
      {painel && (
        <div className="dashboard-grid">
          <Panel
            title="Atendimentos por modalidade"
            subtitle={`Consultas realizadas no mês: ${painel.consultasRealizadas.quantidade}`}
          >
            <div className="occupancy">
              <div className="room-summary">
                {Object.entries(painel.atendimentosPorModalidade).map(([m, n]) => (
                  <div key={m}>
                    <span className="room-mini-icon">
                      <ClipboardList size={16} />
                    </span>
                    <div>
                      <strong>{modalidades[m] ?? m}</strong>
                      <small>no período</small>
                    </div>
                    <Badge>{`${n}`}</Badge>
                  </div>
                ))}
              </div>
            </div>
          </Panel>
          <Panel title="Atendimentos por profissional" subtitle="Indicador gerencial do mês" to="/profissionais" link="Ver equipe">
            <div className="occupancy">
              <div className="room-summary">
                {painel.atendimentosPorProfissional.map((p) => (
                  <div key={p.profissionalId}>
                    <span className="room-mini-icon">
                      <Stethoscope size={16} />
                    </span>
                    <div>
                      <strong>{p.nome}</strong>
                      <small>{categorias[p.categoria] ?? p.categoria}</small>
                    </div>
                    <Badge>{`${p.quantidade}`}</Badge>
                  </div>
                ))}
              </div>
            </div>
          </Panel>
        </div>
      )}
      <Panel title="Acesso rápido" subtitle="O que você precisa fazer agora?">
        <div className="quick-actions">
          {[
            ["Cadastrar paciente", "Organize os dados de um novo paciente", "/pacientes/novo", Users],
            ["Registrar internação", "Prepare um novo acolhimento", "/internacoes/novo", BedDouble],
            ["Consultar histórico", "Veja a jornada de cada paciente", "/historico", ClipboardList],
          ].map(([title, desc, path, Icon]) => (
            <Link key={path} to={path}>
              <span className="quick-icon">
                <Icon size={22} />
              </span>
              <div>
                <strong>{title}</strong>
                <small>{desc}</small>
              </div>
              <ArrowRight size={18} />
            </Link>
          ))}
        </div>
      </Panel>
    </>
  );
}
