import { useState } from 'react';
import Tabs, { panelId, tabId } from '../../components/ui/Tabs';
import { EmptyState, LoadingState } from '../../components/ui/States';
import { useRootAccess } from '../../hooks/useRootAccess';
import AuditTab from './AuditTab';
import OverviewTab from './OverviewTab';
import UsersTab from './UsersTab';
import TablesTab from './TablesTab';
import './Panel.css';

type PanelTab = 'VISAO' | 'USUARIOS' | 'MESAS' | 'AUDITORIA';

const TAB_GROUP = 'panel';

export default function Panel() {
  const { isRoot, checked } = useRootAccess();
  const [tab, setTab] = useState<PanelTab>('VISAO');

  if (!checked) return <section className="page"><LoadingState /></section>;
  if (!isRoot) {
    return (
      <section className="page">
        <EmptyState title="Página não encontrada." />
      </section>
    );
  }

  return (
    <section className="page panel-page">
      <header className="page-head">
        <div>
          <p className="eyebrow">Só para a equipe</p>
          <h1>Painel</h1>
        </div>
      </header>
      <Tabs
        tabs={[
          { id: 'VISAO', label: 'Visão geral' },
          { id: 'USUARIOS', label: 'Usuários' },
          { id: 'MESAS', label: 'Mesas' },
          { id: 'AUDITORIA', label: 'Auditoria' },
        ]}
        active={tab}
        onChange={setTab}
        label="Seções do painel"
        idPrefix={TAB_GROUP}
      />
      <div role="tabpanel" id={panelId(TAB_GROUP, tab)} aria-labelledby={tabId(TAB_GROUP, tab)} className="panel-body">
        {tab === 'VISAO' && <OverviewTab />}
        {tab === 'USUARIOS' && <UsersTab />}
        {tab === 'MESAS' && <TablesTab />}
        {tab === 'AUDITORIA' && <AuditTab />}
      </div>
    </section>
  );
}
