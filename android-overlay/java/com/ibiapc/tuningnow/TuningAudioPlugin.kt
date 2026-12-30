package com.ibiapc.tuningnow

import android.Manifest
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.PermissionState
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import com.getcapacitor.annotation.Permission
import com.getcapacitor.annotation.PermissionCallback
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

@CapacitorPlugin(
    name = "TuningAudio",
    permissions = [
        Permission(strings = [Manifest.permission.RECORD_AUDIO], alias = "microphone")
    ]
)
class TuningAudioPlugin : Plugin() {

    private var audioRecord: AudioRecord? = null
    private var audioThread: Thread? = null
    private val isRunning = AtomicBoolean(false)

    private var activeSourceLabel: String = "UNPROCESSED"
    private var activeSampleRate: Int = 48000

    // Parameters synced from JS UI
    @Volatile private var minHz: Double = 30.0
    @Volatile private var maxHz: Double = 1100.0
    @Volatile private var gateDb: Double = -42.0
    @Volatile private var noiseMarginDb: Double = 9.0
    @Volatile private var noiseProfileDb: FloatArray? = null

    private val fftSize = 16384
    private val hopSize = 1024 // ~21 ms update rate at 48kHz

    companion object {
        @Volatile var pendingAction: String? = null
        private var instanceRef: TuningAudioPlugin? = null

        fun notifyPendingAction(action: String) {
            val plugin = instanceRef ?: return
            val data = JSObject()
            data.put("action", action)
            plugin.notifyListeners("widgetAction", data, true)
        }
    }

    override fun load() {
        super.load()
        instanceRef = this
    }

    @PluginMethod
    fun startAudio(call: PluginCall) {
        if (getPermissionState("microphone") != PermissionState.GRANTED) {
            requestPermissionForAlias("microphone", call, "micPermissionCallback")
            return
        }
        startCaptureInternal(call)
    }

    @PermissionCallback
    private fun micPermissionCallback(call: PluginCall) {
        if (getPermissionState("microphone") == PermissionState.GRANTED) {
            startCaptureInternal(call)
        } else {
            call.reject("Permissão de microfone negada.")
        }
    }

    private fun startCaptureInternal(call: PluginCall) {
        stopCaptureInternal()

        minHz = call.getDouble("minHz") ?: 30.0
        maxHz = call.getDouble("maxHz") ?: 1100.0
        gateDb = call.getDouble("gateDb") ?: -42.0

        val candidates = listOf(
            Pair(MediaRecorder.AudioSource.UNPROCESSED, "UNPROCESSED"),
            Pair(MediaRecorder.AudioSource.VOICE_RECOGNITION, "VOICE_RECOGNITION"),
            Pair(MediaRecorder.AudioSource.MIC, "MIC")
        )

        val sampleRate = 48000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_FLOAT
        )
        val bufferBytes = max(minBuf * 2, hopSize * 4 * 4)

        var created: AudioRecord? = null
        var chosenLabel = "MIC"

        for ((source, label) in candidates) {
            try {
                val rec = AudioRecord(
                    source,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_FLOAT,
                    bufferBytes
                )
                if (rec.state == AudioRecord.STATE_INITIALIZED) {
                    created = rec
                    chosenLabel = label
                    break
                } else {
                    rec.release()
                }
            } catch (_: Throwable) {}
        }

        if (created == null) {
            call.reject("Não foi possível inicializar o microfone nativo.")
            return
        }

        audioRecord = created
        activeSourceLabel = chosenLabel
        activeSampleRate = sampleRate
        isRunning.set(true)
        created.startRecording()

