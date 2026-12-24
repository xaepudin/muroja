package com.quran.labs.androidquran.di.module.application

import com.quran.data.constant.DependencyInjectionConstants
import com.quran.data.source.PageProvider
import com.quran.data.source.QuranDataSource
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Named
import dev.zacsweers.metro.Provides

@BindingContainer
object PageAggregationModule {

  @Provides
  fun provideQuranPageProvider(
    providers: Map<@JvmSuppressWildcards String, @JvmSuppressWildcards PageProvider>,
    @Named(DependencyInjectionConstants.CURRENT_PAGE_TYPE) pageType: String,
    @Named(DependencyInjectionConstants.FALLBACK_PAGE_TYPE) fallbackPageType: String
  ): PageProvider {
    return providers[pageType] ?: providers[fallbackPageType] ?: providers.values.first()
  }

  @Provides
  fun provideQuranDataSource(pageProvider: PageProvider): QuranDataSource {
    return pageProvider.getDataSource()
  }
}
