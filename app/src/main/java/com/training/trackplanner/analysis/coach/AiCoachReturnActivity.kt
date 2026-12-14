package com.training.trackplanner.analysis.coach

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.training.trackplanner.MainActivity

class AiCoachReturnActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val incoming = intent
        if (incoming.action == Intent.ACTION_VIEW && incoming.dataString == AiCoachOAuth.BACK_TO_APP) {
            startActivity(Intent(this, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = incoming.data
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
        }
        finish()
    }
}
