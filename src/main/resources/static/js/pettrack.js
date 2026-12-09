'use strict';

/* ---------- utilidades ---------- */
const $ = (s, el = document) => el.querySelector(s);
const $$ = (s, el = document) => [...el.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
const maiuscula = s => s ? s.charAt(0).toUpperCase() + s.slice(1) : '';
const num = n => Number(n || 0).toLocaleString('pt-BR');
const km = n => Number(n).toLocaleString('pt-BR', {maximumFractionDigits: 1});
const idPublico = id => '#PT-' + String(id).padStart(4, '0');
const iniciais = nome => (nome || '?').trim().split(/\s+/).slice(0, 2).map(p => p[0]).join('').toUpperCase();
/** Conteúdo do círculo de avatar: a foto de perfil, se houver, ou as iniciais. */
const rostoDe = (nome, fotoUrl) => fotoUrl ? `<img src="${esc(fotoUrl)}" alt="" loading="lazy">` : esc(iniciais(nome));
const pausa = ms => new Promise(ok => setTimeout(ok, ms));
const preencher = (sel, conteudo) => { const el = $(sel); if (el) el.innerHTML = conteudo; return el; };
const escrever = (sel, texto) => { const el = $(sel); if (el) el.textContent = texto; return el; };

function haQuanto(data) {
  const s = (Date.now() - new Date(data).getTime()) / 1000;
  if (isNaN(s)) return '';
  if (s < 60) return 'agora';
  if (s < 3600) return `há ${Math.floor(s / 60)} min`;
  if (s < 86400) return `há ${Math.floor(s / 3600)} h`;
  const d = Math.floor(s / 86400);
  return d === 1 ? 'há 1 dia' : `há ${d} dias`;
}
const dataHora = d => new Date(d).toLocaleString('pt-BR', {dateStyle: 'short', timeStyle: 'short'});
const hora = d => new Date(d).toLocaleTimeString('pt-BR', {hour: '2-digit', minute: '2-digit'});

function adiar(fn, ms) {
  let t;
  return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); };
}

const guardado = {
  ler(chave, padrao) {
    try { const v = localStorage.getItem(chave); return v == null ? padrao : JSON.parse(v); } catch (e) { return padrao; }
  },
  gravar(chave, valor) {
    try { localStorage.setItem(chave, JSON.stringify(valor)); return true; } catch (e) { return false; }
  }
};

const MENSAGEM_STATUS = {
  401: 'Entre na sua conta para continuar.',
  403: 'Você não tem permissão para fazer isso.',
  404: 'Não encontramos o que você procurou.',
  413: 'A foto é grande demais.',
  429: 'Muitas tentativas. Espere um pouco.',
};

async function api(caminho, opcoes = {}) {
  let r;
  try {
    r = await fetch(caminho, {credentials: 'same-origin', ...opcoes});
  } catch (e) {
    throw new Error('Sem conexão com o servidor do PetTrack.');
  }
  let corpo = null;
  if (r.status !== 204) { try { corpo = await r.json(); } catch (e) { } }
  if (r.status === 401 && !caminho.startsWith('/api/auth/')) estado.usuario = null;
  if (!r.ok) {
    const e = new Error(corpo?.detail || MENSAGEM_STATUS[r.status] || 'Não foi possível falar com o servidor.');
    e.status = r.status;
    throw e;
  }
  return corpo;
}
const json = (method, corpo) => ({method, headers: {'Content-Type': 'application/json'}, body: JSON.stringify(corpo ?? {})});

function aviso(texto) {
  $('.toast')?.remove();
  const t = document.createElement('div');
  t.className = 'toast';
  t.setAttribute('role', 'status');
  t.textContent = texto;
  document.body.appendChild(t);
  setTimeout(() => t.remove(), 3600);
}

/* ---------- ícones ---------- */
const I = (d, extra = '') => `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" ${extra}>${d}</svg>`;
const ico = {
  pata: `<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><ellipse cx="6" cy="9.5" rx="2" ry="2.6"/><ellipse cx="10" cy="5.5" rx="2" ry="2.6"/><ellipse cx="14.5" cy="5.5" rx="2" ry="2.6"/><ellipse cx="18.5" cy="9.5" rx="2" ry="2.6"/><path d="M12 11c-3.2 0-6 3.6-6 6.2 0 1.8 1.4 2.8 3.1 2.8 1.2 0 1.9-.6 2.9-.6s1.7.6 2.9.6c1.7 0 3.1-1 3.1-2.8C18 14.6 15.2 11 12 11z"/></svg>`,
  inicio: I('<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5"/><path d="M10 21v-6h4v6"/>'),
  mapa: I('<path d="M9 4 3 6.5v13.5L9 17.5l6 2.5 6-2.5V4l-6 2.5z"/><path d="M9 4v13.5M15 6.5V20"/>'),
  camera: I('<path d="M4 8h3l2-3h6l2 3h3v11H4z"/><circle cx="12" cy="13" r="3.5"/>'),
  mais: I('<circle cx="12" cy="12" r="9"/><path d="M12 8v8M8 12h8"/>'),
  painel: I('<rect x="3.5" y="3.5" width="7" height="9" rx="1.5"/><rect x="13.5" y="3.5" width="7" height="5" rx="1.5"/><rect x="13.5" y="11.5" width="7" height="9" rx="1.5"/><rect x="3.5" y="15.5" width="7" height="5" rx="1.5"/>'),
  lupa: I('<circle cx="11" cy="11" r="6.5"/><path d="m20 20-4.2-4.2"/>'),
  olho: I('<path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>'),
  coracao: I('<path d="M12 20s-7.5-4.4-7.5-10A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 7.5 3c0 5.6-7.5 10-7.5 10z"/>'),
  trofeu: I('<path d="M8 4h8v5a4 4 0 0 1-8 0z"/><path d="M8 6H5v1.5A3.5 3.5 0 0 0 8.5 11M16 6h3v1.5a3.5 3.5 0 0 1-3.5 3.5"/><path d="M12 13v4M8.5 20h7M10 17h4v3h-4z"/>'),
  escudo: I('<path d="M12 3 5 6v5c0 4.5 3 8.3 7 10 4-1.7 7-5.5 7-10V6z"/><path d="m9 12 2 2 4-4"/>'),
  sino: I('<path d="M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z"/><path d="M10 20a2 2 0 0 0 4 0"/>'),
  faisca: I('<path d="M12 3v4M12 17v4M3 12h4M17 12h4M6 6l2.5 2.5M15.5 15.5 18 18M6 18l2.5-2.5M15.5 8.5 18 6"/>'),
  cadeado: I('<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/>'),
  seta: I('<path d="M19 12H5M11 6l-6 6 6 6"/>'),
  fogo: I('<path d="M12 21c-3.9 0-7-2.7-7-6.5 0-3.3 2.4-5.4 3.8-7.5.5 2 1.7 3 2.7 3.5C11.2 7 12.5 4.6 14.5 3c.4 3 4.5 5.6 4.5 11 0 3.9-3.1 7-7 7z"/>'),
  pino: I('<path d="M12 21s-6.5-6-6.5-11a6.5 6.5 0 0 1 13 0c0 5-6.5 11-6.5 11z"/><circle cx="12" cy="10" r="2.3"/>'),
  medalha: I('<circle cx="12" cy="14" r="5.5"/><path d="M8.5 9.5 6 3h4l2 4 2-4h4l-2.5 6.5"/>'),
  sair: I('<path d="M15 4h4v16h-4M10 8l-4 4 4 4M6 12h10"/>'),
  mensagem: I('<path d="M4 5h16v11H9l-5 4z"/>'),
  paleta: I('<path d="M12 3a9 9 0 0 0 0 18c1.3 0 2-1 2-2 0-.6-.3-1-.6-1.4-.3-.4-.6-.8-.6-1.4 0-1.1.9-2 2-2h2.4A3.8 3.8 0 0 0 21 10.4C21 6.3 17 3 12 3z"/><circle cx="7.5" cy="11" r="1.2"/><circle cx="10" cy="7" r="1.2"/><circle cx="15" cy="7" r="1.2"/>'),
  email: I('<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3.5 6.5 8.5 6.5 8.5-6.5"/>'),
  bandeira: I('<path d="M5 21V4M5 4h11l-2 4 2 4H5"/>'),
  lapis: I('<path d="M4 20h4L19 9l-4-4L4 16z"/><path d="m13.5 6.5 4 4"/>'),
  enviar: I('<path d="M4 12 20 4l-6 16-3-7z"/>'),
  alvo: I('<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3"/>'),
  compartilhar: I('<circle cx="18" cy="5" r="2.5"/><circle cx="6" cy="12" r="2.5"/><circle cx="18" cy="19" r="2.5"/><path d="m8.2 10.8 7.6-4.6M8.2 13.2l7.6 4.6"/>'),
};
const icoPeq = (svg, t = 13) => svg.replace('<svg', `<svg width="${t}" height="${t}"`);

/* ---------- temas ---------- */
const TEMAS = [
  {id: 'floresta', nome: 'Floresta', fundo: '#f3f5f4', cor: '#0b5d3b'},
  {id: 'oceano', nome: 'Oceano', fundo: '#f1f5f9', cor: '#0e6aa8'},
  {id: 'lavanda', nome: 'Lavanda', fundo: '#f6f4fb', cor: '#6d4bc4'},
  {id: 'por-do-sol', nome: 'Pôr do sol', fundo: '#fbf6f3', cor: '#c8440e'},
  {id: 'rosa', nome: 'Rosa', fundo: '#fbf4f6', cor: '#c2255c'},
  {id: 'cafe', nome: 'Café', fundo: '#f7f3ee', cor: '#8a5a2b'},
  {id: 'noite', nome: 'Noite azul', fundo: '#15181c', cor: '#3b6fd8'},
  {id: 'grafite', nome: 'Grafite', fundo: '#121416', cor: '#14b8a6'},
  {id: 'meia-noite', nome: 'Meia-noite', fundo: '#13111c', cor: '#8b5cf6'},
  {id: 'contraste', nome: 'Alto contraste', fundo: '#000000', cor: '#ffd400'},
];

function aplicarTema(id) {
  const t = TEMAS.find(x => x.id === id) || TEMAS[0];
  document.documentElement.dataset.tema = t.id;
  $('meta[name=theme-color]')?.setAttribute('content', t.fundo);
  guardado.gravar('pt.tema', t.id);
  $$('.tema').forEach(b => b.classList.toggle('ativo', b.dataset.tema === t.id));
  return t;
}
const temaAtual = () => document.documentElement.dataset.tema || 'floresta';

async function escolherTema(id) {
  aplicarTema(id);
  if (estado.usuario) {
    try { estado.usuario = await api('/api/usuarios/eu', json('PUT', {tema: id})); } catch (e) { }
  }
}

function botoesTema(classe = '') {
  return `<div class="temas ${classe}">${TEMAS.map(t => `
    <button type="button" class="tema ${t.id === temaAtual() ? 'ativo' : ''}" data-tema="${t.id}" title="Tema ${esc(t.nome)}" aria-label="Tema ${esc(t.nome)}">
      <span class="amostra" style="background:${t.fundo};--a:${t.cor}"></span>${esc(t.nome)}</button>`).join('')}</div>`;
}
function ligarTemas(raiz) {
  $$('.tema', raiz).forEach(b => b.onclick = () => escolherTema(b.dataset.tema));
}

function abrirPaleta(botao) {
  const aberta = $('.paleta');
  if (aberta) { aberta.remove(); return; }
  const p = document.createElement('div');
  p.className = 'paleta';
  p.setAttribute('role', 'dialog');
  p.setAttribute('aria-label', 'Escolher cores');
  p.innerHTML = `<h3>Cores do PetTrack</h3>${botoesTema()}<p class="suave pequeno" style="margin-top:10px">${estado.usuario ? 'Sua escolha fica salva na sua conta.' : 'Sua escolha fica salva neste aparelho.'}</p>`;
  document.body.appendChild(p);
  const r = botao.getBoundingClientRect();
  p.style.top = Math.min(r.bottom + 8, innerHeight - p.offsetHeight - 8) + 'px';
  p.style.left = Math.max(8, Math.min(r.right - p.offsetWidth, innerWidth - p.offsetWidth - 8)) + 'px';
  ligarTemas(p);
  setTimeout(() => document.addEventListener('click', function fechar(e) {
    if (!p.contains(e.target) && e.target !== botao) { p.remove(); document.removeEventListener('click', fechar); }
  }), 0);
}

/* ---------- estado da sessão ---------- */
const estado = {usuario: undefined, progresso: null, contadores: {avisos: 0, mensagens: 0}, navegacao: 0};

async function carregarSessao() {
  try {
    const s = await api('/api/auth/sessao');
    estado.usuario = s.usuario;
    estado.emailConfigurado = s.emailConfigurado;
  } catch (e) {
    estado.usuario = null;
  }
  if (estado.usuario?.tema) aplicarTema(estado.usuario.tema);
  return estado.usuario;
}
const logado = () => !!estado.usuario;

async function atualizarContadores() {
  if (!logado()) return;
  try {
    const [avisos, conversas] = await Promise.all([api('/api/notificacoes/nao-lidas'), api('/api/conversas')]);
    estado.contadores = {avisos: avisos.naoLidas, mensagens: conversas.reduce((s, c) => s + c.naoLidas, 0)};
  } catch (e) { return; }
  const mostrar = (chave, n) => $$(`[data-contador="${chave}"]`).forEach(el => {
    el.textContent = n > 9 ? '9+' : n;
    el.classList.toggle('oculto', !n);
  });
  mostrar('avisos', estado.contadores.avisos);
  mostrar('mensagens', estado.contadores.mensagens);
}
setInterval(() => { if (document.visibilityState === 'visible') atualizarContadores(); }, 45000);

async function progresso(forcar = false) {
  if (!logado()) return null;
  if (!forcar && estado.progresso && Date.now() - estado.progresso.em < 30000) return estado.progresso.dados;
  const dados = await api('/api/conquistas/eu');
  estado.progresso = {dados, em: Date.now()};
  return dados;
}
async function registrarComparacao(relatoId) {
  if (!logado()) return;
  try {
    const dados = await api('/api/conquistas/comparacao', json('POST', {relatoId}));
    estado.progresso = {dados, em: Date.now()};
  } catch (e) { }
}

/* ---------- vocabulário do domínio ---------- */
const ESPECIE = {CACHORRO: 'Cachorro', GATO: 'Gato', OUTRO: 'Outro', DESCONHECIDO: 'Não informada'};
const PORTE = {PEQUENO: 'Pequeno', MEDIO: 'Médio', GRANDE: 'Grande'};

function classe(r) {
  if (r.tipo === 'PERDIDO') return 'perdido';
  return r.situacao === 'VI_PASSANDO' ? 'avistado' : 'encontrado';
}
const ROTULO = {perdido: 'Perdido', encontrado: 'Encontrado', avistado: 'Avistado'};
const SELO_CLASSE = {perdido: 'vermelho', encontrado: 'solido-verde', avistado: 'azul'};

function nomeDe(r) {
  return r.nomePet || (classe(r) === 'avistado' ? 'Animal avistado' : 'Animal encontrado');
}
function seloRelato(r) {
  if (r.status === 'REENCONTRADO') return '<span class="selo verde">Reencontrado</span>';
  if (r.status === 'ENCERRADO') return '<span class="selo neutro">Encerrado</span>';
  if (r.status === 'REMOVIDO') return '<span class="selo vermelho-claro">Removido</span>';
  const c = classe(r);
  const texto = c === 'perdido' ? 'Desaparecido' : ROTULO[c];
  return `<span class="selo ${SELO_CLASSE[c]}">${texto}</span>`;
}
function resumoRelato(r) {
  const partes = [];
  if (r.especie && r.especie !== 'DESCONHECIDO') partes.push(ESPECIE[r.especie]);
  if (r.porte) partes.push('porte ' + PORTE[r.porte].toLowerCase());
  if (r.cores?.length) partes.push(r.cores.join(' e '));
  return maiuscula(partes.join(', ')) || 'Sem detalhes';
}
function seloNivel(m) {
  const classes = {MUITO_PARECIDO: 'verde', PARECIDO: 'verde', POSSIVEL: 'ambar'};
  return `<span class="selo ${classes[m.nivel] || ''}">${esc(maiuscula(m.nivelTexto))}</span>`;
}

