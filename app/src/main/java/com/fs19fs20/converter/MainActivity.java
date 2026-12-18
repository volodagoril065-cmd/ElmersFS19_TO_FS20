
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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private static final int PICK_ZIP = 1001;

    private LinearLayout root;
    private TextView statusText;
    private TextView resultText;
    private ProgressBar progressBar;

    private File selectedFile;
    private String lastReport = "Конвертацій ще не було.";

    private final int BG = Color.rgb(12, 12, 12);
    private final int PANEL = Color.rgb(30, 30, 30);
    private final int RED = Color.rgb(210, 25, 35);
    private final int WHITE = Color.WHITE;
    private final int GRAY = Color.rgb(175, 175, 175);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildInterface();
    }

    private void buildInterface() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(24));
        root.setBackgroundColor(BG);

        scroll.addView(root);
        setContentView(scroll);

        addHeader();
        addBanner();
        addSectionTitle("ГОЛОВНЕ МЕНЮ");

        addTileRow(
                "КОНВЕРТАЦІЯ МОДІВ",
                "Перевірка та підготовка ZIP",
                "КАРТИ",
                "Робота з файлами карт"
        );

        addTileRow(
                "ТЕХНІКА",
                "Файли техніки та моделей",
                "ТЕКСТУРИ",
                "Перевірка текстур"
        );

        addTileRow(
                "МОЇ ФАЙЛИ",
                "Збережені звіти",
                "НАЛАШТУВАННЯ",
                "Інформація про програму"
        );

        addSectionTitle("ОСТАННЯ КОНВЕРТАЦІЯ");

        LinearLayout panel = createPanel();
        root.addView(panel);

        statusText = addText(panel,
                "Очікування ZIP-мода",
                16, WHITE, true);

        progressBar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        progressBar.setProgressTintList(
                android.content.res.ColorStateList.valueOf(RED));
        panel.addView(progressBar,
                new LinearLayout.LayoutParams(
                        -1, dp(8)));

        resultText = addText(panel,
                "Оброблено файлів: 0\nВідсутніх посилань: 0",
                13, GRAY, false);

        Button reportButton = createButton("ВІДКРИТИ ЗВІТ");
        panel.addView(reportButton);
        reportButton.setOnClickListener(v -> showReport());

        addFooter();
    }

    private void addHeader() {
        TextView title = new TextView(this);
        title.setText("ELMERS FS19 → FS20");
        title.setTextColor(WHITE);
        title.setTextSize(23);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("CONVERTER 6.0");
        subtitle.setTextColor(RED);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(subtitle);

        TextView author = new TextView(this);
        author.setText("Автор: Vova Graf");
        author.setTextColor(GRAY);
        author.setTextSize(12);
        author.setGravity(Gravity.CENTER);
        root.addView(author);
    }

    private void addBanner() {
        ImageView image = new ImageView(this);
        image.setImageResource(R.drawable.hero_tractor);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1, dp(165));
        params.setMargins(0, dp(16), 0, dp(12));

        image.setBackground(background(PANEL, 16));
        image.setClipToOutline(true);
        root.addView(image, params);
    }

    private void addSectionTitle(String text) {
        TextView title = new TextView(this);
        title.setText(text);
        title.setTextColor(RED);
        title.setTextSize(15);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1, -2);
        params.setMargins(0, dp(18), 0, dp(10));
        root.addView(title, params);
    }

    private void addTileRow(
            String first,
            String firstDescription,
            String second,
            String secondDescription) {

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(-1, -2);
        rowParams.setMargins(0, 0, 0, dp(10));
        root.addView(row, rowParams);

        Button one = createTile(first, firstDescription);
        Button two = createTile(second, secondDescription);

        LinearLayout.LayoutParams tileParams =
                new LinearLayout.LayoutParams(0, dp(112), 1);

        tileParams.setMargins(0, 0, dp(6), 0);
        row.addView(one, tileParams);

        LinearLayout.LayoutParams secondParams =
                new LinearLayout.LayoutParams(0, dp(112), 1);
        secondParams.setMargins(dp(6), 0, 0, 0);
        row.addView(two, secondParams);

        one.setOnClickListener(v -> handleTile(first));
        two.setOnClickListener(v -> handleTile(second));
    }

    private Button createTile(String title, String description) {
        Button button = new Button(this);
        button.setText(title + "\n\n" + description);
        button.setTextColor(WHITE);
        button.setTextSize(12);
        button.setGravity(Gravity.CENTER);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(background(PANEL, 14));
        return button;
    }

    private void handleTile(String title) {
        if (title.equals("КОНВЕРТАЦІЯ МОДІВ")) {
            chooseZip();
        } else if (title.equals("МОЇ ФАЙЛИ")) {
            showReport();
        } else if (title.equals("НАЛАШТУВАННЯ")) {
            showAbout();
        } else if (title.equals("КАРТИ")) {
            showInfo("КАРТИ",
                    "Цей розділ підготовлений для подальшої роботи з файлами карт.");
        } else if (title.equals("ТЕХНІКА")) {
            showInfo("ТЕХНІКА",
                    "Цей розділ призначений для перевірки файлів техніки.");
        } else if (title.equals("ТЕКСТУРИ")) {
            showInfo("ТЕКСТУРИ",
                    "Перевірка посилань на текстури виконується під час аналізу ZIP-мода.");
        }
    }

    private void chooseZip() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("application/zip");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            startActivityForResult(intent, PICK_ZIP);
        } catch (Exception e) {
            intent.setType("*/*");
            startActivityForResult(intent, PICK_ZIP);
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_ZIP &&
                resultCode == RESULT_OK &&
                data != null &&
                data.getData() != null) {

            try {
                selectedFile = copySelectedFile(data.getData());
                statusText.setText("Вибрано: " +
                        selectedFile.getName());

                analyzeZip(selectedFile);

            } catch (Exception e) {
                showInfo("ПОМИЛКА",
                        "Не вдалося відкрити файл: " + e.getMessage());
            }
        }
    }

    private File copySelectedFile(Uri uri) throws Exception {
        File output = new File(
                getCacheDir(),
                "selected_mod.zip");

        try (InputStream input =
                     getContentResolver().openInputStream(uri);
             FileOutputStream stream =
                     new FileOutputStream(output)) {

            if (input == null) {
                throw new Exception("Не вдалося прочитати файл.");
            }

            byte[] buffer = new byte[8192];
            int count;

            while ((count = input.read(buffer)) != -1) {
                stream.write(buffer, 0, count);
            }
        }

        return output;
    }

    private void analyzeZip(File file) {
        progressBar.setProgress(10);
        statusText.setText("Аналіз ZIP-мода...");

        new Thread(() -> {
            String report;

            try {
                report = performAnalysis(file);
            } catch (Exception e) {
                report = "ПОМИЛКА АНАЛІЗУ\n" + e.getMessage();
            }

            final String finalReport = report;

            runOnUiThread(() -> {
                lastReport = finalReport;
                progressBar.setProgress(100);
                statusText.setText("Аналіз завершено");
                resultText.setText(getSummary(finalReport));

                Toast.makeText(
                        MainActivity.this,
                        "Аналіз завершено!",
                        Toast.LENGTH_LONG
                ).show();
            });
        }).start();
    }

    private String performAnalysis(File file) throws Exception {
        int total = 0;
        int xmlCount = 0;
        int i3dCount = 0;
        int textureCount = 0;
        int otherCount = 0;

        Map<String, ZipEntry> entries = new LinkedHashMap<>();
        Set<String> references = new LinkedHashSet<>();

        Pattern pattern = Pattern.compile(
                "(?i)([A-Za-z0-9_./\\\\ -]+\\.(?:png|dds|jpg|jpeg|tga|i3d|xml|grle|gdm|shapes|wav|ogg))"
        );

        try (ZipFile zip = new ZipFile(file)) {
            java.util.Enumeration<? extends ZipEntry> enumeration =
                    zip.entries();

            while (enumeration.hasMoreElements()) {
                ZipEntry entry = enumeration.nextElement();

                if (entry.isDirectory()) {
                    continue;
                }

                total++;

                String name = normalizePath(entry.getName());
                entries.put(name, entry);

                String lower = name.toLowerCase(Locale.ROOT);

                if (lower.endsWith(".xml")) {
                    xmlCount++;
                } else if (lower.endsWith(".i3d")) {
                    i3dCount++;
                } else if (isTexture(lower)) {
                    textureCount++;
                } else {
                    otherCount++;
                }
            }

            for (Map.Entry<String, ZipEntry> item :
                    entries.entrySet()) {

                String name = item.getKey();

                if (!name.endsWith(".xml") &&
                        !name.endsWith(".i3d")) {
                    continue;
                }

                ZipEntry entry = item.getValue();

                try (InputStream input = zip.getInputStream(entry);
                     BufferedReader reader = new BufferedReader(
                             new InputStreamReader(input))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        Matcher matcher = pattern.matcher(line);

                        while (matcher.find()) {
                            String reference =
                                    normalizePath(matcher.group(1));

                            if (!reference.isEmpty()) {
                                references.add(reference);
                            }
                        }
                    }
                }
            }
        }

        Set<String> missing = new LinkedHashSet<>();

        for (String reference : references) {
            if (!isPresent(reference, entries)) {
                missing.add(reference);
            }
        }

        StringBuilder report = new StringBuilder();

        report.append("ELMERS FS19 → FS20 CONVERTER 6.0\n");
        report.append("Автор: Vova Graf\n\n");

        report.append("ФАЙЛ: ").append(file.getName()).append("\n\n");

        report.append("СТАТИСТИКА:\n");
        report.append("Усього файлів: ").append(total).append("\n");
        report.append("XML: ").append(xmlCount).append("\n");
        report.append("I3D: ").append(i3dCount).append("\n");
        report.append("Текстури: ").append(textureCount).append("\n");
        report.append("Інші файли: ").append(otherCount).append("\n\n");

        report.append("ЗНАЙДЕНО ПОСИЛАНЬ: ")
                .append(references.size()).append("\n");

        report.append("ВІДСУТНІ ПОСИЛАННЯ: ")
                .append(missing.size()).append("\n\n");

        report.append("СПИСОК ВІДСУТНІХ ФАЙЛІВ:\n");

        if (missing.isEmpty()) {
            report.append("Не знайдено.\n");
        } else {
            for (String item : missing) {
                report.append("- ").append(item).append("\n");
            }
        }

        report.append("\nРЕЗУЛЬТАТ:\n");
        report.append("Виконано перевірку структури ZIP-мода.\n");
        report.append("Цей звіт не підтверджує повну сумісність із FS20.\n");
        report.append("Моделі, матеріали, XML та текстури потребують ");
        report.append("окремої перевірки та тестування у грі.\n");

        return report.toString();
    }

    private boolean isTexture(String name) {
        return name.endsWith(".png") ||
                name.endsWith(".dds") ||
                name.endsWith(".jpg") ||
                name.endsWith(".jpeg") ||
                name.endsWith(".tga");
    }

    private String normalizePath(String path) {
        if (path == null) return "";

        String value = path.trim().replace('\\', '/');

        while (value.startsWith("./")) {
            value = value.substring(2);
        }

        while (value.startsWith("/")) {
            value = value.substring(1);
        }

        return value.toLowerCase(Locale.ROOT);
    }

    private boolean isPresent(
            String reference,
            Map<String, ZipEntry> entries) {

        if (entries.containsKey(reference)) {
            return true;
        }

        for (String name : entries.keySet()) {
            if (name.endsWith("/" + reference) ||
                    reference.endsWith("/" + name)) {
                return true;
            }
        }

        return false;
    }

    private String getSummary(String report) {
        int total = extractNumber(report, "Усього файлів: ");
        int missing = extractNumber(report, "ВІДСУТНІ ПОСИЛАННЯ: ");

        return "Оброблено файлів: " + total +
                "\nВідсутніх посилань: " + missing;
    }

    private int extractNumber(String text, String key) {
        try {
            int start = text.indexOf(key);
            if (start < 0) return 0;

            start += key.length();
            int end = text.indexOf("\n", start);

            if (end < 0) end = text.length();

            return Integer.parseInt(
                    text.substring(start, end).trim());

        } catch (Exception e) {
            return 0;
        }
    }

    private void showReport() {
        new AlertDialog.Builder(this)
                .setTitle("ЗВІТ ПРО АНАЛІЗ")
                .setMessage(lastReport)
                .setPositiveButton("ЗАКРИТИ", null)
                .setNeutralButton("ЗБЕРЕГТИ", (dialog, which) ->
                        saveReport())
                .show();
    }

    private void saveReport() {
        try {
            File directory = new File(
                    getExternalFilesDir(null),
                    "ElmersReports");

            if (!directory.exists()) {
                directory.mkdirs();
            }

            File reportFile = new File(
                    directory,
                    "report.txt");

            try (FileOutputStream output =
                         new FileOutputStream(reportFile)) {
                output.write(lastReport.getBytes("UTF-8"));
            }

            showInfo("ЗБЕРЕЖЕНО",
                    "Звіт збережено:\n" +
                            reportFile.getAbsolutePath());

        } catch (Exception e) {
            showInfo("ПОМИЛКА", e.getMessage());
        }
    }

    private void showAbout() {
        showInfo("ELMERS CONVERTER 6.0",
                "Назва: Elmers FS19 → FS20 Converter\n" +
                "Автор: Vova Graf\n" +
                "Версія: 6.0\n\n" +
                "Програма аналізує ZIP-моди, " +
                "перевіряє файли та формує звіти.");
    }

    private void showInfo(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("ЗРОЗУМІЛО", null)
                .show();
    }

    private LinearLayout createPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(14), dp(14), dp(14));
        panel.setBackground(background(PANEL, 14));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, 0, 0, dp(12));
        root.addView(panel, params);

        return panel;
    }

    private TextView addText(
            LinearLayout parent,
            String value,
            int size,
            int color,
            boolean bold) {

        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        if (bold) {
            text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, 0, 0, dp(12));
        parent.addView(text, params);

        return text;
    }

    private Button createButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(WHITE);
        button.setTextSize(13);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setBackground(background(RED, 12));
        return button;
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density);
    }

    private void addFooter() {
        TextView footer = new TextView(this);
        footer.setText("ELMERS FS19 → FS20\nVova Graf • Version 6.0");
        footer.setTextColor(GRAY);
        footer.setTextSize(11);
        footer.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, dp(20), 0, dp(10));
        root.addView(footer, params);
    }
}
