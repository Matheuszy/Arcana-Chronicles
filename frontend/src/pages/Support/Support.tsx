import { useCallback, useEffect, useState } from 'react';
import Select from '../../components/ui/Select';
import Tabs, { panelId, tabId } from '../../components/ui/Tabs';
import { EmptyState, ErrorState, LoadingState } from '../../components/ui/States';
import { useRootAccess } from '../../hooks/useRootAccess';
import { useOpenTicketCount } from '../../hooks/useOpenTicketCount';
import { supportService } from '../../services/supportService';
import {
  SUPPORT_CATEGORY_LABEL,
  SUPPORT_STATUS_LABEL,
  SupportCategory,
  SupportStatus,
  SupportTicket,
} from '../../types/support';
import NewTicketForm from './NewTicketForm';
import TicketDetail from './TicketDetail';
import TicketList from './TicketList';
import './Support.css';

type SupportTab = 'MEUS' | 'CENTRAL';
type StatusFilter = SupportStatus | 'TODOS';
type CategoryFilter = SupportCategory | 'TODAS';

const TAB_GROUP = 'support';
const STATUS_FILTERS: StatusFilter[] = ['ABERTO', 'EM_ANDAMENTO', 'RESOLVIDO', 'TODOS'];
const CATEGORY_FILTERS: CategoryFilter[] = ['TODAS', 'DENUNCIA_CAPA', 'DENUNCIA_USUARIO', 'BUG', 'SUGESTAO', 'OUTRO'];

export default function Support() {
  const { isRoot } = useRootAccess();
  const openCount = useOpenTicketCount(isRoot);
  const [tab, setTab] = useState<SupportTab>('MEUS');
  const [tickets, setTickets] = useState<SupportTicket[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [creating, setCreating] = useState(false);
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('ABERTO');
  const [categoryFilter, setCategoryFilter] = useState<CategoryFilter>('TODAS');

  const central = isRoot && tab === 'CENTRAL';

  const fetchTickets = useCallback(
    () =>
      central
        ? supportService.panelTickets(
            statusFilter === 'TODOS' ? undefined : statusFilter,
            categoryFilter === 'TODAS' ? undefined : categoryFilter,
          )
        : supportService.myTickets(),
    [central, statusFilter, categoryFilter],
  );

  const reload = useCallback(() => {
    setLoading(true);
    setLoadError(null);
    fetchTickets()
      .then(setTickets)
      .catch((e: unknown) => setLoadError(e instanceof Error ? e.message : 'Erro ao carregar os chamados.'))
      .finally(() => setLoading(false));
  }, [fetchTickets]);

  const refresh = useCallback(() => {
    fetchTickets()
      .then(setTickets)
      .catch(() => undefined);
  }, [fetchTickets]);

  useEffect(reload, [reload]);

  useEffect(() => {
    setSelectedId(null);
    setCreating(false);
  }, [tab]);

  const renderList = () => {
    if (loading) return <LoadingState label="Buscando chamados..." />;
    if (loadError) return <ErrorState title="Não foi possível carregar" message={loadError} onRetry={reload} />;
    if (tickets.length === 0) {
      return (
        <EmptyState title={central ? 'Nenhum chamado com esses filtros.' : 'Você ainda não abriu chamados.'}>
          {central ? 'Tente outro status ou categoria.' : 'Se algo der errado ou tiver uma ideia, conte pra gente.'}
        </EmptyState>
      );
    }
    return (
      <TicketList
        tickets={tickets}
        selectedId={selectedId}
        showAuthor={central}
        onSelect={(ticketId) => {
          setCreating(false);
          setSelectedId(ticketId);
        }}
      />
    );
  };

  const renderDetail = () => {
    if (creating) {
      return (
        <NewTicketForm
          onCancel={() => setCreating(false)}
          onCreated={(detail) => {
            setCreating(false);
            setSelectedId(detail.chamado.id);
            refresh();
          }}
        />
      );
    }
    if (selectedId === null) {
      return (
        <p className="support-placeholder">
          {central ? 'Escolha um chamado para responder.' : 'Escolha um chamado ou abra um novo.'}
        </p>
      );
    }
    return <TicketDetail key={selectedId} ticketId={selectedId} central={central} onChanged={refresh} />;
  };

  return (
    <section className="page support-page">
      <header className="page-head">
        <div>
          <p className="eyebrow">Fale com a equipe</p>
          <h1>Suporte</h1>
        </div>
        {!central && (
          <button
            className="btn btn-primary"
            onClick={() => {
              setSelectedId(null);
              setCreating(true);
            }}
          >
            + Novo chamado
          </button>
        )}
      </header>

      {isRoot && (
        <Tabs
          tabs={[
            { id: 'MEUS', label: 'Meus chamados' },
            { id: 'CENTRAL', label: 'Central', badge: openCount },
          ]}
          active={tab}
          onChange={setTab}
          label="Área do suporte"
          idPrefix={TAB_GROUP}
        />
      )}

      <div
        className="support-layout"
        role={isRoot ? 'tabpanel' : undefined}
        id={isRoot ? panelId(TAB_GROUP, tab) : undefined}
        aria-labelledby={isRoot ? tabId(TAB_GROUP, tab) : undefined}
      >
        <aside className="support-sidebar">
          {central && (
            <div className="support-filters">
              <div className="filters" role="group" aria-label="Filtrar por status">
                {STATUS_FILTERS.map((status) => (
                  <button
                    key={status}
                    type="button"
                    className={`chip ${statusFilter === status ? 'active' : ''}`}
                    aria-pressed={statusFilter === status}
                    onClick={() => setStatusFilter(status)}
                  >
                    {status === 'TODOS' ? 'Todos' : SUPPORT_STATUS_LABEL[status]}
                  </button>
                ))}
              </div>
              <Select
                label="Categoria"
                compact
                value={categoryFilter}
                options={CATEGORY_FILTERS.map((value) => ({
                  value,
                  label: value === 'TODAS' ? 'Todas as categorias' : SUPPORT_CATEGORY_LABEL[value],
                }))}
                onChange={setCategoryFilter}
              />
            </div>
          )}
          {renderList()}
        </aside>
        <div className="support-main">{renderDetail()}</div>
      </div>
    </section>
  );
}
