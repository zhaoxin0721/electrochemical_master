package io.jrzlab.common.methods.graph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.jrzlab.common.Blue
import io.jrzlab.common.BlueLight
import io.jrzlab.common.GraphContainer
import java.lang.Math.pow
import kotlin.math.absoluteValue
import kotlin.math.log
import kotlin.math.pow

@Composable
fun BiGraph(
    xLabel: String,
    yLabel: String,
    xUnit: String = "",
    yUnit: String = "",
    xDecimal: Boolean = false,
    lineConnect: Boolean = false,
    annotations: List<Pair<String, Pair<Float, Float>>>?, // at (x,y)
    data: MutableList<Pair<Float, Float>>,
    xRange: ClosedRange<Float>,
    yRange: ClosedRange<Float>,
    useLogMode: Boolean = false,
) {
    GraphContainer { size ->
        val width1 = 80.dp
        val width2 = size.width - 80.dp
        val height1 = size.height - 40.dp
        val height2 = 40.dp
        Column(modifier = Modifier.fillMaxSize().padding(0.dp, 36.dp, 0.dp, 0.dp)) {
            Row(
                modifier = Modifier.size(width1 + width2, height1)
            ) {
                Box(
                    modifier = Modifier.size(width1, height1),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        yLabel,
                        modifier = Modifier.width(height1).rotate(270f),
                        maxLines = 1,
                        overflow = TextOverflow.Visible,
                        softWrap = false,
                    )
                }
                Column(
                    modifier = Modifier.size(width2, height1), // 38.dp: scrollable bar
                ) {
                    // graph
                    BiGraphCanvas(
                        size = DpSize(width2, height1 - 24.dp),
                        data = data,
                        xRange = if (useLogMode) (
                                log(
                                    xRange.start.toDouble(),
                                    2.0
                                ).toFloat()..log(xRange.endInclusive.toDouble(), 2.0).toFloat()
                                ) else xRange,
                        yRange = yRange,
                        xUnit = xUnit,
                        yUnit = yUnit,
                        xDecimal= xDecimal,
                        lineConnect = lineConnect,
                        useLogMode = useLogMode,
                        annotations = annotations,
                    )
                }
            }
            Row(
                modifier = Modifier.size(width1 + width2, height2)
            ) {
                Box(
                    modifier = Modifier.size(width1, height2)
                ) // empty
                Box(
                    modifier = Modifier.size(width2, height2),
                    contentAlignment = Alignment.Center
                ) {
                    Text(xLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun BiGraphCanvas(
    size: DpSize,
    data: MutableList<Pair<Float, Float>>,
    xRange: ClosedRange<Float>,
    yRange: ClosedRange<Float>,
    lineConnect: Boolean = false,
    useLogMode: Boolean = false,
    xUnit: String = "",
    yUnit: String = "",
    xDecimal: Boolean = false,
    annotations: List<Pair<String, Pair<Float, Float>>>?, // at (x,y)
) {
    val primaryColor = BlueLight
    val secondColor = Color.LightGray
    Box {
        val path = remember { Path() }
        val textMeasurer = rememberTextMeasurer()
        Canvas(modifier = Modifier.size(size)) {
            if (data.isEmpty()) return@Canvas
            val widthPx = size.width.toPx()
            val heightPx = size.height.toPx()
            val denseX = size.width.toPx() / (xRange.endInclusive - xRange.start).absoluteValue
            val denseY = size.height.toPx() / (yRange.endInclusive - yRange.start).absoluteValue
            path.reset()
            path.moveTo(
                pointPx(data[0].first, denseX, xRange, useLogMode),
                heightPx - pointPx(data[0].second, denseY, yRange, false)
            )
            for (item in data) {
                val x = pointPx(item.first, denseX, xRange, useLogMode)
                val y = heightPx - pointPx(item.second, denseY, yRange, false)
                drawCircle(
                    color = primaryColor,
                    center = Offset(x, y),
                    radius = 6f,
                )
                if (lineConnect)
                    path.lineTo(x, y)
            }
            if (lineConnect)
                drawPath(
                    path = path,
                    color = primaryColor,
                    style = Stroke(width = 2f),
                )
            // axis
            val xPx = pointPx(xRange.start, denseX, xRange, false) // since xStart was already logged.
            val yPx = heightPx - pointPx(yRange.start, denseY, yRange, false)
            drawLine(
                brush = SolidColor(secondColor),
                start = Offset(0f, yPx),
                end = Offset(widthPx, yPx),
                strokeWidth = 2f,
            )
            drawLine(
                brush = SolidColor(secondColor),
                start = Offset(xPx, 0f),
                end = Offset(xPx, heightPx),
                strokeWidth = 2f,
            )
//            drawText(
//                textMeasurer,
//                text = "O".format(0),
//                size = Size(24.dp.toPx(), 12.dp.toPx()),
//                topLeft = Offset(xPx, yPx),
//                overflow = TextOverflow.Visible,
//                softWrap = false,
//                style = TextStyle(
//                    fontSize = 12.sp,
//                    color = secondColor,
//                    textAlign = TextAlign.Left,
//                    shadow = Shadow(
//                        color = Color.LightGray,
//                        offset = Offset(0f, 12f),
//                        blurRadius = 48f,
//                    ),
//                )
//            )
            // axis-x
            val xInterval = (xRange.endInclusive - xRange.start) / 5
            for (i in 0..5) {
                val xValue = if (useLogMode) 2.0.pow((xInterval * i + xRange.start).toDouble()).toFloat() else (xInterval * i + xRange.start)
                val x = pointPx(xValue, denseX, xRange, useLogMode)
                drawLine(
                    brush = SolidColor(secondColor),
                    start = Offset(x, yPx - 6.dp.toPx()),
                    end = Offset(x, yPx),
                    strokeWidth = 2f,
                )
                drawText(
                    textMeasurer,
                    text = (if(xDecimal) "%.0f" else "%.2f").format(xValue),
                    size = Size(24.dp.toPx(), 12.dp.toPx()),
                    topLeft = Offset(x - 12.dp.toPx(), yPx),
                    overflow = TextOverflow.Visible,
                    softWrap = false,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = secondColor,
                        textAlign = TextAlign.Center,
                        shadow = Shadow(
                            color = Color.LightGray,
                            offset = Offset(0f, 12f),
                            blurRadius = 48f,
                        ),
                    )
                )
            }
            val yInterval = (yRange.endInclusive - yRange.start) / 5
            for (i in 0..5) {
                val yValue = yInterval * i + yRange.start
                val y = heightPx - pointPx(yValue, denseY, yRange, false)
                drawLine(
                    brush = SolidColor(secondColor),
                    start = Offset(xPx, y),
                    end = Offset(xPx + 6.dp.toPx(), y),
                    strokeWidth = 2f,
                )
                drawText(
                    textMeasurer,
                    text = "%.2f".format(yValue),
                    size = Size(28.dp.toPx(), 12.dp.toPx()),
                    topLeft = Offset(xPx - 32.dp.toPx(), y - 6.dp.toPx()),
                    overflow = TextOverflow.Visible,
                    softWrap = false,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = secondColor,
                        textAlign = TextAlign.Right,
                        shadow = Shadow(
                            color = Color.LightGray,
                            offset = Offset(0f, 12f),
                            blurRadius = 48f,
                        ),
                    )
                )
            }
        }
    }
}

private fun pointPx(
    value: Float,
    dense: Float,
    xRange: ClosedRange<Float>,
    useLogMode: Boolean
): Float {
    return if (useLogMode)
        (log(value.toDouble(), 2.0).toFloat() - xRange.start) * dense
    else
        (value - xRange.start) * dense
}
