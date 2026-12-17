
package com.fs19fs20.converter;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {

    private static final int PICK_ZIP = 10;
    private static final int SAVE_ZIP = 11;

    private final int BG = Color.rgb(12, 18, 13);
    private final int CARD = Color.rgb(25, 35, 26);
    private final int GREEN = Color.rgb(153, 235, 65);
    private final int WHITE = Color.rgb(240, 245, 238);
    private final int MUTED = Color.rgb(170, 185, 165);

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private Uri selectedZip;
    private String selectedFileName = "";
    private String report = "";

    private TextView status;
    private TextView fileInfo;
    private Button analyzeButton;
    private Button saveButton;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(28), dp(20), dp(24));
        scroll.addView(layout);

        layout.addView(text(
                "VOVA GRAF  •  ANDROID TOOL",
                12, GREEN, true));

        TextView title = text(
                "FS19 → FS20", 32, WHITE, true);
        title.setPadding(0, dp(10), 0, 0);
        layout.addView(title);

        TextView subtitle = text(
                "MOD ANALYZER 3.0",
                14, GREEN, true);
        subtitle.setPadding(0, dp(5), 0, dp(18));
        layout.addView(subtitle);

        TextView description = text(
                "Аналіз техніки, причепів, обладнання, "
                + "будівель і карт Farming Simulator 19. "
                + "Створення звіту для підготовки до FS20.",
                15, MUTED, false);
        description.setPadding(0, 0, 0, dp(20));
        layout.addView(description);

        LinearLayout fileCard = card(layout);

        fileCard.addView(text(
                "ВИБРАНИЙ ZIP-АРХІВ",
                12, GREEN, true));

        fileInfo = text(
                "Файл ще не вибрано",
                15, WHITE, false);
        fileInfo.setPadding(0, dp(10), 0, 0);
        fileCard.addView(fileInfo);

        addButton(layout, "ВИБРАТИ ZIP-АРХІВ",
                v -> chooseZip());

        addSectionTitle(layout, "ІНСТРУМЕНТИ");

        analyzeButton = addButton(
                layout, "ПРОАНАЛІЗУВАТИ МОД",
                v -> analyzeZip());

        saveButton = addButton(
                layout, "ЗБЕРЕГТИ ZIP ЗІ ЗВІТОМ",
                v -> saveZip());

        addSectionTitle(layout, "РЕЗУЛЬТАТ АНАЛІЗУ");

        LinearLayout resultCard = card(layout);

        resultCard.addView(text(
                "СТАТУС ПРОГРАМИ",
                12, GREEN, true));

        status = text(
                "Очікування вибору ZIP-архіву.",
                14, WHITE, false);
        status.setPadding(0, dp(10), 0, 0);
        resultCard.addView(status);

        Button about = makeButton("ПРО ПРОГРАМУ", false);
        about.setOnClickListener(v -> showAbout());

        LinearLayout.LayoutParams aboutParams =
                new LinearLayout.LayoutParams(-1, dp(52));
        aboutParams.setMargins(0, dp(20), 0, dp(12));
        layout.addView(about, aboutParams);

        TextView footer = text(
                "Розроблено Vova Graf  •  Версія 3.0",
                12, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(12), 0, dp(8));
        layout.addView(footer);

        setContentView(scroll);
    }

    private void chooseZip() {
        Intent intent =
                new Intent(Intent.ACTION_OPEN_DOCUMENT);

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");

        startActivityForResult(intent, PICK_ZIP);
    }

    private String getDisplayName(Uri uri) {
        Cursor cursor = null;

        try {
            cursor = getContentResolver().query(
                    uri, null, null, null, null);

            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME);

                if (index >= 0) {
                    return cursor.getString(index);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }

        String path = uri.getLastPathSegment();
        return path == null ? "ZIP-архів" : path;
    }

    private boolean isValidZip(Uri uri) {
        try {
            InputStream input =
                    getContentResolver().openInputStream(uri);

            if (input == null) return false;

            try (ZipInputStream zip =
                         new ZipInputStream(input)) {
                return zip.getNextEntry() != null;
            }
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        Uri uri = data.getData();
        if (uri == null) return;

        if (requestCode == PICK_ZIP) {
            String name = getDisplayName(uri);

            if (!name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
                toast("Вибери файл із розширенням .zip");
                return;
            }

            if (!isValidZip(uri)) {
                toast("Не вдалося перевірити ZIP-архів.");
                return;
            }

            try {
                int flags = data.getFlags()
                        & Intent.FLAG_GRANT_READ_URI_PERMISSION;
                getContentResolver()
                        .takePersistableUriPermission(uri, flags);
            } catch (Exception ignored) {
            }

            selectedZip = uri;
            selectedFileName = name;
            report = "";

            fileInfo.setText(name);
            status.setText(
                    "Архів вибрано. Можна запускати аналіз.");

            toast("ZIP-архів успішно вибрано!");

        } else if (requestCode == SAVE_ZIP) {
            exportZip(uri);
        }
    }

    private void analyzeZip() {
        if (selectedZip == null) {
            toast("Спочатку вибери ZIP-архів.");
            return;
        }

        setBusy(true, "Аналіз архіву...");

        final Uri source = selectedZip;
        final String fileName = selectedFileName;

        executor.execute(() -> {
            try {
                int total = 0;
                int xml = 0;
                int i3d = 0;
                int lua = 0;
                int textures = 0;

                boolean vehicles = false;
                boolean trailers = false;
                boolean implementsFound = false;
                boolean buildings = false;
                boolean mapFiles = false;

                StringBuilder names = new StringBuilder();

                InputStream input =
                        getContentResolver().openInputStream(source);

                if (input == null) {
                    throw new Exception("Не вдалося відкрити ZIP.");
                }

                try (ZipInputStream zip =
                             new ZipInputStream(input)) {

                    ZipEntry entry;

                    while ((entry = zip.getNextEntry()) != null) {

                        if (!entry.isDirectory()) {
                            total++;

                            String name = entry.getName();
                            String lower =
                                    name.toLowerCase(Locale.ROOT);

                            if (lower.endsWith(".xml")) xml++;
                            if (lower.endsWith(".i3d")) i3d++;
                            if (lower.endsWith(".lua")) lua++;

                            if (lower.endsWith(".png")
                                    || lower.endsWith(".dds")
                                    || lower.endsWith(".jpg")
                                    || lower.endsWith(".jpeg")
                                    || lower.endsWith(".tga")) {
                                textures++;
                            }

                            if (containsAny(lower,
                                    "vehicle", "vehicles",
                                    "tractor", "combine",
                                    "harvester")) {
                                vehicles = true;
                            }

                            if (containsAny(lower,
                                    "trailer", "trailers",
                                    "truck", "semi")) {
                                trailers = true;
                            }

                            if (containsAny(lower,
                                    "implement", "implements",
                                    "cultivator", "plow",
                                    "seeder", "sprayer")) {
                                implementsFound = true;
                            }

                            if (containsAny(lower,
                                    "placeable", "placeables",
                                    "building", "buildings")) {
                                buildings = true;
                            }

                            if (containsAny(lower,
                                    "map.i3d", "map.xml",
                                    "maps/", "map/",
                                    "terrain", "densitymap",
                                    "farmlands")) {
                                mapFiles = true;
                            }

                            if (names.length() < 5000) {
                                names.append(name).append("\n");
                            }
                        }

                        zip.closeEntry();
                    }
                }

                StringBuilder categories = new StringBuilder();

                addCategory(categories, vehicles,
                        "Трактори та комбайни");

                addCategory(categories, trailers,
                        "Вантажівки та причепи");

                addCategory(categories, implementsFound,
                        "Обладнання та інструменти");

                addCategory(categories, buildings,
                        "Будівлі та об'єкти");

                addCategory(categories, mapFiles,
                        "Можлива карта");

                if (categories.length() == 0) {
                    categories.append(
                            "Тип мода автоматично не визначено.\n");
                }

                String result =
                        "ЗВІТ АНАЛІЗУ МОДА 3.0\n\n"
                        + "Файл: " + fileName + "\n"
                        + "Усього файлів: " + total + "\n\n"
                        + "ТИПИ МОДА:\n"
                        + categories + "\n"
                        + "СТАТИСТИКА:\n"
                        + "XML: " + xml + "\n"
                        + "I3D: " + i3d + "\n"
                        + "Lua: " + lua + "\n"
                        + "Текстури: " + textures + "\n\n"
                        + "СПИСОК ФАЙЛІВ:\n"
                        + names + "\n"
                        + "ПЕРЕВІРКА:\n"
                        + "Визначення типу мода виконано "
                        + "за назвами файлів і папок.\n"
                        + "Виявлення карти є попереднім "
                        + "і не гарантує її повноту.\n"
                        + "Сумісність із FS20 не підтверджена. "
                        + "Потрібна окрема перевірка файлів "
                        + "і тестування в грі.\n";

                runOnUiThread(() -> {
                    report = result;
                    status.setText(result);
                    setBusy(false, null);
                    toast("Аналіз завершено!");
                });

            } catch (Exception e) {
                showError("Помилка аналізу: " + errorMessage(e));
            }
        });
    }

    private boolean containsAny(String value, String... words) {
        for (String word : words) {
            if (value.contains(word)) return true;
        }
        return false;
    }

    private void addCategory(
            StringBuilder result,
            boolean found,
            String title) {

        if (found) {
            result.append("• ")
                    .append(title)
                    .append("\n");
        }
    }

    private void saveZip() {
        if (selectedZip == null || report.isEmpty()) {
            toast("Спочатку вибери та проаналізуй мод.");
            return;
        }

        Intent intent =
                new Intent(Intent.ACTION_CREATE_DOCUMENT);

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(
                Intent.EXTRA_TITLE,
                "FS20_prepared_mod.zip");

        startActivityForResult(intent, SAVE_ZIP);
    }

    private void exportZip(Uri destination) {
        if (selectedZip == null || report.isEmpty()) {
            toast("Спочатку проаналізуй архів.");
            return;
        }

        setBusy(true, "Збереження ZIP...");

        final Uri source = selectedZip;
        final String reportCopy = report;

        executor.execute(() -> {
            try {
                InputStream input =
                        getContentResolver().openInputStream(source);

                if (input == null) {
                    throw new Exception("Не вдалося прочитати ZIP.");
                }

                OutputStream output =
                        getContentResolver().openOutputStream(destination);

                if (output == null) {
                    input.close();
                    throw new Exception("Не вдалося створити файл.");
                }

                try (ZipInputStream zin =
                             new ZipInputStream(input);
                     ZipOutputStream zout =
                             new ZipOutputStream(output)) {

                    ZipEntry entry;
                    byte[] buffer = new byte[8192];

                    while ((entry = zin.getNextEntry()) != null) {
                        String name = entry.getName();

                        if (name.equalsIgnoreCase(
                                "FS20_MIGRATION_REPORT.txt")) {
                            zin.closeEntry();
                            continue;
                        }

                        ZipEntry newEntry = new ZipEntry(name);
                        zout.putNextEntry(newEntry);

                        if (!entry.isDirectory()) {
                            int count;

                            while ((count = zin.read(buffer)) != -1) {
                                if (count > 0) {
                                    zout.write(buffer, 0, count);
                                }
                            }
                        }

                        zout.closeEntry();
                        zin.closeEntry();
                    }

                    zout.putNextEntry(new ZipEntry(
                            "FS20_MIGRATION_REPORT.txt"));

                    zout.write(reportCopy.getBytes(
                            StandardCharsets.UTF_8));

                    zout.closeEntry();
                    zout.finish();
                }

                runOnUiThread(() -> {
                    setBusy(false, null);
                    status.setText(
                            "Копію ZIP зі звітом збережено!");
                    toast("Файл успішно збережено!");
                });

            } catch (Exception e) {
                showError("Помилка збереження: "
                        + errorMessage(e));
            }
        });
    }

    private void setBusy(boolean busy, String message) {
        if (analyzeButton == null || saveButton == null) return;

        analyzeButton.setEnabled(!busy);
        saveButton.setEnabled(!busy);

        if (busy && message != null) {
            status.setText(message);
        }
    }

    private void showError(String message) {
        runOnUiThread(() -> {
            setBusy(false, null);
            status.setText(message);
            toast(message);
        });
    }

    private String errorMessage(Exception e) {
        String message = e.getMessage();

        if (message == null || message.trim().isEmpty()) {
            return e.getClass().getSimpleName();
        }

        return message;
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle("FS19 → FS20 Converter")
                .setMessage(
                        "Версія: 3.0\n\n"
                        + "Автор і розробник: Vova Graf\n\n"
                        + "Аналіз техніки, обладнання, "
                        + "будівель і можливих карт.\n\n"
                        + "Створення ZIP-копії зі звітом.\n\n"
                        + "Автоматична конвертація "
                        + "ще розробляється."
                )
                .setPositiveButton("Зрозуміло", null)
                .show();
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(16), dp(16), dp(16));
        box.setBackground(round(CARD, 18));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, dp(14));
        parent.addView(box, params);

        return box;
    }

    private Button addButton(
            LinearLayout parent,
            String label,
            View.OnClickListener listener) {

        Button button = makeButton(label, true);
        button.setOnClickListener(listener);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(56));
        params.setMargins(0, 0, 0, dp(12));
        parent.addView(button, params);

        return button;
    }

    private Button makeButton(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(13);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);

        if (primary) {
            button.setTextColor(Color.rgb(15, 25, 12));
            button.setBackground(round(GREEN, 14));
        } else {
            button.setTextColor(GREEN);
            button.setBackground(round(CARD, 14));
        }

        return button;
    }

    private void addSectionTitle(
            LinearLayout layout, String label) {

        TextView heading = text(label, 12, GREEN, true);
        heading.setPadding(0, dp(12), 0, dp(12));
        layout.addView(heading);
    }

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold) {

        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return view;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(
                this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
