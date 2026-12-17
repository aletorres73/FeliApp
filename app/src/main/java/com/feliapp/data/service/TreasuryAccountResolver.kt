package com.feliapp.data.service

import com.feliapp.domain.model.finance.TreasuryAccountOption
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.domain.model.order.PaymentType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resuelve las cuentas activas y el `accountId` por defecto desde `treasury_accounts`
 * manteniendo compatibilidad con el esquema de tesorería de Web POS.
 */
@Singleton
class TreasuryAccountResolver @Inject constructor(
    firebaseService: FirebaseService
) {
    internal data class AccountEntry(
        val id: String,
        val name: String,
        val type: String,
        val defaultMethods: List<String>,
        val active: Boolean,
        val sortOrder: Int
    ) {
        fun toOption(): TreasuryAccountOption = TreasuryAccountOption(
            id = id,
            name = name,
            type = type,
            defaultMethods = defaultMethods,
            sortOrder = sortOrder
        )
    }

    private val db = firebaseService.getFirebaseService()
    private val cacheMutex = Mutex()

    @Volatile
    private var cachedAccounts: List<AccountEntry>? = null

    @Volatile
    private var lastFetchAt: Long = 0L

    suspend fun getAccountOptions(): List<TreasuryAccountOption> {
        val active = getActiveAccounts()
        val effective = if (active.isNotEmpty()) active else DEFAULT_ACCOUNT_ENTRIES
        return effective.map(AccountEntry::toOption)
    }

    suspend fun resolveDefaultAccountId(type: PaymentType): String? {
        if (type == PaymentType.MIXED) return null
        val accounts = getActiveAccounts()
        return resolveDefaultAccountIdFrom(accounts, type)
    }

    fun defaultAccountIdFor(
        accounts: List<TreasuryAccountOption>,
        type: PaymentType
    ): String? {
        if (type == PaymentType.MIXED) return null
        return accounts.firstOrNull { type.name in it.defaultMethods }?.id
            ?: fallbackAccountId(type)
    }

    suspend fun attachDefaultAccounts(methods: List<PaymentMethod>?): List<PaymentMethod>? {
        if (methods == null) return null
        if (methods.isEmpty()) return emptyList()
        val hasMissingAccount = methods.any {
            it.type != PaymentType.MIXED && it.accountId.isNullOrBlank()
        }
        val accounts = if (hasMissingAccount) getActiveAccounts() else emptyList()
        return methods.map { method ->
            val cleanAccountId = method.accountId?.trim()?.takeIf(String::isNotEmpty)
            if (cleanAccountId != null) {
                if (cleanAccountId == method.accountId) method else method.copy(accountId = cleanAccountId)
            } else {
                method.copy(accountId = resolveDefaultAccountIdFrom(accounts, method.type))
            }
        }
    }

    private suspend fun getActiveAccounts(): List<AccountEntry> {
        val now = System.currentTimeMillis()
        val current = cachedAccounts
        if (current != null && (now - lastFetchAt) < CACHE_TTL_MS) {
            return current
        }
        return cacheMutex.withLock {
            val freshNow = System.currentTimeMillis()
            val lockedCurrent = cachedAccounts
            if (lockedCurrent != null && (freshNow - lastFetchAt) < CACHE_TTL_MS) {
                return@withLock lockedCurrent
            }
            val loaded = runCatching {
                db.collection(COLLECTION_TREASURY_ACCOUNTS)
                    .get()
                    .await()
                    .documents
                    .mapNotNull { doc ->
                        val active = doc.getBoolean("active") ?: true
                        if (!active) return@mapNotNull null
                        val name =
                            doc.getString("name")?.trim()?.takeIf(String::isNotEmpty) ?: doc.id
                        val type =
                            doc.getString("type")?.trim()?.uppercase()?.takeIf(String::isNotEmpty)
                                ?: "CASH"
                        val methods = (doc.get("defaultMethods") as? List<*>)
                            ?.mapNotNull { (it as? String)?.trim()?.uppercase() }
                            .orEmpty()
                        val sortOrder = (doc.get("sortOrder") as? Number)?.toInt() ?: Int.MAX_VALUE
                        AccountEntry(
                            id = doc.id,
                            name = name,
                            type = type,
                            defaultMethods = methods,
                            active = true,
                            sortOrder = sortOrder
                        )
                    }
                    .sortedBy(AccountEntry::sortOrder)
            }.getOrElse { emptyList() }
            cachedAccounts = loaded
            lastFetchAt = freshNow
            loaded
        }
    }

    internal fun resolveDefaultAccountIdFrom(
        accounts: List<AccountEntry>,
        type: PaymentType
    ): String? {
        if (type == PaymentType.MIXED) return null
        val match = accounts.firstOrNull { account ->
            account.active && type.name in account.defaultMethods
        }
        return match?.id ?: fallbackAccountId(type)
    }

    private fun fallbackAccountId(type: PaymentType): String? = when (type) {
        PaymentType.CASH -> "cash_drawer"
        PaymentType.TRANSFER -> "bank_main"
        PaymentType.CARD -> "bank_main"
        PaymentType.QR -> "digital_wallet"
        PaymentType.MIXED -> null
    }

    private companion object {
        const val COLLECTION_TREASURY_ACCOUNTS = "treasury_accounts"
        const val CACHE_TTL_MS = 5 * 60 * 1000L

        val DEFAULT_ACCOUNT_ENTRIES = listOf(
            AccountEntry("cash_drawer", "Efectivo (Cajón)", "CASH", listOf("CASH"), true, 1),
            AccountEntry("cash_reserve", "Caja Fuerte / Reserva", "CASH", emptyList(), true, 2),
            AccountEntry(
                "bank_main",
                "Banco / Transferencias",
                "BANK",
                listOf("TRANSFER", "CARD"),
                true,
                3
            ),
            AccountEntry(
                "digital_wallet",
                "Mercado Pago / Digital",
                "WALLET",
                listOf("QR"),
                true,
                4
            )
        )
    }
}
