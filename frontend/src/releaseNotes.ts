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
    version: '1.7.0',
    capa: 'Livro das Vozes',
    title: 'Capas, segredos e o balcão da estalagem',
    date: '2027-01-02',
    prologue: [
      'A estalagem ganhou um mural mais bonito, um canto para cochichos e um balcão onde qualquer viajante pode falar com quem cuida da casa.',
      'Também pregamos na porta as regras da casa, para que todas as mesas sigam boas de jogar. Este livro conta cada novidade.',
    ],
    chapters: [
      {
        title: 'Capas para as mesas',
        paragraphs: [
          'O mestre agora pode dar uma capa à sua mesa, como o pôster de uma aventura. Dá para escolher na hora de abrir a mesa ou depois, pelo próprio card no Mural de missões.',
          'A capa fica em pé, no formato de um pôster. Escolha qualquer imagem: o Arcana recorta o centro e ajusta o tamanho sozinho. Trocar ou remover a capa é um toque no card.',
        ],
      },
      {
        title: 'Sussurros entre aventureiros',
        paragraphs: [
          'Dentro da mesa, os jogadores ganharam a aba Segredo. É um canal só deles: o mestre não vê a aba, não lê as mensagens e não consegue escrever nela.',
          'Use para combinar um plano, desconfiar de um NPC ou preparar uma surpresa. O canal funciona até com a mesa pausada e, como o resto do chat, some quando a sessão termina.',
        ],
      },
      {
        title: 'A régua de todos',
        paragraphs: [
          'No volume anterior, a régua da Arena era só sua. Agora ela é compartilhada com todos do combate, ao vivo.',
          'Cada jogador ganha uma cor ao entrar no combate, e o mestre mede sempre em dourado. A régua dos outros mostra o nome de quem está medindo e a distância, e some quando a pessoa limpa, fecha a Arena ou sai.',
        ],
      },
      {
        title: 'O balcão da estalagem',
        paragraphs: [
          'No menu há um novo lugar: Suporte. Ali você abre um chamado para contar um erro, dar uma sugestão ou denunciar alguém, e conversa com a Equipe Arcana até tudo se resolver.',
          'Se uma capa de mesa parecer imprópria, toque em Denunciar capa no card. Ela some para todos até a equipe analisar e decidir se fica ou sai.',
        ],
      },
      {
        title: 'As regras da estalagem',
        paragraphs: [
          'As regras de uso do Arcana agora estão escritas: respeito, nada de discriminação, cuidado com a linguagem, nenhum conteúdo impróprio e nada de golpes. Elas ficam em Minha conta, em Regras da estalagem, e também na tela de entrada.',
          'Um aviso com carinho: a equipe do Arcana cuida para que a estalagem siga acolhedora. Quem desrespeitar as regras pode ter conteúdo removido, mesas encerradas e a conta suspensa ou excluída.',
        ],
      },
    ],
    epilogue: 'Este é o sétimo volume da estante. Pendure a sua capa, cochiche com os companheiros e boas aventuras.',
  },
  {
    version: '1.6.0',
    capa: 'Grimório da Nova Era',
    title: 'As regras de 2024',
    date: '2026-12-28',
    prologue: [
      'Os escribas da guilda passaram o inverno reescrevendo os livros. Cada arma foi pesada de novo, cada magia foi recitada em voz alta até soar certa em português.',
      'Enquanto isso, os ferreiros da Arena consertaram o que rangia no tabuleiro. Este grimório conta as duas obras.',
    ],
    chapters: [
      {
        title: 'O arsenal renovado',
        paragraphs: [
          'Armas, armaduras e itens do catálogo agora seguem as regras de 2024, em português. Os pacotes de equipamento foram refeitos, e chegaram peças novas, como o mosquete e a pistola.',
          'Cada arma ganhou a sua maestria: Trespassar, Raspão, Ágil, Empurrar, Enfraquecer, Lentidão, Derrubar ou Atormentar. Ela aparece na ficha, ao lado do dano.',
          'Tudo continua editável, e o que você muda fica só na sua ficha.',
        ],
      },
      {
        title: 'Magias reescritas',
        paragraphs: [
          'Os 339 truques e magias do catálogo foram traduzidos das regras de 2024, do primeiro truque ao Desejo. Algumas mudaram de nome, como a Destruição Radiante e a Confusão Mental, e outras chegaram agora, como a Palavra de Poder Curar, o Tsunami e o Sopro do Dragão.',
          'As magias que já estavam na sua ficha continuam como você as deixou. As que vieram do livro antigo e nunca foram mexidas aparecem marcadas como SRD 5.1, com o botão Atualizar para 2024. As que você editou seguem marcadas como editadas.',
          'Os talentos continuam como eram por enquanto. A origem dos textos agora aparece nas abas Equipamento e Magias da ficha.',
        ],
      },
      {
        title: 'Reparos na Arena',
        paragraphs: [
          'O mestre agora tira do combate um monstro, um NPC ou um chefe que caiu ou fugiu: basta tocar no token, ou no nome dele na lista de iniciativa, e escolher Tirar do combate. Se era a vez dele, o turno passa para o próximo. A ficha continua guardada para a próxima batalha.',
          'A vida anotada na ficha de um monstro agora chega à barra dele, mesmo quando os jogadores não veem a barra. Quando uma ficha tem vários tokens, como quatro goblins, cada um segue com a própria vida.',
          'Nos efeitos do mapa, Limpar agora diz o que limpa: a camada escolhida ou todos os efeitos de uma vez. Quando não há nada para limpar, o botão fica apagado.',
        ],
      },
      {
        title: 'O livro de sangue do mestre',
        paragraphs: [
          'Ao lado do mapa, o mestre ganhou o painel Vida dos monstros. Ele mostra cada inimigo, agrupado pela ficha de onde veio, com a vida em números e a barra colorida.',
          'Em cada linha, digite a quantidade e escolha Dano ou Cura. O olho decide se os jogadores veem aquela barra, e tocar no nome leva até o token no mapa. Só o mestre vê este painel.',
        ],
      },
    ],
    epilogue: 'Este é o sexto volume da estante. As páginas ainda cheiram a tinta fresca: leia com calma antes da próxima sessão.',
  },
  {
    version: '1.5.0',
    capa: 'Atlas dos Campos de Batalha',
    title: 'A Arena',
    date: '2026-12-13',
    prologue: [
      'Até hoje, as batalhas da guilda existiam só na voz do mestre e na imaginação de quem ouvia. Cada um via o seu próprio campo, e ninguém sabia ao certo onde estava o goblin.',
      'Os cartógrafos decidiram que era hora de desenhar o chão. Este atlas conta como nasceu a Arena.',
    ],
    chapters: [
      {
        title: 'A batalha que não se perde',
        paragraphs: [
          'O combate agora fica guardado. Se todos saírem da mesa, se o mestre deixar a sessão ou se a guilda fechar as portas por um instante, ele espera exatamente onde parou: a rodada, o turno, as iniciativas, as reações e as posições de cada um.',
          'Basta reabrir a sala, e a luta continua de onde ficou.',
        ],
      },
      {
        title: 'O chão desenhado',
        paragraphs: [
          'Quem está num combate ganha o botão Arena. Ele troca o centro da sala por um tabuleiro quadriculado, com um token para cada combatente, e o chat passa para uma gaveta ao lado. No celular, ele sobe de baixo.',
          'Os tokens são medalhões com borda pela natureza de quem representam: dourada para jogadores, verde para aliados, vermelha para monstros e roxa para chefes. Criaturas grandes ocupam mais quadrados, do Médio ao Imenso.',
          'No topo, a faixa de iniciativa mostra quem age e quem vem depois. O token da vez brilha, e o seu ganha uma estrela.',
        ],
      },
      {
        title: 'Cada um no seu passo',
        paragraphs: [
          'No seu turno, arraste o seu token ou toque nele e depois no quadrado de destino. A Arena mostra a distância em metros enquanto você anda. O mestre move qualquer token, a qualquer momento.',
          'Ninguém sai do tabuleiro nem para em cima de outro combatente. Quando a mesa é pausada, a Arena congela até o mestre voltar.',
        ],
      },
      {
        title: 'Rostos no tabuleiro',
        paragraphs: [
          'O retrato da ficha agora aparece no token. Quem não tem retrato continua com as iniciais.',
          'As criaturas que o mestre esconde ficam só aos olhos dele: para os jogadores, elas simplesmente não estão lá.',
        ],
      },
      {
        title: 'Apontar, medir e guiar',
        paragraphs: [
          'Segure o dedo num quadrado, use Alt + clique ou escolha a ferramenta Marcar, e um sinal pulsa por alguns segundos para todos do combate, com o seu nome.',
          'A régua mede qualquer distância sem mover nada, e só você a vê. Os botões Vez atual e Meu token levam direto até quem importa.',
          'Quando um combate começa, quem está nele recebe o aviso "Combate!" com o atalho Abrir Arena. E quem prefere o teclado move o token com as setas e confirma com Enter.',
        ],
      },
      {
        title: 'Mapas de verdade',
        paragraphs: [
          'O mestre pode estender um mapa sob a Arena: uma imagem por combate, de masmorra, floresta ou taverna.',
          'A grade se ajusta ao desenho. O tamanho do quadrado e a posição da grade podem ser calibrados até coincidir com o quadriculado do mapa, e as linhas podem até sumir. Os tokens continuam no mesmo ponto do mapa.',
        ],
      },
      {
        title: 'O sangue na barra',
        paragraphs: [
          'Cada token ganhou uma barra de vida. A dos personagens segue a ficha e muda na hora, seja com dano anotado, rolagem de vida ou dados de vida gastos.',
          'Cada monstro tem a sua própria vida, então quatro goblins da mesma ficha caem um de cada vez. O mestre aplica dano e cura direto na Arena e decide, token a token, se os jogadores veem a barra dos inimigos.',
          'Os números ficam com o mestre e com o dono de cada personagem. Os outros veem só a barra, que passa do verde ao amarelo e ao vermelho. Quem chega a zero cai, cinzento, no chão da Arena.',
        ],
      },
      {
        title: 'O que a sombra esconde',
        paragraphs: [
          'Com pincel e borracha, o mestre cobre partes do mapa com sombra. Os jogadores veem só escuridão ali, e o monstro que espreita dentro dela não aparece, nem na faixa de iniciativa.',
          'A névoa é mais gentil: deixa ver o caminho, mas embaça quem está nela.',
          'Ao enviar um mapa novo, o mestre pode prepará-lo em segredo. Os jogadores esperam no escuro enquanto ele escolhe o que fica coberto, e o mapa só aparece quando ele decide mostrar. Durante a batalha, a borracha revela o caminho aos poucos.',
        ],
      },
      {
        title: 'Céus revoltos',
        paragraphs: [
          'Chuva, neve e brasas podem cair sobre a Arena inteira ou só sobre um canto dela, pintadas e apagadas do mesmo jeito que a sombra.',
          'São só para os olhos: não escondem ninguém. Quem pede menos movimento ao sistema vê o clima parado.',
        ],
      },
    ],
    epilogue: 'Este é o quinto volume da estante. Dobre o mapa com cuidado: a próxima batalha já está sendo desenhada.',
  },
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
