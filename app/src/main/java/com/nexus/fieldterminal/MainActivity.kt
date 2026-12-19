package com.nexus.fieldterminal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.nexus.fieldterminal.core.SystemLog
import com.nexus.fieldterminal.ui.ErtRoot
import com.nexus.fieldterminal.ui.theme.ErtTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SystemLog.i("ERT", "ACTIVITY CREATED")
        setContent { ErtTheme { ErtRoot() } }
    }
}
