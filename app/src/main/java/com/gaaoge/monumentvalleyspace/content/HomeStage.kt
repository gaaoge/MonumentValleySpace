package com.gaaoge.monumentvalleyspace.content

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.geometry.RotationAxis3D
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTransformGesture
import com.pico.spatial.ui.foundation.hover.SpatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.hover.spatialHoverEffectGroup
import kotlin.math.abs
import kotlinx.coroutines.isActive

internal class Journey(initialStars: Int) {
    val buttonSources = mutableMapOf<String, MutableInteractionSource>()
    var sounds: GameSounds? = null
    var world by mutableStateOf<Courtyard?>(null)
    var pending by mutableStateOf<Destination?>(null)
    var virtual by mutableStateOf(true)
        private set
    var completed by mutableStateOf(initialStars)
    var visibility by mutableStateOf(1f)
    var expanded by mutableStateOf(false)
    var finale by mutableStateOf(false)
        private set
    val locked get() = finale || pending != null || visibility < 1f || world?.game?.let { game ->
        game.busy && game.step == Crossing.Step.EXIT && finishesJourney(game.chapter.star(game.index))
    } == true

    private fun finishesJourney(star: Int): Boolean {
        val result = completed or star

        return result != completed && chapters.all { chapter ->
            chapter.levels.indices.all { result and chapter.star(it) != 0 }
        }
    }

    fun complete(star: Int) {
        if (finishesJourney(star)) {
            finale = true
            expanded = false
        }
        completed = completed or star
    }

    fun advanceFinale(screen: Screen, fireworks: Boolean, cheering: Boolean) {
        if (finale && pending == null && visibility == 1f) {
            if (screen == Screen.PLAY && !fireworks) pending = Destination(Screen.COVER)
            if (screen == Screen.COVER && !cheering) finale = false
        }
    }

    fun toggleMode() {
        if (!locked) {
            virtual = !virtual
            sounds?.tap()
        }
    }

    fun open(next: Destination) {
        if (!locked && next != (world?.destination ?: Destination(Screen.COVER))) {
            pending = next
            sounds?.tap()
        }
    }

    fun choose(index: Int) {
        val current = world?.destination ?: return
        current.choose(index)?.let(::open)
    }

    fun select(target: Target) {
        val active = world ?: return
        if (locked) return
        if (active.destination.screen == Screen.COVER && target == Target.TRAVELER) {
            active.greet()
            sounds?.tap()
        } else if (active.destination.screen == Screen.PLAY) {
            val game = active.game
            if (!game.busy) {
                game.select(target)
                if (game.busy) sounds?.action(game.pieces.firstOrNull { it.target == target }?.kind)
            }
        } else if (target in switches) choose(switches.indexOf(target))
    }
}

@Composable
fun HomeStage() {
    val context = LocalContext.current
    val progress = remember { context.getSharedPreferences("cloud_atlas", 0) }
    val journey = remember { Journey(progress.getInt("pages", migrateStars(progress.getInt("stars", 0)))) }
    var stage by remember { mutableStateOf<StageHost?>(null) }
    val active = journey.world
    val blocked = journey.locked

    DisposableEffect(context) {
        val sounds = GameSounds(context.applicationContext)
        journey.sounds = sounds
        sounds.tune(journey.world?.destination)
        onDispose {
            journey.sounds = null
            sounds.release()
        }
    }

    LaunchedEffect(active?.destination) {
        journey.sounds?.tune(active?.destination)
    }

    LaunchedEffect(stage) {
        val host = stage ?: return@LaunchedEffect
        var last = withFrameNanos { it }
        var time = 0f
        val fade = Passage()
        while (isActive) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, .05f)
            last = now
            time += dt
            if (journey.visibility == 1f) host.releaseRetired()
            val next = journey.pending
            val visible = fade.advance(dt, next != null)
            journey.visibility = visible
            host.horizon.update(journey.virtual, (next ?: host.current.destination).theme, fade.skyProgress, time)
            if (next != null && host.prepare(next) && visible == 0f) {
                journey.expanded = false
                journey.world = host.replace(time, journey.completed)
                if (journey.finale && next.screen == Screen.COVER) host.current.prepareVictory()
                journey.pending = null
            }
            val world = host.current
            val game = world.game
            val moving = game.busy
            game.tick(dt)
            if (moving && game.step == Crossing.Step.DONE) {
                world.celebrate()
                journey.sounds?.celebrate()
                journey.complete(game.chapter.star(game.index))
                progress.edit().putInt("pages", journey.completed).apply()
            }
            if (journey.finale && world.destination.screen == Screen.COVER && visible == 1f) {
                world.startCheer(time)
            }
            world.render(time, dt, visible)
            journey.advanceFinale(world.destination.screen, world.fireworksActive, world.cheering)
        }
    }

    SpatialView(
        modifier = Modifier
            .pointerInput(active, blocked) {
                val world = active ?: return@pointerInput
                if (blocked) return@pointerInput
                detectSpatialTapGesture(context, TargetEntity.any { world.target(it) != null }) { e ->
                    world.target(e.targetEntity)?.let(journey::select)
                }
            }
            .pointerInput(active, blocked) {
                val world = active ?: return@pointerInput
                if (blocked || world.destination.screen != Screen.PLAY) return@pointerInput
                val game = world.game
                var distance = 0f
                var dragging = false
                var pressed: Target? = null
                var dual = false
                detectSpatialTransformGesture(
                    context = context,
                    targetedToEntity = TargetEntity.any { world.target(it) != null },
                    constraintsRotationAxis = RotationAxis3D(y = 1f),
                    onTransformBegin = {
                        distance = 0f
                        dragging = false
                        pressed = null
                        dual = false
                    },
                    onTransformEnd = {
                        game.view(game.yaw, game.zoom, true)
                        val target = pressed
                        if (!dual && target != null && (!dragging || target in game.dragTargets)) journey.select(target)
                    }
                ) { e ->
                    distance += e.dragAmount.x
                    if (abs(distance) > 12f) dragging = true
                    if (e.scaleValue != 1f || e.rotation.degree != 0f) dual = true
                    if (pressed == null) pressed = world.target(e.targetEntity)
                    val onMechanism = pressed?.let { it in game.dragTargets } == true
                    if (dual) {
                        game.view(game.yaw + e.rotation.degree * e.rotation.axis.y, game.zoom * e.scaleValue)
                    } else if (!onMechanism && dragging) {
                        game.view(game.yaw + e.dragAmount.x * .22f, game.zoom)
                    }
                }
            },
        initial = { content, attachments ->
            val controls = attachments.entity(id = "controls")
            val host = StageHost(controls, attachments.entity(id = "dragPreview"), progress.getBoolean("panelMoved", false)) {
                progress.edit().putBoolean("panelMoved", true).apply()
            }
            content.addEntity(host.root)
            journey.world = host.current
            stage = host
        },
        attachments = {
            AttachmentPanel(id = "controls") {
                StagePanel(journey, stage, false)
            }
            AttachmentPanel(id = "dragPreview") {
                StagePanel(journey, stage, true)
            }
        }
    )
}

