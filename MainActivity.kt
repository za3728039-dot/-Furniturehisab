package com.example.furniturehisab

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.text.InputType
import android.speech.RecognizerIntent
import android.util.Base64
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import org.json.*
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.*

class MainActivity : ComponentActivity() {
    val APP_VER = 12
    val FB_URL = "https://zfh-ledger-default-rtdb.firebaseio.com"
    val BLOCK_URL = "https://cdn.jsdelivr.net/gh/za3728039-dot/-Furniturehisab@main/blocked.txt"
    val VER_URL = "https://cdn.jsdelivr.net/gh/za3728039-dot/-Furniturehisab@main/version.txt"
    val VER_RAW = "https://raw.githubusercontent.com/za3728039-dot/-Furniturehisab/main/version.txt"
    val C_DARK = Color.parseColor("#0B4628")
    val C_GREEN = Color.parseColor("#0D6832")
    val C_GOLD = Color.parseColor("#D4AF37")
    val C_RED = Color.parseColor("#C62828")

    lateinit var prefs: SharedPreferences
    lateinit var rootLayout: LinearLayout
    lateinit var contentFrame: FrameLayout
    var currentTab = 0; var isAdding = false; var hisabSub = 0
    var selectedParty = "ALL"; var searchQuery = ""
    var hisabStartMs = 0L; var hisabEndMs = Long.MAX_VALUE
    var isUnlocked = false; var updOpen = false
    var calcExpr = ""
    var photoCb: ((String) -> Unit)? = null; var voiceCb: ((String) -> Unit)? = null
    var editIdx = -1; val tempPhotos = mutableListOf<String>()

    fun isDark() = prefs.getBoolean("dark_mode", false)
    fun bgCol() = if (isDark()) Color.parseColor("#0A0F0D") else Color.parseColor("#F2F6F4")
    fun cardCol() = if (isDark()) Color.parseColor("#131C18") else Color.WHITE
    fun txtCol() = if (isDark()) Color.WHITE else Color.BLACK
    fun subCol() = if (isDark()) Color.parseColor("#BBBBBB") else Color.DKGRAY

