package com.zishan.essentialedge.ui

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.zishan.essentialedge.databinding.SheetGestureConfigBinding
import com.zishan.essentialedge.model.EdgeColor
import com.zishan.essentialedge.model.GestureConfig
import com.zishan.essentialedge.model.GestureType
import com.zishan.essentialedge.model.KeyTask
import com.zishan.essentialedge.model.TriggerScenario

class GestureConfigBottomSheet(
    private val initial: GestureConfig,
    private val onColorPreview: (EdgeColor) -> Unit,
    private val onSave: (GestureConfig) -> Unit
) : BottomSheetDialogFragment() {

    private var _binding: SheetGestureConfigBinding? = null
    private val binding get() = _binding!!

    private var selectedColor: EdgeColor = initial.color

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetGestureConfigBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.tvSheetHeader.text = "CONFIGURE // ${initial.gesture.label}"

        val taskAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            KeyTask.entries.map { it.label }
        )
        binding.spinnerTask.adapter = taskAdapter
        binding.spinnerTask.setSelection(KeyTask.entries.indexOf(initial.task))

        val scenarioAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            TriggerScenario.entries.map { it.label }
        )
        binding.spinnerScenario.adapter = scenarioAdapter
        binding.spinnerScenario.setSelection(TriggerScenario.entries.indexOf(initial.scenario))

        renderSwatches()

        binding.btnSaveConfig.setOnClickListener {
            val updated = GestureConfig(
                gesture = initial.gesture,
                task = KeyTask.entries[binding.spinnerTask.selectedItemPosition],
                scenario = TriggerScenario.entries[binding.spinnerScenario.selectedItemPosition],
                color = selectedColor
            )
            onSave(updated)
            dismiss()
        }
    }

    private fun renderSwatches() {
        val container = binding.swatchContainer
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val sizePx = (32 * density).toInt()
        val marginPx = (14 * density).toInt()

        EdgeColor.entries.forEach { edgeColor ->
            val swatch = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                    marginEnd = marginPx
                }
                val isSelected = edgeColor == selectedColor
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(edgeColor.colorInt)
                    setStroke(
                        if (isSelected) (2 * density).toInt() else (1 * density).toInt(),
                        if (isSelected) 0xFFEAEAEA.toInt() else 0xFF222222.toInt()
                    )
                }
                setOnClickListener {
                    selectedColor = edgeColor
                    renderSwatches()
                    onColorPreview(edgeColor)
                }
            }
            container.addView(swatch)
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}