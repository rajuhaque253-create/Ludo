package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.LudoEngine
import com.example.game.PlayerSeat
import com.example.game.SeatType
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.RoyalCardElevated
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalNavyDark
import com.example.ui.theme.RoyalTextMuted
import kotlin.random.Random

private data class ConfettiPiece(
    val xFraction: Float,
    val startY: Float,
    val speed: Float,
    val color: Color,
    val widthPx: Float
)

@Composable
fun WinnerCelebrationOverlay(
    winnerSeat: Int,
    seats: List<PlayerSeat>,
    tokens: List<Int>,
    isOnline: Boolean,
    onPlayAgain: () -> Unit,
    onGoHome: () -> Unit
) {
    val winner = seats.getOrNull(winnerSeat)
    val rankedSeats = remember(seats, tokens, winnerSeat) {
        seats.filter { it.type != SeatType.EMPTY }
            .sortedWith(
                compareByDescending<PlayerSeat> { it.color.seatIndex == winnerSeat }
                    .thenByDescending { seat ->
                        (0..3).count { t ->
                            tokens[LudoEngine.tokenArrayIndex(seat.color.seatIndex, t)] == LudoEngine.HOME_PROGRESS
                        }
                    }
                    .thenByDescending { it.score }
            )
    }

    val confetti = remember {
        val colors = listOf(LudoRed, LudoGreen, LudoYellow, LudoBlue, RoyalGold)
        List(45) {
            ConfettiPiece(
                xFraction = Random.nextFloat(),
                startY = Random.nextFloat(),
                speed = 0.6f + Random.nextFloat() * 0.9f,
                color = colors[it % colors.size],
                widthPx = 10f + Random.nextFloat() * 12f
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "confetti")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_fall"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalNavyDark.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            confetti.forEach { piece ->
                val yNorm = (piece.startY + progress * piece.speed) % 1f
                drawRect(
                    color = piece.color,
                    topLeft = Offset(piece.xFraction * size.width, yNorm * size.height),
                    size = Size(piece.widthPx, piece.widthPx * 0.6f)
                )
            }
        }

        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalCardElevated),
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .border(2.5.dp, RoyalGold, RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_winner_trophy_1797595218395),
                    contentDescription = "Winner trophy",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .border(2.dp, RoyalGold, CircleShape)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "VICTORY!",
                    style = MaterialTheme.typography.displayLarge,
                    color = RoyalGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${winner?.name ?: "Champion"} Wins the Crown!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rankedSeats.forEachIndexed { index, seat ->
                        val homeCount = (0..3).count { t ->
                            tokens[LudoEngine.tokenArrayIndex(seat.color.seatIndex, t)] == LudoEngine.HOME_PROGRESS
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(RoyalNavyDark.copy(alpha = 0.6f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (index == 0) RoyalGold else RoyalTextMuted,
                                modifier = Modifier.width(30.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(seat.color.mainColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = seat.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$homeCount/4 • ${seat.score} pts",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalGold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onGoHome,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("winner_home_button")
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = RoyalCream)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Home", color = RoyalCream)
                    }
                    Button(
                        onClick = onPlayAgain,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = RoyalNavyDark
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("winner_restart_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isOnline) "New Room" else "Play Again",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
