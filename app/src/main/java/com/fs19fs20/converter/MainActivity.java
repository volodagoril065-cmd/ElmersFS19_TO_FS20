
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
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.Enumeration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private static final int REQUEST_OPEN_ZIP = 1001;
    private static final int REQUEST_SAVE_REPORT = 1002;

    private LinearLayout root;
    private LinearLayout content;
    private TextView statusText;
    private TextView reportText;

    private File selectedZip;
    private String lastReport = "";

    private final int BG = Color.rgb(15, 15, 15);
    private final int PANEL = Color.rgb(29, 29, 29);
    private final int RED = Color.rgb(210, 35, 35);
    private final int WHITE = Color.WHITE;
    private final int GREY = Color.rgb(180, 180, 180);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildInterface();
    }

    private void buildInterface() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(16), dp(16), dp(16));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        TextView title = makeText(
                "ELMERS FS19 → FS20",
                25, WHITE, true
        );
        title.setGravity(Gravity.CENTER);
        content.addView(title, matchWrap());

        TextView subtitle = makeText(
                "АНАЛІЗАТОР МОДІВ",
                14, RED, true
        );
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(5), 0, dp(20));
        content.addView(subtitle, matchWrap());

        addButton("Вибрати ZIP-мод", this::chooseZip);
        addButton("Перевірити мод", this::analyzeSelected);
        addButton("Зберегти звіт", this::saveReport);
        addButton("Мої файли", this::showSelectedFile);
        addButton("Про програму", this::showAbout);

        statusText = makeText(
                "Очікування ZIP-файлу",
                15, GREY, false
        );
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(0, dp(18), 0, dp(12));
        content.addView(statusText, matchWrap());

        TextView reportTitle = makeText(
                "ЗВІТ ПЕРЕВІРКИ",
                18, RED, true
        );
        reportTitle.setPadding(0, dp(12), 0, dp(10));
        content.addView(reportTitle, matchWrap());

        reportText = makeText(
                "Тут з'явиться результат перевірки ZIP-моду.",
                13, WHITE, false
        );
        reportText.setPadding(dp(12), dp(12), dp(12), dp(12));
        reportText.setBackground(roundBackground(PANEL, 12));
        content.addView(reportText, matchWrap());

        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                -1, 0, 1
        ));

        setContentView(root);
    }

    private void addButton(String text, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(WHITE);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(roundBackground(RED, 12));
        button.setPadding(dp(12), dp(8), dp(12), dp(8));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(54));
        params.setMargins(0, dp(6), 0, dp(6));

        content.addView(button, params);
        button.setOnClickListener(v -> action.run());
    }

    private TextView makeText(
            String value, int size, int color, boolean bold) {

        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        if (bold) {
            text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return text;
    }

    private GradientDrawable roundBackground(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private void chooseZip() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("application/zip");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            startActivityForResult(intent, REQUEST_OPEN_ZIP);
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Не вдалося відкрити вибір файлу",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) {
            return;
        }

        if (requestCode == REQUEST_OPEN_ZIP) {
            Uri uri = data.getData();

            if (uri != null) {
                copySelectedFile(uri);
            }
        }

        if (requestCode == REQUEST_SAVE_REPORT) {
            Uri uri = data.getData();

            if (uri != null) {
                writeReport(uri);
            }
        }
    }

    private void copySelectedFile(Uri uri) {
        try {
            File destination = new File(
                    getCacheDir(),
                    "selected_mod.zip"
            );

            InputStream input =
                    getContentResolver().openInputStream(uri);

            if (input == null) {
                throw new Exception("Не вдалося прочитати файл");
            }

            FileOutputStream output =
                    new FileOutputStream(destination);

            byte[] buffer = new byte[8192];
            int count;

            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }

            input.close();
            output.close();

            selectedZip = destination;

            statusText.setText(
                    "Вибрано файл: " + destination.getName()
            );

            reportText.setText(
                    "ZIP-файл вибрано. Натисни «Перевірити мод»."
            );

            Toast.makeText(
                    this,
                    "ZIP-файл завантажено",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {
            showError("Помилка відкриття ZIP: " + e.getMessage());
        }
    }

    private void analyzeSelected() {
        if (selectedZip == null || !selectedZip.exists()) {
            Toast.makeText(
                    this,
                    "Спочатку вибери ZIP-мод",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        statusText.setText("Виконується перевірка...");

        try {
            lastReport = analyzeZip(selectedZip);

            reportText.setText(lastReport);
            statusText.setText("Перевірку завершено");

        } catch (Exception e) {
            statusText.setText("Помилка перевірки");
            showError("Не вдалося перевірити ZIP: " + e.getMessage());
        }
    }

    private String analyzeZip(File file) throws Exception {
        StringBuilder report = new StringBuilder();

        Set<String> archiveFiles = new HashSet<>();
        ArrayList<String> sourceFiles = new ArrayList<>();
        ArrayList<String> missingFiles = new ArrayList<>();
        ArrayList<String> warnings = new ArrayList<>();

        int xmlCount = 0;
        int i3dCount = 0;
        int otherCount = 0;

        ZipFile zip = new ZipFile(file);

        Enumeration<? extends ZipEntry> entries =
                zip.entries();

        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();

            if (entry.isDirectory()) {
                continue;
            }

            String path = normalizePath(entry.getName());
            archiveFiles.add(path);

            String lower = path.toLowerCase(Locale.ROOT);

            if (lower.endsWith(".xml")) {
                xmlCount++;
                sourceFiles.add(path);
            } else if (lower.endsWith(".i3d")) {
                i3dCount++;
                sourceFiles.add(path);
            } else {
                otherCount++;
            }
        }

        for (String source : sourceFiles) {
            ZipEntry entry = zip.getEntry(source);

            if (entry == null) {
                continue;
            }

            String text = readEntry(zip, entry);

            if (text == null) {
                warnings.add(
                        "Не вдалося прочитати: " + source
                );
                continue;
            }

            findReferences(
                    source,
                    text,
                    archiveFiles,
                    missingFiles
            );
        }

        zip.close();

        report.append("ELMERS FS19 → FS20\n");
        report.append("==============================\n\n");

        report.append("ФАЙЛ: ")
                .append(file.getName())
                .append("\n\n");

        report.append("СТАТИСТИКА ZIP\n");
        report.append("------------------------------\n");
        report.append("XML-файлів: ")
                .append(xmlCount).append("\n");
        report.append("I3D-файлів: ")
                .append(i3dCount).append("\n");
        report.append("Інших файлів: ")
                .append(otherCount).append("\n");
        report.append("Усього файлів: ")
                .append(archiveFiles.size()).append("\n\n");

        report.append("ПЕРЕВІРКА ПОСИЛАНЬ\n");
        report.append("------------------------------\n");

        if (missingFiles.isEmpty()) {
            report.append("Не знайдено відсутніх посилань.\n");
        } else {
            report.append("Можливо відсутні файли: ")
                    .append(missingFiles.size())
                    .append("\n\n");

            for (String missing : missingFiles) {
                report.append("• ")
                        .append(missing)
                        .append("\n");
            }
        }

        if (!warnings.isEmpty()) {
            report.append("\nПОПЕРЕДЖЕННЯ\n");
            report.append("------------------------------\n");

            for (String warning : warnings) {
                report.append("• ")
                        .append(warning)
                        .append("\n");
            }
        }

        report.append("\nВАЖЛИВО\n");
        report.append("------------------------------\n");
        report.append(
                "Цей звіт показує результати статичного аналізу ZIP, XML та I3D.\n"
        );
        report.append(
                "Він не підтверджує повну сумісність моду з FS20 і не виконує автоматичну конвертацію всіх моделей та текстур.\n"
        );
        report.append(
                "Перед використанням моду потрібна перевірка в грі.\n"
        );

        return report.toString();
    }

    private void findReferences(
            String source,
            String text,
            Set<String> archiveFiles,
            ArrayList<String> missingFiles) {

        Pattern pattern = Pattern.compile(
                "[\"']([^\"']+\\.(?:png|dds|jpg|jpeg|tga|i3d|xml|grle|gdm|shapes|wav|ogg|i3d\\.shapes))[\"']",
                Pattern.CASE_INSENSITIVE
        );

        Matcher matcher = pattern.matcher(text);

        while (matcher.find()) {
            String reference = matcher.group(1);

            if (reference == null) {
                continue;
            }

            reference = reference.trim();

            if (reference.isEmpty()
                    || reference.contains("://")
                    || reference.startsWith("$")) {
                continue;
            }

            String resolved = resolveReference(
                    source,
                    reference
            );

            if (!isPresent(resolved, archiveFiles)) {
                String item = source + " → " + reference;

                if (!missingFiles.contains(item)) {
                    missingFiles.add(item);
                }
            }
        }
    }

    private String resolveReference(
            String source,
            String reference) {

        String ref = reference.replace('\\', '/');

        while (ref.startsWith("./")) {
            ref = ref.substring(2);
        }

        String folder = "";

        int index = source.lastIndexOf('/');

        if (index >= 0) {
            folder = source.substring(0, index + 1);
        }

        return normalizePath(folder + ref);
    }

    private boolean isPresent(
            String expected,
            Set<String> archiveFiles) {

        if (archiveFiles.contains(expected)) {
            return true;
        }

        String withoutRoot = expected;

        while (withoutRoot.startsWith("../")) {
            withoutRoot = withoutRoot.substring(3);
        }

        if (archiveFiles.contains(withoutRoot)) {
            return true;
        }

        for (String file : archiveFiles) {
            if (file.equals(withoutRoot)) {
                return true;
            }
        }

        return false;
    }

    private String normalizePath(String path) {
        String value = path.replace('\\', '/');

        ArrayList<String> parts = new ArrayList<>();

        for (String part : value.split("/")) {
            if (part.isEmpty() || part.equals(".")) {
                continue;
            }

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
            if (result.length() > 0) {
                result.append("/");
            }

            result.append(part);
        }

        return result.toString();
    }

    private String readEntry(
            ZipFile zip,
            ZipEntry entry) throws Exception {

        InputStream input = zip.getInputStream(entry);
        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        byte[] buffer = new byte[8192];
        int count;

        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }

        input.close();

        return new String(
                output.toByteArray(),
                StandardCharsets.UTF_8
        );
    }

    private void saveReport() {
        if (lastReport == null || lastReport.isEmpty()) {
            Toast.makeText(
                    this,
                    "Спочатку перевір ZIP-мод",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        Intent intent = new Intent(
                Intent.ACTION_CREATE_DOCUMENT
        );

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(
                Intent.EXTRA_TITLE,
                "FS20_MIGRATION_REPORT.txt"
        );

        startActivityForResult(
                intent,
                REQUEST_SAVE_REPORT
        );
    }

    private void writeReport(Uri uri) {
        try {
            OutputStream output =
                    getContentResolver().openOutputStream(uri);

            if (output == null) {
                throw new Exception("Не вдалося створити файл");
            }

            output.write(
                    lastReport.getBytes(StandardCharsets.UTF_8)
            );

            output.close();

            Toast.makeText(
                    this,
                    "Звіт збережено",
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {
            showError("Помилка збереження: " + e.getMessage());
        }
    }

    private void showSelectedFile() {
        if (selectedZip == null) {
            new AlertDialog.Builder(this)
                    .setTitle("Мої файли")
                    .setMessage("ZIP-мод ще не вибрано.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Вибраний файл")
                .setMessage(selectedZip.getName())
                .setPositiveButton("OK", null)
                .show();
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle("Про програму")
                .setMessage(
                        "ELMERS FS19 → FS20 Converter\n\n" +
                        "Інструмент для аналізу ZIP-модів Farming Simulator 19.\n\n" +
                        "Можливості цієї версії:\n" +
                        "• Вибір ZIP-файлу\n" +
                        "• Аналіз XML та I3D\n" +
                        "• Пошук посилань на файли\n" +
                        "• Перевірка наявності файлів\n" +
                        "• Збереження звіту\n\n" +
                        "Автоматична повна конвертація ще потребує окремої реалізації."
                )
                .setPositiveButton("Зрозуміло", null)
                .show();
    }

    private void showError(String message) {
        new AlertDialog.Builder(this)
                .setTitle("Помилка")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}
