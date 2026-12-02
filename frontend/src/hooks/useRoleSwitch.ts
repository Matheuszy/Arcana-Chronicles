import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useSession } from '../context/SessionContext';
import { accountService } from '../services/accountService';
import { AccountRole } from '../services/authService';
import { useToast } from '../components/ui/Toast';
import { useConfirm } from '../components/ui/Confirm';
import { hasUnsavedChanges } from './useUnsavedChanges';

export const ROLE_NAME: Record<AccountRole, string> = { JOGADOR: 'Jogador', MESTRE: 'Mestre' };

export const otherRole = (role: AccountRole): AccountRole => (role === 'MESTRE' ? 'JOGADOR' : 'MESTRE');

export function useRoleSwitch() {
  const navigate = useNavigate();
  const { chooseRole } = useSession();
  const { notify } = useToast();
  const confirm = useConfirm();
  const [switching, setSwitching] = useState(false);

  const switchTo = async (role: AccountRole, destination = '/mesas') => {
    if (
      hasUnsavedChanges() &&
      !(await confirm({
        title: `Trocar para ${ROLE_NAME[role]}?`,
        message: 'A ficha que você está editando tem alterações que ainda não foram salvas e serão perdidas.',
        confirmLabel: 'Trocar e descartar',
        cancelLabel: 'Continuar editando',
        danger: true,
      }))
    ) {
      return;
    }
    setSwitching(true);
    try {
      const session = await accountService.switchRole(role);
      chooseRole(session.papel, session.username, session.id, session.token);
      notify(`Agora você está como ${ROLE_NAME[session.papel]}.`, 'success');
      navigate(destination);
    } catch (e: unknown) {
      notify(e instanceof Error ? e.message : 'Não foi possível trocar de papel.', 'danger');
    } finally {
      setSwitching(false);
    }
  };

  return { switchTo, switching };
}