/* ---------- mapas ---------- */
const CENTRO = [-23.5505, -46.6333];
const TILES = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png';
let mapasAbertos = [];
let aoSairDaTela = [];
const vivo = m => mapasAbertos.includes(m);
if (window.L) {
  const fimDoZoom = L.Map.prototype._onZoomTransitionEnd;
  L.Map.include({_onZoomTransitionEnd() { if (this._mapPane) fimDoZoom.call(this); }});
}

const CHAVE_REGIAO = 'pettrack.mapa.regiao';
function regiaoSalva() {
  const r = guardado.ler(CHAVE_REGIAO, null);
  const ok = r && Array.isArray(r.c) && r.c.length === 2 && r.c.every(Number.isFinite) && Number.isFinite(r.z);
  return ok ? r : {c: CENTRO, z: 12};
}
/* Guarda a região que a pessoa olhou por último, para os próximos mapas abrirem ali e não em São Paulo. */
function lembrarRegiao(mapa) {
  mapa.on('moveend', adiar(() => {
    // Uma visão do país inteiro (zoom baixo) não é "a região da pessoa": só guarda de perto.
    if (!vivo(mapa) || mapa.getZoom() < 10) return;
    const c = mapa.getCenter();
    guardado.gravar(CHAVE_REGIAO, {c: [+c.lat.toFixed(5), +c.lng.toFixed(5)], z: Math.max(11, Math.min(16, mapa.getZoom()))});
  }, 500));
}
function novoMapa(el, opcoes = {}) {
  const regiao = regiaoSalva();
  const m = L.map(el, {scrollWheelZoom: false, attributionControl: true, ...opcoes}).setView(regiao.c, regiao.z);
  L.tileLayer(TILES, {maxZoom: 19, attribution: '&copy; OpenStreetMap'}).addTo(m);
  mapasAbertos.push(m);
  setTimeout(() => { if (vivo(m)) m.invalidateSize(); }, 60);
  return m;
}
function marcador(r, rotulo, opcoes = {}) {
  return L.marker([r.latitude, r.longitude], {
    icon: L.divIcon({className: '', iconSize: [0, 0], html: `<span class="marcador ${classe(r)}">${esc(rotulo ?? (r.nomePet || ROTULO[classe(r)]))}</span>`}),
    ...opcoes
  });
}
function enquadrar(mapa, pontos, zoomMax = 15) {
  if (pontos.length === 1) mapa.setView(pontos[0], 14);
  else if (pontos.length) mapa.fitBounds(pontos, {padding: [36, 36], maxZoom: zoomMax});
}
/* Se a pessoa já olhou uma região, mostra só os registros perto dela (até 40 km), e não o país inteiro. */
function enquadrarPerto(mapa, pontos, temRegiao = !!guardado.ler(CHAVE_REGIAO, null)) {
  if (!temRegiao) { enquadrar(mapa, pontos); return; }
  const centro = L.latLng(regiaoSalva().c);
  const perto = pontos.filter(p => centro.distanceTo(p) < 40000);
  if (perto.length) enquadrar(mapa, perto);
}

/* ---------- busca de endereço ---------- */
const PRECISAO = {numero: 'Número', rua: 'Rua', bairro: 'Bairro', cidade: 'Cidade', lugar: 'Lugar'};
const textoLugar = l => [l.titulo, l.detalhe].filter(Boolean).join(' – ');

/* Leva o mapa até o lugar escolhido, com o zoom certo para o tipo de lugar. */
function irPara(mapa, l) {
  if (l.caixa && ['bairro', 'cidade', 'lugar'].includes(l.precisao)) {
    const [s, o, n, e] = l.caixa;
    mapa.fitBounds([[s, o], [n, e]], {maxZoom: l.precisao === 'cidade' ? 13 : 16, padding: [20, 20]});
  } else {
    mapa.setView([l.latitude, l.longitude], l.precisao === 'numero' ? 18 : l.precisao === 'rua' ? 17 : 16);
  }
}

/* GPS do aparelho com mensagens claras para cada problema. */
function minhaLocalizacao() {
  return new Promise((ok, erro) => {
    if (!navigator.geolocation) return erro(new Error('Este navegador não informa a localização.'));
    if (!window.isSecureContext) return erro(new Error('A localização só funciona com https (ou em localhost).'));
    navigator.geolocation.getCurrentPosition(ok, e => erro(new Error({
      1: 'Você bloqueou a localização. Libere nas permissões do navegador (ícone de cadeado ao lado do endereço).',
      2: 'Não deu para descobrir onde você está agora. Tente de novo ou busque o endereço.',
      3: 'A localização demorou demais. Tente de novo ou busque o endereço.'
    }[e.code] || 'Não foi possível obter sua localização.')), {enableHighAccuracy: true, timeout: 12000, maximumAge: 60000});
  });
}

const pedirEndereco = (lat, lon) => api(`/api/geo/endereco?lat=${lat.toFixed(6)}&lon=${lon.toFixed(6)}`).catch(() => null);

function campoEndereco(id, dica = 'Rua e número, bairro, cidade ou CEP') {
  return `<div class="campo-endereco" id="${id}-caixa">
    <span class="ico-campo">${ico.lupa}</span>
    <input id="${id}" type="search" enterkeyhint="search" autocomplete="off" spellcheck="false" placeholder="${esc(dica)}"
      role="combobox" aria-autocomplete="list" aria-expanded="false" aria-controls="${id}-lista" aria-label="Buscar endereço">
    <ul class="sugestoes oculto" id="${id}-lista" role="listbox"></ul>
  </div>`;
}

/*
 * Liga o campo de endereço: sugestões enquanto digita (com preferência para a região do mapa),
 * setas e Enter no teclado, e busca completa (CEP, rua com número…) ao apertar Enter ou "Ir".
 */
function ligarBuscaEndereco(input, {mapa, aoEscolher}) {
  const lista = $('#' + input.id + '-lista');
  let itens = [];
  let ativo = -1;
  let pedido = 0;
  let escolhido = '';

  const regiao = () => { const c = mapa.getCenter(); return `&lat=${c.lat.toFixed(5)}&lon=${c.lng.toFixed(5)}`; };
  const fechar = () => {
    lista.classList.add('oculto');
    input.setAttribute('aria-expanded', 'false');
    input.removeAttribute('aria-activedescendant');
    ativo = -1;
  };
  const abrir = html => {
    lista.innerHTML = html;
    lista.classList.remove('oculto');
    input.setAttribute('aria-expanded', 'true');
  };
  const mensagem = texto => { itens = []; abrir(`<li class="msg" role="presentation">${texto}</li>`); };
  const desenhar = (lugares, titulo) => {
    itens = lugares;
    if (!lugares.length) { fechar(); return; }
    abrir((titulo ? `<li class="msg" role="presentation">${esc(titulo)}</li>` : '') + lugares.map((l, i) => `
      <li role="option" id="${input.id}-op-${i}" data-i="${i}" class="${i === ativo ? 'ativo' : ''}" aria-selected="${i === ativo}">
        <span class="ico-lugar">${ico.pino}</span>
        <span class="texto-lugar"><b>${esc(l.titulo)}</b>${l.detalhe ? `<small>${esc(l.detalhe)}</small>` : ''}</span>
        <em class="precisao ${l.precisao}">${PRECISAO[l.precisao] || ''}</em>
      </li>`).join(''));
    if (ativo >= 0) input.setAttribute('aria-activedescendant', `${input.id}-op-${ativo}`);
  };
  const consultar = async rota => {
    const q = input.value.trim();
    const meu = ++pedido;
    try {
      const r = await api(`/api/geo/${rota}?q=${encodeURIComponent(q)}${regiao()}`);
      return meu === pedido ? r : null;
    } catch (e) {
      if (meu === pedido) mensagem(esc(e.message));
      return null;
    }
  };
  const escolher = l => {
    pedido++;
    escolhido = input.value = textoLugar(l);
    fechar();
    aoEscolher(l);
  };

  const sugerir = adiar(async () => {
    const q = input.value.trim();
    if (q.length < 3 || q === escolhido) { pedido++; fechar(); return; }
    const r = await consultar('sugestoes');
    if (r) { ativo = -1; r.length ? desenhar(r) : mensagem('Nenhuma sugestão. Aperte <b>Enter</b> para uma busca completa.'); }
  }, 250);

  const buscar = async () => {
    const q = input.value.trim();
    if (q.length < 2) { input.focus(); return; }
    if (q === escolhido && itens.length) return;
    mensagem('Procurando…');
    const r = await consultar('buscar');
    if (!r) return;
    if (!r.length) { mensagem('Não achei esse endereço. Tente “Rua, número, cidade”, só o bairro e a cidade, ou o CEP.'); return; }
    if (r.length === 1) { escolher(r[0]); return; }
    ativo = 0;
    desenhar(r, 'Qual destes?');
  };

  input.addEventListener('input', () => { escolhido = ''; sugerir(); });
  input.addEventListener('focus', () => { if (itens.length && input.value.trim() !== escolhido) desenhar(itens); });
  input.addEventListener('blur', () => setTimeout(fechar, 150));
  input.addEventListener('keydown', e => {
    const aberto = !lista.classList.contains('oculto') && itens.length;
    if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      if (!aberto) return;
      e.preventDefault();
      ativo = (ativo + (e.key === 'ArrowDown' ? 1 : -1) + itens.length) % itens.length;
      desenhar(itens, lista.querySelector('.msg')?.textContent);
      $('#' + input.id + '-op-' + ativo)?.scrollIntoView({block: 'nearest'});
    } else if (e.key === 'Enter') {
      e.preventDefault();
      if (aberto && ativo >= 0) escolher(itens[ativo]);
      else buscar();
    } else if (e.key === 'Escape') {
      fechar();
    }
  });
  lista.addEventListener('mousedown', e => {
    const li = e.target.closest('li[data-i]');
    if (!li) return;
    e.preventDefault();
    escolher(itens[+li.dataset.i]);
  });
  return {buscar, limpar: () => { input.value = escolhido = ''; itens = []; fechar(); }};
}

/* ---------- foto ---------- */
function reduzirFoto(arquivo, lado = 1600) {
  return new Promise((ok, erro) => {
    const img = new Image();
    img.onload = () => {
      const f = Math.min(1, lado / Math.max(img.width, img.height));
      const c = document.createElement('canvas');
      c.width = Math.round(img.width * f);
      c.height = Math.round(img.height * f);
      c.getContext('2d').drawImage(img, 0, 0, c.width, c.height);
      URL.revokeObjectURL(img.src);
      c.toBlob(b => b ? ok(new File([b], 'foto.jpg', {type: 'image/jpeg'})) : erro(new Error('Foto inválida')), 'image/jpeg', .88);
    };
    img.onerror = () => erro(new Error('Não consegui abrir essa imagem.'));
    img.src = URL.createObjectURL(arquivo);
  });
}
function mostrarFotoEm(area, src) {
  $('img', area)?.remove();
  const img = document.createElement('img');
  img.src = src;
  img.alt = 'Foto escolhida';
  area.prepend(img);
}

/* ---------- diálogo ---------- */
function dialogo(html, aoAbrir) {
  const f = document.createElement('div');
  f.className = 'fundo-dialogo';
  f.innerHTML = `<div class="cartao dialogo" role="dialog" aria-modal="true">${html}</div>`;
  document.body.appendChild(f);
  const aoTeclar = e => { if (e.key === 'Escape') fechar(); };
  const fechar = () => { f.remove(); document.removeEventListener('keydown', aoTeclar); };
  f.addEventListener('click', e => { if (e.target === f) fechar(); });
  document.addEventListener('keydown', aoTeclar);
  aoAbrir?.(f, fechar);
  $('input, textarea, button', f)?.focus();
  return fechar;
}

/* ---------- moldura ---------- */
const NAV = [
  {id: 'inicio', longo: 'Início', curto: 'Início', ico: ico.inicio, celular: true},
  {id: 'mapa', longo: 'Mapa interativo', curto: 'Mapa', ico: ico.mapa, celular: true},
  {id: 'buscar', longo: 'Reconhecimento', curto: 'Buscar', ico: ico.camera, celular: true},
  {id: 'relatar', longo: 'Registrar ocorrência', curto: 'Relatar', ico: ico.mais, celular: true},
  {id: 'pet', longo: 'Perfis de animais', curto: 'Pets', ico: ico.pata},
  {id: 'painel', longo: 'Meu painel', curto: 'Painel', ico: ico.painel, celular: true, contador: 'avisos'},
  {id: 'conversas', longo: 'Mensagens', curto: 'Mensagens', ico: ico.mensagem, contador: 'mensagens'},
  {id: 'conquistas', longo: 'Conquistas', curto: 'Conquistas', ico: ico.trofeu},
  {id: 'admin', longo: 'Administração', curto: 'Admin', ico: ico.escudo, moderacao: true},
];

function moldura({secao, titulo = 'PetTrack', subtitulo = '', acao = '', logo = ico.pata, largo = false}) {
  const u = estado.usuario;
  const avatar = u ? `<a class="avatar" href="#/painel" title="${esc(u.nome)}">${rostoDe(u.nome, u.fotoUrl)}</a>`
    : `<a class="btn pilula" href="#/entrar">Entrar</a>`;
  const itens = NAV.filter(n => !n.moderacao || u?.moderador);
  $('#raiz').innerHTML = `
    <div class="app">
      <nav class="nav" aria-label="Navegação principal">
        <div class="marca-lateral"><span class="logo">${ico.pata}</span><div><b>PetTrack</b><small>Reencontro de pets</small></div></div>
        ${itens.map(n => `<a href="#/${n.id}" class="${secao === n.id ? 'ativo' : ''} ${n.celular ? '' : 'so-desktop'}" ${secao === n.id ? 'aria-current="page"' : ''}>
          ${n.ico}<span class="rot-longo">${n.longo}</span><span class="rot-curto">${n.curto}</span>
          ${n.contador ? `<span class="contador oculto" data-contador="${n.contador}"></span>` : ''}</a>`).join('')}
        <div class="rodape-lateral">${u ? `<a class="cartao-usuario" href="#/conquistas" style="text-decoration:none">
            <span class="avatar">${rostoDe(u.nome, u.fotoUrl)}</span><div><b>${esc(u.nome)}</b><small id="nivel-lateral">${esc(u.bairro || 'Sua conta')}</small></div></a>`
          : 'Cães e gatos · gratuito para sempre na função principal.'}</div>
      </nav>
      <header class="topo">
        <span class="logo">${logo}</span>
        <div class="marca"><b>${esc(titulo)}</b>${subtitulo ? `<small>${esc(subtitulo)}</small>` : ''}</div>
        <div class="acao">${acao}
          <button class="btn-icone" id="botao-tema" type="button" title="Mudar as cores" aria-label="Mudar as cores">${ico.paleta}</button>
          ${u ? `<a class="btn-icone so-largo" href="#/painel" title="Notificações" aria-label="Notificações">${ico.sino}<span class="contador oculto" data-contador="avisos"></span></a>` : ''}
          ${avatar}</div>
      </header>
      <main class="conteudo ${largo ? 'largo' : ''}" id="tela"></main>
    </div>`;
  $('#botao-tema').onclick = e => { e.stopPropagation(); abrirPaleta(e.currentTarget); };
  if (u) {
    atualizarContadores();
    progresso().then(p => { if (p && $('#nivel-lateral')) $('#nivel-lateral').textContent = `Nível ${p.nivel.nivel} · ${num(p.nivel.xp)} XP`; }).catch(() => {});
  }
  return $('#tela');
}

