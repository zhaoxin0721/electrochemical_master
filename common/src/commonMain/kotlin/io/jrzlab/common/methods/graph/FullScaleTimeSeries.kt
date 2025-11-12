package io.jrzlab.common.methods.graph

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.jrzlab.common.GraphContainer
import io.jrzlab.common.getScreenSize
import kotlin.math.absoluteValue

private const val ENABLE_UI_DEBUG = false
private const val ENABLE_UI_GESTURE_DEBUG = false
private const val TIME_ALIGN = 3000 // 3sec
private val ZoomBoxColor = Color.White.copy(alpha = 0.2f)
private val ZoomBoxBorderColor = Color.White.copy(alpha = 0.6f)

@Composable
fun FullScaleTimeSeries(
    tLabel: String = "Time/sec",
    vLabel: String = "Volt/mV",
    vUnit: String = "mV",
    size: DpSize = DpSize(700.dp, 600.dp),
    data: List<Pair<Long, Float>>,
) {
    var tSection by remember { mutableStateOf(0L..1L) } // 窗口数据
    var vRange by remember { mutableStateOf(-2000f..2000f) } // +-2000mV
    var vSectionMax by remember { mutableStateOf(0f) }
    var vSectionMean by remember { mutableStateOf(0f) }
    var vSectionMin by remember { mutableStateOf(0f) }
    LaunchedEffect("rt-fullscale-stream", data, data.size, tSection) {
//        while (true) {
        // update data
//            delay(12)
//        println("LaunchedEffect")
        val selection = data.filter { it.first in tSection }
        if (selection.isEmpty()) return@LaunchedEffect
        val max = selection.maxBy { it.second }.second
        val min = selection.minBy { it.second }.second
        val sum = selection.sumOf { it.second.toDouble() }
        vSectionMax = max
        vSectionMin = min
        vSectionMean = (sum / selection.size).toFloat()
        val center = (max + min) / 2
        val top = (max - center) * 1.4 + center
        val bottom = (min - center) * 1.4 + center
        vRange = bottom.toFloat()..top.toFloat()
//            if (ENABLE_UI_DEBUG) println("origin: $min .. $max ==> range: $vRange")
//            if (ENABLE_UI_DEBUG) println("Main/LaunchedEffect: tDomain=$tDomain, tSection=$tSection")
//        }
    }

    GraphContainer { size ->
        FullScaleTimeSeriesCore(
            tLabel = tLabel,
            vLabel = vLabel,
            vUnit = vUnit,
            vSectionMax = vSectionMax,
            vSectionMean = vSectionMean,
            vSectionMin = vSectionMin,
            vRange = vRange,
            size = size,
            data = data,
        ) {
            tSection = it.start..it.endInclusive
        }
    }
}

@Composable
fun FullScaleTimeSeriesCore(
    tLabel: String,
    vLabel: String,
    vUnit: String,
    vSectionMax: Float,
    vSectionMean: Float,
    vSectionMin: Float,
    vRange: ClosedRange<Float>,
    size: DpSize,
    data: List<Pair<Long, Float>>,
    onSectionChange: (ClosedRange<Long>) -> Unit
) {
    val tDomain: ClosedRange<Long> =
        if (data.isEmpty()) 0L..100L else data.first().first..data.last().first
    var tSection by remember { mutableStateOf(tDomain.start..tDomain.endInclusive) } // 窗口数据
    if (ENABLE_UI_DEBUG) println("Main/Normal: tDomain=$tDomain, tSection=$tSection")

    LaunchedEffect("data-stream", data, data.size) {
        if (ENABLE_UI_DEBUG) println(">>>> data change!!")
        // 如果用户滑动到最右边，则更新 scroll 信息
        if ((tDomain.endInclusive - tSection.last).absoluteValue <= TIME_ALIGN) { // 5sec
            tSection = tSection.first..tDomain.endInclusive
        }
        if (tSection.first < tDomain.start) {
            tSection = tDomain.start..tSection.last
        }
        onSectionChange(tSection)
    }

    val width1 = 40.dp
    val width2 = size.width
    val height1 = size.height
    val height2 = 40.dp
    Column(modifier = Modifier.fillMaxSize().padding(0.dp, 12.dp, 0.dp, 0.dp)) {
        Row(
            modifier = Modifier.size(width1 + width2, height1)
        ) {
            Box(
                modifier = Modifier.size(width1, height1),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    vLabel,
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
                FullScaleTimeSeriesGraph(
                    size = DpSize(width2, height1 - 40.dp),
                    domain = tSection,
                    range = vRange,
                    data = data,
                    unit = vUnit,
                    max = vSectionMax,
                    min = vSectionMin,
                    mean = vSectionMean,
                    showRuler = true,
                )
                FullScaleTimeSeriesScrollbar(
                    width = width2,
//                    domain = tDomain,
                    domainStart = tDomain.start,
                    domainEnd = tDomain.endInclusive,
                    range = vRange,
                    window = tSection,
                    data = data,
                ) {
                    tSection = it.start..it.endInclusive
                    if (ENABLE_UI_DEBUG) println("--scroll finally: $tSection, $it")
                    onSectionChange(tSection)
                }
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
                Text(tLabel)
            }
        }
    }
}


