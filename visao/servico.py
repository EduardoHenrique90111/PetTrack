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
