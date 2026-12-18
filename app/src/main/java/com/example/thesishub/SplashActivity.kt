package com.example.thesishub

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logo = findViewById<ImageView>(R.id.imageViewSplashLogo)
        val name = findViewById<TextView>(R.id.textViewSplashName)
        val tagline = findViewById<TextView>(R.id.textViewSplashTagline)

        // 1) Logo: fades in and pops up from small to full size
        logo.alpha = 0f
        logo.scaleX = 0.4f
        logo.scaleY = 0.4f
        logo.animate()
            .alpha(1f).scaleX(1f).scaleY(1f)
            .setDuration(800)
            .setInterpolator(OvershootInterpolator())
            .start()

        // 2) App name: fades in while sliding up
        name.alpha = 0f
        name.translationY = 60f
        name.animate()
            .alpha(1f).translationY(0f)
            .setStartDelay(500)
            .setDuration(600)
            .start()

        // 3) Tagline: fades in last
        tagline.alpha = 0f
        tagline.animate()
            .alpha(1f)
            .setStartDelay(1000)
            .setDuration(700)
            .start()

        // Wait until the animation is finished, then open the next screen
        Handler(Looper.getMainLooper()).postDelayed({
            val user = FirebaseAuth.getInstance().currentUser
            val next = if (user != null) {
                DashboardActivity::class.java   // already logged in
            } else {
                LoginActivity::class.java       // not logged in
            }
            startActivity(Intent(this, next))
            finish()
        }, 2800)
    }
}