private val YAreaWidth = 48.dp
private val XAreaHeight = 24.dp

@OptIn(ExperimentalTextApi::class)
@Composable
fun FullScaleTimeSeriesGraph(
    size: DpSize,
    domain: ClosedRange<Long>,
    range: ClosedRange<Float>,
    data: List<Pair<Long, Float>>,
    unit: String = "",
    showRuler: Boolean = false,
    showOffset: Boolean = false,
    max: Float = 0f,
    min: Float = 0f,
    mean: Float = 0f,
) {
    Box(
        modifier = Modifier.size(size)
    ) {
        val path = remember { Path() }
        val textMeasurer = rememberTextMeasurer()
        val dashLineEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

        Canvas(modifier = Modifier.size(size).clipToBounds()) {
            val totalTime = domain.endInclusive - domain.start
            val height = size.height.toPx()
            val width = if (showOffset) (size.width - YAreaWidth).toPx() else size.width.toPx()
            val offset = if (showOffset) YAreaWidth.toPx() else 0f
            val denseX = width / totalTime
            val denseY = height / (range.endInclusive - range.start)
            path.reset()
//            if (ENABLE_UI_DEBUG) println("Data size: ${data.size}")
            // TODO(Filter is too slow!!)
            val points = data.filter { it.first in domain }//.sortedBy { it.first }
            if (points.isEmpty()) return@Canvas
//            if (ENABLE_UI_DEBUG) println("Points size: ${points.size}")
            // first point
            val x0 = (points[0].first - domain.start) * denseX + offset
            val y0 = (points[0].second - range.start) * denseY
            path.moveTo(x0, height - y0)
            var lastX = x0
            points.onEach {
                val x = (it.first - domain.start) * denseX + offset
                if (x == lastX) return@onEach // 2nd-sampling.
                lastX = x
                val y = (it.second - range.start) * denseY
                path.lineTo(x, height - y)
            }
            drawPath(
                path = path,
                color = Color.White,
                style = Stroke(width = 2f),
            )
            if (showRuler) {
                // yAxis
                val maxPx = height - (max - range.start) * denseY
                val meanPx = height - (mean - range.start) * denseY
                val minPx = height - (min - range.start) * denseY
                val yAxisOffsetX = (YAreaWidth).toPx()
                val xAxisOffsetY = (size.height - XAreaHeight).toPx()
                val xAxisOffsetY2 = (size.height - (XAreaHeight * 2)).toPx()
                drawLine(
                    brush = SolidColor(Color.White),
                    start = Offset(yAxisOffsetX, 0f),
                    end = Offset(yAxisOffsetX, height),
                    strokeWidth = 2f,
                )
                //   y=range-top
                if (maxPx > 24) { // 确保文字不重叠
                    drawText(
                        textMeasurer,
                        text = "%.2f".format(range.endInclusive),
                        size = Size(YAreaWidth.toPx(), 12.dp.toPx()),
                        topLeft = Offset(-6f, 0f),
                        overflow = TextOverflow.Visible,
                        softWrap = false,
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = Color.White,
                            textAlign = TextAlign.Right,
                            shadow = Shadow(
                                color = Color.LightGray,
                                offset = Offset(0f, 12f),
                                blurRadius = 48f,
                            ),
                        )
                    )
                }
                // y=range-bottom
                if (height - minPx > 24) { // 确保文字不重叠
                    drawText(
                        textMeasurer,
                        text = "%.2f".format(range.start),
                        size = Size(YAreaWidth.toPx(), 12.dp.toPx()),
                        topLeft = Offset(-6f, xAxisOffsetY2),
                        overflow = TextOverflow.Visible,
                        softWrap = false,
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = Color.White,
                            textAlign = TextAlign.Right,
                            shadow = Shadow(
                                color = Color.LightGray,
                                offset = Offset(0f, 12f),
                                blurRadius = 48f,
                            ),
                        )
                    )
                }
                // statistics
                drawText(
                    textMeasurer,
                    text = "%.2f".format(max),
                    size = Size(YAreaWidth.toPx(), 12.dp.toPx()),
                    topLeft = Offset(-6f, maxPx),
                    overflow = TextOverflow.Visible,
                    softWrap = false,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = Color.White,
                        textAlign = TextAlign.Right,
                        shadow = Shadow(
                            color = Color.LightGray,
                            offset = Offset(0f, 12f),
                            blurRadius = 48f,
                        ),
                    )
                )
                drawLine(
                    brush = SolidColor(Color.White),
                    start = Offset(0f, maxPx),
                    end = Offset(size.width.toPx(), maxPx),
                    strokeWidth = 2f,
                    pathEffect = dashLineEffect,
                )
                drawText(
                    textMeasurer,
                    text = "%.2f".format(mean),
                    size = Size(YAreaWidth.toPx(), 12.dp.toPx()),
                    topLeft = Offset(-6f, meanPx),
                    overflow = TextOverflow.Visible,
                    softWrap = false,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = Color.White,
                        textAlign = TextAlign.Right,
                        shadow = Shadow(
                            color = Color.LightGray,
                            offset = Offset(0f, 12f),
                            blurRadius = 48f,
                        ),
                    )
                )
                drawLine(
                    brush = SolidColor(Color.White),
                    start = Offset(0f, meanPx),
                    end = Offset(size.width.toPx(), meanPx),
                    strokeWidth = 2f,
                    pathEffect = dashLineEffect,
                )
                drawText(
                    textMeasurer,
                    text = "%.2f".format(min),
                    size = Size(YAreaWidth.toPx(), 12.dp.toPx()),
                    topLeft = Offset(-6f, minPx),
                    overflow = TextOverflow.Visible,
                    softWrap = false,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = Color.White,
                        textAlign = TextAlign.Right,
                        shadow = Shadow(
                            color = Color.LightGray,
                            offset = Offset(0f, 12f),
                            blurRadius = 48f,
                        ),
                    )
                )
                drawLine(
                    brush = SolidColor(Color.White),
                    start = Offset(0f, minPx),
                    end = Offset(size.width.toPx(), minPx),
                    strokeWidth = 2f,
                    pathEffect = dashLineEffect,
                )

                // xAxis
                //   line
                drawLine(
                    brush = SolidColor(Color.White),
                    start = Offset(0f, xAxisOffsetY),
                    end = Offset(size.width.toPx(), xAxisOffsetY),
                    strokeWidth = 2f,
                )
                //   time(ms)
                if (totalTime < 5) { // ignore
                    return@Canvas
                }
                val space = when (totalTime) {
                    in 0 until 1000 -> Pair(100, TimeUnit.ms) // 1000ms = 1s: 100ms
                    in 1000 until 10000 -> Pair(1000, TimeUnit.s) // 10s: 1s
                    in 10000 until 60000 -> Pair(6000, TimeUnit.s) // 1min: 10s
                    in 60000 until 600000 -> Pair(60000, TimeUnit.s) // 10min: 1min
                    in 600000 until 3600000 -> Pair(300000, TimeUnit.s) // 1h: 5min
                    in 3600000 until 36000000 -> Pair(3600000, TimeUnit.min) // 10h: 1h
                    in 36000000 until 864000000 -> Pair(7200000, TimeUnit.h) // 24h: 2h
                    else -> Pair(7200000, TimeUnit.h)
                }
                var t = domain.start
                while (t < domain.endInclusive) {
                    if (t % space.first == 0L) {
                        val text = toTimeText(t, space.second)
                        val x = (t - domain.start) * denseX + offset
//                    rotate(-45f, pivot = Offset(x, height)) {
                        drawText(
                            textMeasurer,
                            text = text,
                            size = Size(64.dp.toPx(), 14.dp.toPx()),
                            topLeft = Offset(x, xAxisOffsetY),
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = Color.White,
                                shadow = Shadow(
                                    color = Color.LightGray,
                                    offset = Offset(0f, 12f),
                                    blurRadius = 48f,
                                ),
                            )
                        )
//                    }
                    }
                    t++
                }
            }
        }
    }
}

