package com.moviecatalog.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moviecatalog.domain.MovieDetail
import com.moviecatalog.domain.ObserveMovieDetailUseCase
import com.moviecatalog.domain.RefreshMovieDetailUseCase
import com.moviecatalog.ui.common.ErrorKind
import com.moviecatalog.ui.common.toErrorKind
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailUiState(
    val detail: MovieDetail? = null,
    val isRefreshing: Boolean = true,
    val error: ErrorKind? = null,
)

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeMovieDetail: ObserveMovieDetailUseCase,
    private val refreshMovieDetail: RefreshMovieDetailUseCase,
) : ViewModel() {

    private val movieId: Int = checkNotNull(savedStateHandle["movieId"])

    private data class Refresh(val isRefreshing: Boolean = true, val error: ErrorKind? = null)

    private val refresh = MutableStateFlow(Refresh())

    val uiState: StateFlow<DetailUiState> = combine(observeMovieDetail(movieId), refresh) { detail, r ->
        DetailUiState(detail, r.isRefreshing, r.error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    private var refreshJob: Job? = null

    init {
        refreshDetail()
    }

    fun retry() {
        refresh.value = Refresh(isRefreshing = true, error = null)
        refreshDetail()
    }

    private fun refreshDetail() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            refresh.value = Refresh(isRefreshing = false, error = refreshMovieDetail(movieId).exceptionOrNull()?.toErrorKind())
        }
    }
}