    val camL = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { b -> if (b != null) photoCb?.invoke(bmpToB64(b)) }
    val galL = registerForActivityResult(ActivityResultContracts.GetContent()) { u -> if (u != null) try { contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it)?.let { b -> photoCb?.invoke(bmpToB64(b)) } } } catch (_: Exception) {} }
    val vocL = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> if (r.resultCode == RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { voiceCb?.invoke(it) } }
    val lockL = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> if (r.resultCode == RESULT_OK) { isUnlocked = true; startFlow() } else finish() }
    val expL = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u ->
        if (u != null) try { val o = JSONObject(); listOf("items", "payments", "expenses", "karigars", "trash").forEach { o.put(it, getArr(it)) }; contentResolver.openOutputStream(u)?.use { it.write(o.toString().toByteArray()) }; toast("Backup Saved!") } catch (_: Exception) { toast("Failed") }
    }
    val impL = registerForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) try { val o = JSONObject(contentResolver.openInputStream(u)?.bufferedReader()?.readText() ?: return@registerForActivityResult); val ed = prefs.edit(); listOf("items", "payments", "expenses", "karigars", "trash").forEach { if (o.has(it)) ed.putString(it, o.getJSONArray(it).toString()) }; ed.apply(); syncCloud(); renderTab(); toast("Restored!") } catch (_: Exception) { toast("Invalid File") }
    }

    override fun onCreate(s: Bundle?) { super.onCreate(s); prefs = getSharedPreferences("zfh_prefs", MODE_PRIVATE); showSplash() }
    override fun onResume() { super.onResume(); val ph = prefs.getString("user_phone", "") ?: ""; if (isUnlocked && ph.length == 10 && !updOpen) checkUpdate(false) }

    fun showSplash() {
        val sp = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(Color.parseColor("#061A10"))
            val logo = ImageView(context).apply {
                setImageResource(R.mipmap.zfh_icon)
                layoutParams = LinearLayout.LayoutParams(260, 260).apply { bottomMargin = 28 }
                alpha = 0f; scaleX = 0.7f; scaleY = 0.7f
            }
            addView(logo)
            addView(TextView(context).apply { text = "ZFH LEDGER"; textSize = 30f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); gravity = Gravity.CENTER; letterSpacing = 0.14f })
            addView(TextView(context).apply { text = "PREMIUM FURNITURE LEDGER"; textSize = 11f; setTextColor(Color.parseColor("#B9E4C9")); setPadding(0, 12, 0, 0); gravity = Gravity.CENTER; letterSpacing = 0.2f })
            logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(800).start()
        }
        setContentView(sp)
        Handler(Looper.getMainLooper()).postDelayed({ checkSec() }, 1350)
    }

    fun checkSec() {
        if (prefs.getBoolean("lock_on", false) && !isUnlocked) try { @Suppress("DEPRECATION") val i = (getSystemService(KEYGUARD_SERVICE) as KeyguardManager).createConfirmDeviceCredentialIntent("ZFH Ledger", "Unlock"); if (i != null) { lockL.launch(i); return } } catch (_: Exception) {}
        isUnlocked = true; startFlow()
    }

    fun startFlow() {
        val ph = prefs.getString("user_phone", "") ?: ""; if (ph.length != 10) { showReg(); return }
        Thread { var blk = false; try { blk = URL("$BLOCK_URL?t=${System.currentTimeMillis()}").readText().lines().any { it.trim() == ph } } catch (_: Exception) {}; runOnUiThread { if (blk) setContentView(TextView(this).apply { text = "⛔ Account Blocked"; textSize = 24f; setTextColor(C_RED); gravity = Gravity.CENTER }) else { buildUI(); regCloud(); checkUpdate(false) } } }.start()
    }

    private fun readUrl(u: String): String {
        val c = (URL("$u?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply { useCaches = false; setRequestProperty("Cache-Control", "no-cache"); connectTimeout = 7000; readTimeout = 7000 }
        val txt = c.inputStream.bufferedReader().readText(); c.disconnect(); return txt
    }

    fun checkUpdate(manual: Boolean) {
        Thread {
            var latest = 0; var dl = ""
            try {
                val fb = readUrl("$FB_URL/app_update.json")
                if (fb.trim().startsWith("{")) {
                    val o = JSONObject(fb)
                    latest = o.optInt("version", 0); dl = o.optString("url", "")
                }
            } catch (_: Exception) {}
            if (latest == 0 || !dl.startsWith("http")) {
                try {
                    val raw = try { readUrl(VER_URL) } catch (_: Exception) { readUrl(VER_RAW) }
                    val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    latest = lines.getOrNull(0)?.toIntOrNull() ?: 0; dl = lines.getOrNull(1) ?: ""
                } catch (_: Exception) {}
            }
            runOnUiThread {
                if (latest > APP_VER && dl.startsWith("http") && !updOpen) {
                    updOpen = true
                    AlertDialog.Builder(this).setTitle("🆕 Update Available (v$latest)").setMessage("ZFH Ledger का नया वर्ज़न आ गया है! अभी डाउनलोड करें?")
                        .setPositiveButton("Update Now") { _, _ -> updOpen = false; downloadInApp(dl, latest) }
                        .setNegativeButton("Later") { _, _ -> updOpen = false }.setOnDismissListener { updOpen = false }.show()
                } else if (manual) {
                    if (latest > 0) toast("App is up to date (v$APP_VER)!")
                    else toast("❌ Update server से कनेक्ट नहीं हुआ")
                }
            }
        }.start()
    }

    fun downloadInApp(dlUrl: String, ver: Int) {
        val pb = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 24, 0, 12) }
        }
        val txtStatus = TextView(this).apply {
            text = "v$ver डाउनलोड हो रहा है... 0%"
            textSize = 14f
            setTextColor(txtCol())
            gravity = Gravity.CENTER
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 30, 40, 30)
            setBackgroundColor(cardCol())
            addView(txtStatus)
            addView(pb)
        }
        val dlg = AlertDialog.Builder(this)
            .setTitle("⬇️ Update Download")
            .setView(box)
            .setCancelable(false)
            .create()
        dlg.show()

        Thread {
            try {
                val outFile = java.io.File(getExternalFilesDir(null), "ZFH-Ledger-v$ver.apk")
                if (outFile.exists()) outFile.delete()

                val conn = (URL(dlUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15000
                    readTimeout = 30000
                }
                conn.connect()

                val total = conn.contentLength
                val input = conn.inputStream
                val output = java.io.FileOutputStream(outFile)
                val data = ByteArray(8192)
                var downloaded = 0L
                var count: Int

                while (input.read(data).also { count = it } != -1) {
                    downloaded += count
                    output.write(data, 0, count)
                    if (total > 0) {
                        val pct = ((downloaded * 100) / total).toInt()
                        runOnUiThread {
                            pb.progress = pct
                            txtStatus.text = "डाउनलोड हो रहा है... $pct%"
                        }
                    }
                }
                output.flush()
                output.close()
                input.close()

                runOnUiThread {
                    dlg.dismiss()
                    try {
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            this,
                            "$packageName.fileprovider",
                            outFile
                        )
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(intent)
                    } catch (_: Exception) {
                        toast("Install error: FileProvider check karein")
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dlUrl)))
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    dlg.dismiss()
                    toast("Download fail! Browser se khol rahe hain...")
                    try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dlUrl))) } catch (_: Exception) {}
                }
            }
        }.start()
    }

    fun buildUI() {
        rootLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bgCol()) }; rootLayout.setOnApplyWindowInsetsListener { v, i -> applyInsets(v, i) }
        rootLayout.addView(LinearLayout(this).apply {
            setBackgroundColor(C_DARK); setPadding(36, 22, 36, 22); gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply { setImageResource(R.mipmap.zfh_icon); layoutParams = LinearLayout.LayoutParams(64, 64).apply { rightMargin = 16 } })
            addView(TextView(context).apply { text = "ZFH Ledger"; textSize = 19f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            addView(TextView(context).apply { text = "❓"; textSize = 19f; setPadding(14, 6, 14, 6); setOnClickListener { showHelp() } })
            addView(TextView(context).apply { text = "🌐"; textSize = 20f; setPadding(14, 6, 8, 6); setOnClickListener { pickLang { buildUI() } } })
        })
        val stage = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        stage.addView(ImageView(this).apply {
            setImageResource(R.mipmap.zfh_icon); alpha = 0.08f; scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = FrameLayout.LayoutParams(540, 540, Gravity.CENTER)
        })
        contentFrame = FrameLayout(this).apply { layoutParams = FrameLayout.LayoutParams(-1, -1) }
        stage.addView(contentFrame); rootLayout.addView(stage)
        val nav = LinearLayout(this).apply { setBackgroundColor(if (isDark()) Color.parseColor("#0D1612") else Color.WHITE); elevation = 12f; setPadding(8, 14, 8, 14) }
        val hOpen = isFeatOpen("bill") || isFeatOpen("exp") || isFeatOpen("kar") || isFeatOpen("mon")
        val tabs = listOf(
            "🏠\n${t("home")}",
            "${if (isFeatOpen("calc")) "🧮" else "🔒"}\n${t("calc")}",
            "${if (isFeatOpen("search")) "🔍" else "🔒"}\n${t("search")}",
            "${if (hOpen) "💰" else "🔒"}\n${t("hisab")}",
            "⚙️\n${t("profile")}"
        )
        tabs.forEachIndexed { i, lbl ->
            nav.addView(TextView(this).apply {
                text = lbl; textSize = 11f; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                setTextColor(if (i == currentTab && !isAdding) (if (isDark()) C_GOLD else C_DARK) else Color.GRAY)
                if (i == currentTab && !isAdding) setTypeface(null, Typeface.BOLD)
                setOnClickListener { isAdding = false; editIdx = -1; currentTab = i; buildUI() }
            })
        }
        rootLayout.addView(nav); setContentView(rootLayout); renderTab()
        if (!prefs.getBoolean("seen_guide", false)) {
            prefs.edit().putBoolean("seen_guide", true).apply()
            showHelp()
        }
    }

    fun renderTab() {
        contentFrame.removeAllViews()
        if (isAdding) { renderAddEdit(); return }
        when (currentTab) {
            0 -> renderHome(false)
            1 -> if (isFeatOpen("calc")) renderCalc() else showLockedFeature("calc", "Calculator", 100)
            2 -> if (isFeatOpen("search")) renderHome(true) else showLockedFeature("search", "Search", 100)
            3 -> if (isFeatOpen("bill") || isFeatOpen("exp") || isFeatOpen("kar") || isFeatOpen("mon")) renderHisab() else showLockedFeature("bill", "Hisab (Bill & PDF)", 100)
            4 -> renderProfile()
        }
    }

    fun pickPhoto(cb: (String) -> Unit) { photoCb = cb; AlertDialog.Builder(this).setTitle(t("ph")).setItems(arrayOf("📷 Camera", "🖼️ Gallery")) { _, w -> if (w == 0) camL.launch(null) else galL.launch("image/*") }.show() }
    fun pickDate(cb: (Long) -> Unit) { val c = Calendar.getInstance(); DatePickerDialog(this, { _, y, m, d -> cb(Calendar.getInstance().apply { set(y, m, d, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis) }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show() }
    fun confirmDel(yes: () -> Unit) = AlertDialog.Builder(this).setTitle("Delete?").setPositiveButton("Yes") { _, _ -> yes() }.setNegativeButton("No", null).show()
    fun getArr(k: String) = try { JSONArray(prefs.getString(k, "[]")) } catch (_: Exception) { JSONArray() }
    fun bmpToB64(b: Bitmap): String { val sc = Bitmap.createScaledBitmap(b, 360, (b.height * 360f / b.width).toInt().coerceAtLeast(1), true); val out = ByteArrayOutputStream(); sc.compress(Bitmap.CompressFormat.JPEG, 55, out); return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) }
    fun b64ToBmp(s: String) = try { val b = Base64.decode(s, Base64.DEFAULT); BitmapFactory.decodeByteArray(b, 0, b.size) } catch (_: Exception) { null }
    fun pillBtn(txt: String, col: Int, click: () -> Unit) = Button(this).apply { text = txt; setTextColor(Color.WHITE); isAllCaps = false; textSize = 14f; background = GradientDrawable().apply { setColor(col); cornerRadius = 40f }; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 }; setOnClickListener { click() } }
    fun cardBox(col: Int) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(26, 22, 26, 22); background = GradientDrawable().apply { setColor(col); cornerRadius = 26f; if (isDark() || col == C_DARK) setStroke(2, C_GOLD) }; elevation = 4f; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 } }
    fun inBox(h: String, v: String, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(this).apply { hint = h; setText(v); inputType = type; setTextColor(txtCol()); setHintTextColor(Color.GRAY); setPadding(26, 22, 26, 22); background = GradientDrawable().apply { setColor(cardCol()); cornerRadius = 22f; setStroke(2, if (isDark()) C_GOLD else Color.GRAY) }; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 } }
    fun applyInsets(v: View, i: WindowInsets): WindowInsets { if (Build.VERSION.SDK_INT >= 30) { val b = i.getInsets(WindowInsets.Type.systemBars()); v.setPadding(b.left, b.top, b.right, b.bottom) } else { @Suppress("DEPRECATION") v.setPadding(i.systemWindowInsetLeft, i.systemWindowInsetTop, i.systemWindowInsetRight, i.systemWindowInsetBottom) }; return i }
    fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
}
