package uz.patrol.soundai.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.patrol.soundai.BuildConfig
import uz.patrol.soundai.ui.components.GlassCard
import uz.patrol.soundai.ui.components.PatrolLogo
import uz.patrol.soundai.ui.components.enterAnimation
import uz.patrol.soundai.ui.theme.PatrolColors

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Orqaga", tint = PatrolColors.TextPrimary)
            }
            Text("ILOVA HAQIDA", style = MaterialTheme.typography.titleMedium, color = PatrolColors.TextPrimary)
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 12.dp)) {
                    PatrolLogo(Modifier.size(96.dp))
                    Spacer(Modifier.height(14.dp))
                    Text("PATROL SOUND AI", style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 4.sp), color = PatrolColors.TextPrimary)
                    Text("SMART ENVIRONMENTAL NOISE MONITORING", style = MaterialTheme.typography.labelSmall, color = PatrolColors.Cyan)
                    Spacer(Modifier.height(6.dp))
                    Text("Versiya ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodySmall, color = PatrolColors.TextSecondary)
                }
            }
            item {
                InfoCard(0, Icons.Rounded.PrivacyTip, "Maxfiylik", PatrolColors.Green,
                    "Ilova ovoz yozib olmaydi, suhbatlarni tinglamaydi va audio fayllarni saqlamaydi. " +
                        "Mikrofondan kelgan signal faqat xotirada, bir necha millisekund davomida ovoz darajasini (RMS → dB) hisoblash uchun ishlatiladi va darhol o'chiriladi.\n\n" +
                        "Qurilmada faqat quyidagilar saqlanadi: ogohlantirish vaqti, taxminiy dB, chegara, jiddiylik va daqiqalik o'rtacha/maksimal darajalar. " +
                        "Hech qanday ma'lumot internetga yuborilmaydi — ilova to'liq oflayn ishlaydi.")
            }
            item {
                InfoCard(1, Icons.Rounded.Mic, "Mikrofon qanday ishlatiladi", PatrolColors.Cyan,
                    "• Monitoring faqat siz BOSHLASH tugmasini bosganingizda yoqiladi.\n" +
                        "• Fon rejimida Android doimiy bildirishnomasi va mikrofon indikatori ko'rinib turadi.\n" +
                        "• TO'XTATISH bosilganda mikrofon darhol bo'shatiladi.\n" +
                        "• Telefon qo'ng'irog'i paytida tizim mikrofonni vaqtincha o'chirishi mumkin — ilova buni ko'rsatadi va keyin davom etadi.")
            }
            item {
                InfoCard(2, Icons.Rounded.Science, "O'lchov aniqligi", PatrolColors.Amber,
                    "Smartfon mikrofoni kalibrlangan ovoz bosimi darajasini (SPL) bermaydi. Ko'rsatilgan qiymat — \"Taxminiy dB\" va professional dB(A) o'lchov emas. " +
                        "Aniqlikni oshirish uchun Sozlamalar → Kalibrlash ofseti orqali sertifikatlangan shovqin o'lchagich bilan solishtiring.")
            }
            item {
                InfoCard(3, Icons.Rounded.Lock, "Ruxsatlar", PatrolColors.Blue,
                    "RECORD_AUDIO — ovoz darajasini o'lchash\nFOREGROUND_SERVICE_MICROPHONE — ekran qulflanganda ham monitoring\n" +
                        "POST_NOTIFICATIONS — ogohlantirishlar\nVIBRATE — tebranish\nWAKE_LOCK — monitoring paytida protsessor uxlab qolmasligi")
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun InfoCard(index: Int, icon: ImageVector, title: String, accent: Color, body: String) {
    GlassCard(Modifier.fillMaxWidth().widthIn(max = 640.dp).enterAnimation(index), accent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = accent)
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = PatrolColors.TextPrimary)
        }
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = PatrolColors.TextSecondary)
    }
}
