package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.GameMode
import com.example.game.LocalMatchState
import com.example.game.PlayerColor
import com.example.game.TurnPhase
import com.example.ui.components.AnimatedDiceView
import com.example.ui.components.GameBoardCanvas
import com.example.ui.components.GameTopBar
import com.example.ui.components.PlayerHudCard
import com.example.ui.components.WinnerCelebrationOverlay
import com.example.ui.theme.RoyalCardSurface
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalNavyDark

@Composable
fun GameScreen(
    matchState: LocalMatchState,
    canLocalUserControl: Boolean,
    onRollDice: () -> Unit,
    onTokenClick: (seatIndex: Int, tokenIndex: Int) -> Unit,
    onGoHome: () -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var showHomeConfirm by remember { mutableStateOf(false) }
    var showRestartConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (matchState.winnerSeat != null) onGoHome() else showHomeConfirm = true
    }

    val activeColor = PlayerColor.fromSeat(matchState.currentTurnSeat)
    val activeSeat = matchState.seats.getOrNull(matchState.currentTurnSeat)
    val canRollNow = canLocalUserControl && matchState.turnPhase == TurnPhase.ROLL

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(RoyalIndigo, RoyalNavyDark)))
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GameTopBar(
                roomCode = matchState.roomCode,
                onHomeClick = {
                    if (matchState.winnerSeat != null) onGoHome() else showHomeConfirm = true
                },
                onRestartClick = {
                    if (matchState.winnerSeat != null) onRestart() else showRestartConfirm = true
                },
                onSettingsClick = onOpenSettings
            )

            // Top Corner Players: Red (Top-Left) & Green (Top-Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerHudCard(
                    seat = matchState.seats.getOrNull(0),
                    tokens = matchState.tokens,
                    isActiveTurn = matchState.currentTurnSeat == 0 && matchState.winnerSeat == null,
                    modifier = Modifier.weight(1f)
                )
                PlayerHudCard(
                    seat = matchState.seats.getOrNull(1),
                    tokens = matchState.tokens,
                    isActiveTurn = matchState.currentTurnSeat == 1 && matchState.winnerSeat == null,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 15x15 Ludo Board
            GameBoardCanvas(
                matchState = matchState,
                canInteract = canLocalUserControl,
                onTokenClick = onTokenClick
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Corner Players: Blue (Bottom-Left) & Yellow (Bottom-Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerHudCard(
                    seat = matchState.seats.getOrNull(3),
                    tokens = matchState.tokens,
                    isActiveTurn = matchState.currentTurnSeat == 3 && matchState.winnerSeat == null,
                    modifier = Modifier.weight(1f)
                )
                PlayerHudCard(
                    seat = matchState.seats.getOrNull(2),
                    tokens = matchState.tokens,
                    isActiveTurn = matchState.currentTurnSeat == 2 && matchState.winnerSeat == null,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Status Banner + Interactive Dice Dock
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RoyalCardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, activeColor.mainColor.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedDiceView(
                        diceValue = matchState.diceValue,
                        isRolling = matchState.isDiceRolling,
                        canRoll = canRollNow,
                        accentColor = activeColor,
                        onRollClick = onRollDice
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeSeat?.name ?: activeColor.label}'s Turn",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = matchState.lastActionText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoyalCream,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = onRollDice,
                        enabled = canRollNow,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activeColor.mainColor,
                            contentColor = Color.White,
                            disabledContainerColor = RoyalNavyDark.copy(alpha = 0.6f),
                            disabledContentColor = RoyalCream.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("roll_dice_button")
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (matchState.turnPhase == TurnPhase.MOVE) "MOVE" else "ROLL",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        if (matchState.winnerSeat != null) {
            WinnerCelebrationOverlay(
                winnerSeat = matchState.winnerSeat,
                seats = matchState.seats,
                tokens = matchState.tokens,
                isOnline = matchState.mode == GameMode.ONLINE_MULTIPLAYER,
                onPlayAgain = onRestart,
                onGoHome = onGoHome
            )
        }
    }

    if (showHomeConfirm) {
        AlertDialog(
            onDismissRequest = { showHomeConfirm = false },
            title = { Text("Return to Home?") },
            text = { Text("Leave the current board and go back to the Home menu?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showHomeConfirm = false
                        onGoHome()
                    }
                ) { Text("Go Home", color = RoyalGold) }
            },
            dismissButton = {
                TextButton(onClick = { showHomeConfirm = false }) { Text("Stay") }
            }
        )
    }

    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            title = { Text("Restart Match?") },
            text = {
                Text(
                    if (matchState.mode == GameMode.ONLINE_MULTIPLAYER)
                        "Leave this online room and return to the multiplayer lobby?"
                    else
                        "Reset all tokens and scores to start a fresh match?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartConfirm = false
                        onRestart()
                    }
                ) { Text("Restart", color = RoyalGold) }
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
