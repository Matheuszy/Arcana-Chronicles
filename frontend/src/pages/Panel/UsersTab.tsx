import { useEffect, useState } from 'react';
import { EmptyState, ErrorState, LoadingState } from '../../components/ui/States';
import Badge from '../../components/ui/Badge';
import { panelService } from '../../services/panelService';
import { Page, PanelUser } from '../../types/panel';
import { formatDate } from '../Support/formatDate';
import Pager from './Pager';

const SEARCH_DELAY_MS = 300;

export default function UsersTab() {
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

  const renderBody = () => {
    if (error) {
      return <ErrorState title="Não foi possível carregar" message={error} onRetry={() => setAttempt((n) => n + 1)} />;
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
    </div>
  );
}
