package com.san.mvp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Forest = Color(0xFF285C43)
private val Ivory = Color(0xFFF8FAF5)
private val Orange = Color(0xFFEF875C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary = Forest, background = Ivory)) { SanApp() } }
    }

    @Composable
    private fun SanApp() {
        var tab by remember { mutableIntStateOf(0) }
        var permissionMessage by remember { mutableStateOf("") }
        val hikes by remember { SanDatabase.get(this).hikes().observeHikes() }.collectAsStateWithLifecycle(initialValue = emptyList())
        val active = hikes.firstOrNull { it.endedAt == null }
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
                ContextCompat.startForegroundService(this, Intent(this, TrackingService::class.java))
                permissionMessage = ""
            } else permissionMessage = "산행을 기록하려면 위치 권한이 필요해요."
        }
        val tabs = listOf("홈", "지도", "배지", "커뮤니티", "마이")
        Scaffold(containerColor = Ivory, bottomBar = {
            NavigationBar(containerColor = Color.White) {
                tabs.forEachIndexed { index, label ->
                    NavigationBarItem(selected = tab == index, onClick = { tab = index }, icon = { Text(listOf("⌂", "⌖", "☆", "♧", "◉")[index], fontSize = 22.sp) }, label = { Text(label) })
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("SAN", color = Forest, fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    Text("산과 함께, 몽티와 함께", color = Orange, fontSize = 12.sp)
                }
                when (tab) {
                    0 -> {
                        Text("안녕하세요!\n오늘도 산으로 떠나요", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Forest)
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFB7D1BD)), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("MONTY'S PICK", color = Forest, fontWeight = FontWeight.Bold)
                                Text("몽티와 함께하는 산행 ⛰️", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                Text("천천히, 나만의 속도로 걸어봐요 🐻")
                            }
                        }
                        Text("추천 산행 코스", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        InfoCard("⛰️  북한산 백운대", "서울 · 코스 정보 예시")
                        InfoCard("⛰️  관악산 연주대", "서울 · 코스 정보 예시")
                        Button(onClick = {
                            if (active != null) startService(Intent(this@MainActivity, TrackingService::class.java).setAction(TrackingService.STOP))
                            else {
                                val permissions = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
                                permission.launch(permissions.toTypedArray())
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(if (active == null) "등산 시작하기" else "등산 종료하기") }
                        Text(if (active == null) "위치 기록은 시작 버튼을 누른 후 진행돼요." else "산행 기록 중 · 앱을 닫아도 위치를 기록해요.", color = Forest, fontSize = 13.sp)
                        if (permissionMessage.isNotEmpty()) Text(permissionMessage, color = MaterialTheme.colorScheme.error)
                    }
                    1 -> Placeholder("지도", "지도와 코스 탐색은 준비 중이에요.", "🗺️")
                    2 -> Placeholder("SAN Passport", "산행 배지와 정상 인증은 준비 중이에요.", "🏅")
                    3 -> Placeholder("커뮤니티", "산행 이야기를 나누는 공간은 준비 중이에요.", "🌿")
                    4 -> {
                        Text("나의 산행", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Forest)
                        if (hikes.isEmpty()) Text("아직 산행 기록이 없어요. 몽티와 첫 산행을 시작해 보세요.")
                        hikes.forEach { hike ->
                            val date = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA).format(Date(hike.startedAt))
                            InfoCard("🥾  $date", if (hike.endedAt == null) "기록 중" else "산행 종료")
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun InfoCard(title: String, detail: String) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(title, fontWeight = FontWeight.Bold); Text(detail, color = Color.Gray, fontSize = 13.sp) }
    }
}

@Composable private fun Placeholder(title: String, detail: String, symbol: String) {
    Text(title, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Forest)
    Box(Modifier.fillMaxWidth().height(220.dp).background(Color(0xFFE6EEE3), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) { Text(symbol, fontSize = 40.sp); Text(detail, color = Forest) }
    }
}
