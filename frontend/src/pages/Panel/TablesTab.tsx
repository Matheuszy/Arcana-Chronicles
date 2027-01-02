import { useEffect, useState } from 'react';
import Badge from '../../components/ui/Badge';
import { EmptyState, ErrorState, LoadingState } from '../../components/ui/States';
import { useToast } from '../../components/ui/Toast';
import { panelService } from '../../services/panelService';
import { Page, PanelTable } from '../../types/panel';
import { TABLE_STATUS_LABEL } from '../../types/table';
import { formatDate } from '../Support/formatDate';
import Pager from './Pager';
import ReasonDialog from './ReasonDialog';

const SEARCH_DELAY_MS = 300;

type TableAction = 'close' | 'delete' | 'cover';

interface PendingAction {
  kind: TableAction;
  table: PanelTable;
}

const ACTION_TEXT: Record<
  TableAction,
  { title: (table: PanelTable) => string; warning: (table: PanelTable) => string; confirm: string; done: string }
> = {
  close: {
    title: (table) => `Encerrar "${table.nome}"?`,
    warning: (table) =>
      table.sessaoAtiva
        ? 'A sessão ao vivo cai agora e a mesa fica encerrada para sempre. Os jogadores veem um aviso da equipe.'
        : 'A mesa fica encerrada para sempre e não aceita mais sessões.',
    confirm: 'Encerrar mesa',
    done: 'Mesa encerrada.',
  },
  delete: {
    title: (table) => `Excluir "${table.nome}"?`,
    warning: (table) =>
      `A mesa de ${table.mestre} é apagada com combates, notas e vínculos.` +
      (table.sessaoAtiva ? ' A sessão ao vivo cai agora.' : '') +
      ' Não tem volta.',
    confirm: 'Excluir para sempre',
    done: 'Mesa excluída.',
  },
  cover: {
    title: (table) => `Remover a capa de "${table.nome}"?`,
    warning: () => 'A capa é apagada e as denúncias pendentes dela são encerradas como removidas.',
    confirm: 'Remover capa',
    done: 'Capa removida.',
  },
};

export default function TablesTab() {
  const { notify } = useToast();
  const [search, setSearch] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [page, setPage] = useState(0);
  const [result, setResult] = useState<Page<PanelTable> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [attempt, setAttempt] = useState(0);
  const [pending, setPending] = useState<PendingAction | null>(null);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setAppliedSearch(search.trim());
      setPage(0);
    }, SEARCH_DELAY_MS);
    return () => window.clearTimeout(timer);
  }, [search]);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    panelService
      .tables(appliedSearch, page)
      .then((loaded) => {
        if (active) setResult(loaded);
      })
      .catch((e: unknown) => {
        if (active) setError(e instanceof Error ? e.message : 'Erro ao carregar as mesas.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [appliedSearch, page, attempt]);

  const reload = () => setAttempt((n) => n + 1);

  const run = async (action: PendingAction, reason: string) => {
    const id = action.table.id;
    if (action.kind === 'close') await panelService.closeTable(id, reason);
    else if (action.kind === 'delete') await panelService.deleteTable(id, reason);
    else await panelService.removeTableCover(id, reason);
    setPending(null);
    notify(ACTION_TEXT[action.kind].done, 'success');
    reload();
  };

  const renderCover = (table: PanelTable) => {
    if (!table.temCapa) return '—';
    return table.capaOculta ? <Badge tone="danger">Oculta</Badge> : 'Sim';
  };

  const renderBody = () => {
    if (error) return <ErrorState title="Não foi possível carregar" message={error} onRetry={reload} />;
    if (loading && !result) return <LoadingState label="Buscando mesas..." />;
    if (!result || result.itens.length === 0) {
      return <EmptyState title={appliedSearch ? 'Nenhuma mesa encontrada.' : 'Nenhuma mesa ainda.'} />;
    }
    return (
      <>
        <div className="panel-table-scroll" aria-busy={loading}>
          <table className="panel-table">
            <thead>
              <tr>
                <th scope="col">Mesa</th>
                <th scope="col">Mestre</th>
                <th scope="col">Status</th>
                <th scope="col">Jogadores</th>
                <th scope="col">Capa</th>
                <th scope="col">Criada</th>
                <th scope="col">Ações</th>
              </tr>
            </thead>
            <tbody>
              {result.itens.map((table) => (
                <tr key={table.id}>
                  <th scope="row">
                    {table.nome} {table.sessaoAtiva && <Badge tone="positive">Ao vivo</Badge>}
                  </th>
                  <td>{table.mestre}</td>
                  <td>{TABLE_STATUS_LABEL[table.status]}</td>
                  <td>{table.jogadores}</td>
                  <td>{renderCover(table)}</td>
                  <td>{formatDate(table.criadaEm)}</td>
                  <td>
                    <span className="panel-row-actions">
                      {table.status !== 'ENCERRADA' && (
                        <button type="button" className="btn btn-ghost" onClick={() => setPending({ kind: 'close', table })}>
                          Encerrar
                        </button>
                      )}
                      {table.temCapa && (
                        <button type="button" className="btn btn-ghost" onClick={() => setPending({ kind: 'cover', table })}>
                          Remover capa
                        </button>
                      )}
                      <button type="button" className="btn btn-danger" onClick={() => setPending({ kind: 'delete', table })}>
                        Excluir
                      </button>
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <Pager page={result.pagina} totalPages={result.totalPaginas} onChange={setPage} />
      </>
    );
  };

  return (
    <div className="panel-tables">
      <div className="panel-toolbar">
        <input
          type="search"
          className="table-search"
          value={search}
          maxLength={100}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Buscar por nome da mesa ou do mestre"
          aria-label="Buscar mesas"
        />
        {result && (
          <p className="panel-note" role="status">
            {result.total} {result.total === 1 ? 'mesa' : 'mesas'}
          </p>
        )}
      </div>
      {renderBody()}
      {pending && (
        <ReasonDialog
          title={ACTION_TEXT[pending.kind].title(pending.table)}
          warning={ACTION_TEXT[pending.kind].warning(pending.table)}
          confirmLabel={ACTION_TEXT[pending.kind].confirm}
          onSubmit={(reason) => run(pending, reason)}
          onClose={() => setPending(null)}
        />
      )}
    </div>
  );
}
