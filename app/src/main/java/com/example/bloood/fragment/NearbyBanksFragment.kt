package com.example.bloood.fragment

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.example.bloood.R
import com.example.bloood.data.BloodBank
import com.example.bloood.databinding.FragmentNearbyBanksBinding
import com.example.bloood.model.SearchViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class NearbyBanksFragment : Fragment(), OnMapReadyCallback {

    private var _binding: FragmentNearbyBanksBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SearchViewModel by viewModels()

    private var googleMap: GoogleMap? = null
    private lateinit var bottomSheetBehavior: BottomSheetBehavior<View>

    // Location permission launcher
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) enableMyLocation()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNearbyBanksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbar()
        setupMap()
        setupBottomSheet()
        setupCityFilter()
        observeBankState()
        viewModel.loadBloodBanks()
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupMap() {
        val mapFragment = childFragmentManager
            .findFragmentById(R.id.mapFragment) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // Style the map
        map.uiSettings.apply {
            isZoomControlsEnabled = true
            isCompassEnabled = true
            isMyLocationButtonEnabled = true
        }

        // Request location permission
        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)

        // Default camera: Bangladesh center
        map.moveCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(23.6850, 90.3563), 7f)
        )

        // Marker click → show bottom sheet
        map.setOnMarkerClickListener { marker ->
            val bank = marker.tag as? BloodBank
            bank?.let { showBankDetail(it) }
            false // Return false to allow default behavior (like showing info window or centering)
        }

        // Dismiss bottom sheet on map tap
        map.setOnMapClickListener {
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
        }

        // If banks already loaded, place pins
        val state = viewModel.bankState.value
        if (state is SearchViewModel.BankState.Ready) {
            placeBankMarkers(state.banks)
        }
    }

    private fun enableMyLocation() {
        try {
            googleMap?.isMyLocationEnabled = true
        } catch (e: SecurityException) {
            // Permission denied — silently ignore
        }
    }

    private fun setupBottomSheet() {
        bottomSheetBehavior = BottomSheetBehavior.from(binding.bottomSheet)
        bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
        // Use a non-zero peek height so it's visible when "collapsed"
        bottomSheetBehavior.peekHeight = 400 

        binding.btnCallBank.setOnClickListener {
            val phone = binding.btnCallBank.tag as? String ?: return@setOnClickListener
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
        }
    }

    private fun setupCityFilter() {
        val cityAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            listOf("All cities") + viewModel.bangladeshiCities
        )
        binding.actvFilterCity.setAdapter(cityAdapter)
        binding.actvFilterCity.setOnItemClickListener { _, _, position, _ ->
            val selected = if (position == 0) "" else viewModel.bangladeshiCities[position - 1]
            viewModel.filterBanksByCity(selected)
        }
    }

    private fun observeBankState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.bankState.collect { state ->
                    binding.progressBar.isVisible = state is SearchViewModel.BankState.Loading
                    when (state) {
                        is SearchViewModel.BankState.Ready -> {
                            placeBankMarkers(state.banks)
                            binding.tvBankCount.text = "${state.banks.size} Banks"
                        }
                        is SearchViewModel.BankState.Error ->
                            binding.tvBankCount.text = "Error"
                        else -> Unit
                    }
                }
            }
        }
    }

    private fun placeBankMarkers(banks: List<BloodBank>) {
        val map = googleMap ?: return
        map.clear()

        if (banks.isEmpty()) return

        val boundsBuilder = LatLngBounds.Builder()

        banks.forEach { bank ->
            val position = LatLng(bank.lat, bank.lng)
            val markerColor = when (bank.type) {
                "Government"  -> BitmapDescriptorFactory.HUE_RED
                "Red Crescent"-> BitmapDescriptorFactory.HUE_ROSE
                "Private"     -> BitmapDescriptorFactory.HUE_AZURE
                else          -> BitmapDescriptorFactory.HUE_ORANGE
            }
            val marker = map.addMarker(
                MarkerOptions()
                    .position(position)
                    .title(bank.name)
                    .snippet(bank.city)
                    .icon(BitmapDescriptorFactory.defaultMarker(markerColor))
            )
            marker?.tag = bank
            boundsBuilder.include(position)
        }

        // Fit camera to show all markers (with padding)
        try {
            val bounds = boundsBuilder.build()
            map.animateCamera(
                CameraUpdateFactory.newLatLngBounds(bounds, 150)
            )
        } catch (e: Exception) {
            // Single pin — just zoom to it
            banks.firstOrNull()?.let {
                map.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(LatLng(it.lat, it.lng), 13f)
                )
            }
        }
    }

    private fun showBankDetail(bank: BloodBank) {
        binding.tvBankName.text = bank.name
        binding.tvBankAddress.text = bank.address
        binding.tvBankHours.text = "Hours: ${bank.openHours}"
        binding.tvBankType.text = bank.type
        binding.tvBankPhone.text = bank.phone
        binding.btnCallBank.tag = bank.phone

        // Change to STATE_EXPANDED or ensure peekHeight is enough
        bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}