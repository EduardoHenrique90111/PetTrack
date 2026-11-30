-- Nome do modelo que gerou cada vetor de aparência. Vetores de modelos diferentes não se comparam
-- (ex.: OpenCLIP com 512 números contra o comparador local de cores com 100).
ALTER TABLE relato ADD COLUMN modelo_embedding VARCHAR(100);

-- Os vetores gravados até aqui com 100 números vieram do comparador local de cores.
UPDATE relato SET modelo_embedding = 'cores-v1'
 WHERE embedding IS NOT NULL
   AND LENGTH(embedding) - LENGTH(REPLACE(embedding, ',', '')) = 99;
UPDATE relato SET modelo_embedding = 'desconhecido'
 WHERE embedding IS NOT NULL AND modelo_embedding IS NULL;