        audioThread = Thread({ runAudioLoop(created, sampleRate) }, "TuningNow-DSP").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }

        val ret = JSObject()
        ret.put("source", chosenLabel)
        ret.put("sampleRate", sampleRate)
        ret.put("fftSize", fftSize)
        call.resolve(ret)
    }

    @PluginMethod
    fun stopAudio(call: PluginCall) {
        stopCaptureInternal()
        call.resolve()
    }

    private fun stopCaptureInternal() {
        isRunning.set(false)
        try {
            audioThread?.join(300)
        } catch (_: Throwable) {}
        audioThread = null
        try {
            audioRecord?.stop()
        } catch (_: Throwable) {}
        try {
            audioRecord?.release()
        } catch (_: Throwable) {}
        audioRecord = null
    }

    @PluginMethod
    fun setParams(call: PluginCall) {
        call.getDouble("minHz")?.let { minHz = it }
        call.getDouble("maxHz")?.let { maxHz = it }
        call.getDouble("gateDb")?.let { gateDb = it }
        call.getDouble("noiseMarginDb")?.let { noiseMarginDb = it }
        call.resolve()
    }

    @PluginMethod
    fun setNoiseProfile(call: PluginCall) {
        val arr = call.getArray("bins")
        if (arr == null || arr.length() == 0) {
            noiseProfileDb = null
        } else {
            val out = FloatArray(arr.length())
            for (i in 0 until arr.length()) {
                out[i] = arr.getDouble(i).toFloat()
            }
            noiseProfileDb = out
        }
        call.resolve()
    }

    @PluginMethod
    fun vibrate(call: PluginCall) {
        val ms = (call.getInt("ms") ?: 30).toLong()
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        } catch (_: Throwable) {}
        call.resolve()
    }

    @PluginMethod
    fun setOrientationLock(call: PluginCall) {
        val mode = call.getString("mode") ?: "auto"
        activity?.runOnUiThread {
            activity.requestedOrientation = when (mode) {
                "landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                "portrait" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        call.resolve()
    }

    @PluginMethod
    fun setKeepScreenOn(call: PluginCall) {
        val enabled = call.getBoolean("enabled") ?: true
        activity?.runOnUiThread {
            if (enabled) {
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        call.resolve()
    }

    @PluginMethod
    fun updateWidgetState(call: PluginCall) {
        val targetHz = call.getString("targetHz") ?: "175.0"
        val targetNote = call.getString("targetNote") ?: "F3"
        val noiseActive = call.getBoolean("noiseActive") ?: false

        val prefs = context.getSharedPreferences(TuningWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(TuningWidgetProvider.KEY_TARGET_HZ, targetHz)
            .putString(TuningWidgetProvider.KEY_TARGET_NOTE, targetNote)
            .putBoolean(TuningWidgetProvider.KEY_NOISE_ACTIVE, noiseActive)
            .apply()

        TuningWidgetProvider.updateAllWidgets(context)
        call.resolve()
    }

    @PluginMethod
    fun getPendingAction(call: PluginCall) {
        val act = pendingAction
        pendingAction = null
        val ret = JSObject()
        if (act != null) {
            ret.put("action", act)
        }
        call.resolve(ret)
    }

    private fun runAudioLoop(record: AudioRecord, sampleRate: Int) {
        val readBuf = FloatArray(hopSize)
        val ringBuf = FloatArray(fftSize)
        var ringPos = 0

        val window = FloatArray(fftSize) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))).toFloat()
        }
        val real = DoubleArray(fftSize)
        val imag = DoubleArray(fftSize)
        val magDb = FloatArray(fftSize / 2)
        val binWidth = sampleRate.toDouble() / fftSize

        while (isRunning.get()) {
            val read = record.read(readBuf, 0, hopSize, AudioRecord.READ_BLOCKING)
            if (read <= 0) continue

            for (i in 0 until read) {
                ringBuf[ringPos] = readBuf[i]
                ringPos = (ringPos + 1) % fftSize
            }

            // Copy ring buffer with Hann window
            for (i in 0 until fftSize) {
                val idx = (ringPos + i) % fftSize
                real[i] = (ringBuf[idx] * window[i]).toDouble()
                imag[i] = 0.0
            }

            fftRadix2(real, imag)

            // Convert bins up to 1300 Hz to dB
            val maxLearnBin = min(magDb.size - 1, (1300.0 / binWidth).toInt() + 2)
            val normScale = 2.0 / (fftSize * 0.5)
            for (i in 0..maxLearnBin) {
                val m = sqrt(real[i] * real[i] + imag[i] * imag[i]) * normScale
                magDb[i] = if (m > 1e-7) (20.0 * log10(m)).toFloat() else -120f
            }

            val sMin = max(2, (minHz / binWidth).toInt())
            val sMax = min(maxLearnBin - 2, (maxHz / binWidth).toInt() + 1)
            val profile = noiseProfileDb
            val hasProfile = profile != null && profile.size > sMax

            var peakBin = -1
            var peakDb = -120.0
            var rawMaxDb = -120.0
            var bestScore = -120.0

            for (i in sMin..sMax) {
                val v = magDb[i].toDouble()
                if (v > rawMaxDb) rawMaxDb = v
                if (v < gateDb) continue
                if (hasProfile && profile != null) {
                    val snr = v - profile[i].toDouble()
                    if (snr < noiseMarginDb) continue
                    if (snr > bestScore) {
                        bestScore = snr
                        peakDb = v
                        peakBin = i
                    }
                } else if (v > peakDb) {
                    peakDb = v
                    peakBin = i
                }
            }

            var detectedHz: Double? = null
            if (peakBin > 1 && peakDb >= gateDb) {
                // Sub-harmonic check (0.5x)
                val halfBin = Math.round(peakBin / 2.0).toInt()
                if (halfBin >= sMin) {
                    var bestSub = halfBin
                    for (j in max(sMin, halfBin - 2)..min(sMax, halfBin + 2)) {
                        if (magDb[j] > magDb[bestSub]) bestSub = j
                    }
                    if (magDb[bestSub] >= peakDb - 9.0 && magDb[bestSub] >= gateDb) {
                        peakBin = bestSub
                        peakDb = magDb[bestSub].toDouble()
                    }
                }

                // Parabolic interpolation on linear magnitude
                val y1 = Math.pow(10.0, magDb[peakBin - 1] / 20.0)
                val y2 = Math.pow(10.0, magDb[peakBin] / 20.0)
                val y3 = Math.pow(10.0, magDb[peakBin + 1] / 20.0)
                val denom = y1 - 2.0 * y2 + y3
                var delta = if (kotlin.math.abs(denom) > 1e-12) 0.5 * (y1 - y3) / denom else 0.0
                delta = max(-0.5, min(0.5, delta))
                detectedHz = (peakBin + delta) * binWidth
            }

            val payload = JSObject()
            if (detectedHz != null) {
                payload.put("hz", detectedHz)
            } else {
                payload.put("hz", JSObject.NULL)
            }
            payload.put("peakDb", peakDb)
            payload.put("rawMaxDb", rawMaxDb)
            payload.put("source", activeSourceLabel)
            payload.put("sampleRate", sampleRate)
            notifyListeners("audioFrame", payload, false)
        }
    }

    private fun fftRadix2(real: DoubleArray, imag: DoubleArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while ((j and bit) != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wlenRe = cos(ang)
            val wlenIm = kotlin.math.sin(ang)
            var i = 0
            while (i < n) {
                var wRe = 1.0
                var wIm = 0.0
                for (k in 0 until len / 2) {
                    val uRe = real[i + k]
                    val uIm = imag[i + k]
                    val vRe = real[i + k + len / 2] * wRe - imag[i + k + len / 2] * wIm
                    val vIm = real[i + k + len / 2] * wIm + imag[i + k + len / 2] * wRe
                    real[i + k] = uRe + vRe
                    imag[i + k] = uIm + vIm
                    real[i + k + len / 2] = uRe - vRe
                    imag[i + k + len / 2] = uIm - vIm
                    val nextRe = wRe * wlenRe - wIm * wlenIm
                    wIm = wRe * wlenIm + wIm * wlenRe
                    wRe = nextRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    override fun handleOnDestroy() {
        stopCaptureInternal()
        if (instanceRef === this) instanceRef = null
        super.handleOnDestroy()
    }
}
