import { useEffect, useState } from 'react';
import { EmptyState, ErrorState, LoadingState } from '../../components/ui/States';
import { useConfirm } from '../../components/ui/Confirm';
import { useToast } from '../../components/ui/Toast';
import Badge from '../../components/ui/Badge';
import { panelService } from '../../services/panelService';
import { Page, PanelUser } from '../../types/panel';
import { formatDate } from '../Support/formatDate';
import Pager from './Pager';
import SuspendDialog from './SuspendDialog';
import DeleteAccountDialog from './DeleteAccountDialog';

type Moderation = { kind: 'suspend' | 'delete'; user: PanelUser };

const SEARCH_DELAY_MS = 300;

export default function UsersTab() {
  const confirm = useConfirm();
  const { notify } = useToast();
  const [moderation, setModeration] = useState<Moderation | null>(null);
  const [search, setSearch] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [page, setPage] = useState(0);
  const [result, setResult] = useState<Page<PanelUser> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [attempt, setAttempt] = useState(0);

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
      .users(appliedSearch, page)
      .then((loaded) => {
        if (active) setResult(loaded);
      })
      .catch((e: unknown) => {
        if (active) setError(e instanceof Error ? e.message : 'Erro ao carregar os usuários.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [appliedSearch, page, attempt]);

  const reload = () => setAttempt((n) => n + 1);

  const reactivate = async (user: PanelUser) => {
    const confirmed = await confirm({
      title: `Reativar ${user.username}?`,
      message: 'A pessoa volta a poder entrar no Arcana na hora.',
      confirmLabel: 'Reativar conta',
    });
    if (!confirmed) return;
    try {
      await panelService.reactivate(user.id);
      notify(`A conta ${user.username} foi reativada.`, 'success');
      reload();
    } catch (e: unknown) {
      notify(e instanceof Error ? e.message : 'Não foi possível reativar a conta.', 'danger');
    }
  };

  const finishModeration = (message: string) => {
    setModeration(null);
    notify(message, 'success');
    reload();
  };

  const renderStatus = (user: PanelUser) => {
    if (!user.suspensa) return 'Ativa';
    return (
      <span title={user.suspensaoMotivo ?? undefined}>
        <Badge tone="danger">Suspensa</Badge>{' '}
        {user.suspensaAte ? `até ${formatDate(user.suspensaAte)}` : 'sem prazo'}
      </span>
    );
  };

  const renderActions = (user: PanelUser) => {
    if (user.root) return '—';
    return (
      <span className="panel-row-actions">
        {user.suspensa ? (
          <button type="button" className="btn btn-ghost" onClick={() => reactivate(user)}>
            Reativar
          </button>
        ) : (
          <button type="button" className="btn btn-ghost" onClick={() => setModeration({ kind: 'suspend', user })}>
            Suspender
          </button>
        )}
        <button type="button" className="btn btn-danger" onClick={() => setModeration({ kind: 'delete', user })}>
          Excluir
        </button>
      </span>
    );
  };

  const renderBody = () => {
    if (error) {
      return <ErrorState title="Não foi possível carregar" message={error} onRetry={reload} />;
    }
    if (loading && !result) return <LoadingState label="Buscando usuários..." />;
    if (!result || result.itens.length === 0) {
      return <EmptyState title={appliedSearch ? 'Nenhum usuário com esse nome.' : 'Nenhum usuário ainda.'} />;
    }
    return (
      <>
        <div className="panel-table-scroll" aria-busy={loading}>
          <table className="panel-table">
            <thead>
              <tr>
                <th scope="col">Usuário</th>
                <th scope="col">Papel</th>
                <th scope="col">Cadastro</th>
                <th scope="col">Mesas como mestre</th>
                <th scope="col">Mesas como jogador</th>
                <th scope="col">Fichas</th>
                <th scope="col">Chamados</th>
                <th scope="col">Situação</th>
                <th scope="col">Ações</th>
              </tr>
            </thead>
            <tbody>
              {result.itens.map((user) => (
                <tr key={user.id}>
                  <th scope="row">
                    {user.username} {user.root && <Badge tone="gold">root</Badge>}
                  </th>
                  <td>{user.papel === 'MESTRE' ? 'Mestre' : 'Jogador'}</td>
                  <td>{user.criadoEm ? formatDate(user.criadoEm) : 'Sem registro'}</td>
                  <td>{user.mesasComoMestre}</td>
                  <td>{user.participacoesComoJogador}</td>
                  <td>{user.fichas}</td>
                  <td>{user.chamados}</td>
                  <td>{renderStatus(user)}</td>
                  <td>{renderActions(user)}</td>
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
    <div className="panel-users">
      <div className="panel-toolbar">
        <input
          type="search"
          className="table-search"
          value={search}
          maxLength={100}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Buscar por username"
          aria-label="Buscar usuários"
        />
        {result && (
          <p className="panel-note" role="status">
            {result.total} {result.total === 1 ? 'usuário' : 'usuários'}
          </p>
        )}
      </div>
      {renderBody()}
      {moderation?.kind === 'suspend' && (
        <SuspendDialog
          user={moderation.user}
          onClose={() => setModeration(null)}
          onDone={() => finishModeration(`A conta ${moderation.user.username} foi suspensa.`)}
        />
      )}
      {moderation?.kind === 'delete' && (
        <DeleteAccountDialog
          user={moderation.user}
          onClose={() => setModeration(null)}
          onDone={() => finishModeration(`A conta ${moderation.user.username} foi excluída.`)}
        />
      )}
    </div>
  );
}
