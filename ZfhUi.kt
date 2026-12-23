package com.example.furniturehisab

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.text.*
import android.util.Base64
import android.view.*
import android.widget.*
import org.json.*
import java.text.SimpleDateFormat
import java.util.*

fun MainActivity.swipeSaveBtn(label: String, onSave: (reset: () -> Unit) -> Unit): View {
    val fl = FrameLayout(this).apply {
        layoutParams = LinearLayout.LayoutParams(-1, 148).apply { topMargin = 10; bottomMargin = 18 }
    }
    val trackBg = GradientDrawable().apply {
        setColor(Color.parseColor("#0B3D24")); cornerRadius = 74f; setStroke(4, C_GOLD)
    }
    fl.background = trackBg
    val tv = TextView(this).apply {
        text = "$label  »"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); gravity = Gravity.CENTER
        layoutParams = FrameLayout.LayoutParams(-1, -1)
    }
    val thumb = GradientDrawable().apply {
        shape = GradientDrawable.OVAL; setColor(C_GOLD); setStroke(4, Color.WHITE); setSize(112, 112)
    }
    var done = false
    val sb = SeekBar(this).apply {
        max = 100; progress = 0; splitTrack = false
        layoutParams = FrameLayout.LayoutParams(-1, -1)
        progressDrawable = GradientDrawable().apply { setColor(Color.TRANSPARENT) }
        this.thumb = thumb
        setPadding(64, 0, 64, 0)
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                if (done) return
                tv.text = if (p > 25) "Keep Swiping..." else "$label  »"
                trackBg.setColor(if (p > 60) C_GREEN else Color.parseColor("#0B3D24"))
            }
            override fun onStartTrackingTouch(s: SeekBar?) { s?.parent?.requestDisallowInterceptTouchEvent(true) }
            override fun onStopTrackingTouch(s: SeekBar?) {
                if (done || s == null) return
                if (s.progress >= 82) {
                    done = true; s.progress = 100; s.isEnabled = false
                    tv.text = "Saved ✓"; tv.setTextColor(Color.WHITE); trackBg.setColor(C_GREEN)
                    s.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    val reset = { done = false; s.progress = 0; s.isEnabled = true; tv.text = "$label  »"; tv.setTextColor(C_GOLD); trackBg.setColor(Color.parseColor("#0B3D24")) }; s.postDelayed({ onSave(reset) }, 180)
                } else {
                    s.progress = 0; tv.text = "$label  »"; trackBg.setColor(Color.parseColor("#0B3D24"))
                }
            }
        })
    }
    fl.addView(tv); fl.addView(sb)
    return fl
}

