
package com.burgenix.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.text.InputType
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {

    data class Customer(
        val name: String,
        val mobile: String,
        var points: Int
    )

    private val customers = ArrayList<Customer>()

    private val prefs by lazy {
        getSharedPreferences("burgenix_rewards", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadCustomers()
        showHome()
    }

    private fun loadCustomers() {
        val data = prefs.getString("customers", "[]")
        val array = JSONArray(data)

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            customers.add(
                Customer(
                    obj.getString("name"),
                    obj.getString("mobile"),
                    obj.getInt("points")
                )
            )
        }
    }

    private fun saveCustomers() {
        val array = JSONArray()

        customers.forEach {
            array.put(
                JSONObject()
                    .put("name", it.name)
                    .put("mobile", it.mobile)
                    .put("points", it.points)
            )
        }

        prefs.edit()
            .putString("customers", array.toString())
            .apply()
    }

    private fun showHome() {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(24, 32, 24, 24)
        layout.setBackgroundColor(Color.WHITE)

        val title = TextView(this)
        title.text = "BURGENIX™"
        title.textSize = 32f
        title.gravity = Gravity.CENTER
        title.setTextColor(Color.RED)
        layout.addView(title)

        val subtitle = TextView(this)
        subtitle.text = "Real taste, every time."
        subtitle.textSize = 18f
        subtitle.gravity = Gravity.CENTER
        layout.addView(subtitle)

        val heading = TextView(this)
        heading.text = "\nBurger Cafe Management"
        heading.textSize = 22f
        layout.addView(heading)

        val buttons = listOf(
            "New Billing",
            "Daily Sales Report",
            "Kitchen Order Token",
            "Stock & Inventory",
            "Customer Rewards",
            "Payment History",
            "Admin Panel"
        )

        buttons.forEach { name ->
            val button = Button(this)
            button.text = name

            button.setOnClickListener {
                if (name == "Customer Rewards") {
                    showRewards()
                } else {
                    Toast.makeText(
                        this,
                        "$name - Coming Soon",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            layout.addView(button)
        }

        setContentView(layout)
    }

    private fun showRewards() {

        val scroll = ScrollView(this)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(24, 24, 24, 24)
        layout.setBackgroundColor(Color.WHITE)

        scroll.addView(layout)

        val title = TextView(this)
        title.text = "BURGENIX™ REWARDS"
        title.textSize = 28f
        title.gravity = Gravity.CENTER
        title.setTextColor(Color.RED)
        layout.addView(title)

        val subtitle = TextView(this)
        subtitle.text = "Earn Points - Enjoy Free Burgers!"
        subtitle.textSize = 16f
        subtitle.gravity = Gravity.CENTER
        layout.addView(subtitle)

        val nameInput = EditText(this)
        nameInput.hint = "Customer Name"
        layout.addView(nameInput)

        val mobileInput = EditText(this)
        mobileInput.hint = "Mobile Number"
        mobileInput.inputType = InputType.TYPE_CLASS_PHONE
        layout.addView(mobileInput)

        val balance = TextView(this)
        balance.text = "Points Balance: 0"
        balance.textSize = 22f
        balance.setTextColor(Color.RED)
        balance.gravity = Gravity.CENTER
        layout.addView(balance)

        fun findCustomer(): Customer? {
            val mobile = mobileInput.text.toString().trim()
            return customers.find { it.mobile == mobile }
        }

        fun refreshBalance() {
            val customer = findCustomer()
            balance.text = "Points Balance: ${customer?.points ?: 0}"
        }

        val register = Button(this)
        register.text = "REGISTER CUSTOMER"

        register.setOnClickListener {
            val name = nameInput.text.toString().trim()
            val mobile = mobileInput.text.toString().trim()

            if (name.isEmpty() || mobile.length < 10) {
                Toast.makeText(
                    this,
                    "Enter valid name and mobile number",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (customers.any { it.mobile == mobile }) {
                Toast.makeText(
                    this,
                    "Customer already registered",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                customers.add(Customer(name, mobile, 0))
                saveCustomers()

                Toast.makeText(
                    this,
                    "Customer Registered Successfully",
                    Toast.LENGTH_SHORT
                ).show()
            }

            refreshBalance()
        }

        layout.addView(register)

        val check = Button(this)
        check.text = "CHECK CUSTOMER POINTS"

        check.setOnClickListener {
            val customer = findCustomer()

            if (customer == null) {
                Toast.makeText(
                    this,
                    "Customer not found",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                nameInput.setText(customer.name)
                refreshBalance()
            }
        }

        layout.addView(check)

        val addPoints = Button(this)
        addPoints.text = "ADD 10 POINTS"

        addPoints.setOnClickListener {
            val customer = findCustomer()

            if (customer == null) {
                Toast.makeText(
                    this,
                    "Register customer first",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                customer.points += 10
                saveCustomers()
                refreshBalance()

                Toast.makeText(
                    this,
                    "10 Points Added!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        layout.addView(addPoints)

        val redeem = Button(this)
        redeem.text = "REDEEM FREE BURGER (100 POINTS)"

        redeem.setOnClickListener {
            val customer = findCustomer()

            if (customer == null) {
                Toast.makeText(
                    this,
                    "Customer not found",
                    Toast.LENGTH_SHORT
                ).show()
            } else if (customer.points >= 100) {
                customer.points -= 100
                saveCustomers()
                refreshBalance()

                Toast.makeText(
                    this,
                    "Free Burger Redeemed!",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "100 Points Required",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        layout.addView(redeem)

        val back = Button(this)
        back.text = "BACK TO HOME"

        back.setOnClickListener {
            showHome()
        }

        layout.addView(back)

        setContentView(scroll)
    }
}
