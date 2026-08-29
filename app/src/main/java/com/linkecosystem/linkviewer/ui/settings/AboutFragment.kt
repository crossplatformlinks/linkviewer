package com.linkecosystem.linkviewer.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.linkecosystem.linkviewer.BuildConfig
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.ads.Ads
import com.linkecosystem.linkviewer.databinding.FragmentAboutBinding

class AboutFragment : Fragment() {

    private var _binding: FragmentAboutBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAboutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.aboutVersion.text = getString(R.string.settings_version, BuildConfig.VERSION_NAME)
        Ads.attach(binding.adBannerContainer.adBanner)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
