package co.registro.movimientos;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import java.util.function.Consumer;

final class BloqueoLocal {
    private BloqueoLocal() {}

    static boolean activo(Context app) {
        return app.getPackageName().endsWith(".prueba")
            && app.getSharedPreferences("privacidad_visual", Context.MODE_PRIVATE).getBoolean("bloqueo_dispositivo", false);
    }

    static boolean disponible(Context app) {
        KeyguardManager llave = app.getSystemService(KeyguardManager.class);
        return llave != null && llave.isDeviceSecure();
    }

    static CancellationSignal solicitar(Activity app, Consumer<Boolean> resultado) {
        CancellationSignal cancelar = new CancellationSignal();
        BiometricPrompt.Builder dialogo = new BiometricPrompt.Builder(app).setTitle("Desbloquea Mi Dinero")
            .setSubtitle("Usa la biometría o el código de bloqueo de este dispositivo");
        if (Build.VERSION.SDK_INT >= 30) dialogo.setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        else dialogo.setDeviceCredentialAllowed(true);
        dialogo.build().authenticate(cancelar, app.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult verificado) {
                resultado.accept(true);
            }
            @Override public void onAuthenticationError(int codigo, CharSequence mensaje) {
                resultado.accept(false);
            }
        });
        return cancelar;
    }
}