fun MainActivity.showReg() {
    val sc = ScrollView(this).apply { setBackgroundColor(bgCol()) }; val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 64, 48, 48) }
    sc.addView(box); box.setOnApplyWindowInsetsListener { v, i -> applyInsets(v, i) }
    val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    topRow.addView(pillBtn("🌐 ${ZFH_LANGS.find { it.first == (prefs.getString("lang", "hi") ?: "hi") }?.second}", C_GREEN) { pickLang { showReg() } }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 10 } })
    topRow.addView(pillBtn("❓ How to Use", C_DARK) { showHelp() }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
    box.addView(topRow)
    box.addView(TextView(this).apply { text = "ZFH Ledger"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK); setPadding(0, 16, 0, 12) })
    var dp = prefs.getString("user_dp", "") ?: ""
    val img = ImageView(this).apply { layoutParams = LinearLayout.LayoutParams(150, 150).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = 12 }; setBackgroundColor(Color.LTGRAY); scaleType = ImageView.ScaleType.CENTER_CROP; if (dp.isNotEmpty()) b64ToBmp(dp)?.let { setImageBitmap(it) } }
    box.addView(img); box.addView(pillBtn("📷 ${t("ph")}", Color.DKGRAY) { pickPhoto { b -> dp = b; b64ToBmp(b)?.let { img.setImageBitmap(it) } } })
    val eN = inBox("Full Name *", prefs.getString("user_name", "") ?: "")
    val eP = inBox("10-Digit Mobile (91/0 auto-fix) *", prefs.getString("user_phone", "") ?: "", InputType.TYPE_CLASS_PHONE).apply { filters = arrayOf(InputFilter.LengthFilter(13)) }
    val ePin = inBox("4-Digit PIN *", prefs.getString("user_pin", "") ?: "", InputType.TYPE_CLASS_NUMBER).apply { filters = arrayOf(InputFilter.LengthFilter(4)) }
    val eSec = inBox("Security Answer (City / Pet) *", prefs.getString("user_sec", "") ?: "")
    val eS = inBox("Shop Name (Optional)", prefs.getString("user_shop", "") ?: "")
    box.addView(eN); box.addView(eP); box.addView(ePin); box.addView(eSec); box.addView(eS)
    box.addView(pillBtn(t("login"), C_DARK) {
        val nm = eN.text.toString().trim()
        val rawPh = eP.text.toString().filter { it.isDigit() }
        val ph = if (rawPh.length >= 10) rawPh.takeLast(10) else rawPh
        val pin = ePin.text.toString().trim(); val sec = eSec.text.toString().trim()
        if (ph.length != 10) { toast("Enter valid 10-digit number"); return@pillBtn }
        if (pin.length != 4 || !pin.all { it.isDigit() }) { toast("Enter 4-digit PIN"); return@pillBtn }
        if (nm.isEmpty() || sec.isEmpty()) { toast("Enter name & security answer"); return@pillBtn }
        val lockUntil = prefs.getLong("lock_until", 0L)
        if (System.currentTimeMillis() < lockUntil) {
            val mins = ((lockUntil - System.currentTimeMillis()) / 60000L) + 1
            AlertDialog.Builder(this).setTitle("🔒 Account Locked").setMessage("3 गलत कोशिशों के कारण लॉगिन $mins मिनट के लिए बंद है। आप नीचे 'Forgot PIN?' से अपना PIN रीसेट कर सकते हैं।").setPositiveButton("OK", null).show()
            return@pillBtn
        }
        toast("Checking cloud...")
        recoverCloud(ph, pin) { ok ->
            if (ok) {
                prefs.edit().putInt("wrong_tries", 0).putLong("lock_until", 0L).putString("user_name", nm).putString("user_phone", ph).putString("user_pin", pin).putString("user_sec", sec).putString("user_shop", eS.text.toString().trim()).putString("user_dp", dp).apply()
                startFlow()
            } else {
                val tries = prefs.getInt("wrong_tries", 0) + 1
                if (tries >= 3) {
                    prefs.edit().putInt("wrong_tries", 0).putLong("lock_until", System.currentTimeMillis() + 15 * 60 * 1000L).apply()
                    AlertDialog.Builder(this).setTitle("🔒 3 गलत कोशिशें!").setMessage("सुरक्षा के लिए लॉगिन 15 मिनट के लिए लॉक हो गया है। सही PIN याद न हो तो '🔑 Forgot PIN?' से रीसेट करें।").setPositiveButton("OK", null).show()
                } else {
                    prefs.edit().putInt("wrong_tries", tries).apply()
                    toast("गलत PIN! (${3 - tries} कोशिश बाकी)")
                }
            }
        }
    })
    box.addView(pillBtn("🔑 Forgot PIN?", Color.DKGRAY) {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 10) }
        val fP = inBox("10-Digit Mobile", "", InputType.TYPE_CLASS_PHONE).apply { filters = arrayOf(InputFilter.LengthFilter(13)) }
        val fA = inBox("Security Answer", "")
        val fN = inBox("New 4-Digit PIN", "", InputType.TYPE_CLASS_NUMBER).apply { filters = arrayOf(InputFilter.LengthFilter(4)) }
        l.addView(fP); l.addView(fA); l.addView(fN)
        AlertDialog.Builder(this).setTitle("🔑 Reset PIN").setView(l).setPositiveButton("Reset") { _, _ ->
            val rp = fP.text.toString().filter { it.isDigit() }; val p = if (rp.length >= 10) rp.takeLast(10) else rp
            val np = fN.text.toString().trim()
            if (p.length == 10 && np.length == 4 && np.all { it.isDigit() }) resetPinCloud(p, fA.text.toString(), np) { ok -> if (ok) { toast("PIN Updated! Now Login"); eP.setText(p); ePin.setText(np) } }
            else toast("Enter valid 10-digit number & 4-digit PIN")
        }.setNegativeButton("Cancel", null).show()
    }); setContentView(sc)
}

fun MainActivity.getPhotos(o: JSONObject): List<String> {
    val res = mutableListOf<String>()
    o.optJSONArray("photos")?.let { a -> for (i in 0 until a.length()) a.optString(i).takeIf { it.isNotEmpty() }?.let { res.add(it) } }
    if (res.isEmpty()) o.optString("photo").takeIf { it.isNotEmpty() }?.let { res.add(it) }
    return res
}

