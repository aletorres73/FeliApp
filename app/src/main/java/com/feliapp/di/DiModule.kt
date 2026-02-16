package com.feliapp.di

import com.feliapp.data.repositories.ProductsRepository
import com.feliapp.domain.interfaces.ProductRepositoryInterface
import com.feliapp.domain.usescases.order.InMemoryOrderDraftRepository
import com.feliapp.domain.usescases.order.OrderDraftRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    abstract fun bindProductRepository(
        impl: ProductsRepository
    ): ProductRepositoryInterface

    @Binds
    abstract fun bindOrderDraftRepository(
        impl: InMemoryOrderDraftRepository
    ): OrderDraftRepository

}