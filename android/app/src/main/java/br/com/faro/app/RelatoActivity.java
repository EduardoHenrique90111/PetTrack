package br.com.faro.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.app.AlertDialog;
import android.location.Location;
import android.location.LocationManager;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RelatoActivity extends Activity {
    public static final String EXTRA_TIPO = "tipo";

    private static final int PEDIDO_CAMERA = 10;
    private static final int PEDIDO_GALERIA = 11;
    private static final int PERMISSAO_CAMERA = 20;
    private static final int PERMISSAO_LOCAL = 21;

    private static final String[] ESPECIES = {"CACHORRO", "GATO", "OUTRO", "DESCONHECIDO"};
    private static final String[] ESPECIES_ROTULO = {"Cachorro", "Gato", "Outro", "Não sei a espécie"};
    private static final String[] PORTES = {"", "PEQUENO", "MEDIO", "GRANDE"};
    private static final String[] PORTES_ROTULO = {"Porte: não sei", "Pequeno", "Médio", "Grande"};
    private static final String[] SITUACOES = {"ESTOU_COM_ELE", "VI_PASSANDO", "EM_ABRIGO"};
    private static final String[] SITUACOES_ROTULO = {"Estou com ele", "Vi passando", "Está num abrigo ou clínica"};

    private final ExecutorService fundo = Executors.newSingleThreadExecutor();
    private String tipo;
    private File arquivoCamera;
    private byte[] foto;
    private Double latitude;
    private Double longitude;

    private ImageView previa;
    private Spinner especie, porte, situacao;
    private EditText nome, raio, detalhes, endereco;
    private TextView textoLocal;
    private ProgressBar progresso;
    private Button enviar;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        setContentView(R.layout.activity_relato);
        tipo = getIntent().getStringExtra(EXTRA_TIPO);
        boolean perdido = "PERDIDO".equals(tipo);

        ((TextView) findViewById(R.id.titulo)).setText(perdido ? R.string.perdi_meu_pet : R.string.encontrei_um_animal);
        previa = findViewById(R.id.previaFoto);
        especie = findViewById(R.id.seletorEspecie);
        porte = findViewById(R.id.seletorPorte);
        situacao = findViewById(R.id.seletorSituacao);
        nome = findViewById(R.id.campoNome);
        raio = findViewById(R.id.campoRaio);
        detalhes = findViewById(R.id.campoDetalhes);
        endereco = findViewById(R.id.campoEndereco);
        textoLocal = findViewById(R.id.textoLocal);
        progresso = findViewById(R.id.progresso);
        enviar = findViewById(R.id.botaoEnviar);

        especie.setAdapter(adaptador(ESPECIES_ROTULO));
        porte.setAdapter(adaptador(PORTES_ROTULO));
        situacao.setAdapter(adaptador(SITUACOES_ROTULO));
        nome.setVisibility(perdido ? View.VISIBLE : View.GONE);
        raio.setVisibility(perdido ? View.VISIBLE : View.GONE);
        situacao.setVisibility(perdido ? View.GONE : View.VISIBLE);
        enviar.setBackgroundResource(perdido ? R.drawable.botao_laranja : R.drawable.botao_verde);

        findViewById(R.id.botaoCamera).setOnClickListener(v -> abrirCamera());
        findViewById(R.id.botaoGaleria).setOnClickListener(v -> startActivityForResult(
                new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), PEDIDO_GALERIA));
        findViewById(R.id.botaoLocal).setOnClickListener(v -> pedirLocalizacao());
        findViewById(R.id.botaoBuscarEndereco).setOnClickListener(v -> buscarEndereco());
        enviar.setOnClickListener(v -> enviarRelato());

        if (estado != null) {
            String caminho = estado.getString("arquivoCamera");
            if (caminho != null) arquivoCamera = new File(caminho);
            if (estado.containsKey("latitude")) {
                definirLocal(estado.getDouble("latitude"), estado.getDouble("longitude"), estado.getString("origemLocal", "Local marcado"));
            }
        }
    }

    private String origemLocal = "Local marcado";

    @Override
    protected void onSaveInstanceState(Bundle saida) {
        super.onSaveInstanceState(saida);
        // O app da câmera pode fazer o Android fechar esta tela; sem isto a foto tirada se perdia.
        if (arquivoCamera != null) saida.putString("arquivoCamera", arquivoCamera.getAbsolutePath());
        if (latitude != null) {
            saida.putDouble("latitude", latitude);
            saida.putDouble("longitude", longitude);
            saida.putString("origemLocal", origemLocal);
        }
    }

    /** Busca o endereço digitado no servidor (rua e número, bairro, cidade ou CEP). */
    private void buscarEndereco() {
        String q = endereco.getText().toString().trim();
        if (q.length() < 3) {
            endereco.setError("Digite a rua e o número, o bairro ou o CEP");
            return;
        }
        textoLocal.setText("Procurando o endereço...");
        fundo.execute(() -> {
            try {
                StringBuilder caminho = new StringBuilder("/api/geo/buscar?q=").append(ApiCliente.codificar(q));
                if (latitude != null) caminho.append("&lat=").append(latitude).append("&lon=").append(longitude);
                JSONArray lugares = new JSONArray(new ApiCliente(this).get(caminho.toString()));
                runOnUiThread(() -> escolherLugar(lugares));
            } catch (Exception e) {
                runOnUiThread(() -> textoLocal.setText("Não deu para buscar o endereço: " + e.getMessage()));
            }
        });
    }

    private void escolherLugar(JSONArray lugares) {
        if (lugares.length() == 0) {
            textoLocal.setText("Não achei esse endereço. Tente \"Rua, número, cidade\" ou o CEP.");
            return;
        }
        if (lugares.length() == 1) {
            usarLugar(lugares.optJSONObject(0));
            return;
        }
        String[] nomes = new String[lugares.length()];
        for (int i = 0; i < nomes.length; i++) nomes[i] = textoDoLugar(lugares.optJSONObject(i));
        new AlertDialog.Builder(this)
                .setTitle("Qual destes?")
                .setItems(nomes, (d, i) -> usarLugar(lugares.optJSONObject(i)))
                .setNegativeButton("Cancelar", (d, i) -> textoLocal.setText(""))
                .show();
    }

    private void usarLugar(JSONObject l) {
        String precisao = l.optString("precisao");
        String aviso = "numero".equals(precisao) || "lugar".equals(precisao) ? ""
                : "rua".equals(precisao) ? " (achei a rua, não o número exato)" : " (região aproximada)";
        definirLocal(l.optDouble("latitude"), l.optDouble("longitude"), textoDoLugar(l) + aviso, false);
    }

    private static String textoDoLugar(JSONObject l) {
        String detalhe = l.isNull("detalhe") ? "" : l.optString("detalhe");
        return l.optString("titulo") + (detalhe.isEmpty() ? "" : " – " + detalhe);
    }

    private ArrayAdapter<String> adaptador(String[] rotulos) {
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, rotulos);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return a;
    }

    private void abrirCamera() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, PERMISSAO_CAMERA);
            return;
        }
        File pasta = new File(getCacheDir(), "fotos");
        pasta.mkdirs();
        arquivoCamera = new File(pasta, "foto-" + System.currentTimeMillis() + ".jpg");
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fotos", arquivoCamera);
        Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                .putExtra(MediaStore.EXTRA_OUTPUT, uri)
                .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        startActivityForResult(i, PEDIDO_CAMERA);
    }

    @Override
    protected void onActivityResult(int pedido, int resultado, Intent dados) {
        super.onActivityResult(pedido, resultado, dados);
        if (resultado != RESULT_OK) return;
        Uri uri = pedido == PEDIDO_CAMERA ? Uri.fromFile(arquivoCamera) : dados == null ? null : dados.getData();
        if (uri == null) return;
        fundo.execute(() -> {
            try {
                byte[] original = lerBytes(uri);
                double[] gps = lerGps(uri);
                byte[] reduzida = reduzir(original, lerOrientacao(uri));
                runOnUiThread(() -> {
                    foto = reduzida;
                    previa.setImageBitmap(BitmapFactory.decodeByteArray(reduzida, 0, reduzida.length));
                    if (gps != null) definirLocal(gps[0], gps[1], "Local lido do GPS da foto");
                    else if (pedido == PEDIDO_CAMERA && latitude == null) pedirLocalizacao();
                });
            } catch (IOException | RuntimeException e) {
                runOnUiThread(() -> Toast.makeText(this, "Não foi possível ler a foto", Toast.LENGTH_LONG).show());
            }
        });
    }

    private byte[] lerBytes(Uri uri) throws IOException {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            int n;
            while ((n = in.read(b)) > 0) buf.write(b, 0, n);
            return buf.toByteArray();
        }
    }

    private double[] lerGps(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            float[] ll = new float[2];
            return new ExifInterface(in).getLatLong(ll) ? new double[]{ll[0], ll[1]} : null;
        } catch (Exception e) {
            return null;
        }
    }

    private int lerOrientacao(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            return new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (Exception e) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    /**
     * Reduz a foto para no máximo ~1600 px. Ao recomprimir, o JPEG perde a etiqueta de orientação
     * do EXIF, então a foto é girada aqui; antes as fotos em pé chegavam deitadas no servidor.
     */
    private static byte[] reduzir(byte[] original, int orientacao) throws IOException {
        BitmapFactory.Options op = new BitmapFactory.Options();
        op.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(original, 0, original.length, op);
        int maior = Math.max(op.outWidth, op.outHeight), amostra = 1;
        while (maior / (amostra * 2) >= 1600) amostra *= 2;
        op = new BitmapFactory.Options();
        op.inSampleSize = amostra;
        Bitmap bmp = BitmapFactory.decodeByteArray(original, 0, original.length, op);
        if (bmp == null) throw new IOException("Arquivo não é uma imagem");
        Matrix m = new Matrix();
        switch (orientacao) {
            case ExifInterface.ORIENTATION_ROTATE_90: m.postRotate(90); break;
            case ExifInterface.ORIENTATION_ROTATE_180: m.postRotate(180); break;
            case ExifInterface.ORIENTATION_ROTATE_270: m.postRotate(270); break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.preScale(-1, 1); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL: m.preScale(1, -1); break;
            case ExifInterface.ORIENTATION_TRANSPOSE: m.postRotate(90); m.preScale(-1, 1); break;
            case ExifInterface.ORIENTATION_TRANSVERSE: m.postRotate(270); m.preScale(-1, 1); break;
            default: break;
        }
        if (!m.isIdentity()) {
            Bitmap girada = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
            if (girada != bmp) bmp.recycle();
            bmp = girada;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out);
        return out.toByteArray();
    }

    private void pedirLocalizacao() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, PERMISSAO_LOCAL);
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        boolean gps = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean rede = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        if (!gps && !rede) {
            textoLocal.setText("A localização do celular está desligada. Ligue o GPS ou busque o endereço acima.");
            return;
        }
        String provedor = gps ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
        Location ultima;
        try {
            ultima = lm.getLastKnownLocation(provedor);
        } catch (SecurityException | IllegalArgumentException e) {
            ultima = null;
        }
        if (ultima != null && System.currentTimeMillis() - ultima.getTime() < 2 * 60_000) {
            definirLocal(ultima.getLatitude(), ultima.getLongitude(), "Sua localização atual");
            return;
        }
        textoLocal.setText("Buscando sua localização...");
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                lm.getCurrentLocation(provedor, null, getMainExecutor(), loc -> {
                    if (loc != null) definirLocal(loc.getLatitude(), loc.getLongitude(), "Sua localização atual");
                    else textoLocal.setText("Não foi possível obter a localização. Ligue o GPS ou busque o endereço.");
                });
            } else {
                lm.requestSingleUpdate(provedor, loc -> definirLocal(loc.getLatitude(), loc.getLongitude(),
                        "Sua localização atual"), Looper.getMainLooper());
            }
        } catch (SecurityException | IllegalArgumentException e) {
            textoLocal.setText("Não foi possível obter a localização. Busque o endereço acima.");
        }
    }

    private void definirLocal(double lat, double lon, String origem) {
        definirLocal(lat, lon, origem, true);
    }

    /** Marca o ponto e, se veio do GPS, mostra o endereço aproximado para a pessoa conferir. */
    private void definirLocal(double lat, double lon, String origem, boolean descrever) {
        latitude = lat;
        longitude = lon;
        origemLocal = origem;
        textoLocal.setText(origem);
        if (!descrever) return;
        fundo.execute(() -> {
            try {
                String r = new ApiCliente(this).get(String.format(Locale.US, "/api/geo/endereco?lat=%.6f&lon=%.6f", lat, lon));
                if (r == null || r.trim().isEmpty()) return;
                String texto = textoDoLugar(new JSONObject(r));
                runOnUiThread(() -> {
                    if (latitude != null && latitude == lat && longitude == lon) textoLocal.setText(origem + "\nPerto de: " + texto);
                });
            } catch (Exception ignorado) {
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int pedido, String[] permissoes, int[] resultados) {
        super.onRequestPermissionsResult(pedido, permissoes, resultados);
        boolean ok = resultados.length > 0 && resultados[0] == PackageManager.PERMISSION_GRANTED;
        if (!ok) {
            Toast.makeText(this, "Permissão negada", Toast.LENGTH_SHORT).show();
        } else if (pedido == PERMISSAO_CAMERA) {
            abrirCamera();
        } else if (pedido == PERMISSAO_LOCAL) {
            pedirLocalizacao();
        }
    }

    private void enviarRelato() {
        if (foto == null) {
            Toast.makeText(this, "Tire ou escolha uma foto", Toast.LENGTH_SHORT).show();
            return;
        }
        if (latitude == null) {
            Toast.makeText(this, "Informe onde o animal foi visto", Toast.LENGTH_SHORT).show();
            return;
        }
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("tipo", tipo);
        campos.put("latitude", String.valueOf(latitude));
        campos.put("longitude", String.valueOf(longitude));
        campos.put("especie", ESPECIES[especie.getSelectedItemPosition()]);
        campos.put("porte", PORTES[porte.getSelectedItemPosition()]);
        campos.put("descricao", detalhes.getText().toString().trim());
        if ("PERDIDO".equals(tipo)) {
            campos.put("nomePet", nome.getText().toString().trim());
            campos.put("raioKm", raio.getText().toString().trim());
        } else {
            campos.put("situacao", SITUACOES[situacao.getSelectedItemPosition()]);
        }

        enviar.setEnabled(false);
        progresso.setVisibility(View.VISIBLE);
        byte[] bytes = foto;
        fundo.execute(() -> {
            try {
                String resposta = new ApiCliente(this).postMultipart("/api/relatos", campos, bytes, "image/jpeg");
                new Handler(Looper.getMainLooper()).post(() -> {
                    startActivity(new Intent(this, MatchesActivity.class).putExtra(MatchesActivity.EXTRA_CADASTRO, resposta));
                    finish();
                });
            } catch (IOException e) {
                runOnUiThread(() -> {
                    enviar.setEnabled(true);
                    progresso.setVisibility(View.GONE);
                    Toast.makeText(this, "Erro ao enviar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        fundo.shutdown();
        super.onDestroy();
    }
}