@Composable
private fun StagePanel(journey: Journey, host: StageHost?, preview: Boolean) {
    CompositionLocalProvider(LocalButtonSources provides journey.buttonSources) {
        PanelContent(journey, host, preview)
    }
}

@Composable
private fun PanelContent(journey: Journey, host: StageHost?, preview: Boolean) {
    val world = journey.world
    val inputOnly = !preview && host?.canDrag == true
    val density = LocalDensity.current
    val group = remember { SpatialHoverEffectGroup.obtain() }
    var panelHeight by remember { mutableStateOf(0.dp) }
    val draggable = inputOnly && world != null && !journey.locked
    val trigger = if (draggable && host != null) Modifier
        .spatialHoverEffectGroup(group.behavior(SpatialHoverEffectGroup.Behavior.Trigger))
        .spatialHoverEffect { alpha(1f) }
        .panelGrab(host) else Modifier

    // 前层保留命中与提示，后层持续绘制并跟随浮岛。
    Column(
        modifier = if (preview) Modifier.previewOnly() else Modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.alpha(if (inputOnly) 0f else 1f)) { ModeSwitch(journey) }
        Box(Modifier.width(680.dp)) {
            if (world != null && journey.pending == null && journey.visibility > 0f) {
                key(world) {
                    Column(
                        modifier = Modifier.width(680.dp).then(trigger)
                            .onSizeChanged { panelHeight = with(density) { it.height.toDp() } }
                            .alpha(if (inputOnly) 0f else journey.visibility).islandPanel(world.destination),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (world.destination.screen == Screen.PLAY) Controls(world.game, journey)
                        else Atlas(world.destination, journey)
                    }
                }
            } else {
                Spacer(Modifier.height(panelHeight))
            }
        }
        Box(Modifier.height(32.dp), contentAlignment = Alignment.TopCenter) {
            if (draggable && host?.hasMovedPanel == false) {
                Box(Modifier.spatialHoverEffectGroup(group.behavior(SpatialHoverEffectGroup.Behavior.Responder))
                    .spatialHoverEffect { alpha(if (it.isActive) 1f else 0f) }
                    .background(Color(0xEC243E5B), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 3.dp)) {
                    Text(text = "拖动可改变位置", color = Color.White, fontSize = 17.sp)
                }
            }
        }
    }
}

@Composable
private fun ModeSwitch(journey: Journey) {
    val label = if (journey.virtual) "切换MR" else "切换VR"
    StoneKey(
        modifier = Modifier.size(144.dp, 60.dp),
        tint = if (journey.virtual) Color(0xFF1A2E5C) else Color(0xFF216D72),
        enabled = !journey.locked,
        label = label,
        onClick = journey::toggleMode
    ) {
        Text(text = label, fontSize = 28.sp, color = Color.White)
    }
}

