package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.PlayerSeat
import com.example.game.SeatType
import com.example.ui.theme.RoyalCardElevated
import com.example.ui.theme.RoyalCardSurface
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalNavyDark
import com.example.ui.theme.RoyalTextMuted

@Composable
fun GameTopBar(
    roomCode: String?,
    onHomeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onHomeClick,
            modifier = Modifier.testTag("game_home_button")
        ) {
            Icon(
                imageVector = Icons.Default.Home,
                contentDescription = "Home",
                tint = RoyalGold
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "LUDO ROYALE",
                style = MaterialTheme.typography.titleLarge,
                color = RoyalGold
            )
            if (roomCode != null) {
                Text(
                    text = "ROOM $roomCode",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalCream
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onRestartClick,
                modifier = Modifier.testTag("game_restart_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Restart match",
                    tint = RoyalCream
                )
            }
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("game_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = RoyalCream
                )
            }
        }
    }
}

@Composable
fun PlayerHudCard(
    seat: PlayerSeat?,
    tokens: List<Int>,
    isActiveTurn: Boolean,
    modifier: Modifier = Modifier
) {
    if (seat == null || seat.type == SeatType.EMPTY) {
        Spacer(modifier = modifier.height(58.dp))
        return
    }
    val finishedCount = (0..3).count { idx ->
        tokens.getOrElse(LudoEngine.tokenArrayIndex(seat.color.seatIndex, idx)) { -1 } == LudoEngine.HOME_PROGRESS
    }
    val borderColor = if (isActiveTurn) RoyalGold else seat.color.mainColor.copy(alpha = 0.4f)
    val bg = if (isActiveTurn) RoyalCardElevated else RoyalCardSurface.copy(alpha = 0.85f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier
            .height(58.dp)
            .border(
                width = if (isActiveTurn) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(seat.color.mainColor)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (seat.type == SeatType.AI) Icons.Default.SmartToy else Icons.Default.Person,
                    contentDescription = seat.type.name,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = seat.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isActiveTurn) RoyalGold else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${seat.score} pts",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalTextMuted
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    repeat(4) { i ->
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i < finishedCount) RoyalGold
                                    else seat.color.mainColor.copy(alpha = 0.25f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedDiceView(
    diceValue: Int,
    isRolling: Boolean,
    canRoll: Boolean,
    accentColor: PlayerColor,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (isRolling) 360f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "dice_rot"
    )
    val scale by animateFloatAsState(
        targetValue = if (isRolling) 1.18f else if (canRoll) 1.05f else 0.96f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "dice_scale"
    )

    Box(
        modifier = modifier
            .size(64.dp)
            .scale(scale)
            .rotate(rotation)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFECE6D8))
                )
            )
            .border(
                width = if (canRoll) 3.dp else 1.5.dp,
                color = if (canRoll) RoyalGold else accentColor.mainColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = canRoll, onClick = onRollClick)
            .padding(8.dp)
            .testTag("dice_view"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val pipR = w * 0.115f
            val pipColor = if (diceValue == 6) accentColor.mainColor else RoyalNavyDark

            drawRoundRect(
                color = Color.White.copy(alpha = 0.45f),
                cornerRadius = CornerRadius(w * 0.15f, w * 0.15f)
            )

            val tl = Offset(w * 0.22f, h * 0.22f)
            val tr = Offset(w * 0.78f, h * 0.22f)
            val ml = Offset(w * 0.22f, h * 0.5f)
            val mc = Offset(w * 0.5f, h * 0.5f)
            val mr = Offset(w * 0.78f, h * 0.5f)
            val bl = Offset(w * 0.22f, h * 0.78f)
            val br = Offset(w * 0.78f, h * 0.78f)

            val pips = when (diceValue) {
                1 -> listOf(mc)
                2 -> listOf(tl, br)
                3 -> listOf(tl, mc, br)
                4 -> listOf(tl, tr, bl, br)
                5 -> listOf(tl, tr, mc, bl, br)
                else -> listOf(tl, tr, ml, mr, bl, br)
            }
            pips.forEach { pt ->
                drawCircle(color = pipColor, radius = pipR, center = pt)
            }
        }
    }
}
