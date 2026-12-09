import pathlib
import re
import sys
import tempfile
import time

from PIL import Image, ImageDraw
from playwright.sync_api import sync_playwright, expect

BASE = sys.argv[1].rstrip("/")
LOG = pathlib.Path(sys.argv[2])
CAPTURAS = pathlib.Path(sys.argv[3]) if len(sys.argv) > 3 else None
IGNORAR = ("tile.openstreetmap", "fonts.g", "nominatim", "favicon", "status of 400", "status of 401", "status of 404", "status of 409", "ERR_TUNNEL_CONNECTION_FAILED", "ERR_CONNECTION")
erros_console = []


def passo(texto):
    print(f"\n▶ {texto}", flush=True)


def foto(nome, corpo=(195, 140, 70), fundo=(90, 140, 70)):
    img = Image.new("RGB", (640, 480), fundo)
    d = ImageDraw.Draw(img)
    d.ellipse((170, 140, 470, 380), fill=corpo)
    d.ellipse((400, 110, 520, 220), fill=corpo)
    caminho = pathlib.Path(tempfile.gettempdir()) / nome
    img.save(caminho, "JPEG", quality=92)
    return str(caminho)


def mascarar(email):
    nome, dominio = email.split("@", 1)
    return (nome[:1] if len(nome) <= 2 else nome[:2]) + "***@" + dominio


def codigo_do_log(email, depois=0.0):
    padrao = re.compile(r"Para: " + re.escape(mascarar(email)) + r"\s*\nAssunto: Seu código do PetTrack: (\d{6})")
    for _ in range(40):
        achados = padrao.findall(LOG.read_text(errors="replace"))
        if achados:
            return achados[-1]
        time.sleep(0.25)
    raise AssertionError(f"Código para {email} não apareceu no log")


def capturar(page, nome):
    if CAPTURAS:
        CAPTURAS.mkdir(parents=True, exist_ok=True)
        page.wait_for_timeout(400)
        page.screenshot(path=str(CAPTURAS / f"{nome}.png"), full_page=True)


def vigiar(page, quem):
    def no_console(msg):
        if msg.type == "error" and not any(i in msg.text for i in IGNORAR):
            erros_console.append(f"[{quem}] console: {msg.text}")
    page.on("console", no_console)
    page.on("pageerror", lambda e: erros_console.append(f"[{quem}] página: {e} | {(e.stack or '')[:600]}"))


SENHA = "senhaTeste123"


def criar_conta(page, nome, email):
    page.goto(BASE + "/#/entrar")
    page.click(".abas button[data-modo=criar]")
    page.fill("input[name=nome]", nome)
    page.fill("input[name=email]", email)
    page.fill("input[name=senha]", SENHA)
    page.fill("input[name=confirmar]", SENHA)
    page.click("#enviar")
    expect(page.get_by_text("Confirme que é você")).to_be_visible()
    expect(page.get_by_text("Modo de teste")).to_be_visible()
    capturar(page, "02-codigo")
    page.fill("input[name=codigo]", codigo_do_log(email))
    expect(page).to_have_url(re.compile(r"#/painel"), timeout=10000)
    expect(page.get_by_text("Meu painel e notificações")).to_be_visible()


def marcar_no_mapa(page, seletor):
    page.locator(seletor).scroll_into_view_if_needed()
    page.locator(seletor).click()
    expect(page.get_by_text("Ponto marcado no mapa.")).to_be_visible()


