package com.linkecosystem.linkviewer.ui.reader

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.data.model.ColorMode
import com.linkecosystem.linkviewer.data.model.ReadingMode
import com.linkecosystem.linkviewer.databinding.BottomSheetFileSettingsBinding

/** Per-file reader settings sheet, opened from the reader overflow menu. */
class FileSettingsBottomSheet : BottomSheetDialogFragment() {

    interface Listener {
        fun onReadingModeChanged(mode: ReadingMode?)
        fun onColorModeChanged(mode: ColorMode?)
        fun onZoomChanged(zoom: Float)
        fun onResetToGlobalDefaults()
    }

    private var _binding: BottomSheetFileSettingsBinding? = null
    private val binding get() = _binding!!
    private var listener: Listener? = null

    fun setListener(listener: Listener) {
        this.listener = listener
    }

    private var lastReadPage = 0
    private var colorMode: ColorMode = ColorMode.DARK
    private var readingMode: ReadingMode = ReadingMode.CONTINUOUS
    private var zoom: Float = 1.0f
    private var colorOverride: ColorMode? = null
    private var readingOverride: ReadingMode? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetFileSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.lastPageDisplay.text = getString(R.string.file_settings_last_page) + " " +
            (lastReadPage + 1).toString()

        // Zoom slider: 100..300 -> 1.0x..3.0x
        binding.zoomSlider.progress = (zoom * 100).toInt().coerceIn(100, 300)
        updateZoomLabel()
        binding.zoomSlider.setOnSeekBarChangeListener(object :
            android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(
                seekBar: android.widget.SeekBar,
                progress: Int,
                fromUser: Boolean
            ) {
                if (fromUser) {
                    zoom = progress / 100f
                    updateZoomLabel()
                    listener?.onZoomChanged(zoom)
                }
            }

            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar) {}
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar) {}
        })

        // Reading mode override toggle
        selectModeButton(readingOverride)
        binding.modeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            readingOverride = when (checkedId) {
                R.id.mode_continuous -> ReadingMode.CONTINUOUS
                R.id.mode_page -> ReadingMode.SINGLE_PAGE
                else -> null
            }
            listener?.onReadingModeChanged(readingOverride)
        }

        // Color mode override toggle
        selectColorButton(colorOverride)
        binding.colorToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            colorOverride = when (checkedId) {
                R.id.color_dark -> ColorMode.DARK
                R.id.color_sepia -> ColorMode.SEPIA
                R.id.color_night -> ColorMode.NIGHT
                else -> null
            }
            listener?.onColorModeChanged(colorOverride)
        }

        binding.resetButton.setOnClickListener {
            listener?.onResetToGlobalDefaults()
            dismiss()
        }
    }

    private fun updateZoomLabel() {
        binding.zoomValue.text = String.format(java.util.Locale.US, "%.1fx", zoom)
    }

    private fun selectModeButton(mode: ReadingMode?) {
        when (mode) {
            ReadingMode.CONTINUOUS -> binding.modeToggle.check(R.id.mode_continuous)
            ReadingMode.SINGLE_PAGE -> binding.modeToggle.check(R.id.mode_page)
            null -> binding.modeToggle.check(R.id.mode_global)
        }
    }

    private fun selectColorButton(mode: ColorMode?) {
        when (mode) {
            ColorMode.DARK -> binding.colorToggle.check(R.id.color_dark)
            ColorMode.SEPIA -> binding.colorToggle.check(R.id.color_sepia)
            ColorMode.NIGHT -> binding.colorToggle.check(R.id.color_night)
            null -> binding.colorToggle.check(R.id.color_global)
        }
    }

    /** Configure this sheet from the current effective settings. */
    fun configure(
        lastReadPage: Int,
        colorMode: ColorMode,
        readingMode: ReadingMode,
        zoom: Float,
        colorOverride: ColorMode?,
        readingOverride: ReadingMode?
    ) {
        this.lastReadPage = lastReadPage
        this.colorMode = colorMode
        this.readingMode = readingMode
        this.zoom = zoom
        this.colorOverride = colorOverride
        this.readingOverride = readingOverride
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "FileSettingsBottomSheet"
    }
}