@Composable
private fun MenuHeader(journey: Journey, back: Destination?, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (back != null) {
            StoneKey(
                modifier = Modifier.align(Alignment.CenterStart).size(72.dp, 56.dp),
                enabled = !journey.locked,
                label = when (back.screen) {
                    Screen.COVER -> "返回首页"
                    Screen.CHAPTERS -> "返回群岛"
                    else -> "返回选关"
                },
                onClick = { journey.open(back) }
            ) {
                Text(text = "返回", fontSize = 20.sp, color = Color(0xFF243E5B))
            }
        }
        content()
    }
}

@Composable
private fun Atlas(page: Destination, journey: Journey) {
    val title = when (page.screen) {
        Screen.COVER -> "纪 念 碑 谷 · 云 境"
        Screen.CHAPTERS -> "云 境 群 岛"
        else -> page.theme.title
    }
    MenuHeader(journey, if (page.screen == Screen.COVER) null else page.back()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (page.screen == Screen.LEVELS) ChapterSeal(page.theme)
            Text(text = title, fontSize = if (page.screen == Screen.COVER) 38.sp else 30.sp, color = Color(0xFF243E5B))
        }
    }
    when (page.screen) {
        Screen.COVER -> {
            Text(text = "循 晨 光 · 点 暮 灯 · 渡 月 海", fontSize = 20.sp, color = Color(0xFF586573))
            StoneKey(Modifier.size(222.dp, 62.dp), Color(0xFF216D72), label = "开始旅程", onClick = { journey.open(Destination(Screen.CHAPTERS)) }) {
                Text(text = "开 始 旅 程", fontSize = 23.sp, color = Color.White)
            }
        }
        Screen.CHAPTERS -> {
            Text(text = "捏合一座浮岛，展开章节", fontSize = 19.sp, color = Color(0xFF586573))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                chapters.forEachIndexed { i, item ->
                    val won = item.levels.indices.count { journey.completed and item.star(it) != 0 }
                    val name = item.title.substringAfter("· ")
                    val done = won == item.levels.size
                    StoneKey(Modifier.weight(1f).height(86.dp), label = item.title, onClick = { journey.choose(i) }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ChapterSeal(item)
                            Column {
                                Text(text = name, fontSize = 22.sp, color = Color(0xFF243E5B))
                                Text(text = "0${i + 1}   ${if (done) "◆" else "◇"}   $won/${item.levels.size}", fontSize = 17.sp, color = Color(0xFF496579))
                            }
                        }
                    }
                }
            }
        }
        Screen.LEVELS -> {
            repeat(2) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) { col ->
                        val i = row * 3 + col
                        val done = journey.completed and page.theme.star(i) != 0
                        StoneKey(Modifier.weight(1f).height(62.dp), label = page.theme.levels[i].name, onClick = { journey.choose(i) }) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(text = "0${i + 1}", fontSize = 19.sp, color = Color(0xFF496579))
                                Text(text = page.theme.levels[i].name, fontSize = 22.sp, color = Color(0xFF243E5B))
                                Text(text = if (done) "◆" else "◇", fontSize = 20.sp,
                                    color = if (done) Color(0xFFAF641C) else Color(0xFF647D8D))
                            }
                        }
                    }
                }
            }
        }
        Screen.PLAY -> Unit
    }
}

@Composable
private fun Controls(game: Crossing, journey: Journey) {
    val expanded = journey.expanded
    val done = game.step == Crossing.Step.DONE
    val page = Destination(Screen.PLAY, game.chapter, game.index)
    val next = if (done) page.afterWin() else null
    MenuHeader(journey, next?.takeIf { it.screen == Screen.CHAPTERS } ?: page.back()) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ChapterSeal(game.chapter)
                Text(text = "${game.chapter.title}  0${game.index + 1} · ${game.level.name}", color = Color(0xFF243E5B), fontSize = 20.sp)
            }
            if (!journey.finale) {
                Box(Modifier.align(Alignment.CenterEnd)) {
                    Control(if (expanded) "收起" else "操作") { journey.expanded = !expanded }
                }
            }
        }
    }
    Text(text = if (game.busy) "◇" else game.notice.ifEmpty { game.hint }, color = Color(0xFF586573), fontSize = 20.sp)
    if (expanded) {
        if (!done) game.actions.chunked(4).forEach { actions ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.forEach { (label, target) -> Control(label, true) { journey.select(target) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Control("左转") { if (!journey.locked) game.view(game.yaw - 6f, game.zoom, true) }
            Control("右转") { if (!journey.locked) game.view(game.yaw + 6f, game.zoom, true) }
            Control("－") { if (!journey.locked) game.view(game.yaw, game.zoom - .1f) }
            Control("＋") { if (!journey.locked) game.view(game.yaw, game.zoom + .1f) }
            if (!done) Control("重置") { if (!journey.locked) game.reset() }
        }
    }
    if (done && !journey.finale) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Control("再玩一次") { if (!journey.locked) game.reset() }
            if (next != null && next.screen != Screen.CHAPTERS) {
                Control(if (next.screen == Screen.PLAY) "下一关" else "下一章", true) { journey.open(next) }
            }
        }
    }
}
