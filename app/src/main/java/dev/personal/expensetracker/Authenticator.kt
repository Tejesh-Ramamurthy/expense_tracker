package dev.personal.expensetracker

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** Checks that it's really the phone's owner. */
interface Authenticator {
    /** False when the phone has no PIN, pattern or password at all, so there is nothing to check. */
    fun isSetUp(context: Context): Boolean

    fun authenticate(activity: FragmentActivity, onResult: (Boolean) -> Unit)
}

/** Android's own prompt: fingerprint first, with the phone's PIN, pattern or password as backup. */
class PhoneAuthenticator : Authenticator {
    override fun isSetUp(context: Context) = context.getSystemService(KeyguardManager::class.java).isDeviceSecure

    override fun authenticate(activity: FragmentActivity, onResult: (Boolean) -> Unit) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onResult(true)
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onResult(false)
        }
        val prompt = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Expenses")
            .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
            .build()
        BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback).authenticate(prompt)
    }
}
