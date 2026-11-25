package br.com.faro.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Cadastro de pet perdido ou de animal encontrado: foto (câmera ou galeria), dados e local. */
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
    private EditText nome, raio, detalhes;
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
        enviar.setOnClickListener(v -> enviarRelato());
    }

    private ArrayAdapter<String> adaptador(String[] rotulos) {
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, rotulos);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return a;
    }

    // ---------- Foto ----------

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
                byte[] reduzida = reduzir(original);
                runOnUiThread(() -> {
                    foto = reduzida;
                    previa.setImageBitmap(BitmapFactory.decodeByteArray(reduzida, 0, reduzida.length));
                    if (gps != null) definirLocal(gps[0], gps[1], "Local lido do GPS da foto");
                    // Foto tirada agora pela câmera: o local é onde a pessoa está
                    else if (pedido == PEDIDO_CAMERA && latitude == null) pedirLocalizacao();
                });
            } catch (IOException e) {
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

    /** US03: fotos da galeria podem ter o ponto GPS gravado no EXIF. */
    private double[] lerGps(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            float[] ll = new float[2];
            return new ExifInterface(in).getLatLong(ll) ? new double[]{ll[0], ll[1]} : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Reduz para no máximo 1600 px e JPEG 85% para o envio ser rápido no 4G. */
    private static byte[] reduzir(byte[] original) {
        BitmapFactory.Options op = new BitmapFactory.Options();
        op.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(original, 0, original.length, op);
        int maior = Math.max(op.outWidth, op.outHeight), amostra = 1;
        while (maior / (amostra * 2) >= 1600) amostra *= 2;
        op = new BitmapFactory.Options();
        op.inSampleSize = amostra;
        Bitmap bmp = BitmapFactory.decodeByteArray(original, 0, original.length, op);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out);
        return out.toByteArray();
    }

    // ---------- Localização ----------

    private void pedirLocalizacao() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, PERMISSAO_LOCAL);
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        String provedor = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
        Location ultima = lm.getLastKnownLocation(provedor);
        if (ultima != null && System.currentTimeMillis() - ultima.getTime() < 2 * 60_000) {
            definirLocal(ultima.getLatitude(), ultima.getLongitude(), "Sua localização atual");
            return;
        }
        textoLocal.setText("Buscando sua localização...");
        if (Build.VERSION.SDK_INT >= 30) {
            lm.getCurrentLocation(provedor, null, getMainExecutor(), loc -> {
                if (loc != null) definirLocal(loc.getLatitude(), loc.getLongitude(), "Sua localização atual");
                else textoLocal.setText("Não foi possível obter a localização. Ligue o GPS e tente de novo.");
            });
        } else {
            lm.requestSingleUpdate(provedor, loc -> definirLocal(loc.getLatitude(), loc.getLongitude(),
                    "Sua localização atual"), Looper.getMainLooper());
        }
    }

    private void definirLocal(double lat, double lon, String origem) {
        latitude = lat;
        longitude = lon;
        textoLocal.setText(String.format(Locale.US, "%s: %.5f, %.5f", origem, lat, lon));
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

    // ---------- Envio ----------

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
        campos.put("contato", Preferencias.contato(this));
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
