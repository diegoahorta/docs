const fs = require('fs');
const D = require('docx');
const { Document, Packer, Paragraph, TextRun, Table, TableRow, TableCell, WidthType, ShadingType, AlignmentType,
  HeadingLevel, LevelFormat, Header, Footer, PageNumber, BorderStyle, TableOfContents, PageBreak } = D;

const LEVELS = JSON.parse(fs.readFileSync(__dirname + '/levels.json', 'utf8'));
const parse = s => s.split('|').map(x => ({ k: x[0], t: x.slice(2) }));
const join = a => a.reduce((s, c) => !s ? c.t : (/'$/.test(s) || /^[.,]$/.test(c.t) ? s + c.t : s + ' ' + c.t), '');
const strip = h => h.replace(/<\/p>/g, ' ').replace(/<[^>]+>/g, '').replace(/&amp;/g, '&');

const INK = '4A3560', PINK = 'FF7FAE', FONT = 'Arial';
const W = 9638; // A4 com margens de 2 cm

// texto com **negrito**
function runs(text, o = {}) {
  return text.split(/(\*\*[^*]+\*\*)/).filter(Boolean).map(p =>
    p.startsWith('**') ? new TextRun({ text: p.slice(2, -2), bold: true, ...o }) : new TextRun({ text: p, ...o }));
}
const P = (t, o = {}) => new Paragraph({ children: runs(t), spacing: { after: 120 }, ...o });
const H1 = t => new Paragraph({ heading: HeadingLevel.HEADING_1, children: [new TextRun(t)] });
const H2 = t => new Paragraph({ heading: HeadingLevel.HEADING_2, children: [new TextRun(t)] });
const H3 = t => new Paragraph({ heading: HeadingLevel.HEADING_3, children: [new TextRun(t)] });
const B = (t, lvl = 0) => new Paragraph({ numbering: { reference: 'bul', level: lvl }, children: runs(t), spacing: { after: 60 } });
const N = (t, ref = 'num') => new Paragraph({ numbering: { reference: ref, level: 0 }, children: runs(t), spacing: { after: 60 } });

const border = { style: BorderStyle.SINGLE, size: 4, color: 'E9C9DA' };
const borders = { top: border, bottom: border, left: border, right: border };
function table(widths, head, rows, opts = {}) {
  const cell = (t, w, hd, fill) => new TableCell({
    width: { size: w, type: WidthType.DXA }, borders,
    shading: { fill: hd ? INK : (fill || 'FFFFFF'), type: ShadingType.CLEAR, color: 'auto' },
    margins: { top: 70, bottom: 70, left: 110, right: 110 },
    children: String(t).split('\n').map(line => new Paragraph({ children: runs(line, hd ? { color: 'FFFFFF', bold: true } : {}), spacing: { after: 0 } })),
  });
  return new Table({
    width: { size: widths.reduce((a, b) => a + b, 0), type: WidthType.DXA }, columnWidths: widths,
    rows: [new TableRow({ tableHeader: true, children: head.map((h, i) => cell(h, widths[i], true)) }),
      ...rows.map((r, ri) => new TableRow({ cantSplit: true, children: r.map((c, i) => cell(c, widths[i], false, (opts.fills && opts.fills[ri] && i === 0) ? opts.fills[ri] : (ri % 2 ? 'FFF6FA' : 'FFFFFF'))) }))],
  });
}
const space = () => new Paragraph({ children: [], spacing: { after: 120 } });
const callout = (title, text) => new Table({
  width: { size: W, type: WidthType.DXA }, columnWidths: [W],
  rows: [new TableRow({ children: [new TableCell({
    width: { size: W, type: WidthType.DXA },
    borders: { top: { style: BorderStyle.NONE, size: 0, color: 'FFFFFF' }, bottom: { style: BorderStyle.NONE, size: 0, color: 'FFFFFF' }, right: { style: BorderStyle.NONE, size: 0, color: 'FFFFFF' }, left: { style: BorderStyle.SINGLE, size: 24, color: PINK } },
    shading: { fill: 'FFF0F6', type: ShadingType.CLEAR, color: 'auto' },
    margins: { top: 120, bottom: 120, left: 200, right: 200 },
    children: [new Paragraph({ children: [new TextRun({ text: title, bold: true, color: INK })], spacing: { after: 60 } }), new Paragraph({ children: runs(text), spacing: { after: 0 } })],
  })] })],
});

// ---------- conteúdo por nível ----------
const LV = [
  { pages: 'pp. 7–8', obj: ['Conjugar **être** e **avoir** no presente nas formas afirmativa e negativa.', 'Distinguir estado/identidade (être) de posse/idade/expressões fixas (avoir).', 'Formular perguntas de sim/não com **est-ce que**.'],
    book: ['Ler em voz alta os diálogos “Dans une cité universitaire” e “À la cafétéria” (p. 7).', 'Ex. 2 e 3 (p. 8): identificar e completar com être/avoir, antes do jogo.', 'Ex. 5 (p. 8): fazer frases a partir de pistas — ótimo para a etapa de produção.', 'Ex. 7 (p. 8): “À vous !” — respostas livres em duplas, depois do jogo.'],
    err: [['*Je suis 25 ans', 'Idade usa avoir: j’ai 25 ans.'], ['*Vous avez libres ?', 'Estado usa être: vous êtes libres ?'], ['*Je ne ai pas', 'Elisão: je n’ai pas.']] },
  { pages: 'pp. 9–11', obj: ['Usar **il y a** para presença/existência e **c’est / ce sont** para identidade e comentário.', 'Usar **il n’y a pas de** + nome.', 'Concordar o adjetivo em gênero e número e posicioná-lo antes ou depois do nome.'],
    book: ['Quadro “Il y a / C’est” e “L’adjectif qualificatif” (p. 10).', 'Ex. 2 e 3 (p. 11): il y a × c’est — fazer antes do nível 2.', 'Ex. 4 e 5 (p. 11): forma e posição do adjetivo.', 'Ex. 6 (p. 11): texto sobre Conques — usar como produção final.'],
    err: [['*C’est beaucoup de touristes', 'Existência → il y a.'], ['*Il n’y a pas un problème', 'Depois da negação: pas de.'], ['*un stylo bleue / *une église beau', 'Concordância com o nome; cor depois, beau/belle antes.']] },
  { pages: 'pp. 12–14', obj: ['Conjugar verbos do 1º grupo (-er) no presente.', 'Aplicar as elisões **j’**, **n’**, **qu’**.', 'Diferenciar **est-ce que** (sim/não) de **qu’est-ce que** (resposta aberta).', 'Usar **ne… plus** (não… mais).'],
    book: ['Diálogo “Alexandre travaille !” (p. 12): sublinhar os verbos em -er.', 'Quadro “Le présent des verbes en -er” e “La question” (p. 13).', 'Ex. 2 e 3 (p. 14): formas je/vous e transformação.', 'Ex. 4 e 6 (p. 14): associar perguntas e responder livremente.'],
    err: [['*Je travailles', 'O -s é só de tu; je travaille.'], ['*Je aime', 'Elisão obrigatória: j’aime.'], ['*Est-ce que vous mangez ? (querendo “o que”)', 'Resposta aberta → qu’est-ce que.']] },
  { pages: 'pp. 15–16', obj: ['Conjugar os irregulares **faire** e **prendre** (e derivados).', 'Descrever o tempo com **il fait** + adjetivo.', 'Formar perguntas com palavra interrogativa + **est-ce que**.', 'Responder **si** a uma pergunta negativa.'],
    book: ['Diálogos “Vous faites du sport ?” e “À l’arrêt de bus” (p. 15).', 'Quadros “Faire”, “Prendre” e “La question (suite)” (p. 16).', 'Dramatizar o diálogo do ponto de ônibus trocando os meios de transporte.'],
    err: [['*Vous faisez', 'Irregular: vous faites.'], ['*Ils prendent', 'Ils prennent (dois n).'], ['*Oui, je prends… (a pergunta negativa)', 'Depois de pergunta negativa: si.']] },
];

const FOCO = ['Conjugação de être e avoir; negação ne… pas; est-ce que', 'Il y a × c’est; il n’y a pas de; concordância e posição do adjetivo', 'Presente dos verbos em -er; elisões; est-ce que × qu’est-ce que; ne… plus', 'Faire e prendre; il fait + clima; palavra interrogativa + est-ce que; si'];
const COLORS = [
  ['FF9FC6', 'Rosa', 'Sujeito isolado', 'Je, Ils, tu'],
  ['6CB8FF', 'Azul', 'Sujeito + verbo (núcleo da frase)', 'Je suis, Vous faites'],
  ['C49BFF', 'Lilás', 'Pergunta', 'Est-ce que, Qu’est-ce que, Où'],
  ['FF9F6B', 'Laranja', 'Negação', 'ne, pas, plus, Il n’y a pas'],
  ['6FE0B4', 'Menta', 'Adjetivo', 'fatiguée, belle, bleu'],
  ['FFD25E', 'Amarelo', 'Complemento (lugar, tempo, objeto)', 'du jogging, à Paris'],
  ['FF8FB8', 'Rosa-chiclete', 'Conector / resposta', 'et, Si,'],
  ['EFE7FF', 'Branco-lavanda', 'Pontuação', '? ! .'],
];

const children = [];
// capa
children.push(
  new Paragraph({ spacing: { before: 2400, after: 120 }, children: [new TextRun({ text: 'Chunk Chou', font: FONT, size: 72, bold: true, color: PINK })] }),
  new Paragraph({ spacing: { after: 360 }, children: [new TextRun({ text: 'Guia pedagógico do jogo de francês em blocos', font: FONT, size: 36, color: INK })] }),
  new Paragraph({ border: { bottom: { style: BorderStyle.SINGLE, size: 12, color: PINK, space: 4 } }, children: [] }),
  P('Francês língua estrangeira · nível iniciante (A1) · capítulos 1 a 4 do material-base: **être et avoir**, **il y a et c’est (+ adjetivos)**, **verbos do 1º grupo (+ perguntas)** e **faire et prendre (+ perguntas)**.', { spacing: { before: 240, after: 120 } }),
  P('Jogo: https://claude.ai/artifact/8LXbMm7rh27dwhK27cqCYU'),
  new Paragraph({ children: [new PageBreak()] }),
  new Paragraph({ children: [new TextRun({ text: 'Sumário', bold: true, size: 32, color: INK })], spacing: { after: 200 } }),
  ...['1. Apresentação','2. Objetivos de aprendizagem','3. Metodologia','4. Estrutura do jogo','5. Sequência didática sugerida','6. Planos por nível','7. Avaliação','8. Inclusão e acessibilidade','9. Orientações técnicas','10. Gabarito completo'].map(t => new Paragraph({ children: [new TextRun({ text: t, size: 24, color: INK })], spacing: { after: 140 }, border: { bottom: { style: BorderStyle.SINGLE, size: 2, color: 'F3D6E4', space: 4 } } })),
  new Paragraph({ children: [new PageBreak()] }),
);

// 1
children.push(H1('1. Apresentação'),
  P('O **Chunk Chou** é um jogo em 3D, no navegador, em que o aluno monta frases em francês encaixando **blocos de sentido** (chunks) numa prateleira. Cada frase parte de um enunciado em português, e o aluno precisa escolher os blocos certos, na ordem certa, evitando blocos-armadilha com erros típicos de conjugação e estrutura.'),
  P('O conteúdo segue de perto os capítulos 1 a 4 do material-base: as frases vêm dos diálogos e quadros gramaticais do livro, o que permite usar o jogo como ponte entre a leitura do diálogo e os exercícios escritos.'),
  callout('Em resumo', '4 níveis · 37 frases · 8 cores de função · feedback imediato com estrelas, dica gramatical e pronúncia em francês.'),
  space(),
  H2('1.1 Público e pré-requisitos'),
  B('Adolescentes e adultos em nível iniciante (A1 do QECR), em curso presencial, remoto ou autoestudo.'),
  B('Alfabetização em português; nenhum conhecimento prévio de francês é exigido para o nível 1.'),
  B('Dispositivo com navegador atualizado (computador, tablet ou celular). Fones de ouvido são recomendados para o recurso “Ouvir”.'),
);

// 2
children.push(H1('2. Objetivos de aprendizagem'),
  H2('2.1 Objetivo geral'),
  P('Levar o aluno a produzir frases simples e corretas em francês sobre si, sua rotina e seu entorno, reconhecendo a estrutura da frase como uma sequência de blocos funcionais (sujeito + verbo, negação, pergunta, complemento, adjetivo).'),
  H2('2.2 Objetivos por nível'));
LEVELS.forEach((L, i) => { children.push(H3(`Nível ${i + 1} — ${L.name}`)); LV[i].obj.forEach(o => children.push(B(o))); });

// 3
children.push(H1('3. Metodologia'),
  H2('3.1 Por que chunking'),
  P('Falantes fluentes não constroem frases palavra por palavra: eles combinam **blocos pré-fabricados** (“Je suis désolé”, “Il y a”, “Qu’est-ce que”). Ensinar esses blocos como unidades reduz a carga cognitiva do iniciante, evita a tradução literal do português e acelera a fala.'),
  P('No jogo, o aluno manipula blocos — e não palavras soltas — no estilo de construção por peças: primeiro reconhece a função de cada bloco pela cor, depois decide a ordem. Com a repetição, o padrão de cores vira um “molde” mental da frase francesa.'),
  H2('3.2 Código de cores'),
  P('As cores são constantes em todos os níveis. Vale apresentar a legenda antes da primeira partida e mantê-la visível (ela também aparece no rodapé do jogo).'),
  table([1700, 1700, 3638, 2600], ['Cor', 'Nome', 'Função na frase', 'Exemplos'], COLORS.map(c => ['', c[1], c[2], c[3]]), { fills: COLORS.map(c => c[0]) }),
  space(),
  H2('3.3 Blocos-armadilha'),
  P('Toda frase traz um ou dois blocos com um erro previsível (por exemplo, *Je travailles, *Ils prendent, *Vous faisez, ou C’est no lugar de Il y a; o asterisco marca a forma incorreta). Eles obrigam o aluno a **decidir**, e não só a ordenar, e transformam os erros mais comuns da turma em momentos de atenção explícita.'),
  H2('3.4 Feedback graduado'),
  table([2400, 7238], ['Momento', 'O que o jogo faz'], [
    ['Acerto na 1ª tentativa', '3 estrelas, confete, a frase é lida em francês.'],
    ['Acerto na 2ª tentativa', '2 estrelas.'],
    ['Acerto a partir da 3ª tentativa', '1 estrela.'],
    ['Cada erro', 'Os blocos fora do lugar tremem; a mensagem indica a posição do erro ou nomeia o bloco-armadilha usado.'],
    ['A partir do 2º erro', 'A dica gramatical aparece automaticamente.'],
    ['A partir do 3º erro', 'Surge “Mostrar resposta”; a frase conta com 0 estrela.'],
  ]),
  space(),
  P('O botão **Dica** pode ser usado a qualquer momento; usá-lo conta como uma tentativa, o que limita a frase a no máximo 2 estrelas.'),
);

// 4
children.push(H1('4. Estrutura do jogo'),
  table([1300, 2300, 1300, 1100, 3638], ['Nível', 'Tema', 'Livro', 'Frases', 'Foco gramatical'],
    LEVELS.map((L, i) => [String(i + 1), L.name, LV[i].pages, String(L.items.length), FOCO[i]])),
  space(),
  H2('4.1 Como jogar'),
  N('Escolha o nível nas abas do topo. O progresso fica salvo no navegador do aluno.'),
  N('Leia a frase em português, abaixo da cena.'),
  N('Toque nos blocos na cena 3D ou nos botões coloridos abaixo dela, na ordem da frase.'),
  N('Para retirar um bloco, toque nele de novo; “Desfazer” tira o último e “Limpar” recomeça.'),
  N('Clique em **Verificar**. Depois do acerto, **Próxima frase**.'),
  P('Atalhos de teclado: 1–9 escolhem blocos, Backspace desfaz, Enter verifica.', { spacing: { before: 120, after: 120 } }),
);

// 5
children.push(H1('5. Sequência didática sugerida'),
  P('Uma aula de 50 minutos por nível. A sequência segue o ciclo **input → percepção → prática guiada → produção**.'),
  table([2100, 1100, 6438], ['Etapa', 'Tempo', 'Atividade'], [
    ['1. Aquecimento', '5 min', 'Perguntas rápidas com o tema do nível (ex.: “Vous êtes fatigué ?”, “Il fait beau aujourd’hui ?”).'],
    ['2. Input', '10 min', 'Leitura dramatizada do diálogo do livro. Os alunos sublinham blocos úteis (“je fais du…”, “est-ce que tu es…”).'],
    ['3. Percepção', '5 min', 'Apresentar a legenda de cores e montar uma frase do diálogo no quadro, colorindo os blocos.'],
    ['4. Prática guiada', '15 min', 'Jogo em duplas: um lê a frase em português e o outro monta; trocam a cada frase. O professor circula e anota erros recorrentes.'],
    ['5. Sistematização', '10 min', 'Exercícios escritos do livro correspondentes (ver seção 6) e correção coletiva dos erros anotados.'],
    ['6. Produção', '5 min', 'Cada aluno cria uma frase nova trocando um bloco (“Je fais du tennis” → “Je fais du judo”) e a diz em voz alta.'],
  ]),
  space(),
  callout('Variações', 'Ensino remoto: compartilhe a tela e deixe a turma votar o próximo bloco. Autoestudo: peça a meta de 2 estrelas ou mais por frase e um print da tela final do nível. Turma grande: projete o jogo e use cartões coloridos para os alunos “levantarem” a cor do próximo bloco.'),
);

// 6
children.push(H1('6. Planos por nível'));
LEVELS.forEach((L, i) => {
  children.push(H2(`6.${i + 1} Nível ${i + 1} — ${L.name} (${LV[i].pages})`),
    H3('Regra em foco'), P(strip(L.rule).replace(/\s+/g, ' ')),
    H3('Integração com o livro'), ...LV[i].book.map(t => B(t)),
    H3('Erros frequentes e intervenção'),
    table([3800, 5838], ['Erro típico', 'Como intervir'], LV[i].err), space());
});

// 7
children.push(H1('7. Avaliação'),
  P('O jogo oferece avaliação formativa contínua (estrelas por frase e total por nível). Use-a para diagnóstico, não para nota isolada.'),
  table([2500, 7138], ['Desempenho no nível', 'Leitura pedagógica e próximo passo'], [
    ['80–100% das estrelas', 'Domínio da estrutura. Avançar e propor produção livre (exercícios “À vous !”).'],
    ['50–79% das estrelas', 'Domínio parcial. Rever a regra do capítulo e repetir o nível (“Repetir nível” zera as estrelas).'],
    ['Abaixo de 50%', 'Retomar o diálogo do livro, trabalhar a legenda de cores no quadro e jogar em dupla com um colega mais avançado.'],
  ]),
  space(),
  H2('7.1 Rubrica de produção oral (etapa 6)'),
  table([2200, 2479, 2479, 2480], ['Critério', 'Em desenvolvimento', 'Adequado', 'Avançado'], [
    ['Conjugação', 'Erra a forma do verbo', 'Forma correta com apoio', 'Forma correta sem apoio'],
    ['Ordem dos blocos', 'Ordem do português', 'Ordem correta em frase curta', 'Ordem correta com negação ou pergunta'],
    ['Pronúncia', 'Pronuncia letras finais mudas', 'Compreensível', 'Fluida, com elisões e ligações'],
    ['Criatividade', 'Repete a frase do jogo', 'Troca um bloco', 'Cria frase nova e coerente'],
  ]),
);

// 8
children.push(H1('8. Inclusão e acessibilidade'),
  B('**Cores não são a única pista:** cada bloco tem texto legível, e os botões abaixo da cena repetem os blocos em HTML.'),
  B('**Teclado:** o jogo pode ser jogado sem mouse (atalhos 1–9, Backspace, Enter).'),
  B('**Movimento reduzido:** quando o sistema pede menos animação, os blocos param de flutuar e o confete é desligado.'),
  B('**Áudio:** “Ouvir” usa a voz francesa do dispositivo; se não houver voz instalada, o botão não produz som — o professor pode ler a frase.'),
  B('**Ritmo:** não há tempo-limite nem vidas; o erro gera dica, e não punição.'),
);

// 9
children.push(H1('9. Orientações técnicas'),
  B('Acesso pelo link da capa ou pelo arquivo index.html, aberto no navegador (precisa de internet para carregar a biblioteca 3D e a fonte).'),
  B('O progresso (estrelas) fica salvo apenas no navegador daquele aparelho; não é enviado ao professor. Peça um print da tela de resultado se quiser registrar.'),
  B('Em computadores mais antigos, feche outras abas: a cena 3D usa a placa de vídeo.'),
  B('O link do jogo começa privado: compartilhe-o com a turma pelo menu de compartilhamento da página antes da aula.'),
);

// 10 gabarito
children.push(new Paragraph({ children: [new PageBreak()] }), H1('10. Gabarito completo'),
  P('Respostas na ordem dos blocos (separados por “ / ”) e os blocos-armadilha de cada frase.'));
LEVELS.forEach((L, i) => {
  children.push(H2(`Nível ${i + 1} — ${L.name}`),
    table([500, 3100, 3938, 2100], ['#', 'Português', 'Resposta em francês (blocos)', 'Armadilha'],
      L.items.map((it, k) => { const c = parse(it.c); return [String(k + 1), it.pt, `${join(c)}\n${c.map(x => x.t).join(' / ')}`, parse(it.d).map(x => x.t).join('; ')]; })),
    space());
});

const doc = new Document({
  creator: 'Chunk Chou', title: 'Guia pedagógico — Chunk Chou',
  styles: {
    default: { document: { run: { font: FONT, size: 22, color: '2E2340' }, paragraph: { spacing: { line: 288 } } } },
    paragraphStyles: [
      { id: 'Heading1', name: 'Heading 1', basedOn: 'Normal', next: 'Normal', quickFormat: true, run: { font: FONT, size: 34, bold: true, color: INK }, paragraph: { spacing: { before: 360, after: 160 }, keepNext: true, outlineLevel: 0 } },
      { id: 'Heading2', name: 'Heading 2', basedOn: 'Normal', next: 'Normal', quickFormat: true, run: { font: FONT, size: 27, bold: true, color: 'D9497F' }, paragraph: { spacing: { before: 260, after: 120 }, keepNext: true, outlineLevel: 1 } },
      { id: 'Heading3', name: 'Heading 3', basedOn: 'Normal', next: 'Normal', quickFormat: true, run: { font: FONT, size: 23, bold: true, color: INK }, paragraph: { spacing: { before: 180, after: 80 }, keepNext: true, outlineLevel: 2 } },
    ],
  },
  numbering: { config: [
    { reference: 'bul', levels: [{ level: 0, format: LevelFormat.BULLET, text: '•', alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 540, hanging: 270 } } } }] },
    { reference: 'num', levels: [{ level: 0, format: LevelFormat.DECIMAL, text: '%1.', alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 540, hanging: 360 } } } }] },
  ] },
  sections: [{
    properties: { page: { size: { width: 11906, height: 16838 }, margin: { top: 1134, bottom: 1134, left: 1134, right: 1134 } }, titlePage: true },
    headers: { default: new Header({ children: [new Paragraph({ alignment: AlignmentType.RIGHT, children: [new TextRun({ text: 'Chunk Chou · Guia pedagógico', size: 18, color: '8A7299' })] })] }) },
    footers: { default: new Footer({ children: [new Paragraph({ alignment: AlignmentType.CENTER, children: [new TextRun({ children: [PageNumber.CURRENT], size: 18, color: '8A7299' })] })] }) },
    children,
  }],
});
Packer.toBuffer(doc).then(b => { fs.writeFileSync(process.argv[2], b); console.log('ok'); });
