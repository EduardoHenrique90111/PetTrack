'use strict';

/* ---------- utilidades ---------- */
const $ = (s, el = document) => el.querySelector(s);
const $$ = (s, el = document) => [...el.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
const maiuscula = s => s ? s.charAt(0).toUpperCase() + s.slice(1) : '';
const num = n => Number(n || 0).toLocaleString('pt-BR');
const km = n => Number(n).toLocaleString('pt-BR', {maximumFractionDigits: 1});
const idPublico = id => '#PT-' + String(id).padStart(4, '0');

function haQuanto(data) {
  const s = (Date.now() - new Date(data).getTime()) / 1000;
  if (isNaN(s)) return '';
  if (s < 60) return 'agora';
  if (s < 3600) return `há ${Math.floor(s / 60)} min`;
  if (s < 86400) return `há ${Math.floor(s / 3600)} h`;
  const d = Math.floor(s / 86400);
  return d === 1 ? 'há 1 dia' : `há ${d} dias`;
}

const guardado = {
  ler(chave, padrao) {
    try { const v = localStorage.getItem(chave); return v == null ? padrao : JSON.parse(v); } catch (e) { return padrao; }
  },
  gravar(chave, valor) {
    try { localStorage.setItem(chave, JSON.stringify(valor)); return true; } catch (e) { return false; }
  }
};

async function api(caminho, opcoes) {
  const r = await fetch(caminho, opcoes);
  let corpo = null;
  try { corpo = await r.json(); } catch (e) { }
  if (!r.ok) throw new Error(corpo?.detail || 'Não foi possível falar com o servidor.');
  return corpo;
}

function aviso(texto) {
  $('.toast')?.remove();
  const t = document.createElement('div');
  t.className = 'toast';
  t.textContent = texto;
  document.body.appendChild(t);
  setTimeout(() => t.remove(), 3200);
}

/* ---------- ícones ---------- */
const I = (d, extra = '') => `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" ${extra}>${d}</svg>`;
const ico = {
  pata: `<svg viewBox="0 0 24 24" fill="currentColor"><ellipse cx="6" cy="9.5" rx="2" ry="2.6"/><ellipse cx="10" cy="5.5" rx="2" ry="2.6"/><ellipse cx="14.5" cy="5.5" rx="2" ry="2.6"/><ellipse cx="18.5" cy="9.5" rx="2" ry="2.6"/><path d="M12 11c-3.2 0-6 3.6-6 6.2 0 1.8 1.4 2.8 3.1 2.8 1.2 0 1.9-.6 2.9-.6s1.7.6 2.9.6c1.7 0 3.1-1 3.1-2.8C18 14.6 15.2 11 12 11z"/></svg>`,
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
};

/* ---------- sessão e dados locais ---------- */
const sessao = () => guardado.ler('pt.sessao', null);
const meusRelatos = () => guardado.ler('pt.meus', []);
const meusPets = () => guardado.ler('pt.pets', []);
const atividades = () => guardado.ler('pt.atividade', []);

function registrarAtividade(tipo) {
  const lista = atividades();
  lista.push({tipo, em: new Date().toISOString()});
  guardado.gravar('pt.atividade', lista.slice(-500));
}
function guardarMeuRelato(id) {
  const lista = meusRelatos().filter(x => x !== id);
  lista.unshift(id);
  guardado.gravar('pt.meus', lista.slice(0, 50));
}
const ehMeu = id => meusRelatos().includes(Number(id));
const iniciais = nome => (nome || '?').trim().split(/\s+/).slice(0, 2).map(p => p[0]).join('').toUpperCase();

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
  if (r.status === 'ENCERRADO') return '<span class="selo">Encerrado</span>';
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

function novoMapa(el, opcoes = {}) {
  const m = L.map(el, {scrollWheelZoom: false, attributionControl: true, ...opcoes}).setView(CENTRO, 12);
  L.tileLayer(TILES, {maxZoom: 19, attribution: '&copy; OpenStreetMap'}).addTo(m);
  mapasAbertos.push(m);
  setTimeout(() => m.invalidateSize(), 60);
  return m;
}
function marcador(r, rotulo) {
  return L.marker([r.latitude, r.longitude], {
    icon: L.divIcon({className: '', iconSize: [0, 0], html: `<span class="marcador ${classe(r)}">${esc(rotulo ?? (r.nomePet || ROTULO[classe(r)]))}</span>`})
  });
}
function enquadrar(mapa, pontos, zoomMax = 15) {
  if (pontos.length === 1) mapa.setView(pontos[0], 14);
  else if (pontos.length) mapa.fitBounds(pontos, {padding: [36, 36], maxZoom: zoomMax});
}

/* ---------- foto ---------- */
function reduzirFoto(arquivo, lado = 900) {
  return new Promise((ok, erro) => {
    const img = new Image();
    img.onload = () => {
      const f = Math.min(1, lado / Math.max(img.width, img.height));
      const c = document.createElement('canvas');
      c.width = Math.round(img.width * f);
      c.height = Math.round(img.height * f);
      c.getContext('2d').drawImage(img, 0, 0, c.width, c.height);
      URL.revokeObjectURL(img.src);
      ok(c.toDataURL('image/jpeg', .85));
    };
    img.onerror = erro;
    img.src = URL.createObjectURL(arquivo);
  });
}
async function dataUrlParaArquivo(dataUrl, nome) {
  const b = await (await fetch(dataUrl)).blob();
  return new File([b], nome, {type: b.type});
}

/* ---------- moldura ---------- */
const NAV = [
  ['inicio', 'Início', ico.inicio],
  ['mapa', 'Mapa', ico.mapa],
  ['buscar', 'Buscar', ico.camera],
  ['relatar', 'Relatar', ico.mais],
  ['painel', 'Painel', ico.painel],
];

function moldura({secao, titulo = 'PetTrack', subtitulo = '', acao = '', logo = ico.pata, largo = false}) {
  const s = sessao();
  const avatar = s ? `<a class="avatar" href="#/${secao === 'painel' ? 'conquistas' : 'painel'}" title="${esc(s.nome)}">${esc(iniciais(s.nome))}</a>`
    : `<a class="btn pilula branco" href="#/entrar">Entrar</a>`;
  $('#raiz').innerHTML = `
    <div class="app">
      <nav class="nav" aria-label="Navegação principal">
        <div class="marca-lateral"><span class="logo">${ico.pata}</span><b>PetTrack</b></div>
        ${NAV.map(([id, rot, svg]) => `<a href="#/${id}" class="${secao === id ? 'ativo' : ''}">${svg}<span>${rot}</span></a>`).join('')}
        <div class="rodape-lateral">Cães e gatos · gratuito para sempre na função principal.</div>
      </nav>
      <header class="topo">
        <span class="logo">${logo}</span>
        <div class="marca"><b>${esc(titulo)}</b>${subtitulo ? `<small>${esc(subtitulo)}</small>` : ''}</div>
        <div class="acao">${acao}${avatar}</div>
      </header>
      <main class="conteudo ${largo ? 'largo' : ''}" id="tela"></main>
    </div>`;
  return $('#tela');
}

/* ---------- rotas ---------- */
const PROTEGIDAS = ['relatar', 'painel', 'pet', 'conquistas', 'admin'];
const ROTAS = {};

async function rotear() {
  mapasAbertos.forEach(m => m.remove());
  mapasAbertos = [];
  const [caminho, busca] = (location.hash.replace(/^#\/?/, '') || 'inicio').split('?');
  const [nome, ...args] = caminho.split('/');
  const params = new URLSearchParams(busca || '');
  if (PROTEGIDAS.includes(nome) && !sessao()) {
    guardado.gravar('pt.depoisDoLogin', location.hash);
    location.hash = '#/entrar';
    return;
  }
  const tela = ROTAS[nome] || ROTAS.inicio;
  window.scrollTo(0, 0);
  try {
    await tela(args, params);
  } catch (e) {
    console.error(e);
    const alvo = $('#tela') || $('#raiz');
    alvo.innerHTML = `<div class="cartao"><p class="erro">${esc(e.message)}</p></div>`;
  }
}
window.addEventListener('hashchange', rotear);

/* ---------- Entrar ---------- */
ROTAS.entrar = async () => {
  let modo = 'entrar';
  let etapa = 'email';
  let email = '';
  const desenhar = () => {
    $('#raiz').innerHTML = `
    <div class="tela-login"><div class="caixa">
      <div class="marca-login" style="justify-content:space-between">
        <div class="marca-login"><span class="logo">${ico.pata}</span><div><b>PetTrack</b><small>Reencontro de pets</small></div></div>
        <a class="btn pilula claro" href="#/inicio">${ico.seta} Início</a>
      </div>
      <div class="cartao form">
        <div class="titulo-tela"><div><h1>${modo === 'entrar' ? 'Entrar na sua conta' : 'Criar sua conta'}</h1>
          <p>Acompanhe alertas, pets e correspondências por foto.</p></div></div>
        <div class="abas">
          <button data-modo="entrar" class="${modo === 'entrar' ? 'ativo' : ''}">Entrar</button>
          <button data-modo="criar" class="${modo === 'criar' ? 'ativo' : ''}">Criar conta</button>
        </div>
        <form id="f-login" class="form">
          ${etapa === 'email' ? `
            ${modo === 'criar' ? `
              <label class="campo"><span>Seu nome</span><input name="nome" required autocomplete="name" placeholder="Como os vizinhos vão te chamar"></label>
              <label class="campo"><span>Bairro</span><input name="bairro" autocomplete="address-level3" placeholder="Ex.: Vila Mariana"></label>` : ''}
            <label class="campo"><span>E-mail</span><input name="email" type="email" required autocomplete="email" placeholder="voce@email.com" value="${esc(email)}"></label>
            <button class="btn bloco">Enviar código por e-mail</button>
            <p class="suave pequeno">Sem senha: a cada acesso mandamos um código de 6 dígitos para o seu e-mail.</p>`
          : `
            <label class="campo"><span class="rotulo">Código enviado para ${esc(email)} <a href="#" id="trocar">Trocar e-mail</a></span>
              <input name="codigo" inputmode="numeric" pattern="[0-9]{6}" maxlength="6" required placeholder="000000" autocomplete="one-time-code" class="mono" style="letter-spacing:.4em;font-size:18px;text-align:center"></label>
            <button class="btn bloco">Entrar no PetTrack</button>
            <p class="nota demo"><b>Prévia:</b> o envio do código por e-mail ainda não existe no servidor. Nesta versão qualquer código de 6 dígitos entra e a conta fica salva só neste aparelho.</p>`}
          <p class="erro" id="erro-login"></p>
        </form>
      </div>
      <p class="suave pequeno" style="text-align:center" id="contador-login"></p>
    </div></div>`;
    $$('.abas button').forEach(b => b.onclick = () => { modo = b.dataset.modo; etapa = 'email'; desenhar(); });
    const trocar = $('#trocar');
    if (trocar) trocar.onclick = e => { e.preventDefault(); etapa = 'email'; desenhar(); };
    $('#f-login').onsubmit = e => {
      e.preventDefault();
      const d = Object.fromEntries(new FormData(e.target));
      if (etapa === 'email') {
        email = d.email.trim().toLowerCase();
        const anterior = guardado.ler('pt.conta', {});
        guardado.gravar('pt.conta', {
          nome: d.nome || (anterior.email === email ? anterior.nome : '') || email.split('@')[0],
          bairro: d.bairro || (anterior.email === email ? anterior.bairro : '') || '',
          email
        });
        etapa = 'codigo';
        desenhar();
        $('[name=codigo]').focus();
        return;
      }
      if (!/^\d{6}$/.test(d.codigo)) { $('#erro-login').textContent = 'Digite os 6 números do código.'; return; }
      guardado.gravar('pt.sessao', guardado.ler('pt.conta', {email}));
      const destino = guardado.ler('pt.depoisDoLogin', '#/inicio');
      guardado.gravar('pt.depoisDoLogin', null);
      location.hash = destino || '#/inicio';
    };
    api('/api/estatisticas').then(e => {
      if (e.reencontros) $('#contador-login').textContent = `${num(e.reencontros)} ${e.reencontros === 1 ? 'reencontro realizado' : 'reencontros realizados'} com ajuda da comunidade PetTrack.`;
    }).catch(() => {});
  };
  desenhar();
};

/* ---------- Início ---------- */
ROTAS.inicio = async () => {
  const s = sessao();
  const tela = moldura({secao: 'inicio', subtitulo: s?.bairro || 'Sua região', largo: true});
  tela.innerHTML = `
    <section class="cartao hero c7">
      <span class="selo verde">${ico.pata.replace('<svg', '<svg width="12" height="12"')} Comunidade ativa</span>
      <h1>Ajude pets perdidos<br>a voltar para casa</h1>
      <p>Reconhecimento por fotos e alertas no mapa em tempo real para reunir tutores e animais.</p>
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
      <div class="legenda"><span><i style="background:var(--vermelho)"></i>Perdido</span><span><i style="background:var(--verde)"></i>Encontrado</span><span><i style="background:var(--azul)"></i>Avistado</span></div>
    </section>
    <section class="c12">
      <div class="cab"><h2>Últimos registros</h2><a href="#/mapa">Ver perfis</a></div>
      <div class="lista grade" id="ultimos"><p class="carregando">Carregando…</p></div>
    </section>`;

  const mapa = novoMapa('mapa-inicio', {dragging: false, zoomControl: false, doubleClickZoom: false, touchZoom: false});
  api('/api/estatisticas').then(e => {
    $('#n-reencontros').textContent = num(e.reencontros);
    $('#n-alertas').textContent = num(e.alertasUltimas24h);
  }).catch(() => {});
  const relatos = await api('/api/relatos');
  relatos.slice(0, 30).forEach(r => marcador(r).addTo(mapa).on('click', () => location.hash = '#/animal/' + r.id));
  enquadrar(mapa, relatos.slice(0, 30).map(r => [r.latitude, r.longitude]));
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

/* ---------- Mapa de alertas ---------- */
ROTAS.mapa = async (args, params) => {
  const tela = moldura({secao: 'mapa', titulo: 'Mapa de alertas', acao: `<a class="btn pilula" href="#/relatar">+ Marcar</a>`, largo: true});
  tela.innerHTML = `
    <section class="cartao form c12" style="gap:8px">
      <label class="campo" style="position:relative"><input id="filtro-texto" placeholder="Buscar por nome, cor ou detalhe…" style="padding-left:36px">
        <span style="position:absolute;left:12px;top:10px;width:16px;color:var(--suave)">${ico.lupa}</span></label>
      <div class="duas-colunas">
        <select id="filtro-situacao"><option value="">Todas situações</option><option value="perdido">Perdidos</option><option value="encontrado">Encontrados</option><option value="avistado">Avistados</option></select>
        <select id="filtro-especie"><option value="">Todas espécies</option><option value="CACHORRO">Cachorros</option><option value="GATO">Gatos</option></select>
      </div>
    </section>
    <section class="cartao c8">
      <div class="mapa grande" id="mapa-alertas"></div>
      <div class="rodape-mapa"><span>Toque em um marcador</span><span class="mono" id="visiveis"></span></div>
    </section>
    <div class="coluna c4" id="selecionado"></div>`;

  const mapa = novoMapa('mapa-alertas');
  const relatos = await api('/api/relatos');
  const camada = L.layerGroup().addTo(mapa);
  let primeiraVez = true;

  const mostrar = r => {
    $('#selecionado').innerHTML = cartaoSelecionado(r);
    if (matchMedia('(max-width: 959px)').matches && !primeiraVez) $('#selecionado').scrollIntoView({behavior: 'smooth', block: 'nearest'});
  };
  const filtrar = () => {
    const texto = $('#filtro-texto').value.trim().toLowerCase();
    const sit = $('#filtro-situacao').value;
    const esp = $('#filtro-especie').value;
    const visiveis = relatos.filter(r =>
      (!sit || classe(r) === sit) && (!esp || r.especie === esp) &&
      (!texto || [r.nomePet, r.descricao, ...(r.cores || []), r.padrao].join(' ').toLowerCase().includes(texto)));
    camada.clearLayers();
    visiveis.forEach(r => {
      marcador(r).addTo(camada).on('click', () => mostrar(r));
      if (r.localAproximado && classe(r) === 'perdido') {
        L.circle([r.latitude, r.longitude], {radius: 350, color: '#c62828', weight: 1, dashArray: '3 4', fillOpacity: .06}).addTo(camada);
      }
    });
    $('#visiveis').textContent = `${visiveis.length} visíve${visiveis.length === 1 ? 'l' : 'is'}`;
    if (primeiraVez) {
      enquadrar(mapa, visiveis.map(r => [r.latitude, r.longitude]));
      const foco = relatos.find(r => String(r.id) === params.get('foco')) || visiveis[0];
      if (foco) mostrar(foco);
      else $('#selecionado').innerHTML = `<div class="cartao vazio">Nenhum alerta aberto no mapa.</div>`;
      primeiraVez = false;
    }
  };
  ['input', 'change'].forEach(ev => ['#filtro-texto', '#filtro-situacao', '#filtro-especie'].forEach(s => $(s).addEventListener(ev, filtrar)));
  filtrar();
};

function cartaoSelecionado(r) {
  const c = classe(r);
  return `<section class="cartao">
    <div class="cab" style="margin-bottom:10px"><span>${seloRelato(r).replace('Desaparecido', 'Perdido · Aberto')}</span><span class="suave pequeno">${maiuscula(haQuanto(r.vistoEm))}</span></div>
    <div class="analisada">
      <img src="${r.fotoUrl}" alt="Foto de ${esc(nomeDe(r))}">
      <div><b>${esc(nomeDe(r))}</b>
        <p class="suave pequeno">${esc(resumoRelato(r))}${c === 'perdido' ? ` · Raio: ${km(r.raioKm)} km` : ''}</p>
        ${r.localAproximado ? `<p class="suave pequeno">Local aproximado (≈ 500 m) para proteger o tutor</p>` : ''}
      </div>
    </div>
    ${r.descricao ? `<p class="pequeno" style="margin-top:10px">${esc(r.descricao)}</p>` : ''}
    <div class="linha-botoes" style="margin-top:12px">
      <a class="btn mini" href="#/buscar/${r.id}">Comparar fotos</a>
      <a class="btn mini claro" href="#/animal/${r.id}">Ver perfil</a>
    </div>
  </section>`;
}

/* ---------- Reconhecimento por foto ---------- */
ROTAS.buscar = async (args) => {
  const tela = moldura({secao: 'buscar', titulo: 'Reconhecimento', acao: `<a class="btn pilula claro" href="#/relatar/encontrado">Nova foto</a>`, largo: true});
  let id = args[0] ? Number(args[0]) : meusRelatos()[0];
  if (!id) {
    tela.innerHTML = `
      <section class="cartao c12 vazio">
        <span style="width:40px;color:var(--verde)">${ico.camera}</span>
        <b style="color:var(--texto);font-size:15px">Envie uma foto e o PetTrack procura animais parecidos</b>
        <p>Comparamos cor, pelagem, porte e aparência num raio de distância. Nada é publicado sem você confirmar.</p>
        <div class="linha-botoes"><a class="btn" href="#/relatar/encontrado">Encontrei um animal</a><a class="btn azul" href="#/relatar/perdido">Perdi meu pet</a></div>
      </section>
      <section class="c12"><div class="cab"><h2>Ou compare um registro aberto</h2></div><div class="lista grade" id="abertos"><p class="carregando">Carregando…</p></div></section>`;
    const relatos = await api('/api/relatos');
    $('#abertos').innerHTML = relatos.slice(0, 8).map(r => itemRelato({...r})).join('').replaceAll(/href="#\/(animal|mapa\?foco=)(\d+)"/g, 'href="#/buscar/$2"')
      || '<p class="suave">Ainda não há registros.</p>';
    return;
  }

  const [relato, matches] = await Promise.all([api('/api/relatos/' + id), api(`/api/relatos/${id}/matches`)]);
  registrarAtividade('comparacao');
  const meu = ehMeu(id);
  const souTutor = meu && relato.tipo === 'PERDIDO';
  let filtro = '';

  tela.innerHTML = `
    <div class="coluna c4">
      <section class="cartao">
        <div class="analisada">
          <img src="${relato.fotoUrl}" alt="Foto analisada">
          <div><b>${meu ? 'Sua foto analisada' : 'Foto analisada'}</b>
            <p class="suave pequeno">${esc(resumoRelato(relato))}${relato.padrao ? ', pelagem ' + esc(relato.padrao) : ''}</p>
            <p class="pequeno" style="margin-top:4px">${seloRelato(relato)} <span class="suave">${idPublico(relato.id)}</span></p>
          </div>
        </div>
      </section>
      <p class="nota">Semelhança não confirma que é o mesmo animal. Compare as fotos com calma: só o tutor confirma.</p>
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
    $('#lista-matches').innerHTML = lista.length ? lista.map(m => cartaoMatch(m, relato, souTutor)).join('')
      : `<div class="cartao vazio">Nenhum animal parecido por perto ainda.<br>Avisamos você assim que surgir um.</div>`;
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
      const m = await api(`/api/matches/${b.dataset.match}/resposta`, {
        method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({resposta: b.dataset.resposta})
      });
      matches[matches.findIndex(x => x.id === m.id)] = m;
      if (m.status === 'CONFIRMADO') { registrarAtividade('confirmacao'); aviso('Que notícia boa! Avisamos quem encontrou.'); }
      else if (m.status === 'TALVEZ') aviso('Avisamos quem encontrou que você quer conferir.');
      else aviso('Certo, não mostraremos mais este animal.');
      desenhar();
    } catch (err) { aviso(err.message); b.disabled = false; }
  });
  desenhar();
};

function cartaoMatch(m, base, souTutor) {
  const outro = m.perdido.id === base.id ? m.encontrado : m.perdido;
  const estado = {
    CONFIRMADO: '<span class="selo verde">Confirmado pelo tutor</span>',
    DESCARTADO: '<span class="selo">Descartado</span>',
    TALVEZ: '<span class="selo ambar">Tutor vai conferir</span>',
    NOTIFICADO: '<span class="selo">Tutor avisado</span>',
  }[m.status] || '';
  const responder = souTutor && !['CONFIRMADO', 'DESCARTADO'].includes(m.status);
  return `<section class="cartao">
    <div class="cab" style="margin-bottom:2px"><h2 style="font-size:15px">${esc(nomeDe(outro))}${outro.cores?.length ? ' · ' + esc(maiuscula(outro.cores[0])) : ''}</h2>${seloNivel(m)}</div>
    <p class="suave pequeno">${ROTULO[classe(outro)]} · cerca de ${km(m.distanciaKm)} km</p>
    <div class="par">
      <figure><img src="${base.fotoUrl}" alt="Foto enviada"><figcaption>Enviada</figcaption></figure>
      <figure><img src="${outro.fotoUrl}" alt="Foto do outro registro" loading="lazy"><figcaption>${outro.tipo === 'PERDIDO' ? 'Cadastro' : ROTULO[classe(outro)]}</figcaption></figure>
    </div>
    <p class="suave pequeno">${esc(resumoRelato(outro))} · ${haQuanto(outro.vistoEm)} ${estado}</p>
    ${responder ? `<div class="resposta">
        <button class="btn mini" data-match="${m.id}" data-resposta="E_MEU">É o meu pet</button>
        <button class="btn mini claro" data-match="${m.id}" data-resposta="TALVEZ">Talvez</button>
        <button class="btn mini branco" data-match="${m.id}" data-resposta="NAO_E">Não é</button>
      </div>
      <a class="pequeno" href="#/animal/${outro.id}" style="display:block;margin-top:8px">Ver detalhes</a>`
    : `<div class="linha-botoes" style="margin-top:8px"><a class="btn mini claro" href="#/animal/${outro.id}">Ver detalhes</a>
        <a class="btn mini" href="#/buscar/${outro.id}">Comparar a partir dele</a></div>`}
  </section>`;
}

/* ---------- Registrar relato ---------- */
ROTAS.relatar = async (args, params) => {
  const tipoInicial = ['perdido', 'encontrado', 'avistamento'].includes(args[0]) ? args[0] : 'perdido';
  const tela = moldura({secao: 'relatar', titulo: 'Registrar relato', largo: true});
  const pets = meusPets();
  const petInicial = pets.find(p => p.id === params.get('pet'));
  const agora = new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  let tipo = tipoInicial;
  let fotoArquivo = null;
  let ponto = null;

  tela.innerHTML = `
    <div class="abas c12" id="abas-tipo">
      <a href="#/relatar/perdido" data-t="perdido">Perdido</a>
      <a href="#/relatar/encontrado" data-t="encontrado">Encontrado</a>
      <a href="#/relatar/avistamento" data-t="avistamento">Avistamento</a>
    </div>
    <form class="cartao form c7" id="f-relato" novalidate>
      <h2 style="font-size:17px" id="titulo-relato"></h2>
      <label class="campo so-perdido"><span>Animal cadastrado</span>
        <select id="pet-cadastrado"><option value="">Outro animal (preencher agora)</option>${pets.map(p => `<option value="${esc(p.id)}">${esc(p.nome)} (${esc(p.raca || ESPECIE[p.especie])})</option>`).join('')}</select></label>
      <label class="foto-envio" id="area-foto">
        ${ico.camera}<b>Adicionar foto</b><span>Toque para tirar ou escolher. Removemos a localização gravada antes de publicar.</span>
        <input type="file" accept="image/*" capture="environment" id="foto">
      </label>
      <label class="campo so-perdido"><span>Nome do pet</span><input name="nomePet" maxlength="60"></label>
      <div class="duas-colunas">
        <label class="campo"><span>Espécie</span><select name="especie"><option value="CACHORRO">Cachorro</option><option value="GATO">Gato</option></select></label>
        <label class="campo"><span>Porte</span><select name="porte"><option value="">Não sei</option><option value="PEQUENO">Pequeno</option><option value="MEDIO">Médio</option><option value="GRANDE">Grande</option></select></label>
      </div>
      <label class="campo so-encontrado"><span>Onde ele está agora</span>
        <select name="situacao"><option value="ESTOU_COM_ELE">Está comigo</option><option value="EM_ABRIGO">Está num abrigo ou clínica</option></select></label>
      <label class="campo"><span>Data e horário</span><input type="datetime-local" name="vistoEm" value="${agora}" max="${agora}"></label>
      <div class="campo"><span class="rotulo"><span id="rotulo-local">Último local visto</span><a href="#" id="usar-local">Usar minha localização</a></span>
        <div class="mapa form" id="mapa-relato"></div>
        <span class="suave pequeno" id="dica-local">Toque no mapa para marcar o ponto.</span></div>
      <label class="campo so-perdido"><span>Área de busca (<b id="raio-valor">10 km</b>)</span><input type="range" name="raioKm" min="2" max="30" value="10"></label>
      <label class="campo"><span>Descrição</span><textarea name="descricao" maxlength="1000" placeholder="Coleira, cicatriz, comportamento…"></textarea></label>
      <p class="erro" id="erro-relato"></p>
      <button class="btn bloco" id="publicar">Publicar alerta</button>
    </form>
    <div class="coluna c5">
      <section class="cartao">
        <div class="cab"><h2>Como funciona</h2></div>
        <div class="lista pequeno">
          <p><b>1. Uma foto basta.</b> Identificamos cor, porte e padrão da pelagem.</p>
          <p><b>2. Onde foi visto.</b> O ponto exato do tutor nunca aparece: no mapa público ele vira uma área de cerca de 500 m.</p>
          <p><b>3. Aviso automático.</b> Quando surge um animal parecido no raio, o tutor recebe um aviso no e-mail da conta.</p>
        </div>
      </section>
      <p class="nota">Publicando como <b>${esc(sessao().email)}</b>. Seu e-mail não aparece para ninguém.</p>
    </div>`;

  const form = $('#f-relato');
  const mapa = novoMapa('mapa-relato');
  let pino = null;
  let circulo = null;
  const desenharPonto = centralizar => {
    if (!ponto) return;
    const r = {tipo: tipo === 'perdido' ? 'PERDIDO' : 'ENCONTRADO', situacao: tipo === 'avistamento' ? 'VI_PASSANDO' : null, latitude: ponto[0], longitude: ponto[1]};
    pino?.remove();
    circulo?.remove();
    circulo = null;
    pino = marcador(r, 'Aqui').addTo(mapa);
    if (tipo === 'perdido') circulo = L.circle(ponto, {radius: form.raioKm.value * 1000, color: '#0b5d3b', weight: 1, fillOpacity: .06}).addTo(mapa);
    if (centralizar) circulo ? mapa.fitBounds(circulo.getBounds()) : mapa.setView(ponto, 15);
  };
  const marcar = (lat, lon, dica) => {
    ponto = [lat, lon];
    $('#dica-local').textContent = dica;
    desenharPonto(true);
  };
  mapa.on('click', e => marcar(e.latlng.lat, e.latlng.lng, 'Ponto marcado no mapa.'));

  const aplicarTipo = () => {
    $$('#abas-tipo a').forEach(a => a.classList.toggle('ativo', a.dataset.t === tipo));
    $('#abas-tipo .ativo')?.classList.toggle('perdido', tipo === 'perdido');
    $$('.so-perdido', form).forEach(e => e.classList.toggle('oculto', tipo !== 'perdido'));
    $$('.so-encontrado', form).forEach(e => e.classList.toggle('oculto', tipo !== 'encontrado'));
    $('#titulo-relato').textContent = {perdido: 'Informar desaparecimento', encontrado: 'Informar animal encontrado', avistamento: 'Informar avistamento'}[tipo];
    $('#rotulo-local').textContent = tipo === 'perdido' ? 'Último local visto' : 'Onde você viu o animal';
    $('#publicar').textContent = tipo === 'perdido' ? 'Publicar alerta' : tipo === 'encontrado' ? 'Publicar e procurar o tutor' : 'Registrar avistamento';
    desenharPonto(false);
  };

  const mostrarFoto = src => {
    const area = $('#area-foto');
    $('img', area)?.remove();
    const img = document.createElement('img');
    img.src = src;
    img.alt = 'Foto escolhida';
    area.prepend(img);
  };
  $('#foto').addEventListener('change', async () => {
    const f = $('#foto').files[0];
    if (!f) return;
    fotoArquivo = f;
    mostrarFoto(URL.createObjectURL(f));
    const fd = new FormData();
    fd.append('foto', f);
    try {
      const d = await api('/api/relatos/metadados-foto', {method: 'POST', body: fd});
      if (d.latitude != null && d.longitude != null) marcar(d.latitude, d.longitude, 'Local lido do GPS da foto. Ajuste no mapa se precisar.');
      if (d.tiradaEm) {
        const t = new Date(d.tiradaEm);
        form.vistoEm.value = new Date(t.getTime() - t.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
      }
    } catch (e) { }
  });

  const usarPet = async p => {
    if (!p) return;
    form.nomePet.value = p.nome || '';
    form.especie.value = p.especie || 'CACHORRO';
    form.porte.value = p.porte || '';
    form.descricao.value = [p.cores && `Cores: ${p.cores}`, p.sinais].filter(Boolean).join('. ');
    if (p.foto) {
      fotoArquivo = await dataUrlParaArquivo(p.foto, 'pet.jpg');
      mostrarFoto(p.foto);
    }
  };
  $('#pet-cadastrado').addEventListener('change', e => usarPet(pets.find(p => p.id === e.target.value)));
  if (petInicial) { $('#pet-cadastrado').value = petInicial.id; usarPet(petInicial); }

  form.raioKm.addEventListener('input', () => { $('#raio-valor').textContent = form.raioKm.value + ' km'; desenharPonto(false); });
  form.raioKm.addEventListener('change', () => desenharPonto(true));
  $('#usar-local').onclick = e => {
    e.preventDefault();
    if (!navigator.geolocation) { $('#dica-local').textContent = 'Seu navegador não informa a localização. Marque no mapa.'; return; }
    navigator.geolocation.getCurrentPosition(
      p => marcar(p.coords.latitude, p.coords.longitude, 'Usando a localização do seu aparelho.'),
      () => $('#dica-local').textContent = 'Não foi possível obter sua localização. Marque o ponto no mapa.');
  };

  form.onsubmit = async e => {
    e.preventDefault();
    const erro = $('#erro-relato');
    erro.textContent = '';
    if (!fotoArquivo) { erro.textContent = 'Adicione uma foto do animal.'; return; }
    if (!ponto) { erro.textContent = 'Marque no mapa onde o animal foi visto.'; return; }
    const fd = new FormData();
    fd.append('tipo', tipo === 'perdido' ? 'PERDIDO' : 'ENCONTRADO');
    fd.append('foto', fotoArquivo);
    fd.append('latitude', ponto[0].toFixed(6));
    fd.append('longitude', ponto[1].toFixed(6));
    fd.append('contato', sessao().email);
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
    const botao = $('#publicar');
    botao.disabled = true;
    botao.textContent = 'Analisando a foto…';
    try {
      const {relato, matches} = await api('/api/relatos', {method: 'POST', body: fd});
      guardarMeuRelato(relato.id);
      registrarAtividade(tipo === 'avistamento' ? 'avistamento' : 'relato');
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

/* ---------- Perfil de um relato ---------- */
ROTAS.animal = async (args) => {
  const tela = moldura({secao: 'mapa', subtitulo: 'Perfis de animais', largo: true});
  const r = await api('/api/relatos/' + Number(args[0]));
  const meu = ehMeu(r.id);
  const c = classe(r);
  tela.innerHTML = `
    <div class="titulo-tela c12"><div><h1>${esc(nomeDe(r))}</h1><p>${ROTULO[c]} ${haQuanto(r.vistoEm)} · ficha pública do registro</p></div></div>
    <section class="cartao c6"><img class="foto-grande" src="${r.fotoUrl}" alt="Foto principal de ${esc(nomeDe(r))}"></section>
    <section class="cartao c6">
      <div class="cab" style="align-items:flex-start;margin-bottom:0"><div><h2 style="font-size:20px">${esc(nomeDe(r))}</h2>
        <p class="suave pequeno">${esc(ESPECIE[r.especie])} · ID <span class="mono">${idPublico(r.id)}</span></p></div>${seloRelato(r)}</div>
      <div class="ficha">
        <div><span>Espécie</span><b>${esc(ESPECIE[r.especie])}</b></div>
        <div><span>Porte</span><b>${r.porte ? PORTE[r.porte] : 'Não informado'}</b></div>
        <div><span>Cores</span><b>${esc(maiuscula((r.cores || []).join(' e ')) || '–')}</b></div>
        <div><span>Pelagem</span><b>${esc(maiuscula(r.padrao) || '–')}</b></div>
        <div><span>${c === 'perdido' ? 'Visto pela última vez' : 'Visto em'}</span><b>${new Date(r.vistoEm).toLocaleString('pt-BR', {dateStyle: 'short', timeStyle: 'short'})}</b></div>
        <div><span>Local</span><b>${r.localAproximado ? 'Área de ≈ 500 m' : 'Ponto informado'}</b></div>
      </div>
      <h3 style="font-size:14px;margin-bottom:4px">Características e sinais</h3>
      <p class="pequeno">${esc(r.descricao) || '<span class="suave">Sem descrição.</span>'}</p>
      <div class="contato-protegido">${ico.cadeado}<div><b>Contato protegido</b><p class="suave">${c === 'perdido' ? 'Viu este pet? Registre um avistamento e o PetTrack avisa o tutor.' : 'Se este é o seu pet, cadastre o desaparecimento: o PetTrack avisa quem encontrou.'}</p></div></div>
      <div class="linha-botoes">
        <a class="btn" href="#/buscar/${r.id}">Correspondências</a>
        ${c === 'perdido' ? `<a class="btn claro" href="#/relatar/avistamento">Informar avistamento</a>` : `<a class="btn claro" href="#/relatar/perdido">É o meu pet</a>`}
      </div>
      ${meu && r.status === 'ATIVO' ? `<button class="btn bloco branco" id="encerrar" style="margin-top:8px">${c === 'perdido' ? 'Meu pet voltou para casa' : 'Encerrar este registro'}</button>` : ''}
    </section>`;
  const encerrar = $('#encerrar');
  if (encerrar) encerrar.onclick = async () => {
    encerrar.disabled = true;
    await api(`/api/relatos/${r.id}/encerrar`, {method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({reencontrado: c === 'perdido'})});
    if (c === 'perdido') registrarAtividade('confirmacao');
    aviso(c === 'perdido' ? 'Que alegria! O alerta saiu do mapa.' : 'Registro encerrado.');
    rotear();
  };
};

/* ---------- Pets cadastrados (no aparelho) ---------- */
ROTAS.pet = async (args) => {
  const tela = moldura({secao: 'painel', subtitulo: 'Perfis de animais', largo: true});
  const pets = meusPets();
  const id = args[0] || 'novo';
  const p = pets.find(x => x.id === id);
  const abas = `<div class="titulo-tela c12"><div><h1>Cadastro e perfil</h1><p>Consulte a ficha do pet ou cadastre um novo animal.</p></div></div>
    <div class="abas c12"><a href="#/pet/${esc(p?.id || pets[0]?.id || 'novo')}" class="${id !== 'novo' ? 'ativo' : ''}">Perfil do animal</a><a href="#/pet/novo" class="${id === 'novo' ? 'ativo' : ''}">Cadastrar pet</a></div>`;

  if (id !== 'novo' && p) {
    tela.innerHTML = abas + `
      <section class="cartao c6">${p.foto ? `<img class="foto-grande" src="${p.foto}" alt="Foto de ${esc(p.nome)}">` : `<div class="foto-grande sem-foto">${ico.pata}</div>`}</section>
      <section class="cartao c6">
        <div class="cab" style="align-items:flex-start;margin-bottom:0"><div><h2 style="font-size:20px">${esc(p.nome)}</h2>
          <p class="suave pequeno">${esc(p.raca || ESPECIE[p.especie])}</p></div><span class="selo verde">Em casa</span></div>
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
          <a class="btn vermelho" href="#/relatar/perdido?pet=${esc(p.id)}">Perdi este pet</a>
          <button class="btn branco" id="remover-pet">Remover</button>
        </div>
        <p class="nota" style="margin-top:12px">Esta ficha fica salva só neste aparelho até o cadastro de animais chegar ao servidor.</p>
      </section>`;
    $('#remover-pet').onclick = () => {
      guardado.gravar('pt.pets', meusPets().filter(x => x.id !== p.id));
      aviso('Pet removido deste aparelho.');
      location.hash = '#/painel';
    };
    return;
  }

  tela.innerHTML = abas + `
    <form class="cartao form c7" id="f-pet">
      <label class="foto-envio" id="area-foto-pet">${ico.camera}<b>Foto principal</b><span>Uma foto nítida, de corpo inteiro, ajuda o reconhecimento.</span>
        <input type="file" accept="image/*" id="foto-pet"></label>
      <div class="duas-colunas">
        <label class="campo"><span>Nome</span><input name="nome" required maxlength="40"></label>
        <label class="campo"><span>Espécie</span><select name="especie"><option value="CACHORRO">Cachorro</option><option value="GATO">Gato</option></select></label>
        <label class="campo"><span>Raça</span><input name="raca" maxlength="40" placeholder="SRD, Poodle…"></label>
        <label class="campo"><span>Porte</span><select name="porte"><option value="">Não sei</option><option value="PEQUENO">Pequeno</option><option value="MEDIO">Médio</option><option value="GRANDE">Grande</option></select></label>
        <label class="campo"><span>Idade</span><input name="idade" maxlength="20" placeholder="3 anos"></label>
        <label class="campo"><span>Sexo</span><select name="sexo"><option value="">–</option><option>Macho</option><option>Fêmea</option></select></label>
        <label class="campo"><span>Cores</span><input name="cores" maxlength="60" placeholder="Dourado e creme"></label>
        <label class="campo"><span>Microchip</span><input name="microchip" maxlength="20" inputmode="numeric"></label>
      </div>
      <label class="campo"><span>Características e sinais</span><textarea name="sinais" maxlength="600" placeholder="Manchas, cicatrizes, coleira…"></textarea></label>
      <p class="erro" id="erro-pet"></p>
      <button class="btn bloco">Salvar pet</button>
    </form>
    <div class="coluna c5"><p class="nota">Ter o pet cadastrado deixa o alerta pronto: se ele sumir, é só tocar em “Perdi este pet” e a foto e a ficha já vão preenchidas.</p>
      <p class="nota demo"><b>Prévia:</b> por enquanto a ficha fica salva só neste aparelho. O servidor ainda não tem o cadastro de animais.</p></div>`;
  let foto = null;
  $('#foto-pet').onchange = async e => {
    const f = e.target.files[0];
    if (!f) return;
    foto = await reduzirFoto(f);
    const area = $('#area-foto-pet');
    $('img', area)?.remove();
    area.insertAdjacentHTML('afterbegin', `<img src="${foto}" alt="Foto do pet">`);
  };
  $('#f-pet').onsubmit = e => {
    e.preventDefault();
    const d = Object.fromEntries(new FormData(e.target));
    if (!d.nome.trim()) { $('#erro-pet').textContent = 'Dê um nome ao pet.'; return; }
    const novo = {...d, id: 'p' + Date.now().toString(36), foto};
    if (!guardado.gravar('pt.pets', [...meusPets(), novo])) { $('#erro-pet').textContent = 'Sem espaço no aparelho. Tente uma foto menor.'; return; }
    registrarAtividade('pet');
    aviso(`${d.nome} foi cadastrado.`);
    location.hash = '#/pet/' + novo.id;
  };
};

/* ---------- Meu painel ---------- */
ROTAS.painel = async () => {
  const s = sessao();
  const tela = moldura({secao: 'painel', subtitulo: s.nome, acao: `<a class="btn pilula claro" href="#/admin">${ico.escudo.replace('<svg', '<svg width="13" height="13"')} Moderação</a>`, largo: true});
  const pets = meusPets();
  tela.innerHTML = `
    <div class="titulo-tela c12"><div><h1>Meu painel</h1><p>Pets, ocorrências e alertas recentes.</p></div><a class="btn mini" href="#/pet/novo">+ Novo pet</a></div>
    <div class="coluna c6">
      <section class="cartao"><div class="cab"><h2>Notificações</h2><span id="qtd-avisos"></span></div><div class="lista" id="avisos"><p class="carregando">Carregando…</p></div></section>
      <section class="cartao"><div class="cab"><h2>Meus animais</h2><a href="#/pet/novo">Cadastrar</a></div>
        <div class="lista">${pets.length ? pets.map(p => `
          <div class="item">${p.foto ? `<img src="${p.foto}" alt="">` : `<span class="sem-foto">${ico.pata}</span>`}
            <div><b>${esc(p.nome)}</b><p class="meta">${esc([p.raca || ESPECIE[p.especie], p.idade].filter(Boolean).join(' · '))}</p><a href="#/pet/${esc(p.id)}">Ver perfil</a></div></div>`).join('')
          : `<p class="suave pequeno">Cadastre seus pets para avisar mais rápido se um deles sumir.</p>`}</div></section>
    </div>
    <div class="coluna c6">
      <section class="cartao"><div class="cab"><h2>Minhas ocorrências</h2></div><div class="lista" id="ocorrencias"><p class="carregando">Carregando…</p></div></section>
      <a class="cartao" href="#/conquistas" style="color:inherit;text-decoration:none;display:flex;gap:12px;align-items:center">
        <span class="logo">${ico.trofeu}</span><div style="flex:1"><b>Níveis e conquistas</b><p class="suave pequeno" id="resumo-xp"></p></div><span class="suave">›</span></a>
      <section class="cartao"><div class="cab"><h2>Mensagens diretas</h2><span class="selo demo">Em breve</span></div>
        <p class="suave pequeno">Conversas dentro do PetTrack, sem expor seu telefone ou e-mail. Enquanto isso, os avisos chegam no e-mail da conta.</p></section>
      <button class="btn branco" id="sair">${ico.sair} Sair da conta</button>
    </div>`;
  $('#sair').onclick = () => { guardado.gravar('pt.sessao', null); location.hash = '#/inicio'; };
  $('#resumo-xp').textContent = (() => { const x = progresso([]); return `Nível ${x.nivel} · ${num(x.xp)} XP`; })();

  api('/api/notificacoes?contato=' + encodeURIComponent(s.email)).then(lista => {
    $('#qtd-avisos').innerHTML = lista.length ? `<span class="selo solido-verde">${lista.length} ${lista.length === 1 ? 'aviso' : 'avisos'}</span>` : '';
    $('#avisos').innerHTML = lista.length ? lista.slice(0, 4).map(n => `
      <div class="aviso-item ${n.matchId ? 'match' : ''}">
        <b>${n.matchId ? ico.faisca + ' Possível correspondência' : ico.sino + ' Aviso'}</b>
        <span>${esc(n.mensagem)}</span>
        <span class="suave">${haQuanto(n.enviadaEm)}</span>
        ${n.matchId ? `<a href="#" data-match="${n.matchId}">Comparar fotos agora</a>` : ''}
      </div>`).join('') : `<p class="suave pequeno">Nenhum aviso ainda. Quando surgir um animal parecido com o seu, ele aparece aqui.</p>`;
  }).catch(e => $('#avisos').innerHTML = `<p class="erro">${esc(e.message)}</p>`);
  $('#avisos').addEventListener('click', async e => {
    const a = e.target.closest('[data-match]');
    if (!a) return;
    e.preventDefault();
    const m = await api('/api/matches/' + a.dataset.match);
    location.hash = '#/buscar/' + (ehMeu(m.encontrado.id) ? m.encontrado.id : m.perdido.id);
  });

  const ids = meusRelatos();
  const relatos = (await Promise.all(ids.slice(0, 12).map(id => api('/api/relatos/' + id).catch(() => null)))).filter(Boolean);
  $('#ocorrencias').innerHTML = relatos.length ? relatos.map(r => {
    const c = classe(r);
    const titulo = {perdido: 'Desaparecimento', encontrado: 'Animal encontrado', avistado: 'Avistamento'}[c];
    const estado = r.status === 'ATIVO' ? '<span class="selo">Aberta</span>' : '<span class="selo verde">Resolvida</span>';
    return `<div class="ocorrencia">
      <div class="topo-item"><b>${titulo}${r.nomePet ? ': ' + esc(r.nomePet) : ''}</b>${estado}</div>
      <span class="meta">${esc(resumoRelato(r))} · ${haQuanto(r.vistoEm)}${c === 'perdido' ? ` · Raio: ${km(r.raioKm)} km` : ''}</span>
      ${r.status === 'ATIVO' ? `<div class="linha-botoes"><a class="btn mini" href="#/buscar/${r.id}">Ver correspondências</a><a class="btn mini claro" href="#/animal/${r.id}">${c === 'perdido' ? 'Marcar encontrado' : 'Abrir'}</a></div>` : ''}
    </div>`;
  }).join('') : `<p class="suave pequeno">Você ainda não registrou nada.</p><a class="btn mini" href="#/relatar">Fazer um relato</a>`;
};

/* ---------- Conquistas ---------- */
const TITULOS = ['Primeiros passos', 'Vizinhança atenta', 'Olhar treinado', 'Faro aguçado', 'Guarda da vila', 'Protetor do bairro', 'Lenda do bairro'];
const XP = {relato: 100, avistamento: 60, comparacao: 20, confirmacao: 250, pet: 40};
function progresso(relatos) {
  const lista = atividades();
  const conta = t => lista.filter(a => a.tipo === t).length;
  const xp = lista.reduce((s, a) => s + (XP[a.tipo] || 0), 0);
  const nivel = Math.floor(xp / 300) + 1;
  const dias = new Set(lista.map(a => a.em.slice(0, 10)));
  let sequencia = 0;
  for (let d = new Date(); dias.has(d.toISOString().slice(0, 10)); d.setDate(d.getDate() - 1)) sequencia++;
  const reencontros = Math.max(conta('confirmacao'), relatos.filter(r => r.status === 'REENCONTRADO').length);
  return {
    xp, nivel, sequencia, reencontros,
    titulo: TITULOS[Math.min(nivel - 1, TITULOS.length - 1)],
    proximo: TITULOS[Math.min(nivel, TITULOS.length - 1)],
    noNivel: xp % 300,
    avistamentos: conta('avistamento'), comparacoes: conta('comparacao'), relatos: conta('relato'), pets: conta('pet'),
  };
}
ROTAS.conquistas = async () => {
  const s = sessao();
  const relatos = (await Promise.all(meusRelatos().slice(0, 12).map(id => api('/api/relatos/' + id).catch(() => null)))).filter(Boolean);
  const p = progresso(relatos);
  const tela = moldura({secao: 'painel', titulo: 'Conquistas', subtitulo: `Nível ${p.nivel} · ${num(p.xp)} XP`, logo: ico.trofeu,
    acao: `<span class="selo verde">${ico.fogo.replace('<svg', '<svg width="12" height="12"')} ${p.sequencia} ${p.sequencia === 1 ? 'dia' : 'dias'}</span>`, largo: true});
  const medalhas = [
    {nome: 'Olhar Atento', desc: '1º avistamento registrado.', icone: ico.olho, atual: p.avistamentos, meta: 1},
    {nome: 'Anjo da Guarda', desc: '1 pet reunido ao tutor.', icone: ico.coracao, atual: p.reencontros, meta: 1},
    {nome: 'Detetive Visual', desc: '5 buscas por fotografia.', icone: ico.camera, atual: p.comparacoes, meta: 5},
    {nome: 'Herói Local', desc: '5 reencontros apoiados.', icone: ico.trofeu, atual: p.reencontros, meta: 5},
    {nome: 'Primeiro Alerta', desc: '1º relato publicado.', icone: ico.sino, atual: p.relatos, meta: 1},
    {nome: 'Tutor Prevenido', desc: '1 pet cadastrado.', icone: ico.pata, atual: p.pets, meta: 1},
  ];
  const ganhas = medalhas.filter(m => m.atual >= m.meta).length;
  const vizinhos = [{nome: 'Vizinha A.', xp: p.xp + 730}, {nome: `${s.nome} (você)`, xp: p.xp, eu: true}, {nome: 'Vizinho B.', xp: Math.max(0, p.xp - 240)}]
    .sort((a, b) => b.xp - a.xp);
  tela.innerHTML = `
    <section class="cartao c7">
      <div class="nivel"><span class="avatar">${esc(iniciais(s.nome))}</span>
        <div><span class="selo solido-verde mono">NÍVEL ${p.nivel}</span><h2>${p.titulo}</h2><p class="suave pequeno">Próximo: ${p.proximo}</p></div></div>
      <div class="cab" style="margin:14px 0 0"><span class="pequeno">Experiência</span><span class="mono pequeno suave">${num(p.noNivel)} / 300 XP</span></div>
      <div class="barra"><i style="width:${Math.round(p.noNivel / 3)}%"></i></div>
      <p class="pequeno suave">Faltam ${num(300 - p.noNivel)} XP para o nível ${p.nivel + 1}</p>
      <div class="tres"><div><b>${p.reencontros}</b><span>Reencontros</span></div><div><b>${p.avistamentos}</b><span>Avistam.</span></div><div><b>${ganhas}/${medalhas.length}</b><span>Medalhas</span></div></div>
    </section>
    <section class="cartao c5"><div class="cab"><h2>Missões ativas</h2></div>
      <div class="lista">
        <div class="missao"><div><b>Comparar foto encontrada</b><span class="mono pequeno suave">+${XP.comparacao} XP</span></div><a class="btn mini" href="#/buscar">Iniciar</a></div>
        <div class="missao"><div><b>Registrar avistamento</b><span class="mono pequeno suave">+${XP.avistamento} XP</span></div><a class="btn mini azul" href="#/relatar/avistamento">Registrar</a></div>
        <div class="missao"><div><b>Cadastrar seu pet</b><span class="mono pequeno suave">+${XP.pet} XP</span></div><a class="btn mini claro" href="#/pet/novo">Cadastrar</a></div>
      </div></section>
    <section class="cartao c7"><div class="cab"><h2>Conquistas</h2><span class="mono pequeno suave">${ganhas} de ${medalhas.length}</span></div>
      <div class="medalhas">${medalhas.map(m => {
        const ok = m.atual >= m.meta;
        return `<div class="medalha ${ok ? '' : 'bloqueada'}"><div class="topo-item">${m.icone}<span class="selo ${ok ? 'verde' : 'ambar'} mono">${ok ? '100%' : `${Math.min(m.atual, m.meta)}/${m.meta}`}</span></div>
          <b>${m.nome}</b><p>${m.desc}</p>${!ok && m.meta > 1 ? `<div class="barra fina azul"><i style="width:${100 * m.atual / m.meta}%"></i></div>` : ''}</div>`;
      }).join('')}</div></section>
    <section class="cartao c5"><div class="cab"><h2>Ranking do bairro</h2><span class="selo demo">Prévia</span></div>
      <div class="ranking">${vizinhos.map((v, i) => `<div class="${v.eu ? 'eu' : ''}"><span>${i + 1}º ${esc(v.nome)}</span><span class="mono">${num(v.xp)} XP</span></div>`).join('')}</div>
      <p class="nota demo" style="margin-top:10px">Os pontos são calculados neste aparelho a partir do que você fez no PetTrack. Os vizinhos do ranking são de exemplo até as contas chegarem ao servidor. Pontos nunca liberam nem bloqueiam a busca pelo seu pet.</p></section>`;
};

/* ---------- Moderação ---------- */
ROTAS.admin = async () => {
  const tela = moldura({secao: 'painel', subtitulo: 'Administração', logo: ico.escudo, largo: true});
  const denuncias = [
    {id: 882, motivo: 'Foto duplicada / fora de contexto', qtd: 2},
    {id: 879, motivo: 'Suspeita de venda de animal', qtd: 1},
  ];
  tela.innerHTML = `
    <div class="titulo-tela c12"><div><h1>Moderação e gestão</h1><p>Monitore ocorrências e analise denúncias da comunidade.</p></div></div>
    <div class="metricas c12" style="grid-template-columns:repeat(auto-fit,minmax(140px,1fr))">
      <div class="metrica"><span>Casos abertos</span><b id="m-abertos">–</b></div>
      <div class="metrica"><span>Reencontros</span><b id="m-reencontros">–</b></div>
      <div class="metrica"><span>Perdidos / encontrados</span><b id="m-tipos">–</b></div>
      <div class="metrica alerta"><span>Denúncias <span class="selo demo">Prévia</span></span><b>${denuncias.length}</b></div>
    </div>
    <section class="cartao c6"><div class="cab"><h2>Fila de denúncias</h2><span class="selo demo">Exemplo</span></div>
      <div class="lista" id="fila">${denuncias.map(d => `
        <div class="ocorrencia" data-id="${d.id}"><div class="topo-item"><b>Registro ${idPublico(d.id)}</b><span class="selo ambar">Em análise</span></div>
          <span class="meta">${esc(d.motivo)} · ${d.qtd} ${d.qtd === 1 ? 'denúncia' : 'denúncias'}</span>
          <div class="linha-botoes"><button class="btn mini claro" data-acao="manter">Manter registro</button><button class="btn mini vermelho" data-acao="remover">Remover relato</button></div></div>`).join('')}</div>
      <p class="nota demo" style="margin-top:10px">O servidor ainda não recebe denúncias nem tem papel de moderador. Estes itens são de exemplo e os botões não alteram nada.</p></section>
    <section class="cartao c6"><div class="cab"><h2>Ocorrências recentes</h2></div><div class="lista" id="recentes"><p class="carregando">Carregando…</p></div></section>`;
  $('#fila').onclick = e => {
    const b = e.target.closest('[data-acao]');
    if (!b) return;
    b.closest('.ocorrencia').remove();
    aviso(b.dataset.acao === 'manter' ? 'Exemplo: registro mantido.' : 'Exemplo: nada foi removido de verdade.');
  };
  api('/api/estatisticas').then(e => {
    $('#m-abertos').textContent = num(e.casosAbertos);
    $('#m-reencontros').textContent = num(e.reencontros);
    $('#m-tipos').textContent = `${num(e.perdidos)} / ${num(e.encontrados)}`;
  }).catch(() => {});
  const relatos = await api('/api/relatos');
  $('#recentes').innerHTML = relatos.slice(0, 6).map(r => `
    <a class="ocorrencia" href="#/animal/${r.id}" style="color:inherit;text-decoration:none">
      <div class="topo-item"><span><b>${esc(nomeDe(r))}</b> <span class="suave pequeno">(${ROTULO[classe(r)]})</span></span><span class="selo">Aberta</span></div>
      <span class="meta">${idPublico(r.id)} · ${esc(resumoRelato(r))} · ${haQuanto(r.vistoEm)}</span></a>`).join('')
    || '<p class="suave pequeno">Nenhuma ocorrência aberta.</p>';
};

rotear();
