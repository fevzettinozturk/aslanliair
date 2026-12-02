package com.mmdev.aslanliair;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;
import android.os.Handler;
import android.view.Gravity;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Random;

/*
 * ASLANLI AIR - Ucus simulatoru
 * FO Dijital - MM Dev Ekibi - dev.meraklimercek.com.tr
 * Tek dosya, harici kod yok. Gercek 3B projeksiyon, Canvas ile cizilir.
 */
public class MainActivity extends Activity {
    GameView gv;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            try {
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                getWindow().setAttributes(lp);
            } catch (Exception e) {
            }
        }
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        gv = new GameView(this);
        root = new FrameLayout(this);
        root.addView(gv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    FrameLayout root;
    LinearLayout webBox;
    WebView web;
    Handler hnd = new Handler();
    boolean webOpen;

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    void buildWeb() {
        webBox = new LinearLayout(this);
        webBox.setOrientation(LinearLayout.VERTICAL);
        webBox.setBackgroundColor(0xFF071A2B);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(0xFF0B3D3A);
        bar.setPadding(dp(8), dp(4), dp(8), dp(4));
        Button back = new Button(this);
        back.setText("◀ Geri dön");
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                closeWeb();
            }
        });
        TextView tt = new TextView(this);
        tt.setText("Yorum metnin panoda hazır: yorum kutusuna yapıştır, gönder.  ★ Yorum yapana +1000 puan ve Altın Uçak!");
        tt.setTextColor(0xFFFFFFFF);
        tt.setTextSize(12);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tl.leftMargin = dp(10);
        tl.rightMargin = dp(10);
        Button done = new Button(this);
        done.setText("Gönderdim ✓");
        done.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                gv.commentPosted(true);
            }
        });
        bar.addView(back);
        bar.addView(tt, tl);
        bar.addView(done);
        web = new WebView(this);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setLoadWithOverviewMode(true);
        ws.setUseWideViewPort(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        try {
            CookieManager cm = CookieManager.getInstance();
            cm.setAcceptCookie(true);
            cm.setAcceptThirdPartyCookies(web, true);
        } catch (Exception e) {
        }
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                try {
                    String u = r.getUrl().toString();
                    if ("POST".equalsIgnoreCase(r.getMethod()) && u.contains("comment")) {
                        hnd.postDelayed(new Runnable() {
                            public void run() {
                                gv.commentPosted(false);
                            }
                        }, 3000);
                    }
                } catch (Exception e) {
                }
                return null;
            }

            @Override
            public void onPageFinished(WebView v, String u) {
                if (u != null && (u.contains("showComment=") || u.matches(".*#c[0-9]+.*"))) gv.commentPosted(false);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String u) {
                return u == null || !u.startsWith("http");
            }
        });
        webBox.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        webBox.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        webBox.setVisibility(View.GONE);
        root.addView(webBox, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    void openWeb(final String url) {
        runOnUiThread(new Runnable() {
            public void run() {
                try {
                    if (webBox == null) buildWeb();
                    gv.pause();
                    gv.setVisibility(View.INVISIBLE);
                    webBox.setVisibility(View.VISIBLE);
                    webOpen = true;
                    web.loadUrl(url);
                } catch (Throwable e) {
                    webOpen = false;
                    gv.setVisibility(View.VISIBLE);
                    gv.resume();
                    try {
                        Intent in = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                        startActivity(in);
                    } catch (Exception e2) {
                    }
                }
            }
        });
    }

    void closeWeb() {
        if (!webOpen) return;
        webOpen = false;
        try {
            web.loadUrl("about:blank");
        } catch (Exception e) {
        }
        webBox.setVisibility(View.GONE);
        gv.setVisibility(View.VISIBLE);
        gv.resume();
        hideUi();
    }

    void hideUi() {
        try {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        } catch (Exception e) {
        }
    }

    @Override
    public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) hideUi();
    }

    @Override
    protected void onPause() {
        super.onPause();
        gv.pause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!webOpen) gv.resume();
    }

    @Override
    public void onBackPressed() {
        if (webOpen) {
            closeWeb();
            return;
        }
        if (!gv.back()) super.onBackPressed();
    }
}

class GameView extends View {
    static final int SPLASH = 0, MENU = 1, SELECT = 2, PLAY = 3, PAUSED = 4, OVER = 5, WIN = 6, ABOUT = 7, SEFER = 8, MAP = 9, ACSEL = 10, PROFILE = 11, MSEL = 12;
    static final int O_BOX = 0, O_HOUSE = 1, O_CYL = 2, O_PYR = 3, O_TREE = 4, O_PLANE = 5, O_CLOUD = 6;
    static final float G = 9.81f;
    static final float UX = 3400f, UZ = 1600f, TX = -2249f, TZ = -503f;
    static final float NEAR = 1.5f;
    static final String BLOG = "https://dev.meraklimercek.com.tr/2026/11/ucak-oyunu-aslanl-air.html";
    static final float[][] AP = {{0, 0}, {-11973, 381}, {-16433, 21384}};
    static final String[] APN = {"ASLANLI HAVALİMANI", "AKÇAKALE HAVALİMANI", "ŞANLIURFA HAVALİMANI"};
    static final String[] APS = {"Aslanlı", "Akçakale", "Şanlıurfa"};
    static final String[] APC = {"ASL", "AKC", "GNY"};
    static final float CK_X = -15644, CK_Z = -1128, UR_X = -22371, UR_Z = 23545;
    int orgAp, dstAp, selOrg, selDst = 1, selTod;
    float startZ;
    boolean wrongSaid;
    Bitmap mapBmp;
    ArrayList<float[]> geo = new ArrayList<float[]>();
    ArrayList<float[]> bld = new ArrayList<float[]>();
    boolean roadLanded;
    int ac;
    boolean abOn, milDoneSaid;
    static final float PADX = 330f, PADZ = -300f;
    ArrayList<ArrayList<MPoly>> mdls = new ArrayList<ArrayList<MPoly>>();
    float[] acCq = {0.00572f, 0.0030f, 0.0031f, 0.00572f};
    float[] acTA = {3.2f, 18f, 17f, 0f};
    float[] acVT = {190f, 950f, 900f, 190f};
    float[] acCd = {0.03f, 0.012f, 0.013f, 0.03f};
    String[] acName = {"ASLANLI JET", "F-16 FIGHTING FALCON", "F-35 LIGHTNING II", "S-70 BLACK HAWK"};
    String[] acSub = {"Hafif  •  kolay uçuş", "Tek motor  •  Mach 1.4", "Stealth  •  Mach 1.3", "Helikopter  •  havada asılı kal"};
    String[] acDsc = {"Kalkışı kolay, tatlı bir uçak.", "Afterburner'ı aç, ses duvarına yaklaş.", "Ağır ve güçlü, sessiz avcı.", "Dikey kalk, her yere in. Gazı %50'de tut: asılı kalır."};
    ArrayList<float[]> tgl = new ArrayList<float[]>();
    ArrayList<Obj[]> tgOb = new ArrayList<Obj[]>();
    ArrayList<Decal[]> tgDc = new ArrayList<Decal[]>();
    ArrayList<float[]> exl = new ArrayList<float[]>();
    int tgtLeft, fireId = -1;
    static final float TKCX = 2000f, TKCZ = -1500f, TKR = 2500f, TKY = 1300f;
    float fuel = 100, refT, tka, tkx, tky, tkz, tkhd;
    boolean nvg, lowSaid, outSaid, refSaid;
    RadialGradient nvgSh;
    float nvgW;
    float fireT;
    float[] bux = new float[48], buy = new float[48], buz = new float[48], bvx = new float[48], bvy = new float[48], bvz = new float[48], bul = new float[48];
    static final float TKX = -15286, TKZ = -1111;
    byte[] wmask;
    int wx0, wz0, wcols, wrows, wcell;
    java.util.HashMap<Integer, ArrayList<float[]>> roadHash = new java.util.HashMap<Integer, ArrayList<float[]>>();
    static final String TEAM = "https://dev.meraklimercek.com.tr/p/ekip.html";

    class Obj {
        int type, c1, c2, n;
        float x, y, z, w, d, h, rh, rot, cr, sr, range, dist2;
        boolean lit;
    }

    class Decal {
        float[] p;
        int n, col;
        float cx, cz, range, rad = -1;
    }

    class Lt {
        float x, y, z;
        int col, kind;
        float size;
    }

    class Ring {
        float x, y, z, r;
    }

    class MPoly {
        float[] p;
        int n, col, role;
        boolean cull, gear, prop;
        float nx, ny, nz;
    }

    class Label {
        float x, y, z, range;
        String t;
    }

    // ---- genel ----
    int state = SPLASH;
    float W, H, s, F, cx, cy;
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    Path path = new Path();
    RectF rf = new RectF();
    Rect dst = new Rect();
    Random rnd = new Random(7);
    long last = 0;
    boolean active = true;
    float tm, splashT, overT, winT;
    SharedPreferences sp;
    int milKind, rk = 3;
    String pName = "";
    String[] RANKF = {"Pilot Teğmen", "Pilot Üsteğmen", "Pilot Yüzbaşı", "Pilot Binbaşı", "Pilot Yarbay", "Pilot Albay"};
    String[] RANKS = {"Teğmen", "Üsteğmen", "Yüzbaşı", "Binbaşı", "Yarbay", "Albay"};
    String[] milName = {"HEDEF ATIŞ ALANI", "ASLANLI'YI KURTAR", "AKÇAKALE'Yİ KURTAR", "ŞANLIURFA'YI KURTAR"};
    String[] milSub = {"Sahadaki 8 sabit hedefi vur", "Afet bölgesi: 5 noktaya yardım paketi", "Afet bölgesi: 5 noktaya yardım paketi", "Afet bölgesi: 5 noktaya yardım paketi"};
    String[] milDsc = {"Üsten kalk, hedefleri imha et, geri dön", "Köyün üstünden alçak geç, yardım bırak, üsse dön", "Kasabanın üstünden alçak geç, yardım bırak, üsse dön", "Şehrin üstünden alçak geç, yardım bırak, üsse dön"};
    ArrayList<float[]> aid = new ArrayList<float[]>();
    ArrayList<Obj[]> aidOb = new ArrayList<Obj[]>();
    ArrayList<Decal[]> aidDc = new ArrayList<Decal[]>();
    int aidLeft;
    boolean tkoSaid, gearSaid, chatterSaid;
    float chatT;
    String hail() {
        return RANKS[rk] + " " + (pName.length() > 0 ? pName : "Pilot");
    }

    ToneGenerator tg;
    Vibrator vib;
    boolean sound = true, invertY = false;
    int quality = 1;
    Bitmap logo, picMehmet, picKevser;
    BitmapShader shMehmet, shKevser;
    Matrix mat = new Matrix();
    Engine eng = new Engine();

    // ---- gorev ----
    int mission = 1, unlocked = 1;
    boolean supporter;
    int bonus;
    int[] mBest = new int[7], mStars = new int[7];
    String[] mName = {"", "KALKIŞ VE TUR", "ASLANLI TURU", "GECE SEFERİ", "SERBEST UÇUŞ", "SEFER", "ASKERİ GÖREV"};
    String[] mSub = {"", "Gündüz  •  sakin hava", "Gün batımı  •  hafif türbülans", "Gece  •  yan rüzgâr", "Gündüz  •  sınırsız uçuş", "Havalimanları arası", "Ana Jet Üs Komutanlığı"};
    String[] mDesc = {"", "Pist 36'dan kalk, halkalardan geç, üniversiteyi selamla, piste in.",
            "Üniversite üzerinden geç, dağ yamacını dolan, gün batarken in.",
            "Karanlıkta Aslanlı köyü üzerinden geç, pist ışıklarına in.", "Halka yok, süre yok. Havalimanı çevresinde keyfine bak.", "İki havalimanı seç, kalk, hedefe uç, piste in.", "Sahadaki 8 hedefi imha et, üsse dön ve in."};
    float[][][] mRings = {
            {},
            {{0, 200, 2500, 130}, {1500, 300, 3700, 130}, {2800, 380, 2300, 130}, {2800, 380, -300, 130},
                    {1800, 300, -2800, 130}, {0, 170, -3000, 110}, {0, 65, -1800, 90}},
            {{0, 260, 2800, 110}, {3400, 380, 1600, 110}, {4400, 520, -800, 110}, {3000, 500, -3600, 110},
                    {800, 380, -4800, 110}, {0, 170, -3000, 100}, {0, 65, -1800, 85}},
            {{0, 250, 2800, 100}, {-2249, 450, -503, 100}, {-3300, 450, -2300, 100}, {-1700, 380, -3200, 100},
                    {0, 170, -3000, 95}, {0, 65, -1800, 80}},
            {},
            {},
            {}};
    float[][] rings = new float[0][];
    int ringIdx;

    // ---- gun isigi ----
    int tod;
    int skyTop, skyBot, fogCol;
    float fogS, fogE, amb, dif, tintR, tintG, tintB, sunx, suny, sunz, fr, fg, fb;
    boolean lightsOn;
    float windX, windZ, turb;
    float[] starDir = new float[3 * 90];

    // ---- kamera ----
    float cpx, cpy, cpz, rx, ry, rz, ux, uy, uz, fx, fy, fz, camPitch, camRoll, camHd;
    int camMode = 0; // 0 kokpit, 1 dis
    float[] tb = new float[9];
    float[] ax = new float[40], ay = new float[40], az = new float[40];
    float[] bx = new float[40], by = new float[40], bz = new float[40];
    float[] w3 = new float[60];
    float[] w4 = new float[12];

    // ---- ucak ----
    float px, py, pz, hd, gam, alpha, roll, v, thr, gearPos = 1f, gearTarget = 1f;
    int flap = 1;
    boolean onGround, brake;
    float ctlX, ctlY, vs, pitch, propA;
    float[] pb = new float[9];
    int score, landScore, stars;
    float tdSink, atcT, hintT, crashT, shake, stallT, warnBeep, uniMsgT, townMsgT;
    boolean touched, uniSaid, townSaid;
    String atc = "", crashTitle = "", crashMsg = "";
    boolean newBest;
    float[] flapCL = {0f, 0.15f, 0.32f, 0.5f};
    float[] flapCLmax = {0f, 0.15f, 0.35f, 0.55f};
    float[] flapCD = {0f, 0.012f, 0.03f, 0.06f};
    int[] flapDeg = {0, 10, 20, 30};

    // ---- dunya ----
    ArrayList<Obj> world = new ArrayList<Obj>();
    ArrayList<Obj> vis = new ArrayList<Obj>();
    ArrayList<Decal> decals = new ArrayList<Decal>();
    ArrayList<Lt> lights = new ArrayList<Lt>();
    ArrayList<Label> labels = new ArrayList<Label>();
    ArrayList<MPoly> model = new ArrayList<MPoly>();
    Obj[] treePool = new Obj[320];
    int treeN;
    static final int MAXR = 10, MAXRB = 8;
    float[] hA = new float[(2 * MAXR + 2) * (2 * MAXR + 2)];
    float[] hB = new float[(2 * MAXRB + 2) * (2 * MAXRB + 2)];
    int[] ordA, ordB;
    float[] mwAll;
    float[] mdist;
    int[] msort;
    int[] mcol;
    boolean[] mdraw;
    Comparator<Obj> cmp = new Comparator<Obj>() {
        public int compare(Obj a, Obj b) {
            return Float.compare(b.dist2, a.dist2);
        }
    };

    // ---- dokunmatik ----
    boolean[] pd = new boolean[16];
    float[] pxs = new float[16], pys = new float[16];
    int stickId = -1, thrId = -1;
    float stickX0, stickY0;
    boolean pBrake;

    static float fsin(float a) {
        return (float) Math.sin(a);
    }

    static float fcos(float a) {
        return (float) Math.cos(a);
    }

    static float fsqrt(float a) {
        return (float) Math.sqrt(a);
    }

    static float fatan2(float a, float b) {
        return (float) Math.atan2(a, b);
    }

    float clamp(float v, float a, float b) {
        return v < a ? a : (v > b ? b : v);
    }

