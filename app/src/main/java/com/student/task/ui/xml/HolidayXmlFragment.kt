package com.student.task.ui.xml

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.student.task.databinding.FragmentHolidayXmlBinding
import com.student.task.domain.model.HolidayCategory
import com.student.task.presentation.HolidayViewModel
import com.student.task.presentation.ScreenState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HolidayXmlFragment : Fragment() {

    private var _binding: FragmentHolidayXmlBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HolidayViewModel by viewModels()

    private val adapter = HolidayAdapter(
        onCardClick = { holidayId -> viewModel.toggleCardState(holidayId) },
        onFavoriteClick = { holidayId -> viewModel.toggleFavorite(holidayId) }
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHolidayXmlBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeState()
        binding.swipeRefreshLayout.setOnRefreshListener {
            viewModel.retry()
        }
        setupCategoryChips()
    }
    private fun setupCategoryChips() {
        val categories = listOf(null) + HolidayCategory.entries

        categories.forEach { category ->
            val chip = com.google.android.material.chip.Chip(requireContext()).apply {
                text = if (category == null) "Все" else "${category.emoji} ${category.displayName}"
                isCheckable = true
                isChecked = category == null
                setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) viewModel.filterByCategory(category)
                }
            }
            binding.categoryChipGroup.addView(chip)
        }
    }


    private fun setupRecyclerView() {
        val layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.layoutManager = layoutManager
        binding.recyclerView.adapter = adapter

        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                val totalItemCount = layoutManager.itemCount
                val lastVisibleItem = layoutManager.findLastVisibleItemPosition()
                if (lastVisibleItem >= totalItemCount - 2) {
                    viewModel.loadNextPage()
                }
            }
        })
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.screenState.collect { state ->
                    when (state) {
                        is ScreenState.Loading -> showLoading()
                        is ScreenState.Error -> showError(state.message)
                        is ScreenState.Data -> showData(state)
                    }
                }
            }
        }
    }

    private fun showLoading() {
        binding.swipeRefreshLayout.isRefreshing = false
        binding.recyclerView.visibility = View.GONE
        binding.errorLayout.visibility = View.GONE
        binding.loadingLayout.visibility = View.VISIBLE
    }

    private fun showError(message: String) {
        binding.recyclerView.visibility = View.GONE
        binding.loadingLayout.visibility = View.GONE
        binding.errorLayout.visibility = View.VISIBLE

        binding.errorMessage.text = message
        binding.retryButton.setOnClickListener {
            viewModel.retry()
        }
    }

    private fun showData(state: ScreenState.Data) {
        binding.swipeRefreshLayout.isRefreshing = false
        binding.loadingLayout.visibility = View.GONE
        binding.errorLayout.visibility = View.GONE

        if (state.holidays.isEmpty()) {
            binding.recyclerView.visibility = View.GONE
            binding.emptyLayout.visibility = View.VISIBLE
        } else {
            binding.emptyLayout.visibility = View.GONE
            binding.recyclerView.visibility = View.VISIBLE
            adapter.submitHolidays(state.holidays, state.isLoadingMore)
        }
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
