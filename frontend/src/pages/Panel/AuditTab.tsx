import { useEffect, useState } from 'react';
import { EmptyState, ErrorState, LoadingState } from '../../components/ui/States';
import { panelService } from '../../services/panelService';
import { AuditEntry, PANEL_ACTION_LABEL, Page } from '../../types/panel';
import { formatDate } from '../Support/formatDate';
import Pager from './Pager';

export default function AuditTab() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState<Page<AuditEntry> | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let active = true;
    setError(null);
    panelService
      .audit(page)
      .then((loaded) => {
        if (active) setResult(loaded);
      })
      .catch((e: unknown) => {
        if (active) setError(e instanceof Error ? e.message : 'Erro ao carregar a auditoria.');
      });
    return () => {
      active = false;
    };
  }, [page, attempt]);

  if (error) {
    return <ErrorState title="Não foi possível carregar" message={error} onRetry={() => setAttempt((n) => n + 1)} />;
  }
  if (!result) return <LoadingState label="Abrindo o registro..." />;
  if (result.itens.length === 0) {
    return <EmptyState title="Nenhuma ação registrada ainda.">As ações dos roots aparecem aqui.</EmptyState>;
  }

  return (
    <>
      <div className="panel-table-scroll">
        <table className="panel-table">
          <thead>
            <tr>
              <th scope="col">Quando</th>
              <th scope="col">Root</th>
              <th scope="col">Ação</th>
              <th scope="col">Alvo</th>
              <th scope="col">Motivo / detalhe</th>
            </tr>
          </thead>
          <tbody>
            {result.itens.map((entry) => (
              <tr key={entry.id}>
                <td>{formatDate(entry.criadoEm)}</td>
                <td>{entry.rootUsername}</td>
                <td>{PANEL_ACTION_LABEL[entry.acao]}</td>
                <td>{entry.alvoDescricao}</td>
                <td>{entry.motivo ?? '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Pager page={result.pagina} totalPages={result.totalPaginas} onChange={setPage} />
    </>
  );
}
