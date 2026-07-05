package com.kafrdrian.derby;

import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private final int BG = Color.rgb(5, 12, 27);
    private final int TOP = Color.rgb(6, 21, 41);
    private final int PANEL = Color.rgb(12, 28, 54);
    private final int PANEL_2 = Color.rgb(15, 42, 78);
    private final int GOLD = Color.rgb(246, 199, 75);
    private final int CYAN = Color.rgb(70, 195, 255);
    private final int RED = Color.rgb(235, 65, 74);
    private final String MAIN_PIN = "5135";
    private final String TEAM2_PIN = "2222";
    private final String FIREBASE_DB_URL = "https://dirbi-1961b-default-rtdb.europe-west1.firebasedatabase.app";

    private SharedPreferences sp;
    private LinearLayout root;
    private int role = 0; // 0 user, 1 main manager, 2 team2 manager

    private Team teamA = new Team("كفردريان", new String[]{"ابو الليث","حسونة","عبدالله","عبدالخالق","سلوم","جليبيب","ابو احمد","يوسف"}, "مصطفى عثمان", "3-3-1");
    private Team teamB = new Team("الفريق الثاني", new String[]{"الحارس","مدافع 1","مدافع 2","مدافع 3","وسط 1","محور","وسط 2","مهاجم"}, "بديل", "3-3-1");

    private String nextDate = "";
    private String nextTime = "";
    private String nextPlace = "";
    private String nextNote = "";
    private boolean hideA = false;
    private boolean hideB = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("derby_kafrdrian_v15", MODE_PRIVATE);
        loadLocal();
        pullFirebase(() -> showHome());
    }

    private void loadLocal() {
        loadTeam(teamA, "a");
        loadTeam(teamB, "b");
        nextDate = sp.getString("next_date", "");
        nextTime = sp.getString("next_time", "");
        nextPlace = sp.getString("next_place", "");
        nextNote = sp.getString("next_note", "");
        hideA = sp.getBoolean("hide_a", false);
        hideB = sp.getBoolean("hide_b", false);
    }

    private void loadTeam(Team t, String key) {
        t.name = sp.getString(key+"_name", t.name);
        t.formation = sp.getString(key+"_form", t.formation);
        t.substitute = sp.getString(key+"_sub", t.substitute);
        for (int i=0;i<8;i++) {
            t.players[i] = sp.getString(key+"_p"+i, t.players[i]);
            t.x[i] = sp.getFloat(key+"_x"+i, t.x[i]);
            t.y[i] = sp.getFloat(key+"_y"+i, t.y[i]);
        }
    }

    private void saveTeamLocal(Team t, String key) {
        SharedPreferences.Editor e = sp.edit();
        e.putString(key+"_name", t.name);
        e.putString(key+"_form", t.formation);
        e.putString(key+"_sub", t.substitute);
        for (int i=0;i<8;i++) {
            e.putString(key+"_p"+i, t.players[i]);
            e.putFloat(key+"_x"+i, t.x[i]);
            e.putFloat(key+"_y"+i, t.y[i]);
        }
        e.apply();
    }

    private void saveAllAndSync() {
        saveTeamLocal(teamA, "a");
        saveTeamLocal(teamB, "b");
        sp.edit()
                .putString("next_date", nextDate)
                .putString("next_time", nextTime)
                .putString("next_place", nextPlace)
                .putString("next_note", nextNote)
                .putBoolean("hide_a", hideA)
                .putBoolean("hide_b", hideB)
                .apply();
        pushFirebase();
    }

    private void base() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(8), dp(8), dp(8), dp(8));
        setContentView(root);
    }

    private TextView text(String s, int size, int color, int style) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT_BOLD, style);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(6), dp(5), dp(6), dp(5));
        return t;
    }

    private TextView label(String s) {
        TextView t = text(s, 14, GOLD, Typeface.BOLD);
        t.setGravity(Gravity.RIGHT);
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(13);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setPadding(dp(3), 0, dp(3), 0);
        b.setBackground(round(PANEL_2, dp(16), Color.rgb(45, 75, 120), 1));
        return b;
    }

    private EditText input(String s) {
        EditText e = new EditText(this);
        e.setText(s);
        e.setTextColor(Color.WHITE);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        e.setPadding(dp(12), 0, dp(12), 0);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        e.setBackground(round(Color.rgb(11, 25, 49), dp(14), Color.rgb(55, 88, 130), 1));
        return e;
    }

    private GradientDrawable round(int color, int radius, int strokeColor, int stroke) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(radius);
        if (stroke > 0) gd.setStroke(dp(stroke), strokeColor);
        return gd;
    }

    private void header(String active) {
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setPadding(dp(8), dp(8), dp(8), dp(8));
        top.setBackground(round(TOP, dp(24), Color.rgb(48, 82, 128), 1));

        top.addView(text("JDWAL DERBY", 12, CYAN, Typeface.BOLD));
        top.addView(text("ديربي كفردريان", 27, Color.WHITE, Typeface.BOLD));

        DerbyStats st = stats();
        LinearLayout score = new LinearLayout(this);
        score.setOrientation(LinearLayout.HORIZONTAL);
        score.setGravity(Gravity.CENTER);

        score.addView(teamHeaderCard(teamA.name, st.wA + " فوز"), new LinearLayout.LayoutParams(0, dp(92), 1));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER);
        mid.setBackground(round(Color.rgb(3, 10, 24), dp(18), GOLD, 1));
        mid.addView(text("VS", 26, GOLD, Typeface.BOLD));
        mid.addView(text(st.draw + " تعادل", 12, Color.LTGRAY, Typeface.BOLD));
        LinearLayout.LayoutParams midLp = new LinearLayout.LayoutParams(0, dp(92), .75f);
        midLp.setMargins(dp(6), 0, dp(6), 0);
        score.addView(mid, midLp);
        score.addView(teamHeaderCard(teamB.name, st.wB + " فوز"), new LinearLayout.LayoutParams(0, dp(92), 1));
        top.addView(score);
        root.addView(top, new LinearLayout.LayoutParams(-1, -2));

        String[] tabs;
        if (role == 1) tabs = new String[]{"الرئيسية","فريق1","فريق2","الموعد","النتيجة","السجل","إحصائيات","خروج"};
        else if (role == 2) tabs = new String[]{"الرئيسية","فريقي","الخصوصية","خروج"};
        else tabs = new String[]{"الرئيسية","جدول","ترتيب","إحصائيات","مدير"};

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(bar);

        for (String s: tabs) {
            Button b = button(s.equals(active) ? "● " + s : s);
            if (s.equals(active)) {
                b.setTextColor(Color.rgb(5,12,27));
                b.setBackground(round(GOLD, dp(16), Color.WHITE, 1));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(92), dp(48));
            lp.setMargins(dp(2), dp(6), dp(2), dp(6));
            bar.addView(b, lp);

            if (s.equals("الرئيسية")) b.setOnClickListener(v -> { if (role==1) showManagerHome(); else if (role==2) showTeam2Home(); else showHome(); });
            if (s.equals("جدول")) b.setOnClickListener(v -> showSchedule(false));
            if (s.equals("ترتيب")) b.setOnClickListener(v -> showStandings());
            if (s.equals("إحصائيات")) b.setOnClickListener(v -> showStatsPage());
            if (s.equals("مدير")) b.setOnClickListener(v -> showManagerGate());
            if (s.equals("فريق1")) b.setOnClickListener(v -> showTeamEditor(true));
            if (s.equals("فريق2") || s.equals("فريقي")) b.setOnClickListener(v -> showTeamEditor(false));
            if (s.equals("الخصوصية")) b.setOnClickListener(v -> showPrivacyTeam2());
            if (s.equals("الموعد")) b.setOnClickListener(v -> showNextEditor());
            if (s.equals("النتيجة")) b.setOnClickListener(v -> showAddResult());
            if (s.equals("السجل")) b.setOnClickListener(v -> showSchedule(true));
            if (s.equals("خروج")) b.setOnClickListener(v -> { role=0; showHome(); });
        }
        root.addView(hsv);
    }

    private LinearLayout teamHeaderCard(String name, String stat) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(4), dp(4), dp(4), dp(4));
        c.setBackground(round(PANEL, dp(18), Color.rgb(45, 75, 120), 1));
        c.addView(text(name, 14, Color.WHITE, Typeface.BOLD));
        c.addView(text(stat, 13, GOLD, Typeface.BOLD));
        return c;
    }

    private TextView section(String s) {
        TextView t = text(s, 17, Color.WHITE, Typeface.BOLD);
        t.setGravity(Gravity.RIGHT);
        t.setBackground(round(PANEL, dp(16), Color.rgb(45, 75, 120), 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(8), 0, dp(5));
        t.setLayoutParams(lp);
        return t;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(9), dp(9), dp(9), dp(9));
        c.setBackground(round(PANEL, dp(22), Color.rgb(45, 75, 120), 1));
        return c;
    }

    private void showHome() {
        role = 0;
        loadLocal();
        base();
        header("الرئيسية");

        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, 0, 0, dp(25));
        sv.addView(box);

        box.addView(nextMatchCard(false));
        box.addView(section("مباريات الديربي"));

        String history = sp.getString("history", "").trim();
        if (!history.isEmpty()) {
            String[] rows = history.split("\\n");
            int limit = Math.min(3, rows.length);
            for (int i=0;i<limit;i++) {
                Match m = parseMatch(rows[i]);
                if (m != null) box.addView(matchSummaryCard(m, false));
            }
        } else {
            box.addView(emptyCard("لا توجد مباريات مسجلة بعد"));
        }

        box.addView(section("ترتيب الديربي"));
        box.addView(standingsTable());

        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private LinearLayout nextMatchCard(boolean admin) {
        LinearLayout c = card();
        c.addView(text("NEXT MATCH", 12, CYAN, Typeface.BOLD));
        c.addView(text(teamA.name + "   VS   " + teamB.name, 22, Color.WHITE, Typeface.BOLD));
        String line = nextDate.trim().isEmpty() ? "لم يحدد بعد" : nextDate;
        if (!nextTime.trim().isEmpty()) line += "  •  " + nextTime;
        if (!nextPlace.trim().isEmpty()) line += "  •  " + nextPlace;
        c.addView(text(line, 15, Color.LTGRAY, Typeface.BOLD));
        if (!nextNote.trim().isEmpty()) c.addView(text(nextNote, 13, Color.LTGRAY, Typeface.BOLD));
        if (admin) {
            Button b = button("تعديل موعد المباراة القادمة");
            b.setOnClickListener(v -> showNextEditor());
            c.addView(b, new LinearLayout.LayoutParams(-1, dp(52)));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(8), 0, dp(8));
        c.setLayoutParams(lp);
        return c;
    }

    private LinearLayout emptyCard(String msg) {
        LinearLayout c = card();
        c.addView(text(msg, 16, Color.LTGRAY, Typeface.BOLD));
        return c;
    }

    private LinearLayout matchSummaryCard(Match m, boolean admin) {
        LinearLayout c = card();
        c.addView(text("MATCH", 12, CYAN, Typeface.BOLD));
        c.addView(text(m.date, 13, Color.LTGRAY, Typeface.BOLD));
        c.addView(text(m.a.name + "   " + m.ga + " - " + m.gb + "   " + m.b.name, 21, Color.WHITE, Typeface.BOLD));
        String winner = m.ga == m.gb ? "تعادل" : (m.ga > m.gb ? "فوز " + m.a.name : "فوز " + m.b.name);
        c.addView(text(winner, 14, GOLD, Typeface.BOLD));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(5), 0, dp(5));
        c.setLayoutParams(lp);
        return c;
    }

    private void showSchedule(boolean admin) {
        loadLocal();
        base();
        header(admin ? "السجل" : "جدول");

        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0,0,0,dp(25));
        sv.addView(box);

        box.addView(section("موعد المباراة القادمة"));
        box.addView(nextMatchCard(admin && role==1));

        box.addView(section("النتائج والخطط السابقة"));
        String history = sp.getString("history", "").trim();
        if (history.isEmpty()) {
            box.addView(emptyCard("لا توجد مباريات سابقة"));
        } else {
            String[] rows = history.split("\\n");
            for (String r: rows) {
                Match m = parseMatch(r);
                if (m != null) box.addView(fullMatchCard(m, admin));
            }
        }

        if (admin && role==1) {
            Button clear = button("مسح كل المباريات");
            clear.setOnClickListener(v -> {
                sp.edit().remove("history").apply();
                pushFirebase();
                showSchedule(true);
            });
            box.addView(clear, new LinearLayout.LayoutParams(-1, dp(58)));
        }

        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private LinearLayout fullMatchCard(Match m, boolean admin) {
        LinearLayout c = matchSummaryCard(m, admin);
        if (!admin && m.hideA) {
            c.addView(hiddenCard(m.a.name));
        } else {
            c.addView(section("خطة " + m.a.name + " | " + m.a.formation));
            TacticsView tv = new TacticsView(this);
            tv.setTeam(m.a);
            c.addView(tv, new LinearLayout.LayoutParams(-1, dp(520)));
        }

        if (!admin && m.hideB) {
            c.addView(hiddenCard(m.b.name));
        } else {
            c.addView(section("خطة " + m.b.name + " | " + m.b.formation));
            TacticsView tv2 = new TacticsView(this);
            tv2.setTeam(m.b);
            c.addView(tv2, new LinearLayout.LayoutParams(-1, dp(520)));
        }
        return c;
    }

    private LinearLayout hiddenCard(String team) {
        LinearLayout c = card();
        c.setBackground(round(Color.rgb(55, 20, 28), dp(18), RED, 1));
        c.addView(text(team, 19, Color.WHITE, Typeface.BOLD));
        c.addView(text("التشكيلة مخفية", 15, Color.LTGRAY, Typeface.BOLD));
        return c;
    }

    private void showStandings() {
        role = 0;
        loadLocal();
        base();
        header("ترتيب");
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        sv.addView(box);
        box.addView(section("ترتيب الديربي"));
        box.addView(standingsTable());
        box.addView(section("آخر النتائج"));
        String history = sp.getString("history", "").trim();
        if (history.isEmpty()) box.addView(emptyCard("لا توجد نتائج"));
        else {
            String[] rows = history.split("\\n");
            for (int i=0;i<Math.min(5, rows.length); i++) {
                Match m = parseMatch(rows[i]);
                if (m != null) box.addView(matchSummaryCard(m, false));
            }
        }
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private LinearLayout standingsTable() {
        DerbyStats s = stats();
        LinearLayout table = card();
        table.addView(tableRow("الفريق", "لعب", "فوز", "تعادل", "خسارة", "نقاط", true));
        int pA = s.wA*3 + s.draw;
        int pB = s.wB*3 + s.draw;
        table.addView(tableRow(teamA.name, ""+s.played, ""+s.wA, ""+s.draw, ""+s.wB, ""+pA, false));
        table.addView(tableRow(teamB.name, ""+s.played, ""+s.wB, ""+s.draw, ""+s.wA, ""+pB, false));
        table.addView(text("الأهداف: " + teamA.name + " " + s.gA + " / " + teamB.name + " " + s.gB, 14, Color.LTGRAY, Typeface.BOLD));
        return table;
    }

    private LinearLayout tableRow(String a, String b, String c, String d, String e, String f, boolean head) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(dp(3), dp(4), dp(3), dp(4));
        row.setBackground(round(head ? Color.rgb(18, 45, 82) : Color.rgb(9, 22, 44), dp(10), Color.rgb(35, 65, 105), 1));
        row.addView(text(a, 12, head?GOLD:Color.WHITE, Typeface.BOLD), new LinearLayout.LayoutParams(0, -2, 1.7f));
        row.addView(text(b, 12, Color.WHITE, Typeface.BOLD), new LinearLayout.LayoutParams(0, -2, .7f));
        row.addView(text(c, 12, Color.WHITE, Typeface.BOLD), new LinearLayout.LayoutParams(0, -2, .7f));
        row.addView(text(d, 12, Color.WHITE, Typeface.BOLD), new LinearLayout.LayoutParams(0, -2, .8f));
        row.addView(text(e, 12, Color.WHITE, Typeface.BOLD), new LinearLayout.LayoutParams(0, -2, .7f));
        row.addView(text(f, 12, head?GOLD:Color.WHITE, Typeface.BOLD), new LinearLayout.LayoutParams(0, -2, .8f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(3), 0, dp(3));
        row.setLayoutParams(lp);
        return row;
    }

    private void showStatsPage() {
        loadLocal();
        base();
        header("إحصائيات");
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        sv.addView(box);

        DerbyStats s = stats();
        box.addView(section("إحصائيات الديربي"));
        LinearLayout grid1 = new LinearLayout(this); grid1.setOrientation(LinearLayout.HORIZONTAL);
        grid1.addView(statCard("المباريات", ""+s.played), new LinearLayout.LayoutParams(0, dp(95), 1));
        grid1.addView(statCard("التعادل", ""+s.draw), new LinearLayout.LayoutParams(0, dp(95), 1));
        box.addView(grid1);

        LinearLayout grid2 = new LinearLayout(this); grid2.setOrientation(LinearLayout.HORIZONTAL);
        grid2.addView(statCard("أهداف " + teamA.name, ""+s.gA), new LinearLayout.LayoutParams(0, dp(95), 1));
        grid2.addView(statCard("أهداف " + teamB.name, ""+s.gB), new LinearLayout.LayoutParams(0, dp(95), 1));
        box.addView(grid2);

        LinearLayout grid3 = new LinearLayout(this); grid3.setOrientation(LinearLayout.HORIZONTAL);
        grid3.addView(statCard("فارق الأهداف", ""+(s.gA-s.gB)), new LinearLayout.LayoutParams(0, dp(95), 1));
        grid3.addView(statCard("معدل الأهداف", s.played==0 ? "0" : String.format(Locale.US, "%.1f", (s.gA+s.gB)/(double)s.played)), new LinearLayout.LayoutParams(0, dp(95), 1));
        box.addView(grid3);

        box.addView(section("الفورمة آخر 5 مباريات"));
        LinearLayout form = card();
        form.addView(text(teamA.name + ": " + formString(true), 18, Color.WHITE, Typeface.BOLD));
        form.addView(text(teamB.name + ": " + formString(false), 18, Color.WHITE, Typeface.BOLD));
        box.addView(form);

        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private LinearLayout statCard(String title, String value) {
        LinearLayout c = card();
        c.setGravity(Gravity.CENTER);
        c.addView(text(title, 13, CYAN, Typeface.BOLD));
        c.addView(text(value, 25, GOLD, Typeface.BOLD));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -1);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        c.setLayoutParams(lp);
        return c;
    }

    private String formString(boolean aTeam) {
        String history = sp.getString("history", "").trim();
        if (history.isEmpty()) return "-";
        String[] rows = history.split("\\n");
        String out = "";
        for (int i=0;i<rows.length && out.length()<9;i++) {
            Match m = parseMatch(rows[i]);
            if (m == null) continue;
            String r = "D";
            if (m.ga > m.gb) r = aTeam ? "W" : "L";
            else if (m.gb > m.ga) r = aTeam ? "L" : "W";
            out += (out.isEmpty() ? "" : "  ") + r;
        }
        return out.isEmpty() ? "-" : out;
    }

    private DerbyStats stats() {
        DerbyStats s = new DerbyStats();
        String history = sp.getString("history", "").trim();
        if (history.isEmpty()) return s;
        String[] rows = history.split("\\n");
        for (String r: rows) {
            Match m = parseMatch(r);
            if (m == null) continue;
            s.played++;
            s.gA += m.ga;
            s.gB += m.gb;
            if (m.ga > m.gb) s.wA++;
            else if (m.gb > m.ga) s.wB++;
            else s.draw++;
        }
        return s;
    }

    private void showManagerGate() {
        role = 0;
        base();
        root.addView(text("MANAGER PORTAL", 14, CYAN, Typeface.BOLD));
        root.addView(text("بوابة الإدارة", 30, Color.WHITE, Typeface.BOLD));

        LinearLayout c = card();
        Button m = button("مدير رئيسي");
        Button t = button("مدير الفريق الثاني");
        Button back = button("رجوع");
        m.setOnClickListener(v -> showPin(1));
        t.setOnClickListener(v -> showPin(2));
        back.setOnClickListener(v -> showHome());
        c.addView(m, new LinearLayout.LayoutParams(-1, dp(64)));
        c.addView(t, new LinearLayout.LayoutParams(-1, dp(64)));
        c.addView(back, new LinearLayout.LayoutParams(-1, dp(54)));
        root.addView(c);
    }

    private void showPin(int targetRole) {
        base();
        root.addView(text(targetRole==1 ? "دخول المدير الرئيسي" : "دخول مدير الفريق الثاني", 25, Color.WHITE, Typeface.BOLD));
        LinearLayout c = card();
        EditText pin = input("");
        pin.setHint("PIN");
        pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        Button enter = button("دخول");
        enter.setOnClickListener(v -> {
            String code = pin.getText().toString().trim();
            if (targetRole==1 && MAIN_PIN.equals(code)) { role=1; hideKeyboard(); showManagerHome(); }
            else if (targetRole==2 && TEAM2_PIN.equals(code)) { role=2; hideKeyboard(); showTeam2Home(); }
            else Toast.makeText(this, "الرمز غير صحيح", Toast.LENGTH_SHORT).show();
        });
        Button back = button("رجوع");
        back.setOnClickListener(v -> showManagerGate());
        c.addView(pin, new LinearLayout.LayoutParams(-1, dp(58)));
        c.addView(enter, new LinearLayout.LayoutParams(-1, dp(58)));
        c.addView(back, new LinearLayout.LayoutParams(-1, dp(54)));
        root.addView(c);
    }

    private void showManagerHome() {
        role = 1;
        loadLocal();
        base();
        header("الرئيسية");
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        sv.addView(box);
        box.addView(nextMatchCard(true));
        box.addView(section("ملخص الديربي"));
        box.addView(standingsTable());
        box.addView(section("الخطط الحالية"));
        addTeamPlan(box, teamA, hideA, true);
        addTeamPlan(box, teamB, hideB, true);
        root.addView(sv, new LinearLayout.LayoutParams(-1,0,1));
    }

    private void showTeam2Home() {
        role = 2;
        loadLocal();
        base();
        header("الرئيسية");
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        sv.addView(box);
        box.addView(section("فريقي"));
        addTeamPlan(box, teamB, hideB, true);
        root.addView(sv, new LinearLayout.LayoutParams(-1,0,1));
    }

    private void addTeamPlan(LinearLayout box, Team t, boolean hidden, boolean admin) {
        if (!admin && hidden) box.addView(hiddenCard(t.name));
        else {
            box.addView(section(t.name + " | " + t.formation + (hidden ? " | مخفية" : "")));
            TacticsView view = new TacticsView(this);
            view.setTeam(t);
            box.addView(view, new LinearLayout.LayoutParams(-1, dp(620)));
        }
    }

    private void showTeamEditor(boolean first) {
        if (role==2 && first) { Toast.makeText(this, "لا تملك صلاحية تعديل الفريق الأول", Toast.LENGTH_SHORT).show(); showTeam2Home(); return; }
        loadLocal();
        base();
        header(first ? "فريق1" : (role==2 ? "فريقي" : "فريق2"));
        Team t = first ? teamA : teamB;

        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); sv.addView(box);
        box.addView(section(first ? "تعديل الفريق الأول" : "تعديل الفريق الثاني"));

        box.addView(label("اسم الفريق"));
        EditText name = input(t.name); box.addView(name, new LinearLayout.LayoutParams(-1, dp(54)));

        box.addView(label("الخطة"));
        Spinner spn = new Spinner(this);
        String[] forms = {"3-3-1","3-2-2","2-3-2","1-3-3","خطة يدوية"};
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, forms);
        spn.setAdapter(ad);
        for (int i=0;i<forms.length;i++) if (forms[i].equals(t.formation)) spn.setSelection(i);
        box.addView(spn, new LinearLayout.LayoutParams(-1, dp(54)));

        EditText[] ps = new EditText[8];
        for (int i=0;i<8;i++) {
            box.addView(label(i==0 ? "الحارس" : "لاعب " + (i+1)));
            ps[i] = input(t.players[i]);
            box.addView(ps[i], new LinearLayout.LayoutParams(-1, dp(54)));
        }

        box.addView(label("البديل"));
        EditText sub = input(t.substitute); box.addView(sub, new LinearLayout.LayoutParams(-1, dp(54)));

        CheckBox hide = new CheckBox(this);
        hide.setText(first ? "إخفاء تشكيلة الفريق الأول عن المستخدمين" : "إخفاء تشكيلة الفريق الثاني عن المستخدمين");
        hide.setTextColor(Color.WHITE); hide.setTextSize(15); hide.setGravity(Gravity.RIGHT);
        hide.setChecked(first ? hideA : hideB);
        if (role==1 || !first) box.addView(hide, new LinearLayout.LayoutParams(-1, dp(58)));

        Button save = button("حفظ");
        save.setOnClickListener(v -> {
            t.name = clean(name.getText().toString(), first ? "الفريق الأول" : "الفريق الثاني");
            String newForm = spn.getSelectedItem().toString();
            boolean changed = !newForm.equals(t.formation);
            t.formation = newForm;
            for (int i=0;i<8;i++) t.players[i] = clean(ps[i].getText().toString(), "لاعب " + (i+1));
            t.substitute = clean(sub.getText().toString(), "بديل");
            if (changed && !"خطة يدوية".equals(t.formation)) applyFormation(t);
            if (role==1 || !first) {
                if (first) hideA = hide.isChecked(); else hideB = hide.isChecked();
            }
            saveAllAndSync();
            hideKeyboard();
            if (role==2) showTeam2Home(); else showManagerHome();
        });
        box.addView(save, new LinearLayout.LayoutParams(-1, dp(58)));

        Button manual = button("رسم الخطة بالسحب");
        manual.setOnClickListener(v -> {
            t.name = clean(name.getText().toString(), t.name);
            for (int i=0;i<8;i++) t.players[i] = clean(ps[i].getText().toString(), t.players[i]);
            t.substitute = clean(sub.getText().toString(), t.substitute);
            t.formation = "خطة يدوية";
            saveAllAndSync();
            showManualPlan(first);
        });
        box.addView(manual, new LinearLayout.LayoutParams(-1, dp(58)));

        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void showManualPlan(boolean first) {
        if (role==2 && first) { showTeam2Home(); return; }
        Team t = first ? teamA : teamB;
        base();
        header(first ? "فريق1" : (role==2 ? "فريقي" : "فريق2"));
        root.addView(text("اسحب اللاعبين داخل الملعب ثم اضغط حفظ", 15, Color.WHITE, Typeface.BOLD));
        ManualTacticsView editor = new ManualTacticsView(this);
        editor.setTeam(t);
        root.addView(editor, new LinearLayout.LayoutParams(-1, 0, 1));
        Button save = button("حفظ الخطة");
        save.setOnClickListener(v -> { t.formation = "خطة يدوية"; saveAllAndSync(); if (role==2) showTeam2Home(); else showManagerHome(); });
        root.addView(save, new LinearLayout.LayoutParams(-1, dp(58)));
    }

    private void showPrivacyTeam2() {
        role = 2;
        base();
        header("الخصوصية");
        LinearLayout c = card();
        c.addView(text("خصوصية الفريق الثاني", 21, Color.WHITE, Typeface.BOLD));
        CheckBox cb = new CheckBox(this);
        cb.setText("منع عرض تشكيلتي للمستخدمين");
        cb.setTextColor(Color.WHITE); cb.setTextSize(16); cb.setGravity(Gravity.RIGHT); cb.setChecked(hideB);
        c.addView(cb, new LinearLayout.LayoutParams(-1, dp(62)));
        Button save = button("حفظ");
        save.setOnClickListener(v -> { hideB = cb.isChecked(); saveAllAndSync(); showTeam2Home(); });
        c.addView(save, new LinearLayout.LayoutParams(-1, dp(58)));
        root.addView(c);
    }

    private void showNextEditor() {
        role = 1;
        loadLocal();
        base();
        header("الموعد");
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); sv.addView(box);
        box.addView(section("تحديد المباراة القادمة"));

        EditText date = input(nextDate.isEmpty()?new SimpleDateFormat("yyyy/MM/dd", Locale.US).format(new Date()):nextDate);
        EditText time = input(nextTime.isEmpty()?"20:00":nextTime);
        EditText place = input(nextPlace);
        EditText note = input(nextNote);

        box.addView(label("التاريخ")); box.addView(date, new LinearLayout.LayoutParams(-1, dp(54)));
        box.addView(label("الوقت")); box.addView(time, new LinearLayout.LayoutParams(-1, dp(54)));
        box.addView(label("الملعب")); box.addView(place, new LinearLayout.LayoutParams(-1, dp(54)));
        box.addView(label("ملاحظة")); box.addView(note, new LinearLayout.LayoutParams(-1, dp(54)));

        Button save = button("حفظ الموعد");
        save.setOnClickListener(v -> {
            nextDate = clean(date.getText().toString(), "");
            nextTime = clean(time.getText().toString(), "");
            nextPlace = clean(place.getText().toString(), "");
            nextNote = clean(note.getText().toString(), "");
            saveAllAndSync();
            hideKeyboard();
            showManagerHome();
        });
        box.addView(save, new LinearLayout.LayoutParams(-1, dp(58)));
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void showAddResult() {
        role = 1;
        loadLocal();
        base();
        header("النتيجة");
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); sv.addView(box);
        box.addView(section("تسجيل نتيجة"));
        box.addView(text(teamA.name + " VS " + teamB.name, 22, Color.WHITE, Typeface.BOLD));

        EditText date = input(new SimpleDateFormat("yyyy/MM/dd", Locale.US).format(new Date()));
        EditText ga = input("0"); ga.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText gb = input("0"); gb.setInputType(InputType.TYPE_CLASS_NUMBER);

        box.addView(label("التاريخ")); box.addView(date, new LinearLayout.LayoutParams(-1, dp(54)));
        box.addView(label("أهداف " + teamA.name)); box.addView(ga, new LinearLayout.LayoutParams(-1, dp(54)));
        box.addView(label("أهداف " + teamB.name)); box.addView(gb, new LinearLayout.LayoutParams(-1, dp(54)));

        Button save = button("حفظ النتيجة");
        save.setOnClickListener(v -> {
            int a = parse(ga.getText().toString());
            int b = parse(gb.getText().toString());
            String rec = serializeMatch(date.getText().toString(), a, b, teamA, teamB, hideA, hideB);
            String old = sp.getString("history", "");
            sp.edit().putString("history", rec + "\n" + old).apply();
            pushFirebase();
            hideKeyboard();
            showSchedule(true);
        });
        box.addView(save, new LinearLayout.LayoutParams(-1, dp(58)));
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void applyFormation(Team t) {
        float[][] f = TacticsView.getFormation(t.formation);
        for (int i=0;i<8;i++) { t.x[i]=f[i][0]; t.y[i]=f[i][1]; }
    }

    private String clean(String s, String fallback) {
        if (s == null) return fallback;
        s = s.trim();
        return s.isEmpty()?fallback:s;
    }

    private int parse(String s) {
        try { return Integer.parseInt(s.trim()); } catch(Exception e) { return 0; }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
            View v = getCurrentFocus();
            if (imm != null && v != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        } catch(Exception ignored) {}
    }

    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    private boolean firebaseEnabled() {
        return FIREBASE_DB_URL.startsWith("https://");
    }

    private String firebaseStateUrl() {
        String u = FIREBASE_DB_URL;
        while (u.endsWith("/")) u = u.substring(0, u.length()-1);
        return u + "/derby_kafrdrian/state.json";
    }

    private void pullFirebase(final Runnable after) {
        if (!firebaseEnabled()) { after.run(); return; }
        new Thread(() -> {
            try {
                String res = http("GET", firebaseStateUrl(), null);
                if (res != null && res.trim().length()>0 && !"null".equals(res.trim())) {
                    JSONObject o = new JSONObject(res);
                    applyState(o);
                    saveTeamLocal(teamA, "a");
                    saveTeamLocal(teamB, "b");
                    sp.edit()
                            .putString("next_date", nextDate)
                            .putString("next_time", nextTime)
                            .putString("next_place", nextPlace)
                            .putString("next_note", nextNote)
                            .putBoolean("hide_a", hideA)
                            .putBoolean("hide_b", hideB)
                            .putString("history", o.optString("history", sp.getString("history", "")))
                            .apply();
                }
            } catch(Exception ignored) {}
            runOnUiThread(after);
        }).start();
    }

    private void pushFirebase() {
        if (!firebaseEnabled()) return;
        new Thread(() -> {
            try { http("PUT", firebaseStateUrl(), buildState().toString()); } catch(Exception ignored) {}
        }).start();
    }

    private JSONObject buildState() throws Exception {
        JSONObject o = new JSONObject();
        o.put("teamA", teamJson(teamA));
        o.put("teamB", teamJson(teamB));
        o.put("nextDate", nextDate);
        o.put("nextTime", nextTime);
        o.put("nextPlace", nextPlace);
        o.put("nextNote", nextNote);
        o.put("hideA", hideA);
        o.put("hideB", hideB);
        o.put("history", sp.getString("history", ""));
        o.put("updatedAt", System.currentTimeMillis());
        return o;
    }

    private JSONObject teamJson(Team t) throws Exception {
        JSONObject o = new JSONObject();
        o.put("name", t.name);
        o.put("formation", t.formation);
        o.put("substitute", t.substitute);
        JSONArray ps = new JSONArray(), xs = new JSONArray(), ys = new JSONArray();
        for (int i=0;i<8;i++) { ps.put(t.players[i]); xs.put((double)t.x[i]); ys.put((double)t.y[i]); }
        o.put("players", ps); o.put("x", xs); o.put("y", ys);
        return o;
    }

    private void applyState(JSONObject o) throws Exception {
        if (o.has("teamA")) applyTeam(teamA, o.getJSONObject("teamA"));
        if (o.has("teamB")) applyTeam(teamB, o.getJSONObject("teamB"));
        nextDate = o.optString("nextDate", nextDate);
        nextTime = o.optString("nextTime", nextTime);
        nextPlace = o.optString("nextPlace", nextPlace);
        nextNote = o.optString("nextNote", nextNote);
        hideA = o.optBoolean("hideA", o.optBoolean("hideTeamAForUsers", hideA));
        hideB = o.optBoolean("hideB", o.optBoolean("hideTeamBForUsers", hideB));
    }

    private void applyTeam(Team t, JSONObject o) {
        t.name = o.optString("name", t.name);
        t.formation = o.optString("formation", t.formation);
        t.substitute = o.optString("substitute", t.substitute);
        JSONArray ps = o.optJSONArray("players"), xs = o.optJSONArray("x"), ys = o.optJSONArray("y");
        for (int i=0;i<8;i++) {
            if (ps != null && i < ps.length()) t.players[i] = ps.optString(i, t.players[i]);
            if (xs != null && i < xs.length()) t.x[i] = (float)xs.optDouble(i, t.x[i]);
            if (ys != null && i < ys.length()) t.y[i] = (float)ys.optDouble(i, t.y[i]);
        }
    }

    private String http(String method, String urlText, String body) throws Exception {
        HttpURLConnection c = (HttpURLConnection)new URL(urlText).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(9000);
        c.setReadTimeout(9000);
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        if (body != null) {
            c.setDoOutput(true);
            OutputStream os = c.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();
        }
        BufferedReader br = new BufferedReader(new InputStreamReader(c.getResponseCode() >= 400 ? c.getErrorStream() : c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        c.disconnect();
        return sb.toString();
    }

    private String serializeMatch(String date, int ga, int gb, Team a, Team b, boolean ha, boolean hb) {
        return safe(date)+"§"+ga+"§"+gb+"§"+serializeTeam(a)+"§"+serializeTeam(b)+"§"+ha+"§"+hb;
    }

    private String serializeTeam(Team t) {
        return safe(t.name)+"¤"+safe(t.formation)+"¤"+safe(t.substitute)+"¤"+join(t.players)+"¤"+joinFloats(t.x)+"¤"+joinFloats(t.y);
    }

    private Match parseMatch(String row) {
        try {
            String[] p = row.split("§");
            if (p.length < 5) return null;
            Match m = new Match();
            m.date = p[0];
            m.ga = Integer.parseInt(p[1]);
            m.gb = Integer.parseInt(p[2]);
            m.a = parseTeam(p[3]);
            m.b = parseTeam(p[4]);
            if (p.length > 6) { m.hideA = "true".equals(p[5]); m.hideB = "true".equals(p[6]); }
            else if (p.length > 5) { m.hideB = "true".equals(p[5]); }
            return m;
        } catch(Exception e) { return null; }
    }

    private Team parseTeam(String s) {
        String[] p = s.split("¤");
        String[] players = new String[]{"1","2","3","4","5","6","7","8"};
        if (p.length > 3) {
            String[] got = p[3].split("~");
            for (int i=0;i<Math.min(8, got.length);i++) players[i]=got[i];
        }
        Team t = new Team(p.length>0?p[0]:"فريق", players, p.length>2?p[2]:"بديل", p.length>1?p[1]:"3-3-1");
        if (p.length > 5) {
            float[] xs = parseFloats(p[4]), ys = parseFloats(p[5]);
            for (int i=0;i<8;i++) { t.x[i]=xs[i]; t.y[i]=ys[i]; }
        }
        return t;
    }

    private String safe(String s) {
        if (s == null) return "";
        return s.replace("§"," ").replace("¤"," ").replace("~"," ").replace("\n"," ");
    }

    private String join(String[] a) {
        String out = "";
        for (int i=0;i<a.length;i++) out += (i==0?"":"~") + safe(a[i]);
        return out;
    }

    private String joinFloats(float[] a) {
        String out = "";
        for (int i=0;i<a.length;i++) out += (i==0?"":",") + a[i];
        return out;
    }

    private float[] parseFloats(String s) {
        float[] out = new float[8];
        String[] p = s.split(",");
        for (int i=0;i<8;i++) {
            try { out[i] = Float.parseFloat(p[i]); }
            catch(Exception e) { out[i] = TacticsView.getFormation("3-3-1")[i][0]; }
        }
        return out;
    }

    static class DerbyStats {
        int played, wA, wB, draw, gA, gB;
    }

    static class Match {
        String date;
        int ga, gb;
        Team a, b;
        boolean hideA, hideB;
    }

    static class Team {
        String name, substitute, formation;
        String[] players;
        float[] x = new float[8];
        float[] y = new float[8];

        Team(String name, String[] players, String substitute, String formation) {
            this.name = name;
            this.players = players;
            this.substitute = substitute;
            this.formation = formation;
            float[][] f = TacticsView.getFormation(formation);
            for (int i=0;i<8;i++) { x[i]=f[i][0]; y[i]=f[i][1]; }
        }
    }

    public static class ManualTacticsView extends TacticsView {
        int active = -1;
        public ManualTacticsView(Context c) { super(c); }

        @Override
        public boolean onTouchEvent(android.view.MotionEvent e) {
            if (team == null || pitch == null) return true;
            if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) { active = nearest(e.getX(), e.getY()); return true; }
            if (e.getAction() == android.view.MotionEvent.ACTION_MOVE && active >= 0) {
                float nx = (e.getX() - pitch.left) / pitch.width();
                float ny = (e.getY() - pitch.top) / pitch.height();
                team.x[active] = Math.max(.06f, Math.min(.94f, nx));
                team.y[active] = Math.max(.06f, Math.min(.94f, ny));
                invalidate();
                return true;
            }
            if (e.getAction() == android.view.MotionEvent.ACTION_UP || e.getAction() == android.view.MotionEvent.ACTION_CANCEL) { active = -1; return true; }
            return true;
        }

        private int nearest(float x, float y) {
            int best=0; double bd=999999;
            for (int i=0;i<8;i++) {
                float px = pitch.left + pitch.width()*team.x[i];
                float py = pitch.top + pitch.height()*team.y[i];
                double d = Math.hypot(x-px, y-py);
                if (d < bd) { bd=d; best=i; }
            }
            return best;
        }
    }

    public static class TacticsView extends View {
        protected Team team;
        protected RectF pitch;
        protected Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        public TacticsView(Context c) {
            super(c);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        public void setTeam(Team t) { team = t; }

        @Override
        protected void onDraw(Canvas c) {
            if (team == null) return;
            int w=getWidth(), h=getHeight();
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.rgb(5,12,27));
            c.drawRect(0,0,w,h,p);

            pitch = new RectF(w*.07f, h*.08f, w*.93f, h*.94f);
            drawPitch(c, pitch);

            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(h*.035f);
            p.setColor(Color.WHITE);
            c.drawText(team.name, w/2f, h*.055f, p);

            float[][] pos = positions(pitch, team);
            for (int i=0;i<8;i++) drawPlayer(c, pos[i][0], pos[i][1], i+1, team.players[i]);

            RectF sub = new RectF(w*.18f, h*.87f, w*.82f, h*.925f);
            p.setColor(Color.rgb(11,25,49));
            p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(sub, 14, 14, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(Color.rgb(246,199,75));
            p.setStrokeWidth(2);
            c.drawRoundRect(sub, 14, 14, p);
            p.setStyle(Paint.Style.FILL);
            p.setTextSize(h*.023f);
            p.setColor(Color.WHITE);
            c.drawText("البديل: " + team.substitute, sub.centerX(), sub.centerY()+8, p);
        }

        private void drawPitch(Canvas c, RectF r) {
            RectF outer = new RectF(r.left-28, r.top-28, r.right+28, r.bottom+18);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.rgb(9,15,31));
            c.drawRoundRect(outer, 18, 18, p);
            p.setColor(Color.rgb(246,199,75));
            c.drawRoundRect(new RectF(r.left-8,r.top-8,r.right+8,r.bottom+8), 8, 8, p);

            int cols=12, rows=12;
            for(int i=0;i<cols;i++) {
                p.setColor(i%2==0?Color.rgb(22,126,54):Color.rgb(14,98,44));
                c.drawRect(r.left+i*r.width()/cols, r.top, r.left+(i+1)*r.width()/cols, r.bottom,p);
            }
            for(int i=0;i<cols;i++){
                for(int j=0;j<rows;j++){
                    p.setColor((i+j)%2==0?Color.argb(20,220,255,220):Color.argb(20,0,40,0));
                    c.drawRect(r.left+i*r.width()/cols, r.top+j*r.height()/rows, r.left+(i+1)*r.width()/cols, r.top+(j+1)*r.height()/rows,p);
                }
            }

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(3, r.width()*.004f));
            p.setColor(Color.WHITE);
            c.drawRect(r,p);
            c.drawLine(r.left,r.centerY(),r.right,r.centerY(),p);
            c.drawCircle(r.centerX(),r.centerY(),r.width()*.12f,p);
            float boxW=r.width()*.36f, boxH=r.height()*.12f;
            c.drawRect(r.centerX()-boxW/2,r.top,r.centerX()+boxW/2,r.top+boxH,p);
            c.drawRect(r.centerX()-boxW/2,r.bottom-boxH,r.centerX()+boxW/2,r.bottom,p);
            p.setStyle(Paint.Style.FILL);
        }

        private float[][] positions(RectF r, Team t) {
            float[][] out = new float[8][2];
            float[][] f = "خطة يدوية".equals(t.formation) ? null : getFormation(t.formation);
            for (int i=0;i<8;i++) {
                float x = f == null ? t.x[i] : f[i][0];
                float y = f == null ? t.y[i] : f[i][1];
                out[i][0] = r.left + r.width()*x;
                out[i][1] = r.top + r.height()*y;
            }
            return out;
        }

        public static float[][] getFormation(String formation) {
            if ("3-2-2".equals(formation)) return new float[][]{{.50f,.91f},{.22f,.74f},{.50f,.74f},{.78f,.74f},{.35f,.54f},{.65f,.54f},{.38f,.30f},{.62f,.30f}};
            if ("2-3-2".equals(formation)) return new float[][]{{.50f,.91f},{.32f,.74f},{.68f,.74f},{.26f,.55f},{.50f,.55f},{.74f,.55f},{.38f,.30f},{.62f,.30f}};
            if ("1-3-3".equals(formation)) return new float[][]{{.50f,.91f},{.50f,.74f},{.25f,.54f},{.50f,.54f},{.75f,.54f},{.27f,.30f},{.50f,.30f},{.73f,.30f}};
            return new float[][]{{.50f,.91f},{.22f,.74f},{.50f,.74f},{.78f,.74f},{.30f,.50f},{.50f,.58f},{.70f,.50f},{.50f,.28f}};
        }

        private void drawPlayer(Canvas c, float x, float y, int n, String name) {
            float rad = 23;
            p.setShader(new RadialGradient(x-rad/3,y-rad/3,rad*1.5f,Color.rgb(70,195,255),Color.rgb(12,48,128),Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x,y,rad,p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3);
            p.setColor(Color.WHITE);
            c.drawCircle(x,y,rad,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(20);
            c.drawText(String.valueOf(n),x,y+7,p);

            RectF card = new RectF(x-58,y+28,x+58,y+59);
            p.setColor(Color.rgb(10,18,34));
            c.drawRoundRect(card,8,8,p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(Color.rgb(246,199,75));
            p.setStrokeWidth(2);
            c.drawRoundRect(card,8,8,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextSize(15);
            c.drawText(name,x,y+50,p);
        }
    }
}
