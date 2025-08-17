package com.asfuri.transistor

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.max
import kotlin.math.min

class GraphView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    // parâmetros definidos pela Activity
    var Vcc: Double = 15.0
    var Rc: Double = 1000.0
    var beta: Double = 100.0
    var Ib: Double = 0.0              // base current in A
    var VceQ: Double = 0.0
    var IcQ: Double = 0.0
    var VceSat: Double = 0.2

    private val padding = 60f
    private val axisPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
        color = Color.DKGRAY
    }
    private val gridPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = Color.LTGRAY
    }
    private val loadPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.RED
        isAntiAlias = true
    }
    private val curvePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        isAntiAlias = true
        color = Color.BLUE
    }
    private val qPaint = Paint().apply {
        style = Paint.Style.FILL
        color = Color.MAGENTA
        isAntiAlias = true
    }
    private val textPaint = Paint().apply {
        color = Color.DKGRAY
        textSize = 28f
        isAntiAlias = true
    }

    // Útil: número de pontos por curva
    private val samples = 120

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.WHITE)

        val w = width.toFloat()
        val h = height.toFloat()
        val left = padding
        val right = w - padding
        val top = padding
        val bottom = h - padding

        // limites do gráfico
        val VceMax = max(0.1, Vcc)
        val IcMax = max(1e-6, Vcc / Rc) // A

        // desenha grid e eixos
        drawAxesAndGrid(canvas, left, top, right, bottom, VceMax, IcMax)

        // Linha vertical no VceSat (limite de saturação)
        val xSat = xFromVce(VceSat, left, right, VceMax)
        val satPaint = Paint().apply {
            color = Color.RED
            style = Paint.Style.STROKE
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f) // linha tracejada
        }
        canvas.drawLine(xSat, bottom, xSat, top, satPaint)
        canvas.drawText("VceSat", xSat + 5f, top + 25f, textPaint)

        // Linha horizontal em Ic máx (reta de carga intercepta o eixo Y)
        val icMaxVal = Vcc / Rc
        val yIcMax = yFromIc(icMaxVal, top, bottom, IcMax)
        val icPaint = Paint().apply {
            color = Color.BLUE
            style = Paint.Style.STROKE
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f) // linha tracejada
        }
        canvas.drawLine(left, yIcMax, right, yIcMax, icPaint)
        canvas.drawText(
            String.format("Ic máx (%.2f mA)", icMaxVal * 1000),
            left + 10f,
            yIcMax - 8f,
            textPaint
        )


        // reta de carga: (Vce = Vcc, Ic = 0) até (Vce = 0, Ic = Vcc/Rc)
        val x1 = xFromVce(VceMax, left, right, VceMax)
        val y1 = yFromIc(0.0, top, bottom, IcMax)
        val x2 = xFromVce(0.0, left, right, VceMax)
        val y2 = yFromIc(IcMax, top, bottom, IcMax)
        canvas.drawLine(x1, y1, x2, y2, loadPaint)
        canvas.drawText("Reta de carga", left + 10f, top + 20f, textPaint)

        // família de curvas: multiplicadores de Ib
        val multipliers = listOf(0.0, 0.5, 1.0, 1.5, 2.0) // 0 corresponde a corte
        for (m in multipliers) {
            drawIcCurveForIb(canvas, m * Ib, left, top, right, bottom, VceMax, IcMax)
        }

        // Ponto Q
        val xQ = xFromVce(VceQ, left, right, VceMax)
        val yQ = yFromIc(IcQ, top, bottom, IcMax)

        val pointPaint = Paint(qPaint)

// Lógica de cor do ponto Q
        if (Ib <= 1e-9 || IcQ <= 1e-6) {
            // Corte
            pointPaint.color = Color.YELLOW
            canvas.drawText("Corte", left + 10f, bottom - 10f, textPaint)
        } else if (VceQ <= VceSat + 1e-9) {
            // Saturação
            pointPaint.color = Color.RED
            canvas.drawText("Saturação", left + 10f, bottom - 10f, textPaint)
        } else {
            // Ativa
            pointPaint.color = Color.GREEN
            canvas.drawText("Região ativa", left + 10f, bottom - 10f, textPaint)
        }

// Desenha o ponto Q
        canvas.drawCircle(xQ, yQ, 8f, pointPaint)

