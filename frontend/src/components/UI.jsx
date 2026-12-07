import "../styles/components/UI.css";
import "../styles/components/Panel.css";
import "../styles/components/Table.css";
import "../styles/components/Person.css";
import "../styles/components/Toolbar.css";
import "../styles/components/Form.css";
import "../styles/components/DetailGrid.css";
import { useState } from "react";
import { Link } from "react-router-dom";
import {
  AlertCircle,
  ArrowLeft,
  ArrowUpRight,
  ChevronRight,
  Info,
  Plus,
  Search,
} from "lucide-react";
export function PageHeader({
  eyebrow = "GESTÃO HOSPITALAR",
  title,
  description,
  action,
  to,
  back,
}) {
  return (
    <div className="page-header">
      <div>
        {back && (
          <Link className="back" to={back}>
            <ArrowLeft size={15} /> Voltar
          </Link>
        )}
        <p className="eyebrow">{eyebrow}</p>
        <h1>{title}</h1>
        <p className="description">{description}</p>
      </div>
      {action && (
        <Link className="button primary" to={to}>
          <Plus size={17} />
          {action}
        </Link>
      )}
    </div>
  );
}
const GREEN = ["Disponível", "Concluída", "Concluído", "Alta realizada", "Confirmada", "Ativo"];
const AMBER = ["Internado", "Em atendimento", "Em andamento", "Ocupado", "Lotado", "Aguardando avaliação"];
const GRAY = ["Cancelada", "Cancelado", "Não compareceu"];
export function Badge({ children }) {
  const tone = GREEN.includes(children)
    ? "green"
    : AMBER.includes(children)
      ? "amber"
      : GRAY.includes(children)
        ? "gray"
        : "blue";
  return (
    <span className={`badge ${tone}`}>
      <span />
      {children}
    </span>
  );
}
export function Avatar({ name, initials, small }) {
  return (
    <span className={`avatar ${small ? "small" : ""}`} aria-label={name}>
      {initials ||
        name
          ?.split(" ")
          .filter((x) => !["Dra.", "Dr."].includes(x))
          .map((x) => x[0])
          .slice(0, 2)
          .join("")}
    </span>
  );
}
export function Person({ name, initials, secondary }) {
  return (
    <div className="person">
      <Avatar name={name} initials={initials} small />
      <div>
        <strong>{name}</strong>
        {secondary && <small>{secondary}</small>}
      </div>
    </div>
  );
}
export function Panel({ title, subtitle, children, to, link = "Ver todos" }) {
  return (
    <section className="panel">
      <div className="panel-heading">
        <div>
          <h2>{title}</h2>
          {subtitle && <p>{subtitle}</p>}
        </div>
        {to && (
          <Link className="text-link" to={to}>
            {link}
            <ArrowUpRight size={15} />
          </Link>
        )}
      </div>
      {children}
    </section>
  );
}
export function Metric({ label, value, caption, icon: Icon, tone = "teal" }) {
  return (
    <div className="metric">
      <div className="metric-top">
        <span>{label}</span>
        <span className={`icon-box ${tone}`}>
          <Icon size={20} />
        </span>
      </div>
      <strong>{value}</strong>
      <small>{caption}</small>
    </div>
  );
}
export function Table({ columns, rows, renderRow, empty = "Nenhum registro encontrado." }) {
  if (!rows.length)
    return (
      <div className="table-scroll">
        <p className="empty-row">{empty}</p>
      </div>
    );
  return (
    <div className="table-scroll">
      <table>
        <thead>
          <tr>
            {columns.map((c) => (
              <th key={c}>{c}</th>
            ))}
          </tr>
        </thead>
        <tbody>{rows.map(renderRow)}</tbody>
      </table>
    </div>
  );
}
export function RowLink({ to, label = "Detalhes" }) {
  return (
    <Link className="row-link" to={to}>
      {label}
      <ChevronRight size={15} />
    </Link>
  );
}
/** Mensagem de erro (tone="error") ou informativa vinda da API. */
export function Notice({ children, tone = "info" }) {
  if (!children) return null;
  return (
    <div className={`preview-note ${tone}`} role={tone === "error" ? "alert" : "status"}>
      {tone === "error" ? <AlertCircle size={16} /> : <Info size={16} />}
      <span>{children}</span>
    </div>
  );
}
/** Estado de carregamento de uma tela: mostra "Carregando" ou o erro com opcao de tentar de novo. */
export function LoadState({ loading, error, onRetry }) {
  if (error)
    return (
      <div className="preview-note error" role="alert">
        <AlertCircle size={16} />
        <span>
          {error.message}{" "}
          {onRetry && (
            <button type="button" className="inline-button" onClick={onRetry}>
              Tentar novamente
            </button>
          )}
        </span>
      </div>
    );
  if (loading)
    return (
      <div className="preview-note">
        <Info size={16} />
        <span>Carregando informações…</span>
      </div>
    );
  return null;
}
/**
 * Busca por texto e filtros (selects). filters: [{ label, value, onChange, options: [{value,label}] }]
 */
