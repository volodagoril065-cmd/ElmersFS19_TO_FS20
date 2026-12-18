
package com.fs19fs20.converter;

import android.content.Context;
import android.net.Uri;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class ModConverter {

    private static final int MAX_FILE_SIZE = 8 * 1024 * 1024;

    private ModConverter() {
    }

    public static String analyze(Context context, Uri uri) {

        if (context == null || uri == null) {
            return "ПОМИЛКА: файл мода не вибрано.";
        }

        Set<String> files = new HashSet<>();
        Set<String> missing = new LinkedHashSet<>();
        Set<String> duplicates = new LinkedHashSet<>();
        Set<String> xmlErrors = new LinkedHashSet<>();

        ArrayList<String> inspectPaths = new ArrayList<>();
        ArrayList<byte[]> inspectContents = new ArrayList<>();

        int totalFiles = 0;
        int xmlCount = 0;
        int i3dCount = 0;
        int textureCount = 0;
        int luaCount = 0;
        int audioCount = 0;
        int otherCount = 0;
        int oversizedFiles = 0;

        String modDescVersion = "не знайдено";
        String modAuthor = "не вказано";

        boolean zipOpened = false;
        boolean modDescFound = false;

        try {
            InputStream input =
                    context.getContentResolver().openInputStream(uri);

            if (input == null) {
                return "ПОМИЛКА: неможливо відкрити файл.";
            }

            try (ZipInputStream zip = new ZipInputStream(input)) {

                ZipEntry entry;

                while ((entry = zip.getNextEntry()) != null) {

                    if (entry.isDirectory()) {
                        zip.closeEntry();
                        continue;
                    }

                    String path = normalize(entry.getName());

                    if (path.isEmpty()
                            || path.startsWith("../")
                            || path.equals("..")) {
                        zip.closeEntry();
                        continue;
                    }

                    zipOpened = true;
                    totalFiles++;

                    String lower = path.toLowerCase(Locale.ROOT);

                    if (!files.add(lower)) {
                        duplicates.add(path);
                    }

                    if (lower.endsWith(".xml")) {

                        xmlCount++;

                        byte[] content =
                                readLimited(zip, MAX_FILE_SIZE);

                        if (content == null) {
                            oversizedFiles++;
                        } else {
                            inspectPaths.add(path);
                            inspectContents.add(content);

                            if (lower.equals("moddesc.xml")
                                    || lower.endsWith("/moddesc.xml")) {

                                String[] info = readModDesc(content);

                                modDescVersion = info[0];
                                modAuthor = info[1];
                                modDescFound = true;

                                if (info[2] != null) {
                                    xmlErrors.add(
                                            "modDesc.xml: " + info[2]
                                    );
                                }
                            }
                        }

                    } else if (lower.endsWith(".i3d")) {

                        i3dCount++;

                        byte[] content =
                                readLimited(zip, MAX_FILE_SIZE);

                        if (content == null) {
                            oversizedFiles++;
                        } else {
                            inspectPaths.add(path);
                            inspectContents.add(content);
                        }

                    } else {

                        if (isTexture(lower)) {
                            textureCount++;

                        } else if (lower.endsWith(".lua")) {
                            luaCount++;

                        } else if (lower.endsWith(".wav")
                                || lower.endsWith(".ogg")
                                || lower.endsWith(".mp3")) {
                            audioCount++;

                        } else {
                            otherCount++;
                        }
                    }

                    zip.closeEntry();
                }
            }

        } catch (Exception e) {
            return "ПОМИЛКА ЧИТАННЯ ZIP:\n" + safeMessage(e);
        }

        if (!zipOpened) {
            return "ПОМИЛКА: архів порожній або має неправильний формат.";
        }

        for (int i = 0; i < inspectPaths.size(); i++) {

            checkXmlReferences(
                    inspectPaths.get(i),
                    inspectContents.get(i),
                    files,
                    missing,
                    xmlErrors
            );
        }

        StringBuilder report = new StringBuilder();

        report.append("ELMERS FS19 → FS20\n");
        report.append("CONVERTER 6.0\n");
        report.append("AUTO CHECK 1.1\n\n");

        report.append("ЗАГАЛЬНА ПЕРЕВІРКА МОДА\n\n");

        report.append("Файлів в архіві: ")
                .append(totalFiles).append("\n");

        report.append("XML-файлів: ")
                .append(xmlCount).append("\n");

        report.append("I3D-моделей: ")
                .append(i3dCount).append("\n");

        report.append("Текстур: ")
                .append(textureCount).append("\n");

        report.append("Lua-скриптів: ")
                .append(luaCount).append("\n");

        report.append("Аудіофайлів: ")
                .append(audioCount).append("\n");

        report.append("Інших файлів: ")
                .append(otherCount).append("\n\n");

        report.append("ІНФОРМАЦІЯ ПРО МОД\n");

        report.append("modDesc знайдено: ")
                .append(modDescFound ? "ТАК" : "НІ")
                .append("\n");

        report.append("Версія modDesc: ")
                .append(modDescVersion).append("\n");

        report.append("Автор: ")
                .append(modAuthor).append("\n\n");

        report.append("ПЕРЕВІРКА ZIP\n");

        report.append("Дублікатів файлів: ")
                .append(duplicates.size()).append("\n");

        report.append("Завеликих файлів для аналізу: ")
                .append(oversizedFiles).append("\n");

        if (!duplicates.isEmpty()) {
            report.append("\nДУБЛІКАТИ:\n");

            for (String item : duplicates) {
                report.append("- ").append(item).append("\n");
            }
        }

        report.append("\nПЕРЕВІРКА XML ТА I3D\n");

        report.append("Помилок читання: ")
                .append(xmlErrors.size()).append("\n");

        for (String item : xmlErrors) {
            report.append("- ").append(item).append("\n");
        }

        report.append("\nПЕРЕВІРКА ЗАЛЕЖНОСТЕЙ\n");

        report.append("Відсутніх файлів: ")
                .append(missing.size()).append("\n");

        if (missing.isEmpty()) {
            report.append(
                    "Не знайдено очевидних відсутніх файлів.\n"
            );
        } else {
            for (String item : missing) {
                report.append("- ").append(item).append("\n");
            }
        }

        report.append("\nПЕРЕВІРКА LUA\n");

        report.append("Знайдено скриптів: ")
                .append(luaCount).append("\n");

        if (luaCount > 0) {
            report.append(
                    "УВАГА: API та спеціалізації Lua потребують "
                    + "окремої перевірки сумісності з FS20 V8.\n"
            );
        } else {
            report.append("Lua-скрипти не знайдені.\n");
        }

        report.append("\nРЕЗУЛЬТАТ AUTO CHECK\n");

        if (!modDescFound) {
            report.append("ПОМИЛКА: modDesc.xml не знайдено.\n");

        } else if (!xmlErrors.isEmpty()) {
            report.append("ПОТРІБНЕ ВИПРАВЛЕННЯ XML/I3D.\n");

        } else if (!missing.isEmpty()) {
            report.append("ПОТРІБНА ПЕРЕВІРКА ЗАЛЕЖНОСТЕЙ.\n");

        } else if (!duplicates.isEmpty()) {
            report.append("ПОТРІБНА ПЕРЕВІРКА ZIP.\n");

        } else {
            report.append("СТРУКТУРНУ ПЕРЕВІРКУ ПРОЙДЕНО.\n");
        }

        if (oversizedFiles > 0) {
            report.append(
                    "УВАГА: частину великих XML/I3D не вдалося перевірити.\n"
            );
        }

        report.append("\nВАЖЛИВО:\n");

        report.append(
                "Це автоматична статична перевірка файлів. "
                + "Вона не запускає мод у грі та не підтверджує "
                + "повну сумісність із Farming Simulator 20 V8.\n"
        );

        return report.toString();
    }

    private static byte[] readLimited(
            InputStream input,
            int maxSize) throws Exception {

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        byte[] buffer = new byte[8192];

        int total = 0;
        int count;
        boolean tooLarge = false;

        while ((count = input.read(buffer)) != -1) {

            total += count;

            if (total > maxSize) {
                tooLarge = true;
            }

            if (!tooLarge) {
                output.write(buffer, 0, count);
            }
        }

        if (tooLarge) {
            return null;
        }

        return output.toByteArray();
    }

    private static String[] readModDesc(byte[] content) {

        String version = "не знайдено";
        String author = "не вказано";
        String error = null;

        try {
            XmlPullParser parser = Xml.newPullParser();

            parser.setInput(
                    new ByteArrayInputStream(content),
                    "UTF-8"
            );

            int event = parser.getEventType();

            while (event != XmlPullParser.END_DOCUMENT) {

                if (event == XmlPullParser.START_TAG
                        && "modDesc".equals(parser.getName())) {

                    String value = parser.getAttributeValue(
                            null,
                            "descVersion"
                    );

                    if (value != null) {
                        version = value;
                    }
                }

                if (event == XmlPullParser.START_TAG
                        && "author".equals(parser.getName())) {

                    String value = parser.nextText();

                    if (value != null && !value.trim().isEmpty()) {
                        author = value.trim();
                    }
                }

                event = parser.next();
            }

        } catch (Exception e) {
            error = "помилка читання modDesc";
        }

        return new String[]{version, author, error};
    }

    private static void checkXmlReferences(
            String xmlPath,
            byte[] content,
            Set<String> files,
            Set<String> missing,
            Set<String> errors) {

        try {
            XmlPullParser parser = Xml.newPullParser();

            parser.setInput(
                    new ByteArrayInputStream(content),
                    "UTF-8"
            );

            int event = parser.getEventType();

            while (event != XmlPullParser.END_DOCUMENT) {

                if (event == XmlPullParser.START_TAG) {

                    for (int i = 0;
                         i < parser.getAttributeCount(); i++) {

                        String value = parser.getAttributeValue(i);

                        if (isFileReference(value)) {

                            checkReference(
                                    xmlPath,
                                    value,
                                    files,
                                    missing
                            );
                        }
                    }
                }

                event = parser.next();
            }

        } catch (Exception e) {
            errors.add("Не вдалося прочитати: " + xmlPath);
        }
    }

    private static boolean isFileReference(String value) {

        if (value == null || value.trim().isEmpty()) {
            return false;
        }

        String path = value.trim().toLowerCase(Locale.ROOT);

        if (path.startsWith("$")
                || isExternalGamePath(path)) {
            return false;
        }

        return path.endsWith(".i3d")
                || path.endsWith(".xml")
                || isTexture(path)
                || path.endsWith(".lua")
                || path.endsWith(".wav")
                || path.endsWith(".ogg")
                || path.endsWith(".mp3")
                || path.endsWith(".shapes");
    }

    private static boolean isTexture(String path) {

        return path.endsWith(".dds")
                || path.endsWith(".png")
                || path.endsWith(".jpg")
                || path.endsWith(".jpeg")
                || path.endsWith(".tga");
    }

    private static void checkReference(
            String xmlPath,
            String reference,
            Set<String> files,
            Set<String> missing) {

        String ref = normalize(reference);

        if (ref.isEmpty() || ref.startsWith("$")) {
            return;
        }

        String lowerRef = ref.toLowerCase(Locale.ROOT);

        if (isExternalGamePath(lowerRef)) {
            return;
        }

        int slash = xmlPath.lastIndexOf('/');

        String directory = "";

        if (slash >= 0) {
            directory = xmlPath.substring(0, slash);
        }

        String relative = resolvePath(directory, ref);
        String rootPath = resolvePath("", ref);

        if (relative == null && rootPath == null) {
            return;
        }

        if (relative != null
                && files.contains(relative.toLowerCase(Locale.ROOT))) {
            return;
        }

        if (rootPath != null
                && files.contains(rootPath.toLowerCase(Locale.ROOT))) {
            return;
        }

        if (relative != null
                && isExternalGamePath(relative.toLowerCase(Locale.ROOT))) {
            return;
        }

        String reportPath = relative != null ? relative : rootPath;

        if (reportPath != null) {
            missing.add(reportPath);
        }
    }

    private static String resolvePath(
            String directory,
            String reference) {

        String combined;

        if (reference.startsWith("/")) {
            combined = reference.substring(1);
        } else if (directory == null || directory.isEmpty()) {
            combined = reference;
        } else {
            combined = directory + "/" + reference;
        }

        String normalized = normalize(combined);

        if (normalized.isEmpty()
                || normalized.equals("..")
                || normalized.startsWith("../")) {
            return null;
        }

        return normalized;
    }

    private static boolean isExternalGamePath(String path) {

        String value = path;

        while (value.startsWith("../")) {
            value = value.substring(3);
        }

        return value.startsWith("data/")
                || value.equals("data")
                || value.startsWith("shared/")
                || value.equals("shared")
                || value.startsWith("vehicles/")
                || value.equals("vehicles");
    }

    private static String normalize(String path) {

        if (path == null) {
            return "";
        }

        String value = path.replace('\\', '/').trim();

        while (value.contains("//")) {
            value = value.replace("//", "/");
        }

        String[] parts = value.split("/");
        ArrayList<String> result = new ArrayList<>();

        for (String part : parts) {

            if (part.isEmpty() || ".".equals(part)) {
                continue;
            }

            if ("..".equals(part)) {

                if (!result.isEmpty()
                        && !"..".equals(
                        result.get(result.size() - 1))) {

                    result.remove(result.size() - 1);

                } else {
                    result.add("..");
                }

            } else {
                result.add(part);
            }
        }

        StringBuilder normalized = new StringBuilder();

        for (String part : result) {

            if (normalized.length() > 0) {
                normalized.append('/');
            }

            normalized.append(part);
        }

        return normalized.toString();
    }

    private static String safeMessage(Exception e) {

        String message = e.getMessage();

        if (message == null || message.trim().isEmpty()) {
            return "невідома помилка";
        }

        return message;
    }
}
