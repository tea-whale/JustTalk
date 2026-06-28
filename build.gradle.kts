plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.serialization) apply false   // 添加
    alias(libs.plugins.kapt) apply false                   // 添加
}