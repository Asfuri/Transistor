package com.asfuri.transistor

import android.os.Bundle
import android.text.TextWatcher
import android.util.Log
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

private lateinit var graphView: GraphView

private const val TAG = "MainActivity"
class MainActivity : AppCompatActivity() {
    private lateinit var etVoltageBB: EditText
    private lateinit var etResistorBase: EditText
    private lateinit var etGain: EditText
    private lateinit var etVoltageCC: EditText
    private lateinit var etResistorCollector: EditText
    private lateinit var tvCurrentBaseValue: TextView
    private lateinit var tvCurrentCollectorValue: TextView
    private lateinit var tvCurrentCollectorMaxValue: TextView
    private lateinit var tvPowerValue: TextView
    private lateinit var tvVoltageCEValue: TextView
    private lateinit var tvVoltageBBUnit: TextView
    private lateinit var tvResistorBaseUnit: TextView

    private lateinit var tvVoltageCCUnit: TextView
    private lateinit var tvResistorCollectorUnit: TextView

    private lateinit var tvIcWarning: TextView;

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        etVoltageBB = findViewById(R.id.etVoltageBB)
        etResistorBase = findViewById(R.id.etResistorBase)
        etGain = findViewById(R.id.etGain)
        etVoltageCC = findViewById(R.id.etVoltageCC)
        etResistorCollector = findViewById(R.id.etResistorCollector)
        tvCurrentBaseValue = findViewById(R.id.tvCurrentBaseValue)
        tvCurrentCollectorValue = findViewById(R.id.tvCurrentCollectorValue)
        tvCurrentCollectorMaxValue = findViewById(R.id.tvCurrentCollectorMaxValue)
        tvPowerValue = findViewById(R.id.tvPowerValue)
        tvVoltageCEValue = findViewById(R.id.tvVoltageCEValue)
        tvVoltageBBUnit = findViewById(R.id.tvVoltageBBUnit)
        tvResistorBaseUnit = findViewById(R.id.tvResistorBaseUnit)
        tvVoltageCCUnit = findViewById(R.id.tvVoltageCCUnit)
        tvResistorCollectorUnit = findViewById(R.id.tvResistorCollectorUnit)
        graphView = findViewById(R.id.graphView)
        tvIcWarning = findViewById(R.id.tvIcWarning)


        etVoltageBB.addTextChangedListener(object: TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                Log.i(TAG, "Voltage BB Changed ${s.toString()}")
                computeValues()
            }
        })
        etResistorBase.addTextChangedListener(object: TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                Log.i(TAG, "Resistor Base Changed ${s.toString()}")
                computeValues()
            }
        })
        etGain.addTextChangedListener(object: TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                Log.i(TAG, "Gain Changed ${s.toString()}")
                computeValues()
            }
        })
        etVoltageCC.addTextChangedListener(object: TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                Log.i(TAG, "Voltage CC Changed ${s.toString()}")
                computeValues()
            }
        })
        etResistorCollector.addTextChangedListener(object: TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                Log.i(TAG, "Resistor Collector Changed ${s.toString()}")
                computeValues()
            }
        })

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupUnitDisplay()
        computeValues() // Execute calculations on app start
    }
    private fun computeValues() {
        val voltageBB = etVoltageBB.text.toString().toDoubleOrNull() ?: 10.0
        val resistorBase = etResistorBase.text.toString().toDoubleOrNull() ?: 100000.0
        val gain = etGain.text.toString().toDoubleOrNull() ?: 100.0
        val voltageCC = etVoltageCC.text.toString().toDoubleOrNull() ?: 15.0
        val resistorCollector = etResistorCollector.text.toString().toDoubleOrNull() ?: 1000.0

        // Validations to prevent physical and mathematical impossibilities
        if (resistorBase <= 0) {
            tvCurrentBaseValue.text = getString(R.string.invalid_rb)
            tvCurrentCollectorValue.text = getString(R.string.invalid_rb)
            tvCurrentCollectorMaxValue.text = getString(R.string.invalid_rb)
            tvPowerValue.text = getString(R.string.invalid_rb)
            tvVoltageCEValue.text = getString(R.string.invalid_rb)
            return
        }

        if (gain <= 0) {
            tvCurrentBaseValue.text = getString(R.string.invalid_beta)
            tvCurrentCollectorValue.text = getString(R.string.invalid_beta)
            tvCurrentCollectorMaxValue.text = getString(R.string.invalid_beta)
            tvPowerValue.text = getString(R.string.invalid_beta)
            tvVoltageCEValue.text = getString(R.string.invalid_beta)
            return
        }

        if (resistorCollector <= 0) {
            tvCurrentBaseValue.text = getString(R.string.invalid_rc)
            tvCurrentCollectorValue.text = getString(R.string.invalid_rc)
            tvCurrentCollectorMaxValue.text = getString(R.string.invalid_rc)
            tvPowerValue.text = getString(R.string.invalid_rc)
            tvVoltageCEValue.text = getString(R.string.invalid_rc)
            return
        }

        val currentBase = (voltageBB - 0.7) / resistorBase
        val currentCollectorActive = currentBase * gain
        val currentCollectorMax = voltageCC / resistorCollector
        var voltageCE = voltageCC - (resistorCollector * currentCollectorActive)
        var currentCollector = currentCollectorActive

        // verificar saturação
        val vCeSat = 0.2
        var theoreticalIc: Double? = null
        if (voltageCE < vCeSat) {
            // saturado: corrente determinada pela reta de carga
            theoreticalIc = currentCollectorActive
            currentCollector = currentCollectorMax
            voltageCE = vCeSat
        }

        val power = voltageCE * currentCollector

        tvCurrentBaseValue.text = String.format(Locale.getDefault(), "%.2f mA", currentBase * 1000)
        tvCurrentCollectorValue.text = String.format(Locale.getDefault(), "%.2f mA", currentCollector * 1000)
        tvCurrentCollectorMaxValue.text = String.format(Locale.getDefault(), "%.2f mA", currentCollectorMax * 1000)
        tvPowerValue.text = String.format(Locale.getDefault(), "%.2f W", power)
        tvVoltageCEValue.text = String.format(Locale.getDefault(), "%.2f V", voltageCE)

        // Exibe aviso vermelho se o valor teórico de Ic for maior que Icmax
        if (theoreticalIc != null && theoreticalIc > currentCollectorMax) {
            val aviso = "Ic > Icmax! (%.2f mA)".format(theoreticalIc * 1000)
            tvIcWarning.text = aviso
            tvIcWarning.visibility = android.view.View.VISIBLE
        } else {
            tvIcWarning.visibility = android.view.View.GONE
        }


        graphView.updateParams(
            Vcc = voltageCC,
            Rc = resistorCollector,
            beta = gain,
            Ib = currentBase,
            VceQ = voltageCE,
            IcQ = currentCollector,
            VceSat = vCeSat
        )
    }

    private fun setupUnitDisplay() {
        etVoltageBB.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val value = s.toString()
                tvVoltageBBUnit.text = "V"
            }

            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        etResistorBase.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val value = s.toString()
                tvResistorBaseUnit.text = "Ω"
            }

            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        etVoltageCC.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val value = s.toString()
                tvVoltageCCUnit.text = "V"
            }

            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        etResistorCollector.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val value = s.toString()
                tvResistorCollectorUnit.text = "Ω"
            }

            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }
}
