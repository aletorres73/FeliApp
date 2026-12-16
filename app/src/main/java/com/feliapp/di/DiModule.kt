package com.feliapp.di

import com.feliapp.data.repositories.CustomerRepository
import com.feliapp.data.repositories.InMemoryOrderDraftRepository
import com.feliapp.data.repositories.OrderRepository
import com.feliapp.data.repositories.ProductsRepository
import com.feliapp.data.repositories.PromotionsRepository
import com.feliapp.domain.interfaces.CustomerRepositoryInterface
import com.feliapp.domain.interfaces.OrderDraftRepository
import com.feliapp.domain.interfaces.OrderRepositoryInterface
import com.feliapp.domain.interfaces.ProductRepositoryInterface
import com.feliapp.domain.interfaces.PromotionRepositoryInterface
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    abstract fun bindCustomerRepository(
        impl: CustomerRepository
    ): CustomerRepositoryInterface

    @Binds
    abstract fun bindProductRepository(
        impl: ProductsRepository
    ): ProductRepositoryInterface

    @Binds
    abstract fun bindOrderDraftRepository(
        impl: InMemoryOrderDraftRepository
    ): OrderDraftRepository

    @Binds
    abstract fun bindOrderRepository(
        impl: OrderRepository
    ): OrderRepositoryInterface

    @Binds
    abstract fun bindPromotionRepository(
        impl: PromotionsRepository
    ): PromotionRepositoryInterface
}