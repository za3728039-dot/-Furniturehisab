package com.example.furniturehisab

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.text.InputType
import android.view.Gravity
import android.widget.*
import org.json.*
import java.text.SimpleDateFormat
import java.util.*

fun MainActivity.renderCalc() {
    val wrap = FrameLayout(this)
    val iconId = resources.getIdentifier("zfh_icon", "mipmap", packageName)
    if (iconId != 0) wrap.addView(ImageView(this).apply { setImageResource(iconId); scaleType = ImageView.ScaleType.FIT_CENTER; alpha = 0.16f; setPadding(60, 120, 60, 120); layoutParams = FrameLayout.LayoutParams(-1, -1) })
    else wrap.addView(TextView(this).apply { text = "ZFH"; textSize = 110f; setTypeface(null, Typeface.BOLD); setTextColor(C_DARK); alpha = 0.12f; gravity = Gravity.CENTER; layoutParams = FrameLayout.LayoutParams(-1, -1) })

    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 18, 22, 18) }
    val disp = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 24, 28, 24); background = GradientDrawable().apply { setColor(Color.argb(230, 11, 70, 40)); cornerRadius = 32f }; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 } }
    val tools = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END }
    val hBtn = TextView(this).apply { text = "🕒 History"; textSize = 12f; setTextColor(Color.parseColor("#B9E4C9")); setPadding(16, 4, 16, 8) }
    val cBtn = TextView(this).apply { text = "📋 Copy"; textSize = 12f; setTextColor(C_GOLD); setTypeface(null, Typeface.BOLD); setPadding(16, 4, 4, 8) }
    tools.addView(hBtn); tools.addView(cBtn); disp.addView(tools)
    val exprTv = TextView(this).apply { textSize = 24f; setTextColor(Color.parseColor("#D8F3DC")); gravity = Gravity.END }
    val liveTv = TextView(this).apply { textSize = 36f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); gravity = Gravity.END; setPadding(0, 8, 0, 0) }
    disp.addView(exprTv); disp.addView(liveTv); box.addView(disp)

    val ops = setOf('+', '-', '×', '÷', '%')
    fun upd() {
        exprTv.text = if (calcExpr.isEmpty()) "0" else calcExpr
        val trm = calcExpr.trimEnd { it in ops || it == '.' }
        val res = if (trm.isNotEmpty() && trm.any { it in ops }) evalCalc(trm) else ""
        liveTv.text = if (res.isNotEmpty() && res != "Error") "= $res" else ""
    }
    upd()
    hBtn.setOnClickListener {
        if (calcHist.isEmpty()) { toast("No history"); return@setOnClickListener }
        AlertDialog.Builder(this).setTitle("🕒 History").setItems(calcHist.reversed().toTypedArray()) { _, w -> calcExpr = calcHist.reversed()[w].substringAfter("= ").trim(); upd() }.setNegativeButton("Close", null).show()
    }
    cBtn.setOnClickListener {
        val out = liveTv.text.toString().removePrefix("= ").ifEmpty { calcExpr.ifEmpty { "0" } }
        (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Calc", out)); toast("Copied: $out")
    }

    val numBg = if (isDark()) Color.argb(200, 30, 30, 30) else Color.argb(205, 255, 255, 255)
    for (r in listOf(listOf("C", "⌫", "%", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "-"), listOf("1", "2", "3", "+"), listOf("00", "0", ".", "="))) {
        val rl = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        for (k in r) {
            val isOp = k in listOf("÷", "×", "-", "+", "%")
            val col = when (k) { "=" -> Color.argb(225, 13, 104, 50); "C", "⌫" -> Color.argb(225, 198, 40, 40); else -> if (isOp) Color.argb(225, 11, 70, 40) else numBg }
            rl.addView(Button(this).apply {
                text = k; textSize = 22f; setTextColor(if (isOp || k in listOf("C", "⌫", "=")) Color.WHITE else txtCol()); isAllCaps = false; setTypeface(null, Typeface.BOLD)
                background = GradientDrawable().apply { setColor(col); cornerRadius = 36f }; layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { setMargins(7, 7, 7, 7) }
                setOnClickListener {
                    if (k == "C") calcExpr = ""
                    else if (k == "⌫") { if (calcExpr.isNotEmpty()) calcExpr = calcExpr.dropLast(1) }
                    else if (k == "=") {
                        val trm = calcExpr.trimEnd { it in ops || it == '.' }
                        if (trm.isNotEmpty()) { val ans = evalCalc(trm); if (ans != "Error") { if (trm.any { it in ops }) { calcHist.add("$trm = $ans"); if (calcHist.size > 15) calcHist.removeAt(0) }; calcExpr = ans } else toast("Error") }
                    } else if (k == ".") {
                        val ln = calcExpr.split('+', '-', '×', '÷', '%').lastOrNull() ?: ""; if (!ln.contains('.')) calcExpr += if (ln.isEmpty()) "0." else "."
                    } else if (k in listOf("+", "-", "×", "÷", "%")) {
                        if (calcExpr.isEmpty()) { if (k == "-") calcExpr = "-" }
                        else if (calcExpr.last() in ops) { if (calcExpr.length > 1 || k == "-") calcExpr = calcExpr.dropLast(1) + k }
                        else { if (calcExpr.last() == '.') calcExpr = calcExpr.dropLast(1); calcExpr += k }
                    } else calcExpr = if (calcExpr == "0") (if (k == "00") "0" else k) else calcExpr + k
                    upd()
                }
            })
        }
        box.addView(rl)
    }
    wrap.addView(box); contentFrame.addView(wrap)
}

