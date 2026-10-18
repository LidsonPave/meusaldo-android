package mz.meusaldo.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * MeuSaldo Android v0.8 — protótipo de shell nativo com bloqueio biométrico.
 * Abre APENAS o servidor Laravel local iniciado separadamente no Termux.
 * Não substitui a autenticação de Laravel nem protege acessos via Chrome.
 */
public class MainActivity extends Activity {
    private static final String START_URL = "http://127.0.0.1:8000/";
    private static final int PIN_RECOVERY_REQUEST = 7001;
    private static final int FILE_PICKER_REQUEST = 7002;
    private static final int PURPOSE_UNLOCK = 1;
    private static final int PURPOSE_ENABLE = 2;
    private static final int PURPOSE_TEST = 3;
    private static final int DARK = Color.rgb(10, 18, 19);
    private static final int GREEN = Color.rgb(22, 211, 123);

    private SharedPreferences prefs;
    private FrameLayout root;
    private WebView web;
    private LinearLayout lockScreen;
    private TextView lockMessage;
    private boolean locked = false;
    private boolean promptActive = false;
    private boolean launched = false;
    private long backgroundAt = 0;
    private ValueCallback<Uri[]> imagePickerCallback;
    private BiometricPrompt currentPrompt;
    private CancellationSignal currentCancel;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("meusaldo_android_security", MODE_PRIVATE);
        getWindow().setStatusBarColor(DARK);
        getWindow().setNavigationBarColor(DARK);
        buildScreen();
        updateScreenshotProtection();
        if (prefs.getBoolean("lock_enabled", false)) showLocked();
        else showWeb();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + .5f);
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(sp);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    private void buildScreen() {
        root = new FrameLayout(this);
        root.setBackgroundColor(DARK);
        web = new WebView(this);
        web.setVisibility(View.GONE);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true); // Necessário para a interface Laravel/Blade
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setUserAgentString(settings.getUserAgentString() + " MeuSaldoAndroid/0.8");
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri uri = req.getUrl();
                if ("meusaldo".equals(uri.getScheme()) && "seguranca".equals(uri.getHost())) {
                    if (!locked && req.isForMainFrame()) showSecuritySettings();
                    return true;
                }
                if (isLocalUrl(uri)) return false;
                if (req.isForMainFrame()) openExternalUrl(uri);
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                                         FileChooserParams params) {
                if (imagePickerCallback != null) imagePickerCallback.onReceiveValue(null);
                imagePickerCallback = callback;
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                pick.addCategory(Intent.CATEGORY_OPENABLE);
                try {
                    startActivityForResult(Intent.createChooser(pick, "Escolher fotografia"), FILE_PICKER_REQUEST);
                } catch (ActivityNotFoundException e) {
                    imagePickerCallback = null;
                    callback.onReceiveValue(null);
                    Toast.makeText(MainActivity.this, "Nenhuma aplicação para escolher imagens.", Toast.LENGTH_LONG).show();
                }
                return true;
            }
        });
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));

        lockScreen = new LinearLayout(this);
        lockScreen.setOrientation(LinearLayout.VERTICAL);
        lockScreen.setGravity(Gravity.CENTER);
        lockScreen.setPadding(dp(28), dp(32), dp(28), dp(32));
        lockScreen.setBackgroundColor(DARK);
        FrameLayout.LayoutParams lockParams = new FrameLayout.LayoutParams(-1, -1);
        root.addView(lockScreen, lockParams);

        ImageView lockIcon = new ImageView(this);
        lockIcon.setImageResource(R.drawable.ic_meusaldo_lock);
        lockIcon.setContentDescription("Cadeado verde");
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(88), dp(88));
        iconLp.bottomMargin = dp(34);
        lockScreen.addView(lockIcon, iconLp);

        TextView heading = text("MeuSaldo bloqueado", 29, Color.WHITE, false);
        LinearLayout.LayoutParams headingLp = new LinearLayout.LayoutParams(-1, -2);
        headingLp.bottomMargin = dp(14);
        lockScreen.addView(heading, headingLp);

        lockMessage = text("As tuas finanças estão protegidas.", 14, Color.rgb(170, 187, 181), false);
        LinearLayout.LayoutParams msgLp = new LinearLayout.LayoutParams(-1, -2);
        msgLp.bottomMargin = dp(26);
        lockScreen.addView(lockMessage, msgLp);

        Button unlock = new Button(this);
        unlock.setText("Desbloquear");
        unlock.setTextColor(GREEN);
        unlock.setAllCaps(false);
        unlock.setTextSize(18);
        android.graphics.drawable.GradientDrawable border = new android.graphics.drawable.GradientDrawable();
        border.setColor(DARK);
        border.setStroke(dp(1.5f), Color.rgb(63, 77, 77));
        border.setCornerRadius(dp(36));
        unlock.setBackground(border);
        unlock.setOnClickListener(v -> requestBiometric(PURPOSE_UNLOCK));
        LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(-1, dp(58));
        buttonLp.bottomMargin = dp(12);
        lockScreen.addView(unlock, buttonLp);

        Button recovery = new Button(this);
        recovery.setText("Utilizar PIN do dispositivo (recuperação)");
        recovery.setAllCaps(false);
        recovery.setTextColor(Color.rgb(175, 190, 184));
        recovery.setTextSize(13);
        recovery.setBackgroundColor(Color.TRANSPARENT);
        recovery.setOnClickListener(v -> recoverUsingDeviceCredential());
        lockScreen.addView(recovery, new LinearLayout.LayoutParams(-1, dp(48)));
        setContentView(root);
    }

    private boolean isLocalUrl(Uri uri) {
        String host = uri.getHost();
        return "http".equalsIgnoreCase(uri.getScheme()) && uri.getPort() == 8000
                && ("127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host));
    }

    private void openExternalUrl(Uri uri) {
        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) return;
        try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
        catch (ActivityNotFoundException ignored) { Toast.makeText(this, "Não foi possível abrir a ligação.", Toast.LENGTH_SHORT).show(); }
    }

    private void showLocked() {
        locked = true;
        web.setVisibility(View.GONE);
        lockScreen.setVisibility(View.VISIBLE);
        lockMessage.setText("Toca em Desbloquear e confirma a impressão digital.");
    }

    private void showWeb() {
        locked = false;
        lockScreen.setVisibility(View.GONE);
        web.setVisibility(View.VISIBLE);
        if (!launched) { launched = true; web.loadUrl(START_URL); }
    }

    private void updateScreenshotProtection() {
        if (prefs.getBoolean("lock_enabled", false))
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    @Override protected void onStop() {
        // Regista apenas quando o Activity deixa de estar visível, não ao navegar nas telas web.
        backgroundAt = System.currentTimeMillis();
        super.onStop();
    }

    @Override protected void onStart() {
        super.onStart();
        if (backgroundAt != 0 && prefs.getBoolean("lock_enabled", false)) {
            long elapsed = System.currentTimeMillis() - backgroundAt;
            long delay = prefs.getLong("lock_after_ms", 60000L);
            if (elapsed < 0 || elapsed >= delay) showLocked();
        }
        backgroundAt = 0;
    }

    private boolean hasStrongBiometric() {
        BiometricManager manager = getSystemService(BiometricManager.class);
        if (manager == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                    == BiometricManager.BIOMETRIC_SUCCESS;
        }
        return manager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS;
    }

    private void requestBiometric(int purpose) {
        if (promptActive) return;
        if (!hasStrongBiometric()) {
            new AlertDialog.Builder(this)
                .setTitle("Impressão digital indisponível")
                .setMessage("Verifica se tens uma impressão digital registada nas Definições do Android. O bloqueio não será activado sem uma autenticação biométrica bem-sucedida.")
                .setPositiveButton("OK", null)
                .show();
            return;
        }
        promptActive = true;
        currentCancel = new CancellationSignal();
        BiometricPrompt.Builder builder = new BiometricPrompt.Builder(this)
            .setTitle("MeuSaldo")
            .setSubtitle("Confirma a tua impressão digital")
            .setNegativeButton("Cancelar", getMainExecutor(), (dialog, which) -> promptActive = false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        } else {
            builder.setDeviceCredentialAllowed(false); // Android 10: sem fallback PIN automático
        }
        try {
            currentPrompt = builder.build();
            currentPrompt.authenticate(currentCancel, getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    promptActive = false;
                    if (purpose == PURPOSE_UNLOCK) showWeb();
                    else if (purpose == PURPOSE_ENABLE) {
                        prefs.edit().putBoolean("lock_enabled", true).apply();
                        updateScreenshotProtection();
                        Toast.makeText(MainActivity.this, "Bloqueio biométrico activado.", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(MainActivity.this, "Impressão digital validada.", Toast.LENGTH_SHORT).show();
                    }
                }
                @Override public void onAuthenticationFailed() {
                    if (locked) lockMessage.setText("Impressão não reconhecida. Tenta novamente.");
                }
                @Override public void onAuthenticationError(int code, CharSequence message) {
                    promptActive = false;
                    if (locked) lockMessage.setText("Não foi possível desbloquear. Podes tentar outra vez.");
                    if (code != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                        && code != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                       ) {
                        Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                }
            });
        } catch (RuntimeException error) {
            promptActive = false;
            Toast.makeText(this, "Falha ao abrir o leitor biométrico.", Toast.LENGTH_LONG).show();
        }
    }

    private void recoverUsingDeviceCredential() {
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (km == null || !km.isDeviceSecure()) {
            lockMessage.setText("Não foi encontrado um PIN ou palavra-passe configurado no Android.");
            return;
        }
        Intent intent = km.createConfirmDeviceCredentialIntent(
                "Recuperar acesso ao MeuSaldo", "Usa o PIN ou palavra-passe do dispositivo.");
        if (intent != null) startActivityForResult(intent, PIN_RECOVERY_REQUEST);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PIN_RECOVERY_REQUEST) {
            if (resultCode == RESULT_OK) showWeb();
        } else if (requestCode == FILE_PICKER_REQUEST) {
            if (imagePickerCallback != null) {
                Uri[] selected = null;
                if (resultCode == RESULT_OK && data != null && data.getData() != null)
                    selected = new Uri[]{data.getData()};
                imagePickerCallback.onReceiveValue(selected);
                imagePickerCallback = null;
            }
        }
    }

    private void showSecuritySettings() {
        if (locked) return;
        final String enableText = prefs.getBoolean("lock_enabled", false)
                ? "Desactivar bloqueio biométrico" : "Activar bloqueio biométrico";
        String[] options = {enableText, "Bloquear após…", "Testar impressão digital", "Configurar impressão digital no Android"};
        new AlertDialog.Builder(this)
            .setTitle("Segurança do MeuSaldo")
            .setItems(options, (dialog, selection) -> {
                switch (selection) {
                    case 0:
                        if (prefs.getBoolean("lock_enabled", false)) {
                            // Esta tela só está acessível quando a aplicação já foi desbloqueada.
                            prefs.edit().putBoolean("lock_enabled", false).apply();
                            updateScreenshotProtection();
                            Toast.makeText(this, "Bloqueio desactivado.", Toast.LENGTH_SHORT).show();
                        } else requestBiometric(PURPOSE_ENABLE);
                        break;
                    case 1: showDelaySettings(); break;
                    case 2: requestBiometric(PURPOSE_TEST); break;
                    case 3:
                        try { startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS)); }
                        catch (ActivityNotFoundException e) { Toast.makeText(this, "Abre as Definições de segurança do Android.", Toast.LENGTH_LONG).show(); }
                        break;
                }
            })
            .setNegativeButton("Fechar", null)
            .show();
    }

    private void showDelaySettings() {
        final long[] delays = {0, 60000L, 1800000L};
        String[] labels = {"Imediatamente", "Após 1 minuto", "Após 30 minutos"};
        long current = prefs.getLong("lock_after_ms", 60000L);
        int selected = current == 0 ? 0 : current == 1800000 ? 2 : 1;
        new AlertDialog.Builder(this)
            .setTitle("Bloquear ao sair")
            .setSingleChoiceItems(labels, selected, (dialog, which) -> {
                prefs.edit().putLong("lock_after_ms", delays[which]).apply();
                Toast.makeText(this, "Preferência guardada.", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }).setNegativeButton("Cancelar", null).show();
    }

    @Override public void onBackPressed() {
        if (locked) { moveTaskToBack(true); return; }
        if (web.canGoBack()) web.goBack();
        else moveTaskToBack(true);
    }

    @Override protected void onDestroy() {
        if (currentCancel != null && promptActive) currentCancel.cancel();
        if (imagePickerCallback != null) { imagePickerCallback.onReceiveValue(null); imagePickerCallback = null; }
        if (web != null) { web.stopLoading(); web.destroy(); }
        super.onDestroy();
    }
}
