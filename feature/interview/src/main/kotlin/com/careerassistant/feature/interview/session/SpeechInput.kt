package com.careerassistant.feature.interview.session

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.careerassistant.feature.interview.R
import java.util.Locale

/**
 * Voice answers through the system's speech recognizer. It shows its own listening UI,
 * so the app needs no microphone permission. Returns null when no recognizer is installed.
 */
@Composable
internal fun rememberSpeechInput(onResult: (String) -> Unit): (() -> Unit)? {
    val context = LocalContext.current
    val available = remember { isSpeechInputAvailable(context) }
    val prompt = stringResource(R.string.feature_interview_voice_prompt)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let(onResult)
    }
    if (!available) return null
    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            // The app's language (per-app setting or device), so Turkish answers are recognised as Turkish.
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        try {
            launcher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            // The recognizer disappeared since the check; nothing to do.
        }
    }
}

private fun isSpeechInputAvailable(context: Context): Boolean =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).resolveActivity(context.packageManager) != null
