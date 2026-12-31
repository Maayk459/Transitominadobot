package br.transito;
import android.app.*;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.JSONObject;

public class Bolha extends Service implements LocationListener {
  static final String URL_BOT = "https://transito.apps.bot-hosting.cloud";
  WindowManager wm; LinearLayout caixa; LocationManager lm; Location local; boolean enviando;
  public IBinder onBind(Intent i) { return null; }

  public void onCreate() {
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("b","Bolha",2));
    startForeground(1, new Notification.Builder(this,"b").setContentTitle("Trânsito Minado ativo").setSmallIcon(android.R.drawable.ic_dialog_map).build());
    lm = getSystemService(LocationManager.class);
    for (String p : new String[]{"gps","network"}) try { lm.requestLocationUpdates(p, 5000, 0, this); } catch (Exception e) {}
    wm = getSystemService(WindowManager.class);
    WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-2,-2,2038,8,-3);
    lp.gravity = Gravity.TOP | Gravity.START; lp.y = 300;
    caixa = new LinearLayout(this); caixa.setOrientation(1);
    TextView bolha = item("🚨", 0xFF212121);
    TextView blitz = item("🚓 Blitz", 0xFF1565C0), acidente = item("💥 Acidente", 0xFFC62828);
    blitz.setVisibility(8); acidente.setVisibility(8);
    blitz.setOnClickListener(v -> { alternar(blitz, acidente); reportar("blitz"); });
    acidente.setOnClickListener(v -> { alternar(blitz, acidente); reportar("acidente"); });
    bolha.setOnTouchListener(new View.OnTouchListener() {
      float x, y; int ix, iy; boolean moveu;
      public boolean onTouch(View v, MotionEvent e) {
        if (e.getAction() == 0) { x = e.getRawX(); y = e.getRawY(); ix = lp.x; iy = lp.y; moveu = false; }
        float dx = e.getRawX() - x, dy = e.getRawY() - y;
        if (e.getAction() == 2 && Math.hypot(dx,dy) > 20) { moveu = true; lp.x = ix + (int)dx; lp.y = iy + (int)dy; wm.updateViewLayout(caixa, lp); }
        if (e.getAction() == 1 && !moveu) alternar(blitz, acidente);
        return true;
      }
    });
    wm.addView(caixa, lp);
  }
  TextView item(String t, int cor) {
    TextView v = new TextView(this); v.setText(t); v.setTextSize(20); v.setTextColor(-1); v.setPadding(36,28,36,28);
    GradientDrawable f = new GradientDrawable(); f.setColor(cor); f.setCornerRadius(80);
    v.setBackground(f); v.setElevation(8); caixa.addView(v); return v;
  }
  void alternar(View a, View b) { int n = a.getVisibility() == 0 ? 8 : 0; a.setVisibility(n); b.setVisibility(n); }
  void aviso(String t) { Toast.makeText(this, t, 1).show(); }

  void reportar(String tipo) {
    Location l = local;
    if (l == null || System.currentTimeMillis() - l.getTime() > 120000) { aviso("📍 Sem localização recente. Ative o GPS e aguarde"); return; }
    if (enviando) return;
    String token = getSharedPreferences("t",0).getString("token","");
    enviando = true; aviso("⏳ Enviando reporte...");
    new Thread(() -> {
      String rua = "", bairro = "";
      try {
        Address a = new Geocoder(this, new Locale("pt","BR")).getFromLocation(l.getLatitude(), l.getLongitude(), 1).get(0);
        if (a.getThoroughfare() != null) rua = a.getThoroughfare();
        if (a.getSubLocality() != null) bairro = a.getSubLocality();
      } catch (Exception e) {}
      String[] r = post("/report", "token", token, "tipo", tipo, "lat", ""+l.getLatitude(), "lng", ""+l.getLongitude(), "rua", rua, "bairro", bairro);
      new Handler(Looper.getMainLooper()).post(() -> { enviando = false; aviso(r[1]); });
    }).start();
  }
  static String[] post(String rota, String... kv) {
    try {
      JSONObject j = new JSONObject();
      for (int i = 0; i < kv.length; i += 2) j.put(kv[i], kv[i+1]);
      HttpURLConnection c = (HttpURLConnection) new URL(URL_BOT + rota).openConnection();
      c.setConnectTimeout(15000); c.setReadTimeout(20000); c.setDoOutput(true);
      c.getOutputStream().write(j.toString().getBytes("UTF-8"));
      int s = c.getResponseCode();
      Scanner in = new Scanner(s < 400 ? c.getInputStream() : c.getErrorStream(), "UTF-8").useDelimiter("\\A");
      return new String[]{""+s, in.hasNext() ? in.next() : ""};
    } catch (Exception e) { return new String[]{"0","❌ Sem conexão. Confira no grupo antes de repetir"}; }
  }
  public void onLocationChanged(Location l) { local = l; }
  public void onProviderEnabled(String p) {}
  public void onProviderDisabled(String p) {}
  public void onStatusChanged(String p, int s, Bundle b) {}
  public void onDestroy() { lm.removeUpdates(this); wm.removeView(caixa); }
}
