// Gera src/main/resources/catalogo/exercicios.json a partir do free-exercise-db (Unlicense)
// e dos nomes em portugues de tools/catalogo/traducoes-*.txt (linhas "Nome em ingles | Nome em portugues").
//
// Uso (na raiz do trainingapp-api):
//   node tools/catalogo/gerar-catalogo.mjs [caminho/para/exercises.json]
// Sem argumento, baixa o dataset do GitHub no mesmo commit das fotos (trainingapp.catalogo.imagens-url):
// a main muda nomes e tira exercicios, o que quebraria as traducoes.

import { readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const URL_DATASET = 'https://raw.githubusercontent.com/yuhonas/free-exercise-db/f00c92c7dcf1216a928a52c3706c7ce8e2f71ed5/dist/exercises.json';
const aqui = dirname(fileURLToPath(import.meta.url));
const saida = join(aqui, '..', '..', 'src', 'main', 'resources', 'catalogo', 'exercicios.json');

const GRUPO = {
  abdominals: 'ABDOMEN',
  hamstrings: 'POSTERIORES',
  adductors: 'ADUTORES',
  abductors: 'ABDUTORES',
  quadriceps: 'QUADRICEPS',
  biceps: 'BICEPS',
  triceps: 'TRICEPS',
  shoulders: 'OMBROS',
  chest: 'PEITO',
  'middle back': 'COSTAS',
  lats: 'COSTAS',
  'lower back': 'LOMBAR',
  traps: 'TRAPEZIO',
  calves: 'PANTURRILHA',
  glutes: 'GLUTEOS',
  forearms: 'ANTEBRACO',
  neck: 'PESCOCO',
};

const EQUIPAMENTO = {
  barbell: 'BARRA',
  'e-z curl bar': 'BARRA',
  dumbbell: 'HALTERES',
  machine: 'MAQUINA',
  cable: 'CABO',
  'body only': 'PESO_CORPORAL',
  kettlebells: 'KETTLEBELL',
  bands: 'ELASTICO',
  other: 'OUTRO',
  'foam roll': 'OUTRO',
  'medicine ball': 'OUTRO',
  'exercise ball': 'OUTRO',
};

function lerTraducoes() {
  const mapa = new Map();
  const arquivos = readdirSync(aqui).filter((f) => /^traducoes-.*\.txt$/.test(f)).sort();
  for (const arquivo of arquivos) {
    readFileSync(join(aqui, arquivo), 'utf8').split(/\r?\n/).forEach((linha, i) => {
      if (!linha.trim()) return;
      const partes = linha.split(' | ');
      if (partes.length !== 2) throw new Error(`${arquivo}:${i + 1}: formato invalido: ${linha}`);
      const [en, pt] = partes.map((p) => p.trim());
      if (mapa.has(en)) throw new Error(`${arquivo}:${i + 1}: traducao duplicada para "${en}"`);
      mapa.set(en, pt);
    });
  }
  return mapa;
}

// Erros de equipamento do dataset (api#49): movimentos de peso corporal marcados com o aparelho de apoio.
const CORRECOES_EQUIPAMENTO = {
  Bodyweight_Flyes: 'PESO_CORPORAL', // rola sobre duas barras no chão; o dataset diz "barbell"
  Bodyweight_Mid_Row: 'PESO_CORPORAL', // remada invertida numa barra; o dataset diz "other"
};

// Categorias do dataset que não cabem em séries x reps x kg; o importador as deixa indisponiveis (api#42).
const CATEGORIAS_OCULTAS = new Set(['cardio', 'stretching', 'plyometrics', 'strongman']);

// Tier (demanda física, 1 a 3): regra por mechanic e grupo, com as exceções de tiers.txt ("slug | tier").
const GRUPOS_GRANDES = new Set(['PEITO', 'COSTAS', 'QUADRICEPS', 'POSTERIORES', 'GLUTEOS', 'LOMBAR']);

function tierPelaRegra(e, grupo) {
  const multi = e.mechanic === 'compound';
  const grande = GRUPOS_GRANDES.has(grupo);
  return multi && grande ? 3 : multi || grande ? 2 : 1;
}

function lerTiers() {
  const mapa = new Map();
  readFileSync(join(aqui, 'tiers.txt'), 'utf8').split(/\r?\n/).forEach((linha, i) => {
    const conteudo = linha.replace(/#.*/, '').trim();
    if (!conteudo) return;
    const [slug, tier] = conteudo.split('|').map((p) => p.trim());
    if (!slug || !/^[123]$/.test(tier ?? '')) throw new Error(`tiers.txt:${i + 1}: formato invalido: ${linha}`);
    if (mapa.has(slug)) throw new Error(`tiers.txt:${i + 1}: tier duplicado para "${slug}"`);
    mapa.set(slug, Number(tier));
  });
  return mapa;
}

// Grupos secundários (api#53, web#84): até 2 além do principal, com peso 0.5 (sinergista com crescimento
// documentado ou papel grande) ou 0.25 (sinergista menor); estabilizadores ficam de fora. Regra por grupo e mechanic,
// revisada contra a ExRx e estudos de hipertrofia (testes/amostra-grupamentos.md na pasta raiz), com as exceções de
// grupos.txt ("slug | PRINCIPAL, GRUPO:0.5, GRUPO:0.25"). Os secundários do dataset só decidem o padrão do movimento.
function secundariosPelaRegra(e, grupo) {
  const s = new Set(e.secondaryMuscles.map((m) => GRUPO[m]));
  const olimpico = e.category === 'olympic weightlifting';
  const rosca = /hammer|reverse|zottman/i.test(e.name) ? [['ANTEBRACO', 0.5]] : [['ANTEBRACO', 0.25]];
  if (e.mechanic !== 'compound') return grupo === 'BICEPS' ? rosca : [];
  switch (grupo) {
    case 'QUADRICEPS':
      if (olimpico && s.has('TRAPEZIO')) return [['GLUTEOS', 0.5], ['TRAPEZIO', 0.5]];
      if (olimpico && s.has('OMBROS')) return [['GLUTEOS', 0.5], ['OMBROS', 0.25]];
      // Agachamento: gluteo e adutores crescem, posteriores quase nada (Kubo 2019, Plotkin 2023).
      return /squat/i.test(e.name) ? [['GLUTEOS', 0.5], ['ADUTORES', 0.5]] : [['GLUTEOS', 0.5], ['ADUTORES', 0.25]];
    case 'POSTERIORES':
      return olimpico ? [['GLUTEOS', 0.5], ['TRAPEZIO', 0.5]] : [['GLUTEOS', 0.5], ['ADUTORES', 0.25]];
    case 'GLUTEOS':
      return s.has('QUADRICEPS') ? [['QUADRICEPS', 0.5], ['ADUTORES', 0.25]] : [['POSTERIORES', 0.25], ['ADUTORES', 0.25]];
    case 'LOMBAR':
      return [['GLUTEOS', 0.5], ['POSTERIORES', 0.25]];
    case 'PEITO':
      // Crucifixo e crossover isolam o peito, como os marcados isolation; pullover puxa com o dorsal.
      if (/fly|flye|cross ?over|around the world/i.test(e.name)) return [];
      if (/pullover/i.test(e.name)) return [['COSTAS', 0.5], ['TRICEPS', 0.25]];
      if (/dip/i.test(e.name)) return [['TRICEPS', 0.5], ['OMBROS', 0.5]];
      if (!s.has('TRICEPS') && s.has('COSTAS')) return [['COSTAS', 0.5]];
      return [['OMBROS', 0.5], ['TRICEPS', 0.5]];
    case 'TRICEPS':
      return [['PEITO', 0.5], ['OMBROS', 0.5]];
    case 'OMBROS':
      if (olimpico && s.has('QUADRICEPS')) return [['QUADRICEPS', 0.5], ['TRICEPS', 0.5]];
      if (s.has('TRICEPS')) return [['TRICEPS', 0.5], ['TRAPEZIO', 0.25]];
      if (s.has('TRAPEZIO')) return [['TRAPEZIO', 0.5], ['BICEPS', 0.25]];
      if (s.has('COSTAS')) return [['COSTAS', 0.5], ['BICEPS', 0.25]];
      return [];
    case 'COSTAS':
      // Puxadas (dorsal) gastam mais pegada; remadas (meio das costas), mais deltoide posterior.
      return e.primaryMuscles[0] === 'lats' ? [['BICEPS', 0.5], ['ANTEBRACO', 0.25]] : [['BICEPS', 0.5], ['OMBROS', 0.25]];
    case 'TRAPEZIO':
      if (s.has('GLUTEOS')) return [['GLUTEOS', 0.5], ['OMBROS', 0.25]];
      return /upright|row/i.test(e.name) ? [['OMBROS', 0.5], ['BICEPS', 0.25]] : [];
    case 'BICEPS':
      return rosca;
    default:
      return [];
  }
}

const GRUPOS_VALIDOS = new Set([...Object.values(GRUPO), 'CORPO_INTEIRO', 'CARDIO']);

function lerGrupos() {
  const mapa = new Map();
  readFileSync(join(aqui, 'grupos.txt'), 'utf8').split(/\r?\n/).forEach((linha, i) => {
    const conteudo = linha.replace(/#.*/, '').trim();
    if (!conteudo) return;
    const [slug, lista] = conteudo.split('|').map((p) => p.trim());
    const partes = (lista ?? '').split(',').map((p) => p.trim()).filter(Boolean);
    const [principal, ...resto] = partes;
    const secundarios = resto.map((p) => {
      const [g, peso] = p.split(':');
      return [g, Number(peso)];
    });
    const valido = slug && GRUPOS_VALIDOS.has(principal) && secundarios.length <= 2
      && secundarios.every(([g, peso]) => GRUPOS_VALIDOS.has(g) && g !== principal && (peso === 0.5 || peso === 0.25));
    if (!valido) throw new Error(`grupos.txt:${i + 1}: formato invalido: ${linha}`);
    if (mapa.has(slug)) throw new Error(`grupos.txt:${i + 1}: slug duplicado: "${slug}"`);
    mapa.set(slug, { principal, secundarios });
  });
  return mapa;
}

// Repetidos ou quase iguais a outro exercício (repetidos.txt, "slug oculto | slug que fica"); o importador os oculta.
function lerRepetidos() {
  const mapa = new Map();
  readFileSync(join(aqui, 'repetidos.txt'), 'utf8').split(/\r?\n/).forEach((linha, i) => {
    const conteudo = linha.replace(/#.*/, '').trim();
    if (!conteudo) return;
    const [oculto, fica] = conteudo.split('|').map((p) => p.trim());
    if (!oculto || !fica) throw new Error(`repetidos.txt:${i + 1}: formato invalido: ${linha}`);
    if (mapa.has(oculto)) throw new Error(`repetidos.txt:${i + 1}: repetido duas vezes: "${oculto}"`);
    mapa.set(oculto, fica);
  });
  return mapa;
}

// Fora da busca sem ser repetição (ocultos.txt, um slug por linha): pouco conhecidos, técnicos, contraindicados.
function lerOcultos() {
  return new Set(readFileSync(join(aqui, 'ocultos.txt'), 'utf8').split(/\r?\n/)
    .map((linha) => linha.replace(/#.*/, '').trim()).filter(Boolean));
}

async function lerDataset() {
  const caminho = process.argv[2];
  if (caminho) return JSON.parse(readFileSync(caminho, 'utf8'));
  const resposta = await fetch(URL_DATASET);
  if (!resposta.ok) throw new Error(`Falha ao baixar o dataset: HTTP ${resposta.status}`);
  return resposta.json();
}

const dataset = await lerDataset();
const traducoes = lerTraducoes();
const tiers = lerTiers();
const repetidos = lerRepetidos();
const ocultos = lerOcultos();
const excecoesDeGrupo = lerGrupos();
const erros = [];

const nomesEn = new Set(dataset.map((e) => e.name));
for (const e of dataset) if (!traducoes.has(e.name)) erros.push(`sem traducao: ${e.name}`);
for (const en of traducoes.keys()) if (!nomesEn.has(en)) erros.push(`traducao sem exercicio no dataset: ${en}`);

const catalogo = dataset.map((e) => {
  const musculo = e.primaryMuscles[0];
  const excecao = excecoesDeGrupo.get(e.id);
  excecoesDeGrupo.delete(e.id);
  const grupo = excecao?.principal ?? (e.category === 'cardio' ? 'CARDIO' : GRUPO[musculo]);
  const equipamento = CORRECOES_EQUIPAMENTO[e.id] ?? (e.equipment == null ? 'PESO_CORPORAL' : EQUIPAMENTO[e.equipment]);
  if (!grupo) erros.push(`musculo sem mapeamento: ${musculo} (${e.id})`);
  if (!equipamento) erros.push(`equipamento sem mapeamento: ${e.equipment} (${e.id})`);
  const item = { slug: e.id, nome: traducoes.get(e.name), grupoMuscular: grupo, equipamento, categoria: e.category };
  if (repetidos.has(e.id)) item.repetidoDe = repetidos.get(e.id);
  if (ocultos.has(e.id)) item.oculto = true;
  const secundarios = excecao?.secundarios ?? (CATEGORIAS_OCULTAS.has(e.category) ? [] : secundariosPelaRegra(e, grupo));
  if (secundarios.length) item.secundarios = secundarios.map(([g, peso]) => ({ grupo: g, peso }));
  const regra = tierPelaRegra(e, grupo);
  item.tier = tiers.get(e.id) ?? regra;
  if (tiers.has(e.id)) {
    if (tiers.get(e.id) === regra) erros.push(`tier igual a regra (tire de tiers.txt): ${e.id}`);
    tiers.delete(e.id);
  }
  return item;
});
for (const slug of tiers.keys()) erros.push(`tier de slug que nao existe no dataset: ${slug}`);
for (const slug of excecoesDeGrupo.keys()) erros.push(`grupos.txt com slug que nao existe no dataset: ${slug}`);

const porSlug = new Map(catalogo.map((item) => [item.slug, item]));
for (const [oculto, fica] of repetidos) {
  const alvo = porSlug.get(fica);
  if (!porSlug.has(oculto)) erros.push(`repetido sem exercicio no dataset: ${oculto}`);
  if (!alvo) erros.push(`repetido aponta para exercicio inexistente: ${oculto} -> ${fica}`);
  else if (alvo.repetidoDe || alvo.oculto || CATEGORIAS_OCULTAS.has(alvo.categoria)) erros.push(`repetido aponta para exercicio oculto: ${oculto} -> ${fica}`);
}
for (const slug of ocultos) {
  if (!porSlug.has(slug)) erros.push(`ocultos.txt com slug que nao existe no dataset: ${slug}`);
  if (repetidos.has(slug)) erros.push(`em ocultos.txt e repetidos.txt ao mesmo tempo: ${slug}`);
}

const porNome = new Map();
for (const item of catalogo) porNome.set(item.nome, [...(porNome.get(item.nome) ?? []), item.slug]);
for (const [nome, slugs] of porNome) if (slugs.length > 1) erros.push(`nome repetido "${nome}": ${slugs.join(', ')}`);

if (erros.length) {
  console.error(erros.join('\n'));
  console.error(`\n${erros.length} problema(s); nada foi gravado.`);
  process.exit(1);
}

catalogo.sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR') || a.slug.localeCompare(b.slug));
const linhas = catalogo.map((item) => '  ' + JSON.stringify(item));
writeFileSync(saida, '[\n' + linhas.join(',\n') + '\n]\n', 'utf8');
console.log(`${catalogo.length} exercicios gravados em ${saida}`);
