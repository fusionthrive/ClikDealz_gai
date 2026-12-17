package com.dealhub.shopping.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealhub.shopping.ui.theme.NavyPrimary

@Composable
fun PrivacyDisclosuresDialog(
    isArabic: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("privacy_disclosures_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.PrivacyTip,
                contentDescription = null,
                tint = NavyPrimary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isArabic) "الخصوصية وإفصاحات البيانات" else "Privacy & Data Safety Disclosures",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isArabic) {
                            "يلتزم تطبيق كليك ديلز بحماية بياناتك وفق متطلبات أمان البيانات في متجر Google Play ولا يبيع بياناتك أو يشاركها لأغراض التتبع الإعلاني."
                        } else {
                            "ClikDealz protects your personal data under Google Play Data Safety standards. We never sell your data or share it for third-party ad tracking."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                DisclosureSection(
                    title = if (isArabic) "١. الحساب والهوية (Google Sign-In)" else "1. Account & Identity (Google Sign-In)",
                    body = if (isArabic) {
                        "نستخدم تسجيل الدخول عبر Google (Credential Manager وFirebase Auth) لحفظ الاسم والبريد الإلكتروني وصورة الملف الشخصي ومعرف المستخدم لمزامنة بياناتك عبر أجهزتك بأمان."
                    } else {
                        "We collect your name, email, profile photo URL, and Firebase user ID via Google Sign-In (Credential Manager) strictly for authentication, security, and cross-device sync."
                    }
                )

                DisclosureSection(
                    title = if (isArabic) "٢. الدولة والمنطقة المختارة" else "2. Selected Country & Region",
                    body = if (isArabic) {
                        "تُختار الدولة والمنطقة يدوياً (مثل قطر - الدوحة) لعرض العروض والمتاجر والعملات المحلية. لا يطلب التطبيق أذونات الموقع الدقيق GPS."
                    } else {
                        "Your country and region (e.g., Qatar • Doha) are manually chosen by you to filter local flyers, stores, and currency. ClikDealz does not request device GPS location permissions."
                    }
                )

                DisclosureSection(
                    title = if (isArabic) "٣. المحتوى المفضل وقوائم التسوق" else "3. Favourites & Shopping Lists",
                    body = if (isArabic) {
                        "تُحفظ قوائم التسوق والعروض والمتاجر المفضلة في Cloud Firestore الخاصة بحسابك، وتُخزن فئات وعروض مختارة محلياً عبر Room للتصفح دون اتصال."
                    } else {
                        "Your saved offers, favourite stores, and shopping lists are stored in Cloud Firestore under your account. Public catalog deals are cached locally via Room for offline viewing."
                    }
                )

                DisclosureSection(
                    title = if (isArabic) "٤. الإشعارات والتفضيلات (FCM)" else "4. Push Notifications & FCM Tokens",
                    body = if (isArabic) {
                        "عند موافقتك على إذن الإشعارات (POST_NOTIFICATIONS)، يستخدم التطبيق رمز Firebase Cloud Messaging لإرسال تنبيهات العروض والكتالوجات والكوبونات التي اخترتها ويمكنك إيقاف أي نوع في أي وقت."
                    } else {
                        "If you grant notification permission (POST_NOTIFICATIONS), Firebase Cloud Messaging delivers deal, flyer, and coupon alerts based on your opt-in topic toggles."
                    }
                )

                DisclosureSection(
                    title = if (isArabic) "٥. البحث والتوصيات الذكية (Gemini AI)" else "5. AI Search & Recommendations",
                    body = if (isArabic) {
                        "تُرسل عبارات البحث الذكي إلى Gemini عبر Firebase AI Logic محمياً بـ App Check لتوليد فلاتر وتوصيات مستندة فقط إلى عروض Firestore الحقيقية دون اختراع أسعار."
                    } else {
                        "Optional natural-language search queries and goal prompts are processed via Firebase AI Logic (Gemini) protected by App Check to filter verified Firestore deals."
                    }
                )

                DisclosureSection(
                    title = if (isArabic) "٦. الصور والملفات والخصوصية بدون أذونات تخزين" else "6. Zero-Permission Media Selection",
                    body = if (isArabic) {
                        "عند رفع صور المتاجر أو ملفات PDF في لوحة الإدارة، يعتمد التطبيق على منتقي الصور الرسمي (Android Photo Picker) ومستعرض المستندات دون طلب أذونات قراءة التخزين الواسعة."
                    } else {
                        "Admin media uploads use the system Android Photo Picker and Document Picker without requesting broad READ_EXTERNAL_STORAGE or READ_MEDIA permissions."
                    }
                )

                HorizontalDivider()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = if (isArabic) {
                            "الحذف والاحتفاظ بالبيانات: يمكنك تعديل ملفك الشخصي أو إلغاء اشتراك الإشعارات أو حذف قوائم التسوق في أي وقت داخل التطبيق. لطلب حذف الحساب بالكامل، تواصل مع دعم التطبيق."
                        } else {
                            "Retention & Deletion: Data is encrypted in transit (HTTPS/TLS). You can edit profile info, clear lists, or opt out of topics anytime, or contact support for full account deletion."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("privacy_disclosures_close_button")
            ) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
private fun DisclosureSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
