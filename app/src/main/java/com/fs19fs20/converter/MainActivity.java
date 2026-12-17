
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
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ProgressBar;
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
    private TextView statusText, fileText, resultText, progressText;
    private ProgressBar progressBar;

    private Uri selectedZip;
    private String selectedName = "";
    private String analysisReport = "Аналіз ще не виконаний.";
    private final ArrayList<String> detectedFiles = new ArrayList<>();

    private final int BG = Color.rgb(19, 21, 22);
    private final int PANEL = Color.rgb(42, 45, 46);
    private final int RED = Color.rgb(190, 25, 25);
    private final int WHITE = Color.WHITE;
    private final int GRAY = Color.rgb(190, 195, 195);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showHome();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), Color.rgb(75, 75, 75));
        return d;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(dp(12), dp(10), dp(12), dp(10));
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private Button makeButton(String title, Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextColor(WHITE);
        b.setTextSize(16);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(shape(RED, 8));
        b.setPadding(dp(12), dp(10), dp(12), dp(10));
        b.setMinHeight(dp(62));
        b.setMinimumHeight(dp(62));

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(62));
        p.setMargins(0, dp(7), 0, dp(7));
        b.setLayoutParams(p);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void startScreen(String title) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.TOP);
        content.setPadding(dp(14), dp(12), dp(14), dp(22));
        content.setLayoutParams(new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView heading = text("ELMERS  |  " + title, 21, WHITE);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setGravity(Gravity.CENTER);
        heading.setBackground(shape(PANEL, 8));

        content.addView(heading, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));

        scroll.addView(content);
        root.addView(scroll);
        setContentView(root);
    }

    private void addPanel(String title, String description) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(12), dp(12), dp(12), dp(12));
        panel.setBackground(shape(PANEL, 8));

        TextView name = text(title, 20, WHITE);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setGravity(Gravity.CENTER);
        panel.addView(name, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView desc = text(description, 13, GRAY);
        desc.setGravity(Gravity.CENTER);
        panel.addView(desc, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(12), 0, dp(12));
        content.addView(panel, p);
    }

    private void showHome() {
        startScreen("FS19 → FS20  |  V4.6");

        TextView brand = text("FARMING SIMULATOR TOOLS", 12, GRAY);
        brand.setGravity(Gravity.CENTER);
        content.addView(brand);

        addPanel("CASE IH  MAGNUM 340",
                "ELMERS FS19 → FS20 CONVERTER\n\n" +
                "Інструменти для аналізу модів, карт і техніки");

        content.addView(makeButton("КОНВЕРТАЦІЯ МОДІВ",
                () -> showConverter()));
        content.addView(makeButton("КАРТИ",
                () -> showCategory("КАРТИ",
                "Інформація про знайдені карти та їхні файли.")));
        content.addView(makeButton("ТЕХНІКА",
                () -> showCategory("ТЕХНІКА",
                "Інформація про знайдену техніку та її файли.")));
        content.addView(makeButton("ТЕКСТУРИ",
                () -> showTextures()));
        content.addView(makeButton("МОЇ ФАЙЛИ",
                () -> showFiles()));
        content.addView(makeButton("НАЛАШТУВАННЯ",
                () -> showSettings()));

        addPanel("СТАТУС ПРОГРАМИ",
                selectedName.isEmpty() ? "ZIP-файл ще не вибрано" :
                "Останній файл: " + selectedName);

        TextView footer = text("ELMERS  •  VOVA GRAF  •  VERSION 4.6",
                12, GRAY);
        footer.setGravity(Gravity.CENTER);
        content.addView(footer);
    }

    private void showConverter() {
        startScreen("КОНВЕРТАЦІЯ");
        content.addView(makeButton("←  ГОЛОВНЕ МЕНЮ", () -> showHome()));

        fileText = text("ZIP-файл не вибрано", 14, WHITE);
        content.addView(fileText);

        content.addView(makeButton("ВИБРАТИ ZIP-ФАЙЛ", () -> pickZip()));
        content.addView(makeButton("АНАЛІЗУВАТИ ФАЙЛ", () -> analyzeZip()));

        progressBar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        content.addView(progressBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(12)));

        progressText = text("Готовність: 0%", 13, GRAY);
        content.addView(progressText);

        statusText = text("Очікування файлу.", 14, WHITE);
        content.addView(statusText);

        resultText = text(analysisReport, 13, GRAY);
        content.addView(resultText);

        content.addView(makeButton("ЗБЕРЕГТИ ZIP ЗІ ЗВІТОМ",
                () -> saveZip()));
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

            if (fileText != null) fileText.setText("Вибрано: " + selectedName);
            Toast.makeText(this, "Файл вибрано", Toast.LENGTH_SHORT).show();
        }

        if (requestCode == SAVE_ZIP) exportZip(uri);
    }

    private void analyzeZip() {
        if (selectedZip == null) {
            Toast.makeText(this, "Спочатку вибери ZIP-файл",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (statusText == null) return;

        statusText.setText("Аналіз файлу...");
        progressBar.setProgress(0);
        progressText.setText("Готовність: 0%");

        new Thread(() -> {
            int total = 0, xml = 0, i3d = 0, lua = 0, textures = 0;
            boolean map = false, vehicle = false;
            ArrayList<String> names = new ArrayList<>();

            try {
                InputStream first = getContentResolver().openInputStream(selectedZip);
                ZipInputStream countZip = new ZipInputStream(
                        new BufferedInputStream(first));
                ZipEntry e;

                while ((e = countZip.getNextEntry()) != null) {
                    total++;
                    countZip.closeEntry();
                }
                countZip.close();

                InputStream second = getContentResolver().openInputStream(selectedZip);
                ZipInputStream zip = new ZipInputStream(
                        new BufferedInputStream(second));
                int done = 0;

                while ((e = zip.getNextEntry()) != null) {
                    String name = e.getName().toLowerCase(Locale.ROOT);
                    done++;

                    if (name.endsWith(".xml")) xml++;
                    if (name.endsWith(".i3d")) i3d++;
                    if (name.endsWith(".lua")) lua++;

                    if (name.endsWith(".dds") || name.endsWith(".png") ||
                            name.endsWith(".jpg") || name.endsWith(".jpeg")) textures++;

                    if (name.contains("map") || name.contains("terrain") ||
                            name.contains("farmland")) map = true;

                    if (name.contains("vehicle") || name.contains("tractor") ||
                            name.contains("truck")) vehicle = true;

                    if (names.size() < 300) names.add(e.getName());

                    int percent = total == 0 ? 100 :
                            (int) (done * 100.0 / total);
                    final int value = percent;

                    runOnUiThread(() -> {
                        if (progressBar != null) progressBar.setProgress(value);
                        if (progressText != null)
                            progressText.setText("Готовність: " + value + "%");
                    });
                    zip.closeEntry();
                }
                zip.close();

                final String report =
                        "АНАЛІЗ ZIP-ФАЙЛУ\n\n" +
                        "Файл: " + selectedName + "\n" +
                        "Кількість елементів: " + total + "\n" +
                        "XML: " + xml + "\nI3D: " + i3d +
                        "\nLUA: " + lua + "\nТекстури: " + textures +
                        "\n\nЙмовірна карта: " + (map ? "Так" : "Не виявлено") +
                        "\nЙмовірна техніка: " + (vehicle ? "Так" : "Не виявлено") +
                        "\n\nУВАГА: це попередній аналіз структури ZIP. " +
                        "Сумісність із FS20 не підтверджена.";

                detectedFiles.clear();
                detectedFiles.addAll(names);
                analysisReport = report;

                runOnUiThread(() -> {
                    if (resultText != null) resultText.setText(report);
                    if (statusText != null) statusText.setText("Аналіз завершено.");
                    if (progressBar != null) progressBar.setProgress(100);
                    if (progressText != null)
                        progressText.setText("Готовність: 100%");
                });

            } catch (Exception ex) {
                runOnUiThread(() -> {
                    if (statusText != null)
                        statusText.setText("Помилка читання ZIP-файлу.");
                });
            }
        }).start();
    }

    private void saveZip() {
        if (selectedZip == null) {
            Toast.makeText(this, "Спочатку вибери ZIP-файл",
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
        if (statusText != null) statusText.setText("Створення ZIP...");
        if (progressBar != null) progressBar.setProgress(0);

        new Thread(() -> {
            try {
                InputStream input = getContentResolver().openInputStream(selectedZip);
                ZipInputStream zip = new ZipInputStream(
                        new BufferedInputStream(input));

                OutputStream output = getContentResolver().openOutputStream(destination);
                ZipOutputStream out = new ZipOutputStream(
                        new BufferedOutputStream(output));

                ZipEntry entry;
                byte[] buffer = new byte[8192];
                int count, done = 0;

                while ((entry = zip.getNextEntry()) != null) {
                    String name = entry.getName();

                    if (!name.equals("FS20_MIGRATION_REPORT.txt")) {
                        out.putNextEntry(new ZipEntry(name));
                        while ((count = zip.read(buffer)) != -1)
                            out.write(buffer, 0, count);
                        out.closeEntry();
                    }

                    done++;
                    final int value = Math.min(95, done);
                    runOnUiThread(() -> {
                        if (progressBar != null) progressBar.setProgress(value);
                    });
                    zip.closeEntry();
                }

                out.putNextEntry(new ZipEntry("FS20_MIGRATION_REPORT.txt"));
                out.write(analysisReport.getBytes("UTF-8"));
                out.closeEntry();
                out.finish();
                out.close();
                zip.close();

                runOnUiThread(() -> {
                    if (progressBar != null) progressBar.setProgress(100);
                    if (progressText != null)
                        progressText.setText("Готовність: 100%");
                    if (statusText != null)
                        statusText.setText("ZIP зі звітом збережено.");
                    Toast.makeText(this, "Експорт завершено",
                            Toast.LENGTH_LONG).show();
                });

            } catch (Exception ex) {
                runOnUiThread(() -> {
                    if (statusText != null)
                        statusText.setText("Помилка експорту ZIP.");
                    Toast.makeText(this, "Не вдалося зберегти файл",
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void showCategory(String title, String description) {
        startScreen(title);
        content.addView(makeButton("←  ГОЛОВНЕ МЕНЮ", () -> showHome()));
        content.addView(text(description, 15, WHITE));
        content.addView(text(analysisReport, 13, GRAY));
    }

    private void showTextures() {
        startScreen("ТЕКСТУРИ");
        content.addView(makeButton("←  ГОЛОВНЕ МЕНЮ", () -> showHome()));
        content.addView(text("Показує кількість знайдених текстур.", 14, WHITE));
        content.addView(text(analysisReport, 13, GRAY));
        content.addView(text("Перегляд DDS ще не реалізований.", 13, GRAY));
    }

    private void showFiles() {
        startScreen("МОЇ ФАЙЛИ");
        content.addView(makeButton("←  ГОЛОВНЕ МЕНЮ", () -> showHome()));
        content.addView(text("Останній вибраний файл:", 15, WHITE));
        content.addView(text(selectedName.isEmpty() ?
                "Файлів ще немає" : selectedName, 14, GRAY));
        content.addView(text("Вибір ZIP-файлів виконується через Android.",
                13, GRAY));
    }

    private void showSettings() {
        startScreen("НАЛАШТУВАННЯ");
        content.addView(makeButton("←  ГОЛОВНЕ МЕНЮ", () -> showHome()));
        content.addView(text("Elmers FS19 → FS20 Converter", 17, WHITE));
        content.addView(text("Версія: 4.6", 14, GRAY));
        content.addView(text("Автор: Vova Graf", 14, GRAY));

        content.addView(makeButton("ПРО ПРОГРАМУ", () ->
                new AlertDialog.Builder(this)
                        .setTitle("Elmers FS19 → FS20 Converter")
                        .setMessage("Версія 4.6\nАвтор: Vova Graf\n\n" +
                                "Програма аналізує ZIP-файли та створює звіт. " +
                                "Повна автоматична конвертація FS19 у FS20 " +
                                "ще розробляється.")
                        .setPositiveButton("ЗАКРИТИ", null)
                        .show()));
    }
}