    float clamp01(float v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    float smooth(float t) {
        t = clamp01(t);
        return t * t * (3 - 2 * t);
    }

    int mix(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    // ---------------- KURULUM ----------------

    GameView(Context c) {
        super(c);
        sp = c.getSharedPreferences("aair", Context.MODE_PRIVATE);
        rk = sp.getInt("rk", 3);
        pName = sp.getString("pn", "");
        sound = sp.getBoolean("snd", true);
        invertY = sp.getBoolean("inv", false);
        quality = sp.getInt("q", 1);
        unlocked = Math.max(1, Math.min(3, sp.getInt("unl", 1)));
        supporter = sp.getBoolean("sup", false);
        bonus = sp.getInt("bon", 0);
        if (supporter) unlocked = 3;
        for (int i = 1; i <= 6; i++) {
            mBest[i] = sp.getInt("b" + i, 0);
            mStars[i] = sp.getInt("s" + i, 0);
        }
        try {
            tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 55);
        } catch (Exception e) {
            tg = null;
        }
        try {
            vib = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        } catch (Exception e) {
            vib = null;
        }
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setStrokeCap(Paint.Cap.ROUND);
        try {
            logo = BitmapFactory.decodeResource(getResources(), R.drawable.ic_launcher);
        } catch (Exception e) {
            logo = null;
        }
        try {
            picMehmet = BitmapFactory.decodeResource(getResources(), R.drawable.dev_mehmet);
            picKevser = BitmapFactory.decodeResource(getResources(), R.drawable.dev_kevser);
            if (picMehmet != null)
                shMehmet = new BitmapShader(picMehmet, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            if (picKevser != null)
                shKevser = new BitmapShader(picKevser, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        } catch (Exception e) {
            picMehmet = null;
            picKevser = null;
        }
        Random sr = new Random(21);
        for (int i = 0; i < 90; i++) {
            float a = sr.nextFloat() * 6.283f, e = 0.08f + sr.nextFloat() * 1.4f;
            starDir[3 * i] = fcos(e) * fsin(a);
            starDir[3 * i + 1] = fsin(e);
            starDir[3 * i + 2] = fcos(e) * fcos(a);
        }
        for (int i = 0; i < treePool.length; i++) treePool[i] = new Obj();
        buildOrders();
        buildModels();
        loadGeo();
        buildWorld();
        applyTod(0);
        resetFlight();
        setMenuCam();
    }

    void pause() {
        active = false;
        eng.stop();
        if (state == PLAY) state = PAUSED;
        for (int i = 0; i < 16; i++) pd[i] = false;
        stickId = -1;
        thrId = -1;
        pBrake = false;
    }

    void resume() {
        active = true;
        last = 0;
        if (sound) eng.start();
        postInvalidateOnAnimation();
    }

    boolean back() {
        if (state == PROFILE) {
            state = MENU;
            return true;
        }
        if (state == ACSEL) {
            state = PROFILE;
            return true;
        }
        if (state == MSEL) {
            state = ACSEL;
            return true;
        }
        if (state == ABOUT || state == SELECT) {
            state = MENU;
            return true;
        }
        if (state == SEFER) {
            state = SELECT;
            return true;
        }
        if (state == MAP) {
            state = PAUSED;
            return true;
        }
        if (state == SPLASH) {
            state = MENU;
            return true;
        }
        if (state == PLAY) {
            state = PAUSED;
            return true;
        }
        if (state == PAUSED || state == OVER || state == WIN) {
            state = mission == 6 ? MSEL : SELECT;
            return true;
        }
        return false;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        W = w;
        H = h;
        s = Math.min(W / 1280f, H / 720f);
        F = W * 0.58f;
        cx = W / 2f;
        cy = H * 0.5f;
    }

    void applyTod(int t) {
        tod = t;
        if (t == 0) {
            skyTop = 0xFF2E73C9;
            skyBot = 0xFFC3DBEC;
            fogCol = 0xFFC3DBEC;
            fogS = 1500;
            fogE = 17000;
            amb = 0.58f;
            dif = 0.62f;
            tintR = 1f;
            tintG = 1f;
            tintB = 1f;
            sunx = 0.42f;
            suny = 0.78f;
            sunz = 0.46f;
            lightsOn = false;
        } else if (t == 1) {
            skyTop = 0xFF2B3F7A;
            skyBot = 0xFFFFB27A;
            fogCol = 0xFFE9A67B;
            fogS = 1200;
            fogE = 15000;
            amb = 0.48f;
            dif = 0.62f;
            tintR = 1.08f;
            tintG = 0.9f;
            tintB = 0.76f;
            sunx = -0.85f;
            suny = 0.2f;
            sunz = 0.35f;
            lightsOn = true;
        } else {
            skyTop = 0xFF03060F;
            skyBot = 0xFF182440;
            fogCol = 0xFF111A2D;
            fogS = 500;
            fogE = 9500;
            amb = 0.30f;
            dif = 0.14f;
            tintR = 0.62f;
            tintG = 0.7f;
            tintB = 0.95f;
            sunx = -0.4f;
            suny = 0.7f;
            sunz = 0.3f;
            lightsOn = true;
        }
        float l = fsqrt(sunx * sunx + suny * suny + sunz * sunz);
        sunx /= l;
        suny /= l;
        sunz /= l;
        fr = (fogCol >> 16) & 255;
        fg = (fogCol >> 8) & 255;
        fb = fogCol & 255;
    }

    // ---------------- 3B MATEMATIK ----------------

    void basis(float h, float pit, float rol, float[] o) {
        float ch = fcos(h), sh = fsin(h), cp = fcos(pit), sp2 = fsin(pit);
        float fx0 = sh * cp, fy0 = sp2, fz0 = ch * cp;
        float r0x = ch, r0y = 0, r0z = -sh;
        float u0x = fy0 * r0z - fz0 * r0y;
        float u0y = fz0 * r0x - fx0 * r0z;
        float u0z = fx0 * r0y - fy0 * r0x;
        float cr = fcos(rol), sr = fsin(rol);
        o[0] = r0x * cr - u0x * sr;
        o[1] = r0y * cr - u0y * sr;
        o[2] = r0z * cr - u0z * sr;
        o[3] = u0x * cr + r0x * sr;
        o[4] = u0y * cr + r0y * sr;
        o[5] = u0z * cr + r0z * sr;
        o[6] = fx0;
        o[7] = fy0;
        o[8] = fz0;
    }

    void setCam(float x, float y, float z, float h, float pit, float rol) {
        cpx = x;
        cpy = y;
        cpz = z;
        basis(h, pit, rol, tb);
        rx = tb[0];
        ry = tb[1];
        rz = tb[2];
        ux = tb[3];
        uy = tb[4];
        uz = tb[5];
        fx = tb[6];
        fy = tb[7];
        fz = tb[8];
        camPitch = pit;
        camRoll = rol;
        camHd = h;
    }

    float fogK(float d) {
        float t = (d - fogS) / (fogE - fogS);
        if (t <= 0) return 0;
        if (t > 1) t = 1;
        return t * t * 0.95f;
    }

    int lit(int col, float lt, float dist) {
        int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
        float rr = Math.min(255f, r * lt * tintR), gg = Math.min(255f, g * lt * tintG), bb = Math.min(255f, b * lt * tintB);
        float f = fogK(dist);
        rr += (fr - rr) * f;
        gg += (fg - gg) * f;
        bb += (fb - bb) * f;
        return 0xFF000000 | ((int) rr << 16) | ((int) gg << 8) | (int) bb;
    }

    float light(float nx, float ny, float nz) {
        float d = nx * sunx + ny * suny + nz * sunz;
        return amb + dif * (d > 0 ? d : 0);
    }

    // dunya noktalarini kameraya cevirip kirp + ciz
    float[] gqx = new float[40], gqy = new float[40], gqz = new float[40];

    float gval(int pl, int i, float g) {
        if (pl == 0) return g * bz[i] - bx[i];
        if (pl == 1) return g * bz[i] + bx[i];
        if (pl == 2) return g * bz[i] - by[i];
        return g * bz[i] + by[i];
    }

    int guardClip(int m) {
        float g = 2500f / F;
        for (int pl = 0; pl < 4; pl++) {
            int o = 0;
            for (int i = 0; i < m; i++) {
                int j = (i + 1) % m;
                float fi = gval(pl, i, g), fj = gval(pl, j, g);
                if (fi >= 0) {
                    gqx[o] = bx[i];
                    gqy[o] = by[i];
                    gqz[o] = bz[i];
                    o++;
                }
                if ((fi >= 0) != (fj >= 0) && o < 38) {
                    float tt = fi / (fi - fj);
                    gqx[o] = bx[i] + (bx[j] - bx[i]) * tt;
                    gqy[o] = by[i] + (by[j] - by[i]) * tt;
                    gqz[o] = bz[i] + (bz[j] - bz[i]) * tt;
                    o++;
                }
            }
            m = o;
            if (m < 3) return 0;
            System.arraycopy(gqx, 0, bx, 0, m);
            System.arraycopy(gqy, 0, by, 0, m);
            System.arraycopy(gqz, 0, bz, 0, m);
        }
        return m;
    }

    void poly3(Canvas c, float[] w, int n, int color) {
        for (int i = 0; i < n; i++) {
            float dx = w[3 * i] - cpx, dy = w[3 * i + 1] - cpy, dz = w[3 * i + 2] - cpz;
            ax[i] = dx * rx + dy * ry + dz * rz;
            ay[i] = dx * ux + dy * uy + dz * uz;
            az[i] = dx * fx + dy * fy + dz * fz;
        }
        int m = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float zi = az[i], zj = az[j];
            boolean ai = zi >= NEAR, aj = zj >= NEAR;
            if (ai) {
                bx[m] = ax[i];
                by[m] = ay[i];
                bz[m] = zi;
                m++;
            }
            if (ai != aj) {
                float t = (NEAR - zi) / (zj - zi);
                bx[m] = ax[i] + (ax[j] - ax[i]) * t;
                by[m] = ay[i] + (ay[j] - ay[i]) * t;
                bz[m] = NEAR;
                m++;
            }
        }
        if (m < 3) return;
        boolean big = false;
        for (int k = 0; k < m; k++) {
            float inv = F / bz[k];
            if (Math.abs(bx[k] * inv) > 2500f || Math.abs(by[k] * inv) > 2500f) {
                big = true;
                break;
            }
        }
        if (big) {
            m = guardClip(m);
            if (m < 3) return;
        }
        float minx = 1e9f, maxx = -1e9f, miny = 1e9f, maxy = -1e9f;
        path.reset();
        for (int k = 0; k < m; k++) {
            float sx = cx + bx[k] / bz[k] * F, sy = cy - by[k] / bz[k] * F;
            if (sx > 30000) sx = 30000;
            if (sx < -30000) sx = -30000;
            if (sy > 30000) sy = 30000;
            if (sy < -30000) sy = -30000;
            if (sx < minx) minx = sx;
            if (sx > maxx) maxx = sx;
            if (sy < miny) miny = sy;
            if (sy > maxy) maxy = sy;
            if (k == 0) path.moveTo(sx, sy);
            else path.lineTo(sx, sy);
        }
        if (maxx < 0 || minx > W || maxy < 0 || miny > H) return;
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(color);
        c.drawPath(path, p);
    }

    // tek nokta projeksiyonu: sonuc pj[0]=x pj[1]=y pj[2]=z (kamera derinligi)
    float[] pj = new float[3];

    boolean proj(float x, float y, float z) {
        float dx = x - cpx, dy = y - cpy, dz = z - cpz;
        float zc = dx * fx + dy * fy + dz * fz;
        if (zc < NEAR) return false;
        float xc = dx * rx + dy * ry + dz * rz, yc = dx * ux + dy * uy + dz * uz;
        pj[0] = cx + xc / zc * F;
        pj[1] = cy - yc / zc * F;
        pj[2] = zc;
        return true;
    }

    // ---------------- ARAZI ----------------

    float hash(int x, int z) {
        int h = x * 374761393 + z * 668265263 + 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        return (h & 0xFFFF) / 65535f;
    }

    float vnoise(float x, float z) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
        float fx0 = x - xi, fz0 = z - zi;
        fx0 = fx0 * fx0 * (3 - 2 * fx0);
        fz0 = fz0 * fz0 * (3 - 2 * fz0);
        float a = hash(xi, zi), b = hash(xi + 1, zi), c2 = hash(xi, zi + 1), d = hash(xi + 1, zi + 1);
        return a + (b - a) * fx0 + (c2 - a) * fz0 + (a - b - c2 + d) * fx0 * fz0;
    }

    float fbm(float x, float z) {
        float a = 0.5f, sum = 0, f = 1;
        for (int k = 0; k < 4; k++) {
            sum += a * vnoise(x * f, z * f);
            f *= 2.03f;
            a *= 0.5f;
        }
        return sum / 0.9375f;
    }

    float dist2d(float x, float z, float x2, float z2) {
        float dx = x - x2, dz = z - z2;
        return fsqrt(dx * dx + dz * dz);
    }

    float apDist(float x, float z) {
        float m = 1e9f;
        for (int i = 0; i < AP.length; i++) {
            float d = dist2d(x, z, AP[i][0], AP[i][1]);
            if (d < m) m = d;
        }
        return m;
    }

    float rough(float x, float z) {
        return 0.10f + 0.55f * smooth((z - (UR_Z - 4000)) / 8000f);
    }

    float flatW(float x, float z) {
        float fa = 1 - smooth((apDist(x, z) - 2300) / 1500f);
        float fu = 1 - smooth((dist2d(x, z, UX, UZ) - 650) / 450f);
        float ft = 1 - smooth((dist2d(x, z, TX, TZ) - 700) / 500f);
        float fc = 1 - smooth((dist2d(x, z, CK_X, CK_Z) - 1500) / 600f);
        float fr = 1 - smooth((dist2d(x, z, UR_X, UR_Z) - 2500) / 900f);
        return Math.max(Math.max(fa, fu), Math.max(ft, Math.max(fc, fr)));
    }

    float lake(float x, float z, float lx, float lz, float r) {
        float d = dist2d(x, z, lx, lz);
        return d >= r ? 0 : smooth(1 - d / r);
    }

    float waterAt(float x, float z) {
        if (wmask == null) return 0;
        float gx = (x - wx0) / wcell - 0.5f, gz = (z - wz0) / wcell - 0.5f;
        int i = (int) Math.floor(gx), j = (int) Math.floor(gz);
        if (i < 0 || j < 0 || i >= wcols - 1 || j >= wrows - 1) return 0;
        float fx = gx - i, fz = gz - j;
        float a = wmask[j * wcols + i], b = wmask[j * wcols + i + 1], c2 = wmask[(j + 1) * wcols + i], d = wmask[(j + 1) * wcols + i + 1];
        return a + (b - a) * fx + (c2 - a) * fz + (a - b - c2 + d) * fx * fz;
    }

    void loadGeo() {
        try {
            java.io.DataInputStream in = new java.io.DataInputStream(new java.io.BufferedInputStream(getContext().getAssets().open("harita_su.bin")));
            wx0 = in.readInt();
            wz0 = in.readInt();
            wcell = in.readInt();
            wcols = in.readInt();
            wrows = in.readInt();
            wmask = new byte[wcols * wrows];
            in.readFully(wmask);
            in.close();
        } catch (Exception e) {
            wmask = null;
        }
        try {
            java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(getContext().getAssets().open("harita_yol.txt"), "UTF-8"));
            String ln;
            while ((ln = br.readLine()) != null) {
                String[] pr = ln.trim().split(" ");
                if (pr.length < 5) continue;
                float[] f = new float[pr.length];
                f[0] = pr[0].charAt(0);
                for (int i = 1; i < pr.length; i++) f[i] = Integer.parseInt(pr[i]);
                geo.add(f);
            }
            br.close();
        } catch (Exception e) {
        }
        try {
            java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(getContext().getAssets().open("harita_bina.txt"), "UTF-8"));
            String ln;
            while ((ln = br.readLine()) != null) {
                String[] pr = ln.trim().split(" ");
                if (pr.length < 5) continue;
                bld.add(new float[]{Float.parseFloat(pr[0]), Float.parseFloat(pr[1]), Float.parseFloat(pr[2]), Float.parseFloat(pr[3]), Float.parseFloat(pr[4])});
            }
            br.close();
        } catch (Exception e) {
        }
    }

    int hkey(int cx, int cz) {
        return cx * 7919 + cz;
    }

    boolean roadNear(float x, float z, float r) {
        int cx = (int) Math.floor(x / 500f), cz = (int) Math.floor(z / 500f);
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                ArrayList<float[]> l = roadHash.get(hkey(cx + i, cz + j));
                if (l == null) continue;
                for (int k = 0; k < l.size(); k++) {
                    float[] sg = l.get(k);
                    float dx = sg[2] - sg[0], dz = sg[3] - sg[1];
                    float len2 = dx * dx + dz * dz;
                    float tt = len2 < 1e-3f ? 0 : clamp(((x - sg[0]) * dx + (z - sg[1]) * dz) / len2, 0f, 1f);
                    float qx = sg[0] + dx * tt - x, qz = sg[1] + dz * tt - z;
                    if (qx * qx + qz * qz < (r + sg[4]) * (r + sg[4])) return true;
                }
            }
        return false;
    }

    boolean roadLand(float x, float z) {
        int cx = (int) Math.floor(x / 500f), cz = (int) Math.floor(z / 500f);
        ArrayList<float[]> l = roadHash.get(hkey(cx, cz));
        if (l == null) return false;
        for (int k = 0; k < l.size(); k++) {
            float[] sg = l.get(k);
            if (sg[4] < 4f) continue;
            float dx = sg[2] - sg[0], dz = sg[3] - sg[1];
            float len2 = dx * dx + dz * dz;
            float tt = len2 < 1e-3f ? 0 : clamp(((x - sg[0]) * dx + (z - sg[1]) * dz) / len2, 0f, 1f);
            float qx = sg[0] + dx * tt - x, qz = sg[1] + dz * tt - z;
            float rr = sg[4] + 3f;
            if (qx * qx + qz * qz < rr * rr) return true;
        }
        return false;
    }

    void roadSegF(float x1, float z1, float x2, float z2, float wd, int col, float range) {
        float dx = x2 - x1, dz = z2 - z1;
        float len = fsqrt(dx * dx + dz * dz);
        if (len < 1) return;
        int pieces = Math.max(1, (int) (len / 250f));
        float nx = -dz / len * wd / 2, nz = dx / len * wd / 2;
        for (int k = 0; k < pieces; k++) {
            float ax0 = x1 + dx * k / pieces, az0 = z1 + dz * k / pieces;
            float bx0 = x1 + dx * (k + 1) / pieces, bz0 = z1 + dz * (k + 1) / pieces;
            Decal d = new Decal();
            d.n = 4;
            d.p = new float[]{ax0 + nx, terrainH(ax0 + nx, az0 + nz) + 0.12f, az0 + nz,
                    bx0 + nx, terrainH(bx0 + nx, bz0 + nz) + 0.12f, bz0 + nz,
                    bx0 - nx, terrainH(bx0 - nx, bz0 - nz) + 0.12f, bz0 - nz,
                    ax0 - nx, terrainH(ax0 - nx, az0 - nz) + 0.12f, az0 - nz};
            d.col = col;
            d.cx = (ax0 + bx0) / 2;
            d.cz = (az0 + bz0) / 2;
            d.range = range;
            decals.add(d);
        }
    }

    void buildGeo() {
        for (int g = 0; g < geo.size(); g++) {
            float[] f = geo.get(g);
            char cl = (char) f[0];
            float wd, rg;
            int col = 0xFF4B4B51;
            if (cl == 'm') {
                wd = 18;
                rg = 9000;
            } else if (cl == 't') {
                wd = 16;
                rg = 9000;
            } else if (cl == 'p') {
                wd = 14;
                rg = 7000;
            } else if (cl == 's') {
                wd = 11;
                rg = 5000;
            } else if (cl == 'y') {
                wd = 8;
                rg = 2600;
            } else if (cl == 'e') {
                wd = 6;
                rg = 1900;
                col = 0xFF68686E;
            } else if (cl == 'k') {
                wd = 4;
                rg = 1300;
                col = 0xFFA8946B;
            } else if (cl == 'v') {
                wd = 4;
                rg = 1000;
                col = 0xFF74747A;
            } else if (cl == 'r') {
                wd = 45;
                rg = 8000;
                col = 0xFF3F7FA8;
            } else {
                wd = 14;
                rg = 4500;
                col = 0xFF4F8FB5;
            }
            for (int i = 1; i + 3 < f.length; i += 2) {
                if (cl == 'r') roadSegF(f[i], f[i + 1], f[i + 2], f[i + 3], 110, 0xFF5E8A3A, 8000);
                roadSegF(f[i], f[i + 1], f[i + 2], f[i + 3], wd, col, rg);
                if (cl != 'r' && cl != 'c') {
                    float dx = f[i + 2] - f[i], dz = f[i + 3] - f[i + 1];
                    float len = fsqrt(dx * dx + dz * dz);
                    int st = Math.max(1, (int) (len / 250f));
                    for (int k = 0; k < st; k++) {
                        float[] sg = {f[i] + dx * k / st, f[i + 1] + dz * k / st, f[i] + dx * (k + 1) / st, f[i + 1] + dz * (k + 1) / st, wd / 2};
                        float mx = (sg[0] + sg[2]) / 2, mz = (sg[1] + sg[3]) / 2;
                        int key = hkey((int) Math.floor(mx / 500f), (int) Math.floor(mz / 500f));
                        ArrayList<float[]> l = roadHash.get(key);
                        if (l == null) {
                            l = new ArrayList<float[]>();
                            roadHash.put(key, l);
                        }
                        l.add(sg);
                    }
                }
            }
        }
    }

    void roadVillages() {
        Random vr = new Random(1234);
        int[] wcl = {0xFFE0D5B8, 0xFFC9B79C, 0xFFD7CCC8, 0xFFE8E0C8, 0xFFCFD8DC, 0xFFF1E4D3};
        int[] rcl = {0xFFB5442E, 0xFF8D3B2A, 0xFF6D4C41, 0xFFA1432C, 0xFF455A64};
        ArrayList<float[]> cand = new ArrayList<float[]>();
        for (int g = 0; g < geo.size(); g++) {
            float[] f = geo.get(g);
            if (f[0] != 's' && f[0] != 'y') continue;
            for (int i = 1; i + 3 < f.length; i += 2)
                cand.add(new float[]{(f[i] + f[i + 2]) / 2, (f[i + 1] + f[i + 3]) / 2, f[i + 2] - f[i], f[i + 3] - f[i + 1]});
        }
        Collections.shuffle(cand, vr);
        ArrayList<float[]> done = new ArrayList<float[]>();
        for (int q = 0; q < cand.size() && done.size() < 70; q++) {
            float[] c0 = cand.get(q);
            float h = terrainH(c0[0], c0[1]);
            if (h < 3 || h > 220 || flatW(c0[0], c0[1]) > 0.01f) continue;
            boolean far = true;
            for (int k = 0; k < done.size(); k++)
                if (dist2d(done.get(k)[0], done.get(k)[1], c0[0], c0[1]) < 2200) {
                    far = false;
                    break;
                }
            if (!far) continue;
            float len = fsqrt(c0[2] * c0[2] + c0[3] * c0[3]);
            if (len < 1) continue;
            done.add(c0);
            float dxn = c0[2] / len, dzn = c0[3] / len, nx = -dzn, nz = dxn;
            for (int k = 0; k < 14; k++) {
                float along = (vr.nextFloat() - 0.5f) * 260, side = (vr.nextBoolean() ? 1 : -1) * (16 + vr.nextFloat() * 34);
                float x = c0[0] + dxn * along + nx * side, z = c0[1] + dzn * along + nz * side;
                float hh = terrainH(x, z);
                if (hh < 3 || hh > 220) continue;
                addHouse(x, z, 10 + vr.nextInt(6), 9 + vr.nextInt(4), 5.5f, 3.5f, vr.nextFloat() * 3.14f, wcl[vr.nextInt(wcl.length)], rcl[vr.nextInt(5)], true);
            }
        }
    }

    float terrainH(float x, float z) {
        float n = fbm(x * 0.00042f, z * 0.00042f);
        float rg = rough(x, z);
        float mount = 0;
        float dc = dist2d(x, z, -18000, 8000);
        float mw = smooth((dc - 38000) / 9000f);
        if (mw > 0) {
            float m = fbm(x * 0.00022f + 11.3f, z * 0.00022f - 4.7f);
            mount = Math.max(0, m - 0.45f) * 3200f * mw;
        }
        float h = 14 + rg * 60 + (n - 0.5f) * 210 * rg + mount;
        float lk = waterAt(x, z);
        if (lk > 0) h = h * (1 - lk) - 12 * lk;
        float f = flatW(x, z);
        h = h * (1 - f);
        return h > 0 ? h : 0;
    }

    int[] makeOrder(int r) {
        ArrayList<int[]> l = new ArrayList<int[]>();
        for (int i = -r; i <= r; i++)
            for (int j = -r; j <= r; j++) l.add(new int[]{i, j});
        Collections.sort(l, new Comparator<int[]>() {
            public int compare(int[] a, int[] b) {
                return (b[0] * b[0] + b[1] * b[1]) - (a[0] * a[0] + a[1] * a[1]);
            }
        });
        int[] o = new int[l.size() * 2];
        for (int k = 0; k < l.size(); k++) {
            o[2 * k] = l.get(k)[0];
            o[2 * k + 1] = l.get(k)[1];
        }
        return o;
    }

    void buildOrders() {
        ordA = makeOrder(MAXR);
        ordB = makeOrder(MAXRB);
    }

    int[] fieldCols = {0xFF8C7B4B, 0xFFB09A58, 0xFF6F8A3F, 0xFFA48C5A, 0xFF5F7D35, 0xFFC2B07A};

    int shade(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f)), g = Math.min(255, (int) (((c >> 8) & 255) * f)), b = Math.min(255, (int) ((c & 255) * f));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    int landColor(float x, float z, float h, float flat) {
        int base;
        if (flat > 0.55f) {
            base = 0xFF6E8B3A;
            float dd = apDist(x, z);
            if (dd > 2300) {
                float q = hash((int) Math.floor(x / 140f), (int) Math.floor(z / 140f));
                base = mix(0xFFB9AC8E, fieldCols[(int) (q * 5.99f)], 0.25f);
            }
        } else {
            float q = vnoise(x * 0.0011f, z * 0.0011f);
            float q2 = hash((int) Math.floor(x / 420f), (int) Math.floor(z / 420f));
            int k = (int) ((q * 0.6f + q2 * 0.4f) * 5.99f);
            base = fieldCols[Math.max(0, Math.min(5, k))];
            float fo = fbm(x * 0.0009f + 5, z * 0.0009f + 9);
            if (fo > 0.58f) base = mix(base, 0xFF3F6330, clamp01((fo - 0.58f) * 6f));
            float rgc = rough(x, z);
            if (rgc > 0.2f) base = mix(base, 0xFFB79B6B, clamp01((rgc - 0.2f) * 1.6f) * (0.4f + 0.4f * vnoise(x * 0.0007f, z * 0.0007f)));
        }
        base = shade(base, 0.88f + 0.2f * hash((int) Math.floor(x / 300f) + 5, (int) Math.floor(z / 300f) - 7));
        if (h > 160) base = mix(base, 0xFF8A8478, clamp01((h - 160) / 220f));
        if (h > 560) base = mix(base, 0xFFEDEDED, clamp01((h - 560) / 180f));
        if (h < 5 && flat < 0.5f) base = mix(base, 0xFFD6C48C, clamp01((5 - h) / 4f));
        return base;
    }

    float[] tq = new float[12];

    void drawTerrainLevel(Canvas c, float cs, int maxr, int rad, float[] hb, int[] ord, int skip, float lift) {
        int span = 2 * maxr + 2;
        int ci = (int) Math.floor(cpx / cs), cj = (int) Math.floor(cpz / cs);
        for (int j = -rad; j <= rad + 1; j++)
            for (int i = -rad; i <= rad + 1; i++)
                hb[(i + maxr) + (j + maxr) * span] = terrainH((ci + i) * cs, (cj + j) * cs);
        int n = ord.length / 2;
        for (int k = 0; k < n; k++) {
            int i = ord[2 * k], j = ord[2 * k + 1];
            if (Math.abs(i) > rad || Math.abs(j) > rad) continue;
            if (skip >= 0 && Math.abs(i) <= skip && Math.abs(j) <= skip) continue;
            float x0 = (ci + i) * cs, z0 = (cj + j) * cs;
            float h00 = hb[(i + maxr) + (j + maxr) * span], h10 = hb[(i + 1 + maxr) + (j + maxr) * span];
            float h01 = hb[(i + maxr) + (j + 1 + maxr) * span], h11 = hb[(i + 1 + maxr) + (j + 1 + maxr) * span];
            float hv = (h00 + h10 + h01 + h11) * 0.25f;
            float mx = x0 + cs / 2, mz = z0 + cs / 2;
            float dx = mx - cpx, dy = hv - cpy, dz = mz - cpz;
            float zc = dx * fx + dy * fy + dz * fz;
            if (zc < -cs * 1.2f) continue;
            float dist = fsqrt(dx * dx + dy * dy + dz * dz);
            int col;
            float lt;
            boolean water = (h00 + h10 + h01 + h11) < 0.6f && flatW(mx, mz) < 0.3f;
            if (water) {
                col = 0xFF2F6F9A;
                lt = amb + dif * 0.5f;
            } else {
                float flat = flatW(mx, mz);
                col = landColor(mx, mz, hv, flat);
                float sxh = ((h10 - h00) + (h11 - h01)) / (2 * cs);
                float szh = ((h01 - h00) + (h11 - h10)) / (2 * cs);
                float nl = fsqrt(sxh * sxh + szh * szh + 1);
                lt = light(-sxh / nl, 1f / nl, -szh / nl);
            }
            tq[0] = x0;
            tq[1] = h00 - lift;
            tq[2] = z0;
            tq[3] = x0 + cs;
            tq[4] = h10 - lift;
            tq[5] = z0;
            tq[6] = x0 + cs;
            tq[7] = h11 - lift;
            tq[8] = z0 + cs;
            tq[9] = x0;
            tq[10] = h01 - lift;
            tq[11] = z0 + cs;
            poly3(c, tq, 4, lit(col, lt, dist));
        }
    }

    boolean occluded(float x, float y, float z) {
        for (int k = 1; k <= 6; k++) {
            float t = k / 7f;
            float sx = cpx + (x - cpx) * t, sy = cpy + (y - cpy) * t, sz = cpz + (z - cpz) * t;
            if (terrainH(sx, sz) > sy + 1) return true;
        }
        return false;
    }

    // ---------------- DUNYA KURMA ----------------

    float gox, goz;

    void quadD(float x0, float z0, float x1, float z1, int col, float range) {
        x0 += gox;
        x1 += gox;
        z0 += goz;
        z1 += goz;
        float xa = Math.min(x0, x1), xb = Math.max(x0, x1), za = Math.min(z0, z1), zb = Math.max(z0, z1);
        Decal d = new Decal();
        d.n = 4;
        d.p = new float[]{xa, terrainH(xa, za) + 0.15f, za, xb, terrainH(xb, za) + 0.15f, za, xb, terrainH(xb, zb) + 0.15f, zb,
                xa, terrainH(xa, zb) + 0.15f, zb};
        d.col = col;
        d.cx = (xa + xb) / 2;
        d.cz = (za + zb) / 2;
        d.range = range;
        decals.add(d);
    }

    void quadR(float cxq, float czq, float hw, float hd2, float ang, int col, float range) {
        float ca = fcos(ang), sa = fsin(ang);
        float[] lx = {-hw, hw, hw, -hw}, lz = {-hd2, -hd2, hd2, hd2};
        Decal d = new Decal();
        d.n = 4;
        d.p = new float[12];
        for (int i = 0; i < 4; i++) {
            float wx = cxq + lx[i] * ca - lz[i] * sa, wz = czq + lx[i] * sa + lz[i] * ca;
            d.p[3 * i] = wx;
            d.p[3 * i + 1] = terrainH(wx, wz) + 0.15f;
            d.p[3 * i + 2] = wz;
        }
        d.col = col;
        d.cx = cxq;
        d.cz = czq;
        d.range = range;
        decals.add(d);
    }

    void roadSeg(float x1, float z1, float x2, float z2, float wd, int col, float range) {
        x1 += gox;
        x2 += gox;
        z1 += goz;
        z2 += goz;
        float dx = x2 - x1, dz = z2 - z1;
        float len = fsqrt(dx * dx + dz * dz);
        int pieces = Math.max(1, (int) (len / 120f));
        float nx = -dz / len * wd / 2, nz = dx / len * wd / 2;
        for (int k = 0; k < pieces; k++) {
            float ax0 = x1 + dx * k / pieces, az0 = z1 + dz * k / pieces;
            float bx0 = x1 + dx * (k + 1) / pieces, bz0 = z1 + dz * (k + 1) / pieces;
            Decal d = new Decal();
            d.n = 4;
            d.p = new float[]{ax0 + nx, terrainH(ax0 + nx, az0 + nz) + 0.12f, az0 + nz,
                    bx0 + nx, terrainH(bx0 + nx, bz0 + nz) + 0.12f, bz0 + nz,
                    bx0 - nx, terrainH(bx0 - nx, bz0 - nz) + 0.12f, bz0 - nz,
                    ax0 - nx, terrainH(ax0 - nx, az0 - nz) + 0.12f, az0 - nz};
            d.col = col;
            d.cx = (ax0 + bx0) / 2;
            d.cz = (az0 + bz0) / 2;
            d.range = range;
            decals.add(d);
        }
    }

    void roadPath(float[] pts, float wd, int col, float range) {
        for (int i = 0; i + 3 < pts.length; i += 2)
            roadSeg(pts[i], pts[i + 1], pts[i + 2], pts[i + 3], wd, col, range);
    }

    void digit(int dgt, float x0, float z0, float w, float h, float t, float ccx, float ccz, boolean flip, int col) {
        int[] mask = {0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F};
        int m = mask[dgt];
        float[][] seg = {
                {x0, z0 + h - t, x0 + w, z0 + h},
                {x0 + w - t, z0 + h / 2, x0 + w, z0 + h},
                {x0 + w - t, z0, x0 + w, z0 + h / 2},
                {x0, z0, x0 + w, z0 + t},
                {x0, z0, x0 + t, z0 + h / 2},
                {x0, z0 + h / 2, x0 + t, z0 + h},
                {x0, z0 + h / 2 - t / 2, x0 + w, z0 + h / 2 + t / 2}};
        for (int k = 0; k < 7; k++) {
            if ((m & (1 << k)) == 0) continue;
            float a = seg[k][0], b = seg[k][1], c2 = seg[k][2], d = seg[k][3];
            if (flip) {
                a = 2 * ccx - a;
                c2 = 2 * ccx - c2;
                b = 2 * ccz - b;
                d = 2 * ccz - d;
            }
            quadD(a, b, c2, d, col, 2600);
        }
    }

    void fin(Obj o) {
        o.cr = fcos(o.rot);
        o.sr = fsin(o.rot);
        float sz = Math.max(Math.max(o.w, o.d), o.h);
        o.range = clamp(sz * 70f, 1600f, 13000f);
        world.add(o);
    }

    Obj addBox(float x, float z, float w, float d, float h, float rot, int c1, int c2, boolean litw) {
        x += gox;
        z += goz;
        Obj o = new Obj();
        o.type = O_BOX;
        o.x = x;
        o.z = z;
        o.y = terrainH(x, z);
        o.w = w;
        o.d = d;
        o.h = h;
        o.rot = rot;
        o.c1 = c1;
        o.c2 = c2;
        o.lit = litw;
        fin(o);
        return o;
    }

    Obj addHouse(float x, float z, float w, float d, float h, float rh, float rot, int c1, int c2, boolean litw) {
        Obj o = addBox(x, z, w, d, h, rot, c1, c2, litw);
        o.type = O_HOUSE;
        o.rh = rh;
        return o;
    }

    Obj addCyl(float x, float z, float r, float h, int n, int c1, int c2) {
        x += gox;
        z += goz;
        Obj o = new Obj();
        o.type = O_CYL;
        o.x = x;
        o.z = z;
        o.y = terrainH(x, z);
        o.w = r * 2;
        o.d = r * 2;
        o.h = h;
        o.n = n;
        o.c1 = c1;
        o.c2 = c2;
        fin(o);
        return o;
    }

    Obj addPyr(float x, float y, float z, float w, float d, float h, float rot, int c1) {
        x += gox;
        z += goz;
        Obj o = new Obj();
        o.type = O_PYR;
        o.x = x;
        o.y = y;
        o.z = z;
        o.w = w;
        o.d = d;
        o.h = h;
        o.rot = rot;
        o.c1 = c1;
        fin(o);
        return o;
    }

    Obj addTree(float x, float z, float h, float w, int n, int col) {
        x += gox;
        z += goz;
        Obj o = new Obj();
        o.type = O_TREE;
        o.x = x;
        o.z = z;
        o.y = terrainH(x, z);
        o.h = h;
        o.w = w;
        o.d = w;
        o.n = n;
        o.c1 = col;
        o.cr = 1;
        o.range = 1800;
        world.add(o);
        return o;
    }

    Obj addPlane(float x, float z, float rot, int tail) {
        x += gox;
        z += goz;
        Obj o = new Obj();
        o.type = O_PLANE;
        o.x = x;
        o.z = z;
        o.y = terrainH(x, z);
        o.w = 24;
        o.d = 24;
        o.h = 7;
        o.rot = rot;
        o.c1 = tail;
        fin(o);
        o.range = 3500;
        return o;
    }

    void addLight(float x, float y, float z, int col, int kind, float size) {
        x += gox;
        z += goz;
        Lt l = new Lt();
        l.x = x;
        l.y = y;
        l.z = z;
        l.col = col;
        l.kind = kind;
        l.size = size;
        lights.add(l);
    }

    void addLabel(float x, float y, float z, String t, float range) {
        x += gox;
        z += goz;
        Label l = new Label();
        l.x = x;
        l.y = y;
        l.z = z;
        l.t = t;
        l.range = range;
        labels.add(l);
    }

    void buildAirport(int ai) {
        int ASPH = 0xFF3A3A40, WHITE = 0xFFEDEDED, YEL = 0xFFE8B923;
        boolean home = ai == 0;
        int[] tcols = {0xFFE3E7EA, 0xFFE8DCC0, 0xFFD6E4EE};
        for (int k = -12; k < 12; k++) {
            int gc = (k & 1) == 0 ? 0xFF6F8F3B : 0xFF7C9A46;
            quadD(-150, k * 100, -37, k * 100 + 100, gc, 5000);
            quadD(37, k * 100, 150, k * 100 + 100, gc, 5000);
        }
        quadD(-37, -1215, -22.5f, 1215, 0xFF55555B, 9000);
        quadD(22.5f, -1215, 37, 1215, 0xFF55555B, 9000);
        // ---------- PIST ----------
        quadD(-22.5f, -1200, 22.5f, 1200, ASPH, 15000);
        quadD(-22f, -1200, -21.2f, 1200, WHITE, 6000);
        quadD(21.2f, -1200, 22f, 1200, WHITE, 6000);
        for (int k = 0; k < 8; k++) {
            float x = -19.5f + k * 5.4f;
            quadD(x, -1194, x + 2.6f, -1162, WHITE, 5000);
            quadD(x, 1162, x + 2.6f, 1194, WHITE, 5000);
        }
        for (float z = -1100; z < 1100; z += 60) quadD(-0.6f, z, 0.6f, z + 30, WHITE, 5000);
        for (int t = 0; t < 3; t++) {
            float zz = -1000 + t * 90;
            quadD(-12, zz, -8, zz + 22, WHITE, 4500);
            quadD(8, zz, 12, zz + 22, WHITE, 4500);
            quadD(-12, -zz - 22, -8, -zz, WHITE, 4500);
            quadD(8, -zz - 22, 12, -zz, WHITE, 4500);
        }
        quadD(-14, -790, -8, -730, WHITE, 5000);
        quadD(8, -790, 14, -730, WHITE, 5000);
        quadD(-14, 730, -8, 790, WHITE, 5000);
        quadD(8, 730, 14, 790, WHITE, 5000);
        // pist numaralari: guney ucta 36, kuzey ucta 18
        digit(3, -17, -1120, 10, 24, 2.2f, 0, 0, false, WHITE);
        digit(6, 2, -1120, 10, 24, 2.2f, 0, 0, false, WHITE);
        digit(1, -17, 1096, 10, 24, 2.2f, 0, 0, true, WHITE);
        digit(8, 2, 1096, 10, 24, 2.2f, 0, 0, true, WHITE);
        // ---------- TAKSI YOLLARI ----------
        quadD(-141, -1150, -119, 1150, ASPH, 9000);
        float[] cz = {-1100, -300, 400, 1100};
        for (int k = 0; k < cz.length; k++) {
            quadD(-141, cz[k] - 11, -22, cz[k] + 11, ASPH, 9000);
            quadD(-130.4f, cz[k] - 0.4f, -22, cz[k] + 0.4f, YEL, 3500);
        }
        quadD(-130.4f, -1150, -129.6f, 1150, YEL, 4500);
        // apron
        quadD(-305, -430, -165, 330, 0xFF4A4A50, 9000);
        for (int k = 0; k < 4; k++) quadD(-290, -190 + k * 90, -170, -188 + k * 90, YEL, 2500);
        // otopark + yollar
        quadD(-440, -260, -365, 150, 0xFF55555A, 6000);
        for (int k = 0; k < 7; k++) quadD(-436, -240 + k * 55, -370, -238.5f + k * 55, WHITE, 1800);
        if (home) {
            roadPath(new float[]{-440, -100, -700, -330, -937, -532}, 14, 0xFF4B4B51, 9000);
            roadPath(new float[]{-420, -260, -420, -1500, 2800, -1500, 3300, 900, 3400, 1300}, 14, 0xFF4B4B51, 9000);
        }
        // ---------- BINALAR ----------
        addBox(-345, -50, 42, 330, 17, 0, tcols[ai], 0xFF9AA5AD, true);
        addBox(-352, -50, 22, 340, 6, 0, 0xFF90A4AE, 0xFF78909C, true);
        for (int k = 0; k < 4; k++) addBox(-312, -145 + k * 90, 24, 8, 6, 0, 0xFFB0BEC5, 0xFF607D8B, false);
        addCyl(-300, -480, 4.5f, 40, 8, 0xFFEAEAEA, 0xFF9E9E9E);
        addBox(-300, -480, 14, 14, 9, 0, 0xFF4FC3F7, 0xFF455A64, false).y += 40;
        addBox(-300, -480, 9, 9, 4, 0, 0xFFEEEEEE, 0xFF9E9E9E, false).y += 49;
        addBox(-345, 520, 64, 52, 15, 0, 0xFFB0B7BC, 0xFF6E7B83, false);
        addBox(-345, 610, 64, 52, 15, 0, 0xFFB7BEC3, 0xFF6E7B83, false);
        for (int k = 0; k < 3; k++) addCyl(-395, 330 + k * 28, 10, 11, 10, 0xFFEFEFEF, 0xFFBDBDBD);
        addBox(-415, 420, 36, 18, 6, 0, 0xFFC9473B, 0xFF7A2A22, false);
        addPlane(-250, -190, 4.712f, 0xFFC62828);
        addPlane(-250, -100, 4.712f, 0xFF2E7D32);
        addPlane(-250, 70, 4.712f, 0xFFF9A825);
        addCyl(48, -1000, 0.5f, 8, 6, 0xFFEEEEEE, 0xFFEEEEEE);
        addBox(48, -1000, 6, 1.4f, 1.4f, 0, 0xFFFF7A00, 0xFFFF7A00, false).y += 7;
        for (int k = 0; k < 4; k++) {
            float a = k * 1.57f + 0.6f;
            addCyl(-340 + (k % 2) * 120, -330 + (k / 2) * 640, 0.6f, 24, 6, 0xFFB0B0B0, 0xFFB0B0B0);
        }
        // pist isiklari
        for (float z = -1200; z <= 1200; z += 60) {
            addLight(-24, 0.8f, z, 0xFFFFF4D6, 0, 1f);
            addLight(24, 0.8f, z, 0xFFFFF4D6, 0, 1f);
        }
        for (float x = -21; x <= 21; x += 6) {
            addLight(x, 0.8f, -1204, 0xFF39E26B, 0, 1.2f);
            addLight(x, 0.8f, 1204, 0xFFFF3B30, 0, 1.2f);
        }
        for (float z = -1150; z <= 1150; z += 50) {
            addLight(-154, 0.6f, z, 0xFF4A7BFF, 0, 0.8f);
            addLight(-106, 0.6f, z, 0xFF4A7BFF, 0, 0.8f);
        }
        for (int k = 0; k < 11; k++) addLight(0, 1.2f, -1260 - k * 60, 0xFFFFFFFF, 1, 1.4f);
        for (float x = -15; x <= 15; x += 5) addLight(x, 1.2f, -1500, 0xFFFFFFFF, 0, 1.2f);
        for (int k = 0; k < 4; k++) addLight(-52 - k * 9, 1.4f, -1000, 0xFFFFFFFF, 2 + k, 2.2f);
        for (int k = 0; k < 4; k++) addLight(-340 + (k % 2) * 120, 24.5f, -330 + (k / 2) * 640, 0xFFFFF0C0, 0, 3.5f);
        addLight(-300, 54, -480, 0xFFFFFFFF, 1, 2.5f);
        for (float z = -1200; z <= 1200; z += 120) {
            addCyl(-30, z, 0.3f, 1.1f, 6, 0xFFFFFFFF, 0xFFDDDDDD);
            addCyl(30, z, 0.3f, 1.1f, 6, 0xFFFFFFFF, 0xFFDDDDDD);
        }
        addBox(0, 1380, 26, 1.2f, 3.5f, 0, 0xFFEEEEEE, 0xFFBBBBBB, false);
        addBox(0, -1380, 26, 1.2f, 3.5f, 0, 0xFFEEEEEE, 0xFFBBBBBB, false);
        for (int k = 0; k < 4; k++) addLight(52 + k * 9, 1.4f, 1000, 0xFFFFFFFF, 2 + k, 2.2f);
        if (ai == 2) {
            addPlane(-250, -280, 4.712f, 0xFF1565C0);
            addPlane(-250, 200, 4.712f, 0xFF6A1B9A);
            addBox(-345, 150, 42, 120, 13, 0, 0xFFD6E4EE, 0xFF9AA5AD, true);
        }
        addLabel(0, 70, 0, APN[ai] + "  " + APC[ai], 16000);
    }

    void addMosque(float x, float z) {
        addBox(x, z, 30, 26, 13, 0, 0xFFEFE8D6, 0xFF8A8F94, true);
        addCyl(x, z, 11, 9, 12, 0xFFEFE8D6, 0xFF607D8B).y += 13;
        addCyl(x + 21, z + 17, 1.8f, 40, 8, 0xFFF5F0DC, 0xFFB0B0B0);
        addPyr(x + 21, terrainH(x + 21, z + 17) + 40, z + 17, 4.5f, 4.5f, 8, 0, 0xFF607D8B);
        addCyl(x - 21, z + 17, 1.8f, 40, 8, 0xFFF5F0DC, 0xFFB0B0B0);
        addPyr(x - 21, terrainH(x - 21, z + 17) + 40, z + 17, 4.5f, 4.5f, 8, 0, 0xFF607D8B);
    }

    void buildCity(float ccx, float ccz, float rad, float cell, long seed, float tallF, int[] wcs, int kind) {
        Random r = new Random(seed);
        int n = (int) (rad / cell) + 1;
        int[] roofs = {0xFFB5442E, 0xFF8D3B2A, 0xFF6D4C41, 0xFF8A8F94, 0xFF455A64};
        for (int i = -n; i <= n; i++)
            for (int j = -n; j <= n; j++) {
                float bx0 = ccx + i * cell, bz0 = ccz + j * cell;
                float d = dist2d(bx0, bz0, ccx, ccz);
                if (d > rad || kind == 0) continue;
                if (r.nextFloat() < 0.1f) continue;
                if (kind == 0 && i == 0 && j == 0) continue;
                float w = cell * (0.4f + 0.25f * r.nextFloat()), dd = cell * (0.4f + 0.25f * r.nextFloat());
                if (roadNear(bx0, bz0, Math.max(w, dd) * 0.5f + 5f)) continue;
                float cen = 1f - d / rad;
                float h = 7 + r.nextFloat() * r.nextFloat() * (14 + tallF * cen * 34);
                int wc = wcs[r.nextInt(wcs.length)];
                if (r.nextFloat() < 0.5f) addBox(bx0, bz0, w, dd, h, 0, wc, 0xFF8A8F94, r.nextFloat() < 0.7f);
                else addHouse(bx0, bz0, w, dd, 6 + r.nextInt(5), 3 + r.nextInt(2), 0, wc, roofs[r.nextInt(5)], r.nextFloat() < 0.7f);
            }
        if (kind == 1) {
            addMosque(ccx + 2.5f * cell, ccz + 1.5f * cell);
            addMosque(ccx - 3.5f * cell, ccz - 2.5f * cell);
            addMosque(ccx + 4.5f * cell, ccz + 3.5f * cell);
            quadD(ccx - 540, ccz + 40, ccx - 360, ccz + 140, 0xFF4F8A3A, 4000);
            quadD(ccx - 520, ccz + 55, ccx - 380, ccz + 125, 0xFF3F8FB5, 4000);
            float kx = ccx + 700, kz = ccz - 300;
            addPyr(kx, terrainH(kx, kz), kz, 300, 200, 50, 0.3f, 0xFFA8957A);
            addBox(kx, kz, 120, 14, 8, 0.3f, 0xFFD9C9A3, 0xFF8A8F94, false).y += 50;
            addCyl(kx - 55, kz - 12, 7, 16, 8, 0xFFD9C9A3, 0xFF8A8F94).y += 50;
            addCyl(kx + 55, kz + 12, 7, 16, 8, 0xFFD9C9A3, 0xFF8A8F94).y += 50;
            addLabel(ccx - 450, 40, ccz + 90, "BALIKLIGÖL", 6000);
            addLabel(kx, 90, kz, "URFA KALESİ", 8000);
            addLabel(ccx, 110, ccz, "ŞANLIURFA", 16000);
        } else {
            addBox(ccx, ccz, 8, 8, 34, 0, 0xFFE6D2AE, 0xFF8D6E63, false);
            addBox(ccx, ccz, 10, 10, 5, 0, 0xFFFFFFFF, 0xFFBDBDBD, true).y += 34;
            addPyr(ccx, terrainH(ccx, ccz) + 39, ccz, 11, 11, 9, 0, 0xFF607D8B);
            addLabel(ccx, 52, ccz, "SAAT KULE", 5000);
            addLabel(ccx + 130, 16, ccz + 90, "DEGDOGI DÖNER", 3000);
            addLabel(ccx - 160, 16, ccz + 120, "ALAMANCI İSMAİL USTA", 3000);
            addLabel(ccx + 260, 16, ccz - 110, "AZİZ SOĞUTMA", 3000);
            addLabel(ccx - 300, 16, ccz - 150, "MST ÖZTÜRK SOĞUTMA", 3000);
            addLabel(ccx, 80, ccz, "AKÇAKALE", 14000);
            addLabel(ccx + 400, 40, ccz - 1350, "ESKİ SINIR KAPISI", 6000);
        }
    }

    void buildRiparian() {
        Random rr = new Random(77);
        int[] tc = {0xFF3F6B2B, 0xFF4F7F2E, 0xFF5A8A33, 0xFF35602A};
        int cnt = 0;
        for (int g = 0; g < geo.size() && cnt < 7000; g++) {
            float[] f = geo.get(g);
            if (f[0] != 'r' && f[0] != 'c') continue;
            for (int i = 1; i + 3 < f.length; i += 2) {
                float sx = f[i], sz = f[i + 1], ex = f[i + 2], ez = f[i + 3];
                float dx = ex - sx, dz = ez - sz, len = fsqrt(dx * dx + dz * dz);
                if (len < 5) continue;
                float ux = dx / len, uz = dz / len;
                for (float sd = 0; sd < len && cnt < 7000; sd += 22 + rr.nextInt(30)) {
                    float side = rr.nextBoolean() ? 1 : -1;
                    float off = 12 + rr.nextFloat() * 22;
                    float x = sx + ux * sd - uz * off * side, z = sz + uz * sd + ux * off * side;
                    if (rr.nextFloat() < 0.35f) continue;
                    if (flatW(x, z) > 0.25f || waterAt(x, z) > 0.2f || terrainH(x, z) < 2.5f || roadNear(x, z, 4f)) continue;
                    addTree(x, z, 7 + rr.nextFloat() * 6, 5 + rr.nextFloat() * 3, 1, tc[rr.nextInt(4)]);
                    cnt++;
                }
            }
        }
    }

    void buildTownReal() {
        Random r = new Random(91);
        int[] wc = {0xFFD9C9A3, 0xFFE0D2B0, 0xFFCDBB94, 0xFFE6E0D0, 0xFFC9BFAE, 0xFFD3C2A0, 0xFFEFE6D2, 0xFFBFAF92};
        int[] rf = {0xFF9E9A92, 0xFFB0A99B, 0xFF8A8F94, 0xFFB5442E, 0xFF8D6E63, 0xFFA89F91};
        for (int i = 0; i < bld.size(); i++) {
            float[] b = bld.get(i);
            if (dist2d(b[0], b[1], TKX + 14, TKZ + 14) < 16) continue;
            float w = Math.max(3.5f, b[2] * 0.55f), d = Math.max(3.2f, b[3] * 0.55f);
            float rot = -b[4] * 3.14159265f / 180f;
            float area = b[2] * b[3];
            float h = area > 400 ? 8 + r.nextInt(8) : (area > 140 ? 6 + r.nextInt(7) : 3.5f + r.nextFloat() * 3f);
            int c1 = wc[r.nextInt(wc.length)];
            boolean lit = r.nextFloat() < 0.65f;
            if (area < 130 && r.nextFloat() < 0.3f) addHouse(b[0], b[1], w, d, h, 1.6f, rot, c1, rf[3 + r.nextInt(2)], lit);
            else addBox(b[0], b[1], w, d, h, rot, c1, rf[r.nextInt(3)], lit);
        }
    }


    void buildBase() {
        int CON = 0xFF9C9C94, W2 = 0xFFEDEDED;
        quadD(170, -580, 480, 140, CON, 8000);
        quadD(22, -135, 170, -95, 0xFF3A3A40, 8000);
        quadD(PADX - 22, PADZ - 22, PADX + 22, PADZ + 22, 0xFF6A6A66, 5000);
        quadD(PADX - 12, PADZ - 12, PADX - 8, PADZ + 12, W2, 4000);
        quadD(PADX + 8, PADZ - 12, PADX + 12, PADZ + 12, W2, 4000);
        quadD(PADX - 8, PADZ - 2, PADX + 8, PADZ + 2, W2, 4000);
        for (int k = 0; k < 3; k++) addBox(452, -480 + k * 120, 40, 100, 20, 0, 0xFF8D9A8B, 0xFF6F7B6E, false);
        addBox(330, 60, 70, 30, 18, 0, 0xFFD9D3C3, 0xFF8A8F94, true);
        addBox(300, 100, 14, 14, 30, 0, 0xFFC9C3B3, 0xFF8A8F94, true);
        addCyl(250, 60, 0.7f, 46, 8, 0xFFEEEEEE, 0xFFBBBBBB);
        Obj fo = addBox(250, 69, 0.3f, 16, 10, 0, 0xFFE30A17, 0xFFE30A17, false);
        fo.y += 36;
        Obj w1 = addBox(250.25f, 69, 0.1f, 5, 5, 0, 0xFFFFFFFF, 0xFFFFFFFF, false);
        w1.y += 39;
        Obj w2 = addBox(249.75f, 69, 0.1f, 5, 5, 0, 0xFFFFFFFF, 0xFFFFFFFF, false);
        w2.y += 39;
        addLabel(330, 62, 60, "ASLANLI ANA JET ÜS KOMUTANLIĞI", 12000);
        float[] pz2 = {-180, -260, -340, -420};
        for (int k = 0; k < 4; k++) {
            Obj po = addPlane(240, pz2[k], 4.712f, 0xFF8A96A0);
            po.n = 1 + (k % 2);
        }
        Obj ph = addPlane(400, -60, 0.5f, 0xFF4B5320);
        ph.n = 3;
        for (int k = 0; k < 6; k++) addLight(190 + (k % 3) * 120, 9, -520 + (k / 3) * 600, 0xFFFFE9B0, 0, 2.4f);
    }

    void buildTargets() {
        float[][] pos = {{2200, -1800}, {3200, 300}, {2600, 2200}, {1500, 3600}, {4200, -900}, {3600, 3000}, {900, -3300}, {5200, 1200}};
        for (int i = 0; i < pos.length; i++) {
            float x = pos[i][0], z = pos[i][1];
            Decal[] dc = new Decal[3];
            quadD(x - 18, z - 18, x + 18, z + 18, 0xFFC62828, 7000);
            dc[0] = decals.get(decals.size() - 1);
            quadD(x - 12, z - 12, x + 12, z + 12, 0xFFF5F5F5, 7000);
            dc[1] = decals.get(decals.size() - 1);
            quadD(x - 6, z - 6, x + 6, z + 6, 0xFFC62828, 7000);
            dc[2] = decals.get(decals.size() - 1);
            Obj tank = addBox(x, z, 9, 4.5f, 3, 0.4f, 0xFF4B5320, 0xFF3E451A, false);
            tank.range = 4000;
            Obj pole = addBox(x + 14, z, 1.2f, 1.2f, 40, 0, 0xFFFF6D00, 0xFFFF6D00, false);
            pole.range = 9000;
            tgl.add(new float[]{x, z, 1});
            tgOb.add(new Obj[]{tank, pole});
            tgDc.add(dc);
        }
        tgtLeft = tgl.size();
    }

    void buildAid() {
        float[][] cc = {{-2249, -503, 1f}, {-15644, -1128, 1.2f}, {-22371, 23545, 1.7f}};
        float[][] of = {{0, 0}, {350, 200}, {-300, 350}, {250, -400}, {-450, -150}};
        for (int g = 0; g < 3; g++)
            for (int i = 0; i < 5; i++) {
                float x = cc[g][0] + of[i][0] * cc[g][2], z = cc[g][1] + of[i][1] * cc[g][2];
                Decal[] dc = new Decal[3];
                quadD(x - 20, z - 20, x + 20, z + 20, 0xFF1B5E20, 7000);
                dc[0] = decals.get(decals.size() - 1);
                quadD(x - 14, z - 3, x + 14, z + 3, 0xFFFFFFFF, 7000);
                dc[1] = decals.get(decals.size() - 1);
                quadD(x - 3, z - 14, x + 3, z + 14, 0xFFFFFFFF, 7000);
                dc[2] = decals.get(decals.size() - 1);
                Obj pole = addBox(x + 16, z, 1.4f, 1.4f, 45, 0, 0xFF00E676, 0xFF00E676, false);
                pole.range = 0;
                aid.add(new float[]{x, z, 0});
                aidOb.add(new Obj[]{pole});
                aidDc.add(dc);
                for (int k = 0; k < 3; k++) dc[k].range = 0;
            }
    }

    void hideAid(int i) {
        aid.get(i)[2] = 0;
        Obj o = aidOb.get(i)[0];
        o.range = 0;
        o.y = -500;
        Decal[] dc = aidDc.get(i);
        for (int k = 0; k < 3; k++) dc[k].range = 0;
    }

    void resetAid() {
        for (int i = 0; i < aid.size(); i++) hideAid(i);
        aidLeft = 0;
        if (milKind >= 1 && milKind <= 3) {
            for (int i = (milKind - 1) * 5; i < milKind * 5; i++) {
                aid.get(i)[2] = 1;
                Obj o = aidOb.get(i)[0];
                o.y = terrainH(o.x, o.z);
                o.range = 9000;
                for (int k = 0; k < 3; k++) aidDc.get(i)[k].range = 7000;
                aidLeft++;
            }
            for (int i = 0; i < tgl.size(); i++) {
                tgl.get(i)[2] = 0;
                Obj[] ob = tgOb.get(i);
                ob[0].range = 0;
                ob[1].range = 0;
                ob[0].y = -500;
                ob[1].y = -500;
                for (int k = 0; k < 3; k++) tgDc.get(i)[k].range = 0;
            }
        }
    }

    void resetTargets() {
        for (int i = 0; i < tgl.size(); i++) {
            float[] g = tgl.get(i);
            g[2] = 1;
            Obj[] ob = tgOb.get(i);
            ob[0].y = terrainH(ob[0].x, ob[0].z);
            ob[1].y = terrainH(ob[1].x, ob[1].z);
            ob[0].range = 4000;
            ob[1].range = 9000;
            Decal[] dc = tgDc.get(i);
            for (int k = 0; k < 3; k++) dc[k].range = 7000;
        }
        tgtLeft = tgl.size();
        for (int i = 0; i < 48; i++) bul[i] = 0;
        exl.clear();
    }

    void buildRiver() {
        float[] pts = new float[2 * 71];
        for (int k = 0; k < 71; k++) {
            float z = -22000 + k * 440f;
            float x = -10500 + 900 * fsin(z * 0.00045f) + 300 * fsin(z * 0.0011f + 1);
            pts[2 * k] = x;
            pts[2 * k + 1] = z;
        }
        roadPath(pts, 150, 0xFF5E8A3A, 8000);
        roadPath(pts, 55, 0xFF3F7FA8, 8000);
        addLabel(pts[2 * 40], 30, pts[2 * 40 + 1], "BALIH NEHRİ", 9000);
    }

    int orchTrees;

    void buildWorld() {
        int ASPH = 0xFF3A3A40, WHITE = 0xFFEDEDED, YEL = 0xFFE8B923;
        // ---------- TARLALAR (en altta cizilsin: yollar uste gelir) ----------
        for (int gi = -112; gi <= 30; gi++)
            for (int gj = -64; gj <= 106; gj++) {
                float hs = hash(gi + 100, gj + 100);
                if (hs > 0.62f) continue;
                float fxc = gi * 360f + 180f, fzc = gj * 360f + 180f;
                if (flatW(fxc, fzc) > 0.02f) continue;
                float hh = terrainH(fxc, fzc);
                if (hh < 4 || hh > 150) continue;
                if (terrainH(fxc - 150, fzc - 150) < 3 || terrainH(fxc + 150, fzc + 150) < 3) continue;
                float wx = 120 + 90 * hash(gi, gj + 31), wz = 110 + 90 * hash(gi + 17, gj);
                float ox2 = (hash(gi + 5, gj + 9) - 0.5f) * 40, oz2 = (hash(gi + 11, gj + 3) - 0.5f) * 40;
                int fcl = fieldCols[(int) (hash(gi, gj + 7) * 5.99f)];
                float ang = (hash(Math.floorDiv(gi, 8) + 50, Math.floorDiv(gj, 8) + 50) - 0.5f) * 1.1f;
                quadR(fxc + ox2, fzc + oz2, wx + 6, wz + 6, ang, shade(fcl, 0.6f), 3200);
                boolean orch = hs < 0.012f && orchTrees < 5000;
                if (orch) fcl = 0xFF7A7F45;
                quadR(fxc + ox2, fzc + oz2, wx, wz, ang, fcl, 3200);
                if (hs < 0.3f) quadR(fxc + ox2, fzc + oz2 + 0.4f * wz, wx, 0.6f * wz, ang, shade(fcl, 0.8f), 1800);
                else quadR(fxc + ox2 + 0.35f * wx, fzc + oz2, 0.65f * wx, wz, ang, shade(fcl, 1.12f), 1800);
                if (orch) {
                    float ca = fcos(ang), sa = fsin(ang);
                    for (int a2 = -3; a2 <= 3; a2++)
                        for (int b2 = -3; b2 <= 3; b2++) {
                            float lx2 = a2 * wx / 3.6f, lz2 = b2 * wz / 3.6f;
                            addTree(fxc + ox2 + lx2 * ca - lz2 * sa, fzc + oz2 + lx2 * sa + lz2 * ca, 6 + 2 * hash(a2 + gi, b2 + gj), 5, 1, 0xFF4A7A2A);
                            orchTrees++;
                        }
                }
            }
        buildGeo();
        buildRiparian();
        for (int ai = 0; ai < AP.length; ai++) {
            gox = AP[ai][0];
            goz = AP[ai][1];
            buildAirport(ai);
            gox = 0;
            goz = 0;
        }
        buildBase();
        buildTargets();
        buildAid();
        // ---------- UNIVERSITE ----------
        quadD(UX - 240, UZ - 60, UX + 240, UZ + 150, 0xFFB8B4A8, 3500);
        quadD(UX - 20, UZ - 400, UX + 20, UZ - 60, 0xFF9E9E96, 3500);
        quadD(UX - 270, UZ - 140, UX - 120, UZ - 100, 0xFF9E9E96, 3000);
        quadD(UX + 120, UZ - 140, UX + 270, UZ - 100, 0xFF9E9E96, 3000);
        addBox(UX, UZ + 40, 150, 42, 26, 0, 0xFFD9BC92, 0xFF8D6E63, true);
        addBox(UX - 90, UZ - 20, 34, 110, 22, 0, 0xFFD9BC92, 0xFF8D6E63, true);
        addBox(UX + 90, UZ - 20, 34, 110, 22, 0, 0xFFD9BC92, 0xFF8D6E63, true);
        addBox(UX, UZ + 66, 16, 16, 44, 0, 0xFFE6D2AE, 0xFF8D6E63, false);
        addPyr(UX, terrainH(UX, UZ) + 70, UZ + 66, 20, 20, 16, 0, 0xFF4E6E8E);
        addBox(UX, UZ + 20, 38, 3, 4, 0, 0xFFEEEEEE, 0xFFEEEEEE, false);
        addCyl(UX - 160, UZ + 60, 26, 16, 12, 0xFFEFE6D2, 0xFF607D8B);
        addCyl(UX - 160, UZ + 60, 17, 24, 12, 0xFF78909C, 0xFF546E7A).y += 0;
        float[][] fac = {{-130, -230}, {130, -230}, {-210, 280}, {210, 280}};
        int[] fcol = {0xFFF0EBE0, 0xFFE0D5C0, 0xFFE9E1D1, 0xFFD9D2C4};
        for (int k = 0; k < 4; k++) {
            float fxk = fac[k][0] * 0.6f, fzk = fac[k][1] * 0.6f;
            addBox(UX + (k % 2 == 0 ? -170 : 170), UZ + (k < 2 ? -230 : 230) * 0.9f - 20, 74, 46, 22 + k * 3, 0, fcol[k], 0xFF8A8F94, true);
        }
        addBox(UX + 330, UZ + 260, 28, 70, 46, 0, 0xFFE8C9C0, 0xFF8D6E63, true);
        addBox(UX + 330, UZ + 150, 28, 70, 46, 0, 0xFFE8D4C0, 0xFF8D6E63, true);
        addBox(UX + 330, UZ + 40, 28, 70, 40, 0, 0xFFD8C8C0, 0xFF8D6E63, true);
        addBox(UX + 290, UZ - 250, 70, 44, 16, 0, 0xFFC7CED4, 0xFF3F6FA8, true);
        quadD(UX - 330, UZ + 240, UX - 170, UZ + 330, 0xFFB3513C, 3500);
        quadD(UX - 320, UZ + 250, UX - 180, UZ + 320, 0xFF4F9A3C, 3500);
        addBox(UX - 250, UZ + 340, 150, 8, 7, 0, 0xFFD7D7D7, 0xFF9E9E9E, false);
        addBox(UX - 250, UZ + 232, 150, 8, 5, 0, 0xFFD7D7D7, 0xFF9E9E9E, false);
        for (int k = 0; k < 4; k++)
            addCyl(UX - 340 + (k % 2) * 180, UZ + 232 + (k / 2) * 108, 0.8f, 34, 6, 0xFFB0B0B0, 0xFFB0B0B0);
        for (int k = 0; k < 4; k++) addLight(UX - 340 + (k % 2) * 180, 35, UZ + 232 + (k / 2) * 108, 0xFFFFF4D0, 0, 4f);
        quadD(UX - 100, UZ - 380, UX + 100, UZ - 300, 0xFF4A4A50, 3000);
        Random cr = new Random(33);
        int[] cc = {0xFFC62828, 0xFF1565C0, 0xFFEEEEEE, 0xFF2E7D32, 0xFF212121, 0xFFF9A825};
        for (int k = 0; k < 14; k++)
            addBox(UX - 90 + (k % 7) * 28, UZ - 360 + (k / 7) * 40, 5.5f, 3, 2, 0, cc[cr.nextInt(6)], 0xFF555555, false);
        for (int k = 0; k < 34; k++) {
            float a = k * 0.58f, r = 200 + (k % 5) * 40;
            addTree(UX + fcos(a) * r * 1.5f, UZ + fsin(a) * r * 0.9f, 9 + cr.nextInt(6), 6 + cr.nextInt(3), 1, 0xFF4F7F2E);
        }
        // ---------- ASLANLI KOYU (gercek sokaklar) ----------
        Random tr = new Random(55);
        int[] wallC = {0xFFE0D5B8, 0xFFC9B79C, 0xFFD7CCC8, 0xFFE8E0C8, 0xFFCFD8DC, 0xFFF1E4D3, 0xFFBCAAA4, 0xFFEFEBE0};
        int[] roofC = {0xFFB5442E, 0xFF8D3B2A, 0xFF6D4C41, 0xFFA1432C, 0xFF455A64};
        float mqx = TX - 40, mqz = TZ + 75;
        ArrayList<float[]> vh = new ArrayList<float[]>();
        for (int g = 0; g < geo.size(); g++) {
            float[] f = geo.get(g);
            if (f[0] != 'e' && f[0] != 'y') continue;
            for (int i = 1; i + 3 < f.length; i += 2) {
                float sx = f[i], sz = f[i + 1], ex = f[i + 2], ez = f[i + 3];
                if (sx < TX - 520 || sx > TX + 520 || sz < TZ - 330 || sz > TZ + 330) continue;
                float dx = ex - sx, dz = ez - sz, len = fsqrt(dx * dx + dz * dz);
                if (len < 6) continue;
                float ux = dx / len, uz = dz / len, nx = -uz, nz = ux, rot = -(float) Math.atan2(dz, dx);
                for (float s = 5; s < len; s += 10 + tr.nextInt(5)) {
                    for (int sd = -1; sd <= 1; sd += 2) {
                        if (tr.nextFloat() < 0.22f) continue;
                        float w = 6 + tr.nextInt(4), dd = 5 + tr.nextInt(4);
                        float off = 5 + dd / 2 + (f[0] == 'y' ? 4 : 0);
                        float x = sx + ux * s + nx * off * sd, z = sz + uz * s + nz * off * sd;
                        if (dist2d(x, z, mqx, mqz) < 36 || roadNear(x, z, 1.5f)) continue;
                        boolean ok = true;
                        for (int q = 0; q < vh.size(); q++) {
                            float[] o = vh.get(q);
                            if (Math.abs(o[0] - x) < 8 && Math.abs(o[1] - z) < 8) {
                                ok = false;
                                break;
                            }
                        }
                        if (!ok) continue;
                        vh.add(new float[]{x, z});
                        int wc = wallC[tr.nextInt(wallC.length)];
                        if (tr.nextFloat() < 0.25f) addBox(x, z, w, dd, 6 + tr.nextInt(5), rot, wc, 0xFF8A8F94, true);
                        else addHouse(x, z, w, dd, 3.5f + tr.nextInt(3), 2 + tr.nextFloat(), rot, wc, roofC[tr.nextInt(5)], true);
                        if (tr.nextFloat() < 0.18f) addTree(x + nx * sd * 9, z + nz * sd * 9, 6 + tr.nextInt(4), 4, 1, 0xFF4F7F2E);
                    }
                }
            }
        }
        addBox(mqx, mqz, 22, 20, 10, 0, 0xFFEFE8D6, 0xFF8A8F94, true);
        addCyl(mqx, mqz, 8, 7, 12, 0xFFEFE8D6, 0xFF607D8B).y += 10;
        addCyl(mqx + 15, mqz + 13, 1.6f, 34, 8, 0xFFF5F0DC, 0xFFB0B0B0);
        addPyr(mqx + 15, terrainH(mqx + 15, mqz + 13) + 34, mqz + 13, 4, 4, 7, 0, 0xFF607D8B);
        // Badag Petrol (koy cikisi, Akcakale tarafi = bati) - ana yolun kuzey kenari
        float bpx = TX - 435, bpz = -501;
        quadD(bpx - 32, bpz + 8, bpx + 32, bpz + 44, 0xFF55555A, 3000);
        addBox(bpx - 8, bpz + 30, 22, 9, 5, 0, 0xFFEEEEEE, 0xFFB71C1C, true);
        addBox(bpx + 14, bpz + 22, 9, 8, 4, 0, 0xFFF5F5F5, 0xFF9E9E9E, true);
        addLabel(bpx, 18, bpz + 28, "BADAĞ PETROL", 3500);
        // Aslanli sanayi sitesi (dogu cikisi) - ana yolun guney kenari
        for (int k = 0; k < 6; k++)
            addBox(TX + 470 + (k % 3) * 38, -484 - 48 - (k / 3) * 56, 30, 40, 7 + (k % 2) * 2, 0, 0xFFB0BEC5, 0xFF607D8B, k % 2 == 0);
        addLabel(TX + 510, 20, -484 - 70, "ASLANLI SANAYİ SİTESİ", 4000);
        // Aslanli degirmen
        addBox(TX + 70, TZ - 300, 24, 18, 14, 0, 0xFFE0D5B8, 0xFF8D6E63, true);
        addCyl(TX + 100, TZ - 300, 6, 28, 10, 0xFFEEEEEE, 0xFFBDBDBD);
        addCyl(TX + 116, TZ - 300, 6, 28, 10, 0xFFEEEEEE, 0xFFBDBDBD);
        addLabel(TX + 90, 36, TZ - 300, "ASLANLI DEĞİRMEN", 4000);
        for (int k = 0; k < 18; k++)
            addLight(TX - 300 + (k % 6) * 120, 8, TZ - 200 + (k / 6) * 200, 0xFFFFE9B0, 0, 2.2f);
        // ---------- SEHIRLER, NEHIR, YOLLAR ----------
        int[] stoneC = {0xFFD9C9A3, 0xFFE0D2B0, 0xFFCDBB94, 0xFFE6E0D0, 0xFFC9BFAE, 0xFFD3C2A0};
        buildTownReal();
        buildCity(TKX + 14, TKZ + 14, 1250, 120, 41, 0.3f, stoneC, 0);
        buildCity(UR_X, UR_Z, 2300, 150, 42, 1f, stoneC, 1);
        // ---------- CIFTLIKLER + BULUTLAR ----------
        Random fr2 = new Random(77);
        int placed = 0, tries = 0;
        while (placed < 140 && tries < 3000) {
            tries++;
            float x = -38000 + fr2.nextFloat() * 46000, z = -22000 + fr2.nextFloat() * 58000;
            float h = terrainH(x, z);
            if (h < 3 || flatW(x, z) > 0.01f) continue;
            if (Math.abs(x) < 400 && Math.abs(z) < 5200) continue;
            if (h > 220) continue;
            int wc = wallC[fr2.nextInt(wallC.length)];
            addHouse(x, z, 16 + fr2.nextInt(8), 11 + fr2.nextInt(5), 6, 4, fr2.nextFloat() * 3.14f, wc, roofC[fr2.nextInt(5)], true);
            addBox(x + 30, z + 10, 22, 14, 7, 0, 0xFFB5651D, 0xFF6D4C41, false);
            placed++;
        }
        roadVillages();
        for (int k = 0; k < 50; k++) {
            Obj o = new Obj();
            o.type = O_CLOUD;
            o.x = (fr2.nextFloat() - 0.5f) * 50000 - 15000;
            o.z = (fr2.nextFloat() - 0.5f) * 64000 + 8000;
            o.y = 900 + fr2.nextFloat() * 700;
            o.w = 350 + fr2.nextFloat() * 600;
            o.d = o.w;
            o.h = 60;
            o.c1 = 0xFFFFFFFF;
            o.cr = 1;
            o.range = 16000;
            world.add(o);
        }
        addLabel(UX, 110, UZ, "ASLANLI ÜNİVERSİTESİ", 14000);
        addLabel(TX, 90, TZ, "ASLANLI", 14000);
    }

    // ---------------- UCAK MODELI ----------------

    void mp(int col, boolean cull, float ccx, float ccy, float ccz, int role, float... pts) {
        MPoly m = new MPoly();
        m.p = pts;
        m.n = pts.length / 3;
        m.col = col;
        m.cull = cull;
        m.role = role;
        float a1 = pts[3] - pts[0], a2 = pts[4] - pts[1], a3 = pts[5] - pts[2];
        float b1 = pts[6] - pts[0], b2 = pts[7] - pts[1], b3 = pts[8] - pts[2];
        float nx = a2 * b3 - a3 * b2, ny = a3 * b1 - a1 * b3, nz = a1 * b2 - a2 * b1;
        float l = fsqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-6f) l = 1;
        nx /= l;
        ny /= l;
        nz /= l;
        if (cull) {
            float mx = 0, my = 0, mz = 0;
            for (int i = 0; i < m.n; i++) {
                mx += pts[3 * i];
                my += pts[3 * i + 1];
                mz += pts[3 * i + 2];
            }
            mx /= m.n;
            my /= m.n;
            mz /= m.n;
            if (nx * (mx - ccx) + ny * (my - ccy) + nz * (mz - ccz) < 0) {
                nx = -nx;
                ny = -ny;
                nz = -nz;
            }
        }
        m.nx = nx;
        m.ny = ny;
        m.nz = nz;
        model.add(m);
    }

    void mbox(int col, boolean gear, float x, float y, float z, float sx, float sy, float sz) {
        float a = x - sx / 2, b = x + sx / 2, c2 = y - sy / 2, d = y + sy / 2, e = z - sz / 2, f = z + sz / 2;
        int n0 = model.size();
        mp(col, true, x, y, z, 0, a, d, e, b, d, e, b, d, f, a, d, f);
        mp(col, true, x, y, z, 0, a, c2, e, b, c2, e, b, c2, f, a, c2, f);
        mp(col, true, x, y, z, 0, a, c2, f, b, c2, f, b, d, f, a, d, f);
        mp(col, true, x, y, z, 0, a, c2, e, b, c2, e, b, d, e, a, d, e);
        mp(col, true, x, y, z, 0, a, c2, e, a, c2, f, a, d, f, a, d, e);
        mp(col, true, x, y, z, 0, b, c2, e, b, c2, f, b, d, f, b, d, e);
        for (int i = n0; i < model.size(); i++) model.get(i).gear = gear;
    }


    void buildModels() {
        buildModel();
        mdls.add(model);
        model = new ArrayList<MPoly>();
        buildF16();
        mdls.add(model);
        model = new ArrayList<MPoly>();
        buildF35();
        mdls.add(model);
        model = new ArrayList<MPoly>();
        buildHeli();
        mdls.add(model);
        int mx = 0;
        for (int i = 0; i < mdls.size(); i++) mx = Math.max(mx, mdls.get(i).size());
        mwAll = new float[mx * 30];
        mdist = new float[mx];
        msort = new int[mx];
        mcol = new int[mx];
        mdraw = new boolean[mx];
        model = mdls.get(0);
    }

    void setAircraft(int a) {
        ac = a;
        model = mdls.get(a);
        eng.kind = a == 0 ? 0 : (a == 3 ? 2 : 1);
    }

    void fus(float[] rz, float[] rw, float[] rh, int cTop, int cMid, int cBot, int cCan, int can0, int can1) {
        int n = rz.length;
        float[][] xs = new float[n][6], ys = new float[n][6];
        for (int i = 0; i < n; i++)
            for (int k = 0; k < 6; k++) {
                float a = (float) Math.toRadians(90 - 60 * k);
                xs[i][k] = fcos(a) * rw[i];
                ys[i][k] = fsin(a) * rh[i];
            }
        int[] kc = {cTop, cTop, cMid, cBot, cMid, cTop};
        for (int i = 0; i < n - 1; i++)
            for (int k = 0; k < 6; k++) {
                int k1 = (k + 1) % 6;
                int col = kc[k];
                if (k == 0 && i >= can0 && i < can1) col = cCan;
                mp(col, true, 0, 0, (rz[i] + rz[i + 1]) / 2, 0,
                        xs[i][k], ys[i][k], rz[i], xs[i][k1], ys[i][k1], rz[i],
                        xs[i + 1][k1], ys[i + 1][k1], rz[i + 1], xs[i + 1][k], ys[i + 1][k], rz[i + 1]);
            }
    }

    void panelTB(int cTop, int cBot, float y, float x0, float z0, float x1, float z1, float x2, float z2, float x3, float z3) {
        mp(cTop, false, 0, 0, 0, 0, x0, y, z0, x1, y, z1, x2, y, z2, x3, y, z3);
        mp(cBot, false, 0, 0, 0, 0, x0, y - 0.14f, z0, x1, y - 0.14f, z1, x2, y - 0.14f, z2, x3, y - 0.14f, z3);
    }

    void gearSet(float zn, float zm, float xm) {
        mbox(0xFF9AA3A8, true, 0, -1.35f, zn, 0.1f, 0.6f, 0.1f);
        mbox(0xFF1C1C1C, true, 0, -1.65f, zn, 0.3f, 0.7f, 0.7f);
        for (int sd = -1; sd <= 1; sd += 2) {
            mbox(0xFF9AA3A8, true, sd * xm, -1.35f, zm, 0.12f, 0.6f, 0.12f);
            mbox(0xFF1C1C1C, true, sd * xm, -1.6f, zm, 0.38f, 0.8f, 0.8f);
        }
    }

    void buildF16() {
        fus(new float[]{-8.2f, -6.5f, -3f, 0.5f, 3.5f, 6.5f, 9.3f}, new float[]{0.55f, 0.85f, 1.0f, 1.0f, 0.8f, 0.45f, 0.1f},
                new float[]{0.55f, 0.85f, 1.0f, 1.05f, 0.85f, 0.45f, 0.08f}, 0xFF8F9BA5, 0xFF7D8993, 0xFF6C7780, 0xFF1E3342, 3, 5);
        for (int sd = -1; sd <= 1; sd += 2) {
            panelTB(0xFF8A96A0, 0xFF6C7780, 0f, sd * 0.9f, 2.0f, sd * 5.0f, -2.6f, sd * 5.0f, -3.6f, sd * 0.9f, -3.8f);
            mbox(0xFFD7DBDD, false, sd * 5.1f, -0.05f, -2.9f, 0.22f, 0.22f, 2.8f);
            panelTB(0xFF7F8B95, 0xFF646F78, 0.05f, sd * 0.9f, -6.5f, sd * 3.2f, -8.0f, sd * 3.2f, -8.9f, sd * 0.9f, -8.2f);
        }
        mp(0xFF8A96A0, false, 0, 0, 0, 0, 0, 0.9f, -4.0f, 0, 4.5f, -7.4f, 0, 4.5f, -8.2f, 0, 0.9f, -8.0f);
        mbox(0xFF2A2F33, false, 0, -1.05f, 3.4f, 1.5f, 0.9f, 2.2f);
        mbox(0xFF3A3F44, false, 0, 0, -8.7f, 1.1f, 1.1f, 1.0f);
        gearSet(6.0f, -0.2f, 1.3f);
    }

    void buildF35() {
        fus(new float[]{-8.6f, -6.8f, -3f, 1.0f, 4.5f, 7.5f, 10.2f}, new float[]{0.7f, 1.1f, 1.45f, 1.5f, 1.1f, 0.6f, 0.1f},
                new float[]{0.6f, 0.95f, 1.1f, 1.1f, 0.9f, 0.5f, 0.08f}, 0xFF626C74, 0xFF565F67, 0xFF4A5259, 0xFF17262F, 3, 5);
        for (int sd = -1; sd <= 1; sd += 2) {
            panelTB(0xFF5E6870, 0xFF4A5259, 0f, sd * 1.2f, 1.8f, sd * 5.2f, -3.8f, sd * 5.2f, -5.0f, sd * 1.2f, -5.2f);
            panelTB(0xFF58626A, 0xFF454D54, 0.05f, sd * 1.3f, -6.6f, sd * 3.6f, -8.4f, sd * 3.6f, -9.4f, sd * 1.3f, -9.0f);
            mp(0xFF5B656D, false, 0, 0, 0, 0, sd * 0.7f, 0.8f, -5.4f, sd * 1.9f, 3.6f, -8.3f, sd * 1.9f, 3.6f, -9.1f, sd * 0.7f, 0.8f, -9.0f);
        }
        mbox(0xFF2A2F33, false, 0, -0.1f, -9.1f, 1.2f, 1.2f, 1.0f);
        gearSet(6.5f, -0.5f, 1.4f);
    }

    void buildHeli() {
        int OL = 0xFF55603A, OD = 0xFF434C2D;
        mbox(OL, false, 0, 0.3f, 1.0f, 2.4f, 2.4f, 6.0f);
        mbox(0xFF1D2B36, false, 0, 0.9f, 4.1f, 2.0f, 1.0f, 0.4f);
        mbox(OD, false, 0, 1.9f, 0.2f, 2.0f, 0.6f, 3.0f);
        mbox(OL, false, 0, 0.9f, -4.6f, 0.7f, 0.8f, 6.5f);
        mp(OD, false, 0, 0, 0, 0, 0, 0.9f, -7.5f, 0, 3.4f, -8.6f, 0, 3.4f, -9.1f, 0, 0.9f, -8.3f);
        mbox(OD, false, 0, 1.3f, -7.6f, 3.0f, 0.1f, 0.7f);
        mbox(0xFF222222, false, 0, 2.05f, 0.5f, 0.4f, 0.9f, 0.4f);
        gearSet(3.2f, 0.2f, 1.1f);
    }

    void buildModel() {
        float[] rz = {-11f, -7f, -2f, 6.5f, 9.8f, 11.5f};
        float[] rr = {0.28f, 0.85f, 1.45f, 1.45f, 1.0f, 0.3f};
        float[][] rx2 = new float[6][6], ry2 = new float[6][6];
        for (int i = 0; i < 6; i++)
            for (int k = 0; k < 6; k++) {
                float a = (float) Math.toRadians(90 - 60 * k);
                rx2[i][k] = fcos(a) * rr[i];
                ry2[i][k] = fsin(a) * rr[i];
            }
        int[] kc = {0xFFF4F4F4, 0xFFF4F4F4, 0xFFC5CED4, 0xFFC5CED4, 0xFFF4F4F4, 0xFFF4F4F4};
        for (int i = 0; i < 5; i++)
            for (int k = 0; k < 6; k++) {
                int k1 = (k + 1) % 6;
                int col = kc[k];
                if (i == 3 || i == 4) {
                    if (k == 0 || k == 5) col = 0xFF2B3A44;
                }
                if (i == 2 && (k == 1 || k == 4)) col = 0xFF1565C0;
                mp(col, true, 0, 0, (rz[i] + rz[i + 1]) / 2, 0,
                        rx2[i][k], ry2[i][k], rz[i], rx2[i][k1], ry2[i][k1], rz[i],
                        rx2[i + 1][k1], ry2[i + 1][k1], rz[i + 1], rx2[i + 1][k], ry2[i + 1][k], rz[i + 1]);
            }
        // kanatlar
        for (int sd = -1; sd <= 1; sd += 2) {
            mp(0xFFF2F2F2, false, 0, 0, 0, 0, sd * 1.2f, 0.9f, 2.2f, sd * 12.0f, 0.75f, 0.9f, sd * 12.0f, 0.75f, -0.7f, sd * 1.2f, 0.9f, -1.5f);
            mp(0xFFC5CED4, false, 0, 0, 0, 0, sd * 1.2f, 0.72f, 2.2f, sd * 12.0f, 0.57f, 0.9f, sd * 12.0f, 0.57f, -0.7f, sd * 1.2f, 0.72f, -1.5f);
            mp(sd > 0 ? 0xFF2ECC71 : 0xFFE53935, false, 0, 0, 0, 0, sd * 11.2f, 0.76f, 0.95f, sd * 12.0f, 0.75f, 0.9f, sd * 12.0f, 0.75f, -0.7f, sd * 11.2f, 0.76f, -0.65f);
            mp(0xFFF2F2F2, false, 0, 0, 0, 0, sd * 0.4f, 0.55f, -8.2f, sd * 4.4f, 0.55f, -9.6f, sd * 4.4f, 0.55f, -10.6f, sd * 0.4f, 0.55f, -10.8f);
            mp(0xFFC5CED4, false, 0, 0, 0, 0, sd * 0.4f, 0.45f, -8.2f, sd * 4.4f, 0.45f, -9.6f, sd * 4.4f, 0.45f, -10.6f, sd * 0.4f, 0.45f, -10.8f);
        }
        // dikey kuyruk
        mp(0xFF1565C0, false, 0, 0, 0, 1, 0, 0.8f, -6.4f, 0, 5.4f, -10.1f, 0, 5.4f, -11.1f, 0, 0.7f, -11.1f);
        mp(0xFFF4F4F4, false, 0, 0, 0, 0, 0, 2.2f, -8.0f, 0, 3.4f, -10.3f, 0, 3.4f, -10.9f, 0, 2.2f, -10.9f);
        // motorlar
        for (int sd = -1; sd <= 1; sd += 2) {
            mbox(0xFFB8C2C8, false, sd * 4.0f, 0.15f, 1.4f, 1.0f, 1.0f, 4.4f);
            mbox(0xFF37474F, false, sd * 4.0f, 0.15f, 3.7f, 1.05f, 1.05f, 0.4f);
            MPoly pr = new MPoly();
            int nn = 10;
            pr.p = new float[nn * 3];
            for (int i = 0; i < nn; i++) {
                float a = i * 6.2832f / nn;
                pr.p[3 * i] = sd * 4.0f + fcos(a) * 2.2f;
                pr.p[3 * i + 1] = 0.15f + fsin(a) * 2.2f;
                pr.p[3 * i + 2] = 3.95f;
            }
            pr.n = nn;
            pr.col = 0x33FFFFFF;
            pr.prop = true;
            pr.nz = 1;
            model.add(pr);
        }
        // inis takimi
        mbox(0xFF9AA3A8, true, 0, -1.35f, 8.0f, 0.12f, 0.5f, 0.12f);
        mbox(0xFF1C1C1C, true, 0, -1.65f, 8.0f, 0.36f, 0.7f, 0.7f);
        for (int sd = -1; sd <= 1; sd += 2) {
            mbox(0xFF9AA3A8, true, sd * 4.0f, -0.8f, 1.2f, 0.14f, 1.2f, 0.14f);
            mbox(0xFF1C1C1C, true, sd * 4.0f, -1.6f, 1.2f, 0.42f, 0.8f, 0.8f);
        }
    }

    // ---------------- SES ----------------

    class Engine implements Runnable {
        AudioTrack at;
        volatile boolean run;
        volatile float level = -1, spd;
        volatile int kind;
        volatile boolean ab;
        Thread th;

        void start() {
            if (run) return;
            try {
                int sr = 16000;
                int min = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
                at = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 4096) * 2, AudioTrack.MODE_STREAM);
                at.play();
                run = true;
                th = new Thread(this);
                th.start();
            } catch (Exception e) {
                run = false;
            }
        }

        void stop() {
            run = false;
            try {
                if (th != null) th.join(400);
            } catch (Exception e) {
            }
            try {
                if (at != null) {
                    at.stop();
                    at.release();
                }
            } catch (Exception e) {
            }
            at = null;
            th = null;
        }

        public void run() {
            short[] buf = new short[640];
            float ph = 0, ph3 = 0, lp = 0, lp2 = 0, lr = 0, phw = 0, phb = 0, phd = 0;
            Random r = new Random(3);
            float vol = 0;
            while (run) {
                float lv = level, sp2 = spd;
                int kd = kind;
                boolean abb = ab;
                float tv;
                if (kd == 1) tv = lv < 0 ? 0 : 0.10f + 0.30f * lv + (abb ? 0.16f : 0f);
                else if (kd == 2) tv = lv < 0 ? 0 : 0.30f + 0.20f * lv;
                else tv = lv < 0 ? 0 : 0.05f + 0.20f * lv;
                float wind = lv < 0 ? 0 : Math.min(1f, sp2 / (kd == 1 ? 400f : 90f)) * 0.10f;
                float f = 36 + Math.max(0, lv) * 52;
                for (int i = 0; i < buf.length; i++) {
                    vol += (tv - vol) * 0.0015f;
                    float o;
                    if (kd == 1) {
                        float nz = r.nextFloat() * 2 - 1;
                        lp += (nz - lp) * (0.15f + 0.25f * Math.max(0, lv));
                        lp2 += (lp - lp2) * 0.4f;
                        lr += (nz - lr) * 0.025f;
                        phw += (800f + 1600f * Math.max(0, lv)) / 16000f;
                        if (phw > 1) phw -= 1;
                        float whine = fsin(phw * 6.2832f) * 0.08f;
                        o = vol * (lp2 + lr * (abb ? 3.2f : 1.4f) + whine) + lp * wind;
                    } else if (kd == 2) {
                        phb += 17.5f / 16000f;
                        if (phb > 1) phb -= 1;
                        float e = 0.5f + 0.5f * fsin(phb * 6.2832f);
                        float e2 = e * e, e6 = e2 * e2 * e2;
                        float nz = r.nextFloat() * 2 - 1;
                        lr += (nz - lr) * 0.05f;
                        lp += (nz - lp) * 0.2f;
                        phd += 70f / 16000f;
                        if (phd > 1) phd -= 1;
                        phw += 1100f / 16000f;
                        if (phw > 1) phw -= 1;
                        o = vol * (e6 * (lr * 3.5f + lp * 0.4f) + fsin(phd * 6.2832f) * 0.22f + fsin(phw * 6.2832f) * 0.05f) + lp * wind * 0.5f;
                    } else {
                        ph += f / 16000f;
                        if (ph > 1) ph -= 1;
                        ph3 += (f * 2.03f) / 16000f;
                        if (ph3 > 1) ph3 -= 1;
                        float sm = fsin(ph * 6.2832f) * 0.6f + fsin(ph * 12.566f) * 0.3f + fsin(ph3 * 6.2832f) * 0.2f;
                        lp += ((r.nextFloat() * 2 - 1) - lp) * 0.12f;
                        o = sm * vol + lp * wind;
                    }
                    if (o > 0.95f) o = 0.95f;
                    if (o < -0.95f) o = -0.95f;
                    buf[i] = (short) (o * 18000);
                }
                try {
                    if (at != null) at.write(buf, 0, buf.length);
                } catch (Exception e) {
                    break;
                }
            }
        }
    }

    void beep(int tone, int ms) {
        if (!sound || tg == null) return;
        try {
            tg.startTone(tone, ms);
        } catch (Exception e) {
        }
    }

    void vibe(long ms) {
        try {
            if (sound && vib != null) vib.vibrate(ms);
        } catch (Exception e) {
        }
    }

    void toggleSound() {
        sound = !sound;
        sp.edit().putBoolean("snd", sound).apply();
        if (sound) eng.start();
        else eng.stop();
    }

    // ---------------- UCUS ----------------

    float gearH() {
        return 1.35f + 0.65f * gearPos;
    }

    void say(String t, float dur) {
        atc = t;
        atcT = dur;
    }

    int nearAp(float x, float z) {
        int b = 0;
        float m = 1e9f;
        for (int i = 0; i < AP.length; i++) {
            float d = dist2d(x, z, AP[i][0], AP[i][1]);
            if (d < m) {
                m = d;
                b = i;
            }
        }
        return b;
    }

    boolean onRunway(float x, float z) {
        for (int i = 0; i < AP.length; i++)
            if (Math.abs(x - AP[i][0]) <= 24 && Math.abs(z - AP[i][1]) <= 1230) return true;
        return false;
    }

    boolean hardSurface(float x, float z) {
        if (onRunway(x, z)) return true;
        int a = nearAp(x, z);
        float lx = x - AP[a][0], lz = z - AP[a][1];
        if (Math.abs(lx + 130) <= 15 && Math.abs(lz) <= 1180) return true;
        if (lx >= -141 && lx <= -22) {
            float[] cz = {-1100, -300, 400, 1100};
            for (int k = 0; k < 4; k++) if (Math.abs(lz - cz[k]) <= 12) return true;
        }
        if (lx >= -305 && lx <= -165 && lz >= -430 && lz <= 330) return true;
        return roadLand(x, z);
    }

    void resetFlight() {
        boolean nrt = mission == 5 && AP[dstAp][1] < AP[orgAp][1];
        px = AP[orgAp][0];
        pz = AP[orgAp][1] + (nrt ? 1150 : -1150);
        hd = nrt ? 3.14159f : 0;
        startZ = pz;
        if (mission == 6 && ac != 3) {
            px = 165;
            pz = -115;
            hd = -1.5708f;
            startZ = -1150;
        }
        if (mission == 6 && ac == 3) {
            px = PADX;
            pz = PADZ;
            hd = 0;
            startZ = pz;
        }
        vs = 0;
        roadLanded = false;
        wrongSaid = false;
        gam = 0;
        alpha = 0;
        roll = 0;
        v = 0;
        thr = 0;
        gearPos = 1;
        gearTarget = 1;
        flap = 1;
        onGround = true;
        brake = false;
        py = terrainH(px, pz) + gearH();
        ringIdx = 0;
        score = 0;
        landScore = 0;
        tdSink = 0;
        touched = false;
        landedOnce = false;
        atc = "";
        atcT = 0;
        hintT = 16;
        crashT = 0;
        shake = 0;
        newBest = false;
        uniSaid = false;
        townSaid = false;
        ctlX = 0;
        ctlY = 0;
        stallT = 0;
        warnBeep = 0;
        pitch = 0;
        camMode = 0;
        airT = 0;
        rotSaid = false;
        warnRwy = false;
    }

    boolean landedOnce;

    void startMission(int m) {
        mission = m;
        if (m != 6) ac = 0;
        setAircraft(ac);
        if (m == 5) {
            orgAp = selOrg;
            dstAp = selDst;
            applyTod(selTod);
        } else {
            orgAp = 0;
            dstAp = 0;
            applyTod(m == 2 ? 1 : (m == 3 ? 2 : 0));
        }
        windX = m == 3 ? 3.5f : (m == 5 ? 1.5f : 0);
        windZ = m == 3 ? 1.0f : (m == 5 ? -1.0f : 0);
        turb = m == 2 ? 0.22f : (m == 3 ? 0.4f : (m == 5 ? 0.12f : 0));
        rings = mRings[m];
        resetFlight();
        if (m == 6) {
            resetTargets();
            resetAid();
            resetMil();
            tkoSaid = false;
            gearSaid = false;
            chatterSaid = false;
            chatT = 25;
            milDoneSaid = false;
            fireId = -1;
            fireT = 0;
        }
        state = PLAY;
        for (int i = 0; i < 16; i++) pd[i] = false;
        stickId = -1;
        thrId = -1;
        pBrake = false;
        say(APS[orgAp] + " Kule: Aslanlı Air 101, pist " + (hd == 0 ? "36" : "18") + ", kalkış izni var. Gazı aç!", 7);
        if (m == 6) {
            String gz = milKind == 0 ? "Sahada 8 hedef var." : new String[]{"", "Aslanlı", "Akçakale", "Şanlıurfa"}[milKind] + " afet bölgesi: 5 noktaya yardım bekleniyor.";
            if (ac == 3) say("Ana Jet Üs: " + hail() + ", hoş geldiniz! " + gz + " Gazı %50'ye çek, asılı kal, sonra yüksel!", 9);
            else say("Ana Jet Üs: " + hail() + ", çağrı adın ASLAN-1. " + gz + " Taksi yolundan pist başına sağa dön, kalkış izni var!", 10);
        }
        if (sound) eng.start();
    }

    void saveBest() {
        newBest = false;
        if (score > mBest[mission]) {
            mBest[mission] = score;
            newBest = true;
            sp.edit().putInt("b" + mission, score).apply();
        }
    }

    String[] crashJokes = {
            "Kule: Bu iniş değil, sanat performansıydı.",
            "Kule: Radardan kayboldun. Çay demliyoruz.",
            "Kule: Uçak pert, pilot efsane.",
            "Kule: Aslanlı Üniversitesi uçuş dersi açmayı düşünüyor.",
            "Kule: Sigorta şirketini aramıyoruz bile."};

    void crash(String title, String why) {
        if (state != PLAY) return;
        state = OVER;
        overT = 0;
        crashT = 0;
        crashTitle = title;
        crashMsg = why + "\n" + crashJokes[rnd.nextInt(crashJokes.length)];
        shake = 1f;
        camMode = 1;
        beep(ToneGenerator.TONE_SUP_ERROR, 400);
        vibe(300);
        saveBest();
        eng.level = -1;
    }

    void winMission() {
        if (state != PLAY) return;
        state = WIN;
        winT = 0;
        overT = 0;
        stars = tdSink <= 1.6f ? 3 : (tdSink <= 3.2f ? 2 : 1);
        if (supporter) score += 250;
        if (mission == 5) score += 500;
        saveBest();
        SharedPreferences.Editor ed = sp.edit();
        if (stars > mStars[mission]) {
            mStars[mission] = stars;
            ed.putInt("s" + mission, stars);
        }
        if (mission < 3 && unlocked < mission + 1) {
            unlocked = mission + 1;
            ed.putInt("unl", unlocked);
        }
        ed.apply();
        beep(ToneGenerator.TONE_SUP_CONFIRM, 400);
        vibe(120);
        eng.level = -1;
    }

    boolean hitWorld() {
        for (int i = 0; i < world.size(); i++) {
            Obj o = world.get(i);
            if (o.type == O_TREE || o.type == O_CLOUD) continue;
            float dx = px - o.x, dz = pz - o.z;
            float big = Math.max(o.w, o.d) * 0.75f + 12;
            if (dx * dx + dz * dz > big * big) continue;
            float top = o.y + o.h + (o.type == O_HOUSE ? o.rh : 0);
            if (py - gearH() > top + 1 || py + 1.2f < o.y) continue;
            if (o.type == O_CYL) {
                float r = o.w / 2 + 5;
                if (dx * dx + dz * dz < r * r) return true;
                continue;
            }
            float lx = dx * o.cr - dz * o.sr, lz = dx * o.sr + dz * o.cr;
            if (Math.abs(lx) < o.w / 2 + 5 && Math.abs(lz) < o.d / 2 + 5) return true;
        }
        return false;
    }

    float stallSpeed() {
        return fsqrt(G / (acCq[ac] * (1.35f + flapCLmax[flap])));
    }

    void touchdown(float gH) {
        float sink = Math.max(0f, -vs);
        boolean roadL = roadLand(px, pz);
        boolean zoneOK = apDist(px, pz) < 2300 || roadL;
        if (gearPos < 0.85f) {
            crash("İNİŞ TAKIMI KAPALI!", "Karnının üstüne indin.");
            return;
        }
        if (!zoneOK) {
            crash("PİST DIŞI İNİŞ!", "Burası havalimanı değil, tarla.");
            return;
        }
        if (sink > 5.5f || Math.abs(roll) > 0.30f || alpha > 0.30f) {
            crash("SERT İNİŞ!", "İniş takımı bu kadarını kaldırmaz.");
            return;
        }
        onGround = true;
        gam = 0;
        py = gH + gearH();
        tdSink = sink;
        touched = true;
        boolean rw = onRunway(px, pz);
        if (roadL && apDist(px, pz) >= 2300 && !roadLanded) {
            roadLanded = true;
            score += 150;
            say("Kule: Yol üstüne iniş! Bu iş cesaret ister, +150 puan.", 5);
        }
        int pts = sink < 1.5f ? 300 : (sink < 3f ? 200 : (sink < 4.2f ? 120 : 60));
        String g = sink < 1.5f ? "TEREYAĞI GİBİ İNİŞ!" : (sink < 3f ? "Güzel iniş." : (sink < 4.2f ? "Biraz sert oldu." : "Sert iniş!"));
        if (rw) pts += (int) (100 * (1 - Math.min(1f, Math.abs(px) / 22f)));
        boolean done = mission == 4 || (mission == 5 ? nearAp(px, pz) == dstAp : (mission == 6 ? milLeft() == 0 : ringIdx >= rings.length));
        if (done && !landedOnce) {
            landedOnce = true;
            landScore = pts;
            score += pts;
            say("Kule: " + g + " Pistte kalın, frenleyin.", 5);
        } else if (!done) {
            say("Kule: Görev bitmedi, tekrar havalanabilirsin.", 5);
        }
        beep(ToneGenerator.TONE_PROP_BEEP2, 100);
        vibe(60);
        shake = 0.4f;
    }

    void physics(float dt) {
        if (ac == 3) {
            heliPhysics(dt);
            return;
        }
        float Cq = acCq[ac];
        float vv = Math.max(v, 10f);
        float cl0 = 0.12f + flapCL[flap];
        float aSlope = 5.2f;
        float clmax = 1.35f + flapCLmax[flap];
        float stallA = (clmax - cl0) / aSlope;
        float cosR = Math.max(0.5f, fcos(roll));
        float cosG = fcos(gam);
        if (onGround) {
            float aT = clamp(ctlY, 0, 1) * 0.20f;
            alpha += (aT - alpha) * Math.min(1f, dt * 3f);
        } else {
            float clLevel = G * cosG / (cosR * Cq * vv * vv);
            float aLevel = clamp((clLevel - cl0) / aSlope, -0.12f, 0.5f);
            float aCmd = aLevel + ctlY * (ac == 1 || ac == 2 ? Math.min(0.14f, 7f * G / (aSlope * Cq * vv * vv)) : 0.10f);
            if (turb > 0) aCmd += turb * 0.012f * (fsin(tm * 1.9f) + fsin(tm * 4.3f));
            alpha += (aCmd - alpha) * Math.min(1f, dt * 3f);
        }
        float cl = cl0 + aSlope * alpha;
        boolean stalled = alpha > stallA && !onGround;
        if (stalled) cl = Math.max(0.45f, clmax - (alpha - stallA) * 7f);
        else if (cl > clmax) cl = clmax;
        float aL = Cq * v * v * cl;
        float T;
        if (ac == 1 || ac == 2) {
            float tf = thr <= 0.88f ? thr / 0.88f * 0.6f : 0.6f + (thr - 0.88f) / 0.12f * 0.4f;
            T = tf * acTA[ac] * (1 - v / acVT[ac]);
            abOn = thr > 0.88f && !(mission == 6 && fuel <= 0);
        } else {
            T = thr * 3.2f * (1 - v / 190f);
            abOn = false;
        }
        if (mission == 6 && fuel <= 0) T = 0;
        float cd = acCd[ac] + flapCD[flap] + 0.022f * gearPos + 0.05f * cl * cl;
        if (stalled) cd += 0.08f;
        float D = cd * Cq * v * v;
        stallNow = stalled || (!onGround && v < stallSpeed() * 1.04f);
        if (gearPos != gearTarget) {
            float st = dt * 0.35f;
            gearPos += clamp(gearTarget - gearPos, -st, st);
        }
        if (onGround) {
            float wt = clamp(1 - aL / G, 0f, 1f);
            boolean hard = hardSurface(px, pz);
            float fr = (hard ? 0.30f : 1.4f) * wt + (brake ? 5.5f * wt : 0f);
            v += (T - D) * dt;
            if (v > 0) v = Math.max(0f, v - fr * dt);
            hd += ctlX * 0.5f * clamp(v / 5f, 0f, 1f) * (1 - clamp(v / 80f, 0f, 0.85f)) * dt;
            roll += (0 - roll) * Math.min(1f, dt * 4f);
            gam = 0;
            vs = 0;
            if (!rotSaid && ac == 0 && v > 36f && thr > 0.3f) {
                rotSaid = true;
                say("Kule: 70 knot! Şimdi sol parmağı AŞAĞI çek, burun kalkacak!", 5);
                beep(ToneGenerator.TONE_PROP_ACK, 150);
            }
            if (aL * cosR > G && alpha > 0.02f && v > 25) {
                onGround = false;
                gam = 0.02f;
                airT = 4f;
                beep(ToneGenerator.TONE_PROP_BEEP2, 120);
                vibe(40);
                say("Kule: Havalandınız. İniş takımını toplayabilirsiniz.", 5);
            }
            if (!hard && apDist(px, pz) > 2300) {
                crash("PİST DIŞINA ÇIKTIN!", "Tarlada taksi yapılmaz.");
                return;
            }
        } else {
            float dg = (aL * cosR - G * cosG) / Math.max(v, 15f);
            gam += dg * dt;
            gam = clamp(gam, -1.45f, 1.2f);
            v += (T - D - G * fsin(gam)) * dt;
            if (v < 3) v = 3;
            float rollT = ctlX * (ac == 1 || ac == 2 ? 1.25f : 0.9f);
            if (turb > 0) rollT += turb * 0.05f * (fsin(tm * 1.3f) + fsin(tm * 3.1f));
            roll += (rollT - roll) * Math.min(1f, dt * (ac == 1 || ac == 2 ? 4.5f : 2.2f));
            hd += G * (float) Math.tan(roll) / Math.max(v, 25f) * dt;
        }
        float cg = fcos(gam), sg = fsin(gam);
        px += (v * cg * fsin(hd) + (onGround ? 0 : windX)) * dt;
        pz += (v * cg * fcos(hd) + (onGround ? 0 : windZ)) * dt;
        if (!onGround) {
            vs = v * sg;
            py += vs * dt;
        }
        pitch = onGround ? alpha : gam + alpha;
        float gH = terrainH(px, pz);
        if (!onGround && py - gearH() <= gH + 0.02f) touchdown(gH);
        if (state != PLAY) return;
        if (onGround) py = terrainH(px, pz) + gearH();
        if (hitWorld()) crash("ÇARPTIN!", "Bir binaya ya da kuleye sürttün.");
    }

    void heliPhysics(float dt) {
        stallNow = false;
        float tv = clamp(-ctlY, 0f, 1f) * 72f;
        if (onGround) tv *= 0.08f;
        if (pBrake) tv = 0;
        v += (tv - v) * Math.min(1f, dt * (pBrake ? 1.6f : 0.55f));
        if (v < 0) v = 0;
        hd += ctlX * 0.9f * dt;
        float vsT = Math.abs(thr - 0.5f) < 0.04f ? 0f : (thr - 0.5f) * 28f;
        if (mission == 6 && fuel <= 0) {
            vsT = onGround ? 0f : -7f;
            tv = 0;
        }
        vs += (vsT - vs) * Math.min(1f, dt * 1.5f);
        if (onGround) {
            if (vsT > 0.6f) {
                onGround = false;
                vs = Math.max(vs, 0.8f);
                py += 0.05f;
                airT = 3f;
                beep(ToneGenerator.TONE_PROP_BEEP2, 120);
            } else vs = 0;
            v *= Math.max(0f, 1f - dt * 1.5f);
        }
        roll += (ctlX * 0.75f * clamp(v / 22f, 0.45f, 1f) - roll) * Math.min(1f, dt * 2f);
        alpha = -0.30f * clamp(v / 72f, 0f, 1f);
        gam = 0;
        pitch = alpha;
        px += (v * fsin(hd) + (onGround ? 0 : windX)) * dt;
        pz += (v * fcos(hd) + (onGround ? 0 : windZ)) * dt;
        if (!onGround) py += vs * dt;
        float gH = terrainH(px, pz), gh = gearH();
        if (!onGround && vs <= 0f && py - gh <= gH + 0.02f) {
            if (waterAt(px, pz) > 0.5f) {
                crash("SUYA İNDİN!", "Helikopter yüzemez.");
                return;
            }
            if (vs < -5f || v > 20f) {
                crash("SERT İNİŞ!", "Helikopter bu kadar sert inişi kaldırmaz.");
                return;
            }
            tdSink = Math.max(0f, -vs);
            onGround = true;
            vs = 0;
            touched = true;
            beep(ToneGenerator.TONE_PROP_BEEP2, 100);
            vibe(40);
        }
        if (onGround) py = terrainH(px, pz) + gh;
        if (hitWorld()) crash("ÇARPTIN!", "Bir yere sürttün.");
    }

    void spawnBullet() {
        int k = -1;
        for (int i = 0; i < 48; i++)
            if (bul[i] <= 0) {
                k = i;
                break;
            }
        if (k < 0) return;
        float cp2 = fcos(pitch), dx = fsin(hd) * cp2, dy = fsin(pitch), dz = fcos(hd) * cp2;
        float sp2 = 900f + v;
        bux[k] = px + dx * 14;
        buy[k] = py + dy * 14 - 0.3f;
        buz[k] = pz + dz * 14;
        bvx[k] = dx * sp2;
        bvy[k] = dy * sp2;
        bvz[k] = dz * sp2;
        bul[k] = 2.0f;
        vibe(8);
    }

    void hitTarget(int i) {
        float[] g = tgl.get(i);
        g[2] = 0;
        Obj[] ob = tgOb.get(i);
        ob[0].range = 0;
        ob[1].range = 0;
        ob[0].y = -500;
        ob[1].y = -500;
        Decal[] dc = tgDc.get(i);
        for (int k = 0; k < 3; k++) dc[k].range = 0;
        tgtLeft--;
        score += 150;
        exl.add(new float[]{g[0], terrainH(g[0], g[1]) + 4, g[1], 0});
        beep(ToneGenerator.TONE_PROP_ACK, 150);
        vibe(70);
        if (tgtLeft > 0) say("HEDEF İMHA!  +150  (kalan " + tgtLeft + ")", 2.5f);
    }

    void stepBullets(float dt) {
        float h = dt / 3f;
        for (int st = 0; st < 3; st++)
            for (int i = 0; i < 48; i++) {
                if (bul[i] <= 0) continue;
                bux[i] += bvx[i] * h;
                buy[i] += bvy[i] * h;
                buz[i] += bvz[i] * h;
                bvy[i] -= 6f * h;
                bul[i] -= h;
                if (buy[i] < terrainH(bux[i], buz[i])) {
                    bul[i] = 0;
                    continue;
                }
                for (int g = 0; g < tgl.size(); g++) {
                    float[] t2 = tgl.get(g);
                    if (t2[2] < 0.5f) continue;
                    float dx = bux[i] - t2[0], dz = buz[i] - t2[1], dy = buy[i] - (terrainH(t2[0], t2[1]) + 3f);
                    if (dx * dx + dz * dz + dy * dy < 16f * 16f) {
                        bul[i] = 0;
                        hitTarget(g);
                        break;
                    }
                }
            }
    }

    void resetMil() {
        fuel = 100;
        refT = 0;
        nvg = false;
        lowSaid = false;
        outSaid = false;
        refSaid = false;
        tka = 0.5f;
        updTanker(0);
    }

    void updTanker(float dt) {
        tka += 120f / TKR * dt;
        tkx = TKCX + TKR * fcos(tka);
        tkz = TKCZ + TKR * fsin(tka);
        tky = TKY;
        tkhd = fatan2(-fsin(tka), fcos(tka));
    }

    int milLeft() {
        return milKind == 0 ? tgtLeft : aidLeft;
    }

    void milSupport(float dt) {
        if (!onGround && !tkoSaid) {
            tkoSaid = true;
            say("Ana Jet Üs: Havalandın " + hail() + "! İniş takımını topla.", 5);
        }
        chatT -= dt;
        if (chatT <= 0 && !onGround && state == PLAY) {
            String[] ch = {"Telsiz: ASLAN-1, radar temiz, rotan serbest.", "Ana Jet Üs: " + hail() + ", yakıtını kontrol et.", "Telsiz: Hava sakin, harika uçuyorsun " + RANKS[rk] + " " + (pName.length() > 0 ? pName : "") + "!", "Ana Jet Üs: ASLAN-1, kule seni takip ediyor."};
            say(ch[(int) (tm * 7) % 4], 4);
            chatT = 40 + (tm * 13) % 20;
        }
        float rate = (0.03f + 0.12f * thr + (abOn ? 0.30f : 0f)) * (ac == 3 ? 0.7f : 1f) * (onGround && v < 3 ? 0.3f : 1f);
        fuel = Math.max(0f, fuel - rate * dt);
        updTanker(dt);
        float dx = px - tkx, dy = py - tky, dz = pz - tkz;
        float d2 = dx * dx + dy * dy + dz * dz;
        if (!onGround && d2 < 110f * 110f) {
            fuel = Math.min(100f, fuel + 7f * dt);
            refT = 0.5f;
            if (!refSaid) {
                refSaid = true;
                say("İkmal uçağı: " + hail() + ", bağlantı kuruldu! Yakıt doluyor, düz git.", 4);
            }
        } else {
            refT = Math.max(0f, refT - dt);
            if (d2 > 300f * 300f) refSaid = false;
        }
        if (onGround && v < 8 && dist2d(px, pz, 330, -200) < 700) fuel = Math.min(100f, fuel + 10f * dt);
        if (fuel > 25) lowSaid = false;
        if (fuel > 5) outSaid = false;
        if (fuel < 20 && fuel > 0 && !lowSaid) {
            lowSaid = true;
            say("DÜŞÜK YAKIT! " + hail() + ", ikmal uçağını bul ya da üsse dön.", 5);
        }
        if (fuel <= 0 && !outSaid) {
            outSaid = true;
            say("YAKIT BİTTİ! Motor durdu!", 6);
        }
    }

    void missionMil(float dt) {
        milSupport(dt);
        fireT -= dt;
        if (milKind == 0 && fireId >= 0 && pd[fireId] && fireT <= 0) {
            spawnBullet();
            fireT = 0.07f;
        }
        stepBullets(dt);
        for (int i = exl.size() - 1; i >= 0; i--) {
            float[] e = exl.get(i);
            e[3] += dt;
            if (e[3] > 1.4f) exl.remove(i);
        }
        if (milLeft() > 0) {
            float bd = 1e18f;
            int bi = -1;
            if (milKind == 0) {
                for (int i = 0; i < tgl.size(); i++) {
                    float[] g = tgl.get(i);
                    if (g[2] < 0.5f) continue;
                    float dx = g[0] - px, dz = g[1] - pz, d2 = dx * dx + dz * dz;
                    if (d2 < bd) {
                        bd = d2;
                        bi = i;
                    }
                }
                if (bi >= 0) {
                    tgtX = tgl.get(bi)[0];
                    tgtZ = tgl.get(bi)[1];
                    tgtY = terrainH(tgtX, tgtZ) + 3;
                    hasTgt = true;
                }
            } else {
                for (int i = 0; i < aid.size(); i++) {
                    float[] g = aid.get(i);
                    if (g[2] < 0.5f) continue;
                    float dx = g[0] - px, dz = g[1] - pz, d2 = dx * dx + dz * dz;
                    if (d2 < bd) {
                        bd = d2;
                        bi = i;
                    }
                }
                if (bi >= 0) {
                    float[] g = aid.get(bi);
                    tgtX = g[0];
                    tgtZ = g[1];
                    tgtY = terrainH(tgtX, tgtZ) + 40;
                    hasTgt = true;
                    float agl = py - gearH() - terrainH(px, pz);
                    boolean low = ac == 3 ? (agl < 70 && v < 30) : agl < 220;
                    if (!onGround && low && fsqrt(bd) < 170f) {
                        hideAid(bi);
                        aidLeft--;
                        score += 150;
                        beep(ToneGenerator.TONE_PROP_ACK, 150);
                        vibe(60);
                        if (aidLeft > 0) say("Yardım teslim! " + hail() + ", afetzedeler teşekkür ediyor. Kalan: " + aidLeft, 3.5f);
                    }
                }
            }
        } else {
            if (!milDoneSaid) {
                milDoneSaid = true;
                say(milKind == 0 ? "Tüm hedefler imha edildi " + hail() + "! Üsse dön ve in." : "Tüm noktalara yardım ulaştı " + hail() + "! Üsse dön ve in.", 6);
            }
            tgtX = ac == 3 ? PADX : 0;
            tgtZ = ac == 3 ? PADZ : -300;
            tgtY = 0;
            hasTgt = true;
            if (onGround && v < 3) {
                if (ac == 3 ? dist2d(px, pz, PADX, PADZ) < 45 : (hardSurface(px, pz) && apDist(px, pz) < 2300)) winMission();
            }
        }
    }

    boolean stallNow;

    float tgtX, tgtY, tgtZ, tgtDist, tgtBear;
    boolean hasTgt;

    void missionUpdate(float dt) {
        hasTgt = false;
        if (!onGround) wrongSaid = false;
        if (mission == 6) missionMil(dt);
        if (mission == 5) {
            tgtX = AP[dstAp][0];
            tgtY = 0;
            tgtZ = AP[dstAp][1];
            hasTgt = true;
            if (onGround && v < 3 && hardSurface(px, pz) && apDist(px, pz) < 2300) {
                int na = nearAp(px, pz);
                if (na == dstAp) {
                    winMission();
                    return;
                } else if (!wrongSaid) {
                    wrongSaid = true;
                    say("Kule: Burası " + APS[na] + ", hedefin " + APS[dstAp] + ". Tekrar kalkabilirsin.", 6);
                }
            }
        }
        if (mission < 4) {
            if (ringIdx < rings.length) {
                float[] r = rings[ringIdx];
                tgtX = r[0];
                tgtY = r[1];
                tgtZ = r[2];
                hasTgt = true;
                float dx = px - r[0], dy = py - r[1], dz = pz - r[2];
                if (!onGround && fsqrt(dx * dx + dy * dy + dz * dz) < r[3] * 1.05f) {
                    ringIdx++;
                    score += 100;
                    beep(ToneGenerator.TONE_PROP_ACK, 120);
                    if (ringIdx >= rings.length)
                        say("Kule: Tüm halkalar tamam! Pist 36'ya iniş izni. İniş takımı açık, flap 30.", 7);
                    else say("HALKA " + ringIdx + " / " + rings.length + "  +100", 2.5f);
                }
            } else {
                tgtX = 0;
                tgtY = 0;
                tgtZ = -1100;
                hasTgt = true;
                if (onGround && v < 3 && hardSurface(px, pz) && apDist(px, pz) < 2300) {
                    winMission();
                    return;
                }
            }
        }
        if (hasTgt) {
            float dx = tgtX - px, dz = tgtZ - pz;
            tgtDist = fsqrt(dx * dx + dz * dz);
            tgtBear = fatan2(dx, dz) - hd;
            while (tgtBear > 3.14159f) tgtBear -= 6.28318f;
            while (tgtBear < -3.14159f) tgtBear += 6.28318f;
        }
        if (!uniSaid && !onGround && dist2d(px, pz, UX, UZ) < 650) {
            uniSaid = true;
            say("Aslanlı Üniversitesi üzerindesiniz. Öğrenciler el sallıyor!", 4);
        }
        if (!townSaid && !onGround && dist2d(px, pz, TX, TZ) < 650) {
            townSaid = true;
            say("Aslanlı köyü: Badağ Petrol'ün önü kalabalık, değirmen çalışıyor!", 4);
        }
    }

    void updatePlay(float dt) {
        float tx = 0, ty = 0;
        if (stickId >= 0 && pd[stickId]) {
            float R = 110 * s;
            tx = clamp((pxs[stickId] - stickX0) / R, -1, 1);
            ty = clamp((pys[stickId] - stickY0) / R, -1, 1);
            if (Math.abs(tx) < 0.08f) tx = 0;
            if (Math.abs(ty) < 0.08f) ty = 0;
            tx = tx * 0.7f + tx * Math.abs(tx) * 0.3f;
            ty = ty * 0.7f + ty * Math.abs(ty) * 0.3f;
            if (invertY) ty = -ty;
        }
        ctlX += (tx - ctlX) * Math.min(1f, dt * 10f);
        ctlY += (ty - ctlY) * Math.min(1f, dt * 10f);
        brake = pBrake;
        if (atcT > 0) atcT -= dt;
        if (hintT > 0) hintT -= dt;
        if (airT > 0) airT -= dt;
        if (shake > 0) shake -= dt;
        propA += dt * (10 + thr * 60);
        int steps = dt > 0.025f ? 2 : 1;
        for (int i = 0; i < steps && state == PLAY; i++) physics(dt / steps);
        if (state != PLAY) return;
        missionUpdate(dt);
        if (state != PLAY) return;
        // uyarilar
        float agl = py - gearH() - terrainH(px, pz);
        float ahead = terrainH(px + fsin(hd) * v * 6f, pz + fcos(hd) * v * 6f);
        float gHere = terrainH(px, pz);
        warnPull = !onGround && ((agl < 120 && vs < -9) || (ahead > py - 30 && ahead - gHere > 20 && agl < 400 && v > 30));
        warnGear = !onGround && gearPos < 0.9f && agl < 140 && thr < 0.7f && vs < -1;
        warnRwy = onGround && v > 28 && onRunway(px, pz) && Math.abs(pz - startZ) > 1800;
        warnBeep -= dt;
        if (warnBeep <= 0 && (stallNow || warnPull)) {
            warnBeep = 0.5f;
            beep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 200);
        }
        eng.level = ac == 3 ? 0.45f + 0.55f * thr : thr;
        eng.ab = abOn;
        eng.spd = v;
    }

    boolean warnPull, warnGear, warnRwy, rotSaid;
    float airT;

    // ---------------- KAMERA ----------------

    void orbitCam(float tx, float ty, float tz, float r, float h, float ang) {
        float x = tx + fsin(ang) * r, z = tz + fcos(ang) * r, y = ty + h;
        float hdg = fatan2(tx - x, tz - z);
        float pit = fatan2(ty + 15 - y, r);
        setCam(x, y, z, hdg, pit, 0);
    }

    void setMenuCam() {
        orbitCam(-120, 0, -250, 1250, 170, tm * 0.09f + 2.4f);
    }

    void setFlightCam() {
        basis(hd, pitch, roll, pb);
        if (camMode == 0) {
            float x = px + pb[3] * 1.35f + pb[6] * 3.2f, y = py + pb[4] * 1.35f + pb[7] * 3.2f, z = pz + pb[5] * 1.35f + pb[8] * 3.2f;
            float sh = shake > 0 ? shake * 0.25f : 0;
            setCam(x + (rnd.nextFloat() - 0.5f) * sh, y + (rnd.nextFloat() - 0.5f) * sh, z + (rnd.nextFloat() - 0.5f) * sh, hd, pitch, roll);
        } else {
            float cp = pitch * 0.55f - 0.07f, cr2 = roll * 0.5f;
            basis(hd, cp, cr2, tb);
            float x = px - tb[6] * 34f, y = py - tb[7] * 34f + 8f, z = pz - tb[8] * 34f;
            float gy = terrainH(x, z) + 3;
            if (y < gy) y = gy;
            float hdg = hd;
            float pit2 = fatan2(py - y, 34f) * 0.9f;
            setCam(x, y, z, hdg, pit2, cr2);
        }
    }

    // ---------------- GUNCELLE ----------------

    void update(float dt) {
        tm += dt;
        if (state == SPLASH) {
            splashT += dt;
            if (splashT > 2.9f) state = MENU;
            return;
        }
        if (state == MENU || state == SELECT || state == ABOUT || state == SEFER || state == ACSEL || state == PROFILE || state == MSEL) {
            setMenuCam();
            eng.level = -1;
            return;
        }
        if (state == PLAY) {
            updatePlay(dt);
            if (state == PLAY) setFlightCam();
            else setFlightCam();
        } else if (state == OVER) {
            overT += dt;
            crashT += dt;
            if (shake > 0) shake -= dt;
            setFlightCam();
        } else if (state == WIN) {
            winT += dt;
            overT += dt;
            orbitCam(px, py, pz, 70, 14, tm * 0.4f);
            if (onGround) {
                v = Math.max(0, v - 4 * dt);
            }
        } else if (state == PAUSED) {
            setFlightCam();
        }
    }

    // ---------------- DUNYA CIZIMI ----------------

    int emis(int col, float dist) {
        int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
        float f = fogK(dist);
        return 0xFF000000 | ((int) (r + (fr - r) * f) << 16) | ((int) (g + (fg - g) * f) << 8) | (int) (b + (fb - b) * f);
    }

    void drawSky(Canvas c) {
        float yH = cy + F * (float) Math.tan(clamp(camPitch, -1.4f, 1.4f));
        c.save();
        c.rotate(-(float) Math.toDegrees(camRoll), cx, cy);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, yH - H * 1.3f, 0, yH, skyTop, skyBot, Shader.TileMode.CLAMP));
        c.drawRect(-W, yH - 4000, 2 * W, yH, p);
        p.setShader(null);
        p.setColor(skyBot);
        c.drawRect(-W, yH - 1, 2 * W, yH + 4000, p);
        c.restore();
        p.setStyle(Paint.Style.FILL);
        if (tod == 2) {
            p.setColor(0xFFFFFFFF);
            for (int i = 0; i < 90; i++) {
                if (!proj(cpx + starDir[3 * i] * 20000, cpy + starDir[3 * i + 1] * 20000, cpz + starDir[3 * i + 2] * 20000)) continue;
                p.setAlpha(120 + (int) (100 * Math.abs(Math.sin(tm * 1.3 + i))));
                c.drawCircle(pj[0], pj[1], (0.9f + (i % 3) * 0.5f) * s, p);
            }
            p.setAlpha(255);
        }
        if (proj(cpx + sunx * 20000, cpy + suny * 20000, cpz + sunz * 20000)) {
            if (tod == 2) {
                p.setColor(0x22F5F3CE);
                c.drawCircle(pj[0], pj[1], 70 * s, p);
                p.setColor(0xFFF5F3CE);
                c.drawCircle(pj[0], pj[1], 30 * s, p);
                p.setColor(skyTop);
                c.drawCircle(pj[0] + 11 * s, pj[1] - 5 * s, 27 * s, p);
            } else {
                p.setColor(tod == 1 ? 0x44FF8A3D : 0x33FFF3C4);
                c.drawCircle(pj[0], pj[1], (tod == 1 ? 140 : 100) * s, p);
                p.setColor(tod == 1 ? 0xFFFFD08A : 0xFFFFF8D6);
                c.drawCircle(pj[0], pj[1], (tod == 1 ? 58 : 40) * s, p);
            }
        }
    }

    void drawTerrain(Canvas c) {
        float M = 60000;
        w4[0] = cpx - M;
        w4[1] = 0;
        w4[2] = cpz - M;
        w4[3] = cpx + M;
        w4[4] = 0;
        w4[5] = cpz - M;
        w4[6] = cpx + M;
        w4[7] = 0;
        w4[8] = cpz + M;
        w4[9] = cpx - M;
        w4[10] = 0;
        w4[11] = cpz + M;
        p.setAntiAlias(false);
        poly3(c, w4, 4, lit(0xFF8E9560, amb, 60000));
        int ra = quality == 1 ? 10 : 7;
        int rb = quality == 1 ? 8 : 7;
        int skip = (int) Math.floor((ra * 300f - 900f) / 1800f);
        drawTerrainLevel(c, 1800f, MAXRB, rb, hB, ordB, skip, 3f);
        drawTerrainLevel(c, 300f, MAXR, ra, hA, ordA, -1, 0f);
        p.setAntiAlias(true);
    }

    void drawDecals(Canvas c) {
        float lt = amb + dif * suny * 0.9f;
        for (int i = 0; i < decals.size(); i++) {
            Decal d = decals.get(i);
            float dx = d.cx - cpx, dz = d.cz - cpz;
            float d2 = dx * dx + dz * dz;
            if (d2 > d.range * d.range * (quality == 1 ? 1f : 0.5f)) continue;
            float zc = dx * fx + (d.p[1] - cpy) * fy + dz * fz;
            if (d.rad < 0) {
                float m = 0;
                for (int k = 0; k < d.n; k++) m = Math.max(m, dist2d(d.p[3 * k], d.p[3 * k + 2], d.cx, d.cz));
                d.rad = m;
            }
            if (zc < -200 - d.rad) continue;
            float dist = fsqrt(d2 + (d.p[1] - cpy) * (d.p[1] - cpy));
            if (dist > 3500 && occluded(d.cx, d.p[1] + 2, d.cz)) continue;
            poly3(c, d.p, d.n, lit(d.col, lt, dist));
        }
    }

    float[] fa = new float[12];

    // w3 icindeki n noktali yuz; normal (nx,ny,nz); gorunmuyorsa cizmez
    void face(Canvas c, int n, float nx, float ny, float nz, int base, float dist) {
        float mx = 0, my = 0, mz = 0;
        for (int i = 0; i < n; i++) {
            mx += w3[3 * i];
            my += w3[3 * i + 1];
            mz += w3[3 * i + 2];
        }
        mx /= n;
        my /= n;
        mz /= n;
        if (nx * (cpx - mx) + ny * (cpy - my) + nz * (cpz - mz) <= 0) return;
        poly3(c, w3, n, lit(base, light(nx, ny, nz), dist));
    }

    void setQuad(float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3) {
        w3[0] = x0;
        w3[1] = y0;
        w3[2] = z0;
        w3[3] = x1;
        w3[4] = y1;
        w3[5] = z1;
        w3[6] = x2;
        w3[7] = y2;
        w3[8] = z2;
        w3[9] = x3;
        w3[10] = y3;
        w3[11] = z3;
    }

    float[] cxs = new float[16], czs = new float[16];

    void drawBoxLike(Canvas c, Obj o, float dist) {
        float hw = o.w / 2, hd2 = o.d / 2;
        float[] lxs = {-hw, hw, hw, -hw}, lzs = {-hd2, -hd2, hd2, hd2};
        for (int i = 0; i < 4; i++) {
            cxs[i] = o.x + lxs[i] * o.cr + lzs[i] * o.sr;
            czs[i] = o.z - lxs[i] * o.sr + lzs[i] * o.cr;
        }
        float y0 = o.y, y1 = o.y + o.h;
        float[] nlx = {0, 1, 0, -1}, nlz = {-1, 0, 1, 0};
        for (int k = 0; k < 4; k++) {
            int k1 = (k + 1) % 4;
            float nx = nlx[k] * o.cr + nlz[k] * o.sr, nz = -nlx[k] * o.sr + nlz[k] * o.cr;
            float fcx = (cxs[k] + cxs[k1]) / 2, fcz = (czs[k] + czs[k1]) / 2;
            if (nx * (cpx - fcx) + nz * (cpz - fcz) <= 0) continue;
            setQuad(cxs[k], y0, czs[k], cxs[k1], y0, czs[k1], cxs[k1], y1, czs[k1], cxs[k], y1, czs[k]);
            poly3(c, w3, 4, lit(o.c1, light(nx, 0, nz), dist));
            if (o.h >= 9 && dist < 2600) {
                float ax0 = cxs[k] + (cxs[k1] - cxs[k]) * 0.1f, az0 = czs[k] + (czs[k1] - czs[k]) * 0.1f;
                float bx0 = cxs[k] + (cxs[k1] - cxs[k]) * 0.9f, bz0 = czs[k] + (czs[k1] - czs[k]) * 0.9f;
                float wy0 = y0 + o.h * 0.30f, wy1 = y0 + o.h * 0.78f;
                setQuad(ax0, wy0, az0, bx0, wy0, bz0, bx0, wy1, bz0, ax0, wy1, az0);
                int wc;
                if (lightsOn) wc = o.lit ? emis(0xFFFFD98A, dist) : lit(0xFF1E2A3A, 1f, dist);
                else wc = lit(0xFF7FA0B5, light(nx, 0.2f, nz), dist);
                poly3(c, w3, 4, wc);
            }
        }
        if (o.type == O_BOX) {
            if (cpy > y1) {
                setQuad(cxs[0], y1, czs[0], cxs[1], y1, czs[1], cxs[2], y1, czs[2], cxs[3], y1, czs[3]);
                poly3(c, w3, 4, lit(o.c2, light(0, 1, 0), dist));
            }
        } else {
            // egimli cati: sirt yerel x ekseni boyunca
            float rh = o.rh, yr = y1 + rh;
            float m0x = o.x + (-hw) * o.cr, m0z = o.z - (-hw) * o.sr;
            float m1x = o.x + hw * o.cr, m1z = o.z - hw * o.sr;
            // on egim (yerel +z tarafi: kose 2,3) ve arka egim (kose 0,1)
            float ln = fsqrt(hd2 * hd2 + rh * rh);
            float ny0 = hd2 / ln, nz0 = rh / ln;
            // yerel normal (0,ny0,nz0) -> dunya
            float wnx = nz0 * o.sr, wnz = nz0 * o.cr;
            setQuad(cxs[3], y1, czs[3], cxs[2], y1, czs[2], m1x, yr, m1z, m0x, yr, m0z);
            face(c, 4, wnx, ny0, wnz, o.c2, dist);
            setQuad(cxs[0], y1, czs[0], cxs[1], y1, czs[1], m1x, yr, m1z, m0x, yr, m0z);
            face(c, 4, -wnx, ny0, -wnz, o.c2, dist);
            // alin ucgenler
            w3[0] = cxs[1];
            w3[1] = y1;
            w3[2] = czs[1];
            w3[3] = cxs[2];
            w3[4] = y1;
            w3[5] = czs[2];
            w3[6] = m1x;
            w3[7] = yr;
            w3[8] = m1z;
            face(c, 3, o.cr, 0, -o.sr, o.c1, dist);
            w3[0] = cxs[0];
            w3[1] = y1;
            w3[2] = czs[0];
            w3[3] = cxs[3];
            w3[4] = y1;
            w3[5] = czs[3];
            w3[6] = m0x;
            w3[7] = yr;
            w3[8] = m0z;
            face(c, 3, -o.cr, 0, o.sr, o.c1, dist);
        }
    }

    void drawCyl(Canvas c, Obj o, float dist) {
        int n = o.n;
        float r = o.w / 2, y0 = o.y, y1 = o.y + o.h;
        for (int k = 0; k < n; k++) {
            float a0 = k * 6.2832f / n, a1 = (k + 1) * 6.2832f / n, am = (a0 + a1) / 2;
            float x0 = o.x + fcos(a0) * r, z0 = o.z + fsin(a0) * r, x1 = o.x + fcos(a1) * r, z1 = o.z + fsin(a1) * r;
            float nx = fcos(am), nz = fsin(am);
            if (nx * (cpx - (x0 + x1) / 2) + nz * (cpz - (z0 + z1) / 2) <= 0) continue;
            setQuad(x0, y0, z0, x1, y0, z1, x1, y1, z1, x0, y1, z0);
            poly3(c, w3, 4, lit(o.c1, light(nx, 0, nz), dist));
        }
        if (cpy > y1) {
            for (int k = 0; k < n && k < 12; k++) {
                float a0 = k * 6.2832f / n;
                w3[3 * k] = o.x + fcos(a0) * r;
                w3[3 * k + 1] = y1;
                w3[3 * k + 2] = o.z + fsin(a0) * r;
            }
            poly3(c, w3, Math.min(n, 12), lit(o.c2, light(0, 1, 0), dist));
        }
    }

    void drawPyr(Canvas c, Obj o, float dist) {
        float hw = o.w / 2, hd2 = o.d / 2;
        float[] lxs = {-hw, hw, hw, -hw}, lzs = {-hd2, -hd2, hd2, hd2};
        for (int i = 0; i < 4; i++) {
            cxs[i] = o.x + lxs[i] * o.cr + lzs[i] * o.sr;
            czs[i] = o.z - lxs[i] * o.sr + lzs[i] * o.cr;
        }
        float[] nlx = {0, 1, 0, -1}, nlz = {-1, 0, 1, 0};
        for (int k = 0; k < 4; k++) {
            int k1 = (k + 1) % 4;
            float half = (k % 2 == 0) ? hd2 : hw;
            float lx = nlx[k] * o.h, lz = nlz[k] * o.h, ly = half;
            float l = fsqrt(lx * lx + ly * ly + lz * lz);
            float nx = (lx * o.cr + lz * o.sr) / l, nz = (-lx * o.sr + lz * o.cr) / l, ny = ly / l;
            w3[0] = cxs[k];
            w3[1] = o.y;
            w3[2] = czs[k];
            w3[3] = cxs[k1];
            w3[4] = o.y;
            w3[5] = czs[k1];
            w3[6] = o.x;
            w3[7] = o.y + o.h;
            w3[8] = o.z;
            face(c, 3, nx, ny, nz, o.c1, dist);
        }
    }

    void drawTree(Canvas c, Obj o, float dist) {
        float bxr = fcos(camHd), bzr = -fsin(camHd);
        float hw = o.w / 2;
        float lt = amb + dif * 0.45f;
        setQuad(o.x - bxr * 0.3f, o.y, o.z - bzr * 0.3f, o.x + bxr * 0.3f, o.y, o.z + bzr * 0.3f,
                o.x + bxr * 0.3f, o.y + o.h * 0.35f, o.z + bzr * 0.3f, o.x - bxr * 0.3f, o.y + o.h * 0.35f, o.z - bzr * 0.3f);
        poly3(c, w3, 4, lit(0xFF5D4037, lt, dist));
        if (o.n == 0) {
            w3[0] = o.x - bxr * hw;
            w3[1] = o.y + o.h * 0.12f;
            w3[2] = o.z - bzr * hw;
            w3[3] = o.x + bxr * hw;
            w3[4] = o.y + o.h * 0.12f;
            w3[5] = o.z + bzr * hw;
            w3[6] = o.x;
            w3[7] = o.y + o.h;
            w3[8] = o.z;
            poly3(c, w3, 3, lit(o.c1, lt, dist));
        } else {
            for (int k = 0; k < 6; k++) {
                float a = k * 1.0472f;
                w3[3 * k] = o.x + fcos(a) * hw * bxr;
                w3[3 * k + 1] = o.y + o.h * 0.62f + fsin(a) * o.h * 0.38f;
                w3[3 * k + 2] = o.z + fcos(a) * hw * bzr;
            }
            poly3(c, w3, 6, lit(o.c1, lt, dist));
        }
    }

    void drawCloud(Canvas c, Obj o, float dist) {
        int col = lit(tod == 0 ? 0xFFFFFFFF : (tod == 1 ? 0xFFFFD2B8 : 0xFF3A4A66), 1f, dist);
        col = (col & 0x00FFFFFF) | 0xB4000000;
        for (int layer = 0; layer < 2; layer++) {
            float r = o.w * (layer == 0 ? 1f : 0.62f), y = o.y + (layer == 0 ? 0 : o.h);
            float ox = layer == 0 ? 0 : o.w * 0.15f;
            for (int k = 0; k < 8; k++) {
                float a = k * 0.7854f;
                w3[3 * k] = o.x + ox + fcos(a) * r;
                w3[3 * k + 1] = y;
                w3[3 * k + 2] = o.z + fsin(a) * r * 0.75f;
            }
            poly3(c, w3, 8, col);
        }
    }

    void drawModel(Canvas c, float x, float y, float z, float[] b, float gear, int tail, boolean spin) {
        int n = model.size();
        int cnt = 0;
        for (int i = 0; i < n; i++) {
            MPoly m = model.get(i);
            if (m.gear && gear < 0.5f) continue;
            if (m.prop && !spin) continue;
            float gx = 0, gy = 0, gz = 0;
            for (int k = 0; k < m.n; k++) {
                float lx = m.p[3 * k], ly = m.p[3 * k + 1], lz = m.p[3 * k + 2];
                float wx = x + b[0] * lx + b[3] * ly + b[6] * lz;
                float wy = y + b[1] * lx + b[4] * ly + b[7] * lz;
                float wz = z + b[2] * lx + b[5] * ly + b[8] * lz;
                mwAll[i * 30 + 3 * k] = wx;
                mwAll[i * 30 + 3 * k + 1] = wy;
                mwAll[i * 30 + 3 * k + 2] = wz;
                gx += wx;
                gy += wy;
                gz += wz;
            }
            gx /= m.n;
            gy /= m.n;
            gz /= m.n;
            float nx = b[0] * m.nx + b[3] * m.ny + b[6] * m.nz;
            float ny = b[1] * m.nx + b[4] * m.ny + b[7] * m.nz;
            float nz = b[2] * m.nx + b[5] * m.ny + b[8] * m.nz;
            float vx = cpx - gx, vy = cpy - gy, vz = cpz - gz;
            float vd = nx * vx + ny * vy + nz * vz;
            if (m.cull && vd < 0) continue;
            if (vd < 0) {
                nx = -nx;
                ny = -ny;
                nz = -nz;
            }
            float d2 = vx * vx + vy * vy + vz * vz;
            float dist = fsqrt(d2);
            if (m.prop) mcol[i] = 0x2EFFFFFF;
            else {
                int bc = m.role == 1 ? tail : m.col;
                if (supporter && (bc == 0xFFF4F4F4 || bc == 0xFFF2F2F2)) bc = 0xFFE8B923;
                mcol[i] = lit(bc, light(nx, ny, nz), dist);
            }
            mdist[i] = d2;
            msort[cnt++] = i;
        }
        for (int a = 1; a < cnt; a++) {
            int key = msort[a];
            float kd = mdist[key];
            int q = a - 1;
            while (q >= 0 && mdist[msort[q]] < kd) {
                msort[q + 1] = msort[q];
                q--;
            }
            msort[q + 1] = key;
        }
        for (int a = 0; a < cnt; a++) {
            int i = msort[a];
            MPoly m = model.get(i);
            for (int k = 0; k < m.n * 3; k++) w3[k] = mwAll[i * 30 + k];
            poly3(c, w3, m.n, mcol[i]);
        }
    }

    void collectObjs() {
        vis.clear();
        for (int i = 0; i < world.size(); i++) {
            Obj o = world.get(i);
            float dx = o.x - cpx, dz = o.z - cpz;
            float d2 = dx * dx + dz * dz;
            if (d2 > o.range * o.range) continue;
            float dy = o.y + o.h * 0.5f - cpy;
            float zc = dx * fx + dy * fy + dz * fz;
            if (zc < -(o.w + o.d + 30)) continue;
            if (o.type != O_CLOUD && d2 > 9e6f && occluded(o.x, o.y + o.h + 4, o.z)) continue;
            o.dist2 = d2 + dy * dy;
            vis.add(o);
        }
        treeN = 0;
        int tc = 150;
        int rr = quality == 1 ? 11 : 7;
        int ci = (int) Math.floor(cpx / tc), cj = (int) Math.floor(cpz / tc);
        float maxd = rr * tc;
        for (int j = -rr; j <= rr && treeN < treePool.length; j++)
            for (int i = -rr; i <= rr && treeN < treePool.length; i++) {
                int gi = ci + i, gj = cj + j;
                float h1 = hash(gi * 7 + 1, gj * 13 + 3);
                if (h1 > 0.9f) continue;
                float tx0 = (gi + hash(gi, gj + 99)) * tc, tz0 = (gj + hash(gi + 57, gj)) * tc;
                float dx = tx0 - cpx, dz = tz0 - cpz;
                float dd = dx * dx + dz * dz;
                if (dd > maxd * maxd) continue;
                if (dx * fx + dz * fz < -100) continue;
                float fo = fbm(tx0 * 0.0009f + 5, tz0 * 0.0009f + 9);
                float dens = fo > 0.58f ? 0.9f : 0.2f;
                if (h1 > dens) continue;
                if (flatW(tx0, tz0) > 0.02f) continue;
                if (Math.abs(tx0) < 320 && Math.abs(tz0) < 5000) continue;
                float ty = terrainH(tx0, tz0);
                if (ty < 3 || ty > 260) continue;
                Obj o = treePool[treeN++];
                o.type = O_TREE;
                o.x = tx0;
                o.y = ty;
                o.z = tz0;
                o.h = 9 + hash(gi + 3, gj) * 8;
                o.w = 4.5f + hash(gi, gj + 8) * 3;
                o.d = o.w;
                o.n = fo > 0.58f ? 0 : 1;
                o.c1 = o.n == 0 ? 0xFF2F5D34 : 0xFF4F7F2E;
                o.dist2 = dd + (ty - cpy) * (ty - cpy);
                vis.add(o);
            }
        Collections.sort(vis, cmp);
    }

    void drawObjs(Canvas c) {
        collectObjs();
        for (int i = 0; i < vis.size(); i++) {
            Obj o = vis.get(i);
            float dist = fsqrt(o.dist2);
            switch (o.type) {
                case O_BOX:
                case O_HOUSE:
                    drawBoxLike(c, o, dist);
                    break;
                case O_CYL:
                    drawCyl(c, o, dist);
                    break;
                case O_PYR:
                    drawPyr(c, o, dist);
                    break;
                case O_TREE:
                    drawTree(c, o, dist);
                    break;
                case O_CLOUD:
                    drawCloud(c, o, dist);
                    break;
                case O_PLANE:
                    basis(o.rot, 0, 0, tb2);
                    ArrayList<MPoly> svm = model;
                    model = mdls.get(o.n);
                    drawModel(c, o.x, o.y + 2.0f, o.z, tb2, 1f, o.c1, false);
                    model = svm;
                    break;
                default:
                    break;
            }
        }
    }

    float[] tb2 = new float[9];

    void drawLights(Canvas c) {
        float[] thr2 = {2.5f, 2.83f, 3.17f, 3.5f};
        for (int i = 0; i < lights.size(); i++) {
            Lt l = lights.get(i);
            if (!lightsOn && l.kind < 2) continue;
            float dx = l.x - cpx, dy = l.y - cpy, dz = l.z - cpz;
            float zc = dx * fx + dy * fy + dz * fz;
            if (zc < 4) continue;
            float dist = fsqrt(dx * dx + dy * dy + dz * dz);
            if (dist > (l.kind >= 2 ? 8000 : 6500)) continue;
            if (!proj(l.x, l.y, l.z)) continue;
            if (pj[0] < -20 || pj[0] > W + 20 || pj[1] < -20 || pj[1] > H + 20) continue;
            int col = l.col;
            float a = 1f;
            if (l.kind == 1) {
                boolean on = (((int) (tm * 8)) + (int) Math.abs(l.z / 60)) % 11 == 0;
                a = on ? 1f : 0.25f;
            } else if (l.kind >= 2) {
                float hdx = px - l.x, hdz = pz - l.z;
                float angL = (float) Math.toDegrees(fatan2(Math.max(0.1f, py - gearH()), Math.max(1f, fsqrt(hdx * hdx + hdz * hdz))));
                col = angL > thr2[l.kind - 2] ? 0xFFFFFFFF : 0xFFFF3B30;
            }
            float r = clamp(F * 0.5f * l.size / pj[2], 1.2f * s, 8f * s);
            int al = (int) (255 * a * (1f - fogK(dist) * 0.8f));
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor((col & 0x00FFFFFF) | (((int) (al * 0.25f)) << 24));
            c.drawCircle(pj[0], pj[1], r * 3f, p);
            p.setColor((col & 0x00FFFFFF) | (al << 24));
            c.drawCircle(pj[0], pj[1], r, p);
        }
    }

    Matrix lvM = new Matrix();
    float[] lvS = new float[6], lvD = new float[6];

    void lvPt(float x, float y, float z, float[] b, float lx, float ly, float lz, int k) {
        float wx = x + b[0] * lx + b[3] * ly + b[6] * lz;
        float wy = y + b[1] * lx + b[4] * ly + b[7] * lz;
        float wz = z + b[2] * lx + b[5] * ly + b[8] * lz;
        if (proj(wx, wy, wz)) {
            lvD[2 * k] = pj[0];
            lvD[2 * k + 1] = pj[1];
        } else lvD[0] = Float.NaN;
    }

    void lvText(Canvas c, float x, float y, float z, float[] b, String s0, float lx, float lz, float wide) {
        lvPt(x, y, z, b, lx, 0.93f, lz, 0);
        lvPt(x, y, z, b, lx + 10f, 0.93f, lz, 1);
        lvPt(x, y, z, b, lx, 0.93f, lz + 10f, 2);
        if (Float.isNaN(lvD[0])) return;
        lvS[0] = 0;
        lvS[1] = 0;
        lvS[2] = 100;
        lvS[3] = 0;
        lvS[4] = 0;
        lvS[5] = -100;
        lvM.setPolyToPoly(lvS, 0, lvD, 0, 3);
        c.save();
        c.concat(lvM);
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(16f);
        float tw = p.measureText(s0);
        p.setTextScaleX(Math.min(1.4f, wide * 10f / Math.max(1f, tw)));
        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(0xFF0D2A5C);
        c.drawText(s0, 0, 0, p);
        p.setTextScaleX(1f);
        c.restore();
    }

    float[] lvE = new float[8];
    float[] fxS = {0, 20, 30, 20, 0, 0};
    float[] fxD = new float[6];
    float[] flagX = {0.06f, 0.06f, 1.3f, 1.22f}, flagA = {-10.9f, -7.9f, -2.4f, -2.0f}, flagB = {-8.4f, -5.8f, -0.3f, 0.1f}, flagY = {1.4f, 1.6f, -0.2f, -0.3f}, flagH = {1.6f, 1.4f, 1.4f, 1.4f};
    Path starP = new Path();

    boolean lvProj(float x, float y, float z, float[] b, float lx, float ly, float lz, float[] o, int k) {
        float wx = x + b[0] * lx + b[3] * ly + b[6] * lz;
        float wy = y + b[1] * lx + b[4] * ly + b[7] * lz;
        float wz = z + b[2] * lx + b[5] * ly + b[8] * lz;
        if (!proj(wx, wy, wz)) return false;
        o[2 * k] = pj[0];
        o[2 * k + 1] = pj[1];
        return true;
    }

    void flagPaint(Canvas c) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(0xFFE30A17);
        c.drawRect(0, 0, 30, 20, p);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(10.8f, 10f, 5.0f, p);
        p.setColor(0xFFE30A17);
        c.drawCircle(12.2f, 10f, 4.0f, p);
        starP.reset();
        for (int i = 0; i < 10; i++) {
            float a = i * 0.62832f;
            float r = (i % 2 == 0) ? 2.7f : 1.1f;
            float px2 = 16.6f + fcos(a) * r, py2 = 10f + fsin(a) * r;
            if (i == 0) starP.moveTo(px2, py2);
            else starP.lineTo(px2, py2);
        }
        starP.close();
        p.setColor(0xFFFFFFFF);
        c.drawPath(starP, p);
    }

    void lvFlag(Canvas c, float x, float y, float z, float[] b) {
        float dxw = cpx - x, dyw = cpy - y, dzw = cpz - z;
        if (dxw * dxw + dyw * dyw + dzw * dzw > 640000f) return;
        for (int sd = -1; sd <= 1; sd += 2) {
            if (sd * (b[0] * dxw + b[1] * dyw + b[2] * dzw) <= 0) continue;
            float lx = sd * flagX[ac];
            boolean ok = lvProj(x, y, z, b, lx, flagY[ac], flagA[ac], lvE, 0);
            ok &= lvProj(x, y, z, b, lx, flagY[ac], flagB[ac], lvE, 1);
            ok &= lvProj(x, y, z, b, lx, flagY[ac] + flagH[ac], flagA[ac], lvE, 2);
            ok &= lvProj(x, y, z, b, lx, flagY[ac] + flagH[ac], flagB[ac], lvE, 3);
            if (!ok) continue;
            float ux = lvE[2] - lvE[0], uy = lvE[3] - lvE[1], vx = lvE[4] - lvE[0], vy = lvE[5] - lvE[1];
            if (ux * vy - uy * vx > 0) {
                fxD[0] = lvE[2];
                fxD[1] = lvE[3];
                fxD[2] = lvE[0];
                fxD[3] = lvE[1];
                fxD[4] = lvE[6];
                fxD[5] = lvE[7];
            } else {
                fxD[0] = lvE[0];
                fxD[1] = lvE[1];
                fxD[2] = lvE[2];
                fxD[3] = lvE[3];
                fxD[4] = lvE[4];
                fxD[5] = lvE[5];
            }
            lvM.setPolyToPoly(fxS, 0, fxD, 0, 3);
            c.save();
            c.concat(lvM);
            flagPaint(c);
            c.restore();
        }
    }

    void drawLivery(Canvas c, float x, float y, float z, float[] b) {
        float vx = cpx - x, vy = cpy - y, vz = cpz - z;
        if (ac == 0 && b[3] * vx + b[4] * vy + b[5] * vz > 0 && vx * vx + vy * vy + vz * vz <= 250000f) {
            lvText(c, x, y, z, b, "ASLANLI", -11.2f, -0.55f, 8.6f);
            lvText(c, x, y, z, b, "JET", 3.6f, -0.55f, 5.2f);
        }
        lvFlag(c, x, y, z, b);
    }

    void wpt(float x, float y, float z, float[] b, float lx, float ly, float lz, int k) {
        w3[3 * k] = x + b[0] * lx + b[3] * ly + b[6] * lz;
        w3[3 * k + 1] = y + b[1] * lx + b[4] * ly + b[7] * lz;
        w3[3 * k + 2] = z + b[2] * lx + b[5] * ly + b[8] * lz;
    }

    void drawExtras(Canvas c, float x, float y, float z, float[] b) {
        if ((ac == 1 || ac == 2) && abOn && state == PLAY) {
            float zN = ac == 1 ? -9.2f : -9.6f, L = 5f + 3f * rnd.nextFloat();
            for (int pass = 0; pass < 2; pass++) {
                float len = pass == 0 ? L : L * 0.55f, wd = pass == 0 ? 0.6f : 0.35f;
                int col = pass == 0 ? 0xAAFF7A18 : 0xDDFFE680;
                wpt(x, y, z, b, -wd, 0, zN, 0);
                wpt(x, y, z, b, wd, 0, zN, 1);
                wpt(x, y, z, b, 0, 0, zN - len, 2);
                poly3(c, w3, 3, col);
                wpt(x, y, z, b, 0, -wd, zN, 0);
                wpt(x, y, z, b, 0, wd, zN, 1);
                poly3(c, w3, 3, col);
            }
        }
        if (ac == 3) {
            float R = 8.4f, ry = 2.65f, z0 = 0.5f;
            for (int i = 0; i < 10; i++) {
                float a = i * 0.62832f;
                wpt(x, y, z, b, fcos(a) * R, ry, z0 + fsin(a) * R, i);
            }
            poly3(c, w3, 10, 0x22FFFFFF);
            float ra = propA * 0.8f;
            for (int k = 0; k < 4; k++) {
                float a = ra + k * 1.5708f, dx = fcos(a), dz = fsin(a), qx = -dz * 0.22f, qz = dx * 0.22f;
                wpt(x, y, z, b, dx * 0.5f + qx, ry, z0 + dz * 0.5f + qz, 0);
                wpt(x, y, z, b, dx * R + qx, ry, z0 + dz * R + qz, 1);
                wpt(x, y, z, b, dx * R - qx, ry, z0 + dz * R - qz, 2);
                wpt(x, y, z, b, dx * 0.5f - qx, ry, z0 + dz * 0.5f - qz, 3);
                poly3(c, w3, 4, 0xCC1E1E1E);
            }
        }
    }

    void drawNvg(Canvas c) {
        c.drawColor(0xFF1E6B2A, PorterDuff.Mode.SCREEN);
        c.drawColor(0xFF70FF80, PorterDuff.Mode.MULTIPLY);
        if (nvgSh == null || nvgW != W) {
            nvgSh = new RadialGradient(cx, cy, Math.max(W, H) * 0.7f, 0x00000000, 0xDD000000, Shader.TileMode.CLAMP);
            nvgW = W;
        }
        p.setStyle(Paint.Style.FILL);
        p.setShader(nvgSh);
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
    }

    void drawBullets(Canvas c) {
        if (mission != 6) return;
        p.setStyle(Paint.Style.STROKE);
        p.setShader(null);
        p.setStrokeWidth(3 * s);
        p.setColor(0xFFFFEB3B);
        for (int i = 0; i < 48; i++) {
            if (bul[i] <= 0) continue;
            if (!proj(bux[i], buy[i], buz[i])) continue;
            float x1 = pj[0], y1 = pj[1];
            float tl = Math.max(0.002f, Math.min(0.035f, 2.0f - bul[i]));
            if (!proj(bux[i] - bvx[i] * tl, buy[i] - bvy[i] * tl, buz[i] - bvz[i] * tl)) continue;
            p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(x1, y1, pj[0], pj[1], p);
            p.setStrokeCap(Paint.Cap.BUTT);
        }
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < exl.size(); i++) {
            float[] e = exl.get(i);
            if (!proj(e[0], e[1], e[2])) continue;
            float t = e[3];
            float r = clamp((14 + t * 70) * F / pj[2], 4 * s, 260 * s);
            int a = (int) (210 * clamp01(1.5f - t));
            p.setColor((a << 24) | 0xFF6D00);
            c.drawCircle(pj[0], pj[1], r, p);
            p.setColor((a << 24) | 0xFFD54F);
            c.drawCircle(pj[0], pj[1], r * 0.55f, p);
            p.setColor(((int) (a * 0.6f) << 24) | 0x222222);
            c.drawCircle(pj[0], pj[1] - r * 0.9f, r * 0.7f, p);
        }
    }

    void drawRing(Canvas c, float[] r, int idx, boolean bright) {
        float prx = idx == 0 ? 0 : rings[idx - 1][0], prz = idx == 0 ? -1100 : rings[idx - 1][2];
        float dx = r[0] - prx, dz = r[2] - prz;
        float l = fsqrt(dx * dx + dz * dz);
        if (l < 1) {
            dx = 0;
            dz = 1;
            l = 1;
        }
        dx /= l;
        dz /= l;
        float rgx = dz, rgz = -dx;
        float dist = fsqrt((r[0] - cpx) * (r[0] - cpx) + (r[1] - cpy) * (r[1] - cpy) + (r[2] - cpz) * (r[2] - cpz));
        int col = bright ? 0xE6FFD54F : 0x66FFFFFF;
        float pulse = bright ? 1f + 0.06f * fsin(tm * 5) : 1f;
        float R = r[3] * pulse, Ri = R * 0.84f;
        int seg = 18;
        for (int i = 0; i < seg; i++) {
            float a0 = i * 6.2832f / seg, a1 = (i + 1) * 6.2832f / seg;
            float c0 = fcos(a0), s0 = fsin(a0), c1 = fcos(a1), s1 = fsin(a1);
            setQuad(r[0] + rgx * c0 * R, r[1] + s0 * R, r[2] + rgz * c0 * R,
                    r[0] + rgx * c1 * R, r[1] + s1 * R, r[2] + rgz * c1 * R,
                    r[0] + rgx * c1 * Ri, r[1] + s1 * Ri, r[2] + rgz * c1 * Ri,
                    r[0] + rgx * c0 * Ri, r[1] + s0 * Ri, r[2] + rgz * c0 * Ri);
            poly3(c, w3, 4, col);
        }
    }

    void drawLabels(Canvas c) {
        for (int i = 0; i < labels.size(); i++) {
            Label l = labels.get(i);
            float dx = l.x - cpx, dy = l.y - cpy, dz = l.z - cpz;
            float dist = fsqrt(dx * dx + dy * dy + dz * dz);
            if (dist > l.range || dist < 120) continue;
            if (!proj(l.x, l.y, l.z)) continue;
            if (pj[0] < 0 || pj[0] > W || pj[1] < 0 || pj[1] > H) continue;
            float a = clamp01(1.2f - dist / l.range);
            int al = (int) (230 * (0.35f + 0.65f * a));
            float tx = pj[0], ty = pj[1];
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(20 * s);
            p.setColor((al / 2) << 24);
            c.drawText(l.t, tx + 1.5f * s, ty + 1.5f * s, p);
            p.setColor((al << 24) | 0xFFFFFF);
            c.drawText(l.t, tx, ty, p);
            p.setTextSize(15 * s);
            p.setColor((al << 24) | 0xFFEB3B);
            c.drawText(String.format("%.1f km", dist / 1000f), tx, ty + 18 * s, p);
            p.setColor((al << 24) | 0xFFFFFF);
            c.drawRect(tx - 1 * s, ty + 24 * s, tx + 1 * s, ty + 44 * s, p);
        }
    }

    float[] shPts = {1, 9, 1, 2.2f, 12, 2.2f, 12, -1.5f, 1, -1.5f, 1, -8.2f, 4.4f, -8.2f, 4.4f, -10.8f,
            -4.4f, -10.8f, -4.4f, -8.2f, -1, -8.2f, -1, -1.5f, -12, -1.5f, -12, 2.2f, -1, 2.2f, -1, 9};
    float[] shW = new float[48];

    void drawShadow(Canvas c) {
        float g = terrainH(px, pz);
        float agl = py - g;
        if (agl > 500 || tod == 2) return;
        float sc = 1f + agl / 500f;
        float al = clamp01(1f - agl / 500f);
        int col = ((int) (120 * al) << 24) | 0x101010;
        float fxh = fsin(hd), fzh = fcos(hd), rxh = fcos(hd), rzh = -fsin(hd);
        for (int i = 0; i < 16; i++) {
            float a = shPts[2 * i] * sc, b = shPts[2 * i + 1] * sc;
            float wx = px + rxh * a + fxh * b, wz = pz + rzh * a + fzh * b;
            shW[3 * i] = wx;
            shW[3 * i + 1] = terrainH(wx, wz) + 0.3f;
            shW[3 * i + 2] = wz;
        }
        poly3(c, shW, 16, col);
    }

    void renderWorld(Canvas c) {
        drawSky(c);
        drawTerrain(c);
        drawDecals(c);
        boolean fl = state == PLAY || state == PAUSED || state == OVER || state == WIN;
        if (fl) drawShadow(c);
        drawObjs(c);
        if (fl && mission == 6 && state != WIN) {
            basis(tkhd, 0, 0, tb2);
            ArrayList<MPoly> svm2 = model;
            model = mdls.get(0);
            drawModel(c, tkx, tky, tkz, tb2, 0f, 0xFFFFA000, false);
            model = svm2;
        }
        drawLights(c);
        drawLabels(c);
        if (fl && (camMode == 1 || state == WIN || state == OVER)) {
            basis(hd, pitch, roll, pb);
            drawModel(c, px, py, pz, pb, gearPos, 0xFF1565C0, thr > 0.05f && state != OVER);
            drawLivery(c, px, py, pz, pb);
            drawExtras(c, px, py, pz, pb);
        }
        if (fl) drawBullets(c);
        if (fl && mission < 4 && state != WIN && state != OVER) {
            if (ringIdx < rings.length) {
                drawRing(c, rings[ringIdx], ringIdx, true);
                if (ringIdx + 1 < rings.length) drawRing(c, rings[ringIdx + 1], ringIdx + 1, false);
            }
        }
        if (state == OVER && crashT < 3f && proj(px, py, pz)) {
            float t = crashT;
            float r = (30 + t * 160) * s * 10f / Math.max(10f, pj[2] * 0.1f);
            r = clamp(r, 20 * s, 300 * s);
            int a = (int) (200 * clamp01(1.4f - t * 0.5f));
            p.setStyle(Paint.Style.FILL);
            p.setColor((a << 24) | 0xFF6D00);
            c.drawCircle(pj[0], pj[1], r, p);
            p.setColor((a << 24) | 0xFFD54F);
            c.drawCircle(pj[0], pj[1], r * 0.55f, p);
            p.setColor(((int) (a * 0.7f) << 24) | 0x222222);
            c.drawCircle(pj[0], pj[1] - r * 0.9f, r * 0.7f, p);
        }
    }

    // ---------------- ARAYUZ ARACLARI ----------------

    void txt(Canvas c, String t, float x, float y, float size, int color, Paint.Align al) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setColor(color);
        p.setTextSize(size * s);
        p.setTextAlign(al);
        c.drawText(t, x, y, p);
    }

    void lines(Canvas c, String t, float x, float y, float size, int color) {
        String[] ls = t.split("\n");
        for (int i = 0; i < ls.length; i++)
            txt(c, ls[i], x, y + i * (size + 8) * s, size, color, Paint.Align.CENTER);
    }

    void panel(Canvas c, float l, float t, float r, float b) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(0x88000000);
        rf.set(l, t, r, b);
        c.drawRoundRect(rf, 12 * s, 12 * s, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * s);
        p.setColor(0x55FFFFFF);
        c.drawRoundRect(rf, 12 * s, 12 * s, p);
        p.setStyle(Paint.Style.FILL);
    }

    void button(Canvas c, String t, float x, float y, float w, float h, int fill, int tc) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(fill);
        rf.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2);
        c.drawRoundRect(rf, h / 2, h / 2, p);
        txt(c, t, x, y + 10 * s, 28, tc, Paint.Align.CENTER);
    }

    boolean inRect(float x, float y, float rx0, float ry0, float w, float h) {
        return Math.abs(x - rx0) < w / 2 && Math.abs(y - ry0) < h / 2;
    }

    boolean inRound(float x, float y, float rx0, float ry0, float r) {
        float dx = x - rx0, dy = y - ry0;
        return dx * dx + dy * dy < r * r;
    }

    void drawBtn(Canvas c, float x, float y) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x66000000);
        c.drawCircle(x, y, 30 * s, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * s);
        p.setColor(0x77FFFFFF);
        c.drawCircle(x, y, 30 * s, p);
        p.setStyle(Paint.Style.FILL);
    }

    void drawPauseIcon(Canvas c, float x, float y) {
        drawBtn(c, x, y);
        p.setColor(0xFFFFFFFF);
        c.drawRect(x - 10 * s, y - 12 * s, x - 3 * s, y + 12 * s, p);
        c.drawRect(x + 3 * s, y - 12 * s, x + 10 * s, y + 12 * s, p);
    }

    void drawSoundIcon(Canvas c, float x, float y) {
        drawBtn(c, x, y);
        c.save();
        c.translate(x - 4 * s, y);
        path.reset();
        path.moveTo(-12 * s, -6 * s);
        path.lineTo(-5 * s, -6 * s);
        path.lineTo(4 * s, -13 * s);
        path.lineTo(4 * s, 13 * s);
        path.lineTo(-5 * s, 6 * s);
        path.lineTo(-12 * s, 6 * s);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3 * s);
        if (sound) {
            rf.set(-2 * s, -9 * s, 12 * s, 9 * s);
            c.drawArc(rf, -55f, 110f, false, p);
            rf.set(-8 * s, -15 * s, 20 * s, 15 * s);
            c.drawArc(rf, -55f, 110f, false, p);
        } else {
            p.setColor(0xFFFF5470);
            c.drawLine(9 * s, -7 * s, 19 * s, 7 * s, p);
            c.drawLine(19 * s, -7 * s, 9 * s, 7 * s, p);
        }
        c.restore();
        p.setStyle(Paint.Style.FILL);
    }

    void star(Canvas c, float x, float y, float r, int col) {
        path.reset();
        for (int i = 0; i < 10; i++) {
            float rr = (i % 2 == 0) ? r : r * 0.45f;
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float xx = x + (float) Math.cos(a) * rr, yy = y + (float) Math.sin(a) * rr;
            if (i == 0) path.moveTo(xx, yy);
            else path.lineTo(xx, yy);
        }
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(col);
        c.drawPath(path, p);
    }

    // ---------------- HUD ----------------

    float btnY(int i) {
        return H * (0.27f + 0.15f * i);
    }

    float thrTop() {
        return H * 0.20f;
    }

    float thrBot() {
        return H * 0.85f;
    }

    void drawADI(Canvas c, float x, float y, float r) {
        c.save();
        path.reset();
        path.addCircle(x, y, r, Path.Direction.CW);
        c.clipPath(path);
        c.rotate(-(float) Math.toDegrees(roll), x, y);
        float ppd = r / 32f;
        float off = (float) Math.toDegrees(pitch) * ppd;
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(0xFF2E73C9);
        c.drawRect(x - 2 * r, y + off - 3 * r, x + 2 * r, y + off, p);
        p.setColor(0xFF7A5B33);
        c.drawRect(x - 2 * r, y + off, x + 2 * r, y + off + 3 * r, p);
        p.setColor(0xFFFFFFFF);
        c.drawRect(x - 2 * r, y + off - 1.5f * s, x + 2 * r, y + off + 1.5f * s, p);
        for (int a = -30; a <= 30; a += 10) {
            if (a == 0) continue;
            float yy = y + off - a * ppd, hw = (a % 20 == 0 ? 0.42f : 0.26f) * r;
            c.drawRect(x - hw, yy - 1 * s, x + hw, yy + 1 * s, p);
        }
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4 * s);
        p.setColor(0xFF263238);
        c.drawCircle(x, y, r, p);
        p.setStrokeWidth(2.5f * s);
        p.setColor(0xFFFFC107);
        c.drawLine(x - r * 0.55f, y, x - r * 0.18f, y, p);
        c.drawLine(x + r * 0.18f, y, x + r * 0.55f, y, p);
        c.drawLine(x - r * 0.18f, y, x - r * 0.18f, y + r * 0.1f, p);
        c.drawLine(x + r * 0.18f, y, x + r * 0.18f, y + r * 0.1f, p);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x, y, 3 * s, p);
    }

    void drawRadar(Canvas c, float x, float y, float r) {
        float range = 7000f;
        float k = r / range;
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(0x99071A2B);
        c.drawCircle(x, y, r, p);
        c.save();
        path.reset();
        path.addCircle(x, y, r, Path.Direction.CW);
        c.clipPath(path);
        float shd = fsin(hd), chd = fcos(hd);
        for (int i = 0; i < AP.length; i++) {
            float ax0 = AP[i][0], az0 = AP[i][1] - 1200, bz0 = AP[i][1] + 1200;
            float rxa = (ax0 - px) * chd - (az0 - pz) * shd, rya = (ax0 - px) * shd + (az0 - pz) * chd;
            float rxb = (ax0 - px) * chd - (bz0 - pz) * shd, ryb = (ax0 - px) * shd + (bz0 - pz) * chd;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3 * s);
            p.setColor(0xFFB0BEC5);
            c.drawLine(x + rxa * k, y - rya * k, x + rxb * k, y - ryb * k, p);
            float rcx = (AP[i][0] - px) * chd - (AP[i][1] - pz) * shd, rcy = (AP[i][0] - px) * shd + (AP[i][1] - pz) * chd;
            txt(c, APC[i], x + rcx * k, y - rcy * k - 8 * s, 14, (mission == 5 && i == dstAp) ? 0xFFFFD54F : 0xFFFFFFFF, Paint.Align.CENTER);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f * s);
        p.setColor(0x44FFFFFF);
        c.drawCircle(x, y, r * 0.5f, p);
        p.setStyle(Paint.Style.FILL);
        float[][] poi = {{UX, UZ}, {TX, TZ}, {CK_X, CK_Z}, {UR_X, UR_Z}};
        String[] pn = {"Ü", "M", "Ak", "Ur"};
        for (int i = 0; i < 4; i++) {
            float rx3 = (poi[i][0] - px) * chd - (poi[i][1] - pz) * shd, ry3 = (poi[i][0] - px) * shd + (poi[i][1] - pz) * chd;
            p.setColor(i == 0 ? 0xFFFFB74D : 0xFF81C784);
            c.drawRect(x + rx3 * k - 5 * s, y - ry3 * k - 5 * s, x + rx3 * k + 5 * s, y - ry3 * k + 5 * s, p);
            txt(c, pn[i], x + rx3 * k, y - ry3 * k - 8 * s, 14, 0xFFFFFFFF, Paint.Align.CENTER);
        }
        if (mission < 4) {
            for (int i = ringIdx; i < rings.length; i++) {
                float rx3 = (rings[i][0] - px) * chd - (rings[i][2] - pz) * shd, ry3 = (rings[i][0] - px) * shd + (rings[i][2] - pz) * chd;
                p.setColor(i == ringIdx ? 0xFFFFD54F : 0x88FFFFFF);
                c.drawCircle(x + rx3 * k, y - ry3 * k, (i == ringIdx ? 5 : 3) * s, p);
            }
        }
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f * s);
        p.setColor(0x88FFFFFF);
        c.drawCircle(x, y, r, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        path.reset();
        path.moveTo(x, y - 9 * s);
        path.lineTo(x + 6 * s, y + 7 * s);
        path.lineTo(x, y + 4 * s);
        path.lineTo(x - 6 * s, y + 7 * s);
        path.close();
        c.drawPath(path, p);
    }

    void drawCockpit(Canvas c) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(0xFF12161B);
        path.reset();
        path.moveTo(0, H);
        path.lineTo(0, H * 0.9f);
        path.quadTo(W * 0.5f, H * 0.80f, W, H * 0.9f);
        path.lineTo(W, H);
        path.close();
        c.drawPath(path, p);
        p.setColor(0xFF1E252C);
        path.reset();
        path.moveTo(0, H * 0.9f);
        path.quadTo(W * 0.5f, H * 0.80f, W, H * 0.9f);
        path.lineTo(W, H * 0.915f);
        path.quadTo(W * 0.5f, H * 0.82f, 0, H * 0.915f);
        path.close();
        c.drawPath(path, p);
        p.setColor(0xFF0F1215);
        path.reset();
        path.moveTo(0, 0);
        path.lineTo(W * 0.075f, 0);
        path.lineTo(W * 0.02f, H * 0.92f);
        path.lineTo(0, H * 0.92f);
        path.close();
        c.drawPath(path, p);
        path.reset();
        path.moveTo(W, 0);
        path.lineTo(W * 0.925f, 0);
        path.lineTo(W * 0.98f, H * 0.92f);
        path.lineTo(W, H * 0.92f);
        path.close();
        c.drawPath(path, p);
        c.drawRect(0, 0, W, 16 * s, p);
    }

    void drawHeadingTape(Canvas c) {
        float tw = 440 * s, tx0 = cx - tw / 2, ty = 10 * s, th = 46 * s;
        panel(c, tx0, ty, tx0 + tw, ty + th);
        float hdg = (float) Math.toDegrees(hd);
        hdg = ((hdg % 360) + 360) % 360;
        c.save();
        c.clipRect(tx0, ty, tx0 + tw, ty + th);
        int base = (int) (hdg / 5) * 5;
        p.setStyle(Paint.Style.FILL);
        for (int k = -14; k <= 14; k++) {
            int dg = base + k * 5;
            float x = cx + (dg - hdg) * 7f * s;
            int dn = ((dg % 360) + 360) % 360;
            p.setColor(0xCCFFFFFF);
            if (dn % 10 == 0) c.drawRect(x - 1 * s, ty + 4 * s, x + 1 * s, ty + 18 * s, p);
            else c.drawRect(x - 0.7f * s, ty + 4 * s, x + 0.7f * s, ty + 11 * s, p);
            if (dn % 30 == 0) {
                String lb = dn == 0 ? "K" : (dn == 90 ? "D" : (dn == 180 ? "G" : (dn == 270 ? "B" : String.valueOf(dn / 10))));
                txt(c, lb, x, ty + 36 * s, 18, dn % 90 == 0 ? 0xFFFFEB3B : 0xFFFFFFFF, Paint.Align.CENTER);
            }
        }
        c.restore();
        p.setColor(0xFFFFC107);
        path.reset();
        path.moveTo(cx, ty + 22 * s);
        path.lineTo(cx - 7 * s, ty + 2 * s);
        path.lineTo(cx + 7 * s, ty + 2 * s);
        path.close();
        c.drawPath(path, p);
        txt(c, String.format("%03d°", (int) hdg), cx, ty + th + 24 * s, 24, 0xFFFFFFFF, Paint.Align.CENTER);
    }

    void drawILS(Canvas c) {
        if (onGround) return;
        int ni = nearAp(px, pz);
        float lx = AP[ni][0], lz = AP[ni][1];
        boolean fromS = fcos(hd) > 0.4f && pz < lz - 1000 && pz > lz - 9500;
        boolean fromN = fcos(hd) < -0.4f && pz > lz + 1000 && pz < lz + 9500;
        if ((!fromS && !fromN) || Math.abs(px - lx) > 2500) return;
        float d = fromS ? (lz - 1000 - pz) : (pz - lz - 1000);
        float ideal = d * 0.0524f;
        float agl = py - gearH();
        float sgn = fromS ? -1f : 1f;
        float bxc = cx - 190 * s, byc = H - 92 * s, hw = 58 * s;
        panel(c, bxc - hw - 6 * s, byc - hw - 6 * s, bxc + hw + 6 * s, byc + hw + 6 * s);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * s);
        p.setColor(0x88FFFFFF);
        c.drawLine(bxc, byc - hw, bxc, byc + hw, p);
        c.drawLine(bxc - hw, byc, bxc + hw, byc, p);
        p.setStyle(Paint.Style.FILL);
        float dx = clamp(sgn * (px - lx) / 200f, -1f, 1f) * (hw - 8 * s);
        float dy = clamp((agl - ideal) / 60f, -1f, 1f) * (hw - 8 * s);
        p.setColor(0xFFFF4DFF);
        c.drawCircle(bxc + dx, byc, 8 * s, p);
        p.setColor(0xFF69F0AE);
        c.drawCircle(bxc, byc + dy, 8 * s, p);
        txt(c, "İNİŞ KILAVUZU " + APC[ni], bxc, byc - hw - 10 * s, 14, 0xFFB0BEC5, Paint.Align.CENTER);
        txt(c, String.format("%.1f km", Math.max(0, d) / 1000f), bxc, byc + hw + 24 * s, 16, 0xFFFFFFFF, Paint.Align.CENTER);
    }

    void drawHud(Canvas c) {
        boolean cock = camMode == 0;
        if (cock) drawCockpit(c);
        // pitch ladder (kokpit)
        if (cock && state == PLAY) {
            c.save();
            c.rotate(-(float) Math.toDegrees(camRoll), cx, cy);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * s);
            p.setColor(0x99FFFFFF);
            for (int a = -30; a <= 30; a += 5) {
                float yy = cy - F * (float) Math.tan(Math.toRadians(a) - camPitch);
                if (yy < -50 || yy > H + 50) continue;
                float hw = (a == 0 ? 220 : (a % 10 == 0 ? 80 : 40)) * s;
                if (a == 0) {
                    c.drawLine(cx - hw * 1.8f, yy, cx - 50 * s, yy, p);
                    c.drawLine(cx + 50 * s, yy, cx + hw * 1.8f, yy, p);
                } else {
                    c.drawLine(cx - hw, yy, cx - hw * 0.35f, yy, p);
                    c.drawLine(cx + hw * 0.35f, yy, cx + hw, yy, p);
                    if (a % 10 == 0) {
                        txt(c, "" + Math.abs(a), cx - hw - 14 * s, yy + 6 * s, 16, 0xAAFFFFFF, Paint.Align.RIGHT);
                    }
                }
            }
            c.restore();
            // ucus yolu isareti
            float gx = cx + F * (float) Math.tan(0) * 0, gy = cy - F * (float) Math.tan(-alpha * 0.0);
            p.setColor(0xCCFFEB3B);
            c.drawCircle(cx, cy, 7 * s, p);
            c.drawLine(cx - 18 * s, cy, cx - 7 * s, cy, p);
            c.drawLine(cx + 7 * s, cy, cx + 18 * s, cy, p);
            c.drawLine(cx, cy - 18 * s, cx, cy - 7 * s, p);
            p.setStyle(Paint.Style.FILL);
        }
        drawHeadingTape(c);
        // hiz kutusu
        float kt = v * 1.944f;
        float sx0 = cx - 340 * s, bw = 128 * s, bh = 64 * s;
        panel(c, sx0 - bw / 2, cy - 90 * s, sx0 + bw / 2, cy - 90 * s + bh);
        txt(c, "HIZ kt", sx0, cy - 90 * s + 18 * s, 14, 0xFFB0BEC5, Paint.Align.CENTER);
        txt(c, "" + (int) kt, sx0, cy - 90 * s + 54 * s, 40, stallNow ? 0xFFFF5252 : 0xFFFFFFFF, Paint.Align.CENTER);
        if (ac != 3) txt(c, "VS " + (int) (stallSpeed() * 1.944f), sx0, cy - 90 * s + bh + 20 * s, 15, 0xFFFFB74D, Paint.Align.CENTER);
        if (ac == 1 || ac == 2) txt(c, "MACH " + String.format("%.2f", v / 340f), sx0, cy - 90 * s + bh + 42 * s, 20, 0xFF80DEEA, Paint.Align.CENTER);
        if (abOn && ((int) (tm * 6)) % 2 == 0) txt(c, "AFTERBURNER", sx0, cy - 90 * s + bh + 66 * s, 18, 0xFFFF9800, Paint.Align.CENTER);
        if (mission == 6) {
            if (milKind == 0) {
                txt(c, "HEDEF " + (tgl.size() - tgtLeft) + " / " + tgl.size() + "   •   " + acName[ac], cx, 176 * s, 26, 0xFFFF8A80, Paint.Align.CENTER);
                p.setStyle(Paint.Style.FILL);
                p.setColor(fireId >= 0 ? 0xCCFF5252 : 0x99B71C1C);
                c.drawCircle(W - 345 * s, H * 0.83f, 52 * s, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3 * s);
                p.setColor(0xAAFFFFFF);
                c.drawCircle(W - 345 * s, H * 0.83f, 52 * s, p);
                p.setStyle(Paint.Style.FILL);
                txt(c, "ATEŞ", W - 345 * s, H * 0.83f + 9 * s, 26, 0xFFFFFFFF, Paint.Align.CENTER);
            } else {
                txt(c, "YARDIM " + (5 - aidLeft) + " / 5   •   " + acName[ac], cx, 176 * s, 26, 0xFF69F0AE, Paint.Align.CENTER);
                txt(c, RANKS[rk] + " " + pName, cx, 204 * s, 20, 0xFFFFE082, Paint.Align.CENTER);
            }
            milHud(c);
        }
        // irtifa kutusu
        float ax0 = cx + 340 * s;
        float altF = (py - gearH()) * 3.281f;
        panel(c, ax0 - bw / 2, cy - 90 * s, ax0 + bw / 2, cy - 90 * s + bh);
        txt(c, "İRTİFA ft", ax0, cy - 90 * s + 18 * s, 14, 0xFFB0BEC5, Paint.Align.CENTER);
        txt(c, "" + Math.max(0, (int) altF), ax0, cy - 90 * s + 54 * s, 40, 0xFFFFFFFF, Paint.Align.CENTER);
        float fpm = vs * 196.85f;
        txt(c, (fpm >= 0 ? "▲ " : "▼ ") + Math.abs((int) fpm) + " fpm", ax0, cy - 90 * s + bh + 20 * s, 16, fpm < -900 ? 0xFFFF8A65 : 0xFF81D4FA, Paint.Align.CENTER);
        float aglm = py - gearH() - terrainH(px, pz);
        txt(c, onGround ? "YERDE" : "HAVADA  " + Math.max(0, (int) aglm) + " m", ax0, cy - 90 * s + bh + 44 * s, 20, onGround ? 0xFFFFB74D : 0xFF69F0AE, Paint.Align.CENTER);
        // ADI
        drawADI(c, cx, H - 92 * s, 70 * s);
        drawILS(c);
        // radar
        drawRadar(c, 108 * s, 118 * s, 88 * s);
        // gorev bilgisi
        if ((mission < 4 || mission == 5) && hasTgt) {
            String lab = mission == 5 ? "HEDEF " + APC[dstAp] : (ringIdx < rings.length ? "HALKA " + (ringIdx + 1) + "/" + rings.length : "PİSTE İN");
            c.save();
            c.translate(cx - 120 * s, 118 * s);
            c.rotate((float) Math.toDegrees(tgtBear));
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFD54F);
            path.reset();
            path.moveTo(0, -20 * s);
            path.lineTo(13 * s, 13 * s);
            path.lineTo(0, 6 * s);
            path.lineTo(-13 * s, 13 * s);
            path.close();
            c.drawPath(path, p);
            c.restore();
            txt(c, lab, cx - 90 * s, 112 * s, 24, 0xFFFFD54F, Paint.Align.LEFT);
            txt(c, String.format("%.1f km", tgtDist / 1000f), cx - 90 * s, 138 * s, 20, 0xFFFFFFFF, Paint.Align.LEFT);
        } else if (mission == 4) {
            txt(c, "SERBEST UÇUŞ", cx - 90 * s, 118 * s, 22, 0xFF81D4FA, Paint.Align.LEFT);
        }
        // puan + ust sag
        drawPauseIcon(c, W - 50 * s, 52 * s);
        drawSoundIcon(c, W - 120 * s, 52 * s);
        if (mission != 4) txt(c, "PUAN " + score, W - 160 * s, 100 * s, 26, 0xFFFFFFFF, Paint.Align.RIGHT);
        // gaz
        float tx0 = W - 62 * s, tt = thrTop(), tb2 = thrBot();
        panel(c, tx0 - 30 * s, tt - 34 * s, tx0 + 30 * s, tb2 + 40 * s);
        txt(c, "GAZ", tx0, tt - 12 * s, 18, 0xFFB0BEC5, Paint.Align.CENTER);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55FFFFFF);
        c.drawRect(tx0 - 6 * s, tt, tx0 + 6 * s, tb2, p);
        float ky = tb2 - (tb2 - tt) * thr;
        p.setColor(thr > 0.9f ? 0xFFFF7043 : 0xFF4FC3F7);
        c.drawRect(tx0 - 6 * s, ky, tx0 + 6 * s, tb2, p);
        p.setColor(0xFFFFFFFF);
        rf.set(tx0 - 24 * s, ky - 12 * s, tx0 + 24 * s, ky + 12 * s);
        c.drawRoundRect(rf, 8 * s, 8 * s, p);
        txt(c, (int) (thr * 100) + "%", tx0, tb2 + 30 * s, 20, 0xFFFFFFFF, Paint.Align.CENTER);
        // dugmeler
        float bx = W - 205 * s, bww = 150 * s, bhh = 66 * s;
        String[] t1 = {"İNİŞ TAKIMI", "FLAP", "FREN", "KAMERA"};
        String t2g = gearPos > 0.97f ? "AÇIK" : (gearPos < 0.03f ? "KAPALI" : "...");
        String[] t2 = {t2g, flapDeg[flap] + "°", pBrake ? "BASILI" : "bas-tut", camMode == 0 ? "KOKPİT" : "DIŞ"};
        int[] fills = {gearPos > 0.97f ? 0xAA1B5E20 : (gearPos < 0.03f ? 0xAA37474F : 0xAA8D6E00), 0xAA0D47A1, pBrake ? 0xCCC62828 : 0x99B71C1C, 0xAA4A148C};
        for (int i = 0; i < 4; i++) {
            float by0 = btnY(i);
            p.setStyle(Paint.Style.FILL);
            p.setColor(fills[i]);
            rf.set(bx - bww / 2, by0 - bhh / 2, bx + bww / 2, by0 + bhh / 2);
            c.drawRoundRect(rf, 14 * s, 14 * s, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * s);
            p.setColor(0x88FFFFFF);
            c.drawRoundRect(rf, 14 * s, 14 * s, p);
            p.setStyle(Paint.Style.FILL);
            txt(c, t1[i], bx, by0 - 6 * s, 20, 0xFFFFFFFF, Paint.Align.CENTER);
            txt(c, t2[i], bx, by0 + 20 * s, 22, 0xFFFFEB3B, Paint.Align.CENTER);
        }
        // kumanda cubugu
        if (stickId >= 0 && pd[stickId]) {
            float R = 110 * s;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x33FFFFFF);
            c.drawCircle(stickX0, stickY0, R, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3 * s);
            p.setColor(0x88FFFFFF);
            c.drawCircle(stickX0, stickY0, R, p);
            float kx = stickX0 + clamp(pxs[stickId] - stickX0, -R, R), ky2 = stickY0 + clamp(pys[stickId] - stickY0, -R, R);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xCCFFFFFF);
            c.drawCircle(kx, ky2, 36 * s, p);
        } else if (hintT > 0) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3 * s);
            p.setColor(0x66FFFFFF);
            c.drawCircle(W * 0.2f, H * 0.62f, 90 * s, p);
            p.setStyle(Paint.Style.FILL);
            txt(c, "KUMANDA", W * 0.2f, H * 0.62f + 8 * s, 22, 0x99FFFFFF, Paint.Align.CENTER);
        }
        // uyarilar
        long bl = (long) (tm * 4);
        if (stallNow && !onGround && bl % 2 == 0) txt(c, "STALL  •  BURNU İNDİR", cx, cy - 150 * s, 44, 0xFFFF5252, Paint.Align.CENTER);
        if (warnPull && bl % 2 == 1) txt(c, "YÜKSEL!  ARAZİ", cx, cy - 100 * s, 40, 0xFFFF9800, Paint.Align.CENTER);
        if (warnGear && bl % 2 == 0) txt(c, "İNİŞ TAKIMINI AÇ!", cx, cy - 60 * s, 34, 0xFFFFEB3B, Paint.Align.CENTER);
        if (airT > 0 && ((int) (tm * 5)) % 2 == 0) txt(c, "▲  HAVALANDI  ▲", cx, H * 0.30f, 52, 0xFF69F0AE, Paint.Align.CENTER);
        else if (onGround && ac != 3 && v >= (ac == 0 ? 36f : 58f) && !warnRwy) txt(c, (ac == 0 ? "70 KNOT" : "ROTATE") + "  •  BURNU KALDIR (parmağı aşağı çek)", cx, H * 0.30f, 34, 0xFFFFEB3B, Paint.Align.CENTER);
        if (warnRwy && bl % 2 == 0) txt(c, "PİST BİTİYOR!  BURNU KALDIR!", cx, cy - 100 * s, 44, 0xFFFF5252, Paint.Align.CENTER);
        if (onGround && v < 6 && hintT > 0)
            lines(c, ac == 3 ? "GAZ kolu %50 = asılı kalır, yukarı = yüksel, aşağı = in\nSol parmak YUKARI = ileri, sağa/sola = dön  •  ATEŞ: sağdaki kırmızı buton" : (mission == 6 ? "GAZ kolunu sonuna kadar çek = AFTERBURNER  •  hızlanınca sol parmağı AŞAĞI çek\nHavalandıktan sonra İNİŞ TAKIMINI topla  •  ATEŞ: sağdaki kırmızı buton" : "Sağdaki GAZ kolunu yukarı çek  •  85 knot'ta sol parmağı AŞAĞI çek (burun kalkar)\nHavalandıktan sonra İNİŞ TAKIMI ile tekerlekleri topla"), cx, H * 0.34f, 24, 0xFFFFE082);
        // ATC
        if (atcT > 0 && atc.length() > 0) {
            p.setTextSize(24 * s);
            float tw = Math.min(W * 0.8f, p.measureText(atc) + 40 * s);
            panel(c, cx - tw / 2, 78 * s + 22 * s, cx + tw / 2, 78 * s + 22 * s + 42 * s);
            p.setTextSize(24 * s);
            float f = 1f;
            if (p.measureText(atc) > tw - 30 * s) f = (tw - 30 * s) / p.measureText(atc);
            txt(c, atc, cx, 78 * s + 22 * s + 29 * s, 24 * f, 0xFFB2EBF2, Paint.Align.CENTER);
        }
    }

    // ---------------- EKRANLAR ----------------

    Rect dst2(RectF r) {
        dst.set((int) r.left, (int) r.top, (int) r.right, (int) r.bottom);
        return dst;
    }

    void drawSplash(Canvas c) {
        float t = splashT;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, H, 0xFF071A2B, 0xFF0B3D3A, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        float lx = W * 0.5f, ly = H * 0.30f;
        float x = clamp01(t / 0.7f) - 1f;
        float sc = x * x * (3.2f * x + 2.2f) + 1f;
        float la = clamp01(t / 0.35f);
        float size = 190 * s;
        p.setColor(((int) (70 * la) << 24) | 0x0026C6DA);
        c.drawCircle(lx, ly, size * (0.78f + 0.04f * fsin(t * 4)) * sc, p);
        if (logo != null) {
            c.save();
            c.translate(lx, ly);
            c.scale(sc, sc);
            p.setAlpha((int) (255 * la));
            rf.set(-size / 2, -size / 2, size / 2, size / 2);
            c.drawBitmap(logo, null, dst2(rf), p);
            p.setAlpha(255);
            c.restore();
        }
        String title = "FO DİJİTAL";
        int n = title.length();
        float shown = clamp01((t - 0.6f) / 0.9f) * n;
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(64 * s);
        p.setTextAlign(Paint.Align.LEFT);
        float x0 = lx - p.measureText(title) / 2;
        float ty = ly + size * 0.5f + 78 * s;
        for (int i = 0; i < n; i++) {
            String ch = title.substring(i, i + 1);
            float a = clamp01(shown - i);
            p.setColor(((int) (255 * a) << 24) | 0xFFFFFF);
            c.drawText(ch, x0, ty + (1 - a) * 24 * s, p);
            x0 += p.measureText(ch);
        }
        float sa = clamp01((t - 1.3f) / 0.5f);
        txt(c, "sunar", lx, ty + 40 * s, 28, ((int) (255 * sa) << 24) | 0x26C6DA, Paint.Align.CENTER);
        txt(c, "ASLANLI AIR", lx, ty + 100 * s, 54, ((int) (255 * sa) << 24) | 0x4FC3F7, Paint.Align.CENTER);
        float bw = 360 * s, bh = 9 * s, by0 = H * 0.9f, pr2 = clamp01(t / 2.7f);
        p.setColor(0x33FFFFFF);
        rf.set(lx - bw / 2, by0, lx + bw / 2, by0 + bh);
        c.drawRoundRect(rf, bh / 2, bh / 2, p);
        p.setColor(0xFF4FC3F7);
        rf.set(lx - bw / 2, by0, lx - bw / 2 + bw * pr2, by0 + bh);
        c.drawRoundRect(rf, bh / 2, bh / 2, p);
        float ia = clamp01((t - 1.0f) / 0.6f);
        txt(c, "MM Dev Ekibi  •  dev.meraklimercek.com.tr", lx, H - 22 * s, 22, ((int) (255 * ia) << 24) | 0x8892B0, Paint.Align.CENTER);
    }

    void avatar(Canvas c, Bitmap bm, BitmapShader sh, float x, float y, float r) {
        p.setStyle(Paint.Style.FILL);
        if (bm != null && sh != null) {
            float sc = 2f * r / bm.getWidth();
            mat.reset();
            mat.setScale(sc, sc);
            mat.postTranslate(x - r, y - r);
            sh.setLocalMatrix(mat);
            p.setShader(sh);
            c.drawCircle(x, y, r, p);
            p.setShader(null);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5 * s);
        p.setColor(0xFF4FC3F7);
        c.drawCircle(x, y, r + 2.5f * s, p);
        p.setStyle(Paint.Style.FILL);
    }

    void person(Canvas c, Bitmap bm, BitmapShader sh, String name, float x, float y) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(0xFF10293F);
        rf.set(x - 290 * s, y - 100 * s, x + 290 * s, y + 100 * s);
        c.drawRoundRect(rf, 28 * s, 28 * s, p);
        avatar(c, bm, sh, x - 290 * s + 110 * s, y, 68 * s);
        txt(c, name, x - 290 * s + 200 * s, y - 4 * s, 32, 0xFFFFFFFF, Paint.Align.LEFT);
        txt(c, "Geliştirici", x - 290 * s + 200 * s, y + 38 * s, 24, 0xFFB0BEC5, Paint.Align.LEFT);
    }

    int bestAll() {
        int b = 0;
        for (int i = 1; i <= 5; i++) b = Math.max(b, mBest[i]);
        return b;
    }

    float rewardT;

    int totalPts() {
        int tt = bonus;
        for (int i = 1; i <= 5; i++) tt += mBest[i];
        return tt;
    }

    void commentPosted(boolean manual) {
        if (supporter) return;
        supporter = true;
        bonus += 1000;
        unlocked = 3;
        sp.edit().putBoolean("sup", true).putInt("bon", bonus).putInt("unl", 3).apply();
        rewardT = 8f;
        beep(ToneGenerator.TONE_SUP_CONFIRM, 400);
        vibe(120);
        try {
            Toast.makeText(getContext(), "Teşekkürler! +1000 puan, Altın Uçak ve tüm görevler açıldı.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
        }
    }

    void openComments(int kind) {
        int b = bestAll();
        String t;
        if (kind == 1) {
            String ver = "";
            try {
                ver = getContext().getPackageManager().getPackageInfo(getContext().getPackageName(), 0).versionName;
            } catch (Exception e) {
            }
            t = "Sorun bildirimi - Aslanlı Air v" + ver + " (" + Build.MODEL + ", Android " + Build.VERSION.RELEASE + "): ";
        } else if (kind == 2) {
            t = "Aslanlı Air hakkındaki yorumum: " + (b > 0 ? "(En iyi puanım " + b + ") " : "");
        } else {
            t = "Aslanlı Air uçuş simülatörünü oynadım, elinize sağlık! " + (b > 0 ? "En iyi puanım: " + b + ". " : "")
                    + "Teşekkürler MM Dev Ekibi ve FO Dijital.";
        }
        try {
            ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("yorum", t));
        } catch (Exception e) {
        }
        try {
            Toast.makeText(getContext(), "Metin kopyalandı. Yorum kutusuna yapıştırıp gönder.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
        }
        try {
            ((MainActivity) getContext()).openWeb(BLOG + "#comments");
        } catch (Exception e) {
        }
    }

    void openTeam() {
        try {
            Intent in = new Intent(Intent.ACTION_VIEW, Uri.parse(TEAM));
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(in);
        } catch (Exception e) {
        }
    }

    void drawAbout(Canvas c) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, H, 0xFF071A2B, 0xFF0B3D3A, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        String ver = "";
        try {
            ver = "Sürüm " + getContext().getPackageManager().getPackageInfo(getContext().getPackageName(), 0).versionName;
        } catch (Exception e) {
        }
        txt(c, "HAKKINDA", cx, H * 0.11f, 54, 0xFFFFFFFF, Paint.Align.CENTER);
        txt(c, "ASLANLI AIR  •  Uçuş Simülatörü", cx, H * 0.11f + 44 * s, 28, 0xFF4FC3F7, Paint.Align.CENTER);
        txt(c, ver, cx, H * 0.11f + 76 * s, 22, 0xFFB0BEC5, Paint.Align.CENTER);
        txt(c, "GELİŞTİRİCİLER", cx, H * 0.34f, 24, 0xFF26C6DA, Paint.Align.CENTER);
        person(c, picMehmet, shMehmet, "Mehmet Salih Öztürk", W * 0.27f, H * 0.49f);
        person(c, picKevser, shKevser, "Kevser Öztürk", W * 0.73f, H * 0.49f);
        button(c, "Teşekkür et", cx - 330 * s, H * 0.72f, 300 * s, 64 * s, 0xFFFFC107, 0xFF111111);
        button(c, "Sorun bildir", cx, H * 0.72f, 300 * s, 64 * s, 0x55FF7043, 0xFFFFFFFF);
        button(c, "Yorum yaz", cx + 330 * s, H * 0.72f, 300 * s, 64 * s, 0xFF4FC3F7, 0xFF08202E);
        if (rewardT > 0)
            txt(c, "★ TEŞEKKÜRLER!  +1000 puan  •  ALTIN UÇAK  •  tüm görevler açık", cx, H * 0.80f, 24, 0xFF69F0AE, Paint.Align.CENTER);
        else if (supporter)
            txt(c, "★ Destekçisin: Altın Uçak ve +1000 puan hesabında. Sağ ol!", cx, H * 0.80f, 22, 0xFFFFD54F, Paint.Align.CENTER);
        else
            txt(c, "★ Yorum yap: +1000 puan  •  ALTIN UÇAK  •  tüm görevler açılır  (yorum sayfası oyunun içinde açılır)", cx, H * 0.80f, 20, 0xFFFFD54F, Paint.Align.CENTER);
        button(c, "Ekibimiz", cx - 150 * s, H * 0.89f, 260 * s, 58 * s, 0x33FFFFFF, 0xFFFFFFFF);
        button(c, "Geri", cx + 150 * s, H * 0.89f, 260 * s, 58 * s, 0x33FFFFFF, 0xFFFFFFFF);
        txt(c, "Harita verisi: © OpenStreetMap katkıda bulunanları (ODbL)", cx, H - 42 * s, 18, 0xFF78909C, Paint.Align.CENTER);
        txt(c, "FO Dijital  •  MM Dev Ekibi  •  dev.meraklimercek.com.tr", cx, H - 16 * s, 20, 0xFF8892B0, Paint.Align.CENTER);
    }

    void dim(Canvas c, int col) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(col);
        c.drawRect(0, 0, W, H, p);
    }

    String[] gfxName = {"Grafik: ORTA", "Grafik: YÜKSEK"};

    void drawMenu(Canvas c) {
        dim(c, 0x66000000);
        drawSoundIcon(c, W - 60 * s, 56 * s);
        txt(c, "ASLANLI", cx, H * 0.22f, 96, 0xFFFFFFFF, Paint.Align.CENTER);
        txt(c, "AIR", cx, H * 0.22f + 96 * s, 110, 0xFF4FC3F7, Paint.Align.CENTER);
        txt(c, "UÇUŞ SİMÜLATÖRÜ", cx, H * 0.22f + 142 * s, 30, 0xFFFFE082, Paint.Align.CENTER);
        button(c, "UÇUŞA BAŞLA", cx - 235 * s, H * 0.62f, 440 * s, 74 * s, 0xFF4FC3F7, 0xFF08202E);
        button(c, "★ ASKERİ UÇUŞ", cx + 235 * s, H * 0.62f, 440 * s, 74 * s, 0xFFE30A17, 0xFFFFFFFF);
        button(c, "Hakkında", cx - 190 * s, H * 0.74f, 280 * s, 62 * s, 0x33FFFFFF, 0xFFFFFFFF);
        button(c, gfxName[quality], cx + 190 * s, H * 0.74f, 330 * s, 62 * s, 0x33FFFFFF, 0xFFFFFFFF);
        if (supporter) button(c, "★ DESTEKÇİ  •  Altın Uçak aktif", cx, H * 0.86f, 700 * s, 62 * s, 0xFFE8B923, 0xFF3E2A00);
        else button(c, "★ Yorum yaz = +1000 puan + ALTIN UÇAK", cx, H * 0.86f, 700 * s, 62 * s, 0xFFFFC107, 0xFF111111);
        txt(c, "TOPLAM PUAN: " + totalPts(), 24 * s, 44 * s, 26, 0xFFFFE082, Paint.Align.LEFT);
        if (rewardT > 0) txt(c, "★ TEŞEKKÜRLER!  +1000 puan  •  ALTIN UÇAK  •  tüm görevler açık", cx, H * 0.80f, 24, 0xFF69F0AE, Paint.Align.CENTER);
        txt(c, "MM Dev Ekibi  •  dev.meraklimercek.com.tr", cx, H - 20 * s, 22, 0xFF8892B0, Paint.Align.CENTER);
    }

    float cardCX(int i) {
        return (i % 2 == 1) ? cx - 315 * s : cx + 315 * s;
    }

    float cardCY(int i) {
        return i <= 2 ? H * 0.37f : H * 0.66f;
    }

    void drawSelect(Canvas c) {
        dim(c, 0x99000000);
        txt(c, "GÖREV SEÇ", cx, H * 0.12f, 56, 0xFF4FC3F7, Paint.Align.CENTER);
        for (int i = 1; i <= 4; i++) {
            float x = cardCX(i), y = cardCY(i);
            boolean open = i == 4 || i <= unlocked;
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor(open ? 0xDD10293F : 0xAA1A1A1A);
            rf.set(x - 295 * s, y - 100 * s, x + 295 * s, y + 100 * s);
            c.drawRoundRect(rf, 26 * s, 26 * s, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.5f * s);
            int[] cc = {0, 0xFF66BB6A, 0xFFFFA726, 0xFF7E57C2, 0xFF4FC3F7};
            p.setColor(open ? cc[i] : 0xFF555555);
            c.drawRoundRect(rf, 26 * s, 26 * s, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(open ? cc[i] : 0xFF555555);
            c.drawCircle(x - 295 * s + 60 * s, y - 36 * s, 36 * s, p);
            txt(c, "" + i, x - 295 * s + 60 * s, y - 14 * s, 50, 0xFF0B1A2A, Paint.Align.CENTER);
            txt(c, mName[i], x - 295 * s + 115 * s, y - 40 * s, 30, open ? 0xFFFFFFFF : 0xFF888888, Paint.Align.LEFT);
            txt(c, open ? mSub[i] : "Önceki görevi bitir", x - 295 * s + 115 * s, y - 10 * s, 20, open ? 0xFFB0BEC5 : 0xFF777777, Paint.Align.LEFT);
            if (open) {
                String[] parts = mDesc[i].split("(?<=\\G.{44})");
                String d1 = mDesc[i];
                int cut = d1.length() > 46 ? d1.lastIndexOf(' ', 46) : -1;
                if (cut > 0) {
                    txt(c, d1.substring(0, cut), x - 295 * s + 24 * s, y + 28 * s, 18, 0xFFCFD8DC, Paint.Align.LEFT);
                    txt(c, d1.substring(cut + 1), x - 295 * s + 24 * s, y + 50 * s, 18, 0xFFCFD8DC, Paint.Align.LEFT);
                } else txt(c, d1, x - 295 * s + 24 * s, y + 28 * s, 18, 0xFFCFD8DC, Paint.Align.LEFT);
                if (i < 4) {
                    for (int k = 1; k <= 3; k++) star(c, x - 295 * s + 40 * s + k * 38 * s, y + 80 * s, 14 * s, k <= mStars[i] ? 0xFFFFC107 : 0x55FFFFFF);
                    txt(c, "En iyi " + mBest[i], x + 280 * s, y + 86 * s, 20, 0xFFDDE3F5, Paint.Align.RIGHT);
                }
            }
        }
        button(c, "SEFERLER", cx - 170 * s, H * 0.9f, 300 * s, 58 * s, 0xFF4FC3F7, 0xFF08202E);
        button(c, "Geri", cx + 170 * s, H * 0.9f, 240 * s, 58 * s, 0x33FFFFFF, 0xFFFFFFFF);
    }

    void milHud(Canvas c) {
        int fc = fuel < 20 ? 0xFFFF5252 : (fuel < 40 ? 0xFFFFB74D : 0xFF69F0AE);
        float bx0 = 24 * s, by0 = 232 * s, bw0 = 176 * s;
        txt(c, "YAKIT  " + (int) fuel + "%", bx0, by0, 20, fc, Paint.Align.LEFT);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55FFFFFF);
        c.drawRect(bx0, by0 + 8 * s, bx0 + bw0, by0 + 18 * s, p);
        p.setColor(fc);
        c.drawRect(bx0, by0 + 8 * s, bx0 + bw0 * fuel / 100f, by0 + 18 * s, p);
        if (refT > 0) txt(c, "HAVADA İKMAL", bx0, by0 + 44 * s, 18, 0xFFFFD54F, Paint.Align.LEFT);
        if (fuel <= 0 && ((int) (tm * 4)) % 2 == 0) txt(c, "YAKIT YOK", cx, cy - 190 * s, 40, 0xFFFF5252, Paint.Align.CENTER);
        p.setStyle(Paint.Style.FILL);
        p.setColor(nvg ? 0xCC2E7D32 : 0x99263238);
        c.drawCircle(W - 200 * s, 52 * s, 34 * s, p);
        txt(c, "NVG", W - 200 * s, 60 * s, 20, 0xFFFFFFFF, Paint.Align.CENTER);
        if (hasTgt && proj(tgtX, tgtY + 20, tgtZ)) {
            float dk2 = dist2d(px, pz, tgtX, tgtZ) / 1000f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * s);
            p.setColor(0xFF69F0AE);
            c.drawRect(pj[0] - 16 * s, pj[1] - 16 * s, pj[0] + 16 * s, pj[1] + 16 * s, p);
            p.setStyle(Paint.Style.FILL);
            txt(c, (milLeft() == 0 ? "ÜS " : (milKind == 0 ? "HEDEF " : "YARDIM ")) + String.format("%.1f", dk2) + " km", pj[0], pj[1] - 24 * s, 18, 0xFF69F0AE, Paint.Align.CENTER);
        }
        if (proj(tkx, tky, tkz)) {
            float dkm = dist2d(px, pz, tkx, tkz) / 1000f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * s);
            p.setColor(0xFFFFD54F);
            c.drawRect(pj[0] - 22 * s, pj[1] - 22 * s, pj[0] + 22 * s, pj[1] + 22 * s, p);
            p.setStyle(Paint.Style.FILL);
            txt(c, "İKMAL " + String.format("%.1f", dkm) + " km", pj[0], pj[1] - 30 * s, 18, 0xFFFFD54F, Paint.Align.CENTER);
        }
    }

    void openName() {
        final Context ctx = getContext();
        post(new Runnable() {
            public void run() {
                try {
                    final android.widget.EditText et = new android.widget.EditText(ctx);
                    et.setText(pName);
                    et.setSingleLine(true);
                    et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
                    et.setSelection(et.getText().length());
                    new android.app.AlertDialog.Builder(ctx).setTitle("Pilot ismi").setMessage("Telsizde sana bu isimle hitap edilecek").setView(et)
                            .setPositiveButton("Tamam", new android.content.DialogInterface.OnClickListener() {
                                public void onClick(android.content.DialogInterface d, int w) {
                                    String n = et.getText().toString().trim();
                                    if (n.length() > 14) n = n.substring(0, 14);
                                    pName = n;
                                    sp.edit().putString("pn", pName).apply();
                                }
                            }).setNegativeButton("İptal", null).show();
                } catch (Exception e) {
                }
            }
        });
    }

    void drawProfile(Canvas c) {
        dim(c, 0xAA000000);
        txt(c, "PİLOT KİMLİĞİ", cx, H * 0.12f, 50, 0xFFFF5252, Paint.Align.CENTER);
        txt(c, "Rütbeni seç, ismini yaz - telsizde sana öyle seslenecekler", cx, H * 0.12f + 36 * s, 22, 0xFFFFE082, Paint.Align.CENTER);
        for (int i = 0; i < 6; i++) {
            boolean on = rk == i;
            button(c, RANKF[i], cx - 300 * s + (i % 3) * 300 * s, H * (0.30f + 0.12f * (i / 3)), 280 * s, 64 * s, on ? 0xFFE30A17 : 0x33FFFFFF, 0xFFFFFFFF);
        }
        button(c, "İSİM:  " + (pName.length() > 0 ? pName : "(dokun, yaz)"), cx, H * 0.58f, 700 * s, 64 * s, 0x55FFFFFF, 0xFFFFFFFF);
        txt(c, "Çağrı: " + RANKF[rk] + " " + (pName.length() > 0 ? pName : "?"), cx, H * 0.58f + 60 * s, 22, 0xFF69F0AE, Paint.Align.CENTER);
        button(c, "DEVAM  ►", cx, H * 0.73f, 420 * s, 70 * s, 0xFF4FC3F7, 0xFF08202E);
        button(c, "Geri", cx, H * 0.88f, 240 * s, 58 * s, 0x33FFFFFF, 0xFFFFFFFF);
    }

    void drawMsel(Canvas c) {
        dim(c, 0xAA000000);
        txt(c, "GÖREV SEÇ", cx, H * 0.12f, 50, 0xFFFF5252, Paint.Align.CENTER);
        txt(c, RANKF[rk] + " " + pName + "  •  " + acName[ac], cx, H * 0.12f + 36 * s, 24, 0xFFFFE082, Paint.Align.CENTER);
        for (int i = 1; i <= 4; i++) {
            float x = cardCX(i), y = cardCY(i);
            int k = i - 1;
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor(0xDD10293F);
            rf.set(x - 295 * s, y - 100 * s, x + 295 * s, y + 100 * s);
            c.drawRoundRect(rf, 26 * s, 26 * s, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.5f * s);
            p.setColor(k == 0 ? 0xFFE30A17 : 0xFF69F0AE);
            c.drawRoundRect(rf, 26 * s, 26 * s, p);
            txt(c, milName[k], x - 295 * s + 28 * s, y - 40 * s, 30, 0xFFFFFFFF, Paint.Align.LEFT);
            txt(c, milSub[k], x - 295 * s + 28 * s, y - 8 * s, 22, 0xFFFFE082, Paint.Align.LEFT);
            txt(c, milDsc[k], x - 295 * s + 28 * s, y + 34 * s, 19, 0xFFCFD8DC, Paint.Align.LEFT);
            txt(c, "DOKUN  ►  KALK", x + 280 * s, y + 80 * s, 20, 0xFF69F0AE, Paint.Align.RIGHT);
        }
        button(c, "Geri", cx, H * 0.9f, 240 * s, 58 * s, 0x33FFFFFF, 0xFFFFFFFF);
    }

    void drawAcSel(Canvas c) {
        dim(c, 0xAA000000);
        txt(c, "ASKERİ UÇUŞ  •  UÇAK SEÇ", cx, H * 0.12f, 50, 0xFFFF5252, Paint.Align.CENTER);
        txt(c, "Aslanlı Ana Jet Üs Komutanlığı", cx, H * 0.12f + 36 * s, 24, 0xFFFFE082, Paint.Align.CENTER);
        for (int i = 1; i <= 4; i++) {
            float x = cardCX(i), y = cardCY(i);
            int k = i - 1;
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor(0xDD10293F);
            rf.set(x - 295 * s, y - 100 * s, x + 295 * s, y + 100 * s);
            c.drawRoundRect(rf, 26 * s, 26 * s, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.5f * s);
            p.setColor(k == 0 ? 0xFF4FC3F7 : 0xFFE30A17);
            c.drawRoundRect(rf, 26 * s, 26 * s, p);
            txt(c, acName[k], x - 295 * s + 28 * s, y - 40 * s, 30, 0xFFFFFFFF, Paint.Align.LEFT);
            txt(c, acSub[k], x - 295 * s + 28 * s, y - 8 * s, 22, 0xFFFFE082, Paint.Align.LEFT);
            txt(c, acDsc[k], x - 295 * s + 28 * s, y + 34 * s, 19, 0xFFCFD8DC, Paint.Align.LEFT);
            txt(c, "DOKUN  ►  BAŞLA", x + 280 * s, y + 80 * s, 20, 0xFF69F0AE, Paint.Align.RIGHT);
        }
        button(c, "Geri", cx, H * 0.9f, 240 * s, 58 * s, 0x33FFFFFF, 0xFFFFFFFF);
    }

    void drawSefer(Canvas c) {
        dim(c, 0x99000000);
        txt(c, "SEFER PLANI", cx, H * 0.12f, 56, 0xFF4FC3F7, Paint.Align.CENTER);
        String[] rows = {"KALKIŞ", "VARIŞ", "SAAT"};
        String[] apl = {"ASL  Aslanlı", "AKC  Akçakale", "GNY  Şanlıurfa"};
        String[] tdl = {"Gündüz", "Gün batımı", "Gece"};
        for (int r2 = 0; r2 < 3; r2++) {
            float y = H * (0.30f + 0.13f * r2);
            txt(c, rows[r2], cx - 570 * s, y + 10 * s, 28, 0xFFFFE082, Paint.Align.LEFT);
            for (int i = 0; i < 3; i++) {
                int sel = r2 == 0 ? selOrg : (r2 == 1 ? selDst : selTod);
                boolean on = sel == i;
                button(c, r2 == 2 ? tdl[i] : apl[i], cx - 150 * s + i * 300 * s, y, 270 * s, 60 * s, on ? 0xFF4FC3F7 : 0x33FFFFFF, on ? 0xFF08202E : 0xFFFFFFFF);
            }
        }
        boolean ok = selOrg != selDst;
        if (ok) {
            float dkm = dist2d(AP[selOrg][0], AP[selOrg][1], AP[selDst][0], AP[selDst][1]) / 1000f;
            txt(c, String.format("Mesafe %.1f km  •  yaklaşık %d dk uçuş", dkm, Math.max(1, (int) (dkm * 1000f / 75f / 60f + 0.5f))), cx, H * 0.69f, 24, 0xFFB0BEC5, Paint.Align.CENTER);
        }
        button(c, ok ? "KALK" : "Farklı havalimanı seç", cx, H * 0.79f, 520 * s, 70 * s, ok ? 0xFFFFC107 : 0x33FFFFFF, ok ? 0xFF111111 : 0xFFAAAAAA);
        button(c, "Geri", cx, H * 0.91f, 240 * s, 58 * s, 0x33FFFFFF, 0xFFFFFFFF);
    }

    static final float MX0 = -40000, MX1 = 9000, MZ0 = -23000, MZ1 = 38000;

    void buildMapBmp() {
        int mw = 160, mh = 224;
        int[] px2 = new int[mw * mh];
        for (int j = 0; j < mh; j++)
            for (int i = 0; i < mw; i++) {
                float x = MX0 + (i + 0.5f) / mw * (MX1 - MX0), z = MZ1 - (j + 0.5f) / mh * (MZ1 - MZ0);
                float h = terrainH(x, z);
                int col;
                if (h < 0.6f && flatW(x, z) < 0.3f) col = 0xFF3F7FA8;
                else {
                    col = mix(0xFFB8B27C, 0xFF9C8566, clamp01(h / 140f));
                    col = shade(col, 0.92f + 0.12f * ((i * 7 + j * 13) % 5) / 5f);
                    if (h > 200) col = mix(col, 0xFFEEEEEE, clamp01((h - 200) / 200f));
                }
                px2[j * mw + i] = col;
            }
        mapBmp = Bitmap.createBitmap(px2, mw, mh, Bitmap.Config.ARGB_8888);
    }

    float mapX0, mapY0, mapK;

    float mX(float x) {
        return mapX0 + (x - MX0) * mapK;
    }

    float mY(float z) {
        return mapY0 + (MZ1 - z) * mapK;
    }

    void drawMap(Canvas c) {
        if (mapBmp == null) buildMapBmp();
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(0xFF0B1A2A);
        c.drawRect(0, 0, W, H, p);
        mapK = (H * 0.86f) / (MZ1 - MZ0);
        float mw = (MX1 - MX0) * mapK, mh = (MZ1 - MZ0) * mapK;
        mapX0 = W * 0.06f;
        mapY0 = H * 0.07f;
        p.setFilterBitmap(true);
        rf.set(mapX0, mapY0, mapX0 + mw, mapY0 + mh);
        c.drawBitmap(mapBmp, null, rf, p);
        // yol ve nehir hatlari (gercek OSM verisi)
        for (int g = 0; g < geo.size(); g++) {
            float[] f = geo.get(g);
            char cl = (char) f[0];
            if (cl == 'y' || cl == 's') continue;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth((cl == 'r' ? 2.5f : (cl == 'c' ? 1f : 1.6f)) * s);
            p.setColor((cl == 'r' || cl == 'c') ? 0xFF3F7FA8 : (cl == 'm' ? 0xFFD84315 : 0xFF8D6E63));
            path.reset();
            for (int i = 1; i + 1 < f.length; i += 2) {
                if (i == 1) path.moveTo(mX(f[i]), mY(f[i + 1]));
                else path.lineTo(mX(f[i]), mY(f[i + 1]));
            }
            c.drawPath(path, p);
        }
        p.setStyle(Paint.Style.FILL);
        // sehirler
        float[][] cts = {{CK_X, CK_Z, 1250}, {UR_X, UR_Z, 2300}, {TX, TZ, 450}, {UX, UZ, 350}};
        String[] ctn = {"Akçakale", "Şanlıurfa", "Aslanlı", "Üniversite"};
        for (int i = 0; i < 4; i++) {
            p.setColor(0xAA555555);
            c.drawCircle(mX(cts[i][0]), mY(cts[i][1]), Math.max(4 * s, cts[i][2] * mapK), p);
            txt(c, ctn[i], mX(cts[i][0]) + 12 * s, mY(cts[i][1]) + 5 * s, 17, 0xFF1B1B1B, Paint.Align.LEFT);
        }
        // havalimanlari
        for (int i = 0; i < AP.length; i++) {
            float ax0 = mX(AP[i][0]), ay0 = mY(AP[i][1]);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(4 * s);
            p.setColor(0xFFFFFFFF);
            c.drawLine(ax0, ay0 - 1200 * mapK, ax0, ay0 + 1200 * mapK, p);
            p.setStyle(Paint.Style.FILL);
            boolean dst = mission == 5 && i == dstAp;
            p.setColor(dst ? 0xFFFFC107 : 0xFF1565C0);
            c.drawCircle(ax0, ay0, 9 * s, p);
            if (dst) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3 * s);
                c.drawCircle(ax0, ay0, (14 + 5 * fsin(tm * 4)) * s, p);
                p.setStyle(Paint.Style.FILL);
            }
            txt(c, APC[i], ax0 + 14 * s, ay0 - 8 * s, 20, 0xFF0B1A2A, Paint.Align.LEFT);
        }
        // hedef cizgisi
        if (mission == 5) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * s);
            p.setColor(0xCCFFC107);
            c.drawLine(mX(px), mY(pz), mX(AP[dstAp][0]), mY(AP[dstAp][1]), p);
            p.setStyle(Paint.Style.FILL);
        }
        // ucak
        c.save();
        c.translate(mX(px), mY(pz));
        c.rotate((float) Math.toDegrees(hd));
        p.setColor(0xFFE53935);
        path.reset();
        path.moveTo(0, -13 * s);
        path.lineTo(9 * s, 10 * s);
        path.lineTo(0, 5 * s);
        path.lineTo(-9 * s, 10 * s);
        path.close();
        c.drawPath(path, p);
        c.restore();
        // sag panel
        float lx0 = mapX0 + mw + 40 * s;
        txt(c, "HARİTA", lx0, H * 0.14f, 40, 0xFF4FC3F7, Paint.Align.LEFT);
        txt(c, "Kırmızı ok: sen", lx0, H * 0.14f + 40 * s, 22, 0xFFFF8A80, Paint.Align.LEFT);
        for (int i = 0; i < AP.length; i++) {
            float dkm = dist2d(px, pz, AP[i][0], AP[i][1]) / 1000f;
            boolean dst = mission == 5 && i == dstAp;
            txt(c, APC[i] + "  " + APS[i] + "   " + String.format("%.1f km", dkm), lx0, H * (0.34f + 0.09f * i), 26, dst ? 0xFFFFD54F : 0xFFFFFFFF, Paint.Align.LEFT);
        }
        txt(c, "Kuzey yukarıda", lx0, H * 0.66f, 20, 0xFFB0BEC5, Paint.Align.LEFT);
        txt(c, "Dokun: geri dön", lx0, H * 0.9f, 26, 0xFFFFE082, Paint.Align.LEFT);
    }

    void drawPaused(Canvas c) {
        dim(c, 0xAA000000);
        txt(c, "DURAKLADI", cx, H * 0.2f, 60, 0xFF4FC3F7, Paint.Align.CENTER);
        button(c, "Devam", cx, H * 0.36f, 420 * s, 64 * s, 0xFF4FC3F7, 0xFF08202E);
        button(c, "HARİTA", cx + 360 * s, H * 0.36f, 240 * s, 64 * s, 0x554FC3F7, 0xFFFFFFFF);
        button(c, invertY ? "Kumanda: TERS" : "Kumanda: NORMAL", cx, H * 0.49f, 420 * s, 60 * s, 0x33FFFFFF, 0xFFFFFFFF);
        button(c, gfxName[quality], cx, H * 0.61f, 420 * s, 60 * s, 0x33FFFFFF, 0xFFFFFFFF);
        button(c, "Görev Seç", cx, H * 0.73f, 420 * s, 60 * s, 0x33FFFFFF, 0xFFFFFFFF);
        if (mission == 4 || mission == 6) button(c, todName[tod], cx, H * 0.85f, 420 * s, 60 * s, 0x33FFFFFF, 0xFFFFFFFF);
    }

    String[] todName = {"Saat: GÜNDÜZ", "Saat: GÜN BATIMI", "Saat: GECE"};

    void drawOver(Canvas c) {
        dim(c, 0x99000000);
        txt(c, crashTitle, cx, H * 0.26f, 72, 0xFFFF5252, Paint.Align.CENTER);
        lines(c, crashMsg, cx, H * 0.36f, 28, 0xFFFFFFFF);
        txt(c, "Puan: " + score, cx, H * 0.58f, 52, 0xFFFFFFFF, Paint.Align.CENTER);
        if (newBest) txt(c, "YENİ REKOR!", cx, H * 0.66f, 40, 0xFFFFEB3B, Paint.Align.CENTER);
        if (overT > 0.8f) {
            int a = 150 + (int) (105 * Math.sin(tm * 4));
            txt(c, "Tekrar için dokun", cx, H * 0.76f, 40, (a << 24) | 0xFFFFFF, Paint.Align.CENTER);
            button(c, "Görev Seç", cx, H * 0.86f, 280 * s, 60 * s, 0x33FFFFFF, 0xFFFFFFFF);
        }
    }

    void drawWin(Canvas c) {
        dim(c, 0x77000000);
        txt(c, "GÖREV TAMAM!", cx, H * 0.17f, 64, 0xFF69F0AE, Paint.Align.CENTER);
        txt(c, mission == 5 ? APS[orgAp] + " → " + APS[dstAp] : mName[mission], cx, H * 0.17f + 44 * s, 30, 0xFFFFEB3B, Paint.Align.CENTER);
        for (int k = 1; k <= 3; k++) {
            float a = clamp01((winT - 0.4f * k) / 0.35f);
            float r = (k == 2 ? 62 : 48) * s * (0.4f + 0.6f * a);
            star(c, cx + (k - 2) * 130 * s, H * 0.40f - (k == 2 ? 10 * s : 0), r, k <= stars ? 0xFFFFC107 : 0x44FFFFFF);
        }
        txt(c, "Puan: " + score, cx, H * 0.58f, 50, 0xFFFFFFFF, Paint.Align.CENTER);
        txt(c, "İniş hızı: " + String.format("%.1f", tdSink) + " m/s   •   En iyi: " + mBest[mission], cx, H * 0.64f, 24, 0xFFB0BEC5, Paint.Align.CENTER);
        if (newBest) txt(c, "YENİ REKOR!", cx, H * 0.70f, 36, 0xFFFFEB3B, Paint.Align.CENTER);
        if (supporter) txt(c, "★ Destekçi bonusu +250 dahil", cx, H * 0.745f, 20, 0xFFFFD54F, Paint.Align.CENTER);
        if (winT > 1.2f) {
            button(c, mission < 3 ? "Sonraki Görev" : "Tekrar Uç", cx - 170 * s, H * 0.84f, 300 * s, 62 * s, 0xFFFFC107, 0xFF111111);
            button(c, "Görev Seç", cx + 170 * s, H * 0.84f, 300 * s, 62 * s, 0x33FFFFFF, 0xFFFFFFFF);
        }
    }

    // ---------------- ANA CIZIM ----------------

    @Override
    protected void onDraw(Canvas c) {
        if (W == 0) {
            postInvalidateOnAnimation();
            return;
        }
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : (now - last) / 1e9f;
        last = now;
        if (dt > 0.05f) dt = 0.05f;
        if (rewardT > 0) rewardT -= dt;
        update(dt);
        drawAll(c);
        if (active) postInvalidateOnAnimation();
    }

    void drawAll(Canvas c) {
        if (state == SPLASH) {
            drawSplash(c);
            return;
        }
        if (state == ABOUT) {
            drawAbout(c);
            return;
        }
        if (state == MAP) {
            drawMap(c);
            return;
        }
        float ox = 0, oy = 0;
        if (shake > 0 && (state == PLAY || state == OVER)) {
            ox = (rnd.nextFloat() - 0.5f) * 20 * s * Math.min(shake, 0.6f);
            oy = (rnd.nextFloat() - 0.5f) * 20 * s * Math.min(shake, 0.6f);
        }
        c.save();
        c.translate(ox, oy);
        renderWorld(c);
        c.restore();
        if (nvg && mission == 6 && (state == PLAY || state == PAUSED)) drawNvg(c);
        if (state == PLAY || state == PAUSED) drawHud(c);
        if (state == MENU) drawMenu(c);
        else if (state == SELECT) drawSelect(c);
        else if (state == SEFER) drawSefer(c);
        else if (state == ACSEL) drawAcSel(c);
        else if (state == PROFILE) drawProfile(c);
        else if (state == MSEL) drawMsel(c);
        else if (state == PAUSED) drawPaused(c);
        else if (state == OVER) drawOver(c);
        else if (state == WIN) drawWin(c);
    }

    // ---------------- DOKUNMA ----------------

    int brakeId = -1;

    void setThr(float y) {
        thr = clamp01((thrBot() - y) / (thrBot() - thrTop()));
    }

    void downPlay(int id, float x, float y) {
        if (inRound(x, y, W - 50 * s, 52 * s, 44 * s)) {
            state = PAUSED;
            return;
        }
        if (inRound(x, y, W - 120 * s, 52 * s, 44 * s)) {
            toggleSound();
            return;
        }
        if (mission == 6 && inRound(x, y, W - 200 * s, 52 * s, 38 * s)) {
            nvg = !nvg;
            return;
        }
        if (mission == 6 && milKind == 0 && inRound(x, y, W - 345 * s, H * 0.83f, 52 * s)) {
            fireId = id;
            return;
        }
        float bx = W - 205 * s;
        for (int i = 0; i < 4; i++) {
            if (inRect(x, y, bx, btnY(i), 160 * s, 76 * s)) {
                if (i == 0) {
                    if (onGround) say("Kule: Yerde iniş takımı toplanmaz.", 3);
                    else gearTarget = gearTarget > 0.5f ? 0f : 1f;
                } else if (i == 1) flap = (flap + 1) % 4;
                else if (i == 2) {
                    pBrake = true;
                    brakeId = id;
                } else camMode = 1 - camMode;
                return;
            }
        }
        if (x > W - 118 * s && y > H * 0.12f) {
            thrId = id;
            setThr(y);
            return;
        }
        if (x < W * 0.56f && y > 110 * s && stickId < 0) {
            stickId = id;
            stickX0 = x;
            stickY0 = y;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        int idx = e.getActionIndex();
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            float x = e.getX(idx), y = e.getY(idx);
            int id = e.getPointerId(idx);
            if (id < 16) {
                pd[id] = true;
                pxs[id] = x;
                pys[id] = y;
            }
            if (state == SPLASH) {
                state = MENU;
            } else if (state == MENU) {
                if (inRound(x, y, W - 60 * s, 56 * s, 44 * s)) toggleSound();
                else if (inRect(x, y, cx - 235 * s, H * 0.62f, 440 * s, 74 * s)) state = SELECT;
                else if (inRect(x, y, cx + 235 * s, H * 0.62f, 440 * s, 74 * s)) state = PROFILE;
                else if (inRect(x, y, cx - 190 * s, H * 0.74f, 280 * s, 62 * s)) state = ABOUT;
                else if (inRect(x, y, cx + 190 * s, H * 0.74f, 330 * s, 62 * s)) {
                    quality = 1 - quality;
                    sp.edit().putInt("q", quality).apply();
                } else if (inRect(x, y, cx, H * 0.86f, 700 * s, 62 * s)) openComments(2);
            } else if (state == SELECT) {
                for (int i = 1; i <= 4; i++) {
                    if (inRect(x, y, cardCX(i), cardCY(i), 590 * s, 200 * s) && (i == 4 || i <= unlocked)) {
                        startMission(i);
                        break;
                    }
                }
                if (state == SELECT && inRect(x, y, cx - 170 * s, H * 0.9f, 300 * s, 58 * s)) state = SEFER;
                else if (state == SELECT && inRect(x, y, cx + 170 * s, H * 0.9f, 240 * s, 58 * s)) state = MENU;
            } else if (state == ABOUT) {
                if (inRect(x, y, cx - 330 * s, H * 0.72f, 300 * s, 64 * s)) openComments(0);
                else if (inRect(x, y, cx, H * 0.72f, 300 * s, 64 * s)) openComments(1);
                else if (inRect(x, y, cx + 330 * s, H * 0.72f, 300 * s, 64 * s)) openComments(2);
                else if (inRect(x, y, cx - 150 * s, H * 0.89f, 260 * s, 58 * s)) openTeam();
                else if (inRect(x, y, cx + 150 * s, H * 0.89f, 260 * s, 58 * s)) state = MENU;
            } else if (state == ACSEL) {
                for (int i = 1; i <= 4; i++) {
                    if (inRect(x, y, cardCX(i), cardCY(i), 590 * s, 200 * s)) {
                        ac = i - 1;
                        state = MSEL;
                        break;
                    }
                }
                if (state == ACSEL && inRect(x, y, cx, H * 0.9f, 240 * s, 58 * s)) state = PROFILE;
            } else if (state == MSEL) {
                for (int i = 1; i <= 4; i++) {
                    if (inRect(x, y, cardCX(i), cardCY(i), 590 * s, 200 * s)) {
                        milKind = i - 1;
                        startMission(6);
                        break;
                    }
                }
                if (state == MSEL && inRect(x, y, cx, H * 0.9f, 240 * s, 58 * s)) state = ACSEL;
            } else if (state == PROFILE) {
                for (int i = 0; i < 6; i++)
                    if (inRect(x, y, cx - 300 * s + (i % 3) * 300 * s, H * (0.30f + 0.12f * (i / 3)), 280 * s, 64 * s)) {
                        rk = i;
                        sp.edit().putInt("rk", rk).apply();
                    }
                if (inRect(x, y, cx, H * 0.58f, 700 * s, 64 * s)) openName();
                else if (inRect(x, y, cx, H * 0.73f, 420 * s, 70 * s)) {
                    if (pName.length() == 0) openName();
                    else state = ACSEL;
                } else if (inRect(x, y, cx, H * 0.88f, 240 * s, 58 * s)) state = MENU;
            } else if (state == SEFER) {
                for (int r2 = 0; r2 < 3; r2++)
                    for (int i = 0; i < 3; i++)
                        if (inRect(x, y, cx - 150 * s + i * 300 * s, H * (0.30f + 0.13f * r2), 270 * s, 60 * s)) {
                            if (r2 == 0) selOrg = i;
                            else if (r2 == 1) selDst = i;
                            else selTod = i;
                        }
                if (selOrg != selDst && inRect(x, y, cx, H * 0.79f, 520 * s, 70 * s)) startMission(5);
                else if (inRect(x, y, cx, H * 0.91f, 240 * s, 58 * s)) state = SELECT;
            } else if (state == MAP) {
                state = PAUSED;
            } else if (state == PAUSED) {
                if (inRect(x, y, cx + 360 * s, H * 0.36f, 240 * s, 64 * s)) {
                    state = MAP;
                } else if (inRect(x, y, cx, H * 0.36f, 420 * s, 64 * s)) {
                    state = PLAY;
                    last = 0;
                } else if (inRect(x, y, cx, H * 0.49f, 420 * s, 60 * s)) {
                    invertY = !invertY;
                    sp.edit().putBoolean("inv", invertY).apply();
                } else if (inRect(x, y, cx, H * 0.61f, 420 * s, 60 * s)) {
                    quality = 1 - quality;
                    sp.edit().putInt("q", quality).apply();
                } else if (inRect(x, y, cx, H * 0.73f, 420 * s, 60 * s)) state = mission == 6 ? ACSEL : SELECT;
                else if ((mission == 4 || mission == 6) && inRect(x, y, cx, H * 0.85f, 420 * s, 60 * s)) applyTod((tod + 1) % 3);
            } else if (state == OVER) {
                if (overT > 0.8f) {
                    if (inRect(x, y, cx, H * 0.86f, 280 * s, 60 * s)) state = mission == 6 ? ACSEL : SELECT;
                    else startMission(mission);
                }
            } else if (state == WIN) {
                if (winT > 1.2f) {
                    if (inRect(x, y, cx - 170 * s, H * 0.84f, 300 * s, 62 * s)) startMission(mission < 3 ? mission + 1 : mission);
                    else if (inRect(x, y, cx + 170 * s, H * 0.84f, 300 * s, 62 * s)) state = mission == 6 ? ACSEL : SELECT;
                }
            } else if (state == PLAY) {
                downPlay(id, x, y);
            }
        } else if (a == MotionEvent.ACTION_MOVE) {
            for (int i = 0; i < e.getPointerCount(); i++) {
                int id = e.getPointerId(i);
                if (id < 16 && pd[id]) {
                    pxs[id] = e.getX(i);
                    pys[id] = e.getY(i);
                    if (id == thrId && state == PLAY) setThr(pys[id]);
                }
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP) {
            int id = e.getPointerId(idx);
            if (id < 16) pd[id] = false;
            if (id == stickId) stickId = -1;
            if (id == thrId) thrId = -1;
            if (id == brakeId) {
                brakeId = -1;
                pBrake = false;
            }
            if (id == fireId) fireId = -1;
        } else if (a == MotionEvent.ACTION_CANCEL) {
            for (int i = 0; i < 16; i++) pd[i] = false;
            stickId = -1;
            thrId = -1;
            brakeId = -1;
            pBrake = false;
            fireId = -1;
        }
        return true;
    }
}
