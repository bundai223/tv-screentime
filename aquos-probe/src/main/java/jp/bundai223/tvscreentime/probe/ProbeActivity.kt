package jp.bundai223.tvscreentime.probe

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast

class ProbeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val panel = LinearLayout(this).apply {
            gravity = Gravity.CENTER
        }
        val arm = Button(this).apply {
            setText(R.string.arm)
            setOnClickListener {
                val message = if (ProbeService.armOverlay()) R.string.armed else R.string.service_required
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
        panel.addView(arm)
        setContentView(panel)
        arm.requestFocus()
    }
}
