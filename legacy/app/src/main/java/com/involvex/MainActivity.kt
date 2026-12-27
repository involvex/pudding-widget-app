package com.involvex

import android.content.Context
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.involvex.data.sync.PetDecayWorker
import com.involvex.ui.theme.*
import com.involvex.widget.engine.WidgetStateKeys
import com.involvex.widget.templates.PetCompanionWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            val decayWorkRequest = PeriodicWorkRequestBuilder<PetDecayWorker>(1, TimeUnit.HOURS).build()
                
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "PetDecayWork",
                ExistingPeriodicWorkPolicy.KEEP,
                decayWorkRequest
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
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

// Global update helper to sync configurations to all home screen widget instances instantly
fun updateAllActiveWidgetsState(
    context: Context,
    petType: String,
    theme: String,
    sleepEnabled: Boolean,
    sleepStart: Int,
    sleepEnd: Int,
    level: Int,
    xp: Int,
    hunger: Int,
    accessory: String,
    petState: String? = null,
    eventKind: String? = null,
    eventActiveUntil: Long? = null,
    eventPayload: String? = null,
) {
    CoroutineScope(Dispatchers.IO).launch {
        try {
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(PetCompanionWidget::class.java)
            for (glanceId in glanceIds) {
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[WidgetStateKeys.PET_TYPE] = petType
                    prefs[WidgetStateKeys.WIDGET_THEME] = theme
                    prefs[WidgetStateKeys.SLEEP_MODE_CUSTOM_ENABLED] = sleepEnabled
                    prefs[WidgetStateKeys.SLEEP_START_HOUR] = sleepStart
                    prefs[WidgetStateKeys.SLEEP_END_HOUR] = sleepEnd
                    prefs[WidgetStateKeys.PET_LEVEL] = level
                    prefs[WidgetStateKeys.PET_XP] = xp
                    prefs[WidgetStateKeys.PET_HUNGER] = hunger
                    prefs[WidgetStateKeys.PET_ACCESSORY] = accessory
                    petState?.let { prefs[WidgetStateKeys.PET_STATE] = it }
                    eventKind?.let { prefs[WidgetStateKeys.EVENT_KIND] = it }
                    eventActiveUntil?.let { prefs[WidgetStateKeys.EVENT_ACTIVE_UNTIL] = it }
                    eventPayload?.let { prefs[WidgetStateKeys.EVENT_PAYLOAD] = it }
                }
            }
            PetCompanionWidget().updateAll(context)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

@Composable
fun CompanionStudioScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf("Home") }
    
    // Core states
    var petType by remember { mutableStateOf("PUDDING") }
    var widgetTheme by remember { mutableStateOf("DARK") }
    var sleepModeEnabled by remember { mutableStateOf(true) }
    var sleepStartHour by remember { mutableStateOf(23) } // 11 PM
    var sleepEndHour by remember { mutableStateOf(6) }    // 6 AM
    
    // Custom pet stats
    var petLevel by remember { mutableStateOf(3) }
    var petXP by remember { mutableStateOf(210) }
    var petHunger by remember { mutableStateOf(32) }
    var activePetAccessory by remember { mutableStateOf("None") }
    var petState by remember { mutableStateOf(com.involvex.pet.domain.PetState.IDLE) }

    // Event banner state
    var eventKind by remember { mutableStateOf<String?>(null) }
    var eventPayload by remember { mutableStateOf<String?>(null) }
    var eventActiveUntil by remember { mutableStateOf(0L) }

    // Sync helper
    val syncState = {
        updateAllActiveWidgetsState(
            context = context,
            petType = petType,
            theme = widgetTheme,
            sleepEnabled = sleepModeEnabled,
            sleepStart = sleepStartHour,
            sleepEnd = sleepEndHour,
            level = petLevel,
            xp = petXP,
            hunger = petHunger,
            accessory = activePetAccessory
        )
    }

    // Load state from Glance widget preferences on startup
    LaunchedEffect(Unit) {
        try {
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(PetCompanionWidget::class.java)
            val firstId = glanceIds.firstOrNull()
            if (firstId != null) {
                val prefs = androidx.glance.appwidget.state.getAppWidgetState(
                    context,
                    androidx.glance.state.PreferencesGlanceStateDefinition,
                    firstId
                )
                prefs[WidgetStateKeys.PET_TYPE]?.let { petType = it }
                prefs[WidgetStateKeys.WIDGET_THEME]?.let { widgetTheme = it }
                prefs[WidgetStateKeys.SLEEP_MODE_CUSTOM_ENABLED]?.let { sleepModeEnabled = it }
                prefs[WidgetStateKeys.SLEEP_START_HOUR]?.let { sleepStartHour = it }
                prefs[WidgetStateKeys.SLEEP_END_HOUR]?.let { sleepEndHour = it }
                prefs[WidgetStateKeys.PET_LEVEL]?.let { petLevel = it }
                prefs[WidgetStateKeys.PET_XP]?.let { petXP = it }
                prefs[WidgetStateKeys.PET_HUNGER]?.let { petHunger = it }
                prefs[WidgetStateKeys.PET_ACCESSORY]?.let { activePetAccessory = it }
                prefs[WidgetStateKeys.PET_STATE]?.let {
                    petState = try {
                        com.involvex.pet.domain.PetState.valueOf(it)
                    } catch (e: Exception) {
                        com.involvex.pet.domain.PetState.IDLE
                    }
                }
                prefs[WidgetStateKeys.EVENT_KIND]?.let { eventKind = it }
                prefs[WidgetStateKeys.EVENT_PAYLOAD]?.let { eventPayload = it }
                prefs[WidgetStateKeys.EVENT_ACTIVE_UNTIL]?.let { eventActiveUntil = it }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Trigger sync once initially and during settings changes
    LaunchedEffect(petType, widgetTheme, sleepModeEnabled, sleepStartHour, sleepEndHour, petLevel, petXP, petHunger, activePetAccessory) {
        syncState()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        HeaderSection()
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Box(modifier = Modifier.weight(1f)) {
            when (currentTab) {
                "Home" -> {
                    MainBentoGrid(
                        petType = petType,
                        petLevel = petLevel,
                        petXP = petXP,
                        petHunger = petHunger,
                        accessory = activePetAccessory,
                        petState = petState,
                        eventKind = eventKind,
                        eventActiveUntil = eventActiveUntil,
                        eventPayload = eventPayload,
                        onFeed = {
                            if (petHunger > 5) petHunger -= 8 else petHunger = 0
                            petXP += 10
                            while (petXP >= petLevel * 100) {
                                petXP -= petLevel * 100
                                petLevel += 1
                            }
                            petState = com.involvex.pet.domain.PetStateMachine.nextState(
                                petState, com.involvex.pet.domain.PetTrigger.FEED, 0
                            )
                            syncState()
                        },
                        onPlay = {
                            petXP += 5
                            while (petXP >= petLevel * 100) {
                                petXP -= petLevel * 100
                                petLevel += 1
                            }
                            petState = com.involvex.pet.domain.PetStateMachine.nextState(
                                petState, com.involvex.pet.domain.PetTrigger.PET, 0
                            )
                            syncState()
                        },
                        onTrick = {
                            petXP += 25
                            while (petXP >= petLevel * 100) {
                                petXP -= petLevel * 100
                                petLevel += 1
                            }
                            petState = com.involvex.pet.domain.PetStateMachine.nextState(
                                petState, com.involvex.pet.domain.PetTrigger.PET, 0
                            )
                            syncState()
                        },
                        onClean = {
                            petXP += 3
                            if (petState == com.involvex.pet.domain.PetState.SICK) {
                                petState = com.involvex.pet.domain.PetState.IDLE
                            }
                            syncState()
                        },
                        onWake = {
                            petXP += 1
                            if (petState == com.involvex.pet.domain.PetState.SLEEPING) {
                                petState = com.involvex.pet.domain.PetState.IDLE
                            }
                            syncState()
                        },
                        onNavigateToStudio = { currentTab = "Studio" }
                    )
                }
                "Studio" -> {
                    WidgetStudioConfigurator(
                        petType = petType,
                        theme = widgetTheme,
                        sleepEnabled = sleepModeEnabled,
                        sleepStart = sleepStartHour,
                        sleepEnd = sleepEndHour,
                        onPetChange = { petType = it; syncState() },
                        onThemeChange = { widgetTheme = it; syncState() },
                        onSleepToggle = { sleepModeEnabled = it; syncState() },
                        onSleepStartChange = { sleepStartHour = it; syncState() },
                        onSleepEndChange = { sleepEndHour = it; syncState() }
                    )
                }
                "Shop" -> {
                    CosmeticShopTab(
                        activeAccessory = activePetAccessory,
                        onEquip = { activePetAccessory = it }
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        BottomNavigationSection(
            currentTab = currentTab,
            onTabSelected = { currentTab = it }
        )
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
                Text("🍮", fontSize = 18.sp)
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
                .border(2.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "alpha"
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
fun MainBentoGrid(
    petType: String,
    petLevel: Int,
    petXP: Int,
    petHunger: Int,
    accessory: String,
    petState: com.involvex.pet.domain.PetState,
    eventKind: String?,
    eventActiveUntil: Long,
    eventPayload: String?,
    onFeed: () -> Unit,
    onPlay: () -> Unit,
    onTrick: () -> Unit,
    onClean: () -> Unit,
    onWake: () -> Unit,
    onNavigateToStudio: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.weight(7f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pet Hero Card (Col span 4) Weight 4
            PetHeroCard(
                petType = petType,
                petLevel = petLevel,
                accessory = accessory,
                petState = petState,
                eventKind = eventKind,
                eventActiveUntil = eventActiveUntil,
                eventPayload = eventPayload,
                onFeed = onFeed,
                onPlay = onPlay,
                onTrick = onTrick,
                onClean = onClean,
                onWake = onWake,
                modifier = Modifier.weight(4f)
            )

            // Right side column (Col span 2) Weight 2
            Column(
                modifier = Modifier.weight(2f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Level Card
                LevelProgressCard(petLevel = petLevel, xp = petXP, modifier = Modifier.weight(4f))
                // Stats Card
                HungerStatsCard(hunger = petHunger, modifier = Modifier.weight(3f))
            }
        }

        Row(
            modifier = Modifier.weight(5f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Widget Studio CTA (Col span 4) Weight 4
            WidgetStudioCard(onNavigate = onNavigateToStudio, modifier = Modifier.weight(4f))
            // Weather Sync Card (Col span 2) Weight 2
            WeatherSyncCard(modifier = Modifier.weight(2f))
        }
    }
}

data class FlyingParticle(
    val id: Long,
    val text: String,
    val xOffset: Float,
    val startY: Float
)

@Composable
fun FlyingParticleView(particle: FlyingParticle) {
    val animY = remember { Animatable(0f) }
    val animAlpha = remember { Animatable(1f) }
    
    LaunchedEffect(Unit) {
        kotlinx.coroutines.joinAll(
            launch { animY.animateTo(-120f, tween(1100, easing = EaseOutQuad)) },
            launch { animAlpha.animateTo(0f, tween(1100, easing = EaseOutQuad)) }
        )
    }
    
    Text(
        text = particle.text,
        fontSize = 24.sp,
        modifier = Modifier
            .offset(x = particle.xOffset.dp, y = animY.value.dp)
            .alpha(animAlpha.value)
    )
}

@Composable
fun PetHeroCard(
    petType: String,
    petLevel: Int,
    accessory: String,
    petState: com.involvex.pet.domain.PetState,
    eventKind: String?,
    eventActiveUntil: Long,
    eventPayload: String?,
    onFeed: () -> Unit,
    onPlay: () -> Unit,
    onTrick: () -> Unit,
    onClean: () -> Unit,
    onWake: () -> Unit,
    modifier: Modifier = Modifier
) {
    val petEmoji = when (petType) {
        "PUDDING" -> "👻"
        "COCO" -> "🐶"
        "MIMI" -> "🐱"
        "BYTE" -> "🤖"
        else -> "👻"
    }

    val petNameText = when (petType) {
        "PUDDING" -> "Pudding"
        "COCO" -> "Biscuit"
        "MIMI" -> "Momo"
        "BYTE" -> "Byte"
        else -> "Pudding"
    }

    val petStatusText = when (petState) {
        com.involvex.pet.domain.PetState.IDLE -> "DREAMY STATE"
        com.involvex.pet.domain.PetState.HAPPY -> "FEELING HAPPY"
        com.involvex.pet.domain.PetState.HUNGRY -> "FEELING PECKISH"
        com.involvex.pet.domain.PetState.SLEEPING -> "SLEEPING TIGHT"
        com.involvex.pet.domain.PetState.BORED -> "A LITTLE BORED"
        com.involvex.pet.domain.PetState.SICK -> "FEELING UNDER THE WEATHER"
        com.involvex.pet.domain.PetState.WORRIED -> "LOOKING WORRIED"
    }

    // Event banner timing — uses wall clock to keep the in-app view in sync with widget
    val now = remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(500)
            now.value = System.currentTimeMillis()
        }
    }
    val showBanner = eventKind != null &&
        eventKind.isNotEmpty() &&
        eventKind != "NOTHING" &&
        eventActiveUntil > 0L &&
        now.value <= eventActiveUntil + 50L
    val bannerText = if (showBanner) com.involvex.widget.engine.PetAnimator.bannerMessage(eventKind, eventPayload) else ""

    // Reaction Animators
    var reactionCount by remember { mutableStateOf(0) }
    var reactionType by remember { mutableStateOf("none") }
    
    val rxOffset = remember { Animatable(0f) }
    val rxRotation = remember { Animatable(0f) }
    val rxScale = remember { Animatable(1f) }
    
    var particles by remember { mutableStateOf(emptyList<FlyingParticle>()) }
    val random = remember { java.util.Random() }

    LaunchedEffect(reactionCount) {
        if (reactionCount > 0) {
            val textSymbols = when (reactionType) {
                "feed" -> listOf("🍕", "🍩", "✨", "😋", "🧁", "🍪", "🥞")
                "trick" -> listOf("🌟", "✨", "💫", "🎉", "🥳", "⭐", "🌠")
                "clean" -> listOf("🛁", "✨", "🫧", "💧", "🧼", "🪞", "🌸")
                "wake" -> listOf("☀️", "🌅", "🌞", "🌻", "✨", "🥱", "☕")
                else -> listOf("💖", "❤️", "💘", "🐾", "✨", "🥰", "😸")
            }
            val newParticles = List(5) { i ->
                FlyingParticle(
                    id = System.nanoTime() + i,
                    text = textSymbols[random.nextInt(textSymbols.size)],
                    xOffset = -60f + random.nextFloat() * 120f,
                    startY = 0f
                )
            }
            particles = particles + newParticles
            
            // Physical reaction bounce/shake behavior
            if (reactionType == "feed") {
                rxScale.animateTo(0.8f, spring(dampingRatio = Spring.DampingRatioHighBouncy))
                kotlinx.coroutines.joinAll(
                    launch { rxOffset.animateTo(-30f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium)) },
                    launch { rxScale.animateTo(1.25f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                )
                kotlinx.coroutines.joinAll(
                    launch { rxOffset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) },
                    launch { rxScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy)) }
                )
            } else if (reactionType == "play") {
                rxRotation.animateTo(20f, tween(100, easing = LinearEasing))
                rxRotation.animateTo(-20f, tween(100, easing = LinearEasing))
                rxRotation.animateTo(15f, tween(80, easing = LinearEasing))
                rxRotation.animateTo(-15f, tween(80, easing = LinearEasing))
                rxRotation.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            } else if (reactionType == "trick") {
                rxRotation.animateTo(360f, tween(600, easing = EaseInOutCubic))
                rxScale.animateTo(1.3f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                rxScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy))
            } else if (reactionType == "clean") {
                rxScale.animateTo(0.9f, tween(80, easing = LinearEasing))
                rxScale.animateTo(1.05f, tween(120, easing = LinearEasing))
                rxScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            } else if (reactionType == "wake") {
                rxScale.animateTo(0.95f, tween(120, easing = LinearEasing))
                rxScale.animateTo(1.15f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                rxScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            
            kotlinx.coroutines.delay(1200)
            particles = particles.filter { it !in newParticles }
        }
    }

    // 1. Idle Bobbing Loop (vertical float)
    val infiniteTransition = rememberInfiniteTransition(label = "pet_idle_anim")
    val bobTranslate by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )

    // 2. Idle Side-to-Side tilting (gentle tilt)
    val tiltRotation by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    // 3. Idle breathing pulsing (scale)
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(32.dp))
            .background(CardDark)
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(32.dp))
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
                "LVL $petLevel",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = PurpleLight,
                letterSpacing = 2.sp
            )
        }

        // Event banner (top-start) — replaces the level badge when active
        if (showBanner) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AccentPink.copy(alpha = 0.2f))
                    .border(1.dp, AccentPink.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    bannerText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentPink,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Sprite Mock
            Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                // Blob shape backdrop
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(brush = Brush.verticalGradient(listOf(GhostBlobTop, GhostBlobBottom)))
                        .scale(breathScale)
                )
                
                // Pet Emoji rendering with idle bob and tilt, blended with the physical reaction scale/offset/rotation
                Box(
                    modifier = Modifier
                        .offset(y = (bobTranslate + rxOffset.value).dp)
                        .scale(breathScale * rxScale.value)
                        .rotate(tiltRotation + rxRotation.value),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = petEmoji,
                        fontSize = 54.sp
                    )
                }

                if (accessory != "None") {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-4).dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(AccentPink)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            accessory.uppercase(),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                
                // Floating indicators/sparkles
                val starOffset by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = -8f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = EaseInOut),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "y"
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 10.dp, y = starOffset.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text("✨", fontSize = 14.sp)
                }

                // Render active interactive flying particles over the pet box!
                particles.forEach { particle ->
                    key(particle.id) {
                        FlyingParticleView(particle)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            
            Text(petNameText, fontSize = 22.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, color = Slate300)
            Text(petStatusText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate400, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 2.dp))

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(PurpleMain.copy(alpha = 0.25f))
                        .border(1.dp, PurpleMain.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable {
                            reactionType = "feed"
                            reactionCount++
                            onFeed()
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("🍕 FEED (+10)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PurpleLight)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF00B4D8).copy(alpha = 0.2f))
                        .border(1.dp, Color(0xFF00B4D8).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable {
                            reactionType = "play"
                            reactionCount++
                            onPlay()
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("🎾 PET (+5)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Secondary action row: Trick always; Clean when SICK; Wake when SLEEPING
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFD166).copy(alpha = 0.2f))
                        .border(1.dp, Color(0xFFFFD166).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable {
                            reactionType = "trick"
                            reactionCount++
                            onTrick()
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("🌟 TRICK (+25)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD166))
                }

                if (petState == com.involvex.pet.domain.PetState.SICK) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF06D6A0).copy(alpha = 0.2f))
                            .border(1.dp, Color(0xFF06D6A0).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable {
                                reactionType = "clean"
                                reactionCount++
                                onClean()
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("🛁 CLEAN (+3)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF06D6A0))
                    }
                }

                if (petState == com.involvex.pet.domain.PetState.SLEEPING) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFB4A2).copy(alpha = 0.2f))
                            .border(1.dp, Color(0xFFFFB4A2).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable {
                                reactionType = "wake"
                                reactionCount++
                                onWake()
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("☀️ WAKE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFB4A2))
                    }
                }
            }
        }
    }
}

@Composable
fun LevelProgressCard(petLevel: Int, xp: Int, modifier: Modifier = Modifier) {
    val maxXP = petLevel * 100
    val progressPct = (xp.toFloat() / maxXP.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .background(CardDark)
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(28.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text("XP PROGRESS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Slate500, letterSpacing = 1.sp)
        
        Column {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${(progressPct * 100).toInt()}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = PurpleLight)
                Text("%", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PurpleLight.copy(alpha = 0.5f), modifier = Modifier.padding(bottom = 2.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Slate800)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressPct)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Color(0xFFC084FC))
                )
            }
        }
        
        Text("${maxXP - xp} XP to Level ${petLevel + 1}", fontSize = 9.sp, color = Slate400, fontStyle = FontStyle.Italic)
    }
}

