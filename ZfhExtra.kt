package com.example.furniturehisab

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.*
import android.widget.*
import org.json.*
import java.text.SimpleDateFormat
import java.util.*

fun MainActivity.renderCalc() {
    val dark = isDark()
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 18, 24, 20) }

    val disp = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(32, 24, 32, 28)
        background = GradientDrawable().apply {
            setColor(if (dark) Color.parseColor("#111915") else C_DARK)
            cornerRadius = 42f; setStroke(3, C_GOLD)
        }
        elevation = 8f
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 20 }
    }
    val tools = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END }
    val chipBg = { stroke: Int -> GradientDrawable().apply { setColor(Color.parseColor("#1A2620")); cornerRadius = 32f; setStroke(2, stroke) } }
    val hBtn = TextView(this).apply {
        text = "🕒 History"; textSize = 11.5f; setTextColor(Color.parseColor("#D8F3DC"))
        setPadding(22, 10, 22, 10); background = chipBg(Color.parseColor("#355244"))
        layoutParams = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = 12 }
    }
    val cBtn = TextView(this).apply {
        text = "📋 Copy"; textSize = 11.5f; setTextColor(C_GOLD); setTypeface(null, Typeface.BOLD)
        setPadding(22, 10, 22, 10); background = chipBg(C_GOLD)
    }
    tools.addView(hBtn); tools.addView(cBtn); disp.addView(tools)
    val exprTv = TextView(this).apply { textSize = 22f; setTextColor(Color.parseColor("#A3B8AC")); gravity = Gravity.END; setPadding(0, 26, 0, 4) }
    val liveTv = TextView(this).apply { textSize = 40f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.END; setPadding(0, 2, 0, 0) }
    disp.addView(exprTv); disp.addView(liveTv); box.addView(disp)

    val ops = setOf('+', '-', '×', '÷', '%')
    fun upd() {
        val trm = calcExpr.trimEnd { it in ops || it == '.' }
        val res = if (trm.isNotEmpty() && trm.any { it in ops }) evalCalc(trm) else ""
        if (res.isNotEmpty() && res != "Error") {
            exprTv.text = calcExpr
            liveTv.text = "₹$res"
        } else {
            exprTv.text = if (calcExpr.any { it in ops }) calcExpr else ""
            liveTv.text = if (calcExpr.isEmpty()) "0" else calcExpr
        }
    }
    upd()
    hBtn.setOnClickListener {
        val ja = getArr("calc_hist")
        if (ja.length() == 0) { toast("No history"); return@setOnClickListener }
        val items = Array(ja.length()) { i -> ja.getString(ja.length() - 1 - i) }
        AlertDialog.Builder(this).setTitle("🕒 History").setItems(items) { _, w -> calcExpr = items[w].substringAfter("= ").trim(); upd() }
            .setNeutralButton("Clear") { _, _ -> prefs.edit().putString("calc_hist", "[]").apply() }.setNegativeButton("Close", null).show()
    }
    cBtn.setOnClickListener {
        val out = liveTv.text.toString().removePrefix("₹").ifEmpty { calcExpr.ifEmpty { "0" } }
        (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Calc", out)); toast("Copied: $out")
    }

    val numBgCol = if (dark) Color.parseColor("#131C18") else Color.WHITE
    val numStroke = if (dark) Color.parseColor("#6B5A28") else Color.parseColor("#C7D4CD")
    for (r in listOf(listOf("C", "⌫", "%", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "-"), listOf("1", "2", "3", "+"), listOf("00", "0", ".", "="))) {
        val rl = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        for (k in r) {
            val isOp = k in listOf("÷", "×", "-", "+")
            val isClr = k == "C" || k == "⌫"
            val bg = when {
                k == "=" -> C_GREEN
                isClr -> if (dark) Color.parseColor("#351417") else Color.parseColor("#FBEAEA")
                isOp -> C_DARK
                else -> numBgCol
            }
            val fg = when {
                k == "=" -> Color.WHITE
                isClr -> if (dark) Color.parseColor("#FF7A7A") else C_RED
                isOp || k == "%" -> C_GOLD
                else -> txtCol()
            }
            val stCol = when {
                k == "=" -> C_GOLD
                isClr -> Color.parseColor("#7A2B31")
                isOp || k == "%" -> Color.parseColor("#9C8232")
                else -> numStroke
            }
            rl.addView(Button(this).apply {
                text = k; textSize = if (k == "00") 19f else 23f; setTextColor(fg); isAllCaps = false; setTypeface(null, Typeface.BOLD)
                background = GradientDrawable().apply { setColor(bg); cornerRadius = 32f; setStroke(if (k == "=") 3 else 2, stCol) }
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { setMargins(8, 8, 8, 8) }
                elevation = 4f
                setOnClickListener {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    if (k == "C") calcExpr = ""
                    else if (k == "⌫") { if (calcExpr.isNotEmpty()) calcExpr = calcExpr.dropLast(1) }
                    else if (k == "=") {
                        val trm = calcExpr.trimEnd { it in ops || it == '.' }
                        if (trm.isNotEmpty()) {
                            val ans = evalCalc(trm)
                            if (ans != "Error") {
                                if (trm.any { it in ops }) {
                                    val ja = getArr("calc_hist"); ja.put("$trm = $ans")
                                    while (ja.length() > 20) ja.remove(0)
                                    prefs.edit().putString("calc_hist", ja.toString()).apply()
                                }
                                calcExpr = ans
                            } else toast("Error")
                        }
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
    contentFrame.addView(box)
}

fun MainActivity.evalCalc(expr: String): String { return try {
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
} catch (_: Exception) { "Error" } }

fun MainActivity.renderKar(box: LinearLayout) {
    val kars = getArr("karigars")
    fun karDlg(idx: Int, old: JSONObject?) {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 16); setBackgroundColor(cardCol()) }
        val eN = inBox("Name", old?.optString("name") ?: ""); val eR = inBox("Rate (₹/day)", old?.optInt("rate")?.toString() ?: "600", InputType.TYPE_CLASS_NUMBER)
        l.addView(eN); l.addView(eR)
        val dlg = AlertDialog.Builder(this).setTitle("👷 ${t("kar")}").setView(l).setNegativeButton("Cancel", null).create()
        l.addView(swipeSaveBtn("Swipe to Save Karigar") { reset ->
            val n = eN.text.toString().trim(); if (n.isEmpty()) { toast("Name डालें!"); reset(); return@swipeSaveBtn }
            val o = (old ?: JSONObject().apply { put("days", 0.0); put("adv", 0) }).apply { put("name", n); put("rate", eR.text.toString().toIntOrNull() ?: 0) }
            if (idx >= 0) kars.put(idx, o) else kars.put(o); prefs.edit().putString("karigars", kars.toString()).apply(); syncCloud(); dlg.dismiss(); renderTab()
        })
        dlg.show()
    }
    box.addView(pillBtn("+ ${t("kar")}", C_GREEN) { karDlg(-1, null) })
    for (i in 0 until kars.length()) {
        val k = kars.getJSONObject(i); val earn = (k.optDouble("days", 0.0) * k.optInt("rate", 0)).toInt()
        box.addView(cardBox(cardCol()).apply {
            val hdr = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            hdr.addView(TextView(context).apply { text = "👷 ${k.optString("name")} (₹${k.optInt("rate")}/day)"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            hdr.addView(TextView(context).apply { text = "✏️"; textSize = 18f; setPadding(10, 4, 10, 4); setOnClickListener { karDlg(i, k) } })
            hdr.addView(TextView(context).apply { text = "🗑️"; textSize = 18f; setPadding(8, 4, 4, 4); setOnClickListener { confirmDel { val nk = JSONArray(); for (j in 0 until kars.length()) if (j != i) nk.put(kars.get(j)); prefs.edit().putString("karigars", nk.toString()).apply(); syncCloud(); renderTab() } } })
            addView(hdr)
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
