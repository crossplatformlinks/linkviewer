package com.linkecosystem.linkviewer.ui.settings

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.linkecosystem.linkviewer.BuildConfig
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.ads.Ads
import com.linkecosystem.linkviewer.data.model.ColorMode
import com.linkecosystem.linkviewer.data.model.LibraryView
import com.linkecosystem.linkviewer.data.model.ReadingMode
import com.linkecosystem.linkviewer.databinding.FragmentGlobalSettingsBinding
import kotlinx.coroutines.launch

class GlobalSettingsFragment : Fragment() {

    private var _binding: FragmentGlobalSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: GlobalSettingsViewModel by viewModels { GlobalSettingsViewModel.Factory }
    private var suppressFullFileAccessListener = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGlobalSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        Ads.attach(binding.adBannerContainer.adBanner)
        setupRows()
        observeSettings()
        setupFullFileAccessRow()
    }

    private fun setupRows() {
        binding.valueVersion.text = "v${BuildConfig.VERSION_NAME}"

        binding.rowTheme.setOnClickListener {
            val current = viewModel.settings.value.theme
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_theme)
                .setSingleChoiceItems(
                    arrayOf(
                        getString(R.string.settings_theme_dark),
                        getString(R.string.settings_theme_sepia),
                        getString(R.string.settings_theme_night)
                    ),
                    current.ordinal
                ) { dialog, which ->
                    viewModel.setTheme(ColorMode.entries[which])
                    dialog.dismiss()
                }
                .show()
        }

        binding.rowZoom.setOnClickListener {
            val options = arrayOf("Fit to page", "1.5x", "2.0x", "3.0x")
            val values = floatArrayOf(1.0f, 1.5f, 2.0f, 3.0f)
            val current = viewModel.settings.value.defaultZoom
            val currentIndex = values.indexOfFirst { it == current }
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_zoom)
                .setSingleChoiceItems(options, currentIndex) { dialog, which ->
                    viewModel.setDefaultZoom(values[which])
                    dialog.dismiss()
                }
                .show()
        }

        binding.rowScrollMode.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_scroll_mode)
                .setSingleChoiceItems(
                    arrayOf(
                        getString(R.string.settings_scroll_continuous),
                        getString(R.string.settings_scroll_page)
                    ),
                    viewModel.settings.value.scrollMode.ordinal
                ) { dialog, which ->
                    viewModel.setScrollMode(ReadingMode.entries[which])
                    dialog.dismiss()
                }
                .show()
        }

        binding.rowKeepScreenOn.setOnClickListener {
            binding.switchKeepScreenOn.isChecked = !binding.switchKeepScreenOn.isChecked
        }
        binding.switchKeepScreenOn.setOnCheckedChangeListener { _, checked ->
            viewModel.setKeepScreenOn(checked)
        }

        binding.rowToolbarDelay.setOnClickListener {
            val options = arrayOf(
                getString(R.string.settings_toolbar_delay_2),
                getString(R.string.settings_toolbar_delay_5),
                getString(R.string.settings_toolbar_delay_10),
                getString(R.string.settings_toolbar_delay_off)
            )
            val values = intArrayOf(2, 5, 10, 0)
            val current = viewModel.settings.value.toolbarDelaySeconds
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_toolbar_delay)
                .setSingleChoiceItems(options, values.indexOf(current)) { dialog, which ->
                    viewModel.setToolbarDelay(values[which])
                    dialog.dismiss()
                }
                .show()
        }

        binding.rowDefaultView.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_default_view)
                .setSingleChoiceItems(
                    arrayOf(
                        getString(R.string.settings_view_grid),
                        getString(R.string.settings_view_list)
                    ),
                    viewModel.settings.value.libraryView.ordinal
                ) { dialog, which ->
                    viewModel.setLibraryView(LibraryView.entries[which])
                    dialog.dismiss()
                }
                .show()
        }

        binding.rowThumbnails.setOnClickListener {
            binding.switchThumbnails.isChecked = !binding.switchThumbnails.isChecked
        }
        binding.switchThumbnails.setOnCheckedChangeListener { _, checked ->
            viewModel.setShowThumbnails(checked)
        }

        binding.rowRemoveAds.isEnabled = false

        binding.rowClearRecent.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_clear_recent)
                .setMessage(R.string.settings_clear_recent_confirm)
                .setPositiveButton(R.string.ok) { _, _ ->
                    viewModel.clearRecent()
                    Toast.makeText(requireContext(), R.string.bookmark_removed, Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        binding.rowResetData.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_reset_data)
                .setMessage(R.string.settings_reset_data_confirm)
                .setPositiveButton(R.string.reset) { _, _ -> viewModel.resetAppData() }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        binding.rowAbout.setOnClickListener {
            findNavController().navigate(R.id.aboutFragment)
        }
    }

    private fun observeSettings() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.settings.collect { s ->
                    binding.valueTheme.text = when (s.theme) {
                        ColorMode.DARK -> getString(R.string.settings_theme_dark)
                        ColorMode.SEPIA -> getString(R.string.settings_theme_sepia)
                        ColorMode.NIGHT -> getString(R.string.settings_theme_night)
                    }
                    binding.valueZoom.text =
                        if (s.defaultZoom == 1.0f) getString(R.string.settings_zoom_default)
                        else String.format(java.util.Locale.US, "%.1fx", s.defaultZoom)
                    binding.valueScrollMode.text = when (s.scrollMode) {
                        ReadingMode.CONTINUOUS -> getString(R.string.settings_scroll_continuous)
                        ReadingMode.SINGLE_PAGE -> getString(R.string.settings_scroll_page)
                    }
                    binding.valueToolbarDelay.text = if (s.toolbarDelaySeconds == 0)
                        getString(R.string.settings_toolbar_delay_off)
                    else getString(R.string.settings_toolbar_delay_value, s.toolbarDelaySeconds)
                    binding.valueDefaultView.text = if (s.libraryView == LibraryView.GRID)
                        getString(R.string.settings_view_grid) else getString(R.string.settings_view_list)
                    binding.switchKeepScreenOn.isChecked = s.keepScreenOn
                    binding.switchThumbnails.isChecked = s.showThumbnails
                    setFullFileAccessSwitch(isFullFileAccessGranted())
                }
            }
        }
    }

    /** API 33+: optional "All files access" opt-in for broader scans. */
    private fun setupFullFileAccessRow() {
        binding.rowFullFileAccess.isVisible = Build.VERSION.SDK_INT >= 33
        binding.switchFullFileAccess.setOnCheckedChangeListener { _, checked ->
            if (suppressFullFileAccessListener) return@setOnCheckedChangeListener
            if (checked) {
                viewModel.setFullFileAccessRequested(true)
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            } else {
                viewModel.setFullFileAccessRequested(false)
            }
        }
    }

    private fun setFullFileAccessSwitch(checked: Boolean) {
        suppressFullFileAccessListener = true
        binding.switchFullFileAccess.isChecked = checked
        suppressFullFileAccessListener = false
    }

    private fun isFullFileAccessGranted(): Boolean =
        Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()

    override fun onResume() {
        super.onResume()
        // Refresh the toggle after returning from the All-files-access settings.
        setFullFileAccessSwitch(isFullFileAccessGranted())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