@Composable
fun HungerStatsCard(hunger: Int, modifier: Modifier = Modifier) {
    val statusText = when {
        hunger < 25 -> "Stuffed"
        hunger < 55 -> "Content"
        hunger < 75 -> "Hungry"
        else -> "Starving!"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .background(CardDark)
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(28.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🍕", fontSize = 20.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(statusText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate300)
        Spacer(modifier = Modifier.height(2.dp))
        Text("$hunger%", fontSize = 11.sp, fontWeight = FontWeight.Black, color = if (hunger > 60) AccentOrange else AccentGreen)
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
            .padding(14.dp),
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
fun WidgetStudioCard(onNavigate: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(32.dp))
            .background(PurpleLight)
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(32.dp))
            .clickable { onNavigate() }
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Slate900.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text("🎨", fontSize = 16.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("WIDGET CONFIG", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Slate900, letterSpacing = 1.2.sp)
                Text("Themes & Sleep Setup", fontSize = 8.sp, fontStyle = FontStyle.Italic, color = Slate700)
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Slate900.copy(alpha = 0.05f))
                    .border(1.dp, Slate900.copy(alpha = 0.1f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("Themes", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Slate900.copy(alpha = 0.6f))
            }
            
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Slate900.copy(alpha = 0.05f))
                    .border(1.dp, Slate900.copy(alpha = 0.1f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("Sleep Window", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Slate900.copy(alpha = 0.6f))
            }
            
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Slate900),
                contentAlignment = Alignment.Center
            ) {
                Text("go", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
        }
    }
}

