package com.feliapp.data.repositories

import android.util.Log
import com.feliapp.data.service.FirebaseService
import com.feliapp.domain.interfaces.CustomerRepositoryInterface
import com.feliapp.domain.model.customers.AnonymousCustomer
import com.feliapp.domain.model.customers.Customer
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerRepository @Inject constructor(firebase: FirebaseService) :
    CustomerRepositoryInterface {

    companion object {
        const val CUSTOMER_COLLECTION = "customers"
        const val COUNTERS = "counters"
        private val CUSTOMER_OBJECT = Customer::class.java

        fun DocumentSnapshot.toDomain(): Customer {
            val remote = toObject(CUSTOMER_OBJECT) ?: return AnonymousCustomer
            return remote
        }

    }

    private val db = firebase.getFirebaseService()

    override suspend fun saveClient(customer: Customer): String {
        val metadataRef = db.collection(COUNTERS).document("COUNTER_ID")
        val customersCol = db.collection(CUSTOMER_COLLECTION)

        return try {
            db.runTransaction { transaction ->
                val snapshot = transaction.get(metadataRef)

                // Si el documento no existe, lastId es 0
                val lastId = if (snapshot.exists()) {
                    snapshot.getLong("last_id") ?: 0L
                } else 0L

                val nextId = lastId + 1
                val newDocRef = customersCol.document(nextId.toString())
                val customerWithId = customer.copy(id = nextId.toString())

                // 1. Guardamos el cliente
                transaction.set(newDocRef, customerWithId)

                // 2. Usamos SET en lugar de UPDATE para que el documento
                // se cree si no existe (con el mapa de datos necesario)
                transaction.set(metadataRef, mapOf("last_id" to nextId))

                nextId.toString()
            }.await()
        } catch (e: Exception) {
            Firebase.crashlytics.recordException(e)
            Log.e("FeliAppOnly", "Error en saveClient: ${e.message}")
            "0"
        }
    }

    override suspend fun getCustomers(): List<Customer> {
        return try {
            val querySnapshot = db.collection(CUSTOMER_COLLECTION).get().await()
            val data = querySnapshot.documents.mapNotNull { it.toDomain() }
            Log.i("FeliAppOnly", "CustomerRepository --- getCustomers: $data")
            data

        } catch (e: Exception) {
            Firebase.crashlytics.log("Error al obtener clientes: $e")
            Log.e("FeliAppOnly", "CustomerRepository --- getCustomers: $e")
            emptyList()
        }
    }

    override suspend fun updateCustomer(customer: Customer) {
        try {
            // 1. Buscamos el documento que tiene ese ID legible
            val querySnapshot = db.collection(CUSTOMER_COLLECTION)
                .whereEqualTo("id", customer.id)
                .get()
                .await()

            if (!querySnapshot.isEmpty) {
                // 2. Obtenemos la referencia del primer resultado (debería ser único)
                val docRef = querySnapshot.documents.first().reference

                // 3. Actualizamos
                docRef.set(customer, SetOptions.merge()).await()

                Log.i("FeliAppOnly", "Cliente ${customer.id} actualizado con éxito")
            }
        } catch (e: Exception) {
            Firebase.crashlytics.recordException(e)
            Log.e("FeliAppOnly", "Error updateCustomer: $e")
        }
    }

}