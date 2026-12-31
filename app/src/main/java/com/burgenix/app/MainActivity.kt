package com.burgenix.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.text.InputType
import android.widget.*
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.math.BigDecimal
import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.pm.PackageManager
import android.os.Build
import java.io.OutputStream
import java.util.UUID
class MainActivity : Activity() {
private val printerMac: String
    get() = "C8:47:8C:4E:63:3F"

private val printerUUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    
    private val db by lazy {
        FirebaseFirestore.getInstance()
    }

    private val customers
        get() = db.collection("customers")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
    }
private fun printToPrinter(
    receiptText: String,
    returnToBilling: Boolean = true
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
        != PackageManager.PERMISSION_GRANTED
    ) {
        requestPermissions(
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
            101
        )
        Toast.makeText(this, "Allow Bluetooth permission", Toast.LENGTH_LONG).show()
        return
    }

    Thread {
        try {
            val adapter = BluetoothAdapter.getDefaultAdapter()
            val device = adapter.getRemoteDevice(printerMac)
            val socket = device.createInsecureRfcommSocketToServiceRecord(printerUUID)

            socket.connect()

            val output = socket.outputStream
            val itemsStart = receiptText.indexOf("ITEMS:")
val itemsEnd = receiptText.indexOf("----------------", itemsStart)

if (itemsStart >= 0 && itemsEnd > itemsStart) {
    output.write(
        receiptText.substring(0, itemsStart)
            .toByteArray(Charsets.UTF_8)
    )

    output.write(byteArrayOf(27, 77, 0))

    output.write(
        receiptText.substring(itemsStart, itemsEnd)
            .toByteArray(Charsets.UTF_8)
    )

    output.write(byteArrayOf(27, 77, 0))

    output.write(
        receiptText.substring(itemsEnd)
            .toByteArray(Charsets.UTF_8)
    )
} else {
    output.write(receiptText.toByteArray(Charsets.UTF_8))
}
            output.write(byteArrayOf(10, 10, 10))
            output.flush()

            output.close()
            socket.close()

            runOnUiThread {
                Toast.makeText(this, "Receipt Printed!", Toast.LENGTH_LONG).show()
                if (returnToBilling) {
    showBilling()
                }
            }
        } catch (e: Exception) {
            runOnUiThread {
                Toast.makeText(
                    this,
                    "Printer Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }.start()
}
    private fun findCustomer(
        mobile: String,
        callback: (DocumentSnapshot?) -> Unit
    ) {
        customers
            .whereEqualTo("mobile", mobile)
            .limit(1)
            .get()
            .addOnSuccessListener { result ->
                callback(result.documents.firstOrNull())
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Firebase Error: ${it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }


private fun showHome() {
    val scroll = ScrollView(this)
    val layout = LinearLayout(this)
    layout.orientation = LinearLayout.VERTICAL
    layout.setPadding(18, 24, 18, 24)

    layout.setBackgroundColor(Color.rgb(250, 248, 245))
    scroll.addView(layout)

    fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    // BRAND HEADER
    val header = LinearLayout(this)
    header.orientation = LinearLayout.VERTICAL
    header.gravity = Gravity.CENTER
    header.setPadding(dp(16), dp(22), dp(16), dp(22))

    val headerBg = android.graphics.drawable.GradientDrawable(
        android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
        intArrayOf(
            Color.rgb(180, 0, 0),
            Color.RED,
            Color.rgb(220, 40, 0)
        )
    )
    headerBg.cornerRadius = dp(22).toFloat()
    header.background = headerBg
    header.elevation = dp(6).toFloat()

    val brand = TextView(this)
    brand.text = "BURGENIX™"
    brand.textSize = 36f
    brand.gravity = Gravity.CENTER
    brand.setTypeface(null, android.graphics.Typeface.BOLD)
    brand.setTextColor(Color.WHITE)
    header.addView(brand)

    val tagline = TextView(this)
    tagline.text = "Real taste, every time."
    tagline.textSize = 17f
    tagline.gravity = Gravity.CENTER
    tagline.setTextColor(Color.YELLOW)
    header.addView(tagline)

    layout.addView(header)

    val heading = TextView(this)
    heading.text = "BUSINESS DASHBOARD"
    heading.textSize = 23f
    heading.gravity = Gravity.CENTER
    heading.setTypeface(null, android.graphics.Typeface.BOLD)
    heading.setTextColor(Color.rgb(35, 35, 35))
    heading.setPadding(0, dp(26), 0, dp(6))
    layout.addView(heading)

    val info = TextView(this)
    info.text = "Manage your business from one place"
    info.textSize = 15f
    info.gravity = Gravity.CENTER
    info.setTextColor(Color.DKGRAY)
    info.setPadding(0, 0, 0, dp(18))
    layout.addView(info)

    // DASHBOARD BUTTONS
    fun addTile(name: String, color: Int, action: () -> Unit) {
        val button = Button(this)
        button.text = name
        button.textSize = 17f
        button.isAllCaps = false
        button.setTypeface(null, android.graphics.Typeface.BOLD)
        button.setTextColor(Color.WHITE)
        button.gravity = Gravity.CENTER

        val bg = android.graphics.drawable.GradientDrawable()
        bg.setColor(color)
        bg.cornerRadius = dp(16).toFloat()
        button.background = bg
        button.elevation = dp(5).toFloat()

        button.setOnClickListener { action() }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(76)
        )
        params.setMargins(0, dp(7), 0, dp(7))
        layout.addView(button, params)
    }

    addTile("🧾  NEW BILLING", Color.rgb(225, 0, 0)) {
        showBilling()
    }

    addTile("📊  DAILY SALES REPORT", Color.rgb(35, 75, 145)) {
        showDailySalesReport()
    }
addTile("🍔  KITCHEN ORDER TOKEN", Color.rgb(180, 90, 0)) {
    showKitchenOrderToken()
}

    addTile("📦  STOCK & INVENTORY", Color.rgb(90, 65, 120)) {
        Toast.makeText(this, "Inventory Coming Soon", Toast.LENGTH_SHORT).show()
    }

    addTile("💳  PAYMENT HISTORY", Color.rgb(40, 110, 100)) {
    showPaymentHistory()
    }

    addTile("⚙️  ADMIN PANEL", Color.rgb(35, 35, 35)) {
        showAdminPanel()
    }

    addTile("🖨️  PRINTER SETTINGS", Color.rgb(190, 0, 0)) {
        showPrinterSettings()
    }

    val footer = TextView(this)
    footer.text = "BURGENIX™  |  Real taste, every time."
    footer.textSize = 14f
    footer.gravity = Gravity.CENTER
    footer.setTextColor(Color.DKGRAY)
    footer.setPadding(0, dp(22), 0, dp(12))
    layout.addView(footer)

    setContentView(scroll)
}

private fun showDailySalesReport() {
    val scroll = ScrollView(this)
    val layout = LinearLayout(this)
    layout.orientation = LinearLayout.VERTICAL
    layout.setPadding(20, 24, 20, 24)
    layout.setBackgroundColor(Color.WHITE)
    scroll.addView(layout)

    val title = TextView(this)
    title.text = "DAILY SALES REPORT"
    title.textSize = 25f
    title.setTextColor(Color.RED)
    title.gravity = Gravity.CENTER
    layout.addView(title)

    val report = TextView(this)
    report.text = "Loading sales report..."
    report.textSize = 18f
    report.setTextColor(Color.BLACK)
    report.setPadding(10, 25, 10, 25)
    layout.addView(report)

    val today = java.text.SimpleDateFormat(
        "yyyyMMdd",
        java.util.Locale.getDefault()
    ).format(java.util.Date())

    db.collection("bills").get()
        .addOnSuccessListener { result ->
            var totalSales = 0.0
            var cashSales = 0.0
            var upiSales = 0.0
            var billCount = 0

            for (doc in result.documents) {
                val date = doc.getTimestamp("createdAt")?.toDate()
                val billDate = date?.let {
                    java.text.SimpleDateFormat(
                        "yyyyMMdd",
                        java.util.Locale.getDefault()
                    ).format(it)
                }

                if (billDate == today) {
                    val amount = (doc.get("total") as? Number)?.toDouble() ?: 0.0
                    totalSales += amount
                    billCount++
                    when (doc.getString("paymentMethod")) {
                        "Cash" -> cashSales += amount
                        "UPI" -> upiSales += amount
                    }
                }
            }

                report.text =
    "TODAY'S SUMMARY\n\n" +
    "Total Sales: Rs. ${"%.2f".format(totalSales)}\n\n" +
    "Cash Sales: Rs. ${"%.2f".format(cashSales)}\n\n" +
    "UPI Sales: Rs. ${"%.2f".format(upiSales)}\n\n" +
    "Total Bills: $billCount"
        }
        .addOnFailureListener {
            report.text = "Report Error: ${it.message}"
        }

    val backButton = Button(this)
    backButton.text = "BACK TO DASHBOARD"
    backButton.setOnClickListener { showHome() }
    layout.addView(backButton)

    setContentView(scroll)
}

private fun showPaymentHistory() {

    val scroll = ScrollView(this)
    val layout = LinearLayout(this)

    layout.orientation = LinearLayout.VERTICAL
    layout.setPadding(20, 24, 20, 24)
    layout.setBackgroundColor(Color.WHITE)

    scroll.addView(layout)

    val title = TextView(this)
    title.text = "💳 PAYMENT HISTORY"
    title.textSize = 25f
    title.gravity = Gravity.CENTER
    title.setTextColor(Color.RED)
    title.setPadding(0, 10, 0, 25)
    layout.addView(title)

    val info = TextView(this)
    info.text = "Loading Payment Records..."
    info.textSize = 16f
    info.setTextColor(Color.BLACK)
    layout.addView(info)

    db.collection("bills")
        .orderBy(
            "createdAt",
            com.google.firebase.firestore.Query.Direction.DESCENDING
        )
        .get()
        .addOnSuccessListener { result ->

            layout.removeView(info)

            if (result.isEmpty) {
                val empty = TextView(this)
                empty.text = "No Payment Records Found"
                empty.textSize = 18f
                empty.setTextColor(Color.GRAY)
                empty.gravity = Gravity.CENTER
                layout.addView(empty)
            }

            for (doc in result.documents) {

                val billNo =
                    doc.getString("billNumber") ?: doc.id

                val customer =
                    doc.getString("customerName")
                        ?: "Walk-in Customer"

                val mobile =
                    doc.getString("mobile") ?: ""

                val total =
                    (doc.get("total") as? Number)?.toDouble() ?: 0.0

                val payment =
                    doc.getString("paymentMethod") ?: "Cash"

                val token =
                    doc.getString("tokenNumber") ?: "-"

                val date = doc.getTimestamp("createdAt")
                    ?.toDate()

                val dateText = date?.let {
                    java.text.SimpleDateFormat(
                        "dd-MM-yyyy hh:mm a",
                        java.util.Locale.getDefault()
                    ).format(it)
                } ?: "Date unavailable"

                val card = LinearLayout(this)
                card.orientation = LinearLayout.VERTICAL
                card.setPadding(15, 15, 15, 15)

                val bg = android.graphics.drawable.GradientDrawable()
                bg.setColor(Color.rgb(248, 248, 248))
                bg.cornerRadius = 16f
                bg.setStroke(2, Color.LTGRAY)
                card.background = bg

                val details = TextView(this)

                details.text =
                    "BILL NO: $billNo\n\n" +
                    "DATE: $dateText\n\n" +
                    "CUSTOMER: $customer\n\n" +
                    "MOBILE: $mobile\n\n" +
                    "TOKEN: $token\n\n" +
                    "TOTAL: Rs. ${"%.2f".format(total)}\n\n" +
                    "PAYMENT: $payment"

                details.textSize = 15f
                details.setTextColor(Color.BLACK)

                card.addView(details)

                val items = doc.get("items") as? List<*>
                val itemText = items?.mapNotNull { item ->
                    val data = item as? Map<*, *>
                        ?: return@mapNotNull null

                    "${data["name"]} x${data["quantity"]} = Rs.${data["subtotal"]}"
                }?.joinToString("\n") ?: ""

                val itemDetails = TextView(this)
                itemDetails.text = "\nITEMS:\n$itemText"
                itemDetails.textSize = 14f
                itemDetails.setTextColor(Color.DKGRAY)
                card.addView(itemDetails)

                val printButton = Button(this)
                printButton.text = "🖨️ REPRINT RECEIPT"

                printButton.setOnClickListener {

                    val receiptText =
                        """
                        BURGENIX BURGER™
                        Real taste, every time.

                        ------------------------------
                        RECEIPT
                        Bill No: $billNo
                        Token No: $token
                        Date: $dateText

                        Customer: $customer
                        Mobile: $mobile

                        ITEMS:
                        $itemText

                        ------------------------------
                        TOTAL: Rs. $total
                        Payment: $payment
                        ------------------------------
                        Thank You!
                        Visit Again!


                        """.trimIndent()

                    printToPrinter(receiptText, false)
                }

                card.addView(printButton)

                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )

                params.setMargins(0, 10, 0, 10)

                layout.addView(card, params)
            }

        }
        .addOnFailureListener { error ->
            info.text =
                "Payment History Error: ${error.message}"
        }

    val backButton = Button(this)
    backButton.text = "BACK TO DASHBOARD"

    backButton.setOnClickListener {
        showHome()
    }

    layout.addView(backButton)

    setContentView(scroll)
}

private fun showPrinterSettings() {
    val scroll = ScrollView(this)
    val layout = LinearLayout(this)
    layout.orientation = LinearLayout.VERTICAL
    layout.setPadding(24, 30, 24, 30)
    layout.setBackgroundColor(Color.WHITE)
    scroll.addView(layout)

    val title = TextView(this)
    title.text = "🖨️ PRINTER SETTINGS"
    title.textSize = 25f
    title.gravity = Gravity.CENTER
    title.setTextColor(Color.RED)
    title.setPadding(0, 10, 0, 25)
    layout.addView(title)

    val info = TextView(this)
    info.textSize = 17f
    info.setTextColor(Color.BLACK)

    val adapter = BluetoothAdapter.getDefaultAdapter()

    if (adapter == null) {
        info.text = "Bluetooth is not available on this phone."
    } else if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
        != PackageManager.PERMISSION_GRANTED
    ) {
        info.text = "Bluetooth permission required. Allow permission and reopen Printer Settings."
        requestPermissions(
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
            101
        )
    } else {
        val device = adapter.getRemoteDevice(printerMac)
        info.text = "Bluetooth: " +
            if (adapter.isEnabled) "ON" else "OFF"

        info.append("\n\nPrinter: ${device.name ?: "PSF588"}")
        info.append("\nMAC: $printerMac")
        info.append("\nPaper Width: 58mm")
        info.append(
            "\nStatus: " +
                if (adapter.isEnabled) "Paired" else "Bluetooth OFF"
        )
    }

    info.setPadding(0, 10, 0, 25)
    layout.addView(info)
    val testButton = Button(this)
    testButton.text = "🧾 TEST PRINT"
    testButton.isAllCaps = false
    testButton.setOnClickListener {
        printToPrinter(
            "BURGENIX BURGER\n" +
            "Real taste, every time.\n" +
            "--------------------------\n" +
            "PRINTER TEST\n" +
            "Paper Width: 58mm\n" +
            "Printer: PSF588\n" +
            "--------------------------\n\n\n"
        )
    }
    layout.addView(testButton)

    val backButton = Button(this)
    backButton.text = "BACK TO DASHBOARD"
    backButton.isAllCaps = false
    backButton.setOnClickListener {
        showHome()
    }
    layout.addView(backButton)

    setContentView(scroll)
}
private fun showAdminPanel() {
    val scroll = ScrollView(this)
    val layout = LinearLayout(this)
    layout.orientation = LinearLayout.VERTICAL
    layout.setPadding(24, 30, 24, 30)
    layout.setBackgroundColor(Color.WHITE)
    scroll.addView(layout)

    val title = TextView(this)
    title.text = "⚙️ ADMIN PANEL"
    title.textSize = 26f
    title.gravity = Gravity.CENTER
    title.setTextColor(Color.RED)
    layout.addView(title)

    val itemButton = Button(this)
    itemButton.text = "ADD / EDIT ITEM"
    itemButton.setOnClickListener {
        showManageItems()
    }
    layout.addView(itemButton)

    val backButton = Button(this)
    backButton.text = "BACK TO DASHBOARD"
    backButton.setOnClickListener {
        showHome()
    }
    layout.addView(backButton)

    setContentView(scroll)
}

private fun showManageItems() {
    val scroll = ScrollView(this)
    val layout = LinearLayout(this)
    layout.orientation = LinearLayout.VERTICAL
    layout.setPadding(20, 24, 20, 24)
    layout.setBackgroundColor(Color.WHITE)
    scroll.addView(layout)

    val title = TextView(this)
    title.text = "ADD / EDIT ITEM"
    title.textSize = 25f
    title.gravity = Gravity.CENTER
    title.setTextColor(Color.RED)
    layout.addView(title)

    val nameInput = EditText(this)
    nameInput.hint = "Item Name"
    layout.addView(nameInput)

    val priceInput = EditText(this)
    priceInput.hint = "Price (Rs.)"
    priceInput.inputType =
        android.text.InputType.TYPE_CLASS_NUMBER or
        android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
    layout.addView(priceInput)

    val categories = listOf("Burgers", "Sandwich", "Drinks", "Other")
    val categorySpinner = Spinner(this)

    val spinnerAdapter = ArrayAdapter(
        this,
        android.R.layout.simple_spinner_dropdown_item,
        categories
    )
    categorySpinner.adapter = spinnerAdapter
    layout.addView(categorySpinner)

    val saveButton = Button(this)
    saveButton.text = "SAVE ITEM"
    layout.addView(saveButton)

    val listTitle = TextView(this)
    listTitle.text = "EXISTING ITEMS - EDIT"
    listTitle.textSize = 20f
    listTitle.setTextColor(Color.RED)
    listTitle.setPadding(0, 25, 0, 10)
    layout.addView(listTitle)

    val itemList = LinearLayout(this)
    itemList.orientation = LinearLayout.VERTICAL
    layout.addView(itemList)
var selectedItemId: String? = null
    fun loadItems() {
        itemList.removeAllViews()

        db.collection("menu_items")
            .get()
            .addOnSuccessListener { result ->
                for (doc in result.documents) {
                    val itemButton = Button(this)
                    itemButton.text =
                        "${doc.getString("name")} - Rs. ${doc.get("price")}"

                    itemButton.setOnClickListener {
                        selectedItemId = doc.id
                        saveButton.text = "UPDATE ITEM"
                        nameInput.setText(doc.getString("name") ?: "")
                        priceInput.setText(
                            doc.get("price")?.toString() ?: ""
                        )

                        val category =
                            doc.getString("category") ?: "Other"

                        val position = categories.indexOf(category)
                        categorySpinner.setSelection(
                            if (position >= 0) position else 3
                        )
                    }

                    itemList.addView(itemButton)
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Items load nahi hue: ${it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    saveButton.setOnClickListener {
        val itemName = nameInput.text.toString().trim()
        val price = priceInput.text.toString().toDoubleOrNull()
        val category = categorySpinner.selectedItem.toString()

        if (itemName.isEmpty() || price == null || price < 0) {
            Toast.makeText(
                this,
                "Item Name aur sahi Price bhariye",
                Toast.LENGTH_SHORT
            ).show()
            return@setOnClickListener
        }
val itemId = selectedItemId ?: itemName.lowercase()
    .replace(Regex("[^a-z0-9]+"), "_")
    .trim('_')

        val itemData = hashMapOf(
            "name" to itemName,
            "price" to price,
            "category" to category
        )

        db.collection("menu_items")
            .document(itemId)
            .set(itemData)
            .addOnSuccessListener {
                Toast.makeText(
                    this,
                    "Item Firebase mein Save ho gaya",
                    Toast.LENGTH_SHORT
                ).show()
selectedItemId = null
                saveButton.text = "SAVE ITEM"
                nameInput.text.clear()
                priceInput.text.clear()
                categorySpinner.setSelection(0)
                loadItems()
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Save Error: ${it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    val backButton = Button(this)
    backButton.text = "BACK TO ADMIN PANEL"
    backButton.setOnClickListener {
        showAdminPanel()
    }
    layout.addView(backButton)

    setContentView(scroll)
    loadItems()
}
private fun getNextTokenNumber(): String {
    val prefs = getSharedPreferences("burgenix_tokens", MODE_PRIVATE)

    val today = java.text.SimpleDateFormat(
        "yyyyMMdd",
        java.util.Locale.getDefault()
    ).format(java.util.Date())

    val savedDate = prefs.getString("token_date", "")
    var count = if (savedDate == today) {
        prefs.getInt("token_count", 0)
    } else {
        0
    }

    count++

    prefs.edit()
        .putString("token_date", today)
        .putInt("token_count", count)
        .apply()

    return String.format(java.util.Locale.getDefault(), "#%03d", count)
}
private fun showBilling() {
    val root = LinearLayout(this)
root.orientation = LinearLayout.VERTICAL
root.setBackgroundColor(Color.WHITE)

val scroll = ScrollView(this)
val layout = LinearLayout(this)
layout.orientation = LinearLayout.VERTICAL
layout.setPadding(20, 20, 20, 20)
layout.setBackgroundColor(Color.WHITE)

root.addView(
    layout,
    LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        0,
        1f
    )
)

    val header = LinearLayout(this)
header.orientation = LinearLayout.HORIZONTAL
header.gravity = Gravity.CENTER_VERTICAL
header.setPadding(12, 14, 12, 14)
header.setBackgroundColor(Color.rgb(160, 0, 0))

val brand = TextView(this)
brand.text = "🍔 BURGENIX™\nBurger Café"
brand.textSize = 20f
brand.setTypeface(null, android.graphics.Typeface.BOLD_ITALIC)
brand.setTextColor(Color.WHITE)
brand.gravity = Gravity.CENTER
header.addView(
    brand,
    LinearLayout.LayoutParams(0, 85, 1f)
)

val divider = TextView(this)
divider.text = "│"
divider.textSize = 38f
divider.setTextColor(Color.WHITE)
header.addView(divider)

val billingBox = LinearLayout(this)
billingBox.orientation = LinearLayout.VERTICAL
billingBox.gravity = Gravity.CENTER
billingBox.setPadding(8, 0, 8, 0)

val billingTitle = TextView(this)
billingTitle.text = "BILLING"
billingTitle.textSize = 36f
billingTitle.setTypeface(null, android.graphics.Typeface.BOLD_ITALIC)
billingTitle.setTextColor(Color.YELLOW)
billingTitle.gravity = Gravity.CENTER
billingBox.addView(billingTitle)

val tagline = TextView(this)
tagline.text = "Real taste, every time."
tagline.textSize = 14f
tagline.setTypeface(null, android.graphics.Typeface.BOLD)    
tagline.setTextColor(Color.WHITE)
tagline.gravity = Gravity.CENTER
billingBox.addView(tagline)

header.addView(
    billingBox,
    LinearLayout.LayoutParams(0, 105, 1.5f)
)

layout.addView(header)

    val products = mutableListOf(
        "Aloo Tikki Burger" to 50,
        "Aloo Tikki Cheese Burger" to 70,
        "Paneer Tikki Burger" to 70,
        "Paneer Tikki Cheese Burger" to 90,
        "Double Tikki Burger" to 90,
        "Double Tikki Cheese Burger" to 110,
        "Maharaja Burger" to 120,
        "Extra Cheese" to 15,
        " Veg Sandwich" to 70,
        " Veg Cheese Sandwich" to 90,
        " Cheese Corn Sandwiches" to 90,
        " Veg Double Cheese" to 120,
        " Paneer Sandwich" to 90,
        " Paneer Cheese Sandwich" to 120,
        "Labab-Daar Sandwich" to 130,
        "K.F.B. Triple Layer" to 160,
        "Coca-Cola" to 0,
        "Pepsi" to 0,
        "Fanta" to 0,
        "Sprite" to 0,
        "Limca" to 0,
        "Thums Up" to 0,
        "Coke Zero" to 0
    )

    val quantities = mutableMapOf<String, Int>()
    val totalText = TextView(this)
    totalText.textSize = 24f
    totalText.setTextColor(Color.RED)
val generateBill = Button(this)
generateBill.text = "NEXT (₹0)"
    fun refreshTotal() {
        var total = 0
        products.forEach { item ->
            total += item.second * (quantities[item.first] ?: 0)
        }
        generateBill.text = "NEXT (₹$total)"
    }

    
val contentRow = LinearLayout(this)
contentRow.orientation = LinearLayout.HORIZONTAL

val categoryColumn = LinearLayout(this)
categoryColumn.orientation = LinearLayout.VERTICAL

val gridColumn = LinearLayout(this)
gridColumn.orientation = LinearLayout.VERTICAL


fun categoryFor(name: String): String {
    val n = name.lowercase()
    return when {
        n.contains("burger") -> "Burgers"

        n.contains("sandwich") ||
        n.contains("triple layer") ||
        n.contains("double cheese") -> "Sandwich"

        n.contains("coca") ||
        n.contains("coke") ||
        n.contains("pepsi") ||
        n.contains("fanta") ||
        n.contains("sprite") ||
        n.contains("limca") ||
        n.contains("thums up") -> "Drinks"

        else -> "Other"
    }
}


fun renderProducts(filter: String) {
    gridColumn.removeAllViews()

    val filtered = products.filter {
        filter == "All" || categoryFor(it.first) == filter
    }

val columns = 3
filtered.chunked(columns).forEach { group ->
        val productRow = LinearLayout(this)
        productRow.orientation = LinearLayout.HORIZONTAL

        group.forEach { item ->
            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.gravity = Gravity.CENTER
            card.setPadding(4, 8, 4, 12)

val cardBg = android.graphics.drawable.GradientDrawable()
cardBg.setColor(
    when (categoryFor(item.first)) {
        "Burgers" -> Color.rgb(255, 248, 220)
        "Sandwich" -> Color.rgb(255, 228, 210)
        "Drinks" -> Color.rgb(220, 240, 255)
        else -> Color.rgb(255, 242, 190)
    }
)
cardBg.cornerRadius = 18 * resources.displayMetrics.density
cardBg.setStroke(1, Color.LTGRAY)
card.background = cardBg

            val icon = TextView(this)
            icon.text = when (categoryFor(item.first)) {
                "Burgers" -> "🍔"
                "Sandwich" -> "🥪"
                else -> "🥤"
            }
            icon.textSize = 27f
            icon.gravity = Gravity.CENTER
            card.addView(icon)

            val name = TextView(this)
            name.text = item.first
            name.textSize = 11f
            name.setTypeface(null, 
            android.graphics.Typeface.BOLD)
            name.gravity = Gravity.CENTER
            name.setTextColor(Color.BLACK)
            card.addView(name)

            val price = TextView(this)
            price.text = "Rs. ${item.second}"
            price.textSize = 12f
            price.gravity = Gravity.CENTER
            price.setTextColor(Color.WHITE)

val priceBg = android.graphics.drawable.GradientDrawable()
priceBg.setColor(Color.rgb(190, 0, 0))
priceBg.cornerRadius = 12f * resources.displayMetrics.density

price.background = priceBg
price.setPadding(6, 3, 6, 3)
val priceParams = LinearLayout.LayoutParams(
    LinearLayout.LayoutParams.MATCH_PARENT,
    LinearLayout.LayoutParams.WRAP_CONTENT
)
priceParams.setMargins(5, 0, 5, 0)
price.layoutParams = priceParams
            card.addView(price)

            val qtyRow = LinearLayout(this)
            qtyRow.gravity = Gravity.CENTER

            var qty = quantities[item.first] ?: 0
            
val minus = Button(this)
minus.text = "−"
minus.textSize = 24f
minus.setTypeface(null, android.graphics.Typeface.BOLD)
minus.setTextColor(Color.BLACK)
minus.backgroundTintList =
    android.content.res.ColorStateList.valueOf(Color.YELLOW)
minus.minWidth = 0
minus.minimumWidth = 0
minus.layoutParams = LinearLayout.LayoutParams(
    (34 * resources.displayMetrics.density).toInt(),
    (36 * resources.displayMetrics.density).toInt()
)

val qtyText = TextView(this)
qtyText.text = qty.toString()
qtyText.textSize = 13f
qtyText.setTextColor(Color.BLACK)
qtyText.gravity = Gravity.CENTER
qtyText.layoutParams = LinearLayout.LayoutParams(
    (24 * resources.displayMetrics.density).toInt(),
    LinearLayout.LayoutParams.WRAP_CONTENT
)
val plus = Button(this)
plus.text = "+"
plus.textSize = 24f
plus.setTypeface(null, android.graphics.Typeface.BOLD)
plus.setTextColor(Color.BLACK)
plus.backgroundTintList =
    android.content.res.ColorStateList.valueOf(Color.YELLOW)
plus.minWidth = 0
plus.minimumWidth = 0
plus.layoutParams = LinearLayout.LayoutParams(
    (34 * resources.displayMetrics.density).toInt(),
    (36 * resources.displayMetrics.density).toInt()
)

fun updateQty(change: Int) {
    qty = (qty + change).coerceAtLeast(0)
    quantities[item.first] = qty
    qtyText.text = qty.toString()
    refreshTotal()
}

icon.setOnClickListener {
    updateQty(1)
}

name.setOnClickListener {
    updateQty(1)
}

price.setOnClickListener {
    updateQty(1)
}

minus.setOnClickListener {
    updateQty(-1)
}

plus.setOnClickListener {
    updateQty(1)
}

            qtyRow.addView(minus)
            qtyRow.addView(qtyText)
            qtyRow.addView(plus)
            card.addView(qtyRow)

            val cardParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            cardParams.setMargins(3, 3, 3, 3)
            productRow.addView(card, cardParams)
        }

        gridColumn.addView(productRow)
    }
}

fun loadMenuItemsFromFirebase() {
    db.collection("menu_items")
        .get()
        .addOnSuccessListener { result ->

            val existingIds = result.documents.map { it.id }.toSet()
            val batch = db.batch()

            val missingItems = products.filter { (name, _) ->
                val itemId = name.lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                itemId !in existingIds
            }

            if (missingItems.isNotEmpty()) {
                missingItems.forEach { (name, price) ->
                    val itemId = name.lowercase()
                        .replace(Regex("[^a-z0-9]+"), "_")
                        .trim('_')

                    val category = when {
                        name.lowercase().contains("burger") -> "Burgers"
                        name.lowercase().contains("sandwich") ||
                        name.lowercase().contains("triple layer") ||
                        name.lowercase().contains("double cheese") -> "Sandwich"
                        name.lowercase().contains("coca") ||
                        name.lowercase().contains("coke") ||
                        name.lowercase().contains("pepsi") ||
                        name.lowercase().contains("fanta") ||
                        name.lowercase().contains("sprite") ||
                        name.lowercase().contains("limca") ||
                        name.lowercase().contains("thums up") -> "Drinks"
                        else -> "Other"
                    }

                    val data = hashMapOf(
                        "name" to name,
                        "price" to price,
                        "category" to category
                    )

                    batch.set(
                        db.collection("menu_items").document(itemId),
                        data
                    )
                }

                batch.commit().addOnSuccessListener {
                    loadMenuItemsFromFirebase()
                }.addOnFailureListener {
                    Toast.makeText(
                        this,
                        "Menu Save Error: ${it.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } else {
                for (doc in result.documents) {
                    val name = doc.getString("name") ?: continue
                    val price = (doc.get("price") as? Number)?.toInt() ?: 0

                    val index = products.indexOfFirst { it.first == name }

                    if (index >= 0) {
                        products[index] = name to price
                    } else {
                        products.add(name to price)
                    }
                }

                renderProducts("All")
                refreshTotal()
            }
        }
        .addOnFailureListener {
            Toast.makeText(
                this,
                "Firebase Items Load Error: ${it.message}",
                Toast.LENGTH_LONG
            ).show()
        }
}

fun addCategory(label: String, filter: String) {
    val button = Button(this)
    button.text = label
    button.textSize = 14f
    button.isAllCaps = false
    button.setTextColor(Color.BLACK)
    button.gravity = Gravity.CENTER
    button.backgroundTintList =
    android.content.res.ColorStateList.valueOf(
        when (filter) {
            "All" -> Color.YELLOW
            "Burgers" -> Color.RED
            "Sandwich" -> Color.rgb(255, 140, 0)
            "Drinks" -> Color.rgb(100, 180, 255)
            else -> Color.rgb(230, 170, 0)
        }
    )

button.setTextColor(
    if (filter == "Burgers") Color.WHITE else Color.BLACK
)
    button.setPadding(4, 4, 4, 4)

    button.setOnClickListener {
        renderProducts(filter)
    }

    val params = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (80 * resources.displayMetrics.density).toInt()
    )
    params.setMargins(3, 4, 3, 4)
    categoryColumn.addView(button, params)
}


addCategory("All Items", "All")
addCategory("🍔 Burgers", "Burgers")
addCategory("🥪 Sandwich", "Sandwich")
addCategory("🥤 Drinks", "Drinks")
addCategory("📦 Other", "Other")
contentRow.addView(
    categoryColumn,
    LinearLayout.LayoutParams(
        (80 * resources.displayMetrics.density).toInt(),
        LinearLayout.LayoutParams.MATCH_PARENT
    )
)

val itemScroll = ScrollView(this)
itemScroll.addView(gridColumn)

contentRow.addView(
    itemScroll,
    LinearLayout.LayoutParams(
        0,
        LinearLayout.LayoutParams.MATCH_PARENT,
        1f
    )
)

loadMenuItemsFromFirebase()
layout.addView(
    contentRow,
    LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        0,
        1f
    )
)
refreshTotal()
val bottomPanel = LinearLayout(this)
bottomPanel.orientation = LinearLayout.VERTICAL
bottomPanel.setPadding(12, 8, 12, 8)
bottomPanel.setBackgroundColor(Color.WHITE)
val customerNameInput = EditText(this)
customerNameInput.hint = "Customer Name"

val customerMobileInput = EditText(this)
customerMobileInput.hint = "Customer Mobile Number"
customerMobileInput.inputType = InputType.TYPE_CLASS_PHONE

val paymentTitle = TextView(this)
paymentTitle.text = "Select Payment Method"
paymentTitle.textSize = 18f
paymentTitle.setTextColor(Color.BLACK)
bottomPanel.addView(paymentTitle)

val paymentGroup = RadioGroup(this)
paymentGroup.orientation = RadioGroup.HORIZONTAL

val cashOption = RadioButton(this)
cashOption.text = "Cash"
cashOption.id = 1001
paymentGroup.addView(cashOption)

val upiOption = RadioButton(this)
upiOption.text = "UPI"
upiOption.id = 1002
paymentGroup.addView(upiOption)

cashOption.isChecked = true
bottomPanel.addView(paymentGroup)
root.addView(bottomPanel)
generateBill.setOnClickListener {
    
val customerNameInputText =
    customerNameInput.text.toString().trim()
val customerName =
    if (customerNameInputText.isEmpty()) "Walk-in Customer"
    else customerNameInputText

val mobile = customerMobileInput.text.toString().trim()

    val total = products.sumOf { item ->
        item.second * (quantities[item.first] ?: 0)
    }

    val billItems = products.mapNotNull { item ->
        val qty = quantities[item.first] ?: 0

        if (qty > 0) {
            hashMapOf<String, Any>(
                "name" to item.first,
                "price" to item.second,
                "quantity" to qty,
                "subtotal" to (item.second * qty)
            )
        } else {
            null
        }
    }

    if (billItems.isEmpty()) {
        Toast.makeText(
            this,
            "Please select at least one item",
            Toast.LENGTH_SHORT
        ).show()
        return@setOnClickListener
    }

    val paymentMethod = when (paymentGroup.checkedRadioButtonId) {
    1002 -> "UPI"
    else -> "Cash"
    }

    val billNumber = "BG${System.currentTimeMillis()}"
val tokenNumber = getNextTokenNumber()
    generateBill.isEnabled = false

    
val saveBill: (DocumentSnapshot?) -> Unit = { _ ->
    val batch = db.batch()
    val billRef = db.collection("bills").document(billNumber)

    val billData = hashMapOf<String, Any>(
        "billNumber" to billNumber,
        "tokenNumber" to tokenNumber,
        "customerName" to customerName,
        "mobile" to mobile,
        "items" to billItems,
        "total" to total,
        "paymentMethod" to paymentMethod,
        "createdAt" to FieldValue.serverTimestamp()
    )

    batch.set(billRef, billData)

    batch.commit()
        .addOnSuccessListener {
            Toast.makeText(
                this,
                "Bill Saved Successfully!",
                Toast.LENGTH_LONG
).show()
            showReceipt(billNumber, tokenNumber, customerName, mobile, billItems, total, paymentMethod)
 generateBill.isEnabled = true
        }
        .addOnFailureListener { error ->
            generateBill.isEnabled = true
            Toast.makeText(
                this,
                "Bill Save Failed: ${error.message}",
                Toast.LENGTH_LONG
            ).show()
        }
}

if (mobile.isEmpty()) {
    saveBill(null)
} else {
    findCustomer(mobile, saveBill)
}
}


val bottomButtonRow = LinearLayout(this)
bottomButtonRow.orientation = LinearLayout.HORIZONTAL
bottomButtonRow.gravity = Gravity.CENTER
bottomButtonRow.setPadding(0, 12, 0, 12)

val detailsButton = Button(this)
detailsButton.text = "DETAILS"
detailsButton.textSize = 12f
detailsButton.isAllCaps = false
detailsButton.setTextColor(Color.BLACK)
detailsButton.setBackgroundTintList(
    android.content.res.ColorStateList.valueOf(
        Color.rgb(200, 240, 200)
    )
)
val kotButton = Button(this)
kotButton.text = "KOT"
kotButton.textSize = 12f
kotButton.isAllCaps = false
kotButton.setBackgroundTintList(
    android.content.res.ColorStateList.valueOf(
        Color.rgb(200, 240, 200)
    )
)

generateBill.textSize = 14f
generateBill.isAllCaps = false
generateBill.setTextColor(Color.WHITE)
generateBill.setBackgroundTintList(
    android.content.res.ColorStateList.valueOf(Color.rgb(82, 55, 190))
)

detailsButton.setOnClickListener {
    val details = products.mapNotNull { item ->
        val qty = quantities[item.first] ?: 0
        if (qty > 0) {
            "${item.first}  x$qty  = Rs. ${item.second * qty}"
        } else {
            null
        }
    }.joinToString("\n")

    val total = products.sumOf { item ->
        item.second * (quantities[item.first] ?: 0)
    }

    android.app.AlertDialog.Builder(this)
        .setTitle("BILL DETAILS")
        .setMessage("$details\n\nTOTAL: Rs. $total")
        .setPositiveButton("OK", null)
        .show()
}


kotButton.setOnClickListener {

    val kotItems = products.mapNotNull { item ->
        val qty = quantities[item.first] ?: 0

        if (qty > 0) {
            hashMapOf<String, Any>(
                "name" to item.first,
                "price" to item.second,
                "quantity" to qty,
                "subtotal" to (item.second * qty)
            )
        } else {
            null
        }
    }

    if (kotItems.isEmpty()) {
        Toast.makeText(
            this,
            "Please select items",
            Toast.LENGTH_SHORT
        ).show()
        return@setOnClickListener
    }

    val kotNumber = "KOT${System.currentTimeMillis()}"

    val customerName =
        customerNameInput.text.toString().trim()
            .ifEmpty { "Walk-in Customer" }

    val mobile = customerMobileInput.text.toString().trim()

    val kotData = hashMapOf<String, Any>(
        "kotNumber" to kotNumber,
        "customerName" to customerName,
        "mobile" to mobile,
        "items" to kotItems,
        "createdAt" to FieldValue.serverTimestamp()
    )

    db.collection("kots")
        .document(kotNumber)
        .set(kotData)
        .addOnSuccessListener {

            val kotText = """
                BURGENIX BURGER
                KITCHEN ORDER
                ----------------------------
                KOT: $kotNumber
                CUSTOMER: $customerName
                ----------------------------
                ${
                    kotItems.joinToString("\n") {
                        "${it["name"]} x${it["quantity"]}"
                    }
                }
                ----------------------------
                Thank You!
            """.trimIndent()

            printToPrinter(
                kotText,
                false,
                if (useTwoPrinters) kotPrinterMac else printerMac
            )

            Toast.makeText(
                this,
                "KOT Saved Successfully!",
                Toast.LENGTH_SHORT
            ).show()
        }
        .addOnFailureListener { error ->
            Toast.makeText(
                this,
                "KOT Save Failed: ${error.message}",
                Toast.LENGTH_LONG
            ).show()
        }
}

fun addBottomButton(button: Button, weight: Float) {
    val params = LinearLayout.LayoutParams(
        0,
        (55 * resources.displayMetrics.density).toInt(),
        weight
    )
    params.setMargins(3, 0, 3, 0)
    bottomButtonRow.addView(button, params)
}

addBottomButton(detailsButton, 1f)
addBottomButton(kotButton, 1f)
addBottomButton(generateBill, 2f)

root.addView(
    bottomButtonRow,
    LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )
)


    val back = Button(this)
    back.text = "BACK TO HOME"
    back.setTextColor(Color.BLACK)
back.setBackgroundTintList(
    android.content.res.ColorStateList.valueOf(Color.YELLOW)
)
    back.setOnClickListener {
        showHome()
    }
    root.addView(back)

    setContentView(root)
}

private fun showReceipt(
    billNumber: String,
    tokenNumber: String,
    customerName: String,
    mobile: String,
    billItems: List<HashMap<String, Any>>,
    total: Any,
    paymentMethod: String
) {
    val scroll = ScrollView(this)
    val layout = LinearLayout(this)

    layout.orientation = LinearLayout.VERTICAL
    layout.setPadding(16, 20, 16, 20)
    layout.setBackgroundColor(Color.WHITE)

    val dateTime = java.text.SimpleDateFormat(
        "dd-MM-yyyy  hh:mm a",
        java.util.Locale.getDefault()
    ).format(java.util.Date())

    
val itemLines = billItems.joinToString("\n") { item ->
    val name = item["name"].toString()
    val qty = item["quantity"].toString()
    val subtotal = item["subtotal"].toString()
"${name.take(20)} x$qty Rs.$subtotal"
}


    val receipt = TextView(this)


receipt.text = """
       BURGENIX BURGER™
    Real taste, every time.

    Opposite Munna Lal Power
    House, Gwalior Road Jhansi
     Mobile: 9194147569
--------------------------------
             RECEIPT
Date: $dateTime
Token No: $tokenNumber

ITEMS:
$itemLines

--------------------------------
TOTAL: Rs. $total
Payment: $paymentMethod
--------------------------------
          Thank You!
          Visit Again!
""".trimIndent()


receipt.textSize = 10f
    receipt.typeface = android.graphics.Typeface.MONOSPACE
    receipt.setTextColor(Color.BLACK)
    layout.addView(receipt)

    val back = Button(this)
    back.text = "BACK TO HOME"

    back.setOnClickListener {
        showHome()
    }

    layout.addView(back)

scroll.addView(layout)
setContentView(scroll)
printToPrinter(receipt.text.toString())
}

}
