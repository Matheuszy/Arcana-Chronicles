import { useCallback, useEffect, useState } from 'react';
import { ErrorState, LoadingState } from '../../components/ui/States';
import { panelService } from '../../services/panelService';
import { PanelNumbers } from '../../types/panel';
import { TABLE_STATUS_LABEL, TableStatus } from '../../types/table';

const TABLE_STATUSES: TableStatus[] = ['ABERTA', 'EM_ANDAMENTO', 'PAUSADA', 'ENCERRADA'];

export default function OverviewTab() {
  const [numbers, setNumbers] = useState<PanelNumbers | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    setError(null);
    panelService
      .numbers()
      .then(setNumbers)
      .catch((e: unknown) => setError(e instanceof Error ? e.message : 'Erro ao carregar os números.'));
  }, []);

  useEffect(load, [load]);

  if (error) return <ErrorState title="Não foi possível carregar" message={error} onRetry={load} />;
  if (!numbers) return <LoadingState label="Contando..." />;

  const totalTables = Object.values(numbers.mesasPorStatus).reduce((sum, value) => sum + value, 0);

  return (
    <div className="panel-overview">
      <dl className="panel-stats">
        <div className="panel-stat">
          <dt>Usuários</dt>
          <dd>{numbers.totalUsuarios}</dd>
        </div>
        <div className="panel-stat">
          <dt>Cadastros em 7 dias</dt>
          <dd>{numbers.cadastrosUltimos7Dias}</dd>
        </div>
        <div className="panel-stat">
          <dt>Mesas com sessão agora</dt>
          <dd>{numbers.mesasComSessaoAtiva}</dd>
        </div>
        <div className="panel-stat">
          <dt>Chamados abertos</dt>
          <dd>{numbers.chamadosAbertos}</dd>
        </div>
        <div className="panel-stat">
          <dt>Chamados em andamento</dt>
          <dd>{numbers.chamadosEmAndamento}</dd>
        </div>
        <div className="panel-stat">
          <dt>Mesas no total</dt>
          <dd>{totalTables}</dd>
        </div>
      </dl>
      <table className="panel-table panel-table--compact">
        <caption>Mesas por status</caption>
        <thead>
          <tr>
            <th scope="col">Status</th>
            <th scope="col">Mesas</th>
          </tr>
        </thead>
        <tbody>
          {TABLE_STATUSES.map((status) => (
            <tr key={status}>
              <td>{TABLE_STATUS_LABEL[status]}</td>
              <td>{numbers.mesasPorStatus[status] ?? 0}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="panel-note">
        Contas criadas antes desta versão não têm data de cadastro e não entram em "Cadastros em 7 dias".
      </p>
    </div>
  );
}
