package br.transito;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
  public void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setPadding(48,48,48,48);
    EditText codigo = new EditText(this); codigo.setHint("Código (envie !app ao bot)"); l.addView(codigo);
    botao(l, "Entrar", () -> new Thread(() -> {
      String[] r = Bolha.post("/login", "codigo", codigo.getText().toString());
      if (r[0].equals("200")) getSharedPreferences("t",0).edit().putString("token", r[1]).apply();
      runOnUiThread(() -> aviso(r[0].equals("200") ? "Cadastrado!" : r[1]));
    }).start());
    botao(l, "Ligar bolha", this::ligar);
    botao(l, "Desligar bolha", () -> stopService(new Intent(this, Bolha.class)));
    setContentView(l);
  }
  void ligar() {
    if (checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") != 0) {
      requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION","android.permission.ACCESS_COARSE_LOCATION","android.permission.POST_NOTIFICATIONS"}, 1);
      aviso("Permita a localização e toque de novo");
    } else if (!Settings.canDrawOverlays(this))
      startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
    else startForegroundService(new Intent(this, Bolha.class));
  }
  void botao(LinearLayout l, String t, Runnable r) { Button x = new Button(this); x.setText(t); x.setOnClickListener(v -> r.run()); l.addView(x); }
  void aviso(String t) { Toast.makeText(this, t, 1).show(); }
}
