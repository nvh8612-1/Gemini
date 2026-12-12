package com.example.geminichat;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

// Mở bộ chọn file từ cửa sổ nổi, đọc file rồi gửi về cho FloatingService
public class FilePickerActivity extends Activity {

    private static final int REQ = 7001;
    private static final long MAX_BYTES = 3L * 1024 * 1024;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ) { finish(); return; }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) { finish(); return; }

        Uri uri = data.getData();
        String name = queryName(uri);
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            long total = 0;
            while (in != null && (n = in.read(buf)) > 0) {
                total += n;
                if (total > MAX_BYTES) {
                    FloatingService.deliver(name, null, "File quá lớn (tối đa 3MB khi đính kèm từ bong bóng)");
                    finish();
                    return;
                }
                bos.write(buf, 0, n);
            }
            FloatingService.deliver(name, bos.toByteArray(), null);
        } catch (Exception e) {
            FloatingService.deliver(name, null, "Không đọc được file: " + e.getMessage());
        }
        finish();
    }

    private String queryName(Uri uri) {
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        String last = uri.getLastPathSegment();
        return last != null ? last : "file";
    }
}
