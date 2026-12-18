package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.LocalMatchState
import com.example.game.LudoBoardGeometry
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.SeatType
import com.example.game.TurnPhase
import com.example.ui.theme.BoardFrameGold
import com.example.ui.theme.BoardGridLine
import com.example.ui.theme.BoardSafeTint
import com.example.ui.theme.BoardTileWhite
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.RoyalGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class RenderedToken(
    val seatIndex: Int,
    val tokenIndex: Int,
    val color: PlayerColor,
    val progress: Int,
    val gridRow: Float,
    val gridCol: Float,
    val isMovable: Boolean,
    val isAnimating: Boolean
)

@Composable
fun GameBoardCanvas(
    matchState: LocalMatchState,
    canInteract: Boolean,
    onTokenClick: (seatIndex: Int, tokenIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "movable_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    // Group tokens sharing the exact same board coordinate so stacked tokens offset neatly
    val activeTokens = remember(matchState) {
        val list = mutableListOf<RenderedToken>()
        for (seatIdx in 0..3) {
            val seat = matchState.seats.getOrNull(seatIdx)
            if (seat == null || seat.type == SeatType.EMPTY) continue
            val color = PlayerColor.fromSeat(seatIdx)
            for (tIdx in 0..3) {
                val progress = matchState.tokens.getOrElse(LudoEngine.tokenArrayIndex(seatIdx, tIdx)) { -1 }
                val pt = LudoBoardGeometry.getBoardPoint(color, tIdx, progress)
                val movable = canInteract &&
                    matchState.turnPhase == TurnPhase.MOVE &&
                    seatIdx == matchState.currentTurnSeat &&
                    tIdx in matchState.movableTokenIndices
                val animating = matchState.animatingTokenKey == (seatIdx to tIdx)
                list.add(
                    RenderedToken(
                        seatIndex = seatIdx,
                        tokenIndex = tIdx,
                        color = color,
                        progress = progress,
                        gridRow = pt.row,
                        gridCol = pt.col,
                        isMovable = movable,
                        isAnimating = animating
                    )
                )
            }
        }
        list
    }

    // Precompute cluster offsets for tokens on the same cell (excluding yard where each has its own circle)
    val tokenClusterOffsets = remember(activeTokens) {
        val map = mutableMapOf<Pair<Int, Int>, Triple<Float, Float, Float>>() // dx, dy, scale
        val groups = activeTokens.groupBy { token ->
            if (token.progress < 0) "yard_${token.seatIndex}_${token.tokenIndex}"
            else "${(token.gridRow * 10).roundToInt()}_${(token.gridCol * 10).roundToInt()}"
        }
        groups.values.forEach { group ->
            if (group.size <= 1) {
                val t = group.first()
                map[t.seatIndex to t.tokenIndex] = Triple(0f, 0f, 1f)
            } else {
                val scale = if (group.size == 2) 0.78f else 0.68f
                group.forEachIndexed { idx, t ->
                    val angle = (2.0 * PI * idx) / group.size
                    val dist = 0.21f
                    val dx = (cos(angle) * dist).toFloat()
                    val dy = (sin(angle) * dist).toFloat()
                    map[t.seatIndex to t.tokenIndex] = Triple(dx, dy, scale)
                }
            }
        }
        map
    }

    // Animate each of the 16 tokens' (x, y) coordinates smoothly
    val animatedPositions = activeTokens.map { token ->
        val cluster = tokenClusterOffsets[token.seatIndex to token.tokenIndex] ?: Triple(0f, 0f, 1f)
        val targetCol = token.gridCol + 0.5f + cluster.first
        val targetRow = token.gridRow + 0.5f + cluster.second

        val animCol by animateFloatAsState(
            targetValue = targetCol,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
            label = "col_${token.seatIndex}_${token.tokenIndex}"
        )
        val animRow by animateFloatAsState(
            targetValue = targetRow,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
            label = "row_${token.seatIndex}_${token.tokenIndex}"
        )
        Pair(token, Triple(animCol, animRow, cluster.third))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .border(3.dp, BoardFrameGold, RoundedCornerShape(18.dp))
    ) {
        val density = LocalDensity.current
        val boardPx = with(density) { maxWidth.toPx() }
        val cellPx = boardPx / 15f

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLudoBoard(size.width)

            // Draw non-movable tokens first, then movable/animating tokens on top
            val sorted = animatedPositions.sortedBy { (tok, _) ->
                when {
                    tok.isAnimating -> 3
                    tok.isMovable -> 2
                    tok.seatIndex == matchState.currentTurnSeat -> 1
                    else -> 0
                }
            }
            for ((token, pos) in sorted) {
                val cx = pos.first * cellPx
                val cy = pos.second * cellPx
                val baseRadius = cellPx * 0.36f * pos.third * (if (token.isAnimating) 1.15f else 1f)

                if (token.isMovable) {
                    drawCircle(
                        color = RoyalGold.copy(alpha = 0.35f),
                        radius = baseRadius * 1.48f * pulseScale,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = RoyalGold,
                        radius = baseRadius * 1.24f,
                        center = Offset(cx, cy),
                        style = Stroke(width = cellPx * 0.08f)
                    )
                }

                // Token drop shadow
                drawCircle(
                    color = Color.Black.copy(alpha = 0.32f),
                    radius = baseRadius,
                    center = Offset(cx + cellPx * 0.03f, cy + cellPx * 0.06f)
                )

                // Glossy outer pawn body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, token.color.mainColor, token.color.darkColor),
                        center = Offset(cx - baseRadius * 0.28f, cy - baseRadius * 0.28f),
                        radius = baseRadius * 1.45f
                    ),
                    radius = baseRadius,
                    center = Offset(cx, cy)
                )

                // Crisp white ring + inner jewel
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = baseRadius * 0.92f,
                    center = Offset(cx, cy),
                    style = Stroke(width = baseRadius * 0.14f)
                )
                drawCircle(
                    color = token.color.mainColor,
                    radius = baseRadius * 0.45f,
                    center = Offset(cx, cy)
                )
            }
        }

        // Overlay 48.dp touch targets for movable tokens
        val touchSizeDp = 48.dp
        val halfTouchPx = with(density) { (touchSizeDp / 2).toPx() }
        animatedPositions.forEach { (token, pos) ->
            if (token.isMovable) {
                val cx = pos.first * cellPx
                val cy = pos.second * cellPx
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (cx - halfTouchPx).roundToInt(),
                                y = (cy - halfTouchPx).roundToInt()
                            )
                        }
                        .minimumInteractiveComponentSize()
                        .size(touchSizeDp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, color = RoyalGold),
                            onClick = { onTokenClick(token.seatIndex, token.tokenIndex) }
                        )
                        .semantics {
                            contentDescription = "Move ${token.color.label} token ${token.tokenIndex + 1}"
                        }
                        .testTag("movable_token_${token.seatIndex}_${token.tokenIndex}")
                )
            }
        }
    }
}

