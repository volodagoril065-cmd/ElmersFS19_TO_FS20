
package com.fs19fs20.converter;

import android.content.Context;
import android.net.Uri;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class ModConverter {

    private static final String TARGET_DESC_VERSION = "43";
    private static final int MAX_MODDESC_SIZE = 2 * 1024 * 1024;

    private ModConverter() {
    }

    private static class ModInfo {
        String version = "не знайдено";
        String author = "не вказано";
        int specializations;
        int sourceFiles;
        int vehicleTypes;
        String error;
    }

    public static String analyze(Context context, Uri uri) {

        if (context == null || uri == null) {
            return "ПОМИЛКА: файл не вибрано.";
        }

        int total = 0;
        int xml = 0;
        int i3d = 0;
        int shapes = 0;
        int textures = 0;
        int lua = 0;
        int audio = 0;
        int other = 0;

        int large = 0;
        int duplicates = 0;

        boolean zipOpened = false;
        byte[] modDescData = null;

        Set<String> files = new HashSet<>();

        try {
            InputStream input =
                    context.getContentResolver().openInputStream(uri);

            if (input == null) {
                return "ПОМИЛКА: неможливо відкрити файл.";
            }

            try (ZipInputStream zip = new ZipInputStream(input)) {

                ZipEntry entry;

                while ((entry = zip.getNextEntry()) != null) {

                    String rawName = entry.getName();

                    if (!isSafeEntryName(rawName)) {
                        zip.closeEntry();
                        continue;
                    }

                    String path = normalize(rawName);

                    if (path.isEmpty()) {
                        zip.closeEntry();
                        continue;
                    }

                    if (entry.isDirectory()) {
                        zip.closeEntry();
                        continue;
                    }

                    zipOpened = true;
                    total++;

                    String lower = path.toLowerCase(Locale.ROOT);

                    if (!files.add(lower)) {
                        duplicates++;
                        zip.closeEntry();
                        continue;
                    }

                    if (lower.equals("moddesc.xml")) {

                        modDescData = readLimited(
                                zip, MAX_MODDESC_SIZE);

                        if (modDescData == null) {
                            large++;
                        }

                    } else {

                        String ext = extension(lower);

                        switch (ext) {
                            case ".xml":
                                xml++;
                                break;

                            case ".i3d":
                                i3d++;
                                break;

                            case ".shapes":
                                shapes++;
                                break;

                            case ".dds":
                            case ".png":
                            case ".jpg":
                            case ".jpeg":
                            case ".tga":
                                textures++;
                                break;

                            case ".lua":
                                lua++;
                                break;

                            case ".wav":
                            case ".ogg":
                            case ".mp3":
                                audio++;
                                break;

                            default:
                                other++;
                                break;
                        }
                    }

                    zip.closeEntry();
                }
            }

        } catch (Exception e) {
            return "ПОМИЛКА ZIP: " + safeMessage(e);
        }

        if (!zipOpened) {
            return "ПОМИЛКА: архів порожній або неправильний.";
        }

        StringBuilder report = new StringBuilder();

        report.append("ELMERS FS19 → FS20\n");
        report.append("CONVERTER 6.0\n");
        report.append("AUTO SCANNER\n\n");

        report.append("ЗАГАЛЬНА ІНФОРМАЦІЯ\n");
        report.append("Файлів: ").append(total).append("\n");
        report.append("XML: ").append(xml).append("\n");
        report.append("I3D: ").append(i3d).append("\n");
        report.append("SHAPES: ").append(shapes).append("\n");
        report.append("Текстур: ").append(textures).append("\n");
        report.append("Lua: ").append(lua).append("\n");
        report.append("Аудіо: ").append(audio).append("\n");
        report.append("Інших: ").append(other).append("\n\n");

        report.append("ПЕРЕВІРКА ZIP\n");
        report.append("Дублікатів: ").append(duplicates).append("\n");
        report.append("Великих файлів: ").append(large).append("\n\n");

        report.append("ІНФОРМАЦІЯ ПРО МОД\n");

        if (modDescData == null) {

            report.append("modDesc.xml: НЕ ЗНАЙДЕНО\n");

        } else {

            ModInfo info = readModDesc(modDescData);

            report.append("modDesc.xml: ЗНАЙДЕНО\n");
            report.append("descVersion: ")
                    .append(info.version).append("\n");
            report.append("Автор: ")
                    .append(info.author).append("\n");
            report.append("Спеціалізацій: ")
                    .append(info.specializations).append("\n");
            report.append("Source files: ")
                    .append(info.sourceFiles).append("\n");
            report.append("Типів техніки: ")
                    .append(info.vehicleTypes).append("\n");

            if (info.error != null) {
                report.append("Помилка XML: ")
                        .append(info.error).append("\n");
            }
        }

        report.append("\nАНАЛІЗ СУМІСНОСТІ\n");

        if (lua > 0) {
            report.append("Знайдено Lua. Потрібна перевірка API FS20.\n");
        }

        if (i3d > 0) {
            report.append("Знайдено I3D. Потрібна перевірка моделей.\n");
        }

        if (shapes > 0) {
            report.append("Знайдено SHAPES. Файли збережуться.\n");
        }

        if (modDescData == null) {
            report.append("Конвертація неможлива без modDesc.xml.\n");
        } else {
            report.append(
                    "Профіль modDesc.xml: цільова descVersion 43.\n");
        }

        report.append("\nВАЖЛИВО\n");
        report.append(
                "Аналіз не підтверджує повну сумісність із FS20. "
                + "Lua, I3D, фізика, шейдери та спеціалізації "
                + "потребують окремої адаптації.\n"
        );

        return report.toString();
    }

    public static void createZip(
            Context context,
            Uri sourceUri,
            OutputStream destination) throws Exception {

        if (context == null || sourceUri == null
                || destination == null) {

            throw new Exception(
                    "Не вказано файл або місце збереження.");
        }

        // Спочатку перевіряємо modDesc.xml.
        byte[] originalModDesc =
                findModDesc(context, sourceUri);

        if (originalModDesc == null) {
            throw new Exception(
                    "У моді не знайдено modDesc.xml.");
        }

        byte[] convertedModDesc =
                convertModDesc(originalModDesc);

        InputStream source =
                context.getContentResolver()
                        .openInputStream(sourceUri);

        if (source == null) {
            throw new Exception("Не вдалося відкрити ZIP.");
        }

        try (ZipInputStream zip = new ZipInputStream(source);
             ZipOutputStream output =
                     new ZipOutputStream(destination)) {

            Set<String> added = new HashSet<>();

            byte[] buffer = new byte[8192];

            ZipEntry entry;

            while ((entry = zip.getNextEntry()) != null) {

                String rawName = entry.getName();

                if (!isSafeEntryName(rawName)) {
                    zip.closeEntry();
                    continue;
                }

                String name = normalize(rawName);

                if (name.isEmpty()) {
                    zip.closeEntry();
                    continue;
                }

                String key = name.toLowerCase(Locale.ROOT);

                if (!added.add(key)) {
                    zip.closeEntry();
                    continue;
                }

                ZipEntry newEntry = new ZipEntry(name);

                if (entry.getTime() >= 0) {
                    newEntry.setTime(entry.getTime());
                }

                output.putNextEntry(newEntry);

                if (!entry.isDirectory()) {

                    if (key.equals("moddesc.xml")) {

                        output.write(convertedModDesc);

                    } else {

                        int count;

                        while ((count = zip.read(buffer)) != -1) {
                            output.write(buffer, 0, count);
                        }
                    }
                }

                output.closeEntry();
                zip.closeEntry();
            }

            output.finish();
        }
    }

    private static byte[] findModDesc(
            Context context, Uri uri) throws Exception {

        InputStream input =
                context.getContentResolver().openInputStream(uri);

        if (input == null) {
            throw new Exception("Не вдалося відкрити архів.");
        }

        try (ZipInputStream zip = new ZipInputStream(input)) {

            ZipEntry entry;

            while ((entry = zip.getNextEntry()) != null) {

                if (!isSafeEntryName(entry.getName())) {
                    zip.closeEntry();
                    continue;
                }

                String name = normalize(entry.getName());

                if (!entry.isDirectory()
                        && name.equalsIgnoreCase("modDesc.xml")) {

                    byte[] data =
                            readLimited(zip, MAX_MODDESC_SIZE);

                    if (data == null) {
                        throw new Exception(
                                "modDesc.xml завеликий.");
                    }

                    return data;
                }

                zip.closeEntry();
            }
        }

        return null;
    }

    private static byte[] convertModDesc(byte[] original)
            throws Exception {

        String xml = new String(
                original, StandardCharsets.UTF_8);

        Pattern pattern = Pattern.compile(
                "(<modDesc\\b[^>]*\\bdescVersion\\s*=\\s*[\"'])"
                        + "([^\"']+)"
                        + "([\"'])",
                Pattern.CASE_INSENSITIVE
        );

        Matcher matcher = pattern.matcher(xml);

        if (!matcher.find()) {
            throw new Exception(
                    "Не знайдено descVersion у modDesc.xml.");
        }

        String oldVersion = matcher.group(2);

        if (!oldVersion.matches("\\d+")) {
            throw new Exception(
                    "Невідомий формат descVersion: " + oldVersion);
        }

        String replacement =
                matcher.group(1)
                        + TARGET_DESC_VERSION
                        + matcher.group(3);

        String converted = matcher.replaceFirst(
                Matcher.quoteReplacement(replacement));

        return converted.getBytes(StandardCharsets.UTF_8);
    }

    private static ModInfo readModDesc(byte[] data) {

        ModInfo info = new ModInfo();

        try {
            XmlPullParser parser = Xml.newPullParser();

            parser.setInput(
                    new ByteArrayInputStream(data), "UTF-8");

            boolean insideSpecializations = false;
            boolean insideVehicleTypes = false;

            int event = parser.getEventType();

            while (event != XmlPullParser.END_DOCUMENT) {

                if (event == XmlPullParser.START_TAG) {

                    String tag = parser.getName();

                    if ("modDesc".equals(tag)) {

                        String value = parser.getAttributeValue(
                                null, "descVersion");

                        if (value != null) {
                            info.version = value;
                        }
                    }

                    if ("author".equals(tag)) {

                        String value = parser.nextText();

                        if (value != null
                                && !value.trim().isEmpty()) {
                            info.author = value.trim();
                        }
                    }

                    if ("specializations".equals(tag)) {
                        insideSpecializations = true;
                    }

                    if ("vehicleTypes".equals(tag)) {
                        insideVehicleTypes = true;
                    }

                    if (insideSpecializations
                            && "specialization".equals(tag)) {
                        info.specializations++;
                    }

                    if (insideVehicleTypes && "type".equals(tag)) {
                        info.vehicleTypes++;
                    }

                    if ("sourceFile".equals(tag)) {
                        info.sourceFiles++;
                    }

                } else if (event == XmlPullParser.END_TAG) {

                    if ("specializations".equals(parser.getName())) {
                        insideSpecializations = false;
                    }

                    if ("vehicleTypes".equals(parser.getName())) {
                        insideVehicleTypes = false;
                    }
                }

                event = parser.next();
            }

        } catch (Exception e) {
            info.error = "не вдалося прочитати modDesc.xml";
        }

        return info;
    }

    private static byte[] readLimited(
            InputStream input, int maxSize) throws Exception {

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        byte[] buffer = new byte[8192];

        int total = 0;
        int count;

        while ((count = input.read(buffer)) != -1) {

            total += count;

            if (total > maxSize) {
                return null;
            }

            output.write(buffer, 0, count);
        }

        return output.toByteArray();
    }

    private static boolean isSafeEntryName(String name) {

        if (name == null || name.isEmpty()) {
            return false;
        }

        String value = name.replace('\\', '/');

        if (value.startsWith("/")
                || value.startsWith("\\")
                || value.indexOf('\0') >= 0
                || value.matches("^[A-Za-z]:.*")) {
            return false;
        }

        String[] parts = value.split("/");

        for (String part : parts) {
            if ("..".equals(part)) {
                return false;
            }
        }

        return true;
    }

    private static String normalize(String path) {

        if (path == null) {
            return "";
        }

        String value = path.replace('\\', '/').trim();

        while (value.contains("//")) {
            value = value.replace("//", "/");
        }

        while (value.startsWith("./")) {
            value = value.substring(2);
        }

        return value;
    }

    private static String extension(String path) {

        int index = path.lastIndexOf('.');

        if (index < 0) {
            return "";
        }

        return path.substring(index);
    }

    private static String safeMessage(Exception e) {

        String message = e.getMessage();

        if (message == null || message.trim().isEmpty()) {
            return "невідома помилка";
        }

        return message;
    }
}
