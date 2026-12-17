
package com.fs19fs20.converter;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {
    private static final int PICK_ZIP = 10;
    private static final int SAVE_ZIP = 11;
    private Uri selectedZip;
    private String report = "";
    private TextView status;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 40, 32, 32);

        TextView title = new TextView(this);
        title.setText("FS19 → FS20 Converter");
        title.setTextSize(24);
        layout.addView(title);

        TextView info = new TextView(this);
        info.setText("Аналіз ZIP-архівів модів FS19 та створення копії зі звітом.");
        info.setTextSize(16);
        layout.addView(info);

        Button choose = new Button(this);
        choose.setText("Вибрати ZIP-архів FS19");
        choose.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/zip");
            startActivityForResult(i, PICK_ZIP);
        });
        layout.addView(choose);

        Button analyze = new Button(this);
        analyze.setText("Проаналізувати архів");
        analyze.setOnClickListener(v -> analyzeZip());
        layout.addView(analyze);

        Button export = new Button(this);
        export.setText("Зберегти копію зі звітом");
        export.setOnClickListener(v -> {
            if (selectedZip == null || report.isEmpty()) {
                toast("Спочатку вибери та проаналізуй ZIP.");
                return;
            }
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/zip");
            i.putExtra(Intent.EXTRA_TITLE, "FS19_analyzed_copy.zip");
            startActivityForResult(i, SAVE_ZIP);
        });
        layout.addView(export);

        status = new TextView(this);
        status.setText("Очікування вибору архіву.");
        status.setTextSize(15);
        layout.addView(status);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(layout);
        setContentView(scroll);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == PICK_ZIP) {
            selectedZip = data.getData();
            status.setText("Архів вибрано. Натисни «Проаналізувати архів».");
        } else if (requestCode == SAVE_ZIP) {
            exportZip(data.getData());
        }
    }

    private void analyzeZip() {
        if (selectedZip == null) {
            toast("Спочатку вибери ZIP-архів.");
            return;
        }

        int total = 0, xml = 0, i3d = 0, lua = 0, textures = 0;
        StringBuilder names = new StringBuilder();

        try (InputStream in = getContentResolver().openInputStream(selectedZip);
             ZipInputStream zip = new ZipInputStream(in)) {

            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.isDirectory()) {
                    total++;
                    String name = entry.getName().toLowerCase();

                    if (name.endsWith(".xml")) xml++;
                    if (name.endsWith(".i3d")) i3d++;
                    if (name.endsWith(".lua")) lua++;
                    if (name.endsWith(".png") || name.endsWith(".dds")
                            || name.endsWith(".jpg") || name.endsWith(".jpeg")
                            || name.endsWith(".tga")) textures++;

                    if (names.length() < 4000) {
                        names.append(entry.getName()).append("\n");
                    }
                }
                zip.closeEntry();
            }

            report = "ЗВІТ АНАЛІЗУ FS19\n\n"
                    + "Усього файлів: " + total + "\n"
                    + "XML: " + xml + "\n"
                    + "I3D: " + i3d + "\n"
                    + "Lua: " + lua + "\n"
                    + "Текстури: " + textures + "\n\n"
                    + "Список файлів:\n" + names
                    + "\nУвага: це аналіз архіву, а не повна автоматична конвертація у FS20.\n";

            status.setText(report);

        } catch (Exception e) {
            toast("Помилка читання ZIP: " + e.getMessage());
        }
    }

    private void exportZip(Uri destination) {
        try (InputStream in = getContentResolver().openInputStream(selectedZip);
             ZipInputStream zin = new ZipInputStream(in);
             OutputStream out = getContentResolver().openOutputStream(destination);
             ZipOutputStream zout = new ZipOutputStream(out)) {

            ZipEntry entry;
            byte[] buffer = new byte[8192];

            while ((entry = zin.getNextEntry()) != null) {
                if (entry.getName().equals("FS20_MIGRATION_REPORT.txt")) {
                    zin.closeEntry();
                    continue;
                }

                zout.putNextEntry(new ZipEntry(entry.getName()));

                if (!entry.isDirectory()) {
                    int n;
                    while ((n = zin.read(buffer)) > 0) {
                        zout.write(buffer, 0, n);
                    }
                }

                zout.closeEntry();
                zin.closeEntry();
            }

            zout.putNextEntry(new ZipEntry("FS20_MIGRATION_REPORT.txt"));
            zout.write(report.getBytes("UTF-8"));
            zout.closeEntry();
            zout.finish();

            toast("Копію зі звітом збережено.");

        } catch (Exception e) {
            toast("Помилка експорту: " + e.getMessage());
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
