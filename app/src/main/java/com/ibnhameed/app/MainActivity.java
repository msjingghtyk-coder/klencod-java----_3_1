package com.ibnhameed.app;
 
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private TextView tvEmail;
    private Button btnCopy, btnRefresh, btnNew;
    private ListView listMessages;

    private String currentEmail = "";
    private String authToken = "";

    private final ArrayList<String> messageTitles = new ArrayList<>();
    private final ArrayList<String> messageIds = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildUI());
        generateNewEmail();

        btnCopy.setOnClickListener(v -> {
            if (!currentEmail.isEmpty()) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("IbnHumaidMail", currentEmail);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "تم نسخ البريد: " + currentEmail, Toast.LENGTH_SHORT).show();
            }
        });

        btnRefresh.setOnClickListener(v -> {
            Toast.makeText(this, "جاري فحص الرسائل...", Toast.LENGTH_SHORT).show();
            fetchMessages();
        });

        btnNew.setOnClickListener(v -> generateNewEmail());

        listMessages.setOnItemClickListener((parent, view, position, id) -> {
            if (position < messageIds.size()) {
                readMessageContent(messageIds.get(position));
            }
        });
    }

    private LinearLayout buildUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("بريد ابن حميد المؤقت");
        tvTitle.setTextColor(Color.parseColor("#38BDF8"));
        tvTitle.setTextSize(24f);
        tvTitle.setGravity(Gravity.CENTER);
        tvTitle.setPadding(0, dp(8), 0, dp(16));
        root.addView(tvTitle);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#1E293B"));
        cardBg.setCornerRadius(dp(14));
        card.setBackground(cardBg);

        TextView tvLabel = new TextView(this);
        tvLabel.setText("بريدك المؤقت الحالي:");
        tvLabel.setTextColor(Color.parseColor("#94A3B8"));
        tvLabel.setTextSize(14f);
        card.addView(tvLabel);

        tvEmail = new TextView(this);
        tvEmail.setText("جاري إنشاء البريد...");
        tvEmail.setTextColor(Color.WHITE);
        tvEmail.setTextSize(17f);
        tvEmail.setGravity(Gravity.CENTER);
        tvEmail.setTextIsSelectable(true);
        tvEmail.setPadding(0, dp(10), 0, dp(16));
        card.addView(tvEmail);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setWeightSum(3f);

        btnCopy = createButton("نسخ", "#0284C7");
        btnRefresh = createButton("تحديث", "#10B981");
        btnNew = createButton("تغيير", "#F59E0B");

        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        p1.setMarginEnd(dp(4));
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        p2.setMarginStart(dp(4));
        p2.setMarginEnd(dp(4));
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        p3.setMarginStart(dp(4));

        btnRow.addView(btnCopy, p1);
        btnRow.addView(btnRefresh, p2);
        btnRow.addView(btnNew, p3);
        card.addView(btnRow);

        root.addView(card);

        TextView tvInbox = new TextView(this);
        tvInbox.setText("صندوق الوارد (اضغط على الرسالة لفتحها):");
        tvInbox.setTextColor(Color.parseColor("#E2E8F0"));
        tvInbox.setTextSize(15f);
        tvInbox.setPadding(0, dp(18), 0, dp(8));
        root.addView(tvInbox);

        listMessages = new ListView(this);
        GradientDrawable listBg = new GradientDrawable();
        listBg.setColor(Color.parseColor("#1E293B"));
        listBg.setCornerRadius(dp(12));
        listMessages.setBackground(listBg);
        listMessages.setPadding(dp(8), dp(8), dp(8), dp(8));

        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, messageTitles) {
            @Override
            public android.view.View getView(int position, android.view.View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(Color.WHITE);
                view.setTextSize(14f);
                return view;
            }
        };
        listMessages.setAdapter(adapter);

        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(listMessages, listParams);

        TextView tvFooter = new TextView(this);
        tvFooter.setText("ابن حميد");
        tvFooter.setTextColor(Color.parseColor("#64748B"));
        tvFooter.setTextSize(12f);
        tvFooter.setGravity(Gravity.CENTER);
        tvFooter.setPadding(0, dp(10), 0, dp(2));
        root.addView(tvFooter);

        return root;
    }

    private Button createButton(String text, String hexColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(hexColor));
        bg.setCornerRadius(dp(8));
        btn.setBackground(bg);
        return btn;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void generateNewEmail() {
        tvEmail.setText("جاري توليد بريد جديد...");
        messageTitles.clear();
        messageIds.clear();
        adapter.notifyDataSetChanged();

        executor.execute(() -> {
            try {
                String domainRes = sendRequest("https://api.mail.tm/domains", "GET", null, null);
                JSONObject domainJson = new JSONObject(domainRes);
                JSONArray members = domainJson.getJSONArray("hydra:member");
                String domain = members.getJSONObject(0).getString("domain");

                String randomUser = "ibnhumaid" + (1000 + new Random().nextInt(90000));
                String email = randomUser + "@" + domain;
                String password = "Pass@" + new Random().nextInt(999999);

                JSONObject accountBody = new JSONObject();
                accountBody.put("address", email);
                accountBody.put("password", password);
                sendRequest("https://api.mail.tm/accounts", "POST", accountBody.toString(), null);

                String tokenRes = sendRequest("https://api.mail.tm/token", "POST", accountBody.toString(), null);
                JSONObject tokenJson = new JSONObject(tokenRes);
                authToken = tokenJson.getString("token");
                currentEmail = email;

                mainHandler.post(() -> {
                    tvEmail.setText(currentEmail);
                    Toast.makeText(MainActivity.this, "تم إنشاء البريد بنجاح!", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception e) {
                mainHandler.post(() -> tvEmail.setText("خطأ في الاتصال بالإنترنت!"));
            }
        });
    }

    private void fetchMessages() {
        if (authToken.isEmpty()) return;

        executor.execute(() -> {
            try {
                String res = sendRequest("https://api.mail.tm/messages", "GET", null, authToken);
                JSONObject json = new JSONObject(res);
                JSONArray messages = json.getJSONArray("hydra:member");

                ArrayList<String> newTitles = new ArrayList<>();
                ArrayList<String> newIds = new ArrayList<>();

                for (int i = 0; i < messages.length(); i++) {
                    JSONObject msg = messages.getJSONObject(i);
                    String id = msg.getString("id");
                    String subject = msg.optString("subject", "بدون عنوان");
                    String from = msg.getJSONObject("from").optString("address", "مجهول");

                    newIds.add(id);
                    newTitles.add("📩 من: " + from + "\nالعنوان: " + subject);
                }

                mainHandler.post(() -> {
                    messageIds.clear();
                    messageTitles.clear();
                    messageIds.addAll(newIds);
                    messageTitles.addAll(newTitles);
                    adapter.notifyDataSetChanged();

                    if (newTitles.isEmpty()) {
                        Toast.makeText(MainActivity.this, "لا توجد رسائل جديدة بعد", Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (Exception e) {
                mainHandler.post(() -> Toast.makeText(MainActivity.this, "فشل تحديث الرسائل", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void readMessageContent(String messageId) {
        Toast.makeText(this, "جاري فتح الرسالة...", Toast.LENGTH_SHORT).show();
        executor.execute(() -> {
            try {
                String res = sendRequest("https://api.mail.tm/messages/" + messageId, "GET", null, authToken);
                JSONObject msg = new JSONObject(res);
                String subject = msg.optString("subject", "بدون عنوان");
                String text = msg.optString("text", "لا يوجد نص مقروء في هذه الرسالة.");

                mainHandler.post(() -> new AlertDialog.Builder(MainActivity.this)
                        .setTitle(subject)
                        .setMessage(text)
                        .setPositiveButton("إغلاق", null)
                        .show());
            } catch (Exception e) {
                mainHandler.post(() -> Toast.makeText(MainActivity.this, "تعذر فتح الرسالة", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private String sendRequest(String urlString, String method, String jsonBody, String token) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");

        if (token != null) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }

        if (jsonBody != null) {
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes("UTF-8"));
            }
        }

        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            response.append(line);
        }
        br.close();
        return response.toString();
    }
}