fun MainActivity.evalCalc(expr: String): String = try {
    val clean = expr.replace("×", "*").replace("÷", "/"); val tk = mutableListOf<String>(); var cur = ""
    for (i in clean.indices) {
        val ch = clean[i]
        if (ch in listOf('+', '-', '*', '/', '%') && !(ch == '-' && (i == 0 || clean[i - 1] in listOf('+', '-', '*', '/', '%')))) {
            if (cur.isNotEmpty()) { tk.add(cur); cur = "" }; tk.add(ch.toString())
        } else cur += ch
    }
    if (cur.isNotEmpty()) tk.add(cur); if (tk.isEmpty()) "" else {
        var i = 1
        while (i < tk.size - 1) {
            if (tk[i] in listOf("*", "/", "%")) {
                val a = tk[i - 1].toDouble(); val b = tk[i + 1].toDouble()
                tk[i - 1] = when (tk[i]) { "*" -> a * b; "/" -> if (b == 0.0) return "Error" else a / b; else -> a % b }.toString(); tk.removeAt(i); tk.removeAt(i)
            } else i += 2
        }
        var res = tk[0].toDouble(); i = 1; while (i < tk.size - 1) { res = if (tk[i] == "+") res + tk[i + 1].toDouble() else res - tk[i + 1].toDouble(); i += 2 }
        if (res % 1.0 == 0.0) res.toLong().toString() else String.format(Locale.US, "%.2f", res).trimEnd('0').trimEnd('.')
    }
} catch (_: Exception) { "Error" }

fun MainActivity.renderHisab() {
    val sc = ScrollView(this); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 20, 24, 20) }; sc.addView(box)
    val sub = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    listOf("📊 Bill", "🪵 Expense", "👷 Karigar", "📈 Month").forEachIndexed { i, lbl -> sub.addView(pillBtn(lbl, if (hisabSub == i) C_DARK else Color.GRAY) { hisabSub = i; renderTab() }.apply { textSize = 11f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 6 } }) }
    box.addView(sub); when (hisabSub) { 0 -> renderBill(box); 1 -> renderExp(box); 2 -> renderKar(box); 3 -> renderMon(box) }; contentFrame.addView(sc)
}

