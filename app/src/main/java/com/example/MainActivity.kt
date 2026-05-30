package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.sync.PetDecayWorker
import com.example.ui.theme.*
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    val decayWorkRequest = PeriodicWorkRequestBuilder<PetDecayWorker>(1, TimeUnit.HOURS).build()
        
    WorkManager.getInstance(this).enqueueUniquePeriodicWork(
        "PetDecayWork",
        ExistingPeriodicWorkPolicy.KEEP,
        decayWorkRequest
    )
    
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme(dynamicColor = false) {
        Scaffold(
          modifier = Modifier.fillMaxSize(),
          containerColor = BgDark
        ) { innerPadding ->
          CompanionStudioScreen(modifier = Modifier.padding(innerPadding))
        }
      }
    }
  }
}

@Composable
fun CompanionStudioScreen(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(16.dp)
  ) {
    HeaderSection()
    Spacer(modifier = Modifier.height(16.dp))
    MainBentoGrid(modifier = Modifier.weight(1f))
    Spacer(modifier = Modifier.height(16.dp))
    BottomNavigationSection()
  }
}

@Composable
fun HeaderSection() {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(brush = Brush.linearGradient(listOf(Color(0xFFC084FC), Color(0xFF4F46E5))))
          .shadow(8.dp),
        contentAlignment = Alignment.Center
      ) {
        Text("🐾", fontSize = 18.sp)
      }
      Column {
        Text("Pudding", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Slate300)
        Text("Companion Studio", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Slate500)
      }
    }
    
    Row(
      modifier = Modifier
        .clip(CircleShape)
        .background(Color.White.copy(alpha = 0.05f))
        .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
        .padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      val infiniteTransition = rememberInfiniteTransition()
      val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
          animation = tween(1000, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse
        )
      )
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(AccentGreen.copy(alpha = alpha))
      )
      Text(
        "SYNC ACTIVE",
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = Slate300,
        letterSpacing = 1.sp
      )
    }
  }
}

@Composable
fun MainBentoGrid(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Row(
      modifier = Modifier.weight(7f),
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Pet Hero Card (Col span 4) Weight 4
      PetHeroCard(modifier = Modifier.weight(4f))
      
      // Right side column (Col span 2) Weight 2
      Column(
        modifier = Modifier.weight(2f),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Level Card (Row span 4)
        LevelProgressCard(modifier = Modifier.weight(4f))
        // Stats Card (Row span 3)
        HungerStatsCard(modifier = Modifier.weight(3f))
      }
    }
    
    Row(
      modifier = Modifier.weight(5f),
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Widget Studio CTA (Col span 4) Weight 4
      WidgetStudioCard(modifier = Modifier.weight(4f))
      // Weather Sync Card (Col span 2) Weight 2
      WeatherSyncCard(modifier = Modifier.weight(2f))
    }
  }
}

@Composable
fun PetHeroCard(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .clip(RoundedCornerShape(32.dp))
      .background(CardDark)
      .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(32.dp))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {}
      )
      .padding(20.dp)
  ) {
    // Level Badge
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .clip(RoundedCornerShape(8.dp))
        .background(PurpleMain.copy(alpha = 0.2f))
        .border(1.dp, PurpleMain.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
        .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
      Text(
        "LVL 3",
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = PurpleLight,
        letterSpacing = 2.sp
      )
    }

    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      // Sprite Mock
      Box(modifier = Modifier.size(128.dp), contentAlignment = Alignment.Center) {
        // Blob shape
        Box(
          modifier = Modifier
            .size(128.dp)
            .clip(CircleShape)
            .background(brush = Brush.verticalGradient(listOf(GhostBlobTop, GhostBlobBottom)))
        ) {
          // Eyes
          Row(
            modifier = Modifier
              .align(Alignment.CenterStart)
              .offset(x = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(40.dp)
          ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(Slate900))
            Box(Modifier.size(12.dp).clip(CircleShape).background(Slate900))
          }
          // Blush
          Row(
            modifier = Modifier
              .align(Alignment.CenterStart)
              .offset(x = 24.dp, y = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(48.dp)
          ) {
            Box(Modifier.size(16.dp, 8.dp).clip(CircleShape).background(AccentPink.copy(alpha = 0.4f)))
            Box(Modifier.size(16.dp, 8.dp).clip(CircleShape).background(AccentPink.copy(alpha = 0.4f)))
          }
        }
        
        // Zzz
        val infiniteTransition = rememberInfiniteTransition()
        val yOffset by infiniteTransition.animateFloat(
          initialValue = 0f,
          targetValue = -10f,
          animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
          )
        )
        Column(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 16.dp, y = yOffset.dp),
          horizontalAlignment = Alignment.End
        ) {
          Text("Z", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF818CF8), fontStyle = FontStyle.Italic)
          Text("z", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF818CF8).copy(alpha = 0.7f), fontStyle = FontStyle.Italic, modifier = Modifier.padding(start = 8.dp))
        }
      }
      
      Spacer(modifier = Modifier.height(16.dp))
      
      Text("Pudding", fontSize = 24.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, color = Slate300)
      Text("DREAMY STATE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate400, letterSpacing = 2.sp, modifier = Modifier.padding(top = 4.dp))
    }
  }
}