private fun DrawScope.drawLudoBoard(boardSize: Float) {
    val cell = boardSize / 15f

    // Base white board
    drawRect(color = BoardTileWhite, size = Size(boardSize, boardSize))

    // Draw 52 outer track grid cells + safe tiles
    LudoBoardGeometry.outerTrack.forEachIndexed { idx, pt ->
        val left = pt.col * cell
        val top = pt.row * cell
        val tileColor = when (idx) {
            0 -> LudoRed
            13 -> LudoGreen
            26 -> LudoYellow
            39 -> LudoBlue
            in LudoBoardGeometry.starGlobalIndices -> BoardSafeTint
            else -> BoardTileWhite
        }
        drawRect(
            color = tileColor,
            topLeft = Offset(left, top),
            size = Size(cell, cell)
        )
        drawRect(
            color = BoardGridLine,
            topLeft = Offset(left, top),
            size = Size(cell, cell),
            style = Stroke(width = 1.2f)
        )
        if (idx in LudoBoardGeometry.starGlobalIndices) {
            drawStarIcon(
                center = Offset(left + cell / 2f, top + cell / 2f),
                outerRadius = cell * 0.34f,
                color = Color(0xFFB59A4B)
            )
        }
        if (idx == 0 || idx == 13 || idx == 26 || idx == 39) {
            drawStarIcon(
                center = Offset(left + cell / 2f, top + cell / 2f),
                outerRadius = cell * 0.30f,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }

    // Draw colored Home Stretches
    LudoBoardGeometry.homeStretches.forEach { (color, cells) ->
        cells.forEach { pt ->
            val left = pt.col * cell
            val top = pt.row * cell
            drawRect(
                color = color.mainColor.copy(alpha = 0.88f),
                topLeft = Offset(left, top),
                size = Size(cell, cell)
            )
            drawRect(
                color = Color.White.copy(alpha = 0.65f),
                topLeft = Offset(left, top),
                size = Size(cell, cell),
                style = Stroke(width = 1.2f)
            )
        }
    }

    // Draw 4 Colored 6x6 Yards
    drawYard(0f, 0f, cell, PlayerColor.RED)
    drawYard(9f * cell, 0f, cell, PlayerColor.GREEN)
    drawYard(9f * cell, 9f * cell, cell, PlayerColor.YELLOW)
    drawYard(0f, 9f * cell, cell, PlayerColor.BLUE)

    // Draw Center 3x3 Home Crown Triangles
    val cLeft = 6f * cell
    val cTop = 6f * cell
    val cRight = 9f * cell
    val cBottom = 9f * cell
    val center = Offset(7.5f * cell, 7.5f * cell)

    // Red Left Triangle
    drawTriangle(Offset(cLeft, cTop), Offset(cLeft, cBottom), center, LudoRed)
    // Green Top Triangle
    drawTriangle(Offset(cLeft, cTop), Offset(cRight, cTop), center, LudoGreen)
    // Yellow Right Triangle
    drawTriangle(Offset(cRight, cTop), Offset(cRight, cBottom), center, LudoYellow)
    // Blue Bottom Triangle
    drawTriangle(Offset(cLeft, cBottom), Offset(cRight, cBottom), center, LudoBlue)

    drawRect(
        color = BoardFrameGold,
        topLeft = Offset(cLeft, cTop),
        size = Size(3f * cell, 3f * cell),
        style = Stroke(width = 2.5f)
    )
    // Center royal gold emblem
    drawCircle(
        color = RoyalGold,
        radius = cell * 0.42f,
        center = center
    )
    drawStarIcon(center = center, outerRadius = cell * 0.28f, color = Color(0xFF4B2E00))
}

private fun DrawScope.drawYard(x: Float, y: Float, cell: Float, color: PlayerColor) {
    val yardSize = 6f * cell
    drawRect(
        color = color.mainColor,
        topLeft = Offset(x, y),
        size = Size(yardSize, yardSize)
    )
    drawRect(
        color = Color.Black.copy(alpha = 0.15f),
        topLeft = Offset(x, y),
        size = Size(yardSize, yardSize),
        style = Stroke(width = 2f)
    )
    // Inner crisp white square
    val innerPad = cell * 0.95f
    val innerSize = yardSize - innerPad * 2f
    drawRoundRect(
        color = BoardTileWhite,
        topLeft = Offset(x + innerPad, y + innerPad),
        size = Size(innerSize, innerSize),
        cornerRadius = CornerRadius(cell * 0.55f, cell * 0.55f)
    )
    // 4 circular token dock pads
    val dockOffsets = listOf(
        Offset(x + 2f * cell, y + 2f * cell),
        Offset(x + 4f * cell, y + 2f * cell),
        Offset(x + 2f * cell, y + 4f * cell),
        Offset(x + 4f * cell, y + 4f * cell)
    )
    dockOffsets.forEach { pt ->
        drawCircle(
            color = color.lightColor,
            radius = cell * 0.56f,
            center = pt
        )
        drawCircle(
            color = color.mainColor,
            radius = cell * 0.56f,
            center = pt,
            style = Stroke(width = cell * 0.09f)
        )
    }
}

private fun DrawScope.drawTriangle(p1: Offset, p2: Offset, p3: Offset, color: Color) {
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        close()
    }
    drawPath(path = path, color = color)
    drawPath(path = path, color = Color.White.copy(alpha = 0.6f), style = Stroke(width = 1.5f))
}

private fun DrawScope.drawStarIcon(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.44f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (-PI / 2.0) + (i * PI / 5.0)
        val px = center.x + (cos(angle) * r).toFloat()
        val py = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path = path, color = color)
}