/* ---------- rotas ---------- */
const PROTEGIDAS = ['relatar', 'painel', 'pet', 'conquistas', 'admin', 'conversas'];
const ROTAS = {};

async function rotear() {
  aoSairDaTela.forEach(f => { try { f(); } catch (e) { } });
  aoSairDaTela = [];
  const antigos = mapasAbertos;
  mapasAbertos = [];
  antigos.forEach(m => { try { m.stop(); m.off(); m.remove(); } catch (e) { } });
  $('.paleta')?.remove();
  $('.fundo-dialogo')?.remove();
  if (estado.usuario === undefined) await carregarSessao();
  const [caminho, busca] = (location.hash.replace(/^#\/?/, '') || 'inicio').split('?');
  const [nome, ...args] = caminho.split('/');
  const params = new URLSearchParams(busca || '');
  if (PROTEGIDAS.includes(nome) && !logado()) {
    guardado.gravar('pt.depoisDoLogin', location.hash);
    location.hash = '#/entrar';
    return;
  }
  const tela = ROTAS[nome] || ROTAS.inicio;
  const id = ++estado.navegacao;
  window.scrollTo(0, 0);
  try {
    await tela(args, params, () => id === estado.navegacao);
  } catch (e) {
    console.error(e);
    if (id !== estado.navegacao) return;
    if (e.status === 401 && !logado()) {
      guardado.gravar('pt.depoisDoLogin', location.hash);
      location.hash = '#/entrar';
      return;
    }
    const alvo = $('#tela') || $('#raiz');
    alvo.innerHTML = `<div class="cartao c12"><p class="erro">${esc(e.message)}</p><a class="btn mini branco" href="#/inicio" style="margin-top:10px">Voltar ao início</a></div>`;
  }
}
window.addEventListener('hashchange', rotear);

function irDepoisDoLogin() {
  const destino = guardado.ler('pt.depoisDoLogin', null);
  guardado.gravar('pt.depoisDoLogin', null);
  location.hash = destino && !/entrar|confirmar/.test(destino) ? destino : '#/painel';
}

/* ---------- Entrar: e-mail e senha (o código por e-mail só confirma o cadastro ou troca a senha) ---------- */
const problemaSenha = (senha, confirmacao) => !senha || senha.length < 8 ? 'A senha precisa ter pelo menos 8 caracteres.'
  : !/\p{L}/u.test(senha) || !/\d/.test(senha) ? 'Use letras e números na senha.'
  : confirmacao !== undefined && senha !== confirmacao ? 'As duas senhas não são iguais.' : '';

const campoSenha = (nome, rotulo, auto) => `<label class="campo"><span>${rotulo}</span>
  <span class="campo-senha"><input name="${nome}" type="password" required maxlength="128" autocomplete="${auto}">
  <button type="button" class="ver-senha" aria-label="Mostrar senha" title="Mostrar senha">${ico.olho}</button></span></label>`;

function ligarVerSenha(raiz) {
  $$('.ver-senha', raiz).forEach(b => b.onclick = () => {
    const campo = b.previousElementSibling;
    const mostrar = campo.type === 'password';
    campo.type = mostrar ? 'text' : 'password';
    b.setAttribute('aria-label', mostrar ? 'Esconder senha' : 'Mostrar senha');
    b.classList.toggle('ativo', mostrar);
  });
}

/** Guarda a sessão recém-aberta. Devolve true se ainda falta completar o perfil (nome ou senha). */
function guardarSessao(s) {
  estado.usuario = s.usuario;
  estado.progresso = null;
  if (s.usuario.tema) aplicarTema(s.usuario.tema);
  else api('/api/usuarios/eu', json('PUT', {tema: temaAtual()})).then(u => estado.usuario = u).catch(() => {});
  return !s.usuario.perfilCompleto || !s.usuario.temSenha;
}

ROTAS.entrar = async (args, params) => {
  let modo = ['criar', 'esqueci'].includes(params.get('modo')) ? params.get('modo') : 'entrar';
  let etapa = 'form';
  if (logado()) {
    if (params.get('etapa') !== 'perfil') { irDepoisDoLogin(); return; }
    etapa = 'perfil';
  }
  let email = guardado.ler('pt.ultimoEmail', '') || '';
  let senhaDoCadastro = null; // fica só na memória até o código ser confirmado
  let pedido = null;
  let relogio = null;
  let podeReenviarEm = 0;
  aoSairDaTela.push(() => clearInterval(relogio));

  const contagem = () => {
    clearInterval(relogio);
    const atualizar = () => {
      const b = $('#reenviar');
      if (!b) { clearInterval(relogio); return; }
      const falta = Math.ceil((podeReenviarEm - Date.now()) / 1000);
      b.disabled = falta > 0;
      b.textContent = falta > 0 ? `Reenviar código (${falta} s)` : 'Reenviar código';
      if (falta <= 0) clearInterval(relogio);
    };
    atualizar();
    relogio = setInterval(atualizar, 1000);
  };

  const proposito = () => modo === 'esqueci' ? 'senha' : modo === 'criar' ? 'cadastro' : null;
  const pedirCodigo = async dados => {
    pedido = await api('/api/auth/codigo', json('POST', {...dados, proposito: proposito()}));
    email = pedido.email;
    guardado.gravar('pt.ultimoEmail', email);
    podeReenviarEm = Date.now() + pedido.reenviarEmSegundos * 1000;
  };

  const terminar = s => {
    if (guardarSessao(s)) { etapa = 'perfil'; desenhar(); return; }
    aviso(`Bem-vindo${s.novo ? '' : ' de volta'}, ${s.usuario.nome.split(' ')[0]}!`);
    irDepoisDoLogin();
  };

  const textos = () => {
    if (etapa === 'codigo') return ['Confirme que é você', modo === 'esqueci' ? 'Digite o código do e-mail e escolha a senha nova.' : 'Digite o código que chegou no seu e-mail.'];
    if (etapa === 'perfil') return ['Complete seu perfil', 'Só falta um detalhe para começar.'];
    if (modo === 'criar') return ['Criar sua conta', 'Acompanhe alertas, pets e correspondências por foto.'];
    if (modo === 'esqueci') return ['Esqueci minha senha', 'Mandamos um código para o seu e-mail e você cria uma senha nova.'];
    return ['Entrar na sua conta', 'Use o e-mail e a senha da sua conta.'];
  };

  const conteudo = () => {
    const u = estado.usuario;
    if (etapa === 'perfil') return `
      <p class="nota ok">E-mail confirmado!${!u?.temSenha ? ' Crie uma senha: daqui pra frente você entra só com e-mail e senha.' : ''}</p>
      ${!u?.perfilCompleto ? `<label class="campo"><span>Seu nome</span><input name="nome" required maxlength="80" autocomplete="name" placeholder="Como os vizinhos vão te chamar"></label>` : ''}
      ${!u?.temSenha ? campoSenha('senha', 'Crie uma senha', 'new-password') + campoSenha('confirmar', 'Repita a senha', 'new-password')
        + '<p class="suave pequeno">Pelo menos 8 caracteres, com letras e números.</p>' : ''}
      <button class="btn bloco">Continuar</button>`;
    if (etapa === 'codigo') return `
      <p class="pequeno">Enviamos um código para <b>${esc(email)}</b>. Ele vale por ${pedido?.minutos || 10} minutos. Confira também a caixa de spam.</p>
      <label class="campo"><span class="rotulo">Código de 6 dígitos <button type="button" class="link" id="trocar">Trocar e-mail</button></span>
        <input name="codigo" inputmode="numeric" maxlength="6" required placeholder="••••••" autocomplete="one-time-code" class="codigo-entrada" aria-label="Código de 6 dígitos"></label>
      ${modo === 'esqueci' ? campoSenha('senha', 'Senha nova', 'new-password') + campoSenha('confirmar', 'Repita a senha nova', 'new-password')
        + '<p class="suave pequeno">Pelo menos 8 caracteres, com letras e números.</p>' : ''}
      <button class="btn bloco" id="verificar">${modo === 'esqueci' ? 'Salvar senha e entrar' : 'Confirmar e entrar'}</button>
      <button type="button" class="btn bloco branco" id="reenviar">Reenviar código</button>
      ${pedido?.modoTeste ? `<p class="nota demo"><b>Modo de teste:</b> o servidor ainda não tem uma conta de e-mail configurada, então o código aparece no terminal onde o PetTrack está rodando.</p>` : ''}`;
    const campoEmail = `<label class="campo"><span>E-mail</span><input name="email" type="email" required autocomplete="email" placeholder="voce@email.com" value="${esc(email)}"></label>`;
    if (modo === 'criar') return `
      <label class="campo"><span>Seu nome</span><input name="nome" required maxlength="80" autocomplete="name" placeholder="Como os vizinhos vão te chamar"></label>
      ${campoEmail}
      ${campoSenha('senha', 'Crie uma senha', 'new-password')}
      ${campoSenha('confirmar', 'Repita a senha', 'new-password')}
      <p class="suave pequeno">Pelo menos 8 caracteres, com letras e números. Vamos mandar um código para o seu e-mail só desta vez, para confirmar que ele é seu.</p>
      <button class="btn bloco" id="enviar">Criar conta</button>`;
    if (modo === 'esqueci') return `
      ${campoEmail}
      <button class="btn bloco" id="enviar">${ico.email} Enviar código por e-mail</button>
      <button type="button" class="link pequeno" id="voltar-entrar" style="justify-self:center">Voltar para entrar</button>`;
    return `
      ${campoEmail}
      ${campoSenha('senha', 'Senha', 'current-password')}
      <button type="button" class="link pequeno" id="esqueci" style="justify-self:end;margin-top:-4px">Esqueci minha senha</button>
      <button class="btn bloco" id="enviar">${ico.cadeado} Entrar</button>`;
  };

  const desenhar = () => {
    const [titulo, sub] = textos();
    $('#raiz').innerHTML = `
    <div class="tela-login"><div class="caixa">
      <div class="topo-login">
        <div class="marca-login"><span class="logo">${ico.pata}</span><div><b>PetTrack</b><small>Reencontro de pets</small></div></div>
        <div style="display:flex;gap:8px"><button class="btn-icone" id="botao-tema" type="button" title="Mudar as cores" aria-label="Mudar as cores">${ico.paleta}</button>
          <a class="btn pilula claro" href="#/inicio">${ico.seta} Início</a></div>
      </div>
      <div class="cartao form">
        <div class="titulo-tela"><div><h1>${titulo}</h1><p>${sub}</p></div>${etapa === 'codigo' ? `<span class="envelope">${ico.email}</span>` : ''}</div>
        ${etapa === 'form' && modo !== 'esqueci' ? `<div class="abas" role="tablist">
          <button type="button" data-modo="entrar" class="${modo === 'entrar' ? 'ativo' : ''}">Entrar</button>
          <button type="button" data-modo="criar" class="${modo === 'criar' ? 'ativo' : ''}">Criar conta</button>
        </div>` : ''}
        <form id="f-login" class="form" novalidate>
          ${conteudo()}
          <p class="erro" id="erro-login" role="alert"></p>
        </form>
      </div>
      <p class="suave pequeno" style="text-align:center" id="contador-login"></p>
    </div></div>`;
    $('#botao-tema').onclick = e => { e.stopPropagation(); abrirPaleta(e.currentTarget); };
    $$('.abas button').forEach(b => b.onclick = () => { modo = b.dataset.modo; desenhar(); });
    ligarVerSenha($('#f-login'));
    const erro = t => { $('#erro-login').textContent = t; };
    const ir = (novoModo, novaEtapa = 'form') => () => { modo = novoModo; etapa = novaEtapa; desenhar(); };
    if ($('#esqueci')) $('#esqueci').onclick = ir('esqueci');
    if ($('#voltar-entrar')) $('#voltar-entrar').onclick = ir('entrar');
    if ($('#trocar')) $('#trocar').onclick = () => { etapa = 'form'; desenhar(); };
    const reenviar = $('#reenviar');
    if (reenviar) {
      contagem();
      reenviar.onclick = async () => {
        reenviar.disabled = true;
        try {
          await pedirCodigo({email});
          aviso('Mandamos um novo código.');
          contagem();
        } catch (e) { erro(e.message); reenviar.disabled = false; }
      };
    }
    const campoCodigo = $('[name=codigo]');
    if (campoCodigo) {
      campoCodigo.focus();
      campoCodigo.addEventListener('input', () => {
        campoCodigo.value = campoCodigo.value.replace(/\D/g, '').slice(0, 6);
        if (campoCodigo.value.length === 6 && modo !== 'esqueci') $('#f-login').requestSubmit();
      });
    } else {
      const primeiro = $('#f-login input:not([value]), #f-login input[value=""]') || $('#f-login [name=senha]');
      if (primeiro) primeiro.focus();
    }
    $('#f-login').onsubmit = async e => {
      e.preventDefault();
      const botao = $('button:not([type=button])', e.target);
      if (botao.disabled) return;
      erro('');
      const d = Object.fromEntries(new FormData(e.target));
      const textoBotao = botao.innerHTML;
      botao.disabled = true;
      try {
        const emailOk = () => {
          if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test((d.email || '').trim())) throw new Error('Digite um e-mail válido.');
          return d.email.trim();
        };
        if (etapa === 'form' && modo === 'entrar') {
          const em = emailOk();
          if (!d.senha) throw new Error('Digite sua senha.');
          botao.textContent = 'Entrando…';
          const s = await api('/api/auth/entrar', json('POST', {email: em, senha: d.senha}));
          guardado.gravar('pt.ultimoEmail', em);
          terminar(s);
        } else if (etapa === 'form' && modo === 'criar') {
          if (!d.nome?.trim()) throw new Error('Diga como quer ser chamado.');
          const em = emailOk();
          const problema = problemaSenha(d.senha, d.confirmar);
          if (problema) throw new Error(problema);
          botao.textContent = 'Enviando código…';
          await pedirCodigo({email: em, nome: d.nome.trim()});
          senhaDoCadastro = d.senha;
          etapa = 'codigo';
          desenhar();
        } else if (etapa === 'form') {
          const em = emailOk();
          botao.textContent = 'Enviando…';
          await pedirCodigo({email: em});
          etapa = 'codigo';
          desenhar();
        } else if (etapa === 'codigo') {
          if (!/^\d{6}$/.test(d.codigo)) throw new Error('Digite os 6 números do código.');
          let senha = senhaDoCadastro;
          if (modo === 'esqueci') {
            const problema = problemaSenha(d.senha, d.confirmar);
            if (problema) throw new Error(problema);
            senha = d.senha;
          }
          botao.textContent = 'Confirmando…';
          const s = await api('/api/auth/verificar', json('POST', {email, codigo: d.codigo, senha}));
          senhaDoCadastro = null;
          if (modo === 'esqueci') aviso('Senha nova salva.');
          terminar(s);
        } else {
          if ('nome' in d && !d.nome?.trim()) throw new Error('Diga como quer ser chamado.');
          if ('senha' in d) {
            const problema = problemaSenha(d.senha, d.confirmar);
            if (problema) throw new Error(problema);
          }
          if ('nome' in d) estado.usuario = await api('/api/usuarios/eu', json('PUT', {nome: d.nome.trim()}));
          if ('senha' in d) estado.usuario = await api('/api/usuarios/eu/senha', json('PUT', {novaSenha: d.senha}));
          aviso(`Tudo pronto, ${estado.usuario.nome.split(' ')[0]}!`);
          irDepoisDoLogin();
        }
      } catch (err) {
        erro(err.message);
        botao.disabled = false;
        botao.innerHTML = textoBotao;
        if (etapa === 'codigo' && campoCodigo && /código/i.test(err.message)) { campoCodigo.value = ''; campoCodigo.focus(); }
      }
    };
    api('/api/estatisticas').then(e => {
      if (e.reencontros) escrever('#contador-login', `${num(e.reencontros)} ${e.reencontros === 1 ? 'reencontro realizado' : 'reencontros realizados'} com ajuda da comunidade PetTrack.`);
    }).catch(() => {});
  };
  desenhar();
};

/* link "Confirmar que sou eu" do e-mail */
ROTAS.confirmar = async (args, params) => {
  $('#raiz').innerHTML = `<div class="tela-login"><div class="caixa"><div class="cartao form" style="text-align:center;justify-items:center">
    <span class="envelope">${ico.email}</span><h1 style="font-size:20px">Confirmando seu e-mail…</h1><p class="erro" id="erro-confirmar"></p></div></div></div>`;
  try {
    const s = await api('/api/auth/verificar', json('POST', {email: params.get('email') || '', codigo: params.get('codigo') || ''}));
    if (guardarSessao(s)) { location.hash = '#/entrar?etapa=perfil'; return; }
    aviso(`Bem-vindo${s.novo ? '' : ' de volta'}, ${s.usuario.nome.split(' ')[0]}!`);
    irDepoisDoLogin();
  } catch (e) {
    preencher('#erro-confirmar', `${esc(e.message)}<br><a class="btn mini" href="#/entrar" style="margin-top:12px">Voltar para entrar</a>`);
  }
};

/* ---------- Início ---------- */
ROTAS.inicio = async (args, params, ainda) => {
  const u = estado.usuario;
  const tela = moldura({secao: 'inicio', subtitulo: u ? `Olá, ${u.nome.split(' ')[0]}${u.bairro ? ' · ' + u.bairro : ''}` : 'Reencontro de cães e gatos', largo: true});
  tela.innerHTML = `
    <section class="cartao hero c7">
      <span class="selo primaria">${icoPeq(ico.pata, 12)} Comunidade ativa</span>
      <h1>Ajude pets perdidos<br>a voltar para casa</h1>
      <p>Reconhecimento por fotos e alertas no mapa para reunir tutores e animais.</p>
      <div class="grade-botoes">
        <a class="btn" href="#/buscar">${ico.camera} Buscar foto</a>
        <a class="btn azul" href="#/relatar/perdido">${ico.sino} Perdi meu pet</a>
        <a class="btn claro" href="#/relatar/encontrado">${ico.pata} Encontrei pet</a>
        <a class="btn branco" href="#/pet/novo">+ Cadastrar pet</a>
      </div>
      <div class="numeros">
        <div class="numero"><b id="n-reencontros">–</b><span>Reencontros</span></div>
        <div class="numero azul"><b id="n-alertas">–</b><span>Alertas nas últimas 24 h</span></div>
      </div>
    </section>
    <section class="cartao c5">
      <div class="cab"><h2>Mapa próximo</h2><a href="#/mapa">Ver mapa</a></div>
      <div class="mapa" id="mapa-inicio"></div>
      <div class="legenda"><span><i style="background:#c62828"></i>Perdido</span><span><i style="background:#0b7a4a"></i>Encontrado</span><span><i style="background:#2a5d8f"></i>Avistado</span></div>
    </section>
    <section class="c12">
      <div class="cab"><h2>Últimos registros</h2><a href="#/mapa">Ver no mapa</a></div>
      <div class="lista grade" id="ultimos"><p class="carregando">Carregando…</p></div>
    </section>`;

  const mapa = novoMapa('mapa-inicio', {dragging: false, zoomControl: false, doubleClickZoom: false, touchZoom: false});
  api('/api/estatisticas').then(e => {
    escrever('#n-reencontros', num(e.reencontros));
    escrever('#n-alertas', num(e.alertasUltimas24h));
  }).catch(() => {});
  const relatos = await api('/api/relatos');
  if (!ainda()) return;
  relatos.slice(0, 30).forEach(r => marcador(r).addTo(mapa).on('click', () => location.hash = '#/animal/' + r.id));
  enquadrarPerto(mapa, relatos.slice(0, 30).map(r => [r.latitude, r.longitude]));
  $('#ultimos').innerHTML = relatos.length
    ? relatos.slice(0, 6).map(itemRelato).join('')
    : `<div class="cartao vazio">Nenhum registro aberto por enquanto.<a class="btn" href="#/relatar">Fazer o primeiro relato</a></div>`;
};

function itemRelato(r) {
  const c = classe(r);
  const link = c === 'avistado' ? ['Ver no mapa', '#/mapa?foco=' + r.id] : c === 'encontrado' ? ['Comparar foto', '#/buscar/' + r.id] : ['Abrir perfil', '#/animal/' + r.id];
  return `<div class="item">
    <a href="#/animal/${r.id}"><img src="${r.fotoUrl}" alt="Foto de ${esc(nomeDe(r))}" loading="lazy"></a>
    <div>
      <div class="topo-item"><b>${esc(nomeDe(r))}</b>${seloRelato(r)}</div>
      <p class="meta">${esc(resumoRelato(r))} · ${haQuanto(r.vistoEm)}</p>
      <a href="${link[1]}">${link[0]}</a>
    </div>
  </div>`;
}

/* ---------- Mapa interativo ---------- */
ROTAS.mapa = async (args, params, ainda) => {
  const tela = moldura({secao: 'mapa', titulo: 'Mapa interativo', subtitulo: 'Alertas e avistamentos perto de você', acao: `<a class="btn pilula" href="#/relatar">+ Marcar ocorrência</a>`, largo: true});
  tela.innerHTML = `
    <section class="cartao form c12" style="gap:10px">
      <form class="busca-endereco" id="f-endereco" role="search">
        ${campoEndereco('endereco', 'Rua e número, bairro, cidade ou CEP…')}
        <button class="btn mini">Ir</button>
        <button type="button" class="btn mini branco" id="perto">${icoPeq(ico.alvo, 14)} Perto de mim</button>
      </form>
      <div class="filtros-mapa">
        <input id="filtro-texto" placeholder="Filtrar por nome, cor ou detalhe…" aria-label="Filtrar">
        <select id="filtro-situacao" aria-label="Situação"><option value="">Todas situações</option><option value="perdido">Perdidos</option><option value="encontrado">Encontrados</option><option value="avistado">Avistados</option></select>
        <select id="filtro-especie" aria-label="Espécie"><option value="">Todas espécies</option><option value="CACHORRO">Cachorros</option><option value="GATO">Gatos</option></select>
      </div>
    </section>
    <section class="cartao c8">
      <div class="mapa grande" id="mapa-alertas"></div>
      <div class="rodape-mapa"><span>Arraste o mapa: os alertas da região aparecem sozinhos</span><span class="mono" id="visiveis"></span></div>
    </section>
    <div class="coluna c4" id="selecionado"></div>`;

  const tinhaRegiao = !!guardado.ler(CHAVE_REGIAO, null);
  const mapa = novoMapa('mapa-alertas', {scrollWheelZoom: true});
  lembrarRegiao(mapa);
  const porId = new Map((await api('/api/relatos')).map(r => [r.id, r]));
  if (!ainda()) return;
  const camada = L.layerGroup().addTo(mapa);
  let primeiraVez = true;

  const mostrar = r => {
    $('#selecionado').innerHTML = cartaoSelecionado(r);
    if (matchMedia('(max-width: 959px)').matches && !primeiraVez) $('#selecionado').scrollIntoView({behavior: 'smooth', block: 'nearest'});
  };
  let mostrados = [];
  // Conta só o que está dentro da parte do mapa que aparece na tela.
  const contarVisiveis = () => {
    if (!vivo(mapa)) return;
    const area = mapa.getBounds();
    const n = mostrados.filter(r => area.contains([r.latitude, r.longitude])).length;
    escrever('#visiveis', `${n} nesta área`);
  };
  const filtrar = () => {
    const texto = $('#filtro-texto').value.trim().toLowerCase();
    const sit = $('#filtro-situacao').value;
    const esp = $('#filtro-especie').value;
    const visiveis = [...porId.values()].filter(r =>
      (!sit || classe(r) === sit) && (!esp || r.especie === esp) &&
      (!texto || [r.nomePet, r.descricao, ...(r.cores || []), r.padrao].join(' ').toLowerCase().includes(texto)));
    mostrados = visiveis;
    camada.clearLayers();
    visiveis.forEach(r => {
      marcador(r).addTo(camada).on('click', () => mostrar(r));
      if (r.localAproximado && classe(r) === 'perdido') {
        L.circle([r.latitude, r.longitude], {radius: 350, color: '#c62828', weight: 1, dashArray: '3 4', fillOpacity: .06}).addTo(camada);
      }
    });
    contarVisiveis();
    if (primeiraVez) {
      const focoPedido = porId.get(Number(params.get('foco')));
      if (focoPedido) mapa.setView([focoPedido.latitude, focoPedido.longitude], 15);
      else enquadrarPerto(mapa, visiveis.map(r => [r.latitude, r.longitude]), tinhaRegiao);
      const area = mapa.getBounds();
      const foco = focoPedido || visiveis.find(r => area.contains([r.latitude, r.longitude]));
      if (foco) mostrar(foco);
      else $('#selecionado').innerHTML = `<div class="cartao vazio">Nenhum alerta aberto nesta região.<a class="btn mini" href="#/relatar">Marcar uma ocorrência</a></div>`;
      primeiraVez = false;
    }
  };
  const carregarArea = adiar(async () => {
    if (!vivo(mapa)) return;
    const b = mapa.getBounds();
    try {
      const lista = await api(`/api/relatos?latMin=${b.getSouth()}&latMax=${b.getNorth()}&lonMin=${b.getWest()}&lonMax=${b.getEast()}&limite=300`);
      if (!vivo(mapa)) return;
      lista.forEach(r => porId.set(r.id, r));
      filtrar();
    } catch (e) { }
  }, 400);
  ['input', 'change'].forEach(ev => ['#filtro-texto', '#filtro-situacao', '#filtro-especie'].forEach(s => $(s).addEventListener(ev, filtrar)));
  mapa.on('moveend', carregarArea);
  mapa.on('moveend', contarVisiveis);
  filtrar();

  // Marca no mapa o lugar buscado ou a posição da pessoa.
  const destaque = L.layerGroup().addTo(mapa);
  const destacar = (latlng, rotulo, precisaoM) => {
    destaque.clearLayers();
    if (precisaoM) L.circle(latlng, {radius: precisaoM, color: '#2a5d8f', weight: 1, fillOpacity: .08, interactive: false}).addTo(destaque);
    L.marker(latlng, {interactive: false, keyboard: false,
      icon: L.divIcon({className: '', iconSize: [0, 0], html: `<span class="marcador busca">${esc(rotulo)}</span>`})}).addTo(destaque);
  };
  const busca = ligarBuscaEndereco($('#endereco'), {
    mapa,
    aoEscolher: l => {
      irPara(mapa, l);
      destacar([l.latitude, l.longitude], l.precisao === 'cidade' || l.precisao === 'bairro' ? l.titulo : 'Aqui');
    }
  });
  $('#f-endereco').onsubmit = e => { e.preventDefault(); busca.buscar(); };
  $('#perto').onclick = async () => {
    const botao = $('#perto');
    botao.disabled = true;
    try {
      const p = await minhaLocalizacao();
      if (!vivo(mapa)) return;
      const latlng = [p.coords.latitude, p.coords.longitude];
      mapa.setView(latlng, p.coords.accuracy > 1500 ? 13 : 15);
      destacar(latlng, 'Você', Math.min(p.coords.accuracy, 3000));
      busca.limpar();
    } catch (e) {
      aviso(e.message);
    } finally {
      botao.disabled = false;
    }
  };
};

function cartaoSelecionado(r) {
  const c = classe(r);
  return `<section class="cartao">
    <div class="cab" style="margin-bottom:10px"><span>${seloRelato(r).replace('Desaparecido', 'Perdido · Aberto')}</span><span class="suave pequeno">${maiuscula(haQuanto(r.vistoEm))}</span></div>
    <div class="analisada">
      <img src="${r.fotoUrl}" alt="Foto de ${esc(nomeDe(r))}">
      <div><b>${esc(nomeDe(r))}</b>
        <p class="suave pequeno">${esc(resumoRelato(r))}${c === 'perdido' ? ` · Raio: ${km(r.raioKm)} km` : ''}</p>
        ${r.localAproximado ? `<p class="suave pequeno">Local aproximado (≈ 500 m) para proteger quem publicou</p>` : ''}
      </div>
    </div>
    ${r.descricao ? `<p class="pequeno" style="margin-top:10px">${esc(r.descricao)}</p>` : ''}
    <div class="linha-botoes" style="margin-top:12px">
      <a class="btn mini" href="#/buscar/${r.id}">Comparar fotos</a>
      <a class="btn mini claro" href="#/animal/${r.id}">Ver perfil</a>
    </div>
    ${c === 'perdido' && !r.meu ? `<a class="btn mini azul bloco" style="margin-top:8px" href="#/relatar/avistamento">${ico.olho} Vi este animal</a>` : ''}
  </section>`;
}

/* ---------- Reconhecimento por foto ---------- */
ROTAS.buscar = async (args, params, ainda) => {
  const tela = moldura({secao: 'buscar', titulo: 'Reconhecimento', subtitulo: 'Comparação por foto', acao: `<a class="btn pilula claro" href="#/relatar/encontrado">Nova foto</a>`, largo: true});
  let id = args[0] ? Number(args[0]) : null;
  if (!id && logado()) {
    const meus = await api('/api/relatos/meus').catch(() => []);
    id = meus.find(r => r.status === 'ATIVO')?.id || null;
    if (!ainda()) return;
  }
  if (!id) {
    tela.innerHTML = `
      <section class="cartao c12 vazio">
        <span style="width:40px;color:var(--primaria-texto)">${ico.camera}</span>
        <b style="color:var(--texto);font-size:15px">Envie uma foto e o PetTrack procura animais parecidos</b>
        <p>Comparamos cor, pelagem, porte e aparência num raio de distância. Nada é publicado sem você confirmar.</p>
        <div class="linha-botoes"><a class="btn" href="#/relatar/encontrado">Encontrei um animal</a><a class="btn azul" href="#/relatar/perdido">Perdi meu pet</a></div>
      </section>
      <section class="c12"><div class="cab"><h2>Ou compare um registro aberto</h2></div><div class="lista grade" id="abertos"><p class="carregando">Carregando…</p></div></section>`;
    const relatos = await api('/api/relatos');
    preencher('#abertos', relatos.slice(0, 8).map(r => itemRelato({...r})).join('').replaceAll(/href="#\/(animal\/|mapa\?foco=)(\d+)"/g, 'href="#/buscar/$2"')
      || '<p class="suave">Ainda não há registros.</p>');
    return;
  }

  const [relato, matches, conversas] = await Promise.all([
    api('/api/relatos/' + id), api(`/api/relatos/${id}/matches`), logado() ? api('/api/conversas').catch(() => []) : []]);
  if (!ainda()) return;
  const conversaDoMatch = new Map(conversas.map(c => [c.matchId, c.id]));
  registrarComparacao(id);
  let filtro = '';

  tela.innerHTML = `
    <div class="coluna c4">
      <section class="cartao">
        <div class="analisada">
          <img src="${relato.fotoUrl}" alt="Foto analisada">
          <div><b>${relato.meu ? 'Sua foto analisada' : 'Foto analisada'}</b>
            <p class="suave pequeno">${esc(resumoRelato(relato))}${relato.padrao ? ', pelagem ' + esc(relato.padrao) : ''}</p>
            <p class="pequeno" style="margin-top:4px">${seloRelato(relato)} <span class="suave">${idPublico(relato.id)}</span></p>
          </div>
        </div>
        <a class="btn mini branco bloco" style="margin-top:12px" href="#/animal/${relato.id}">Ver ficha completa</a>
      </section>
      <p class="nota">Semelhança não confirma que é o mesmo animal. Compare as fotos com calma: só o tutor confirma.</p>
      ${logado() ? '' : `<p class="nota"><a href="#/entrar">Entre na sua conta</a> para responder correspondências e ganhar pontos ajudando.</p>`}
    </div>
    <div class="coluna c8">
      <div class="chips" id="chips">
        <button data-f="" class="ativo">Todos</button><button data-f="CACHORRO">Cachorros</button><button data-f="GATO">Gatos</button>
      </div>
      <div class="lista grade" id="lista-matches"></div>
    </div>`;

  const desenhar = () => {
    const lista = matches.filter(m => {
      const outro = m.perdido.id === relato.id ? m.encontrado : m.perdido;
      return !filtro || outro.especie === filtro;
    });
    $('#lista-matches').innerHTML = lista.length ? lista.map(m => cartaoMatch(m, relato, conversaDoMatch.get(m.id))).join('')
      : `<div class="cartao vazio">Nenhum animal parecido por perto ainda.<br>${relato.meu ? 'Avisamos você assim que surgir um.' : ''}</div>`;
  };
  $$('#chips button').forEach(b => b.onclick = () => {
    filtro = b.dataset.f;
    $$('#chips button').forEach(x => x.classList.toggle('ativo', x === b));
    desenhar();
  });
  $('#lista-matches').addEventListener('click', async e => {
    const b = e.target.closest('[data-resposta]');
    if (!b) return;
    b.disabled = true;
    try {
      const m = await api(`/api/matches/${b.dataset.match}/resposta`, json('POST', {resposta: b.dataset.resposta}));
      matches[matches.findIndex(x => x.id === m.id)] = m;
      if (m.conversaId) conversaDoMatch.set(m.id, m.conversaId);
      estado.progresso = null;
      if (m.status === 'CONFIRMADO') aviso('Que notícia boa! Avisamos quem encontrou.');
      else if (m.status === 'TALVEZ') aviso('Avisamos quem encontrou que você quer conferir.');
      else aviso('Certo, não mostraremos mais este animal.');
      desenhar();
    } catch (err) { aviso(err.message); b.disabled = false; }
  });
  desenhar();
};

function cartaoMatch(m, base, conversaId) {
  const outro = m.perdido.id === base.id ? m.encontrado : m.perdido;
  const estadoMatch = {
    CONFIRMADO: '<span class="selo verde">Confirmado pelo tutor</span>',
    DESCARTADO: '<span class="selo neutro">Descartado</span>',
    TALVEZ: '<span class="selo ambar">Tutor vai conferir</span>',
    NOTIFICADO: '<span class="selo">Tutor avisado</span>',
  }[m.status] || '';
  const responder = m.souTutor && !['CONFIRMADO', 'DESCARTADO'].includes(m.status);
  return `<section class="cartao">
    <div class="cab" style="margin-bottom:2px"><h2 style="font-size:15px">${esc(nomeDe(outro))}${outro.cores?.length ? ' · ' + esc(maiuscula(outro.cores[0])) : ''}</h2>${seloNivel(m)}</div>
    <p class="suave pequeno">${ROTULO[classe(outro)]} · cerca de ${km(m.distanciaKm)} km</p>
    <div class="par">
      <figure><img src="${base.fotoUrl}" alt="Foto de referência"><figcaption>${base.meu ? 'Sua foto' : 'Referência'}</figcaption></figure>
      <figure><img src="${outro.fotoUrl}" alt="Foto do outro registro" loading="lazy"><figcaption>${outro.tipo === 'PERDIDO' ? 'Cadastro' : ROTULO[classe(outro)]}</figcaption></figure>
    </div>
    <p class="suave pequeno">${esc(resumoRelato(outro))} · ${haQuanto(outro.vistoEm)} ${estadoMatch}</p>
    ${responder ? `<div class="resposta">
        <button class="btn mini" data-match="${m.id}" data-resposta="E_MEU">É o meu pet</button>
        <button class="btn mini claro" data-match="${m.id}" data-resposta="TALVEZ">Talvez</button>
        <button class="btn mini branco" data-match="${m.id}" data-resposta="NAO_E">Não é</button>
      </div>` : ''}
    <div class="linha-botoes" style="margin-top:8px">
      ${conversaId ? `<a class="btn mini" href="#/conversas/${conversaId}">${ico.mensagem} Conversar</a>` : ''}
      <a class="btn mini claro" href="#/animal/${outro.id}">Ver detalhes</a>
      ${responder ? '' : `<a class="btn mini branco" href="#/buscar/${outro.id}">Comparar a partir dele</a>`}
    </div>
  </section>`;
}

/* ---------- Registrar ocorrência ---------- */
ROTAS.relatar = async (args, params, ainda) => {
  const tipoInicial = ['perdido', 'encontrado', 'avistamento'].includes(args[0]) ? args[0] : 'perdido';
  const tela = moldura({secao: 'relatar', titulo: 'Registrar ocorrência', largo: true});
  const pets = await api('/api/animais').catch(() => []);
  if (!ainda()) return;
  const petInicial = pets.find(p => String(p.id) === params.get('pet'));
  const agora = () => new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  let tipo = tipoInicial;
  let fotoArquivo = null;
  let petEscolhido = null;
  let ponto = null;

  tela.innerHTML = `
    <div class="titulo-tela c12"><div><h1>Registrar ocorrência</h1><p>Escolha o tipo de relato para publicar no mapa e avisar a comunidade.</p></div></div>
    <div class="abas c12" id="abas-tipo">
      <a href="#/relatar/perdido" data-t="perdido">Animal perdido</a>
      <a href="#/relatar/encontrado" data-t="encontrado">Animal encontrado</a>
      <a href="#/relatar/avistamento" data-t="avistamento">Avistamento</a>
    </div>
    <form class="cartao form c7" id="f-relato" novalidate>
      <h2 style="font-size:17px" id="titulo-relato"></h2>
      <label class="campo so-perdido"><span>Animal cadastrado</span>
        <select id="pet-cadastrado"><option value="">Outro animal (preencher agora)</option>${pets.filter(p => !p.perdido || p.id === petInicial?.id).map(p => `<option value="${p.id}">${esc(p.nome)} (${esc(p.raca || ESPECIE[p.especie])})</option>`).join('')}</select>
        ${pets.length ? '' : `<span class="suave pequeno">Dica: <a href="#/pet/novo">cadastre seus pets</a> e o alerta sai pronto, com foto e ficha.</span>`}</label>
      <label class="foto-envio" id="area-foto">
        ${ico.camera}<b>Adicionar foto</b><span>Toque para tirar ou escolher. Removemos a localização gravada antes de publicar.</span>
        <input type="file" accept="image/*" id="foto">
      </label>
      <label class="campo so-perdido"><span>Nome do pet</span><input name="nomePet" maxlength="60"></label>
      <div class="duas-colunas">
        <label class="campo"><span>Espécie</span><select name="especie"><option value="CACHORRO">Cachorro</option><option value="GATO">Gato</option><option value="OUTRO">Outro</option></select></label>
        <label class="campo"><span>Porte</span><select name="porte"><option value="">Não sei</option><option value="PEQUENO">Pequeno</option><option value="MEDIO">Médio</option><option value="GRANDE">Grande</option></select></label>
      </div>
      <label class="campo so-encontrado"><span>Onde ele está agora</span>
        <select name="situacao"><option value="ESTOU_COM_ELE">Está comigo</option><option value="EM_ABRIGO">Está num abrigo ou clínica</option></select></label>
      <label class="campo"><span>Data e horário</span><input type="datetime-local" name="vistoEm" value="${agora()}" max="${agora()}"></label>
      <div class="campo"><span class="rotulo"><span id="rotulo-local">Último local visto</span><button type="button" class="link" id="usar-local">Usar minha localização</button></span>
        ${campoEndereco('endereco-relato', 'Buscar rua e número, bairro ou CEP')}
        <div class="mapa form" id="mapa-relato"></div>
        <span class="suave pequeno" id="dica-local">Busque o endereço acima ou toque no mapa para marcar o ponto.</span>
        <span class="pequeno endereco-ponto oculto" id="endereco-ponto" aria-live="polite"></span></div>
      <label class="campo so-perdido"><span>Área de busca (<b id="raio-valor">10 km</b>)</span><input type="range" name="raioKm" min="2" max="30" value="10"></label>
      <label class="campo"><span>Descrição</span><textarea name="descricao" maxlength="1000" placeholder="Coleira, cicatriz, comportamento…"></textarea></label>
      <p class="erro" id="erro-relato" role="alert"></p>
      <button class="btn bloco" id="publicar">Publicar alerta</button>
    </form>
    <div class="coluna c5">
      <section class="cartao">
        <div class="cab"><h2>Como funciona</h2></div>
        <div class="lista pequeno">
          <p><b>1. Uma foto basta.</b> Identificamos cor, porte e padrão da pelagem.</p>
          <p><b>2. Onde foi visto.</b> O ponto exato de quem publica nunca aparece: no mapa público ele vira uma área de cerca de 500 m.</p>
          <p><b>3. Aviso automático.</b> Quando surge um animal parecido no raio, o tutor recebe um aviso no PetTrack e no e-mail da conta.</p>
        </div>
      </section>
      <p class="nota">Publicando como <b>${esc(estado.usuario.nome)}</b>. Seu e-mail não aparece para ninguém.</p>
      <p class="nota" id="xp-relato"></p>
    </div>`;

  const form = $('#f-relato');
  const mapa = novoMapa('mapa-relato');
  lembrarRegiao(mapa);
  let pino = null;
  let circulo = null;
  let pedidoEndereco = 0;
  // Mostra o endereço do ponto marcado, para a pessoa conferir se está no lugar certo.
  const descrever = adiar(async () => {
    if (!ponto) return;
    const meu = ++pedidoEndereco;
    const l = await pedirEndereco(ponto[0], ponto[1]);
    const el = $('#endereco-ponto');
    if (!ainda() || meu !== pedidoEndereco || !el) return;
    el.classList.toggle('oculto', !l);
    el.innerHTML = l ? `${icoPeq(ico.pino, 12)} Perto de <b>${esc(textoLugar(l))}</b>` : '';
  }, 350);
  // modo: 'area' mostra a área de busca inteira, 'ponto' aproxima no pino, 'nada' não mexe no mapa.
  const desenharPonto = (modo = 'nada') => {
    if (!ponto) return;
    const r = {tipo: tipo === 'perdido' ? 'PERDIDO' : 'ENCONTRADO', situacao: tipo === 'avistamento' ? 'VI_PASSANDO' : null, latitude: ponto[0], longitude: ponto[1]};
    pino?.remove();
    circulo?.remove();
    circulo = null;
    pino = marcador(r, 'Aqui', {draggable: true, autoPan: true, title: 'Arraste para ajustar'}).addTo(mapa);
    pino.on('dragend', () => {
      const p = pino.getLatLng();
      marcar(p.lat, p.lng, 'Ponto ajustado.');
    });
    if (tipo === 'perdido') circulo = L.circle(ponto, {radius: form.raioKm.value * 1000, color: '#0b5d3b', weight: 1, fillOpacity: .06, interactive: false}).addTo(mapa);
    if (modo === 'area') circulo ? mapa.fitBounds(circulo.getBounds()) : mapa.setView(ponto, 15);
    else if (modo === 'ponto') mapa.setView(ponto, Math.max(mapa.getZoom(), 16));
  };
  const marcar = (lat, lon, dica, modo = 'nada') => {
    ponto = [lat, lon];
    $('#dica-local').textContent = dica;
    desenharPonto(modo);
    descrever();
  };
  mapa.on('click', e => marcar(e.latlng.lat, e.latlng.lng, 'Ponto marcado no mapa. Arraste o pino para ajustar.'));
  ligarBuscaEndereco($('#endereco-relato'), {
    mapa,
    aoEscolher: l => {
      const exato = l.precisao === 'numero' || l.precisao === 'lugar';
      marcar(l.latitude, l.longitude, exato
        ? 'Endereço encontrado. Arraste o pino se precisar ajustar.'
        : l.precisao === 'rua' ? 'Achei a rua, mas não o número exato. Arraste o pino até o lugar certo.'
          : 'Achei a região. Arraste o pino ou toque no lugar exato.');
      irPara(mapa, l);
    }
  });

  progresso().then(p => {
    if (!p) return;
    preencher('#xp-relato', `${icoPeq(ico.trofeu)} Relatos rendem <b>+${p.pontos.RELATO} XP</b> e avistamentos <b>+${p.pontos.AVISTAMENTO} XP</b> nas suas conquistas.`);
  }).catch(() => {});

  const aplicarTipo = () => {
    $$('#abas-tipo a').forEach(a => a.classList.toggle('ativo', a.dataset.t === tipo));
    $('#abas-tipo .ativo')?.classList.toggle('perdido', tipo === 'perdido');
    $$('.so-perdido', form).forEach(e => e.classList.toggle('oculto', tipo !== 'perdido'));
    $$('.so-encontrado', form).forEach(e => e.classList.toggle('oculto', tipo !== 'encontrado'));
    $('#titulo-relato').textContent = {perdido: 'Informar desaparecimento', encontrado: 'Informar animal encontrado', avistamento: 'Informar avistamento'}[tipo];
    $('#rotulo-local').textContent = tipo === 'perdido' ? 'Último local visto' : 'Onde você viu o animal';
    $('#publicar').textContent = tipo === 'perdido' ? 'Publicar alerta de desaparecimento' : tipo === 'encontrado' ? 'Publicar e procurar o tutor' : 'Registrar avistamento';
    desenharPonto();
  };

  $('#foto').addEventListener('change', async () => {
    const f = $('#foto').files[0];
    if (!f) return;
    fotoArquivo = f;
    mostrarFotoEm($('#area-foto'), URL.createObjectURL(f));
    const fd = new FormData();
    fd.append('foto', f);
    try {
      const d = await api('/api/relatos/metadados-foto', {method: 'POST', body: fd});
      if (d.latitude != null && d.longitude != null) marcar(d.latitude, d.longitude, 'Local lido do GPS da foto. Arraste o pino se precisar ajustar.', 'ponto');
      if (d.tiradaEm) {
        const t = new Date(d.tiradaEm);
        form.vistoEm.value = new Date(t.getTime() - t.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
      }
    } catch (e) { }
  });

  const usarPet = p => {
    petEscolhido = p || null;
    preencher('#erro-relato', p?.perdido && p.alertaId
      ? `${esc(p.nome)} já tem um alerta aberto. <a href="#/animal/${p.alertaId}">Abrir o alerta</a> ou <a href="#/buscar/${p.alertaId}">ver as correspondências</a>.` : '');
    if (!p) {
      if (!fotoArquivo) $('#area-foto img')?.remove();
      return;
    }
    form.nomePet.value = p.nome || '';
    form.especie.value = p.especie || 'CACHORRO';
    form.porte.value = p.porte || '';
    form.descricao.value = [p.raca, p.cores && `Cores: ${p.cores}`, p.sinais].filter(Boolean).join('. ');
    if (p.fotoUrl && !fotoArquivo) mostrarFotoEm($('#area-foto'), p.fotoUrl);
  };
  $('#pet-cadastrado').addEventListener('change', e => usarPet(pets.find(p => String(p.id) === e.target.value)));
  if (petInicial) { $('#pet-cadastrado').value = petInicial.id; usarPet(petInicial); }

  form.raioKm.addEventListener('input', () => { $('#raio-valor').textContent = form.raioKm.value + ' km'; desenharPonto(); });
  form.raioKm.addEventListener('change', () => desenharPonto('area'));
  $('#usar-local').onclick = async () => {
    $('#dica-local').textContent = 'Buscando sua localização…';
    try {
      const p = await minhaLocalizacao();
      if (!ainda()) return;
      const longe = p.coords.accuracy > 200 ? ` A precisão é de uns ${Math.round(p.coords.accuracy)} m: confira e arraste o pino se precisar.` : ' Arraste o pino se precisar ajustar.';
      marcar(p.coords.latitude, p.coords.longitude, 'Usando a localização do seu aparelho.' + longe, 'ponto');
    } catch (e) {
      escrever('#dica-local', e.message + ' Você também pode buscar o endereço ou tocar no mapa.');
    }
  };

  form.onsubmit = async e => {
    e.preventDefault();
    const erro = $('#erro-relato');
    erro.textContent = '';
    const usarFotoDoPet = tipo === 'perdido' && petEscolhido?.fotoUrl && !fotoArquivo;
    if (!fotoArquivo && !usarFotoDoPet) { erro.textContent = 'Adicione uma foto do animal.'; return; }
    if (!ponto) { erro.textContent = 'Busque o endereço ou marque no mapa onde o animal foi visto.'; return; }
    if (form.vistoEm.value && new Date(form.vistoEm.value) > new Date(Date.now() + 60000)) { erro.textContent = 'A data não pode estar no futuro.'; return; }
    const fd = new FormData();
    fd.append('tipo', tipo === 'perdido' ? 'PERDIDO' : 'ENCONTRADO');
    const botao = $('#publicar');
    botao.disabled = true;
    botao.textContent = 'Analisando a foto…';
    try {
      if (fotoArquivo) fd.append('foto', fotoArquivo.size > 3_000_000 ? await reduzirFoto(fotoArquivo) : fotoArquivo);
      if (tipo === 'perdido' && petEscolhido) fd.append('animalId', petEscolhido.id);
      fd.append('latitude', ponto[0].toFixed(6));
      fd.append('longitude', ponto[1].toFixed(6));
      fd.append('especie', form.especie.value);
      if (form.porte.value) fd.append('porte', form.porte.value);
      if (form.descricao.value.trim()) fd.append('descricao', form.descricao.value.trim());
      if (form.vistoEm.value) fd.append('vistoEm', new Date(form.vistoEm.value).toISOString());
      if (tipo === 'perdido') {
        if (form.nomePet.value.trim()) fd.append('nomePet', form.nomePet.value.trim());
        fd.append('raioKm', form.raioKm.value);
      } else {
        fd.append('situacao', tipo === 'avistamento' ? 'VI_PASSANDO' : form.situacao.value);
      }
      const {relato, matches} = await api('/api/relatos', {method: 'POST', body: fd});
      estado.progresso = null;
      aviso(matches.length ? `${matches.length} animal(is) parecido(s) por perto.` : 'Publicado! Avisamos quando surgir um animal parecido.');
      location.hash = '#/buscar/' + relato.id;
    } catch (err) {
      erro.textContent = err.message;
      botao.disabled = false;
      aplicarTipo();
    }
  };
  aplicarTipo();
};

/* ---------- Ficha pública de um relato ---------- */
ROTAS.animal = async (args, params, ainda) => {
  const tela = moldura({secao: 'mapa', titulo: 'Ficha do registro', subtitulo: 'Perfis de animais', largo: true});
  const r = await api('/api/relatos/' + Number(args[0]));
  if (!ainda()) return;
  const c = classe(r);
  const pode = r.meu && r.status === 'ATIVO';
  tela.innerHTML = `
    <div class="titulo-tela c12"><div><h1>${esc(nomeDe(r))}</h1><p>${ROTULO[c]} ${haQuanto(r.vistoEm)} · ficha pública do registro</p></div>
      <button class="btn mini branco" id="compartilhar">${ico.compartilhar} Compartilhar</button></div>
    <section class="cartao c6"><img class="foto-grande" src="${r.fotoUrl}" alt="Foto principal de ${esc(nomeDe(r))}"></section>
    <section class="cartao c6">
      <div class="cab" style="align-items:flex-start;margin-bottom:0"><div><h2 style="font-size:20px">${esc(nomeDe(r))}</h2>
        <p class="suave pequeno">${esc(ESPECIE[r.especie])} · ID <span class="mono">${idPublico(r.id)}</span>${r.meu ? ' · <b>publicado por você</b>' : ''}</p></div>${seloRelato(r)}</div>
      <div class="ficha">
        <div><span>Espécie</span><b>${esc(ESPECIE[r.especie])}</b></div>
        <div><span>Porte</span><b>${r.porte ? PORTE[r.porte] : 'Não informado'}</b></div>
        <div><span>Cores</span><b>${esc(maiuscula((r.cores || []).join(' e ')) || '–')}</b></div>
        <div><span>Pelagem</span><b>${esc(maiuscula(r.padrao) || '–')}</b></div>
        <div><span>${c === 'perdido' ? 'Visto pela última vez' : 'Visto em'}</span><b>${dataHora(r.vistoEm)}</b></div>
        <div><span>Local</span><b>${r.localAproximado ? 'Área de ≈ 500 m' : 'Ponto informado'}</b></div>
      </div>
      <h3 style="font-size:14px;margin-bottom:4px">Características e sinais</h3>
      <p class="pequeno">${esc(r.descricao) || '<span class="suave">Sem descrição.</span>'}</p>
      <div class="contato-protegido">${ico.cadeado}<div><b>Contato protegido</b><p class="suave">${c === 'perdido' ? 'Viu este pet? Registre um avistamento e o PetTrack avisa o tutor.' : 'Se este é o seu pet, cadastre o desaparecimento: o PetTrack avisa quem encontrou e abre uma conversa entre vocês.'}</p></div></div>
      <div class="linha-botoes">
        <a class="btn" href="#/buscar/${r.id}">Correspondências</a>
        ${r.meu ? '' : c === 'perdido' ? `<a class="btn claro" href="#/relatar/avistamento">Informar avistamento</a>` : `<a class="btn claro" href="#/relatar/perdido">É o meu pet</a>`}
      </div>
      ${pode ? `<button class="btn bloco branco" id="encerrar" style="margin-top:8px">${c === 'perdido' ? 'Meu pet voltou para casa' : 'Encerrar este registro'}</button>` : ''}
      ${!r.meu && r.status !== 'REMOVIDO' ? `<button class="link pequeno" id="denunciar" style="margin-top:12px;color:var(--suave)">${icoPeq(ico.bandeira, 12)} Denunciar este registro</button>` : ''}
      <div class="mapa" id="mapa-ficha" style="margin-top:14px"></div>
    </section>`;
  const mapa = novoMapa('mapa-ficha', {zoomControl: false});
  marcador(r).addTo(mapa);
  if (r.localAproximado) L.circle([r.latitude, r.longitude], {radius: 350, color: '#c62828', weight: 1, dashArray: '3 4', fillOpacity: .06}).addTo(mapa);
  mapa.setView([r.latitude, r.longitude], 14);

  $('#compartilhar').onclick = async () => {
    const url = location.origin + '/#/animal/' + r.id;
    const texto = c === 'perdido' ? `Ajude a encontrar ${nomeDe(r)} no PetTrack` : `Animal ${ROTULO[c].toLowerCase()} no PetTrack`;
    try {
      if (navigator.share) await navigator.share({title: texto, url});
      else { await navigator.clipboard.writeText(url); aviso('Link copiado.'); }
    } catch (e) { }
  };
  const encerrar = $('#encerrar');
  if (encerrar) encerrar.onclick = async () => {
    encerrar.disabled = true;
    try {
      await api(`/api/relatos/${r.id}/encerrar`, json('POST', {reencontrado: c === 'perdido'}));
      estado.progresso = null;
      aviso(c === 'perdido' ? 'Que alegria! O alerta saiu do mapa.' : 'Registro encerrado.');
      rotear();
    } catch (e) { aviso(e.message); encerrar.disabled = false; }
  };
  const denunciar = $('#denunciar');
  if (denunciar) denunciar.onclick = () => abrirDenuncia(r);
};

async function abrirDenuncia(r) {
  if (!logado()) {
    guardado.gravar('pt.depoisDoLogin', location.hash);
    location.hash = '#/entrar';
    return;
  }
  const motivos = await api('/api/moderacao/motivos');
  dialogo(`
    <form class="form" id="f-denuncia">
      <div class="cab" style="margin:0"><h2>Denunciar ${idPublico(r.id)}</h2><button type="button" class="link" data-fechar>Cancelar</button></div>
      <p class="suave pequeno">A moderação analisa e, se confirmar, remove o registro. Quem publicou não sabe quem denunciou.</p>
      <div class="opcoes">${motivos.map((m, i) => `<label><input type="radio" name="motivo" value="${m.id}" ${i === 0 ? 'checked' : ''}>${esc(m.texto)}</label>`).join('')}</div>
      <label class="campo"><span>Detalhes (opcional)</span><textarea name="detalhe" maxlength="500" placeholder="Conte o que viu de errado"></textarea></label>
      <p class="erro" id="erro-denuncia"></p>
      <button class="btn vermelho bloco">Enviar denúncia</button>
    </form>`, (f, fechar) => {
    $('[data-fechar]', f).onclick = fechar;
    $('#f-denuncia', f).onsubmit = async e => {
      e.preventDefault();
      const d = Object.fromEntries(new FormData(e.target));
      try {
        await api(`/api/relatos/${r.id}/denunciar`, json('POST', {motivo: d.motivo, detalhe: d.detalhe}));
        fechar();
        aviso('Denúncia enviada. Obrigado por cuidar da comunidade.');
      } catch (err) { $('#erro-denuncia', f).textContent = err.message; }
    };
  });
}

/* ---------- Perfis de animais (cadastro no servidor) ---------- */
const formularioPet = (p = {}) => `
  <label class="foto-envio" id="area-foto-pet">${p.fotoUrl ? `<img src="${p.fotoUrl}" alt="Foto de ${esc(p.nome)}">` : ''}${ico.camera}<b>Foto principal</b><span>Uma foto nítida, de corpo inteiro, ajuda o reconhecimento.</span>
    <input type="file" accept="image/*" id="foto-pet"></label>
  <div class="duas-colunas">
    <label class="campo"><span>Nome</span><input name="nome" required maxlength="60" value="${esc(p.nome)}"></label>
    <label class="campo"><span>Espécie</span><select name="especie">${Object.entries({CACHORRO: 'Cachorro', GATO: 'Gato', OUTRO: 'Outro'}).map(([v, t]) => `<option value="${v}" ${p.especie === v ? 'selected' : ''}>${t}</option>`).join('')}</select></label>
    <label class="campo"><span>Raça</span><input name="raca" maxlength="60" placeholder="SRD, Poodle…" value="${esc(p.raca)}"></label>
    <label class="campo"><span>Porte</span><select name="porte"><option value="">Não sei</option>${Object.entries(PORTE).map(([v, t]) => `<option value="${v}" ${p.porte === v ? 'selected' : ''}>${t}</option>`).join('')}</select></label>
    <label class="campo"><span>Idade</span><input name="idade" maxlength="30" placeholder="3 anos" value="${esc(p.idade)}"></label>
    <label class="campo"><span>Sexo</span><select name="sexo"><option value="">–</option>${['Macho', 'Fêmea'].map(s => `<option ${p.sexo === s ? 'selected' : ''}>${s}</option>`).join('')}</select></label>
    <label class="campo"><span>Cores</span><input name="cores" maxlength="80" placeholder="Dourado e creme" value="${esc(p.cores)}"></label>
    <label class="campo"><span>Microchip</span><input name="microchip" maxlength="30" inputmode="numeric" value="${esc(p.microchip)}"></label>
  </div>
  <label class="campo"><span>Características e sinais</span><textarea name="sinais" maxlength="600" placeholder="Manchas, cicatrizes, coleira…">${esc(p.sinais)}</textarea></label>
  <p class="erro" id="erro-pet" role="alert"></p>`;

function ligarFormularioPet(form, aoSalvar) {
  let foto = null;
  $('#foto-pet', form).onchange = async e => {
    const f = e.target.files[0];
    if (!f) return;
    try {
      foto = await reduzirFoto(f);
      mostrarFotoEm($('#area-foto-pet', form), URL.createObjectURL(foto));
    } catch (err) { $('#erro-pet', form).textContent = err.message; }
  };
  form.onsubmit = async e => {
    e.preventDefault();
    const fd = new FormData(form);
    fd.delete('foto');
    if (!String(fd.get('nome') || '').trim()) { $('#erro-pet', form).textContent = 'Dê um nome ao pet.'; return; }
    if (foto) fd.append('foto', foto);
    const botao = $('button:not([type=button])', form);
    botao.disabled = true;
    try {
      await aoSalvar(fd);
    } catch (err) { $('#erro-pet', form).textContent = err.message; botao.disabled = false; }
  };
}

ROTAS.pet = async (args, params, ainda) => {
  const tela = moldura({secao: 'pet', titulo: 'Perfis de animais', subtitulo: 'Seus pets cadastrados', largo: true});
  const id = args[0];
  const cabecalho = (ativo) => `<div class="titulo-tela c12"><div><h1>Cadastro e perfil dos animais</h1><p>Mantenha a ficha do seu pet pronta: se ele sumir, o alerta sai em um toque.</p></div>
    <a class="btn mini" href="#/pet/novo">+ Cadastrar novo pet</a></div>
    <div class="abas c12"><a href="#/pet" class="${ativo === 'lista' ? 'ativo' : ''}">Meus pets</a><a href="#/pet/novo" class="${ativo === 'novo' ? 'ativo' : ''}">Cadastrar pet</a></div>`;

  if (!id) {
    const pets = await api('/api/animais');
    if (!ainda()) return;
    tela.innerHTML = cabecalho('lista') + (pets.length ? `<div class="grade-pets c12">${pets.map(p => `
      <a class="cartao cartao-pet" href="#/pet/${p.id}">${p.fotoUrl ? `<img src="${p.fotoUrl}" alt="">` : `<span class="sem-foto">${ico.pata}</span>`}
        <div class="topo-item" style="display:flex;justify-content:space-between;gap:6px;align-items:center"><b>${esc(p.nome)}</b>${p.perdido ? '<span class="selo vermelho">Perdido</span>' : '<span class="selo verde">Em casa</span>'}</div>
        <span class="suave pequeno">${esc([p.raca || ESPECIE[p.especie], p.idade].filter(Boolean).join(' · '))}</span></a>`).join('')}</div>`
      : `<section class="cartao vazio c12"><span style="width:40px;color:var(--primaria-texto)">${ico.pata}</span><b style="color:var(--texto)">Nenhum pet cadastrado ainda</b>
          <p>Com a ficha pronta, se o seu pet sumir o alerta sai com foto e descrição em segundos.</p><a class="btn" href="#/pet/novo">Cadastrar meu primeiro pet</a></section>`);
    return;
  }

  if (id === 'novo') {
    tela.innerHTML = cabecalho('novo') + `
      <form class="cartao form c7" id="f-pet" novalidate>${formularioPet()}<button class="btn bloco">Salvar pet</button></form>
      <div class="coluna c5"><p class="nota">Ter o pet cadastrado deixa o alerta pronto: se ele sumir, é só tocar em “Perdi este pet” e a foto e a ficha já vão preenchidas.</p>
        <p class="nota">A ficha é particular: só você vê. Ela só aparece para outras pessoas se você publicar um alerta.</p></div>`;
    ligarFormularioPet($('#f-pet'), async fd => {
      const novo = await api('/api/animais', {method: 'POST', body: fd});
      estado.progresso = null;
      aviso(`${novo.nome} foi cadastrado.`);
      location.hash = '#/pet/' + novo.id;
    });
    return;
  }

  const p = await api('/api/animais/' + Number(id));
  if (!ainda()) return;
  if (args[1] === 'editar') {
    tela.innerHTML = cabecalho('') + `
      <form class="cartao form c7" id="f-pet" novalidate><h2 style="font-size:17px">Editar ${esc(p.nome)}</h2>${formularioPet(p)}
        <div class="linha-botoes"><a class="btn branco" href="#/pet/${p.id}">Cancelar</a><button class="btn">Salvar alterações</button></div></form>`;
    ligarFormularioPet($('#f-pet'), async fd => {
      await api('/api/animais/' + p.id, {method: 'PUT', body: fd});
      aviso('Ficha atualizada.');
      location.hash = '#/pet/' + p.id;
    });
    return;
  }

  tela.innerHTML = cabecalho('lista') + `
    <section class="cartao c6">${p.fotoUrl ? `<img class="foto-grande" src="${p.fotoUrl}" alt="Foto de ${esc(p.nome)}">` : `<div class="foto-grande sem-foto">${ico.pata}</div>`}</section>
    <section class="cartao c6">
      <div class="cab" style="align-items:flex-start;margin-bottom:0"><div><h2 style="font-size:20px">${esc(p.nome)}</h2>
        <p class="suave pequeno">${esc([ESPECIE[p.especie], p.raca].filter(Boolean).join(' · '))} · cadastrado em ${new Date(p.criadoEm).toLocaleDateString('pt-BR')}</p></div>
        ${p.perdido ? '<span class="selo vermelho">Desaparecido · Alerta aberto</span>' : '<span class="selo verde">Em casa</span>'}</div>
      <div class="ficha">
        <div><span>Espécie</span><b>${esc(ESPECIE[p.especie])}</b></div>
        <div><span>Porte</span><b>${p.porte ? PORTE[p.porte] : '–'}</b></div>
        <div><span>Idade</span><b>${esc(p.idade || '–')}</b></div>
        <div><span>Sexo</span><b>${esc(p.sexo || '–')}</b></div>
        <div><span>Cores</span><b>${esc(p.cores || '–')}</b></div>
        <div><span>Microchip</span><b class="mono">${esc(p.microchip || '–')}</b></div>
      </div>
      <h3 style="font-size:14px;margin-bottom:4px">Características e sinais</h3>
      <p class="pequeno">${esc(p.sinais) || '<span class="suave">Sem sinais registrados.</span>'}</p>
      <div class="linha-botoes" style="margin-top:14px">
        ${p.perdido ? `<a class="btn" href="#/buscar/${p.alertaId}">Ver correspondências</a><a class="btn claro" href="#/animal/${p.alertaId}">Ver alerta</a>`
          : `<a class="btn vermelho" href="#/relatar/perdido?pet=${p.id}">${ico.sino} Perdi este pet</a>`}
        <a class="btn branco" href="#/pet/${p.id}/editar">${ico.lapis} Editar</a>
      </div>
      <button class="link pequeno" id="remover-pet" style="margin-top:12px;color:var(--vermelho-texto)">Remover este pet</button>
      <p class="nota" style="margin-top:12px">Esta ficha é particular. Só a foto e os dados do alerta ficam públicos quando você avisa que ele sumiu.</p>
    </section>`;
  const remover = $('#remover-pet');
  remover.onclick = async () => {
    if (!remover.dataset.confirmar) {
      remover.dataset.confirmar = '1';
      remover.textContent = `Toque de novo para remover ${p.nome} de vez`;
      return;
    }
    try {
      await api('/api/animais/' + p.id, {method: 'DELETE'});
      aviso(`${p.nome} foi removido.`);
      location.hash = '#/pet';
    } catch (e) { aviso(e.message); }
  };
};

/* ---------- Meu painel ---------- */
function linkDoAviso(n) {
  if (n.conversaId) return '#/conversas/' + n.conversaId;
  if (n.matchId && n.relatoId) return '#/buscar/' + n.relatoId;
  if (n.relatoId) return '#/animal/' + n.relatoId;
  return null;
}

ROTAS.painel = async (args, params, ainda) => {
  const u = estado.usuario;
  const tela = moldura({secao: 'painel', titulo: 'Meu painel', subtitulo: u.nome,
    acao: u.moderador ? `<a class="btn pilula claro" href="#/admin">${icoPeq(ico.escudo)} Moderação</a>` : '', largo: true});
  tela.innerHTML = `
    <div class="titulo-tela c12"><div><h1>Meu painel e notificações</h1><p>Gerencie seus animais, acompanhe ocorrências e responda alertas da vizinhança.</p></div><a class="btn mini" href="#/pet/novo">+ Novo animal</a></div>
    <div class="coluna c7">
      <section class="cartao"><div class="cab"><h2>Meus animais cadastrados</h2><a href="#/pet">Ver todos</a></div><div class="lista grade" id="meus-pets"><p class="carregando">Carregando…</p></div></section>
      <section class="cartao"><div class="cab"><h2>Minhas ocorrências</h2><a href="#/relatar">Nova</a></div><div class="lista" id="ocorrencias"><p class="carregando">Carregando…</p></div></section>
    </div>
    <div class="coluna c5">
      <section class="cartao"><div class="cab"><h2>Notificações recentes</h2><button class="link pequeno" id="ler-todas">Marcar como lidas</button></div><div class="lista" id="avisos"><p class="carregando">Carregando…</p></div></section>
      <section class="cartao"><div class="cab"><h2>Mensagens diretas</h2><a href="#/conversas">Abrir</a></div><div class="lista" id="conversas-resumo"><p class="carregando">Carregando…</p></div></section>
      <a class="cartao" href="#/conquistas" style="color:inherit;text-decoration:none;display:flex;gap:12px;align-items:center">
        <span class="logo">${ico.trofeu}</span><div style="flex:1"><b>Níveis e conquistas</b><p class="suave pequeno" id="resumo-xp">Carregando…</p></div><span class="suave">›</span></a>
      <section class="cartao"><div class="cab"><h2>Aparência</h2><span class="suave pequeno">10 opções de cores</span></div>${botoesTema('grandes')}</section>
      <form class="cartao form" id="f-perfil"><div class="cab" style="margin:0"><h2>Meus dados</h2><span class="suave pequeno">${esc(u.email)}</span></div>
        <div class="foto-perfil"><span class="avatar grande">${rostoDe(u.nome, u.fotoUrl)}</span>
          <div class="acoes-foto"><label class="btn mini branco" tabindex="0">${u.fotoUrl ? 'Trocar foto' : 'Adicionar foto'}<input type="file" id="arquivo-avatar" accept="image/jpeg,image/png" hidden></label>
            ${u.fotoUrl ? '<button type="button" class="link pequeno" id="remover-avatar">Remover foto</button>' : ''}
            <small class="suave pequeno">JPG ou PNG. Aparece no ranking e nas conversas.</small></div></div>
        <div class="duas-colunas"><label class="campo"><span>Nome</span><input name="nome" maxlength="80" value="${esc(u.nome)}" required></label>
        <label class="campo"><span>Bairro</span><input name="bairro" maxlength="80" value="${esc(u.bairro || '')}" placeholder="Usado no ranking"></label></div>
        <button class="btn mini branco">Salvar dados</button></form>
      <details class="cartao" id="cartao-senha"><summary><b>${u.temSenha ? 'Trocar senha' : 'Criar senha'}</b><span class="suave pequeno">${u.temSenha ? 'Você entra com e-mail e senha' : 'Sua conta ainda não tem senha'}</span></summary>
        <form class="form" id="f-senha" novalidate style="margin-top:12px">
          ${u.temSenha ? campoSenha('atual', 'Senha atual', 'current-password') : ''}
          ${campoSenha('senha', 'Senha nova', 'new-password')}
          ${campoSenha('confirmar', 'Repita a senha nova', 'new-password')}
          <p class="suave pequeno">Pelo menos 8 caracteres, com letras e números.</p>
          <button class="btn mini branco">Salvar senha</button>
          <p class="erro" id="erro-senha" role="alert"></p></form></details>
      <button class="btn branco" id="sair">${ico.sair} Sair da conta</button>
    </div>`;
  ligarTemas(tela);
  $('#sair').onclick = async () => {
    try { await api('/api/auth/sair', {method: 'POST'}); } catch (e) { }
    estado.usuario = null;
    estado.progresso = null;
    aviso('Você saiu da conta.');
    location.hash = '#/inicio';
  };
  ligarVerSenha($('#f-senha'));
  if (!u.temSenha) $('#cartao-senha').open = true;
  $('#f-senha').onsubmit = async e => {
    e.preventDefault();
    const d = Object.fromEntries(new FormData(e.target));
    const erroSenha = t => { $('#erro-senha').textContent = t; };
    erroSenha('');
    const problema = problemaSenha(d.senha, d.confirmar);
    if (problema) { erroSenha(problema); return; }
    try {
      estado.usuario = await api('/api/usuarios/eu/senha', json('PUT', {senhaAtual: d.atual || null, novaSenha: d.senha}));
      aviso('Senha salva.');
      rotear();
    } catch (err) { erroSenha(err.message); }
  };
  const arquivoAvatar = $('#arquivo-avatar');
  arquivoAvatar.closest('label').onkeydown = e => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); arquivoAvatar.click(); } };
  arquivoAvatar.onchange = async () => {
    const arquivo = arquivoAvatar.files[0];
    if (!arquivo) return;
    const fd = new FormData();
    fd.append('foto', arquivo);
    aviso('Enviando foto…');
    try {
      estado.usuario = await api('/api/usuarios/eu/foto', {method: 'POST', body: fd});
      aviso('Foto de perfil atualizada.');
      rotear();
    } catch (err) { aviso(err.message); arquivoAvatar.value = ''; }
  };
  const removerAvatar = $('#remover-avatar');
  if (removerAvatar) removerAvatar.onclick = async () => {
    try {
      estado.usuario = await api('/api/usuarios/eu/foto', {method: 'DELETE'});
      aviso('Foto removida.');
      rotear();
    } catch (err) { aviso(err.message); }
  };
  $('#f-perfil').onsubmit = async e => {
    e.preventDefault();
    const d = Object.fromEntries(new FormData(e.target));
    try {
      estado.usuario = await api('/api/usuarios/eu', json('PUT', {nome: d.nome, bairro: d.bairro}));
      aviso('Dados salvos.');
      rotear();
    } catch (err) { aviso(err.message); }
  };

  const carregarAvisos = async () => {
    const lista = await api('/api/notificacoes');
    preencher('#avisos', lista.length ? lista.slice(0, 6).map(n => {
      const link = linkDoAviso(n);
      return `<div class="aviso-item ${n.matchId ? 'match' : ''} ${n.lida ? 'lido' : ''}">
        <b>${n.conversaId ? ico.mensagem + ' Mensagem' : n.matchId ? ico.faisca + ' Possível correspondência' : ico.sino + ' Aviso'}${n.lida ? '' : '<span class="ponto" title="Não lida"></span>'}</b>
        <span>${esc(n.mensagem)}</span>
        <span class="suave">${haQuanto(n.enviadaEm)}</span>
        ${link ? `<a href="${link}">${n.conversaId ? 'Abrir conversa' : n.matchId ? 'Comparar fotos agora' : 'Ver registro'}</a>` : ''}
      </div>`;
    }).join('') : `<p class="suave pequeno">Nenhum aviso ainda. Quando surgir um animal parecido com o seu, ele aparece aqui e no seu e-mail.</p>`);
  };
  carregarAvisos().catch(e => preencher('#avisos', `<p class="erro">${esc(e.message)}</p>`));
  $('#ler-todas').onclick = async () => {
    await api('/api/notificacoes/lidas', {method: 'POST'}).catch(() => {});
    await carregarAvisos().catch(() => {});
    atualizarContadores();
  };

  progresso().then(p => { escrever('#resumo-xp', `Nível ${p.nivel.nivel} · ${p.nivel.titulo} · ${num(p.nivel.xp)} XP`); }).catch(() => {});

  api('/api/conversas').then(lista => {
    preencher('#conversas-resumo', lista.length ? lista.slice(0, 3).map(itemConversa).join('')
      : `<p class="suave pequeno">Quando um tutor confirmar que um animal que você registrou pode ser o pet dele, vocês conversam por aqui, sem expor telefone ou e-mail.</p>`);
  }).catch(() => {});

  api('/api/animais').then(pets => {
    preencher('#meus-pets', pets.length ? pets.slice(0, 4).map(p => `
      <div class="item">${p.fotoUrl ? `<img src="${p.fotoUrl}" alt="">` : `<span class="sem-foto">${ico.pata}</span>`}
        <div><div class="topo-item"><b>${esc(p.nome)}</b>${p.perdido ? '<span class="selo vermelho">Perdido</span>' : ''}</div>
          <p class="meta">${esc([p.raca || ESPECIE[p.especie], p.idade].filter(Boolean).join(' · '))}</p><a href="#/pet/${p.id}">Ver perfil</a></div></div>`).join('')
      : `<p class="suave pequeno">Cadastre seus pets para avisar mais rápido se um deles sumir.</p>`);
  }).catch(() => {});

  const relatos = await api('/api/relatos/meus');
  if (!ainda()) return;
  $('#ocorrencias').innerHTML = relatos.length ? relatos.slice(0, 8).map(r => {
    const c = classe(r);
    const titulo = {perdido: 'Desaparecimento', encontrado: 'Animal encontrado', avistado: 'Avistamento'}[c];
    const estadoR = r.status === 'ATIVO' ? '<span class="selo ambar">Aberta</span>' : r.status === 'REMOVIDO' ? '<span class="selo vermelho-claro">Removida</span>' : '<span class="selo verde">Resolvida</span>';
    return `<div class="ocorrencia">
      <div class="topo-item"><b>${titulo}${r.nomePet ? ': ' + esc(r.nomePet) : ''}</b>${estadoR}</div>
      <span class="meta">${idPublico(r.id)} · ${esc(resumoRelato(r))} · ${haQuanto(r.vistoEm)}${c === 'perdido' ? ` · Raio: ${km(r.raioKm)} km` : ''}</span>
      ${r.status === 'ATIVO' ? `<div class="linha-botoes"><a class="btn mini" href="#/buscar/${r.id}">Ver correspondências</a><a class="btn mini claro" href="#/animal/${r.id}">${c === 'perdido' ? 'Marcar encontrado' : 'Abrir'}</a></div>` : ''}
    </div>`;
  }).join('') : `<p class="suave pequeno">Você ainda não registrou nada.</p><a class="btn mini" href="#/relatar">Fazer um relato</a>`;
};

