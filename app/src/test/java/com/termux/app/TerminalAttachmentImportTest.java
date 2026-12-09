package com.termux.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowContentResolver;

import java.io.File;
import java.io.FileNotFoundException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class TerminalAttachmentImportTest {
    @Rule public final TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void copiesFolderContentsAndRollsBackAnIncompleteSelection() throws Exception {
        byte[] payload = {0, 1, 2, 3};
        File fixture = temporary.newFile("fixture");
        Files.write(fixture.toPath(), payload);
        Context context = RuntimeEnvironment.getApplication();
        ProviderInfo info = new ProviderInfo();
        info.authority = "attachment.test";
        FixtureProvider provider = new FixtureProvider(fixture);
        provider.attachInfo(context, info);
        ShadowContentResolver.registerProviderInternal(info.authority, provider);
        File root = temporary.newFolder("imports");
        List<File> imported = new TerminalAttachments(context.getContentResolver()).importSelection(root,
            Collections.singletonList(Uri.parse("content://attachment.test/tree/root")), true);

        assertEquals("Project files", imported.get(0).getName());
        assertArrayEquals(payload, Files.readAllBytes(new File(imported.get(0), "it's here.pdf").toPath()));
        assertThrows(FileNotFoundException.class, () -> new TerminalAttachments(context.getContentResolver())
            .importSelection(root, Arrays.asList(Uri.parse("content://attachment.test/document/file"),
                Uri.parse("content://attachment.test/document/missing")), false));
        assertEquals(1, root.list().length);
        assertTrue(imported.get(0).isDirectory());
    }

    private static final class FixtureProvider extends ContentProvider {
        private final File fixture;

        FixtureProvider(File fixture) {
            this.fixture = fixture;
        }

        @Override public boolean onCreate() { return true; }

        @Override
        public Cursor query(Uri uri, String[] columns, String selection, String[] selectionArgs, String sortOrder) {
            MatrixCursor cursor = new MatrixCursor(columns);
            switch (uri.getLastPathSegment()) {
                case "children": cursor.addRow(new Object[]{"file", "it's here.pdf", "application/pdf"}); break;
                case "root": cursor.addRow(new Object[]{"Project files"}); break;
                default: cursor.addRow(new Object[]{"it's here.pdf"});
            }
            return cursor;
        }

        @Override public String getType(Uri uri) { return "application/pdf"; }

        @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
            if (!"file".equals(uri.getLastPathSegment())) throw new FileNotFoundException(uri.toString());
            return ParcelFileDescriptor.open(fixture, ParcelFileDescriptor.MODE_READ_ONLY);
        }

        @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
        @Override public int delete(Uri uri, String selection, String[] args) { throw new UnsupportedOperationException(); }
        @Override public int update(Uri uri, ContentValues values, String selection, String[] args) {
            throw new UnsupportedOperationException();
        }
    }
}
