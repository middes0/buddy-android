package app.buddy.assistant;

import android.net.Uri;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Exchanges a one-time NEXA pairing code for a revocable-by-secret-rotation device session. */
final class NexaPairing {
    private NexaPairing() {}

    static boolean isNexa(String base) {
        Uri uri = Uri.parse(base == null ? "" : base);
        String host = uri.getHost();
        return host != null && (host.equalsIgnoreCase("nexa-2.pages.dev")
                || host.equalsIgnoreCase("nexa-e6c.pages.dev"))
                && ("/api".equals(uri.getPath()) || "/api/v1".equals(uri.getPath()));
    }

    private static String apiRoot(String base) {
        String normalized = base.replaceAll("/+$", "");
        return normalized.endsWith("/v1")
                ? normalized.substring(0, normalized.length() - 3)
                : normalized;
    }

    static String exchange(String base, String pairingCode) throws Exception {
        if (pairingCode == null || pairingCode.trim().length() < 24) {
            throw new Exception("O código de pareamento da NEXA deve ter pelo menos 24 caracteres.");
        }
        String endpoint = apiRoot(base) + "/v1/session";
        HttpURLConnection con = (HttpURLConnection) new URL(endpoint).openConnection();
        con.setRequestMethod("POST");
        con.setConnectTimeout(15_000);
        con.setReadTimeout(30_000);
        con.setDoOutput(true);
        con.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        byte[] body = new JSONObject().put("pairing_code", pairingCode.trim()).toString()
                .getBytes(StandardCharsets.UTF_8);
        con.setFixedLengthStreamingMode(body.length);
        try {
            try (OutputStream out = con.getOutputStream()) { out.write(body); }
            int status = con.getResponseCode();
            InputStream in = status >= 400 ? con.getErrorStream() : con.getInputStream();
            String response = read(in);
            JSONObject json = new JSONObject(response);
            if (status < 200 || status >= 300) {
                throw new Exception(json.optString("error", "Falha no pareamento da NEXA (HTTP " + status + ")."));
            }
            String token = json.optString("access_token", "");
            if (token.split("\\.").length != 3 || !"Bearer".equalsIgnoreCase(json.optString("token_type"))) {
                throw new Exception("O servidor da NEXA devolveu uma sessão inválida.");
            }
            return token;
        } finally {
            con.disconnect();
        }
    }

    private static String read(InputStream in) throws Exception {
        if (in == null) return "";
        try (InputStream input = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int n;
            while ((n = input.read(buffer)) != -1) {
                if (out.size() + n > 1_000_000) throw new Exception("Resposta da NEXA muito grande.");
                out.write(buffer, 0, n);
            }
            return out.toString("UTF-8");
        }
    }
}
