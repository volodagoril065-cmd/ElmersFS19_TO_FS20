
package com.fs19fs20.converter;

import android.content.Context;
import android.net.Uri;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class ModConverter {

    private static final int MAX_FILE_SIZE = 8 * 1024 * 1024;

    private ModConverter() {
    }

    public static String analyze(Context context, Uri uri) {

        if (context == null || uri == null) {
            return "ПОМИЛКА: файл не вибрано.";
        }

        Set<String> files = new HashSet<>();
        Set<String> duplicates = new LinkedHashSet<>();
        Set<String> missing = new LinkedHashSet<>();
        Set<String> errors = new LinkedHashSet<>();

        ArrayList<String> paths = new ArrayList<>();
        ArrayList<byte[]> contents = new ArrayList<>();

        int total = 0;
        int xml = 0;
        int i3d = 0;
        int textures = 0;
        int lua = 0;
        int audio = 0;
        int other = 0;
        int large = 0;

        int tractors = 0;
        int combines = 0;
        int trucks = 0;
        int trailers = 0;
        int equipment = 0;

        String version = "не знайдено";
        String author = "не вказано";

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

                    if (!isSafePath(path)) {
                        zip.closeEntry();
                        continue;
                    }

                    zipOpened = true;
                    total++;

                    String lower = path.toLowerCase(Locale.ROOT);

                    if (!files.add(lower)) {
                        duplicates.add(path);
                    }

                    if (isXml(lower) || lower.endsWith(".i3d")) {

                        byte[] data = readLimited(zip, MAX_FILE_SIZE);

                        if (data == null) {
                            large++;
                        } else {
                            paths.add(path);
                            contents.add(data);

                            String content = new String(
                                    data,
                                    java.nio.charset.StandardCharsets.UTF_8
                            ).toLowerCase(Locale.ROOT);

                            if (lower.endsWith(".xml")) {
                                xml++;

                                if (lower.equals("moddesc.xml")
                                        || lower.endsWith("/moddesc.xml")) {

                                    String[] info = readModDesc(data);

                                    version = info[0];
                                    author = info[1];
                                    modDescFound = true;

                                    if (info[2] != null) {
                                        errors.add(
                                                "modDesc.xml: " + info[2]);
                                    }
                                }

                                String category =
                                        detectCategory(lower, content);

                                if ("TRACTOR".equals(category)) {
                                    tractors++;
                                } else if ("COMBINE".equals(category)) {
                                    combines++;
                                } else if ("TRUCK".equals(category)) {
                                    trucks++;
                                } else if ("TRAILER".equals(category)) {
                                    trailers++;
                                } else if ("EQUIPMENT".equals(category)) {
                                    equipment++;
                                }
                            } else {
                                i3d++;
                            }
                        }

                    } else if (isTexture(lower)) {
                        textures++;

                    } else if (lower.endsWith(".lua")) {
                        lua++;

                    } else if (lower.endsWith(".wav")
                            || lower.endsWith(".ogg")
                            || lower.endsWith(".mp3")) {
                        audio++;

                    } else {
                        other++;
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

        for (int i = 0; i < paths.size(); i++) {
            checkReferences(
                    paths.get(i),
                    contents.get(i),
                    files,
                    missing,
                    errors
            );
        }

        StringBuilder report = new StringBuilder();

        report.append("ELMERS FS19 → FS20\n");
        report.append("CONVERTER 6.0\n");
        report.append("AUTO SCANNER\n\n");

        report.append("ЗАГАЛЬНА ІНФОРМАЦІЯ\n");
        report.append("Файлів: ").append(total).append("\n");
        report.append("XML: ").append(xml).append("\n");
        report.append("I3D: ").append(i3d).append("\n");
        report.append("Текстур: ").append(textures).append("\n");
        report.append("Lua: ").append(lua).append("\n");
        report.append("Аудіо: ").append(audio).append("\n");
        report.append("Інших: ").append(other).append("\n\n");

        report.append("ВИЗНАЧЕННЯ ТЕХНІКИ\n");
        report.append("Тракторів: ").append(tractors).append("\n");
        report.append("Комбайнів: ").append(combines).append("\n");
        report.append("Вантажівок: ").append(trucks).append("\n");
        report.append("Причепів: ").append(trailers).append("\n");
        report.append("Обладнання: ").append(equipment).append("\n\n");

        report.append("ІНФОРМАЦІЯ ПРО МОД\n");
        report.append("modDesc: ")
                .append(modDescFound ? "ЗНАЙДЕНО" : "НЕ ЗНАЙДЕНО")
                .append("\n");
        report.append("descVersion: ").append(version).append("\n");
        report.append("Автор: ").append(author).append("\n\n");

        report.append("ПЕРЕВІРКА ZIP\n");
        report.append("Дублікатів: ").append(duplicates.size()).append("\n");
        report.append("Великих файлів: ").append(large).append("\n");

        for (String item : duplicates) {
            report.append("Дублікат: ").append(item).append("\n");
        }

        report.append("\nПЕРЕВІРКА XML / I3D\n");
        report.append("Помилок читання: ")
                .append(errors.size()).append("\n");

        for (String item : errors) {
            report.append(item).append("\n");
        }

        report.append("\nПЕРЕВІРКА ЗАЛЕЖНОСТЕЙ\n");
        report.append("Підозрілих посилань: ")
                .append(missing.size()).append("\n");

        for (String item : missing) {
            report.append("Не знайдено: ").append(item).append("\n");
        }

        report.append("\nПЕРЕВІРКА LUA\n");
        report.append("Скриптів: ").append(lua).append("\n");

        if (lua > 0) {
            report.append(
                    "Потрібна перевірка сумісності Lua API FS20.\n");
        }

        report.append("\nРЕЗУЛЬТАТ\n");

        if (!modDescFound) {
            report.append("ПОМИЛКА: відсутній modDesc.xml.\n");
        } else if (!errors.isEmpty()) {
            report.append("ПОТРІБНО ПЕРЕВІРИТИ XML/I3D.\n");
        } else if (!missing.isEmpty()) {
            report.append("ПОТРІБНО ПЕРЕВІРИТИ ЗАЛЕЖНОСТІ.\n");
        } else {
            report.append("СТРУКТУРНУ ПЕРЕВІРКУ ПРОЙДЕНО.\n");
        }

        if (large > 0) {
            report.append("Частину великих файлів не перевірено.\n");
        }

        report.append("\nВАЖЛИВО\n");
        report.append(
                "Визначення техніки виконується за назвами "
                + "файлів і вмістом XML. Це не підтверджує "
                + "сумісність із FS20. Автоматичне перетворення "
                + "Lua, I3D та фізики поки не виконується.\n"
        );

        return report.toString();
    }

    private static String detectCategory(
            String path, String content) {

        String value = (path + " " + content)
                .toLowerCase(Locale.ROOT);

        if (containsAny(value, "combine", "harvester",
                "mähdrescher", "комбайн")) {
            return "COMBINE";
        }

        if (containsAny(value, "tractor", "трактор",
                "trekker")) {
            return "TRACTOR";
        }

        if (containsAny(value, "truck", "lorry",
                "вантажівка")) {
            return "TRUCK";
        }

        if (containsAny(value, "trailer", "прицеп",
                "причіп")) {
            return "TRAILER";
        }

        if (containsAny(value, "implement", "plough",
                "cultivator", "seeder", "mower",
                "sprayer", "equipment", "обладнання")) {
            return "EQUIPMENT";
        }

        return "UNKNOWN";
    }

    private static boolean containsAny(
            String text, String... words) {

        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }

        return false;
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

        InputStream source =
                context.getContentResolver().openInputStream(sourceUri);

        if (source == null) {
            throw new Exception("Не вдалося відкрити ZIP.");
        }

        try (ZipInputStream zip = new ZipInputStream(source);
             ZipOutputStream output = new ZipOutputStream(destination)) {

            Set<String> added = new HashSet<>();
            byte[] buffer = new byte[8192];
            ZipEntry entry;

            while ((entry = zip.getNextEntry()) != null) {

                String name = normalize(entry.getName());

                if (!isSafePath(name)) {
                    zip.closeEntry();
                    continue;
                }

                String key = name.toLowerCase(Locale.ROOT);

                if (!added.add(key)) {
                    zip.closeEntry();
                    continue;
                }

                ZipEntry copy = new ZipEntry(name);

                if (entry.getTime() >= 0) {
                    copy.setTime(entry.getTime());
                }

                output.putNextEntry(copy);

                if (!entry.isDirectory()) {
                    int count;

                    while ((count = zip.read(buffer)) != -1) {
                        output.write(buffer, 0, count);
                    }
                }

                output.closeEntry();
                zip.closeEntry();
            }

            output.finish();
        }
    }

    private static boolean isXml(String path) {
        return path.endsWith(".xml");
    }

    private static boolean isSafePath(String path) {

        if (path == null || path.isEmpty()) {
            return false;
        }

        if (path.startsWith("/") || path.startsWith("../")) {
            return false;
        }

        return !path.equals("..")
                && !path.contains("/../")
                && !path.contains("\\");
    }

    private static byte[] readLimited(
            InputStream input, int maxSize) throws Exception {

        ByteArrayOutputStream output = new ByteArrayOutputStream();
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

    private static String[] readModDesc(byte[] data) {

        String version = "не знайдено";
        String author = "не вказано";
        String error = null;

        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(
                    new ByteArrayInputStream(data), "UTF-8");

            int event = parser.getEventType();

            while (event != XmlPullParser.END_DOCUMENT) {

                if (event == XmlPullParser.START_TAG) {

                    if ("modDesc".equals(parser.getName())) {
                        String value = parser.getAttributeValue(
                                null, "descVersion");

                        if (value != null) {
                            version = value;
                        }
                    }

                    if ("author".equals(parser.getName())) {
                        String value = parser.nextText();

                        if (value != null
                                && !value.trim().isEmpty()) {
                            author = value.trim();
                        }
                    }
                }

                event = parser.next();
            }

        } catch (Exception e) {
            error = "помилка читання XML";
        }

        return new String[]{version, author, error};
    }

    private static void checkReferences(
            String xmlPath,
            byte[] data,
            Set<String> files,
            Set<String> missing,
            Set<String> errors) {

        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(
                    new ByteArrayInputStream(data), "UTF-8");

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

        if (path.startsWith("$") || isExternalGamePath(path)) {
            return false;
        }

        return path.endsWith(".xml")
                || path.endsWith(".i3d")
                || path.endsWith(".lua")
                || path.endsWith(".shapes")
                || path.endsWith(".wav")
                || path.endsWith(".ogg")
                || path.endsWith(".mp3")
                || isTexture(path);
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

        String lower = ref.toLowerCase(Locale.ROOT);

        if (isExternalGamePath(lower)) {
            return;
        }

        int slash = xmlPath.lastIndexOf('/');

        String directory = slash >= 0
                ? xmlPath.substring(0, slash) : "";

        String relative = normalize(
                directory.isEmpty()
                        ? ref : directory + "/" + ref);

        String root = normalize(ref);

        if (files.contains(relative.toLowerCase(Locale.ROOT))
                || files.contains(root.toLowerCase(Locale.ROOT))) {
            return;
        }

        if (!relative.isEmpty()) {
            missing.add(relative);
        }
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
                if (!result.isEmpty()) {
                    result.remove(result.size() - 1);
                } else {
                    result.add("..");
                }
            } else {
                result.add(part);
            }
        }

        StringBuilder output = new StringBuilder();

        for (String part : result) {
            if (output.length() > 0) {
                output.append('/');
            }

            output.append(part);
        }

        return output.toString();
    }

    private static String safeMessage(Exception e) {

        String message = e.getMessage();

        if (message == null || message.trim().isEmpty()) {
            return "невідома помилка";
        }

        return message;
    }
}
