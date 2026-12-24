package com.marrybye.skinrestorerretro.common;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import com.marrybye.skinrestorerretro.SkinRestorerRetro;

public final class Http {

    private static final int TIMEOUT_MS = 10000;
    private static final int MAX_BYTES = 2 * 1024 * 1024;

    private Http() {}

    /** Returns the body, or null when the server says that there is nothing under this address. */
    public static byte[] get(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url)
            .openConnection(SkinRestorerRetro.proxy.networkProxy());
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        connection.setRequestProperty("User-Agent", SkinRestorerRetro.NAME);
        try {
            int code = connection.getResponseCode();
            if (code == 204 || code == 404) {
                return null;
            }
            if (code != 200) {
                throw new IOException("HTTP " + code + " from " + url);
            }
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream(8192);
                byte[] buffer = new byte[8192];
                for (int read; (read = in.read(buffer)) != -1;) {
                    out.write(buffer, 0, read);
                    if (out.size() > MAX_BYTES) {
                        throw new IOException("Response is too large: " + url);
                    }
                }
                return out.toByteArray();
            }
        } finally {
            connection.disconnect();
        }
    }
}
