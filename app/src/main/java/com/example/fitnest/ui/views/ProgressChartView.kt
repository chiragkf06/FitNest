package com.example.fitnest.ui.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.fitnest.R

class ProgressChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var dataPoints = floatArrayOf()
    private var days = arrayOf<String>()
    private var maxVal = 2600f
    private var minVal = 0f

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = ContextCompat.getColor(context, R.color.primary_bright)
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.primary_bright)
    }

    private val dotInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.surface_card)
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        color = ContextCompat.getColor(context, R.color.stroke_subtle)
        pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 28f
        color = ContextCompat.getColor(context, R.color.text_secondary)
    }

    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 24f
        color = ContextCompat.getColor(context, R.color.text_main)
    }

    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.LEFT
        textSize = 22f
        color = ContextCompat.getColor(context, R.color.text_muted)
    }

    private val path = Path()
    private val fillPath = Path()

    fun setChartData(
        points: FloatArray,
        labels: Array<String>,
        minValue: Float = 1500f,
        maxValue: Float = 2700f
    ) {
        if (points.size != labels.size) return
        dataPoints = points
        days = labels
        minVal = minValue
        maxVal = if (maxValue > minValue) maxValue else minValue + 100f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        linePaint.strokeWidth = 3f * density
        textPaint.textSize = 11f * density
        valuePaint.textSize = 9.5f * density
        axisPaint.textSize = 9.5f * density

        if (dataPoints.isEmpty()) {
            canvas.drawText("No data logged yet", width / 2f, height / 2f, textPaint)
            return
        }

        val leftPadding = 24f * density
        val rightPadding = 24f * density
        val topPadding = 28f * density
        val bottomPadding = 32f * density

        val chartWidth = width - leftPadding - rightPadding
        val chartHeight = height - topPadding - bottomPadding

        if (chartWidth <= 0 || chartHeight <= 0) return

        val range = (maxVal - minVal).coerceAtLeast(1f)

        // Draw dotted guidelines
        val midY1 = topPadding + chartHeight * 0.33f
        val midY2 = topPadding + chartHeight * 0.66f
        canvas.drawLine(leftPadding, midY1, width - rightPadding, midY1, gridPaint)
        canvas.drawLine(leftPadding, midY2, width - rightPadding, midY2, gridPaint)
        val topLabel = "${maxVal.toInt()}"
        val midLabel = "${((minVal + maxVal) / 2f).toInt()}"
        canvas.drawText(topLabel, 4f * density, topPadding + 4f * density, axisPaint)
        canvas.drawText(midLabel, 4f * density, (midY1 + midY2) / 2f, axisPaint)

        // Calculate points
        val points = mutableListOf<PointF>()
        if (dataPoints.size == 1) {
            val ratio = (dataPoints[0] - minVal) / range
            val y = topPadding + chartHeight * (1f - ratio.coerceIn(0f, 1f))
            points.add(PointF(leftPadding + chartWidth / 2f, y))
        } else {
            val stepX = chartWidth / (dataPoints.size - 1)
            for (i in dataPoints.indices) {
                val x = leftPadding + i * stepX
                val ratio = (dataPoints[i] - minVal) / range
                val y = topPadding + chartHeight * (1f - ratio.coerceIn(0f, 1f))
                points.add(PointF(x, y))
            }
        }

        // Build smooth curve path
        path.reset()
        fillPath.reset()

        if (points.isNotEmpty()) {
            path.moveTo(points[0].x, points[0].y)
            fillPath.moveTo(points[0].x, points[0].y)

            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val controlX1 = p0.x + (p1.x - p0.x) / 2f
                val controlY1 = p0.y
                val controlX2 = p0.x + (p1.x - p0.x) / 2f
                val controlY2 = p1.y
                path.cubicTo(controlX1, controlY1, controlX2, controlY2, p1.x, p1.y)
                fillPath.cubicTo(controlX1, controlY1, controlX2, controlY2, p1.x, p1.y)
            }

            // Fill gradient below curve
            fillPath.lineTo(points.last().x, topPadding + chartHeight)
            fillPath.lineTo(points.first().x, topPadding + chartHeight)
            fillPath.close()

            val primaryColor = ContextCompat.getColor(context, R.color.primary_bright)
            fillPaint.shader = LinearGradient(
                0f, topPadding,
                0f, topPadding + chartHeight,
                Color.argb(70, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)),
                Color.argb(0, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(fillPath, fillPaint)

            // Draw line
            canvas.drawPath(path, linePaint)

            // Draw points and labels
            for (i in points.indices) {
                val pt = points[i]
                canvas.drawCircle(pt.x, pt.y, 5f * density, dotPaint)
                canvas.drawCircle(pt.x, pt.y, 2.5f * density, dotInnerPaint)

                if (dataPoints[i] > 0f) {
                    val valueY = (pt.y - 9f * density).coerceAtLeast(12f * density)
                    canvas.drawText(dataPoints[i].toInt().toString(), pt.x, valueY, valuePaint)
                }

                val labelY = height - 8f * density
                canvas.drawText(days[i], pt.x, labelY, textPaint)
            }
        }
    }
}
