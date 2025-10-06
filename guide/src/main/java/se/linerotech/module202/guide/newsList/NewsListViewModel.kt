package se.linerotech.module202.guide.newsList

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import se.linerotech.module202.guide.api.ArticleDTO
import se.linerotech.module202.guide.api.Credentials
import se.linerotech.module202.guide.api.NewsResultDTO
import se.linerotech.module202.guide.api.RetrofitClient
import se.linerotech.module202.guide.common.News

class NewsListViewModel(private val categoryName: String) : ViewModel() {
    private val _state = MutableStateFlow<NewsListState>(NewsListState.Loading)
    val state: StateFlow<NewsListState> = _state

    init {
        retrieveNews()
    }

    private fun retrieveNews() {
        headlines().enqueue(object : Callback<NewsResultDTO> {
            override fun onResponse(call: Call<NewsResultDTO>, response: Response<NewsResultDTO>) {
                if (!response.isSuccessful) {
                    _state.value = NewsListState.Failure
                    return
                }

                // Safely unwrap: articles may be null and may contain null items
                val articles: List<ArticleDTO> = response.body()
                    ?.articles
                    .orEmpty()
                    .filterNotNull()

                // Map once, reuse below
                val newsList: List<News> = news(articles)

                if (newsList.isEmpty()) {
                    _state.value = NewsListState.Failure
                } else {
                    _state.value = NewsListState.Success(
                        news = newsList,
                        sources = sources(newsList)
                    )
                }
            }

            override fun onFailure(call: Call<NewsResultDTO>, t: Throwable) {
                _state.value = NewsListState.Failure
            }
        })
    }

    private fun headlines(): Call<NewsResultDTO> {
        return RetrofitClient.instance.topHeadlines(
            apiKey = Credentials.apiKey,
            language = "en", // Note: NewsAPI ignores language when country is set
            country = "us",
            category = categoryName.lowercase().trim()
        )
    }

    private fun news(articles: List<ArticleDTO>): List<News> {
        return articles.map { dto -> News(dto) }
    }

    private fun sources(news: List<News>): List<String> {
        return news.map { it.source }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedBy { it.lowercase() } // safer than it.first()
    }

    companion object {
        fun factory(categoryName: String): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NewsListViewModel(categoryName) as T
                }
            }
        }
    }
}