def main():
    foto_thor = foto("thor.jpg")
    with sync_playwright() as p:
        navegador = p.chromium.launch()
        mari = navegador.new_context(viewport={"width": 1366, "height": 900}, locale="pt-BR")
        lucas = navegador.new_context(viewport={"width": 390, "height": 844}, locale="pt-BR", is_mobile=True, has_touch=True)
        pm = mari.new_page()
        pl = lucas.new_page()
        vigiar(pm, "Mariana")
        vigiar(pl, "Lucas")

        passo("Início sem conta")
        pm.goto(BASE + "/")
        expect(pm.get_by_text("Ajude pets perdidos")).to_be_visible()
        capturar(pm, "01-inicio")

        passo("Rota protegida manda para o login")
        pm.goto(BASE + "/#/painel")
        expect(pm).to_have_url(re.compile(r"#/entrar"))

        passo("Mariana cria conta com senha e confirma o e-mail pelo código")
        criar_conta(pm, "Mariana Silva", "mariana@exemplo.com")
        capturar(pm, "03-painel")

        passo("Código errado é recusado")
        status = pm.evaluate("""async () => (await fetch('/api/auth/verificar', {method: 'POST', headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({email: 'mariana@exemplo.com', codigo: '000000'})})).status""")
        assert status == 400, status

        passo("Troca de tema fica salva na conta")
        pm.get_by_role("button", name="Tema Noite azul").first.click()
        expect(pm.locator("html")).to_have_attribute("data-tema", "noite")
        tema = pm.evaluate("async () => (await (await fetch('/api/auth/sessao')).json()).usuario.tema")
        assert tema == "noite", tema
        capturar(pm, "04-painel-noite")
        pm.get_by_role("button", name="Tema Floresta").first.click()

        passo("Cadastro de pet no servidor")
        pm.goto(BASE + "/#/pet/novo")
        pm.set_input_files("#foto-pet", foto_thor)
        pm.fill("input[name=nome]", "Thor")
        pm.select_option("select[name=porte]", "GRANDE")
        pm.fill("input[name=raca]", "Golden Retriever")
        pm.get_by_role("button", name="Salvar pet").click()
        expect(pm.get_by_text("Em casa")).to_be_visible()
        expect(pm.locator("img.foto-grande")).to_be_visible()
        capturar(pm, "05-pet")

        passo("Perdi este pet: alerta sai com a ficha e a foto do pet")
        pm.get_by_role("link", name="Perdi este pet").click()
        expect(pm.locator("input[name=nomePet]")).to_have_value("Thor")
        marcar_no_mapa(pm, "#mapa-relato")
        pm.get_by_role("button", name="Publicar alerta de desaparecimento").click()
        expect(pm).to_have_url(re.compile(r"#/buscar/\d+"), timeout=15000)
        id_perdido = int(pm.url.rsplit("/", 1)[1])

        passo("Lucas (celular) cria conta e registra animal encontrado")
        criar_conta(pl, "Lucas Ferreira", "lucas@exemplo.com")
        pl.goto(BASE + "/#/relatar/encontrado")
        pl.set_input_files("#foto", foto_thor)
        marcar_no_mapa(pl, "#mapa-relato")
        pl.get_by_role("button", name="Publicar e procurar o tutor").click()
        expect(pl).to_have_url(re.compile(r"#/buscar/\d+"), timeout=15000)
        id_encontrado = int(pl.url.rsplit("/", 1)[1])
        expect(pl.get_by_text("Thor").first).to_be_visible()
        capturar(pl, "06-celular-comparacao")

        passo("Mariana recebe o aviso e confirma que é o Thor")
        pm.goto(BASE + "/#/painel")
        expect(pm.get_by_text("Possível correspondência").first).to_be_visible()
        pm.goto(BASE + f"/#/buscar/{id_encontrado}")
        pm.get_by_role("button", name="É o meu pet").first.click()
        expect(pm.get_by_text("Confirmado pelo tutor").first).to_be_visible()
        capturar(pm, "07-confirmado")

        passo("Conversa entre os dois")
        pm.get_by_role("link", name="Conversar").first.click()
        expect(pm).to_have_url(re.compile(r"#/conversas/\d+"))
        pm.fill("textarea[name=texto]", "Oi Lucas! É o Thor mesmo. Posso buscar hoje?")
        pm.keyboard.press("Enter")
        expect(pm.locator(".bolha.minha")).to_have_count(1)
        pl.goto(BASE + "/#/conversas")
        expect(pl.get_by_text("Mariana S.")).to_be_visible()
        pl.get_by_text("Mariana S.").click()
        expect(pl.get_by_text("É o Thor mesmo")).to_be_visible()
        pl.fill("textarea[name=texto]", "Claro! Estou na praça às 18h.")
        pl.get_by_role("button", name="Enviar").click()
        expect(pm.get_by_text("Estou na praça às 18h.")).to_be_visible(timeout=10000)
        capturar(pm, "08-conversa")

        passo("Lucas registra um avistamento e Mariana (moderadora) remove após denúncia")
        pl.goto(BASE + "/#/relatar/avistamento")
        pl.set_input_files("#foto", foto("gato.jpg", corpo=(30, 30, 30), fundo=(170, 170, 165)))
        marcar_no_mapa(pl, "#mapa-relato")
        pl.get_by_role("button", name="Registrar avistamento").click()
        expect(pl).to_have_url(re.compile(r"#/buscar/\d+"), timeout=15000)
        id_avistamento = int(pl.url.rsplit("/", 1)[1])
        pm.goto(BASE + f"/#/animal/{id_avistamento}")
        pm.get_by_role("button", name="Denunciar este registro").click()
        pm.get_by_text("Foto duplicada ou fora de contexto").click()
        pm.get_by_role("button", name="Enviar denúncia").click()
        expect(pm.get_by_text("Denúncia enviada")).to_be_visible()
        pm.goto(BASE + "/#/admin")
        expect(pm.get_by_text(f"Registro #PT-{id_avistamento:04d}")).to_be_visible()
        capturar(pm, "09-moderacao")
        pm.get_by_role("button", name="Remover relato").click()
        pm.get_by_role("button", name="Confirmar remoção").click()
        expect(pm.get_by_text("Nenhuma denúncia pendente")).to_be_visible()

        passo("Lucas não vê a moderação e recebe o aviso da remoção")
        pl.goto(BASE + "/#/admin")
        expect(pl.get_by_text("Área da moderação")).to_be_visible()
        pl.goto(BASE + "/#/painel")
        expect(pl.get_by_text("removido pela moderação")).to_be_visible()

        passo("Conquistas e ranking do bairro")
        pm.goto(BASE + "/#/conquistas")
        expect(pm.get_by_text("Ranking geral")).to_be_visible()
        pm.goto(BASE + "/#/painel")
        pm.fill("#f-perfil input[name=bairro]", "Vila Mariana")
        with pm.expect_response(lambda r: r.url.endswith("/api/usuarios/eu") and r.request.method == "PUT") as resposta:
            pm.click("#f-perfil button")
        assert resposta.value.ok, resposta.value.status
        pm.goto(BASE + "/#/conquistas")
        expect(pm.get_by_text("Níveis, experiência e conquistas")).to_be_visible()
        expect(pm.get_by_text("Ranking de Vila Mariana")).to_be_visible()
        expect(pm.locator(".ranking .eu")).to_have_count(1)
        capturar(pm, "10-conquistas")

        passo("Mapa interativo")
        pm.goto(BASE + "/#/mapa")
        expect(pm.locator("#visiveis")).to_contain_text("nesta área")
        pm.get_by_label("Situação").select_option("perdido")
        expect(pm.locator("#visiveis")).to_contain_text("nesta área")
        capturar(pm, "11-mapa")

        passo("Todos os 10 temas abrem sem erro")
        for t in ["floresta", "oceano", "lavanda", "por-do-sol", "rosa", "cafe", "noite", "grafite", "meia-noite", "contraste"]:
            pm.evaluate(f"aplicarTema('{t}')")
            expect(pm.locator("html")).to_have_attribute("data-tema", t)

        passo("Sair da conta")
        pm.goto(BASE + "/#/painel")
        pm.get_by_role("button", name="Sair da conta").click()
        expect(pm).to_have_url(re.compile(r"#/inicio"))
        pm.goto(BASE + "/#/pet")
        expect(pm).to_have_url(re.compile(r"#/entrar"))

        passo("Senha errada é recusada")
        pm.fill("input[name=email]", "mariana@exemplo.com")
        pm.fill("input[name=senha]", "senhaErrada999")
        pm.click("#enviar")
        expect(pm.get_by_text("E-mail ou senha incorretos")).to_be_visible()

        passo("Mariana entra de novo só com e-mail e senha")
        pm.fill("input[name=senha]", SENHA)
        pm.click("#enviar")
        expect(pm).to_have_url(re.compile(r"#/pet"), timeout=10000)

        navegador.close()

    if erros_console:
        raise AssertionError("Erros no console:\n" + "\n".join(erros_console[:20]))
    print("\n✅ Fluxo completo passou", flush=True)


if __name__ == "__main__":
    try:
        main()
    except Exception as e:
        msg = str(e).replace("%", "%25").replace("\n", "%0A")[:3000]
        print(f"::error title=Teste no navegador::{msg}", flush=True)
        raise