fun MainActivity.renderHome(isSearch: Boolean) {
    val sc = ScrollView(this); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 20, 24, 20) }; sc.addView(box)
    if (!isSearch) box.addView(pillBtn(t("af"), C_GREEN) { editIdx = -1; tempPhotos.clear(); isAdding = true; buildUI() })
    if (isSearch) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val et = inBox("${t("search")} (Model / Sr / Party / Date)", searchQuery).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8 } }
        row.addView(et); row.addView(pillBtn("Go", C_DARK) { searchQuery = et.text.toString().trim(); renderTab() }.apply { layoutParams = LinearLayout.LayoutParams(-2, -2) }); box.addView(row)
    }
    val arr = getArr("items"); var tot = 0; val q = searchQuery.lowercase(); val list = mutableListOf<Pair<Int, JSONObject>>()
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i); tot += o.optInt("amount", 0)
        if (!isSearch || q.isEmpty() || listOf("model", "serial", "size", "party", "status", "date").any { o.optString(it).lowercase().contains(q) }) list.add(i to o)
    }
    if (!isSearch) box.addView(cardBox(C_DARK).apply { addView(TextView(context).apply { text = "${t("items")}: ${arr.length()}  |  ${t("bill")}: ₹$tot"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD) }) })
    for ((idx, o) in list.reversed()) {
        box.addView(cardBox(cardCol()).apply {
            val phs = getPhotos(o); val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            if (phs.isNotEmpty()) {
                val iv = ImageView(context).apply { layoutParams = LinearLayout.LayoutParams(160, 160).apply { rightMargin = 20 }; scaleType = ImageView.ScaleType.CENTER_CROP; b64ToBmp(phs[0])?.let { setImageBitmap(it) }; setOnClickListener { showZoom(phs) } }
                row.addView(iv)
            }
            val info = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
            val sr = o.optString("serial").let { if (it.isNotEmpty()) "#$it • " else "" }
            val pTag = if (phs.size > 1) " (📷${phs.size})" else ""
            info.addView(TextView(context).apply { text = "$sr${o.optString("model").ifEmpty { "Item" }}$pTag"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK) })
            info.addView(TextView(context).apply { text = "Size: ${o.optString("size").ifEmpty { "-" }} | ${o.optString("party").ifEmpty { "General" }}\nStatus: ${o.optString("status").ifEmpty { "Working" }} • ${o.optString("date")}"; textSize = 12f; setTextColor(subCol()) })
            val amt = o.optInt("amount", 0)
            info.addView(TextView(context).apply { text = if (amt > 0) "₹$amt" else "Amount Pending"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(if (amt > 0) C_GREEN else C_RED) })
            row.addView(info); addView(row)
            val act = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 14, 0, 0) }
            act.addView(pillBtn("✏️", Color.DKGRAY) { editIdx = idx; tempPhotos.clear(); tempPhotos.addAll(phs); isAdding = true; buildUI() }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8 } })
            act.addView(pillBtn("📤", C_GREEN) { sharePhotos("*${o.optString("model")}*\nSize: ${o.optString("size")}\nParty: ${o.optString("party")}\nAmount: ₹$amt", phs) }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8 } })
            act.addView(pillBtn("🗑️", C_RED) { confirmDel { val tr = getArr("trash"); tr.put(o); val na = JSONArray(); for (j in 0 until arr.length()) if (j != idx) na.put(arr.get(j)); prefs.edit().putString("items", na.toString()).putString("trash", tr.toString()).apply(); syncCloud(); renderTab() } }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            addView(act)
        })
    }
    contentFrame.addView(sc)
}

