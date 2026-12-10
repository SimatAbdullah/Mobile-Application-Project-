package com.example.loopit.data
/**/
import android.content.Context

class UserSessionManager(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences("loopit_user_session", Context.MODE_PRIVATE)

    // حفظ رقم المستخدم واسمه
    fun saveUser(userId: String, userName: String) {
        preferences.edit()
            .putString(KEY_USER_ID, userId)
            .putString(KEY_USER_NAME, userName)
            .apply()
    }

    // جلب رقم المستخدم الحالي
    fun getUserId(): String? {
        return preferences.getString(KEY_USER_ID, null)
    }

    // جلب اسم المستخدم الحالي
    fun getUserName(): String? {
        return preferences.getString(KEY_USER_NAME, null)
    }

    // التحقق من وجود مستخدم مسجل دخوله
    fun isLoggedIn(): Boolean {
        return getUserId() != null
    }

    // تسجيل الخروج ومسح بيانات الجلسة
    fun clearSession() {
        preferences.edit()
            .remove(KEY_USER_ID)
            .remove(KEY_USER_NAME)
            .apply()
    }

    companion object {
        private const val KEY_USER_ID = "current_user_id"
        private const val KEY_USER_NAME = "current_user_name"
    }
}