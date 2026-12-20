package ir.manahel.istikhara;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int LAST_PAGE = 603;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private JSONObject cache;
    private EditText pageInput;
    private TextView status, result;
    private Button searchButton, syncButton;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        cache = loadCache();
        buildUi();
        int count = cache.length();
        status.setText("صفحات ذخیره‌شده: " + count + " از ۳۰۲");
        if (count < 302) syncAll();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(24));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(0xFFF7F7F1);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("استخاره قرآن");
        title.setTextSize(26); title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xFF174634); title.setGravity(Gravity.CENTER);
        root.addView(title, params(-1, -2, 0, 0, 0, 12));

        TextView subtitle = new TextView(this);
        subtitle.setText("پاسخ صفحات فرد قرآن، ذخیره‌شده برای استفاده آفلاین");
        subtitle.setTextSize(14); subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle, params(-1, -2, 0, 0, 0, 24));

        pageInput = new EditText(this);
        pageInput.setSingleLine(true); pageInput.setInputType(2);
        pageInput.setHint("شماره صفحه فرد (مثلاً ۳۶۳)");
        pageInput.setTextSize(18); pageInput.setGravity(Gravity.CENTER);
        root.addView(pageInput, params(-1, dp(58), 0, 0, 0, 12));

        searchButton = new Button(this); searchButton.setText("نمایش پاسخ");
        root.addView(searchButton, params(-1, -2, 0, 0, 0, 8));
        searchButton.setOnClickListener(v -> showResult());

        result = new TextView(this);
        result.setTextSize(17); result.setTextColor(0xFF202820);
        result.setTextIsSelectable(true);
        result.setPadding(dp(16), dp(16), dp(16), dp(16));
        result.setBackgroundColor(0xFFFFFFFF);
        root.addView(result, params(-1, -2, 0, 10, 0, 16));

        status = new TextView(this); status.setTextSize(13);
        status.setGravity(Gravity.CENTER); status.setTextColor(0xFF555555);
        root.addView(status, params(-1, -2, 0, 8, 0, 8));

        syncButton = new Button(this); syncButton.setText("دریافت / تکمیل بانک پاسخ‌ها");
        root.addView(syncButton, params(-1, -2, 0, 0, 0, 0));
        syncButton.setOnClickListener(v -> syncAll());
        setContentView(scroll);
    }

    private void showResult() {
        String raw = pageInput.getText().toString().trim();
        try {
            int page = Integer.parseInt(raw);
            if (page < 1 || page > LAST_PAGE || page % 2 == 0) {
                result.setText("شماره صفحه باید فرد و بین ۱ تا ۶۰۳ باشد.");
                return;
            }
            String answer = cache.optString(String.valueOf(page), "");
            if (answer.isEmpty()) result.setText("پاسخ این صفحه هنوز ذخیره نشده است. برای دریافت، دکمه تکمیل بانک پاسخ‌ها را بزنید.");
            else result.setText(answer);
        } catch (Exception e) { result.setText("لطفاً شماره صفحه را وارد کنید."); }
    }

    private void syncAll() {
        syncButton.setEnabled(false);
        searchButton.setEnabled(false);
        status.setText("در حال دریافت پاسخ‌ها؛ برنامه را باز نگه دارید...");
        worker.execute(() -> {
            int ok = 0, failed = 0;
            for (int page = 1; page <= LAST_PAGE; page += 2) {
                String key = String.valueOf(page);
                if (!cache.optString(key, "").isEmpty()) { ok++; continue; }
                try {
                    String answer = fetchAnswer(page);
                    if (!answer.isEmpty()) {
                        cache.put(key, answer);
                        saveCache(cache);
                        ok++;
                    } else failed++;
                } catch (Exception ex) { failed++; }
                final int a = ok, f = failed, p = page;
                runOnUiThread(() -> status.setText("پیشرفت: صفحه " + p + " — ذخیره " + a + "، ناموفق " + f));
                try { Thread.sleep(250); } catch (InterruptedException ignored) {}
            }
            final int a = ok, f = failed;
            runOnUiThread(() -> {
                status.setText("پایان دریافت — ذخیره: " + a + "، ناموفق: " + f + " از ۳۰۲");
                syncButton.setEnabled(true); searchButton.setEnabled(true);
            });
        });
    }

    private String fetchAnswer(int page) throws Exception {
        URL url = new URL("https://www.manahel.ir/istikhara-page-" + page + "/");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("GET"); c.setConnectTimeout(15000); c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) ManahelIstikhara/1.0");
        try (InputStream in = c.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            Document doc = Jsoup.parse(out.toString("UTF-8"));
            Element heading = null;
            for (Element h : doc.select("h1,h2,h3,h4")) {
                if (h.text().contains("پاسخ استخاره صفحه")) { heading = h; break; }
            }
            if (heading == null) return "";
            StringBuilder text = new StringBuilder();
            Element el = heading.nextElementSibling();
            while (el != null && !el.tagName().matches("h1|h2|h3|h4")) {
                if (el.tagName().equals("p")) {
                    String t = el.text().trim();
                    if (t.startsWith("نتیجه کلی:")) append(text, t);
                } else if (el.tagName().equals("ul") || el.tagName().equals("ol")) {
                    for (Element li : el.select("> li")) append(text, "• " + li.text().trim());
                }
                el = el.nextElementSibling();
            }
            return text.toString().trim();
        } finally { c.disconnect(); }
    }

    private void append(StringBuilder b, String s) {
        if (s == null || s.isEmpty()) return;
        if (b.length() > 0) b.append("\n\n");
        b.append(s);
    }

    private JSONObject loadCache() {
        File f = new File(getFilesDir(), "answers.json");
        if (!f.exists()) return new JSONObject();
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] b = new byte[(int) f.length()]; int n = in.read(b);
            return new JSONObject(new String(b, 0, n, StandardCharsets.UTF_8));
        } catch (Exception e) { return new JSONObject(); }
    }

    private void saveCache(JSONObject data) {
        File tmp = new File(getFilesDir(), "answers.tmp");
        File dst = new File(getFilesDir(), "answers.json");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(data.toString().getBytes(StandardCharsets.UTF_8)); out.getFD().sync();
            if (!tmp.renameTo(dst)) {
                try (FileOutputStream fallback = new FileOutputStream(dst)) {
                    fallback.write(data.toString().getBytes(StandardCharsets.UTF_8));
                }
                tmp.delete();
            }
        } catch (Exception ignored) {}
    }

    private LinearLayout.LayoutParams params(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(l, t, r, b); return p;
    }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    @Override protected void onDestroy() { super.onDestroy(); worker.shutdownNow(); }
}
