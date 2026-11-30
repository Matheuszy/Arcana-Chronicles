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
    version: '1.4.0',
    capa: 'Códice das Duas Faces',
    title: 'Uma só jornada',
    date: '2026-11-30',
    prologue: [
      'Dizem que todo aventureiro tem duas faces: a de quem enfrenta o perigo e a de quem o narra à mesa.',
      'Por muito tempo, a guilda exigiu um nome para cada uma. Este códice conta o dia em que as duas faces passaram a caber num só viajante.',
    ],
    chapters: [
      {
        title: 'Um só nome',
        paragraphs: [
          'Agora cada pessoa tem uma única conta. Ao lado do botão Sair, um selo mostra o papel do momento: fora da mesa, basta tocá-lo para trocar entre Jogador e Mestre. A troca também fica em Minha conta.',
          'Quem chega à guilda não precisa mais escolher um lado. Toda conta nova começa como Jogador, e o último papel escolhido é lembrado no próximo acesso.',
        ],
      },
      {
        title: 'Duas contas, um destino',
        paragraphs: [
          'Quem tinha uma conta de mestre e outra de jogador com o mesmo e-mail é convidado, ao entrar, a uni-las. Basta confirmar a senha da outra conta, escolher o nome e criar uma nova senha.',
          'Fichas, mesas e amigos das duas seguem juntos para a conta que fica. Daqui em diante, cada e-mail pertence a uma só conta.',
        ],
      },
      {
        title: 'Todas as fichas no mesmo baú',
        paragraphs: [
          'Personagens e NPCs agora moram na mesma lista. Em qualquer papel, fora da mesa, você cria e edita os dois tipos de ficha.',
          'Na mesa, cada um vê o que lhe cabe: o jogador escolhe entre os seus personagens, e o mestre, entre os seus NPCs.',
        ],
      },
      {
        title: 'Convites e chamados',
        paragraphs: [
          'O mestre pode convidar qualquer amigo para a mesa. Para aceitar, é preciso estar como Jogador, e o próprio convite oferece a troca.',
          'Quando alguém pede para entrar numa mesa, o aviso chega a quem a conduz, seja qual for o papel do momento. E, antes de apagar uma conta, a guilda mostra quantas fichas e mesas partirão com ela.',
        ],
      },
      {
        title: 'Retratos de heróis',
        paragraphs: [
          'Todo herói merece um rosto. A ficha ganhou espaço para um retrato, que pode ser escolhido antes mesmo de salvar. Ele é opcional e pode ser trocado ou removido quando você quiser.',
          'O retrato aparece no cartão da ficha e, na mesa, para o dono e para o mestre.',
        ],
      },
      {
        title: 'O rosto do viajante',
        paragraphs: [
          'Você também pode mostrar o seu. Em Minha conta, escolha uma foto de perfil, se quiser.',
          'Ela aparece no topo da tela, ao lado do seu nome, e na lista dos seus amigos. Sem foto, ficam as suas iniciais.',
        ],
      },
      {
        title: 'Diante do espelho',
        paragraphs: [
          'Uma nova aba, Aparência, guarda idade, altura, peso, olhos, pele, cabelo e uma descrição livre do personagem. Tudo aparece também na ficha da mesa.',
          'Ali mora a balança: armas, armaduras, itens e moedas somam a carga, que é comparada à capacidade de Força × 7,5 kg. Se passar do limite, a ficha avisa, sem impedir nada.',
        ],
      },
      {
        title: 'O arsenal dos ferreiros',
        paragraphs: [
          'Armas e armaduras agora saem de um catálogo do SRD 5.1 em português. Escolha uma peça, e dano, tipo de dano, propriedades, CA e peso se preenchem sozinhos.',
          'Tudo pode ser ajustado: a peça recebe o selo "Editada" e pode voltar ao original. Na mesa, a ficha mostra o tipo de dano e o peso.',
        ],
      },
      {
        title: 'A mochila contada',
        paragraphs: [
          'Cada item da mochila tem quantidade e peso, e pode ser escolhido do catálogo de equipamentos de aventura e ferramentas.',
          'O que você já carregava foi arrumado sozinho: "Vela (5)" virou Vela ×5, e os pacotes de equipamento seguiram o mesmo caminho.',
        ],
      },
      {
        title: 'A língua comum',
        paragraphs: [
          'As 319 magias do grimório foram traduzidas para o português: nomes, descrições, classes e distâncias, agora em metros.',
          'Quem lembra do nome em inglês ainda encontra a magia, que aparece com o nome original entre parênteses. As magias da ficha que você editou ou criou continuam como estavam.',
        ],
      },
      {
        title: 'Por suas próprias mãos',
        paragraphs: [
          'O antigo desafio agora se chama teste. E nele você pode ajudar a si mesmo com vantagem, dado bônus ou cancelando uma desvantagem, uma vez por tentativa e sem gastar a reação.',
          'A percepção passiva passou a seguir a perícia Percepção: 10, mais o modificador de Sabedoria, mais a proficiência, só se você for proficiente, e em dobro com especialização.',
        ],
      },
      {
        title: 'Os dados do nascimento',
        paragraphs: [
          'As rolagens de atributos feitas na criação da ficha agora ficam no histórico: cada atributo com os seus quatro dados, e o descartado riscado.',
          'O histórico se dividiu em três listas: Atributos, Vida e Moedas. Fichas criadas antes desta versão não têm essas rolagens para mostrar.',
        ],
      },
      {
        title: 'A biblioteca',
        paragraphs: [
          'Os pergaminhos do mural deram lugar a uma biblioteca. Em Notas de atualização, cada versão é um livro na estante, pronto para ser folheado.',
          'Os livros coloridos podem ser lidos. Os cinzentos ainda esperam ser escritos.',
        ],
      },
    ],
    epilogue: 'Este é o quarto volume da estante. Devolva-o ao seu lugar quando terminar: outros ainda virão.',
  },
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
