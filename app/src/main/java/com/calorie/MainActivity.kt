package com.calorie

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.calorie.ui.AppRoot
import com.calorie.ui.theme.CalorieTheme
import com.calorie.widget.CalorieWidgetProvider

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // 启动应用时同步刷新桌面小组件，避免跨天或数据变化后显示过期内容
        CalorieWidgetProvider.refresh(applicationContext)
        setContent {
            CalorieTheme {
                AppRoot()
            }
        }
    }
}