fun MainActivity.renderBill(box: LinearLayout) {
    val items = getArr("items"); val pays = getArr("payments"); val exps = getArr("expenses")
    val parties = mutableSetOf("ALL"); for (i in 0 until items.length()) parties.add(items.getJSONObject(i).optString("party").ifEmpty { "General" }); for (i in 0 until pays.length()) parties.add(pays.getJSONObject(i).optString("party").ifEmpty { "General" })
    val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    top.addView(pillBtn("👤 $selectedParty", C_GREEN) { val ap = parties.toTypedArray(); AlertDialog.Builder(this).setTitle("Party").setItems(ap) { _, w -> selectedParty = ap[w]; renderTab() }.show() }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8 } })
    top.addView(pillBtn(if (hisabStartMs == 0L) t("all") else "📅 Range", C_DARK) { if (hisabStartMs == 0L) pickDate { s -> pickDate { e -> hisabStartMs = s; hisabEndMs = e + 86399999L; renderTab() } } else { hisabStartMs = 0L; hisabEndMs = Long.MAX_VALUE; renderTab() } }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
    box.addView(top)
    val mItems = mutableListOf<Pair<Int, JSONObject>>(); var bill = 0; var mila = 0; var expS = 0
    for (i in 0 until items.length()) { val o = items.getJSONObject(i); if ((selectedParty == "ALL" || o.optString("party").ifEmpty { "General" } == selectedParty) && o.optLong("ts", 0L) in hisabStartMs..hisabEndMs) { mItems.add(i to o); bill += o.optInt("amount", 0) } }
    val pList = mutableListOf<Pair<Int, JSONObject>>()
    for (i in 0 until pays.length()) { val p = pays.getJSONObject(i); if ((selectedParty == "ALL" || p.optString("party").ifEmpty { "General" } == selectedParty) && p.optLong("ts", 0L) in hisabStartMs..hisabEndMs) { mila += p.optInt("amount", 0); pList.add(i to p) } }
    for (i in 0 until exps.length()) { val e = exps.getJSONObject(i); if (e.optLong("ts", 0L) in hisabStartMs..hisabEndMs) expS += e.optInt("amount", 0) }
    val baki = bill - mila
    box.addView(cardBox(C_DARK).apply {
        addView(TextView(context).apply { text = "Party: $selectedParty | ${t("items")}: ${mItems.size}\n${t("bill")}: ₹$bill | ${t("mila")}: ₹$mila\n🪵 Expense: ₹$expS | 💰 Profit: ₹${bill - expS}"; textSize = 14f; setTextColor(Color.WHITE) })
        addView(TextView(context).apply { text = "${t("baki")}: ₹$baki"; textSize = 21f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); setPadding(0, 10, 0, 0) })
    })
    box.addView(pillBtn(t("add_pay"), C_GREEN) { showPay(-1, null) })
    box.addView(pillBtn("📄 Share Full PDF (WhatsApp)", C_DARK) { sharePdf(selectedParty, mItems, pList, bill, mila, baki) })
    box.addView(pillBtn("🔄 ${t("reset")}", C_RED) { AlertDialog.Builder(this).setTitle("Reset?").setPositiveButton("Yes") { _, _ -> prefs.edit().putString("items", "[]").putString("payments", "[]").apply(); syncCloud(); renderTab() }.setNegativeButton("No", null).show() })
    for ((idx, p) in pList.reversed()) {
        box.addView(cardBox(cardCol()).apply {
            val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            r.addView(TextView(context).apply { text = "💵 ₹${p.optInt("amount")} (${p.optString("party").ifEmpty { "General" }})\n${p.optString("note")} • ${p.optString("date")}"; textSize = 13f; setTextColor(txtCol()); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            r.addView(TextView(context).apply { text = "✏️"; textSize = 18f; setPadding(12, 6, 12, 6); setOnClickListener { showPay(idx, p) } })
            r.addView(TextView(context).apply { text = "🗑️"; textSize = 18f; setPadding(10, 6, 6, 6); setOnClickListener { confirmDel { val np = JSONArray(); for (j in 0 until pays.length()) if (j != idx) np.put(pays.get(j)); prefs.edit().putString("payments", np.toString()).apply(); syncCloud(); renderTab() } } })
            addView(r)
        })
    }
}

fun MainActivity.sharePdf(party: String, items: List<Pair<Int, JSONObject>>, pays: List<Pair<Int, JSONObject>>, bill: Int, mila: Int, baki: Int) {
    try {
        val pdf = PdfDocument(); var pn = 1; var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pn).create()); var c = page.canvas
        val pT = Paint().apply { color = C_DARK; textSize = 20f; isFakeBoldText = true }; val pB = Paint().apply { color = Color.BLACK; textSize = 12f; isFakeBoldText = true }; val pS = Paint().apply { color = Color.DKGRAY; textSize = 11f }; val pL = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }
        val shop = prefs.getString("user_shop", "")?.ifEmpty { "ZFH Ledger" } ?: "ZFH Ledger"
        c.drawText("$shop — Hisab ($party)", 30f, 40f, pT); c.drawText("Items: ${items.size} | Bill: ₹$bill | Mila: ₹$mila | Baki: ₹$baki", 30f, 65f, pB); c.drawLine(30f, 78f, 565f, 78f, pL)
        var y = 95f
        for ((idx, o) in items) {
            if (y > 750f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pn).create()); c = page.canvas; y = 40f }
            val phs = getPhotos(o); if (phs.isNotEmpty()) b64ToBmp(phs[0])?.let { c.drawBitmap(Bitmap.createScaledBitmap(it, 60, 60, true), 30f, y, null) }
            val x = if (phs.isNotEmpty()) 102f else 30f; val amt = o.optInt("amount", 0)
            c.drawText("#${idx + 1} ${o.optString("model").ifEmpty { "Item" }} [${o.optString("status").ifEmpty { "Working" }}]", x, y + 16f, pB)
            c.drawText("Party: ${o.optString("party").ifEmpty { "General" }} | Size: ${o.optString("size").ifEmpty { "-" }} | Sr: ${o.optString("serial").ifEmpty { "-" }}", x, y + 32f, pS)
            c.drawText("Amount: ${if (amt > 0) "₹$amt" else "Pending"} • ${o.optString("date")}", x, y + 48f, pB); c.drawLine(30f, y + 68f, 565f, y + 68f, pL); y += 78f
        }
        if (pays.isNotEmpty()) {
            if (y > 740f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pn).create()); c = page.canvas; y = 40f }
            c.drawText("Payments:", 30f, y + 14f, pB); y += 28f
            for ((_, p) in pays) { if (y > 780f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pn).create()); c = page.canvas; y = 40f }; c.drawText("• ₹${p.optInt("amount")} (${p.optString("note")}) - ${p.optString("date")}", 36f, y, pS); y += 16f }
        }
        pdf.finishPage(page)
        val col = if (Build.VERSION.SDK_INT >= 29) MediaStore.Downloads.EXTERNAL_CONTENT_URI else MediaStore.Files.getContentUri("external")
        val uri = contentResolver.insert(col, ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, "ZFH_Bill_${System.currentTimeMillis()}.pdf"); put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf") })
        if (uri != null) {
            contentResolver.openOutputStream(uri)?.use { pdf.writeTo(it) }; pdf.close()
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri); putExtra(Intent.EXTRA_TEXT, "*$shop ($party)*\nBill: ₹$bill | Mila: ₹$mila | *Baki: ₹$baki*"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }, "Share PDF")); return
        }; pdf.close()
    } catch (_: Exception) {}
    sharePhotos("*ZFH ($party)*\nBill: ₹$bill | Mila: ₹$mila | Baki: ₹$baki", emptyList())
}