@Composable
fun FullScaleTimeSeriesScrollbar(
    width: Dp,
    domainStart: Long,
    domainEnd: Long,
    range: ClosedRange<Float>,
    window: LongRange,
    data: List<Pair<Long, Float>>,
    onWindowChange: (ClosedRange<Long>) -> Unit
) {
//    TODO! fix size of this bar.
//    val screenSize = getScreenSize()
//    val width = if (width > screenSize.width) screenSize.width else width
    val diff = domainEnd - domainStart
    if (ENABLE_UI_DEBUG) println("FullScaleTimeSeriesScrollbar>domain := $domainStart .. $domainEnd, domain-diff=$diff")
    Box(
        modifier = Modifier.size(width, 48.dp).padding(0.dp, 4.dp),
//        contentAlignment = Alignment.Center,
    ) {
        // background graph
        FullScaleTimeSeriesGraph(
            size = DpSize(width, 32.dp),
            domain = domainStart..domainEnd,
            range = range,
            data = data,
            max = 0f, // ignore.
            min = 0f, // ignore.
            mean = 0f, // ignore.
            showRuler = false,
        )
        // scroll-bar
        if (ENABLE_UI_DEBUG) println("FullScaleTimeSeriesScrollbar>domain2 :=$domainStart .. $domainEnd, domain-diff=$diff")
        if (diff != 0L) {
            DraggableZoomableBox(
                size = DpSize(width, 48.dp),
                progress = window.first,
                width = window.last - window.first,
                domainStart = domainStart,
                domainEnd = domainEnd,
                data = data,
            ) { _progress, _width ->
                if (ENABLE_UI_DEBUG) println("FullScaleTimeSeriesScrollbar>domain3 :=$domainStart .. $domainEnd, domain-diff=$diff")
                if (ENABLE_UI_DEBUG) println("FullScaleTimeSeriesScrollbar/onChange: progress=$_progress, width=$_width, end=${_progress + _width}")
                onWindowChange(_progress..(_progress + _width))
            }
        }
    }
}

