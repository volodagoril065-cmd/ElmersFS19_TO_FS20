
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

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {

    private static final int PICK_ZIP = 100;
    private static final int SAVE_ZIP = 101;

    private LinearLayout content;
    private TextView fileText, statusText, resultText, progressText;
    private ProgressBar progressBar;

    private Uri selectedZip;
    private String selectedName = "";
    private String analysisReport = "Аналіз ще не виконаний.";

    private int foundFiles = 0;
    private final ArrayList<String> detectedFiles = new ArrayList<>();

    private final int BG = Color.rgb(12, 13, 15);
    private final int RED = Color.rgb(205, 12, 22);
    private final int WHITE = Color.WHITE;
    private final int GRAY = Color.rgb(190, 190, 190);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showHome();
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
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

    private void startScreen(String title) {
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
                new int[]{
                        Color.rgb(255, 35, 42),
                        Color.rgb(170, 0, 8)
                });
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
        startScreen("Головне меню");

        LinearLayout header = horizontal();
        header.setPadding(dp(5), dp(5), dp(5), dp(5));
        header.setBackgroundColor(Color.rgb(18, 18, 18));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher);
        icon.setScaleType(ImageView.ScaleType.CENTER_CROP);

        header.addView(icon,
                new LinearLayout.LayoutParams(dp(76), dp(76)));

        LinearLayout titles = vertical();
        titles.setPadding(dp(10), 0, 0, 0);

        TextView appName = makeText(
                "Elmers FS19 → FS20 Converter", 17, WHITE);
        appName.setTypeface(Typeface.DEFAULT_BOLD);

        titles.addView(appName);
        titles.addView(makeText("Vova Graf", 14, GRAY));

        header.addView(titles,
                new LinearLayout.LayoutParams(0, -2, 1));

        TextView info = makeText("ⓘ", 28, WHITE);
        info.setGravity(Gravity.CENTER);
        info.setOnClickListener(v -> showAbout());
        header.addView(info,
                new LinearLayout.LayoutParams(dp(42), dp(55)));

        TextView settings = makeText("⚙", 28, WHITE);
        settings.setGravity(Gravity.CENTER);
        settings.setOnClickListener(v -> showSettings());
        header.addView(settings,
                new LinearLayout.LayoutParams(dp(42), dp(55)));

        content.addView(header);

        View line = new View(this);
        line.setBackgroundColor(RED);
        content.addView(line,
                new LinearLayout.LayoutParams(-1, dp(3)));

        ImageView banner = new ImageView(this);
        banner.setImageResource(R.drawable.hero_tractor);
        banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
        banner.setBackground(background(Color.BLACK, 8));

        LinearLayout.LayoutParams bp =
                new LinearLayout.LayoutParams(-1, dp(220));
        bp.setMargins(0, dp(5), 0, dp(8));
        content.addView(banner, bp);

        addMenuRow("⟳\nКОНВЕРТАЦІЯ МОДІВ",
                () -> showConverter(),
                "◈\nКАРТИ",
                () -> showMaps());

        addMenuRow("🚜\nТЕХНІКА",
                () -> showVehicles(),
                "▦\nТЕКСТУРИ",
                () -> showTextures());

        addMenuRow("▰\nМОЇ ФАЙЛИ",
                () -> showFiles(),
                "⚙\nНАЛАШТУВАННЯ",
                () -> showSettings());

        View separator = new View(this);
        separator.setBackgroundColor(RED);
        LinearLayout.LayoutParams sp =
                new LinearLayout.LayoutParams(-1, dp(2));
        sp.setMargins(0, dp(10), 0, dp(8));
        content.addView(separator, sp);

        LinearLayout stats = horizontal();
        stats.setBackgroundColor(Color.rgb(25, 26, 27));
        stats.setPadding(dp(8), dp(12), dp(8), dp(12));

        TextView found = makeText(
                "✓ Знайдено: " + foundFiles, 13, WHITE);
        TextView missing = makeText(
                "ℹ Не перевірено: —", 13, WHITE);

        stats.addView(found,
                new LinearLayout.LayoutParams(0, -2, 1));
        stats.addView(missing,
                new LinearLayout.LayoutParams(0, -2, 1));

        content.addView(stats);

        TextView last = makeText(
                selectedName.isEmpty()
                        ? "Останній аналіз: ще не виконаний"
                        : "Останній файл: " + selectedName,
                12, GRAY);
        last.setGravity(Gravity.CENTER);
        content.addView(last);

        TextView footer = makeText(
                "ELMERS • VOVA GRAF", 13, WHITE);
        footer.setGravity(Gravity.CENTER);
        content.addView(footer);
    }

    private void backButton() {
        content.addView(makeButton(
                "← ГОЛОВНЕ МЕНЮ", () -> showHome()));
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle("Elmers FS19 → FS20 Converter")
                .setMessage("Автор: Vova Graf\n\n" +
                        "Програма для аналізу файлів Farming Simulator.")
                .setPositiveButton("ЗАКРИТИ", null)
                .show();
    }

    private void showConverter() {
        startScreen("Конвертація модів");
        backButton();

        fileText = makeText("ZIP-файл не вибрано", 15, WHITE);
        content.addView(fileText);

        content.addView(makeButton(
                "ВИБРАТИ ZIP-ФАЙЛ", () -> pickZip()));

        content.addView(makeButton(
                "АНАЛІЗУВАТИ ФАЙЛ", () -> analyzeZip()));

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
                "ЗБЕРЕГТИ ZIP ЗІ ЗВІТОМ", () -> saveZip()));
    }

    private void pickZip() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        startActivityForResult(intent, PICK_ZIP);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        Uri uri = data.getData();
        if (uri == null) return;

        if (requestCode == PICK_ZIP) {
            selectedZip = uri;

            try {
                getContentResolver().takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {}

            selectedName = uri.getLastPathSegment();
            if (selectedName == null) selectedName = "ZIP-файл";

            detectedFiles.clear();
            foundFiles = 0;
            analysisReport = "Аналіз ще не виконаний.";

            if (fileText != null) {
                fileText.setText("Вибрано: " + selectedName);
            }

            if (resultText != null) {
                resultText.setText(analysisReport);
            }

            Toast.makeText(this, "Файл вибрано",
                    Toast.LENGTH_SHORT).show();
        }

        if (requestCode == SAVE_ZIP) {
            exportZip(uri);
        }
    }

    private void analyzeZip() {
        if (selectedZip == null) {
            Toast.makeText(this,
                    "Спочатку вибери ZIP-файл",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (statusText == null || progressBar == null) return;

        statusText.setText("Перевірка ZIP-файлу...");
        progressBar.setProgress(0);

        new Thread(() -> {
            int total = 0;
            int xml = 0;
            int i3d = 0;
            int lua = 0;
            int textures = 0;

            boolean map = false;
            boolean vehicle = false;
            boolean modDesc = false;

            ArrayList<String> names = new ArrayList<>();

            try {
                InputStream input =
                        getContentResolver().openInputStream(selectedZip);

                if (input == null) {
                    throw new Exception("Не вдалося відкрити файл");
                }

                ZipInputStream zip = new ZipInputStream(
                        new BufferedInputStream(input));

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

                    if (lower.endsWith("/moddesc.xml") ||
                            lower.equals("moddesc.xml")) {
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

                    if (names.size() < 300) {
                        names.add(name);
                    }

                    // Читаємо вміст запису, щоб перевірити архів.
                    while (zip.read(buffer) != -1) {
                        // Перевірка читання та цілісності запису.
                    }

                    zip.closeEntry();

                    final int current = total;
                    runOnUiThread(() -> {
                        if (progressText != null) {
                            progressText.setText(
                                    "Перевірено файлів: " + current);
                        }
                    });
                }

                zip.close();

                final StringBuilder report = new StringBuilder();

                report.append("РЕЗУЛЬТАТИ АНАЛІЗУ ZIP\n\n");
                report.append("Файл: ").append(selectedName).append("\n");
                report.append("Усього файлів: ").append(total).append("\n\n");

                report.append("XML: ").append(xml).append("\n");
                report.append("I3D: ").append(i3d).append("\n");
                report.append("LUA: ").append(lua).append("\n");
                report.append("Текстури: ").append(textures).append("\n\n");

                report.append("modDesc.xml: ")
                        .append(modDesc ? "Знайдено" : "Не знайдено")
                        .append("\n");

                report.append("Ознаки карти: ")
                        .append(map ? "Виявлено" : "Не виявлено")
                        .append("\n");

                report.append("Ознаки техніки: ")
                        .append(vehicle ? "Виявлено" : "Не виявлено")
                        .append("\n\n");

                if (total == 0) {
                    report.append("Архів не містить файлів.");
                } else if (!modDesc) {
                    report.append("Перевір структуру: modDesc.xml не знайдено.");
                } else {
                    report.append("Перевірку структури ZIP завершено.");
                }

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
                        statusText.setText("Перевірку завершено.");
                    }

                    if (progressBar != null) {
                        progressBar.setProgress(100);
                    }

                    if (progressText != null) {
                        progressText.setText("Готовність: 100%");
                    }
                });

            } catch (Exception ex) {
                runOnUiThread(() -> {
                    if (statusText != null) {
                        statusText.setText(
                                "Помилка: ZIP пошкоджений або не читається.");
                    }

                    if (resultText != null) {
                        resultText.setText(
                                "Не вдалося завершити перевірку архіву.");
                    }

                    if (progressText != null) {
                        progressText.setText("Перевірку перервано.");
                    }
                });
            }
        }).start();
    }

    private void saveZip() {
        if (selectedZip == null) {
            Toast.makeText(this,
                    "Спочатку вибери ZIP-файл",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, "FS20_Analysis.zip");
        startActivityForResult(intent, SAVE_ZIP);
    }

    private void exportZip(Uri destination) {
        if (statusText != null) {
            statusText.setText("Створення ZIP...");
        }

        new Thread(() -> {
            try {
                InputStream input =
                        getContentResolver().openInputStream(selectedZip);

                if (input == null) {
                    throw new Exception("Не вдалося відкрити ZIP");
                }

                ZipInputStream zip = new ZipInputStream(
                        new BufferedInputStream(input));

                OutputStream output =
                        getContentResolver().openOutputStream(destination);

                if (output == null) {
                    throw new Exception("Не вдалося створити файл");
                }

                ZipOutputStream out = new ZipOutputStream(
                        new BufferedOutputStream(output));

                ZipEntry entry;
                byte[] buffer = new byte[8192];
                int count;

                while ((entry = zip.getNextEntry()) != null) {
                    String name = entry.getName();

                    if (!name.equals("FS20_MIGRATION_REPORT.txt")) {
                        out.putNextEntry(new ZipEntry(name));

                        while ((count = zip.read(buffer)) != -1) {
                            out.write(buffer, 0, count);
                        }

                        out.closeEntry();
                    }

                    zip.closeEntry();
                }

                out.putNextEntry(new ZipEntry(
                        "FS20_MIGRATION_REPORT.txt"));

                out.write(analysisReport.getBytes("UTF-8"));
                out.closeEntry();

                out.finish();
                out.close();
                zip.close();

                runOnUiThread(() -> {
                    if (statusText != null) {
                        statusText.setText("ZIP зі звітом збережено.");
                    }

                    Toast.makeText(this, "Експорт завершено",
                            Toast.LENGTH_LONG).show();
                });

            } catch (Exception ex) {
                runOnUiThread(() -> {
                    if (statusText != null) {
                        statusText.setText("Помилка експорту ZIP.");
                    }

                    Toast.makeText(this, "Не вдалося зберегти файл",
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
        startScreen(title);
        backButton();

        content.addView(makeText(
                "ПОШУК: " + title.toUpperCase(Locale.ROOT),
                18, WHITE));

        content.addView(makeText(
                "Результати аналізу вибраного ZIP-файлу.",
                13, GRAY));

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Пошук файлів...");
        search.setHintTextColor(GRAY);
        search.setTextColor(WHITE);
        search.setPadding(dp(10), dp(5), dp(10), dp(5));
        search.setBackground(background(
                Color.rgb(35, 35, 35), 8));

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
                    if (lower.contains(filter)) {
                        matches = true;
                        break;
                    }
                }

                if (matches && lower.contains(query)) {
                    results.addView(makeText(
                            "▸ " + name, 13, GRAY));
                    count++;
                }
            }

            if (count == 0) {
                String message = detectedFiles.isEmpty()
                        ? "Спочатку вибери ZIP та виконай аналіз."
                        : "Файлів за цим запитом не знайдено.";

                results.addView(makeText(
                        message, 14, GRAY));
            } else {
                results.addView(makeText(
                        "Знайдено: " + count,
                        15, WHITE));
            }
        };

        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                update.run();
            }

            @Override
            public void afterTextChanged(
                    android.text.Editable s) {}
        });

        update.run();

        content.addView(makeButton(
                "ПЕРЕЙТИ ДО ВИБОРУ ZIP",
                () -> showConverter()));
    }

    private void showFiles() {
        startScreen("Мої файли");
        backButton();

        content.addView(makeText(
                "ОСТАННІЙ ВИБРАНИЙ ФАЙЛ",
                17, WHITE));

        content.addView(makeText(
                selectedName.isEmpty()
                        ? "Файлів ще немає"
                        : selectedName,
                14, GRAY));

        content.addView(makeButton(
                "ВИБРАТИ ZIP-ФАЙЛ",
                () -> showConverter()));

        content.addView(makeText(
                "ЗВІТ ОСТАННЬОГО АНАЛІЗУ",
                16, WHITE));

        content.addView(makeText(
                analysisReport, 13, GRAY));
    }

    private void showSettings() {
        startScreen("Налаштування");
        backButton();

        content.addView(makeText(
                "Elmers FS19 → FS20 Converter",
                18, WHITE));

        content.addView(makeText(
                "Версія: 4.9", 14, GRAY));

        content.addView(makeText(
                "Автор: Vova Graf", 14, GRAY));

        content.addView(makeButton(
                "ПРО ПРОГРАМУ", () -> showAbout()));
    }
}