fun MainActivity.renderAddEdit() {
    val sc = ScrollView(this); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 24, 32, 24) }; sc.addView(box)
    val old = if (editIdx >= 0) getArr("items").optJSONObject(editIdx) else null
    val phRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    fun refPh() {
        phRow.removeAllViews()
        tempPhotos.forEachIndexed { idx, b64 ->
            val fl = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(150, 150).apply { rightMargin = 10 } }
            fl.addView(ImageView(this).apply { layoutParams = FrameLayout.LayoutParams(-1, -1); scaleType = ImageView.ScaleType.CENTER_CROP; b64ToBmp(b64)?.let { setImageBitmap(it) }; setOnClickListener { showZoom(tempPhotos) } })
            fl.addView(TextView(this).apply { text = "✖"; textSize = 12f; setTextColor(Color.WHITE); setBackgroundColor(Color.argb(180, 198, 40, 40)); setPadding(8, 2, 8, 2); layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.END); setOnClickListener { tempPhotos.removeAt(idx); refPh() } })
            phRow.addView(fl)
        }
    }
    refPh()
    box.addView(HorizontalScrollView(this).apply { addView(phRow) })
    box.addView(pillBtn("📷 ${t("ph")} (${tempPhotos.size})", Color.DKGRAY) { pickPhoto { b -> tempPhotos.add(b); refPh() } })
    val nextSr = (getArr("items").length() + 1).toString()
    val eM = inBox("Model No.", old?.optString("model") ?: "")
    val eZ = inBox("Size (e.g. 6x4)", old?.optString("size") ?: "")
    val eA = inBox("Amount (₹)", if (old != null && old.optInt("amount", 0) > 0) old.optInt("amount").toString() else "", InputType.TYPE_CLASS_NUMBER)
    fun add3Dot(et: EditText, lbl: String) {
        val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        et.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8; bottomMargin = 14 }
        val dot = pillBtn("⋮", C_DARK) {
            AlertDialog.Builder(this).setTitle(lbl).setItems(arrayOf("🎙️ Mic (Voice Fill)", "✏️ Clear & Edit", "📋 Paste")) { _, w ->
                if (w == 0) startVoice { txt -> et.setText(if (et == eA) txt.filter { it.isDigit() } else txt) }
                else if (w == 1) { et.setText(""); et.requestFocus() }
                else {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.primaryClip?.getItemAt(0)?.text?.toString()?.let { et.setText(it) }
                }
            }.show()
        }.apply { textSize = 18f; layoutParams = LinearLayout.LayoutParams(120, -2).apply { bottomMargin = 14 } }
        r.addView(et); r.addView(dot); box.addView(r)
    }
    add3Dot(eM, "Model No."); add3Dot(eZ, "Size"); add3Dot(eA, "Amount (₹)")

    val more = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
    val eSr = inBox("Serial No.", old?.optString("serial")?.ifEmpty { nextSr } ?: nextSr)
    val eP = inBox("Party Name", old?.optString("party") ?: "")
    val eR = inBox("Rate / Sq.Ft (Optional)", "", InputType.TYPE_CLASS_NUMBER)
    val sts = arrayOf("Working", "Ready", "Delivered"); var st = old?.optString("status")?.ifEmpty { "Working" } ?: "Working"
    val sp = Spinner(this).apply { adapter = ArrayAdapter(this@renderAddEdit, android.R.layout.simple_spinner_dropdown_item, sts); setSelection(sts.indexOf(st).coerceAtLeast(0)); onItemSelectedListener = object : AdapterView.OnItemSelectedListener { override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { st = sts[pos] }; override fun onNothingSelected(p: AdapterView<*>?) {} } }
    val calcW = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun afterTextChanged(s: Editable?) {
            val r = eR.text.toString().toDoubleOrNull() ?: return; val pts = eZ.text.toString().lowercase().split("x", "*", "×")
            if (pts.size >= 2) { val w = pts[0].trim().toDoubleOrNull(); val h = pts[1].trim().toDoubleOrNull(); if (w != null && h != null) eA.setText((w * h * r).toInt().toString()) }
        }
    }
    eZ.addTextChangedListener(calcW); eR.addTextChangedListener(calcW)
    more.addView(pillBtn("🎙️ Voice Fill", C_DARK) { startVoice { txt -> eM.setText(txt) } })
    more.addView(eSr); more.addView(eP); more.addView(eR); more.addView(sp)
    var open = false
    val mBtn = pillBtn("⋮ ▼ More Options (Serial / Party / Rate / Voice)", Color.DKGRAY) {}
    mBtn.setOnClickListener { open = !open; more.visibility = if (open) View.VISIBLE else View.GONE; mBtn.text = if (open) "⋮ ▲ Less Options" else "⋮ ▼ More Options (Serial / Party / Rate / Voice)" }
    box.addView(mBtn); box.addView(more)

    fun saveNow(a: Int) {
        val arr = getArr("items"); val ts = old?.optLong("ts") ?: System.currentTimeMillis(); val jaPh = JSONArray(); tempPhotos.forEach { jaPh.put(it) }
        val o = JSONObject().apply {
            put("serial", eSr.text.toString().trim().ifEmpty { nextSr }); put("model", eM.text.toString().trim()); put("size", eZ.text.toString().trim())
            put("party", eP.text.toString().trim().ifEmpty { "General" }); put("amount", a); put("status", st); put("photos", jaPh); put("photo", tempPhotos.firstOrNull() ?: "")
            put("date", old?.optString("date") ?: SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts))); put("ts", ts)
        }
        if (editIdx >= 0) arr.put(editIdx, o) else arr.put(o); prefs.edit().putString("items", arr.toString()).apply(); syncCloud()
        isAdding = false; editIdx = -1; tempPhotos.clear(); currentTab = 0; buildUI()
    }
    box.addView(swipeSaveBtn("Swipe to Save") { reset ->
        val a = eA.text.toString().toIntOrNull() ?: 0
        if (a == 0) AlertDialog.Builder(this).setTitle("Amount खाली है").setMessage("बिना Amount के सेव करें?").setPositiveButton("Yes") { _, _ -> saveNow(0) }.setNegativeButton("No") { _, _ -> reset() }.setOnCancelListener { reset() }.show()
        else saveNow(a)
    })
    contentFrame.addView(sc)
}
