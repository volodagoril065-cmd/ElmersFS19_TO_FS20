
package com.fs19fs20.converter;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {

    private static final int PICK_ZIP = 100;
    private static final int SAVE_ZIP = 101;
    private static final int MAX_XML_BYTES = 2 * 1024 * 1024;
    private static final int MAX_XML_FILES = 1500;
    private static final int MAX_REPORT_ITEMS = 100;

    private LinearLayout content;
    private TextView fileText, statusText, resultText, progressText;
    private ProgressBar progressBar;

    private Uri selectedZip;
    private String selectedName = "";
    private String analysisReport = "Аналіз ще не виконаний.";

    private int foundFiles = 0;
    private int missingReferenceCount = 0;

    private final ArrayList<String> detectedFiles = new ArrayList<>();

    private final int BG = Color.rgb(12, 13, 15);
    private final int RED = Color.rgb(205, 12, 22);
    private final int WHITE = Color.WHITE;
    private final int GRAY = Color.rgb(190, 190, 190);

    private static class Ref {
        final String source;
        final String value;

        Ref(String source, String value) {
            this.source = source;
            this.value = value;
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        showHome();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), Color.rgb(90, 90, 90));
        return d;
    }

    private TextView makeText(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(4), dp(5), dp(4), dp(5));
        return t;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout horizontal() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private void startScreen() {
        LinearLayout root = vertical();
        root.setBackgroundColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        content = vertical();
        content.setPadding(dp(12), dp(10), dp(12), dp(18));

        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(root);
    }

    private Button makeButton(String title, Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextColor(WHITE);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(5), dp(5), dp(5), dp(5));

        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(255, 35, 42), Color.rgb(170, 0, 8)});

        d.setCornerRadius(dp(13));
        d.setStroke(dp(2), Color.rgb(100, 100, 100));

        b.setBackground(d);
        b.setOnClickListener(v -> action.run());

        return b;
    }

    private void addMenuRow(String left, Runnable leftAction,
                            String right, Runnable rightAction) {

        LinearLayout row = horizontal();

        Button a = makeButton(left, leftAction);
        Button b = makeButton(right, rightAction);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(0, dp(82), 1);

        p.setMargins(dp(3), dp(5), dp(5), dp(5));

        LinearLayout.LayoutParams q =
                new LinearLayout.LayoutParams(0, dp(82), 1);

        q.setMargins(dp(5), dp(5), dp(3), dp(5));

        row.addView(a, p);
        row.addView(b, q);

        content.addView(row);
    }

    private void showHome() {
        startScreen();

        LinearLayout header = horizontal();
        header.setPadding(dp(5), dp(5), dp(5), dp(5));
        header.setBackgroundColor(Color.rgb(18, 18, 18));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher);
        icon.setScaleType(ImageView.ScaleType.CENTER_CROP);

        header.addView(icon, new LinearLayout.LayoutParams(dp(76), dp(76)));

        LinearLayout titles = vertical();
        titles.setPadding(dp(10), 0, 0, 0);

        TextView appName = makeText("Elmers FS19 → FS20 Converter", 17, WHITE);
        appName.setTypeface(Typeface.DEFAULT_BOLD);

        titles.addView(appName);
        titles.addView(makeText("Vova Graf", 14, GRAY));

        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));

        TextView info = makeText("ⓘ", 28, WHITE);
        info.setGravity(Gravity.CENTER);
        info.setOnClickListener(v -> showAbout());

        header.addView(info, new LinearLayout.LayoutParams(dp(42), dp(55)));

        TextView settings = makeText("⚙", 28, WHITE);
        settings.setGravity(Gravity.CENTER);
        settings.setOnClickListener(v -> showSettings());

        header.addView(settings, new LinearLayout.LayoutParams(dp(42), dp(55)));

        content.addView(header);

        View line = new View(this);
        line.setBackgroundColor(RED);
        content.addView(line, new LinearLayout.LayoutParams(-1, dp(3)));

        ImageView banner = new ImageView(this);
        banner.setImageResource(R.drawable.hero_tractor);
        banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
        banner.setBackground(background(Color.BLACK, 8));

        LinearLayout.LayoutParams bp =
                new LinearLayout.LayoutParams(-1, dp(220));

        bp.setMargins(0, dp(5), 0, dp(8));
        content.addView(banner, bp);

        addMenuRow("⟳\nКОНВЕРТАЦІЯ МОДІВ", this::showConverter,
                "◈\nКАРТИ", this::showMaps);

        addMenuRow("🚜\nТЕХНІКА", this::showVehicles,
                "▦\nТЕКСТУРИ", this::showTextures);

        addMenuRow("▰\nМОЇ ФАЙЛИ", this::showFiles,
                "⚙\nНАЛАШТУВАННЯ", this::showSettings);

        View separator = new View(this);
        separator.setBackgroundColor(RED);

        LinearLayout.LayoutParams sp =
                new LinearLayout.LayoutParams(-1, dp(2));

        sp.setMargins(0, dp(10), 0, dp(8));
        content.addView(separator, sp);

        LinearLayout stats = horizontal();
        stats.setBackgroundColor(Color.rgb(25, 26, 27));
        stats.setPadding(dp(8), dp(12), dp(8), dp(12));

        stats.addView(makeText("✓ Файлів: " + foundFiles, 13, WHITE),
                new LinearLayout.LayoutParams(0, -2, 1));

        String missing = analysisReport.startsWith("Аналіз ще")
                ? "—" : String.valueOf(missingReferenceCount);

        stats.addView(makeText("⚠ Відсутніх посилань: " + missing, 13, WHITE),
                new LinearLayout.LayoutParams(0, -2, 1));

        content.addView(stats);

        TextView last = makeText(selectedName.isEmpty()
                ? "Останній аналіз: ще не виконаний"
                : "Останній файл: " + selectedName, 12, GRAY);

        last.setGravity(Gravity.CENTER);
        content.addView(last);

        TextView footer = makeText("ELMERS • VOVA GRAF", 13, WHITE);
        footer.setGravity(Gravity.CENTER);
        content.addView(footer);
    }

    private void backButton() {
        content.addView(makeButton("← ГОЛОВНЕ МЕНЮ", this::showHome));
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle("Elmers FS19 → FS20 Converter")
                .setMessage("Автор: Vova Graf\n\n" +
                        "Розширений аналіз ZIP-модів: структура, XML, I3D та посилання на файли.\n\n" +
                        "Статичний аналіз не гарантує сумісність із грою і не виконує повну автоматичну конвертацію.")
                .setPositiveButton("ЗАКРИТИ", null)
                .show();
    }

    private void showConverter() {
        startScreen();
        backButton();

        fileText = makeText("ZIP-файл не вибрано", 15, WHITE);
        content.addView(fileText);

        content.addView(makeButton("ВИБРАТИ ZIP-ФАЙЛ", this::pickZip));

        content.addView(makeButton(
                "ПОВНИЙ АНАЛІЗ ZIP + XML + I3D", this::analyzeZip));

        progressBar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);

        progressBar.setMax(100);

        content.addView(progressBar,
                new LinearLayout.LayoutParams(-1, dp(15)));

        progressText = makeText("Готовність: 0%", 13, GRAY);
        content.addView(progressText);

        statusText = makeText("Очікування файлу.", 14, WHITE);
        content.addView(statusText);

        resultText = makeText(analysisReport, 13, GRAY);
        content.addView(resultText);

        content.addView(makeButton(
                "ЗБЕРЕГТИ ZIP ЗІ ЗВІТОМ", this::saveZip));
    }

    private void pickZip() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        startActivityForResult(intent, PICK_ZIP);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        Uri uri = data.getData();
        if (uri == null) return;

        if (requestCode == PICK_ZIP) {
            selectedZip = uri;

            try {
                getContentResolver().takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) { }

            selectedName = uri.getLastPathSegment();
            if (selectedName == null) selectedName = "ZIP-файл";

            detectedFiles.clear();
            foundFiles = 0;
            missingReferenceCount = 0;
            analysisReport = "Аналіз ще не виконаний.";

            if (fileText != null) {
                fileText.setText("Вибрано: " + selectedName);
            }

            if (resultText != null) {
                resultText.setText(analysisReport);
            }

            Toast.makeText(this, "Файл вибрано",
                    Toast.LENGTH_SHORT).show();

        } else if (requestCode == SAVE_ZIP) {
            exportZip(uri);
        }
    }

    private void analyzeZip() {
        if (selectedZip == null) {
            Toast.makeText(this, "Спочатку вибери ZIP-файл",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (statusText == null || progressBar == null) return;

        statusText.setText("Повний аналіз ZIP, XML та I3D...");
        progressBar.setProgress(0);

        final Uri sourceUri = selectedZip;

        new Thread(() -> {
            int total = 0;
            int xml = 0;
            int i3d = 0;
            int lua = 0;
            int textures = 0;
            int parsed = 0;
            int xmlErrors = 0;
            int skipped = 0;

            boolean map = false;
            boolean vehicle = false;
            boolean modDesc = false;

            String descVersion = "";

            ArrayList<String> names = new ArrayList<>();
            ArrayList<String> problems = new ArrayList<>();
            ArrayList<Ref> refs = new ArrayList<>();

            Set<String> files = new HashSet<>();
            Set<String> duplicateNames = new LinkedHashSet<>();

            try {
                InputStream raw =
                        getContentResolver().openInputStream(sourceUri);

                if (raw == null) {
                    throw new Exception("Не вдалося відкрити ZIP");
                }

                ZipInputStream zip =
                        new ZipInputStream(new BufferedInputStream(raw));

                ZipEntry entry;
                byte[] buffer = new byte[8192];

                while ((entry = zip.getNextEntry()) != null) {
                    if (entry.isDirectory()) {
                        zip.closeEntry();
                        continue;
                    }

                    String name = entry.getName();
                    String lower = name.toLowerCase(Locale.ROOT);

                    total++;

                    if (name.startsWith("/") ||
                            name.contains("../") || name.equals("..")) {
                        addLimited(problems,
                                "Підозрілий шлях у ZIP: " + name);
                    }

                    if (!files.add(normalizePath(name).toLowerCase(Locale.ROOT))) {
                        addLimited(duplicateNames, name);
                    }

                    if (names.size() < 5000) {
                        names.add(name);
                    }

                    if (lower.equals("moddesc.xml") ||
                            lower.endsWith("/moddesc.xml")) {
                        modDesc = true;
                    }

                    if (lower.endsWith(".xml")) xml++;
                    if (lower.endsWith(".i3d")) i3d++;
                    if (lower.endsWith(".lua")) lua++;

                    if (lower.endsWith(".dds") ||
                            lower.endsWith(".png") ||
                            lower.endsWith(".jpg") ||
                            lower.endsWith(".jpeg") ||
                            lower.endsWith(".tga")) {
                        textures++;
                    }

                    if (lower.contains("map") ||
                            lower.contains("terrain") ||
                            lower.contains("farmland")) {
                        map = true;
                    }

                    if (lower.contains("vehicle") ||
                            lower.contains("tractor") ||
                            lower.contains("truck")) {
                        vehicle = true;
                    }

                    boolean parseCandidate =
                            lower.endsWith(".xml") || lower.endsWith(".i3d");

                    if (parseCandidate && parsed < MAX_XML_FILES) {
                        ByteArrayOutputStream bytes =
                                new ByteArrayOutputStream();

                        boolean tooLarge = false;
                        int n;

                        while ((n = zip.read(buffer)) != -1) {
                            if (!tooLarge) {
                                if (bytes.size() + n <= MAX_XML_BYTES) {
                                    bytes.write(buffer, 0, n);
                                } else {
                                    tooLarge = true;
                                }
                            }
                        }

                        parsed++;

                        if (tooLarge) {
                            skipped++;
                            addLimited(problems,
                                    "XML/I3D завеликий для перевірки: " + name);
                        } else {
                            try {
                                String foundVersion =
                                        parseXml(name, bytes.toByteArray(), refs);

                                if (!foundVersion.isEmpty()) {
                                    descVersion = foundVersion;
                                }

                            } catch (Exception e) {
                                xmlErrors++;
                                addLimited(problems,
                                        "Помилка XML/I3D у " + name +
                                                ": " + safeMessage(e));
                            }
                        }

                    } else {
                        while (zip.read(buffer) != -1) { }

                        if (parseCandidate) skipped++;
                    }

                    zip.closeEntry();

                    final int current = total;
                    final int checked = parsed;

                    runOnUiThread(() -> {
                        if (progressText != null) {
                            progressText.setText(
                                    "Файлів: " + current +
                                            " • XML/I3D: " + checked);
                        }
                    });
                }

                zip.close();

                ArrayList<String> missing = new ArrayList<>();
                Set<String> uniqueMissing = new LinkedHashSet<>();

                for (Ref ref : refs) {
                    String target = resolveReference(
                            ref.source, ref.value);

                    if (target.isEmpty()) continue;

                    if (!files.contains(target.toLowerCase(Locale.ROOT))) {
                        String direct =
                                normalizePath(ref.value).toLowerCase(Locale.ROOT);

                        if (!files.contains(direct)) {
                            String item = ref.source + " → " + ref.value;

                            if (uniqueMissing.add(item) &&
                                    missing.size() < MAX_REPORT_ITEMS) {
                                missing.add(item);
                            }
                        }
                    }
                }

                missingReferenceCount = uniqueMissing.size();

                StringBuilder report = new StringBuilder();

                report.append("ПОВНИЙ ЗВІТ АНАЛІЗУ ZIP\n\n");
                report.append("Файл: ").append(selectedName).append('\n');
                report.append("Усього файлів: ").append(total).append('\n');

                report.append("XML: ").append(xml)
                        .append(" • I3D: ").append(i3d)
                        .append(" • LUA: ").append(lua).append('\n');

                report.append("Текстури: ").append(textures).append("\n\n");

                report.append("СТРУКТУРА\n");

                report.append("modDesc.xml: ")
                        .append(modDesc ? "ЗНАЙДЕНО" : "НЕ ЗНАЙДЕНО")
                        .append('\n');

                report.append("Ознаки карти: ")
                        .append(map ? "виявлено" : "не виявлено")
                        .append('\n');

                report.append("Ознаки техніки: ")
                        .append(vehicle ? "виявлено" : "не виявлено")
                        .append('\n');

                if (!descVersion.isEmpty()) {
                    report.append("Версія/descVersion: ")
                            .append(descVersion).append('\n');
                }

                report.append("\nXML / I3D\n");

                report.append("Файлів, переданих парсеру: ")
                        .append(parsed).append('\n');

                report.append("Помилок розбору: ")
                        .append(xmlErrors).append('\n');

                report.append("Пропущено за лімітами: ")
                        .append(skipped).append('\n');

                report.append("Посилань на файли: ")
                        .append(refs.size()).append('\n');

                report.append("Відсутніх посилань: ")
                        .append(missingReferenceCount).append('\n');

                report.append("Дублікатів імен: ")
                        .append(duplicateNames.size()).append('\n');

                if (!missing.isEmpty()) {
                    report.append("\nВІДСУТНІ ФАЙЛИ\n");

                    for (String item : missing) {
                        report.append("• ").append(item).append('\n');
                    }
                }

                if (!duplicateNames.isEmpty()) {
                    report.append("\nДУБЛІКАТИ\n");

                    for (String item : duplicateNames) {
                        report.append("• ").append(item).append('\n');
                    }
                }

                if (!problems.isEmpty()) {
                    report.append("\nПОМИЛКИ ТА ПОПЕРЕДЖЕННЯ\n");

                    for (String item : problems) {
                        report.append("• ").append(item).append('\n');
                    }
                }

                report.append("\nВИСНОВОК\n");

                if (total == 0) {
                    report.append("Архів порожній.");
                } else if (!modDesc) {
                    report.append(
                            "modDesc.xml не знайдено. Перевір структуру архіву.");
                } else if (xmlErrors > 0 || missingReferenceCount > 0) {
                    report.append(
                            "Є проблеми, які потрібно перевірити та виправити.");
                } else {
                    report.append(
                            "ZIP та доступні XML/I3D перевірено без виявлених проблем.");
                }

                report.append("\n\nУВАГА: це статичний аналіз. ");
                report.append("Він не змінює мод і не гарантує сумісність з FS20.");

                final String finalReport = report.toString();

                detectedFiles.clear();
                detectedFiles.addAll(names);

                foundFiles = total;
                analysisReport = finalReport;

                runOnUiThread(() -> {
                    if (resultText != null) {
                        resultText.setText(finalReport);
                    }

                    if (statusText != null) {
                        statusText.setText("Повний аналіз завершено.");
                    }

                    if (progressBar != null) {
                        progressBar.setProgress(100);
                    }

                    if (progressText != null) {
                        progressText.setText("Готовність: 100%");
                    }
                });

            } catch (Exception e) {
                final String message =
                        "Помилка аналізу: " + safeMessage(e);

                runOnUiThread(() -> {
                    if (statusText != null) {
                        statusText.setText(message);
                    }

                    if (resultText != null) {
                        resultText.setText(
                                "Не вдалося завершити перевірку. " +
                                        "Переконайся, що ZIP читається.");
                    }

                    if (progressText != null) {
                        progressText.setText("Перевірку перервано.");
                    }
                });
            }
        }).start();
    }

    private String parseXml(String source, byte[] data,
                            ArrayList<Ref> refs) throws Exception {

        XmlPullParserFactory factory =
                XmlPullParserFactory.newInstance();

        factory.setNamespaceAware(true);

        XmlPullParser parser = factory.newPullParser();

        parser.setFeature(
                XmlPullParser.FEATURE_PROCESS_DOCDECL, false);

        parser.setInput(new ByteArrayInputStream(data), "UTF-8");

        String version = "";
        int event = parser.getEventType();

        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                for (int i = 0; i < parser.getAttributeCount(); i++) {
                    String attribute = parser.getAttributeName(i);
                    String value = parser.getAttributeValue(i);

                    if (attribute == null || value == null) continue;

                    String a = attribute.toLowerCase(Locale.ROOT);
                    String v = value.trim();

                    if (source.toLowerCase(Locale.ROOT).endsWith("moddesc.xml") &&
                            (a.equals("descversion") || a.equals("version")) &&
                            version.isEmpty()) {
                        version = v;
                    }

                    if (looksLikeReference(a, v) && refs.size() < 20000) {
                        refs.add(new Ref(source, v));
                    }
                }
            }

            event = parser.next();
        }

        return version;
    }

    private boolean looksLikeReference(String attribute, String value) {
        if (value.length() == 0 || value.length() > 500) return false;

        String v = value.toLowerCase(Locale.ROOT);

        if (v.startsWith("$data") ||
                v.startsWith("http:") ||
                v.startsWith("https:") ||
                v.startsWith("data:")) {
            return false;
        }

        String[] extensions = {
                ".dds", ".png", ".jpg", ".jpeg", ".tga",
                ".i3d", ".xml", ".lua", ".wav", ".ogg",
                ".shapes", ".grle", ".gdm", ".dem"
        };

        boolean extension = false;

        for (String ext : extensions) {
            if (v.endsWith(ext)) {
                extension = true;
                break;
            }
        }

        if (!extension) return false;

        return attribute.contains("file") ||
                attribute.contains("filename") ||
                attribute.contains("diffuse") ||
                attribute.contains("normal") ||
                attribute.contains("specular") ||
                attribute.contains("color") ||
                attribute.contains("texture") ||
                attribute.contains("shape") ||
                attribute.contains("model") ||
                attribute.contains("source") ||
                attribute.contains("path") ||
                attribute.contains("i3d");
    }

    private String resolveReference(String source, String reference) {
        String value = normalizePath(reference);

        if (value.isEmpty() || value.startsWith("$") ||
                value.startsWith("/")) {
            return "";
        }

        int slash = source.lastIndexOf('/');

        String base = slash >= 0
                ? source.substring(0, slash + 1) : "";

        return normalizePath(base + value).toLowerCase(Locale.ROOT);
    }

    private String normalizePath(String path) {
        if (path == null) return "";

        String p = path.replace('\\', '/').trim();
        ArrayList<String> parts = new ArrayList<>();

        for (String part : p.split("/")) {
            if (part.length() == 0 || part.equals(".")) continue;

            if (part.equals("..")) {
                if (!parts.isEmpty()) {
                    parts.remove(parts.size() - 1);
                }
            } else {
                parts.add(part);
            }
        }

        StringBuilder result = new StringBuilder();

        for (String part : parts) {
            if (result.length() > 0) result.append('/');
            result.append(part);
        }

        return result.toString();
    }

    private void addLimited(Collection<String> collection, String value) {
        if (collection.size() < MAX_REPORT_ITEMS) {
            collection.add(value);
        }
    }

    private String safeMessage(Exception e) {
        String message = e.getMessage();

        return message == null
                ? e.getClass().getSimpleName() : message;
    }

    private void saveZip() {
        if (selectedZip == null) {
            Toast.makeText(this, "Спочатку вибери ZIP-файл",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (analysisReport.startsWith("Аналіз ще")) {
            Toast.makeText(this, "Спочатку виконай аналіз",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");

        intent.putExtra(Intent.EXTRA_TITLE, "FS20_Analysis_Report.zip");

        startActivityForResult(intent, SAVE_ZIP);
    }

    private void exportZip(Uri destination) {
        if (statusText != null) {
            statusText.setText("Створення ZIP зі звітом...");
        }

        final Uri source = selectedZip;

        new Thread(() -> {
            try {
                InputStream raw =
                        getContentResolver().openInputStream(source);

                OutputStream target =
                        getContentResolver().openOutputStream(destination);

                if (raw == null || target == null) {
                    throw new Exception("Не вдалося відкрити файл");
                }

                ZipInputStream in =
                        new ZipInputStream(new BufferedInputStream(raw));

                ZipOutputStream out =
                        new ZipOutputStream(new BufferedOutputStream(target));

                ZipEntry entry;
                byte[] buffer = new byte[8192];
                int count;

                while ((entry = in.getNextEntry()) != null) {
                    String name = entry.getName();

                    if (!"FS20_MIGRATION_REPORT.txt".equals(name)) {
                        ZipEntry copy = new ZipEntry(name);

                        if (entry.getTime() > 0) {
                            copy.setTime(entry.getTime());
                        }

                        out.putNextEntry(copy);

                        while ((count = in.read(buffer)) != -1) {
                            out.write(buffer, 0, count);
                        }

                        out.closeEntry();

                    } else {
                        while (in.read(buffer) != -1) { }
                    }

                    in.closeEntry();
                }

                out.putNextEntry(
                        new ZipEntry("FS20_MIGRATION_REPORT.txt"));

                out.write(analysisReport.getBytes("UTF-8"));
                out.closeEntry();

                out.finish();
                out.close();
                in.close();

                runOnUiThread(() -> {
                    if (statusText != null) {
                        statusText.setText("ZIP зі звітом збережено.");
                    }

                    Toast.makeText(this, "Експорт завершено",
                            Toast.LENGTH_LONG).show();
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (statusText != null) {
                        statusText.setText(
                                "Помилка експорту: " + safeMessage(e));
                    }

                    Toast.makeText(this, "Не вдалося зберегти ZIP",
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void showMaps() {
        showFilteredFiles("Карти",
                new String[]{"map", "terrain", "farmland",
                        ".i3d", ".grle", ".dem"});
    }

    private void showVehicles() {
        showFilteredFiles("Техніка",
                new String[]{"vehicle", "tractor", "truck",
                        "motor", "wheels"});
    }

    private void showTextures() {
        showFilteredFiles("Текстури",
                new String[]{".dds", ".png", ".jpg",
                        ".jpeg", ".tga"});
    }

    private void showFilteredFiles(String title, String[] filters) {
        startScreen();
        backButton();

        content.addView(makeText(
                "ПОШУК: " + title.toUpperCase(Locale.ROOT),
                18, WHITE));

        content.addView(makeText(
                "Результати останнього аналізу ZIP.",
                13, GRAY));

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Пошук файлів...");
        search.setHintTextColor(GRAY);
        search.setTextColor(WHITE);
        search.setPadding(dp(10), dp(5), dp(10), dp(5));
        search.setBackground(background(Color.rgb(35, 35, 35), 8));

        content.addView(search);

        LinearLayout results = vertical();
        content.addView(results);

        Runnable update = () -> {
            results.removeAllViews();

            String query = search.getText().toString()
                    .toLowerCase(Locale.ROOT);

            int count = 0;

            for (String name : detectedFiles) {
                String lower = name.toLowerCase(Locale.ROOT);
                boolean matches = false;

                for (String filter : filters) {
                    if (lower.contains(filter)) matches = true;
                }

                if (matches && lower.contains(query)) {
                    results.addView(makeText("▸ " + name, 13, GRAY));
                    count++;
                }
            }

            if (count == 0) {
                results.addView(makeText(
                        detectedFiles.isEmpty()
                                ? "Спочатку вибери ZIP та виконай аналіз."
                                : "Файлів за цим запитом не знайдено.",
                        14, GRAY));
            } else {
                results.addView(makeText(
                        "Знайдено: " + count, 15, WHITE));
            }
        };

        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                update.run();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) { }
        });

        update.run();

        content.addView(makeButton(
                "ПЕРЕЙТИ ДО ВИБОРУ ZIP", this::showConverter));
    }

    private void showFiles() {
        startScreen();
        backButton();

        content.addView(makeText(
                "ОСТАННІЙ ВИБРАНИЙ ФАЙЛ", 17, WHITE));

        content.addView(makeText(
                selectedName.isEmpty()
                        ? "Файлів ще немає" : selectedName,
                14, GRAY));

        content.addView(makeButton(
                "ВІДКРИТИ АНАЛІЗ ZIP", this::showConverter));

        content.addView(makeText(
                "ЗВІТ ОСТАННЬОГО АНАЛІЗУ", 16, WHITE));

        content.addView(makeText(analysisReport, 13, GRAY));
    }

    private void showSettings() {
        startScreen();
        backButton();

        content.addView(makeText(
                "Elmers FS19 → FS20 Converter", 18, WHITE));

        content.addView(makeText(
                "Версія: 5.0 • Розширений аналіз", 14, GRAY));

        content.addView(makeText(
                "Автор: Vova Graf", 14, GRAY));

        content.addView(makeButton(
                "ПРО ПРОГРАМУ", this::showAbout));
    }
}
