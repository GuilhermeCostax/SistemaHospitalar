import { useState } from "react";
import { BedDouble } from "lucide-react";
import { api, asOptions, query, tiposQuarto, useLoad } from "../api";
import { Badge, LoadState, PageHeader, RowLink, Toolbar } from "../components/UI";
import "../styles/pages/Rooms.css";

const pad = (n) => String(n ?? 0).padStart(2, "0");

export default function Rooms() {
  const [search, setSearch] = useState("");
  const [tipo, setTipo] = useState("");
  const [vagas, setVagas] = useState("");
  // lista filtrada pela API (GET /quartos?disponiveis=&tipo=) e indicadores de ocupacao
  const { data, loading, error, reload } = useLoad(
    () =>
      Promise.all([
        api.get(`/quartos${query({ tipo, disponiveis: vagas === "COM_VAGAS" ? true : "" })}`),
        api.get("/indicadores/quartos"),
      ]),
    [tipo, vagas],
  );
  const [quartos, ind] = data ?? [[], null];
  const rows = quartos.filter((q) => q.numero.toLowerCase().includes(search.toLowerCase()));
  const ocupacao = ind && ind.leitosTotais ? Math.round((ind.leitosOcupados / ind.leitosTotais) * 100) : 0;
  return (
    <>
      <PageHeader
        title="Quartos hospitalares"
        description="Cada espaço preparado para acolher e cuidar."
        action="Cadastrar quarto"
        to="/quartos/novo"
      />
      <LoadState loading={loading && !data} error={error} onRetry={reload} />
      {ind && (
        <div className="summary-strip">
          <span>
            <strong>{pad(ind.totalQuartos)}</strong> quartos cadastrados
          </span>
          <span>
            <strong>{pad(ind.leitosTotais)}</strong> leitos no total
          </span>
          <span>
            <strong>{pad(ind.leitosLivres)}</strong> leitos disponíveis
          </span>
          <span>
            <strong>{ocupacao}%</strong> de ocupação
          </span>
        </div>
      )}
      <Toolbar
        placeholder="Buscar pelo número do quarto"
        search={search}
        onSearch={setSearch}
        filters={[
          { label: "Tipo", value: tipo, onChange: setTipo, options: asOptions(tiposQuarto) },
          {
            label: "Vagas",
            value: vagas,
            onChange: setVagas,
            options: [{ value: "COM_VAGAS", label: "Somente com vagas" }],
          },
        ]}
      />
      <div className="room-grid">
        {rows.map((r) => (
          <section className="room-card" key={r.id}>
            <div className="room-card-top">
              <span className="icon-box teal">
                <BedDouble size={23} />
              </span>
              <Badge>{r.disponivel ? "Disponível" : "Lotado"}</Badge>
            </div>
            <h2>Quarto {r.numero}</h2>
            <p>
              {r.andar} <span>·</span> {tiposQuarto[r.tipo]}
            </p>
            <div className="bed-icons" aria-label={`${r.ocupacao} leitos ocupados de ${r.capacidade}`}>
              {Array.from({ length: r.capacidade }, (_, i) => (
                <span key={i} className={i < r.ocupacao ? "occupied" : ""}>
                  <BedDouble size={26} />
                  <small>{i < r.ocupacao ? "Ocupado" : "Livre"}</small>
                </span>
              ))}
            </div>
            <div className="room-card-bottom">
              <span>
                {r.ocupacao} de {r.capacidade} leitos ocupados
              </span>
              <RowLink to={`/quartos/${r.id}`} />
            </div>
          </section>
        ))}
        {!loading && !rows.length && <p className="empty-row">Nenhum quarto encontrado.</p>}
      </div>
    </>
  );
}
