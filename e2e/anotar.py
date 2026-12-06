"""Transforma falhas do Maven, do Surefire ou do teste de navegador em anotações do GitHub Actions."""
import pathlib
import re
import sys


def anotar(titulo, linhas):
    texto = "\n".join(linhas)[:3500]
    texto = texto.replace("%", "%25").replace("\r", "").replace("\n", "%0A")
    print(f"::error title={titulo}::{texto}")


def main():
    erros = 0
    for caminho in sys.argv[1:]:
        p = pathlib.Path(caminho)
        if p.is_dir():
            for xml in sorted(p.glob("TEST-*.xml")):
                conteudo = xml.read_text(errors="replace")
                for m in re.finditer(r'<testcase name="([^"]+)" classname="([^"]+)"[^>]*>\s*<(failure|error)([^>]*)>(.*?)</\3>', conteudo, re.S):
                    if erros >= 9:
                        break
                    corpo = m.group(5).replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", '"').replace("&amp;", "&")
                    anotar(f"{m.group(2).split('.')[-1]}.{m.group(1)}", corpo.strip().splitlines()[:25])
                    erros += 1
        elif p.exists():
            linhas = p.read_text(errors="replace").splitlines()
            erro_linhas = [l for l in linhas if l.startswith("[ERROR]") or "ERROR" in l[:40] or "Exception" in l
                           or ": error:" in l or "What went wrong" in l or l.startswith("> ")]
            if erro_linhas and erros < 9:
                for i in range(0, min(len(erro_linhas), 120), 30):
                    anotar(f"{p.name} ({i // 30 + 1})", erro_linhas[i:i + 30])
                    erros += 1
            if p.name == "app.log":
                anotar("app.log (fim)", linhas[-40:])
                erros += 1
    if not erros:
        anotar("Sem detalhes", ["Nenhuma linha de erro encontrada nos arquivos."])


if __name__ == "__main__":
    main()