/* ---------- Mensagens ---------- */
function itemConversa(c) {
  return `<a class="conversa-item" href="#/conversas/${c.id}">
    ${c.fotoUrl ? `<img src="${c.fotoUrl}" alt="">` : `<span class="sem-foto">${ico.pata}</span>`}
    <div style="min-width:0"><span class="avatar mini">${rostoDe(c.outroNome, c.outroFotoUrl)}</span><b>${esc(c.outroNome)}</b> <span class="suave pequeno">· ${c.souTutor ? 'encontrou um animal parecido com ' + esc(c.petNome) : 'tutor de ' + esc(c.petNome)}</span>
      <p>${esc(c.ultimaMensagem || 'Conversa aberta. Diga olá!')}</p></div>
    <div style="display:grid;gap:4px;justify-items:end"><span class="suave pequeno">${haQuanto(c.ultimaEm)}</span>${c.naoLidas ? `<span class="contador">${c.naoLidas}</span>` : ''}</div>
  </a>`;
}

ROTAS.conversas = async (args, params, ainda) => {
  const tela = moldura({secao: 'conversas', titulo: 'Mensagens', subtitulo: 'Conversas protegidas entre tutor e quem encontrou', largo: true});
  if (!args[0]) {
    const lista = await api('/api/conversas');
    if (!ainda()) return;
    tela.innerHTML = `<div class="titulo-tela c12"><div><h1>Mensagens diretas</h1><p>Seu telefone e seu e-mail nunca aparecem. Combine o reencontro em local público e movimentado.</p></div></div>
      <section class="cartao c12">${lista.length ? `<div class="lista">${lista.map(itemConversa).join('')}</div>`
        : `<div class="vazio">${ico.mensagem.replace('<svg', '<svg width="36" height="36"')}<b style="color:var(--texto)">Nenhuma conversa ainda</b>
           <p>As conversas abrem quando um tutor responde “É o meu pet” ou “Talvez” a um animal que você registrou, ou quando você responde a um que alguém encontrou.</p></div>`}</section>`;
    return;
  }
  const id = Number(args[0]);
  let detalhe = await api('/api/conversas/' + id);
  if (!ainda()) return;
  const c = detalhe.conversa;
  tela.innerHTML = `
    <section class="cartao chat c8">
      <div class="chat-topo">${c.fotoUrl ? `<img src="${c.fotoUrl}" alt="">` : `<span class="avatar">${esc(iniciais(c.outroNome))}</span>`}
        <div style="flex:1;min-width:0"><span class="avatar mini">${rostoDe(c.outroNome, c.outroFotoUrl)}</span><b>${esc(c.outroNome)}</b><p class="suave pequeno">${c.souTutor ? 'Encontrou um animal parecido com ' + esc(c.petNome) : 'Tutor de ' + esc(c.petNome)}</p></div>
        <a class="btn mini branco" href="#/conversas">${ico.seta}</a></div>
      <div class="mensagens" id="mensagens" aria-live="polite"></div>
      <form class="chat-envio" id="f-mensagem"><textarea name="texto" maxlength="1000" placeholder="Escreva uma mensagem…" aria-label="Mensagem" required></textarea>
        <button class="btn" aria-label="Enviar">${ico.enviar}</button></form>
    </section>
    <div class="coluna c4">
      <section class="cartao"><div class="cab"><h2>Dicas de segurança</h2></div>
        <div class="lista pequeno"><p>Combine o reencontro em local público e movimentado, de dia.</p><p>Peça fotos antigas ou detalhes que só o tutor conhece.</p><p>Nunca pague para ter o animal de volta. Se alguém pedir dinheiro, denuncie.</p></div></section>
      <a class="btn branco" href="#/buscar" id="ver-comparacao">Ver as fotos comparadas</a>
    </div>`;
  api('/api/matches/' + c.matchId).then(m => { const a = $('#ver-comparacao'); if (a) a.href = '#/buscar/' + (c.souTutor ? m.perdido.id : m.encontrado.id); }).catch(() => {});
  let assinatura = '';
  const desenhar = () => {
    const nova = detalhe.mensagens.map(m => m.id).join(',');
    if (nova === assinatura) return;
    assinatura = nova;
    const caixa = $('#mensagens');
    if (!caixa) return;
    caixa.innerHTML = detalhe.mensagens.length ? detalhe.mensagens.map(m => `<div class="bolha ${m.minha ? 'minha' : ''}">${esc(m.texto)}<small>${hora(m.enviadaEm)}</small></div>`).join('')
      : `<p class="suave pequeno" style="text-align:center;margin:auto">Comece a conversa. Diga onde e quando o animal foi visto.</p>`;
    caixa.scrollTop = caixa.scrollHeight;
  };
  desenhar();
  atualizarContadores();
  const relogio = setInterval(async () => {
    if (document.visibilityState !== 'visible') return;
    try { detalhe = await api('/api/conversas/' + id); desenhar(); } catch (e) { }
  }, 4000);
  aoSairDaTela.push(() => clearInterval(relogio));
  const form = $('#f-mensagem');
  form.texto.addEventListener('keydown', e => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); form.requestSubmit(); } });
  form.onsubmit = async e => {
    e.preventDefault();
    const texto = form.texto.value.trim();
    if (!texto) return;
    form.texto.value = '';
    try {
      const m = await api(`/api/conversas/${id}/mensagens`, json('POST', {texto}));
      detalhe.mensagens.push(m);
      desenhar();
    } catch (err) { aviso(err.message); form.texto.value = texto; }
  };
};

