import { ChangeEvent, ReactNode, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { tableService } from '../../services/tableService';
import { characterService } from '../../services/characterService';
import { useSession } from '../../context/SessionContext';
import { GameTable, TABLE_STATUS_LABEL, TableStatus } from '../../types/table';
import { Character, KIND_LABEL } from '../../types/character';
import { CrossedSwordsIcon, DoorIcon, HourglassIcon, LockIcon } from '../../components/ui/Icons';
import CheckList from '../../components/ui/CheckList';
import ConfirmDialog from '../../components/ui/ConfirmDialog';
import { EmptyState, ErrorState, LoadingState } from '../../components/ui/States';
import { useToast } from '../../components/ui/Toast';
import JoinRequestPanel from './JoinRequestPanel';
import TableCover, { prepareCover } from './TableCover';
import './TableList.css';

type StatusFilter = TableStatus | 'TODAS';
type ScopeFilter = 'TODAS' | 'MINHAS';

const STATUS_FILTERS: StatusFilter[] = ['TODAS', 'ABERTA', 'EM_ANDAMENTO', 'PAUSADA', 'ENCERRADA'];

const STATUS_SEAL: Record<TableStatus, ReactNode> = {
  ABERTA: <DoorIcon />,
  EM_ANDAMENTO: <CrossedSwordsIcon />,
  PAUSADA: <HourglassIcon />,
  ENCERRADA: <LockIcon />,
};

const errorMessage = (e: unknown, fallback: string) => (e instanceof Error ? e.message : fallback);

export default function TableList() {
  const { role, userId } = useSession();
  const navigate = useNavigate();
  const { notify } = useToast();
  const [tables, setTables] = useState<GameTable[]>([]);
  const [joiningTableId, setJoiningTableId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [createError, setCreateError] = useState<string | null>(null);
  const [newName, setNewName] = useState('');
  const [newDescription, setNewDescription] = useState('');
  const [newNpcIds, setNewNpcIds] = useState<string[]>([]);
  const [newCover, setNewCover] = useState<Blob | null>(null);
  const [newCoverUrl, setNewCoverUrl] = useState<string | null>(null);
  const [preparingCover, setPreparingCover] = useState(false);
  const [coverError, setCoverError] = useState<string | null>(null);
  const [npcs, setNpcs] = useState<Character[]>([]);
  const [npcsLoading, setNpcsLoading] = useState(false);
  const [npcsError, setNpcsError] = useState<string | null>(null);
  const [tableToDelete, setTableToDelete] = useState<GameTable | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('TODAS');
  const [scopeFilter, setScopeFilter] = useState<ScopeFilter>('TODAS');

  const reload = () => {
    setLoading(true);
    setLoadError(null);
    tableService
      .list()
      .then(setTables)
      .catch((e: unknown) => setLoadError(errorMessage(e, 'Erro ao carregar as mesas.')))
      .finally(() => setLoading(false));
  };

  const refresh = () => {
    tableService
      .list()
      .then(setTables)
      .catch(() => undefined);
  };

  useEffect(reload, []);

  useEffect(() => {
    if (!creating || role !== 'MESTRE') return;
    setNpcsLoading(true);
    setNpcsError(null);
    characterService
      .list()
      .then((characters) => setNpcs(characters.filter((c) => c.kind !== 'PLAYER' && c.id)))
      .catch((e: unknown) => setNpcsError(errorMessage(e, 'Erro ao carregar suas fichas de NPC.')))
      .finally(() => setNpcsLoading(false));
  }, [creating, role]);

  useEffect(() => {
    if (!newCover) {
      setNewCoverUrl(null);
      return;
    }
    const objectUrl = URL.createObjectURL(newCover);
    setNewCoverUrl(objectUrl);
    return () => URL.revokeObjectURL(objectUrl);
  }, [newCover]);

  const chooseNewCover = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    setPreparingCover(true);
    setCoverError(null);
    try {
      setNewCover(await prepareCover(file));
    } catch (e: unknown) {
      setCoverError(errorMessage(e, 'Não foi possível preparar a capa.'));
    } finally {
      setPreparingCover(false);
    }
  };

  const toggleCreating = () => {
    setCreating((v) => !v);
    setCreateError(null);
  };

  const createTable = async () => {
    if (!newName.trim()) return;
    setSubmitting(true);
    setCreateError(null);
    try {
      const table = await tableService.create({
        name: newName.trim(),
        description: newDescription.trim(),
        status: 'ABERTA',
        npcIds: newNpcIds,
      });
      if (newCover && table.id) {
        await tableService
          .saveCover(table.id, newCover)
          .catch((e: unknown) =>
            notify(`A mesa foi aberta, mas a capa não foi salva: ${errorMessage(e, 'erro desconhecido.')}`, 'danger'),
          );
      }
      setCreating(false);
      setNewName('');
      setNewDescription('');
      setNewNpcIds([]);
      setNewCover(null);
      setCoverError(null);
      if (table.id) navigate(`/mesas/${table.id}`);
      else reload();
    } catch (e: unknown) {
      setCreateError(errorMessage(e, 'Erro ao criar a mesa.'));
    } finally {
      setSubmitting(false);
    }
  };

  const enterTable = (table: GameTable) => {
    if (!table.id) return;
    navigate(`/mesas/${table.id}`);
  };

  const deleteTable = async () => {
    if (!tableToDelete?.id) return;
    setDeleting(true);
    try {
      await tableService.delete(tableToDelete.id);
      notify(`A mesa "${tableToDelete.name}" foi excluída.`, 'success');
      setTableToDelete(null);
      reload();
    } catch (e: unknown) {
      setTableToDelete(null);
      notify(errorMessage(e, 'Erro ao excluir a mesa.'), 'danger');
    } finally {
      setDeleting(false);
    }
  };

  const isOwner = (table: GameTable) => String(table.masterId) === String(userId);

  const participates = (table: GameTable) =>
    table.participants?.some((p) => String(p.userId) === String(userId)) ?? false;

  const normalizedSearch = search.trim().toLowerCase();
  const filtersActive = normalizedSearch !== '' || statusFilter !== 'TODAS' || scopeFilter !== 'TODAS';

  const visibleTables = tables.filter((t) => {
    if (statusFilter !== 'TODAS' && t.status !== statusFilter) return false;
    if (scopeFilter === 'MINHAS' && !participates(t) && !isOwner(t)) return false;
    if (!normalizedSearch) return true;
    return [t.name, t.description ?? '', t.masterName].some((text) => text.toLowerCase().includes(normalizedSearch));
  });

  const clearFilters = () => {
    setSearch('');
    setStatusFilter('TODAS');
    setScopeFilter('TODAS');
  };

  const renderAction = (table: GameTable) => {
    if (!table.id) return null;

    if (participates(table)) {
      if (table.status === 'ENCERRADA') {
        return <p className="poster-note">Esta mesa foi encerrada.</p>;
      }
      return (
        <button className="btn btn-primary" onClick={() => enterTable(table)}>
          Entrar na mesa
        </button>
      );
    }

    if (role === 'MESTRE') {
      return <p className="poster-note">Mesa de outro mestre.</p>;
    }

    if (table.status !== 'ABERTA') {
      return <p className="poster-note">A mesa não está aceitando novos jogadores.</p>;
    }

    if (joiningTableId === table.id) {
      return (
        <JoinRequestPanel
          tableId={table.id}
          onAccepted={() => {
            setJoiningTableId(null);
            refresh();
          }}
        />
      );
    }

    return (
      <button className="btn btn-primary" onClick={() => setJoiningTableId(table.id ?? null)}>
        Pedir para entrar
      </button>
    );
  };

  const renderContent = () => {
    if (loading) return <LoadingState label="Buscando mesas abertas..." />;

    if (loadError) {
      return <ErrorState title="Não foi possível carregar as mesas" message={loadError} onRetry={reload} />;
    }

    if (tables.length === 0) {
      return (
        <EmptyState title="Nenhuma mesa disponível ainda.">
          {role === 'MESTRE'
            ? 'Que tal abrir a primeira?'
            : 'Assim que um mestre abrir uma mesa, ela aparece aqui.'}
        </EmptyState>
      );
    }

    if (visibleTables.length === 0) {
      return (
        <EmptyState
          title="Nenhuma mesa corresponde aos filtros."
          action={
            <button className="btn btn-ghost" onClick={clearFilters}>
              Limpar filtros
            </button>
          }
        />
      );
    }

    return (
      <div className="grid notice-board">
        {visibleTables.map((t) => (
          <article key={t.id} className="table-card poster">
            {t.id && (
              <TableCover
                tableId={t.id}
                tableName={t.name}
                updatedAt={t.capaAtualizadaEm}
                hidden={t.capaOculta}
                editable={isOwner(t)}
                onChanged={refresh}
              />
            )}
            <div className="table-card-top">
              <span className={`status-seal status-seal--${t.status.toLowerCase()}`}>
                <span className="status-seal-wax" aria-hidden="true">{STATUS_SEAL[t.status]}</span>
                {TABLE_STATUS_LABEL[t.status]}
              </span>
              <span className="players">{t.participants?.length ?? 0} na mesa</span>
            </div>
            <h3>{t.name}</h3>
            <p className="desc">{t.description || 'Sem descrição.'}</p>
            <p className="master">Mestre: {t.masterName}</p>
            {renderAction(t)}
            {isOwner(t) && (
              <button className="btn btn-ghost btn-delete-table" onClick={() => setTableToDelete(t)}>
                Excluir mesa
              </button>
            )}
          </article>
        ))}
      </div>
    );
  };

  return (
    <section className="page">
      <header className="page-head">
        <div>
          <p className="eyebrow">Tavernas &amp; portais</p>
          <h1>Mural de missões</h1>
        </div>
        {role === 'MESTRE' && (
          <button className="btn btn-primary" onClick={toggleCreating} aria-expanded={creating}>
            {creating ? 'Cancelar' : '+ Nova mesa'}
          </button>
        )}
      </header>

      {creating && (
        <form
          className="new-table contract"
          onSubmit={(e) => {
            e.preventDefault();
            createTable();
          }}
        >
          <h2>Contrato de aventura</h2>
          <div className="field">
            <label htmlFor="tableName">Nome da mesa</label>
            <input
              id="tableName"
              type="text"
              value={newName}
              maxLength={255}
              onChange={(e) => setNewName(e.target.value)}
              placeholder="ex: As Ruínas de Aranthil"
            />
          </div>
          <div className="field">
            <label htmlFor="tableDesc">Descrição</label>
            <textarea
              id="tableDesc"
              rows={2}
              value={newDescription}
              onChange={(e) => setNewDescription(e.target.value)}
              placeholder="Um gancho rápido para os jogadores..."
            />
          </div>
          <div className="field cover-field">
            <span className="cover-field-label">Capa da mesa (opcional)</span>
            <div className="cover-field-body">
              {newCoverUrl && (
                <div className="table-cover-frame cover-field-preview">
                  <img src={newCoverUrl} alt="Prévia da capa" />
                </div>
              )}
              <div className="table-cover-actions">
                <label className={`btn btn-ghost${preparingCover ? ' is-disabled' : ''}`}>
                  {preparingCover ? 'Preparando...' : newCover ? 'Trocar capa' : 'Escolher capa'}
                  <input
                    type="file"
                    accept="image/*"
                    className="table-cover-input"
                    onChange={chooseNewCover}
                    disabled={preparingCover}
                  />
                </label>
                {newCover && (
                  <button type="button" className="btn btn-ghost" onClick={() => setNewCover(null)}>
                    Tirar capa
                  </button>
                )}
              </div>
              <p className="table-cover-note">
                Em pé, como um pôster (2:3). A imagem é recortada no centro e reduzida para 800 × 1200.
              </p>
              {coverError && (
                <p className="table-cover-error" role="alert">
                  {coverError}
                </p>
              )}
            </div>
          </div>
          <CheckList
            legend="NPCs, monstros e chefes da mesa (opcional)"
            hint="As fichas marcadas já entram vinculadas e ficam prontas para o combate. Dá para mudar depois na aba Fichas da mesa."
            items={npcs.map((npc) => ({ id: String(npc.id), label: npc.name, detail: KIND_LABEL[npc.kind] }))}
            selected={newNpcIds}
            emptyText='Você ainda não tem fichas de NPC. Crie em "Fichas" e vincule depois.'
            loading={npcsLoading}
            error={npcsError}
            onChange={setNewNpcIds}
          />
          {createError && (
            <p className="form-error" role="alert">
              {createError}
            </p>
          )}
          <button type="submit" className="btn btn-primary" disabled={!newName.trim() || submitting || preparingCover}>
            {submitting ? 'Abrindo...' : 'Abrir mesa'}
          </button>
        </form>
      )}

      {!loading && !loadError && tables.length > 0 && (
        <div className="table-filters">
          <input
            type="search"
            className="table-search"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Buscar por nome, descrição ou mestre"
            aria-label="Buscar mesas"
          />
          <div className="filters" role="group" aria-label="Filtrar por status">
            {STATUS_FILTERS.map((status) => (
              <button
                key={status}
                type="button"
                className={`chip ${statusFilter === status ? 'active' : ''}`}
                aria-pressed={statusFilter === status}
                onClick={() => setStatusFilter(status)}
              >
                {statusFilter === status && <span aria-hidden="true">✓ </span>}
                {status === 'TODAS' ? 'Todos os status' : TABLE_STATUS_LABEL[status]}
              </button>
            ))}
          </div>
          <div className="filters" role="group" aria-label="Filtrar por participação">
            <button
              type="button"
              className={`chip ${scopeFilter === 'TODAS' ? 'active' : ''}`}
              aria-pressed={scopeFilter === 'TODAS'}
              onClick={() => setScopeFilter('TODAS')}
            >
              {scopeFilter === 'TODAS' && <span aria-hidden="true">✓ </span>}
              Todas as mesas
            </button>
            <button
              type="button"
              className={`chip ${scopeFilter === 'MINHAS' ? 'active' : ''}`}
              aria-pressed={scopeFilter === 'MINHAS'}
              onClick={() => setScopeFilter('MINHAS')}
            >
              {scopeFilter === 'MINHAS' && <span aria-hidden="true">✓ </span>}
              {role === 'MESTRE' ? 'Minhas mesas' : 'Mesas em que participo'}
            </button>
          </div>
          {filtersActive && (
            <p className="muted filter-count" role="status">
              {visibleTables.length} de {tables.length} {tables.length === 1 ? 'mesa' : 'mesas'}
            </p>
          )}
        </div>
      )}

      {renderContent()}

      {tableToDelete && (
        <ConfirmDialog
          title="Excluir mesa?"
          confirmLabel="Excluir mesa"
          danger
          busy={deleting}
          onConfirm={deleteTable}
          onCancel={() => setTableToDelete(null)}
        >
          A mesa &quot;{tableToDelete.name}&quot; será apagada. Essa ação não pode ser desfeita.
        </ConfirmDialog>
      )}
    </section>
  );
}
