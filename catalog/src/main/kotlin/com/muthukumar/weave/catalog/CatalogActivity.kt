package com.muthukumar.weave.catalog

import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity

/** Placeholder; Phase 4 builds the real component browser (on Weave components, which pass Weave lint). */
class CatalogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = "Weave catalog" })
    }
}
