import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useSession } from '../../context/SessionContext';
import { MIN_PASSWORD_LENGTH, PendingMerge, accountService } from '../../services/accountService';
import { INVALID_EMAIL_MESSAGE, MAX_EMAIL_LENGTH, isValidEmail } from '../../services/authService';
import { characterService } from '../../services/characterService';
import { tableService } from '../../services/tableService';
import { Character, KIND_LABEL } from '../../types/character';
import { GameTable, TABLE_STATUS_LABEL } from '../../types/table';
import Badge from '../../components/ui/Badge';
import ConfirmDialog from '../../components/ui/ConfirmDialog';
import { ErrorState, LoadingState } from '../../components/ui/States';
import { useToast } from '../../components/ui/Toast';
import FriendsPanel from './FriendsPanel';
import CharacterPhoto from '../../components/sheet/CharacterPhoto';
import { announceProfilePhotoChange } from '../../components/ui/ProfileAvatar';
import './Account.css';
import { SwordShieldIcon } from '../../components/ui/Icons';
import { ROLE_NAME, otherRole, useRoleSwitch } from '../../hooks/useRoleSwitch';

const errorMessage = (e: unknown, fallback: string) => (e instanceof Error ? e.message : fallback);

export default function Account() {
  const navigate = useNavigate();
  const { userId, role, chooseRole, clear } = useSession();
  const { notify } = useToast();

  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [friendCode, setFriendCode] = useState('');
  const [confirmingRegenerate, setConfirmingRegenerate] = useState(false);
  const [regenerating, setRegenerating] = useState(false);
  const [characters, setCharacters] = useState<Character[]>([]);
  const [tables, setTables] = useState<GameTable[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState<string | null>(null);
  const [confirmingDelete, setConfirmingDelete] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [resumoDeExclusao, setResumoDeExclusao] = useState<{ fichas: number; mesas: number } | null>(null);
  const [pendingMerge, setPendingMerge] = useState<PendingMerge | null>(null);
  const { switchTo, switching } = useRoleSwitch();
  const loadProfilePhoto = useCallback(
    () => (userId === null ? Promise.resolve(null) : accountService.photo(userId)),
    [userId],
  );
  const saveProfilePhoto = useCallback(
    async (photo: Blob) => {
      if (userId === null) return;
      await accountService.savePhoto(userId, photo);
      announceProfilePhotoChange(userId);
    },
    [userId],
  );
  const removeProfilePhoto = useCallback(async () => {
    if (userId === null) return;
    await accountService.removePhoto(userId);
    announceProfilePhotoChange(userId);
  }, [userId]);
  const activeRole = role === 'MESTRE' ? 'MESTRE' : 'JOGADOR';

  useEffect(() => {
    let active = true;
    accountService
      .pendingMerge()
      .then((found) => {
        if (active) setPendingMerge(found);
      })
      .catch(() => {
        if (active) setPendingMerge(null);
      });
    return () => {
      active = false;
    };
  }, [userId]);

  const load = useCallback(() => {
    if (userId === null) return;
    setLoading(true);
    setLoadError(null);
    Promise.all([accountService.get(userId), characterService.list(), tableService.list()])
      .then(([profile, ownCharacters, allTables]) => {
        setUsername(profile.username);
        setEmail(profile.email);
        setFriendCode(profile.codigoAmigo);
        setCharacters(ownCharacters);
        setTables(
          allTables.filter(
            (t) =>
              String(t.masterId) === String(userId) ||
              t.participants?.some((p) => String(p.userId) === String(userId)),
          ),
        );
      })
      .catch((e: unknown) => setLoadError(errorMessage(e, 'Não foi possível carregar sua conta.')))
      .finally(() => setLoading(false));
  }, [userId]);

  useEffect(load, [load]);

  const passwordTooShort = password.length > 0 && password.length < MIN_PASSWORD_LENGTH;
  const canSave = username.trim() !== '' && email.trim() !== '' && !passwordTooShort && !saving;

  const save = async () => {
    if (userId === null || !canSave) return;
    if (!isValidEmail(email)) {
      setSaveError(INVALID_EMAIL_MESSAGE);
      return;
    }
    setSaving(true);
    setSaveError(null);
    try {
      const updated = await accountService.update(userId, {
        username: username.trim(),
        email: email.trim(),
        password: password || undefined,
      });
      chooseRole(updated.papel, updated.username, updated.id, updated.token);
      setPassword('');
      notify('Dados da conta atualizados.', 'success');
    } catch (e: unknown) {
      setSaveError(errorMessage(e, 'Não foi possível salvar os dados.'));
    } finally {
      setSaving(false);
    }
  };

  const copyFriendCode = async () => {
    try {
      await navigator.clipboard.writeText(friendCode);
      notify('Código de amigo copiado.', 'success');
    } catch {
      notify('Não foi possível copiar o código. Selecione e copie manualmente.', 'danger');
    }
  };

  const regenerateFriendCode = async () => {
    if (userId === null) return;
    setRegenerating(true);
    try {
      const profile = await accountService.regenerateFriendCode(userId);
      setFriendCode(profile.codigoAmigo);
      notify('Novo código de amigo gerado.', 'success');
    } catch (e: unknown) {
      notify(errorMessage(e, 'Não foi possível gerar um novo código.'), 'danger');
    } finally {
      setRegenerating(false);
      setConfirmingRegenerate(false);
    }
  };

  const openDeleteConfirmation = async () => {
    if (userId === null) return;
    try {
      setResumoDeExclusao(await accountService.deletionSummary(userId));
      setConfirmingDelete(true);
    } catch (e: unknown) {
      notify(errorMessage(e, 'Não foi possível calcular o que será apagado.'), 'danger');
    }
  };

  const deleteAccount = async () => {
    if (userId === null) return;
    setDeleting(true);
    try {
      await accountService.delete(userId);
      clear();
      navigate('/login');
    } catch (e: unknown) {
      setConfirmingDelete(false);
      notify(errorMessage(e, 'Não foi possível excluir a conta.'), 'danger');
    } finally {
      setDeleting(false);
    }
  };

  const deleteWarning =
    role === 'MESTRE'
      ? 'Suas fichas e todas as mesas que você conduz serão apagadas, e as sessões em andamento terminam para todos.'
      : 'Suas fichas serão apagadas e você sai de todas as mesas.';

  if (loading) {
    return (
      <section className="page">
        <LoadingState label="Abrindo sua conta..." />
      </section>
    );
  }

  if (loadError) {
    return (
      <section className="page">
        <ErrorState title="Não foi possível abrir sua conta" message={loadError} onRetry={load} />
      </section>
    );
  }

  return (
    <section className="page account-page">
      <header className="page-head">
        <div>
          <p className="eyebrow">Seu cadastro na estalagem</p>
          <h1>Minha conta</h1>
        </div>
      </header>

      <div className="account-layout">
        <div className="account-stack">
          {pendingMerge && (
            <section className="card account-merge-notice" aria-labelledby="accountMergeNotice">
              <h2 id="accountMergeNotice">Você tem outra conta</h2>
              <p className="muted">
                A conta <strong>{pendingMerge.outraConta.username}</strong> usa o mesmo e-mail. Unifique as duas para
                usar uma única conta como jogador e como mestre.
              </p>
              <Link to="/conta/unificar" className="btn btn-primary">
                Unificar contas
              </Link>
            </section>
          )}
          <form
            className="card account-form"
            onSubmit={(e) => {
              e.preventDefault();
              save();
            }}
          >
            <h2>Meus dados</h2>
            <div className="field">
              <label htmlFor="accountUsername">Nome de usuário</label>
              <input
                id="accountUsername"
                type="text"
                value={username}
                maxLength={100}
                onChange={(e) => setUsername(e.target.value)}
                autoComplete="username"
              />
            </div>
            <div className="field">
              <label htmlFor="accountEmail">E-mail</label>
              <input
                id="accountEmail"
                type="email"
                value={email}
                maxLength={MAX_EMAIL_LENGTH}
                onChange={(e) => setEmail(e.target.value)}
                autoComplete="email"
              />
            </div>
            <div className="field">
              <label htmlFor="accountPassword">Nova senha</label>
              <input
                id="accountPassword"
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Deixe em branco para manter a atual"
                autoComplete="new-password"
                aria-describedby="accountPasswordHint"
              />
              <p id="accountPasswordHint" className={passwordTooShort ? 'form-error' : 'muted account-hint'}>
                A senha precisa ter ao menos {MIN_PASSWORD_LENGTH} caracteres.
              </p>
            </div>
            {saveError && (
              <p className="form-error" role="alert">
                {saveError}
              </p>
            )}
            <div>
              <button type="submit" className="btn btn-primary" disabled={!canSave}>
                {saving ? 'Salvando...' : 'Salvar alterações'}
              </button>
            </div>
          </form>

          <section className="card account-photo" aria-labelledby="accountPhoto">
            <h2 id="accountPhoto">Foto de perfil</h2>
            <p className="muted">Opcional. Aparece no topo da tela, nas mesas e para os seus amigos.</p>
            <CharacterPhoto
              name="seu perfil"
              hint={null}
              load={loadProfilePhoto}
              onSave={saveProfilePhoto}
              onRemove={removeProfilePhoto}
            />
          </section>

          <section className="card account-role" aria-labelledby="accountRole">
            <h2 id="accountRole">Papel</h2>
            <p className="muted">
              Você está como <strong>{ROLE_NAME[activeRole]}</strong>. Como Jogador, você entra em mesas com suas
              fichas de jogador; como Mestre, você cria e conduz mesas com NPCs, monstros e chefes.
            </p>
            <div>
              <button
                type="button"
                className="btn btn-ghost"
                onClick={() => switchTo(otherRole(activeRole))}
                disabled={switching}
              >
                {switching ? 'Trocando...' : `Trocar para ${ROLE_NAME[otherRole(activeRole)]}`}
              </button>
            </div>
          </section>

          <section className="card account-rules" aria-labelledby="accountRules">
            <h2 id="accountRules">Regras da estalagem</h2>
            <p className="muted">
              O que vale no Arcana: respeito, linguagem, conteúdo permitido e como denunciar quem não cumpre.
            </p>
            <div>
              <Link to="/regras" className="btn btn-ghost">
                Ler as regras de uso
              </Link>
            </div>
          </section>

          <section className="card account-friend guild-card" aria-labelledby="accountFriendCode">
            <div className="guild-card-head">
              <span className="guild-crest" aria-hidden="true"><SwordShieldIcon /></span>
              <div>
                <p className="guild-card-eyebrow">Cartão da guilda</p>
                <h2 id="accountFriendCode">Código de amigo</h2>
              </div>
            </div>
            <p className="muted account-hint">Compartilhe este código para que outras pessoas encontrem sua conta.</p>
            <p className="account-friend-code">{friendCode}</p>
            <div className="account-friend-actions">
              <button type="button" className="btn btn-primary" onClick={copyFriendCode}>
                Copiar código
              </button>
              <button type="button" className="btn btn-ghost" onClick={() => setConfirmingRegenerate(true)}>
                Gerar novo código
              </button>
            </div>
          </section>

          <section className="card account-danger" aria-labelledby="accountDelete">
            <h2 id="accountDelete">Excluir conta</h2>
            <p className="muted">{deleteWarning} Essa ação não pode ser desfeita.</p>
            <button type="button" className="btn btn-danger" onClick={openDeleteConfirmation}>
              Excluir minha conta
            </button>
          </section>
        </div>

        <div className="account-stack">
          <FriendsPanel />
        </div>

        <div className="account-stack">
          <section className="card" aria-labelledby="accountSheets">
            <h2 id="accountSheets">Minhas fichas</h2>
            {characters.length === 0 ? (
              <p className="muted">Você ainda não criou fichas.</p>
            ) : (
              <ul className="account-list">
                {characters.map((c) => (
                  <li key={c.id}>
                    <Link to={`/fichas/${c.id}/editar`}>{c.name}</Link>
                    <Badge>{KIND_LABEL[c.kind]}</Badge>
                  </li>
                ))}
              </ul>
            )}
            <Link to="/fichas" className="btn btn-ghost account-link">
              Ver todas as fichas
            </Link>
          </section>

          <section className="card" aria-labelledby="accountTables">
            <h2 id="accountTables">{role === 'MESTRE' ? 'Mesas que conduzo' : 'Mesas em que participo'}</h2>
            {tables.length === 0 ? (
              <p className="muted">Nenhuma mesa por enquanto.</p>
            ) : (
              <ul className="account-list">
                {tables.map((t) => (
                  <li key={t.id}>
                    {t.status === 'ENCERRADA' ? (
                      <span>{t.name}</span>
                    ) : (
                      <Link to={`/mesas/${t.id}`}>{t.name}</Link>
                    )}
                    <Badge tone={t.status === 'ENCERRADA' ? 'danger' : 'positive'}>{TABLE_STATUS_LABEL[t.status]}</Badge>
                  </li>
                ))}
              </ul>
            )}
            <Link to="/mesas" className="btn btn-ghost account-link">
              Ver todas as mesas
            </Link>
          </section>
        </div>
      </div>

      {confirmingRegenerate && (
        <ConfirmDialog
          title="Gerar novo código de amigo?"
          confirmLabel="Gerar novo código"
          busy={regenerating}
          onConfirm={regenerateFriendCode}
          onCancel={() => setConfirmingRegenerate(false)}
        >
          O código atual deixará de funcionar e quem ainda não usou precisará do novo.
        </ConfirmDialog>
      )}

      {confirmingDelete && (
        <ConfirmDialog
          title="Excluir sua conta?"
          confirmLabel="Excluir conta"
          danger
          busy={deleting}
          onConfirm={deleteAccount}
          onCancel={() => setConfirmingDelete(false)}
        >
          {deleteWarning}{' '}
          {resumoDeExclusao &&
            `Serão apagadas ${resumoDeExclusao.fichas} ${resumoDeExclusao.fichas === 1 ? 'ficha' : 'fichas'} e ${resumoDeExclusao.mesas} ${resumoDeExclusao.mesas === 1 ? 'mesa' : 'mesas'}. `}
          Essa ação não pode ser desfeita.
        </ConfirmDialog>
      )}
    </section>
  );
}
