export interface ReleaseChapter {
  title: string;
  paragraphs: string[];
}

export interface ReleaseNotes {
  version: string;
  capa: string;
  title: string;
  date: string;
  prologue: string[];
  chapters: ReleaseChapter[];
  epilogue: string;
}

export const RELEASE_NOTES: ReleaseNotes[] = [
  {
    version: '1.3.0',
    capa: 'Grimório das Runas Esquecidas',
    title: 'O grimório',
    date: '2026-11-22',
    prologue: [
      'Por séculos, as runas deste grimório dormiram no fundo da biblioteca da guilda, cobertas de poeira e de esquecimento.',
      'Numa noite de lua nova, os magos as despertaram. Desde então, escrever magias nunca mais foi o mesmo.',
    ],
    chapters: [
      {
        title: 'O catálogo desperto',
        paragraphs: [
          'Comece a escrever o nome de uma magia ou de um truque, e o grimório sussurra as do SRD 5.1. Escolha uma, e todos os campos se preenchem na hora.',
          'As magias das classes da sua ficha são as primeiras a responder ao chamado.',
        ],
      },
      {
        title: 'Cada runa em seu lugar',
        paragraphs: [
          'Escola, tempo de conjuração, alcance, componentes, material, duração, concentração, ritual, níveis superiores e classes ganharam, cada um, o seu próprio campo na ficha.',
          'E assim permanecem também na mesa, diante de todos.',
        ],
      },
      {
        title: 'Sua própria versão',
        paragraphs: [
          'Todos os campos podem ser reescritos, antes e depois de salvar. A mudança fica só na sua ficha: a magia recebe o selo "Editada", e o texto original pode ser restaurado quando você quiser.',
        ],
      },
      {
        title: 'Habilidades em fileiras',
        paragraphs: [
          'Habilidades de classe e de subclasse, habilidades de raça e talentos deixaram de ser um bloco de texto e viraram listas, como os itens da mochila.',
          'Cada uma tem nome e uma descrição de até 1000 caracteres.',
        ],
      },
      {
        title: 'A língua antiga',
        paragraphs: [
          'As magias do catálogo chegam em inglês, como foram escritas no SRD original.',
          'As magias que você já tinha anotado continuam exatamente como estavam.',
        ],
      },
      {
        title: 'Tinta mais escura',
        paragraphs: [
          'Os escribas trocaram a tinta: textos que mal se viam ficaram mais legíveis.',
          'E as quebras de linha que você escreve agora aparecem na ficha, como devem.',
        ],
      },
    ],
    epilogue: 'Feche o grimório com cuidado. As runas continuam acesas, à espera do próximo feitiço.',
  },
  {
    version: '1.2.0',
    capa: 'Crônica da Muralha de Ferro',
    title: 'Mesa de guerra',
    date: '2026-11-10',
    prologue: [
      'Diante da Muralha de Ferro, as batalhas nunca acontecem uma de cada vez.',
      'Esta crônica registra como a mesa de guerra da guilda aprendeu a domar o caos, golpe a golpe.',
    ],
    chapters: [
      {
        title: 'Muitas frentes',
        paragraphs: [
          'O mestre agora conduz mais de uma luta na mesma mesa, cada uma com o seu nome. Quem luta acompanha a própria batalha em destaque e vê um resumo das outras frentes.',
          'Quando chega o seu turno, um aviso surge no meio da tela e o celular vibra. Ninguém mais perde a vez por distração.',
        ],
      },
      {
        title: 'Reforços e sombras',
        paragraphs: [
          'Quem chega atrasado ainda pode entrar na luta: rola a iniciativa ao fim do turno atual, e toda a mesa lê "Fulano entrou na partida".',
          'O mestre, por sua vez, aprendeu a esconder criaturas na ordem de iniciativa. Na vez delas, os jogadores só veem "Turno do mestre"… até que a sombra se revele.',
        ],
      },
      {
        title: 'O golpe fora de hora',
        paragraphs: [
          'Uma vez por rodada, fora do próprio turno, cada combatente pode reagir, como num ataque de oportunidade.',
          'A rolagem aparece no chat marcada como reação, e ela volta no início do seu próximo turno.',
        ],
      },
      {
        title: 'Desafios diante de todos',
        paragraphs: [
          'Todo desafio agora é anunciado para a mesa inteira, mas a CD fica em segredo para quem só assiste.',
          'E o resultado só vale depois que quem desafiou confirma, para dar tempo de os dados de ajuda chegarem.',
        ],
      },
      {
        title: 'Mãos amigas, mãos traiçoeiras',
        paragraphs: [
          'No teste de outro jogador, você pode dar um dado bônus, um dado de penalidade, vantagem ou desvantagem. Em combate, isso gasta a sua reação.',
          'E quem recebe uma ajuda tem o direito de recusá-la.',
        ],
      },
      {
        title: 'Ordem de batalha',
        paragraphs: [
          'A iniciativa passou a somar a Destreza e o novo bônus de iniciativa da ficha, para talentos como Alerta.',
          'A lista de combatentes ficou mais fácil de ler no celular, e os campos de nível, dado de vida e dados disponíveis da ficha finalmente se alinharam.',
        ],
      },
    ],
    epilogue: 'A muralha segue de pé, e as batalhas continuam. Que seus dados rolem alto.',
  },
  {
    version: '1.1.0',
    capa: 'Diário do Viajante de Pedra',
    title: 'A ficha completa',
    date: '2026-11-08',
    prologue: [
      'Este diário pertenceu a um viajante que atravessou o reino com nada além de uma folha de papel e muita coragem.',
      'Um dia, os escribas da Guilda Arcana lhe deram uma ficha à altura da jornada. Estas páginas contam o que mudou.',
    ],
    chapters: [
      {
        title: 'Seis portas',
        paragraphs: [
          'A ficha deixou de ser um pergaminho sem fim e ganhou seis portas: Personagem, Atributos, Habilidades, Equipamento, Magias e Rolagens. No celular, basta deslizar o dedo para passar de uma à outra.',
          'Cada porta só se abre quando você bate nela, por isso a ficha carrega mais depressa.',
        ],
      },
      {
        title: 'Entre a vida e a morte',
        paragraphs: [
          'Quando o mestre concede inspiração, agora há onde marcá-la.',
          'E se o viajante cair, os sucessos e as falhas contra a morte ficam anotados, até que um único botão apague tudo e ele se levante outra vez.',
        ],
      },
      {
        title: 'Línguas, ofícios e passado',
        paragraphs: [
          'O viajante anota os idiomas que fala, com sugestões dos mais comuns, e as ferramentas, armas e armaduras que domina.',
          'Seu passado também ganhou lugar: antecedente, traços de personalidade, ideais, vínculos e defeitos, cada um no seu canto da ficha.',
        ],
      },
      {
        title: 'Olhos atentos, caminhos novos',
        paragraphs: [
          'A ficha passou a calcular sozinha a percepção passiva: 10, mais o modificador de Sabedoria, mais o bônus de proficiência.',
          'E os caminhos se multiplicaram: voo, natação, escalada, escavação e bônus de caminhada, com a origem de cada um e a marca de temporário.',
        ],
      },
      {
        title: 'O sangue e o ouro',
        paragraphs: [
          'Cada classe trouxe o seu dado de vida. Ao subir de nível, o viajante rola a vida; para se recuperar, gasta dados de vida. Na mesa, a rolagem aparece no chat.',
          'A bolsa guarda cobre, prata, electro, ouro e platina. As moedas iniciais são roladas uma única vez, fora da mesa; depois, ele soma o que o mestre narrar.',
        ],
      },
      {
        title: 'A mochila e o escudo',
        paragraphs: [
          'Para partir depressa, basta escolher um dos sete pacotes clássicos, como o do Explorador ou o do Sacerdote, e os itens entram direto na ficha.',
          'Se uma magia de proteção ou um item encantado reforçar a defesa, o bônus é somado à CA ali mesmo, durante a mesa.',
        ],
      },
      {
        title: 'A memória dos dados',
        paragraphs: [
          'As 50 rolagens mais recentes de cada ficha ficam guardadas, e o mestre da mesa pode consultá-las.',
          'Na criação da ficha, os seis atributos podem ser rolados até três vezes. Depois, o viajante fica com o resultado ou ajusta à mão.',
        ],
      },
      {
        title: 'Companheiros de estrada',
        paragraphs: [
          'Por fim, a lista de amigos ficou mais fácil de ler na tela pequena, para que nenhum companheiro se perca pelo caminho.',
        ],
      },
    ],
    epilogue: 'Assim termina este volume. O viajante seguiu viagem, e a guilda continuou escrevendo.',
  },
];

export const LATEST_RELEASE = RELEASE_NOTES[0];
