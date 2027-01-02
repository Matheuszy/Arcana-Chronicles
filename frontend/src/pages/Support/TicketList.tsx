import Badge, { BadgeTone } from '../../components/ui/Badge';
import { SUPPORT_CATEGORY_LABEL, SUPPORT_STATUS_LABEL, SupportStatus, SupportTicket } from '../../types/support';
import { formatDate } from './formatDate';

export const STATUS_TONE: Record<SupportStatus, BadgeTone> = {
  ABERTO: 'gold',
  EM_ANDAMENTO: 'info',
  RESOLVIDO: 'positive',
};

interface TicketListProps {
  tickets: SupportTicket[];
  selectedId: number | null;
  showAuthor: boolean;
  onSelect: (ticketId: number) => void;
}

export default function TicketList({ tickets, selectedId, showAuthor, onSelect }: TicketListProps) {
  return (
    <ul className="support-list">
      {tickets.map((ticket) => (
        <li key={ticket.id}>
          <button
            type="button"
            className={`support-list-item ${ticket.id === selectedId ? 'is-selected' : ''}`}
            aria-current={ticket.id === selectedId}
            onClick={() => onSelect(ticket.id)}
          >
            <span className="support-list-subject">{ticket.assunto}</span>
            <span className="support-list-meta">
              {SUPPORT_CATEGORY_LABEL[ticket.categoria]}
              {showAuthor && ` · ${ticket.autorNome}`}
              {` · ${formatDate(ticket.atualizadoEm)}`}
            </span>
            <span className="support-list-badges">
              <Badge tone={STATUS_TONE[ticket.status]}>{SUPPORT_STATUS_LABEL[ticket.status]}</Badge>
              {ticket.aguardandoDecisaoDaCapa && <Badge tone="danger">Capa oculta</Badge>}
            </span>
          </button>
        </li>
      ))}
    </ul>
  );
}
