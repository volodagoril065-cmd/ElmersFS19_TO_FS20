
package com.fs19fs20.converter;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int PICK_ZIP = 1001;
    private static final int SAVE_REPORT = 1002;
    private static final int SAVE_ZIP = 1003;

    private final int BLACK = Color.rgb(5, 5, 6);
    private final int PANEL = Color.rgb(25, 25, 28);
    private final int RED = Color.rgb(220, 0, 25);
    private final int WHITE = Color.WHITE;
    private final int GRAY = Color.LTGRAY;

    private LinearLayout root;
    private TextView statusText;
    private TextView filesText;
    private TextView missingText;
    private ProgressBar progressBar;

    private Uri selectedUri;
    private String selectedName = "mod.zip";
    private String lastReport = "Звітів ще немає.";
    private String reportFileName;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BLACK);
        getWindow().setNavigationBarColor(BLACK);
        showHome();
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }

    private GradientDrawable background(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(14));
        d.setStroke(dp(2), RED);
        return d;
    }

    private void page(String title, String subtitle) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BLACK);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(12), dp(14), dp(20));
        root.setBackgroundColor(BLACK);
        scroll.addView(root);
        setContentView(scroll);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);

        Button back = darkButton("‹");
        back.setTextSize(25);
        back.setOnClickListener(v -> showHome());
        top.addView(back,
                new LinearLayout.LayoutParams(dp(55), dp(45)));

        TextView brand = new TextView(this);
        brand.setText("CASE IH");
        brand.setTextColor(WHITE);
        brand.setTextSize(22);
        brand.setGravity(Gravity.CENTER);
        brand.setTypeface(null, Typeface.BOLD_ITALIC);
        top.addView(brand,
                new LinearLayout.LayoutParams(0, dp(45), 1));

        Button home = darkButton("⌂");
        home.setTextSize(22);
        home.setOnClickListener(v -> showHome());
        top.addView(home,
                new LinearLayout.LayoutParams(dp(55), dp(45)));

        root.addView(top);

        android.view.View line = new android.view.View(this);
        line.setBackgroundColor(RED);

        LinearLayout.LayoutParams lineParams =
                new LinearLayout.LayoutParams(-1, dp(3));
        lineParams.setMargins(0, dp(10), 0, dp(15));
        root.addView(line, lineParams);

        root.addView(text(title, 23, WHITE, true));

        TextView sub = text(subtitle, 13, GRAY, false);
        LinearLayout.LayoutParams subParams =
                new LinearLayout.LayoutParams(-1, -2);
        subParams.setMargins(0, dp(4), 0, dp(15));
        root.addView(sub, subParams);
    }

    private TextView text(String value, int size, int color,
                          boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setPadding(0, dp(4), 0, dp(4));

        if (bold) {
            t.setTypeface(null, Typeface.BOLD);
        }

        return t;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(14), dp(14), dp(14), dp(14));
        c.setBackground(background(PANEL));

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(5), 0, dp(8));
        root.addView(c, p);

        return c;
    }

    private Button darkButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(WHITE);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTypeface(null, Typeface.BOLD);
        b.setBackground(background(PANEL));
        return b;
    }

    private Button redButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(WHITE);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTypeface(null, Typeface.BOLD);
        b.setBackground(background(RED));
        return b;
    }

    private void addButton(Button b) {
        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, dp(53));
        p.setMargins(0, dp(5), 0, dp(5));
        root.addView(b, p);
    }

    private void addButton(Button b, Runnable action) {
        b.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, dp(53));
        p.setMargins(0, dp(5), 0, dp(5));
        root.addView(b, p);
    }

    private void section(String label) {
        LinearLayout c = card();
        c.addView(text(label, 16, RED, true));
    }

    private void showHome() {
        page("ELMERS FS19 → FS20",
                "VERSION 6.0     •     VOVA GRAF");

        LinearLayout banner = card();

        TextView tractor = text("🚜", 55, RED, true);
        tractor.setGravity(Gravity.CENTER);
        banner.addView(tractor);

        TextView name = text("ELMERS FS19 → FS20",
                22, WHITE, true);
        name.setGravity(Gravity.CENTER);
        banner.addView(name);

        TextView author = text("CASE IH EDITION",
                13, GRAY, true);
        author.setGravity(Gravity.CENTER);
        banner.addView(author);

        section("ГОЛОВНЕ МЕНЮ");

        addGridRow(
                tile("⚙", "КОНВЕРТАЦІЯ МОДІВ",
                        "FS19 → FS20", this::showConversion),
                tile("▣", "КАРТИ",
                        "Перевірка карт", this::showMaps)
        );

        addGridRow(
                tile("🚜", "ТЕХНІКА",
                        "Трактори й обладнання", this::showVehicles),
                tile("▧", "ТЕКСТУРИ",
                        "Ресурси та файли", this::showTextures)
        );

        addGridRow(
                tile("▤", "МОЇ ФАЙЛИ",
                        "Звіти та результати", this::showFiles),
                tile("⚙", "НАЛАШТУВАННЯ",
                        "Звіт та інформація", this::showSettings)
        );

        section("ОСТАННЯ ОПЕРАЦІЯ");

        LinearLayout operation = card();

        statusText = text("Очікування ZIP-файлу...",
                14, WHITE, true);
        statusText.setGravity(Gravity.CENTER);
        operation.addView(statusText);

        progressBar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        progressBar.setProgressTintList(
                ColorStateList.valueOf(RED));

        LinearLayout.LayoutParams pp =
                new LinearLayout.LayoutParams(-1, dp(9));
        pp.setMargins(0, dp(12), 0, dp(10));
        operation.addView(progressBar, pp);

        filesText = text("Файлів: —", 13, GRAY, false);
        missingText = text("Відсутніх файлів: —", 13, GRAY, false);
        operation.addView(filesText);
        operation.addView(missingText);

        Button report = redButton("ВІДКРИТИ ОСТАННІЙ ЗВІТ");
        report.setOnClickListener(v -> showReport());
        operation.addView(report);

        TextView footer = text(
                "ELMERS FS19 → FS20  •  VOVA GRAF  •  6.0",
                11, GRAY, false);
        footer.setGravity(Gravity.CENTER);
        root.addView(footer);
    }

    private Button tile(String icon, String title,
                        String subtitle, Runnable action) {
        Button b = darkButton(icon + "\n" + title
                + "\n" + subtitle);
        b.setTextSize(13);
        b.setGravity(Gravity.CENTER);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void addGridRow(Button left, Button right) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout.LayoutParams rp =
                new LinearLayout.LayoutParams(-1, dp(112));
        rp.setMargins(0, dp(4), 0, dp(4));
        root.addView(row, rp);

        LinearLayout.LayoutParams cell =
                new LinearLayout.LayoutParams(0, -1, 1);
        cell.setMargins(dp(3), 0, dp(3), 0);

        row.addView(left, cell);
        row.addView(right, cell);
    }

    private void showConversion() {
        page("КОНВЕРТАЦІЯ МОДІВ",
                "Вибір та аналіз ZIP-архіву");

        LinearLayout c = card();
        c.addView(text("ВИБІР ОРИГІНАЛЬНОГО МОДА",
                17, RED, true));
        c.addView(text("Оберіть ZIP-файл з пам'яті телефона.",
                14, WHITE, false));

        Button choose = redButton("ВИБРАТИ ZIP-ФАЙЛ");
        choose.setOnClickListener(v -> chooseZip());
        c.addView(choose);

        c.addView(text("Вибраний файл: " + selectedName,
                13, GRAY, false));

        section("ЕТАПИ AUTO CHECK");

        LinearLayout steps = card();
        steps.addView(text("01  Перевірка ZIP", 14, WHITE, false));
        steps.addView(text("02  Аналіз modDesc та XML", 14, WHITE, false));
        steps.addView(text("03  Перевірка I3D і текстур", 14, WHITE, false));
        steps.addView(text("04  Перевірка Lua та залежностей", 14, WHITE, false));
        steps.addView(text("05  Формування звіту", 14, WHITE, false));

        addButton(redButton("ЗАПУСТИТИ AUTO CHECK"), () -> {
            if (selectedUri == null) {
                chooseZip();
            } else {
                analyzeMod();
            }
        });

        addButton(darkButton("ВІДКРИТИ ЗВІТ"),
                this::showReport);

        note("AUTO CHECK перевіряє файли статично. Він не підтверджує повну сумісність мода з FS20 V8.");
    }

    private void showMaps() {
        page("КАРТИ", "Перевірка карт FS19");

        LinearLayout c = card();
        c.addView(text("АНАЛІЗ КАРТИ", 17, RED, true));
        c.addView(text("• modDesc та структура архіву",
                14, WHITE, false));
        c.addView(text("• XML та I3D-файли",
                14, WHITE, false));
        c.addView(text("• Текстури та залежності",
                14, WHITE, false));
        c.addView(text("• Lua-скрипти",
                14, WHITE, false));

        addButton(redButton("ВИБРАТИ КАРТУ"),
                this::chooseZip);

        note("Спеціальна конвертація карт ще розробляється. Зараз доступний загальний AUTO CHECK.");
    }

    private void showVehicles() {
        page("ТЕХНІКА", "Трактори, комбайни та обладнання");

        LinearLayout c = card();
        c.addView(text("АНАЛІЗ ТЕХНІКИ", 17, RED, true));
        c.addView(text("• Vehicle XML", 14, WHITE, false));
        c.addView(text("• I3D-моделі", 14, WHITE, false));
        c.addView(text("• Конфігурації та спеціалізації",
                14, WHITE, false));
        c.addView(text("• Звуки та текстури",
                14, WHITE, false));

        addButton(redButton("ВИБРАТИ МОД ТЕХНІКИ"),
                this::chooseZip);

        note("Сумісність Lua API та моделей потребує окремої перевірки й тестування в грі.");
    }

    private void showTextures() {
        page("ТЕКСТУРИ ТА ФАЙЛИ",
                "Перевірка ресурсів мода");

        LinearLayout c = card();
        c.addView(text("ФОРМАТИ ТЕКСТУР",
                17, RED, true));
        c.addView(text("DDS • PNG • JPG • JPEG • TGA",
                14, WHITE, false));
        c.addView(text("ІНШІ РЕСУРСИ",
                17, RED, true));
        c.addView(text("XML • I3D • LUA • WAV • OGG",
                14, WHITE, false));

        addButton(redButton("ВИБРАТИ ZIP"),
                this::chooseZip);

        note("Підрахунок та перевірка посилань доступні в AUTO CHECK. Перетворення форматів текстур поки не реалізовано.");
    }

    private void showFiles() {
        page("МОЇ ФАЙЛИ", "Звіти та результати аналізу");

        LinearLayout c = card();
        c.addView(text("ОСТАННІЙ ЗВІТ",
                17, RED, true));
        c.addView(text(lastReport, 13, WHITE, false));

        Button save = redButton("ЗБЕРЕГТИ ЗВІТ У ЗАВАНТАЖЕННЯ");
        save.setOnClickListener(v -> saveReport());
        c.addView(save);

        note("Оригінальний ZIP залишається незмінним. Збережений ZIP є копією, а не повністю конвертованим модом.");
    }

    private void showSettings() {
        page("НАЛАШТУВАННЯ",
                "Інформація про ELMERS");

        LinearLayout c = card();
        c.addView(text("ELMERS FS19 → FS20",
                19, RED, true));
        c.addView(text("Версія програми: 6.0",
                14, WHITE, false));
        c.addView(text("Автор: Vova Graf",
                14, WHITE, false));
        c.addView(text("Ціль: Farming Simulator 20 V8",
                14, WHITE, false));
        c.addView(text("Версія гри: 0.0.0.63",
                14, WHITE, false));

        addButton(redButton("ВІДКРИТИ ОСТАННІЙ ЗВІТ"),
                this::showReport);

        note("Програма використовує статичний аналіз файлів. Сумісність у грі потрібно перевіряти окремо.");
    }

    private void note(String message) {
        LinearLayout c = card();
        c.addView(text("ⓘ  " + message, 13, GRAY, false));
    }

    private void chooseZip() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        startActivityForResult(intent, PICK_ZIP);
    }

    private void chooseZipDestination() {
        String base = selectedName;
        int dot = base.lastIndexOf('.');

        if (dot > 0) {
            base = base.substring(0, dot);
        }

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(
                Intent.EXTRA_TITLE,
                base + "_FS20_candidate_copy.zip"
        );

        startActivityForResult(intent, SAVE_ZIP);
    }

    @Override
    protected void onActivityResult(int requestCode,
                                   int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null
                || data.getData() == null) {
            return;
        }

        Uri uri = data.getData();

        if (requestCode == PICK_ZIP) {
            selectedUri = uri;
            selectedName = getFileName(uri);

            try {
                getContentResolver().takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {
            }

            showConversion();

            Toast.makeText(this,
                    "Вибрано: " + selectedName,
                    Toast.LENGTH_SHORT).show();

        } else if (requestCode == SAVE_REPORT) {
            writeReport(uri);

        } else if (requestCode == SAVE_ZIP) {
            saveZip(uri);
        }
    }

    private String getFileName(Uri uri) {
        String name = "mod.zip";

        try (Cursor c = getContentResolver().query(
                uri, null, null, null, null)) {

            if (c != null && c.moveToFirst()) {
                int index = c.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME);

                if (index >= 0) {
                    name = c.getString(index);
                }
            }
        } catch (Exception ignored) {
        }

        return name;
    }

    private void analyzeMod() {
        if (selectedUri == null) {
            chooseZip();
            return;
        }

        final Uri uriToAnalyze = selectedUri;

        Toast.makeText(this,
                "AUTO CHECK розпочато...",
                Toast.LENGTH_SHORT).show();

        if (progressBar != null) {
            progressBar.setProgress(0);
            progressBar.setIndeterminate(true);
        }

        if (statusText != null) {
            statusText.setText("ВИКОНУЄТЬСЯ AUTO CHECK...");
        }

        new Thread(() -> {
            String result;

            try {
                result = ModConverter.analyze(
                        MainActivity.this, uriToAnalyze);
            } catch (Exception e) {
                result = "ПОМИЛКА АНАЛІЗУ: " + e.getMessage();
            }

            final String report = result;

            runOnUiThread(() -> {
                lastReport = report;

                if (progressBar != null) {
                    progressBar.setIndeterminate(false);
                    progressBar.setProgress(100);
                }

                if (statusText != null) {
                    statusText.setText("AUTO CHECK ЗАВЕРШЕНО");
                }

                Toast.makeText(this,
                        "AUTO CHECK завершено.",
                        Toast.LENGTH_LONG).show();

                showReport();

                if (report.startsWith("ПОМИЛКА")) {
                    Toast.makeText(this,
                            "Перевірте ZIP-файл і повторіть аналіз.",
                            Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    // ВИПРАВЛЕНЕ ЗБЕРЕЖЕННЯ ZIP З ПЕРЕВІРКОЮ

    private void saveZip(Uri destinationUri) {
        final Uri sourceUri = selectedUri;

        if (sourceUri == null) {
            Toast.makeText(this,
                    "Спочатку виберіть ZIP-файл.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(this,
                "Створення ZIP розпочато...",
                Toast.LENGTH_LONG).show();

        new Thread(() -> {
            try {
                OutputStream out =
                        getContentResolver().openOutputStream(
                                destinationUri, "w");

                if (out == null) {
                    throw new Exception(
                            "Не вдалося відкрити файл для запису.");
                }

                ModConverter.createZip(
                        MainActivity.this,
                        sourceUri,
                        out
                );

                long writtenBytes = 0;
                int entries = 0;

                java.io.InputStream checkInput =
                        getContentResolver().openInputStream(
                                destinationUri);

                if (checkInput == null) {
                    throw new Exception(
                            "Не вдалося перевірити збережений ZIP.");
                }

                try (java.util.zip.ZipInputStream checkZip =
                             new java.util.zip.ZipInputStream(
                                     checkInput)) {

                    byte[] buffer = new byte[8192];
                    java.util.zip.ZipEntry entry;

                    while ((entry = checkZip.getNextEntry()) != null) {
                        entries++;

                        int count;
                        while ((count = checkZip.read(buffer)) != -1) {
                            writtenBytes += count;
                        }

                        checkZip.closeEntry();
                    }
                }

                if (entries == 0 || writtenBytes == 0) {
                    throw new Exception(
                            "Створений ZIP порожній або пошкоджений.");
                }

                final long finalBytes = writtenBytes;
                final int finalEntries = entries;

                runOnUiThread(() -> Toast.makeText(
                        MainActivity.this,
                        "ZIP перевірено! Файлів: "
                                + finalEntries
                                + ", даних: "
                                + (finalBytes / 1024 / 1024)
                                + " МБ. Це копія, не повна конвертація.",
                        Toast.LENGTH_LONG
                ).show());

            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(
                        MainActivity.this,
                        "ПОМИЛКА ZIP: " + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show());
            }
        }).start();
    }

    private void showReport() {
        page("ЗВІТ AUTO CHECK",
                "Результат останнього аналізу");

        LinearLayout c = card();
        TextView report = text(lastReport, 13, WHITE, false);
        c.addView(report);

        addButton(redButton("ЗБЕРЕГТИ ЗВІТ У ЗАВАНТАЖЕННЯ"),
                this::saveReport);

        if (selectedUri != null
                && !lastReport.startsWith("ПОМИЛКА")
                && !lastReport.equals("Звітів ще немає.")) {

            addButton(redButton("ЗБЕРЕГТИ ZIP-МОД ПІСЛЯ АНАЛІЗУ"),
                    this::chooseZipDestination);

            note("Поки зберігається копія оригінального ZIP. Повна конвертація ще розробляється.");
        }
    }

    private void saveReport() {
        reportFileName = "ELMERS_Report_" +
                new SimpleDateFormat("yyyyMMdd_HHmmss",
                        Locale.US).format(new Date()) + ".txt";

        if (Build.VERSION.SDK_INT >= 29) {
            try {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME,
                        reportFileName);
                values.put(MediaStore.Downloads.MIME_TYPE,
                        "text/plain");
                values.put(MediaStore.Downloads.RELATIVE_PATH,
                        "Download");

                Uri uri = getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values);

                if (uri == null) {
                    throw new Exception(
                            "Не вдалося створити файл.");
                }

                try (OutputStream out =
                             getContentResolver().openOutputStream(uri)) {

                    if (out == null) {
                        throw new Exception(
                                "Не вдалося відкрити файл.");
                    }

                    out.write(lastReport.getBytes("UTF-8"));
                }

                Toast.makeText(this,
                        "Звіт збережено в Завантаження.",
                        Toast.LENGTH_LONG).show();

            } catch (Exception e) {
                Toast.makeText(this,
                        "Помилка збереження: " + e.getMessage(),
                        Toast.LENGTH_LONG).show();
            }

        } else {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TITLE, reportFileName);
            startActivityForResult(intent, SAVE_REPORT);
        }
    }

    private void writeReport(Uri uri) {
        try (OutputStream out =
                     getContentResolver().openOutputStream(uri)) {

            if (out == null) {
                throw new Exception(
                        "Не вдалося відкрити файл.");
            }

            out.write(lastReport.getBytes("UTF-8"));

            Toast.makeText(this, "Звіт збережено.",
                    Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Помилка: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onBackPressed() {
        showHome();
    }
}
