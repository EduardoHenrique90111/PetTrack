"""Serviço de visão computacional do PetTrack (US02).

Recebe uma foto (corpo da requisição, image/jpeg ou image/png) em POST /embedding e devolve
{"vetor": [...], "piso": 0.5, "modelo": "..."}: o vetor de aparência do OpenCLIP, normalizado,
e o nome do modelo (o backend só compara vetores do mesmo modelo).

    pip install -r requirements.txt
    uvicorn servico:app --port 8001
    # no backend Java: FARO_VISAO_URL=http://localhost:8001 mvn spring-boot:run

SUPOSIÇÃO: modelo ViT-B-16 (pesos laion2b). Funciona em CPU (~0,3 s por foto); use GPU se houver.
O piso 0.5 vem do protótipo: fotos de animais quaisquer já dão cosseno ~0.5 no CLIP.
Ainda não testado de ponta a ponta: o ambiente onde foi escrito não conseguia baixar o PyTorch.
"""
import io

import open_clip
import torch
from fastapi import FastAPI, HTTPException, Request
from PIL import Image

MODELO, PESOS = "ViT-B-16", "laion2b_s34b_b88k"
dispositivo = "cuda" if torch.cuda.is_available() else "cpu"
modelo, _, preprocessar = open_clip.create_model_and_transforms(MODELO, pretrained=PESOS, device=dispositivo)
modelo.eval()

app = FastAPI(title="PetTrack visão")


NOME_MODELO = f"openclip-{MODELO}-{PESOS}"


@app.get("/saude")
def saude():
    return {"modelo": NOME_MODELO, "dispositivo": dispositivo}


@app.post("/embedding")
async def embedding(req: Request):
    dados = await req.body()
    try:
        img = Image.open(io.BytesIO(dados)).convert("RGB")
    except Exception:
        raise HTTPException(400, "Arquivo não é uma imagem")
    with torch.no_grad():
        v = modelo.encode_image(preprocessar(img).unsqueeze(0).to(dispositivo))
        v = v / v.norm(dim=-1, keepdim=True)
    return {"vetor": v[0].cpu().tolist(), "piso": 0.5, "modelo": NOME_MODELO}
