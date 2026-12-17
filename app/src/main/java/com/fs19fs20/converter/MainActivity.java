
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

    private LinearLayout root;
    private LinearLayout content;
    private TextView statusText;
    private TextView fileText;
    private TextView resultText;
    private TextView progressText;
    private ProgressBar progressBar;

    private Uri selectedZip;
    private String selectedName = "";
    private String analysisReport = "Аналіз ще не виконаний.";
    private final ArrayList<String> detectedFiles = new ArrayList<String>();

    private final int BG = Color.rgb(22, 24, 25);
    private final int PANEL = Color.rgb(38, 41, 42);
    private final int RED = Color.rgb(190, 35, 35);
    private final int WHITE = Color.WHITE;
    private final int GRAY = Color.rgb(185, 190, 190);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showHome();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(12, 10, 12, 10);
        return t;
    }

    private Button makeButton(String title, Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextColor(WHITE);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(shape(RED, 12));
        b.setPadding(12, 12, 12, 12);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 6, 0, 6);
        b.setLayoutParams(p);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void startScreen(String title) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(16, 12, 16, 20);

        TextView heading = text("ELMERS  |  " + title, 22, WHITE);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setGravity(Gravity.CENTER);
        heading.setBackground(shape(PANEL, 14));
        content.addView(heading);

        scroll.addView(content);
        root.addView(scroll);
        setContentView(root);
    }

    private void addPanel(String title, String description) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(12, 10, 12, 10);
        panel.setBackground(shape(PANEL, 12));

        TextView name = text(title, 17, WHITE);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        panel.addView(name);
        panel.addView(text(description, 13, GRAY));

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 8, 0, 8);
        content.addView(panel, p);
    }

    private void showHome() {
        startScreen("FS19 → FS20 CONVERTER 4.0");

        TextView author = text("VOVA GRAF  •  FARMING SIMULATOR TOOLS",
                12, GRAY);
        author.setGravity(Gravity.CENTER);
        content.addView(author);

        addPanel("CASE IH", "Інструменти для роботи з модами та картами Farming Simulator.");

        content.addView(makeButton("КОНВЕРТАЦІЯ", () -> showConverter()));
        content.addView(makeButton("КАРТИ", () -> showCategory("Карти",
                "Тут відображатиметься інформація про знайдені карти.")));
        content.addView(makeButton("ТЕХНІКА", () -> showCategory("Техніка",
                "Тут відображатиметься інформація про знайдену техніку.")));
        content.addView(makeButton("ТЕКСТУРИ", () -> showTextures()));
        content.addView(makeButton("МОЇ ФАЙЛИ", () -> showFiles()));
        content.addView(makeButton("НАЛАШТУВАННЯ", () -> showSettings()));

        TextView footer = text("Версія 4.0  |  Автор: Vova Graf",
                12, GRAY);
        footer.setGravity(Gravity.CENTER);
        content.addView(footer);
    }

    private void showConverter() {
        startScreen("КОНВЕРТАЦІЯ");

        content.addView(makeButton("← ГОЛОВНЕ МЕНЮ", () -> showHome()));

        fileText = text("Файл не вибрано", 14, WHITE);
        content.addView(fileText);

        content.addView(makeButton("ВИБРАТИ ZIP-ФАЙЛ", () -> pickZip()));

        content.addView(makeButton("АНАЛІЗУВАТИ МОД", () -> analyzeZip()));

        progressBar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        content.addView(progressBar);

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

            if (fileText != null) {
                fileText.setText("Вибрано: " + selectedName);
            }
            Toast.makeText(this, "Файл вибрано", Toast.LENGTH_SHORT).show();
        }

        if (requestCode == SAVE_ZIP) {
            exportZip(uri);
        }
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
            int total = 0;
            int xml = 0, i3d = 0, lua = 0, textures = 0;
            boolean map = false, vehicle = false;
            ArrayList<String> names = new ArrayList<String>();

            try {
                InputStream first = getContentResolver()
                        .openInputStream(selectedZip);
                ZipInputStream countZip = new ZipInputStream(
                        new BufferedInputStream(first));

                ZipEntry e;
                while ((e = countZip.getNextEntry()) != null) {
                    total++;
                    countZip.closeEntry();
                }
                countZip.close();

                InputStream second = getContentResolver()
                        .openInputStream(selectedZip);
                ZipInputStream zip = new ZipInputStream(
                        new BufferedInputStream(second));

                int done = 0;

                while ((e = zip.getNextEntry()) != null) {
                    String name = e.getName().toLowerCase(Locale.ROOT);
                    done++;

                    if (name.endsWith(".xml")) xml++;
                    if (name.endsWith(".i3d")) i3d++;
                    if (name.endsWith(".lua")) lua++;

                    if (name.endsWith(".dds") ||
                            name.endsWith(".png") ||
                            name.endsWith(".jpg") ||
                            name.endsWith(".jpeg")) {
                        textures++;
                    }

                    if (name.contains("map") ||
                            name.contains("terrain") ||
                            name.contains("farmland")) {
                        map = true;
                    }

                    if (name.contains("vehicle") ||
                            name.contains("tractor") ||
                            name.contains("truck")) {
                        vehicle = true;
                    }

                    if (names.size() < 300) names.add(e.getName());

                    int percent = total == 0 ? 100 :
                            (int) (done * 100.0 / total);
                    final int value = percent;

                    runOnUiThread(() -> {
                        if (progressBar != null) {
                            progressBar.setProgress(value);
                            progressText.setText("Готовність: " + value + "%");
                        }
                    });

                    zip.closeEntry();
                }
                zip.close();

                final String report =
                        "АНАЛІЗ ZIP-ФАЙЛУ\n\n" +
                        "Файл: " + selectedName + "\n" +
                        "Кількість елементів: " + total + "\n" +
                        "XML: " + xml + "\n" +
                        "I3D: " + i3d + "\n" +
                        "LUA: " + lua + "\n" +
                        "Текстури: " + textures + "\n\n" +
                        "Ймовірна карта: " + (map ? "Так" : "Не виявлено") +
                        "\nЙмовірна техніка: " +
                        (vehicle ? "Так" : "Не виявлено") +
                        "\n\nУВАГА: це попередній аналіз структури ZIP. " +
                        "Сумісність із FS20 не підтверджена.";

                detectedFiles.clear();
                detectedFiles.addAll(names);
                analysisReport = report;

                runOnUiThread(() -> {
                    if (resultText != null) resultText.setText(report);
                    if (statusText != null) statusText.setText("Аналіз завершено.");
                    if (progressBar != null) progressBar.setProgress(100);
                    if (progressText != null) progressText.setText("Готовність: 100%");
                });

            } catch (Exception ex) {
                runOnUiThread(() -> {
                    if (statusText != null) {
                        statusText.setText("Помилка читання ZIP-файлу.");
                    }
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
                InputStream input = getContentResolver()
                        .openInputStream(selectedZip);
                ZipInputStream zip = new ZipInputStream(
                        new BufferedInputStream(input));

                OutputStream output = getContentResolver()
                        .openOutputStream(destination);
                ZipOutputStream out = new ZipOutputStream(
                        new BufferedOutputStream(output));

                ZipEntry entry;
                byte[] buffer = new byte[8192];
                int count;
                int done = 0;

                while ((entry = zip.getNextEntry()) != null) {
                    String name = entry.getName();

                    if (!name.equals("FS20_MIGRATION_REPORT.txt")) {
                        ZipEntry copy = new ZipEntry(name);
                        out.putNextEntry(copy);

                        while ((count = zip.read(buffer)) != -1) {
                            out.write(buffer, 0, count);
                        }

                        out.closeEntry();
                    }

                    done++;
                    final int value = Math.min(95, done);
                    runOnUiThread(() -> {
                        if (progressBar != null) {
                            progressBar.setProgress(value);
                        }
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
                    if (progressText != null) progressText.setText("Готовність: 100%");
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

    private void showCategory(String title, String description) {
        startScreen(title.toUpperCase(Locale.ROOT));
        content.addView(makeButton("← ГОЛОВНЕ МЕНЮ", () -> showHome()));

        content.addView(text(description, 15, WHITE));

        if (analysisReport.contains("АНАЛІЗ ZIP-ФАЙЛУ")) {
            content.addView(text(analysisReport, 13, GRAY));
        } else {
            content.addView(text("Спочатку виконай аналіз ZIP-файлу.",
                    14, GRAY));
        }
    }

    private void showTextures() {
        startScreen("ТЕКСТУРИ");
        content.addView(makeButton("← ГОЛОВНЕ МЕНЮ", () -> showHome()));

        content.addView(text(
                "Розділ текстур показує кількість знайдених файлів. " +
                "Перегляд PNG та JPG буде доступний у наступному етапі.",
                14, WHITE));

        content.addView(text(analysisReport, 13, GRAY));

        content.addView(text(
                "DDS: потрібна окрема підтримка декодування. " +
                "Зараз перегляд DDS не реалізований.",
                13, GRAY));
    }

    private void showFiles() {
        startScreen("МОЇ ФАЙЛИ");
        content.addView(makeButton("← ГОЛОВНЕ МЕНЮ", () -> showHome()));

        content.addView(text("Останній вибраний файл:", 15, WHITE));
        content.addView(text(
                selectedName.isEmpty() ? "Файлів ще немає" : selectedName,
                14, GRAY));
        content.addView(text(
                "Файли відкриваються через системний вибір документів Android.",
                13, GRAY));
    }

    private void showSettings() {
        startScreen("НАЛАШТУВАННЯ");
        content.addView(makeButton("← ГОЛОВНЕ МЕНЮ", () -> showHome()));

        content.addView(text("Elmers FS19 → FS20 Converter", 17, WHITE));
        content.addView(text("Версія: 4.0", 14, GRAY));
        content.addView(text("Автор: Vova Graf", 14, GRAY));

        content.addView(makeButton("ПРО ПРОГРАМУ", () ->
                new AlertDialog.Builder(this)
                        .setTitle("Elmers FS19 → FS20 Converter")
                        .setMessage("Версія 4.0\nАвтор: Vova Graf\n\n" +
                                "Програма аналізує ZIP-файли та створює звіт. " +
                                "Повна автоматична конвертація FS19 у FS20 " +
                                "ще розробляється.")
                        .setPositiveButton("ЗАКРИТИ", null)
                        .show()));
    }
}