data class WidgetSetupPreset(
    val name: String,
    val description: String,
    val emoji: String,
    val pet: String,
    val theme: String,
    val sleepEnabled: Boolean,
    val sleepStart: Int,
    val sleepEnd: Int,
    val accentColor: Color,
    val petEmoji: String
)

// Interactive Configurator with Live Widget Preview, customizable starts/ends, and companion picking
@Composable
fun WidgetStudioConfigurator(
    petType: String,
    theme: String,
    sleepEnabled: Boolean,
    sleepStart: Int,
    sleepEnd: Int,
    onPetChange: (String) -> Unit,
    onThemeChange: (String) -> Unit,
    onSleepToggle: (Boolean) -> Unit,
    onSleepStartChange: (Int) -> Unit,
    onSleepEndChange: (Int) -> Unit
) {
    val scrollState = rememberScrollState()
    
    // Check if live preview is currently sleeping. Sleep crossing midnight or not:
    val isCurrentlySleeping = sleepEnabled && (if (sleepStart <= sleepEnd) {
        val hour = 23 // mock active late hour to preview easily
        hour in sleepStart until sleepEnd
    } else {
        val hour = 23
        hour >= sleepStart || hour < sleepEnd
    })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Live Interactive Widget Preview Section
        Text(
            "LIVE HOME SCREEN WIDGET PREVIEW",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate500,
            letterSpacing = 1.2.sp
        )

        val widgetBg = if (isCurrentlySleeping) {
            Color(0xFF08080E) // Sleep Mode dimmed bg
        } else {
            when (theme) {
                "AMOLED" -> Color(0xFF000000)
                "FROSTED" -> Color(0xFF232338) // Translucent deep frosted indigo appearance
                "LIGHT" -> Color(0xFFFFFFFF)
                else -> Color(0xFF161626) // Classic Dark
            }
        }

        val widgetText = when (theme) {
            "LIGHT" -> if (isCurrentlySleeping) Color(0xFF8E9AAA) else Color(0xFF1E293B)
            else -> if (isCurrentlySleeping) Color(0xFF6B7280) else Color(0xFFE2E8F0)
        }

        val petEmoji = when (petType) {
            "PUDDING" -> if (isCurrentlySleeping) "🪨" else "👻"
            "COCO" -> if (isCurrentlySleeping) "💤" else "🐶"
            "MIMI" -> if (isCurrentlySleeping) "🐾" else "🐱"
            "BYTE" -> if (isCurrentlySleeping) "🔌" else "🤖"
            else -> "👻"
        }

        val previewAccent = when (theme) {
            "AMOLED" -> Color(0xFFA855F7)
            "LIGHT" -> Color(0xFF4F46E5)
            "FROSTED" -> Color(0xFFD8B4FE)
            else -> Color(0xFF6C63FF)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(widgetBg)
                .border(
                    width = if (theme == "FROSTED") 2.dp else 1.dp,
                    color = if (theme == "FROSTED") Color.White.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(16.dp)
        ) {
            if (isCurrentlySleeping) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("💤 QUIET SLEEP MODE ACTIVE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = widgetText.copy(alpha = 0.5f), letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("11:34 PM", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = previewAccent)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(petEmoji, fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("zzz", fontSize = 11.sp, color = previewAccent, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("$petType LIVE", fontSize = 10.sp, fontWeight = FontWeight.Black, color = widgetText.copy(alpha = 0.5f))
                    Text("😌 Lvl 3", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = widgetText.copy(alpha = 0.7f))
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(petEmoji, fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(petType, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = widgetText)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(previewAccent)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Feed", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF00B4D8))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Play", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // Quick Setup Presets Section
        Text(
            "QUICK SETUP PRESETS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate500,
            letterSpacing = 1.2.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val presets = listOf(
                WidgetSetupPreset(
                    name = "Midnight Scholar",
                    description = "Built for nocturnal developers & night owls.",
                    emoji = "🪐",
                    pet = "BYTE",
                    theme = "AMOLED",
                    sleepEnabled = true,
                    sleepStart = 2,
                    sleepEnd = 9,
                    accentColor = Color(0xFFA855F7),
                    petEmoji = "🤖"
                ),
                WidgetSetupPreset(
                    name = "Early Dawn Patrol",
                    description = "Rise early and tackle sunrise routines.",
                    emoji = "🌅",
                    pet = "COCO",
                    theme = "LIGHT",
                    sleepEnabled = true,
                    sleepStart = 21,
                    sleepEnd = 5,
                    accentColor = Color(0xFF4F46E5),
                    petEmoji = "🐶"
                ),
                WidgetSetupPreset(
                    name = "Cozy Deep Space",
                    description = "Dreamy frosted aesthetics & calm ghost.",
                    emoji = "🔮",
                    pet = "PUDDING",
                    theme = "FROSTED",
                    sleepEnabled = true,
                    sleepStart = 23,
                    sleepEnd = 7,
                    accentColor = Color(0xFFD8B4FE),
                    petEmoji = "👻"
                ),
                WidgetSetupPreset(
                    name = "Standard Cozy Cat",
                    description = "Balanced daylight kitty schedule.",
                    emoji = "🐾",
                    pet = "MIMI",
                    theme = "DARK",
                    sleepEnabled = true,
                    sleepStart = 23,
                    sleepEnd = 6,
                    accentColor = Color(0xFF00E5FF),
                    petEmoji = "🐱"
                )
            )

            presets.forEach { preset ->
                val isActive = petType == preset.pet &&
                        theme == preset.theme &&
                        sleepEnabled == preset.sleepEnabled &&
                        sleepStart == preset.sleepStart &&
                        sleepEnd == preset.sleepEnd

                Column(
                    modifier = Modifier
                        .width(220.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isActive) preset.accentColor.copy(alpha = 0.12f) else CardDark)
                        .border(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) preset.accentColor else Color.White.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable {
                            onPetChange(preset.pet)
                            onThemeChange(preset.theme)
                            onSleepToggle(preset.sleepEnabled)
                            onSleepStartChange(preset.sleepStart)
                            onSleepEndChange(preset.sleepEnd)
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(preset.emoji, fontSize = 16.sp)
                            Text(
                                text = preset.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) preset.accentColor else Color.White
                            )
                        }
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(preset.accentColor.copy(alpha = 0.2f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = preset.accentColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = preset.description,
                        fontSize = 11.sp,
                        color = Slate400,
                        lineHeight = 14.sp,
                        minLines = 2,
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Small chips describing setup attributes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Companion pet chip
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text("${preset.petEmoji} ${preset.pet.lowercase().replaceFirstChar { it.titlecase() }}", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Slate300)
                        }

                        // Theme chip
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(preset.theme, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Slate300)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Time Window chip
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(preset.accentColor.copy(alpha = 0.08f))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        val startStr = if (preset.sleepStart == 0) "Midnight" else if (preset.sleepStart > 12) "${preset.sleepStart - 12} PM" else "${preset.sleepStart}:00"
                        val endStr = if (preset.sleepEnd == 0) "Midnight" else if (preset.sleepEnd > 12) "${preset.sleepEnd - 12} PM" else "${preset.sleepEnd}:00"
                        Text("💤 Sleep: $startStr - $endStr", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = preset.accentColor)
                    }
                }
            }
        }

        // 2. Pet selection carousel
        Text(
            "SELECT COMPANION PET",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate500,
            letterSpacing = 1.2.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val pets = listOf("PUDDING" to "👻", "COCO" to "🐶", "MIMI" to "🐱", "BYTE" to "🤖")
            pets.forEach { (id, emoji) ->
                val isSelected = petType == id
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) PurpleMain.copy(alpha = 0.25f) else CardDark)
                        .border(
                            1.dp,
                            if (isSelected) PurpleMain else Color.White.copy(alpha = 0.05f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { onPetChange(id) }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(emoji, fontSize = 28.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = id.lowercase().replaceFirstChar { it.titlecase() },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) PurpleLight else Slate400
                    )
                }
            }
        }

        // 3. Theme selection grid
        Text(
            "SELECT WIDGET THEME",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate500,
            letterSpacing = 1.2.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val themes = listOf(
                "DARK" to "Midnight",
                "AMOLED" to "Pure Black",
                "FROSTED" to "Frosted",
                "LIGHT" to "Daylight"
            )
            themes.forEach { (id, label) ->
                val isSelected = theme == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) PurpleMain.copy(alpha = 0.25f) else CardDark)
                        .border(
                            1.dp,
                            if (isSelected) PurpleMain else Color.White.copy(alpha = 0.05f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onThemeChange(id) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) PurpleLight else Slate300
                    )
                }
            }
        }

        // 4. Sleep Window Controls Selection
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardDark)
                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Sleep Mode (Auto-Dim)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Slate300)
                    Text("Dim background & only show clock", fontSize = 11.sp, color = Slate500)
                }
                Switch(
                    checked = sleepEnabled,
                    onCheckedChange = { onSleepToggle(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PurpleLight,
                        checkedTrackColor = PurpleMain
                    )
                )
            }

            if (sleepEnabled) {
                Spacer(modifier = Modifier.height(16.dp))
                
                // Sleep Start hour
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Start Sleep Hour", fontSize = 12.sp, color = Slate400)
                    Text("${if (sleepStart == 0) "Midnight" else "$sleepStart:00"}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PurpleLight)
                }
                Slider(
                    value = sleepStart.toFloat(),
                    onValueChange = { onSleepStartChange(it.toInt()) },
                    valueRange = 0f..23f,
                    colors = SliderDefaults.colors(
                        thumbColor = PurpleLight,
                        activeTrackColor = PurpleMain
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Sleep End hour
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Wake Up Hour", fontSize = 12.sp, color = Slate400)
                    Text("${if (sleepEnd == 0) "Midnight" else "$sleepEnd:00"}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF))
                }
                Slider(
                    value = sleepEnd.toFloat(),
                    onValueChange = { onSleepEndChange(it.toInt()) },
                    valueRange = 0f..23f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF00E5FF),
                        activeTrackColor = Color(0xFF00B4D8)
                    )
                )
            }
        }
    }
}