fun MainActivity.renderExp(box: LinearLayout) {
    val exps = getArr("expenses"); var tot = 0; for (i in 0 until exps.length()) tot += exps.getJSONObject(i).optInt("amount", 0)
    box.addView(cardBox(C_DARK).apply { addView(TextView(context).apply { text = "🪵 Total Expense: ₹$tot"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD) }) })
    box.addView(pillBtn("+ Add Expense", C_GREEN) {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 10) }; val eN = inBox("Item", ""); val eA = inBox("Amount (₹)", "", InputType.TYPE_CLASS_NUMBER); l.addView(eN); l.addView(eA)
        AlertDialog.Builder(this).setTitle("Add Expense").setView(l).setPositiveButton("Save") { _, _ -> val a = eA.text.toString().toIntOrNull() ?: return@setPositiveButton; val ts = System.currentTimeMillis(); exps.put(JSONObject().apply { put("note", eN.text.toString().trim()); put("amount", a); put("ts", ts); put("date", SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts))) }); prefs.edit().putString("expenses", exps.toString()).apply(); syncCloud(); renderTab() }.setNegativeButton("Cancel", null).show()
    })
    for (i in (exps.length() - 1) downTo 0) {
        val e = exps.getJSONObject(i)
        box.addView(cardBox(cardCol()).apply {
            val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            r.addView(TextView(context).apply { text = "🪵 ${e.optString("note")} — ₹${e.optInt("amount")}\n${e.optString("date")}"; textSize = 14f; setTextColor(txtCol()); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            r.addView(TextView(context).apply { text = "🗑️"; textSize = 18f; setOnClickListener { confirmDel { val ne = JSONArray(); for (j in 0 until exps.length()) if (j != i) ne.put(exps.get(j)); prefs.edit().putString("expenses", ne.toString()).apply(); syncCloud(); renderTab() } } }); addView(r)
        })
    }
}

fun MainActivity.renderKar(box: LinearLayout) {
    val kars = getArr("karigars")
    box.addView(pillBtn("+ Add Karigar", C_GREEN) {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 10) }; val eN = inBox("Name", ""); val eR = inBox("Daily Rate (₹)", "600", InputType.TYPE_CLASS_NUMBER); l.addView(eN); l.addView(eR)
        AlertDialog.Builder(this).setTitle("New Karigar").setView(l).setPositiveButton("Save") { _, _ -> val n = eN.text.toString().trim(); if (n.isNotEmpty()) { kars.put(JSONObject().apply { put("name", n); put("rate", eR.text.toString().toIntOrNull() ?: 0); put("days", 0.0); put("adv", 0) }); prefs.edit().putString("karigars", kars.toString()).apply(); syncCloud(); renderTab() } }.setNegativeButton("Cancel", null).show()
    })
    for (i in 0 until kars.length()) {
        val k = kars.getJSONObject(i); val earn = (k.optDouble("days", 0.0) * k.optInt("rate", 0)).toInt()
        box.addView(cardBox(cardCol()).apply {
            addView(TextView(context).apply { text = "👷 ${k.optString("name")} (₹${k.optInt("rate")}/day)"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK) })
            addView(TextView(context).apply { text = "Days: ${k.optDouble("days")} | Earned: ₹$earn | Adv: ₹${k.optInt("adv")} | Baki: ₹${earn - k.optInt("adv")}"; textSize = 13f; setTextColor(subCol()); setPadding(0, 6, 0, 10) })
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(pillBtn("+1 Day", C_GREEN) { k.put("days", k.optDouble("days") + 1.0); kars.put(i, k); prefs.edit().putString("karigars", kars.toString()).apply(); syncCloud(); renderTab() }.apply { textSize = 11f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 6 } })
            row.addView(pillBtn("+0.5", Color.DKGRAY) { k.put("days", k.optDouble("days") + 0.5); kars.put(i, k); prefs.edit().putString("karigars", kars.toString()).apply(); syncCloud(); renderTab() }.apply { textSize = 11f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 6 } })
            row.addView(pillBtn("+Adv ₹", C_DARK) { val et = inBox("Advance (₹)", "", InputType.TYPE_CLASS_NUMBER); AlertDialog.Builder(this@renderKar).setTitle("Advance").setView(et).setPositiveButton("OK") { _, _ -> k.put("adv", k.optInt("adv") + (et.text.toString().toIntOrNull() ?: 0)); kars.put(i, k); prefs.edit().putString("karigars", kars.toString()).apply(); syncCloud(); renderTab() }.show() }.apply { textSize = 11f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }); addView(row)
        })
    }
}

