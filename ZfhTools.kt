package com.example.furniturehisab

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.provider.MediaStore
import android.text.InputType
import android.view.Gravity
import android.widget.*
import org.json.*
import java.text.SimpleDateFormat
import java.util.*

fun MainActivity.renderHisab() {
    val sc = ScrollView(this); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 20, 24, 20) }; sc.addView(box)
    val sub = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    listOf("📊 ${t("bill")}", "🪵 ${t("exp")}", "👷 ${t("kar")}", "📈 ${t("mon")}").forEachIndexed { i, lbl -> sub.addView(pillBtn(lbl, if (hisabSub == i) C_DARK else Color.GRAY) { hisabSub = i; renderTab() }.apply { textSize = 11f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 6 } }) }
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
        addView(TextView(context).apply { text = "Party: $selectedParty | ${t("items")}: ${mItems.size}\n${t("bill")}: ₹$bill | ${t("mila")}: ₹$mila\n🪵 ${t("exp")}: ₹$expS | 💰 Profit: ₹${bill - expS}"; textSize = 14f; setTextColor(Color.WHITE) })
        addView(TextView(context).apply { text = "${t("baki")}: ₹$baki"; textSize = 21f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); setPadding(0, 10, 0, 0) })
    })
    box.addView(pillBtn(t("add_pay"), C_GREEN) { showPay(-1, null) })
    box.addView(pillBtn("📄 ${t("pdf")}", C_DARK) { sharePdf(selectedParty, mItems, pList, bill, mila, baki) })
    if (baki > 0) {
        val shop = prefs.getString("user_shop", "")?.ifEmpty { "ZFH Ledger" } ?: "ZFH Ledger"
        box.addView(pillBtn("📲 Baki Reminder (₹$baki)", Color.parseColor("#128C7E")) {
            val msg = "नमस्ते ${if (selectedParty == "ALL") "" else selectedParty},\n*$shop* का आपका हिसाब:\nकुल बिल: ₹$bill\nमिला: ₹$mila\n*बाकी बकाया: ₹$baki*\nकृपया समय पर भुगतान करें। धन्यवाद!"
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, msg) }, "Send Reminder"))
        })
    }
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
        val pSt = Paint().apply { color = if (baki <= 0) C_GREEN else C_RED; textSize = 14f; isFakeBoldText = true }
        val shop = prefs.getString("user_shop", "")?.ifEmpty { "ZFH Ledger" } ?: "ZFH Ledger"
        c.drawText("$shop — Hisab ($party)".take(44), 30f, 40f, pT)
        c.drawText(if (baki <= 0) "PAID ✅" else "BAKI: ₹$baki", 460f, 40f, pSt)
        c.drawText("Items: ${items.size} | Bill: ₹$bill | Mila: ₹$mila | Baki: ₹$baki", 30f, 65f, pB); c.drawLine(30f, 78f, 565f, 78f, pL)
        var y = 95f
        for ((idx, o) in items) {
            if (y > 750f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pn).create()); c = page.canvas; y = 40f }
            val phs = getPhotos(o); if (phs.isNotEmpty()) b64ToBmp(phs[0])?.let { c.drawBitmap(Bitmap.createScaledBitmap(it, 60, 60, true), 30f, y, null) }
            val x = if (phs.isNotEmpty()) 102f else 30f; val amt = o.optInt("amount", 0); val pTag = if (phs.size > 1) " (+${phs.size - 1} pics)" else ""
            c.drawText("#${idx + 1} ${o.optString("model").ifEmpty { "Item" }} [${o.optString("status").ifEmpty { "Working" }}]$pTag".take(54), x, y + 16f, pB)
            c.drawText("Party: ${o.optString("party").ifEmpty { "General" }} | Size: ${o.optString("size").ifEmpty { "-" }} | Sr: ${o.optString("serial").ifEmpty { "-" }}".take(58), x, y + 32f, pS)
            c.drawText("Amount: ${if (amt > 0) "₹$amt" else "Pending"} • ${o.optString("date")}", x, y + 48f, pB); c.drawLine(30f, y + 68f, 565f, y + 68f, pL); y += 78f
        }
        if (pays.isNotEmpty()) {
            if (y > 740f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pn).create()); c = page.canvas; y = 40f }
            c.drawText("Payments:", 30f, y + 14f, pB); y += 28f
            for ((_, p) in pays) { if (y > 780f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pn).create()); c = page.canvas; y = 40f }; c.drawText("• ₹${p.optInt("amount")} (${p.optString("note")}) - ${p.optString("date")}".take(65), 36f, y, pS); y += 16f }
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
    box.addView(cardBox(C_DARK).apply { addView(TextView(context).apply { text = "🪵 ${t("exp")}: ₹$tot"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD) }) })
    box.addView(pillBtn("+ ${t("exp")}", C_GREEN) {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 10) }; val eN = inBox("Item", ""); val eA = inBox("Amount (₹)", "", InputType.TYPE_CLASS_NUMBER); l.addView(eN); l.addView(eA)
        AlertDialog.Builder(this).setTitle(t("exp")).setView(l).setPositiveButton(t("save")) { _, _ -> val a = eA.text.toString().toIntOrNull() ?: return@setPositiveButton; val ts = System.currentTimeMillis(); exps.put(JSONObject().apply { put("note", eN.text.toString().trim()); put("amount", a); put("ts", ts); put("date", SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts))) }); prefs.edit().putString("expenses", exps.toString()).apply(); syncCloud(); renderTab() }.setNegativeButton("Cancel", null).show()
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
