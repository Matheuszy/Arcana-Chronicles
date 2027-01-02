export interface RuleSection {
  title: string;
  items: string[];
}

export const RULES_UPDATED_AT = '02/01/2027';

export const RULE_SECTIONS: RuleSection[] = [
  {
    title: 'Respeito acima de tudo',
    items: [
      'Trate todo mundo com respeito: jogadores, mestres e a equipe do Arcana.',
      'Nada de xingamentos, ofensas pessoais, humilhações, ameaças ou perseguição, nem no chat, nem em nomes, fichas, mesas ou imagens.',
      'Se alguém pedir para você parar com uma brincadeira, pare.',
    ],
  },
  {
    title: 'Sem discriminação',
    items: [
      'Não é permitido racismo, machismo, homofobia, transfobia, capacitismo, xenofobia ou intolerância religiosa, nem "de brincadeira".',
      'Vilões e conflitos da história podem existir na ficção, mas nunca como desculpa para atacar pessoas reais ou grupos.',
    ],
  },
  {
    title: 'Linguagem',
    items: [
      'Evite palavras de baixo calão. Nunca use palavrões para ofender alguém.',
      'O tom de cada mesa é combinado entre o mestre e os jogadores. Na dúvida, prefira o tom mais leve.',
    ],
  },
  {
    title: 'Conteúdo impróprio',
    items: [
      'É proibido publicar nudez, pornografia ou conteúdo sexual explícito em qualquer lugar do Arcana, incluindo capas de mesa, fotos de perfil, fotos de fichas e imagens do chat.',
      'Qualquer conteúdo sexual envolvendo menores de idade é proibido, sem exceção, e será comunicado às autoridades.',
      'Nada de violência real ou gráfica, apologia a crimes, a drogas, a automutilação ou ao suicídio, nem símbolos e propaganda de ódio.',
      'Lutas, monstros e perigos de fantasia fazem parte do jogo. Temas pesados na história devem ser combinados antes com a mesa.',
    ],
  },
  {
    title: 'Spam, golpes e divulgação',
    items: [
      'Não faça propaganda, correntes ou envio repetido de mensagens.',
      'Não compartilhe links suspeitos nem peça senhas, dados bancários ou códigos de outras pessoas.',
      'Não venda, compre ou empreste contas.',
    ],
  },
  {
    title: 'Privacidade',
    items: [
      'Não divulgue dados pessoais de outras pessoas, como endereço, telefone, documentos ou fotos, sem permissão.',
      'Guarde a sua senha só para você. A equipe do Arcana nunca pede a sua senha.',
    ],
  },
  {
    title: 'Contas e jogo limpo',
    items: [
      'Não se passe por outra pessoa nem pela equipe do Arcana.',
      'Não tente burlar o sistema, explorar falhas ou atrapalhar as mesas dos outros. Achou um erro? Conte pra gente no Suporte.',
      'Respeite a condução do mestre durante a sessão. Discordâncias se resolvem conversando.',
    ],
  },
];

export const REPORTING_STEPS = [
  'Para denunciar uma pessoa ou relatar um problema, abra um chamado em Suporte.',
  'Para denunciar a capa de uma mesa, use "Denunciar capa" no card da mesa. Ela some para todos até a equipe analisar.',
];

export const CONSEQUENCES =
  'A equipe do Arcana analisa as denúncias com cuidado. Conforme a gravidade, pode remover conteúdo, encerrar ou excluir mesas, suspender contas por um período ou excluí-las. Casos graves podem ser comunicados às autoridades.';