// Rótulo com valores
        val qLabel = String.format("Q: Vce=%.2fV, Ic=%.2fmA", VceQ, IcQ * 1000)
        canvas.drawText(qLabel, xQ + 12f, yQ - 12f, textPaint)

    }

    private fun drawAxesAndGrid(
        canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float,
        VceMax: Double, IcMax: Double
    ) {
        // eixos
        canvas.drawLine(left, bottom, right, bottom, axisPaint) // X
        canvas.drawLine(left, bottom, left, top, axisPaint) // Y

        // ticks e labels: Vce (x)
        val xTicks = 6
        for (i in 0..xTicks) {
            val frac = i.toFloat() / xTicks
            val x = left + frac * (right - left)
            canvas.drawLine(x, bottom, x, bottom + 8f, axisPaint)
            canvas.drawLine(x, top, x, bottom, gridPaint)
            val v = (frac * VceMax).toFloat()
            val label = String.format("%.1f", v)
            canvas.drawText(label, x - 12f, bottom + 30f, textPaint)
        }

        // ticks e labels: Ic (y)
        val yTicks = 6
        for (i in 0..yTicks) {
            val frac = i.toFloat() / yTicks
            val y = bottom - frac * (bottom - top)
            canvas.drawLine(left - 8f, y, left, y, axisPaint)
            canvas.drawLine(left, y, right, y, gridPaint)
            val ic = (frac * IcMax * 1000).toFloat() // mA
            val label = String.format("%.1f", ic)
            canvas.drawText(label, left - 55f, y + 8f, textPaint)
        }

        // labels eixos
        canvas.drawText("Vce (V)", right - 80f, bottom + 45f, textPaint)
        canvas.drawText("Ic (mA)", left - 50f, top + 20f, textPaint)
    }

    private fun drawIcCurveForIb(
        canvas: Canvas, IbValue: Double,
        left: Float, top: Float, right: Float, bottom: Float,
        VceMax: Double, IcMax: Double
    ) {
        val paint = Paint(curvePaint)
        // variação de cor por Ib
        // aqui só matiz simples: Ib=0 -> cinza claro
        if (IbValue <= 0.0) paint.color = Color.GRAY else paint.color = Color.BLUE

        val path = Path()
        var first = true
        for (i in 0..samples) {
            val vce = VceMax * i.toDouble() / samples.toDouble()
            val ic = approxIcForIbAndVce(IbValue, vce)
            // limitar pelo máximo da reta de carga no gráfico (apenas para visual)
            val icClamped = min(ic, Vcc / Rc)
            val x = xFromVce(vce, left, right, VceMax)
            val y = yFromIc(icClamped, top, bottom, IcMax)
            if (first) {
                path.moveTo(x, y)
                first = false
            } else {
                path.lineTo(x, y)
            }
        }
        canvas.drawPath(path, paint)
    }

    private fun approxIcForIbAndVce(IbVal: Double, Vce: Double): Double {
        // modelo simples com joelho em VceSat:
        val IcSat = beta * IbVal
        return if (Vce < VceSat) {
            // transição linear do zero ao valor de saturação (evita descontinuidade)
            if (Vce <= 0.0) 0.0 else IcSat * (Vce / VceSat)
        } else {
            IcSat
        }
    }

    // conversões escala -> coordenadas
    private fun xFromVce(vce: Double, left: Float, right: Float, VceMax: Double): Float {
        val frac = (vce / VceMax).toFloat().coerceIn(0f, 1f)
        return left + frac * (right - left)
    }

    private fun yFromIc(ic: Double, top: Float, bottom: Float, IcMax: Double): Float {
        val frac = (ic / IcMax).toFloat().coerceIn(0f, 1f)
        return bottom - frac * (bottom - top)
    }

    // helper para a Activity atualizar vários parâmetros de uma vez
    fun updateParams(
        Vcc: Double, Rc: Double, beta: Double, Ib: Double,
        VceQ: Double, IcQ: Double, VceSat: Double = 0.2
    ) {
        this.Vcc = Vcc
        this.Rc = Rc
        this.beta = beta
        this.Ib = Ib
        this.VceQ = VceQ
        this.IcQ = IcQ
        this.VceSat = VceSat
        invalidate()
    }
}