@Composable
fun LevelProgressCard(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .clip(RoundedCornerShape(28.dp))
      .background(CardDark)
      .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(28.dp))
      .padding(16.dp),
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    Text("XP PROGRESS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Slate500, letterSpacing = 1.sp)
    
    Column {
      Row(verticalAlignment = Alignment.Bottom) {
        Text("75", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = PurpleLight)
        Text("%", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PurpleLight.copy(alpha = 0.5f), modifier = Modifier.padding(bottom = 2.dp))
      }
      Spacer(modifier = Modifier.height(8.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(CircleShape)
          .background(Slate800)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(0.75f)
            .fillMaxHeight()
            .clip(CircleShape)
            .background(Color(0xFFC084FC))
        )
      }
    }
    
    Text("150 XP to Level 4", fontSize = 9.sp, color = Slate400, fontStyle = FontStyle.Italic)
  }
}

@Composable
fun HungerStatsCard(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .clip(RoundedCornerShape(28.dp))
      .background(CardDark)
      .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(28.dp))
      .padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Text("🍕", fontSize = 20.sp)
    Spacer(modifier = Modifier.height(4.dp))
    Text("Hungry", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate300)
    Spacer(modifier = Modifier.height(2.dp))
    Text("32%", fontSize = 10.sp, fontWeight = FontWeight.Black, color = AccentOrange)
  }
}

@Composable
fun WeatherSyncCard(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .clip(RoundedCornerShape(28.dp))
      .background(brush = Brush.linearGradient(listOf(Color(0xFF312E81).copy(alpha = 0.4f), Color(0xFF1E3A8A).copy(alpha = 0.2f))))
      .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(28.dp))
      .padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Text("☁️", fontSize = 18.sp)
    Spacer(modifier = Modifier.height(4.dp))
    Text("18°C", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Slate300, textAlign = TextAlign.Center)
    Spacer(modifier = Modifier.height(2.dp))
    Text("CLOUDY", fontSize = 8.sp, color = Slate300.copy(alpha = 0.6f), letterSpacing = 1.sp, textAlign = TextAlign.Center)
  }
}

@Composable
fun WidgetStudioCard(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .clip(RoundedCornerShape(32.dp))
      .background(PurpleLight)
      .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(32.dp))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {}
      )
      .padding(24.dp),
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(Slate900.copy(alpha = 0.1f)),
        contentAlignment = Alignment.Center
      ) {
        Text("🎨", fontSize = 16.sp)
      }
      Column(horizontalAlignment = Alignment.End) {
        Text("WIDGET STUDIO", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Slate900, letterSpacing = 1.5.sp)
        Text("Build your home screen", fontSize = 9.sp, fontStyle = FontStyle.Italic, color = Slate700)
      }
    }
    
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Box(
        modifier = Modifier
          .weight(1f)
          .aspectRatio(1f)
          .clip(RoundedCornerShape(8.dp))
          .background(Slate900.copy(alpha = 0.05f))
          .border(1.dp, Slate900.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Box(modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).background(Slate900.copy(alpha = 0.2f)))
          Spacer(modifier = Modifier.height(4.dp))
          Text("2×2", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Slate900.copy(alpha = 0.6f))
        }
      }
      
      Box(
        modifier = Modifier
          .weight(1f)
          .aspectRatio(1f)
          .clip(RoundedCornerShape(8.dp))
          .background(Slate900.copy(alpha = 0.05f))
          .border(1.dp, Slate900.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Box(modifier = Modifier.size(24.dp, 12.dp).clip(RoundedCornerShape(4.dp)).background(Slate900.copy(alpha = 0.2f)))
          Spacer(modifier = Modifier.height(4.dp))
          Text("4×2", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Slate900.copy(alpha = 0.6f))
        }
      }
      
      Box(
        modifier = Modifier
          .weight(1f)
          .aspectRatio(1f)
          .clip(RoundedCornerShape(8.dp))
          .background(Slate900)
          .shadow(4.dp),
        contentAlignment = Alignment.Center
      ) {
        Text("+", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
      }
    }
  }
}

@Composable
fun BottomNavigationSection() {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(64.dp)
      .clip(RoundedCornerShape(24.dp))
      .background(CardDark)
      .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp))
      .padding(8.dp),
    horizontalArrangement = Arrangement.SpaceAround,
    verticalAlignment = Alignment.CenterVertically
  ) {
    BottomNavItem(icon = "🏠", isSelected = true)
    BottomNavItem(icon = "🎨", isSelected = false)
    BottomNavItem(icon = "🛍️", isSelected = false)
    BottomNavItem(icon = "⚙️", isSelected = false)
  }
}

@Composable
fun BottomNavItem(icon: String, isSelected: Boolean) {
  val bgColor = if (isSelected) PurpleMain.copy(alpha = 0.2f) else Color.Transparent
  Box(
    modifier = Modifier
      .size(48.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(bgColor)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {}
      ),
    contentAlignment = Alignment.Center
  ) {
    Text(icon, fontSize = 20.sp)
  }
}