// Cosmetic accessor shop tab
@Composable
fun CosmeticShopTab(
    activeAccessory: String,
    onEquip: (String) -> Unit
) {
    val items = listOf(
        Triple("Bowtie", "👔 Smart bowtie collar.", "FREE"),
        Triple("Party Hat", "🎉 Celebration colorful hat.", "FREE"),
        Triple("Pixel Specs", "🕶️ Retro geek level shades.", "FREE"),
        Triple("Crown", "👑 Royal status decoration.", "FREE")
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "COMPANION ACCESSORIES (PHASE 1)",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate500,
            letterSpacing = 1.2.sp
        )

        items.forEach { (name, description, status) ->
            val isEquipped = activeAccessory == name
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark)
                    .border(
                        1.dp,
                        if (isEquipped) PurpleMain else Color.White.copy(alpha = 0.05f),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Slate300)
                    Text(description, fontSize = 11.sp, color = Slate500, modifier = Modifier.padding(top = 2.dp))
                }
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isEquipped) AccentGreen.copy(alpha = 0.2f) else PurpleMain.copy(alpha = 0.15f))
                        .border(
                            1.dp,
                            if (isEquipped) AccentGreen else PurpleMain,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onEquip(if (isEquipped) "None" else name) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isEquipped) "EQUIPPED" else "EQUIP",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isEquipped) AccentGreen else PurpleLight
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavigationSection(
    currentTab: String,
    onTabSelected: (String) -> Unit
) {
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
        BottomNavItem(icon = "🏠", label = "Home", isSelected = currentTab == "Home") {
            onTabSelected("Home")
        }
        BottomNavItem(icon = "🎨", label = "Studio", isSelected = currentTab == "Studio") {
            onTabSelected("Studio")
        }
        BottomNavItem(icon = "🛍️", label = "Shop", isSelected = currentTab == "Shop") {
            onTabSelected("Shop")
        }
    }
}

@Composable
fun BottomNavItem(
    icon: String,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) PurpleMain.copy(alpha = 0.2f) else Color.Transparent
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, fontSize = 18.sp)
            Text(label, fontSize = 8.sp, color = if (isSelected) PurpleLight else Slate500, fontWeight = FontWeight.Bold)
        }
    }
}
