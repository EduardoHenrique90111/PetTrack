/**
 * PetTrack: envia os e-mails do site (códigos de login e avisos) pela conta Gmail.
 *
 * O Render (plano grátis) bloqueia SMTP, então o servidor chama este script por HTTPS.
 * Publique como "App da Web": Executar como = Eu; Quem pode acessar = Qualquer pessoa.
 * Em Configurações do projeto > Propriedades do script, crie SEGREDO com o mesmo valor
 * da variável PETTRACK_EMAIL_SEGREDO do Render. Sem o segredo certo, nada é enviado.
 */
function doPost(e) {
  var dados;
  try {
    dados = JSON.parse(e.postData.contents);
  } catch (erro) {
    return responder({ ok: false, erro: 'pedido inválido' });
  }
  var segredo = PropertiesService.getScriptProperties().getProperty('SEGREDO');
  if (!segredo || dados.segredo !== segredo) {
    return responder({ ok: false, erro: 'segredo' });
  }
  var para = String(dados.para || '');
  if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(para)) {
    return responder({ ok: false, erro: 'destinatário inválido' });
  }
  if (MailApp.getRemainingDailyQuota() < 1) {
    return responder({ ok: false, erro: 'limite diário do Gmail atingido' });
  }
  MailApp.sendEmail({
    to: para,
    subject: String(dados.assunto || 'PetTrack').slice(0, 250),
    body: String(dados.texto || ''),
    htmlBody: dados.html ? String(dados.html) : undefined,
    name: String(dados.nome || 'PetTrack')
  });
  return responder({ ok: true, restantes: MailApp.getRemainingDailyQuota() });
}

function doGet() {
  return responder({ ok: true, servico: 'PetTrack e-mail' });
}

/** Rode uma vez no editor para criar um segredo aleatório (aparece no registro de execução). */
function criarSegredo() {
  var props = PropertiesService.getScriptProperties();
  var atual = props.getProperty('SEGREDO');
  if (atual) {
    Logger.log('Já existe um SEGREDO. Copie-o em Configurações do projeto > Propriedades do script.');
    return;
  }
  var bytes = [];
  for (var i = 0; i < 4; i++) bytes.push(Utilities.getUuid());
  var segredo = Utilities.base64EncodeWebSafe(bytes.join('')).replace(/=+$/, '').slice(0, 48);
  props.setProperty('SEGREDO', segredo);
  Logger.log('SEGREDO criado. Copie o valor em Configurações do projeto > Propriedades do script.');
}

/** Rode no editor para autorizar o envio e testar: manda um e-mail para a própria conta. */
function testarEnvio() {
  var eu = Session.getActiveUser().getEmail();
  MailApp.sendEmail(eu, 'PetTrack: teste do script de e-mail', 'Se chegou, o script está funcionando.');
  Logger.log('E-mail de teste enviado para ' + eu);
}

function responder(objeto) {
  return ContentService.createTextOutput(JSON.stringify(objeto)).setMimeType(ContentService.MimeType.JSON);
}
