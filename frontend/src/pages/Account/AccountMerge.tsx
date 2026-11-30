import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useSession } from '../../context/SessionContext';
import { MIN_PASSWORD_LENGTH, PendingMerge, accountService } from '../../services/accountService';
import { AccountRole } from '../../services/authService';
import { ErrorState, LoadingState } from '../../components/ui/States';
import { useToast } from '../../components/ui/Toast';
import './Account.css';

type NameChoice = 'atual' | 'outra' | 'novo';

const ROLE_LABEL: Record<AccountRole, string> = { JOGADOR: 'jogador', MESTRE: 'mestre' };

const errorMessage = (e: unknown, fallback: string) => (e instanceof Error ? e.message : fallback);

export default function AccountMerge() {
  const navigate = useNavigate();
  const { chooseRole } = useSession();
  const { notify } = useToast();

  const [pending, setPending] = useState<PendingMerge | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [otherPassword, setOtherPassword] = useState('');
  const [nameChoice, setNameChoice] = useState<NameChoice>('atual');
  const [newName, setNewName] = useState('');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setLoadError(null);
    accountService
      .pendingMerge()
      .then((found) => {
        if (!found) {
          navigate('/mesas', { replace: true });
          return;
        }
        setPending(found);
      })
      .catch((e: unknown) => setLoadError(errorMessage(e, 'Não foi possível verificar suas contas.')))
      .finally(() => setLoading(false));
  }, [navigate]);

  useEffect(load, [load]);

  if (loading) {
    return (
      <section className="page">
        <LoadingState label="Procurando suas contas..." />
      </section>
    );
  }

  if (loadError || !pending) {
    return (
      <section className="page">
        <ErrorState
          title="Não foi possível abrir a unificação"
          message={loadError ?? 'Tente novamente.'}
          onRetry={load}
        />
      </section>
    );
  }

  const { contaAtual, outraConta } = pending;
  const contaDeJogador = contaAtual.papel === 'JOGADOR' ? contaAtual : outraConta;
  const contaDeMestre = contaAtual.papel === 'MESTRE' ? contaAtual : outraConta;
  const chosenName =
    nameChoice === 'atual' ? contaAtual.username : nameChoice === 'outra' ? outraConta.username : newName.trim();
  const passwordTooShort = password.length > 0 && password.length < MIN_PASSWORD_LENGTH;
  const passwordsDiffer = confirmation.length > 0 && confirmation !== password;
  const canSubmit =
    !saving &&
    otherPassword.length > 0 &&
    chosenName.length > 0 &&
    password.length >= MIN_PASSWORD_LENGTH &&
    password === confirmation;

  const submit = async () => {
    if (!canSubmit) return;
    setSaving(true);
    setSaveError(null);
    try {
      const merged = await accountService.merge({
        senhaDaOutraConta: otherPassword,
        username: chosenName,
        novaSenha: password,
      });
      chooseRole(merged.papel, merged.username, merged.id, merged.token);
      notify('Contas unificadas. Agora você usa uma única conta.', 'success');
      navigate('/mesas', { replace: true });
    } catch (e: unknown) {
      setSaveError(errorMessage(e, 'Não foi possível unificar as contas.'));
      setSaving(false);
    }
  };

  return (
    <section className="page account-page">
      <header className="page-head">
        <div>
          <p className="eyebrow">Uma conta para os dois papéis</p>
          <h1>Unificar suas contas</h1>
        </div>
      </header>

      <form
        className="card account-form account-merge"
        onSubmit={(e) => {
          e.preventDefault();
          submit();
        }}
      >
        <p>
          Encontramos duas contas com o seu e-mail: <strong>{contaAtual.username}</strong> (
          {ROLE_LABEL[contaAtual.papel]}) e <strong>{outraConta.username}</strong> ({ROLE_LABEL[outraConta.papel]}).
          Agora cada pessoa tem uma única conta, que pode ser usada como jogador ou como mestre.
        </p>
        <ul className="account-merge-effects">
          <li>Fichas, mesas, amigos e convites das duas contas passam a ficar juntos.</li>
          <li>
            Continua valendo o código de amigo de <strong>{contaDeJogador.username}</strong>. O de{' '}
            <strong>{contaDeMestre.username}</strong> deixa de funcionar.
          </li>
          <li>
            Se <strong>{contaDeJogador.username}</strong> participa de uma mesa conduzida por{' '}
            <strong>{contaDeMestre.username}</strong>, essa participação é removida e a ficha fica livre.
          </li>
        </ul>

        <div className="field">
          <label htmlFor="mergeOtherPassword">Senha da conta {outraConta.username}</label>
          <input
            id="mergeOtherPassword"
            type="password"
            value={otherPassword}
            maxLength={72}
            onChange={(e) => setOtherPassword(e.target.value)}
            autoComplete="off"
          />
          <p className="muted account-hint">Ela confirma que as duas contas são suas.</p>
        </div>

        <fieldset className="field account-merge-names">
          <legend>Nome de usuário da conta unificada</legend>
          {(
            [
              ['atual', contaAtual.username],
              ['outra', outraConta.username],
              ['novo', 'Outro nome'],
            ] as [NameChoice, string][]
          ).map(([choice, label]) => (
            <label key={choice} className="account-merge-option">
              <input
                type="radio"
                name="mergeName"
                value={choice}
                checked={nameChoice === choice}
                onChange={() => setNameChoice(choice)}
              />
              {label}
            </label>
          ))}
          {nameChoice === 'novo' && (
            <input
              aria-label="Novo nome de usuário"
              type="text"
              value={newName}
              maxLength={100}
              onChange={(e) => setNewName(e.target.value)}
              autoComplete="username"
              autoFocus
            />
          )}
          <p className="muted account-hint">Depois, o nome só pode ser trocado em Minha conta.</p>
        </fieldset>

        <div className="field">
          <label htmlFor="mergePassword">Nova senha</label>
          <input
            id="mergePassword"
            type="password"
            value={password}
            maxLength={72}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="new-password"
            aria-describedby="mergePasswordHint"
          />
          <p id="mergePasswordHint" className={passwordTooShort ? 'form-error' : 'muted account-hint'}>
            A senha precisa ter ao menos {MIN_PASSWORD_LENGTH} caracteres.
          </p>
        </div>
        <div className="field">
          <label htmlFor="mergePasswordConfirmation">Confirme a nova senha</label>
          <input
            id="mergePasswordConfirmation"
            type="password"
            value={confirmation}
            maxLength={72}
            onChange={(e) => setConfirmation(e.target.value)}
            autoComplete="new-password"
          />
          {passwordsDiffer && <p className="form-error">As senhas não são iguais.</p>}
        </div>

        {saveError && (
          <p className="form-error" role="alert">
            {saveError}
          </p>
        )}
        <div className="account-merge-actions">
          <button type="submit" className="btn btn-primary" disabled={!canSubmit}>
            {saving ? 'Unificando...' : 'Unificar contas'}
          </button>
          <button type="button" className="btn btn-ghost" onClick={() => navigate('/mesas')} disabled={saving}>
            Agora não
          </button>
        </div>
      </form>
    </section>
  );
}