/* ---------- Conquistas ---------- */
ROTAS.conquistas = async (args, params, ainda) => {
  const u = estado.usuario;
  const [p, ranking] = await Promise.all([progresso(true), api('/api/conquistas/ranking')]);
  if (!ainda()) return;
  const n = p.nivel;
  const pct = Math.min(100, Math.round(100 * (n.xp - n.inicioNivel) / Math.max(1, n.proximoNivel - n.inicioNivel)));
  const ganhas = p.medalhas.filter(m => m.conquistada).length;
  const tela = moldura({secao: 'conquistas', titulo: 'Níveis e conquistas', subtitulo: `Nível ${n.nivel} · ${num(n.xp)} XP`, logo: ico.trofeu,
    acao: `<span class="selo primaria">${icoPeq(ico.fogo, 12)} Sequência de ${p.sequencia} ${p.sequencia === 1 ? 'dia' : 'dias'}</span>`, largo: true});
  const missoes = [
    {icone: ico.camera, titulo: 'Comparar foto de animal encontrado', desc: 'Ajude a validar possíveis correspondências na sua região.', xp: p.pontos.COMPARACAO, link: '#/buscar', botao: 'Iniciar'},
    {icone: ico.olho, titulo: 'Registrar avistamento', desc: 'Marque um animal visto na rua para atualizar o mapa.', xp: p.pontos.AVISTAMENTO, link: '#/relatar/avistamento', botao: 'Registrar'},
    p.contagens.pets ? {icone: ico.mapa, titulo: 'Apoiar busca ativa', desc: `Confira os alertas perto de ${u.bairro || 'você'} no mapa.`, xp: p.pontos.AVISTAMENTO, link: '#/mapa', botao: 'Ver mapa'}
      : {icone: ico.pata, titulo: 'Cadastrar seu pet', desc: 'Deixe a ficha pronta caso ele um dia suma.', xp: p.pontos.PET, link: '#/pet/novo', botao: 'Cadastrar'},
  ];
  const icones = {olho: ico.olho, coracao: ico.coracao, camera: ico.camera, sino: ico.sino, pata: ico.pata, trofeu: ico.trofeu, escudo: ico.escudo, fogo: ico.fogo};
  tela.innerHTML = `
    <div class="titulo-tela c12"><div><h1>Níveis, experiência e conquistas</h1><p>Ganhe XP ajudando a identificar animais, registrar avistamentos e reunir tutores aos seus pets.</p></div></div>
    <section class="cartao c12" style="display:grid;gap:16px;grid-template-columns:repeat(auto-fit,minmax(280px,1fr));align-items:center">
      <div>
        <div class="nivel"><span class="avatar">${rostoDe(u.nome, u.fotoUrl)}</span>
          <div><span class="selo solido mono">NÍVEL ${n.nivel}</span><h2>${esc(n.titulo)}</h2><p class="suave pequeno">${esc(u.nome)} · Próximo título: ${esc(n.proximoTitulo)} (Nível ${n.nivel + 1})</p></div></div>
        <div class="cab" style="margin:14px 0 0"><span class="pequeno">Experiência atual</span><span class="mono pequeno suave">${num(n.xp)} / ${num(n.proximoNivel)} XP (${pct}%)</span></div>
        <div class="barra"><i style="width:${pct}%"></i></div>
        <p class="pequeno suave">Faltam ${num(n.proximoNivel - n.xp)} XP para alcançar o nível ${n.nivel + 1}.</p>
      </div>
      <div class="tres"><div><b>${p.contagens.reencontros}</b><span>Reencontros</span></div><div><b>${p.contagens.avistamentos}</b><span>Avistamentos</span></div><div><b>${ganhas}/${p.medalhas.length}</b><span>Conquistas</span></div></div>
    </section>
    <section class="cartao c7"><div class="cab"><h2>Missões para ganhar XP</h2><span class="suave pequeno">Atualizadas hoje</span></div>
      <div class="lista">${missoes.map(m => `
        <div class="missao"><span class="icone-missao">${m.icone}</span><div><b>${m.titulo}</b><span class="suave pequeno">${m.desc}</span></div>
          <div style="display:grid;gap:4px;justify-items:end"><span class="mono pequeno suave">+${m.xp} XP</span><a class="btn mini" href="${m.link}">${m.botao}</a></div></div>`).join('')}</div></section>
    <section class="cartao c5"><div class="cab"><h2>Ranking ${ranking.escopo === 'Geral' ? 'geral' : 'de ' + esc(ranking.escopo)}</h2><span class="suave pequeno">${esc(ranking.periodo)}</span></div>
      <div class="ranking">${ranking.itens.map(v => `<div class="${v.eu ? 'eu' : ''}"><span class="pos">${v.posicao}º</span><span class="avatar mini">${rostoDe(v.nome, v.fotoUrl)}</span>
        <span style="flex:1">${esc(v.nome)}${v.eu ? ' (você)' : ''}<small>Nível ${v.nivel} · ${esc(v.titulo)}</small></span><span class="mono">${num(v.xp)} XP</span></div>`).join('')}</div>
      ${u.bairro ? '' : `<p class="nota" style="margin-top:10px">Informe seu bairro no <a href="#/painel">painel</a> para ver o ranking da sua vizinhança.</p>`}
      <p class="suave pequeno" style="margin-top:10px">Pontos nunca liberam nem bloqueiam a busca pelo seu pet.</p></section>
    <section class="cartao c12"><div class="cab"><h2>Conquistas e medalhas</h2><span class="mono pequeno suave">${ganhas} desbloqueada${ganhas === 1 ? '' : 's'}</span></div>
      <div class="medalhas">${p.medalhas.map(m => `<div class="medalha ${m.conquistada ? '' : 'bloqueada'}"><div class="topo-item">${icones[m.icone] || ico.medalha}
          <span class="selo ${m.conquistada ? 'verde' : 'ambar'} mono">${m.conquistada ? 'Conquistado' : `${m.atual} de ${m.meta}`}</span></div>
        <b>${esc(m.nome)}</b><p>${esc(m.descricao)}</p>${!m.conquistada && m.meta > 1 ? `<div class="barra fina azul"><i style="width:${100 * m.atual / m.meta}%"></i></div>` : ''}</div>`).join('')}</div></section>`;
};

