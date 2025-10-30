package com.example.odometerv7.ml

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.json.JSONObject
import org.pytorch.IValue
import org.pytorch.Module
import org.pytorch.Tensor
import org.pytorch.torchvision.TensorImageUtils
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import kotlin.collections.filterValues
import kotlin.collections.joinToString
import kotlin.collections.set
import kotlin.collections.toMap
import kotlin.io.use
import kotlin.let
import kotlin.math.exp
import kotlin.ranges.until
import kotlin.text.isDigit
import kotlin.text.toIntOrNull
import kotlin.to

class ParseqRunner(private val context: Context) {

    private val TAG = "ParseqRunner"

    private val module: Module by lazy {
        val ptl = "parseq_fp32.ptl"
        val pt = "parseq_fp32.pt"
        val chosen = if (assetExists(ptl)) ptl else pt
        Module.load(copyAssetToFile(chosen))
    }

    private val imgH: Int
    private val imgW: Int

    private val id2tok: Map<Int, String>
    private val bosIds: Set<Int>
    private val eosIds: Set<Int>
    private val padIds: Set<Int>
    private val digitIds: Set<Int>

    init {
        val meta = readJsonAsset("parseq_meta.json")
        imgH = meta.optInt("height", 32)
        imgW = meta.optInt("width", 128)

        val vocab =
            readJsonAssetOrNull("parseq_vocab_fixed.json")
                ?: readJsonAsset("parseq_vocab.json")

        val tmp = mutableMapOf<Int, String>()
        val it = vocab.keys()
        while (it.hasNext()) {
            val k = it.next()
            k.toIntOrNull()?.let { id -> tmp[id] = vocab.optString(k) }
        }
        id2tok = tmp.toMap()

        bosIds = id2tok.filterValues { it == "[B]" }.keys
        eosIds = id2tok.filterValues { it == "[E]" }.keys
        padIds = id2tok.filterValues { it == "[P]" }.keys
        digitIds = id2tok.filterValues { it.length == 1 && it[0].isDigit() }.keys
    }

    fun inferDigits(bitmap: Bitmap): Pair<String, Float> = predictDigits(bitmap)

    fun predictDigits(bitmap: Bitmap): Pair<String, Float> {
        val resized = Bitmap.createScaledBitmap(bitmap, imgW, imgH, true)
        val input: Tensor = TensorImageUtils.bitmapToFloat32Tensor(
            resized,
            floatArrayOf(0.5f, 0.5f, 0.5f),
            floatArrayOf(0.5f, 0.5f, 0.5f)
        )

        val out: Tensor = module.forward(IValue.from(input)).toTensor()
        val shape = out.shape() // [1, T, V]
        require(shape.size == 3) { "Unexpected logits shape: ${shape.joinToString()}" }
        val T = shape[1].toInt()
        val V = shape[2].toInt()

        val probs = out.dataAsFloatArray
        softmaxInPlaceRowMajor(probs, T, V)
        val (ids, avgP) = greedyUntilEos(probs, T, V, maxDigits = 12)

        val sb = kotlin.text.StringBuilder()
        for (id in ids) {
            val tok = id2tok[id] ?: continue
            if (tok.length == 1 && tok[0].isDigit()) sb.append(tok)
        }
        return sb.toString() to avgP
    }

    private fun greedyUntilEos(probs: FloatArray, T: Int, V: Int, maxDigits: Int)
            : Pair<List<Int>, Float> {
        val out = kotlin.collections.ArrayList<Int>(T)
        var sumP = 0f
        var steps = 0
        var base = 0
        for (t in 0 until T) {
            var best = 0; var bestP = -1f
            for (v in 0 until V) {
                val p = probs[base + v]
                if (p > bestP) { bestP = p; best = v }
            }
            if (best in eosIds || best in padIds) break
            if (best in bosIds) { base += V; continue }
            if (best in digitIds) {
                out.add(best); sumP += bestP; steps++
                if (out.size >= maxDigits) break
            }
            base += V
        }
        val avg = if (steps > 0) sumP/steps else 0f
        return out to avg
    }

    private fun softmaxInPlaceRowMajor(x: FloatArray, T: Int, V: Int) {
        var base = 0
        for (t in 0 until T) {
            var mx = Float.NEGATIVE_INFINITY
            for (v in 0 until V) mx = kotlin.comparisons.maxOf(mx, x[base + v])
            var sum = 0.0
            for (v in 0 until V) {
                val e = exp((x[base + v] - mx).toDouble())
                x[base + v] = e.toFloat()
                sum += e
            }
            val inv = (1.0 / sum).toFloat()
            for (v in 0 until V) x[base + v] *= inv
            base += V
        }
    }

    // helpers
    private fun readJsonAsset(name: String): JSONObject {
        return try {
            val sb = kotlin.text.StringBuilder()
            context.assets.open(name).use { ins ->
                BufferedReader(InputStreamReader(ins)).use { br ->
                    while (true) { val line = br.readLine() ?: break; sb.append(line) }
                }
            }
            JSONObject(sb.toString())
        } catch (e: Exception) { Log.e(TAG, "readJsonAsset $name: ${e.message}"); JSONObject() }
    }
    private fun readJsonAssetOrNull(name: String): JSONObject? = try {
        val sb = kotlin.text.StringBuilder()
        context.assets.open(name).use { ins ->
            BufferedReader(InputStreamReader(ins)).use { br ->
                while (true) { val line = br.readLine() ?: break; sb.append(line) }
            }
        }
        JSONObject(sb.toString())
    } catch (_: Exception) { null }

    private fun assetExists(name: String) = try {
        context.assets.open(name).close(); true
    } catch (_: Exception) { false }

    private fun copyAssetToFile(assetName: String): String {
        val outFile = File(context.filesDir, assetName)
        if (outFile.exists() && outFile.length() > 0) return outFile.absolutePath
        context.assets.open(assetName).use { input ->
            FileOutputStream(outFile).use { output ->
                val buf = ByteArray(8 * 1024)
                while (true) { val r = input.read(buf); if (r <= 0) break; output.write(buf, 0, r) }
                output.flush()
            }
        }
        return outFile.absolutePath
    }
}