export function Toolbar({ placeholder, search, onSearch, filters = [] }) {
  return (
    <div className="toolbar">
      <label className="search">
        <Search size={18} />
        <input
          aria-label={placeholder}
          placeholder={placeholder}
          value={search ?? ""}
          onChange={(e) => onSearch?.(e.target.value)}
        />
      </label>
      <div className="filters">
        {filters.map((f) => (
          <select
            key={f.label}
            aria-label={f.label}
            value={f.value ?? ""}
            onChange={(e) => f.onChange(e.target.value)}
          >
            <option value="">{f.label}: todos</option>
            {f.options.map((o) => (
              <option key={o.value} value={o.value}>
                {o.label}
              </option>
            ))}
          </select>
        ))}
      </div>
    </div>
  );
}
/** Estado de um formulario controlado: values, set(nome, valor) e bind(nome) para os Fields. */
export function useForm(initial) {
  const [values, setValues] = useState(initial);
  const set = (name, value) => setValues((v) => ({ ...v, [name]: value }));
  const bind = (name) => ({ name, value: values[name], onChange: set });
  return { values, set, bind, reset: setValues };
}
export function Field({
  label,
  name,
  type = "text",
  value,
  onChange,
  options,
  wide,
  hint,
  required = true,
  disabled,
  min,
  max,
}) {
  const id = name || label.toLowerCase().replace(/[^a-z0-9]/g, "-");
  const change = (e) => onChange?.(name, e.target.value);
  const common = { id, name, value: value ?? "", onChange: change, required, disabled };
  return (
    <div className={`field ${wide ? "wide" : ""}`}>
      <label htmlFor={id}>
        {label}
        {required && <span className="required"> *</span>}
      </label>
      {options ? (
        <select {...common}>
          <option value="">Selecione uma opção</option>
          {options.map((o) => (
            <option
              key={typeof o === "string" ? o : o.value}
              value={typeof o === "string" ? o : o.value}
            >
              {typeof o === "string" ? o : o.label}
            </option>
          ))}
        </select>
      ) : type === "textarea" ? (
        <textarea {...common} placeholder="Escreva as informações aqui…" rows={4} />
      ) : (
        <input {...common} type={type} placeholder={label} min={min} max={max} />
      )}{" "}
      {hint && <small>{hint}</small>}
    </div>
  );
}
export function FormActions({ back, label = "Salvar cadastro", busy }) {
  return (
    <div className="form-actions">
      <span>* Campos obrigatórios</span>
      <div>
        <Link className="button secondary" to={back}>
          Voltar
        </Link>
        <button className="button primary" type="submit" disabled={busy}>
          {busy ? "Salvando…" : label}
        </button>
      </div>
    </div>
  );
}
export function DetailGrid({ items }) {
  return (
    <dl className="detail-grid">
      {items.map(([label, value]) => (
        <div key={label}>
          <dt>{label}</dt>
          <dd>{value ?? "Não informado"}</dd>
        </div>
      ))}
    </dl>
  );
}