/* ---------- Administração e moderação ---------- */
ROTAS.admin = async () => {
  const tela = moldura({secao: 'admin', titulo: 'Administração', subtitulo: 'Moderação da comunidade', logo: ico.escudo, largo: true});
  if (!estado.usuario.moderador) {
    tela.innerHTML = `<section class="cartao vazio c12">${ico.escudo.replace('<svg', '<svg width="36" height="36"')}<b style="color:var(--texto)">Área da moderação</b>
      <p>Só moderadores do PetTrack acessam esta tela. Viu algo errado? Use “Denunciar este registro” na ficha do animal.</p></section>`;
    return;
  }
  tela.innerHTML = `
    <div class="titulo-tela c12"><div><h1>Administração e moderação</h1><p>Monitore usuários, animais, ocorrências e analise denúncias para manter a plataforma segura.</p></div></div>
    <div class="metricas c12">
      <div class="metrica"><span>Usuários (ativos em 30 dias)</span><b id="m-usuarios">–</b></div>
      <div class="metrica"><span>Ocorrências abertas</span><b id="m-abertos">–</b></div>
      <div class="metrica"><span>Reencontros</span><b id="m-reencontros">–</b></div>
      <div class="metrica alerta"><span>Denúncias pendentes</span><b id="m-denuncias">–</b></div>
    </div>
    <section class="cartao c12"><div class="cab"><h2>Fila de denúncias e moderação</h2></div><div class="lista" id="fila"><p class="carregando">Carregando…</p></div></section>
    <section class="cartao c12"><div class="cab"><h2>Organização de ocorrências</h2><span class="suave pequeno">Mais recentes</span></div><div class="rolagem" id="recentes"><p class="carregando">Carregando…</p></div></section>`;

  const carregarResumo = () => api('/api/moderacao/resumo').then(r => {
    escrever('#m-usuarios', `${num(r.usuarios)} (${num(r.usuariosAtivos30d)})`);
    escrever('#m-abertos', num(r.casosAbertos));
    escrever('#m-reencontros', num(r.reencontros));
    escrever('#m-denuncias', num(r.denunciasPendentes));
  }).catch(() => {});
  const carregarFila = async () => {
    const fila = await api('/api/moderacao/denuncias');
    if (!$('#fila')) return;
    $('#fila').innerHTML = fila.length ? fila.map(i => `
      <div class="ocorrencia" data-id="${i.relato.id}">
        <div class="topo-item"><span><span class="selo ambar">Em análise</span> <b>Registro ${idPublico(i.relato.id)}</b> · ${esc(nomeDe(i.relato))}</span>
          <span class="suave pequeno">${i.total} ${i.total === 1 ? 'denúncia' : 'denúncias'} · ${haQuanto(i.primeiraEm)}</span></div>
        <div style="display:grid;grid-template-columns:64px 1fr;gap:12px;align-items:center">
          <a href="#/animal/${i.relato.id}"><img src="${i.relato.fotoUrl}" alt="" style="width:64px;height:64px;border-radius:10px;object-fit:cover"></a>
          <div class="pequeno">${Object.entries(i.motivos).map(([m, q]) => `<span class="selo vermelho-claro" style="margin:0 4px 4px 0">${esc(m)}${q > 1 ? ' ×' + q : ''}</span>`).join('')}
            <p class="suave">Publicado por ${esc(i.responsavel)} · ${esc(resumoRelato(i.relato))}</p>
            ${i.detalhes.map(d => `<p>“${esc(d)}”</p>`).join('')}</div>
        </div>
        <div class="linha-botoes"><button class="btn mini branco" data-acao="manter">Manter registro</button><button class="btn mini vermelho" data-acao="remover">Remover relato</button></div>
      </div>`).join('') : `<p class="suave pequeno">Nenhuma denúncia pendente. A comunidade está em ordem.</p>`;
  };
  const carregarOcorrencias = async () => {
    const lista = await api('/api/moderacao/ocorrencias?limite=20');
    if (!$('#recentes')) return;
    $('#recentes').innerHTML = lista.length ? `<table class="tabela"><thead><tr><th>Animal / Tipo</th><th>Responsável</th><th>Região</th><th>Registrado</th><th>Status</th></tr></thead><tbody>
      ${lista.map(o => `<tr><td><a href="#/animal/${o.relato.id}">${esc(nomeDe(o.relato))}</a> <span class="suave">(${ROTULO[classe(o.relato)]})</span></td>
        <td>${esc(o.responsavel)}</td><td>${esc(o.regiao)}</td><td>${haQuanto(o.relato.vistoEm)}</td><td>${o.relato.status === 'ATIVO' ? '<span class="selo ambar">Aberta</span>' : seloRelato(o.relato)}</td></tr>`).join('')}
      </tbody></table>` : '<p class="suave pequeno">Nenhuma ocorrência registrada.</p>';
  };
  $('#fila').onclick = async e => {
    const b = e.target.closest('[data-acao]');
    if (!b) return;
    const id = b.closest('[data-id]').dataset.id;
    if (b.dataset.acao === 'remover' && !b.dataset.confirmar) {
      b.dataset.confirmar = '1';
      b.textContent = 'Confirmar remoção';
      return;
    }
    b.disabled = true;
    try {
      await api(`/api/moderacao/relatos/${id}/${b.dataset.acao}`, {method: 'POST'});
      aviso(b.dataset.acao === 'manter' ? 'Registro mantido. Denúncias arquivadas.' : 'Relato removido e quem publicou foi avisado.');
      await Promise.all([carregarFila(), carregarResumo(), carregarOcorrencias()]);
    } catch (err) { aviso(err.message); b.disabled = false; }
  };
  carregarResumo();
  await Promise.all([carregarFila(), carregarOcorrencias()]);
};

aplicarTema(guardado.ler('pt.tema', 'floresta'));
rotear();
