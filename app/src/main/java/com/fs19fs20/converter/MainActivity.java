
package com.fs19fs20.converter;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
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
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private static final int PICK_ZIP = 1001;

    private final int BLACK = Color.rgb(10, 10, 10);
    private final int PANEL = Color.rgb(27, 27, 27);
    private final int RED = Color.rgb(220, 0, 25);
    private final int WHITE = Color.WHITE;
    private final int GRAY = Color.rgb(185, 185, 185);

    private LinearLayout root;
    private TextView statusText;
    private TextView filesText;
    private TextView missingText;
    private ProgressBar progressBar;
    private Button reportButton;

    private String lastReport = "Конвертацій ще не було.";
    private String selectedName = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(BLACK);
        getWindow().setNavigationBarColor(BLACK);

        buildInterface();
    }

    private void buildInterface() {

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BLACK);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(18));
        root.setBackgroundColor(BLACK);

        scroll.addView(root);
        setContentView(scroll);

        addHeader();
        addBanner();

        addSectionTitle("ГОЛОВНЕ МЕНЮ");

        addTileRow(
                "⚙",
                "КОНВЕРТАЦІЯ\nМОДІВ",
                "Вибір ZIP та аналіз"
        );

        addTileRow(
                "▣",
                "КАРТИ",
                "Робота з картами"
        );

        addTileRow(
                "🚜",
                "ТЕХНІКА",
                "Трактори та обладнання"
        );

        addTileRow(
                "▦",
                "ТЕКСТУРИ",
                "Перевірка текстур"
        );

        addTileRow(
                "📁",
                "МОЇ ФАЙЛИ",
                "Звіти та результати"
        );

        addTileRow(
                "🔧",
                "НАЛАШТУВАННЯ",
                "Інформація про програму"
        );

        addLastConversionPanel();
        addFooter();
    }

    private void addHeader() {

        TextView title = new TextView(this);
        title.setText("ELMERS FS19  →  FS20");
        title.setTextColor(WHITE);
        title.setTextSize(27);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        root.addView(title, new LinearLayout.LayoutParams(
                -1, dp(55)));

        TextView version = new TextView(this);
        version.setText("VERSION 6.0");
        version.setTextColor(WHITE);
        version.setTextSize(23);
        version.setGravity(Gravity.CENTER);
        version.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        version.setBackground(gradient(RED, RED, 4));

        LinearLayout.LayoutParams versionParams =
                new LinearLayout.LayoutParams(-1, dp(43));

        versionParams.setMargins(0, dp(3), 0, dp(10));
        root.addView(version, versionParams);

        TextView author = new TextView(this);
        author.setText("Автор: Vova Graf");
        author.setTextColor(GRAY);
        author.setTextSize(17);
        author.setGravity(Gravity.CENTER);
        author.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        root.addView(author);
    }

    private void addBanner() {

        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.VERTICAL);
        banner.setGravity(Gravity.CENTER);
        banner.setBackground(gradient(
                Color.rgb(45, 45, 45),
                Color.rgb(15, 15, 15),
                16
        ));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(210));

        params.setMargins(0, dp(14), 0, dp(12));

        try {
            ImageView image = new ImageView(this);
            image.setImageResource(R.drawable.hero_tractor);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackground(gradient(PANEL, PANEL, 16));
            image.setClipToOutline(true);

            banner.addView(image, new LinearLayout.LayoutParams(
                    -1, -1));

        } catch (Exception e) {
            TextView fallback = new TextView(this);
            fallback.setText("CASE IH");
            fallback.setTextColor(RED);
            fallback.setTextSize(42);
            fallback.setGravity(Gravity.CENTER);
            fallback.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            banner.addView(fallback);
        }

        root.addView(banner, params);
    }

    private void addSectionTitle(String value) {

        TextView title = new TextView(this);
        title.setText(value);
        title.setTextColor(RED);
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(dp(3), dp(14), 0, dp(12));
        root.addView(title, params);
    }

    private void addTileRow(
            String icon,
            String title,
            String description) {

        Button button = new Button(this);

        button.setText(icon + "     " + title +
                "\n\n" + description);

        button.setTextColor(WHITE);
        button.setTextSize(15);
        button.setGravity(Gravity.CENTER);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(gradient(
                Color.rgb(38, 38, 38),
                Color.rgb(18, 18, 18),
                15
        ));

        button.setPadding(dp(8), dp(8), dp(8), dp(8));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(91));

        params.setMargins(0, dp(5), 0, dp(5));

        root.addView(button, params);

        button.setOnClickListener(v -> {
            if (title.contains("КОНВЕРТАЦІЯ")) {
                chooseZip();
            } else if (title.equals("КАРТИ")) {
                showMaps();
            } else if (title.equals("ТЕХНІКА")) {
                showVehicles();
            } else if (title.equals("ТЕКСТУРИ")) {
                showTextures();
            } else if (title.equals("МОЇ ФАЙЛИ")) {
                showFiles();
            } else if (title.equals("НАЛАШТУВАННЯ")) {
                showSettings();
            }
        });
    }

    private void addLastConversionPanel() {

        addSectionTitle("ОСТАННЯ КОНВЕРТАЦІЯ");

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(16), dp(14), dp(14));
        panel.setBackground(gradient(
                Color.rgb(32, 32, 32),
                Color.rgb(15, 15, 15),
                16
        ));

        LinearLayout.LayoutParams panelParams =
                new LinearLayout.LayoutParams(-1, -2);

        panelParams.setMargins(0, dp(5), 0, dp(10));
        root.addView(panel, panelParams);

        TextView heading = new TextView(this);
        heading.setText("ОСТАННЯ КОНВЕРТАЦІЯ");
        heading.setTextColor(WHITE);
        heading.setTextSize(20);
        heading.setGravity(Gravity.CENTER);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        panel.addView(heading);

        statusText = new TextView(this);
        statusText.setText("Очікування ZIP-мода...");
        statusText.setTextColor(WHITE);
        statusText.setTextSize(17);
        statusText.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(-1, -2);

        statusParams.setMargins(0, dp(12), 0, dp(10));
        panel.addView(statusText, statusParams);

        progressBar = new ProgressBar(
                this,
                null,
                android.R.attr.progressBarStyleHorizontal
        );

        progressBar.setMax(100);
        progressBar.setProgress(0);
        progressBar.setProgressTintList(
                ColorStateList.valueOf(RED));

        panel.addView(progressBar,
                new LinearLayout.LayoutParams(-1, dp(9)));

        filesText = createPanelText("Оброблено файлів: 0");
        missingText = createPanelText("Відсутніх посилань: 0");

        LinearLayout.LayoutParams textParams =
                new LinearLayout.LayoutParams(-1, -2);

        textParams.setMargins(0, dp(13), 0, dp(4));

        panel.addView(filesText, textParams);
        panel.addView(missingText);

        reportButton = createButton("▤   ВІДКРИТИ ЗВІТ");
        reportButton.setEnabled(true);

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(-1, dp(58));

        buttonParams.setMargins(0, dp(15), 0, 0);

        panel.addView(reportButton, buttonParams);

        reportButton.setOnClickListener(v -> showReport());
    }

    private TextView createPanelText(String value) {

        TextView text = new TextView(this);
        text.setText(value);
        text.setTextColor(WHITE);
        text.setTextSize(15);
        text.setGravity(Gravity.CENTER);

        return text;
    }

    private void chooseZip() {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            startActivityForResult(intent, PICK_ZIP);
        } catch (Exception e) {
            showInfo("ПОМИЛКА",
                    "Не вдалося відкрити вибір файлу.");
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_ZIP &&
                resultCode == RESULT_OK &&
                data != null &&
                data.getData() != null) {

            Uri uri = data.getData();

            selectedName = getFileName(uri);

            statusText.setText("Вибрано: " + selectedName);
            progressBar.setProgress(0);

            analyzeMod(uri);
        }
    }

    private String getFileName(Uri uri) {

        String name = "mod.zip";

        try (Cursor cursor = getContentResolver().query(
                uri,
                null,
                null,
                null,
                null)) {

            if (cursor != null &&
                    cursor.moveToFirst()) {

                int index = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME);

                if (index >= 0) {
                    name = cursor.getString(index);
                }
            }

        } catch (Exception ignored) {
        }

        return name;
    }

    private void analyzeMod(Uri uri) {

        statusText.setText("АНАЛІЗ МОДА...");
        progressBar.setIndeterminate(true);

        new Thread(() -> {

            String report;

            try {
                report = ModConverter.analyze(
                        MainActivity.this,
                        uri
                );
            } catch (Exception e) {
                report = "ПОМИЛКА АНАЛІЗУ:\n" +
                        e.getMessage();
            }

            final String result = report;

            runOnUiThread(() -> {

                lastReport = result;

                progressBar.setIndeterminate(false);
                progressBar.setProgress(100);

                statusText.setText("АНАЛІЗ ЗАВЕРШЕНО");

                filesText.setText(
                        "Оброблено файлів: " +
                                extractNumber(
                                        result,
                                        "Файлів в архіві: "
                                )
                );

                missingText.setText(
                        "Відсутніх посилань: " +
                                extractNumber(
                                        result,
                                        "ВІДСУТНІ ЗАЛЕЖНОСТІ: "
                                )
                );

                Toast.makeText(
                        MainActivity.this,
                        "Аналіз завершено!",
                        Toast.LENGTH_LONG
                ).show();
            });

        }).start();
    }

    private int extractNumber(String text, String key) {

        try {
            int start = text.indexOf(key);

            if (start < 0) {
                return 0;
            }

            start += key.length();

            int end = text.indexOf("\n", start);

            if (end < 0) {
                end = text.length();
            }

            return Integer.parseInt(
                    text.substring(start, end).trim()
            );

        } catch (Exception e) {
            return 0;
        }
    }

    private void showReport() {

        ScrollView scroll = new ScrollView(this);

        TextView text = new TextView(this);
        text.setText(lastReport);
        text.setTextColor(WHITE);
        text.setTextSize(14);
        text.setPadding(dp(15), dp(12), dp(15), dp(12));

        scroll.addView(text);

        new AlertDialog.Builder(this)
                .setTitle("ЗВІТ ПРО АНАЛІЗ")
                .setView(scroll)
                .setPositiveButton("ЗАКРИТИ", null)
                .setNeutralButton("ЗБЕРЕГТИ", (dialog, which) ->
                        saveReport())
                .show();
    }

    private void saveReport() {

        try {
            File directory = new File(
                    getExternalFilesDir(null),
                    "ElmersReports"
            );

            if (!directory.exists() &&
                    !directory.mkdirs()) {
                throw new Exception(
                        "Не вдалося створити папку звітів."
                );
            }

            File file = new File(
                    directory,
                    "report_" + System.currentTimeMillis() +
                            ".txt"
            );

            try (FileOutputStream output =
                         new FileOutputStream(file)) {

                output.write(
                        lastReport.getBytes(StandardCharsets.UTF_8)
                );
            }

            showInfo(
                    "ЗВІТ ЗБЕРЕЖЕНО",
                    "Файл:\n" + file.getAbsolutePath()
            );

        } catch (Exception e) {
            showInfo("ПОМИЛКА ЗБЕРЕЖЕННЯ",
                    e.getMessage());
        }
    }

    private void showMaps() {

        showInfo(
                "КАРТИ",
                "Розділ підготовлений для окремої системи " +
                        "аналізу та конвертації карт.\n\n" +
                        "Підтримку карт розроблятимемо окремим етапом."
        );
    }

    private void showVehicles() {

        showInfo(
                "ТЕХНІКА",
                "Розділ техніки.\n\n" +
                        "Трактори, комбайни, причепи, " +
                        "навантажувачі та обладнання.\n\n" +
                        "Перевірка файлів виконується через аналіз ZIP."
        );
    }

    private void showTextures() {

        showInfo(
                "ТЕКСТУРИ",
                "Розділ перевірки текстур.\n\n" +
                        "DDS, PNG, JPG, TGA.\n\n" +
                        "Автоматичну зміну форматів додамо після " +
                        "перевірки сумісності з FS20 V8."
        );
    }

    private void showFiles() {

        showInfo(
                "МОЇ ФАЙЛИ",
                "Тут можна переглянути останній звіт " +
                        "через кнопку «Відкрити звіт».\n\n" +
                        "Збережені звіти знаходяться в папці " +
                        "ElmersReports у файлах програми."
        );
    }

    private void showSettings() {

        showInfo(
                "ELMERS CONVERTER 6.0",
                "ELMERS FS19 → FS20\n\n" +
                        "Автор: Vova Graf\n" +
                        "Версія: 6.0\n" +
                        "Ціль: Farming Simulator 20 V8\n\n" +
                        "Версія гри: 0.0.0.63\n\n" +
                        "Програма перебуває в розробці."
        );
    }

    private void showInfo(String title, String message) {

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("ЗРОЗУМІЛО", null)
                .show();
    }

    private Button createButton(String value) {

        Button button = new Button(this);

        button.setText(value);
        button.setTextColor(WHITE);
        button.setTextSize(17);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(gradient(RED,
                Color.rgb(150, 0, 15), 12));

        return button;
    }

    private GradientDrawable gradient(
            int first,
            int second,
            int radius) {

        GradientDrawable drawable =
                new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{first, second}
                );

        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(2), RED);

        return drawable;
    }

    private void addFooter() {

        TextView footer = new TextView(this);

        footer.setText(
                "ELMERS FS19  →  FS20\n" +
                        "Vova Graf  •  Version 6.0"
        );

        footer.setTextColor(GRAY);
        footer.setTextSize(13);
        footer.setGravity(Gravity.CENTER);
        footer.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(65));

        params.setMargins(0, dp(12), 0, 0);

        root.addView(footer, params);
    }

    private int dp(int value) {

        return (int) (
                value *
                        getResources()
                                .getDisplayMetrics()
                                .density
        );
    }
}