@Composable
fun DraggableZoomableBox(
    size: DpSize,
    progress: Long,
    width: Long,
    domainStart: Long,
    domainEnd: Long,
    data: List<Pair<Long, Float>>,
    onWindowChange: (progress: Long, width: Long) -> Unit
) {
    val diff =
        if (data.isEmpty()) domainEnd - domainStart else data.last().first - data.first().first
    if (ENABLE_UI_DEBUG) println("DraggableZoomableBox1: domainOut=$domainStart .. $domainEnd, domain-diff=$diff, progress=$progress, width=$width")
    DraggableZoomableBox(
        size = size,
        progress = ((progress - domainStart) * 100f / diff),
        width = (width * 100f / diff),
    ) { _progress, _width ->
        val diff =
            if (data.isEmpty()) domainEnd - domainStart else data.last().first - data.first().first
        if (ENABLE_UI_DEBUG) println("DraggableZoomableBox1: domainInn=$domainStart .. $domainEnd, domain-diff=$diff, progress=$progress, width=$width")
        if (ENABLE_UI_DEBUG) println("DraggableZoomableBox1: data=${data.size} range: ${data.first().first} <-> ${data.last().first}")
        if (ENABLE_UI_DEBUG) println("DraggableZoomableBox1/onChange: progress=$_progress%, width=$_width%, diff=$diff, domain=$domainStart .. $domainEnd")
        onWindowChange(
            (_progress * diff / 100).toLong() + domainStart,
            (_width * diff / 100).toLong()
        )
    }
}


