
package com.burgenix.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
 
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(24, 32, 24, 24)
        layout.setBackgroundColor(Color.WHITE)

        val title = TextView(this)
        title.text = "BURGENIX™"
        title.textSize = 32f
        title.setTextColor(Color.RED)
        title.gravity = Gravity.CENTER
        layout.addView(title)

        val subtitle = TextView(this)
        subtitle.text = "Real taste, every time."
        subtitle.textSize = 16f
        subtitle.gravity = Gravity.CENTER
        layout.addView(subtitle)

        val heading = TextView(this)
        heading.text = "\nBurger Cafe Management"
        heading.textSize = 22f
        heading.setTextColor(Color.BLACK)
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

        for (name in buttons) {
            val button = Button(this)
            button.text = name

            button.setOnClickListener {
                Toast.makeText(
                    this,
                    "$name Selected",
                    Toast.LENGTH_SHORT
                ).show()
            }

            layout.addView(button)
        }

        setContentView(layout)
    }
}
