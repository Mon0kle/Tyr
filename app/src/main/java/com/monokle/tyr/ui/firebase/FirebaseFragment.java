package com.monokle.tyr.ui.firebase;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.monokle.tyr.R;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FirebaseFragment extends Fragment {

    private EditText etApiKey, etAppId, etProjectId, etBucket, etRtdbUrl, etFirestorePath, etFunctionUrl;
    private TextView tvResults;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_firebase, container, false);

        etApiKey = v.findViewById(R.id.et_api_key);
        etAppId = v.findViewById(R.id.et_app_id);
        etProjectId = v.findViewById(R.id.et_project_id);
        etBucket = v.findViewById(R.id.et_bucket);
        etRtdbUrl = v.findViewById(R.id.et_rtdb_url);
        etFirestorePath = v.findViewById(R.id.et_firestore_path);
        etFunctionUrl = v.findViewById(R.id.et_function_url);
        tvResults = v.findViewById(R.id.tv_results);

        Button btnRun = v.findViewById(R.id.btn_run_checks);
        btnRun.setOnClickListener(view -> runChecks());

        return v;
    }

    private void runChecks() {
        final String apiKey = etApiKey.getText().toString().trim();
        final String appId = etAppId.getText().toString().trim();
        final String projectId = etProjectId.getText().toString().trim();
        final String bucket = etBucket.getText().toString().trim();
        final String rtdbUrl = etRtdbUrl.getText().toString().trim();
        final String firestorePath = etFirestorePath.getText().toString().trim();
        final String functionUrl = etFunctionUrl.getText().toString().trim();

        tvResults.setText("Running checks...\n");

        executor.execute(() -> {
            StringBuilder sb = new StringBuilder();

            if (!TextUtils.isEmpty(apiKey) && !TextUtils.isEmpty(appId) && !TextUtils.isEmpty(projectId)) {
                sb.append(checkRemoteConfig(apiKey, appId, projectId));
            } else {
                sb.append("Remote Config: SKIPPED (missing api_key/app_id/project_id)\n");
            }

            if (!TextUtils.isEmpty(bucket)) {
                sb.append(checkStorage(bucket));
            } else {
                sb.append("Storage: SKIPPED (missing bucket)\n");
            }

            if (!TextUtils.isEmpty(rtdbUrl)) {
                sb.append(checkRtdb(rtdbUrl));
            } else {
                sb.append("Realtime DB: SKIPPED (missing rtdb_url)\n");
            }

            if (!TextUtils.isEmpty(projectId) && !TextUtils.isEmpty(firestorePath)) {
                sb.append(checkFirestore(projectId, firestorePath));
            } else {
                sb.append("Firestore: SKIPPED (missing project_id or collection path)\n");
            }

            if (!TextUtils.isEmpty(functionUrl)) {
                sb.append(checkFunction(functionUrl));
            } else {
                sb.append("Functions: SKIPPED (missing function URL)\n");
            }

            String results = sb.toString();
            mainHandler.post(() -> tvResults.setText(results));
        });
    }

    private String checkRemoteConfig(String apiKey, String appId, String projectId) {
        try {
            String fisBody = new JSONObject()
                    .put("appId", appId)
                    .put("authVersion", "FIS_v2")
                    .put("sdkVersion", "a:17.1.0")
                    .toString();

            HttpResponse fis = httpPost(
                    "https://firebaseinstallations.googleapis.com/v1/projects/" + projectId + "/installations",
                    fisBody,
                    "Content-Type", "application/json",
                    "x-goog-api-key", apiKey
            );

            if (fis.code != 200 && fis.code != 201) {
                return String.format(Locale.US, "Remote Config: ERROR (FIS %d)\n", fis.code);
            }

            JSONObject fisJson = new JSONObject(fis.body);
            String fid = fisJson.optString("fid", "");
            JSONObject authToken = fisJson.optJSONObject("authToken");
            String token = authToken != null ? authToken.optString("token", "") : "";

            if (TextUtils.isEmpty(fid) || TextUtils.isEmpty(token)) {
                return "Remote Config: ERROR (missing FIS token)\n";
            }

            JSONObject rcBody = new JSONObject()
                    .put("appId", appId)
                    .put("appInstanceId", fid)
                    .put("appInstanceIdToken", token)
                    .put("languageCode", "en-US")
                    .put("platformVersion", "33")
                    .put("timeZone", "UTC")
                    .put("appVersion", "1.0");

            HttpResponse rc = httpPost(
                    "https://firebaseremoteconfig.googleapis.com/v1/projects/" + projectId + "/namespaces/firebase:fetch",
                    rcBody.toString(),
                    "Content-Type", "application/json",
                    "x-goog-api-key", apiKey,
                    "x-goog-firebase-installations-auth", token,
                    "x-goog-firebase-installations-id", fid
            );

            if (rc.code == 200) {
                JSONObject rcJson = new JSONObject(rc.body);
                JSONObject entries = rcJson.optJSONObject("entries");
                if (entries == null || entries.length() == 0) {
                    return "Remote Config: PUBLIC (fetch succeeded, no entries)\n";
                }
                StringBuilder sb = new StringBuilder();
                sb.append("Remote Config: PUBLIC (entries fetched)\n");
                Iterator<String> keys = entries.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    String value = entries.optString(key, "");
                    String decoded = tryDecodeBase64(value);
                    if (!TextUtils.isEmpty(decoded) && !decoded.equals(value)) {
                        sb.append("  ").append(key).append(" = ").append(decoded).append("\n");
                    } else {
                        sb.append("  ").append(key).append(" = ").append(value).append("\n");
                    }
                }
                return sb.toString();
            } else if (rc.code == 401 || rc.code == 403) {
                return "Remote Config: SECURE (unauthorized)\n";
            } else {
                return String.format(Locale.US, "Remote Config: UNKNOWN (%d)\n", rc.code);
            }
        } catch (Exception e) {
            return "Remote Config: ERROR (" + e.getClass().getSimpleName() + ")\n";
        }
    }

    private String checkStorage(String bucket) {
        try {
            String url = "https://firebasestorage.googleapis.com/v0/b/" + bucket + "/o?maxResults=1";
            HttpResponse r = httpGet(url);

            if (r.code == 200) {
                return "Storage: PUBLIC (list ok)\n";
            } else if (r.code == 401 || r.code == 403) {
                return "Storage: SECURE (unauthorized)\n";
            } else if (r.code == 404) {
                return "Storage: UNKNOWN (bucket not found)\n";
            } else {
                return String.format(Locale.US, "Storage: UNKNOWN (%d)\n", r.code);
            }
        } catch (Exception e) {
            return "Storage: ERROR (" + e.getClass().getSimpleName() + ")\n";
        }
    }

    private String checkRtdb(String rtdbUrl) {
        try {
            String url = rtdbUrl;
            if (!url.endsWith("/")) url += "/";
            url += ".json?shallow=true";

            HttpResponse r = httpGet(url);
            if (r.code == 200) {
                return "Realtime DB: PUBLIC (shallow read ok)\n";
            } else if (r.code == 401 || r.code == 403) {
                return "Realtime DB: SECURE (unauthorized)\n";
            } else if (r.code == 404) {
                return "Realtime DB: UNKNOWN (not found)\n";
            } else {
                return String.format(Locale.US, "Realtime DB: UNKNOWN (%d)\n", r.code);
            }
        } catch (Exception e) {
            return "Realtime DB: ERROR (" + e.getClass().getSimpleName() + ")\n";
        }
    }

    private String checkFirestore(String projectId, String collectionPath) {
        try {
            String url = "https://firestore.googleapis.com/v1/projects/" + projectId +
                    "/databases/(default)/documents/" + collectionPath + "?pageSize=1";

            HttpResponse r = httpGet(url);
            if (r.code == 200) {
                return "Firestore: PUBLIC (read ok)\n";
            } else if (r.code == 401 || r.code == 403) {
                return "Firestore: SECURE (unauthorized)\n";
            } else if (r.code == 404) {
                return "Firestore: UNKNOWN (not found)\n";
            } else {
                return String.format(Locale.US, "Firestore: UNKNOWN (%d)\n", r.code);
            }
        } catch (Exception e) {
            return "Firestore: ERROR (" + e.getClass().getSimpleName() + ")\n";
        }
    }

    private String checkFunction(String functionUrl) {
        try {
            HttpResponse r = httpGet(functionUrl);
            if (r.code == 200) {
                return "Functions: PUBLIC (reachable)\n";
            } else if (r.code == 401 || r.code == 403) {
                return "Functions: SECURE (unauthorized)\n";
            } else if (r.code == 404) {
                return "Functions: UNKNOWN (not found)\n";
            } else {
                return String.format(Locale.US, "Functions: UNKNOWN (%d)\n", r.code);
            }
        } catch (Exception e) {
            return "Functions: ERROR (" + e.getClass().getSimpleName() + ")\n";
        }
    }

    private HttpResponse httpGet(String urlStr) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("GET");
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.connect();

        int code = c.getResponseCode();
        String body = readBody(c);
        c.disconnect();
        return new HttpResponse(code, body);
    }

    private HttpResponse httpPost(String urlStr, String body, String... headers) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setDoOutput(true);

        for (int i = 0; i + 1 < headers.length; i += 2) {
            c.setRequestProperty(headers[i], headers[i + 1]);
        }

        try (OutputStream os = c.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }

        int code = c.getResponseCode();
        String resp = readBody(c);
        c.disconnect();
        return new HttpResponse(code, resp);
    }

    private String readBody(HttpURLConnection c) {
        try {
            InputStream is = (c.getResponseCode() >= 400) ? c.getErrorStream() : c.getInputStream();
            if (is == null) return "";
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static class HttpResponse {
        final int code;
        final String body;
        HttpResponse(int code, String body) { this.code = code; this.body = body; }
    }

    private String tryDecodeBase64(String value) {
        try {
            byte[] decoded = Base64.decode(value, Base64.DEFAULT);
            String s = new String(decoded, StandardCharsets.UTF_8);
            if (TextUtils.isEmpty(s.trim())) return null;
            return s;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