@Composable
private fun DraggableZoomableBox(
    size: DpSize,
    progress: Float, // 0-100%
    width: Float,    // 0-100%
    onSectionChange: (progress: Float, width: Float) -> Unit,
) {
    if (ENABLE_UI_DEBUG) println("DraggableZoomableBox2: progress=$progress%, width=$width%")
    var progress_ by remember { mutableStateOf((progress * size.width.value / 100f).dp) }
    var width_ by remember { mutableStateOf((width * size.width.value / 100f).dp) }
    LaunchedEffect("zoombox", progress, width) {
        progress_ = (progress * size.width.value / 100f).dp
        width_ = (width * size.width.value / 100f).dp
    }
    Box(
        modifier = Modifier.height(size.height).fillMaxSize().background(ZoomBoxColor),
        contentAlignment = Alignment.CenterStart,
    ) {
        val update: () -> Unit = {
            val p = progress_.value / size.width.value * 100f
            val w = width_.value / size.width.value * 100f
            if (ENABLE_UI_DEBUG) println("DraggableZoomableBox2/update: progress=$progress_ [$width_] p=$p% [$w%]")
            onSectionChange(p, w)
        }
        if (ENABLE_UI_DEBUG) println("DraggableZoomableBox2: offset=$progress_ [$width_]")
        Row(
            modifier = Modifier
                .offset { IntOffset(progress_.roundToPx(), 0) }
        ) {
            Box(
                modifier = Modifier.background(ZoomBoxColor)
                    .border(
                        BorderStroke(1.dp, ZoomBoxBorderColor),
                        shape = RoundedCornerShape(4.dp)
                    )
                    .size(18.dp, 28.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val offset2 = progress_ + width_
                            val dx = dragAmount.x.toDp()
                            if (progress_ + dx < 0.dp) {
                                return@detectDragGestures
                            }
                            if (progress_ + width_ + dx > size.width) {
                                width_ -= dx
                                progress_ = size.width - width_ + dx
                                return@detectDragGestures
                            }
                            progress_ += dx
                            width_ -= dx
//                            if (width_ < 10.dp) {
//                                width_ = 10.dp
//                            }
//                            progress_ = offset2 - width_
                            if (ENABLE_UI_GESTURE_DEBUG) println("Gestures: [A0] progress=$progress_, width=$width_, dx=${dragAmount.x.toDp()}")
                            update()
                        }
                    },
            )
            Box(modifier = Modifier
                .background(ZoomBoxColor)
                .border(
                    BorderStroke(1.dp, ZoomBoxBorderColor),
                    shape = RoundedCornerShape(4.dp)
                )
                .size(width_ - 36.dp, 28.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val dx = dragAmount.x.toDp()
                        if (progress_ + width_ + dx > size.width) {
                            return@detectDragGestures
                        }
                        progress_ += dx
                        if (progress_ < 0.dp) {
                            progress_ = 0.dp
                        }
                        if (ENABLE_UI_GESTURE_DEBUG) println("Gestures: [B] progress=$progress_, width=$width_, dx=${dragAmount.x.toDp()}")
                        update()
                    }
                }
            )
            Box(
                modifier = Modifier.background(ZoomBoxColor)
                    .border(
                        BorderStroke(1.dp, ZoomBoxBorderColor),
                        shape = RoundedCornerShape(4.dp)
                    )
                    .size(18.dp, 28.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val dx = dragAmount.x.toDp()
                            if (progress_ + width_ + dx > size.width) {
                                return@detectDragGestures
                            }
                            width_ += dx
                            if (width_ < 10.dp) {
                                width_ = 10.dp
                                update()
                                if (ENABLE_UI_GESTURE_DEBUG) println("Gestures: [C] progress=$progress_, width=$width_, dx=${dragAmount.x.toDp()}")
                                return@detectDragGestures
                            }
                            if (ENABLE_UI_GESTURE_DEBUG) println("Gestures: [C] progress=$progress_, width=$width_, dx=${dragAmount.x.toDp()}")
                            update()
                        }
                    },
            )
        }
    }
}

private enum class TimeUnit {
    ms, s, min, h
}

private fun toTimeText(t: Long, accuracy: TimeUnit): String {
    if (t == 0L) return "0"
    return when (t) {
        in 0 until 1000 -> "${t}ms" // 1000ms = 1s: 100ms
        in 1000 until 60000 -> {
            if (accuracy == TimeUnit.ms) "${t / 1000}s ${t % 1000}ms" else "${t / 1000}s"
        }

        in 60000 until 3600000 -> {
            if (accuracy == TimeUnit.ms) {
                val min = t / 60000
                val sec = t % 60000 / 1000
                val ms = t % 1000
                "${min}min ${sec}s ${ms}ms"
            } else "${t / 60000}min ${t % 60000 / 1000}s"
        } // 10min: 1min
        else -> {
            val h = t / 3600000
            val min = t % 3600000 / 60000
            val sec = t % 60000 / 1000
            if (accuracy == TimeUnit.ms) {
                val ms = t % 1000
                "${h}h ${min}min ${sec}s ${ms}ms"
            } else
                "${h}h ${min}min ${sec}s"
        }
    }
}
