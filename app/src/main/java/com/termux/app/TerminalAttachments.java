package com.termux.app;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Copies Storage Access Framework selections to paths the Termux process can open. */
final class TerminalAttachments {
    private static final int MAX_ENTRIES = 10_000;
    private static final int MAX_DEPTH = 64;
    private final ContentResolver resolver;
    private final byte[] buffer = new byte[64 * 1024];
    private int entries;

    TerminalAttachments(ContentResolver resolver) {
        this.resolver = resolver;
    }

    List<File> importSelection(File root, List<Uri> uris, boolean folder) throws IOException {
        if (!root.isDirectory() && !root.mkdirs() && !root.isDirectory()) throw new IOException("Cannot create attachments directory");
        String id = UUID.randomUUID().toString();
        File staging = new File(root, ".partial-" + id);
        if (!staging.mkdir()) throw new IOException("Cannot prepare attachment import");
        File destination = new File(root, id);
        List<File> imported = new ArrayList<>(uris.size());
        boolean committed = false;
        try {
            for (Uri uri : uris) {
                if (folder) {
                    String documentId = DocumentsContract.getTreeDocumentId(uri);
                    Uri document = DocumentsContract.buildDocumentUriUsingTree(uri, documentId);
                    File target = availableName(staging, displayName(document, "folder"));
                    copyFolder(uri, documentId, target, 0);
                    imported.add(new File(destination, target.getName()));
                } else {
                    File target = availableName(staging, displayName(uri, fallbackName(uri)));
                    copyFile(uri, target);
                    imported.add(new File(destination, target.getName()));
                }
            }
            if (!staging.renameTo(destination)) throw new IOException("Cannot save attachments");
            committed = true;
            return imported;
        } finally {
            if (!committed) deletePartial(staging);
        }
    }

    private String displayName(Uri uri, String fallback) {
        try (Cursor cursor = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) return safeName(cursor.getString(0), fallback);
        }
        return fallback;
    }

    private String fallbackName(Uri uri) {
        String extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(resolver.getType(uri));
        return extension == null ? "attachment" : "attachment." + extension;
    }

    private void copyFolder(Uri tree, String documentId, File target, int depth) throws IOException {
        countEntry();
        if (depth >= MAX_DEPTH) throw new IOException("Folder nesting is too deep");
        if (!target.mkdir()) throw new IOException("Cannot create imported folder");
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId);
        String[] columns = {Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE};
        try (Cursor cursor = resolver.query(children, columns, null, null, null)) {
            if (cursor == null) throw new IOException("Cannot read selected folder");
            while (cursor.moveToNext()) {
                String id = cursor.getString(0);
                boolean directory = Document.MIME_TYPE_DIR.equals(cursor.getString(2));
                File child = availableName(target, safeName(cursor.getString(1), directory ? "folder" : "attachment"));
                if (directory) {
                    copyFolder(tree, id, child, depth + 1);
                } else {
                    copyFile(DocumentsContract.buildDocumentUriUsingTree(tree, id), child);
                }
            }
        }
    }

    private void copyFile(Uri source, File destination) throws IOException {
        countEntry();
        try (InputStream in = resolver.openInputStream(source)) {
            if (in == null) throw new IOException("Cannot open selected file");
            try (FileOutputStream out = new FileOutputStream(destination)) {
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            }
        }
    }

    private void countEntry() throws IOException {
        if (++entries > MAX_ENTRIES) throw new IOException("Selection contains too many files");
    }

    static String safeName(String name, String fallback) {
        if (name == null) return fallback;
        String cleaned = name.replaceAll("[/\\\\\\p{Cntrl}\\u0080-\\u009f]", "_");
        if (cleaned.trim().isEmpty() || ".".equals(cleaned) || "..".equals(cleaned)) return fallback;
        // Leave room for collision suffixes under the filesystem's component limit.
        while (cleaned.getBytes(StandardCharsets.UTF_8).length > 232) {
            cleaned = cleaned.substring(0, cleaned.offsetByCodePoints(cleaned.length(), -1));
        }
        return cleaned;
    }

    private static File availableName(File directory, String name) {
        File candidate = new File(directory, name);
        for (int index = 2; candidate.exists(); index++) {
            int dot = name.lastIndexOf('.');
            String renamed = dot > 0
                ? name.substring(0, dot) + " (" + index + ")" + name.substring(dot)
                : name + " (" + index + ")";
            candidate = new File(directory, renamed);
        }
        return candidate;
    }

    static String pathsForPaste(List<File> files) {
        StringBuilder result = new StringBuilder();
        for (File file : files) {
            result.append('\'').append(file.getAbsolutePath().replace("'", "'\\''")).append("' ");
        }
        return result.toString();
    }

    private static void deletePartial(File path) {
        File[] children = path.listFiles();
        if (children != null) {
            for (File child : children) deletePartial(child);
        }
        path.delete();
    }
}
