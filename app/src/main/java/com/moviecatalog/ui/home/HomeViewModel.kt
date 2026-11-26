package com.moviecatalog.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.moviecatalog.domain.GetDiscoverMoviesUseCase
import com.moviecatalog.domain.Movie
import com.moviecatalog.domain.ObserveNewAndPopularUseCase
import com.moviecatalog.domain.RefreshNewAndPopularUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
    getDiscoverMovies: GetDiscoverMoviesUseCase,
    observeNewAndPopular: ObserveNewAndPopularUseCase,
    private val refreshNewAndPopular: RefreshNewAndPopularUseCase,
) : ViewModel() {

    val movies: Flow<PagingData<Movie>> = getDiscoverMovies().cachedIn(viewModelScope)

    val newAndPopular: StateFlow<List<Movie>> = observeNewAndPopular()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Lives in the ViewModel, so rotation does not trigger a second network sync.
    private var initialSyncPending = true

    // Declared before init, which starts the first refresh.
    private var featuredJob: Job? = null

    init {
        refreshFeatured()
    }

    /** True only on the first call: the mediator skips its initial refresh when a cache exists, so the UI asks once. */
    fun consumeInitialSync(): Boolean = initialSyncPending.also { initialSyncPending = false }

    /** Failure is ignored on purpose: the hero hides itself when there is no cached list. */
    fun refreshFeatured() {
        featuredJob?.cancel()
        featuredJob = viewModelScope.launch { refreshNewAndPopular() }
    }
}