fun MainActivity.renderMon(box: LinearLayout) {
    val fmt = SimpleDateFormat("MMM yyyy", Locale.getDefault()); val mB = linkedMapOf<String, Int>(); val mE = linkedMapOf<String, Int>()
    val items = getArr("items"); val exps = getArr("expenses")
    for (i in 0 until items.length()) { val o = items.getJSONObject(i); val m = fmt.format(Date(o.optLong("ts", System.currentTimeMillis()))); mB[m] = (mB[m] ?: 0) + o.optInt("amount", 0) }
    for (i in 0 until exps.length()) { val e = exps.getJSONObject(i); val m = fmt.format(Date(e.optLong("ts", System.currentTimeMillis()))); mE[m] = (mE[m] ?: 0) + e.optInt("amount", 0) }
    val ms = (mB.keys + mE.keys).distinct(); val mx = ms.maxOfOrNull { mB[it] ?: 1 }?.coerceAtLeast(1) ?: 1
    for (m in ms) { val b = mB[m] ?: 0; val e = mE[m] ?: 0; box.addView(cardBox(cardCol()).apply { addView(TextView(context).apply { text = "📅 $m — Bill: ₹$b | Exp: ₹$e | Profit: ₹${b - e}"; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK) }); addView(ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply { max = mx; progress = b; setPadding(0, 10, 0, 0) }) }) }
}

fun MainActivity.showPay(idx: Int, old: JSONObject?) {
    val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 10) }
    val eP = inBox("Party", old?.optString("party") ?: if (selectedParty == "ALL") "General" else selectedParty); val eA = inBox("Amount (₹)", if (old != null) old.optInt("amount").toString() else "", InputType.TYPE_CLASS_NUMBER); val eN = inBox("Note", old?.optString("note") ?: "Cash")
    l.addView(eP); l.addView(eA); l.addView(eN)
    AlertDialog.Builder(this).setTitle(t("add_pay")).setView(l).setPositiveButton(t("save")) { _, _ ->
        val a = eA.text.toString().toIntOrNull() ?: return@setPositiveButton; val arr = getArr("payments"); val ts = old?.optLong("ts") ?: System.currentTimeMillis()
        val o = JSONObject().apply { put("party", eP.text.toString().trim().ifEmpty { "General" }); put("amount", a); put("note", eN.text.toString().trim()); put("date", old?.optString("date") ?: SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts))); put("ts", ts) }
        if (idx >= 0) arr.put(idx, o) else arr.put(o); prefs.edit().putString("payments", arr.toString()).apply(); syncCloud(); renderTab()
    }.setNegativeButton("Cancel", null).show()
}
